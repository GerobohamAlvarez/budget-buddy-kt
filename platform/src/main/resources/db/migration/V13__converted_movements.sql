-- A movement converted to another one hands over its line of the statement: the line counts once.
ALTER TABLE statement_lines ADD COLUMN replaces TEXT;
CREATE INDEX statement_lines_by_replaced ON statement_lines (replaces) WHERE replaces IS NOT NULL;
