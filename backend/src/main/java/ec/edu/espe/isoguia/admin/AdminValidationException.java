package ec.edu.espe.isoguia.admin;

import java.util.List;
import java.util.Map;

/** Validación de negocio con errores por campo, compatible con RFC 7807. */
public class AdminValidationException extends RuntimeException {

    private final List<Map<String, Object>> errors;

    public AdminValidationException(String message, List<Map<String, Object>> errors) {
        super(message);
        this.errors = List.copyOf(errors);
    }

    public List<Map<String, Object>> getErrors() {
        return errors;
    }
}
