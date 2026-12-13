package ec.edu.espe.isoguia.admin;

import ec.edu.espe.isoguia.auth.web.ProblemSupport;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "ec.edu.espe.isoguia.admin")
public class AdminExceptionHandler {

    @ExceptionHandler(AdminValidationException.class)
    ResponseEntity<ProblemDetail> validacion(AdminValidationException ex, HttpServletRequest request) {
        return respuesta(ProblemSupport.withErrors(HttpStatus.BAD_REQUEST, "validation",
                "Solicitud inválida", ex.getMessage(), request.getRequestURI(), ex.getErrors()));
    }

    @ExceptionHandler(AdminNotFoundException.class)
    ResponseEntity<ProblemDetail> noEncontrado(AdminNotFoundException ex, HttpServletRequest request) {
        return respuesta(ProblemSupport.of(HttpStatus.NOT_FOUND, "not-found", "No encontrado",
                ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(AdminConflictException.class)
    ResponseEntity<ProblemDetail> conflicto(AdminConflictException ex, HttpServletRequest request) {
        return respuesta(ProblemSupport.of(HttpStatus.CONFLICT, "conflict", "Conflicto",
                ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> integridad(DataIntegrityViolationException ex, HttpServletRequest request) {
        // Nunca se expone el detalle SQL ni el valor rechazado.
        return respuesta(ProblemSupport.of(HttpStatus.CONFLICT, "conflict", "Conflicto",
                "La operación entra en conflicto con datos existentes (código, orden o correo duplicado).",
                request.getRequestURI()));
    }

    private ResponseEntity<ProblemDetail> respuesta(ProblemDetail problem) {
        return ResponseEntity.status(problem.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
