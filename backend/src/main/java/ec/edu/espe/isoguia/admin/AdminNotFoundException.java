package ec.edu.espe.isoguia.admin;

/** Recurso administrativo inexistente. */
public class AdminNotFoundException extends RuntimeException {

    public AdminNotFoundException(String recurso) {
        super("No se encontró el recurso administrativo: " + recurso + ".");
    }
}
