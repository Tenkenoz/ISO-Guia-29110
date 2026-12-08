package ec.edu.espe.isoguia.auth.web;

import ec.edu.espe.isoguia.auth.dto.LoginRequest;
import ec.edu.espe.isoguia.auth.dto.LoginResponse;
import ec.edu.espe.isoguia.auth.dto.TokenResponse;
import ec.edu.espe.isoguia.auth.dto.UserDetail;
import ec.edu.espe.isoguia.auth.service.AuthService;
import ec.edu.espe.isoguia.auth.service.RefreshTokenService;
import ec.edu.espe.isoguia.auth.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final RefreshCookieService cookies;

    public AuthController(AuthService authService, RefreshCookieService cookies) {
        this.authService = authService;
        this.cookies = cookies;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthService.LoginResult result = authService.login(request);
        LoginResponse body = new LoginResponse(result.accessToken(), "Bearer", result.expiresIn(), result.resumen());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.crear(result.refreshToken()).toString())
                .body(body);
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(
            @CookieValue(name = RefreshCookieService.COOKIE_NAME, required = false) String refreshToken) {
        RefreshTokenService.Rotacion rotacion = authService.refrescar(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.crear(rotacion.refreshToken()).toString())
                .body(new TokenResponse(rotacion.accessToken(), "Bearer", rotacion.expiresIn()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal AuthenticatedUser principal,
                                       @CookieValue(name = RefreshCookieService.COOKIE_NAME, required = false)
                                       String refreshToken) {
        authService.logout(principal.getId(), refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.limpiar().toString())
                .build();
    }

    @GetMapping("/me")
    public UserDetail me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return authService.detalleActual(principal.getId());
    }
}
