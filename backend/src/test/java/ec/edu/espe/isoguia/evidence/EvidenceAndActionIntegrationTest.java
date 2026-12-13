package ec.edu.espe.isoguia.evidence;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:evidence-isolation;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
@Transactional
class EvidenceAndActionIntegrationTest {
    private static final Path STORE = Path.of(System.getProperty("java.io.tmpdir"), "isoguia-evidence-test").toAbsolutePath();
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) { registry.add("app.evidence-storage-path", () -> STORE.toString()); }

    private RequestPostProcessor principal(long id, Rol role) {
        AuthenticatedUser user = new AuthenticatedUser(id, "Usuario " + id, "user" + id + "@example.test", role, true);
        return authentication(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }
    private RequestPostProcessor evaluator() { return principal(8, Rol.EVALUADOR); }

    @BeforeEach void seed() {
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (1,'Admin','admin@test','hash','ADMINISTRADOR',TRUE)");
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (8,'Evaluadora','eva@test','hash','EVALUADOR',TRUE)");
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (9,'Otra','otra@test','hash','EVALUADOR',TRUE)");
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (7,'Consultora','c@test','hash','CONSULTOR',TRUE)");
        db.update("INSERT INTO familia(id,nombre,descripcion) VALUES (1,'Familia','Test')");
        db.update("INSERT INTO norma(id,familia_id,codigo,titulo,edicion,tipo,tipo_acceso,proposito,introduccion,enlace_oficial,activo) VALUES (45,1,'N-45','Norma','2026','GUIA','PAGO','P','I','https://example.test/n',TRUE)");
        db.update("INSERT INTO organizacion(id,nombre,num_personas,perfil_objetivo,activo) VALUES (12,'Org',4,'BASICO',TRUE)");
        db.update("INSERT INTO apartado(id,norma_id,codigo,nombre,orden,activo) VALUES (10,45,'P-01','Proceso',1,TRUE)");
        db.update("INSERT INTO item_verificacion(id,apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (100,10,'I-01','Ítem','Producto','EVALUADOR',1,TRUE)");
        db.update("INSERT INTO evaluacion(id,organizacion_id,norma_id,evaluador_id,iniciada_en) VALUES (500,12,45,8,CURRENT_TIMESTAMP)");
        db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,observacion,responsable_id) VALUES (500,100,'P','Hallazgo parcial',8)");
    }

    @AfterAll static void clean() throws Exception {
        if (Files.exists(STORE)) try (var files = Files.walk(STORE)) {
            files.sorted(java.util.Comparator.reverseOrder()).forEach(path -> { try { Files.deleteIfExists(path); } catch (Exception ignored) { } });
        }
    }

    @Test void persistsLinksAndActionsWithOwnerAuthorizationAndHistory() throws Exception {
        mvc.perform(post("/api/v1/assessments/500/responses/100/evidences").with(evaluator())
                .contentType("application/json").content("{\"url\":\"https://example.com/acta\",\"description\":\"Acta de revisión\",\"observation\":\"Firmada\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.type").value("ENLACE"))
                .andExpect(jsonPath("$.responsibleId").value(8)).andExpect(jsonPath("$.createdAt").exists());
        mvc.perform(get("/api/v1/assessments/500/responses/100/evidences").with(evaluator()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].description").value("Acta de revisión"));
        mvc.perform(get("/api/v1/assessments/500/responses/100/evidences").with(principal(9,Rol.EVALUADOR)))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/assessments/500/responses/100/evidences").with(evaluator())
                .contentType("application/json").content("{\"url\":\"https://localhost/private\",\"description\":\"No válido\"}"))
                .andExpect(status().isBadRequest());

        String due = LocalDate.now().plusDays(4).toString();
        mvc.perform(put("/api/v1/assessments/500/responses/100/improvement-action").with(evaluator())
                .contentType("application/json").content("{\"description\":\"Aprobar el procedimiento\",\"finding\":\"Falta aprobación\",\"priority\":\"ALTA\",\"status\":\"EN_CURSO\",\"dueDate\":\"" + due + "\",\"observation\":\"En ejecución\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("EN_CURSO"))
                .andExpect(jsonPath("$.responsibleId").value(8));
        // Una acción vencida conserva su fecha y estado si el cliente no envía status.
        String overdue = LocalDate.now().minusDays(1).toString();
        db.update("UPDATE accion_mejora SET fecha_identificacion=?,fecha_objetivo=? WHERE respuesta_id=(SELECT id FROM respuesta WHERE evaluacion_id=500 AND item_id=100)",
                LocalDate.now().minusDays(5), LocalDate.now().minusDays(1));
        mvc.perform(put("/api/v1/assessments/500/responses/100/improvement-action").with(evaluator())
                .contentType("application/json").content("{\"description\":\"Aprobar el procedimiento\",\"finding\":\"Falta aprobación\",\"priority\":\"ALTA\",\"dueDate\":\"" + overdue + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("EN_CURSO"))
                .andExpect(jsonPath("$.dueDate").value(overdue));
        mvc.perform(get("/api/v1/assessments/500/gaps").with(evaluator()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.gaps[0].improvementAction.description").value("Aprobar el procedimiento"));
        mvc.perform(get("/api/v1/assessments/500/responses/100/improvement-action/history").with(evaluator()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].event").value("CREADA"))
                .andExpect(jsonPath("$[0].detail").value(org.hamcrest.Matchers.containsString("Hallazgo: Falta aprobación")))
                .andExpect(jsonPath("$[0].detail").value(org.hamcrest.Matchers.containsString("estado: EN_CURSO")));
        mvc.perform(get("/api/v1/assessments/500/responses/100/improvement-action").with(principal(9,Rol.EVALUADOR)))
                .andExpect(status().isForbidden());
    }

    @Test void editingEvidenceAsAdminKeepsOriginalContributor() throws Exception {
        String created = mvc.perform(post("/api/v1/assessments/500/responses/100/evidences").with(evaluator())
                .contentType("application/json").content("{\"url\":\"https://example.com/acta\",\"description\":\"Original\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(java.util.regex.Pattern.compile("\\\"id\\\":(\\d+)").matcher(created).results().findFirst().orElseThrow().group(1));
        mvc.perform(put("/api/v1/evidences/{id}", id).with(principal(1, Rol.ADMINISTRADOR))
                .contentType("application/json").content("{\"description\":\"Revisada por admin\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.responsibleId").value(8));
        mvc.perform(get("/api/v1/assessments/500/responses/100/evidences").with(evaluator()))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].responsibleId").value(8));
    }

    @Test void deletingFileWaitsForDatabaseCommit() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile("file", "acta.pdf", "application/pdf", "%PDF-1.7 prueba".getBytes());
        MockMultipartFile description = new MockMultipartFile("description", "", "text/plain", "Acta".getBytes());
        String created = mvc.perform(multipart("/api/v1/assessments/500/responses/100/evidences/file")
                .file(pdf).file(description).with(evaluator()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(java.util.regex.Pattern.compile("\\\"id\\\":(\\d+)").matcher(created).results().findFirst().orElseThrow().group(1));
        String filename = db.queryForObject("SELECT ruta FROM evidencia WHERE id=?", String.class, id);
        Path stored = STORE.resolve(filename);
        org.junit.jupiter.api.Assertions.assertTrue(Files.exists(stored));
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v1/evidences/{id}", id)
                .with(evaluator())).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertTrue(Files.exists(stored), "El rollback de la transacción debe conservar el archivo");
    }

    @Test void storesPrivatePdfAndRejectsExecutableUpload() throws Exception {
        MockMultipartFile pdf = new MockMultipartFile("file", "../../acta.pdf", "application/pdf", "%PDF-1.7 test".getBytes());
        MockMultipartFile description = new MockMultipartFile("description", "", "text/plain", "Acta".getBytes());
        MockMultipartFile observation = new MockMultipartFile("observation", "", "text/plain", "Original".getBytes());
        String created = mvc.perform(multipart("/api/v1/assessments/500/responses/100/evidences/file")
                .file(pdf).file(description).file(observation).with(evaluator()))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.originalFilename").value("acta.pdf"))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(java.util.regex.Pattern.compile("\\\"id\\\":(\\d+)").matcher(created).results().findFirst().orElseThrow().group(1));
        mvc.perform(get("/api/v1/evidences/{id}/download",id).with(evaluator()))
                .andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("X-Content-Type-Options","nosniff"));
        MockMultipartFile executable = new MockMultipartFile("file", "script.exe", "application/octet-stream", "MZbad".getBytes());
        MockMultipartFile invalidDescription = new MockMultipartFile("description", "", "text/plain", "No permitido".getBytes());
        mvc.perform(multipart("/api/v1/assessments/500/responses/100/evidences/file")
                .file(executable).file(invalidDescription).with(evaluator()))
                .andExpect(status().isBadRequest());
    }

    @Test void rejectsWritesToClosedAssessments() throws Exception {
        db.update("UPDATE evaluacion SET cerrada_en=CURRENT_TIMESTAMP WHERE id=500");
        mvc.perform(post("/api/v1/assessments/500/responses/100/evidences")
                .with(evaluator()).contentType("application/json")
                .content("{\"url\":\"https://example.com/evidence\",\"description\":\"Acta\"}"))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/assessments/500/responses/100/improvement-action")
                .with(evaluator()).contentType("application/json")
                .content("{\"description\":\"Acción\",\"finding\":\"Hallazgo\",\"priority\":\"MEDIA\"}"))
                .andExpect(status().isConflict());
    }
}
