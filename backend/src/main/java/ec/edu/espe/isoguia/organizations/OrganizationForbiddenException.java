package ec.edu.espe.isoguia.organizations;

/** Se traduce a 403 problem+json, sin depender de detalles internos. */
public class OrganizationForbiddenException extends RuntimeException {
    public OrganizationForbiddenException() {
        super("No tiene permisos para realizar esta operación.");
    }
}
