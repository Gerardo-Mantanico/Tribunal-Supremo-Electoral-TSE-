package TSE.GT.electorado.core.moduleapi;

import java.util.Optional;

public interface IdentityQueryApi {
    boolean isCitizen(String cui);

    Optional<CitizenAccount> findByCui(String cui);

    record CitizenAccount(String cui, String login, String email) {
    }
}
