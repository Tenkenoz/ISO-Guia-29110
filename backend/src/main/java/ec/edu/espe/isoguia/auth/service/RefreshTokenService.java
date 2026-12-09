package ec.edu.espe.isoguia.auth.service;

import ec.edu.espe.isoguia.auth.model.TokenRefresco;
import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.TokenRefrescoRepository;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import ec.edu.espe.isoguia.auth.security.JwtService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

    private final TokenRefrescoRepository tokens;
    private final UsuarioRepository usuarios;
    private final JwtService jwtService;
    private final Duration ttl;
    private final Clock clock;

    public RefreshTokenService(TokenRefrescoRepository tokens,
                               UsuarioRepository usuarios,
                               JwtService jwtService,
                               @Value("${app.auth.refresh-token-ttl:P30D}") Duration ttl,
                               Clock clock) {
        this.tokens = tokens;
        this.usuarios = usuarios;
        this.jwtService = jwtService;
        this.ttl = ttl;
        this.clock = clock;
    }

    @Transactional
    public String crear(Long usuarioId, Instant ahora) {
        String raw = TokenSecrets.nuevoRefreshToken();
        tokens.save(new TokenRefresco(usuarioId, TokenSecrets.hash(raw), ahora, ahora.plus(ttl)));
        return raw;
    }

    @Transactional(noRollbackFor = InvalidRefreshTokenException.class)
    public Rotacion rotar(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new InvalidRefreshTokenException();
        }
        Instant ahora = clock.instant();
        String hashAnterior = TokenSecrets.hash(rawToken);
        TokenRefresco actual = tokens.findByTokenHash(hashAnterior)
                .orElseThrow(InvalidRefreshTokenException::new);

        Usuario usuario = usuarios.findById(actual.getUsuarioId())
                .filter(Usuario::isActivo)
                .orElseGet(() -> {
                    tokens.revocar(hashAnterior, ahora);
                    throw new InvalidRefreshTokenException();
                });

        String nuevoRaw = TokenSecrets.nuevoRefreshToken();
        String nuevoHash = TokenSecrets.hash(nuevoRaw);

        // UPDATE condicional: sólo una petición concurrente puede revocar el token
        // vigente; un replay posterior obtiene 0 filas y falla con 401.
        int rotados = tokens.revocarSiActivo(hashAnterior, ahora, nuevoHash);
        if (rotados != 1) {
            throw new InvalidRefreshTokenException();
        }

        // revocarSiActivo limpia el contexto JPA: el usuario leído quedó como
        // snapshot. Nunca hacer merge de sus campos de rol/activo obsoletos.
        if (usuarios.actualizarUltimoAccesoSiActivo(usuario.getId(), ahora) != 1) {
            throw new InvalidRefreshTokenException();
        }
        tokens.save(new TokenRefresco(usuario.getId(), nuevoHash, ahora, ahora.plus(ttl)));

        return new Rotacion(jwtService.createAccessToken(usuario), jwtService.expiresInSeconds(), nuevoRaw);
    }

    @Transactional
    public void revocar(Long usuarioId, String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        tokens.revocarDeUsuario(TokenSecrets.hash(rawToken), usuarioId, clock.instant());
    }

    public record Rotacion(String accessToken, int expiresIn, String refreshToken) {
    }
}
