package ec.edu.espe.isoguia.organizations;

import java.math.BigDecimal;

/** Cuerpo de PUT /organizations/{id}; version es opcional para bloqueo optimista. */
public record OrganizationUpdateRequest(String name, BigDecimal teamSize, TargetProfile targetProfile,
                                        Long version) {
}
