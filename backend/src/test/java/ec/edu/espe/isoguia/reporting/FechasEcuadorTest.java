package ec.edu.espe.isoguia.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

class FechasEcuadorTest {
    // 01:30 UTC del 13 de diciembre todavía es 12 de diciembre en Ecuador (UTC-5).
    private static final OffsetDateTime NOCHE = OffsetDateTime.parse("2026-12-13T01:30:00Z");

    @Test
    void diaUsaLaFechaDeEcuadorYNoLaDeUtc() {
        assertEquals(LocalDate.of(2026, 12, 12), FechasEcuador.dia(NOCHE));
    }

    @Test
    void fechaHoraSeMuestraEnHoraDeEcuador() {
        assertEquals("12/12/2026 20:30", FechasEcuador.fechaHora(NOCHE));
        assertNull(FechasEcuador.fechaHora(null));
    }

    @Test
    void inicioDelDiaEsMedianocheDeEcuador() {
        assertEquals(Instant.parse("2026-12-12T05:00:00Z"), FechasEcuador.inicioDelDia(LocalDate.of(2026, 12, 12)));
    }
}
