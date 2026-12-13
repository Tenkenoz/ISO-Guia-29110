package ec.edu.espe.isoguia.reporting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:reporting-isolation;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE")
@AutoConfigureMockMvc
@Transactional
class ReportingIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;

    private RequestPostProcessor as(long id, String name, String email, Rol role) {
        AuthenticatedUser principal = new AuthenticatedUser(id, name, email, role, true);
        return authentication(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
    private RequestPostProcessor admin() { return as(1, "Admin", "admin@example.test", Rol.ADMINISTRADOR); }
    private RequestPostProcessor evaluator() { return as(8, "Evaluadora", "eva@example.test", Rol.EVALUADOR); }
    private RequestPostProcessor otherEvaluator() { return as(9, "Otra", "otra@example.test", Rol.EVALUADOR); }
    private RequestPostProcessor consultor() { return as(7, "Consultora", "consulta@example.test", Rol.CONSULTOR); }

    @BeforeEach void seed() {
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (1,'Admin','admin@example.test','hash','ADMINISTRADOR',TRUE)");
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (7,'Consultora','consulta@example.test','hash','CONSULTOR',TRUE)");
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (8,'Evaluadora','eva@example.test','hash','EVALUADOR',TRUE)");
        db.update("INSERT INTO usuario(id,nombre,correo,contrasena_hash,rol,activo) VALUES (9,'Otra','otra@example.test','hash','EVALUADOR',TRUE)");
        db.update("INSERT INTO familia(id,nombre,descripcion) VALUES (1,'Familia test','Descripción')");
        db.update("INSERT INTO norma(id,familia_id,codigo,titulo,edicion,tipo,tipo_acceso,proposito,introduccion,enlace_oficial,activo) VALUES (45,1,'A-45','Norma A','2011','GUIA','PAGO','Propósito','Intro','https://example.test/a',TRUE)");
        db.update("INSERT INTO norma(id,familia_id,codigo,titulo,edicion,tipo,tipo_acceso,proposito,introduccion,enlace_oficial,activo) VALUES (46,1,'B-46','Norma B','2012','GUIA','PAGO','Propósito','Intro','https://example.test/b',TRUE)");
        db.update("INSERT INTO organizacion(id,nombre,num_personas,perfil_objetivo,activo) VALUES (12,'Organización Ñandú',4,'BASICO',TRUE)");
        db.update("INSERT INTO apartado(id,norma_id,codigo,nombre,orden,activo) VALUES (10,45,'A-01','Apartado Uno',1,TRUE)");
        db.update("INSERT INTO apartado(id,norma_id,codigo,nombre,orden,activo) VALUES (11,45,'A-02','Apartado Dos',2,TRUE)");
        db.update("INSERT INTO item_verificacion(id,apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (100,10,'A-1-1','Primer ítem','Producto','DEMO',1,TRUE)");
        db.update("INSERT INTO item_verificacion(id,apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (101,10,'A-1-2','Segundo ítem','Producto','DEMO',2,TRUE)");
        db.update("INSERT INTO item_verificacion(id,apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (102,11,'A-2-1','Tercer ítem','Producto','DEMO',1,TRUE)");
        db.update("INSERT INTO evaluacion(id,organizacion_id,norma_id,evaluador_id,iniciada_en) VALUES (500,12,45,8,TIMESTAMP WITH TIME ZONE '2026-01-01 10:00:00+00')");
        db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,observacion,responsable_id,accion_mejora) VALUES (500,100,'C','Conforme',8,NULL)");
        db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,observacion,responsable_id,accion_mejora) VALUES (500,101,'P','Parcial con acción',8,'Actualizar procedimiento interno')");
        db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,observacion,responsable_id,accion_mejora) VALUES (500,102,'NC','No cumple',8,NULL)");
        db.update("INSERT INTO apartado(id,norma_id,codigo,nombre,orden,activo) VALUES (20,46,'B-01','Apartado B',1,TRUE)");
        db.update("INSERT INTO item_verificacion(id,apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (200,20,'B-1-1','Ítem B','Producto','DEMO',1,TRUE)");
        db.update("INSERT INTO evaluacion(id,organizacion_id,norma_id,evaluador_id,iniciada_en) VALUES (501,12,46,9,TIMESTAMP WITH TIME ZONE '2026-02-01 10:00:00+00')");
        db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,observacion,responsable_id) VALUES (501,200,'C','Conforme',9)");
    }

    @Test void metricsUsesCanonicalFormulaAndIncludesGaps() throws Exception {
        mvc.perform(get("/api/v1/assessments/500/metrics").with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentId").value(500))
                .andExpect(jsonPath("$.percentage").value(50.0))
                .andExpect(jsonPath("$.state").value("EN_PROGRESO"))
                .andExpect(jsonPath("$.counts.totalItems").value(3))
                .andExpect(jsonPath("$.counts.answeredItems").value(3))
                .andExpect(jsonPath("$.counts.applicableItems").value(3))
                .andExpect(jsonPath("$.counts.evaluatedApplicableItems").value(3))
                .andExpect(jsonPath("$.counts.c").value(1))
                .andExpect(jsonPath("$.counts.p").value(1))
                .andExpect(jsonPath("$.counts.nc").value(1))
                .andExpect(jsonPath("$.counts.na").value(0))
                .andExpect(jsonPath("$.bySection.length()").value(2))
                .andExpect(jsonPath("$.bySection[0].sectionCode").value("A-01"))
                .andExpect(jsonPath("$.bySection[0].percentage").value(75.0))
                .andExpect(jsonPath("$.bySection[0].state").value("EN_PROGRESO"))
                .andExpect(jsonPath("$.bySection[1].percentage").value(0.0))
                .andExpect(jsonPath("$.bySection[1].state").value("NO_INICIADO"))
                .andExpect(jsonPath("$.gaps.length()").value(2))
                .andExpect(jsonPath("$.gaps[0].itemCode").value("A-1-2"))
                .andExpect(jsonPath("$.gaps[0].value").value("P"))
                .andExpect(jsonPath("$.gaps[0].actionText").value("Actualizar procedimiento interno"))
                .andExpect(jsonPath("$.gaps[0].improvementAction").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.gaps[1].value").value("NC"));

        mvc.perform(get("/api/v1/assessments/500/gaps").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assessmentId").value(500))
                .andExpect(jsonPath("$.gaps.length()").value(2));
    }

    @Test void serviceHandlesAllNaNoAnswersPartialNaAndUnanswered() throws Exception {
        db.update("INSERT INTO evaluacion(id,organizacion_id,norma_id,evaluador_id,iniciada_en) VALUES (502,12,45,8,TIMESTAMP WITH TIME ZONE '2026-03-01 10:00:00+00')");
        for (long item : List.of(100L, 101L, 102L))
            db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,responsable_id) VALUES (502,?,'NA',8)", item);
        mvc.perform(get("/api/v1/assessments/502/metrics").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.state").value("SIN_ITEMS_APLICABLES"))
                .andExpect(jsonPath("$.counts.totalItems").value(3))
                .andExpect(jsonPath("$.counts.na").value(3));

        db.update("INSERT INTO evaluacion(id,organizacion_id,norma_id,evaluador_id,iniciada_en) VALUES (503,12,45,8,TIMESTAMP WITH TIME ZONE '2026-03-02 10:00:00+00')");
        mvc.perform(get("/api/v1/assessments/503/metrics").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(0.0))
                .andExpect(jsonPath("$.state").value("NO_INICIADO"))
                .andExpect(jsonPath("$.counts.answeredItems").value(0))
                .andExpect(jsonPath("$.counts.applicableItems").value(3));

        db.update("INSERT INTO evaluacion(id,organizacion_id,norma_id,evaluador_id,iniciada_en) VALUES (504,12,45,8,TIMESTAMP WITH TIME ZONE '2026-03-03 10:00:00+00')");
        db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,responsable_id) VALUES (504,100,'NA',8)");
        db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,responsable_id) VALUES (504,101,'C',8)");
        mvc.perform(get("/api/v1/assessments/504/metrics").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.percentage").value(50.0))
                .andExpect(jsonPath("$.state").value("EN_PROGRESO"))
                .andExpect(jsonPath("$.counts.totalItems").value(3))
                .andExpect(jsonPath("$.counts.answeredItems").value(2))
                .andExpect(jsonPath("$.counts.applicableItems").value(2))
                .andExpect(jsonPath("$.counts.evaluatedApplicableItems").value(1))
                .andExpect(jsonPath("$.counts.na").value(1));
    }

    @Test void accessIsRoleAndOwnershipRestricted() throws Exception {
        mvc.perform(get("/api/v1/assessments/500/metrics").with(evaluator())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/assessments/500/metrics").with(otherEvaluator())).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/assessments/500/metrics").with(admin())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/assessments/500/report?format=pdf").with(consultor())).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/assessments/500/report?format=pdf").with(otherEvaluator())).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/assessments/999/metrics").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.type").value("https://isoguia.local/errors/not-found"));
    }

    @Test void dashboardUsesLatestVisibleAssessmentWithoutLeakingOtherEvaluators() throws Exception {
        mvc.perform(get("/api/v1/dashboard").param("organizationId", "12").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.organization.name").value("Organización Ñandú"))
                .andExpect(jsonPath("$.standards.length()").value(2))
                .andExpect(jsonPath("$.standards[0].standard.code").value("A-45"))
                .andExpect(jsonPath("$.standards[0].latestAssessmentId").value(500))
                .andExpect(jsonPath("$.standards[0].percentage").value(50.0))
                .andExpect(jsonPath("$.standards[0].trend.length()").value(1))
                .andExpect(jsonPath("$.standards[1].standard.code").value("B-46"))
                .andExpect(jsonPath("$.standards[1].latestAssessmentId").value(501))
                .andExpect(jsonPath("$.standards[1].percentage").value(100.0))
                .andExpect(jsonPath("$.standards[1].state").value("CONFORME"));

        mvc.perform(get("/api/v1/dashboard").param("organizationId", "12").with(evaluator()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.standards[0].latestAssessmentId").value(500))
                .andExpect(jsonPath("$.standards[1].latestAssessmentId").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.standards[1].percentage").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.standards[1].state").value(org.hamcrest.Matchers.nullValue()))
                .andExpect(jsonPath("$.standards[1].trend.length()").value(0));

        mvc.perform(get("/api/v1/dashboard").param("organizationId", "12").param("standardId", "46").with(consultor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.standards.length()").value(1))
                .andExpect(jsonPath("$.standards[0].latestAssessmentId").value(501));
        mvc.perform(get("/api/v1/dashboard").param("organizationId", "0").with(admin()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/dashboard").param("organizationId", "999").with(admin()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("https://isoguia.local/errors/not-found"));
    }

    @Test void pdfPreservesDecomposedSpanishAccentsAndSupportedPunctuation() throws Exception {
        String observation = "Evaluacio\u0301n de la accio\u0301n — revisión: 10 €";
        db.update("UPDATE respuesta SET observacion=? WHERE evaluacion_id=500 AND item_id=101", observation);
        byte[] bytes = mvc.perform(get("/api/v1/assessments/500/report").param("format", "pdf").with(evaluator()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (PDDocument document = Loader.loadPDF(bytes)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Evaluación de la acción — revisión: 10 €"), text);
        }
    }

    @Test void pdfReportOpensWrapsPaginatesAndComesFromDatabase() throws Exception {
        seedLongReportContent();
        MvcResult result = mvc.perform(get("/api/v1/assessments/500/report").param("format", "pdf").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/pdf"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andReturn();
        byte[] bytes = result.getResponse().getContentAsByteArray();
        assertTrue(bytes.length > 1000);
        try (PDDocument document = Loader.loadPDF(bytes)) {
            assertTrue(document.getNumberOfPages() > 1, "el reporte largo debe paginar");
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Organización Ñandú"));
            assertTrue(text.contains("Norma A"));
            assertTrue(text.contains("Actualizar procedimiento interno"));
            assertTrue(text.contains("Acta de reunión"));
            assertTrue(text.contains("SIN RESPONDER"));
            assertTrue(text.contains("No es una certificación oficial"));
            assertFalse(text.contains("/srv/private/secret.pdf"));
        }
    }

    @Test void xlsxReportOpensWithStringsAndDatabaseContent() throws Exception {
        seedLongReportContent();
        MvcResult result = mvc.perform(get("/api/v1/assessments/500/report").param("format", "xlsx").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")))
                .andReturn();
        byte[] bytes = result.getResponse().getContentAsByteArray();
        assertTrue(bytes.length > 1000);
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            List<String> all = new ArrayList<>();
            for (Sheet sheet : workbook) {
                DataFormatter formatter = new DataFormatter();
                for (Row row : sheet) row.forEach(cell -> {
                    if (cell.getCellType() == CellType.FORMULA) throw new AssertionError("fórmula inesperada");
                    all.add(formatter.formatCellValue(cell));
                });
            }
            assertTrue(all.contains("Organización Ñandú"));
            assertTrue(all.contains("Actualizar procedimiento interno"));
            assertTrue(all.contains("Acta de reunión"));
            assertTrue(all.stream().anyMatch(value -> value.contains("SIN RESPONDER")));
            assertTrue(all.stream().noneMatch(value -> value.contains("/srv/private/secret.pdf")));
            assertEquals(CellType.STRING, workbook.getSheet("Resumen").getRow(1).getCell(1).getCellType());
        }
    }

    @Test void xlsxIncludesStructuredActionDescriptionInsteadOfStaleLegacyText() throws Exception {
        db.update("INSERT INTO accion_mejora(respuesta_id,descripcion,hallazgo,prioridad,estado,responsable_id,fecha_identificacion) SELECT id,'Acción estructurada vigente','Hallazgo real','ALTA','ABIERTA',8,CURRENT_DATE FROM respuesta WHERE evaluacion_id=500 AND item_id=101");
        byte[] bytes = mvc.perform(get("/api/v1/assessments/500/report").param("format", "xlsx").with(admin()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals("Acción estructurada vigente", workbook.getSheet("Ítems").getRow(2).getCell(7).getStringCellValue());
        }
    }

    private void seedLongReportContent() {
        db.update("INSERT INTO apartado(id,norma_id,codigo,nombre,orden,activo) VALUES (12,45,'A-03','Apartado Largo',3,TRUE)");
        for (int i = 0; i < 55; i++) {
            long itemId = 1000 + i;
            db.update("INSERT INTO item_verificacion(id,apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (?,12,?,?,?, 'DEMO',?,TRUE)",
                    itemId, "L-" + i, "Texto largo en español con acentuación: gestión, evaluación, organización, señalización y verificación número " + i,
                    "Producto esperado", i + 1);
        }
        db.update("INSERT INTO respuesta(evaluacion_id,item_id,valor,observacion,responsable_id,accion_mejora) VALUES (500,1000,'NC','Observación con ñ y tildes: acción pendiente',8,'Acción persistida larga con evaluación y señalización')");
        db.update("INSERT INTO evidencia(respuesta_id,tipo,ruta,nombre_original,mime,tamano_bytes,descripcion) SELECT id,'ARCHIVO','/srv/private/secret.pdf','acta.pdf','application/pdf',1234,'Acta de reunión' FROM respuesta WHERE evaluacion_id=500 AND item_id=1000");
    }
}
