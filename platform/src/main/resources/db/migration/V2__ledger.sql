CREATE TABLE accounts (
    account_id    TEXT PRIMARY KEY,
    user_id       TEXT   NOT NULL,
    name          TEXT   NOT NULL,
    type          TEXT   NOT NULL,
    opening_minor BIGINT NOT NULL,
    opened_on     DATE   NOT NULL
);
CREATE INDEX accounts_by_user ON accounts (user_id);

CREATE TABLE categories (
    category_id TEXT PRIMARY KEY,
    user_id     TEXT NOT NULL,
    name        TEXT NOT NULL,
    kind        TEXT NOT NULL,
    color       TEXT NOT NULL
);
CREATE INDEX categories_by_user ON categories (user_id);

CREATE TABLE transactions (
    transaction_id TEXT PRIMARY KEY,
    -- Order in which they were recorded, to sort those of the same day.
    number         BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id        TEXT   NOT NULL,
    account_id     TEXT   NOT NULL,
    category_id    TEXT   NOT NULL,
    kind           TEXT   NOT NULL,
    amount_minor   BIGINT NOT NULL,
    date           DATE   NOT NULL,
    description    TEXT   NOT NULL
);
CREATE INDEX transactions_by_user_and_date ON transactions (user_id, date DESC, number DESC);
CREATE INDEX transactions_by_account ON transactions (account_id);
CREATE INDEX transactions_by_category ON transactions (category_id);
