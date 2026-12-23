-- Limits of each category from a month on; a null limit ends the budget.
CREATE TABLE budget_limits (
    category_id TEXT NOT NULL,
    from_month  DATE NOT NULL,
    user_id     TEXT NOT NULL,
    limit_minor BIGINT,
    PRIMARY KEY (category_id, from_month)
);
CREATE INDEX budget_limits_by_user ON budget_limits (user_id);

CREATE TABLE budget_categories (
    category_id TEXT PRIMARY KEY,
    user_id     TEXT NOT NULL,
    kind        TEXT NOT NULL
);

CREATE TABLE budget_spending (
    category_id TEXT   NOT NULL,
    month       DATE   NOT NULL,
    spent_minor BIGINT NOT NULL,
    PRIMARY KEY (category_id, month)
);

CREATE TABLE report_totals (
    user_id      TEXT   NOT NULL,
    month        DATE   NOT NULL,
    category_id  TEXT   NOT NULL,
    kind         TEXT   NOT NULL,
    status       TEXT   NOT NULL,
    amount_minor BIGINT NOT NULL,
    count        INT    NOT NULL,
    PRIMARY KEY (user_id, month, category_id, kind, status)
);

CREATE TABLE report_openings (
    account_id    TEXT PRIMARY KEY,
    user_id       TEXT   NOT NULL,
    opened_on     DATE   NOT NULL,
    opening_minor BIGINT NOT NULL
);
CREATE INDEX report_openings_by_user ON report_openings (user_id);

CREATE TABLE access_tokens (
    token_id  TEXT PRIMARY KEY,
    number    BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id   TEXT NOT NULL,
    name      TEXT NOT NULL,
    scope     TEXT NOT NULL,
    hash      TEXT NOT NULL UNIQUE,
    issued_on DATE NOT NULL
);
CREATE INDEX access_tokens_by_user ON access_tokens (user_id);

-- Log of the calls of assistants: never the token nor the arguments.
CREATE TABLE mcp_calls (
    call_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id    TEXT        NOT NULL,
    token_name TEXT        NOT NULL,
    tool       TEXT        NOT NULL,
    called_at  TIMESTAMPTZ NOT NULL,
    -- Null if it worked.
    error_code TEXT
);
CREATE INDEX mcp_calls_by_user ON mcp_calls (user_id, call_id DESC);
