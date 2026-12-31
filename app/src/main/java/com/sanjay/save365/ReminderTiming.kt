package com.sanjay.save365

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/** Return the next local calendar occurrence, never the one already elapsed. */
internal fun nextReminder(now: ZonedDateTime, time: LocalTime, weekday: DayOfWeek? = null): ZonedDateTime {
    val date = if (weekday == null) now.toLocalDate() else
        now.toLocalDate().with(TemporalAdjusters.nextOrSame(weekday))
    val next = ZonedDateTime.of(date, time, now.zone)
    return if (next.isAfter(now)) next else
        ZonedDateTime.of(date.plusDays(if (weekday == null) 1L else 7L), time, now.zone)
}
