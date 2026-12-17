UPDATE identity.account
SET email = lower(trim(email));

CREATE UNIQUE INDEX ux_account_email ON identity.account (lower(trim(email)));
