package ec.edu.espe.isoguia.reporting;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * RF-14 sobre PostgreSQL: finalizar congela el resultado, el historial filtra por días de Ecuador y
 * la comparación exige la misma organización y norma.
 */
@Testcontainers
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.security.jwt.secret=test-only-jwt-secret-0123456789abcdef",
        "app.security.jwt.issuer=iso-guia-test",
        "app.auth.demo.enabled=false"
})
@AutoConfigureMockMvc
class HistoryPostgresIntegrationTest {
    private static final String ORGANIZATION = "Historial PostgreSQL test";
    private static final String STANDARD = "HIST-PG-A";
    private static final String OTHER_STANDARD = "HIST-PG-B";
    private static final String[] EMAILS = {"hist-admin@example.test", "hist-consultor@example.test",
            "hist-eva@example.test", "hist-otra@example.test"};

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;
    @Autowired ReportingService reporting;

    private long adminId, consultorId, evaluatorId, otherEvaluatorId;
    private long organizationId, standardId, otherStandardId, sectionId, item1, item2, otherItem;

    private RequestPostProcessor as(long id, String email, Rol role) {
        AuthenticatedUser principal = new AuthenticatedUser(id, "Usuario " + role, email, role, true);
        return authentication(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
    private RequestPostProcessor admin() { return as(adminId, EMAILS[0], Rol.ADMINISTRADOR); }
    private RequestPostProcessor consultor() { return as(consultorId, EMAILS[1], Rol.CONSULTOR); }
    private RequestPostProcessor evaluator() { return as(evaluatorId, EMAILS[2], Rol.EVALUADOR); }
    private RequestPostProcessor otherEvaluator() { return as(otherEvaluatorId, EMAILS[3], Rol.EVALUADOR); }

    @BeforeEach
    void fixtures() {
        db.update("DELETE FROM evaluacion");
        db.update("DELETE FROM item_verificacion WHERE apartado_id IN (SELECT a.id FROM apartado a JOIN norma n ON n.id=a.norma_id WHERE n.codigo IN (?,?))", STANDARD, OTHER_STANDARD);
        db.update("DELETE FROM apartado WHERE norma_id IN (SELECT id FROM norma WHERE codigo IN (?,?))", STANDARD, OTHER_STANDARD);
        db.update("DELETE FROM norma WHERE codigo IN (?,?)", STANDARD, OTHER_STANDARD);
        db.update("DELETE FROM organizacion WHERE nombre=?", ORGANIZATION);
        db.update("DELETE FROM usuario WHERE correo IN (?,?,?,?)", (Object[]) EMAILS);

        String[] roles = {"ADMINISTRADOR", "CONSULTOR", "EVALUADOR", "EVALUADOR"};
        long[] ids = new long[4];
        for (int i = 0; i < 4; i++) {
            db.update("INSERT INTO usuario(nombre,correo,contrasena_hash,rol,activo) VALUES (?,?,'hash',?,TRUE)",
                    "Historial " + i, EMAILS[i], roles[i]);
            ids[i] = db.queryForObject("SELECT id FROM usuario WHERE correo=?", Long.class, EMAILS[i]);
        }
        adminId = ids[0]; consultorId = ids[1]; evaluatorId = ids[2]; otherEvaluatorId = ids[3];
        db.update("INSERT INTO organizacion(nombre,num_personas,perfil_objetivo,activo) VALUES (?,4,'BASICO',TRUE)", ORGANIZATION);
        organizationId = db.queryForObject("SELECT id FROM organizacion WHERE nombre=?", Long.class, ORGANIZATION);
        standardId = standard(STANDARD);
        otherStandardId = standard(OTHER_STANDARD);
        sectionId = section(standardId, "HIST-SEC-A");
        item1 = item(sectionId, "HIST-A-1", 1);
        item2 = item(sectionId, "HIST-A-2", 2);
        otherItem = item(section(otherStandardId, "HIST-SEC-B"), "HIST-B-1", 1);
    }

    private long standard(String code) {
        Long familyId = db.queryForObject("SELECT id FROM familia ORDER BY id LIMIT 1", Long.class);
        db.update("""
                INSERT INTO norma(familia_id,codigo,titulo,edicion,tipo,audiencia,proposito,
                                  introduccion,enlace_oficial,tipo_acceso,fuente_cita,activo)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,TRUE)
                """, familyId, code, "Norma " + code, "2026", "PERFIL", "VSE", "Propósito", "Introducción",
                "https://www.iso.org", "VERIFICAR", "Fuente sintética de prueba");
        return db.queryForObject("SELECT id FROM norma WHERE codigo=?", Long.class, code);
    }

    private long section(long standard, String code) {
        db.update("INSERT INTO apartado(norma_id,codigo,nombre,orden,activo) VALUES (?,?,'Apartado de historial',1,TRUE)", standard, code);
        return db.queryForObject("SELECT id FROM apartado WHERE norma_id=? AND codigo=?", Long.class, standard, code);
    }

    private long item(long section, String code, int order) {
        db.update("INSERT INTO item_verificacion(apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (?,?,'Ítem sintético','Salida ficticia','DEMO',?,TRUE)", section, code, order);
        return db.queryForObject("SELECT id FROM item_verificacion WHERE apartado_id=? AND codigo=?", Long.class, section, code);
    }

    private long create(RequestPostProcessor who, long standard) throws Exception {
        String body = mvc.perform(post("/api/v1/assessments").with(who).contentType("application/json")
                        .content("{\"organizationId\":" + organizationId + ",\"standardId\":" + standard + "}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("EN_PROGRESO"))
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(Pattern.compile("\"id\":(\\d+)").matcher(body).results().findFirst().orElseThrow().group(1));
    }

    private void answer(long assessment, long item, String value) throws Exception {
        mvc.perform(put("/api/v1/assessments/{id}/responses/{itemId}", assessment, item).with(evaluator())
                        .contentType("application/json").content("{\"value\":\"" + value + "\"}"))
                .andExpect(status().isOk());
    }

    /** Evaluación insertada con una fecha de inicio fija para probar filtros por día. */
    private long insert(long evaluator, long standard, String startedAtUtc) {
        return db.queryForObject("""
                INSERT INTO evaluacion(organizacion_id,norma_id,evaluador_id,iniciada_en)
                VALUES (?,?,?,CAST(? AS TIMESTAMP WITH TIME ZONE)) RETURNING id
                """, Long.class, organizationId, standard, evaluator, startedAtUtc);
    }

    @Test
    void finalizarExigeTodoRespondidoCongelaElResultadoYBloqueaCambios() throws Exception {
        long closed = create(evaluator(), standardId);
        answer(closed, item1, "C");

        mvc.perform(post("/api/v1/assessments/{id}/finalize", closed).with(evaluator()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Falta 1 ítem por responder antes de finalizar"));
        mvc.perform(post("/api/v1/assessments/{id}/finalize", closed).with(consultor()))
                .andExpect(status().isForbidden());

        answer(closed, item2, "P");
        mvc.perform(post("/api/v1/assessments/{id}/finalize", closed).with(otherEvaluator()))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/assessments/{id}/finalize", closed).with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(closed))
                .andExpect(jsonPath("$.status").value("FINALIZADA"))
                .andExpect(jsonPath("$.finalizedAt").exists());

        Map<String, Object> stored = db.queryForMap(
                "SELECT porcentaje,estado,total_items,cumple,parcial,no_cumple,no_aplica FROM evaluacion WHERE id=?", closed);
        assertEquals(0, new BigDecimal("75.00").compareTo((BigDecimal) stored.get("porcentaje")));
        assertEquals("EN_PROGRESO", stored.get("estado"));
        assertEquals(2, stored.get("total_items"));
        assertEquals(1, stored.get("cumple"));
        assertEquals(1, stored.get("parcial"));

        mvc.perform(put("/api/v1/assessments/{id}/responses/{itemId}", closed, item1).with(evaluator())
                        .contentType("application/json").content("{\"value\":\"NC\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La evaluación está finalizada y no admite cambios"));
        mvc.perform(post("/api/v1/assessments/{id}/finalize", closed).with(evaluator()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La evaluación ya está finalizada"));

        long open = create(evaluator(), standardId);
        answer(open, item1, "C");
        // Cambio de checklist después de finalizar: la cerrada conserva su resultado; la abierta, no.
        item(sectionId, "HIST-A-3", 3);

        mvc.perform(get("/api/v1/assessments/{id}/metrics", closed).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(75.0))
                .andExpect(jsonPath("$.state").value("EN_PROGRESO"))
                .andExpect(jsonPath("$.counts.totalItems").value(2))
                .andExpect(jsonPath("$.bySection[0].applicableItems").value(2))
                .andExpect(jsonPath("$.bySection[0].percentage").value(75.0));
        mvc.perform(get("/api/v1/assessments/{id}/metrics", open).with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(closeTo(33.333, 0.01), Double.class))
                .andExpect(jsonPath("$.counts.totalItems").value(3))
                .andExpect(jsonPath("$.bySection[0].applicableItems").value(3));

        mvc.perform(get("/api/v1/assessments/history").param("standardId", String.valueOf(standardId)).with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(open))
                .andExpect(jsonPath("$.content[0].status").value("EN_PROGRESO"))
                .andExpect(jsonPath("$.content[0].frozen").value(false))
                .andExpect(jsonPath("$.content[0].counts.totalItems").value(3))
                .andExpect(jsonPath("$.content[1].id").value(closed))
                .andExpect(jsonPath("$.content[1].status").value("FINALIZADA"))
                .andExpect(jsonPath("$.content[1].frozen").value(true))
                .andExpect(jsonPath("$.content[1].percentage").value(75.0))
                .andExpect(jsonPath("$.content[1].organization.name").value(ORGANIZATION))
                .andExpect(jsonPath("$.content[1].standard.code").value(STANDARD));

        mvc.perform(get("/api/v1/dashboard").param("organizationId", String.valueOf(organizationId))
                        .param("standardId", String.valueOf(standardId)).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.standards[0].trend[0].assessmentId").value(closed))
                .andExpect(jsonPath("$.standards[0].trend[0].percentage").value(75.0))
                .andExpect(jsonPath("$.standards[0].trend[1].percentage").value(closeTo(33.333, 0.01), Double.class));

        mvc.perform(get("/api/v1/assessments/compare").param("baseId", String.valueOf(closed))
                        .param("targetId", String.valueOf(open)).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base.id").value(closed))
                .andExpect(jsonPath("$.target.id").value(open))
                .andExpect(jsonPath("$.percentageDifference").value(closeTo(-41.667, 0.01), Double.class))
                .andExpect(jsonPath("$.stateChanged").value(true))
                .andExpect(jsonPath("$.trend").value("RETROCESO"));
    }

    @Test
    void reabrirConservaElResultadoAnteriorYPermiteVolverAFinalizar() throws Exception {
        long id = create(evaluator(), standardId);
        answer(id, item1, "C");
        answer(id, item2, "C");
        mvc.perform(post("/api/v1/assessments/{id}/finalize", id).with(evaluator()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FINALIZADA"));

        String reopen = "/api/v1/assessments/{id}/reopen";
        String reason = "{\"reason\":\"Corregir el ítem 2 tras la revisión\"}";
        mvc.perform(post(reopen, id).with(consultor()).contentType("application/json").content(reason))
                .andExpect(status().isForbidden());
        mvc.perform(post(reopen, id).with(otherEvaluator()).contentType("application/json").content(reason))
                .andExpect(status().isForbidden());
        mvc.perform(post(reopen, id).with(evaluator()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Indique el motivo de la reapertura"));
        mvc.perform(post(reopen, id).with(evaluator()).contentType("application/json").content("{\"reason\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(post(reopen, id).with(evaluator()).contentType("application/json").content(reason))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EN_PROGRESO"))
                .andExpect(jsonPath("$.finalizedAt").doesNotExist());
        mvc.perform(post(reopen, id).with(evaluator()).contentType("application/json").content(reason))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("La evaluación no está finalizada"));

        answer(id, item2, "P");
        mvc.perform(get("/api/v1/assessments/history").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.content[0].status").value("EN_PROGRESO"))
                .andExpect(jsonPath("$.content[0].frozen").value(false))
                .andExpect(jsonPath("$.content[0].percentage").value(75.0))
                .andExpect(jsonPath("$.content[0].reopenings.length()").value(1))
                .andExpect(jsonPath("$.content[0].reopenings[0].reason").value("Corregir el ítem 2 tras la revisión"))
                .andExpect(jsonPath("$.content[0].reopenings[0].reopenedById").value(evaluatorId))
                .andExpect(jsonPath("$.content[0].reopenings[0].previousPercentage").value(100.0))
                .andExpect(jsonPath("$.content[0].reopenings[0].previousState").value("CONFORME"))
                .andExpect(jsonPath("$.content[0].reopenings[0].previousFinalizedAt").exists());

        mvc.perform(post("/api/v1/assessments/{id}/finalize", id).with(evaluator()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FINALIZADA"));
        mvc.perform(post(reopen, id).with(admin()).contentType("application/json")
                        .content("{\"reason\":\"Revisión del administrador\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/assessments/history").with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].reopenings.length()").value(2))
                .andExpect(jsonPath("$.content[0].reopenings[1].reopenedById").value(adminId))
                .andExpect(jsonPath("$.content[0].reopenings[1].previousPercentage").value(75.0))
                .andExpect(jsonPath("$.content[0].reopenings[1].previousState").value("EN_PROGRESO"));
        assertEquals(2, db.queryForObject("SELECT COUNT(*) FROM evaluacion_reapertura WHERE evaluacion_id=?",
                Integer.class, id));
    }

    @Test
    void historialFiltraPorDiaDeEcuadorEstadoYPermisos() throws Exception {
        // 2026-12-13T01:30Z es el 12/12/2026 20:30 en Ecuador (UTC-5).
        long lateEvening = insert(evaluatorId, standardId, "2026-12-13T01:30:00Z");
        long nextDay = insert(evaluatorId, standardId, "2026-12-13T06:00:00Z");
        long otherOwner = insert(otherEvaluatorId, standardId, "2026-11-01T15:00:00Z");
        long finalized = insert(evaluatorId, otherStandardId, "2026-10-01T15:00:00Z");
        db.update("""
                UPDATE evaluacion SET cerrada_en=CAST('2026-10-02T15:00:00Z' AS TIMESTAMP WITH TIME ZONE),
                       porcentaje=100,estado='CONFORME',total_items=1,cumple=1,parcial=0,no_cumple=0,no_aplica=0
                WHERE id=?
                """, finalized);

        mvc.perform(get("/api/v1/assessments/history").param("from", "2026-12-12").param("to", "2026-12-12").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(lateEvening));
        mvc.perform(get("/api/v1/assessments/history").param("from", "2026-12-13").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(nextDay));

        mvc.perform(get("/api/v1/assessments/history").param("organizationId", String.valueOf(organizationId)).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(4))
                .andExpect(jsonPath("$.content[0].id").value(nextDay))
                .andExpect(jsonPath("$.content[3].id").value(finalized));
        mvc.perform(get("/api/v1/assessments/history").with(otherEvaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(otherOwner))
                .andExpect(jsonPath("$.content[0].evaluatorId").value(otherEvaluatorId));

        mvc.perform(get("/api/v1/assessments/history").param("status", "FINALIZADA").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(finalized))
                .andExpect(jsonPath("$.content[0].frozen").value(true))
                .andExpect(jsonPath("$.content[0].percentage").value(100.0))
                .andExpect(jsonPath("$.content[0].state").value("CONFORME"))
                .andExpect(jsonPath("$.content[0].counts.totalItems").value(1));
        mvc.perform(get("/api/v1/assessments/history").param("standardId", String.valueOf(otherStandardId)).with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].standard.code").value(OTHER_STANDARD));

        mvc.perform(get("/api/v1/assessments/history").param("from", "2026-12-13").param("to", "2026-12-12").with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/assessments/history").param("status", "CERRADA").with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/assessments/history"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void historialPaginaDeLaMasRecienteALaMasAntiguaYValidaPageYSize() throws Exception {
        long oldest = insert(evaluatorId, standardId, "2026-11-01T15:00:00Z");
        long middle = insert(evaluatorId, standardId, "2026-11-02T15:00:00Z");
        long newest = insert(evaluatorId, standardId, "2026-11-03T15:00:00Z");
        String history = "/api/v1/assessments/history";

        mvc.perform(get(history).param("size", "2").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(newest))
                .andExpect(jsonPath("$.content[1].id").value(middle));
        mvc.perform(get(history).param("page", "1").param("size", "2").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(oldest));
        mvc.perform(get(history).param("page", "2").param("size", "2").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content.length()").value(0));

        mvc.perform(get(history).param("size", "0").with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("size debe estar entre 1 y 100"));
        mvc.perform(get(history).param("size", "101").with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(get(history).param("page", "-1").with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("page debe ser 0 o mayor"));
    }

    @Test
    void finalizarSinItemsAplicablesCongelaSinAplicablesYNoInventaDiferencias() throws Exception {
        long allNa = create(evaluator(), standardId);
        answer(allNa, item1, "NA");
        answer(allNa, item2, "NA");
        mvc.perform(post("/api/v1/assessments/{id}/finalize", allNa).with(evaluator()))
                .andExpect(status().isOk());

        Map<String, Object> stored = db.queryForMap("SELECT porcentaje,estado,no_aplica FROM evaluacion WHERE id=?", allNa);
        assertNull(stored.get("porcentaje"));
        assertEquals("SIN_APLICABLES", stored.get("estado"));
        assertEquals(2, stored.get("no_aplica"));

        long open = create(evaluator(), standardId);
        answer(open, item1, "C");

        mvc.perform(get("/api/v1/assessments/{id}/metrics", allNa).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(nullValue()))
                .andExpect(jsonPath("$.state").value("SIN_ITEMS_APLICABLES"))
                .andExpect(jsonPath("$.counts.na").value(2))
                .andExpect(jsonPath("$.counts.applicableItems").value(0));
        mvc.perform(get("/api/v1/assessments/history").param("status", "FINALIZADA").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(allNa))
                .andExpect(jsonPath("$.content[0].frozen").value(true))
                .andExpect(jsonPath("$.content[0].percentage").value(nullValue()))
                .andExpect(jsonPath("$.content[0].state").value("SIN_ITEMS_APLICABLES"))
                .andExpect(jsonPath("$.content[0].counts.na").value(2));
        mvc.perform(get("/api/v1/assessments/compare").param("baseId", String.valueOf(allNa))
                        .param("targetId", String.valueOf(open)).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentageDifference").value(nullValue()))
                .andExpect(jsonPath("$.trend").value(nullValue()))
                .andExpect(jsonPath("$.stateChanged").value(true));
    }

    @Test
    void filasCerradasSinResultadoCompletoSeCalculanEnVivoYSePuedenReabrir() throws Exception {
        // Cerrada antes de RF-14: tiene cerrada_en pero no guardó estado ni conteos.
        long legacy = create(evaluator(), standardId);
        answer(legacy, item1, "C");
        answer(legacy, item2, "P");
        db.update("UPDATE evaluacion SET cerrada_en=CURRENT_TIMESTAMP WHERE id=?", legacy);
        // Columnas a medias (estado y porcentaje sin conteos): no se leen como resultado congelado.
        long partial = create(evaluator(), standardId);
        answer(partial, item1, "C");
        answer(partial, item2, "C");
        db.update("UPDATE evaluacion SET cerrada_en=CURRENT_TIMESTAMP,porcentaje=10,estado='EN_INICIO' WHERE id=?", partial);

        mvc.perform(get("/api/v1/assessments/history").param("status", "FINALIZADA").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(partial))
                .andExpect(jsonPath("$.content[0].status").value("FINALIZADA"))
                .andExpect(jsonPath("$.content[0].frozen").value(false))
                .andExpect(jsonPath("$.content[0].percentage").value(100.0))
                .andExpect(jsonPath("$.content[0].state").value("CONFORME"))
                .andExpect(jsonPath("$.content[1].id").value(legacy))
                .andExpect(jsonPath("$.content[1].frozen").value(false))
                .andExpect(jsonPath("$.content[1].percentage").value(75.0))
                .andExpect(jsonPath("$.content[1].counts.totalItems").value(2))
                .andExpect(jsonPath("$.content[1].counts.c").value(1))
                .andExpect(jsonPath("$.content[1].counts.p").value(1));
        mvc.perform(get("/api/v1/assessments/{id}/metrics", legacy).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(75.0))
                .andExpect(jsonPath("$.counts.totalItems").value(2))
                .andExpect(jsonPath("$.bySection[0].applicableItems").value(2));

        mvc.perform(post("/api/v1/assessments/{id}/reopen", legacy).with(evaluator()).contentType("application/json")
                        .content("{\"reason\":\"Completar el resultado de una evaluación antigua\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EN_PROGRESO"));
        mvc.perform(get("/api/v1/assessments/history").param("status", "EN_PROGRESO").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(legacy))
                .andExpect(jsonPath("$.content[0].reopenings[0].previousFinalizedAt").exists())
                .andExpect(jsonPath("$.content[0].reopenings[0].previousPercentage").value(nullValue()))
                .andExpect(jsonPath("$.content[0].reopenings[0].previousState").value(nullValue()));
    }

    @Test
    void finalizadaConservaDesgloseBrechasEInformeAunqueCambieElChecklist() throws Exception {
        long id = create(evaluator(), standardId);
        answer(id, item1, "C");
        answer(id, item2, "P");
        mvc.perform(post("/api/v1/assessments/{id}/finalize", id).with(evaluator()))
                .andExpect(status().isOk());
        // Después de finalizar se desactiva un ítem respondido y se agrega uno nuevo.
        db.update("UPDATE item_verificacion SET activo=FALSE WHERE id=?", item2);
        long item3 = item(sectionId, "HIST-A-3", 3);

        mvc.perform(get("/api/v1/assessments/{id}/metrics", id).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(75.0))
                .andExpect(jsonPath("$.counts.totalItems").value(2))
                .andExpect(jsonPath("$.bySection.length()").value(1))
                .andExpect(jsonPath("$.bySection[0].percentage").value(75.0))
                .andExpect(jsonPath("$.bySection[0].applicableItems").value(2))
                .andExpect(jsonPath("$.bySection[0].p").value(1))
                .andExpect(jsonPath("$.gaps.length()").value(1))
                .andExpect(jsonPath("$.gaps[0].itemId").value(item2));
        mvc.perform(get("/api/v1/assessments/{id}/gaps", id).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gaps.length()").value(1))
                .andExpect(jsonPath("$.gaps[0].itemId").value(item2));

        AuthenticatedUser reader = new AuthenticatedUser(evaluatorId, "Usuario EVALUADOR", EMAILS[2], Rol.EVALUADOR, true);
        ReportingService.ReportData report = reporting.report(id, reader);
        assertEquals(List.of(item1, item2), report.items().stream().map(ReportingService.ReportItem::itemId).toList());
        assertEquals(75.0, report.metrics().percentage());

        // Al reabrir vuelve al checklist vigente: ítem 1 (C) e ítem 3 (sin responder).
        mvc.perform(post("/api/v1/assessments/{id}/reopen", id).with(evaluator()).contentType("application/json")
                        .content("{\"reason\":\"Revisar con el checklist actualizado\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/assessments/{id}/metrics", id).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(50.0))
                .andExpect(jsonPath("$.counts.totalItems").value(2))
                .andExpect(jsonPath("$.counts.answeredItems").value(1));
        assertEquals(List.of(item1, item3), reporting.report(id, reader).items().stream()
                .map(ReportingService.ReportItem::itemId).toList());
    }

    @Test
    void reabrirTrasDesactivarUnItemExcluyeSuRespuestaViejaDelDesgloseYDelInforme() throws Exception {
        long id = create(evaluator(), standardId);
        answer(id, item1, "C");
        answer(id, item2, "NC");
        mvc.perform(post("/api/v1/assessments/{id}/finalize", id).with(evaluator()))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/assessments/{id}/reopen", id).with(evaluator()).contentType("application/json")
                        .content("{\"reason\":\"Actualizar el checklist antes de volver a finalizar\"}"))
                .andExpect(status().isOk());
        // El ítem 2 conserva su respuesta vieja, pero deja de integrar el checklist activo.
        db.update("UPDATE item_verificacion SET activo=FALSE WHERE id=?", item2);
        mvc.perform(post("/api/v1/assessments/{id}/finalize", id).with(evaluator()))
                .andExpect(status().isOk());

        Map<String, Object> stored = db.queryForMap(
                "SELECT total_items,cumple,no_cumple FROM evaluacion WHERE id=?", id);
        assertEquals(1, stored.get("total_items"));
        assertEquals(1, stored.get("cumple"));
        assertEquals(0, stored.get("no_cumple"));

        mvc.perform(get("/api/v1/assessments/{id}/metrics", id).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(100.0))
                .andExpect(jsonPath("$.counts.totalItems").value(1))
                .andExpect(jsonPath("$.counts.nc").value(0))
                .andExpect(jsonPath("$.bySection.length()").value(1))
                .andExpect(jsonPath("$.bySection[0].applicableItems").value(1))
                .andExpect(jsonPath("$.bySection[0].c").value(1))
                .andExpect(jsonPath("$.bySection[0].nc").value(0))
                .andExpect(jsonPath("$.gaps.length()").value(0));

        AuthenticatedUser reader = new AuthenticatedUser(evaluatorId, "Usuario EVALUADOR", EMAILS[2], Rol.EVALUADOR, true);
        ReportingService.ReportData report = reporting.report(id, reader);
        assertEquals(List.of(item1), report.items().stream().map(ReportingService.ReportItem::itemId).toList());
        assertEquals(1, report.metrics().counts().totalItems());
        assertEquals(0, report.metrics().counts().nc());
    }

    @Test
    void desactivarTambienElItemRetenidoMantieneLaMembresiaCongeladaExacta() throws Exception {
        // El ítem eliminado queda antes en el orden: un recorte por cantidad elegiría su respuesta vieja.
        db.update("UPDATE item_verificacion SET orden=99 WHERE id=?", item1);
        db.update("UPDATE item_verificacion SET orden=1 WHERE id=?", item2);
        db.update("UPDATE item_verificacion SET orden=2 WHERE id=?", item1);

        long id = create(evaluator(), standardId);
        answer(id, item1, "C");
        answer(id, item2, "NC");
        mvc.perform(post("/api/v1/assessments/{id}/finalize", id).with(evaluator()))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/assessments/{id}/reopen", id).with(evaluator()).contentType("application/json")
                        .content("{\"reason\":\"Retirar el ítem 2 antes de volver a finalizar\"}"))
                .andExpect(status().isOk());
        db.update("UPDATE item_verificacion SET activo=FALSE WHERE id=?", item2);
        mvc.perform(post("/api/v1/assessments/{id}/finalize", id).with(evaluator()))
                .andExpect(status().isOk());
        // El ítem 1 fue el único miembro del segundo cierre; desactivarlo después no lo reemplaza por el ítem 2.
        db.update("UPDATE item_verificacion SET activo=FALSE WHERE id=?", item1);

        mvc.perform(get("/api/v1/assessments/{id}/metrics", id).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(100.0))
                .andExpect(jsonPath("$.counts.totalItems").value(1))
                .andExpect(jsonPath("$.counts.c").value(1))
                .andExpect(jsonPath("$.counts.nc").value(0))
                .andExpect(jsonPath("$.bySection.length()").value(1))
                .andExpect(jsonPath("$.bySection[0].applicableItems").value(1))
                .andExpect(jsonPath("$.bySection[0].c").value(1))
                .andExpect(jsonPath("$.bySection[0].nc").value(0))
                .andExpect(jsonPath("$.gaps.length()").value(0));

        AuthenticatedUser reader = new AuthenticatedUser(evaluatorId, "Usuario EVALUADOR", EMAILS[2], Rol.EVALUADOR, true);
        ReportingService.ReportData report = reporting.report(id, reader);
        assertEquals(List.of(item1), report.items().stream().map(ReportingService.ReportItem::itemId).toList());
        assertEquals(1, report.metrics().counts().totalItems());
        assertEquals(1, report.metrics().counts().c());
        assertEquals(0, report.metrics().counts().nc());
    }

    @Test
    void compararExigeMismaOrganizacionYNormaYAccesoAAmbas() throws Exception {
        long own = insert(evaluatorId, standardId, "2026-11-01T15:00:00Z");
        long ownOtherStandard = insert(evaluatorId, otherStandardId, "2026-11-02T15:00:00Z");
        long foreign = insert(otherEvaluatorId, standardId, "2026-11-03T15:00:00Z");

        mvc.perform(get("/api/v1/assessments/compare").param("baseId", String.valueOf(own))
                        .param("targetId", String.valueOf(ownOtherStandard)).with(admin()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Solo se comparan evaluaciones de la misma organización y norma"));
        mvc.perform(get("/api/v1/assessments/compare").param("baseId", String.valueOf(own))
                        .param("targetId", String.valueOf(foreign)).with(evaluator()))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/assessments/compare").param("baseId", String.valueOf(own))
                        .param("targetId", String.valueOf(own)).with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/assessments/compare").param("baseId", String.valueOf(own))
                        .param("targetId", "999999").with(admin()))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/v1/assessments/compare").param("baseId", String.valueOf(own))
                        .param("targetId", String.valueOf(foreign)).with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentageDifference").value(0.0))
                .andExpect(jsonPath("$.stateChanged").value(false))
                .andExpect(jsonPath("$.trend").value("SIN_CAMBIO"));
    }
}
