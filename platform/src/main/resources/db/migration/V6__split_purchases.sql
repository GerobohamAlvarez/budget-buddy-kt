-- The first part of the purchase this transaction is another part of.
ALTER TABLE transactions ADD COLUMN split_from TEXT;
CREATE INDEX transactions_by_split ON transactions (split_from) WHERE split_from IS NOT NULL;

CREATE OR REPLACE VIEW movements AS
SELECT t.transaction_id AS id, t.number, t.user_id, t.account_id, NULL::TEXT AS to_account_id, t.category_id, t.kind,
    t.amount_minor, t.date, t.description, t.status, t.origin,
    t.split_from IS NOT NULL
        OR EXISTS (SELECT 1 FROM transactions p WHERE p.split_from = t.transaction_id) AS is_part
FROM transactions t
UNION ALL
SELECT transfer_id, number, user_id, from_account_id, to_account_id, NULL, 'TRANSFER',
    amount_minor, date, description, 'PAID', 'MANUAL', false
FROM transfers;

-- The parts of a purchase share their move_id.
CREATE OR REPLACE VIEW account_moves AS
SELECT account_id, date, status, CASE kind WHEN 'INCOME' THEN amount_minor ELSE -amount_minor END AS signed_minor,
    coalesce(split_from, transaction_id) AS move_id
FROM transactions
UNION ALL
SELECT from_account_id, date, 'PAID', -amount_minor, transfer_id FROM transfers
UNION ALL
SELECT to_account_id, date, 'PAID', amount_minor, transfer_id FROM transfers;
