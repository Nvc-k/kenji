-- Kenji v2 D1 SQLite Schema (Clean Cutover)
-- Mirrors Android Room v2 schema 1:1 + sync_idempotency + sync_conflicts + daily_summary_v

-- 1. daily_state
CREATE TABLE IF NOT EXISTS daily_state (
  date TEXT PRIMARY KEY,
  day_mode TEXT NOT NULL,
  tier_snapshot TEXT NOT NULL,
  study_phase_snapshot TEXT NOT NULL,
  notes TEXT NOT NULL DEFAULT '',
  updated_at_ms INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_daily_state_updated ON daily_state (updated_at_ms);

-- 2. study_sessions
CREATE TABLE IF NOT EXISTS study_sessions (
  id TEXT PRIMARY KEY,
  date TEXT NOT NULL,
  pillar TEXT NOT NULL,
  subject_id TEXT,
  chapter_id TEXT,
  mode TEXT NOT NULL,
  duration_sec INTEGER NOT NULL,
  pen_verified INTEGER NOT NULL,
  created_at_ms INTEGER NOT NULL,
  updated_at_ms INTEGER NOT NULL,
  deleted_at_ms INTEGER
);
CREATE INDEX IF NOT EXISTS idx_study_sessions_date ON study_sessions (date, deleted_at_ms);
CREATE INDEX IF NOT EXISTS idx_study_sessions_updated ON study_sessions (updated_at_ms);

-- 3. cbse_subjects
CREATE TABLE IF NOT EXISTS cbse_subjects (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  practical_banked INTEGER NOT NULL,
  practical_max INTEGER NOT NULL,
  theory_max INTEGER NOT NULL,
  min_pass_theory INTEGER NOT NULL,
  baseline_may_2026 INTEGER NOT NULL,
  target_theory_min INTEGER NOT NULL,
  target_theory_max INTEGER NOT NULL,
  practical_carry_verified INTEGER NOT NULL,
  updated_at_ms INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_cbse_subjects_updated ON cbse_subjects (updated_at_ms);

-- 4. cbse_chapters
CREATE TABLE IF NOT EXISTS cbse_chapters (
  id TEXT PRIMARY KEY,
  subject_id TEXT NOT NULL,
  phase_group TEXT NOT NULL,
  attack_order INTEGER NOT NULL,
  title TEXT NOT NULL,
  unit_weight INTEGER NOT NULL,
  status TEXT NOT NULL,
  updated_at_ms INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_cbse_chapters_subject_order ON cbse_chapters (subject_id, attack_order);
CREATE INDEX IF NOT EXISTS idx_cbse_chapters_updated ON cbse_chapters (updated_at_ms);

-- 5. mock_exams
CREATE TABLE IF NOT EXISTS mock_exams (
  id TEXT PRIMARY KEY,
  subject_id TEXT NOT NULL,
  date TEXT NOT NULL,
  duration_sec INTEGER NOT NULL,
  score REAL NOT NULL,
  max_score REAL NOT NULL,
  paper_ref TEXT NOT NULL,
  updated_at_ms INTEGER NOT NULL,
  deleted_at_ms INTEGER
);
CREATE INDEX IF NOT EXISTS idx_mock_exams_subject_date ON mock_exams (subject_id, date);
CREATE INDEX IF NOT EXISTS idx_mock_exams_updated ON mock_exams (updated_at_ms);

-- 6. error_entries (UPSERT-only, no DELETE)
CREATE TABLE IF NOT EXISTS error_entries (
  id TEXT PRIMARY KEY,
  subject_id TEXT NOT NULL,
  chapter_id TEXT NOT NULL,
  prompt_ref TEXT NOT NULL,
  mistake_type TEXT NOT NULL,
  note TEXT NOT NULL DEFAULT '',
  photo_local_path TEXT,
  created_date_ist TEXT NOT NULL,
  due_resolve_at TEXT NOT NULL,
  status TEXT NOT NULL,
  resolve_attempts INTEGER NOT NULL,
  last_resolved_at TEXT,
  updated_at_ms INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_error_entries_queue ON error_entries (status, due_resolve_at);
CREATE INDEX IF NOT EXISTS idx_error_entries_updated ON error_entries (updated_at_ms);

-- 7. anki_daily_snapshots
CREATE TABLE IF NOT EXISTS anki_daily_snapshots (
  id TEXT PRIMARY KEY,
  date TEXT NOT NULL,
  deck_name TEXT NOT NULL,
  source TEXT NOT NULL,
  baseline_remaining_count INTEGER,
  latest_remaining_count INTEGER,
  cp_duration_sec INTEGER NOT NULL,
  manual_duration_sec INTEGER NOT NULL,
  duration_sec INTEGER NOT NULL,
  new_count INTEGER NOT NULL,
  review_count INTEGER NOT NULL,
  correct_count INTEGER NOT NULL,
  lapses_count INTEGER NOT NULL,
  updated_at_ms INTEGER NOT NULL,
  UNIQUE(date, deck_name)
);
CREATE INDEX IF NOT EXISTS idx_anki_snapshots_updated ON anki_daily_snapshots (updated_at_ms);

-- 8. lang_config (singleton row id = 1)
CREATE TABLE IF NOT EXISTS lang_config (
  id INTEGER PRIMARY KEY CHECK (id = 1),
  active_phase TEXT NOT NULL,
  active_tier TEXT NOT NULL,
  total_ko_base_sec INTEGER NOT NULL,
  total_jp_base_sec INTEGER NOT NULL,
  brake_state TEXT NOT NULL,
  brake_last_evaluated_date TEXT,
  comeback_remaining_days INTEGER NOT NULL,
  comeback_last_decremented_date TEXT,
  updated_at_ms INTEGER NOT NULL
);

-- 9. lang_block_completions
CREATE TABLE IF NOT EXISTS lang_block_completions (
  id TEXT PRIMARY KEY,
  date TEXT NOT NULL,
  block_key TEXT NOT NULL,
  completed INTEGER NOT NULL,
  duration_sec INTEGER NOT NULL,
  updated_at_ms INTEGER NOT NULL,
  UNIQUE(date, block_key)
);
CREATE INDEX IF NOT EXISTS idx_lang_blocks_updated ON lang_block_completions (updated_at_ms);

-- 10. deadlines
CREATE TABLE IF NOT EXISTS deadlines (
  id TEXT PRIMARY KEY,
  window_group TEXT NOT NULL,
  title TEXT NOT NULL,
  target_date_ist TEXT NOT NULL,
  escalation_level TEXT NOT NULL,
  checklist_json TEXT NOT NULL,
  acknowledged_at_ms INTEGER,
  updated_at_ms INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_deadlines_updated ON deadlines (updated_at_ms);

-- Sync Infrastructure Tables
CREATE TABLE IF NOT EXISTS sync_idempotency (
  client_mutation_id TEXT PRIMARY KEY,
  request_hash TEXT NOT NULL,
  status TEXT NOT NULL,
  response_json TEXT NOT NULL,
  created_at_ms INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS sync_conflicts (
  id TEXT PRIMARY KEY,
  client_mutation_id TEXT NOT NULL,
  entity_type TEXT NOT NULL,
  entity_id TEXT NOT NULL,
  resolution TEXT NOT NULL,
  local_payload_json TEXT NOT NULL,
  server_payload_json TEXT NOT NULL,
  occurred_at_ms INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_sync_conflicts_occurred ON sync_conflicts (occurred_at_ms);

-- Daily Summary View
CREATE VIEW IF NOT EXISTS daily_summary_v AS
SELECT
  ds.date AS date,
  ds.day_mode AS day_mode,
  ds.tier_snapshot AS tier_snapshot,
  ds.study_phase_snapshot AS study_phase_snapshot,
  COALESCE((
    SELECT SUM(s.duration_sec)
    FROM study_sessions s
    WHERE s.date = ds.date AND s.deleted_at_ms IS NULL AND s.pillar = 'CBSE'
  ), 0) AS cbse_sec,
  COALESCE((
    SELECT SUM(s.duration_sec)
    FROM study_sessions s
    WHERE s.date = ds.date AND s.deleted_at_ms IS NULL AND s.pillar = 'CBSE' AND s.mode = 'VIDEO'
  ), 0) AS video_sec,
  COALESCE((
    SELECT SUM(s.duration_sec)
    FROM study_sessions s
    WHERE s.date = ds.date AND s.deleted_at_ms IS NULL AND s.pillar = 'CBSE' AND s.mode = 'SOLVE'
  ), 0) AS solve_sec,
  COALESCE((
    SELECT SUM(s.duration_sec)
    FROM study_sessions s
    WHERE s.date = ds.date AND s.deleted_at_ms IS NULL AND s.pillar = 'LANGUAGE'
  ), 0) AS lang_sec,
  COALESCE((
    SELECT SUM(a.duration_sec)
    FROM anki_daily_snapshots a
    WHERE a.date = ds.date
  ), 0) AS anki_sec
FROM daily_state ds;

-- Seed Data: 6 CBSE Subjects (198/200 practicals banked)
INSERT OR IGNORE INTO cbse_subjects (
  id, name, practical_banked, practical_max, theory_max, min_pass_theory,
  baseline_may_2026, target_theory_min, target_theory_max, practical_carry_verified, updated_at_ms
) VALUES
  ('041', 'Mathematics', 19, 20, 80, 27, 13, 45, 55, 1, 0),
  ('043', 'Chemistry', 30, 30, 70, 23, 8, 35, 45, 1, 0),
  ('042', 'Physics', 30, 30, 70, 23, 24, 35, 45, 1, 0),
  ('083', 'Computer Science', 30, 30, 70, 23, 45, 52, 60, 1, 0),
  ('301', 'English Core', 20, 20, 80, 27, 62, 65, 72, 1, 0),
  ('049', 'Painting', 69, 70, 30, 10, 19, 20, 25, 1, 0);

-- Seed Data: Window 1 & Window 2 CBSE Deadlines
INSERT OR IGNORE INTO deadlines (
  id, window_group, title, target_date_ist, escalation_level, checklist_json, acknowledged_at_ms, updated_at_ms
) VALUES
  (
    'deadline-win1-july-2027-supp',
    'JULY_2027_SUPP',
    'CBSE July 2027 Supplementary (Chance 3 — Math Only)',
    '2027-07-05',
    'NONE',
    '["Check cbse.gov.in for July 2027 Supplementary Private Candidate circular","Verify Mathematics (041) Chance 3 eligibility and fee deadline"]',
    NULL,
    0
  ),
  (
    'deadline-win2-2028-private',
    'CBSE_2028_PRIVATE',
    'CBSE 2028 Private Candidate Form (Essential Repeat — All 6 Theory)',
    '2027-10-20',
    'NONE',
    '["Verify all 6 practical marks (198/200) carry forward on 2028 circular","Verify 2027-28 deleted syllabus on cbseacademic.nic.in"]',
    NULL,
    0
  );

-- Seed Data: Singleton lang_config row
INSERT OR IGNORE INTO lang_config (
  id, active_phase, active_tier, total_ko_base_sec, total_jp_base_sec,
  brake_state, brake_last_evaluated_date, comeback_remaining_days, comeback_last_decremented_date, updated_at_ms
) VALUES (
  1, 'KO_P1', 'TIER_2_PRE_JOB', 0, 0, 'NORMAL_CARDS', NULL, 0, NULL, 0
);
