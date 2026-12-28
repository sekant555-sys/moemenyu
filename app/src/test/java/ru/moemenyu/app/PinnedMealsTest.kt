package ru.moemenyu.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.data.Appliances
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PinnedMeals
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.domain.MenuGenerator

class PinnedMealsTest {

    private val catalog = CatalogAndEngineTest.catalog
    private val generator = MenuGenerator(catalog)

    private val profile = Profile(
        adults = 2, kids = 0, mealsPerDay = 3, budget = 20000,
        appliances = Appliances.ids.toSet(), autoRefreshPrices = false,
    )

    @Test
    fun keyAndParseValidateDayAndMealType() {
        val key = PinnedMeals.key(3, MealTypes.LUNCH)
        assertEquals("3:lunch", key)
        assertEquals(3 to MealTypes.LUNCH, PinnedMeals.parse(key))
        assertEquals(0 to MealTypes.BREAKFAST, PinnedMeals.parse("0:breakfast"))
        assertNull(PinnedMeals.parse(""))
        assertNull(PinnedMeals.parse("x:breakfast"))
        assertNull(PinnedMeals.parse("7:breakfast"))
        assertNull(PinnedMeals.parse("-1:dinner"))
        assertNull(PinnedMeals.parse("0:brunch"))
        assertNull(PinnedMeals.parse("0:lunch:extra"))
    }

    @Test
    fun pinnedDishIsPlacedAndRestIsFilled() {
        val pinned = generator.eligibleRecipes(profile, MealTypes.BREAKFAST).first()
        val pinnedMap = mapOf(PinnedMeals.key(0, MealTypes.BREAKFAST) to pinned.id)
        val result = generator.generate(profile, seed = 42L, favorites = emptySet(), pinned = pinnedMap)
        val plan = result.plan
        assertNotNull(plan)
        plan!!
        val slot = plan.slot(0, MealTypes.BREAKFAST)
        assertNotNull(slot)
        assertEquals(pinned.id, slot!!.recipeId)
        assertFalse(slot.isLeftover)
        // all 7 days x 3 meals are filled
        assertEquals(21, plan.slots.size)
        for (day in 0..6) for (mt in listOf(MealTypes.BREAKFAST, MealTypes.LUNCH, MealTypes.DINNER)) {
            assertNotNull("missing $day $mt", plan.slot(day, mt))
        }
    }

    @Test
    fun pinnedMealPrepDoesNotCreateLeftoverPair() {
        val prep = generator.eligibleRecipes(profile, MealTypes.BREAKFAST).first { it.isMealPrep }
        val pinnedMap = mapOf(PinnedMeals.key(0, MealTypes.BREAKFAST) to prep.id)
        val plan = generator.generate(profile, seed = 7L, pinned = pinnedMap).plan!!
        assertEquals(prep.id, plan.slot(0, MealTypes.BREAKFAST)!!.recipeId)
        val next = plan.slot(1, MealTypes.BREAKFAST)
        assertFalse(
            "pinned meal-prep must not auto-fill next day as its leftover",
            next != null && next.recipeId == prep.id && next.leftoverOfDay == 0,
        )
    }

    @Test
    fun pinnedDishSurvivesBudgetOptimisation() {
        val tightProfile = profile.copy(budget = 7000)
        val expensive = generator.eligibleRecipes(tightProfile, MealTypes.DINNER).maxByOrNull { it.costPerServing }!!
        val pinnedMap = mapOf(PinnedMeals.key(3, MealTypes.DINNER) to expensive.id)
        val result = generator.generate(tightProfile, seed = 99L, pinned = pinnedMap)
        val plan = result.plan!!
        assertEquals(expensive.id, plan.slot(3, MealTypes.DINNER)!!.recipeId)
    }

    @Test
    fun ineligibleOrInvalidPinIsIgnored() {
        val stoveProfile = profile.copy(appliances = setOf("stove"))
        // cottage_casserole requires only the oven, so it is not eligible for a stove-only kitchen
        val pinnedMap = mapOf(PinnedMeals.key(0, MealTypes.BREAKFAST) to "cottage_casserole")
        val plan = generator.generate(stoveProfile, seed = 5L, pinned = pinnedMap).plan!!
        assertNotEquals("cottage_casserole", plan.slot(0, MealTypes.BREAKFAST)?.recipeId)
        assertNotNull(plan.slot(0, MealTypes.BREAKFAST))
        assertTrue("invalid keys are ignored", generator.generate(
            profile, seed = 5L, pinned = mapOf("bad:key" to "nope")
        ).plan != null)
    }
}
