package ec.edu.espe.isoguia.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class MetricsCalculatorTest {
    private static MetricsCalculator.Result result(int c, int p, int nc, int na) {
        return MetricsCalculator.from(new MetricsCalculator.Tally(c + p + nc + na, c, p, nc, na));
    }

    @Test void exactCanonicalThresholds() {
        assertEquals(0.0, result(0, 0, 0, 0).percentage());
        assertEquals(ComplianceState.NO_INICIADO, result(0, 0, 0, 0).state());
        assertEquals(1.0, result(1, 0, 99, 0).percentage(), 0.000001);
        assertEquals(ComplianceState.EN_INICIO, result(1, 0, 99, 0).state());
        assertEquals(50.0, result(0, 1, 0, 0).percentage(), 0.000001);
        assertEquals(ComplianceState.EN_PROGRESO, result(0, 1, 0, 0).state());
        assertEquals(39.0, result(0, 78, 22, 0).percentage(), 0.000001);
        assertEquals(ComplianceState.EN_INICIO, result(0, 78, 22, 0).state());
        assertEquals(40.0, result(2, 0, 3, 0).percentage(), 0.000001);
        assertEquals(ComplianceState.EN_PROGRESO, result(2, 0, 3, 0).state());
        assertEquals(79.0, result(79, 0, 21, 0).percentage(), 0.000001);
        assertEquals(ComplianceState.EN_PROGRESO, result(79, 0, 21, 0).state());
        assertEquals(80.0, result(4, 0, 1, 0).percentage(), 0.000001);
        assertEquals(ComplianceState.CASI_CONFORME, result(4, 0, 1, 0).state());
        assertEquals(99.0, result(99, 0, 1, 0).percentage(), 0.000001);
        assertEquals(ComplianceState.CASI_CONFORME, result(99, 0, 1, 0).state());
        assertEquals(100.0, result(7, 0, 0, 0).percentage(), 0.000001);
        assertEquals(ComplianceState.CONFORME, result(7, 0, 0, 0).state());
    }

    @Test void exactRationalsAreNotRoundedBeforeState() {
        // 39.6 = 100*(49+0.5*1)/125
        assertEquals(39.6, MetricsCalculator.from(new MetricsCalculator.Tally(125, 49, 1, 0, 0)).percentage(), 0.000001);
        assertEquals(ComplianceState.EN_INICIO, MetricsCalculator.from(new MetricsCalculator.Tally(125, 49, 1, 0, 0)).state());
        // 79.9 = 100*(399+0.5*1)/500
        assertEquals(79.9, MetricsCalculator.from(new MetricsCalculator.Tally(500, 399, 1, 0, 0)).percentage(), 0.000001);
        assertEquals(ComplianceState.EN_PROGRESO, MetricsCalculator.from(new MetricsCalculator.Tally(500, 399, 1, 0, 0)).state());
        // 99.9 = 100*(998+0.5*2)/1000
        assertEquals(99.9, MetricsCalculator.from(new MetricsCalculator.Tally(1000, 998, 2, 0, 0)).percentage(), 0.000001);
        assertEquals(ComplianceState.CASI_CONFORME, MetricsCalculator.from(new MetricsCalculator.Tally(1000, 998, 2, 0, 0)).state());
        assertEquals(100.0, MetricsCalculator.from(new MetricsCalculator.Tally(1000, 1000, 0, 0, 0)).percentage(), 0.000001);
        assertEquals(ComplianceState.CONFORME, MetricsCalculator.from(new MetricsCalculator.Tally(1000, 1000, 0, 0, 0)).state());
    }

    @Test void naOnlyWhenAllItemsAreNa() {
        MetricsCalculator.Result allNa = MetricsCalculator.from(new MetricsCalculator.Tally(4, 0, 0, 0, 4));
        assertNull(allNa.percentage());
        assertEquals(ComplianceState.SIN_ITEMS_APLICABLES, allNa.state());

        // Partial NA plus unanswered items is not all-NA: unanswered stays in denominator.
        MetricsCalculator.Result partial = MetricsCalculator.from(new MetricsCalculator.Tally(4, 1, 0, 0, 2));
        assertEquals(50.0, partial.percentage(), 0.000001);
        assertEquals(ComplianceState.EN_PROGRESO, partial.state());

        MetricsCalculator.Result unanswered = MetricsCalculator.from(new MetricsCalculator.Tally(4, 1, 0, 0, 0));
        assertEquals(25.0, unanswered.percentage(), 0.000001);
        assertEquals(ComplianceState.EN_INICIO, unanswered.state());
    }
}
