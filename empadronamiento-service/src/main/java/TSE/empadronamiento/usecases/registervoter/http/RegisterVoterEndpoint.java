package TSE.empadronamiento.usecases.registervoter.http;

import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.domain.SagaFailure;
import TSE.empadronamiento.domain.SagaState;
import TSE.empadronamiento.platform.shared.security.CurrentUser;
import TSE.empadronamiento.platform.shared.web.ProblemResponses;
import TSE.empadronamiento.usecases.getsaga.http.SagaResponse;
import TSE.empadronamiento.usecases.registervoter.core.RegisterVoterHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/registration")
public class RegisterVoterEndpoint {
    private final RegisterVoterHandler handler;

    public RegisterVoterEndpoint(RegisterVoterHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    @PreAuthorize("hasRole('CITIZEN')")
    @Operation(summary = "Empadronarse (inicia la SAGA)")
    @ApiResponse(responseCode = "201", description = "SAGA completada: ciudadano empadronado")
    @ApiResponse(responseCode = "202", description = "La SAGA sigue en curso; consúltela en Location")
    @ApiResponse(responseCode = "400", description = "Ciudadano no elegible")
    @ApiResponse(responseCode = "409", description = "Ya empadronado, sin cupo o periodo cerrado")
    @ApiResponse(responseCode = "503", description = "Un servicio necesario no está disponible; si hizo falta, se compensó")
    @ApiResponse(responseCode = "504", description = "Un servicio necesario no respondió a tiempo")
    public ResponseEntity<?> register(@PathVariable UUID electionId, HttpServletRequest request,
                                      HttpServletResponse response) {
        RegistrationSaga saga = handler.execute(electionId, new Cui(CurrentUser.requireCitizenCui()));
        if (saga.state() == SagaState.COMPLETADA) {
            return ResponseEntity.created(URI.create(request.getContextPath() + "/elections/" + electionId
                    + "/registration/me")).body(RegisterVoterResponse.from(saga));
        }
        URI sagaLocation = URI.create(request.getContextPath() + "/registration-sagas/" + saga.id());
        if (saga.failure().isEmpty()) {
            return ResponseEntity.accepted().location(sagaLocation).body(SagaResponse.from(saga));
        }
        // Si la liberación sigue pendiente el resultado para el ciudadano ya se conoce: no quedó empadronado.
        SagaFailure failure = saga.failure().get();
        HttpStatus status = statusFor(failure.code());
        ProblemDetail problem = ProblemResponses.problem(status, "Registration not completed", failure.reason(),
                request, response);
        problem.setProperty("sagaId", saga.id());
        problem.setProperty("sagaState", saga.state());
        problem.setProperty("failureCode", failure.code());
        return ResponseEntity.status(status).location(sagaLocation).body(problem);
    }

    private static HttpStatus statusFor(SagaFailure.Code code) {
        return switch (code) {
            case NO_ELEGIBLE -> HttpStatus.BAD_REQUEST;
            case SIN_CUPO, CONFLICTO -> HttpStatus.CONFLICT;
            case TIEMPO_AGOTADO -> HttpStatus.GATEWAY_TIMEOUT;
            case SERVICIO_NO_DISPONIBLE, REGISTRO_FALLIDO, INTERRUMPIDA -> HttpStatus.SERVICE_UNAVAILABLE;
        };
    }
}
