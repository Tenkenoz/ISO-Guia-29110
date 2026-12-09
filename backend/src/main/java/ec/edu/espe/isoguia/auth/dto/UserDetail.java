package ec.edu.espe.isoguia.auth.dto;

import ec.edu.espe.isoguia.auth.model.Rol;
import java.time.Instant;

public record UserDetail(
        Long id,
        String fullName,
        String email,
        Rol role,
        boolean active,
        Instant lastLoginAt,
        Instant createdAt) {
}
