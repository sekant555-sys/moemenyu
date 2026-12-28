package ru.moemenyu.app

import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import ru.moemenyu.app.data.CatalogLoader
import ru.moemenyu.app.data.MagnetRulesLoader
import ru.moemenyu.app.data.MagnitClient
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
        )
        val rules = MagnetRulesLoader.parse(text("magnit_rules.json"))
        val client = MagnitClient()
        client.bootstrap()
        assertTrue("store code must be numeric: ${client.storeCode}", client.storeCode.matches(Regex("\\d+")))

        val picked = LinkedHashMap<String, Product>()
        val missing = ArrayList<String>()
        val targets = catalog.ingredients.filter { !it.staple }
        for (ingredient in targets) {
            val rule = rules[ingredient.id] ?: run { missing.add(ingredient.id); continue }
            var product: Product? = null
            for (query in rule.queries) {
                val items = client.search(query)
                val offer = RuleMatcher.pickOffer(ingredient, rule, items)
                if (offer != null) {
                    product = RuleMatcher.toProduct(ingredient, offer)
                    break
                }
            }
            if (product != null) picked[ingredient.id] = product else missing.add(ingredient.id)
        }
        println("LIVE magnit.ru: store=${client.storeCode} siteVersion=${client.siteVersion} picked=${picked.size}/${targets.size} missing=$missing")
        picked.values.take(10).forEach { p ->
            println("  LIVE ${p.ingredientId}: ${p.title} — ${p.price} ₽ (${p.packSize} ${p.unit}, ${p.packLabel}) old=${p.oldPrice}")
        }
        assertTrue("at least 66 of 72 products expected, got ${picked.size}", picked.size >= 66)
        assertTrue("real promos expected", picked.values.count { it.oldPrice != null } >= 10)
        assertTrue("real prices must contain kopecks", picked.values.any { it.price % 1.0 != 0.0 })

        val merged = catalog.products.map { picked[it.ingredientId] ?: it }
        val refreshed = catalog.withProducts(merged, catalog.meta?.copy(storeCode = client.storeCode))
        assertTrue("recipe costs must be recomputed", refreshed.recipe("oatmeal_jam").costPerServing > 0.0)
    }
}
