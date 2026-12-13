package ec.edu.espe.isoguia.improvement;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/**
 * Regresión #17: una acción existente debe seguir siendo legible (con su historial)
 * cuando la respuesta deja de ser P/NC, sin habilitar escrituras.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:improvement-lifecycle;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
@Transactional
class ImprovementActionLifecycleIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;

    private RequestPostProcessor principal(long id, Rol role) {
        AuthenticatedUser user = new AuthenticatedUser(id, "Usuario " + id, "user" + id + "@example.test", role, true);
        return authentication(new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }
    private RequestPostProcessor evaluator() { return principal(8, Rol.EVALUADOR); }

    @BeforeEach void seed() {
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (1,'Admin','admin@test','hash','ADMINISTRADOR',TRUE)");
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (8,'Evaluadora','eva@test','hash','EVALUADOR',TRUE)");
        db.update("INSERT INTO familia(id,nombre,descripcion) VALUES (1,'Familia','Test')");
        db.update("INSERT INTO norma(id,familia_id,codigo,titulo,edicion,tipo,tipo_acceso,proposito,introduccion,enlace_oficial,activo) VALUES (45,1,'N-45','Norma','2026','GUIA','PAGO','P','I','https://example.test/n',TRUE)");
        db.update("INSERT INTO organizacion(id,nombre,num_personas,perfil_objetivo,activo) VALUES (12,'Org',4,'BASICO',TRUE)");
        db.update("INSERT INTO apartado(id,norma_id,codigo,nombre,orden,activo) VALUES (10,45,'P-01','Proceso',1,TRUE)");
        db.update("INSERT INTO item_verificacion(id,apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (100,10,'I-01','Ítem','Producto','EVALUADOR',1,TRUE)");
        db.update("INSERT INTO evaluacion(id,organizacion_id,norma_id,evaluador_id,iniciada_en) VALUES (500,12,45,8,CURRENT_TIMESTAMP)");
        db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,observacion,responsable_id) VALUES (500,100,'P','Hallazgo parcial',8)");
    }

    private void createAction() throws Exception {
        String due = LocalDate.now().plusDays(4).toString();
        mvc.perform(put("/api/v1/assessments/500/responses/100/improvement-action").with(evaluator())
                .contentType("application/json")
                .content("{\"description\":\"Aprobar el procedimiento\",\"finding\":\"Falta aprobación\",\"priority\":\"ALTA\",\"status\":\"EN_CURSO\",\"dueDate\":\"" + due + "\",\"observation\":\"En ejecución\"}"))
                .andExpect(status().isOk());
    }

    @Test void retainsReadAndHistoryButRejectsWriteWhenAnswerBecomesCumpleOrNoAplica() throws Exception {
        createAction();
        for (String value : new String[]{"C", "NA"}) {
            db.update("UPDATE respuesta SET valor=? WHERE evaluacion_id=500 AND item_id=100", value);

            mvc.perform(get("/api/v1/assessments/500/responses/100/improvement-action").with(evaluator()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.description").value("Aprobar el procedimiento"))
                    .andExpect(jsonPath("$.status").value("EN_CURSO"));
            mvc.perform(get("/api/v1/assessments/500/responses/100/improvement-action/history").with(evaluator()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].event").value("CREADA"))
                    .andExpect(jsonPath("$[0].detail").value(org.hamcrest.Matchers.containsString("Hallazgo: Falta aprobación")));

            mvc.perform(put("/api/v1/assessments/500/responses/100/improvement-action").with(evaluator())
                    .contentType("application/json")
                    .content("{\"description\":\"Cambio no permitido\",\"finding\":\"Hallazgo\",\"priority\":\"MEDIA\"}"))
                    .andExpect(status().isConflict());
        }
    }

    @Test void retainsReadAndHistoryButRejectsWriteWhenAssessmentIsFinalized() throws Exception {
        createAction();
        db.update("UPDATE evaluacion SET cerrada_en=CURRENT_TIMESTAMP WHERE id=500");

        mvc.perform(get("/api/v1/assessments/500/responses/100/improvement-action").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Aprobar el procedimiento"));
        mvc.perform(get("/api/v1/assessments/500/responses/100/improvement-action/history").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].event").value("CREADA"));
        mvc.perform(put("/api/v1/assessments/500/responses/100/improvement-action").with(evaluator())
                .contentType("application/json")
                .content("{\"description\":\"Cambio no permitido\",\"finding\":\"Hallazgo\",\"priority\":\"MEDIA\"}"))
                .andExpect(status().isConflict());
    }
}
