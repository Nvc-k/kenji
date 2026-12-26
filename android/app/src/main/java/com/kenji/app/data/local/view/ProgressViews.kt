package com.kenji.app.data.local.view

import androidx.room.ColumnInfo
import androidx.room.DatabaseView

@DatabaseView(
    viewName = "daily_pillar_aggregate",
    value = """
        SELECT date, pillar, SUM(duration_sec) AS total_sec
        FROM study_sessions
        WHERE deleted_at_ms IS NULL
        GROUP BY date, pillar
    """
)
data class DailyPillarAggregateView(
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "pillar")
    val pillar: String,
    @ColumnInfo(name = "total_sec")
    val totalSec: Int
)

@DatabaseView(
    viewName = "daily_subject_pen_screen",
    value = """
        SELECT
            date,
            subject_id,
            SUM(CASE WHEN mode = 'VIDEO' THEN duration_sec ELSE 0 END) AS video_sec,
            SUM(CASE WHEN mode IN ('SOLVE', 'SOLVE_PEN') THEN duration_sec ELSE 0 END) AS solve_sec
        FROM study_sessions
        WHERE deleted_at_ms IS NULL AND pillar = 'CBSE' AND subject_id IS NOT NULL
        GROUP BY date, subject_id
    """
)
data class DailySubjectPenScreenView(
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "subject_id")
    val subjectId: String,
    @ColumnInfo(name = "video_sec")
    val videoSec: Int,
    @ColumnInfo(name = "solve_sec")
    val solveSec: Int
)
