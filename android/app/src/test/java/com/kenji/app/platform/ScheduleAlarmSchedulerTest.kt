package com.kenji.app.platform

import com.kenji.domain.model.IstDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalTime
import java.time.ZonedDateTime

class ScheduleAlarmSchedulerTest {

    private fun istMs(isoDate: String, hour: Int, minute: Int, second: Int = 0): Long {
        val date = IstDate(isoDate).toLocalDate()
        return ZonedDateTime.of(date, LocalTime.of(hour, minute, second), IstDate.IST_ZONE)
            .toInstant()
            .toEpochMilli()
    }

    @Test
    fun `fires 5 minutes before startTimeIst on matching day`() {
        val today = IstDate("2027-01-18") // Monday
        val nowMs = istMs("2027-01-18", 10, 0)

        val triggerMs = ScheduleAlarmScheduler.computeNextTriggerMs(
            startTimeIst = "11:00",
            daysMask = "ALL",
            todayIst = today,
            nowMs = nowMs
        )

        assertEquals(istMs("2027-01-18", 10, 55), triggerMs)
    }

    @Test
    fun `midnight wrap-around fires at 23-57 previous day for 00-02 WEEKDAY block`() {
        val sunday = IstDate("2027-01-17") // Sunday
        val nowMs = istMs("2027-01-17", 23, 50)

        val triggerMs = ScheduleAlarmScheduler.computeNextTriggerMs(
            startTimeIst = "00:02",
            daysMask = "WEEKDAY",
            todayIst = sunday,
            nowMs = nowMs
        )

        assertEquals(istMs("2027-01-17", 23, 57), triggerMs)
    }

    @Test
    fun `exact trigger time and past trigger time roll forward to next matching day`() {
        val monday = IstDate("2027-01-18")

        val atExactTrigger = ScheduleAlarmScheduler.computeNextTriggerMs(
            startTimeIst = "11:00",
            daysMask = "ALL",
            todayIst = monday,
            nowMs = istMs("2027-01-18", 10, 55)
        )
        assertEquals(istMs("2027-01-19", 10, 55), atExactTrigger)

        val afterTriggerBeforeStart = ScheduleAlarmScheduler.computeNextTriggerMs(
            startTimeIst = "11:00",
            daysMask = "ALL",
            todayIst = monday,
            nowMs = istMs("2027-01-18", 10, 56)
        )
        assertEquals(istMs("2027-01-19", 10, 55), afterTriggerBeforeStart)
    }

    @Test
    fun `WEEKDAY mask skips Saturday and Sunday and rolls to Monday`() {
        val friday = IstDate("2027-01-22") // Friday
        val nowMs = istMs("2027-01-22", 10, 56)

        val triggerMs = ScheduleAlarmScheduler.computeNextTriggerMs(
            startTimeIst = "11:00",
            daysMask = "WEEKDAY",
            todayIst = friday,
            nowMs = nowMs
        )

        assertEquals(istMs("2027-01-25", 10, 55), triggerMs)
    }

    @Test
    fun `WEEKEND mask skips weekdays and picks Saturday`() {
        val wednesday = IstDate("2027-01-20") // Wednesday
        val nowMs = istMs("2027-01-20", 10, 0)

        val triggerMs = ScheduleAlarmScheduler.computeNextTriggerMs(
            startTimeIst = "11:00",
            daysMask = "WEEKEND",
            todayIst = wednesday,
            nowMs = nowMs
        )

        assertEquals(istMs("2027-01-23", 10, 55), triggerMs)
    }

    @Test
    fun `invalid startTimeIst returns null`() {
        val today = IstDate("2027-01-18")
        val nowMs = istMs("2027-01-18", 10, 0)

        assertNull(
            ScheduleAlarmScheduler.computeNextTriggerMs("25:00", "ALL", today, nowMs)
        )
        assertNull(
            ScheduleAlarmScheduler.computeNextTriggerMs("bad", "ALL", today, nowMs)
        )
    }
}
