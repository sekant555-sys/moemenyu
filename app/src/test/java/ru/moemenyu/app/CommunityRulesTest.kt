package ru.moemenyu.app

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.data.AnalyticsEvents
import ru.moemenyu.app.data.Avatars
import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.CartLine
import ru.moemenyu.app.data.CommunityIdea
import ru.moemenyu.app.data.IdeaStatus
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PlannedSlot
import ru.moemenyu.app.data.WeekPlan
import ru.moemenyu.app.domain.IdeaRules
import ru.moemenyu.app.domain.TodayPlan
import ru.moemenyu.app.domain.Weeks

class CommunityRulesTest {

    @Test
    fun avatarCatalogHasTenUniqueCookingOptionsWithValidDefault() {
        assertEquals(10, Avatars.all.size)
        assertEquals(10, Avatars.all.map { it.id }.toSet().size)
        assertEquals(10, Avatars.all.map { it.emoji }.toSet().size)
        assertTrue(Avatars.all.any { it.id == Avatars.DEFAULT })
        assertEquals("🍳", Avatars.emoji(Avatars.DEFAULT))
        assertEquals("🍎", Avatars.emoji("apple"))
        assertEquals("🍳", Avatars.emoji("unknown"))
        assertEquals(Avatars.DEFAULT, Avatars.normalize("nope"))
        assertEquals("pizza", Avatars.normalize("pizza"))
    }

    @Test
    fun weekIdUsesIsoWeeksInMoscowTimeIncludingNewYearBoundary() {
        // 2026-12-29 12:00 MSK is Tuesday of ISO week 53 of 2026.
        assertEquals("2026-W53", Weeks.weekId(Instant.parse("2026-12-29T09:00:00Z")))
        // 2027-01-03 23:59 MSK is still Sunday of 2026-W53.
        assertEquals("2026-W53", Weeks.weekId(Instant.parse("2027-01-03T20:59:00Z")))
        // 2027-01-04 00:00 MSK starts 2027-W01.
        assertEquals("2027-W01", Weeks.weekId(Instant.parse("2027-01-03T21:00:00Z")))
        // UTC New Year is already Jan 1 in Moscow, but still the same week.
        assertEquals("2026-W53", Weeks.weekId(Instant.parse("2026-12-31T23:30:00Z")))
    }

    @Test
    fun weekRangeFormattingAndPreviousWeek() {
        assertEquals(LocalDate.of(2026, 12, 28), Weeks.weekStart("2026-W53"))
        assertEquals(LocalDate.of(2027, 1, 3), Weeks.weekEnd("2026-W53"))
        assertEquals("28 дек – 3 янв", Weeks.formatRange("2026-W53"))
        assertEquals("2026-W52", Weeks.previousWeekId(Instant.parse("2026-12-29T09:00:00Z")))
        assertEquals("2026-W53", Weeks.previousWeekId(Instant.parse("2027-01-04T09:00:00Z")))
        assertNull(Weeks.weekStart("not-a-week"))
        assertTrue(Weeks.isOpen("2026-W53", Instant.parse("2027-01-03T20:59:00Z")))
        assertFalse(Weeks.isOpen("2026-W53", Instant.parse("2027-01-03T21:00:00Z")))
    }

    @Test
    fun nicknameValidationAcceptsLettersDigitsUnderscoreHyphenAndRejectsBadOnes() {
        assertNull(IdeaRules.validateNickname("Катя"))
        assertNull(IdeaRules.validateNickname(" chef_2026 "))
        assertNull(IdeaRules.validateNickname("мама-2"))
        assertNotNull(IdeaRules.validateNickname("а"))
        assertNotNull(IdeaRules.validateNickname(""))
        assertNotNull(IdeaRules.validateNickname("ник с пробелом"))
        assertNotNull(IdeaRules.validateNickname("em@il"))
        assertNotNull(IdeaRules.validateNickname("a".repeat(21)))
        assertNotNull(IdeaRules.validateNickname("хуйня"))
        assertNotNull(IdeaRules.validateNickname("FUCK"))
        assertEquals("катя", IdeaRules.nicknameKey("  КатЯ  "))
        assertEquals(IdeaRules.nicknameKey("Катя"), IdeaRules.nicknameKey("катя"))
    }

    @Test
    fun ideaValidationChecksLengthLinksAndProfanity() {
        assertNull(IdeaRules.validateIdea("Таймер сразу для нескольких блюд"))
        assertNull(IdeaRules.validateIdea("а".repeat(IdeaRules.MAX_IDEA_LENGTH)))
        assertNotNull(IdeaRules.validateIdea("   "))
        assertNotNull(IdeaRules.validateIdea("а".repeat(IdeaRules.MAX_IDEA_LENGTH + 1)))
        assertNotNull(IdeaRules.validateIdea("Сделайте как на https://example.com"))
        assertNotNull(IdeaRules.validateIdea("Ссылка www.site.ru"))
        assertNotNull(IdeaRules.validateIdea("Добавьте бля буду"))
        assertNotNull(IdeaRules.validateIdea("Похуй на цены"))
        assertNotNull(IdeaRules.validateIdea("This is shit"))
        // Ordinary words must pass the filter.
        assertNull(IdeaRules.validateIdea("Добавьте больше овощных супов и салатов"))
    }

    @Test
    fun commentValidationChecksLengthLinksAndProfanity() {
        assertNull(IdeaRules.validateComment("Отличная идея, тоже этого не хватает"))
        assertNull(IdeaRules.validateComment("а".repeat(IdeaRules.MAX_COMMENT_LENGTH)))
        assertNotNull(IdeaRules.validateComment("   "))
        assertNotNull(IdeaRules.validateComment("а".repeat(IdeaRules.MAX_COMMENT_LENGTH + 1)))
        assertNotNull(IdeaRules.validateComment("Смотрите https://example.com"))
        assertNotNull(IdeaRules.validateComment("бля, опять"))
        assertTrue(IdeaRules.MAX_COMMENT_LENGTH == 200)
    }

    @Test
    fun votingSortsByLikesThenEarlierSubmissionThenId() {
        val ideas = listOf(
            idea(id = "b", likeCount = 2, createdAt = 200),
            idea(id = "a", likeCount = 2, createdAt = 100),
            idea(id = "c", likeCount = 5, createdAt = 300),
            idea(id = "d", likeCount = 1, createdAt = 400),
            idea(id = "hidden", likeCount = 99, createdAt = 1, hidden = true),
            idea(id = "done", likeCount = 50, createdAt = 2, status = IdeaStatus.DONE),
        )
        val sorted = IdeaRules.sortedForVoting(ideas)
        assertEquals(listOf("c", "a", "b", "d"), sorted.map { it.id })
        assertEquals("c", IdeaRules.pickWinner(ideas)?.id)
    }

    @Test
    fun tieWinnerIsTheEarlierIdea() {
        val ideas = listOf(
            idea(id = "late", likeCount = 3, createdAt = 500),
            idea(id = "early", likeCount = 3, createdAt = 200),
        )
        assertEquals("early", IdeaRules.pickWinner(ideas)?.id)
        assertNull(IdeaRules.pickWinner(emptyList()))
    }

    @Test
    fun todayPlanMapsWeekdaysMondayZeroAndOrdersMeals() {
        assertEquals(0, TodayPlan.dayIndex(LocalDate.of(2026, 12, 28))) // Monday
        assertEquals(1, TodayPlan.dayIndex(LocalDate.of(2026, 12, 29))) // Tuesday
        assertEquals(6, TodayPlan.dayIndex(LocalDate.of(2027, 1, 3)))   // Sunday
        assertEquals("вторник", TodayPlan.weekdayName(LocalDate.of(2026, 12, 29)))
        assertEquals("29 декабря", TodayPlan.formatDate(LocalDate.of(2026, 12, 29)))
        assertEquals("Сегодня, вторник", TodayPlan.todayHeading(LocalDate.of(2026, 12, 29)))
        val instant = Instant.parse("2026-12-29T09:00:00Z")
        assertEquals(1, TodayPlan.dayIndex(instant, Weeks.MSK))
        // Device zone differs from Moscow: Today uses the device's local date.
        val newYorkEvening = Instant.parse("2026-12-29T02:30:00Z") // 21:30 Dec 28 in New York
        assertEquals(LocalDate.of(2026, 12, 28), TodayPlan.todayDate(newYorkEvening, ZoneId.of("America/New_York")))
        assertEquals(LocalDate.of(2026, 12, 29), TodayPlan.todayDate(newYorkEvening, Weeks.MSK))

        val plan = WeekPlan(
            seed = 1,
            withinBudget = true,
            slots = listOf(
                PlannedSlot(0, MealTypes.DINNER, "r1", 2.0),
                PlannedSlot(1, MealTypes.DINNER, "r2", 2.0),
                PlannedSlot(1, MealTypes.BREAKFAST, "r3", 2.0),
                PlannedSlot(1, MealTypes.LUNCH, "r4", 2.0),
            ),
        )
        assertEquals(
            listOf(MealTypes.BREAKFAST, MealTypes.LUNCH, MealTypes.DINNER),
            TodayPlan.slotsForDay(plan, 1).map { it.mealType },
        )
    }

    @Test
    fun uncheckedLinesExcludeCheckedProductsForTodayShoppingCard() {
        val cart = Cart(
            lines = listOf(
                line("milk", 82.99),
                line("bread", 45.50),
                line("eggs", 120.0),
            ),
            sections = emptyList(),
            stockUsed = emptyList(),
            pantryUsed = emptyList(),
            total = 248.49,
            oldTotal = 248.49,
            savings = 0.0,
            portionsTotal = 42.0,
            budget = 7000,
        )
        val unchecked = TodayPlan.uncheckedLines(cart, setOf("bread"))
        assertEquals(listOf("milk", "eggs"), unchecked.map { it.ingredientId })
        assertEquals(202.99, cart.uncheckedTotal(setOf("bread")), 0.001)
        assertTrue(TodayPlan.uncheckedLines(cart, setOf("milk", "bread", "eggs")).isEmpty())
    }

    @Test
    fun communityAnalyticsEventsCarryNoTextOrNickname() {
        val submitted = AnalyticsEvents.ideaSubmitted(42)
        assertEquals("idea_submitted", submitted.name)
        assertEquals(mapOf("length" to 42), submitted.params)

        val liked = AnalyticsEvents.ideaLiked(true)
        assertEquals("idea_liked", liked.name)
        assertEquals(mapOf("liked" to 1), liked.params)

        val nick = AnalyticsEvents.nicknameSet("pan")
        assertEquals("nickname_set", nick.name)
        assertEquals(mapOf("avatar" to "pan"), nick.params)
    }

    private fun idea(
        id: String,
        likeCount: Int,
        createdAt: Long,
        hidden: Boolean = false,
        status: String = IdeaStatus.OPEN,
    ) = CommunityIdea(
        id = id,
        weekId = "2026-W53",
        text = "Идея $id",
        authorUid = id,
        authorNickname = "user_$id",
        likeCount = likeCount,
        status = status,
        createdAt = createdAt,
        hidden = hidden,
    )

    private fun line(ingredientId: String, total: Double) = CartLine(
        ingredientId = ingredientId,
        name = ingredientId,
        emoji = "•",
        productTitle = ingredientId,
        packs = 1,
        packSize = 1.0,
        packLabel = "1 шт",
        unit = "pcs",
        needAmount = 1.0,
        coveredByStock = 0.0,
        buyAmount = 1.0,
        price = total,
        oldPrice = null,
        lineTotal = total,
        lineOldTotal = total,
        departmentId = "dairy",
        discountPercent = 0,
    )
}
