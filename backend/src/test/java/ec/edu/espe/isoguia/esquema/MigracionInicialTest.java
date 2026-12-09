package ec.edu.espe.isoguia.esquema;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class MigracionInicialTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.datasource.driver-class-name", POSTGRES::getDriverClassName);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void aplicaLaMigracionInicialConTodasLasTablasDelModelo() {
        List<String> tablas = jdbcTemplate.queryForList(
                "select table_name from information_schema.tables where table_schema = 'public'",
                String.class);

        List<String> esperadas = List.of("familia", "norma", "relacion_norma", "apartado",
                "item_verificacion", "usuario", "organizacion", "evaluacion", "respuesta",
                "evidencia", "token_refresco");

        assertTrue(tablas.containsAll(esperadas), "Faltan tablas del modelo: " + esperadas);
        assertTrue(tablas.contains("flyway_schema_history"));
    }

    @Test
    void laMigracionQuedaRegistradaComoExitosa() {
        Integer aplicadas = jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where success = true", Integer.class);

        assertTrue(aplicadas != null && aplicadas >= 1, "Flyway no registró la migración aplicada");
    }

    @Test
    void aplicaLaMigracionDeAutenticacionConRefreshTokens() {
        List<String> columnasToken = jdbcTemplate.queryForList(
                "select column_name from information_schema.columns where table_name = 'token_refresco'",
                String.class);
        assertTrue(columnasToken.containsAll(List.of("id", "usuario_id", "token_hash", "creado_en",
                        "expira_en", "revocado_en", "reemplazado_por")),
                "Faltan columnas en token_refresco: " + columnasToken);

        List<String> columnasUsuario = jdbcTemplate.queryForList(
                "select column_name from information_schema.columns where table_name = 'usuario'",
                String.class);
        assertTrue(columnasUsuario.contains("ultimo_acceso"), "Falta usuario.ultimo_acceso");

        Integer versionDos = jdbcTemplate.queryForObject(
                "select count(*) from flyway_schema_history where version = '2' and success = true", Integer.class);
        assertEquals(1, versionDos, "La migración V2 no quedó registrada como exitosa");
    }

    @Test
    void rechazaCorreosDuplicadosSinDistinguirMayusculas() {
        jdbcTemplate.update("insert into usuario (nombre, correo, contrasena_hash, rol) values (?, ?, ?, ?)",
                "Primero", "Usuario@Ejemplo.com", "hash", "EVALUADOR");

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "insert into usuario (nombre, correo, contrasena_hash, rol) values (?, ?, ?, ?)",
                "Segundo", "usuario@ejemplo.com", "hash", "EVALUADOR"));
    }

    @Test
    void cargaElCatalogoInicialConLasCatorcePartesDeLaGuia() {
        List<String> codigos = List.of("29110-1-1", "29110-1-2", "29110-2-1", "29110-3-1",
                "29110-3-2", "29110-4-1", "29110-5-1-1", "29110-5-1-2", "29110-5-1-3",
                "29110-5-1-4", "29110-5-3", "29110-5-4", "29110-5-6-1", "29110-5-6-2");

        Integer cargadas = jdbcTemplate.queryForObject(
                "select count(*) from norma where codigo in (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                Integer.class, codigos.toArray());
        Integer sinEnlaceValido = jdbcTemplate.queryForObject(
                "select count(*) from norma where enlace_oficial not like 'https://%' or tipo_acceso is null",
                Integer.class);

        assertEquals(14, cargadas, "Faltan partes del catálogo inicial de la Tabla 6");
        assertEquals(0, sinEnlaceValido, "Hay normas sin enlace oficial o sin tipo de acceso");
    }

    @Test
    void cadaParteApuntaASuFichaIsoCorrespondiente() {
        var fichas = java.util.Map.ofEntries(
                java.util.Map.entry("29110-1-1", "85337"), java.util.Map.entry("29110-1-2", "85338"),
                java.util.Map.entry("29110-2-1", "62712"), java.util.Map.entry("29110-3-1", "71951"),
                java.util.Map.entry("29110-3-2", "62732"), java.util.Map.entry("29110-4-1", "67223"),
                java.util.Map.entry("29110-5-1-1", "60389"), java.util.Map.entry("29110-5-1-2", "51153"),
                java.util.Map.entry("29110-5-1-3", "69603"), java.util.Map.entry("29110-5-1-4", "72898"),
                java.util.Map.entry("29110-5-3", "69049"), java.util.Map.entry("29110-5-4", "82668"),
                java.util.Map.entry("29110-5-6-1", "66342"), java.util.Map.entry("29110-5-6-2", "63371"));
        fichas.forEach((codigo, ficha) -> assertEquals("https://www.iso.org/standard/" + ficha + ".html",
                jdbcTemplate.queryForObject("select enlace_oficial from norma where codigo = ?", String.class, codigo),
                "Ficha incorrecta para " + codigo));
    }

    @Test
    void rechazaApartadosConCodigoDuplicadoEnLaMismaNorma() {
        jdbcTemplate.update("insert into familia (codigo, nombre, descripcion) values (?, ?, ?)",
                "FAMILIA-PRUEBA", "Familia de prueba", "Familia creada solo para la prueba");
        Long familiaId = jdbcTemplate.queryForObject(
                "select id from familia where nombre = ?", Long.class, "Familia de prueba");

        jdbcTemplate.update("""
                insert into norma (familia_id, codigo, titulo, edicion, tipo, audiencia, proposito,
                                   introduccion, enlace_oficial, tipo_acceso, fuente_cita)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                familiaId, "TEST-5-1-2", "Guía de prueba", "2011", "PERFIL", "VSE",
                "Propósito de prueba", "Introducción de prueba", "https://www.iso.org", "VERIFICAR",
                "Cita de prueba");

        Long normaId = jdbcTemplate.queryForObject(
                "select id from norma where codigo = ?", Long.class, "TEST-5-1-2");

        jdbcTemplate.update("insert into apartado (norma_id, codigo, nombre, orden) values (?, ?, ?, ?)",
                normaId, "GP.1", "Gestión de proyectos", 1);

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "insert into apartado (norma_id, codigo, nombre, orden) values (?, ?, ?, ?)",
                normaId, "GP.1", "Código duplicado", 2));
    }
}
