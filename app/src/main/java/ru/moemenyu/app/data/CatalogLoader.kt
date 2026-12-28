package ru.moemenyu.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Pure JSON -> [Catalog] parser (no Android dependencies, unit-testable on the JVM). */
object CatalogLoader {

    fun parse(
        departmentsJson: String,
        ingredientsJson: String,
        productsJson: String,
        recipesJson: String,
        metaJson: String? = null,
        alternativesJson: String? = null,
    ): Catalog {
        val departments = JSONArray(departmentsJson).objects().map {
            Department(
                id = it.getString("id"),
                title = it.getString("title"),
                emoji = it.getString("emoji"),
            )
        }
        val ingredients = JSONArray(ingredientsJson).objects().map {
            Ingredient(
                id = it.getString("id"),
                name = it.getString("name"),
                emoji = it.getString("emoji"),
                unit = it.getString("unit"),
                department = it.getString("department"),
                tags = it.stringList("tags"),
                homemade = it.optBoolean("homemade", false),
                stockStep = it.optDouble("stockStep", 0.0).takeIf { v -> !v.isNaN() } ?: 0.0,
                stockLabel = it.optString("stockLabel", ""),
                staple = it.optBoolean("staple", false),
            )
        }
        val products = JSONArray(productsJson).objects().map { parseProduct(it) }
        val alternatives = parseAlternatives(alternativesJson)
        val meta = metaJson?.takeIf { it.isNotBlank() }?.let { text ->
            runCatching {
                val o = JSONObject(text)
                MagnetMeta(
                    storeCode = o.optString("storeCode", ""),
                    storeVersion = o.optString("storeVersion", ""),
                    source = o.optString("source", "magnit.ru"),
                    fetchedAt = o.optLong("fetchedAt", 0L),
                    productsCount = o.optInt("productsCount", 0),
                    alternativesCount = o.optInt("alternativesCount", 0),
                    totalCount = o.optInt("totalCount", products.size),
                    live = false,
                )
            }.getOrNull()
        }
        val recipes = JSONArray(recipesJson).objects().map { o ->
            val kbju = o.getJSONObject("kbju")
            Recipe(
                id = o.getString("id"),
                title = o.getString("title"),
                emoji = o.getString("emoji"),
                mealTypes = o.stringList("mealTypes"),
                appliances = o.stringList("appliances"),
                diet = o.stringList("diet"),
                allergens = o.stringList("allergens"),
                dislikes = o.stringList("dislikes"),
                timeMin = o.getInt("timeMin"),
                servings = o.getInt("servings"),
                tags = o.stringList("tags"),
                ingredients = o.getJSONArray("ingredients").objects().map {
                    RecipeIngredient(it.getString("ingredientId"), it.getDouble("amount"))
                },
                steps = o.stringList("steps"),
                kbju = Kbju(
                    kcal = kbju.getInt("kcal"),
                    protein = kbju.getDouble("protein"),
                    fat = kbju.getDouble("fat"),
                    carbs = kbju.getDouble("carbs"),
                ),
                costPerServing = o.optDouble("costPerServing", 0.0).takeIf { v -> !v.isNaN() } ?: 0.0,
                description = o.optString("description", ""),
                cuisines = o.optJSONArray("cuisines").strings(),
            )
        }
        val catalog = Catalog(
            departments = departments,
            ingredients = ingredients,
            products = products,
            recipes = recipes,
            meta = meta,
            alternatives = alternatives,
        )
        // Recipe costs are always derived from the current products (never trusted from JSON).
        return catalog.copy(recipes = catalog.recipes.map { it.copy(costPerServing = catalog.indicativeCost(it)) })
    }

    fun parseProduct(o: JSONObject): Product = Product(
        ingredientId = o.getString("ingredientId"),
        productId = o.optString("productId", ""),
        title = o.getString("title"),
        packSize = o.getDouble("packSize"),
        packLabel = o.optString("packLabel", ""),
        unit = o.getString("unit"),
        price = o.getDouble("price"),
        oldPrice = if (o.isNull("oldPrice")) null else o.getDouble("oldPrice"),
        discountPercent = o.optInt("discountPercent", 0),
        url = o.optString("url", ""),
    )

    /** Parses product_alternatives.json: { ingredientId: [product, product, ...] } with the default first. */
    fun parseAlternatives(json: String?): Map<String, List<Product>> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(json)
            val result = LinkedHashMap<String, List<Product>>()
            for (id in root.keys()) {
                val arr = root.optJSONArray(id) ?: continue
                val list = arr.objects().map { parseProduct(it) }
                if (list.isNotEmpty()) result[id] = list
            }
            result
        }.getOrDefault(emptyMap())
    }
}

/** Loads «Магнит» matching rules (ingredient -> queries/require/forbid/targetPack/alternatives) from assets JSON. */
object MagnetRulesLoader {
    fun parse(json: String): Map<String, RuleMatcher.Rule> {
        val root = JSONObject(json)
        val ingredients = root.optJSONObject("ingredients") ?: return emptyMap()
        val result = LinkedHashMap<String, RuleMatcher.Rule>()
        for (id in ingredients.keys()) {
            val o = ingredients.optJSONObject(id) ?: continue
            result[id] = RuleMatcher.Rule(
                queries = o.optJSONArray("queries").strings(),
                altQueries = o.optJSONArray("altQueries").strings(),
                altLimit = o.optInt("altLimit", 24).coerceIn(1, 40),
                maxAlternatives = o.optInt("maxAlternatives", 12).coerceIn(2, 24),
                requireGroups = o.optJSONArray("require").groups(),
                forbid = o.optJSONArray("forbid").strings(),
                targetPack = o.optDouble("targetPack", 0.0).takeIf { v -> !v.isNaN() && v > 0.0 },
                packSizeOverride = o.optDouble("packSize", 0.0).takeIf { v -> !v.isNaN() && v > 0.0 },
                packLabelOverride = o.optString("packLabel", "").takeIf { it.isNotBlank() },
            )
        }
        return result
    }
}

private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

private fun JSONObject.stringList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    return (0 until arr.length()).map { arr.getString(it) }
}

private fun JSONArray?.strings(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i -> optString(i, "").takeIf { it.isNotBlank() } }
}

private fun JSONArray?.groups(): List<List<String>> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { i ->
        optJSONArray(i)?.strings()?.takeIf { it.isNotEmpty() }
    }
}
