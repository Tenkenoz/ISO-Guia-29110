package ec.edu.espe.isoguia.organizations;

import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organizations")
public class OrganizationController {

    private final OrganizationService organizations;

    public OrganizationController(OrganizationService organizations) {
        this.organizations = organizations;
    }

    @GetMapping
    public OrganizationPage listar(@RequestParam(name = "q", required = false) String q,
                                   @RequestParam(name = "page", defaultValue = "0") int page,
                                   @RequestParam(name = "size", defaultValue = "20") int size,
                                   @RequestParam(name = "includeInactive", defaultValue = "false")
                                   boolean includeInactive,
                                   @AuthenticationPrincipal AuthenticatedUser usuario) {
        return organizations.listar(q, page, size, includeInactive, usuario);
    }

    @GetMapping("/{id}")
    public OrganizationDto obtener(@PathVariable Long id,
                                   @AuthenticationPrincipal AuthenticatedUser usuario) {
        return organizations.obtener(id, usuario);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'EVALUADOR')")
    public ResponseEntity<OrganizationDto> crear(@RequestBody OrganizationCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(organizations.crear(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'EVALUADOR')")
    public OrganizationDto actualizar(@PathVariable Long id,
                                      @RequestBody OrganizationUpdateRequest request,
                                      @AuthenticationPrincipal AuthenticatedUser usuario) {
        return organizations.actualizar(id, request, usuario);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> desactivar(@PathVariable Long id) {
        organizations.desactivar(id);
        return ResponseEntity.noContent().build();
    }
}
