package TSE.GT.electorado.usecases.identity.login.core;

public record LoginResult(String accessToken, String tokenType) {
    public static LoginResult bearer(String token) {
        return new LoginResult(token, "Bearer");
    }
}
