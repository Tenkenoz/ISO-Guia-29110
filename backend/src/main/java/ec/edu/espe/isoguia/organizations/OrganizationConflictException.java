package ec.edu.espe.isoguia.organizations;

public class OrganizationConflictException extends RuntimeException {
    public OrganizationConflictException() {
        super("La organización fue modificada por otra operación. Vuelva a consultarla e intente de nuevo.");
    }
}
