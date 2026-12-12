package ec.edu.espe.isoguia.auth.dto;

import ec.edu.espe.isoguia.auth.model.Rol;

public record UserSummary(Long id, String fullName, String email, Rol role) {
}
