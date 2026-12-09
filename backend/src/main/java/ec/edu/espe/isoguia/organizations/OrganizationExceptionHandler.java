package ec.edu.espe.isoguia.organizations;

import ec.edu.espe.isoguia.auth.web.ProblemSupport;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class OrganizationExceptionHandler {

    @ExceptionHandler(OrganizationValidationException.class)
    ResponseEntity<ProblemDetail> validacion(OrganizationValidationException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemSupport.withErrors(HttpStatus.BAD_REQUEST, "validation",
                "Solicitud inválida", ex.getMessage(), request.getRequestURI(), ex.getErrors());
        return respuesta(problem);
    }

    @ExceptionHandler(OrganizationNotFoundException.class)
    ResponseEntity<ProblemDetail> noEncontrada(OrganizationNotFoundException ex, HttpServletRequest request) {
        return respuesta(ProblemSupport.of(HttpStatus.NOT_FOUND, "not-found", "No encontrado",
                ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(OrganizationForbiddenException.class)
    ResponseEntity<ProblemDetail> prohibida(OrganizationForbiddenException ex, HttpServletRequest request) {
        return respuesta(ProblemSupport.of(HttpStatus.FORBIDDEN, "forbidden", "Acceso denegado",
                ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler({OrganizationConflictException.class, OptimisticLockingFailureException.class,
            OptimisticLockException.class})
    ResponseEntity<ProblemDetail> conflicto(RuntimeException ex, HttpServletRequest request) {
        String detalle = ex instanceof OrganizationConflictException
                ? ex.getMessage()
                : "La organización fue modificada por otra operación. Vuelva a consultarla e intente de nuevo.";
        return respuesta(ProblemSupport.of(HttpStatus.CONFLICT, "conflict", "Conflicto", detalle,
                request.getRequestURI()));
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ProblemDetail> persistencia(DataAccessException ex, HttpServletRequest request) {
        // Nunca exponer mensajes SQL/JDBC al cliente.
        return respuesta(ProblemSupport.of(HttpStatus.INTERNAL_SERVER_ERROR, "persistence",
                "Error interno", "No se pudo completar la operación de persistencia.",
                request.getRequestURI()));
    }

    private ResponseEntity<ProblemDetail> respuesta(ProblemDetail problem) {
        return ResponseEntity.status(problem.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
