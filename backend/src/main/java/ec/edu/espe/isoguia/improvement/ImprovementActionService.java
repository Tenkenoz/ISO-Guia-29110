package ec.edu.espe.isoguia.improvement;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import ec.edu.espe.isoguia.reporting.FechasEcuador;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ImprovementActionService {
    private static final String SELECT = """
            SELECT a.id,r.item_id,a.descripcion,a.hallazgo,a.prioridad,a.estado,a.responsable_id,u.nombre responsable,
                   a.fecha_identificacion,a.fecha_objetivo,a.observaciones,a.actualizado_en
            FROM accion_mejora a JOIN respuesta r ON r.id=a.respuesta_id
            JOIN usuario u ON u.id=a.responsable_id
            """;
    private final JdbcTemplate db;

    public ImprovementActionService(JdbcTemplate db) { this.db = db; }

    private long responseId(long assessmentId, long itemId, AuthenticatedUser user, boolean write) {
        var rows = db.query("""
                SELECT e.evaluador_id,e.cerrada_en,r.id,r.valor
                FROM evaluacion e JOIN respuesta r ON r.evaluacion_id=e.id
                WHERE e.id=? AND r.item_id=?
                """, (rs, n) -> new Object[]{rs.getLong("evaluador_id"), rs.getObject("cerrada_en"),
                rs.getLong("id"), rs.getString("valor")}, assessmentId, itemId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Brecha no encontrada");
        Object[] row = rows.get(0);
        if (user.getRol() != Rol.ADMINISTRADOR && ((Long) row[0]).longValue() != user.getId().longValue())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puede acceder a esta brecha");
        if (write && !Set.of("P", "NC").contains(row[3]))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solo las respuestas P o NC originan brechas");
        if (write && row[1] != null)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La evaluación está finalizada y es de solo lectura");
        return (Long) row[2];
    }

    @Transactional(readOnly = true)
    public ImprovementActionController.ActionRecord get(long assessmentId, long itemId, AuthenticatedUser user) {
        long response = responseId(assessmentId, itemId, user, false);
        return db.query(SELECT + " WHERE a.respuesta_id=?", this::record, response).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La brecha todavía no tiene una acción"));
    }

    @Transactional
    public ImprovementActionController.ActionRecord save(long assessmentId, long itemId,
            ImprovementActionController.ActionRequest body, AuthenticatedUser user) {
        long response = responseId(assessmentId, itemId, user, true);
        validate(body);
        long responsible = body.responsibleId() == null ? user.getId() : body.responsibleId();
        if (db.queryForObject("SELECT COUNT(*) FROM usuario WHERE id=? AND activo=TRUE", Integer.class, responsible) == 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El responsable no existe o está inactivo");
        List<Long> ids = db.query("SELECT id FROM accion_mejora WHERE respuesta_id=?", (rs, n) -> rs.getLong(1), response);
        long id;
        String event;
        String status = body.status();
        if (ids.isEmpty()) {
            if (body.dueDate() != null && body.dueDate().isBefore(LocalDate.now(FechasEcuador.ZONA)))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha objetivo no puede ser anterior a hoy");
            if (status == null) status = "ABIERTA";
            id = insert(response, body, responsible);
            event = "CREADA";
        } else {
            id = ids.get(0);
            if (status == null) status = db.queryForObject("SELECT estado FROM accion_mejora WHERE id=?", String.class, id);
            LocalDate identified = db.queryForObject("SELECT fecha_identificacion FROM accion_mejora WHERE id=?", LocalDate.class, id);
            if (body.dueDate() != null && body.dueDate().isBefore(identified))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha objetivo no puede preceder la identificación");
            db.update("""
                    UPDATE accion_mejora SET descripcion=?,hallazgo=?,prioridad=?,estado=?,responsable_id=?,
                           fecha_objetivo=?,observaciones=?,actualizado_en=CURRENT_TIMESTAMP WHERE id=?
                    """, body.description().strip(), body.finding().strip(), body.priority(),
                    status, responsible, body.dueDate(),
                    strip(body.observation()), id);
            event = "ACTUALIZADA";
        }
        String detail = "Hallazgo: " + body.finding().strip() + "; acción: " + body.description().strip()
                + "; estado: " + status
                + "; prioridad: " + body.priority() + "; responsable: " + responsible
                + (body.dueDate() == null ? "" : "; fecha objetivo: " + body.dueDate());
        db.update("INSERT INTO accion_mejora_historial(accion_id,usuario_id,evento,detalle) VALUES (?,?,?,?)",
                id, user.getId(), event, detail);
        return db.queryForObject(SELECT + " WHERE a.id=?", this::record, id);
    }

    @Transactional(readOnly = true)
    public List<ImprovementActionController.HistoryRecord> history(long assessmentId, long itemId, AuthenticatedUser user) {
        long response = responseId(assessmentId, itemId, user, false);
        return db.query("""
                SELECT h.id,h.accion_id,h.usuario_id,u.nombre,h.evento,h.detalle,h.creado_en
                FROM accion_mejora_historial h JOIN accion_mejora a ON a.id=h.accion_id
                JOIN usuario u ON u.id=h.usuario_id WHERE a.respuesta_id=? ORDER BY h.creado_en,h.id
                """, (rs, n) -> new ImprovementActionController.HistoryRecord(rs.getLong("id"),rs.getLong("accion_id"),
                rs.getLong("usuario_id"),rs.getString("nombre"),rs.getString("evento"),rs.getString("detalle"),
                rs.getObject("creado_en",OffsetDateTime.class)), response);
    }

    private ImprovementActionController.ActionRecord record(ResultSet r, int row) throws SQLException {
        return new ImprovementActionController.ActionRecord(r.getLong("id"),r.getLong("item_id"),r.getString("descripcion"),
                r.getString("hallazgo"),r.getString("prioridad"),r.getString("estado"),r.getLong("responsable_id"),
                r.getString("responsable"),r.getObject("fecha_identificacion",LocalDate.class),
                r.getObject("fecha_objetivo",LocalDate.class),r.getString("observaciones"),
                r.getObject("actualizado_en",OffsetDateTime.class));
    }

    private long insert(long response, ImprovementActionController.ActionRequest body, long responsible) {
        String sql = "INSERT INTO accion_mejora(respuesta_id,descripcion,hallazgo,prioridad,estado,responsable_id,fecha_identificacion,fecha_objetivo,observaciones) VALUES (?,?,?,?,?,?,?,?,?)";
        KeyHolder keys = new GeneratedKeyHolder();
        db.update(connection -> {
            var statement = connection.prepareStatement(sql, new String[]{"id"});
            Object[] values = {response, body.description().strip(), body.finding().strip(), body.priority(),
                    body.status() == null ? "ABIERTA" : body.status(), responsible,
                    LocalDate.now(FechasEcuador.ZONA), body.dueDate(), strip(body.observation())};
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            return statement;
        }, keys);
        Number id = keys.getKey();
        if (id == null) throw new IllegalStateException("La base no devolvió el identificador de la acción");
        return id.longValue();
    }

    private static void validate(ImprovementActionController.ActionRequest body) {
        if (body == null || body.description() == null || body.description().isBlank() || body.description().length() > 4000
                || body.finding() == null || body.finding().isBlank() || body.finding().length() > 4000
                || body.observation() != null && body.observation().length() > 10000
                || body.priority() == null || !Set.of("BAJA","MEDIA","ALTA","CRITICA").contains(body.priority())
                || body.status() != null && !Set.of("ABIERTA","EN_CURSO","CERRADA","CANCELADA").contains(body.status()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Revise descripción, hallazgo, prioridad, estado y observación");
    }

    private static String strip(String value) { return value == null || value.isBlank() ? null : value.strip(); }
}
