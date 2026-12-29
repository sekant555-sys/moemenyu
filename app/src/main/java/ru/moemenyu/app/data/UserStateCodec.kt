package ru.moemenyu.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Serializes the whole user state (profile, week plan, favorites, checked items) to JSON. */
object UserStateCodec {

    fun encode(state: PersistedState): String {
        val root = JSONObject()
        root.put("version", 1)
        state.profile?.let { p ->
            val profile = JSONObject()
            profile.put("adults", p.adults)
            profile.put("kids", p.kids)
            profile.put("mealsPerDay", p.mealsPerDay)
            profile.put("budget", p.budget)
            profile.put("appliances", JSONArray(p.appliances.toList()))
            profile.put("diet", p.diet)
            profile.put("allergens", JSONArray(p.allergens.toList()))
            profile.put("dislikes", JSONArray(p.dislikes.toList()))
            profile.put("pantry", JSONArray(p.pantry.toList()))
            val stock = JSONObject()
            p.stock.forEach { (id, amount) -> stock.put(id, amount) }
            profile.put("stock", stock)
            profile.put("favorFavorites", p.favorFavorites)
            profile.put("checkUpdates", p.checkUpdates)
            profile.put("autoRefreshPrices", p.autoRefreshPrices)
            profile.put("analyticsEnabled", p.analyticsEnabled)
            if (p.preferredCuisines.isNotEmpty()) profile.put("preferredCuisines", JSONArray(p.preferredCuisines.toList()))
            profile.put("strictCuisines", p.strictCuisines)
            root.put("profile", profile)
        }
        state.plan?.let { plan ->
            val planObj = JSONObject()
            planObj.put("seed", plan.seed)
            planObj.put("withinBudget", plan.withinBudget)
            val slots = JSONArray()
            plan.slots.forEach { s ->
                val slot = JSONObject()
                slot.put("day", s.day)
                slot.put("mealType", s.mealType)
                slot.put("recipeId", s.recipeId)
                slot.put("portions", s.portions)
                slot.put("leftoverOfDay", s.leftoverOfDay)
                slots.put(slot)
            }
            planObj.put("slots", slots)
            root.put("plan", planObj)
        }
        root.put("favorites", JSONArray(state.favorites.toList()))
        root.put("checked", JSONArray(state.checked.toList()))
        if (state.skippedUpdateVersion != null) root.put("skippedUpdate", state.skippedUpdateVersion)
        if (state.productChoices.isNotEmpty()) {
            val choices = JSONObject()
            state.productChoices.forEach { (ingredientId, productId) -> choices.put(ingredientId, productId) }
            root.put("productChoices", choices)
        }
        if (state.cookingProgress.isNotEmpty()) {
            val cooking = JSONObject()
            state.cookingProgress.forEach { (recipeId, steps) ->
                cooking.put(recipeId, JSONArray(steps.sorted()))
            }
            root.put("cookingProgress", cooking)
        }
        if (state.pinnedMeals.isNotEmpty()) {
            val pinned = JSONObject()
            state.pinnedMeals.forEach { (slot, recipeId) -> pinned.put(slot, recipeId) }
            root.put("pinnedMeals", pinned)
        }
        if (state.identity.nickname.isNotBlank() || state.identity.avatar != Avatars.DEFAULT) {
            val identity = JSONObject()
            if (state.identity.nickname.isNotBlank()) identity.put("nickname", state.identity.nickname)
            identity.put("avatar", Avatars.normalize(state.identity.avatar))
            root.put("identity", identity)
        }
        return root.toString()
    }

    fun decode(text: String): PersistedState? {
        if (text.isBlank()) return null
        return runCatching {
            val root = JSONObject(text)
            val profile = root.optJSONObject("profile")?.let { p ->
                val stock = mutableMapOf<String, Double>()
                p.optJSONObject("stock")?.let { obj ->
                    obj.keys().forEach { key -> stock[key] = obj.optDouble(key, 0.0) }
                }
                Profile(
                    adults = p.optInt("adults", 2),
                    kids = p.optInt("kids", 0),
                    mealsPerDay = p.optInt("mealsPerDay", 3),
                    budget = p.optInt("budget", 7000),
                    appliances = p.optJSONArray("appliances").stringSet(),
                    diet = p.optString("diet", "any"),
                    allergens = p.optJSONArray("allergens").stringSet(),
                    dislikes = p.optJSONArray("dislikes").stringSet(),
                    pantry = p.optJSONArray("pantry").stringSet(),
                    stock = stock,
                    favorFavorites = p.optBoolean("favorFavorites", true),
                    checkUpdates = p.optBoolean("checkUpdates", true),
                    autoRefreshPrices = p.optBoolean("autoRefreshPrices", true),
                    analyticsEnabled = p.optBoolean("analyticsEnabled", true),
                    preferredCuisines = p.optJSONArray("preferredCuisines").stringSet(),
                    strictCuisines = p.optBoolean("strictCuisines", false),
                )
            }
            val plan = root.optJSONObject("plan")?.let { planObj ->
                val slots = planObj.optJSONArray("slots")?.objects().orEmpty().map { s ->
                    PlannedSlot(
                        day = s.getInt("day"),
                        mealType = s.getString("mealType"),
                        recipeId = s.getString("recipeId"),
                        portions = s.getDouble("portions"),
                        leftoverOfDay = s.optInt("leftoverOfDay", -1),
                    )
                }
                WeekPlan(
                    seed = planObj.optLong("seed", 0L),
                    withinBudget = planObj.optBoolean("withinBudget", true),
                    slots = slots,
                )
            }
            PersistedState(
                profile = profile,
                plan = plan,
                favorites = root.optJSONArray("favorites").stringSet(),
                checked = root.optJSONArray("checked").stringSet(),
                skippedUpdateVersion = if (root.has("skippedUpdate") && !root.isNull("skippedUpdate")) {
                    root.optString("skippedUpdate", "").takeIf { it.isNotBlank() }
                } else null,
                productChoices = root.optJSONObject("productChoices")?.let { obj ->
                    val map = LinkedHashMap<String, String>()
                    for (key in obj.keys()) {
                        val value = obj.optString(key, "")
                        if (value.isNotBlank()) map[key] = value
                    }
                    map
                } ?: emptyMap(),
                cookingProgress = root.optJSONObject("cookingProgress")?.let { obj ->
                    val map = LinkedHashMap<String, Set<Int>>()
                    for (key in obj.keys()) {
                        val arr = obj.optJSONArray(key) ?: continue
                        val steps = (0 until arr.length()).mapNotNull { i ->
                            arr.optInt(i, -1).takeIf { it >= 0 }
                        }.toSet()
                        if (steps.isNotEmpty()) map[key] = steps
                    }
                    map
                } ?: emptyMap(),
                pinnedMeals = root.optJSONObject("pinnedMeals")?.let { obj ->
                    val map = LinkedHashMap<String, String>()
                    for (key in obj.keys()) {
                        val value = obj.optString(key, "")
                        if (value.isNotBlank()) map[key] = value
                    }
                    map
                } ?: emptyMap(),
                identity = root.optJSONObject("identity")?.let { obj ->
                    UserIdentity(
                        nickname = obj.optString("nickname", "").trim(),
                        avatar = Avatars.normalize(obj.optString("avatar", Avatars.DEFAULT)),
                    )
                } ?: UserIdentity(),
            )
        }.getOrNull()
    }
}

private fun JSONArray?.stringSet(): Set<String> {
    if (this == null) return emptySet()
    return (0 until length()).map { getString(it) }.toSet()
}

private fun JSONArray?.objects(): List<JSONObject> {
    if (this == null) return emptyList()
    return (0 until length()).map { getJSONObject(it) }
}
