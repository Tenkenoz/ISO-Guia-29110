package ec.edu.espe.isoguia.reporting;

/**
 * Fórmula canónica REQ01 5.1: 100*(C+0.5*P)/(T-NA).
 * Los umbrales se evalúan sobre el valor exacto, nunca sobre el valor mostrado.
 */
public final class MetricsCalculator {
    private MetricsCalculator() {}

    public record Tally(int totalItems, int c, int p, int nc, int na) {
        public int answered() { return c + p + nc + na; }
        public int applicable() { return totalItems - na; }
        public int evaluatedApplicable() { return c + p + nc; }
    }

    public record Result(Double percentage, ComplianceState state) {}

    public static Result from(Tally tally) {
        int total = tally.totalItems();
        if (total == 0) return new Result(0.0, ComplianceState.NO_INICIADO);
        if (tally.na() == total) return new Result(null, ComplianceState.SIN_ITEMS_APLICABLES);
        int applicable = tally.applicable();
        if (applicable <= 0) return new Result(null, ComplianceState.SIN_ITEMS_APLICABLES);
        double percentage = 100.0 * (tally.c() + 0.5 * tally.p()) / applicable;
        // Umbrales sobre el valor sin redondear: 40 inicia EN_PROGRESO y 80 CASI_CONFORME.
        ComplianceState state;
        if (percentage <= 0.0) state = ComplianceState.NO_INICIADO;
        else if (percentage < 40.0) state = ComplianceState.EN_INICIO;
        else if (percentage < 80.0) state = ComplianceState.EN_PROGRESO;
        else if (percentage < 100.0) state = ComplianceState.CASI_CONFORME;
        else state = ComplianceState.CONFORME;
        return new Result(percentage, state);
    }
}
