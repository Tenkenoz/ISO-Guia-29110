package ec.edu.espe.isoguia.auth.web;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class RefreshCookieService {

    public static final String COOKIE_NAME = "refresh_token";
    public static final String COOKIE_PATH = "/api/v1/auth";

    private final Duration ttl;
    private final boolean secure;

    public RefreshCookieService(@Value("${app.auth.refresh-token-ttl:P30D}") Duration ttl,
                                @Value("${app.auth.refresh-cookie.secure:true}") boolean secure) {
        this.ttl = ttl;
        this.secure = secure;
    }

    public ResponseCookie crear(String refreshToken) {
        return ResponseCookie.from(COOKIE_NAME, refreshToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(ttl)
                .build();
    }

    public ResponseCookie limpiar() {
        return ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(Duration.ZERO)
                .build();
    }
}
