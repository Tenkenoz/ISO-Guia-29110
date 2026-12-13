package ec.edu.espe.isoguia.admin;

/** Conflicto de unicidad o de integridad en una operación administrativa. */
public class AdminConflictException extends RuntimeException {

    public AdminConflictException(String message) {
        super(message);
    }
}
