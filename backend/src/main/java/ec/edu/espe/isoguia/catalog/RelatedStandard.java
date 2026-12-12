package ec.edu.espe.isoguia.catalog;

/**
 * Representación RelatedStandard del contrato OpenAPI. {@code relationType} se lee desde la
 * norma consultada: el tipo directo para relaciones salientes y {@link RelationType#inverse()}
 * para las entrantes.
 */
public record RelatedStandard(Long id, String code, String title, String relationType, String description) {
}
