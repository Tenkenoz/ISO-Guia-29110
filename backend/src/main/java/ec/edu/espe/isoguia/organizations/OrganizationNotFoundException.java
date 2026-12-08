package ec.edu.espe.isoguia.organizations;

public class OrganizationNotFoundException extends RuntimeException {
    public OrganizationNotFoundException() {
        super("La organización no existe o no está disponible.");
    }
}
