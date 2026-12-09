package ec.edu.espe.isoguia.auth.dto;

public record LoginResponse(String accessToken, String tokenType, int expiresIn, UserSummary user) {
}
