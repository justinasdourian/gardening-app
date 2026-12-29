-- Saved answers, shared by everyone. Nothing here says who asked.
CREATE TABLE answers (
  crop TEXT NOT NULL,
  variety TEXT NOT NULL,
  sowing TEXT NOT NULL,
  zone INTEGER NOT NULL,
  prompt_version INTEGER NOT NULL,
  is_crop INTEGER NOT NULL,
  days_to_harvest INTEGER,
  thin_at_days INTEGER,
  fertilize_start_days INTEGER,
  fertilize_every_days INTEGER,
  created_day TEXT NOT NULL,
  PRIMARY KEY (crop, variety, sowing, zone, prompt_version)
);

CREATE TABLE devices (
  phone_id TEXT PRIMARY KEY,
  first_seen_day TEXT NOT NULL,
  last_seen_day TEXT NOT NULL
);

-- One row per person and UTC day. person_kind is 'phone' or 'account'. Old usage without an account is
-- folded into rows with an empty person_id and the kind 'none'.
CREATE TABLE usage (
  person_id TEXT NOT NULL,
  day TEXT NOT NULL,
  person_kind TEXT NOT NULL,
  suggestions INTEGER NOT NULL DEFAULT 0,
  new_answers INTEGER NOT NULL DEFAULT 0,
  limit_stops INTEGER NOT NULL DEFAULT 0,
  input_tokens INTEGER NOT NULL DEFAULT 0,
  output_tokens INTEGER NOT NULL DEFAULT 0,
  cost_nano_usd INTEGER NOT NULL DEFAULT 0,
  PRIMARY KEY (person_id, day)
);
CREATE INDEX usage_day ON usage (day);
