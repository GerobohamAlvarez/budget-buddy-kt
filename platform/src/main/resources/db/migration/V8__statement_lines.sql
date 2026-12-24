-- The lines of bank statements that were imported. They stay when the movement is edited or deleted.
CREATE TABLE statement_lines (
    movement_id  TEXT    NOT NULL,
    is_transfer  BOOLEAN NOT NULL,
    account_id   TEXT    NOT NULL,
    date         DATE    NOT NULL,
    signed_minor BIGINT  NOT NULL,
    description  TEXT    NOT NULL,
    PRIMARY KEY (movement_id, account_id)
);
CREATE INDEX statement_lines_by_account_and_date ON statement_lines (account_id, date);

-- A transfer with a line is an imported one.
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
FROM transfers f;
