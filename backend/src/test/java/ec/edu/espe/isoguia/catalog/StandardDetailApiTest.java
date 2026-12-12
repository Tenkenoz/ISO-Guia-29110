package ec.edu.espe.isoguia.catalog;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * {@code GET /api/v1/standards/{standardId}} (#15, RF-02 y RF-04) contra PostgreSQL con el
 * catálogo sembrado por Flyway, sin autenticación.
 */
@Testcontainers
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.security.jwt.secret=test-only-jwt-secret-0123456789abcdef",
        "app.auth.demo.enabled=false",
        "app.cors-allowed-origins=http://localhost:5173"
})
@AutoConfigureMockMvc
class StandardDetailApiTest {

    private static final String STANDARDS = "/api/v1/standards/";
    private static final MediaType PROBLEM_JSON = MediaType.APPLICATION_PROBLEM_JSON;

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
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void listadoYMapaUsanElMismoEstadoDeFuenteQueLaFicha() throws Exception {
        List<Map<String, Object>> esperadas = jdbc.queryForList("""
                select n.codigo, n.estado_fuente, f.codigo as familia
                from norma n join familia f on f.id = n.familia_id
                where n.activo = true order by n.codigo, n.id""");
        var listado = mockMvc.perform(get("/api/v1/standards").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(esperadas.size())));
        for (int i = 0; i < esperadas.size(); i++) {
            listado.andExpect(jsonPath("$.content[%d].code", i).value(esperadas.get(i).get("codigo")))
                    .andExpect(jsonPath("$.content[%d].sourceStatus", i).value(esperadas.get(i).get("estado_fuente")))
                    .andExpect(jsonPath("$.content[%d].family.code", i).value(esperadas.get(i).get("familia")));
        }
        listado.andExpect(jsonPath("$.content[?(@.code == '29110-5-1-2')].sourceStatus").value("VERIFICADO"))
                .andExpect(jsonPath("$.content[?(@.code == '29110-5-1-2')].sourceVerifiedAt")
                        .value("2026-12-09T18:24:00Z"));

        mockMvc.perform(get("/api/v1/catalog/map"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.families[0].family.code").value("ISO-IEC-29110"))
                .andExpect(jsonPath("$.families[0].standards[?(@.code == '29110-5-1-2')].sourceStatus")
                        .value("VERIFICADO"));
    }

    @Test
    void fichaPublicaDevuelveElContratoCompleto() throws Exception {
        mockMvc.perform(get(STANDARDS + idDe("29110-5-1-2")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.code").value("29110-5-1-2"))
                .andExpect(jsonPath("$.title").value("Guía del Perfil Básico"))
                .andExpect(jsonPath("$.edition").value("2011"))
                .andExpect(jsonPath("$.documentType").value("GUIA"))
                .andExpect(jsonPath("$.accessType").value("VERIFICAR"))
                .andExpect(jsonPath("$.sourceStatus").value("VERIFICADO"))
                .andExpect(jsonPath("$.sourceVerifiedAt").value("2026-12-09T18:24:00Z"))
                .andExpect(jsonPath("$.officialUrl").value("https://www.iso.org/standard/51153.html"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.family.code").value("ISO-IEC-29110"))
                .andExpect(jsonPath("$.family.name").value("ISO/IEC 29110"))
                .andExpect(jsonPath("$.family.id").value(notNullValue()))
                .andExpect(jsonPath("$.audience").value(not("")))
                .andExpect(jsonPath("$.purpose").value(not("")))
                .andExpect(jsonPath("$.introduction").value(not("")))
                .andExpect(jsonPath("$.contentSummary").value(not("")))
                .andExpect(jsonPath("$.sourceCitation").value(startsWith(
                        "International Organization for Standardization & International Electrotechnical Commission. (2011).")))
                // Salientes primero, luego entrantes con su forma inversa; cada grupo por código.
                .andExpect(jsonPath("$.relatedStandards", hasSize(5)))
                .andExpect(jsonPath("$.relatedStandards[0].code").value("29110-4-1"))
                .andExpect(jsonPath("$.relatedStandards[0].relationType").value("GUIA_DE"))
                .andExpect(jsonPath("$.relatedStandards[0].title").value(notNullValue()))
                .andExpect(jsonPath("$.relatedStandards[0].description").value(containsString("Perfil Básico")))
                .andExpect(jsonPath("$.relatedStandards[1].code").value("29110-5-1-1"))
                .andExpect(jsonPath("$.relatedStandards[1].relationType").value("AMPLIA"))
                .andExpect(jsonPath("$.relatedStandards[2].code").value("29110-5-1-3"))
                .andExpect(jsonPath("$.relatedStandards[2].relationType").value("AMPLIADA_POR"))
                .andExpect(jsonPath("$.relatedStandards[3].code").value("29110-5-4"))
                .andExpect(jsonPath("$.relatedStandards[3].relationType").value("COMPLEMENTADA_POR"))
                .andExpect(jsonPath("$.relatedStandards[4].code").value("29110-5-6-2"))
                .andExpect(jsonPath("$.relatedStandards[4].relationType").value("COMPLEMENTADA_POR"));
    }

    @Test
    void todasLasPartesTienenFichaConFuenteEnlaceYRelaciones() throws Exception {
        List<Map<String, Object>> normas = jdbc.queryForList("SELECT id, codigo FROM norma ORDER BY codigo");
        assertEquals(14, normas.size());
        for (Map<String, Object> norma : normas) {
            mockMvc.perform(get(STANDARDS + norma.get("id")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(norma.get("codigo")))
                    .andExpect(jsonPath("$.officialUrl").value(startsWith("https://www.iso.org/standard/")))
                    .andExpect(jsonPath("$.accessType").value(notNullValue()))
                    .andExpect(jsonPath("$.sourceStatus").value("VERIFICADO"))
                    .andExpect(jsonPath("$.sourceCitation").value(containsString("International Organization")))
                    .andExpect(jsonPath("$.contentSummary").value(not("")))
                    .andExpect(jsonPath("$.relatedStandards").isNotEmpty())
                    .andExpect(jsonPath("$.relatedStandards[*].code", everyItem(not(norma.get("codigo")))));
        }
    }

    @Test
    void normaInexistenteDevuelve404ProblemDetail() throws Exception {
        mockMvc.perform(get(STANDARDS + "999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("https://isoguia.local/errors/not-found"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.instance").value(STANDARDS + "999999"));
    }

    @Test
    void identificadorNoNumericoDevuelve400ProblemDetail() throws Exception {
        mockMvc.perform(get(STANDARDS + "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void normaInactivaNoSeExponeNiApareceComoRelacionada() throws Exception {
        Long agil = idDe("29110-5-4");
        jdbc.update("UPDATE norma SET activo = FALSE WHERE id = ?", agil);
        try {
            mockMvc.perform(get(STANDARDS + agil))
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
            mockMvc.perform(get(STANDARDS + idDe("29110-5-1-2")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.relatedStandards", hasSize(4)))
                    .andExpect(jsonPath("$.relatedStandards[*].code", everyItem(not("29110-5-4"))));
        } finally {
            jdbc.update("UPDATE norma SET activo = TRUE WHERE id = ?", agil);
        }
    }

    @Test
    void fuentePendienteSeExponeSinFechaDeVerificacion() throws Exception {
        Long servicios = idDe("29110-5-3");
        jdbc.update("UPDATE norma SET estado_fuente = 'PENDIENTE', fuente_verificada_en = NULL WHERE id = ?",
                servicios);
        try {
            mockMvc.perform(get(STANDARDS + servicios))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.sourceStatus").value("PENDIENTE"))
                    .andExpect(jsonPath("$.sourceVerifiedAt").value(nullValue()));
        } finally {
            jdbc.update("""
                    UPDATE norma SET estado_fuente = 'VERIFICADO',
                        fuente_verificada_en = TIMESTAMP WITH TIME ZONE '2026-12-09 13:24:00-05:00'
                    WHERE id = ?""", servicios);
        }
    }

    private Long idDe(String codigo) {
        return jdbc.queryForObject("SELECT id FROM norma WHERE codigo = ?", Long.class, codigo);
    }
}
