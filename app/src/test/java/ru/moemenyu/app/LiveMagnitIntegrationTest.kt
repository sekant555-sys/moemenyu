package ru.moemenyu.app

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import ru.moemenyu.app.data.CatalogLoader
import ru.moemenyu.app.data.MagnetRulesLoader
import ru.moemenyu.app.data.MagnitClient
import ru.moemenyu.app.data.PickedProduct
import ru.moemenyu.app.data.Product
import ru.moemenyu.app.data.RuleMatcher
import java.io.File

/**
 * Opt-in end-to-end check of the live refresh against the real magnit.ru webgate API,
 * using exactly the same Kotlin classes as the app (MagnitClient + RuleMatcher).
 *
 * Run with:  $env:MAGNIT_LIVE_TEST="1"; .\gradlew.bat testDebugUnitTest --tests "*LiveMagnitIntegrationTest"
 * Skipped by default so the normal test suite stays offline and deterministic.
 */
class LiveMagnitIntegrationTest {

    @Test
    fun liveRefreshFindsRealProductsForAlmostAllIngredients() {
        assumeTrue("Set MAGNIT_LIVE_TEST=1 to run the live magnit.ru integration test", System.getenv("MAGNIT_LIVE_TEST") == "1")
        val dir = listOf(File("src/main/assets/catalog"), File("app/src/main/assets/catalog")).first { it.isDirectory }
        fun text(name: String) = File(dir, name).readText(Charsets.UTF_8)
        val catalog = CatalogLoader.parse(
            text("departments.json"), text("ingredients.json"),
            text("products.json"), text("recipes.json"), text("magnet_meta.json"),
            runCatching { text("product_alternatives.json") }.getOrNull(),
        )
        val rules = MagnetRulesLoader.parse(text("magnit_rules.json"))
        val client = MagnitClient()
        client.bootstrap()
        assertTrue("store code must be numeric: ${client.storeCode}", client.storeCode.matches(Regex("\\d+")))

        val picked = LinkedHashMap<String, Product>()
        val pickedAlternatives = LinkedHashMap<String, List<Product>>()
        val missing = ArrayList<String>()
        val targets = catalog.ingredients.filter { !it.staple }
        for (ingredient in targets) {
            val rule = rules[ingredient.id] ?: run { missing.add(ingredient.id); continue }
            var defaultOffer: PickedProduct? = null
            val collected = ArrayList<PickedProduct>()
            for (query in rule.queries) {
                val items = client.search(query)
                val offers = RuleMatcher.pickOffers(ingredient, rule, items, rule.altLimit)
                if (offers.isNotEmpty()) {
                    defaultOffer = offers.first()
                    collected.addAll(offers)
                    break
                }
            }
            if (defaultOffer == null) {
                missing.add(ingredient.id)
                continue
            }
            for (query in rule.altQueries) {
                val items = client.search(query, limit = rule.altLimit)
                collected.addAll(RuleMatcher.pickOffers(ingredient, rule, items, rule.altLimit))
            }
            val ordered = RuleMatcher.orderOffers(rule, collected, defaultOffer, rule.maxAlternatives)
            val products = ordered.map { RuleMatcher.toProduct(ingredient, it) }
            picked[ingredient.id] = products.first()
            pickedAlternatives[ingredient.id] = products
        }
        val total = pickedAlternatives.values.sumOf { it.size }
        val multi = pickedAlternatives.values.count { it.size >= 2 }
        println("LIVE magnit.ru: store=${client.storeCode} siteVersion=${client.siteVersion} picked=${picked.size}/${targets.size} " +
            "alternatives=$total multi=$multi milk=${pickedAlternatives["milk"]?.size} missing=$missing")
        picked.values.take(10).forEach { p ->
            println("  LIVE ${p.ingredientId}: ${p.title} — ${p.price} ₽ (${p.packSize} ${p.unit}, ${p.packLabel}) old=${p.oldPrice}")
        }
        assertTrue("at least 66 of 72 products expected, got ${picked.size}", picked.size >= 66)
        assertTrue("real promos expected", picked.values.count { it.oldPrice != null } >= 10)
        assertTrue("real prices must contain kopecks", picked.values.any { it.price % 1.0 != 0.0 })
        assertTrue("alternatives expected for most ingredients, got $multi", multi >= 50)
        assertTrue("at least 350 product variants expected, got $total", total >= 350)
        assertTrue("milk should have many options, got ${pickedAlternatives["milk"]?.size}", (pickedAlternatives["milk"]?.size ?: 0) >= 10)

        val merged = catalog.products.map { picked[it.ingredientId] ?: it }
        val refreshed = catalog.withProducts(merged, catalog.meta?.copy(storeCode = client.storeCode))
        assertTrue("recipe costs must be recomputed", refreshed.recipe("oatmeal_jam").costPerServing > 0.0)
    }
}
