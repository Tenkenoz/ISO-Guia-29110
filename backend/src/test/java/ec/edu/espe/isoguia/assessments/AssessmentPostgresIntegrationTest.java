package ec.edu.espe.isoguia.assessments;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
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
    private static final String EVALUATOR_EMAIL = "assessment-pg@example.test";
    private static final String OTHER_EMAIL = "assessment-pg-other@example.test";
    private static final String PASSWORD = "ClaveSegura123";
    private static final String EMPTY_STANDARD_CODE = "ASMT-PG-NO-ITEMS";
    private static final String JSON = "application/json";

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
    @Autowired PasswordEncoder passwordEncoder;
    @LocalServerPort int port;

    private long evaluatorId;
    private long standardId;
    private long organizationId;
    private long itemId;
    private long emptyStandardId;

    private RequestPostProcessor evaluator() {
        AuthenticatedUser principal = new AuthenticatedUser(evaluatorId,"Evaluador PostgreSQL",
                EVALUATOR_EMAIL,Rol.EVALUADOR,true);
        return authentication(new UsernamePasswordAuthenticationToken(principal,null,principal.getAuthorities()));
    }

    @BeforeEach
    void prepareFixtures() {
        db.update("DELETE FROM evaluacion");
        db.update("DELETE FROM item_verificacion WHERE codigo=?",ITEM_CODE);
        db.update("DELETE FROM apartado WHERE codigo=?",SECTION_CODE);
        db.update("DELETE FROM organizacion WHERE nombre=?",ORGANIZATION);
        db.update("DELETE FROM norma WHERE codigo=?",EMPTY_STANDARD_CODE);
        db.update("DELETE FROM usuario WHERE correo IN (?,?)",EVALUATOR_EMAIL,OTHER_EMAIL);

        String hash=passwordEncoder.encode(PASSWORD);
        db.update("INSERT INTO usuario(nombre,correo,contrasena_hash,rol,activo) VALUES ('Evaluador PostgreSQL',?,?,'EVALUADOR',TRUE)",EVALUATOR_EMAIL,hash);
        evaluatorId=db.queryForObject("SELECT id FROM usuario WHERE correo=?",Long.class,EVALUATOR_EMAIL);
        db.update("INSERT INTO usuario(nombre,correo,contrasena_hash,rol,activo) VALUES ('Otro Evaluador PostgreSQL',?,?,'EVALUADOR',TRUE)",OTHER_EMAIL,hash);
        db.update("INSERT INTO organizacion(nombre,num_personas,perfil_objetivo,activo) VALUES (?,4,'BASICO',TRUE)",ORGANIZATION);
        organizationId=db.queryForObject("SELECT id FROM organizacion WHERE nombre=?",Long.class,ORGANIZATION);
        standardId=db.queryForObject("SELECT id FROM norma WHERE codigo='29110-5-1-2'",Long.class);
        Long familiaId=db.queryForObject("SELECT id FROM familia ORDER BY id LIMIT 1",Long.class);
        db.update("""
                INSERT INTO norma(familia_id,codigo,titulo,edicion,tipo,audiencia,proposito,
                                  introduccion,enlace_oficial,tipo_acceso,fuente_cita,activo)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,TRUE)
                """,familiaId,EMPTY_STANDARD_CODE,"Norma sin ítems","2026","PERFIL","VSE",
                "Propósito","Introducción","https://www.iso.org","VERIFICAR","Fuente sintética de prueba");
        emptyStandardId=db.queryForObject("SELECT id FROM norma WHERE codigo=?",Long.class,EMPTY_STANDARD_CODE);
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

    @Test
    void erroresHttpRealesUsanProblemJsonSinRedespachoErrorEnPostgresql() throws Exception {
        HttpClient http=HttpClient.newHttpClient();
        String token=iniciarSesion(http,EVALUATOR_EMAIL);
        String otherToken=iniciarSesion(http,OTHER_EMAIL);

        HttpResponse<String> creada=enviar(http,"POST","/api/v1/assessments",token,
                "{\"organizationId\":"+organizationId+",\"standardId\":"+standardId+"}");
        assertEquals(201,creada.statusCode(),creada.body());
        long assessmentId=Long.parseLong(Pattern.compile("\\\"id\\\":(\\d+)")
                .matcher(creada.body()).results().findFirst().orElseThrow().group(1));

        String respuesta="/api/v1/assessments/"+assessmentId+"/responses/"+itemId;
        assertProblema(enviar(http,"PUT",respuesta,token,"{\"value\":\"INVALID\"}"),400,respuesta);
        assertProblema(enviar(http,"PUT","/api/v1/assessments/"+assessmentId+"/responses/999999",
                token,"{\"value\":\"C\"}"),400,"/api/v1/assessments/"+assessmentId+"/responses/999999");
        assertProblema(enviar(http,"PUT","/api/v1/assessments/999999/responses/"+itemId,
                token,"{\"value\":\"C\"}"),404,"/api/v1/assessments/999999/responses/"+itemId);
        assertProblema(enviar(http,"POST","/api/v1/assessments",token,
                "{\"organizationId\":999999,\"standardId\":"+standardId+"}"),404,"/api/v1/assessments");
        assertProblema(enviar(http,"POST","/api/v1/assessments",token,
                "{\"organizationId\":"+organizationId+",\"standardId\":"+emptyStandardId+"}"),
                409,"/api/v1/assessments");
        assertProblema(enviar(http,"GET","/api/v1/assessments/"+assessmentId,otherToken,null),
                403,"/api/v1/assessments/"+assessmentId);
        assertProblema(enviar(http,"GET","/api/v1/assessments/"+assessmentId,null,null),
                401,"/api/v1/assessments/"+assessmentId);

        HttpResponse<String> trasErrores=enviar(http,"GET","/api/v1/assessments/"+assessmentId,token,null);
        assertEquals(200,trasErrores.statusCode(),trasErrores.body());
        assertTrue(trasErrores.headers().firstValue("Set-Cookie").isEmpty(),
                "Un GET válido posterior a errores no debe emitir Set-Cookie");
        assertTrue(trasErrores.body().contains("\"id\":"+assessmentId),trasErrores.body());
    }

    private String iniciarSesion(HttpClient http,String email) throws Exception {
        HttpResponse<String> login=enviar(http,"POST","/api/v1/auth/login",null,
                "{\"email\":\""+email+"\",\"password\":\""+PASSWORD+"\"}");
        assertEquals(200,login.statusCode(),login.body());
        Matcher token=Pattern.compile("\\\"accessToken\\\":\\\"([^\\\"]+)\\\"").matcher(login.body());
        assertTrue(token.find(),login.body());
        return token.group(1);
    }

    private HttpResponse<String> enviar(HttpClient http,String method,String path,String token,String body)
            throws Exception {
        HttpRequest.Builder request=HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:"+port+path))
                .header("Accept","application/json");
        if(token!=null) request.header("Authorization","Bearer "+token);
        if(body!=null) request.header("Content-Type",JSON).method(method,HttpRequest.BodyPublishers.ofString(body));
        else request.method(method,HttpRequest.BodyPublishers.noBody());
        return http.send(request.build(),HttpResponse.BodyHandlers.ofString());
    }

    private void assertProblema(HttpResponse<String> response,int status,String instance) {
        assertEquals(status,response.statusCode(),response.body());
        String contentType=response.headers().firstValue("Content-Type").orElse("");
        assertTrue(contentType.startsWith("application/problem+json"),contentType);
        assertTrue(response.body().contains("\"status\":"+status),response.body());
        assertTrue(response.body().contains("\"instance\":\""+instance+"\""),response.body());
        assertFalse(response.body().contains("org.postgresql"),response.body());
        assertFalse(response.body().contains("SQLException"),response.body());
        assertTrue(response.headers().firstValue("Set-Cookie").isEmpty(),
                "Un error de negocio/HTTP no debe emitir Set-Cookie: "+response.body());
    }
}
