-- The records of the save being written, so that they're sent to the database once instead of with every statement.
-- Each save fills and empties it in one transaction, so it's empty the rest of the time.
CREATE TABLE incoming_save (records TEXT NOT NULL);

-- The same table without SQLite's hidden row number, so that a new record counts as 2 rows written instead of 3.
CREATE TABLE new_records (
  collection_id TEXT NOT NULL,
  record_id TEXT NOT NULL,
  kind TEXT NOT NULL,
  contents TEXT,
  change_number INTEGER NOT NULL,
  PRIMARY KEY (collection_id, record_id)
) WITHOUT ROWID;
INSERT INTO new_records SELECT collection_id, record_id, kind, contents, change_number FROM records;
DROP TABLE records;
ALTER TABLE new_records RENAME TO records;
CREATE INDEX records_change ON records (collection_id, change_number);
