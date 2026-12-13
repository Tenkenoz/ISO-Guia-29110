package ec.edu.espe.isoguia.assessments;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import ec.edu.espe.isoguia.organizations.Organization;
import ec.edu.espe.isoguia.organizations.OrganizationRepository;
import ec.edu.espe.isoguia.reporting.ReportingService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

class AssessmentServiceTest {
    private final JdbcTemplate db = org.mockito.Mockito.mock(JdbcTemplate.class);
    private final AssessmentRepository assessments = mock(AssessmentRepository.class);
    private final AssessmentAnswerRepository answers = mock(AssessmentAnswerRepository.class);
    private final OrganizationRepository organizations = mock(OrganizationRepository.class);
    private final UsuarioRepository users = mock(UsuarioRepository.class);
    private final ReportingService reporting = mock(ReportingService.class);
    private final AssessmentService service = new AssessmentService(db,assessments,answers,organizations,users,reporting);
    private final AuthenticatedUser evaluator = new AuthenticatedUser(8L,"Evaluadora","eva@example.test",Rol.EVALUADOR,true);

    @Test
    void noCreaEvaluacionSiNoHayItemsDeChecklistPersistidos() {
        when(organizations.findByIdAndActiveTrue(12L)).thenReturn(Optional.of(mock(Organization.class)));
        when(db.queryForObject("SELECT COUNT(*) FROM norma WHERE id=? AND activo=TRUE",Integer.class,25L)).thenReturn(1);
        when(db.queryForObject("SELECT COUNT(*) FROM item_verificacion i JOIN apartado a ON a.id=i.apartado_id WHERE a.norma_id=? AND a.activo=TRUE AND i.activo=TRUE",Integer.class,25L)).thenReturn(0);

        ResponseStatusException error=assertThrows(ResponseStatusException.class,()->service.create(12L,25L,evaluator));

        assertEquals(HttpStatus.CONFLICT,error.getStatusCode());
        verify(organizations).findByIdAndActiveTrue(12L);
        verify(db).queryForObject("SELECT COUNT(*) FROM norma WHERE id=? AND activo=TRUE",Integer.class,25L);
        verify(db).queryForObject("SELECT COUNT(*) FROM item_verificacion i JOIN apartado a ON a.id=i.apartado_id WHERE a.norma_id=? AND a.activo=TRUE AND i.activo=TRUE",Integer.class,25L);
        verifyNoMoreInteractions(db);
    }
}
