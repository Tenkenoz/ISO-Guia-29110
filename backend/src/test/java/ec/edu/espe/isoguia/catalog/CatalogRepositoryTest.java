package ec.edu.espe.isoguia.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Base compartida del catálogo (#12 y #15): las entidades validan contra el esquema real
 * (Flyway + {@code ddl-auto=validate}) y los repositorios respetan la visibilidad pública.
 */
@Testcontainers
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate",
        "app.security.jwt.secret=test-only-jwt-secret-0123456789abcdef",
        "app.auth.demo.enabled=false"
})
class CatalogRepositoryTest {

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
    private StandardRepository standards;

    @Autowired
    private StandardRelationRepository relations;

    @Autowired
    private FamilyRepository families;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void resumenDeNormaMapeaTodosLosCamposDelContrato() {
        Standard norma = standards.findByIdAndActiveTrue(idDe("29110-5-1-2")).orElseThrow();
        StandardSummary resumen = StandardSummary.desde(norma);

        assertEquals("29110-5-1-2", resumen.code());
        assertEquals("2011", resumen.edition());
        assertEquals(DocumentType.GUIA, resumen.documentType());
        assertEquals(AccessType.VERIFICAR, resumen.accessType());
        assertEquals(SourceStatus.VERIFICADO, resumen.sourceStatus());
        assertEquals(Instant.parse("2026-12-09T18:24:00Z"), resumen.sourceVerifiedAt());
        assertTrue(resumen.officialUrl().startsWith("https://www.iso.org/standard/"));
        assertTrue(resumen.active());
        assertEquals(new FamilyRef(resumen.family().id(), "ISO-IEC-29110", "ISO/IEC 29110"), resumen.family());
        assertFalse(norma.getContentSummary().isBlank());
        assertTrue(norma.getSourceCitation().startsWith("International Organization for Standardization"));
        assertEquals(1, families.count());
    }

    @Test
    void relacionesDeUnaNormaIncluyenAmbosSentidos() {
        Long perfil = idDe("29110-4-1");
        List<StandardRelation> encontradas = relations.findActiveByStandard(perfil);

        Set<String> salientes = encontradas.stream()
                .filter(r -> r.getSource().getId().equals(perfil))
                .map(r -> r.getType() + " " + r.getTarget().getCode())
                .collect(Collectors.toSet());
        Set<String> entrantes = encontradas.stream()
                .filter(r -> r.getTarget().getId().equals(perfil))
                .map(r -> r.getSource().getCode() + " " + r.getType())
                .collect(Collectors.toSet());

        assertEquals(Set.of("SE_BASA_EN 29110-2-1"), salientes);
        assertEquals(Set.of("29110-3-1 EVALUA", "29110-3-2 CERTIFICA",
                "29110-5-1-1 GUIA_DE", "29110-5-1-2 GUIA_DE",
                "29110-5-1-3 GUIA_DE", "29110-5-1-4 GUIA_DE"), entrantes);
    }

    @Test
    void normaInactivaQuedaFueraDelCatalogoPublico() {
        Long agil = idDe("29110-5-4");
        jdbc.update("UPDATE norma SET activo = FALSE WHERE id = ?", agil);
        try {
            assertTrue(standards.findByIdAndActiveTrue(agil).isEmpty());
            assertTrue(relations.findActiveByStandard(agil).isEmpty());
            assertFalse(relations.findActiveByStandard(idDe("29110-5-1-2")).stream()
                    .anyMatch(r -> r.getSource().getId().equals(agil)));
            assertNotNull(standards.findById(agil).orElse(null), "la norma se conserva para el historial");
        } finally {
            jdbc.update("UPDATE norma SET activo = TRUE WHERE id = ?", agil);
        }
    }

    @Test
    void cadaTipoDeRelacionTieneUnaFormaInversaPropia() {
        Set<String> directos = Arrays.stream(RelationType.values()).map(Enum::name).collect(Collectors.toSet());
        Set<String> inversos = new HashSet<>();
        for (RelationType tipo : RelationType.values()) {
            assertTrue(inversos.add(tipo.inverse()), "inverso repetido: " + tipo.inverse());
            assertFalse(directos.contains(tipo.inverse()), "inverso igual a un tipo directo: " + tipo.inverse());
        }
    }

    private Long idDe(String codigo) {
        return jdbc.queryForObject("SELECT id FROM norma WHERE codigo = ?", Long.class, codigo);
    }
}
