-- The reports of any dates need the totals by day. They are built again from the events, as version 2.
TRUNCATE report_totals;
ALTER TABLE report_totals RENAME COLUMN month TO day;
