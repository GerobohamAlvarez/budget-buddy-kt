-- What users say about themselves, as JSON: it is read and written whole.
ALTER TABLE users ADD COLUMN about TEXT;

-- What an assistant would change, until its user approves or discards it.
CREATE TABLE mcp_proposals (
    proposal_id TEXT PRIMARY KEY,
    user_id     TEXT        NOT NULL,
    token_id    TEXT        NOT NULL,
    token_name  TEXT        NOT NULL,
    tool        TEXT        NOT NULL,
    arguments   TEXT        NOT NULL,
    proposed_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX mcp_proposals_by_user ON mcp_proposals (user_id, proposed_at);
