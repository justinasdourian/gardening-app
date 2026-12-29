-- Households and what they share (docs/in-progress/shared-gardens-server/tech-spec.md).
CREATE TABLE households (
  id TEXT PRIMARY KEY,
  created_day TEXT NOT NULL,
  ended_day TEXT
);

-- Everyone who is or was in a household. Past members stay, so their name stays on what they did. Deleting an account
-- clears its account_id and name. name_key is the name as compared, so no two people share one.
CREATE TABLE household_members (
  id TEXT PRIMARY KEY,
  household_id TEXT NOT NULL,
  account_id TEXT,
  name TEXT,
  name_key TEXT,
  role TEXT NOT NULL,
  joined_at TEXT NOT NULL,
  left_day TEXT,
  -- When they left or were removed. Only a link made after this brings them back.
  left_at TEXT
);
CREATE INDEX household_members_household ON household_members (household_id);
CREATE UNIQUE INDEX household_members_one_household ON household_members (account_id) WHERE left_day IS NULL;
CREATE UNIQUE INDEX household_members_one_owner ON household_members (household_id)
  WHERE left_day IS NULL AND role = 'owner';
CREATE UNIQUE INDEX household_members_names ON household_members (household_id, name_key) WHERE left_day IS NULL;

-- A link's code is its ID and a signature, so no code is stored.
CREATE TABLE household_invitations (
  id TEXT PRIMARY KEY,
  household_id TEXT NOT NULL,
  created_at TEXT NOT NULL,
  expires_at TEXT NOT NULL,
  used_at TEXT,
  used_by TEXT,
  canceled_at TEXT,
  -- The member who made it. Their unused links are canceled when they leave.
  created_by TEXT NOT NULL
);
CREATE INDEX household_invitations_household ON household_invitations (household_id);

-- household_id marks a shared garden or seed list, and shared_by the member who shared it. copy_of marks a frozen
-- copy, naming what it was copied from.
ALTER TABLE collections ADD COLUMN household_id TEXT;
ALTER TABLE collections ADD COLUMN shared_by TEXT;
ALTER TABLE collections ADD COLUMN copy_of TEXT;
CREATE INDEX collections_household ON collections (household_id);

-- The member who made the change, in a shared garden or seed list.
ALTER TABLE records ADD COLUMN changed_by TEXT;
ALTER TABLE record_history ADD COLUMN changed_by TEXT;
