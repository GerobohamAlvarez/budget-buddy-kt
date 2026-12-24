-- The goals from before have no icon, no colour and are not completed: nothing to rebuild.
ALTER TABLE savings_goals ADD COLUMN icon TEXT;
ALTER TABLE savings_goals ADD COLUMN color TEXT;
ALTER TABLE savings_goals ADD COLUMN completed_on DATE;
ALTER TABLE savings_goals ADD COLUMN completed_saved_minor BIGINT;
