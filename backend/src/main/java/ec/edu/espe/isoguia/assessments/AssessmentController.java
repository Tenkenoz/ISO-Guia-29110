package ec.edu.espe.isoguia.assessments;

import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/assessments")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'EVALUADOR')")
public class AssessmentController {
    private final AssessmentService service;
    public AssessmentController(AssessmentService service) { this.service = service; }

    public record CreateRequest(Long organizationId, Long standardId) {}
    public record AssessmentRecord(long id, long organizationId, String organizationName, long standardId,
            String standardCode, String standardTitle, long evaluatorId, String evaluatorName, OffsetDateTime startedAt,
            String status, OffsetDateTime finalizedAt) {}
    public record AnswerRequest(String value, String observation) {}
    public record ReopenRequest(String reason) {}
    public record AnswerRecord(long itemId, String value, String observation, Long responsibleId,
            String responsibleName, OffsetDateTime answeredAt) {}
    public record AssessmentDetail(AssessmentRecord assessment, List<AnswerRecord> answers) {}

    @PostMapping
    @org.springframework.transaction.annotation.Transactional
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public AssessmentRecord create(@RequestBody CreateRequest body, @AuthenticationPrincipal AuthenticatedUser user) {
        if (body == null || body.organizationId() == null || body.standardId() == null)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "organizationId y standardId son obligatorios");
        return service.create(body.organizationId(), body.standardId(), user);
    }
    @GetMapping
    public List<AssessmentRecord> list(@AuthenticationPrincipal AuthenticatedUser user) { return service.list(user); }
    @GetMapping("/{id}")
    public AssessmentDetail get(@PathVariable long id, @AuthenticationPrincipal AuthenticatedUser user) { return service.get(id,user); }
    @GetMapping("/{id}/responses")
    public List<AnswerRecord> responses(@PathVariable long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return service.get(id,user).answers();
    }
    /** Congela el resultado (RF-14): exige todos los ítems respondidos y deja la evaluación en solo lectura. */
    @PostMapping("/{id}/finalize")
    public AssessmentRecord finalizeAssessment(@PathVariable long id, @AuthenticationPrincipal AuthenticatedUser user) {
        return service.finalizeAssessment(id, user);
    }
    /** Reapertura auditada (REQ-01 RN-08): el motivo es obligatorio y se conserva el resultado anterior. */
    @PostMapping("/{id}/reopen")
    public AssessmentRecord reopenAssessment(@PathVariable long id, @RequestBody(required = false) ReopenRequest body,
            @AuthenticationPrincipal AuthenticatedUser user) {
        String reason = body == null || body.reason() == null ? "" : body.reason().strip();
        if (reason.isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indique el motivo de la reapertura");
        if (reason.length() > 500)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El motivo excede 500 caracteres");
        return service.reopenAssessment(id, reason, user);
    }
    @PutMapping("/{id}/responses/{itemId}")
    public AssessmentDetail save(@PathVariable long id, @PathVariable long itemId, @RequestBody AnswerRequest body,
            @AuthenticationPrincipal AuthenticatedUser user) {
        if (body == null || body.value() == null || !List.of("C","P","NC","NA").contains(body.value()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "value debe ser C, P, NC o NA");
        if (body.observation() != null && body.observation().length() > 10000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La observación excede 10000 caracteres");
        return service.save(id,itemId,body,user);
    }
}
