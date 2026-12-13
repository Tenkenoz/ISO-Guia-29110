package ec.edu.espe.isoguia.reporting;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * Cada página se resuelve con un número fijo de consultas, sin importar cuántas filas tenga.
 */
@Service
public class HistoryService {
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private final JdbcTemplate db;

    public HistoryService(JdbcTemplate db) {
        this.db = db;
    }

    public record HistoryEntry(long id, ReportingDtos.OrganizationRef organization, ReportingDtos.StandardRef standard,
            long evaluatorId, String evaluatorName, OffsetDateTime startedAt, OffsetDateTime finalizedAt,
            String status, boolean frozen, Double percentage, ComplianceState state, ReportingDtos.Counts counts,
            List<Reopening> reopenings) {}

    /** Reapertura auditada: quién, cuándo, por qué y el resultado congelado que tenía antes. */
    public record Reopening(OffsetDateTime reopenedAt, long reopenedById, String reopenedByName, String reason,
            OffsetDateTime previousFinalizedAt, Double previousPercentage, ComplianceState previousState) {}

    /** Página del historial, con los mismos metadatos que el resto de listados paginados. */
    public record HistoryPage(List<HistoryEntry> content, int page, int size, long totalElements, int totalPages) {}

    public record Comparison(HistoryEntry base, HistoryEntry target, Double percentageDifference,
            boolean stateChanged, String trend) {}

    private record Row(long id, long organizationId, String organizationName, long standardId, String standardCode,
            String standardTitle, long evaluatorId, String evaluatorName, OffsetDateTime startedAt,
            OffsetDateTime finalizedAt, ReportingService.Snapshot frozen) {}

    private static final String FROM = """
            FROM evaluacion e
            JOIN organizacion o ON o.id=e.organizacion_id
            JOIN norma n ON n.id=e.norma_id
            JOIN usuario u ON u.id=e.evaluador_id
            WHERE 1=1""";

    private static final String SELECT = """
            SELECT e.id,e.organizacion_id,o.nombre organizacion,e.norma_id,n.codigo,n.titulo,
                   e.evaluador_id,u.nombre evaluador,e.iniciada_en,e.cerrada_en,
                   e.porcentaje,e.estado,e.total_items,e.cumple,e.parcial,e.no_cumple,e.no_aplica,
                   CASE WHEN %s THEN 1 ELSE 0 END congelada
            """.formatted(ReportingService.snapshotCompleto("e")) + FROM;

    private static Row row(java.sql.ResultSet r, int n) throws java.sql.SQLException {
        return new Row(r.getLong("id"), r.getLong("organizacion_id"), r.getString("organizacion"), r.getLong("norma_id"),
                r.getString("codigo"), r.getString("titulo"), r.getLong("evaluador_id"), r.getString("evaluador"),
                r.getObject("iniciada_en", OffsetDateTime.class), r.getObject("cerrada_en", OffsetDateTime.class),
                r.getInt("congelada") == 1 ? ReportingService.snapshotDesde(r) : null);
    }

    /** El administrador y el consultor ven todo el historial; el evaluador, solo sus evaluaciones. */
    private static boolean seesAll(AuthenticatedUser user) {
        return user.getRol() == Rol.ADMINISTRADOR || user.getRol() == Rol.CONSULTOR;
    }

    private static String placeholders(int count) {
        return String.join(",", Collections.nCopies(count, "?"));
    }

    /**
     * Recuento en vivo (ítems activos de apartados activos y sus respuestas) de las evaluaciones
     * sin resultado congelado; es el mismo conjunto que usa {@link ReportingService} para métricas.
     */
    private Map<Long, MetricsCalculator.Tally> liveTallies(List<Long> ids) {
        Map<Long, MetricsCalculator.Tally> tallies = new HashMap<>();
        if (ids.isEmpty()) return tallies;
        db.query("""
                SELECT e.id,COUNT(i.id) total,
                       SUM(CASE WHEN r.valor='C' THEN 1 ELSE 0 END) c,
                       SUM(CASE WHEN r.valor='P' THEN 1 ELSE 0 END) p,
                       SUM(CASE WHEN r.valor='NC' THEN 1 ELSE 0 END) nc,
                       SUM(CASE WHEN r.valor='NA' THEN 1 ELSE 0 END) na
                FROM evaluacion e
                JOIN apartado s ON s.norma_id=e.norma_id AND s.activo=TRUE
                JOIN item_verificacion i ON i.apartado_id=s.id AND i.activo=TRUE
                LEFT JOIN respuesta r ON r.evaluacion_id=e.id AND r.item_id=i.id
                WHERE e.id IN (%s)
                GROUP BY e.id
                """.formatted(placeholders(ids.size())), (r, n) -> tallies.put(r.getLong("id"),
                        new MetricsCalculator.Tally(r.getInt("total"), r.getInt("c"), r.getInt("p"), r.getInt("nc"),
                                r.getInt("na"))), ids.toArray());
        return tallies;
    }

    private Map<Long, List<Reopening>> reopenings(List<Long> ids) {
        Map<Long, List<Reopening>> result = new HashMap<>();
        if (ids.isEmpty()) return result;
        db.query("""
                SELECT ra.evaluacion_id,ra.reabierta_en,ra.reabierta_por,u.nombre,ra.motivo,ra.cerrada_en_anterior,
                       ra.porcentaje_anterior,ra.estado_anterior
                FROM evaluacion_reapertura ra JOIN usuario u ON u.id=ra.reabierta_por
                WHERE ra.evaluacion_id IN (%s) ORDER BY ra.evaluacion_id,ra.reabierta_en,ra.id
                """.formatted(placeholders(ids.size())), (rs, n) -> result
                        .computeIfAbsent(rs.getLong("evaluacion_id"), ignored -> new ArrayList<>())
                        .add(new Reopening(rs.getObject("reabierta_en", OffsetDateTime.class),
                                rs.getLong("reabierta_por"), rs.getString("nombre"), rs.getString("motivo"),
                                rs.getObject("cerrada_en_anterior", OffsetDateTime.class),
                                rs.getBigDecimal("porcentaje_anterior") == null ? null
                                        : rs.getBigDecimal("porcentaje_anterior").doubleValue(),
                                rs.getString("estado_anterior") == null ? null
                                        : ReportingService.estadoDesdeBase(rs.getString("estado_anterior")))),
                ids.toArray());
        return result;
    }

    /** Arma las entradas de una página con dos consultas más, en lugar de varias por fila. */
    private List<HistoryEntry> entries(List<Row> rows) {
        List<Long> live = rows.stream().filter(r -> r.frozen() == null).map(Row::id).toList();
        Map<Long, MetricsCalculator.Tally> tallies = liveTallies(live);
        Map<Long, List<Reopening>> audit = reopenings(rows.stream().map(Row::id).toList());
        List<HistoryEntry> entries = new ArrayList<>();
        for (Row r : rows) {
            Double percentage;
            ComplianceState state;
            MetricsCalculator.Tally tally;
            if (r.frozen() != null) {
                percentage = r.frozen().percentage();
                state = r.frozen().state();
                tally = r.frozen().tally();
            } else {
                tally = tallies.getOrDefault(r.id(), new MetricsCalculator.Tally(0, 0, 0, 0, 0));
                MetricsCalculator.Result result = MetricsCalculator.from(tally);
                percentage = result.percentage();
                state = result.state();
            }
            entries.add(new HistoryEntry(r.id(), new ReportingDtos.OrganizationRef(r.organizationId(), r.organizationName()),
                    new ReportingDtos.StandardRef(r.standardId(), r.standardCode(), r.standardTitle()),
                    r.evaluatorId(), r.evaluatorName(), r.startedAt(), r.finalizedAt(),
                    r.finalizedAt() != null ? "FINALIZADA" : "EN_PROGRESO", r.frozen() != null, percentage, state,
                    ReportingService.counts(tally), List.copyOf(audit.getOrDefault(r.id(), List.of()))));
        }
        return entries;
    }

    /**
     * Lista evaluaciones de la más reciente a la más antigua, por páginas. {@code from} y
     * {@code to} filtran por el <b>día de inicio</b> en hora de Ecuador e incluyen ambos extremos:
     * toda evaluación tiene inicio, mientras que las que siguen en curso no tienen cierre.
     */
    @Transactional(readOnly = true)
    public HistoryPage history(Long organizationId, Long standardId, String status, LocalDate from, LocalDate to,
            int page, int size, AuthenticatedUser user) {
        if (page < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page debe ser 0 o mayor");
        if (size < 1 || size > MAX_SIZE)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "size debe estar entre 1 y " + MAX_SIZE);
        if (from != null && to != null && from.isAfter(to))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La fecha inicial no puede ser posterior a la final");
        if (status != null && !List.of("EN_PROGRESO", "FINALIZADA").contains(status))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status debe ser EN_PROGRESO o FINALIZADA");
        StringBuilder where = new StringBuilder();
        List<Object> params = new ArrayList<>();
        if (organizationId != null) { where.append(" AND e.organizacion_id=?"); params.add(organizationId); }
        if (standardId != null) { where.append(" AND e.norma_id=?"); params.add(standardId); }
        if (!seesAll(user)) { where.append(" AND e.evaluador_id=?"); params.add(user.getId()); }
        if (from != null) {
            where.append(" AND e.iniciada_en>=?");
            params.add(FechasEcuador.inicioDelDia(from).atOffset(ZoneOffset.UTC));
        }
        if (to != null) {
            where.append(" AND e.iniciada_en<?");
            params.add(FechasEcuador.inicioDelDia(to.plusDays(1)).atOffset(ZoneOffset.UTC));
        }
        if ("EN_PROGRESO".equals(status)) where.append(" AND e.cerrada_en IS NULL");
        if ("FINALIZADA".equals(status)) where.append(" AND e.cerrada_en IS NOT NULL");

        Long total = db.queryForObject("SELECT COUNT(*) " + FROM + where, Long.class, params.toArray());
        long totalElements = total == null ? 0 : total;
        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(size);
        pageParams.add((long) page * size);
        List<Row> rows = db.query(SELECT + where + " ORDER BY e.iniciada_en DESC,e.id DESC LIMIT ? OFFSET ?",
                HistoryService::row, pageParams.toArray());
        int totalPages = (int) ((totalElements + size - 1) / size);
        return new HistoryPage(entries(rows), page, size, totalElements, totalPages);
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
        List<HistoryEntry> pair = entries(List.of(base, target));
        HistoryEntry a = pair.get(0);
        HistoryEntry b = pair.get(1);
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
