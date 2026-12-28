package ru.moemenyu.app.data

/** Helpers for pinned meals persisted as "day:mealType" -> recipeId. */
object PinnedMeals {
    fun key(day: Int, mealType: String): String = "$day:$mealType"

    fun parse(key: String): Pair<Int, String>? {
        val parts = key.split(':', limit = 2)
        if (parts.size != 2) return null
        val day = parts[0].toIntOrNull() ?: return null
        val mealType = parts[1]
        if (day !in 0..6 || mealType !in MealTypes.all) return null
        return day to mealType
    }
}
