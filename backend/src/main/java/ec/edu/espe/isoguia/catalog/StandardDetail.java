package ec.edu.espe.isoguia.catalog;

import java.time.Instant;
import java.util.List;

/** Representación StandardDetail del contrato OpenAPI: StandardSummary más el contenido de la ficha. */
public record StandardDetail(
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
        boolean active,
        String audience,
        String purpose,
        String introduction,
        String contentSummary,
        String sourceCitation,
        List<RelatedStandard> relatedStandards) {

    static StandardDetail desde(Standard standard, List<RelatedStandard> relatedStandards) {
        StandardSummary resumen = StandardSummary.desde(standard);
        return new StandardDetail(
                resumen.id(),
                resumen.code(),
                resumen.title(),
                resumen.edition(),
                resumen.documentType(),
                resumen.accessType(),
                resumen.sourceStatus(),
                resumen.family(),
                resumen.officialUrl(),
                resumen.sourceVerifiedAt(),
                resumen.active(),
                standard.getAudience(),
                standard.getPurpose(),
                standard.getIntroduction(),
                standard.getContentSummary(),
                standard.getSourceCitation(),
                List.copyOf(relatedStandards));
    }
}
