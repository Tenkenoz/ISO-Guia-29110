package ec.edu.espe.isoguia.auth;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.TokenRefrescoRepository;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import ec.edu.espe.isoguia.auth.security.JwtAuthenticationFilter;
import ec.edu.espe.isoguia.auth.web.SecurityErrorWriter;
import jakarta.servlet.http.Cookie;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "app.security.jwt.secret=test-only-jwt-secret-0123456789abcdef",
        "app.security.jwt.issuer=iso-guia-test",
        "app.security.jwt.access-token-ttl=PT15M",
        "app.auth.refresh-token-ttl=P7D",
        "app.auth.refresh-cookie.secure=false",
        "app.auth.demo.enabled=false",
        "app.cors-allowed-origins=http://localhost:5173,https://app.example.test"
})
@AutoConfigureMockMvc
@Import(AuthFlowIntegrationTest.TestSecurityConfig.class)
class AuthFlowIntegrationTest {

    private static final String PASSWORD = "ClaveSegura123";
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

    @BeforeEach
    void prepararUsuarios() {
        tokens.deleteAll();
        usuarios.deleteAll();
        crearUsuario("Administrador Demo", "admin@demo.local", Rol.ADMINISTRADOR, true);
        crearUsuario("Evaluador Demo", "evaluador@demo.local", Rol.EVALUADOR, true);
        crearUsuario("Consultor Demo", "consultor@demo.local", Rol.CONSULTOR, true);
        crearUsuario("Inactivo Demo", "inactivo@demo.local", Rol.EVALUADOR, false);
    }

    @Test
    void loginDevuelveTokenUsuarioYCookieHttpOnlySameSiteStrict() throws Exception {
        MvcResult result = login("evaluador@demo.local", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(JSON))
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.user.id", notNullValue()))
                .andExpect(jsonPath("$.user.fullName").value("Evaluador Demo"))
                .andExpect(jsonPath("$.user.email").value("evaluador@demo.local"))
                .andExpect(jsonPath("$.user.role").value("EVALUADOR"))
                .andReturn();

        String setCookie = result.getResponse().getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("refresh_token="));
        assertTrue(setCookie.contains("HttpOnly"));
        assertTrue(setCookie.contains("SameSite=Strict"));
        assertTrue(setCookie.contains("Path=/api/v1/auth"));
        assertFalse(setCookie.contains("Secure"), "La prueba local desactiva Secure de forma explícita");
        assertTrue(rawRefreshToken(result).length() >= 43, "El refresh token debe aportar al menos 256 bits");
        String hashGuardado = jdbcTemplate.queryForObject("select token_hash from token_refresco", String.class);
        assertNotNull(hashGuardado);
        assertEquals(64, hashGuardado.length());
        assertNotEquals(rawRefreshToken(result), hashGuardado);
    }

    @Test
    void meRechazaUsuarioDesactivadoDespuesDelLogin() throws Exception {
        MvcResult login = login("evaluador@demo.local", PASSWORD).andExpect(status().isOk()).andReturn();
        jdbcTemplate.update("update usuario set activo = false where correo = ?", "evaluador@demo.local");

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken(login)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void loginNormalizaElCorreoYMeDevuelveElDetalleActual() throws Exception {
        MvcResult login = login("  EVALUADOR@Demo.Local  ", PASSWORD)
                .andExpect(status().isOk())
                .andReturn();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken(login)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(JSON))
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.fullName").value("Evaluador Demo"))
                .andExpect(jsonPath("$.email").value("evaluador@demo.local"))
                .andExpect(jsonPath("$.role").value("EVALUADOR"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.createdAt", notNullValue()))
                .andExpect(jsonPath("$.lastLoginAt", notNullValue()));
    }

    @Test
    void refreshRotaElTokenYRechazaElReplayDelTokenAnterior() throws Exception {
        MvcResult login = login("evaluador@demo.local", PASSWORD).andExpect(status().isOk()).andReturn();
        String anterior = rawRefreshToken(login);

        MvcResult refresh = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", anterior)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn();

        String nuevo = rawRefreshToken(refresh);
        assertNotEquals(anterior, nuevo);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", anterior)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", nuevo)))
                .andExpect(status().isOk());
    }

    @Test
    void refreshConCookieExpiradaEs401YLimpiaLaCookie() throws Exception {
        MvcResult login = login("evaluador@demo.local", PASSWORD).andExpect(status().isOk()).andReturn();
        jdbcTemplate.update("update token_refresco set creado_en = ?, expira_en = ?",
                java.sql.Timestamp.from(java.time.Instant.now().minusSeconds(7200)),
                java.sql.Timestamp.from(java.time.Instant.now().minusSeconds(3600)));

        MvcResult refresh = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", rawRefreshToken(login))))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andReturn();

        assertCookieRefreshLimpiada(refresh);
    }

    @Test
    void refreshRevocadoEs401YLimpiaLaCookie() throws Exception {
        MvcResult login = login("evaluador@demo.local", PASSWORD).andExpect(status().isOk()).andReturn();
        String anterior = rawRefreshToken(login);

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", anterior)))
                .andExpect(status().isOk());

        MvcResult replay = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", anterior)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andReturn();

        assertCookieRefreshLimpiada(replay);
    }

    @Test
    void loginConCredencialesInvalidasNoLimpiaLaCookie() throws Exception {
        MvcResult sesion = login("evaluador@demo.local", PASSWORD)
                .andExpect(status().isOk()).andReturn();
        String refreshValido = rawRefreshToken(sesion);
        MvcResult fallo = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(JSON)
                        .cookie(new Cookie("refresh_token", refreshValido))
                        .content(credentials("evaluador@demo.local", "ClaveIncorrecta")))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andReturn();

        List<String> setCookies = fallo.getResponse().getHeaders("Set-Cookie");
        assertTrue(setCookies.isEmpty(), "Un login fallido no debe tocar la cookie de refresh: " + setCookies);
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", refreshValido)))
                .andExpect(status().isOk());
    }

    @Test
    void refreshDeUsuarioInactivoEs401() throws Exception {
        MvcResult login = login("evaluador@demo.local", PASSWORD).andExpect(status().isOk()).andReturn();
        jdbcTemplate.update("update usuario set activo = false where correo = ?", "evaluador@demo.local");

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", rawRefreshToken(login))))
                .andExpect(status().isUnauthorized());

        Integer revocados = jdbcTemplate.queryForObject(
                "select count(*) from token_refresco where revocado_en is not null", Integer.class);
        assertEquals(1, revocados, "El refresh de un usuario inactivo debe quedar revocado");
    }

    @Test
    void logoutRevocaElRefreshLimpiaLaCookieYMeSinTokenEs401() throws Exception {
        MvcResult login = login("evaluador@demo.local", PASSWORD).andExpect(status().isOk()).andReturn();
        String refresh = rawRefreshToken(login);

        MvcResult logout = mockMvc.perform(post("/api/v1/auth/logout")
                        .header("Authorization", "Bearer " + accessToken(login))
                        .cookie(new Cookie("refresh_token", refresh)))
                .andExpect(status().isNoContent())
                .andReturn();

        assertTrue(logout.getResponse().getHeader("Set-Cookie").contains("Max-Age=0"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("refresh_token", refresh)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", not(containsString("evaluador@demo.local"))));
    }

    @Test
    void credencialesInvalidasEInactivasResponden401Uniforme() throws Exception {
        login("evaluador@demo.local", "ClaveIncorrecta")
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        login("no-existe@demo.local", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
        login("inactivo@demo.local", PASSWORD)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void entradasMalformadasResponden400ProblemDetail() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(post("/api/v1/auth/login").contentType(JSON)
                        .content("{\"email\":\"evaluador@demo.local\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));

        mockMvc.perform(post("/api/v1/auth/login").contentType(JSON)
                        .content("{\"email\":\"no-es-correo\",\"password\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void rutasDesconocidasSeNieganYLasPublicasSePermiten() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/families")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/ruta-inexistente")).andExpect(status().isUnauthorized());
    }

    @Test
    void usuarioSinRolRequeridoRecibe403ProblemDetail() throws Exception {
        MvcResult consultor = login("consultor@demo.local", PASSWORD).andExpect(status().isOk()).andReturn();
        mockMvc.perform(get("/api/v1/test/secure/evaluator")
                        .header("Authorization", "Bearer " + accessToken(consultor)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", not(containsString("consultor@demo.local"))));

        MvcResult evaluador = login("evaluador@demo.local", PASSWORD).andExpect(status().isOk()).andReturn();
        mockMvc.perform(get("/api/v1/test/secure/evaluator")
                        .header("Authorization", "Bearer " + accessToken(evaluador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        mockMvc.perform(get("/api/v1/test/secure/evaluator"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void origenNoPermitidoNoPuedeIniciarSesionNiRefrescar() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login").contentType(JSON)
                        .header("Origin", "https://malicioso.example")
                        .content(credentials("evaluador@demo.local", PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));

        MvcResult login = login("evaluador@demo.local", PASSWORD)
                .andExpect(status().isOk())
                .andReturn();

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .header("Origin", "https://malicioso.example")
                        .cookie(new Cookie("refresh_token", rawRefreshToken(login))))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));
    }

    @Test
    void corsSoloPermiteOrigenesExactosConCredenciales() throws Exception {
        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

        mockMvc.perform(options("/api/v1/auth/login")
                        .header("Origin", "https://malicioso.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void tokenJwtMalformadoOFirmadoConOtroSecretoEs401() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON));

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.firma-incorrecta"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshSinCookieEs401YLimpiaLaCookie() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andReturn();

        assertCookieRefreshLimpiada(result);
    }

    private org.springframework.test.web.servlet.ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(JSON)
                .content(credentials(email, password)));
    }

    @Test
    void erroresDeValidacionNoReflejanLaContrasenaNiElValorRechazado() throws Exception {
        String marcador = "secreto-sintetico-no-reflejar";
        mockMvc.perform(post("/api/v1/auth/login").contentType(JSON)
                        .content(credentials("evaluador@demo.local", marcador + "x".repeat(129))))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("password"))
                .andExpect(jsonPath("$.errors[0].rejectedValue").doesNotExist())
                .andExpect(content().string(not(containsString(marcador))));
    }

    private String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private String accessToken(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.read(body, "$.accessToken");
    }

    private String rawRefreshToken(MvcResult result) {
        String setCookie = result.getResponse().getHeader("Set-Cookie");
        assertNotNull(setCookie);
        int start = setCookie.indexOf("refresh_token=") + "refresh_token=".length();
        int end = setCookie.indexOf(';', start);
        return end < 0 ? setCookie.substring(start) : setCookie.substring(start, end);
    }

    private void crearUsuario(String nombre, String correo, Rol rol, boolean activo) {
        usuarios.save(new Usuario(nombre, correo, passwordEncoder.encode(PASSWORD), rol, activo));
    }

    private void assertCookieRefreshLimpiada(MvcResult result) {
        List<String> setCookies = result.getResponse().getHeaders("Set-Cookie");
        assertEquals(1, setCookies.size(), "Debe emitirse exactamente una cookie de limpieza: " + setCookies);
        String cookie = setCookies.get(0);
        assertTrue(cookie.contains("refresh_token="), cookie);
        assertTrue(cookie.contains("Max-Age=0"), cookie);
        assertTrue(cookie.contains("Path=/api/v1/auth"), cookie);
        assertTrue(cookie.contains("HttpOnly"), cookie);
        assertTrue(cookie.contains("SameSite=Strict"), cookie);
    }

    /**
     * Cadena de seguridad exclusiva del classpath de pruebas para el namespace
     * reservado {@code /api/v1/test/**}. La configuración de producción ya no
     * expone este namespace; sin importar esta configuración las rutas de prueba
     * quedan denegadas por {@code anyRequest().denyAll()}.
     */
    @TestConfiguration
    static class TestSecurityConfig {

        @Bean
        @Order(1)
        SecurityFilterChain testNamespaceFilterChain(HttpSecurity http,
                                                     JwtAuthenticationFilter jwtAuthenticationFilter,
                                                     SecurityErrorWriter errorWriter) throws Exception {
            return http
                    .securityMatcher("/api/v1/test/**")
                    .csrf(AbstractHttpConfigurer::disable)
                    .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .exceptionHandling(handlers -> handlers
                            .authenticationEntryPoint((request, response, ex) ->
                                    errorWriter.unauthorized(response, request.getRequestURI()))
                            .accessDeniedHandler((request, response, ex) ->
                                    errorWriter.forbidden(response, request.getRequestURI())))
                    .authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
                    .httpBasic(AbstractHttpConfigurer::disable)
                    .formLogin(AbstractHttpConfigurer::disable)
                    .logout(AbstractHttpConfigurer::disable)
                    .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                    .build();
        }
    }

}
