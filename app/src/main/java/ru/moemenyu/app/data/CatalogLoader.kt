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
        val products = JSONArray(productsJson).objects().map {
            Product(
                ingredientId = it.getString("ingredientId"),
                title = it.getString("title"),
                packSize = it.getDouble("packSize"),
                packLabel = it.getString("packLabel"),
                unit = it.getString("unit"),
                price = it.getInt("price"),
                oldPrice = if (it.isNull("oldPrice")) null else it.getInt("oldPrice"),
                discountPercent = it.optInt("discountPercent", 0),
            )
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
                costPerServing = o.optInt("costPerServing", 0),
                description = o.optString("description", ""),
            )
        }
        return Catalog(
            departments = departments,
            ingredients = ingredients,
            products = products,
            recipes = recipes,
        )
    }
}

private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }

private fun JSONObject.stringList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    return (0 until arr.length()).map { arr.getString(it) }
}
