package TSE.GT.identity.features.login;

public record LoginResponse(String accessToken, String tokenType) {
    static LoginResponse bearer(String token) {
        return new LoginResponse(token, "Bearer");
    }
}
