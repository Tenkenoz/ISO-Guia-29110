package ec.edu.espe.isoguia.esquema;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * V4 debe aplicarse sobre bases existentes en V3 (instalaciones del equipo y de la
 * demostración) que ya contienen familias y normas sin los campos nuevos.
 */
@Testcontainers
class MigracionFichasActualizacionTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @Test
    void actualizaUnaBaseEnV3ConDatosPreviosSinPerderlos() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);

        // Estado anterior: solo V1–V3. Un prefijo inexistente impide cargar las R__ actuales,
        // que ya usan las columnas de V4.
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration")
                .target("3").repeatableSqlMigrationPrefix("SIN_REPETIBLES__")
                .load().migrate();

        jdbc.update("insert into familia (nombre, descripcion) values ('ISO/IEC 29110', 'Familia previa')");
        jdbc.update("insert into familia (nombre, descripcion) values ('Otra familia', 'Creada por un administrador')");
        jdbc.update("""
                insert into norma (familia_id, codigo, titulo, edicion, tipo, audiencia, proposito,
                                   introduccion, enlace_oficial, tipo_acceso)
                values ((select id from familia where nombre = 'Otra familia'), 'LEGADO-1', 'Norma previa',
                        '2020', 'GUIA', 'VSE', 'Propósito previo', 'Introducción previa',
                        'https://www.iso.org/standard/1.html', 'VERIFICAR')
                """);

        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();

        assertEquals("ISO-IEC-29110", jdbc.queryForObject(
                "select codigo from familia where nombre = 'ISO/IEC 29110'", String.class));
        assertTrue(jdbc.queryForObject("select codigo from familia where nombre = 'Otra familia'", String.class)
                .startsWith("FAMILIA-"), "La familia existente debe recibir un código provisional único");

        assertEquals("Ficha oficial LEGADO-1: https://www.iso.org/standard/1.html", jdbc.queryForObject(
                "select fuente_cita from norma where codigo = 'LEGADO-1'", String.class));
        assertEquals("PENDIENTE", jdbc.queryForObject(
                "select estado_fuente from norma where codigo = 'LEGADO-1'", String.class));

        assertEquals(15, jdbc.queryForObject("select count(*) from norma", Integer.class),
                "Debe conservar la norma previa y cargar las catorce del catálogo");
        assertEquals(19, jdbc.queryForObject("select count(*) from relacion_norma", Integer.class));
        // V5 (reapertura auditada, RF-14) también se aplica sobre una base existente.
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from flyway_schema_history where version = '5' and success", Integer.class));
        assertEquals(0, jdbc.queryForObject("select count(*) from evaluacion_reapertura", Integer.class));
    }
}
