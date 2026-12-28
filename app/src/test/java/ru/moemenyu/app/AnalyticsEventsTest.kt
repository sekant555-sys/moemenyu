package ru.moemenyu.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.data.AnalyticsEvents

class AnalyticsEventsTest {

    @Test
    fun onboardingCompletedSendsOnlyNumbers() {
        val event = AnalyticsEvents.onboardingCompleted(adults = 2, kids = 1, mealsPerDay = 3, budget = 7500)
        assertEquals("onboarding_completed", event.name)
        assertEquals(
            mapOf("adults" to 2, "kids" to 1, "meals_per_day" to 3, "budget" to 7500),
            event.params,
        )
    }

    @Test
    fun menuGeneratedSendsNumbersFlagsAndSource() {
        val event = AnalyticsEvents.menuGenerated(
            adults = 2, kids = 0, mealsPerDay = 2, withinBudget = true, source = "regenerate",
        )
        assertEquals("menu_generated", event.name)
        assertEquals(2, event.params["adults"])
        assertEquals(0, event.params["kids"])
        assertEquals(2, event.params["meals_per_day"])
        assertEquals(1, event.params["within_budget"])
        assertEquals("regenerate", event.params["source"])

        val overBudget = AnalyticsEvents.menuGenerated(1, 3, 4, withinBudget = false, source = "onboarding")
        assertEquals(0, overBudget.params["within_budget"])
        assertEquals("onboarding", overBudget.params["source"])
    }

    @Test
    fun productSwappedSendsTechnicalIdAndCounts() {
        val custom = AnalyticsEvents.productSwapped("milk", variantsCount = 20, restoredDefault = false)
        assertEquals("product_swapped", custom.name)
        assertEquals(mapOf("ingredient_id" to "milk", "variants_count" to 20, "restored_default" to 0), custom.params)

        val restored = AnalyticsEvents.productSwapped("cheese", variantsCount = 6, restoredDefault = true)
        assertEquals(1, restored.params["restored_default"])
    }

    @Test
    fun priceRefreshSendsResultAndCoarseError() {
        val ok = AnalyticsEvents.priceRefresh("manual", success = true, productsCount = 72, variantsCount = 495)
        assertEquals("price_refresh", ok.name)
        assertEquals("manual", ok.params["trigger"])
        assertEquals(1, ok.params["success"])
        assertEquals(72, ok.params["products_count"])
        assertEquals(495, ok.params["variants_count"])
        assertEquals("none", ok.params["error_type"])

        val failed = AnalyticsEvents.priceRefresh("auto", success = false, errorType = "http_403")
        assertEquals(0, failed.params["success"])
        assertEquals(0, failed.params["products_count"])
        assertEquals(0, failed.params["variants_count"])
        assertEquals("http_403", failed.params["error_type"])

        assertEquals("http_403", AnalyticsEvents.errorType("POST /search: HTTP Error 403: Forbidden"))
        assertEquals("timeout", AnalyticsEvents.errorType("SocketTimeoutException: timeout"))
        assertEquals("other", AnalyticsEvents.errorType("failed to connect"))
        assertEquals("other", AnalyticsEvents.errorType(null))
    }

    @Test
    fun updateCheckedSendsTriggerAndOutcome() {
        val found = AnalyticsEvents.updateChecked("start", success = true, updateAvailable = true)
        assertEquals("update_checked", found.name)
        assertEquals(mapOf("trigger" to "start", "success" to 1, "update_available" to 1), found.params)

        val failed = AnalyticsEvents.updateChecked("manual", success = false, updateAvailable = false)
        assertEquals(0, failed.params["success"])
        assertEquals(0, failed.params["update_available"])
    }

    @Test
    fun appOpenAndScreenViewHaveStableNamesAndNoPii() {
        val open = AnalyticsEvents.appOpen()
        assertEquals("app_open", open.name)
        assertTrue(open.params.isEmpty())

        val screen = AnalyticsEvents.screenView("cart")
        assertEquals("screen_view", screen.name)
        assertEquals("cart", screen.params["screen_name"])
        assertEquals("MoeMenu", screen.params["screen_class"])

        // Nothing but primitives is ever sent, and no key looks like personal content.
        val all = listOf(
            AnalyticsEvents.onboardingCompleted(2, 1, 3, 7000),
            AnalyticsEvents.menuGenerated(2, 1, 3, true, "onboarding"),
            AnalyticsEvents.productSwapped("milk", 20, false),
            AnalyticsEvents.priceRefresh("manual", true, 72, 495),
            AnalyticsEvents.updateChecked("manual", true, false),
        )
        val forbiddenKeys = listOf("title", "name", "recipe", "product", "email", "phone")
        for (event in all) {
            for ((key, value) in event.params) {
                assertFalse("unexpected personal key $key", forbiddenKeys.any { key == it })
                assertTrue("unsupported param type for $key", value is Int || value is String)
            }
        }
    }

    @Test
    fun triggerNameFollowsManualFlag() {
        assertEquals("manual", AnalyticsEvents.trigger(true))
        assertEquals("auto", AnalyticsEvents.trigger(false))
    }
}
