package ec.edu.espe.isoguia.auth.security;

import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Autentica el Bearer JWT y recarga el usuario activo desde la base de datos en
 * cada petición, de modo que una baja o cambio de rol tiene efecto inmediato.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIJO = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioRepository usuarios;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarios) {
        this.jwtService = jwtService;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(PREFIJO)) {
            String token = header.substring(PREFIJO.length()).trim();
            try {
                JwtClaims claims = jwtService.verify(token);
                usuarios.findById(claims.userId())
                        .filter(Usuario::isActivo)
                        .ifPresent(usuario -> autenticar(request, usuario));
            } catch (InvalidTokenException ex) {
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }

    private void autenticar(HttpServletRequest request, Usuario usuario) {
        AuthenticatedUser principal = new AuthenticatedUser(
                usuario.getId(), usuario.getNombre(), usuario.getCorreo(), usuario.getRol(), usuario.isActivo());
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
