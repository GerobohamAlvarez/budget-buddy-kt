CREATE TABLE events (
    position    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    stream_id   TEXT        NOT NULL,
    version     BIGINT      NOT NULL,
    type        TEXT        NOT NULL,
    data        JSONB       NOT NULL,
    occurred_on TIMESTAMPTZ NOT NULL,
    UNIQUE (stream_id, version)
);

-- Version of each read model that is built; a missing or older one is rebuilt from the events.
CREATE TABLE projections (
    name    TEXT PRIMARY KEY,
    version INT NOT NULL
);

CREATE TABLE users (
    user_id           TEXT PRIMARY KEY,
    email             TEXT    NOT NULL UNIQUE,
    name              TEXT    NOT NULL,
    password_hash     TEXT,
    language          TEXT    NOT NULL,
    base_currency     TEXT    NOT NULL,
    date_format       TEXT    NOT NULL,
    first_day_of_week TEXT    NOT NULL,
    theme             TEXT    NOT NULL
);

CREATE TABLE users_with_transactions (
    user_id TEXT PRIMARY KEY
);
