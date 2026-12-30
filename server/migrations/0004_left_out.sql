-- What a phone gave up when it caught up with the account: kept in history, and never in a garden.
ALTER TABLE record_history ADD COLUMN is_left_out INTEGER NOT NULL DEFAULT 0;
