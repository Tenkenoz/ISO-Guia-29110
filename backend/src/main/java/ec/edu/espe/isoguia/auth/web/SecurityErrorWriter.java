package ec.edu.espe.isoguia.auth.web;

import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

/**
 * Escribe respuestas RFC 7807 desde la cadena de filtros de seguridad, donde
 * @RestControllerAdvice no interviene.
 */
@Component
public class SecurityErrorWriter {

    private final ObjectMapper objectMapper;

    public SecurityErrorWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void unauthorized(HttpServletResponse response, String instance) throws IOException {
        write(response, ProblemSupport.of(HttpStatus.UNAUTHORIZED, "unauthorized", "No autorizado",
                "Autenticación requerida o credenciales inválidas.", instance));
    }

    public void forbidden(HttpServletResponse response, String instance) throws IOException {
        write(response, ProblemSupport.of(HttpStatus.FORBIDDEN, "forbidden", "Acceso denegado",
                "No tiene permisos para realizar esta operación.", instance));
    }

    public void write(HttpServletResponse response, ProblemDetail problem) throws IOException {
        response.setStatus(problem.getStatus());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
