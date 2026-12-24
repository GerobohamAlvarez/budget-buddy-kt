CREATE TABLE funds (
    fund_id    TEXT PRIMARY KEY,
    user_id    TEXT NOT NULL,
    name       TEXT NOT NULL,
    isin       TEXT NOT NULL,
    account_id TEXT NOT NULL,
    UNIQUE (user_id, isin)
);

CREATE TABLE fund_orders (
    order_id     TEXT PRIMARY KEY,
    number       BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id      TEXT    NOT NULL,
    fund_id      TEXT    NOT NULL,
    account_id   TEXT    NOT NULL,
    side         TEXT    NOT NULL,
    date         DATE    NOT NULL,
    amount_minor BIGINT  NOT NULL,
    currency     TEXT    NOT NULL,
    units        NUMERIC NOT NULL
);
CREATE INDEX fund_orders_by_user ON fund_orders (user_id, number);

CREATE TABLE fund_prices (
    fund_id TEXT    NOT NULL,
    date    DATE    NOT NULL,
    user_id TEXT    NOT NULL,
    price   NUMERIC NOT NULL,
    PRIMARY KEY (fund_id, date)
);
CREATE INDEX fund_prices_by_user ON fund_prices (user_id, date);

-- The accounts of the ledger, as the funds need them.
CREATE TABLE paying_accounts (
    account_id      TEXT PRIMARY KEY,
    user_id         TEXT    NOT NULL,
    for_investments BOOLEAN NOT NULL,
    archived        BOOLEAN NOT NULL DEFAULT false
);
