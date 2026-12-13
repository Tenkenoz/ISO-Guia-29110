package ec.edu.espe.isoguia.esquema;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * V10 crea la membresía congelada y rellena solo los cierres cuyos conteos completos coinciden
 * con todas sus respuestas, aunque hoy existan ítems desactivados. Si sobran respuestas de una
 * reapertura anterior no se infiere la membresía; respuestas y evidencias no se tocan.
 */
@Testcontainers
class MigracionMembresiaCongeladaTest {

    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    @Test
    void creaLaMembresiaYLaRellenaSoloCuandoEsInferible() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);

        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("9")
                .load().migrate();

        jdbc.update("insert into usuario(nombre,correo,contrasena_hash,rol) values ('Membresía','membresia@example.test','hash','EVALUADOR')");
        long evaluator = jdbc.queryForObject("select id from usuario where correo='membresia@example.test'", Long.class);
        jdbc.update("insert into organizacion(nombre,num_personas,perfil_objetivo) values ('Organización membresía',4,'BASICO')");
        long organization = jdbc.queryForObject("select id from organizacion where nombre='Organización membresía'", Long.class);
        jdbc.update("insert into familia(codigo,nombre,descripcion) values ('FAMILIA-V10','Familia membresía','Prueba V10')");
        long family = jdbc.queryForObject("select id from familia where nombre='Familia membresía'", Long.class);
        jdbc.update("""
                insert into norma(familia_id,codigo,titulo,edicion,tipo,audiencia,proposito,introduccion,
                                  enlace_oficial,tipo_acceso,fuente_cita)
                values (?,'V10-TEST','Norma V10','2026','GUIA','VSE','Propósito','Introducción',
                        'https://www.iso.org','VERIFICAR','Cita V10')
                """, family);
        long standard = jdbc.queryForObject("select id from norma where codigo='V10-TEST'", Long.class);
        jdbc.update("insert into apartado(norma_id,codigo,nombre,orden) values (?,'V10-SEC','Apartado',1)", standard);
        long section = jdbc.queryForObject("select id from apartado where codigo='V10-SEC'", Long.class);
        jdbc.update("insert into item_verificacion(apartado_id,codigo,enunciado,orden) values (?,'V10-1','Uno',1)", section);
        jdbc.update("insert into item_verificacion(apartado_id,codigo,enunciado,orden) values (?,'V10-2','Dos',2)", section);
        long item1 = jdbc.queryForObject("select id from item_verificacion where codigo='V10-1'", Long.class);
        long item2 = jdbc.queryForObject("select id from item_verificacion where codigo='V10-2'", Long.class);

        long clean = finalized(jdbc, organization, standard, evaluator);
        jdbc.update("insert into respuesta(evaluacion_id,item_id,valor,responsable_id) values (?,?,'C',?)", clean, item1, evaluator);
        jdbc.update("insert into respuesta(evaluacion_id,item_id,valor,responsable_id) values (?,?,'NC',?)", clean, item2, evaluator);

        long ambiguous = finalized(jdbc, organization, standard, evaluator);
        jdbc.update("insert into respuesta(evaluacion_id,item_id,valor,responsable_id) values (?,?,'C',?)", ambiguous, item1, evaluator);
        jdbc.update("insert into respuesta(evaluacion_id,item_id,valor,responsable_id) values (?,?,'NC',?)", ambiguous, item2, evaluator);
        jdbc.update("insert into item_verificacion(apartado_id,codigo,enunciado,orden) values (?,'V10-3','Tres',3)", section);
        long item3 = jdbc.queryForObject("select id from item_verificacion where codigo='V10-3'", Long.class);
        // Una respuesta sobrante tras una reapertura impide inferir los miembros del cierre.
        jdbc.update("insert into respuesta(evaluacion_id,item_id,valor,responsable_id) values (?,?,'NA',?)", ambiguous, item3, evaluator);
        jdbc.update("insert into evidencia(respuesta_id,tipo,enlace,descripcion) select id,'ENLACE','https://example.test/e','Evidencia previa' from respuesta where evaluacion_id=? and item_id=?", clean, item1);
        // Desactivar después del cierre no cambia los miembros si todas las respuestas coinciden.
        jdbc.update("update item_verificacion set activo=false where id=?", item2);

        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();

        assertEquals(List.of(item1, item2), jdbc.queryForList(
                "select item_id from evaluacion_item_congelado where evaluacion_id=? order by item_id",
                Long.class, clean));
        assertEquals(0, jdbc.queryForObject(
                "select count(*) from evaluacion_item_congelado where evaluacion_id=?", Integer.class, ambiguous));
        assertEquals(2, jdbc.queryForObject("select count(*) from respuesta where evaluacion_id=?", Integer.class, clean));
        assertEquals(3, jdbc.queryForObject("select count(*) from respuesta where evaluacion_id=?", Integer.class, ambiguous));
        assertEquals(1, jdbc.queryForObject("select count(*) from evidencia", Integer.class));
        assertEquals(1, jdbc.queryForObject(
                "select count(*) from flyway_schema_history where version='10' and success", Integer.class));
    }

    private static long finalized(JdbcTemplate jdbc, long organization, long standard, long evaluator) {
        return jdbc.queryForObject("""
                insert into evaluacion(organizacion_id,norma_id,evaluador_id,cerrada_en,porcentaje,estado,
                                       total_items,cumple,parcial,no_cumple,no_aplica)
                values (?,?,?,CURRENT_TIMESTAMP,75,'EN_PROGRESO',2,1,0,1,0) returning id
                """, Long.class, organization, standard, evaluator);
    }
}
