package ec.edu.espe.isoguia.organizations;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "app.security.jwt.secret=test-only-jwt-secret-0123456789abcdef",
        "app.security.jwt.issuer=iso-guia-test",
        "app.security.jwt.access-token-ttl=PT15M",
        "app.auth.refresh-token-ttl=P7D",
        "app.auth.refresh-cookie.secure=false",
        "app.auth.demo.enabled=false",
        "app.cors-allowed-origins=http://localhost:5173"
})
@AutoConfigureMockMvc
class OrganizationIntegrationTest {

    private static final String PASSWORD = "ClaveSegura123";
    private static final String ORGANIZATIONS = "/api/v1/organizations";
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String PROBLEM_JSON = "application/problem+json";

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
    void prepararUsuarios() {
        jdbcTemplate.update("delete from organizacion");
        tokens.deleteAll();
        usuarios.deleteAll();
        crearUsuario("Administradora Demo", "admin@demo.local", Rol.ADMINISTRADOR, true);
        crearUsuario("Evaluador Demo", "evaluador@demo.local", Rol.EVALUADOR, true);
        crearUsuario("Consultor Demo", "consultor@demo.local", Rol.CONSULTOR, true);
    }

    // ---------- Vertical slice 1: full admin flow with real login ----------

    @Test
    void flujoCompletoLoginCrearConsultarListarActualizarEliminarParaAdministrador() throws Exception {
        String token = iniciarSesion("admin@demo.local");

        MvcResult creado = mockMvc.perform(post(ORGANIZATIONS)
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content(cuerpoCreacion("  Organización Ejemplo  ", 12, "INTERMEDIO")))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(JSON))
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name").value("Organización Ejemplo"))
                .andExpect(jsonPath("$.teamSize").value(12))
                .andExpect(jsonPath("$.targetProfile").value("INTERMEDIO"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.createdAt", notNullValue()))
                .andExpect(jsonPath("$.updatedAt", notNullValue()))
                // Exact English camelCase wire names; no Spanish leakage.
                .andExpect(jsonPath("$.nombre").doesNotExist())
                .andExpect(jsonPath("$.num_personas").doesNotExist())
                .andExpect(jsonPath("$.perfil_objetivo").doesNotExist())
                .andExpect(jsonPath("$.creado_en").doesNotExist())
                .andReturn();

        String cuerpo = creado.getResponse().getContentAsString();
        long id = ((Number) com.jayway.jsonpath.JsonPath.read(cuerpo, "$.id")).longValue();
        String createdAt = com.jayway.jsonpath.JsonPath.read(cuerpo, "$.createdAt");
        long version = ((Number) com.jayway.jsonpath.JsonPath.read(cuerpo, "$.version")).longValue();
        assertEquals(0, version);

        // Persistence check against real SQL storage, not just the response.
        Map<String, Object> fila = jdbcTemplate.queryForMap(
                "select nombre, num_personas, perfil_objetivo, activo, version, creado_en, actualizado_en"
                        + " from organizacion where id = ?", id);
        assertEquals("Organización Ejemplo", fila.get("nombre"));
        assertEquals(12, ((Number) fila.get("num_personas")).intValue());
        assertEquals("INTERMEDIO", fila.get("perfil_objetivo"));
        assertEquals(true, fila.get("activo"));
        assertEquals(0, ((Number) fila.get("version")).longValue());

        mockMvc.perform(get(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id))
                .andExpect(jsonPath("$.name").value("Organización Ejemplo"));

        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token)
                        .queryParam("q", "ejemplo")
                        .queryParam("page", "0")
                        .queryParam("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].name").value("Organización Ejemplo"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));

        // Verify keys exactly
        MvcResult lista = mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        Map<String, Object> pagina = objectMapper.readValue(lista.getResponse().getContentAsString(), Map.class);
        assertTrue(pagina.keySet().containsAll(java.util.List.of("content", "page", "size", "totalElements", "totalPages")));
        assertEquals(5, pagina.keySet().size(), "PageMeta must have exactly the contract fields: " + pagina.keySet());

        // Update with matching optional version
        MvcResult actualizado = mockMvc.perform(put(ORGANIZATIONS + "/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content(cuerpoActualizacion("Organización Renombrada", 25, "AVANZADO", version)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Organización Renombrada"))
                .andExpect(jsonPath("$.teamSize").value(25))
                .andExpect(jsonPath("$.targetProfile").value("AVANZADO"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.createdAt").value(createdAt))
                .andReturn();

        long versionActualizada = ((Number) com.jayway.jsonpath.JsonPath.read(
                actualizado.getResponse().getContentAsString(), "$.version")).longValue();
        assertEquals(1, versionActualizada);

        // Delete = soft-deactivate, no physical delete
        mockMvc.perform(delete(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        Boolean activo = jdbcTemplate.queryForObject(
                "select activo from organizacion where id = ?", Boolean.class, id);
        assertFalse(activo, "DELETE must not physically remove the row");
        assertEquals(1, jdbcTemplate.queryForObject(
                "select count(*) from organizacion where id = ?", Integer.class, id));
        assertTrue(jdbcTemplate.queryForObject("select version from organizacion where id = ?", Long.class, id) >= 1);

        mockMvc.perform(get(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void evaluadorNoPuedeModificarNiLeerUnaOrganizacionInactivaPorPut() throws Exception {
        String admin = iniciarSesion("admin@demo.local");
        long id = crearOrganizacion(admin, "Inactiva reservada", 3, "BASICO");
        mockMvc.perform(delete(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + admin))
                .andExpect(status().isNoContent());
        String evaluador = iniciarSesion("evaluador@demo.local");
        mockMvc.perform(put(ORGANIZATIONS + "/" + id)
                        .header("Authorization", "Bearer " + evaluador)
                        .contentType(JSON).content(cuerpoCreacion("No debe cambiar", 5, "AVANZADO")))
                .andExpect(status().isNotFound());
        assertEquals("Inactiva reservada", jdbcTemplate.queryForObject(
                "select nombre from organizacion where id = ?", String.class, id));
    }

    // ---------- Vertical slice 2: all roles ----------

    @Test
    void evaluadorPuedeCrearConsultarListarYActualizarPeroNoEliminar() throws Exception {
        String token = iniciarSesion("evaluador@demo.local");
        long id = crearOrganizacion(token, "Organización Evaluador", 5, "ENTRADA");

        mockMvc.perform(get(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(put(ORGANIZATIONS + "/" + id)
                        .header("Authorization", "Bearer " + token)
                        .contentType(JSON)
                        .content(cuerpoCreacion("Organización Evaluador 2", 6, "BASICO")))
                .andExpect(status().isOk());
        mockMvc.perform(delete(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token)
                        .queryParam("includeInactive", "true"))
                .andExpect(status().isForbidden());
    }

    @Test
    void consultorSoloPuedeConsultarOrganizacionesActivas() throws Exception {
        String admin = iniciarSesion("admin@demo.local");
        long id = crearOrganizacion(admin, "Organización Consulta", 3, "BASICO");
        String token = iniciarSesion("consultor@demo.local");

        mockMvc.perform(get(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token)
                        .queryParam("includeInactive", "true"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(ORGANIZATIONS).header("Authorization", "Bearer " + token)
                        .contentType(JSON).content(cuerpoCreacion("X", 1, "ENTRADA")))
                .andExpect(status().isForbidden());
        mockMvc.perform(put(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token)
                        .contentType(JSON).content(cuerpoCreacion("X", 1, "ENTRADA")))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    // ---------- Vertical slice 3: validation 400 ----------

    @Test
    void validacionDeCreacionRechazaDatosInvalidosConProblemJson() throws Exception {
        String token = iniciarSesion("evaluador@demo.local");

        String[] cuerposInvalidos = {
                "{}",
                "{\"name\":null,\"teamSize\":1,\"targetProfile\":\"ENTRADA\"}",
                cuerpoCreacion("", 1, "ENTRADA"),
                cuerpoCreacion("   ", 1, "ENTRADA"),
                cuerpoCreacion("x".repeat(201), 1, "ENTRADA"),
                cuerpoCreacion("Valida", 0, "ENTRADA"),
                cuerpoCreacion("Valida", -1, "ENTRADA"),
                cuerpoCreacion("Valida", 10001, "ENTRADA"),
                cuerpoCreacion("Valida", 1, "OTRO"),
                cuerpoCreacion("Valida", 1, null),
                "{\"name\":\"Valida\",\"teamSize\":1.5,\"targetProfile\":\"ENTRADA\"}",
                "{\"name\":\"Valida\",\"teamSize\":null,\"targetProfile\":\"ENTRADA\"}",
                "{\"name\":\"Valida\",\"teamSize\":1}",
                "{\"name\":\"Valida\",\"targetProfile\":\"ENTRADA\"}",
                "{\"name\":\"Valida\",\"teamSize\":1,\"targetProfile\":\"ENTRADA\",",
        };

        for (String payload : cuerposInvalidos) {
            MvcResult resultado = mockMvc.perform(post(ORGANIZATIONS)
                            .header("Authorization", "Bearer " + token)
                            .contentType(JSON)
                            .content(payload))
                    .andReturn();
            assertEquals(400, resultado.getResponse().getStatus(), "payload inválido aceptado: " + payload);
            assertTrue(resultado.getResponse().getContentType().startsWith(PROBLEM_JSON),
                    "payload inválido sin problem+json: " + payload);
            String respuesta = resultado.getResponse().getContentAsString();
            assertTrue(respuesta.contains("\"status\":400"), respuesta);
            assertTrue(respuesta.contains("\"type\""), respuesta);
            assertTrue(respuesta.contains("\"title\""), respuesta);
            assertTrue(respuesta.contains("\"detail\""), respuesta);
            assertTrue(respuesta.contains("\"instance\""), respuesta);
            assertFalse(respuesta.toLowerCase().contains("organizacion.nombre"), respuesta);
            assertFalse(respuesta.toLowerCase().contains("num_personas"), respuesta);
            assertFalse(respuesta.toLowerCase().contains("sql"), respuesta);
            assertFalse(respuesta.toLowerCase().contains("jdbc"), respuesta);
            assertFalse(respuesta.toLowerCase().contains("constraint"), respuesta);
        }
    }

    @Test
    void nombreDeDoscientosCaracteresEsValidoYSeRecortaAExtremos() throws Exception {
        String token = iniciarSesion("admin@demo.local");
        // 200 after trim: padding around a 200-char name is trimmed, then measured.
        String nombre = "x".repeat(200);
        mockMvc.perform(post(ORGANIZATIONS).header("Authorization", "Bearer " + token)
                        .contentType(JSON).content(cuerpoCreacion("  " + nombre + "  ", 1, "ENTRADA")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(nombre));
    }

    @Test
    void validacionDeActualizacionRechazaDatosInvalidosConProblemJson() throws Exception {
        String token = iniciarSesion("admin@demo.local");
        long id = crearOrganizacion(token, "Original", 1, "ENTRADA");

        String[] invalidos = {
                "{}",
                cuerpoCreacion("", 1, "ENTRADA"),
                cuerpoCreacion("x".repeat(201), 1, "ENTRADA"),
                cuerpoCreacion("Valida", 0, "ENTRADA"),
                cuerpoCreacion("Valida", 10001, "ENTRADA"),
                cuerpoCreacion("Valida", 1, "OTRO"),
        };
        for (String payload : invalidos) {
            mockMvc.perform(put(ORGANIZATIONS + "/" + id)
                            .header("Authorization", "Bearer " + token)
                            .contentType(JSON).content(payload))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        }
    }

    @Test
    void paginacionYBusquedaValidanParametros() throws Exception {
        String token = iniciarSesion("admin@demo.local");

        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token).queryParam("page", "-1"))
                .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token).queryParam("page", "abc"))
                .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token).queryParam("size", "0"))
                .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token).queryParam("size", "101"))
                .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token).queryParam("size", "abc"))
                .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void paginacionDevuelvePaginasYBusquedaPorNombre() throws Exception {
        String token = iniciarSesion("admin@demo.local");
        crearOrganizacion(token, "Alfa Consultorio", 1, "ENTRADA");
        crearOrganizacion(token, "Beta Consultorio", 2, "BASICO");
        crearOrganizacion(token, "Gamma Industria", 3, "INTERMEDIO");

        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token)
                        .queryParam("q", "consultorio").queryParam("page", "0").queryParam("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.content.length()").value(1));

        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + token)
                        .queryParam("q", "consultorio").queryParam("page", "1").queryParam("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    // ---------- Vertical slice 4: 401 unauthorized ----------

    @Test
    void anonimoRecibe401ProblemJson() throws Exception {
        mockMvc.perform(get(ORGANIZATIONS)).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        mockMvc.perform(get(ORGANIZATIONS + "/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(post(ORGANIZATIONS).contentType(JSON).content(cuerpoCreacion("X", 1, "ENTRADA")))
                .andExpect(status().isUnauthorized()).andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        mockMvc.perform(put(ORGANIZATIONS + "/1").contentType(JSON).content(cuerpoCreacion("X", 1, "ENTRADA")))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete(ORGANIZATIONS + "/1")).andExpect(status().isUnauthorized());
    }

    // ---------- Vertical slice 5: 404 missing ----------

    @Test
    void recursosInexistentesDevuelven404() throws Exception {
        String admin = iniciarSesion("admin@demo.local");
        String eval = iniciarSesion("evaluador@demo.local");

        mockMvc.perform(get(ORGANIZATIONS + "/999999").header("Authorization", "Bearer " + admin))
                .andExpect(status().isNotFound()).andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        mockMvc.perform(get(ORGANIZATIONS + "/999999").header("Authorization", "Bearer " + eval))
                .andExpect(status().isNotFound());
        mockMvc.perform(put(ORGANIZATIONS + "/999999").header("Authorization", "Bearer " + admin)
                        .contentType(JSON).content(cuerpoCreacion("X", 1, "ENTRADA")))
                .andExpect(status().isNotFound()).andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        mockMvc.perform(delete(ORGANIZATIONS + "/999999").header("Authorization", "Bearer " + admin))
                .andExpect(status().isNotFound()).andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    // ---------- Vertical slice 6: version 409 ----------

    @Test
    void versionObsoletaProduce409YVersionOpcionalSeValidaCuandoSeEnvia() throws Exception {
        String token = iniciarSesion("admin@demo.local");
        long id = crearOrganizacion(token, "Concurrencia", 1, "ENTRADA");

        // No version supplied: allowed.
        mockMvc.perform(put(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token)
                        .contentType(JSON).content(cuerpoCreacion("Concurrencia 1", 2, "BASICO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1));

        // Stale version: rejected with 409 conflict, no SQL details.
        MvcResult conflicto = mockMvc.perform(put(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token)
                        .contentType(JSON).content(cuerpoActualizacion("Concurrencia 2", 3, "AVANZADO", 0L)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andReturn();
        String respuesta = conflicto.getResponse().getContentAsString();
        assertFalse(respuesta.toLowerCase().contains("sql"), respuesta);
        assertFalse(respuesta.toLowerCase().contains("version="), respuesta);

        // Matching current version: accepted.
        mockMvc.perform(put(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token)
                        .contentType(JSON).content(cuerpoActualizacion("Concurrencia 2", 3, "AVANZADO", 1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2));

        // Another stale attempt against the older version.
        mockMvc.perform(put(ORGANIZATIONS + "/" + id).header("Authorization", "Bearer " + token)
                        .contentType(JSON).content(cuerpoActualizacion("Concurrencia 3", 4, "ENTRADA", 1L)))
                .andExpect(status().isConflict());
    }

    // ---------- Vertical slice 7: includeInactive rules ----------

    @Test
    void includeInactiveSoloAdministradorYSoloMuestraInactivasCuandoSeSolicita() throws Exception {
        String admin = iniciarSesion("admin@demo.local");
        long activa = crearOrganizacion(admin, "Activa Org", 1, "ENTRADA");
        long inactiva = crearOrganizacion(admin, "Inactiva Org", 1, "ENTRADA");
        mockMvc.perform(delete(ORGANIZATIONS + "/" + inactiva).header("Authorization", "Bearer " + admin))
                .andExpect(status().isNoContent());

        // Non-admin inactive not exposed on detail
        String consultor = iniciarSesion("consultor@demo.local");
        mockMvc.perform(get(ORGANIZATIONS + "/" + inactiva).header("Authorization", "Bearer " + consultor))
                .andExpect(status().isNotFound());
        String evaluador = iniciarSesion("evaluador@demo.local");
        mockMvc.perform(get(ORGANIZATIONS + "/" + inactiva).header("Authorization", "Bearer " + evaluador))
                .andExpect(status().isNotFound());
        mockMvc.perform(get(ORGANIZATIONS + "/" + inactiva).header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false));

        // Default list hides inactive for everyone
        for (String t : new String[]{admin, evaluador, consultor}) {
            mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + t))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[?(@.id == " + inactiva + ")]").isEmpty());
        }

        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + admin).queryParam("includeInactive", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == " + inactiva + ")]").isNotEmpty())
                .andExpect(jsonPath("$.content[?(@.id == " + activa + ")]").isNotEmpty());
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + admin).queryParam("includeInactive", "true")
                        .queryParam("q", "Inactiva"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + evaluador).queryParam("includeInactive", "true"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(ORGANIZATIONS).header("Authorization", "Bearer " + consultor).queryParam("includeInactive", "true"))
                .andExpect(status().isForbidden());
    }

    // ---------- helpers ----------

    private void crearUsuario(String nombre, String correo, Rol rol, boolean activo) {
        usuarios.save(new Usuario(nombre, correo, passwordEncoder.encode(PASSWORD), rol, activo));
    }

    private String iniciarSesion(String correo) throws Exception {
        String payload = objectMapper.writeValueAsString(Map.of("email", correo, "password", PASSWORD));
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content(payload))
                .andExpect(status().isOk())
                .andReturn();
        return com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private String cuerpoCreacion(String name, Integer teamSize, String targetProfile) throws Exception {
        // Build raw JSON preserving nulls; invalid types are tested with raw strings.
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"name\":").append(name == null ? "null" : objectMapper.writeValueAsString(name)).append(',');
        sb.append("\"teamSize\":").append(teamSize == null ? "null" : teamSize).append(',');
        sb.append("\"targetProfile\":").append(targetProfile == null ? "null" : objectMapper.writeValueAsString(targetProfile));
        sb.append('}');
        return sb.toString();
    }

    private String cuerpoActualizacion(String name, Integer teamSize, String targetProfile, Long version)
            throws Exception {
        String base = cuerpoCreacion(name, teamSize, targetProfile);
        if (version == null) return base;
        return base.substring(0, base.length() - 1) + ",\"version\":" + version + "}";
    }

    private long crearOrganizacion(String token, String name, int teamSize, String targetProfile) throws Exception {
        MvcResult result = mockMvc.perform(post(ORGANIZATIONS).header("Authorization", "Bearer " + token)
                        .contentType(JSON).content(cuerpoCreacion(name, teamSize, targetProfile)))
                .andExpect(status().isCreated())
                .andReturn();
        return ((Number) com.jayway.jsonpath.JsonPath.read(
                result.getResponse().getContentAsString(), "$.id")).longValue();
    }
}
