package ec.edu.espe.isoguia.improvement;

import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping("/api/v1/assessments/{assessmentId}/responses/{itemId}/improvement-action")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'EVALUADOR')")
public class ImprovementActionController {
    private final ImprovementActionService service;

    public ImprovementActionController(ImprovementActionService service) { this.service = service; }

    public record ActionRequest(String description, String finding, String priority, String status,
            Long responsibleId, LocalDate dueDate, String observation) {}
    public record ActionRecord(long id, long itemId, String description, String finding, String priority,
            String status, long responsibleId, String responsibleName, LocalDate identifiedAt, LocalDate dueDate,
            String observation, OffsetDateTime updatedAt) {}
    public record HistoryRecord(long id, long actionId, long userId, String userName, String event, String detail,
            OffsetDateTime createdAt) {}

    @GetMapping
    public ActionRecord get(@PathVariable long assessmentId, @PathVariable long itemId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return service.get(assessmentId, itemId, user);
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public ActionRecord save(@PathVariable long assessmentId, @PathVariable long itemId,
            @RequestBody ActionRequest body, @AuthenticationPrincipal AuthenticatedUser user) {
        return service.save(assessmentId, itemId, body, user);
    }

    @GetMapping("/history")
    public List<HistoryRecord> history(@PathVariable long assessmentId, @PathVariable long itemId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return service.history(assessmentId, itemId, user);
    }
}
