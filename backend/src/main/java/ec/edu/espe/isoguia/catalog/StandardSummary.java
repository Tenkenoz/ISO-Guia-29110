package ec.edu.espe.isoguia.catalog;

import java.time.Instant;

/** Representación StandardSummary del contrato OpenAPI (lista, búsqueda y cabecera de ficha). */
public record StandardSummary(
        Long id,
        String code,
        String title,
        String edition,
        DocumentType documentType,
        AccessType accessType,
        SourceStatus sourceStatus,
        FamilyRef family,
        String officialUrl,
        Instant sourceVerifiedAt,
        boolean active) {

    /** Requiere la familia cargada (p. ej. con {@code @EntityGraph} o {@code join fetch}). */
    public static StandardSummary desde(Standard standard) {
        return new StandardSummary(
                standard.getId(),
                standard.getCode(),
                standard.getTitle(),
                standard.getEdition(),
                standard.getDocumentType(),
                standard.getAccessType(),
                standard.getSourceStatus(),
                FamilyRef.desde(standard.getFamily()),
                standard.getOfficialUrl(),
                standard.getSourceVerifiedAt(),
                standard.isActive());
    }
}
