package ec.edu.espe.isoguia.auth.security;

import ec.edu.espe.isoguia.auth.web.SecurityErrorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * CORS con allowlist exacta y defensa CSRF para los endpoints que crean o
 * consumen la cookie de refresh. Si el navegador envía Origin, debe coincidir
 * exactamente con la lista configurada para cualquier petición; además la
 * cookie usa SameSite=Strict. Los rechazos usan RFC 7807.
 */
public class OriginValidationFilter extends OncePerRequestFilter {

    private static final Set<String> METODOS_PERMITIDOS = Set.of(
            "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
    private static final Set<String> CABECERAS_PERMITIDAS = Set.of(
            "authorization", "content-type", "accept", "x-requested-with");
    private static final String CABECERAS = "Authorization, Content-Type, Accept, X-Requested-With";

    private final Set<String> origenesPermitidos;
    private final SecurityErrorWriter errorWriter;

    public OriginValidationFilter(Set<String> origenesPermitidos, SecurityErrorWriter errorWriter) {
        this.origenesPermitidos = origenesPermitidos;
        this.errorWriter = errorWriter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String origin = request.getHeader("Origin");
        if (StringUtils.hasText(origin)) {
            if (!origenesPermitidos.contains(origin)) {
                errorWriter.forbidden(response, request.getRequestURI());
                return;
            }
            response.setHeader("Vary", "Origin");
            response.setHeader("Access-Control-Allow-Origin", origin);
            response.setHeader("Access-Control-Allow-Credentials", "true");

            String metodoSolicitado = request.getHeader("Access-Control-Request-Method");
            if ("OPTIONS".equalsIgnoreCase(request.getMethod()) && StringUtils.hasText(metodoSolicitado)) {
                if (!METODOS_PERMITIDOS.contains(metodoSolicitado.toUpperCase(Locale.ROOT))
                        || !cabecerasPermitidas(request.getHeader("Access-Control-Request-Headers"))) {
                    errorWriter.forbidden(response, request.getRequestURI());
                    return;
                }
                response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
                response.setHeader("Access-Control-Allow-Headers", CABECERAS);
                response.setHeader("Access-Control-Max-Age", "3600");
                response.setStatus(HttpServletResponse.SC_OK);
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private boolean cabecerasPermitidas(String solicitadas) {
        if (!StringUtils.hasText(solicitadas)) {
            return true;
        }
        return List.of(solicitadas.split(",")).stream()
                .map(String::trim)
                .filter(StringUtils::hasText)
                .map(valor -> valor.toLowerCase(Locale.ROOT))
                .allMatch(CABECERAS_PERMITIDAS::contains);
    }
}
