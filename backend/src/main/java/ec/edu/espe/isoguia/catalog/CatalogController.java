package ec.edu.espe.isoguia.catalog;

import java.time.OffsetDateTime;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {
    private final JdbcTemplate db;
    public CatalogController(JdbcTemplate db) { this.db = db; }
    public record Family(long id, String code, String name, String description, int sortOrder) {}
    public record FamilyRef(long id, String code, String name) {}
    public record Standard(long id, String code, String title, String edition, String documentType,
            String accessType, String sourceStatus, FamilyRef family, String officialUrl,
            OffsetDateTime sourceVerifiedAt, boolean active) {}
    public record MapStandard(long id, String code, String title, String edition, String documentType,
            String accessType, String sourceStatus) {}
    public record MapFamily(Family family, List<MapStandard> standards) {}
    public record Relation(long fromStandardId, long toStandardId, String relationType) {}
    public record CatalogMap(List<MapFamily> families, List<Relation> relations) {}
    public record Page(List<Standard> content, int page, int size, long totalElements, long totalPages) {}
    public record ChecklistItem(long id, String code, String statement, String expectedProduct, String responsibleRole,
            int order, String process, String activity, String task, String expectedEvidence, String sourceDocument,
            String sourceReference, String sourceUrl, String validationStatus) {}
    public record ChecklistSection(long id, String code, String name, int order, List<ChecklistItem> items) {}
    private static final String BASE = " FROM norma n JOIN familia f ON f.id=n.familia_id WHERE n.activo=TRUE";
    private static final String SELECT = "SELECT n.id,n.codigo,n.titulo,n.edicion,n.tipo,n.tipo_acceso,n.estado_fuente,n.enlace_oficial,n.fuente_verificada_en,n.activo,f.id AS fid,f.codigo AS fcode,f.nombre AS fname";

    private static String fold(String column) {
        String expression = "LOWER(" + column + ")";
        String accents = "áéíóúüñàèìòùâêîôûäëïöç";
        String plain =   "aeiouunaeiouaeiouaeioc";
        for (int i = 0; i < accents.length(); i++)
            expression = "REPLACE(" + expression + ", '" + accents.charAt(i) + "', '" + plain.charAt(i) + "')";
        return expression;
    }
    @GetMapping("/families")
    public List<Family> families() {
        return db.query("SELECT f.id,f.codigo,f.nombre,f.descripcion,COALESCE(f.orden,0) AS orden FROM familia f ORDER BY COALESCE(f.orden,0),f.nombre,f.id",
                (r, n) -> new Family(r.getLong("id"), r.getString("codigo"), r.getString("nombre"), r.getString("descripcion"), r.getInt("orden")));
    }
    private List<Standard> queryStandards(String sql, Object... args) {
        return db.query(sql, (r, n) -> new Standard(r.getLong("id"), r.getString("codigo"), r.getString("titulo"),
            r.getString("edicion"), r.getString("tipo"), r.getString("tipo_acceso"), r.getString("estado_fuente"),
            new FamilyRef(r.getLong("fid"), r.getString("fcode"), r.getString("fname")), r.getString("enlace_oficial"),
            r.getObject("fuente_verificada_en", OffsetDateTime.class), r.getBoolean("activo")), args);
    }
    @GetMapping("/standards")
    public Page standards(@RequestParam(required=false) String q, @RequestParam(required=false) Long familyId,
            @RequestParam(required=false) String documentType, @RequestParam(required=false) String accessType,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size,
            @RequestParam(defaultValue="code,asc") String sort) {
        if (page < 0 || size < 1 || size > 100 || (q != null && q.length() > 120)
                || (documentType != null && !Set.of("VISION_GENERAL", "PERFIL", "EVALUACION_CERTIFICACION", "GUIA").contains(documentType))
                || (accessType != null && !Set.of("GRATUITO", "PAGO", "INSTITUCIONAL", "VERIFICAR").contains(accessType))) throw new IllegalArgumentException("Parámetros de catálogo inválidos");
        String[] order = sort.split(",", -1);
        Map<String,String> fields = Map.of("id", "n.id", "code", "n.codigo", "title", "n.titulo", "edition", "n.edicion", "documentType", "n.tipo", "accessType", "n.tipo_acceso", "sourceStatus", "n.estado_fuente");
        if (order.length != 2 || !fields.containsKey(order[0]) || !(order[1].equals("asc") || order[1].equals("desc"))) throw new IllegalArgumentException("Orden inválido");
        StringBuilder where = new StringBuilder(BASE);
        List<Object> params = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            where.append(" AND (" + fold("n.codigo") + " LIKE ? ESCAPE '!' OR " + fold("n.titulo") + " LIKE ? ESCAPE '!' OR " + fold("n.proposito") + " LIKE ? ESCAPE '!' OR " + fold("n.introduccion") + " LIKE ? ESCAPE '!')");
            String search = "%" + Normalizer.normalize(q.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}+", "").replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
            for (int i=0;i<4;i++) params.add(search);
        }
        if (familyId != null) { where.append(" AND f.id=?"); params.add(familyId); }
        if (documentType != null) { where.append(" AND n.tipo=?"); params.add(documentType); }
        if (accessType != null) { where.append(" AND n.tipo_acceso=?"); params.add(accessType); }
        long total = db.queryForObject("SELECT COUNT(*)" + where, Long.class, params.toArray());
        params.add(size); params.add((long) page * size);
        List<Standard> content = queryStandards(SELECT + where + " ORDER BY " + fields.get(order[0]) + " " + order[1] + ", n.id ASC LIMIT ? OFFSET ?", params.toArray());
        return new Page(content, page, size, total, (total + size - 1) / size);
    }
    @GetMapping("/catalog/map")
    public CatalogMap map() {
        List<Standard> standards = queryStandards(SELECT + BASE + " ORDER BY n.codigo,n.id");
        List<MapFamily> groups = families().stream().map(f -> new MapFamily(f, standards.stream()
                .filter(s -> s.family().id() == f.id()).map(s -> new MapStandard(s.id(),s.code(),s.title(),s.edition(),s.documentType(),s.accessType(),s.sourceStatus())).toList())).toList();
        List<Relation> relations = db.query("SELECT r.norma_origen_id,r.norma_destino_id,r.tipo FROM relacion_norma r JOIN norma a ON a.id=r.norma_origen_id JOIN familia fa ON fa.id=a.familia_id JOIN norma b ON b.id=r.norma_destino_id JOIN familia fb ON fb.id=b.familia_id WHERE a.activo=TRUE AND b.activo=TRUE ORDER BY r.norma_origen_id,r.norma_destino_id", (r,n) -> new Relation(r.getLong(1),r.getLong(2),r.getString(3)));
        return new CatalogMap(groups, relations);
    }
    @GetMapping("/standards/{standardId}/checklist")
    public List<ChecklistSection> checklist(@PathVariable long standardId) {
        if (db.queryForObject("SELECT COUNT(*) FROM norma WHERE id=? AND activo=TRUE", Integer.class, standardId) == 0)
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Norma no encontrada");
        List<ChecklistSection> sections = db.query("SELECT id,codigo,nombre,orden FROM apartado WHERE norma_id=? AND activo=TRUE ORDER BY orden,id",
                (r,n) -> new ChecklistSection(r.getLong("id"),r.getString("codigo"),r.getString("nombre"),r.getInt("orden"),new ArrayList<>()), standardId);
        for (int i=0;i<sections.size();i++) {
            ChecklistSection section=sections.get(i);
            List<ChecklistItem> items=db.query("SELECT id,codigo,enunciado,producto_esperado,rol_responsable,orden,proceso,actividad,tarea,evidencia_esperada,fuente_documental,referencia_documental,fuente_url,estado_validacion FROM item_verificacion WHERE apartado_id=? AND activo=TRUE ORDER BY orden,id",
                    (r,n)->new ChecklistItem(r.getLong("id"),r.getString("codigo"),r.getString("enunciado"),
                            r.getString("producto_esperado"),r.getString("rol_responsable"),r.getInt("orden"),
                            r.getString("proceso"),r.getString("actividad"),r.getString("tarea"),
                            r.getString("evidencia_esperada"),r.getString("fuente_documental"),
                            r.getString("referencia_documental"),r.getString("fuente_url"),r.getString("estado_validacion")), section.id());
            sections.set(i,new ChecklistSection(section.id(),section.code(),section.name(),section.order(),items));
        }
        return sections;
    }
    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail badRequest(IllegalArgumentException e) { return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage()); }
}
