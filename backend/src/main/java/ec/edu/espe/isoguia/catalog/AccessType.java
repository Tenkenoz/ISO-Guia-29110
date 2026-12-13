package ec.edu.espe.isoguia.catalog;

/**
 * Condición de acceso al documento oficial (columna {@code norma.tipo_acceso}, RN-10).
 * La interfaz la muestra como Gratuito, De pago, Institucional o Verificar.
 */
public enum AccessType {
    GRATUITO,
    PAGO,
    INSTITUCIONAL,
    VERIFICAR
}
