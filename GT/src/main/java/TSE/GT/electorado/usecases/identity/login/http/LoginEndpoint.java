package TSE.GT.electorado.usecases.identity.login.http;

import TSE.GT.electorado.usecases.identity.login.core.LoginCommand;
import TSE.GT.electorado.usecases.identity.login.core.LoginHandler;
import TSE.GT.electorado.usecases.identity.login.core.LoginResult;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class LoginEndpoint {
    private final LoginHandler handler;

    public LoginEndpoint(LoginHandler handler) {
        this.handler = handler;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResult result = handler.execute(new LoginCommand(request.login(), request.password()));
        return ResponseEntity.ok(new LoginResponse(result.accessToken(), result.tokenType()));
    }
}
