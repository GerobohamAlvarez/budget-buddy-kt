-- The orders of the funds as movements of the account that pays them: neither an expense nor an income.
CREATE TABLE account_orders (
    order_id     TEXT PRIMARY KEY,
    number       BIGINT NOT NULL DEFAULT nextval('transactions_number_seq'),
    user_id      TEXT   NOT NULL,
    account_id   TEXT   NOT NULL,
    fund_id      TEXT   NOT NULL,
    kind         TEXT   NOT NULL,
    amount_minor BIGINT NOT NULL,
    date         DATE   NOT NULL
);
CREATE INDEX account_orders_by_user_and_date ON account_orders (user_id, date DESC, number DESC);
CREATE INDEX account_orders_by_account ON account_orders (account_id);

CREATE TABLE account_order_funds (
    fund_id TEXT PRIMARY KEY,
    name    TEXT NOT NULL
);

CREATE OR REPLACE VIEW account_moves AS
SELECT account_id, date, status, CASE kind WHEN 'INCOME' THEN amount_minor ELSE -amount_minor END AS signed_minor,
    coalesce(split_from, transaction_id) AS move_id
FROM transactions
UNION ALL
SELECT from_account_id, date, 'PAID', -amount_minor, transfer_id FROM transfers
UNION ALL
SELECT to_account_id, date, 'PAID', amount_minor, transfer_id FROM transfers
UNION ALL
SELECT account_id, date, 'PAID', CASE kind WHEN 'SELL' THEN amount_minor ELSE -amount_minor END, order_id
FROM account_orders;

CREATE OR REPLACE VIEW movements AS
SELECT t.transaction_id AS id, t.number, t.user_id, t.account_id, NULL::TEXT AS to_account_id, t.category_id, t.kind,
    t.amount_minor, t.date, t.description, t.status, t.origin,
    t.split_from IS NOT NULL
        OR EXISTS (SELECT 1 FROM transactions p WHERE p.split_from = t.transaction_id) AS is_part
FROM transactions t
UNION ALL
SELECT f.transfer_id, f.number, f.user_id, f.from_account_id, f.to_account_id, NULL, 'TRANSFER',
    f.amount_minor, f.date, f.description, 'PAID',
    CASE WHEN EXISTS (SELECT 1 FROM statement_lines l WHERE l.movement_id = f.transfer_id)
        THEN 'IMPORTED' ELSE 'MANUAL' END,
    false
FROM transfers f
UNION ALL
SELECT o.order_id, o.number, o.user_id, o.account_id, NULL, NULL, o.kind, o.amount_minor, o.date, n.name, 'PAID',
    'MANUAL', false
FROM account_orders o JOIN account_order_funds n ON n.fund_id = o.fund_id;
