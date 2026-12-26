-- K.E.N.J.I. v1 D1 (SQLite) initial schema

CREATE TABLE IF NOT EXISTS daily_logs (
  date TEXT PRIMARY KEY,
  sync_seq INTEGER NOT NULL,
  version INTEGER NOT NULL,
  day_type TEXT,
  schedule_tier TEXT,
  day_mode TEXT,
  active_lang TEXT,
  energy INTEGER,
  note TEXT,
  updated_at TEXT
);

CREATE TABLE IF NOT EXISTS log_items (
  id TEXT PRIMARY KEY,
  date TEXT NOT NULL REFERENCES daily_logs(date) ON DELETE CASCADE,
  item_key TEXT NOT NULL,
  pillar TEXT NOT NULL,
  status TEXT NOT NULL,
  target_min INTEGER NOT NULL DEFAULT 0,
  actual_min INTEGER NOT NULL DEFAULT 0,
  skip_reason TEXT,
  lang TEXT,
  new_cards INTEGER,
  subject TEXT,
  problems INTEGER,
  project TEXT,
  git_commit INTEGER,
  UNIQUE(date, item_key)
);

CREATE TABLE IF NOT EXISTS extras (
  id TEXT PRIMARY KEY,
  date TEXT NOT NULL REFERENCES daily_logs(date) ON DELETE CASCADE,
  pillar TEXT NOT NULL,
  label TEXT NOT NULL,
  min INTEGER NOT NULL DEFAULT 0,
  lang TEXT,
  is_deleted INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS sync_mutations (
  mutation_id TEXT PRIMARY KEY,
  date TEXT NOT NULL,
  applied_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS sync_state (
  id INTEGER PRIMARY KEY CHECK(id = 1),
  last_seq INTEGER NOT NULL DEFAULT 0
);

INSERT OR IGNORE INTO sync_state (id, last_seq) VALUES (1, 0);

CREATE TABLE IF NOT EXISTS settings (
  key TEXT PRIMARY KEY,
  value TEXT
);

CREATE INDEX IF NOT EXISTS idx_daily_logs_sync_seq ON daily_logs(sync_seq);
CREATE INDEX IF NOT EXISTS idx_log_items_date ON log_items(date);
CREATE INDEX IF NOT EXISTS idx_log_items_pillar ON log_items(pillar);
CREATE INDEX IF NOT EXISTS idx_extras_date ON extras(date);

CREATE VIEW IF NOT EXISTS daily_summary_v AS
SELECT
  dl.date,
  COALESCE((
    SELECT SUM(CASE WHEN li.status IN ('done', 'partial') THEN COALESCE(li.actual_min, 0) ELSE 0 END)
    FROM log_items li
    WHERE li.date = dl.date AND (li.pillar = 'lang' OR li.item_key LIKE 'lang_%')
  ), 0) + COALESCE((
    SELECT SUM(COALESCE(e.min, 0))
    FROM extras e
    WHERE e.date = dl.date AND e.is_deleted = 0 AND e.pillar = 'lang'
  ), 0) AS lang_total_min,
  COALESCE((
    SELECT SUM(CASE WHEN li.status IN ('done', 'partial') THEN COALESCE(li.actual_min, 0) ELSE 0 END)
    FROM log_items li
    WHERE li.date = dl.date AND li.item_key IN ('lang_morning_anki', 'lang_presleep_anki')
  ), 0) AS anki_total_min,
  CASE WHEN COALESCE((
    SELECT SUM(CASE WHEN li.status IN ('done', 'partial') THEN COALESCE(li.actual_min, 0) ELSE 0 END)
    FROM log_items li
    WHERE li.date = dl.date AND li.item_key IN ('lang_morning_anki', 'lang_presleep_anki')
  ), 0) > 22 THEN 1 ELSE 0 END AS anki_over_22m,
  COALESCE((
    SELECT SUM(CASE WHEN li.status IN ('done', 'partial') THEN COALESCE(li.actual_min, 0) ELSE 0 END)
    FROM log_items li
    WHERE li.date = dl.date AND (li.pillar = 'cbse' OR li.item_key = 'cbse_study')
  ), 0) + COALESCE((
    SELECT SUM(COALESCE(e.min, 0))
    FROM extras e
    WHERE e.date = dl.date AND e.is_deleted = 0 AND e.pillar = 'cbse'
  ), 0) AS cbse_total_min,
  COALESCE((
    SELECT SUM(CASE WHEN li.status IN ('done', 'partial') THEN COALESCE(li.problems, 0) ELSE 0 END)
    FROM log_items li
    WHERE li.date = dl.date AND (li.pillar = 'cbse' OR li.item_key = 'cbse_study')
  ), 0) AS cbse_total_problems,
  COALESCE((
    SELECT SUM(CASE WHEN li.status IN ('done', 'partial') THEN COALESCE(li.actual_min, 0) ELSE 0 END)
    FROM log_items li
    WHERE li.date = dl.date AND (li.pillar IN ('tech', 'job') OR li.item_key = 'tech_block')
  ), 0) + COALESCE((
    SELECT SUM(COALESCE(e.min, 0))
    FROM extras e
    WHERE e.date = dl.date AND e.is_deleted = 0 AND e.pillar IN ('tech', 'job')
  ), 0) AS tech_total_min
FROM daily_logs dl;
