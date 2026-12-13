package ec.edu.espe.isoguia.admin;

import ec.edu.espe.isoguia.admin.AdminDtos.AuditDto;
import java.sql.Timestamp;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** Bitácora básica de cambios administrativos (RF-15, auditoría). */
@Service
public class AdminAuditService {

    private static final int MAX_LIMIT = 200;

    private final JdbcTemplate db;

    public AdminAuditService(JdbcTemplate db) {
        this.db = db;
    }

    public void registrar(Long actorId, String accion, String recurso, Long recursoId, String resumen) {
        db.update("""
                insert into administracion_auditoria (actor_id, accion, recurso, recurso_id, resumen)
                values (?, ?, ?, ?, ?)
                """, actorId, accion, recurso, recursoId, truncar(resumen));
    }

    public List<AuditDto> listar(int limite) {
        int filas = Math.max(1, Math.min(limite, MAX_LIMIT));
        return db.query("""
                select a.id, a.actor_id, u.nombre as actor_nombre, a.accion, a.recurso,
                       a.recurso_id, a.resumen, a.creado_en
                from administracion_auditoria a
                left join usuario u on u.id = a.actor_id
                order by a.creado_en desc, a.id desc
                limit ?
                """, (rs, n) -> new AuditDto(
                rs.getLong("id"),
                rs.getLong("actor_id"),
                rs.getString("actor_nombre"),
                rs.getString("accion"),
                rs.getString("recurso"),
                rs.getObject("recurso_id", Long.class),
                rs.getString("resumen"),
                instante(rs.getTimestamp("creado_en"))), filas);
    }

    private static String truncar(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.length() <= 500 ? valor : valor.substring(0, 500);
    }

    private static java.time.Instant instante(Timestamp valor) {
        return valor == null ? null : valor.toInstant();
    }
}
