package ec.edu.espe.isoguia.auth;

import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint exclusivo del classpath de pruebas para verificar 403 por rol.
 * No existe en el artefacto de producción.
 */
@RestController
@RequestMapping("/api/v1/test/secure")
class RoleTestEndpoint {

    @GetMapping("/evaluator")
    @PreAuthorize("hasRole('EVALUADOR')")
    Map<String, Object> evaluator() {
        return Map.of("ok", true);
    }
}
