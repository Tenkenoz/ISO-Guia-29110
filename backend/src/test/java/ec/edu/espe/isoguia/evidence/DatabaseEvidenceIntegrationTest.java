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

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:evidence-database;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE", "app.evidence-storage-mode=database"})
@AutoConfigureMockMvc
@Transactional
class DatabaseEvidenceIntegrationTest {
    private static final Path STORE = Path.of(System.getProperty("java.io.tmpdir"), "isoguia-evidence-database-test").toAbsolutePath();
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

    @Test void bytesSurviveWithoutFilesystemAndRespectPermissions() throws Exception {
        byte[] bytes = "Evidencia persistente con acentos áéí".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "evidencia.txt", "text/plain", bytes);
        MockMultipartFile description = new MockMultipartFile("description", "", "text/plain", "Prueba nube".getBytes());
        String created = mvc.perform(multipart("/api/v1/assessments/500/responses/100/evidences/file")
                .file(file).file(description).with(evaluator()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = db.queryForObject("SELECT id FROM evidencia WHERE descripcion='Prueba nube'", Long.class);
        org.junit.jupiter.api.Assertions.assertFalse(created.contains("contenido"));
        org.junit.jupiter.api.Assertions.assertArrayEquals(bytes,
                db.queryForObject("SELECT contenido FROM evidencia WHERE id=?", byte[].class, id));
        String key = db.queryForObject("SELECT ruta FROM evidencia WHERE id=?", String.class, id);
        org.junit.jupiter.api.Assertions.assertFalse(Files.exists(STORE.resolve(key)));
        mvc.perform(get("/api/v1/evidences/{id}/download", id).with(evaluator()))
                .andExpect(status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(bytes));
        mvc.perform(get("/api/v1/evidences/{id}/download", id).with(principal(9, Rol.EVALUADOR)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/evidences/{id}/download", id).with(principal(7, Rol.CONSULTOR)))
                .andExpect(status().isForbidden());
        // Un servicio nuevo, incluso en modo local, conserva lectura de los bytes persistidos.
        EvidenceService restarted = new EvidenceService(db, STORE.toString(), "filesystem");
        org.junit.jupiter.api.Assertions.assertArrayEquals(bytes, restarted.download(id,
                new AuthenticatedUser(8L, "Evaluadora", "eva@test", Rol.EVALUADOR, true)).bytes());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/v1/evidences/{id}", id)
                .with(evaluator())).andExpect(status().isNoContent());
        org.junit.jupiter.api.Assertions.assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM evidencia WHERE id=?", Integer.class, id));
    }

    @Test void rejectsInvalidModeAndInvalidFileBeforePersistence() throws Exception {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new EvidenceService(db, STORE.toString(), "typo"));
        MockMultipartFile file = new MockMultipartFile("file", "fake.pdf", "application/pdf", "not a pdf".getBytes());
        MockMultipartFile description = new MockMultipartFile("description", "", "text/plain", "Inválido".getBytes());
        mvc.perform(multipart("/api/v1/assessments/500/responses/100/evidences/file")
                .file(file).file(description).with(evaluator())).andExpect(status().isBadRequest());
        org.junit.jupiter.api.Assertions.assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM evidencia", Integer.class));
    }
}
