package ec.edu.espe.isoguia.catalog;

public class StandardNotFoundException extends RuntimeException {
    public StandardNotFoundException() {
        super("La norma no existe o no está disponible en el catálogo.");
    }
}
