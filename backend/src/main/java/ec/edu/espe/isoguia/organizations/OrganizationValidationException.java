package ec.edu.espe.isoguia.organizations;

import java.util.List;
import java.util.Map;

public class OrganizationValidationException extends RuntimeException {

    private final List<Map<String, Object>> errors;

    public OrganizationValidationException(String detail, List<Map<String, Object>> errors) {
        super(detail);
        this.errors = errors == null ? List.of() : List.copyOf(errors);
    }

    public List<Map<String, Object>> getErrors() {
        return errors;
    }
}
