package ru.moemenyu.app.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Weekly voting cycle for the community ideas board. Weeks are ISO weeks (Monday-Sunday)
 * in Moscow time, formatted as "2026-W53".
 */
object Weeks {
    val MSK: ZoneId = ZoneId.of("Europe/Moscow")
    private val weekFields: WeekFields = WeekFields.ISO
    private val weekIdRegex = Regex("""^(\d{4})-W(\d{2})$""")
    private val monthsShort = listOf("янв", "фев", "мар", "апр", "мая", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")

    /** ISO week of [instant] in Moscow time, e.g. "2026-W53". */
    fun weekId(instant: Instant = Instant.now()): String {
        val date = instant.atZone(MSK).toLocalDate()
        val year = date.get(weekFields.weekBasedYear())
        val week = date.get(weekFields.weekOfWeekBasedYear())
        return String.format(Locale.US, "%04d-W%02d", year, week)
    }

    /** Monday of the given ISO week, or null for a malformed id. */
    fun weekStart(weekId: String): LocalDate? {
        val match = weekIdRegex.matchEntire(weekId) ?: return null
        val year = match.groupValues[1].toInt()
        val week = match.groupValues[2].toInt()
        if (week !in 1..53) return null
        // January 4 always belongs to ISO week 1.
        val jan4 = LocalDate.of(year, 1, 4)
        val mondayOfWeek1 = jan4.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return mondayOfWeek1.plusWeeks((week - 1).toLong())
    }

    fun weekEnd(weekId: String): LocalDate? = weekStart(weekId)?.plusDays(6)

    /** True while [instant] falls inside the given week (Moscow time). */
    fun isOpen(weekId: String, instant: Instant = Instant.now()): Boolean = weekId == weekId(instant)

    /** Id of the week before the one containing [instant]. */
    fun previousWeekId(instant: Instant = Instant.now()): String {
        val currentMonday = weekStart(weekId(instant)) ?: return weekId(instant)
        val previousInstant = currentMonday.minusDays(7).atStartOfDay(MSK).toInstant()
        return weekId(previousInstant)
    }

    /** Human range like "28 дек – 3 янв". */
    fun formatRange(weekId: String): String {
        val start = weekStart(weekId) ?: return weekId
        val end = start.plusDays(6)
        return "${start.dayOfMonth} ${monthsShort[start.monthValue - 1]} – ${end.dayOfMonth} ${monthsShort[end.monthValue - 1]}"
    }
}
