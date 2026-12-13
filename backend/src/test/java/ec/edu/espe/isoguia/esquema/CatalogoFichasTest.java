package ec.edu.espe.isoguia.esquema;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Contenido de las fichas (#15, RF-02 y RF-04) cargado por V4 y R__01–R__03 sobre
 * PostgreSQL real: contenido principal, cita de la fuente, verificación del enlace
 * oficial, código de familia y relaciones del mapa.
 */
@Testcontainers
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class CatalogoFichasTest {

    private static final List<String> CODIGOS = List.of("29110-1-1", "29110-1-2", "29110-2-1",
            "29110-3-1", "29110-3-2", "29110-4-1", "29110-5-1-1", "29110-5-1-2", "29110-5-1-3",
            "29110-5-1-4", "29110-5-3", "29110-5-4", "29110-5-6-1", "29110-5-6-2");

    private static final String EN_CATALOGO = "codigo in (?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void cadaFichaTieneContenidoPrincipalCitaYEnlaceVerificado() {
        Integer incompletas = jdbcTemplate.queryForObject("""
                select count(*) from norma
                where %s
                  and (contenido_resumen is null or length(trim(contenido_resumen)) < 80
                       or length(fuente_cita) > 1000
                       or fuente_cita not like '%%' || enlace_oficial || '%%'
                       or fuente_cita not like '%%' || codigo || '%%'
                       or estado_fuente <> 'VERIFICADO'
                       or fuente_verificada_en is null)
                """.formatted(EN_CATALOGO), Integer.class, CODIGOS.toArray());

        assertEquals(0, incompletas, "Hay fichas sin contenido principal, cita o enlace verificado");
    }

    @Test
    void lasCitasSiguenElFormatoApaConAutorAnioYDesignacion() {
        Integer fueraDeFormato = jdbcTemplate.queryForObject("""
                select count(*) from norma
                where %s
                  and fuente_cita !~ '^International Organization for Standardization & International Electrotechnical Commission\\. \\([0-9]{4}\\)\\. .+ \\(ISO/IEC (TR )?29110-[0-9-]+:[0-9]{4}\\)\\. https://'
                """.formatted(EN_CATALOGO), Integer.class, CODIGOS.toArray());

        assertEquals(0, fueraDeFormato, "Hay citas que no siguen el formato APA 7 acordado");
    }

    @Test
    void losEnlacesOficialesApuntanAFichasSegurasDelCatalogoIso() {
        Integer invalidos = jdbcTemplate.queryForObject(
                "select count(*) from norma where activo and enlace_oficial !~ '^https://www\\.iso\\.org/standard/[0-9]+\\.html$'",
                Integer.class);

        assertEquals(0, invalidos, "Hay enlaces oficiales fuera del catálogo ISO o sin HTTPS");
    }

    @Test
    void laFamiliaTieneUnCodigoEstableParaElContrato() {
        assertEquals("ISO-IEC-29110", jdbcTemplate.queryForObject(
                "select codigo from familia where nombre = 'ISO/IEC 29110'", String.class));
    }

    @Test
    void cadaParteDelCatalogoApareceEnAlMenosUnaRelacion() {
        Integer aisladas = jdbcTemplate.queryForObject("""
                select count(*) from norma n
                where %s
                  and not exists (select 1 from relacion_norma r
                                  where r.norma_origen_id = n.id or r.norma_destino_id = n.id)
                """.formatted(EN_CATALOGO.replace("codigo", "n.codigo")), Integer.class, CODIGOS.toArray());

        assertEquals(0, aisladas, "Hay partes del catálogo sin relaciones para el mapa y la ficha");
    }

    @Test
    void cargaLasRelacionesDeLaHojaDeRutaConSuDescripcion() {
        assertEquals(19, jdbcTemplate.queryForObject(
                "select count(*) from relacion_norma where descripcion is not null", Integer.class));

        assertEquals("GUIA_DE", tipoRelacion("29110-5-1-2", "29110-4-1"));
        assertEquals("AMPLIA", tipoRelacion("29110-5-1-3", "29110-5-1-2"));
        assertEquals("AMPLIA", tipoRelacion("29110-5-1-4", "29110-5-1-3"));
        assertEquals("CERTIFICA", tipoRelacion("29110-3-2", "29110-4-1"));
        assertEquals("EVALUA", tipoRelacion("29110-3-1", "29110-4-1"));
        assertEquals("SE_BASA_EN", tipoRelacion("29110-4-1", "29110-2-1"));
        assertEquals("COMPLEMENTA", tipoRelacion("29110-5-6-2", "29110-5-1-2"));
    }

    @Test
    void rechazaTiposDeRelacionFueraDelCatalogoCerrado() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update("""
                insert into relacion_norma (norma_origen_id, norma_destino_id, tipo)
                values ((select id from norma where codigo = '29110-1-1'),
                        (select id from norma where codigo = '29110-5-3'), 'REEMPLAZA')
                """));
    }

    @Test
    void rechazaEstadosDeFuenteDesconocidosOSinFechaDeVerificacion() {
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "update norma set estado_fuente = 'ROTO' where codigo = '29110-1-1'"));
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "update norma set fuente_verificada_en = null where codigo = '29110-1-1'"));
    }

    private String tipoRelacion(String origen, String destino) {
        return jdbcTemplate.queryForObject("""
                select r.tipo from relacion_norma r
                join norma o on o.id = r.norma_origen_id
                join norma d on d.id = r.norma_destino_id
                where o.codigo = ? and d.codigo = ?
                """, String.class, origen, destino);
    }
}
