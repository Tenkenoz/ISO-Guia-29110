package ec.edu.espe.isoguia.organizations;

import java.time.Instant;

/** Representación exacta Organization del contrato OpenAPI. */
public record OrganizationDto(
        Long id,
        String name,
        int teamSize,
        TargetProfile targetProfile,
        boolean active,
        long version,
        Instant createdAt,
        Instant updatedAt) {

    static OrganizationDto desde(Organization organization) {
        return new OrganizationDto(
                organization.getId(),
                organization.getName(),
                organization.getTeamSize(),
                organization.getTargetProfile(),
                organization.isActive(),
                organization.getVersion(),
                organization.getCreatedAt(),
                organization.getUpdatedAt());
    }
}
