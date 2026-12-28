package ru.moemenyu.app.domain

import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.CartLine
import ru.moemenyu.app.data.CartSection
import ru.moemenyu.app.data.Catalog
import ru.moemenyu.app.data.Ingredient
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PinnedMeals
import ru.moemenyu.app.data.PlannedSlot
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.data.Recipe
import ru.moemenyu.app.data.StockUse
import ru.moemenyu.app.data.WeekPlan
import ru.moemenyu.app.data.roundMoney
import java.util.Random
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

data class GenerationResult(
    val plan: WeekPlan?,
    val cart: Cart?,
    val error: String? = null,
)

/**
 * Pure-Kotlin menu engine: filters recipes by the profile, builds a week menu
 * (with "meal prep" pairs), turns it into a Magnit shopping cart with packs,
 * promo prices, pantry and homemade stock deductions, and optimises for budget.
 */
class MenuGenerator(private val catalog: Catalog) {

    private val proteinTags = setOf("chicken", "beef", "pork", "turkey", "fish", "seafood", "eggs")
    private val recipeProteinsCache = HashMap<String, Set<String>>()
    private val recipeIngredientsCache = HashMap<String, Set<String>>()

    private fun recipeProteins(recipe: Recipe): Set<String> = recipeProteinsCache.getOrPut(recipe.id) {
        recipe.ingredients
            .flatMap { catalog.ingredientById[it.ingredientId]?.tags.orEmpty() }
            .filterTo(HashSet()) { it in proteinTags }
    }

    private fun recipeIngredientIds(recipe: Recipe): Set<String> = recipeIngredientsCache.getOrPut(recipe.id) {
        recipe.ingredients.mapTo(HashSet()) { it.ingredientId }
    }

    // ------------------------------ Eligibility ------------------------------

    fun isEligible(profile: Profile, recipe: Recipe, mealType: String): Boolean {
        if (mealType !in recipe.mealTypes) return false
        if (recipe.appliances.isNotEmpty() && recipe.appliances.none { it in profile.appliances }) return false
        if (profile.diet != "any" && profile.diet != "homemade" && profile.diet !in recipe.diet) return false
        if (profile.allergens.any { it in recipe.allergens }) return false
        if (profile.dislikes.any { it in recipe.dislikes }) return false
        if (profile.strictCuisines && profile.preferredCuisines.isNotEmpty() &&
            recipe.cuisines.none { it in profile.preferredCuisines }
        ) return false
        return true
    }

    fun eligibleRecipes(profile: Profile, mealType: String): List<Recipe> =
        catalog.recipes.filter { isEligible(profile, it, mealType) }

    fun eligibleRecipes(profile: Profile): List<Recipe> =
        catalog.recipes.filter { r -> MealTypes.all.any { isEligible(profile, r, it) } }

    // ------------------------------- Generation ------------------------------

    fun generate(
        profile: Profile,
        seed: Long,
        favorites: Set<String> = emptySet(),
        maxAttempts: Int = 72,
        pinned: Map<String, String> = emptyMap(),
    ): GenerationResult {
        val mealTypes = MealTypes.forMealsPerDay(profile.mealsPerDay)
        val candidates = mealTypes.associateWith { eligibleRecipes(profile, it) }
        for (mt in mealTypes) {
            if (candidates.getValue(mt).isEmpty()) {
                return GenerationResult(
                    plan = null,
                    cart = null,
                    error = "Не нашлось рецептов для раздела «${MealTypes.label(mt)}». " +
                        "Добавьте технику на шаге «Кухня», выберите больше кухонь или уберите часть ограничений.",
                )
            }
        }
        val validPins = validPinned(profile, mealTypes, pinned)
        val targetCost = (profile.budget / (7.0 * mealTypes.size * profile.portionsPerMeal)).coerceAtLeast(1.0)

        // Attempt 0 — natural variety without price pressure.
        val natural = buildPlan(profile, seed, 0.0, favorites, mealTypes, candidates, targetCost, validPins)
        val naturalCart = buildCart(profile, natural)
        if (naturalCart.withinBudget) {
            return GenerationResult(natural.copy(withinBudget = true), naturalCart)
        }

        var bestPlan = natural
        var bestCart = naturalCart
        val penalties = doubleArrayOf(0.35, 0.6, 0.9, 1.3, 1.8, 2.4, 3.2, 4.2, 5.5, 7.0, 9.0, 12.0)
        for (attempt in 1..maxAttempts) {
            val penalty = penalties[(attempt - 1) % penalties.size] * (1.0 + 0.25 * ((attempt - 1) / penalties.size))
            val attemptSeed = seed + attempt * 7919L + 104729L
            val plan = buildPlan(profile, attemptSeed, penalty, favorites, mealTypes, candidates, targetCost, validPins)
            val cart = buildCart(profile, plan)
            if (cart.total < bestCart.total) {
                bestPlan = plan
                bestCart = cart
            }
            if (cart.withinBudget) {
                return GenerationResult(plan.copy(withinBudget = true), cart)
            }
        }

        // Still over budget: squeeze the cheapest found plan with local swaps (pinned slots stay fixed).
        val (improvedPlan, improvedCart) = localImprove(
            bestPlan, bestCart, profile, mealTypes, candidates, validPins.keys,
        )
        return GenerationResult(
            plan = improvedPlan.copy(withinBudget = improvedCart.withinBudget),
            cart = improvedCart,
        )
    }

    /** Keeps only pins that refer to a valid day/meal slot and a recipe eligible for this profile. */
    fun validPinned(profile: Profile, pinned: Map<String, String>): Map<String, String> {
        val mealTypes = MealTypes.forMealsPerDay(profile.mealsPerDay)
        return validPinned(profile, mealTypes, pinned)
    }

    private fun validPinned(
        profile: Profile,
        mealTypes: List<String>,
        pinned: Map<String, String>,
    ): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for ((key, recipeId) in pinned) {
            val (day, mealType) = PinnedMeals.parse(key) ?: continue
            if (mealType !in mealTypes) continue
            val recipe = catalog.recipeById[recipeId] ?: continue
            if (!isEligible(profile, recipe, mealType)) continue
            result[PinnedMeals.key(day, mealType)] = recipeId
        }
        return result
    }

    private fun buildPlan(
        profile: Profile,
        seed: Long,
        costPenalty: Double,
        favorites: Set<String>,
        mealTypes: List<String>,
        candidates: Map<String, List<Recipe>>,
        targetCost: Double,
        pinned: Map<String, String>,
    ): WeekPlan {
        val rng = Random(seed)
        val portions = profile.portionsPerMeal
        val days = 7
        val grid = Array(days) { arrayOfNulls<PlannedSlot>(mealTypes.size) }
        val usage = HashMap<String, Int>()
        val weekIngredients = HashSet<String>()
        val maxLeftovers = 3
        var leftovers = 0

        // Pinned dishes are placed first as fixed normal slots (no automatic meal-prep pair).
        for ((key, recipeId) in pinned) {
            val (day, mealType) = PinnedMeals.parse(key) ?: continue
            val mi = mealTypes.indexOf(mealType)
            if (mi < 0) continue
            val recipe = catalog.recipeById[recipeId] ?: continue
            grid[day][mi] = PlannedSlot(day, mealType, recipe.id, portions)
            usage[recipe.id] = (usage[recipe.id] ?: 0) + 1
            weekIngredients.addAll(recipeIngredientIds(recipe))
        }

        for (day in 0 until days) {
            for (mi in mealTypes.indices) {
                if (grid[day][mi] != null) continue // already filled by a meal-prep pair
                val mealType = mealTypes[mi]
                val all = candidates.getValue(mealType)
                val fresh = all.filter { (usage[it.id] ?: 0) == 0 }
                val pool = fresh.ifEmpty { all }
                val prevSlot = if (day > 0) grid[day - 1][mi] else null
                val prevRecipe = prevSlot?.let { catalog.recipeById[it.recipeId] }
                val prevProteins = prevRecipe?.let { recipeProteins(it) }.orEmpty()
                val sameDayIds = (0 until mealTypes.size).mapNotNull { grid[day][it]?.recipeId }.toSet()

                var best: Recipe? = null
                var bestScore = Double.NEGATIVE_INFINITY
                for (recipe in pool) {
                    var score = rng.nextDouble() * 1.2
                    val used = usage[recipe.id] ?: 0
                    if (used > 0) score -= 5.0 * used
                    if (profile.favorFavorites && recipe.id in favorites) score += 1.2
                    if (profile.preferredCuisines.isNotEmpty() && recipe.cuisines.any { it in profile.preferredCuisines }) {
                        score += 1.0
                    }
                    val canPair = recipe.isMealPrep && day < days - 1 && leftovers < maxLeftovers && grid[day + 1][mi] == null
                    if (canPair) score += 0.25
                    if (recipe.usesHomemade && recipe.ingredients.any { (profile.stock[it.ingredientId] ?: 0.0) > 0.0 }) score += 0.8
                    if (profile.kids > 0 && recipe.isKidFriendly) score += 0.5
                    if (recipe.isQuick) score += 0.1
                    if (recipe.isLight) score += 0.1
                    val ingredients = recipeIngredientIds(recipe)
                    var overlap = 0
                    for (id in ingredients) if (id in weekIngredients) overlap++
                    score += min(0.64, overlap * 0.08)
                    if (prevRecipe != null) {
                        if (prevRecipe.id == recipe.id) score -= 2.0
                        if (recipeProteins(recipe).any { it in prevProteins }) score -= 0.35
                    }
                    if (recipe.id in sameDayIds) score -= 5.0
                    if (costPenalty > 0.0) score -= costPenalty * (recipe.costPerServing / max(1.0, targetCost))
                    if (score > bestScore) {
                        bestScore = score
                        best = recipe
                    }
                }
                val chosen = best ?: continue
                grid[day][mi] = PlannedSlot(day, mealType, chosen.id, portions)
                usage[chosen.id] = (usage[chosen.id] ?: 0) + 1
                weekIngredients.addAll(recipeIngredientIds(chosen))

                // "Готовлю впрок": one cooking session covers the same meal tomorrow.
                if (chosen.isMealPrep && day < days - 1 && leftovers < maxLeftovers && grid[day + 1][mi] == null) {
                    grid[day + 1][mi] = PlannedSlot(day + 1, mealType, chosen.id, portions, leftoverOfDay = day)
                    usage[chosen.id] = (usage[chosen.id] ?: 0) + 1
                    leftovers++
                }
            }
        }

        val slots = ArrayList<PlannedSlot>(days * mealTypes.size)
        for (d in 0 until days) for (mi in mealTypes.indices) grid[d][mi]?.let { slots.add(it) }
        return WeekPlan(seed, false, slots)
    }

    private fun localImprove(
        plan: WeekPlan,
        cart: Cart,
        profile: Profile,
        mealTypes: List<String>,
        candidates: Map<String, List<Recipe>>,
        pinnedKeys: Set<String>,
    ): Pair<WeekPlan, Cart> {
        var slots = plan.slots
        var bestCart = cart
        var improved = true
        var passes = 0
        while (improved && passes < 3) {
            improved = false
            passes++
            for (i in slots.indices) {
                val slot = slots[i]
                if (slot.isLeftover) continue
                if (PinnedMeals.key(slot.day, slot.mealType) in pinnedKeys) continue
                val hasLeftoverChild = slots.any {
                    it.day == slot.day + 1 && it.mealType == slot.mealType && it.leftoverOfDay == slot.day
                }
                if (hasLeftoverChild) continue
                val pool = candidates[slot.mealType].orEmpty()
                if (pool.isEmpty()) continue
                val used = HashSet<String>()
                for (k in slots.indices) if (k != i) used.add(slots[k].recipeId)
                var bestRecipe: Recipe? = null
                var bestTotal = bestCart.total
                for (candidate in pool) {
                    if (candidate.id == slot.recipeId || candidate.id in used) continue
                    val trial = ArrayList(slots)
                    trial[i] = slot.copy(recipeId = candidate.id)
                    val trialCart = buildCart(profile, plan.copy(slots = trial))
                    if (trialCart.total < bestTotal) {
                        bestTotal = trialCart.total
                        bestRecipe = candidate
                    }
                }
                if (bestRecipe != null) {
                    val next = ArrayList(slots)
                    next[i] = slot.copy(recipeId = bestRecipe.id)
                    slots = next
                    bestCart = buildCart(profile, plan.copy(slots = slots))
                    improved = true
                }
            }
        }
        return plan.copy(slots = slots) to bestCart
    }

    /** Replaces one planned dish with another eligible recipe (keeping meal-prep pairs intact). */
    fun swapMeal(
        profile: Profile,
        plan: WeekPlan,
        day: Int,
        mealType: String,
        favorites: Set<String>,
        seed: Long,
    ): WeekPlan? {
        val index = plan.slots.indexOfFirst { it.day == day && it.mealType == mealType }
        if (index < 0) return null
        val slot = plan.slots[index]
        if (slot.isLeftover) return null
        val pool = eligibleRecipes(profile, mealType)
        if (pool.isEmpty()) return null
        val used = HashSet<String>()
        for (k in plan.slots.indices) {
            if (k == index) continue
            val s = plan.slots[k]
            val isChild = s.day == day + 1 && s.mealType == mealType && s.leftoverOfDay == day
            if (!isChild) used.add(s.recipeId)
        }
        val options = pool.filter { it.id != slot.recipeId && it.id !in used }
        if (options.isEmpty()) return null

        val rng = Random(seed)
        var pick: Recipe? = null
        var bestScore = Double.NEGATIVE_INFINITY
        for (candidate in options) {
            var score = rng.nextDouble() * 1.2
            if (profile.favorFavorites && candidate.id in favorites) score += 0.6
            if (profile.preferredCuisines.isNotEmpty() && candidate.cuisines.any { it in profile.preferredCuisines }) {
                score += 0.5
            }
            if (profile.kids > 0 && candidate.isKidFriendly) score += 0.2
            if (candidate.usesHomemade && candidate.ingredients.any { (profile.stock[it.ingredientId] ?: 0.0) > 0.0 }) score += 0.4
            if (score > bestScore) {
                bestScore = score
                pick = candidate
            }
        }
        val chosen = pick ?: return null
        val newSlots = plan.slots.mapIndexed { k, s ->
            when {
                k == index -> s.copy(recipeId = chosen.id)
                s.day == day + 1 && s.mealType == mealType && s.leftoverOfDay == day ->
                    s.copy(recipeId = chosen.id, portions = slot.portions)
                else -> s
            }
        }
        val updated = plan.copy(seed = seed, slots = newSlots, withinBudget = true)
        val cart = buildCart(profile, updated)
        return updated.copy(withinBudget = cart.withinBudget)
    }

    // --------------------------------- Cart ----------------------------------

    fun buildCart(profile: Profile, plan: WeekPlan): Cart {
        val need = LinkedHashMap<String, Double>()
        var portionsTotal = 0.0
        for (slot in plan.slots) {
            val recipe = catalog.recipeById[slot.recipeId] ?: continue
            val scale = slot.portions / recipe.servings
            for (ri in recipe.ingredients) {
                need[ri.ingredientId] = (need[ri.ingredientId] ?: 0.0) + ri.amount * scale
            }
            portionsTotal += slot.portions
        }

        val lines = ArrayList<CartLine>()
        val stockUsed = ArrayList<StockUse>()
        val pantryUsed = LinkedHashSet<String>()

        for ((ingredientId, needRaw) in need) {
            val ingredient: Ingredient = catalog.ingredientById[ingredientId] ?: continue
            if (ingredient.staple) continue
            if (ingredientId in profile.pantry) {
                pantryUsed.add(ingredientId)
                continue
            }
            val stock = if (ingredient.homemade) max(0.0, profile.stock[ingredientId] ?: 0.0) else 0.0
            val covered = min(stock, needRaw)
            val remainder = needRaw - covered
            if (covered > 0.01) {
                stockUsed.add(
                    StockUse(
                        ingredientId = ingredient.id,
                        name = ingredient.name,
                        emoji = ingredient.emoji,
                        used = covered,
                        unit = ingredient.unit,
                        stockLabel = ingredient.stockLabel,
                    )
                )
            }
            if (remainder <= 0.01) continue

            val product = catalog.productByIngredient[ingredientId] ?: continue
            val packs = ceil(remainder / product.packSize - 1e-9).toInt().coerceAtLeast(1)
            val oldPrice = product.oldPrice ?: product.price
            lines.add(
                CartLine(
                    ingredientId = ingredient.id,
                    name = ingredient.name,
                    emoji = ingredient.emoji,
                    productTitle = product.title,
                    packs = packs,
                    packSize = product.packSize,
                    packLabel = product.packLabel,
                    unit = ingredient.unit,
                    needAmount = needRaw,
                    coveredByStock = if (covered > 0.01) covered else 0.0,
                    buyAmount = remainder,
                    price = product.price,
                    oldPrice = product.oldPrice,
                    lineTotal = roundMoney(packs * product.price),
                    lineOldTotal = roundMoney(packs * oldPrice),
                    departmentId = ingredient.department,
                    discountPercent = product.discountPercent,
                    productUrl = product.url,
                )
            )
        }

        lines.sortWith(compareBy<CartLine> { catalog.departmentOrder(it.departmentId) }.thenBy { it.name })
        val sections = catalog.departments.mapNotNull { dept ->
            val deptLines = lines.filter { it.departmentId == dept.id }
            if (deptLines.isEmpty()) null else CartSection(dept, deptLines, roundMoney(deptLines.sumOf { it.lineTotal }))
        }
        val total = roundMoney(lines.sumOf { it.lineTotal })
        val oldTotal = roundMoney(lines.sumOf { it.lineOldTotal })
        return Cart(
            lines = lines,
            sections = sections,
            stockUsed = stockUsed,
            pantryUsed = pantryUsed.toList(),
            total = total,
            oldTotal = oldTotal,
            savings = roundMoney(oldTotal - total),
            portionsTotal = portionsTotal,
            budget = profile.budget,
        )
    }
}
