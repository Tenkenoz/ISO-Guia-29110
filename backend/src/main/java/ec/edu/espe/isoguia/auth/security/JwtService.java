package ec.edu.espe.isoguia.auth.security;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import ec.edu.espe.isoguia.auth.model.Usuario;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Emite y verifica JWT de acceso con Nimbus JOSE (HMAC-SHA256).
 * No hay criptografía propia: la firma, el parsing y la verificación usan la librería JOSE.
 */
public class JwtService {

    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_ROLE = "role";

    private final MACSigner signer;
    private final MACVerifier verifier;
    private final String issuer;
    private final Duration accessTtl;
    private final Clock clock;

    public JwtService(String secret, String issuer, Duration accessTtl, Clock clock) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "Falta AUTH_JWT_SECRET. Configure un secreto de al menos 32 bytes en el entorno.");
        }
        byte[] key = secret.getBytes(StandardCharsets.UTF_8);
        if (key.length < 32) {
            throw new IllegalStateException(
                    "AUTH_JWT_SECRET debe tener al menos 32 bytes (256 bits) para HS256.");
        }
        if (issuer == null || issuer.isBlank()) {
            throw new IllegalStateException("El emisor JWT no puede estar vacío.");
        }
        if (accessTtl == null || accessTtl.isNegative() || accessTtl.isZero()) {
            throw new IllegalArgumentException("La vigencia del access token debe ser positiva.");
        }
        try {
            this.signer = new MACSigner(key);
            this.verifier = new MACVerifier(key);
        } catch (JOSEException ex) {
            throw new IllegalStateException("No se pudo inicializar el firmador JOSE.", ex);
        }
        this.issuer = issuer;
        this.accessTtl = accessTtl;
        this.clock = clock;
    }

    public String createAccessToken(Usuario usuario) {
        Instant ahora = clock.instant();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(String.valueOf(usuario.getId()))
                .issueTime(Date.from(ahora))
                .expirationTime(Date.from(ahora.plus(accessTtl)))
                .claim(CLAIM_EMAIL, usuario.getCorreo())
                .claim(CLAIM_ROLE, usuario.getRol().name())
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(signer);
        } catch (JOSEException ex) {
            throw new IllegalStateException("No se pudo firmar el access token.", ex);
        }
        return jwt.serialize();
    }

    public JwtClaims verify(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidTokenException("Token vacío");
        }
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())) {
                throw new InvalidTokenException("Algoritmo no permitido");
            }
            if (!verifier.verify(jwt.getHeader(), jwt.getSigningInput(), jwt.getSignature())) {
                throw new InvalidTokenException("Firma inválida");
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            if (!issuer.equals(claims.getIssuer())) {
                throw new InvalidTokenException("Emisor inválido");
            }
            Date expiracion = claims.getExpirationTime();
            if (expiracion == null || !expiracion.toInstant().isAfter(clock.instant())) {
                throw new InvalidTokenException("Token expirado");
            }
            return new JwtClaims(Long.parseLong(claims.getSubject()));
        } catch (ParseException | JOSEException | NumberFormatException ex) {
            throw new InvalidTokenException("Token inválido", ex);
        }
    }

    public int expiresInSeconds() {
        return Math.toIntExact(accessTtl.toSeconds());
    }
}
