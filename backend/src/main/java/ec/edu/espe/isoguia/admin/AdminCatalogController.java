package ec.edu.espe.isoguia.admin;

import ec.edu.espe.isoguia.admin.AdminDtos.AuditDto;
import ec.edu.espe.isoguia.admin.AdminDtos.FamilyDto;
import ec.edu.espe.isoguia.admin.AdminDtos.FamilyRequest;
import ec.edu.espe.isoguia.admin.AdminDtos.ItemDto;
import ec.edu.espe.isoguia.admin.AdminDtos.ItemRequest;
import ec.edu.espe.isoguia.admin.AdminDtos.PageDto;
import ec.edu.espe.isoguia.admin.AdminDtos.SectionDto;
import ec.edu.espe.isoguia.admin.AdminDtos.SectionRequest;
import ec.edu.espe.isoguia.admin.AdminDtos.StandardDto;
import ec.edu.espe.isoguia.admin.AdminDtos.StandardRequest;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import jakarta.validation.Valid;
import java.util.List;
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

/** CRUD administrativo de contenido (RF-15 / M7) y bitácora de cambios. */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class AdminCatalogController {

    private final AdminCatalogService catalogo;
    private final AdminAuditService bitacora;

    public AdminCatalogController(AdminCatalogService catalogo, AdminAuditService bitacora) {
        this.catalogo = catalogo;
        this.bitacora = bitacora;
    }

    // ---------------------------------------------------------------- familias

    @GetMapping("/families")
    public List<FamilyDto> listarFamilias() {
        return catalogo.listarFamilias();
    }

    @GetMapping("/families/{familyId}")
    public FamilyDto obtenerFamilia(@PathVariable long familyId) {
        return catalogo.obtenerFamilia(familyId);
    }

    @PostMapping("/families")
    public ResponseEntity<FamilyDto> crearFamilia(@Valid @RequestBody FamilyRequest request,
                                                  @AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(catalogo.crearFamilia(request, actor.getId()));
    }

    @PutMapping("/families/{familyId}")
    public FamilyDto actualizarFamilia(@PathVariable long familyId,
                                       @Valid @RequestBody FamilyRequest request,
                                       @AuthenticationPrincipal AuthenticatedUser actor) {
        return catalogo.actualizarFamilia(familyId, request, actor.getId());
    }

    @DeleteMapping("/families/{familyId}")
    public ResponseEntity<Void> eliminarFamilia(@PathVariable long familyId,
                                                @AuthenticationPrincipal AuthenticatedUser actor) {
        catalogo.eliminarFamilia(familyId, actor.getId());
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ normas

    @GetMapping("/standards")
    public PageDto<StandardDto> listarNormas(@RequestParam(required = false) String q,
                                             @RequestParam(defaultValue = "true") boolean includeInactive,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "50") int size) {
        return catalogo.listarNormas(q, includeInactive, page, size);
    }

    @GetMapping("/standards/{standardId}")
    public StandardDto obtenerNorma(@PathVariable long standardId) {
        return catalogo.obtenerNorma(standardId);
    }

    @PostMapping("/standards")
    public ResponseEntity<StandardDto> crearNorma(@Valid @RequestBody StandardRequest request,
                                                  @AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(catalogo.crearNorma(request, actor.getId()));
    }

    @PutMapping("/standards/{standardId}")
    public StandardDto actualizarNorma(@PathVariable long standardId,
                                       @Valid @RequestBody StandardRequest request,
                                       @AuthenticationPrincipal AuthenticatedUser actor) {
        return catalogo.actualizarNorma(standardId, request, actor.getId());
    }

    @DeleteMapping("/standards/{standardId}")
    public ResponseEntity<Void> desactivarNorma(@PathVariable long standardId,
                                                @AuthenticationPrincipal AuthenticatedUser actor) {
        catalogo.desactivarNorma(standardId, actor.getId());
        return ResponseEntity.noContent().build();
    }

    // --------------------------------------------------------------- apartados

    @GetMapping("/standards/{standardId}/sections")
    public List<SectionDto> listarApartados(@PathVariable long standardId) {
        return catalogo.listarApartados(standardId);
    }

    @PostMapping("/standards/{standardId}/sections")
    public ResponseEntity<SectionDto> crearApartado(@PathVariable long standardId,
                                                    @Valid @RequestBody SectionRequest request,
                                                    @AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(catalogo.crearApartado(standardId, request, actor.getId()));
    }

    @PutMapping("/sections/{sectionId}")
    public SectionDto actualizarApartado(@PathVariable long sectionId,
                                         @Valid @RequestBody SectionRequest request,
                                         @AuthenticationPrincipal AuthenticatedUser actor) {
        return catalogo.actualizarApartado(sectionId, request, actor.getId());
    }

    @DeleteMapping("/sections/{sectionId}")
    public ResponseEntity<Void> desactivarApartado(@PathVariable long sectionId,
                                                   @AuthenticationPrincipal AuthenticatedUser actor) {
        catalogo.desactivarApartado(sectionId, actor.getId());
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ ítems

    @GetMapping("/sections/{sectionId}/items")
    public List<ItemDto> listarItems(@PathVariable long sectionId) {
        return catalogo.listarItems(sectionId);
    }

    @PostMapping("/sections/{sectionId}/items")
    public ResponseEntity<ItemDto> crearItem(@PathVariable long sectionId,
                                             @Valid @RequestBody ItemRequest request,
                                             @AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(catalogo.crearItem(sectionId, request, actor.getId()));
    }

    @PutMapping("/items/{itemId}")
    public ItemDto actualizarItem(@PathVariable long itemId,
                                  @Valid @RequestBody ItemRequest request,
                                  @AuthenticationPrincipal AuthenticatedUser actor) {
        return catalogo.actualizarItem(itemId, request, actor.getId());
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> desactivarItem(@PathVariable long itemId,
                                               @AuthenticationPrincipal AuthenticatedUser actor) {
        catalogo.desactivarItem(itemId, actor.getId());
        return ResponseEntity.noContent().build();
    }

    // ---------------------------------------------------------------- auditoría

    @GetMapping("/audit")
    public List<AuditDto> auditoria(@RequestParam(defaultValue = "50") int limit) {
        return bitacora.listar(limit);
    }
}
