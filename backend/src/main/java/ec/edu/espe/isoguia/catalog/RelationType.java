package ec.edu.espe.isoguia.catalog;

/**
 * Tipo de relación dirigida entre dos partes (columna {@code relacion_norma.tipo}).
 * Se lee «la norma de origen {@code <tipo>} la norma de destino», p. ej. 5-1-2 GUIA_DE 4-1.
 *
 * <p>La ficha muestra también las relaciones entrantes; para que se lean desde la norma
 * consultada usa la forma inversa ({@link #inverse()}), p. ej. 4-1 GUIADA_POR 5-1-2.
 * Las formas inversas sólo existen en la API: la base de datos y el mapa usan el tipo directo.
 */
public enum RelationType {
    COMPLEMENTA("COMPLEMENTADA_POR"),
    SE_BASA_EN("BASE_DE"),
    GUIA_DE("GUIADA_POR"),
    AMPLIA("AMPLIADA_POR"),
    EVALUA("EVALUADA_POR"),
    CERTIFICA("CERTIFICADA_POR");

    private final String inverse;

    RelationType(String inverse) {
        this.inverse = inverse;
    }

    /** Nombre del tipo leído desde la norma de destino. */
    public String inverse() {
        return inverse;
    }
}
