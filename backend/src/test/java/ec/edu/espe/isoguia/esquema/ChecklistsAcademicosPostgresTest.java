package ec.edu.espe.isoguia.esquema;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** La cobertura académica no implica validación independiente del texto íntegro ISO. */
@Testcontainers
class ChecklistsAcademicosPostgresTest {
    @Container
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private DriverManagerDataSource migrate(String schema, boolean demo) {
        DriverManagerDataSource ds = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl() + (POSTGRES.getJdbcUrl().contains("?") ? "&" : "?") + "currentSchema=" + schema,
                POSTGRES.getUsername(), POSTGRES.getPassword());
        Flyway.configure().dataSource(ds).schemas(schema).defaultSchema(schema)
                .locations(demo ? new String[]{"classpath:db/migration", "classpath:db/demo"}
                        : new String[]{"classpath:db/migration"}).load().migrate();
        return ds;
    }

    @Test
    void cubreCatorcePartesYTablaSieteSinAutoValidarFuentes() {
        JdbcTemplate db = new JdbcTemplate(migrate("coverage", false));
        assertEquals(14, db.queryForObject("""
                select count(distinct n.id) from norma n join apartado a on a.norma_id=n.id
                join item_verificacion i on i.apartado_id=a.id where a.codigo like 'NORM-%'
                """, Integer.class));
        assertEquals(78, db.queryForObject("select count(*) from item_verificacion", Integer.class));
        assertEquals(13, db.queryForObject("""
                select count(*) from item_verificacion i join apartado a on a.id=i.apartado_id
                join norma n on n.id=a.norma_id where n.codigo='29110-5-1-2'
                """, Integer.class));
        assertEquals(List.of("GP.1-A", "GP.1-B", "GP.2-A", "GP.2-B", "GP.3-A", "GP.3-B", "GP.4",
                "IS.1", "IS.2", "IS.3", "IS.4", "IS.5", "IS.6"), db.queryForList("""
                select i.codigo from item_verificacion i join apartado a on a.id=i.apartado_id
                join norma n on n.id=a.norma_id where n.codigo='29110-5-1-2' order by a.orden,i.orden
                """, String.class));
        assertEquals(0, db.queryForObject("""
                select count(*) from item_verificacion where estado_validacion <> 'PENDIENTE_VALIDACION'
                or nullif(trim(fuente_documental),'') is null or nullif(trim(referencia_documental),'') is null
                or nullif(trim(fuente_url),'') is null or nullif(trim(evidencia_esperada),'') is null
                """, Integer.class));
        assertEquals(13, db.queryForObject("""
                select count(*) from (select n.id,count(i.id) c from norma n join apartado a on a.norma_id=n.id
                join item_verificacion i on i.apartado_id=a.id where n.codigo<>'29110-5-1-2'
                group by n.id having count(i.id)=5) parts
                """, Integer.class));
    }

    @Test
    void reaplicarNoDuplicaNiReactivaNiRevocaUnaRevisionAdministrativa() {
        DriverManagerDataSource ds = migrate("repeatable", false);
        JdbcTemplate db = new JdbcTemplate(ds);
        long item = db.queryForObject("select min(id) from item_verificacion", Long.class);
        long section = db.queryForObject("select apartado_id from item_verificacion where id=?", Long.class, item);
        db.update("update item_verificacion set activo=false,estado_validacion='VALIDADO' where id=?", item);
        db.update("update apartado set activo=false,nombre='Edición administrativa conservada' where id=?", section);
        db.update("update item_verificacion set enunciado='Contenido revisado por administrador',fuente_documental='Fuente revisada' where id=?", item);
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/R__04_checklists_normativos.sql")).execute(ds);
        assertEquals(78, db.queryForObject("select count(*) from item_verificacion", Integer.class));
        assertFalse(Boolean.TRUE.equals(db.queryForObject("select activo from item_verificacion where id=?", Boolean.class, item)));
        assertFalse(Boolean.TRUE.equals(db.queryForObject("select activo from apartado where id=?", Boolean.class, section)));
        assertEquals("VALIDADO", db.queryForObject("select estado_validacion from item_verificacion where id=?", String.class, item));
        assertEquals("Edición administrativa conservada", db.queryForObject("select nombre from apartado where id=?", String.class, section));
        assertEquals("Contenido revisado por administrador", db.queryForObject("select enunciado from item_verificacion where id=?", String.class, item));
        assertEquals("Fuente revisada", db.queryForObject("select fuente_documental from item_verificacion where id=?", String.class, item));
    }

    @Test
    void perfilDemoConservaFixturesPeroNoLosMezclaEnChecklistAcademicoActivo() {
        JdbcTemplate db = new JdbcTemplate(migrate("demo", true));
        assertEquals(4, db.queryForObject("select count(*) from item_verificacion where estado_validacion='DEMO_NO_NORMATIVO'", Integer.class));
        assertEquals(0, db.queryForObject("select count(*) from item_verificacion where estado_validacion='DEMO_NO_NORMATIVO' and activo", Integer.class));
        assertEquals(78, db.queryForObject("select count(*) from item_verificacion where activo", Integer.class));
        assertTrue(db.queryForObject("select count(*) from flyway_schema_history where version='11' and success", Integer.class) > 0);
    }
}
