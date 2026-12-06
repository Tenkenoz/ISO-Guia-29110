package ec.edu.espe.isoguia.esquema;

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
                "evidencia");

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
    void rechazaCorreosDuplicadosSinDistinguirMayusculas() {
        jdbcTemplate.update("insert into usuario (nombre, correo, contrasena_hash, rol) values (?, ?, ?, ?)",
                "Primero", "Usuario@Ejemplo.com", "hash", "EVALUADOR");

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "insert into usuario (nombre, correo, contrasena_hash, rol) values (?, ?, ?, ?)",
                "Segundo", "usuario@ejemplo.com", "hash", "EVALUADOR"));
    }

    @Test
    void rechazaApartadosConCodigoDuplicadoEnLaMismaNorma() {
        jdbcTemplate.update("insert into familia (nombre, descripcion) values (?, ?)",
                "ISO/IEC 29110", "Familia de prueba");
        Long familiaId = jdbcTemplate.queryForObject(
                "select id from familia where nombre = ?", Long.class, "ISO/IEC 29110");

        jdbcTemplate.update("""
                insert into norma (familia_id, codigo, titulo, edicion, tipo, audiencia, proposito,
                                   introduccion, enlace_oficial, tipo_acceso)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                familiaId, "29110-5-1-2", "Guía del Perfil Básico", "2011", "PERFIL", "VSE",
                "Propósito de prueba", "Introducción de prueba", "https://www.iso.org", "VERIFICAR");

        Long normaId = jdbcTemplate.queryForObject(
                "select id from norma where codigo = ?", Long.class, "29110-5-1-2");

        jdbcTemplate.update("insert into apartado (norma_id, codigo, nombre, orden) values (?, ?, ?, ?)",
                normaId, "GP.1", "Gestión de proyectos", 1);

        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
                "insert into apartado (norma_id, codigo, nombre, orden) values (?, ?, ?, ?)",
                normaId, "GP.1", "Código duplicado", 2));
    }
}
