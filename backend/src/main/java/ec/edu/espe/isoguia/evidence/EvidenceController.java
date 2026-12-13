package ec.edu.espe.isoguia.evidence;

import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/assessments/{assessmentId}/responses/{itemId}/evidences")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'EVALUADOR')")
public class EvidenceController {
    private final EvidenceService service;

    public EvidenceController(EvidenceService service) { this.service = service; }

    public record LinkRequest(String url, String description, String observation) {}
    public record EvidenceRecord(long id, String type, String originalFilename, String link, String mimeType,
            Long sizeBytes, String description, String observation, Long responsibleId, String responsibleName,
            String createdAt, String updatedAt) {}

    @GetMapping
    public List<EvidenceRecord> list(@PathVariable long assessmentId, @PathVariable long itemId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return service.list(assessmentId, itemId, user);
    }

    @PostMapping(value = "/file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public EvidenceRecord upload(@PathVariable long assessmentId, @PathVariable long itemId,
            @RequestPart("file") MultipartFile file, @RequestPart("description") String description,
            @RequestPart(value = "observation", required = false) String observation,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return service.upload(assessmentId, itemId, file, description, observation, user);
    }

    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public EvidenceRecord addLink(@PathVariable long assessmentId, @PathVariable long itemId,
            @org.springframework.web.bind.annotation.RequestBody LinkRequest body,
            @AuthenticationPrincipal AuthenticatedUser user) {
        if (body == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Los datos del enlace son obligatorios");
        return service.addLink(assessmentId, itemId, body.url(), body.description(), body.observation(), user);
    }

    private static ResponseEntity<byte[]> attachment(EvidenceService.Download download) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(download.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(download.filename()).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(download.bytes());
    }

    static ResponseEntity<byte[]> downloadable(EvidenceService.Download download) { return attachment(download); }
}
