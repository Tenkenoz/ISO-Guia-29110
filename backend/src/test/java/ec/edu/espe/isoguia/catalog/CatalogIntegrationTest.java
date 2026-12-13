package ec.edu.espe.isoguia.catalog;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CatalogIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate db;

    @BeforeEach void seed() {
        db.update("INSERT INTO familia(id,codigo,nombre,descripcion) VALUES (1,'FAM-A','Familia A','Descripción')");
        db.update("INSERT INTO norma(id,familia_id,codigo,titulo,edicion,tipo,tipo_acceso,proposito,introduccion,enlace_oficial,activo) VALUES (1,1,'A-1','Primera','2024','GUIA','GRATUITO','Propósito singular','Introducción','https://example.org',TRUE),(2,1,'A-2','Segunda','2023','PERFIL','PAGO','Otro','Introducción','https://example.org',TRUE),(3,1,'A-3','Inactiva','2020','GUIA','PAGO','Otro','Introducción','https://example.org',FALSE)");
        db.update("UPDATE norma SET estado_fuente='VERIFICADO', fuente_verificada_en=TIMESTAMP WITH TIME ZONE '2026-12-09 18:24:00+00' WHERE id=1");
        db.update("INSERT INTO relacion_norma (norma_origen_id,norma_destino_id,tipo) VALUES (1,2,'COMPLEMENTA'),(1,3,'OCULTA')");
        db.update("INSERT INTO apartado (id,norma_id,codigo,nombre,orden,activo) VALUES (10,1,'GP','Apartado demo',1,TRUE)");
        db.update("INSERT INTO item_verificacion(id,apartado_id,codigo,enunciado,producto_esperado,rol_responsable,orden,activo) VALUES (100,10,'TEST.1','Ítem sintético de prueba','Producto sintético','TEST',1,TRUE)");
    }
    @Test void busquedaIgnoraTildesYMayusculas() throws Exception {
        mvc.perform(get("/api/v1/standards").param("q", "PROPOSITO")).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].code").value("A-1"));
    }
    @Test void normasFiltradasYPaginadas() throws Exception {
        mvc.perform(get("/api/v1/standards").param("q", "singular").param("familyId", "1").param("documentType", "GUIA").param("accessType", "GRATUITO").param("size", "1")).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].code").value("A-1"))
            .andExpect(jsonPath("$.content[0].sourceStatus").value("VERIFICADO"))
            .andExpect(jsonPath("$.content[0].sourceVerifiedAt").value("2026-12-09T18:24:00Z"))
            .andExpect(jsonPath("$.content[0].family.code").value("FAM-A"));
        mvc.perform(get("/api/v1/standards").param("sort", "sourceStatus,desc")).andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].code").value("A-1")).andExpect(jsonPath("$.content[1].sourceStatus").value("PENDIENTE"));
        mvc.perform(get("/api/v1/standards").param("page", "1").param("size", "1").param("sort", "code,asc")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.content[0].code").value("A-2"));
        mvc.perform(get("/api/v1/standards").param("size", "101")).andExpect(status().isBadRequest());
    }
    @Test void mapaExcluyeRelacionesConNormasOcultas() throws Exception {
        mvc.perform(get("/api/v1/catalog/map")).andExpect(status().isOk())
            .andExpect(jsonPath("$.families.length()").value(1)).andExpect(jsonPath("$.families[0].standards.length()").value(2))
            .andExpect(jsonPath("$.relations.length()").value(1)).andExpect(jsonPath("$.relations[0].relationType").value("COMPLEMENTA"));
    }
    @Test void familiasPublicasDesdeBase() throws Exception {
        mvc.perform(get("/api/v1/families")).andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].code").value("FAM-A"));
    }
    @Test void checklistPublicoAgrupaApartadosEItemsEnOrden() throws Exception {
        mvc.perform(get("/api/v1/standards/1/checklist")).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].code").value("GP"))
            .andExpect(jsonPath("$[0].items[0].code").value("TEST.1"))
            .andExpect(jsonPath("$[0].items[0].expectedProduct").value("Producto sintético"))
            .andExpect(jsonPath("$[0].items[0].validationStatus").value("PENDIENTE_VALIDACION"));
        mvc.perform(get("/api/v1/standards/999/checklist")).andExpect(status().isNotFound());
    }
}
