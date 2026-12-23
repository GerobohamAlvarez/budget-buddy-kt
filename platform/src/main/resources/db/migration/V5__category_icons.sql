-- The read model is rebuilt from the events at start, which gives each category its icon.
ALTER TABLE categories ADD COLUMN icon TEXT NOT NULL DEFAULT 'OTHER';
