CREATE TABLE account (
    id uuid PRIMARY KEY,
    normalised_login text NOT NULL UNIQUE CHECK (btrim(normalised_login) <> ''),
    display_name text NOT NULL,
    status text NOT NULL CHECK (status IN ('ACTIVE', 'DISABLED')),
    created_at timestamptz NOT NULL,
    disabled_at timestamptz,
    CHECK ((status = 'DISABLED') = (disabled_at IS NOT NULL))
);

CREATE TABLE credential (
    account_id uuid PRIMARY KEY REFERENCES account(id),
    password_hash text NOT NULL,
    changed_at timestamptz NOT NULL
);
