-- Kenji Today v2.1 Telemetry & Editable Schedule Migration

ALTER TABLE study_sessions ADD COLUMN logged_at_ms INTEGER NOT NULL DEFAULT 0;
ALTER TABLE study_sessions ADD COLUMN logged_hour_ist INTEGER NOT NULL DEFAULT 0;
ALTER TABLE study_sessions ADD COLUMN mode_tag TEXT NOT NULL DEFAULT 'NORMAL';
ALTER TABLE study_sessions ADD COLUMN custom_label TEXT;
ALTER TABLE study_sessions ADD COLUMN note TEXT NOT NULL DEFAULT '';
ALTER TABLE study_sessions ADD COLUMN scheduled_block_id TEXT;

CREATE INDEX IF NOT EXISTS idx_study_sessions_block ON study_sessions (scheduled_block_id);

CREATE TABLE IF NOT EXISTS schedule_blocks (
  id TEXT PRIMARY KEY NOT NULL,
  window TEXT NOT NULL,
  start_time_ist TEXT NOT NULL,
  title TEXT NOT NULL,
  pillar TEXT NOT NULL,
  default_kind TEXT NOT NULL,
  target_min INTEGER NOT NULL,
  days_mask TEXT NOT NULL,
  is_enabled INTEGER NOT NULL,
  sort_order INTEGER NOT NULL,
  updated_at_ms INTEGER NOT NULL,
  deleted_at_ms INTEGER
);
CREATE INDEX IF NOT EXISTS idx_schedule_blocks_order ON schedule_blocks (sort_order);
CREATE INDEX IF NOT EXISTS idx_schedule_blocks_updated ON schedule_blocks (updated_at_ms);

INSERT OR IGNORE INTO schedule_blocks (
  id, window, start_time_ist, title, pillar, default_kind, target_min, days_mask, is_enabled, sort_order, updated_at_ms, deleted_at_ms
) VALUES
  ('sched_morning_anki', 'MORNING', '07:00', 'Morning Korean Anki', 'LANGUAGE', 'ANKI', 12, 'ALL', 1, 10, 0, NULL),
  ('sched_walks_audio', 'MORNING', '08:30', 'Walks / Commute Audio', 'LANGUAGE', 'IMMERSION', 55, 'ALL', 1, 20, 0, NULL),
  ('sched_wknd_am', 'MORNING', '09:30', 'Weekend Grammar & CI (AM)', 'LANGUAGE', 'IMMERSION', 45, 'WEEKEND', 1, 25, 0, NULL),
  ('sched_midday_cbse', 'MIDDAY', '11:00', 'CBSE Core (Pen > Screen)', 'CBSE', 'SOLVE_PEN', 80, 'ALL', 1, 30, 0, NULL),
  ('sched_lunch_reading', 'MIDDAY', '13:30', 'Lunch Audio-First Reading', 'LANGUAGE', 'READING', 20, 'WEEKDAY', 1, 40, 0, NULL),
  ('sched_evening_pc', 'EVENING', '17:30', 'Evening PC Immersion', 'LANGUAGE', 'IMMERSION', 30, 'WEEKDAY', 1, 50, 0, NULL),
  ('sched_wknd_pm', 'EVENING', '17:30', 'Weekend Mined Cards & CI (PM)', 'LANGUAGE', 'OUTPUT', 50, 'WEEKEND', 1, 55, 0, NULL),
  ('sched_night_anki', 'NIGHT', '21:30', 'Pre-Sleep Anki Wrap', 'LANGUAGE', 'ANKI', 10, 'ALL', 1, 60, 0, NULL);

DROP VIEW IF EXISTS daily_summary_v;
CREATE VIEW daily_summary_v AS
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
    WHERE s.date = ds.date AND s.deleted_at_ms IS NULL AND s.pillar = 'CBSE' AND s.mode IN ('SOLVE', 'SOLVE_PEN')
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
