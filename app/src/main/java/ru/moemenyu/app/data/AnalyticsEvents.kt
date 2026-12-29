package ru.moemenyu.app.data

/** One anonymous analytics event: name plus primitive parameters only. */
data class AnalyticsEvent(val name: String, val params: Map<String, Any> = emptyMap())

/**
 * Pure builders for custom Firebase Analytics events. Nothing personal is ever sent:
 * only numbers, 0/1 flags, short technical identifiers and trigger names.
 */
object AnalyticsEvents {
    const val APP_OPEN = "app_open"
    const val SCREEN_VIEW = "screen_view"
    const val ONBOARDING_COMPLETED = "onboarding_completed"
    const val MENU_GENERATED = "menu_generated"
    const val PRODUCT_SWAPPED = "product_swapped"
    const val PRICE_REFRESH = "price_refresh"
    const val UPDATE_CHECKED = "update_checked"
    const val IDEA_SUBMITTED = "idea_submitted"
    const val IDEA_LIKED = "idea_liked"
    const val NICKNAME_SET = "nickname_set"

    fun appOpen(): AnalyticsEvent = AnalyticsEvent(APP_OPEN)

    fun screenView(screenName: String): AnalyticsEvent = AnalyticsEvent(
        SCREEN_VIEW,
        linkedMapOf(
            "screen_name" to screenName,
            "screen_class" to "MoeMenu",
        ),
    )

    fun onboardingCompleted(adults: Int, kids: Int, mealsPerDay: Int, budget: Int): AnalyticsEvent =
        AnalyticsEvent(
            ONBOARDING_COMPLETED,
            linkedMapOf(
                "adults" to adults,
                "kids" to kids,
                "meals_per_day" to mealsPerDay,
                "budget" to budget,
            ),
        )

    fun menuGenerated(
        adults: Int,
        kids: Int,
        mealsPerDay: Int,
        withinBudget: Boolean,
        source: String,
    ): AnalyticsEvent = AnalyticsEvent(
        MENU_GENERATED,
        linkedMapOf(
            "adults" to adults,
            "kids" to kids,
            "meals_per_day" to mealsPerDay,
            "within_budget" to if (withinBudget) 1 else 0,
            "source" to source,
        ),
    )

    fun productSwapped(ingredientId: String, variantsCount: Int, restoredDefault: Boolean): AnalyticsEvent =
        AnalyticsEvent(
            PRODUCT_SWAPPED,
            linkedMapOf(
                "ingredient_id" to ingredientId,
                "variants_count" to variantsCount,
                "restored_default" to if (restoredDefault) 1 else 0,
            ),
        )

    fun priceRefresh(
        trigger: String,
        success: Boolean,
        productsCount: Int = 0,
        variantsCount: Int = 0,
        errorType: String = if (success) "none" else "other",
    ): AnalyticsEvent = AnalyticsEvent(
        PRICE_REFRESH,
        linkedMapOf(
            "trigger" to trigger,
            "success" to if (success) 1 else 0,
            "products_count" to productsCount,
            "variants_count" to variantsCount,
            "error_type" to errorType,
        ),
    )

    fun updateChecked(trigger: String, success: Boolean, updateAvailable: Boolean): AnalyticsEvent =
        AnalyticsEvent(
            UPDATE_CHECKED,
            linkedMapOf(
                "trigger" to trigger,
                "success" to if (success) 1 else 0,
                "update_available" to if (updateAvailable) 1 else 0,
            ),
        )

    fun ideaSubmitted(length: Int): AnalyticsEvent =
        AnalyticsEvent(IDEA_SUBMITTED, linkedMapOf("length" to length))

    fun ideaLiked(liked: Boolean): AnalyticsEvent =
        AnalyticsEvent(IDEA_LIKED, linkedMapOf("liked" to if (liked) 1 else 0))

    fun nicknameSet(avatarId: String): AnalyticsEvent =
        AnalyticsEvent(NICKNAME_SET, linkedMapOf("avatar" to avatarId))

    fun trigger(isManual: Boolean): String = if (isManual) "manual" else "auto"

    /** Coarse error category: never sends raw exception text or URLs. */
    fun errorType(raw: String?): String = when {
        raw != null && raw.contains("403") -> "http_403"
        raw != null && raw.contains("timeout", ignoreCase = true) -> "timeout"
        else -> "other"
    }
}
