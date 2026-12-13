package ec.edu.espe.isoguia.admin;

import ec.edu.espe.isoguia.admin.AdminDtos.UserCreateRequest;
import ec.edu.espe.isoguia.admin.AdminDtos.UserDto;
import ec.edu.espe.isoguia.admin.AdminDtos.UserPageDto;
import ec.edu.espe.isoguia.admin.AdminDtos.UserUpdateRequest;
import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gestión de usuarios y roles desde administración (RF-15 / M7). */
@Service
public class AdminUserService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate db;
    private final AdminAuditService auditoria;

    public AdminUserService(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
                            JdbcTemplate db, AdminAuditService auditoria) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.db = db;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public UserPageDto listar(String q, Rol rol, Boolean activo, int page, int size) {
        validarPaginacion(page, size);
        StringBuilder where = new StringBuilder(" where 1 = 1");
        List<Object> params = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            if (q.length() > 120) {
                throw validacion("q", "La búsqueda no puede superar los 120 caracteres.");
            }
            String patron = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
            where.append(" and (lower(nombre) like ? or lower(correo) like ?)");
            params.add(patron);
            params.add(patron);
        }
        if (rol != null) {
            where.append(" and rol = ?");
            params.add(rol.name());
        }
        if (activo != null) {
            where.append(" and activo = ?");
            params.add(activo);
        }
        Long total = db.queryForObject("select count(*) from usuario" + where,
                Long.class, params.toArray());
        List<Object> pagina = new ArrayList<>(params);
        pagina.add(size);
        pagina.add((long) page * size);
        List<UserDto> contenido = db.query("""
                select id, nombre, correo, rol, activo, ultimo_acceso, creado_en
                from usuario %s order by id limit ? offset ?
                """.formatted(where), this::mapearFila, pagina.toArray());
        long elementos = total == null ? 0 : total;
        int paginas = (int) ((elementos + size - 1) / size);
        return new UserPageDto(contenido, page, size, elementos, paginas);
    }

    @Transactional(readOnly = true)
    public UserDto obtener(long id) {
        return mapear(buscar(id));
    }

    @Transactional
    public UserDto crear(UserCreateRequest request, Long actorId) {
        String correo = normalizarCorreo(request.email());
        if (usuarios.existePorCorreoNormalizado(correo)) {
            throw new AdminConflictException("Ya existe un usuario con ese correo.");
        }
        validarPassword(request.password(), "password");
        Usuario usuario = new Usuario(request.fullName().trim(), correo,
                passwordEncoder.encode(request.password()), request.role(), true);
        try {
            usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            throw new AdminConflictException("Ya existe un usuario con ese correo.");
        }
        auditoria.registrar(actorId, "CREAR", "USUARIO", usuario.getId(),
                "Usuario " + correo + " («" + usuario.getNombre() + "») creado con rol "
                        + usuario.getRol().name() + ".");
        return mapear(usuario);
    }

    @Transactional
    public UserDto actualizar(long id, UserUpdateRequest request, Long actorId) {
        Usuario usuario = buscar(id);
        String correo = normalizarCorreo(request.email());
        if (usuarios.existePorCorreoNormalizadoYIdDistinto(correo, id)) {
            throw new AdminConflictException("Ya existe otro usuario con ese correo.");
        }
        Rol nuevoRol = request.role();
        boolean nuevoActivo = request.active() == null ? usuario.isActivo() : request.active();
        validarProteccion(usuario, nuevoRol, nuevoActivo, actorId);

        boolean cambiaPassword = request.newPassword() != null && !request.newPassword().isBlank();
        if (cambiaPassword) {
            validarPassword(request.newPassword(), "newPassword");
        }
        usuario.setNombre(request.fullName().trim());
        usuario.setCorreo(correo);
        usuario.setRol(nuevoRol);
        usuario.setActivo(nuevoActivo);
        if (cambiaPassword) {
            usuario.setContrasenaHash(passwordEncoder.encode(request.newPassword()));
        }
        try {
            usuarios.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            throw new AdminConflictException("Ya existe otro usuario con ese correo.");
        }
        auditoria.registrar(actorId, "ACTUALIZAR", "USUARIO", id,
                "Usuario " + correo + " actualizado: rol " + nuevoRol.name()
                        + ", activo=" + nuevoActivo
                        + (cambiaPassword ? ", contraseña restablecida." : "."));
        return mapear(usuario);
    }

    @Transactional
    public UserDto cambiarEstado(long id, boolean activo, Long actorId) {
        Usuario usuario = buscar(id);
        validarProteccion(usuario, usuario.getRol(), activo, actorId);
        usuario.setActivo(activo);
        usuarios.saveAndFlush(usuario);
        auditoria.registrar(actorId, activo ? "ACTUALIZAR" : "DESACTIVAR", "USUARIO", id,
                "Usuario " + usuario.getCorreo() + (activo ? " reactivado." : " desactivado."));
        return mapear(usuario);
    }

    @Transactional
    public void desactivar(long id, Long actorId) {
        cambiarEstado(id, false, actorId);
    }

    private Usuario buscar(long id) {
        return usuarios.findById(id)
                .orElseThrow(() -> new AdminNotFoundException("usuario " + id));
    }

    private void validarProteccion(Usuario actual, Rol nuevoRol, boolean nuevoActivo, Long actorId) {
        if (actual.getId().equals(actorId)
                && (nuevoRol != Rol.ADMINISTRADOR || !nuevoActivo)) {
            String mensaje = "No puede quitarse a sí mismo el rol de administrador "
                    + "ni desactivar su cuenta.";
            throw new AdminValidationException(mensaje, List.of(error("active", mensaje)));
        }
        boolean dejaDeSerAdminActivo = actual.getRol() == Rol.ADMINISTRADOR
                && actual.isActivo()
                && (nuevoRol != Rol.ADMINISTRADOR || !nuevoActivo);
        if (dejaDeSerAdminActivo
                && usuarios.countByRolAndActivoTrue(Rol.ADMINISTRADOR) <= 1) {
            throw new AdminConflictException(
                    "Debe existir al menos un administrador activo; no se puede degradar "
                            + "o desactivar al último.");
        }
    }

    private void validarPassword(String password, String campo) {
        if (password == null || password.isBlank()) {
            throw validacion(campo, "La contraseña es obligatoria.");
        }
        if (password.length() < 12) {
            throw validacion(campo, "La contraseña debe tener al menos 12 caracteres.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw validacion(campo, "La contraseña no puede superar 72 bytes en UTF-8.");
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

    private UserDto mapear(Usuario usuario) {
        return new UserDto(usuario.getId(), usuario.getNombre(), usuario.getCorreo(),
                usuario.getRol(), usuario.isActivo(), usuario.getUltimoAcceso(), usuario.getCreadoEn());
    }

    private UserDto mapearFila(java.sql.ResultSet rs, int fila) throws java.sql.SQLException {
        return new UserDto(rs.getLong("id"), rs.getString("nombre"), rs.getString("correo"),
                Rol.valueOf(rs.getString("rol")), rs.getBoolean("activo"),
                instante(rs.getTimestamp("ultimo_acceso")), instante(rs.getTimestamp("creado_en")));
    }

    private static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    private AdminValidationException validacion(String field, String message) {
        return new AdminValidationException("Los datos enviados no son válidos.",
                List.of(error(field, message)));
    }

    private Map<String, Object> error(String field, String message) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("field", field);
        error.put("message", message);
        return error;
    }

    private static Instant instante(Timestamp valor) {
        return valor == null ? null : valor.toInstant();
    }
}
