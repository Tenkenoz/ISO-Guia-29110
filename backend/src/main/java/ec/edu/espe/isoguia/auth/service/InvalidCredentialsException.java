package ec.edu.espe.isoguia.auth.service;

/**
 * Credenciales inválidas o usuario inactivo. La respuesta externa es siempre 401
 * genérica para no permitir enumeración de cuentas.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Credenciales inválidas");
    }
}
