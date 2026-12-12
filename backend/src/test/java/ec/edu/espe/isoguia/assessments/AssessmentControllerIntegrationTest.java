package ec.edu.espe.isoguia.assessments;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Base H2 propia: evita colisiones de fixtures con la base compartida "isoguia"
// (por ejemplo, organización inactiva id=12 dejada por otra clase de test).
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:assessment-isolation;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
@Transactional
class AssessmentControllerIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;

    private RequestPostProcessor evaluator() {
        AuthenticatedUser principal = new AuthenticatedUser(8L,"Evaluadora","eva@example.test",Rol.EVALUADOR,true);
        return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));
    }

    @BeforeEach void seed() {
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (8,'Evaluadora','eva@example.test','hash','EVALUADOR',TRUE)");
        db.update("INSERT INTO familia(id,nombre,descripcion) VALUES (1,'Familia test','Descripción')");
        db.update("INSERT INTO norma(id,familia_id,codigo,titulo,edicion,tipo,tipo_acceso,proposito,introduccion,enlace_oficial,activo) VALUES (45,1,'29110-5-1-2','Guía','2011','GUIA','PAGO','Propósito','Intro','https://example.test',TRUE)");
        db.update("INSERT INTO organizacion(id,nombre,num_personas,perfil_objetivo,activo) VALUES (12,'Organización test',4,'BASICO',TRUE)");
        db.update("INSERT INTO apartado(id,norma_id,codigo,nombre,orden,activo) VALUES (10,45,'DEMO-01','Demo',1,TRUE)");
        db.update("INSERT INTO item_verificacion(id,apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (100,10,'DEMO-1','Ítem de prueba','Salida ficticia','DEMO',1,TRUE)");
    }

    @Test void persisteYConsultaEvaluacionRespuestaResponsableYFecha() throws Exception {
        String created = mvc.perform(post("/api/v1/assessments").with(evaluator())
                .contentType("application/json").content("{\"organizationId\":12,\"standardId\":45}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.evaluatorId").value(8))
            .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(java.util.regex.Pattern.compile("\\\"id\\\":(\\d+)").matcher(created).results()
                .findFirst().orElseThrow().group(1));

        for (String value : java.util.List.of("C","P","NC","NA")) {
            mvc.perform(put("/api/v1/assessments/{id}/responses/100",id).with(evaluator())
                    .contentType("application/json").content("{\"value\":\""+value+"\",\"observation\":\"Revisión pendiente\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.answers[0].value").value(value))
                .andExpect(jsonPath("$.answers[0].observation").value("Revisión pendiente"))
                .andExpect(jsonPath("$.answers[0].responsibleId").value(8))
                .andExpect(jsonPath("$.answers[0].answeredAt").exists());
        }
        mvc.perform(put("/api/v1/assessments/{id}/responses/100",id).with(evaluator())
                .contentType("application/json").content("{\"value\":\"INVALID\"}"))
            .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/assessments/{id}",id).with(evaluator()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.assessment.id").value(id))
            .andExpect(jsonPath("$.answers[0].value").value("NA"));
        AuthenticatedUser other = new AuthenticatedUser(9L,"Otra evaluadora","otra@example.test",Rol.EVALUADOR,true);
        mvc.perform(get("/api/v1/assessments/{id}",id).with(authentication(
                    new UsernamePasswordAuthenticationToken(other,null,other.getAuthorities()))))
            .andExpect(status().isForbidden());
        org.junit.jupiter.api.Assertions.assertEquals(1,db.queryForObject("SELECT COUNT(*) FROM respuesta WHERE evaluacion_id=? AND item_id=100",Integer.class,id));
    }
}
