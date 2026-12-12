package ec.edu.espe.isoguia.organizations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.TokenRefrescoRepository;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

/**
 * Verifica la migración V3 y la baja lógica contra PostgreSQL real con Flyway,
 * incluyendo la conservación del historial de evaluaciones.
 */
@Testcontainers
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.security.jwt.secret=test-only-jwt-secret-0123456789abcdef",
        "app.security.jwt.issuer=iso-guia-test",
        "app.security.jwt.access-token-ttl=PT15M",
        "app.auth.refresh-token-ttl=P7D",
        "app.auth.refresh-cookie.secure=false",
        "app.auth.demo.enabled=false",
        "app.cors-allowed-origins=http://localhost:5173"
})
@AutoConfigureMockMvc
class OrganizationPostgresIntegrationTest {

    private static final String PASSWORD = "ClaveSegura123";
    private static final String ORGANIZATIONS = "/api/v1/organizations";
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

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
    private UsuarioRepository usuarios;

    @Autowired
    private TokenRefrescoRepository tokens;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void preparar() {
        jdbcTemplate.update("delete from evaluacion");
        jdbcTemplate.update("delete from organizacion");
        tokens.deleteAll();
        usuarios.deleteAll();
        usuarios.save(new Usuario("Admin PostgreSQL", "admin@demo.local",
                passwordEncoder.encode(PASSWORD), Rol.ADMINISTRADOR, true));
    }

    @Test
    void catalogoPublicoUsaMigracionesYDatosRealesPostgres() throws Exception {
        mockMvc.perform(get("/api/v1/families"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].code").value("ISO-IEC-29110"));
        mockMvc.perform(get("/api/v1/standards").param("q", "29110-5-1-2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].sourceStatus").value("VERIFICADO"))
                .andExpect(jsonPath("$.content[0].sourceVerifiedAt").value("2026-12-09T18:24:00Z"));
        mockMvc.perform(get("/api/v1/catalog/map"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.families[0].standards.length()").value(14))
                .andExpect(jsonPath("$.relations.length()").value(org.hamcrest.Matchers.greaterThan(0)));
    }

    @Test
    void aplicaV3ConNombre200VersionYAuditoriaSobreFlywayExistente() {
        Integer versionTres = jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where version = '3' and success = true",
                Integer.class);
        assertEquals(1, versionTres, "V3 no quedó registrada como exitosa en PostgreSQL");

        String tipoNombre = jdbcTemplate.queryForObject(
                "select data_type from information_schema.columns"
                        + " where table_name = 'organizacion' and column_name = 'nombre'", String.class);
        Integer longitudNombre = jdbcTemplate.queryForObject(
                "select character_maximum_length from information_schema.columns"
                        + " where table_name = 'organizacion' and column_name = 'nombre'", Integer.class);
        assertEquals("character varying", tipoNombre);
        assertEquals(200, longitudNombre, "V3 debe ampliar nombre a VARCHAR(200)");

        String tipoVersion = jdbcTemplate.queryForObject(
                "select data_type from information_schema.columns"
                        + " where table_name = 'organizacion' and column_name = 'version'", String.class);
        String nuloVersion = jdbcTemplate.queryForObject(
                "select is_nullable from information_schema.columns"
                        + " where table_name = 'organizacion' and column_name = 'version'", String.class);
        assertEquals("bigint", tipoVersion);
        assertEquals("NO", nuloVersion);

        for (String auditoria : new String[]{"creado_en", "actualizado_en"}) {
            assertNotNull(jdbcTemplate.queryForObject(
                    "select data_type from information_schema.columns"
                            + " where table_name = 'organizacion' and column_name = ?",
                    String.class, auditoria), "Falta auditoría " + auditoria);
        }

        // V1 y V2 siguen intactas.
        assertEquals(1, jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where version = '1' and success = true",
                Integer.class));
        assertEquals(1, jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where version = '2' and success = true",
                Integer.class));
    }

    @Test
    void listadoSinBusquedaNoFallaYRespetaBusquedaPaginacionEInactivosEnPostgreSQL() throws Exception {
        String token = iniciarSesion();
        jdbcTemplate.update("insert into organizacion (nombre, num_personas, perfil_objetivo, activo)"
                + " values (?, ?, ?, ?)", "QA Org", 5, "BASICO", true);
        jdbcTemplate.update("insert into organizacion (nombre, num_personas, perfil_objetivo, activo)"
                + " values (?, ?, ?, ?)", "Otra Org", 7, "INTERMEDIO", true);
        jdbcTemplate.update("insert into organizacion (nombre, num_personas, perfil_objetivo, activo)"
                + " values (?, ?, ?, ?)", "QA Inactiva", 3, "BASICO", false);

        // Regresión P1: sin q el parámetro nulo se infería como bytea y lower() fallaba con SQLState 42883.
        mockMvc.perform(get(ORGANIZATIONS)
                        .param("page", "0").param("size", "100")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));

        // q vacío y sólo espacios equivalen a ausencia de búsqueda.
        mockMvc.perform(get(ORGANIZATIONS).param("q", "")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get(ORGANIZATIONS).param("q", "   ")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        // Búsqueda no vacía e insensible a mayúsculas.
        mockMvc.perform(get(ORGANIZATIONS).param("q", "qa")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("QA Org"));

        // Búsqueda sin coincidencias.
        mockMvc.perform(get(ORGANIZATIONS).param("q", "no-existe")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // Paginación e inclusión de inactivas para administrador.
        mockMvc.perform(get(ORGANIZATIONS).param("includeInactive", "true")
                        .param("page", "0").param("size", "2")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));
        mockMvc.perform(get(ORGANIZATIONS).param("includeInactive", "true")
                        .param("page", "1").param("size", "2")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void eliminarPorApiSoloDesactivaYConservaEvaluacionesEnPostgreSQL() throws Exception {
        String token = iniciarSesion();

        MvcResult creada = mockMvc.perform(post(ORGANIZATIONS)
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Organización con historial",
                                "teamSize", 9,
                                "targetProfile", "INTERMEDIO"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(0))
                .andReturn();
        long organizationId = ((Number) com.jayway.jsonpath.JsonPath.read(
                creada.getResponse().getContentAsString(), "$.id")).longValue();

        Long evaluatorId = jdbcTemplate.queryForObject(
                "select id from usuario where correo = ?", Long.class, "admin@demo.local");
        jdbcTemplate.update("insert into familia (codigo, nombre, descripcion) values (?, ?, ?)",
                "FAMILIA-HISTORIAL", "Familia historial", "Familia de prueba de historial");
        Long familiaId = jdbcTemplate.queryForObject(
                "select id from familia where nombre = ?", Long.class, "Familia historial");
        jdbcTemplate.update("""
                insert into norma (familia_id, codigo, titulo, edicion, tipo, audiencia, proposito,
                                   introduccion, enlace_oficial, tipo_acceso, fuente_cita)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, familiaId, "TEST-HIST-1", "Norma de prueba", "2026", "PERFIL", "VSE",
                "Propósito", "Introducción", "https://www.iso.org", "VERIFICAR", "Cita de prueba");
        Long normaId = jdbcTemplate.queryForObject(
                "select id from norma where codigo = ?", Long.class, "TEST-HIST-1");
        jdbcTemplate.update(
                "insert into evaluacion (organizacion_id, norma_id, evaluador_id) values (?, ?, ?)",
                organizationId, normaId, evaluatorId);
        Long evaluacionId = jdbcTemplate.queryForObject(
                "select id from evaluacion where organizacion_id = ?", Long.class, organizationId);

        mockMvc.perform(delete(ORGANIZATIONS + "/" + organizationId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        // La fila de organización permanece pero inactiva; la evaluación sigue existiendo.
        assertEquals(1, jdbcTemplate.queryForObject(
                "select count(*) from organizacion where id = ?", Integer.class, organizationId));
        assertFalse(jdbcTemplate.queryForObject(
                "select activo from organizacion where id = ?", Boolean.class, organizationId));
        assertEquals(1, jdbcTemplate.queryForObject(
                "select count(*) from evaluacion where id = ?", Integer.class, evaluacionId));
        assertEquals(organizationId, jdbcTemplate.queryForObject(
                "select organizacion_id from evaluacion where id = ?", Long.class, evaluacionId).longValue());

        mockMvc.perform(get(ORGANIZATIONS + "/" + organizationId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.version").value(1));
    }

    private String iniciarSesion() throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of("email", "admin@demo.local", "password", PASSWORD));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(payload))
                .andExpect(status().isOk())
                .andReturn();
        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }
}
