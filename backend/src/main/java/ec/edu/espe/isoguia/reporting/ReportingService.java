package ec.edu.espe.isoguia.reporting;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportingService {
    private final JdbcTemplate db;

    public ReportingService(JdbcTemplate db) { this.db = db; }

    public record AssessmentContext(long id, long organizationId, String organizationName, long standardId,
            String standardCode, String standardTitle, long evaluatorId, String evaluatorName,
            OffsetDateTime startedAt, OffsetDateTime finalizedAt) {}

    public record ReportItem(long itemId, String itemCode, String sectionCode, String sectionName, String statement,
            String value, String observation, String responsibleName, OffsetDateTime answeredAt,
            String actionText, ReportingDtos.ImprovementAction improvementAction, List<EvidenceSummary> evidences) {}

    public record EvidenceSummary(String type, String description, String originalFilename, String link,
            String mimeType, Long sizeBytes, String observation, String responsibleName,
            OffsetDateTime createdAt) {}

    public record ReportData(AssessmentContext assessment, ReportingDtos.MetricsResponse metrics,
            List<ReportItem> items) {}

    private record ItemRow(long sectionId, String sectionCode, String sectionName, long itemId, String itemCode,
            String statement, String value, String observation, String actionText, String responsibleName,
            OffsetDateTime answeredAt, ReportingDtos.ImprovementAction improvementAction) {}

    private record DashboardAssessment(long id, OffsetDateTime startedAt, OffsetDateTime finalizedAt) {}

    private record StandardRow(long id, String code, String title) {}

    private static final String CONTEXT = """
            SELECT e.id,e.organizacion_id,o.nombre organizacion,e.norma_id,n.codigo,n.titulo,
                   e.evaluador_id,u.nombre evaluador,e.iniciada_en,e.cerrada_en
            FROM evaluacion e
            JOIN organizacion o ON o.id=e.organizacion_id
            JOIN norma n ON n.id=e.norma_id
            JOIN usuario u ON u.id=e.evaluador_id
            WHERE e.id=?
            """;

    private AssessmentContext context(ResultSet r, int row) throws SQLException {
        return new AssessmentContext(r.getLong("id"), r.getLong("organizacion_id"), r.getString("organizacion"),
                r.getLong("norma_id"), r.getString("codigo"), r.getString("titulo"),
                r.getLong("evaluador_id"), r.getString("evaluador"),
                r.getObject("iniciada_en", OffsetDateTime.class), r.getObject("cerrada_en", OffsetDateTime.class));
    }

    private AssessmentContext requireAccess(long assessmentId, AuthenticatedUser user, boolean export) {
        AssessmentContext assessment = db.query(CONTEXT, this::context, assessmentId).stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evaluación no encontrada"));
        if (user.getRol() == Rol.ADMINISTRADOR) return assessment;
        if (user.getRol() == Rol.CONSULTOR) {
            if (export) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El consultor no puede exportar reportes");
            return assessment;
        }
        if (user.getRol() == Rol.EVALUADOR && assessment.evaluatorId() == user.getId()) return assessment;
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No puede consultar esta evaluación");
    }

    private List<ItemRow> itemRows(long assessmentId, long standardId) {
        String sql = """
                SELECT s.id section_id,s.codigo section_code,s.nombre section_name,
                       i.id item_id,i.codigo item_code,i.enunciado statement,
                       r.valor,r.observacion,r.accion_mejora,r.fecha_respuesta,
                       u.nombre responsable,am.id action_id,am.descripcion action_description,am.hallazgo action_finding,
                       am.prioridad action_priority,am.estado action_status,am.fecha_objetivo action_due_date,
                       am.fecha_identificacion action_identified,am.responsable_id action_responsible_id,
                       au.nombre action_responsible
                FROM apartado s
                JOIN item_verificacion i ON i.apartado_id=s.id
                LEFT JOIN respuesta r ON r.evaluacion_id=? AND r.item_id=i.id
                LEFT JOIN usuario u ON u.id=r.responsable_id
                LEFT JOIN accion_mejora am ON am.respuesta_id=r.id
                LEFT JOIN usuario au ON au.id=am.responsable_id
                WHERE s.norma_id=? AND s.activo=TRUE AND i.activo=TRUE
                ORDER BY s.orden,s.id,i.orden,i.id
                """;
        return db.query(sql, (r, n) -> new ItemRow(r.getLong("section_id"), r.getString("section_code"),
                r.getString("section_name"), r.getLong("item_id"), r.getString("item_code"),
                r.getString("statement"), r.getString("valor"), r.getString("observacion"),
                r.getString("accion_mejora"), r.getString("responsable"),
                r.getObject("fecha_respuesta", OffsetDateTime.class), action(r)), assessmentId, standardId);
    }

    private static ReportingDtos.ImprovementAction action(ResultSet r) throws SQLException {
        if (r.getObject("action_id") == null) return null;
        return new ReportingDtos.ImprovementAction(r.getString("action_description"),r.getString("action_responsible"),
                r.getObject("action_due_date", java.time.LocalDate.class) == null ? null
                        : r.getObject("action_due_date", java.time.LocalDate.class).toString(),
                r.getString("action_status"),r.getString("action_finding"),r.getString("action_priority"),
                r.getObject("action_identified", java.time.LocalDate.class).toString(),
                r.getObject("action_responsible_id", Long.class));
    }

    /**
     * Resultado congelado al finalizar; {@code null} mientras la evaluación sigue en curso o si
     * una fila cerrada antes de RF-14 no guardó el resultado (entonces se calcula en vivo).
     */
    public record Snapshot(OffsetDateTime finalizedAt, Double percentage, ComplianceState state,
            MetricsCalculator.Tally tally) {}

    /** Valor de {@code evaluacion.estado}: la restricción de V1 usa SIN_APLICABLES. */
    public static String estadoPersistido(ComplianceState state) {
        return state == ComplianceState.SIN_ITEMS_APLICABLES ? "SIN_APLICABLES" : state.name();
    }

    public static ComplianceState estadoDesdeBase(String value) {
        return "SIN_APLICABLES".equals(value) ? ComplianceState.SIN_ITEMS_APLICABLES : ComplianceState.valueOf(value);
    }

    /**
     * Condición SQL de un resultado congelado completo para el alias de {@code evaluacion} dado.
     * Una fila cerrada antes de RF-14, o con columnas a medias, no cuenta como congelada: se
     * calcula en vivo en lugar de leer ceros.
     */
    public static String snapshotCompleto(String alias) {
        String a = alias.isEmpty() ? "" : alias + ".";
        return "(" + a + "cerrada_en IS NOT NULL AND " + a + "estado IS NOT NULL AND " + a + "total_items IS NOT NULL"
                + " AND " + a + "cumple IS NOT NULL AND " + a + "parcial IS NOT NULL AND " + a + "no_cumple IS NOT NULL"
                + " AND " + a + "no_aplica IS NOT NULL AND (" + a + "porcentaje IS NOT NULL OR " + a
                + "estado='SIN_APLICABLES'))";
    }

    /** Lee las columnas congeladas de una fila que cumple {@link #snapshotCompleto(String)}. */
    public static Snapshot snapshotDesde(java.sql.ResultSet r) throws java.sql.SQLException {
        return new Snapshot(r.getObject("cerrada_en", OffsetDateTime.class),
                r.getBigDecimal("porcentaje") == null ? null : r.getBigDecimal("porcentaje").doubleValue(),
                estadoDesdeBase(r.getString("estado")),
                new MetricsCalculator.Tally(r.getInt("total_items"), r.getInt("cumple"), r.getInt("parcial"),
                        r.getInt("no_cumple"), r.getInt("no_aplica")));
    }

    public Snapshot snapshot(long assessmentId) {
        return db.query("""
                SELECT cerrada_en,porcentaje,estado,total_items,cumple,parcial,no_cumple,no_aplica
                FROM evaluacion WHERE id=? AND %s
                """.formatted(snapshotCompleto("")), (r, n) -> snapshotDesde(r), assessmentId)
                .stream().findFirst().orElse(null);
    }

    /** Conteos globales de la API a partir de un recuento C/P/NC/NA. */
    public static ReportingDtos.Counts counts(MetricsCalculator.Tally t) {
        return new ReportingDtos.Counts(t.totalItems(), t.answered(), t.applicable(), t.evaluatedApplicable(),
                t.c(), t.p(), t.nc(), t.na());
    }

    /**
     * Todas las respuestas guardadas de la evaluación, con sus ítems y apartados actuales. Para un
     * resultado con membresía congelada se filtra después por los ítems que contaron al finalizar.
     */
    private List<ItemRow> answeredRows(long assessmentId) {
        return db.query("""
                SELECT s.id section_id,s.codigo section_code,s.nombre section_name,
                       i.id item_id,i.codigo item_code,i.enunciado statement,
                       r.valor,r.observacion,r.accion_mejora,r.fecha_respuesta,
                       u.nombre responsable,am.id action_id,am.descripcion action_description,am.hallazgo action_finding,
                       am.prioridad action_priority,am.estado action_status,am.fecha_objetivo action_due_date,
                       am.fecha_identificacion action_identified,am.responsable_id action_responsible_id,
                       au.nombre action_responsible
                FROM respuesta r
                JOIN item_verificacion i ON i.id=r.item_id
                JOIN apartado s ON s.id=i.apartado_id
                LEFT JOIN usuario u ON u.id=r.responsable_id
                LEFT JOIN accion_mejora am ON am.respuesta_id=r.id
                LEFT JOIN usuario au ON au.id=am.responsable_id
                WHERE r.evaluacion_id=?
                ORDER BY s.orden,s.id,i.orden,i.id
                """, (r, n) -> new ItemRow(r.getLong("section_id"), r.getString("section_code"),
                r.getString("section_name"), r.getLong("item_id"), r.getString("item_code"),
                r.getString("statement"), r.getString("valor"), r.getString("observacion"),
                r.getString("accion_mejora"), r.getString("responsable"),
                r.getObject("fecha_respuesta", OffsetDateTime.class), action(r)), assessmentId);
    }

    /** Membresía exacta guardada al finalizar; vacía para cierres anteriores a V10 sin relleno inferible. */
    private List<Long> frozenItemIds(long assessmentId) {
        return db.queryForList("SELECT item_id FROM evaluacion_item_congelado WHERE evaluacion_id=? ORDER BY item_id",
                Long.class, assessmentId);
    }

    /** Filas y resultado congelado (o {@code null}) con los que se construyen métricas e informes. */
    private record Evaluated(List<ItemRow> rows, Snapshot frozen) {}

    private Evaluated evaluated(long assessmentId, long standardId) {
        Snapshot frozen = snapshot(assessmentId);
        if (frozen == null) return new Evaluated(itemRows(assessmentId, standardId), null);
        List<ItemRow> rows = answeredRows(assessmentId);
        List<Long> frozenItemIds = frozenItemIds(assessmentId);
        if (!frozenItemIds.isEmpty()) {
            java.util.Set<Long> members = java.util.Set.copyOf(frozenItemIds);
            rows = rows.stream().filter(row -> members.contains(row.itemId())).toList();
        }
        return new Evaluated(rows, frozen);
    }

    /** Cálculo sobre el checklist activo actual, sin aplicar el resultado congelado. */
    public ReportingDtos.MetricsResponse liveMetrics(long assessmentId, long standardId) {
        return liveMetrics(assessmentId, itemRows(assessmentId, standardId));
    }

    /**
     * Métricas de una evaluación. Si está finalizada, porcentaje, estado y conteos son los
     * congelados al finalizar, y el desglose y las brechas salen de sus respuestas guardadas, de
     * modo que no cambian aunque el checklist cambie después.
     */
    public ReportingDtos.MetricsResponse result(long assessmentId, long standardId) {
        return buildMetrics(assessmentId, evaluated(assessmentId, standardId));
    }

    private ReportingDtos.MetricsResponse buildMetrics(long assessmentId, Evaluated evaluated) {
        ReportingDtos.MetricsResponse live = liveMetrics(assessmentId, evaluated.rows());
        Snapshot frozen = evaluated.frozen();
        if (frozen == null) return live;
        return new ReportingDtos.MetricsResponse(assessmentId, frozen.percentage(), frozen.state(),
                counts(frozen.tally()), live.bySection(), live.gaps());
    }

    private ReportingDtos.MetricsResponse liveMetrics(long assessmentId, List<ItemRow> rows) {
        Map<Long, List<ItemRow>> grouped = new LinkedHashMap<>();
        for (ItemRow row : rows) grouped.computeIfAbsent(row.sectionId(), ignored -> new ArrayList<>()).add(row);
        List<ReportingDtos.SectionMetric> sections = new ArrayList<>();
        int total = 0, c = 0, p = 0, nc = 0, na = 0;
        for (List<ItemRow> sectionRows : grouped.values()) {
            ItemRow first = sectionRows.get(0);
            MetricsCalculator.Tally tally = tally(sectionRows);
            MetricsCalculator.Result result = MetricsCalculator.from(tally);
            sections.add(new ReportingDtos.SectionMetric(first.sectionId(), first.sectionCode(), first.sectionName(),
                    result.percentage(), result.state(), tally.c(), tally.p(), tally.nc(), tally.na(),
                    tally.applicable(), tally.evaluatedApplicable()));
            total += tally.totalItems(); c += tally.c(); p += tally.p(); nc += tally.nc(); na += tally.na();
        }
        MetricsCalculator.Tally totalTally = new MetricsCalculator.Tally(total, c, p, nc, na);
        MetricsCalculator.Result result = MetricsCalculator.from(totalTally);
        ReportingDtos.Counts counts = new ReportingDtos.Counts(totalTally.totalItems(), totalTally.answered(),
                totalTally.applicable(), totalTally.evaluatedApplicable(), c, p, nc, na);
        List<ReportingDtos.Gap> gaps = new ArrayList<>();
        for (ItemRow row : rows) {
            if (!"P".equals(row.value()) && !"NC".equals(row.value())) continue;
            gaps.add(new ReportingDtos.Gap(row.itemId(), row.itemCode(), row.sectionCode(), row.statement(),
                    row.value(), row.observation(), row.improvementAction(), row.actionText()));
        }
        return new ReportingDtos.MetricsResponse(assessmentId, result.percentage(), result.state(), counts,
                List.copyOf(sections), List.copyOf(gaps));
    }

    private static MetricsCalculator.Tally tally(List<ItemRow> rows) {
        int c = 0, p = 0, nc = 0, na = 0;
        for (ItemRow row : rows) {
            if ("C".equals(row.value())) c++;
            else if ("P".equals(row.value())) p++;
            else if ("NC".equals(row.value())) nc++;
            else if ("NA".equals(row.value())) na++;
        }
        return new MetricsCalculator.Tally(rows.size(), c, p, nc, na);
    }

    @Transactional(readOnly = true)
    public ReportingDtos.MetricsResponse metrics(long assessmentId, AuthenticatedUser user) {
        AssessmentContext assessment = requireAccess(assessmentId, user, false);
        return buildMetrics(assessmentId, evaluated(assessmentId, assessment.standardId()));
    }

    @Transactional(readOnly = true)
    public ReportingDtos.GapList gaps(long assessmentId, AuthenticatedUser user) {
        return new ReportingDtos.GapList(assessmentId, metrics(assessmentId, user).gaps());
    }

    @Transactional(readOnly = true)
    public ReportingDtos.DashboardResponse dashboard(long organizationId, Long standardId, AuthenticatedUser user) {
        Map<String, Object> organization = db.query("SELECT id,nombre FROM organizacion WHERE id=? AND activo=TRUE",
                (r, n) -> Map.<String, Object>of("id", r.getLong("id"), "name", r.getString("nombre")), organizationId)
                .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organización no encontrada o inactiva"));
        List<StandardRow> standards = standardId == null
                ? db.query("SELECT id,codigo,titulo FROM norma WHERE activo=TRUE ORDER BY codigo,id",
                        (r, n) -> new StandardRow(r.getLong("id"), r.getString("codigo"), r.getString("titulo")))
                : db.query("SELECT id,codigo,titulo FROM norma WHERE activo=TRUE AND id=? ORDER BY codigo,id",
                        (r, n) -> new StandardRow(r.getLong("id"), r.getString("codigo"), r.getString("titulo")), standardId);
        if (standardId != null && standards.isEmpty())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Norma no encontrada");
        String histories = """
                SELECT id,iniciada_en,cerrada_en FROM evaluacion
                WHERE organizacion_id=? AND norma_id=?%s
                ORDER BY iniciada_en ASC,id ASC
                """;
        boolean restrict = user.getRol() != Rol.ADMINISTRADOR && user.getRol() != Rol.CONSULTOR;
        List<ReportingDtos.DashboardStandard> result = new ArrayList<>();
        for (StandardRow standard : standards) {
            String sql = histories.formatted(restrict ? " AND evaluador_id=" + user.getId() : "");
            List<DashboardAssessment> history = db.query(sql, (r, n) -> new DashboardAssessment(r.getLong("id"),
                    r.getObject("iniciada_en", OffsetDateTime.class), r.getObject("cerrada_en", OffsetDateTime.class)),
                    organizationId, standard.id());
            List<ReportingDtos.TrendPoint> trend = new ArrayList<>();
            for (DashboardAssessment assessment : history) {
                ReportingDtos.MetricsResponse metrics = buildMetrics(assessment.id(), evaluated(assessment.id(), standard.id()));
                trend.add(new ReportingDtos.TrendPoint(assessment.id(), FechasEcuador.dia(assessment.startedAt()).toString(),
                        metrics.percentage(), metrics.state()));
            }
            ReportingDtos.DashboardStandard dashboardStandard;
            if (history.isEmpty()) {
                dashboardStandard = new ReportingDtos.DashboardStandard(
                        new ReportingDtos.StandardRef(standard.id(), standard.code(), standard.title()),
                        null, null, null, null, null, List.of());
            } else {
                DashboardAssessment latest = history.get(history.size() - 1);
                ReportingDtos.MetricsResponse metrics = buildMetrics(latest.id(), evaluated(latest.id(), standard.id()));
                dashboardStandard = new ReportingDtos.DashboardStandard(
                        new ReportingDtos.StandardRef(standard.id(), standard.code(), standard.title()),
                        latest.id(), metrics.percentage(), metrics.state(), metrics.counts(),
                        latest.finalizedAt() == null ? null : latest.finalizedAt().toInstant().toString(),
                        List.copyOf(trend));
            }
            result.add(dashboardStandard);
        }
        return new ReportingDtos.DashboardResponse(
                new ReportingDtos.OrganizationRef(((Number) organization.get("id")).longValue(), (String) organization.get("name")),
                Instant.now().atOffset(ZoneOffset.UTC).toString(), List.copyOf(result));
    }

    @Transactional(readOnly = true)
    public ReportData report(long assessmentId, AuthenticatedUser user) {
        AssessmentContext assessment = requireAccess(assessmentId, user, true);
        Evaluated evaluated = evaluated(assessmentId, assessment.standardId());
        List<ItemRow> rows = evaluated.rows();
        ReportingDtos.MetricsResponse metrics = buildMetrics(assessmentId, evaluated);
        Map<Long, List<EvidenceSummary>> evidences = new LinkedHashMap<>();
        db.query("""
                SELECT r.item_id,e.tipo,e.nombre_original,e.enlace,e.mime,e.tamano_bytes,e.descripcion,
                       e.observacion,e.creado_en,ue.nombre responsable
                FROM evidencia e JOIN respuesta r ON r.id=e.respuesta_id
                LEFT JOIN usuario ue ON ue.id=e.responsable_id
                WHERE r.evaluacion_id=? ORDER BY r.item_id,e.id
                """, (r, n) -> {
                    long itemId = r.getLong("item_id");
                    evidences.computeIfAbsent(itemId, ignored -> new ArrayList<>()).add(new EvidenceSummary(
                            r.getString("tipo"), r.getString("descripcion"), r.getString("nombre_original"),
                            r.getString("enlace"), r.getString("mime"), (Long) r.getObject("tamano_bytes"),
                            r.getString("observacion"), r.getString("responsable"),
                            r.getObject("creado_en",OffsetDateTime.class)));
                    return null;
                }, assessmentId);
        List<ReportItem> items = new ArrayList<>();
        for (ItemRow row : rows) {
            items.add(new ReportItem(row.itemId(), row.itemCode(), row.sectionCode(), row.sectionName(), row.statement(),
                    row.value(), row.observation(), row.responsibleName(), row.answeredAt(), row.actionText(),
                    row.improvementAction(),
                    List.copyOf(evidences.getOrDefault(row.itemId(), List.of()))));
        }
        return new ReportData(assessment, metrics, List.copyOf(items));
    }
}
