package ru.moemenyu.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.data.CatalogLoader
import ru.moemenyu.app.data.Cuisines
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.domain.MenuGenerator
import java.io.File

class CuisinesTest {

    private val catalog = CatalogAndEngineTest.catalog
    private val generator = MenuGenerator(catalog)

    @Test
    fun cuisineDictionaryIsComplete() {
        val expected = listOf(
            "russian", "homemade", "italian", "mediterranean",
            "asian", "georgian", "middle_east", "mexican",
        )
        assertEquals(expected, Cuisines.options.map { it.id })
        assertEquals("Русская", Cuisines.title("russian"))
        assertEquals("Итальянская", Cuisines.title("italian"))
        assertTrue(Cuisines.options.all { it.emoji.isNotBlank() && it.title.isNotBlank() })
        assertFalse(Cuisines.ids.toSet().size != Cuisines.ids.size)
        // unknown ids fall back gracefully
        assertTrue(Cuisines.title("unknown").isNotBlank())
    }

    @Test
    fun recipeCatalogHasManyCuisineBalancedRecipes() {
        assertTrue("expected 190+ recipes, got ${catalog.recipes.size}", catalog.recipes.size >= 190)
        for (recipe in catalog.recipes) {
            assertTrue("${recipe.id}: cuisines expected", recipe.cuisines.isNotEmpty())
            assertTrue("${recipe.id}: unknown cuisine ${recipe.cuisines}", recipe.cuisines.all { it in Cuisines.ids })
            assertFalse(recipe.title.isBlank())
            assertTrue(recipe.ingredients.isNotEmpty())
            assertTrue(recipe.steps.isNotEmpty())
        }
        // every cuisine must support a full day (2-4 meals) under the strict filter
        for (cuisine in Cuisines.ids) {
            val inCuisine = catalog.recipes.filter { cuisine in it.cuisines }
            assertTrue("$cuisine: too few recipes (${inCuisine.size})", inCuisine.size >= 10)
            for (meal in listOf(MealTypes.BREAKFAST, MealTypes.LUNCH, MealTypes.DINNER, MealTypes.SNACK)) {
                val count = inCuisine.count { meal in it.mealTypes }
                assertTrue("$cuisine has only $count recipes for $meal", count >= 2)
            }
        }
    }

    @Test
    fun strictCuisineFilterKeepsOnlySelectedCuisines() {
        val profile = Profile(
            adults = 2, kids = 1, mealsPerDay = 3, budget = 9000,
            preferredCuisines = setOf("italian"), strictCuisines = true, autoRefreshPrices = false,
        )
        val result = generator.generate(profile, seed = 42L)
        assertNotNull(result.plan)
        assertTrue(result.error == null)
        val plan = result.plan!!
        assertEquals(21, plan.slots.size)
        for (slot in plan.slots) {
            val recipe = catalog.recipeById.getValue(slot.recipeId)
            assertTrue("${recipe.id} is not italian: ${recipe.cuisines}", "italian" in recipe.cuisines)
        }
        // eligible list for every meal type is restricted too
        for (meal in MealTypes.all) {
            assertTrue(generator.eligibleRecipes(profile, meal).all { "italian" in it.cuisines })
        }
    }

    @Test
    fun favoriteCuisineBoostsButDoesNotExcludeOthersByDefault() {
        val base = Profile(adults = 2, kids = 0, mealsPerDay = 3, budget = 9000, autoRefreshPrices = false)
        val withPref = base.copy(preferredCuisines = setOf("asian"), strictCuisines = false)
        fun countAsian(profile: Profile) = generator.generate(profile, seed = 12345L).plan!!.slots.count {
            "asian" in catalog.recipeById.getValue(it.recipeId).cuisines
        }
        val baseCount = countAsian(base)
        val boostedCount = countAsian(withPref)
        assertTrue("favorite cuisine should be chosen more often: base=$baseCount boosted=$boostedCount", boostedCount > baseCount)
        // strict=false still allows other cuisines -> eligible set is the whole catalog
        val allEligible = generator.eligibleRecipes(withPref, MealTypes.DINNER).map { it.id }.toSet()
        assertEquals(
            generator.eligibleRecipes(base, MealTypes.DINNER).map { it.id }.toSet(),
            allEligible,
        )
    }

    @Test
    fun loaderParsesCuisinesAndMissingFieldDefaultsToEmpty() {
        val dir = listOf(File("src/main/assets/catalog"), File("app/src/main/assets/catalog")).first { it.isDirectory }
        fun text(name: String) = File(dir, name).readText(Charsets.UTF_8)
        val catalog = CatalogLoader.parse(
            text("departments.json"), text("ingredients.json"),
            text("products.json"), text("recipes.json"), text("magnet_meta.json"),
        )
        assertTrue(catalog.recipe("borscht").cuisines.contains("russian"))
        // legacy recipe JSON without cuisines still parses
        val legacy = CatalogLoader.parse(
            text("departments.json"), text("ingredients.json"), text("products.json"),
            """[{"id":"legacy","title":"Тест","emoji":"🍲","mealTypes":["lunch"],"appliances":[],"diet":["homemade"],"allergens":[],"dislikes":[],"timeMin":10,"servings":1,"tags":[],"ingredients":[{"ingredientId":"water","amount":100}],"steps":["Шаг"],"kbju":{"kcal":10,"protein":1,"fat":1,"carbs":1},"costPerServing":0,"description":""}]""",
            text("magnet_meta.json"),
        )
        assertTrue(legacy.recipe("legacy").cuisines.isEmpty())
    }
}
