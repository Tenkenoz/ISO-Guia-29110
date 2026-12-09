package ec.edu.espe.isoguia.auth.dto;

public record TokenResponse(String accessToken, String tokenType, int expiresIn) {
}
