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

        fun fromLocalDate(date: LocalDate): IstDate = IstDate(date.toString())

        fun fromInstant(instant: Instant): IstDate =
            IstDate(instant.atZone(IST_ZONE).toLocalDate().toString())

        fun fromEpochMs(epochMs: Long): IstDate =
            fromInstant(Instant.ofEpochMilli(epochMs))

        fun epochMsAtIstTime(date: IstDate, hhmm: String): Long? = runCatching {
            val parts = hhmm.trim().split(":")
            if (parts.size != 2) return null
            val hour = parts[0].toInt()
            val minute = parts[1].toInt()
            ZonedDateTime.of(date.toLocalDate(), LocalTime.of(hour, minute), IST_ZONE)
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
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
