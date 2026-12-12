package ec.edu.espe.isoguia.reporting;

import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Historial y comparación de evaluaciones (RF-14). Roles en SecurityConfig. */
@RestController
@RequestMapping("/api/v1/assessments")
public class HistoryController {
    private final HistoryService service;

    public HistoryController(HistoryService service) { this.service = service; }

    @GetMapping("/history")
    public List<HistoryService.HistoryEntry> history(@RequestParam(required = false) Long organizationId,
            @RequestParam(required = false) Long standardId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return service.history(organizationId, standardId, status, from, to, user);
    }

    @GetMapping("/compare")
    public HistoryService.Comparison compare(@RequestParam long baseId, @RequestParam long targetId,
            @AuthenticationPrincipal AuthenticatedUser user) {
        return service.compare(baseId, targetId, user);
    }
}
