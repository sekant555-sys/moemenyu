package ru.moemenyu.app.domain

import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.CartLine
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PlannedSlot
import ru.moemenyu.app.data.WeekPlan
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Pure helpers for the Today screen: current weekday, today's meals, remaining shopping. */
object TodayPlan {
    private val weekdays = listOf(
        "понедельник", "вторник", "среда", "четверг", "пятница", "суббота", "воскресенье",
    )
    private val monthsGenitive = listOf(
        "января", "февраля", "марта", "апреля", "мая", "июня",
        "июля", "августа", "сентября", "октября", "ноября", "декабря",
    )

    /** Plan day index: Monday = 0 ... Sunday = 6. */
    fun dayIndex(date: LocalDate): Int = date.dayOfWeek.value - 1

    fun dayIndex(instant: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): Int =
        dayIndex(instant.atZone(zone).toLocalDate())

    fun todayDate(instant: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        instant.atZone(zone).toLocalDate()

    /** Today's slots ordered by meal type (breakfast, lunch, dinner, snack). */
    fun slotsForDay(plan: WeekPlan, day: Int): List<PlannedSlot> =
        plan.slots.filter { it.day == day }
            .sortedBy { MealTypes.all.indexOf(it.mealType).let { idx -> if (idx < 0) Int.MAX_VALUE else idx } }

    fun uncheckedLines(cart: Cart, checked: Set<String>): List<CartLine> =
        cart.lines.filter { it.ingredientId !in checked }

    fun weekdayName(date: LocalDate): String = weekdays[dayIndex(date)]

    /** "29 декабря" */
    fun formatDate(date: LocalDate): String = "${date.dayOfMonth} ${monthsGenitive[date.monthValue - 1]}"

    /** "Сегодня, вторник" */
    fun todayHeading(date: LocalDate): String = "Сегодня, ${weekdayName(date)}"
}
