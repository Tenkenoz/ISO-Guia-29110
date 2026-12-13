package ec.edu.espe.isoguia.admin;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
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

/**
 * Integración de administración y RBAC sobre H2: CRUD real, prohibiciones por
 * rol, validaciones, baja lógica, hash de contraseña y auditoría.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:isoguia-admin;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "app.security.jwt.secret=test-only-jwt-secret-0123456789abcdef",
        "app.security.jwt.issuer=iso-guia-test",
        "app.security.jwt.access-token-ttl=PT15M",
        "app.auth.refresh-token-ttl=P7D",
        "app.auth.refresh-cookie.secure=false",
        "app.auth.demo.enabled=false",
        "app.cors-allowed-origins=http://localhost:5173"
})
@AutoConfigureMockMvc
class AdminApiIntegrationTest {

    private static final String PASSWORD = "ClaveAdministracion123";
    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;
    private static final String PROBLEM_JSON = "application/problem+json";
    private static int secuencia = 0;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarios;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate db;

    private String tokenAdmin;
    private String tokenEvaluador;

    @BeforeEach
    void preparar() throws Exception {
        db.update("delete from administracion_auditoria");
        asegurarUsuario("Administrador RBAC", "admin.rbac@test.local", Rol.ADMINISTRADOR);
        asegurarUsuario("Evaluador RBAC", "evaluador.rbac@test.local", Rol.EVALUADOR);
        asegurarUsuario("Consultor RBAC", "consultor.rbac@test.local", Rol.CONSULTOR);
        tokenAdmin = iniciarSesion("admin.rbac@test.local");
        tokenEvaluador = iniciarSesion("evaluador.rbac@test.local");
    }

    @Test
    void administradorCreaContenidoVisibleEnCatalogoYAuditoria() throws Exception {
        String sufijo = sufijo();
        long familiaId = idDe(crearFamilia("ADM-F-" + sufijo, "Familia administrativa " + sufijo), "$.id");

        long normaId = idDe(crearNorma(familiaId, "ADM-N-" + sufijo, "Norma administrativa " + sufijo), "$.id");

        MvcResult apartado = mockMvc.perform(post("/api/v1/admin/standards/" + normaId + "/sections")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("""
                                {"code":"ADM-S-%s","name":"Apartado administrativo","description":"Descripción",
                                 "sortOrder":1,"active":true}
                                """.formatted(sufijo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Descripción"))
                .andReturn();
        long apartadoId = idDe(apartado, "$.id");

        MvcResult item = mockMvc.perform(post("/api/v1/admin/sections/" + apartadoId + "/items")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("""
                                {"code":"ADM-I-%s","statement":"El equipo mantiene un registro.",
                                 "expectedEvidence":"Registro firmado","responsibleRole":"LT",
                                 "sortOrder":1,"active":true,"validationStatus":"VALIDADO"}
                                """.formatted(sufijo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statement").value("El equipo mantiene un registro."))
                .andExpect(jsonPath("$.validationStatus").value("VALIDADO"))
                .andReturn();
        long itemId = idDe(item, "$.id");

        // El catálogo público la ve sin recompilar: ficha y checklist reales.
        mockMvc.perform(get("/api/v1/standards/" + normaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("ADM-N-" + sufijo));
        mockMvc.perform(get("/api/v1/standards/" + normaId + "/checklist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("ADM-S-" + sufijo))
                .andExpect(jsonPath("$[0].items[0].code").value("ADM-I-" + sufijo));

        mockMvc.perform(get("/api/v1/admin/audit").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.resource=='ITEM' && @.resourceId==" + itemId + ")]").exists())
                .andExpect(jsonPath("$[0].actorName").value("Administrador RBAC"));

        // La actualización es efectiva y auditada.
        mockMvc.perform(put("/api/v1/admin/items/" + itemId)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("""
                                {"code":"ADM-I-%s","statement":"Enunciado actualizado.",
                                 "sortOrder":2,"active":true}
                                """.formatted(sufijo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statement").value("Enunciado actualizado."))
                .andExpect(jsonPath("$.sortOrder").value(2));

        // La baja lógica oculta el ítem del checklist público sin borrar historial.
        mockMvc.perform(delete("/api/v1/admin/items/" + itemId)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/standards/" + normaId + "/checklist"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].items").isEmpty());
    }

    @Test
    void rbACRechazaAnonimoEvaluadorYConsultorEnAdministracion() throws Exception {
        mockMvc.perform(get("/api/v1/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(result -> assertTrue(result.getResponse().getContentType().contains(PROBLEM_JSON)));

        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + tokenEvaluador))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/families")
                        .header("Authorization", "Bearer " + tokenEvaluador)
                        .contentType(JSON)
                        .content("{\"code\":\"NO-AUTORIZADO\",\"name\":\"No\"}"))
                .andExpect(status().isForbidden());

        String tokenConsultor = iniciarSesion("consultor.rbac@test.local");
        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + tokenConsultor))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").isNotEmpty());
    }

    @Test
    void crearUsuarioHasheaPasswordPermiteLoginYBloqueaAutoBaja() throws Exception {
        String correo = "nuevo.admin" + sufijo() + "@test.local";
        MvcResult creado = mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("""
                                {"fullName":"Nuevo Usuario","email":"%s","password":"%s","role":"CONSULTOR"}
                                """.formatted(correo, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(correo))
                .andExpect(jsonPath("$.role").value("CONSULTOR"))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();

        String hash = db.queryForObject(
                "select contrasena_hash from usuario where correo = ?", String.class, correo);
        assertNotNull(hash);
        assertNotEquals(PASSWORD, hash);
        assertTrue(hash.startsWith("$2"), "BCrypt debe generar un hash verificable");
        assertTrue(passwordEncoder.matches(PASSWORD, hash));

        String tokenNuevo = iniciarSesion(correo);
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + tokenNuevo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(correo))
                .andExpect(jsonPath("$.role").value("CONSULTOR"));

        long usuarioId = idDe(creado, "$.id");
        mockMvc.perform(put("/api/v1/admin/users/" + usuarioId)
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("""
                                {"fullName":"Nuevo Usuario","email":"%s","role":"EVALUADOR","active":true}
                                """.formatted(correo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("EVALUADOR"));

        mockMvc.perform(patch("/api/v1/admin/users/" + usuarioId + "/status")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(JSON)
                        .content("{\"email\":\"" + correo + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());

        long adminId = db.queryForObject(
                "select id from usuario where correo = ?", Long.class, "admin.rbac@test.local");
        mockMvc.perform(patch("/api/v1/admin/users/" + adminId + "/status")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("No puede quitarse")));
    }

    @Test
    void validacionesYConflictosNoFiltranDetallesSQL() throws Exception {
        String sufijo = sufijo();
        long familiaId = idDe(crearFamilia("ADM-C-" + sufijo, "Familia conflicto " + sufijo), "$.id");
        crearNorma(familiaId, "ADM-CN-" + sufijo, "Norma conflicto " + sufijo);

        mockMvc.perform(post("/api/v1/admin/families")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("{\"code\":\"ADM-C-" + sufijo + "\",\"name\":\"Duplicada\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/admin/families/" + familiaId)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("contiene normas")));

        mockMvc.perform(post("/api/v1/admin/standards")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("""
                                {"familyId":%d,"code":"ADM-X-%s","title":"Inválida","edition":"2026",
                                 "documentType":"GUIA","officialUrl":"https://example.test/norma",
                                 "accessType":"GRATUITO","sourceCitation":"Fuente",
                                 "sourceStatus":"VERIFICADO","active":true}
                                """.formatted(familiaId, sufijo)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("sourceVerifiedAt"));

        mockMvc.perform(post("/api/v1/admin/families")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("{\"code\":\"\",\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isArray());

        long normaId = db.queryForObject(
                "select id from norma where codigo = ?", Long.class, "ADM-CN-" + sufijo);
        mockMvc.perform(delete("/api/v1/admin/standards/" + normaId)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/standards/" + normaId))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/admin/standards/" + normaId)
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void editarEvidenciaEsperadaNoSobrescribeProductoEsperado() throws Exception {
        long familia = idDe(crearFamilia("ADM-EP-" + sufijo(), "Familia evidencia"), "$.id");
        long norma = idDe(crearNorma(familia, "ADM-EN-" + sufijo(), "Norma evidencia"), "$.id");
        db.update("INSERT INTO apartado(norma_id,codigo,nombre,orden,activo) VALUES (?, 'EP', 'Apartado', 1, TRUE)", norma);
        Long apartado = db.queryForObject("select id from apartado where norma_id=? and codigo='EP'", Long.class, norma);
        // Los dos campos del dominio contienen información distinta y deben conservarse.
        db.update("INSERT INTO item_verificacion(apartado_id,codigo,enunciado,producto_esperado,evidencia_esperada,orden,activo) VALUES (?, 'EP-1', 'Ítem', 'Plan del proyecto', 'Acta de revisión', 1, TRUE)", apartado);
        Long item = db.queryForObject("select id from item_verificacion where apartado_id=? and codigo='EP-1'", Long.class, apartado);
        mockMvc.perform(get("/api/v1/admin/sections/" + apartado + "/items").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].expectedEvidence").value("Acta de revisión"));
        mockMvc.perform(put("/api/v1/admin/items/" + item).header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON).content("{\"code\":\"EP-1\",\"statement\":\"Ítem editado\",\"sortOrder\":1,\"expectedEvidence\":\"Acta aprobada\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.expectedEvidence").value("Acta aprobada"));
        org.junit.jupiter.api.Assertions.assertEquals("Plan del proyecto", db.queryForObject("select producto_esperado from item_verificacion where id=?", String.class, item));
        org.junit.jupiter.api.Assertions.assertEquals("Acta aprobada", db.queryForObject("select evidencia_esperada from item_verificacion where id=?", String.class, item));
    }

    private MvcResult crearFamilia(String codigo, String nombre) throws Exception {
        return mockMvc.perform(post("/api/v1/admin/families")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("""
                                {"code":"%s","name":"%s","description":"Creada por prueba","sortOrder":3}
                                """.formatted(codigo, nombre)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(codigo))
                .andExpect(jsonPath("$.sortOrder").value(3))
                .andReturn();
    }

    private MvcResult crearNorma(long familiaId, String codigo, String titulo) throws Exception {
        return mockMvc.perform(post("/api/v1/admin/standards")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(JSON)
                        .content("""
                                {"familyId":%d,"code":"%s","title":"%s","edition":"2026",
                                 "documentType":"GUIA","audience":"VSE","purpose":"Propósito",
                                 "introduction":"Introducción","contentSummary":"Resumen",
                                 "officialUrl":"https://example.test/%s",
                                 "accessType":"GRATUITO","sourceCitation":"Fuente oficial",
                                 "sourceStatus":"VERIFICADO","sourceVerifiedAt":"2026-12-12T00:00:00Z",
                                 "sortOrder":2,"active":true}
                                """.formatted(familiaId, codigo, titulo, codigo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value(codigo))
                .andExpect(jsonPath("$.family.id").value(familiaId))
                .andReturn();
    }

    private void asegurarUsuario(String nombre, String correo, Rol rol) {
        if (!usuarios.existePorCorreoNormalizado(correo)) {
            usuarios.save(new Usuario(nombre, correo, passwordEncoder.encode(PASSWORD), rol, true));
        }
    }

    private String iniciarSesion(String correo) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(JSON)
                        .content("{\"email\":\"" + correo + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(resultado.getResponse().getContentAsString(), "$.accessToken");
    }

    private long idDe(MvcResult resultado, String ruta) throws Exception {
        Number valor = JsonPath.read(resultado.getResponse().getContentAsString(), ruta);
        return valor.longValue();
    }

    private static String sufijo() {
        secuencia += 1;
        return Long.toString(System.nanoTime(), 36).substring(4) + secuencia;
    }
}
