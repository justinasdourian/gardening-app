-- Accounts and saved gardens. An account is our own ID; Firebase's is in one column, so we could leave Firebase.
CREATE TABLE accounts (
  id TEXT PRIMARY KEY,
  firebase_id TEXT NOT NULL UNIQUE,
  created_day TEXT NOT NULL
);

-- A set of records saved together: one garden, her seeds or her settings. It's hidden until is_ready.
CREATE TABLE collections (
  id TEXT PRIMARY KEY,
  kind TEXT NOT NULL,
  format_version INTEGER NOT NULL,
  last_change INTEGER NOT NULL DEFAULT 0,
  is_ready INTEGER NOT NULL DEFAULT 0,
  created_day TEXT NOT NULL,
  last_saved_at TEXT
);

CREATE TABLE memberships (
  account_id TEXT NOT NULL,
  collection_id TEXT NOT NULL,
  role TEXT NOT NULL,
  PRIMARY KEY (account_id, collection_id)
);
CREATE INDEX memberships_collection ON memberships (collection_id);

-- contents is the record's JSON, or null once it's deleted. Each change takes the collection's next number.
CREATE TABLE records (
  collection_id TEXT NOT NULL,
  record_id TEXT NOT NULL,
  kind TEXT NOT NULL,
  contents TEXT,
  change_number INTEGER NOT NULL,
  PRIMARY KEY (collection_id, record_id)
);
CREATE INDEX records_change ON records (collection_id, change_number);

-- What a record held before each change, for undoing one garden. Kept 30 days, except that a deleted record's last
-- contents stay until the account is deleted.
CREATE TABLE record_history (
  collection_id TEXT NOT NULL,
  record_id TEXT NOT NULL,
  kind TEXT NOT NULL,
  contents TEXT,
  change_number INTEGER NOT NULL,
  replaced_day TEXT NOT NULL
);
CREATE INDEX record_history_record ON record_history (collection_id, record_id);
CREATE INDEX record_history_day ON record_history (replaced_day);

ALTER TABLE devices ADD COLUMN account_id TEXT;
ALTER TABLE devices ADD COLUMN model TEXT;
ALTER TABLE devices ADD COLUMN is_active INTEGER NOT NULL DEFAULT 0;
CREATE INDEX devices_account ON devices (account_id);
