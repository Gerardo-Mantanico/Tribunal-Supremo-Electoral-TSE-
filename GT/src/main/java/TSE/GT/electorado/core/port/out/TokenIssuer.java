package TSE.GT.electorado.core.port.out;

import TSE.GT.electorado.domain.Account;

public interface TokenIssuer {
    String issue(Account account);
}
