package com.kenji.app.ui

import com.kenji.domain.model.IstDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object KenjiFormatters {
    private val headerDateFormatter = DateTimeFormatter.ofPattern("dd · yyyy · MMM", Locale.ENGLISH)
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("dd · MMM", Locale.ENGLISH)

    fun formatHeaderDate(date: IstDate): String = runCatching {
        LocalDate.parse(date.iso).format(headerDateFormatter)
    }.getOrDefault(date.iso)

    fun formatDayMonth(date: IstDate): String = runCatching {
        LocalDate.parse(date.iso).format(dayMonthFormatter)
    }.getOrDefault(date.iso)

    fun formatDurationShort(totalSec: Int): String {
        val sec = totalSec.coerceAtLeast(0)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatChronometer(totalSec: Int): String {
        val sec = totalSec.coerceAtLeast(0)
        val h = sec / 3600
        val m = (sec % 3600) / 60
        val s = sec % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun formatHoursDecimal(totalSec: Long): String {
        val hours = totalSec.toDouble() / 3600.0
        return String.format(Locale.US, "%.1fh", hours)
    }

    fun shortSubjectName(subjectId: String?): String = when (subjectId) {
        "041" -> "Math"
        "043" -> "Chem"
        "042" -> "Phys"
        "083" -> "CS"
        "301" -> "Eng"
        "049" -> "Paint"
        else -> subjectId ?: "General"
    }
}
