package ru.moemenyu.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.data.Allergens
import ru.moemenyu.app.data.Appliances
import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.Catalog
import ru.moemenyu.app.data.CatalogLoader
import ru.moemenyu.app.data.Diet
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PersistedState
import ru.moemenyu.app.data.PlannedSlot
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.data.UserStateCodec
import ru.moemenyu.app.data.WeekPlan
import ru.moemenyu.app.domain.MenuGenerator
import java.io.File

class CatalogAndEngineTest {

    companion object {
        val catalog: Catalog by lazy { loadCatalog() }
        val generator: MenuGenerator by lazy { MenuGenerator(catalog) }

        fun loadCatalog(): Catalog {
            val dir = listOf(File("src/main/assets/catalog"), File("app/src/main/assets/catalog"))
                .first { it.isDirectory }
            fun text(name: String) = File(dir, name).readText(Charsets.UTF_8)
            return CatalogLoader.parse(
                text("departments.json"), text("ingredients.json"),
                text("products.json"), text("recipes.json"),
            )
        }
    }

    private val allAppliances = Appliances.ids.toSet()

    private fun profile(
        adults: Int = 2,
        kids: Int = 0,
        meals: Int = 3,
        budget: Int = 9000,
        appliances: Set<String> = allAppliances,
        diet: String = "any",
        allergens: Set<String> = emptySet(),
        dislikes: Set<String> = emptySet(),
        pantry: Set<String> = emptySet(),
        stock: Map<String, Double> = emptyMap(),
        favorFavorites: Boolean = true,
    ) = Profile(
        adults = adults, kids = kids, mealsPerDay = meals, budget = budget,
        appliances = appliances, diet = diet, allergens = allergens, dislikes = dislikes,
        pantry = pantry, stock = stock, favorFavorites = favorFavorites,
    )

    // ------------------------------ Catalog ---------------------------------

    @Test
    fun catalogIsConsistent() {
        assertTrue("need at least 80 recipes", catalog.recipes.size >= 80)
        assertTrue("need at least 60 products", catalog.products.size >= 60)
        assertEquals(7, catalog.departments.size)
        assertTrue(catalog.homemadeIngredients.size >= 5)
        assertTrue("promo products expected", catalog.products.count { it.oldPrice != null } >= 20)

        for (product in catalog.products) {
            val ing = catalog.ingredientById[product.ingredientId]
            assertNotNull("product without ingredient: ${product.ingredientId}", ing)
            assertEquals("product/ingredient unit mismatch: ${product.ingredientId}", ing!!.unit, product.unit)
            assertTrue("pack size must be positive: ${product.ingredientId}", product.packSize > 0.0)
            assertNotNull("missing department for ${ing.id}", catalog.departmentById[ing.department])
        }
        for (ing in catalog.ingredients) {
            if (!ing.homemade) continue
            assertTrue("homemade ${ing.id} needs stock step", ing.stockStep > 0.0)
            assertTrue("homemade ${ing.id} needs stock label", ing.stockLabel.isNotBlank())
        }

        val used = HashSet<String>()
        for (recipe in catalog.recipes) {
            assertTrue("${recipe.id}: no steps", recipe.steps.isNotEmpty())
            assertTrue("${recipe.id}: no meal types", recipe.mealTypes.isNotEmpty())
            assertTrue("${recipe.id}: no kbju", recipe.kbju.kcal > 0)
            assertTrue("${recipe.id}: no ingredients", recipe.ingredients.isNotEmpty())
            assertTrue("${recipe.id}: bad time", recipe.timeMin in 1..240)
            assertTrue("${recipe.id}: bad servings", recipe.servings in 1..8)
            assertTrue("${recipe.id}: homemade diet flag missing", "homemade" in recipe.diet)
            assertEquals("${recipe.id}: duplicate ingredients", recipe.ingredients.size, recipe.ingredients.map { it.ingredientId }.toSet().size)
            for (ri in recipe.ingredients) {
                val ing = catalog.ingredientById[ri.ingredientId]
                assertNotNull("${recipe.id}: unknown ingredient ${ri.ingredientId}", ing)
                assertTrue("${recipe.id}: non-positive amount ${ri.ingredientId}", ri.amount > 0.0)
                used.add(ri.ingredientId)
            }
            for (appliance in recipe.appliances) {
                assertTrue("${recipe.id}: unknown appliance $appliance", appliance in allAppliances)
            }
            for (meal in recipe.mealTypes) assertTrue("${recipe.id}: bad meal $meal", meal in MealTypes.all)
            if ("vegan" in recipe.diet) assertTrue("${recipe.id}: vegan must be vegetarian", "vegetarian" in recipe.diet)
            if ("keto" in recipe.diet) assertTrue("${recipe.id}: keto carbs ${recipe.kbju.carbs}", recipe.kbju.carbs <= 8.01)
            if ("highProtein" in recipe.diet) assertTrue("${recipe.id}: protein ${recipe.kbju.protein}", recipe.kbju.protein >= 18.0)
            if ("vegan" in recipe.diet) assertTrue("${recipe.id}: vegan has milk", "milk" !in recipe.allergens && "eggs" !in recipe.allergens && "fish" !in recipe.allergens && "seafood" !in recipe.allergens)
        }
        for (ing in catalog.ingredients) {
            if (!ing.staple) assertTrue("ingredient is not used in any recipe: ${ing.id}", ing.id in used)
            assertNotNull("no product for ingredient ${ing.id}", catalog.productByIngredient[ing.id])
            assertEquals("product for ${ing.id} must share unit", ing.unit, catalog.productByIngredient.getValue(ing.id).unit)
        }
        for (meal in MealTypes.all) {
            val count = catalog.recipes.count { meal in it.mealTypes }
            assertTrue("not enough recipes for $meal: $count", count >= 8)
        }
        for (diet in Diet.options.filter { it.id != "any" && it.id != "homemade" }) {
            val count = catalog.recipes.count { diet.id in it.diet }
            assertTrue("not enough recipes for diet ${diet.id}: $count", count >= 5)
        }
        for (appliance in allAppliances) {
            val count = catalog.recipes.count { appliance in it.appliances }
            assertTrue("not enough recipes for $appliance: $count", count >= 3)
        }
        // no-cook recipes must exist for every meal so any kitchen can still cook something
        for (meal in MealTypes.all) {
            assertTrue("no-cook pool for $meal is too small", catalog.recipes.count { it.appliances.isEmpty() && meal in it.mealTypes } >= 4)
        }
    }

    // ------------------------------ Generation ------------------------------

    @Test
    fun naturalPlanRespectsProfileAndBudget() {
        val p = profile(
            adults = 2, kids = 1, meals = 3, budget = 9000,
            dislikes = setOf("onion", "mushrooms"), allergens = setOf("fish"),
        )
        for (seed in listOf(1L, 42L, 2026L)) {
            val result = generator.generate(p, seed, favorites = setOf("chicken_plov", "oatmeal_banana"))
            assertNull(result.error)
            val plan = result.plan!!
            val cart = result.cart!!
            assertEquals(21, plan.slots.size)
            assertEquals(2.5, p.portionsPerMeal, 1e-9)
            assertTrue(plan.slots.all { it.portions == 2.5 })
            assertEquals(7, plan.slots.map { it.day }.toSet().size)
            for (slot in plan.slots) {
                val recipe = catalog.recipe(slot.recipeId)
                assertTrue("${recipe.id} not eligible for ${slot.mealType}", generator.isEligible(p, recipe, slot.mealType))
                assertFalse("fish allergen leaked: ${recipe.id}", "fish" in recipe.allergens)
                assertFalse("disliked onion leaked: ${recipe.id}", "onion" in recipe.dislikes)
                assertFalse("disliked mushrooms leaked: ${recipe.id}", "mushrooms" in recipe.dislikes)
                if (slot.isLeftover) {
                    assertEquals(slot.day - 1, slot.leftoverOfDay)
                    val primary = plan.slot(slot.leftoverOfDay, slot.mealType)!!
                    assertEquals(primary.recipeId, slot.recipeId)
                    assertTrue("leftover without mealPrep tag", recipe.isMealPrep)
                }
            }
            // no dish is chosen twice as a primary (non-leftover) dish
            val primaries = plan.slots.filter { !it.isLeftover }.map { it.recipeId }
            assertEquals("primary dishes repeat in plan", primaries.size, primaries.toSet().size)
            assertTrue("plan must fit budget 9000, got ${cart.total}", plan.withinBudget)
            assertTrue(cart.total <= p.budget)
            assertEquals(p.portionsPerMeal * 21, cart.portionsTotal, 1e-6)
            assertEquals(cart.lines.sumOf { it.lineTotal }, cart.total)
            assertEquals(cart.oldTotal - cart.total, cart.savings)
            assertTrue(cart.savings >= 0)
        }
    }

    @Test
    fun defaultBudgetWorksForFamily() {
        val p = profile(adults = 2, kids = 1, meals = 3, budget = 7000)
        val result = generator.generate(p, 77L)
        assertNull(result.error)
        val cart = result.cart!!
        assertTrue("expected default budget 7000 to fit, total=${cart.total}", result.plan!!.withinBudget)
        assertTrue(cart.total <= 7000)
    }

    @Test
    fun dietAndAllergenConstraintsAreStrict() {
        for (diet in listOf("vegetarian", "vegan", "highProtein", "lean", "keto", "mediterranean")) {
            val p = profile(adults = 2, kids = 0, meals = 3, budget = 16000, diet = diet, allergens = setOf("milk", "eggs"))
            val result = generator.generate(p, 5L)
            assertNull("diet $diet: ${result.error}", result.error)
            for (slot in result.plan!!.slots) {
                val recipe = catalog.recipe(slot.recipeId)
                assertTrue("diet $diet violated by ${recipe.id}", diet in recipe.diet)
                assertFalse("milk leaked into $diet: ${recipe.id}", "milk" in recipe.allergens)
                assertFalse("eggs leaked into $diet: ${recipe.id}", "eggs" in recipe.allergens)
            }
        }
    }

    @Test
    fun kitchenAppliancesAreRespected() {
        val p = profile(adults = 1, kids = 1, meals = 3, budget = 15000, appliances = setOf("multicooker"))
        val result = generator.generate(p, 11L)
        assertNull(result.error)
        for (slot in result.plan!!.slots) {
            val recipe = catalog.recipe(slot.recipeId)
            assertTrue("${recipe.id} requires unavailable appliance", recipe.appliances.isEmpty() || "multicooker" in recipe.appliances)
        }
    }

    @Test
    fun mealsPerDayChangesTheSlotGrid() {
        for (meals in 2..4) {
            val p = profile(adults = 1, kids = 0, meals = meals, budget = 15000)
            val result = generator.generate(p, 3L)
            assertNull(result.error)
            val slots = result.plan!!.slots
            assertEquals(7 * meals, slots.size)
            for (day in 0..6) {
                val types = slots.filter { it.day == day }.map { it.mealType }.toSet()
                assertEquals(MealTypes.forMealsPerDay(meals).toSet(), types)
            }
        }
    }

    @Test
    fun infeasibleConstraintsProduceHelpfulError() {
        val p = profile(adults = 1, kids = 0, meals = 3, budget = 10000, appliances = setOf("blender"), diet = "keto")
        val result = generator.generate(p, 1L)
        assertNotNull(result.error)
        assertNull(result.plan)
        assertNull(result.cart)
        assertTrue(result.error!!.contains("Не нашлось рецептов"))
    }

    @Test
    fun overBudgetIsReportedHonestly() {
        val p = profile(adults = 4, kids = 2, meals = 4, budget = 1200)
        val result = generator.generate(p, 10L, maxAttempts = 24)
        assertNull(result.error)
        val plan = result.plan!!
        val cart = result.cart!!
        assertEquals(28, plan.slots.size)
        assertFalse("1200 ₽ cannot feed 6 people for a week", plan.withinBudget)
        assertTrue(cart.total > p.budget)
        assertFalse(cart.withinBudget)
        assertEquals(plan.withinBudget, cart.withinBudget)
        // the optimiser should still cut the bill versus the natural plan
        val natural = generator.generate(p.copy(budget = 10_000_000), 10L, maxAttempts = 0).cart!!
        assertTrue("optimised cart (${cart.total}) should be cheaper than natural (${natural.total})", cart.total <= natural.total)
    }

    @Test
    fun favoritesAreChosenMoreOften() {
        val p = profile(adults = 2, kids = 0, meals = 2, budget = 40000, favorFavorites = true)
        val favorite = "chicken_plov"
        var withFavorites = 0
        var withoutFavorites = 0
        for (seed in 1L..30L) {
            val plain = generator.generate(p, seed * 101).plan!!
            val fav = generator.generate(p, seed * 101, favorites = setOf(favorite)).plan!!
            withoutFavorites += plain.slots.count { it.recipeId == favorite }
            withFavorites += fav.slots.count { it.recipeId == favorite }
        }
        assertTrue("favorites should be picked more often ($withFavorites vs $withoutFavorites)", withFavorites > withoutFavorites)
        // favorites disabled -> no bias
        val disabled = p.copy(favorFavorites = false)
        var off = 0
        for (seed in 1L..30L) {
            off += generator.generate(disabled, seed * 101, favorites = setOf(favorite)).plan!!.slots.count { it.recipeId == favorite }
        }
        assertEquals(withoutFavorites, off)
    }

    @Test
    fun swapMealKeepsPlanValidAndChangesDish() {
        val p = profile(adults = 2, kids = 0, meals = 3, budget = 15000)
        val original = generator.generate(p, 7L, favorites = emptySet()).plan!!
        var changed = 0
        for (slot in original.slots.filter { !it.isLeftover }) {
            val swapped = generator.swapMeal(p, original, slot.day, slot.mealType, emptySet(), 981L + slot.day * 13 + slot.mealType.length)
            if (swapped == null) continue
            changed++
            val newSlot = swapped.slot(slot.day, slot.mealType)!!
            assertNotEquals(slot.recipeId, newSlot.recipeId)
            assertEquals(original.slots.size, swapped.slots.size)
            assertTrue(generator.isEligible(p, catalog.recipe(newSlot.recipeId), slot.mealType))
            val child = swapped.slots.firstOrNull { it.day == slot.day + 1 && it.mealType == slot.mealType && it.leftoverOfDay == slot.day }
            if (child != null) assertEquals(newSlot.recipeId, child.recipeId)
            val cart = generator.buildCart(p, swapped)
            assertEquals(swapped.withinBudget, cart.withinBudget)
            break
        }
        assertTrue("swap did not change any dish", changed > 0)

        // leftover slots cannot be swapped directly
        val leftovers = original.slots.filter { it.isLeftover }
        if (leftovers.isNotEmpty()) {
            val l = leftovers.first()
            assertNull(generator.swapMeal(p, original, l.day, l.mealType, emptySet(), 1L))
        }
    }

    @Test
    fun regenerateWithNewSeedUsuallyGivesAnotherMenu() {
        val p = profile(adults = 2, kids = 1, meals = 3, budget = 9000)
        val a = generator.generate(p, 1L).plan!!
        val b = generator.generate(p, 2L).plan!!
        assertNotEquals(a.slots, b.slots)
    }

    // --------------------------------- Cart ----------------------------------

    @Test
    fun packRoundingUsesWholePacks() {
        val p = profile(adults = 2, kids = 0, meals = 2, budget = 20000)
        // chicken_cream_sauce uses 450 г филе на 3 порции, упаковка 900 г
        val six = WeekPlan(1, true, listOf(PlannedSlot(0, MealTypes.DINNER, "chicken_cream_sauce", 6.0)))
        val line6 = generator.buildCart(p, six).lines.first { it.ingredientId == "chicken_fillet" }
        assertEquals(900.0, line6.needAmount, 1e-6)
        assertEquals(1, line6.packs)
        assertEquals(289, line6.lineTotal)

        val ten = WeekPlan(1, true, listOf(PlannedSlot(0, MealTypes.DINNER, "chicken_cream_sauce", 10.0)))
        val line10 = generator.buildCart(p, ten).lines.first { it.ingredientId == "chicken_fillet" }
        assertEquals(1500.0, line10.needAmount, 1e-6)
        assertEquals(2, line10.packs)
        assertEquals(578, line10.lineTotal)
    }

    @Test
    fun pantryItemsAreExcludedFromCart() {
        val recipe = catalog.recipe("oatmeal_apple")
        val nonStaple = recipe.ingredients.map { it.ingredientId }.filter { it != "water" }
        val p = profile(adults = 2, kids = 0, meals = 2, budget = 5000, pantry = nonStaple.toSet())
        val plan = WeekPlan(1, true, listOf(PlannedSlot(0, MealTypes.BREAKFAST, recipe.id, recipe.servings.toDouble())))
        val cart = generator.buildCart(p, plan)
        assertTrue(cart.lines.isEmpty())
        assertEquals(0, cart.total)
        assertEquals(nonStaple.toSet(), cart.pantryUsed.toSet())
    }

    @Test
    fun homemadeStockIsSubtractedAndShortageIsBought() {
        // chicken_noodle_soup: 1500 мл бульона на 4 порции; упаковка-замена 1 л
        val p = profile(adults = 4, kids = 0, meals = 2, budget = 5000, stock = mapOf("broth_homemade" to 2500.0))
        val plan = WeekPlan(1, true, listOf(PlannedSlot(0, MealTypes.LUNCH, "chicken_noodle_soup", 8.0)))
        val cart = generator.buildCart(p, plan)
        // нужно 3000 мл, из заготовок 2500 мл, докупить 500 мл = 1 упаковка 1 л
        val brothLine = cart.lines.first { it.ingredientId == "broth_homemade" }
        assertEquals(3000.0, brothLine.needAmount, 1e-6)
        assertEquals(2500.0, brothLine.coveredByStock, 1e-6)
        assertEquals(500.0, brothLine.buyAmount, 1e-6)
        assertEquals(1, brothLine.packs)
        assertEquals(149, brothLine.lineTotal)
        assertTrue(brothLine.partialHomemade)
        assertEquals(2500.0, cart.stockUsed.first { it.ingredientId == "broth_homemade" }.used, 1e-6)

        // если заготовок хватает полностью — бульон не покупаем вовсе
        val enough = p.copy(stock = mapOf("broth_homemade" to 4000.0))
        val fullCart = generator.buildCart(enough, plan)
        assertTrue(fullCart.lines.none { it.ingredientId == "broth_homemade" })
        assertEquals(3000.0, fullCart.stockUsed.first { it.ingredientId == "broth_homemade" }.used, 1e-6)
        assertTrue(fullCart.total < cart.total)
    }

    @Test
    fun stockAndPantryImproveBudget() {
        val base = profile(adults = 2, kids = 1, meals = 3, budget = 7000)
        val plan = generator.generate(base, 77L).plan!!
        val plainCart = generator.buildCart(base, plan)
        val rich = base.copy(
            pantry = setOf("salt", "black_pepper", "veg_oil", "sugar", "flour", "eggs"),
            stock = mapOf("broth_homemade" to 3000.0, "tomato_sauce_homemade" to 1000.0, "cutlets_homemade" to 1000.0, "jam_homemade" to 1000.0),
        )
        val richCart = generator.buildCart(rich, plan)
        assertTrue("pantry + stock must reduce the bill", richCart.total < plainCart.total)
        assertTrue(richCart.savings >= 0)
    }

    @Test
    fun promoPricesCountAsSavings() {
        val p = profile(adults = 2, kids = 0, meals = 2, budget = 5000)
        // гречка со скидкой 89 вместо 109; 1 упаковка
        val plan = WeekPlan(1, true, listOf(PlannedSlot(0, MealTypes.DINNER, "buckwheat_mushrooms", 3.0)))
        val line = generator.buildCart(p, plan).lines.first { it.ingredientId == "buckwheat" }
        assertTrue(line.hasPromo)
        assertEquals(89, line.price)
        assertEquals(109, line.oldPrice)
        assertEquals(20, line.lineSavings)
        assertEquals(18, line.discountPercent)
    }

    // --------------------------- Persistence & Fmt ---------------------------

    @Test
    fun userStateSurvivesRoundTrip() {
        val profile = Profile(
            adults = 3, kids = 2, mealsPerDay = 4, budget = 9500,
            appliances = setOf("stove", "oven"), diet = "vegetarian",
            allergens = setOf("nuts"), dislikes = setOf("onion", "spicy"),
            pantry = setOf("salt", "eggs"), stock = mapOf("broth_homemade" to 2000.0, "jam_homemade" to 500.0),
            favorFavorites = false, checkUpdates = false,
        )
        val plan = WeekPlan(seed = 1234567890123L, withinBudget = false, slots = listOf(
            PlannedSlot(0, MealTypes.BREAKFAST, "oatmeal_banana", 4.0),
            PlannedSlot(0, MealTypes.DINNER, "chicken_plov", 4.0),
            PlannedSlot(1, MealTypes.DINNER, "chicken_plov", 4.0, leftoverOfDay = 0),
        ))
        val state = PersistedState(profile, plan, setOf("a", "b"), setOf("eggs"), skippedUpdateVersion = "1.2")
        val json = UserStateCodec.encode(state)
        val restored = UserStateCodec.decode(json)!!
        assertEquals(profile, restored.profile)
        assertEquals(plan, restored.plan)
        assertEquals(state.favorites, restored.favorites)
        assertEquals(state.checked, restored.checked)
        assertEquals("1.2", restored.skippedUpdateVersion)
        assertTrue(restored.onboarded)
        // defaults for states saved by older versions / without optional fields
        val legacy = UserStateCodec.decode("""{"profile":{"adults":1,"kids":0,"mealsPerDay":2,"budget":5000,"appliances":["stove"],"diet":"any","allergens":[],"dislikes":[],"pantry":[],"stock":{},"favorFavorites":true},"favorites":[],"checked":[]}""")!!
        assertEquals(true, legacy.profile!!.checkUpdates)
        assertNull(legacy.skippedUpdateVersion)

        val empty = UserStateCodec.decode(UserStateCodec.encode(PersistedState()))!!
        assertEquals(PersistedState(), empty)
        assertFalse(empty.onboarded)
        assertNull(UserStateCodec.decode("not a json"))
    }

    @Test
    fun formattingIsHumanFriendly() {
        assertEquals("12 345 ₽", Fmt.money(12345))
        assertEquals("0 ₽", Fmt.money(0))
        assertEquals("1,5 кг", Fmt.quantity(1500.0, "g"))
        assertEquals("900 г", Fmt.quantity(900.0, "g"))
        assertEquals("120 г", Fmt.quantity(120.0, "g"))
        assertEquals("900 мл", Fmt.quantity(900.0, "ml"))
        assertEquals("1,5 л", Fmt.quantity(1500.0, "ml"))
        assertEquals("2 шт", Fmt.quantity(2.0, "pcs"))
        assertEquals("2,5 порции", Fmt.portions(2.5))
        assertEquals("3 порции", Fmt.portions(3.0))
        assertEquals("21 порция", Fmt.portions(21.0))
    }
}
