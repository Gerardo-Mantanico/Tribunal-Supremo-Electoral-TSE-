package TSE.GT.electorado.core.exception;

public class RegistrationCapacityExceededException extends RuntimeException {
    public RegistrationCapacityExceededException() {
        super("No registration seat is available");
    }
}
