package TSE.GT.electorado.usecases.identity.registeraccount.http;

import TSE.GT.electorado.usecases.identity.registeraccount.core.RegisterAccountCommand;
import TSE.GT.electorado.usecases.identity.registeraccount.core.RegisterAccountHandler;
import TSE.GT.electorado.usecases.identity.registeraccount.core.RegisterAccountResult;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/auth")
public class RegisterAccountEndpoint {
    private final RegisterAccountHandler handler;

    public RegisterAccountEndpoint(RegisterAccountHandler handler) {
        this.handler = handler;
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterAccountResponse> register(
            @Valid @RequestBody RegisterAccountRequest request
    ) {
        RegisterAccountResult result = handler.execute(
                new RegisterAccountCommand(request.cui(), request.email(), request.password()));
        RegisterAccountResponse response = new RegisterAccountResponse(
                result.id(), result.cui(), result.email(), result.role());
        return ResponseEntity.created(URI.create("/auth/accounts/" + response.id())).body(response);
    }
}
