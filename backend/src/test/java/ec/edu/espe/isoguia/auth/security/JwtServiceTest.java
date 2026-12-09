package ec.edu.espe.isoguia.auth.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ec.edu.espe.isoguia.auth.model.Rol;
import ec.edu.espe.isoguia.auth.model.Usuario;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-0123456789abcdefghijk";
    private static final String OTHER_SECRET = "another-secret-0123456789abcdefghijkl";
    private static final String ISSUER = "iso-guia-test";
    private static final Instant NOW = Instant.parse("2026-12-08T12:00:00Z");

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void firmaYVerificaUnAccessTokenConEmisorYVigencia() {
        JwtService service = new JwtService(SECRET, ISSUER, Duration.ofMinutes(15), clock);
        Usuario usuario = usuario(42L);

        JwtClaims claims = service.verify(service.createAccessToken(usuario));

        assertEquals(42L, claims.userId());
    }

    @Test
    void rechazaTokensDeOtroEmisor() {
        JwtService emisor = new JwtService(SECRET, ISSUER, Duration.ofMinutes(15), clock);
        JwtService otroEmisor = new JwtService(SECRET, "otro-emisor", Duration.ofMinutes(15), clock);

        String token = emisor.createAccessToken(usuario(1L));

        assertThrows(InvalidTokenException.class, () -> otroEmisor.verify(token));
    }

    @Test
    void rechazaTokensFirmadosConOtroSecreto() {
        JwtService emisor = new JwtService(SECRET, ISSUER, Duration.ofMinutes(15), clock);
        JwtService otroSecreto = new JwtService(OTHER_SECRET, ISSUER, Duration.ofMinutes(15), clock);

        String token = emisor.createAccessToken(usuario(1L));

        assertThrows(InvalidTokenException.class, () -> otroSecreto.verify(token));
    }

    @Test
    void rechazaTokensExpiradosYMalformados() {
        JwtService emisor = new JwtService(SECRET, ISSUER, Duration.ofSeconds(1), clock);
        String tokenExpirado = emisor.createAccessToken(usuario(1L));
        JwtService verificador = new JwtService(SECRET, ISSUER, Duration.ofSeconds(1),
                Clock.fixed(NOW.plusSeconds(2), ZoneOffset.UTC));

        assertThrows(InvalidTokenException.class, () -> verificador.verify(tokenExpirado));
        assertThrows(InvalidTokenException.class, () -> emisor.verify("no-es-un-jwt"));
        assertThrows(InvalidTokenException.class, () -> emisor.verify(""));
    }

    @Test
    void exigeSecretoDeAlMenos256Bits() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService("", ISSUER, Duration.ofMinutes(15), clock));
        assertThrows(IllegalStateException.class,
                () -> new JwtService("corto", ISSUER, Duration.ofMinutes(15), clock));
    }

    private Usuario usuario(Long id) {
        Usuario usuario = new Usuario("Prueba", "prueba@demo.local", "hash", Rol.EVALUADOR, true);
        usuario.setId(id);
        return usuario;
    }
}
