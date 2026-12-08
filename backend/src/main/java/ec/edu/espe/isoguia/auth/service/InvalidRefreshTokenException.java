package ec.edu.espe.isoguia.auth.service;

public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException() {
        super("Refresh token inválido, expirado o revocado");
    }
}
