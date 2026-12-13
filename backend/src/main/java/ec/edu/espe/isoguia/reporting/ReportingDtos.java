package ec.edu.espe.isoguia.reporting;

import java.util.List;

/** DTOs del subconjunto implementado de métricas, tablero y reportes. */
public final class ReportingDtos {
    private ReportingDtos() {}

    public record Counts(int totalItems, int answeredItems, int applicableItems, int evaluatedApplicableItems,
                         int c, int p, int nc, int na) {}

    public record ImprovementAction(String description, String responsible, String dueDate, String status,
                                    String finding, String priority, String identifiedAt, Long responsibleId) {}

    public record Gap(long itemId, String itemCode, String sectionCode, String statement, String value,
                      String observation, ImprovementAction improvementAction, String actionText) {}

    public record GapList(long assessmentId, List<Gap> gaps) {}

    public record SectionMetric(long sectionId, String sectionCode, String sectionName, Double percentage,
                                ComplianceState state, int c, int p, int nc, int na,
                                int applicableItems, int evaluatedApplicableItems) {}

    public record MetricsResponse(long assessmentId, Double percentage, ComplianceState state, Counts counts,
                                  List<SectionMetric> bySection, List<Gap> gaps) {}

    public record TrendPoint(long assessmentId, String date, Double percentage, ComplianceState state) {}

    public record StandardRef(long id, String code, String title) {}

    public record OrganizationRef(long id, String name) {}

    public record DashboardStandard(StandardRef standard, Long latestAssessmentId, Double percentage,
                                    ComplianceState state, Counts counts, String finalizedAt,
                                    List<TrendPoint> trend) {}

    public record DashboardResponse(OrganizationRef organization, String generatedAt,
                                    List<DashboardStandard> standards) {}
}
