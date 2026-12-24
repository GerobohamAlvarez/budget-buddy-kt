-- With an account, what is saved is its balance and not saved_minor.
CREATE TABLE savings_goals (
    goal_id      TEXT PRIMARY KEY,
    user_id      TEXT   NOT NULL,
    name         TEXT   NOT NULL,
    target_minor BIGINT NOT NULL,
    saved_minor  BIGINT NOT NULL,
    currency     TEXT   NOT NULL,
    due_on       DATE   NOT NULL,
    account_id   TEXT
);
CREATE INDEX savings_goals_by_user ON savings_goals (user_id, due_on);
