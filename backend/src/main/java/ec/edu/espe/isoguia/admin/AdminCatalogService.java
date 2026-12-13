package ec.edu.espe.isoguia.admin;

import ec.edu.espe.isoguia.admin.AdminDtos.FamilyDto;
import ec.edu.espe.isoguia.admin.AdminDtos.FamilyRequest;
import ec.edu.espe.isoguia.admin.AdminDtos.ItemDto;
import ec.edu.espe.isoguia.admin.AdminDtos.ItemRequest;
import ec.edu.espe.isoguia.admin.AdminDtos.PageDto;
import ec.edu.espe.isoguia.admin.AdminDtos.RelatedStandardDto;
import ec.edu.espe.isoguia.admin.AdminDtos.SectionDto;
import ec.edu.espe.isoguia.admin.AdminDtos.SectionRequest;
import ec.edu.espe.isoguia.admin.AdminDtos.StandardDto;
import ec.edu.espe.isoguia.admin.AdminDtos.StandardRequest;
import ec.edu.espe.isoguia.catalog.AccessType;
import ec.edu.espe.isoguia.catalog.DocumentType;
import ec.edu.espe.isoguia.catalog.RelationType;
import ec.edu.espe.isoguia.catalog.SourceStatus;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CRUD administrativo de familias, normas, apartados e ítems (RF-15 / M7).
 * Usa JDBC sobre el mismo esquema que el catálogo público para que una familia
 * nueva sea visible sin recompilar ni volver a desplegar código.
 */
@Service
public class AdminCatalogService {

    private static final Set<String> ESTADOS_ITEM = Set.of(
            "PENDIENTE_VALIDACION", "VALIDADO", "DEMO_NO_NORMATIVO");

    private static final String COLUMNAS_NORMA = """
            n.id as id, n.codigo as codigo, n.titulo as titulo, n.edicion as edicion,
            n.tipo as tipo, n.tipo_acceso as tipo_acceso, n.estado_fuente as estado_fuente,
            n.enlace_oficial as enlace, n.fuente_verificada_en as verificado, n.activo as activo,
            n.audiencia as audiencia, n.proposito as proposito, n.introduccion as introduccion,
            n.contenido_resumen as resumen, n.fuente_cita as cita, n.orden as orden,
            f.id as familia_id, f.codigo as familia_codigo, f.nombre as familia_nombre,
            f.descripcion as familia_descripcion, f.orden as familia_orden
            """;

    private final JdbcTemplate db;
    private final AdminAuditService auditoria;

    public AdminCatalogService(JdbcTemplate db, AdminAuditService auditoria) {
        this.db = db;
        this.auditoria = auditoria;
    }

    // ---------------------------------------------------------------- familias

    @Transactional(readOnly = true)
    public List<FamilyDto> listarFamilias() {
        return db.query("""
                select id, codigo, nombre, descripcion, orden
                from familia order by orden, nombre, id
                """, (rs, n) -> new FamilyDto(rs.getLong("id"), rs.getString("codigo"),
                rs.getString("nombre"), rs.getString("descripcion"), rs.getInt("orden")));
    }

    @Transactional(readOnly = true)
    public FamilyDto obtenerFamilia(long id) {
        return buscarFamilia(id);
    }

    @Transactional
    public FamilyDto crearFamilia(FamilyRequest request, Long actorId) {
        String codigo = normalizarCodigo(request.code());
        String nombre = request.name().trim();
        String descripcion = texto(request.description());
        int orden = request.sortOrder() == null ? 0 : request.sortOrder();
        long id = conConflicto(() -> insertar("""
                insert into familia (codigo, nombre, descripcion, orden) values (?, ?, ?, ?)
                """, codigo, nombre, descripcion, orden));
        auditoria.registrar(actorId, "CREAR", "FAMILIA", id,
                "Familia " + codigo + " («" + nombre + "») creada.");
        return buscarFamilia(id);
    }

    @Transactional
    public FamilyDto actualizarFamilia(long id, FamilyRequest request, Long actorId) {
        buscarFamilia(id);
        String codigo = normalizarCodigo(request.code());
        String nombre = request.name().trim();
        String descripcion = texto(request.description());
        int orden = request.sortOrder() == null ? 0 : request.sortOrder();
        conConflicto(() -> db.update("""
                update familia set codigo = ?, nombre = ?, descripcion = ?, orden = ? where id = ?
                """, codigo, nombre, descripcion, orden, id));
        auditoria.registrar(actorId, "ACTUALIZAR", "FAMILIA", id,
                "Familia " + codigo + " («" + nombre + "») actualizada.");
        return buscarFamilia(id);
    }

    @Transactional
    public void eliminarFamilia(long id, Long actorId) {
        FamilyDto familia = buscarFamilia(id);
        Integer normas = db.queryForObject(
                "select count(*) from norma where familia_id = ?", Integer.class, id);
        if (normas != null && normas > 0) {
            throw new AdminConflictException(
                    "No se puede eliminar la familia porque aún contiene normas. "
                            + "Reasigne o elimine sus normas primero.");
        }
        conConflicto(() -> db.update("delete from familia where id = ?", id));
        auditoria.registrar(actorId, "ELIMINAR", "FAMILIA", id,
                "Familia " + familia.code() + " («" + familia.name() + "») eliminada.");
    }

    private FamilyDto buscarFamilia(long id) {
        List<FamilyDto> filas = db.query("""
                select id, codigo, nombre, descripcion, orden from familia where id = ?
                """, (rs, n) -> new FamilyDto(rs.getLong("id"), rs.getString("codigo"),
                rs.getString("nombre"), rs.getString("descripcion"), rs.getInt("orden")), id);
        return filas.stream().findFirst()
                .orElseThrow(() -> new AdminNotFoundException("familia " + id));
    }

    // ------------------------------------------------------------------ normas

    @Transactional(readOnly = true)
    public PageDto<StandardDto> listarNormas(String q, boolean incluirInactivas, int page, int size) {
        validarPaginacion(page, size);
        StringBuilder where = new StringBuilder(" where 1 = 1");
        List<Object> params = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            if (q.length() > 120) {
                throw validacion("q", "La búsqueda no puede superar los 120 caracteres.");
            }
            String patron = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
            where.append(" and (lower(n.codigo) like ? or lower(n.titulo) like ?)");
            params.add(patron);
            params.add(patron);
        }
        if (!incluirInactivas) {
            where.append(" and n.activo = true");
        }
        Long total = db.queryForObject("select count(*) from norma n" + where,
                Long.class, params.toArray());
        List<Object> pagina = new ArrayList<>(params);
        pagina.add(size);
        pagina.add((long) page * size);
        List<StandardDto> contenido = db.query("""
                select %s from norma n join familia f on f.id = n.familia_id
                %s order by n.orden, n.codigo, n.id limit ? offset ?
                """.formatted(COLUMNAS_NORMA, where), this::mapearNorma, pagina.toArray());
        long elementos = total == null ? 0 : total;
        int paginas = size == 0 ? 0 : (int) ((elementos + size - 1) / size);
        return new PageDto<>(contenido, page, size, elementos, paginas);
    }

    @Transactional(readOnly = true)
    public StandardDto obtenerNorma(long id) {
        List<StandardDto> filas = db.query("""
                select %s from norma n join familia f on f.id = n.familia_id where n.id = ?
                """.formatted(COLUMNAS_NORMA), this::mapearNorma, id);
        StandardDto norma = filas.stream().findFirst()
                .orElseThrow(() -> new AdminNotFoundException("norma " + id));
        return new StandardDto(norma.id(), norma.code(), norma.title(), norma.edition(),
                norma.documentType(), norma.accessType(), norma.sourceStatus(), norma.family(),
                norma.officialUrl(), norma.sourceVerifiedAt(), norma.active(), norma.audience(),
                norma.purpose(), norma.introduction(), norma.contentSummary(), norma.sourceCitation(),
                norma.sortOrder(), relaciones(id));
    }

    @Transactional
    public StandardDto crearNorma(StandardRequest request, Long actorId) {
        buscarFamilia(request.familyId());
        validarVerificacion(request);
        String codigo = normalizarCodigo(request.code());
        long id = conConflicto(() -> insertar("""
                insert into norma (familia_id, codigo, titulo, edicion, tipo, audiencia, proposito,
                                   introduccion, contenido_resumen, enlace_oficial, tipo_acceso,
                                   fuente_cita, estado_fuente, fuente_verificada_en, activo, orden)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, request.familyId(), codigo, request.title().trim(), request.edition().trim(),
                request.documentType().name(), texto(request.audience()), texto(request.purpose()),
                texto(request.introduction()), textoNulo(request.contentSummary()),
                request.officialUrl().trim(), request.accessType().name(), request.sourceCitation().trim(),
                request.sourceStatus().name(), instante(request.sourceVerifiedAt()),
                request.active() == null || request.active(),
                request.sortOrder() == null ? 0 : request.sortOrder()));
        auditoria.registrar(actorId, "CREAR", "NORMA", id,
                "Norma " + codigo + " («" + request.title().trim() + "») creada.");
        return obtenerNorma(id);
    }

    @Transactional
    public StandardDto actualizarNorma(long id, StandardRequest request, Long actorId) {
        obtenerNorma(id);
        buscarFamilia(request.familyId());
        validarVerificacion(request);
        String codigo = normalizarCodigo(request.code());
        conConflicto(() -> db.update("""
                update norma set familia_id = ?, codigo = ?, titulo = ?, edicion = ?, tipo = ?,
                    audiencia = ?, proposito = ?, introduccion = ?, contenido_resumen = ?,
                    enlace_oficial = ?, tipo_acceso = ?, fuente_cita = ?, estado_fuente = ?,
                    fuente_verificada_en = ?, activo = ?, orden = ?, actualizado_en = CURRENT_TIMESTAMP
                where id = ?
                """, request.familyId(), codigo, request.title().trim(), request.edition().trim(),
                request.documentType().name(), texto(request.audience()), texto(request.purpose()),
                texto(request.introduction()), textoNulo(request.contentSummary()),
                request.officialUrl().trim(), request.accessType().name(), request.sourceCitation().trim(),
                request.sourceStatus().name(), instante(request.sourceVerifiedAt()),
                request.active() == null || request.active(),
                request.sortOrder() == null ? 0 : request.sortOrder(), id));
        auditoria.registrar(actorId, "ACTUALIZAR", "NORMA", id,
                "Norma " + codigo + " («" + request.title().trim() + "») actualizada.");
        return obtenerNorma(id);
    }

    @Transactional
    public void desactivarNorma(long id, Long actorId) {
        StandardDto norma = obtenerNorma(id);
        conConflicto(() -> db.update("""
                update norma set activo = false, actualizado_en = CURRENT_TIMESTAMP where id = ?
                """, id));
        auditoria.registrar(actorId, "DESACTIVAR", "NORMA", id,
                "Norma " + norma.code() + " desactivada; el historial se conserva.");
    }

    private StandardDto mapearNorma(java.sql.ResultSet rs, int fila) throws java.sql.SQLException {
        FamilyDto familia = new FamilyDto(rs.getLong("familia_id"), rs.getString("familia_codigo"),
                rs.getString("familia_nombre"), rs.getString("familia_descripcion"),
                rs.getInt("familia_orden"));
        return new StandardDto(rs.getLong("id"), rs.getString("codigo"), rs.getString("titulo"),
                rs.getString("edicion"),
                DocumentType.valueOf(rs.getString("tipo")),
                AccessType.valueOf(rs.getString("tipo_acceso")),
                SourceStatus.valueOf(rs.getString("estado_fuente")),
                familia, rs.getString("enlace"), instante(rs.getTimestamp("verificado")),
                rs.getBoolean("activo"), rs.getString("audiencia"), rs.getString("proposito"),
                rs.getString("introduccion"), rs.getString("resumen"), rs.getString("cita"),
                rs.getInt("orden"), List.of());
    }

    private List<RelatedStandardDto> relaciones(long normaId) {
        return db.query("""
                select r.norma_origen_id, r.norma_destino_id, r.tipo, r.descripcion,
                       o.id as origen_id, o.codigo as origen_codigo, o.titulo as origen_titulo,
                       d.id as destino_id, d.codigo as destino_codigo, d.titulo as destino_titulo
                from relacion_norma r
                join norma o on o.id = r.norma_origen_id
                join norma d on d.id = r.norma_destino_id
                where r.norma_origen_id = ? or r.norma_destino_id = ?
                order by r.norma_origen_id, r.norma_destino_id
                """, (rs, n) -> {
            boolean saliente = rs.getLong("norma_origen_id") == normaId;
            RelationType tipo = RelationType.valueOf(rs.getString("tipo"));
            return new RelatedStandardDto(
                    saliente ? rs.getLong("destino_id") : rs.getLong("origen_id"),
                    saliente ? rs.getString("destino_codigo") : rs.getString("origen_codigo"),
                    saliente ? rs.getString("destino_titulo") : rs.getString("origen_titulo"),
                    saliente ? tipo.name() : tipo.inverse(),
                    rs.getString("descripcion"));
        }, normaId, normaId);
    }

    // --------------------------------------------------------------- apartados

    @Transactional(readOnly = true)
    public List<SectionDto> listarApartados(long normaId) {
        obtenerNorma(normaId);
        return db.query("""
                select id, norma_id, codigo, nombre, descripcion, orden, activo
                from apartado where norma_id = ? order by orden, id
                """, (rs, n) -> new SectionDto(rs.getLong("id"), rs.getLong("norma_id"),
                rs.getString("codigo"), rs.getString("nombre"), rs.getString("descripcion"),
                rs.getInt("orden"), rs.getBoolean("activo")), normaId);
    }

    @Transactional
    public SectionDto crearApartado(long normaId, SectionRequest request, Long actorId) {
        obtenerNorma(normaId);
        String codigo = normalizarCodigo(request.code());
        long id = conConflicto(() -> insertar("""
                insert into apartado (norma_id, codigo, nombre, descripcion, orden, activo)
                values (?, ?, ?, ?, ?, ?)
                """, normaId, codigo, request.name().trim(), texto(request.description()),
                request.sortOrder(), request.active() == null || request.active()));
        auditoria.registrar(actorId, "CREAR", "APARTADO", id,
                "Apartado " + codigo + " («" + request.name().trim() + "») creado.");
        return buscarApartado(id);
    }

    @Transactional
    public SectionDto actualizarApartado(long id, SectionRequest request, Long actorId) {
        buscarApartado(id);
        String codigo = normalizarCodigo(request.code());
        conConflicto(() -> db.update("""
                update apartado set codigo = ?, nombre = ?, descripcion = ?, orden = ?, activo = ?
                where id = ?
                """, codigo, request.name().trim(), texto(request.description()),
                request.sortOrder(), request.active() == null || request.active(), id));
        auditoria.registrar(actorId, "ACTUALIZAR", "APARTADO", id,
                "Apartado " + codigo + " («" + request.name().trim() + "») actualizado.");
        return buscarApartado(id);
    }

    @Transactional
    public void desactivarApartado(long id, Long actorId) {
        SectionDto apartado = buscarApartado(id);
        conConflicto(() -> db.update(
                "update apartado set activo = false where id = ?", id));
        auditoria.registrar(actorId, "DESACTIVAR", "APARTADO", id,
                "Apartado " + apartado.code() + " desactivado.");
    }

    private SectionDto buscarApartado(long id) {
        List<SectionDto> filas = db.query("""
                select id, norma_id, codigo, nombre, descripcion, orden, activo
                from apartado where id = ?
                """, (rs, n) -> new SectionDto(rs.getLong("id"), rs.getLong("norma_id"),
                rs.getString("codigo"), rs.getString("nombre"), rs.getString("descripcion"),
                rs.getInt("orden"), rs.getBoolean("activo")), id);
        return filas.stream().findFirst()
                .orElseThrow(() -> new AdminNotFoundException("apartado " + id));
    }

    // ------------------------------------------------------------------ ítems

    @Transactional(readOnly = true)
    public List<ItemDto> listarItems(long apartadoId) {
        buscarApartado(apartadoId);
        return db.query("""
                select id, apartado_id, codigo, enunciado, producto_esperado, rol_responsable,
                       orden, activo, proceso, actividad, tarea, evidencia_esperada,
                       fuente_documental, referencia_documental, fuente_url, estado_validacion
                from item_verificacion where apartado_id = ? order by orden, id
                """, this::mapearItem, apartadoId);
    }

    @Transactional
    public ItemDto crearItem(long apartadoId, ItemRequest request, Long actorId) {
        buscarApartado(apartadoId);
        String codigo = normalizarCodigo(request.code());
        String estado = validarEstadoItem(request.validationStatus());
        long id = conConflicto(() -> insertar("""
                insert into item_verificacion (apartado_id, codigo, enunciado, producto_esperado,
                    rol_responsable, orden, activo, proceso, actividad, tarea, evidencia_esperada,
                    fuente_documental, referencia_documental, fuente_url, estado_validacion)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, apartadoId, codigo, request.statement().trim(), texto(request.expectedEvidence()),
                textoNulo(request.responsibleRole()), request.sortOrder(),
                request.active() == null || request.active(), textoNulo(request.process()),
                textoNulo(request.activity()), textoNulo(request.task()), textoNulo(request.expectedEvidence()),
                textoNulo(request.sourceDocument()), textoNulo(request.sourceReference()),
                textoNulo(request.sourceUrl()), estado));
        auditoria.registrar(actorId, "CREAR", "ITEM", id,
                "Ítem " + codigo + " creado en el apartado " + apartadoId + ".");
        return buscarItem(id);
    }

    @Transactional
    public ItemDto actualizarItem(long id, ItemRequest request, Long actorId) {
        buscarItem(id);
        String codigo = normalizarCodigo(request.code());
        String estado = validarEstadoItem(request.validationStatus());
        conConflicto(() -> db.update("""
                update item_verificacion set codigo = ?, enunciado = ?, producto_esperado = ?,
                    rol_responsable = ?, orden = ?, activo = ?, proceso = ?, actividad = ?,
                    tarea = ?, evidencia_esperada = ?, fuente_documental = ?,
                    referencia_documental = ?, fuente_url = ?, estado_validacion = ?
                where id = ?
                """, codigo, request.statement().trim(), texto(request.expectedEvidence()),
                textoNulo(request.responsibleRole()), request.sortOrder(),
                request.active() == null || request.active(), textoNulo(request.process()),
                textoNulo(request.activity()), textoNulo(request.task()), textoNulo(request.expectedEvidence()),
                textoNulo(request.sourceDocument()), textoNulo(request.sourceReference()),
                textoNulo(request.sourceUrl()), estado, id));
        auditoria.registrar(actorId, "ACTUALIZAR", "ITEM", id,
                "Ítem " + codigo + " actualizado.");
        return buscarItem(id);
    }

    @Transactional
    public void desactivarItem(long id, Long actorId) {
        ItemDto item = buscarItem(id);
        conConflicto(() -> db.update(
                "update item_verificacion set activo = false where id = ?", id));
        auditoria.registrar(actorId, "DESACTIVAR", "ITEM", id,
                "Ítem " + item.code() + " desactivado.");
    }

    private ItemDto buscarItem(long id) {
        List<ItemDto> filas = db.query("""
                select id, apartado_id, codigo, enunciado, producto_esperado, rol_responsable,
                       orden, activo, proceso, actividad, tarea, evidencia_esperada,
                       fuente_documental, referencia_documental, fuente_url, estado_validacion
                from item_verificacion where id = ?
                """, this::mapearItem, id);
        return filas.stream().findFirst()
                .orElseThrow(() -> new AdminNotFoundException("ítem " + id));
    }

    private ItemDto mapearItem(java.sql.ResultSet rs, int fila) throws java.sql.SQLException {
        return new ItemDto(rs.getLong("id"), rs.getLong("apartado_id"), rs.getString("codigo"),
                rs.getString("enunciado"), rs.getString("producto_esperado"),
                rs.getString("rol_responsable"), rs.getInt("orden"), rs.getBoolean("activo"),
                rs.getString("proceso"), rs.getString("actividad"), rs.getString("tarea"),
                rs.getString("fuente_documental"), rs.getString("referencia_documental"),
                rs.getString("fuente_url"), rs.getString("estado_validacion"));
    }

    // --------------------------------------------------------------- auxiliares

    private long insertar(String sql, Object... parametros) {
        KeyHolder claves = new GeneratedKeyHolder();
        db.update(conexion -> {
            PreparedStatement sentencia = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < parametros.length; i++) {
                sentencia.setObject(i + 1, parametros[i]);
            }
            return sentencia;
        }, claves);
        // H2 puede devolver más de una columna generada; se elige el primer
        // valor numérico (la identidad) en lugar de exigir una única clave.
        Number clave = claves.getKeys() == null ? null : claves.getKeys().values().stream()
                .filter(Number.class::isInstance)
                .map(Number.class::cast)
                .findFirst()
                .orElse(null);
        if (clave == null) {
            throw new IllegalStateException("La base de datos no devolvió el identificador generado.");
        }
        return clave.longValue();
    }

    private <T> T conConflicto(java.util.function.Supplier<T> accion) {
        try {
            return accion.get();
        } catch (DataIntegrityViolationException ex) {
            throw new AdminConflictException(
                    "Ya existe un registro con el mismo código, orden o correo, "
                            + "o los datos violan una restricción.");
        }
    }

    private void conConflicto(Runnable accion) {
        try {
            accion.run();
        } catch (DataIntegrityViolationException ex) {
            throw new AdminConflictException(
                    "Ya existe un registro con el mismo código, orden o correo, "
                            + "o los datos violan una restricción.");
        }
    }

    private void validarPaginacion(int page, int size) {
        if (page < 0) {
            throw validacion("page", "La página debe ser mayor o igual a 0.");
        }
        if (size < 1 || size > 100) {
            throw validacion("size", "El tamaño de página debe estar entre 1 y 100.");
        }
    }

    private void validarVerificacion(StandardRequest request) {
        if (request.sourceStatus() != SourceStatus.PENDIENTE && request.sourceVerifiedAt() == null) {
            throw validacion("sourceVerifiedAt",
                    "La fecha de verificación es obligatoria cuando el estado no es PENDIENTE.");
        }
    }

    private String validarEstadoItem(String valor) {
        if (valor == null || valor.isBlank()) {
            return "PENDIENTE_VALIDACION";
        }
        String estado = valor.trim().toUpperCase(Locale.ROOT);
        if (!ESTADOS_ITEM.contains(estado)) {
            throw validacion("validationStatus",
                    "El estado debe ser PENDIENTE_VALIDACION, VALIDADO o DEMO_NO_NORMATIVO.");
        }
        return estado;
    }

    private AdminValidationException validacion(String field, String message) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("field", field);
        error.put("message", message);
        return new AdminValidationException("Los datos enviados no son válidos.", List.of(error));
    }

    private static String normalizarCodigo(String valor) {
        return valor.trim();
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.trim();
    }

    private static String textoNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private static Timestamp instante(Instant valor) {
        return valor == null ? null : Timestamp.from(valor);
    }

    private static Instant instante(Timestamp valor) {
        return valor == null ? null : valor.toInstant();
    }
}
