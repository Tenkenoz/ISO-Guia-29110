package ec.edu.espe.isoguia.auth.service;

import ec.edu.espe.isoguia.auth.dto.LoginRequest;
import ec.edu.espe.isoguia.auth.dto.UserDetail;
import ec.edu.espe.isoguia.auth.dto.UserSummary;
import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import ec.edu.espe.isoguia.auth.security.JwtService;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokens;
    private final JwtService jwtService;
    private final Clock clock;
    private final String hashSenuelo;

    public AuthService(UsuarioRepository usuarios,
                       PasswordEncoder passwordEncoder,
                       RefreshTokenService refreshTokens,
                       JwtService jwtService,
                       Clock clock) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokens = refreshTokens;
        this.jwtService = jwtService;
        this.clock = clock;
        // Mantiene un costo BCrypt comparable cuando el correo no existe.
        this.hashSenuelo = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        Usuario usuario = usuarios.buscarPorCorreoNormalizado(request.email()).orElse(null);
        String hash = usuario == null ? hashSenuelo : usuario.getContrasenaHash();
        boolean coincide = passwordEncoder.matches(request.password(), hash);

        if (usuario == null || !coincide || !usuario.isActivo()) {
            throw new InvalidCredentialsException();
        }

        Instant ahora = clock.instant();
        // Actualizar solo la marca de acceso; guardar un snapshot completo podría
        // sobrescribir una baja o cambio de rol concurrente.
        if (usuarios.actualizarUltimoAccesoSiActivo(usuario.getId(), ahora) != 1) {
            throw new InvalidCredentialsException();
        }

        String refreshToken = refreshTokens.crear(usuario.getId(), ahora);
        String accessToken = jwtService.createAccessToken(usuario);
        return new LoginResult(accessToken, jwtService.expiresInSeconds(), refreshToken, usuario);
    }

    public RefreshTokenService.Rotacion refrescar(String refreshToken) {
        return refreshTokens.rotar(refreshToken);
    }

    public void logout(Long usuarioId, String refreshToken) {
        refreshTokens.revocar(usuarioId, refreshToken);
    }

    @Transactional(readOnly = true)
    public UserDetail detalleActual(Long usuarioId) {
        Usuario usuario = usuarios.findById(usuarioId)
                .filter(Usuario::isActivo)
                .orElseThrow(InvalidCredentialsException::new);
        return new UserDetail(usuario.getId(), usuario.getNombre(), usuario.getCorreo(), usuario.getRol(),
                usuario.isActivo(), usuario.getUltimoAcceso(), usuario.getCreadoEn());
    }

    public record LoginResult(String accessToken, int expiresIn, String refreshToken, Usuario usuario) {
        public UserSummary resumen() {
            return new UserSummary(usuario.getId(), usuario.getNombre(), usuario.getCorreo(), usuario.getRol());
        }
    }
}
