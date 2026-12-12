package ec.edu.espe.isoguia.auth.web;

import ec.edu.espe.isoguia.auth.service.InvalidCredentialsException;
import ec.edu.espe.isoguia.auth.service.InvalidRefreshTokenException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {

    private final RefreshCookieService cookies;

    public ApiExceptionHandler(RefreshCookieService cookies) {
        this.cookies = cookies;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> validacion(MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<Map<String, Object>> errores = new ArrayList<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            Map<String, Object> detalle = new LinkedHashMap<>();
            detalle.put("field", error.getField());
            detalle.put("message", error.getDefaultMessage());
            // El valor rechazado puede contener contraseñas u otros datos privados.
            // El contrato lo permite como campo opcional: no reflejarlo nunca.
            errores.add(detalle);
        }
        return respuesta(ProblemSupport.withErrors(HttpStatus.BAD_REQUEST, "validation", "Solicitud inválida",
                "Los datos enviados no son válidos.", request.getRequestURI(), errores));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class})
    ResponseEntity<ProblemDetail> solicitudInvalida(Exception ex, HttpServletRequest request) {
        return respuesta(ProblemSupport.of(HttpStatus.BAD_REQUEST, "malformed", "Solicitud inválida",
                "El cuerpo o los parámetros de la solicitud no son válidos.", request.getRequestURI()));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ProblemDetail> restriccion(ConstraintViolationException ex, HttpServletRequest request) {
        return respuesta(ProblemSupport.of(HttpStatus.BAD_REQUEST, "validation", "Solicitud inválida",
                "Los datos enviados no son válidos.", request.getRequestURI()));
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    ResponseEntity<ProblemDetail> noAutenticado(InvalidCredentialsException ex, HttpServletRequest request) {
        return respuesta(ProblemSupport.of(HttpStatus.UNAUTHORIZED, "unauthorized", "No autorizado",
                "Autenticación requerida o credenciales inválidas.", request.getRequestURI()));
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    ResponseEntity<ProblemDetail> refreshInvalido(InvalidRefreshTokenException ex, HttpServletRequest request) {
        // Sólo un refresh inválido (revocado, expirado o ausente) invalida la
        // cookie; un login fallido no debe tocar una sesión de refresh válida.
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .header(HttpHeaders.SET_COOKIE, cookies.limpiar().toString())
                .body(ProblemSupport.of(HttpStatus.UNAUTHORIZED, "unauthorized", "No autorizado",
                        "Autenticación requerida o credenciales inválidas.", request.getRequestURI()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ProblemDetail> sinPermiso(AccessDeniedException ex, HttpServletRequest request) {
        return respuesta(ProblemSupport.of(HttpStatus.FORBIDDEN, "forbidden", "Acceso denegado",
                "No tiene permisos para realizar esta operación.", request.getRequestURI()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ProblemDetail> estadoHttp(ResponseStatusException ex, HttpServletRequest request) {
        // Sin este handler el error se reenvía a /error, denegado por seguridad, y
        // se enmascara como 401. Se traduce aquí a ProblemDetail directamente.
        HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
        String type = switch (status) {
            case BAD_REQUEST -> "malformed";
            case UNAUTHORIZED -> "unauthorized";
            case FORBIDDEN -> "forbidden";
            case NOT_FOUND -> "not-found";
            case CONFLICT -> "conflict";
            default -> "error";
        };
        String title = switch (status) {
            case BAD_REQUEST -> "Solicitud inválida";
            case UNAUTHORIZED -> "No autorizado";
            case FORBIDDEN -> "Acceso denegado";
            case NOT_FOUND -> "No encontrado";
            case CONFLICT -> "Conflicto";
            default -> status.getReasonPhrase();
        };
        String detail = ex.getReason() == null || ex.getReason().isBlank()
                ? "No se pudo completar la operación." : ex.getReason();
        return respuesta(ProblemSupport.of(status, type, title, detail, request.getRequestURI()));
    }

    private ResponseEntity<ProblemDetail> respuesta(ProblemDetail problem) {
        return ResponseEntity.status(problem.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
