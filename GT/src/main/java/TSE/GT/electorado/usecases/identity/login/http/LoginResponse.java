package TSE.GT.electorado.usecases.identity.login.http;

public record LoginResponse(String accessToken, String tokenType) {
    static LoginResponse bearer(String token) {
        return new LoginResponse(token, "Bearer");
    }
}
