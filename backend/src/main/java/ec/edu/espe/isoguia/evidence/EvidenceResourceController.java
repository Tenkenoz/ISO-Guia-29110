package ec.edu.espe.isoguia.evidence;

import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/evidences")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'EVALUADOR')")
public class EvidenceResourceController {
    private final EvidenceService service;
    public EvidenceResourceController(EvidenceService service) { this.service = service; }

    public record MetadataRequest(String description, String observation) {}

    @PutMapping("/{evidenceId}")
    public EvidenceController.EvidenceRecord update(@PathVariable long evidenceId, @RequestBody MetadataRequest body,
            @AuthenticationPrincipal AuthenticatedUser user) {
        if (body == null) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Los metadatos son obligatorios");
        return service.update(evidenceId, body.description(), body.observation(), user);
    }

    @org.springframework.web.bind.annotation.GetMapping("/{evidenceId}/download")
    public ResponseEntity<byte[]> download(@PathVariable long evidenceId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return EvidenceController.downloadable(service.download(evidenceId, user));
    }

    @DeleteMapping("/{evidenceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long evidenceId, @AuthenticationPrincipal AuthenticatedUser user) {
        service.delete(evidenceId, user);
    }
}
