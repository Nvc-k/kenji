-- K.E.N.J.I. Study Mistakes & App Error logging schema

CREATE TABLE IF NOT EXISTS error_entries (
  id TEXT PRIMARY KEY,
  date TEXT NOT NULL,
  kind TEXT NOT NULL,
  category TEXT NOT NULL,
  title TEXT NOT NULL,
  detail TEXT NOT NULL DEFAULT '',
  fix_note TEXT NOT NULL DEFAULT '',
  sync_seq INTEGER NOT NULL,
  is_deleted INTEGER NOT NULL DEFAULT 0,
  created_at TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_error_entries_date ON error_entries(date);
CREATE INDEX IF NOT EXISTS idx_error_entries_seq ON error_entries(sync_seq);
