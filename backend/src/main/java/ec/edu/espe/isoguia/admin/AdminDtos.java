package ec.edu.espe.isoguia.admin;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.catalog.AccessType;
import ec.edu.espe.isoguia.catalog.DocumentType;
import ec.edu.espe.isoguia.catalog.SourceStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/** Contratos internos de administración; los nombres siguen el OpenAPI planificado. */
public final class AdminDtos {

    private AdminDtos() {
    }

    public record FamilyDto(long id, String code, String name, String description, int sortOrder) {
    }

    public record FamilyRequest(
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 120) String name,
            @Size(max = 4000) String description,
            @Min(0) Integer sortOrder) {
    }

    public record RelatedStandardDto(long id, String code, String title, String relationType,
                                     String description) {
    }

    public record StandardDto(
            long id,
            String code,
            String title,
            String edition,
            DocumentType documentType,
            AccessType accessType,
            SourceStatus sourceStatus,
            FamilyDto family,
            String officialUrl,
            Instant sourceVerifiedAt,
            boolean active,
            String audience,
            String purpose,
            String introduction,
            String contentSummary,
            String sourceCitation,
            int sortOrder,
            List<RelatedStandardDto> relatedStandards) {
    }

    public record StandardRequest(
            @NotNull Long familyId,
            @NotBlank @Size(max = 20) String code,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 40) String edition,
            @NotNull DocumentType documentType,
            @Size(max = 300) String audience,
            @Size(max = 4000) String purpose,
            @Size(max = 8000) String introduction,
            @Size(max = 8000) String contentSummary,
            @NotBlank @Size(max = 500) @Pattern(regexp = "^https://.+", message = "debe iniciar con https://")
            String officialUrl,
            @NotNull AccessType accessType,
            @NotBlank @Size(max = 1000) String sourceCitation,
            @NotNull SourceStatus sourceStatus,
            Instant sourceVerifiedAt,
            @Min(0) Integer sortOrder,
            Boolean active) {
    }

    public record PageDto<T>(List<T> content, int page, int size, long totalElements, long totalPages) {
    }

    public record SectionDto(long id, long standardId, String code, String name, String description,
                             int sortOrder, boolean active) {
    }

    public record SectionRequest(
            @NotBlank @Size(max = 20) String code,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 4000) String description,
            @NotNull @Min(0) Integer sortOrder,
            Boolean active) {
    }

    public record ItemDto(long id, long sectionId, String code, String statement, String expectedEvidence,
                          String responsibleRole, int sortOrder, boolean active, String process,
                          String activity, String task, String sourceDocument, String sourceReference,
                          String sourceUrl, String validationStatus) {
    }

    public record ItemRequest(
            @NotBlank @Size(max = 30) String code,
            @NotBlank @Size(max = 4000) String statement,
            @Size(max = 2000) String expectedEvidence,
            @Size(max = 20) String responsibleRole,
            @NotNull @Min(0) Integer sortOrder,
            Boolean active,
            @Size(max = 200) String process,
            @Size(max = 200) String activity,
            @Size(max = 300) String task,
            @Size(max = 500) String sourceDocument,
            @Size(max = 500) String sourceReference,
            @Size(max = 1000) String sourceUrl,
            @Size(max = 24) String validationStatus) {
    }

    public record UserDto(long id, String fullName, String email, Rol role, boolean active,
                          Instant lastLoginAt, Instant createdAt) {
    }

    public record UserCreateRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(min = 12, max = 128) String password,
            @NotNull Rol role) {
    }

    public record UserUpdateRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email @Size(max = 320) String email,
            @NotNull Rol role,
            @Size(min = 12, max = 128) String newPassword,
            Boolean active) {
    }

    public record UserStatusRequest(@NotNull Boolean active) {
    }

    public record UserPageDto(List<UserDto> content, int page, int size, long totalElements, int totalPages) {
    }

    public record AuditDto(long id, long actorId, String actorName, String action, String resource,
                           Long resourceId, String summary, Instant createdAt) {
    }
}
