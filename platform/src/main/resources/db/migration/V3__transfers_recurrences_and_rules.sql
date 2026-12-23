ALTER TABLE accounts ADD COLUMN archived BOOLEAN NOT NULL DEFAULT false;

ALTER TABLE transactions
    ADD COLUMN status TEXT NOT NULL DEFAULT 'PAID',
    ADD COLUMN origin TEXT NOT NULL DEFAULT 'MANUAL';

CREATE TABLE transfers (
    transfer_id     TEXT PRIMARY KEY,
    -- Shares the sequence of the transactions, to sort them together.
    number          BIGINT NOT NULL DEFAULT nextval('transactions_number_seq'),
    user_id         TEXT   NOT NULL,
    from_account_id TEXT   NOT NULL,
    to_account_id   TEXT   NOT NULL,
    amount_minor    BIGINT NOT NULL,
    date            DATE   NOT NULL,
    description     TEXT   NOT NULL
);
CREATE INDEX transfers_by_user_and_date ON transfers (user_id, date DESC, number DESC);
CREATE INDEX transfers_by_from_account ON transfers (from_account_id);
CREATE INDEX transfers_by_to_account ON transfers (to_account_id);

-- Transactions and transfers together.
CREATE VIEW movements AS
SELECT transaction_id AS id, number, user_id, account_id, NULL::TEXT AS to_account_id, category_id, kind,
    amount_minor, date, description, status, origin
FROM transactions
UNION ALL
SELECT transfer_id, number, user_id, from_account_id, to_account_id, NULL, 'TRANSFER',
    amount_minor, date, description, 'PAID', 'MANUAL'
FROM transfers;

-- What each movement adds to, or takes from, each account.
CREATE VIEW account_moves AS
SELECT account_id, date, status, CASE kind WHEN 'INCOME' THEN amount_minor ELSE -amount_minor END AS signed_minor
FROM transactions
UNION ALL
SELECT from_account_id, date, 'PAID', -amount_minor FROM transfers
UNION ALL
SELECT to_account_id, date, 'PAID', amount_minor FROM transfers;

CREATE TABLE recurrences (
    recurrence_id     TEXT PRIMARY KEY,
    user_id           TEXT   NOT NULL,
    account_id        TEXT   NOT NULL,
    category_id       TEXT   NOT NULL,
    kind              TEXT   NOT NULL,
    amount_minor      BIGINT NOT NULL,
    currency          TEXT   NOT NULL,
    description       TEXT   NOT NULL,
    frequency         TEXT   NOT NULL,
    starts_on         DATE   NOT NULL,
    ends_on           DATE,
    generated_through DATE   NOT NULL,
    next_date         DATE
);
CREATE INDEX recurrences_by_user ON recurrences (user_id);
CREATE INDEX recurrences_by_next_date ON recurrences (next_date);

CREATE TABLE categorization_rules (
    rule_id     TEXT PRIMARY KEY,
    user_id     TEXT NOT NULL,
    text        TEXT NOT NULL,
    category_id TEXT NOT NULL
);
CREATE INDEX categorization_rules_by_user ON categorization_rules (user_id);
