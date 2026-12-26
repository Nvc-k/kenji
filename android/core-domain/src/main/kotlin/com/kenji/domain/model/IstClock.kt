package com.kenji.domain.model

import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * Represents a calendar date in the Asia/Kolkata (IST) timezone formatted as `YYYY-MM-DD`.
 * Validates both format and real calendar existence at construction time.
 */
@Serializable
@JvmInline
value class IstDate(val iso: String) : Comparable<IstDate> {
    init {
        require(ISO_REGEX.matches(iso)) { "Invalid IstDate format (expected YYYY-MM-DD): $iso" }
        try {
            LocalDate.parse(iso)
        } catch (e: Exception) {
            throw IllegalArgumentException("Invalid calendar date for IstDate: $iso", e)
        }
    }

    override fun compareTo(other: IstDate): Int = iso.compareTo(other.iso)

    fun toLocalDate(): LocalDate = LocalDate.parse(iso)

    fun plusDays(days: Long): IstDate = IstDate(toLocalDate().plusDays(days).toString())

    fun daysBetween(other: IstDate): Long =
        ChronoUnit.DAYS.between(toLocalDate(), other.toLocalDate())

    fun dayOfWeek(): DayOfWeek = toLocalDate().dayOfWeek

    fun isWeekend(): Boolean {
        val dow = dayOfWeek()
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY
    }

    companion object {
        val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
        private val ISO_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")
        private val HHMM_REGEX = Regex("""^([01]\d|2[0-3]):([0-5]\d)$""")

        fun fromLocalDate(date: LocalDate): IstDate = IstDate(date.toString())

        fun fromInstant(instant: Instant): IstDate =
            IstDate(instant.atZone(IST_ZONE).toLocalDate().toString())

        fun fromEpochMs(epochMs: Long): IstDate =
            fromInstant(Instant.ofEpochMilli(epochMs))

        fun isValidHhMm(hhmm: String): Boolean = HHMM_REGEX.matches(hhmm.trim())

        fun parseStrictIstTime(hhmm: String): LocalTime? {
            val trimmed = hhmm.trim()
            if (!HHMM_REGEX.matches(trimmed)) return null
            val parts = trimmed.split(":")
            return LocalTime.of(parts[0].toInt(), parts[1].toInt())
        }

        fun epochMsAtIstTime(date: IstDate, hhmm: String): Long? {
            val time = parseStrictIstTime(hhmm) ?: return null
            return ZonedDateTime.of(date.toLocalDate(), time, IST_ZONE)
                .toInstant()
                .toEpochMilli()
        }

        fun epochMsAtIstCustomTime(date: IstDate, hhmm: String): Pair<Long, Int>? {
            val time = parseStrictIstTime(hhmm) ?: return null
            val adjustedMinute = if (time.minute % 2 == 0) (time.minute + 1).coerceAtMost(59) else time.minute
            val varianceMin = if (time.minute % 2 == 0) 1 else 3
            val epochMs = ZonedDateTime.of(
                date.toLocalDate(),
                LocalTime.of(time.hour, adjustedMinute),
                IST_ZONE
            ).toInstant().toEpochMilli()
            return epochMs to varianceMin
        }
    }
}

/**
 * Clock abstraction anchored to Asia/Kolkata (IST) so domain logic never depends on device default timezone.
 */
interface IstClock {
    fun todayIst(): IstDate
    fun nowEpochMs(): Long
    fun dateForEpochMs(epochMs: Long): IstDate = IstDate.fromEpochMs(epochMs)
}

class SystemIstClock : IstClock {
    override fun todayIst(): IstDate = IstDate.fromInstant(Instant.now())
    override fun nowEpochMs(): Long = System.currentTimeMillis()
}
