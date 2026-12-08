package ec.edu.espe.isoguia.auth.service;

import ec.edu.espe.isoguia.auth.model.TokenRefresco;
import ec.edu.espe.isoguia.auth.model.Usuario;
import ec.edu.espe.isoguia.auth.repository.TokenRefrescoRepository;
import ec.edu.espe.isoguia.auth.repository.UsuarioRepository;
import ec.edu.espe.isoguia.auth.security.JwtService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RefreshUserRaceTest {
    @Test
    void unaBajaConcurrenteNoSeRevierteConElSnapshotDelUsuario() {
        Instant now = Instant.parse("2026-12-08T12:00:00Z");
        var tokens = mock(TokenRefrescoRepository.class);
        var usuarios = mock(UsuarioRepository.class);
        var jwt = mock(JwtService.class);
        var snapshot = mock(Usuario.class);
        var activoEnBase = new AtomicBoolean(true);
        String raw = "refresh-sintetico-solo-para-prueba";
        when(snapshot.getId()).thenReturn(7L);
        when(snapshot.isActivo()).thenReturn(true); // snapshot anterior a la baja
        when(tokens.findByTokenHash(TokenSecrets.hash(raw)))
                .thenReturn(Optional.of(new TokenRefresco(7L, TokenSecrets.hash(raw), now, now.plusSeconds(3600))));
        when(usuarios.findById(7L)).thenReturn(Optional.of(snapshot));
        when(tokens.revocarSiActivo(anyString(), eq(now), anyString())).thenAnswer(invocation -> {
            activoEnBase.set(false); // otra transacción da de baja al usuario
            return 1;
        });
        when(usuarios.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario obsoleto = invocation.getArgument(0);
            activoEnBase.set(obsoleto.isActivo());
            return obsoleto;
        });
        when(jwt.createAccessToken(any())).thenReturn("jwt-de-prueba");
        var service = new RefreshTokenService(tokens, usuarios, jwt, Duration.ofDays(7),
                Clock.fixed(now, ZoneOffset.UTC));

        assertThrows(InvalidRefreshTokenException.class, () -> service.rotar(raw));
        assertFalse(activoEnBase.get(), "La actualización de último acceso no debe reactivar una cuenta");
        verify(usuarios, never()).save(any());
    }
}
