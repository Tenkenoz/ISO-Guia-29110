package ec.edu.espe.isoguia.catalog;

import ec.edu.espe.isoguia.auth.web.ProblemSupport;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CatalogExceptionHandler {

    @ExceptionHandler(StandardNotFoundException.class)
    ResponseEntity<ProblemDetail> noEncontrada(StandardNotFoundException ex, HttpServletRequest request) {
        ProblemDetail problem = ProblemSupport.of(HttpStatus.NOT_FOUND, "not-found", "No encontrado",
                ex.getMessage(), request.getRequestURI());
        return ResponseEntity.status(problem.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
