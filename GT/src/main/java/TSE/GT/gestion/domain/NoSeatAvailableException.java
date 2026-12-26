package TSE.GT.gestion.domain;

public class NoSeatAvailableException extends IllegalStateException {
    public NoSeatAvailableException() {
        super("No seat is available in the citizen's municipality");
    }
}
