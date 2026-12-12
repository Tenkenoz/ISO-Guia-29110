package ec.edu.espe.isoguia.catalog;

/** Representación FamilyRef del contrato OpenAPI. */
public record FamilyRef(Long id, String code, String name) {

    public static FamilyRef desde(Family family) {
        return new FamilyRef(family.getId(), family.getCode(), family.getName());
    }
}
