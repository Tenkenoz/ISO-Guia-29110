package ec.edu.espe.isoguia.admin;

import ec.edu.espe.isoguia.admin.AdminDtos.UserCreateRequest;
import ec.edu.espe.isoguia.admin.AdminDtos.UserDto;
import ec.edu.espe.isoguia.admin.AdminDtos.UserPageDto;
import ec.edu.espe.isoguia.admin.AdminDtos.UserStatusRequest;
import ec.edu.espe.isoguia.admin.AdminDtos.UserUpdateRequest;
import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Gestión de usuarios y roles; solo el administrador autenticado puede operar. */
@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class AdminUserController {

    private final AdminUserService usuarios;

    public AdminUserController(AdminUserService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    public UserPageDto listar(@RequestParam(required = false) String q,
                              @RequestParam(required = false) Rol role,
                              @RequestParam(required = false) Boolean active,
                              @RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size) {
        return usuarios.listar(q, role, active, page, size);
    }

    @GetMapping("/{userId}")
    public UserDto obtener(@PathVariable long userId) {
        return usuarios.obtener(userId);
    }

    @PostMapping
    public ResponseEntity<UserDto> crear(@Valid @RequestBody UserCreateRequest request,
                                         @AuthenticationPrincipal AuthenticatedUser actor) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(usuarios.crear(request, actor.getId()));
    }

    @PutMapping("/{userId}")
    public UserDto actualizar(@PathVariable long userId,
                              @Valid @RequestBody UserUpdateRequest request,
                              @AuthenticationPrincipal AuthenticatedUser actor) {
        return usuarios.actualizar(userId, request, actor.getId());
    }

    @PatchMapping("/{userId}/status")
    public UserDto cambiarEstado(@PathVariable long userId,
                                 @Valid @RequestBody UserStatusRequest request,
                                 @AuthenticationPrincipal AuthenticatedUser actor) {
        return usuarios.cambiarEstado(userId, request.active(), actor.getId());
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> desactivar(@PathVariable long userId,
                                           @AuthenticationPrincipal AuthenticatedUser actor) {
        usuarios.desactivar(userId, actor.getId());
        return ResponseEntity.noContent().build();
    }
}
