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
        db.update("INSERT INTO familia VALUES (1,'Familia A','Descripción')");
        db.update("INSERT INTO norma VALUES (1,1,'A-1','Primera','2024','GUIA','GRATUITO','Propósito singular','Introducción','https://example.org',TRUE),(2,1,'A-2','Segunda','2023','PERFIL','PAGO','Otro','Introducción','https://example.org',TRUE),(3,1,'A-3','Inactiva','2020','GUIA','PAGO','Otro','Introducción','https://example.org',FALSE)");
        db.update("INSERT INTO relacion_norma VALUES (1,2,'COMPLEMENTA'),(1,3,'OCULTA')");
    }
    @Test void busquedaIgnoraTildesYMayusculas() throws Exception {
        mvc.perform(get("/api/v1/standards").param("q", "PROPOSITO")).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].code").value("A-1"));
    }
    @Test void normasFiltradasYPaginadas() throws Exception {
        mvc.perform(get("/api/v1/standards").param("q", "singular").param("familyId", "1").param("documentType", "GUIA").param("accessType", "GRATUITO").param("size", "1")).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].code").value("A-1"))
            .andExpect(jsonPath("$.content[0].sourceStatus").value("PENDIENTE"));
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
            .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].code").value("FAMILIA-1"));
    }
}
