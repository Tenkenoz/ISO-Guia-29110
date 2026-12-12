package ec.edu.espe.isoguia.reporting;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Fechas visibles para el usuario. La base y la API guardan instantes en UTC; al mostrar una
 * fecha o agrupar por día se usa la hora de Ecuador, para que una evaluación de la noche no
 * aparezca con la fecha del día siguiente.
 */
public final class FechasEcuador {
    public static final ZoneId ZONA = ZoneId.of("America/Guayaquil");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private FechasEcuador() {}

    /** Día calendario en Ecuador del instante dado. */
    public static LocalDate dia(OffsetDateTime instante) {
        return instante.atZoneSameInstant(ZONA).toLocalDate();
    }

    /** {@code dd/MM/yyyy HH:mm} en hora de Ecuador, o {@code null} si no hay fecha. */
    public static String fechaHora(OffsetDateTime instante) {
        return instante == null ? null : instante.atZoneSameInstant(ZONA).format(FECHA_HORA);
    }

    /** Inicio del día indicado en Ecuador, como instante. */
    public static Instant inicioDelDia(LocalDate dia) {
        return dia.atStartOfDay(ZONA).toInstant();
    }
}
