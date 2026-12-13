package ec.edu.espe.isoguia.evidence;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EvidenceService {
    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final String SELECT = "SELECT e.id,e.tipo,e.nombre_original,e.enlace,e.mime,e.tamano_bytes,e.descripcion,e.observacion,e.responsable_id,u.nombre responsable,e.creado_en,e.actualizado_en FROM evidencia e JOIN respuesta r ON r.id=e.respuesta_id LEFT JOIN usuario u ON u.id=e.responsable_id";
    private final JdbcTemplate db;
    private final Path storage;
    private final boolean databaseStorage;

    public EvidenceService(JdbcTemplate db, @Value("${app.evidence-storage-path:./runtime/evidence}") String storagePath,
            @Value("${app.evidence-storage-mode:filesystem}") String storageMode) {
        if (!java.util.Set.of("filesystem", "database").contains(storageMode))
            throw new IllegalArgumentException("Modo de almacenamiento de evidencia inválido");
        this.databaseStorage = "database".equals(storageMode);
        this.db = db;
        this.storage = Path.of(storagePath).toAbsolutePath().normalize();
    }

    public record Download(String filename, String mimeType, byte[] bytes) {}

    private EvidenceController.EvidenceRecord record(ResultSet r, int row) throws SQLException {
        Long responsibleId = r.getObject("responsable_id", Long.class);
        Long size = r.getObject("tamano_bytes", Long.class);
        return new EvidenceController.EvidenceRecord(r.getLong("id"), r.getString("tipo"),
                r.getString("nombre_original"), r.getString("enlace"), r.getString("mime"), size,
                r.getString("descripcion"), r.getString("observacion"), responsibleId,
                r.getString("responsable"), r.getObject("creado_en", OffsetDateTime.class).toString(),
                r.getObject("actualizado_en", OffsetDateTime.class).toString());
    }

    private long requireAnswer(long assessmentId, long itemId, AuthenticatedUser user, boolean write) {
        var rows = db.query("""
                SELECT e.evaluador_id,e.cerrada_en,r.id respuesta_id
                FROM evaluacion e JOIN respuesta r ON r.evaluacion_id=e.id
                WHERE e.id=? AND r.item_id=?
                """, (rs, n) -> new long[]{rs.getLong("evaluador_id"), rs.getTimestamp("cerrada_en") == null ? 0 : 1,
                rs.getLong("respuesta_id")}, assessmentId, itemId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Respuesta no encontrada");
        long[] answer = rows.get(0);
        if (user.getRol() != Rol.ADMINISTRADOR && answer[0] != user.getId())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puede acceder a esta evidencia");
        if (write && answer[1] != 0)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La evaluación está finalizada y es de solo lectura");
        return answer[2];
    }

    @Transactional(readOnly = true)
    public List<EvidenceController.EvidenceRecord> list(long assessmentId, long itemId, AuthenticatedUser user) {
        long responseId = requireAnswer(assessmentId, itemId, user, false);
        return db.query(SELECT + " WHERE e.respuesta_id=? ORDER BY e.creado_en,e.id", this::record, responseId);
    }

    @Transactional
    public EvidenceController.EvidenceRecord addLink(long assessmentId, long itemId, String url, String description,
            String observation, AuthenticatedUser user) {
        long responseId = requireAnswer(assessmentId, itemId, user, true);
        String link = validateLink(url);
        validateText(description, "La descripción", 1000);
        validateText(observation, "La observación", 10000, true);
        long id = insert(responseId, "ENLACE", null, null, link, "text/uri-list", null,
                description.strip(), stripNullable(observation), user.getId());
        return db.queryForObject(SELECT + " WHERE e.id=?", this::record, id);
    }

    @Transactional
    public EvidenceController.EvidenceRecord upload(long assessmentId, long itemId, MultipartFile file,
            String description, String observation, AuthenticatedUser user) {
        long responseId = requireAnswer(assessmentId, itemId, user, true);
        validateText(description, "La descripción", 1000);
        validateText(observation, "La observación", 10000, true);
        if (file == null || file.isEmpty() || file.getSize() > MAX_BYTES)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo debe tener entre 1 byte y 10 MiB");
        String name = safeFilename(file.getOriginalFilename());
        String extension = extension(name);
        String mime = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!allowedMime(extension, mime)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de archivo no permitido");
        byte[] bytes;
        try { bytes = file.getBytes(); }
        catch (IOException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo leer el archivo"); }
        if (bytes.length > MAX_BYTES || !contentMatches(mime, bytes))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El contenido no coincide con el tipo declarado");
        String storageKey = UUID.randomUUID().toString();
        if (databaseStorage) {
            long id = insert(responseId, "ARCHIVO", name, storageKey, null, mime, (long) bytes.length,
                    description.strip(), stripNullable(observation), user.getId());
            db.update("UPDATE evidencia SET contenido=? WHERE id=?", bytes, id);
            return db.queryForObject(SELECT + " WHERE e.id=?", this::record, id);
        }
        Path target = storage.resolve(storageKey).normalize();
        if (!target.startsWith(storage)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de almacenamiento inválida");
        try {
            Files.createDirectories(storage);
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException ex) { throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo almacenar la evidencia"); }
        try {
            long id = insert(responseId, "ARCHIVO", name, storageKey, null, mime, (long) bytes.length,
                    description.strip(), stripNullable(observation), user.getId());
            return db.queryForObject(SELECT + " WHERE e.id=?", this::record, id);
        } catch (RuntimeException ex) {
            try { Files.deleteIfExists(target); } catch (IOException ignored) { }
            throw ex;
        }
    }

    @Transactional
    public EvidenceController.EvidenceRecord update(long evidenceId, String description, String observation, AuthenticatedUser user) {
        EvidenceContext context = evidenceContext(evidenceId, user, true);
        validateText(description, "La descripción", 1000);
        validateText(observation, "La observación", 10000, true);
        db.update("UPDATE evidencia SET descripcion=?,observacion=?,actualizado_en=CURRENT_TIMESTAMP WHERE id=?",
                description.strip(), stripNullable(observation), evidenceId);
        return db.queryForObject(SELECT + " WHERE e.id=?", this::record, evidenceId);
    }

    @Transactional(readOnly = true)
    public Download download(long evidenceId, AuthenticatedUser user) {
        evidenceContext(evidenceId, user, false);
        var found = db.query("SELECT nombre_original,ruta,mime FROM evidencia WHERE id=? AND tipo='ARCHIVO'",
                (rs, n) -> new String[]{rs.getString("nombre_original"), rs.getString("ruta"), rs.getString("mime")}, evidenceId);
        if (found.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo de evidencia no encontrado");
        // Leer archivos persistidos en PostgreSQL incluso si cambia el modo de nuevas cargas.
        byte[] persisted = db.queryForObject("SELECT contenido FROM evidencia WHERE id=?", byte[].class, evidenceId);
        if (persisted != null) return new Download(found.get(0)[0], found.get(0)[2], persisted);
        Path target = storage.resolve(found.get(0)[1]).normalize();
        if (!target.startsWith(storage)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo de evidencia no encontrado");
        try { return new Download(found.get(0)[0], found.get(0)[2], Files.readAllBytes(target)); }
        catch (IOException ex) { throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Archivo de evidencia no encontrado"); }
    }

    @Transactional
    public void delete(long evidenceId, AuthenticatedUser user) {
        EvidenceContext context = evidenceContext(evidenceId, user, true);
        var found = db.query("SELECT ruta,tipo FROM evidencia WHERE id=?",
                (rs, n) -> new String[]{rs.getString("ruta"), rs.getString("tipo")}, evidenceId);
        db.update("DELETE FROM evidencia WHERE id=?", evidenceId);
        if ("ARCHIVO".equals(found.get(0)[1])) {
            Path target = storage.resolve(found.get(0)[0]).normalize();
            if (!target.startsWith(storage)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidencia no encontrada");
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override public void afterCommit() {
                            try { Files.deleteIfExists(target); }
                            catch (IOException ex) {
                                org.slf4j.LoggerFactory.getLogger(EvidenceService.class)
                                        .warn("No se pudo limpiar el archivo de evidencia eliminada", ex);
                            }
                        }
                    });
        }
    }

    private record EvidenceContext(long responseId, long evaluatorId, boolean finalized) {}

    private EvidenceContext evidenceContext(long evidenceId, AuthenticatedUser user, boolean write) {
        var rows = db.query("""
                SELECT ev.respuesta_id,a.evaluador_id,a.cerrada_en
                FROM evidencia ev JOIN respuesta r ON r.id=ev.respuesta_id
                JOIN evaluacion a ON a.id=r.evaluacion_id WHERE ev.id=?
                """, (rs,n) -> new EvidenceContext(rs.getLong("respuesta_id"),rs.getLong("evaluador_id"),
                rs.getObject("cerrada_en") != null), evidenceId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidencia no encontrada");
        EvidenceContext context = rows.get(0);
        if (user.getRol() != Rol.ADMINISTRADOR && context.evaluatorId() != user.getId())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puede acceder a esta evidencia");
        if (write && context.finalized())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La evaluación está finalizada y es de solo lectura");
        return context;
    }

    private long insert(long responseId, String type, String name, String key, String link, String mime, Long size,
            String description, String observation, long responsibleId) {
        String sql = "INSERT INTO evidencia(respuesta_id,tipo,nombre_original,ruta,enlace,mime,tamano_bytes,descripcion,observacion,responsable_id) VALUES (?,?,?,?,?,?,?,?,?,?)";
        KeyHolder keys = new GeneratedKeyHolder();
        db.update(connection -> {
            var statement = connection.prepareStatement(sql, new String[]{"id"});
            Object[] values = {responseId, type, name, key, link, mime, size, description, observation, responsibleId};
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            return statement;
        }, keys);
        Number id = keys.getKey();
        if (id == null) throw new IllegalStateException("La base no devolvió el identificador de la evidencia");
        return id.longValue();
    }

    private static void validateText(String value, String label, int max) { validateText(value, label, max, false); }
    private static void validateText(String value, String label, int max, boolean optional) {
        if (value == null || value.isBlank()) {
            if (optional) return;
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " es obligatoria");
        }
        if (value.length() > max) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " excede " + max + " caracteres");
    }

    private static String stripNullable(String value) { return value == null || value.isBlank() ? null : value.strip(); }

    static String validateLink(String value) {
        try {
            URI uri = URI.create(value == null ? "" : value.strip()).parseServerAuthority();
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || uri.getUserInfo() != null
                    || uri.getPort() != -1 && uri.getPort() != 443 || host.equalsIgnoreCase("localhost")
                    || host.endsWith(".localhost") || host.endsWith(".local") || !host.contains("."))
                throw new IllegalArgumentException();
            if (isIpLiteral(host)) {
                InetAddress address = InetAddress.getByName(host);
                if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                        || address.isSiteLocalAddress() || address.isMulticastAddress()) throw new IllegalArgumentException();
            }
            String normalized = uri.toASCIIString();
            if (normalized.length() > 1000) throw new IllegalArgumentException();
            return normalized;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use una URL HTTPS pública sin credenciales ni dirección local");
        }
    }

    private static boolean isIpLiteral(String host) { return host.indexOf(':') >= 0 || host.matches("[0-9.]+"); }

    private static String safeFilename(String original) {
        String name = original == null ? "" : original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^\\p{L}\\p{N}._ -]", "_").strip();
        if (name.isBlank() || name.length() > 180 || name.equals(".") || name.equals(".."))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nombre de archivo inválido");
        return name;
    }

    private static String extension(String name) { int dot = name.lastIndexOf('.'); return dot < 0 ? "" : name.substring(dot).toLowerCase(Locale.ROOT); }

    private static boolean allowedMime(String ext, String mime) {
        return switch (ext) {
            case ".pdf" -> mime.equals("application/pdf");
            case ".png" -> mime.equals("image/png");
            case ".jpg", ".jpeg" -> mime.equals("image/jpeg");
            case ".txt" -> mime.equals("text/plain");
            case ".csv" -> mime.equals("text/csv");
            default -> false;
        };
    }

    static boolean contentMatches(String mime, byte[] bytes) {
        if (mime.equals("application/pdf")) return bytes.length >= 5 && new String(bytes, 0, 5, java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-");
        if (mime.equals("image/png")) return bytes.length >= 8 && (bytes[0]&255)==137 && bytes[1]==80 && bytes[2]==78 && bytes[3]==71;
        if (mime.equals("image/jpeg")) return bytes.length >= 3 && (bytes[0]&255)==255 && (bytes[1]&255)==216 && (bytes[2]&255)==255;
        if (mime.equals("text/plain") || mime.equals("text/csv")) {
            for (byte b : bytes) {
                int value = b & 0xFF;
                if (value == 0 || value < 9 || (value > 13 && value < 32)) return false;
            }
            return true;
        }
        return false;
    }
}
