package TSE.GT.identity.features.registeraccount;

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
        RegisterAccountResponse response = handler.execute(request);
        return ResponseEntity.created(URI.create("/auth/accounts/" + response.id())).body(response);
    }
}
