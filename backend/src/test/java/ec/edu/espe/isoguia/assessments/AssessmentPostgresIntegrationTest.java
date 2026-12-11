package ec.edu.espe.isoguia.assessments;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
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

@Testcontainers
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.security.jwt.secret=test-only-jwt-secret-0123456789abcdef",
        "app.security.jwt.issuer=iso-guia-test",
        "app.auth.demo.enabled=false"
})
@AutoConfigureMockMvc
class AssessmentPostgresIntegrationTest {
    private static final String SECTION_CODE = "ASMT-PG-SEC";
    private static final String ITEM_CODE = "ASSESSMENT-PG-ITEM";
    private static final String ORGANIZATION = "Assessment PostgreSQL test";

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

    private long evaluatorId;
    private long standardId;
    private long organizationId;
    private long itemId;

    private RequestPostProcessor evaluator() {
        AuthenticatedUser principal = new AuthenticatedUser(evaluatorId,"Evaluador PostgreSQL",
                "assessment-pg@example.test",Rol.EVALUADOR,true);
        return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));
    }

    @BeforeEach
    void prepareFixtures() {
        db.update("DELETE FROM evaluacion");
        db.update("DELETE FROM item_verificacion WHERE codigo=?",ITEM_CODE);
        db.update("DELETE FROM apartado WHERE codigo=?",SECTION_CODE);
        db.update("DELETE FROM organizacion WHERE nombre=?",ORGANIZATION);
        db.update("DELETE FROM usuario WHERE correo='assessment-pg@example.test'");

        db.update("INSERT INTO usuario(nombre,correo,contrasena_hash,rol,activo) VALUES ('Evaluador PostgreSQL','assessment-pg@example.test','test-hash','EVALUADOR',TRUE)");
        evaluatorId=db.queryForObject("SELECT id FROM usuario WHERE correo='assessment-pg@example.test'",Long.class);
        db.update("INSERT INTO organizacion(nombre,num_personas,perfil_objetivo,activo) VALUES (?,4,'BASICO',TRUE)",ORGANIZATION);
        organizationId=db.queryForObject("SELECT id FROM organizacion WHERE nombre=?",Long.class,ORGANIZATION);
        standardId=db.queryForObject("SELECT id FROM norma WHERE codigo='29110-5-1-2'",Long.class);
        db.update("INSERT INTO apartado(norma_id,codigo,nombre,orden,activo) VALUES (?,?,'Sección técnica de prueba',9871,TRUE)",standardId,SECTION_CODE);
        Long sectionId=db.queryForObject("SELECT id FROM apartado WHERE norma_id=? AND codigo=?",Long.class,standardId,SECTION_CODE);
        db.update("INSERT INTO item_verificacion(apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (?,?, 'Ítem sintético de prueba','Salida ficticia','DEMO',9871,TRUE)",sectionId,ITEM_CODE);
        itemId=db.queryForObject("SELECT id FROM item_verificacion WHERE apartado_id=? AND codigo=?",Long.class,sectionId,ITEM_CODE);
    }

    @Test
    void persistsAndReloadsAssessmentAndResponseOnPostgresql() throws Exception {
        String created=mvc.perform(post("/api/v1/assessments").with(evaluator())
                        .contentType("application/json").content("{\"organizationId\":"+organizationId+",\"standardId\":"+standardId+"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.evaluatorId").value(evaluatorId))
                .andReturn().getResponse().getContentAsString();
        long assessmentId=Long.parseLong(Pattern.compile("\\\"id\\\":(\\d+)").matcher(created).results().findFirst().orElseThrow().group(1));

        mvc.perform(put("/api/v1/assessments/{id}/responses/{itemId}",assessmentId,itemId).with(evaluator())
                        .contentType("application/json").content("{\"value\":\"P\",\"observation\":\"Revisión PostgreSQL\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.answers[0].value").value("P"))
                .andExpect(jsonPath("$.answers[0].responsibleId").value(evaluatorId))
                .andExpect(jsonPath("$.answers[0].answeredAt").exists());

        mvc.perform(get("/api/v1/assessments/{id}",assessmentId).with(evaluator()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.assessment.id").value(assessmentId))
                .andExpect(jsonPath("$.answers[0].itemId").value(itemId))
                .andExpect(jsonPath("$.answers[0].observation").value("Revisión PostgreSQL"));

        org.junit.jupiter.api.Assertions.assertEquals(1,db.queryForObject(
                "SELECT COUNT(*) FROM respuesta WHERE evaluacion_id=? AND item_id=?",Integer.class,assessmentId,itemId));
    }
}
