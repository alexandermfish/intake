ALTER TABLE account RENAME COLUMN normalised_login TO email;
ALTER TABLE account RENAME CONSTRAINT account_normalised_login_key TO account_email_key;
ALTER TABLE account DROP CONSTRAINT account_normalised_login_check;
ALTER TABLE account ADD CONSTRAINT account_email_check CHECK (
    email = lower(email) AND email ~ '^[^@[:space:]]+@[^@[:space:]]+$'
);
