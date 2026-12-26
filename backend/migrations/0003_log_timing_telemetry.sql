-- Kenji Today v2.3 Log Timing Telemetry

ALTER TABLE study_sessions ADD COLUMN log_source TEXT NOT NULL DEFAULT 'LOG_NOW';
ALTER TABLE study_sessions ADD COLUMN time_variance_min INTEGER NOT NULL DEFAULT 0;
