package ec.edu.espe.isoguia.reporting;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Historial y comparación de evaluaciones (RF-14).
 *
 * <p>Una evaluación finalizada muestra el resultado congelado al finalizar; una en curso, el
 * cálculo sobre el checklist activo. Así, cambiar el checklist no altera resultados ya cerrados.
 */
@Service
public class HistoryService {
    private final JdbcTemplate db;
    private final ReportingService reporting;

    public HistoryService(JdbcTemplate db, ReportingService reporting) {
        this.db = db;
        this.reporting = reporting;
    }

    public record HistoryEntry(long id, ReportingDtos.OrganizationRef organization, ReportingDtos.StandardRef standard,
            long evaluatorId, String evaluatorName, OffsetDateTime startedAt, OffsetDateTime finalizedAt,
            String status, boolean frozen, Double percentage, ComplianceState state, ReportingDtos.Counts counts,
            List<Reopening> reopenings) {}

    /** Reapertura auditada: quién, cuándo, por qué y el resultado congelado que tenía antes. */
    public record Reopening(OffsetDateTime reopenedAt, long reopenedById, String reopenedByName, String reason,
            OffsetDateTime previousFinalizedAt, Double previousPercentage, ComplianceState previousState) {}

    public record Comparison(HistoryEntry base, HistoryEntry target, Double percentageDifference,
            boolean stateChanged, String trend) {}

    private record Row(long id, long organizationId, String organizationName, long standardId, String standardCode,
            String standardTitle, long evaluatorId, String evaluatorName, OffsetDateTime startedAt,
            OffsetDateTime finalizedAt) {}

    private static final String SELECT = """
            SELECT e.id,e.organizacion_id,o.nombre organizacion,e.norma_id,n.codigo,n.titulo,
                   e.evaluador_id,u.nombre evaluador,e.iniciada_en,e.cerrada_en
            FROM evaluacion e
            JOIN organizacion o ON o.id=e.organizacion_id
            JOIN norma n ON n.id=e.norma_id
            JOIN usuario u ON u.id=e.evaluador_id
            WHERE 1=1""";

    private static Row row(java.sql.ResultSet r, int n) throws java.sql.SQLException {
        return new Row(r.getLong("id"), r.getLong("organizacion_id"), r.getString("organizacion"), r.getLong("norma_id"),
                r.getString("codigo"), r.getString("titulo"), r.getLong("evaluador_id"), r.getString("evaluador"),
                r.getObject("iniciada_en", OffsetDateTime.class), r.getObject("cerrada_en", OffsetDateTime.class));
    }

    /** El administrador y el consultor ven todo el historial; el evaluador, solo sus evaluaciones. */
    private static boolean seesAll(AuthenticatedUser user) {
        return user.getRol() == Rol.ADMINISTRADOR || user.getRol() == Rol.CONSULTOR;
    }

    private HistoryEntry entry(Row r) {
        ReportingDtos.MetricsResponse metrics = reporting.result(r.id(), r.standardId());
        boolean finalized = r.finalizedAt() != null;
        boolean frozen = finalized && reporting.snapshot(r.id()) != null;
        return new HistoryEntry(r.id(), new ReportingDtos.OrganizationRef(r.organizationId(), r.organizationName()),
                new ReportingDtos.StandardRef(r.standardId(), r.standardCode(), r.standardTitle()),
                r.evaluatorId(), r.evaluatorName(), r.startedAt(), r.finalizedAt(),
                finalized ? "FINALIZADA" : "EN_PROGRESO", frozen, metrics.percentage(), metrics.state(),
                metrics.counts(), reopenings(r.id()));
    }

    private List<Reopening> reopenings(long assessmentId) {
        return db.query("""
                SELECT ra.reabierta_en,ra.reabierta_por,u.nombre,ra.motivo,ra.cerrada_en_anterior,
                       ra.porcentaje_anterior,ra.estado_anterior
                FROM evaluacion_reapertura ra JOIN usuario u ON u.id=ra.reabierta_por
                WHERE ra.evaluacion_id=? ORDER BY ra.reabierta_en,ra.id
                """, (rs, n) -> new Reopening(rs.getObject("reabierta_en", OffsetDateTime.class),
                        rs.getLong("reabierta_por"), rs.getString("nombre"), rs.getString("motivo"),
                        rs.getObject("cerrada_en_anterior", OffsetDateTime.class),
                        rs.getBigDecimal("porcentaje_anterior") == null ? null
                                : rs.getBigDecimal("porcentaje_anterior").doubleValue(),
                        rs.getString("estado_anterior") == null ? null
                                : ReportingService.estadoDesdeBase(rs.getString("estado_anterior"))),
                assessmentId);
    }

    /**
     * Lista evaluaciones de la más reciente a la más antigua. {@code from} y {@code to} son días en
     * hora de Ecuador e incluyen ambos extremos.
     */
    @Transactional(readOnly = true)
    public List<HistoryEntry> history(Long organizationId, Long standardId, String status, LocalDate from,
            LocalDate to, AuthenticatedUser user) {
        if (from != null && to != null && from.isAfter(to))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha inicial no puede ser posterior a la final");
        if (status != null && !List.of("EN_PROGRESO", "FINALIZADA").contains(status))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status debe ser EN_PROGRESO o FINALIZADA");
        StringBuilder sql = new StringBuilder(SELECT);
        List<Object> params = new ArrayList<>();
        if (organizationId != null) { sql.append(" AND e.organizacion_id=?"); params.add(organizationId); }
        if (standardId != null) { sql.append(" AND e.norma_id=?"); params.add(standardId); }
        if (!seesAll(user)) { sql.append(" AND e.evaluador_id=?"); params.add(user.getId()); }
        if (from != null) {
            sql.append(" AND e.iniciada_en>=?");
            params.add(FechasEcuador.inicioDelDia(from).atOffset(ZoneOffset.UTC));
        }
        if (to != null) {
            sql.append(" AND e.iniciada_en<?");
            params.add(FechasEcuador.inicioDelDia(to.plusDays(1)).atOffset(ZoneOffset.UTC));
        }
        if ("EN_PROGRESO".equals(status)) sql.append(" AND e.cerrada_en IS NULL");
        if ("FINALIZADA".equals(status)) sql.append(" AND e.cerrada_en IS NOT NULL");
        sql.append(" ORDER BY e.iniciada_en DESC,e.id DESC LIMIT 200");
        return db.query(sql.toString(), HistoryService::row, params.toArray()).stream().map(this::entry).toList();
    }

    /**
     * Compara dos evaluaciones de la misma organización y norma (criterio de aceptación de RF-14):
     * diferencia de porcentaje en puntos (destino − base) y cambio de estado.
     */
    @Transactional(readOnly = true)
    public Comparison compare(long baseId, long targetId, AuthenticatedUser user) {
        if (baseId == targetId)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elija dos evaluaciones distintas");
        Row base = visible(baseId, user);
        Row target = visible(targetId, user);
        if (base.organizationId() != target.organizationId() || base.standardId() != target.standardId())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Solo se comparan evaluaciones de la misma organización y norma");
        HistoryEntry a = entry(base);
        HistoryEntry b = entry(target);
        Double difference = a.percentage() == null || b.percentage() == null ? null : b.percentage() - a.percentage();
        String trend = difference == null ? null
                : Math.abs(difference) < 0.005 ? "SIN_CAMBIO" : difference > 0 ? "MEJORA" : "RETROCESO";
        return new Comparison(a, b, difference, a.state() != b.state(), trend);
    }

    private Row visible(long id, AuthenticatedUser user) {
        Row r = db.query(SELECT + " AND e.id=?", HistoryService::row, id).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evaluación no encontrada"));
        if (!seesAll(user) && r.evaluatorId() != user.getId())
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puede consultar esta evaluación");
        return r;
    }
}
