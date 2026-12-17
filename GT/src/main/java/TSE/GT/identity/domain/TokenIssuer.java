package TSE.GT.identity.domain;

public interface TokenIssuer {
    String issue(Account account);
}
