package ru.moemenyu.app.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

// ----------------------------- Catalog models -----------------------------

data class Department(val id: String, val title: String, val emoji: String)

data class Ingredient(
    val id: String,
    val name: String,
    val emoji: String,
    val unit: String,
    val department: String,
    val tags: List<String>,
    val homemade: Boolean,
    val stockStep: Double,
    val stockLabel: String,
    val staple: Boolean,
)

data class Product(
    val ingredientId: String,
    /** Magnit product id (used to remember the user's product choice). */
    val productId: String = "",
    val title: String,
    val packSize: Double,
    val packLabel: String,
    val unit: String,
    /** Price in rubles with kopecks, e.g. 82.99. */
    val price: Double,
    val oldPrice: Double?,
    val discountPercent: Int,
    /** Product page on magnit.ru, e.g. https://magnit.ru/product/1000117012-agrokompleks_... */
    val url: String = "",
)

data class MagnetMeta(
    val storeCode: String = "",
    val storeVersion: String = "",
    val source: String = "magnit.ru",
    val fetchedAt: Long = 0L,
    val productsCount: Int = 0,
    /** Total number of product variants across all ingredients. */
    val alternativesCount: Int = 0,
    val totalCount: Int = 0,
    /** true when prices were loaded from the network (live snapshot) rather than bundled at build time. */
    val live: Boolean = false,
)

data class RecipeIngredient(val ingredientId: String, val amount: Double)

data class Kbju(val kcal: Int, val protein: Double, val fat: Double, val carbs: Double)

data class Recipe(
    val id: String,
    val title: String,
    val emoji: String,
    val mealTypes: List<String>,
    val appliances: List<String>,
    val diet: List<String>,
    val allergens: List<String>,
    val dislikes: List<String>,
    val timeMin: Int,
    val servings: Int,
    val tags: List<String>,
    val ingredients: List<RecipeIngredient>,
    val steps: List<String>,
    val kbju: Kbju,
    /** Indicative cost of one serving in rubles (recomputed from current product prices). */
    val costPerServing: Double,
    val description: String,
    /** Cuisine tags (see [Cuisines]); legacy recipes without tags have an empty list. */
    val cuisines: List<String> = emptyList(),
) {
    val isMealPrep: Boolean get() = "mealPrep" in tags
    val isQuick: Boolean get() = "quick" in tags
    val isKidFriendly: Boolean get() = "kidFriendly" in tags
    val isLight: Boolean get() = "light" in tags
    val isOnePan: Boolean get() = "onePan" in tags
    val isDeliveryStyle: Boolean get() = "deliveryStyle" in tags
    val usesHomemade: Boolean get() = "usesHomemade" in tags
}

data class Catalog(
    val departments: List<Department>,
    val ingredients: List<Ingredient>,
    /** Currently selected product per ingredient (one per ingredient, including staples). */
    val products: List<Product>,
    val recipes: List<Recipe>,
    val meta: MagnetMeta? = null,
    /** All matching products per ingredient (default first) for the «Заменить товар» dialog. */
    val alternatives: Map<String, List<Product>> = emptyMap(),
) {
    val departmentById: Map<String, Department> = departments.associateBy { it.id }
    val ingredientById: Map<String, Ingredient> = ingredients.associateBy { it.id }
    val productByIngredient: Map<String, Product> = products.associateBy { it.ingredientId }
    val recipeById: Map<String, Recipe> = recipes.associateBy { it.id }
    val homemadeIngredients: List<Ingredient> = ingredients.filter { it.homemade }

    fun ingredient(id: String): Ingredient = ingredientById.getValue(id)
    fun recipe(id: String): Recipe = recipeById.getValue(id)
    fun product(id: String): Product = productByIngredient.getValue(id)
    fun departmentOrder(id: String): Int = departments.indexOfFirst { it.id == id }.let { if (it < 0) Int.MAX_VALUE else it }

    /** Indicative cost of a serving: proportional share of each product's pack price. */
    fun indicativeCost(recipe: Recipe): Double {
        var sum = 0.0
        for (ri in recipe.ingredients) {
            val ingredient = ingredientById[ri.ingredientId] ?: continue
            if (ingredient.staple) continue
            val product = productByIngredient[ri.ingredientId] ?: continue
            if (product.packSize <= 0.0) continue
            sum += ri.amount / product.packSize * product.price
        }
        return roundMoney(sum / recipe.servings.coerceAtLeast(1))
    }

    /** Returns a copy with new products and recipe costs recomputed from them. */
    fun withProducts(
        newProducts: List<Product>,
        newMeta: MagnetMeta? = meta,
        newAlternatives: Map<String, List<Product>> = alternatives,
    ): Catalog {
        val updated = copy(products = newProducts, meta = newMeta, alternatives = newAlternatives)
        return updated.copy(recipes = updated.recipes.map { it.copy(costPerServing = updated.indicativeCost(it)) })
    }

    /**
     * Replaces the product of one ingredient with an alternative from [alternatives]
     * and recalculates recipe costs. Returns the same catalog when nothing matches.
     */
    fun selectProduct(ingredientId: String, productId: String): Catalog {
        val options = alternatives[ingredientId] ?: return this
        val chosen = options.firstOrNull { it.productId == productId } ?: return this
        val newProducts = products.map { if (it.ingredientId == ingredientId) chosen else it }
        return withProducts(newProducts, meta, alternatives)
    }

    /** Products for the replace dialog: all options for the ingredient (at least the current product). */
    fun optionsFor(ingredientId: String): List<Product> {
        val options = alternatives[ingredientId]
        if (!options.isNullOrEmpty()) return options
        val current = productByIngredient[ingredientId]
        return if (current != null) listOf(current) else emptyList()
    }
}

/** Rounds a ruble amount to kopecks. */
fun roundMoney(value: Double): Double = Math.round(value * 100.0) / 100.0

// ------------------------------ User models --------------------------------

data class Profile(
    val adults: Int = 2,
    val kids: Int = 0,
    val mealsPerDay: Int = 3,
    val budget: Int = 7000,
    val appliances: Set<String> = Appliances.ids.toSet(),
    val diet: String = "any",
    val allergens: Set<String> = emptySet(),
    val dislikes: Set<String> = emptySet(),
    val pantry: Set<String> = emptySet(),
    val stock: Map<String, Double> = emptyMap(),
    val favorFavorites: Boolean = true,
    val checkUpdates: Boolean = true,
    val autoRefreshPrices: Boolean = true,
    /** Anonymous Firebase Analytics events; on by default for everyone, can be turned off in Profile. */
    val analyticsEnabled: Boolean = true,
    /** Favorite world cuisines; empty means "any cuisine". */
    val preferredCuisines: Set<String> = emptySet(),
    /** When true and [preferredCuisines] is non-empty, only those cuisines are allowed in the menu. */
    val strictCuisines: Boolean = false,
) {
    /** One adult eats one portion, a child — half a portion. */
    val portionsPerMeal: Double get() = adults + 0.5 * kids
    val portionsPerDay: Double get() = portionsPerMeal * mealsPerDay
    val totalPortions: Double get() = portionsPerDay * 7
    val peopleLabel: String
        get() = buildString {
            append(adults).append(' ').append(plural(adults, "взрослый", "взрослых", "взрослых"))
            if (kids > 0) {
                append(" и ").append(kids).append(' ').append(plural(kids, "ребёнок", "ребёнка", "детей"))
            }
        }

    fun stockCount(ingredients: List<Ingredient>): Int =
        ingredients.count { (stock[it.id] ?: 0.0) > 0.0 }
}

private fun plural(n: Int, one: String, few: String, many: String): String {
    val mod100 = n % 100
    val mod10 = n % 10
    return when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}

data class PlannedSlot(
    val day: Int,
    val mealType: String,
    val recipeId: String,
    val portions: Double,
    /** Day index (0..6) when this dish was cooked; -1 for a regular slot. */
    val leftoverOfDay: Int = -1,
) {
    val isLeftover: Boolean get() = leftoverOfDay >= 0
}

data class WeekPlan(
    val seed: Long,
    val withinBudget: Boolean,
    val slots: List<PlannedSlot>,
) {
    fun slot(day: Int, mealType: String): PlannedSlot? =
        slots.firstOrNull { it.day == day && it.mealType == mealType }

    val leftoversCount: Int get() = slots.count { it.isLeftover }
}

data class CartLine(
    val ingredientId: String,
    val name: String,
    val emoji: String,
    val productTitle: String,
    val packs: Int,
    val packSize: Double,
    val packLabel: String,
    val unit: String,
    val needAmount: Double,
    val coveredByStock: Double,
    val buyAmount: Double,
    val price: Double,
    val oldPrice: Double?,
    val lineTotal: Double,
    val lineOldTotal: Double,
    val departmentId: String,
    val discountPercent: Int,
    /** Product page on magnit.ru (opened in the browser when the product is tapped). */
    val productUrl: String = "",
) {
    val hasPromo: Boolean get() = discountPercent > 0 && oldPrice != null && oldPrice > price
    val lineSavings: Double get() = roundMoney(lineOldTotal - lineTotal)
    val partialHomemade: Boolean get() = coveredByStock > 0.01
}

data class StockUse(
    val ingredientId: String,
    val name: String,
    val emoji: String,
    val used: Double,
    val unit: String,
    val stockLabel: String,
)

data class CartSection(
    val department: Department,
    val lines: List<CartLine>,
    val total: Double,
)

data class Cart(
    val lines: List<CartLine>,
    val sections: List<CartSection>,
    val stockUsed: List<StockUse>,
    val pantryUsed: List<String>,
    val total: Double,
    val oldTotal: Double,
    val savings: Double,
    val portionsTotal: Double,
    val budget: Int,
) {
    val budgetLeft: Double get() = roundMoney(budget - total)
    val withinBudget: Boolean get() = total <= budget.toDouble()
    val costPerPortion: Double
        get() = if (portionsTotal > 0) roundMoney(total / portionsTotal) else 0.0

    /** Total cost of lines that are not checked yet. */
    fun uncheckedTotal(checked: Set<String>): Double =
        roundMoney(lines.filter { it.ingredientId !in checked }.sumOf { it.lineTotal })

    fun departmentTotals(): List<Pair<Department, Double>> =
        sections.map { it.department to it.total }
}

// ----------------------------- Persisted state ------------------------------

data class PersistedState(
    val profile: Profile? = null,
    val plan: WeekPlan? = null,
    val favorites: Set<String> = emptySet(),
    val checked: Set<String> = emptySet(),
    /** Version the user chose to skip in the "update available" dialog. */
    val skippedUpdateVersion: String? = null,
    /** User's product choices in the shopping list: ingredientId -> productId. */
    val productChoices: Map<String, String> = emptyMap(),
    /** Cooking mode progress: recipeId -> indices of completed steps. */
    val cookingProgress: Map<String, Set<Int>> = emptyMap(),
    /** User-pinned dishes: "day:mealType" -> recipeId. */
    val pinnedMeals: Map<String, String> = emptyMap(),
    /** Community identity: nickname and preset avatar (no personal data). */
    val identity: UserIdentity = UserIdentity(),
) {
    val onboarded: Boolean get() = profile != null
}

// ------------------------------- Formatting --------------------------------

object Fmt {
    fun money(amount: Int): String = money(amount.toDouble())

    /** Formats rubles: "7 000 ₽" for whole amounts, "82,99 ₽" when kopecks are present. */
    fun money(amount: Double): String {
        val kopecks = Math.round(amount * 100.0)
        val sign = if (kopecks < 0) "−" else ""
        val absolute = abs(kopecks)
        val rubles = absolute / 100
        val rest = (absolute % 100).toInt()
        val grouped = String.format(Locale.US, "%,d", rubles).replace(',', ' ')
        val body = if (rest == 0) grouped else "$grouped,${String.format(Locale.US, "%02d", rest)}"
        return "$sign$body ₽"
    }

    fun decimal(value: Double, decimals: Int = 2): String {
        val raw = String.format(Locale.US, "%.${decimals}f", value)
        val trimmed = if (raw.contains('.')) raw.trimEnd('0').trimEnd('.') else raw
        return trimmed.replace('.', ',')
    }

    fun quantity(amount: Double, unit: String): String {
        if (amount <= 0.0) return "0"
        return when (unit) {
            "pcs" -> {
                val rounded = if (abs(amount - amount.roundToInt()) < 0.05) amount.roundToInt().toDouble() else (amount * 2).roundToInt() / 2.0
                "${decimal(rounded, 1)} шт"
            }
            "ml" -> {
                if (amount >= 1000) "${decimal(amount / 1000.0, 2)} л"
                else "${decimal(roundAmount(amount, 10.0), 0)} мл"
            }
            else -> {
                if (amount >= 1000) "${decimal(amount / 1000.0, 2)} кг"
                else "${decimal(roundAmount(amount, 5.0), 1).removeSuffix(",0")} г"
            }
        }
    }

    fun portions(value: Double): String {
        val rounded = (value * 2).roundToInt() / 2.0
        val word = if (abs(rounded - rounded.roundToInt()) < 0.01) {
            val n = rounded.roundToInt()
            when {
                n % 100 in 11..14 -> "порций"
                n % 10 == 1 -> "порция"
                n % 10 in 2..4 -> "порции"
                else -> "порций"
            }
        } else "порции"
        return "${decimal(rounded, 1)} $word"
    }

    private fun roundAmount(amount: Double, step: Double): Double {
        val rounded = (amount / step).roundToInt() * step
        return if (rounded <= 0.0) step else rounded
    }
}

object Appliances {
    data class Option(val id: String, val title: String, val emoji: String)

    val options: List<Option> = listOf(
        Option("stove", "Плита", "🔥"),
        Option("oven", "Духовка", "♨️"),
        Option("microwave", "Микроволновка", "📻"),
        Option("multicooker", "Мультиварка", "🍲"),
        Option("blender", "Блендер", "🥤"),
        Option("toaster", "Тостер", "🍞"),
    )
    val ids: List<String> = options.map { it.id }
    private val byId = options.associateBy { it.id }

    fun title(id: String): String = byId[id]?.title ?: id
    fun option(id: String): Option? = byId[id]
}

object MealTypes {
    const val BREAKFAST = "breakfast"
    const val LUNCH = "lunch"
    const val DINNER = "dinner"
    const val SNACK = "snack"

    val all = listOf(BREAKFAST, LUNCH, DINNER, SNACK)

    fun forMealsPerDay(mealsPerDay: Int): List<String> = when (mealsPerDay) {
        2 -> listOf(LUNCH, DINNER)
        4 -> listOf(BREAKFAST, LUNCH, DINNER, SNACK)
        else -> listOf(BREAKFAST, LUNCH, DINNER)
    }

    fun label(type: String): String = when (type) {
        BREAKFAST -> "Завтрак"
        LUNCH -> "Обед"
        DINNER -> "Ужин"
        SNACK -> "Перекус"
        else -> type
    }

    fun mealTimeOptions(): List<Pair<Int, String>> = listOf(
        2 to "Обед и ужин",
        3 to "Завтрак, обед, ужин",
        4 to "Завтрак, обед, ужин, перекус",
    )
}

object Diet {
    data class Option(val id: String, val title: String, val note: String, val emoji: String)

    val options: List<Option> = listOf(
        Option("any", "Без ограничений", "Едим всё", "🍽️"),
        Option("vegetarian", "Вегетарианское", "Без мяса и рыбы", "🥦"),
        Option("vegan", "Веганское", "Без продуктов животного происхождения", "🌱"),
        Option("keto", "Кето", "Минимум углеводов", "🥑"),
        Option("highProtein", "Больше белка", "Сытные белковые блюда", "💪"),
        Option("lean", "Постное", "Без мяса, рыбы, яиц, молочного и мёда", "🕊️"),
        Option("mediterranean", "Средиземноморское", "Овощи, рыба, бобовые, масло", "🫒"),
        Option("homemade", "Домашняя кухня", "Проверенные домашние блюда", "🏠"),
    )
    private val byId = options.associateBy { it.id }
    fun title(id: String): String = byId[id]?.title ?: "Без ограничений"
    fun emoji(id: String): String = byId[id]?.emoji ?: "🍽️"
}

object Cuisines {
    data class Option(val id: String, val title: String, val emoji: String)

    val options: List<Option> = listOf(
        Option("russian", "Русская", "🥟"),
        Option("homemade", "Домашняя", "🏠"),
        Option("italian", "Итальянская", "🍝"),
        Option("mediterranean", "Средиземноморская", "🫒"),
        Option("asian", "Азиатская", "🥢"),
        Option("georgian", "Грузинская", "🫓"),
        Option("middle_east", "Ближневосточная", "🧆"),
        Option("mexican", "Мексиканская", "🌮"),
    )
    val ids: List<String> = options.map { it.id }
    private val byId = options.associateBy { it.id }

    fun title(id: String): String = byId[id]?.title ?: id
    fun emoji(id: String): String = byId[id]?.emoji ?: "🍽"
    fun label(id: String): String = "${emoji(id)} ${title(id)}"
}

object Allergens {
    data class Option(val id: String, val title: String, val emoji: String)

    val options: List<Option> = listOf(
        Option("nuts", "Орехи", "🌰"),
        Option("peanuts", "Арахис", "🥜"),
        Option("eggs", "Яйца", "🥚"),
        Option("gluten", "Глютен", "🌾"),
        Option("soy", "Соя", "🫘"),
        Option("seafood", "Морепродукты", "🦐"),
        Option("fish", "Рыба", "🐟"),
        Option("milk", "Молоко", "🥛"),
    )
    private val byId = options.associateBy { it.id }
    fun title(id: String): String = byId[id]?.title ?: id
    fun emoji(id: String): String = byId[id]?.emoji ?: "⚠️"
}

object Dislikes {
    data class Option(val id: String, val title: String, val emoji: String)

    val options: List<Option> = listOf(
        Option("beef", "Говядина", "🥩"),
        Option("bell_pepper", "Болгарский перец", "🫑"),
        Option("mushrooms", "Грибы", "🍄"),
        Option("spicy", "Острое", "🌶️"),
        Option("pork", "Свинина", "🥓"),
        Option("tomatoes", "Помидоры", "🍅"),
        Option("eggplant", "Баклажаны", "🍆"),
        Option("avocado", "Авокадо", "🥑"),
        Option("seafood", "Морепродукты", "🦐"),
        Option("chicken", "Курица", "🍗"),
        Option("broccoli", "Брокколи", "🥦"),
        Option("turkey", "Индейка", "🦃"),
        Option("salmon", "Лосось", "🐟"),
        Option("pickles", "Солёные огурцы", "🥒"),
        Option("onion", "Лук", "🧅"),
        Option("fish", "Рыба", "🐟"),
        Option("honey", "Мёд", "🍯"),
        Option("olives", "Оливки", "🫒"),
        Option("corn", "Кукуруза", "🌽"),
        Option("eggs", "Яйца", "🥚"),
        Option("pearl_barley", "Перловка", "🌾"),
        Option("pumpkin", "Тыква", "🎃"),
        Option("zucchini", "Кабачки", "🥒"),
        Option("cabbage", "Капуста", "🥬"),
    )
    private val byId = options.associateBy { it.id }
    fun title(id: String): String = byId[id]?.title ?: id
    fun emoji(id: String): String = byId[id]?.emoji ?: "•"
}

object Pantry {
    val ids: List<String> = listOf(
        "eggs", "milk", "butter", "cheese", "sour_cream", "cottage_cheese", "yogurt",
        "chicken_fillet", "chicken_thigh", "minced_meat", "sausages", "ham",
        "potato", "onion", "carrot", "tomato", "cucumber", "cabbage", "zucchini", "bell_pepper", "mushrooms", "garlic", "greens",
        "rice", "buckwheat", "oatmeal", "pasta", "flour", "sugar", "salt", "black_pepper", "veg_oil", "tomato_paste", "canned_tomatoes",
        "honey", "walnuts", "beans_canned", "lentils",
        "bread_sliced", "lavash", "frozen_veg", "frozen_berries", "banana", "apple",
    )
}

object Tags {
    fun label(tag: String): String? = when (tag) {
        "quick" -> "Быстро и просто"
        "onePan" -> "Одна сковорода"
        "mealPrep" -> "Готовлю впрок"
        "kidFriendly" -> "Любимое семьёй"
        "light" -> "Свежо и легко"
        "deliveryStyle" -> "Как из доставки"
        else -> null
    }

    fun emoji(tag: String): String = when (tag) {
        "quick" -> "⚡"
        "onePan" -> "🍳"
        "mealPrep" -> "🥡"
        "kidFriendly" -> "👨‍👩‍👧"
        "light" -> "🥗"
        "deliveryStyle" -> "🍔"
        else -> "•"
    }
}
