package ec.edu.espe.isoguia.reporting;

import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.util.Locale;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class ReportingController {
    private final ReportingService service;

    public ReportingController(ReportingService service) { this.service = service; }

    @GetMapping("/assessments/{assessmentId}/metrics")
    public ReportingDtos.MetricsResponse metrics(@PathVariable long assessmentId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return service.metrics(assessmentId, user);
    }

    @GetMapping("/assessments/{assessmentId}/gaps")
    public ReportingDtos.GapList gaps(@PathVariable long assessmentId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return service.gaps(assessmentId, user);
    }

    @GetMapping("/dashboard")
    public ReportingDtos.DashboardResponse dashboard(@RequestParam long organizationId,
            @RequestParam(required = false) Long standardId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        if (organizationId <= 0 || (standardId != null && standardId <= 0))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "organizationId y standardId deben ser positivos");
        return service.dashboard(organizationId, standardId, user);
    }

    @GetMapping("/assessments/{assessmentId}/report")
    public ResponseEntity<byte[]> report(@PathVariable long assessmentId,
            @RequestParam String format,
            @AuthenticationPrincipal AuthenticatedUser user) {
        String normalized = format == null ? "" : format.trim().toLowerCase(Locale.ROOT);
        ReportingService.ReportData data = service.report(assessmentId, user);
        byte[] body;
        MediaType mediaType;
        String extension;
        if ("pdf".equals(normalized)) {
            body = PdfReportWriter.write(data);
            mediaType = MediaType.APPLICATION_PDF;
            extension = "pdf";
        } else if ("xlsx".equals(normalized)) {
            body = XlsxReportWriter.write(data);
            mediaType = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            extension = "xlsx";
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "format debe ser pdf o xlsx");
        }
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("evaluacion-" + assessmentId + "-reporte." + extension).build();
        return ResponseEntity.ok().contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(body);
    }
}
