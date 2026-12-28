package ru.moemenyu.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.data.Catalog
import ru.moemenyu.app.data.CatalogLoader
import ru.moemenyu.app.data.Ingredient
import ru.moemenyu.app.data.MagnetRulesLoader
import ru.moemenyu.app.data.MagnitItem
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PlannedSlot
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.data.RuleMatcher
import ru.moemenyu.app.data.WeekPlan
import ru.moemenyu.app.data.roundMoney
import ru.moemenyu.app.domain.MenuGenerator
import java.io.File

class MagnetDataTest {

    companion object {
        private val dir: File = listOf(File("src/main/assets/catalog"), File("app/src/main/assets/catalog"))
            .first { it.isDirectory }
        private fun text(name: String) = File(dir, name).readText(Charsets.UTF_8)
        val catalog: Catalog by lazy {
            CatalogLoader.parse(
                text("departments.json"), text("ingredients.json"),
                text("products.json"), text("recipes.json"), text("magnet_meta.json"),
            )
        }
        val rules: Map<String, RuleMatcher.Rule> by lazy { MagnetRulesLoader.parse(text("magnit_rules.json")) }
    }

    private val milkIngredient = Ingredient(
        id = "milk", name = "Молоко 3,2%", emoji = "🥛", unit = "ml", department = "dairy",
        tags = listOf("milk"), homemade = false, stockStep = 0.0, stockLabel = "", staple = false,
    )

    @Test
    fun rulesCoverEveryIngredient() {
        assertTrue("rules expected for all ingredients, got ${rules.size}", rules.size >= 70)
        for (ingredient in catalog.ingredients) {
            if (ingredient.staple) continue
            val rule = rules[ingredient.id]
            assertNotNull("no magnit rule for ${ingredient.id}", rule)
            assertTrue("${ingredient.id}: rule needs search queries", rule!!.queries.isNotEmpty())
            assertTrue("${ingredient.id}: rule needs require groups", rule.requireGroups.isNotEmpty())
            assertTrue("${ingredient.id}: target pack expected", (rule.targetPack ?: 0.0) > 0.0)
        }
        for (id in rules.keys) {
            assertNotNull("rule for unknown ingredient: $id", catalog.ingredientById[id])
        }
    }

    @Test
    fun snapshotIsRealMagnitData() {
        val meta = catalog.meta
        assertNotNull("magnet_meta.json expected", meta)
        assertTrue("store code must be numeric: ${meta!!.storeCode}", meta.storeCode.matches(Regex("\\d+")))
        assertTrue("snapshot must contain at least 60 matched products", meta.productsCount >= 60)
        assertEquals("totalCount must match products", catalog.products.size, meta.totalCount)
        assertTrue("fetch timestamp expected", meta.fetchedAt > 1_700_000_000_000L)
        assertEquals("source should mention magnit.ru", true, meta.source.contains("magnit.ru"))

        val fractional = catalog.products.count { !it.ingredientId.equals("water") && it.price % 1.0 != 0.0 }
        assertTrue("real prices have kopecks — snapshot must not look like round demo numbers", fractional >= 20)

        val promos = catalog.products.filter { it.oldPrice != null && it.oldPrice!! > it.price && it.discountPercent > 0 }
        assertTrue("expected at least 10 real promo products, got ${promos.size}", promos.size >= 10)
        val productUrlPattern = Regex("^https://magnit\\.ru/product/\\d+(-[A-Za-z0-9_%.\\-]+)?$")
        for (p in catalog.products) {
            val ingredient = catalog.ingredientById.getValue(p.ingredientId)
            assertEquals("unit mismatch for ${p.ingredientId}", ingredient.unit, p.unit)
            assertTrue("pack must be positive for ${p.ingredientId}", p.packSize > 0.0)
            if (!ingredient.staple) {
                assertTrue("price must be positive for ${p.ingredientId}", p.price > 0.0)
                assertTrue("product page url expected for ${p.ingredientId}: '${p.url}'", productUrlPattern.matches(p.url))
            }
        }
        assertTrue("at least 70 products with magnit.ru links expected", catalog.products.count { it.url.startsWith("https://magnit.ru/product/") } >= 70)
        // every non-staple ingredient has a product sourced from the rules
        for (ingredient in catalog.ingredients.filter { !it.staple }) {
            val product = catalog.productByIngredient[ingredient.id]
            assertNotNull("no product for ${ingredient.id}", product)
            assertFalse("product title must not be blank", product!!.title.isBlank())
        }
    }

    @Test
    fun packParsingHandlesRealPackFormats() {
        assertEquals(900.0, RuleMatcher.parsePack("Молоко Агрокомплекс пастеризованное 3.2% 900мл", "ml", false, null)!!, 1e-9)
        assertEquals(180.0, RuleMatcher.parsePack("Сыр Николаевские сыроварни Российский 50% 180г", "g", false, null)!!, 1e-9)
        assertEquals(1000.0, RuleMatcher.parsePack("Сахар-песок белый 1кг", "g", false, null)!!, 1e-9)
        assertEquals(900.0, RuleMatcher.parsePack("Кефир 2,5% 0,9 л", "ml", false, null)!!, 1e-9)
        assertEquals(350.0, RuleMatcher.parsePack("Томатная паста 350 мл", "g", false, null)!!, 1e-9)
        assertEquals(10.0, RuleMatcher.parsePack("Яйца куриные С1 10шт", "pcs", false, null)!!, 1e-9)
        assertEquals(1.0, RuleMatcher.parsePack("Авокадо Хасс 1шт", "pcs", false, null)!!, 1e-9)
        assertEquals(500.0, RuleMatcher.parsePack("Рис 5шт*100г", "g", false, null)!!, 1e-9)
        assertNull("pcs without count is not a pack", RuleMatcher.parsePack("Яйца куриные", "pcs", false, null))
        assertNull("no pack in name", RuleMatcher.parsePack("Картофель", "g", false, null))
        assertEquals(2000.0, RuleMatcher.parsePack("Картофель", "g", true, 2000.0)!!, 1e-9)
        assertNull("weighted goods are not sold by pieces", RuleMatcher.parsePack("Картофель", "pcs", true, 2000.0))
        assertNull("weighted without shelf weight", RuleMatcher.parsePack("Картофель", "g", true, null))
    }

    @Test
    fun pickOfferChoosesCheapestComparablePack() {
        val rule = RuleMatcher.Rule(
            queries = listOf("молоко 3,2% 900мл"),
            requireGroups = listOf(listOf("молоко")),
            forbid = listOf("сгущ"),
            targetPack = 900.0,
        )
        val items = listOf(
            MagnitItem("Молоко сгущенное 380г", 8000, null, 0, false, null, null), // forbidden
            MagnitItem("Молоко 500мл", 5000, null, 0, false, null, null), // too small: dist 0.588 > best + 0.2
            MagnitItem("Молоко 900мл", 8999, null, 0, false, null, null),
            MagnitItem("Молоко 930мл", 10499, null, 0, false, null, null),
            MagnitItem("Молоко 1л", 9500, null, 0, false, null, null),
            MagnitItem("Молоко 900мл акция", 7999, 9999, 20, false, null, null, id = "123456", seoCode = "milk_900_akciya"),
            MagnitItem("Сыр 200г", 10000, null, 0, false, null, null), // wrong product
        )
        val picked = RuleMatcher.pickOffer(milkIngredient, rule, items)
        assertNotNull(picked)
        picked!!
        assertEquals("Молоко 900мл акция", picked.title)
        assertEquals(900.0, picked.packSize, 1e-9)
        assertEquals("упаковка 900 мл", picked.packLabel)
        assertEquals(79.99, picked.price, 1e-9)
        assertEquals(99.99, picked.oldPrice!!, 1e-9)
        assertEquals(20, picked.discountPercent)
        assertEquals("https://magnit.ru/product/123456-milk_900_akciya", picked.url)

        val product = RuleMatcher.toProduct(milkIngredient, picked)
        assertEquals("milk", product.ingredientId)
        assertEquals("ml", product.unit)
        assertEquals(79.99, product.price, 1e-9)
        assertEquals("https://magnit.ru/product/123456-milk_900_akciya", product.url)

        // url construction edge cases
        assertEquals("", RuleMatcher.productPageUrl(MagnitItem("Без id", 100, null, 0, false, null, null)))
        assertEquals("https://magnit.ru/product/123", RuleMatcher.productPageUrl(MagnitItem("Без seo", 100, null, 0, false, null, null, id = "123")))
        assertEquals("https://magnit.ru/product/123-abc_def", RuleMatcher.productPageUrl(MagnitItem("seo", 100, null, 0, false, null, null, id = "123", seoCode = "abc_def")))

        assertNull("no matching products", RuleMatcher.pickOffer(milkIngredient, rule, items.filter { it.name.contains("Сыр") }))
        assertNull("no items", RuleMatcher.pickOffer(milkIngredient, rule, emptyList()))
    }

    @Test
    fun weightedAndPromoItemsAreParsedFromApiJson() {
        val sourCream = RuleMatcher.parseItem(JSONObject("""
            {"id":"8000099169","seoCode":"plate_v_goroshek_smetana_15_300g_pl_st",
             "name":"Сметана Платье в Горошек 15% 300г","price":7999,
             "promotion":{"discountPercent":24,"oldPrice":10599,"isPromotion":true},
             "weighted":{"isWeighted":false,"shelfWeight":null,"shelfLabel":null}}
        """.trimIndent()))
        assertEquals(7999, sourCream.priceKopecks)
        assertEquals(10599, sourCream.oldPriceKopecks)
        assertEquals(24, sourCream.discountPercent)
        assertEquals("8000099169", sourCream.id)
        assertEquals("plate_v_goroshek_smetana_15_300g_pl_st", sourCream.seoCode)
        assertEquals("https://magnit.ru/product/8000099169-plate_v_goroshek_smetana_15_300g_pl_st", RuleMatcher.productPageUrl(sourCream))
        assertFalse(sourCream.weighted)

        val potato = RuleMatcher.parseItem(JSONObject("""
            {"name":"Картофель","price":9998,
             "promotion":{"discountPercent":null,"oldPrice":null,"isPromotion":true},
             "weighted":{"isWeighted":true,"shelfWeight":2000,"step":2000,"shelfLabel":"2кг"}}
        """.trimIndent()))
        assertEquals(9998, potato.priceKopecks)
        assertNull("promo flag without old price is not a discount", potato.oldPriceKopecks)
        assertTrue(potato.weighted)
        assertEquals(2000.0, potato.shelfWeight!!, 1e-9)
        assertEquals("2кг", potato.shelfLabel)

        // weighted potato in a g-rule is converted to a 2000 g pack with no discount
        val potatoRule = RuleMatcher.Rule(queries = listOf("картофель"), requireGroups = listOf(listOf("картофель")), forbid = listOf("фри"), targetPack = 1000.0)
        val potatoIngredient = Ingredient("potato", "Картофель", "🥔", "g", "produce", emptyList(), false, 0.0, "", false)
        val picked = RuleMatcher.pickOffer(potatoIngredient, potatoRule, listOf(potato))!!
        assertEquals(2000.0, picked.packSize, 1e-9)
        assertEquals(99.98, picked.price, 1e-9)
        assertNull(picked.oldPrice)
        assertEquals(0, picked.discountPercent)
        assertEquals("весовой, 2кг", picked.packLabel)
    }

    @Test
    fun recipeCostsAndCartFollowProductPrices() {
        val recipe = catalog.recipe("oatmeal_jam")
        assertEquals(catalog.indicativeCost(recipe), recipe.costPerServing, 1e-9)
        assertTrue("recipe cost must be positive", recipe.costPerServing > 0.0)

        val doubled = catalog.withProducts(catalog.products.map { it.copy(price = roundMoney(it.price * 2)) })
        val doubledRecipe = doubled.recipe("oatmeal_jam")
        assertEquals(roundMoney(recipe.costPerServing * 2), doubledRecipe.costPerServing, 0.02)

        val profile = Profile(adults = 2, kids = 0, mealsPerDay = 2, budget = 20000, autoRefreshPrices = false)
        val plan = WeekPlan(1, true, listOf(PlannedSlot(0, MealTypes.DINNER, "chicken_buckwheat", 2.0)))
        val baseCart = MenuGenerator(catalog).buildCart(profile, plan)
        val doubledCart = MenuGenerator(doubled).buildCart(profile, plan)
        assertEquals(roundMoney(baseCart.total * 2), doubledCart.total, 0.05)
        // cart lines carry the magnit.ru product page for tap-to-open
        for (line in baseCart.lines) {
            assertEquals(catalog.product(line.ingredientId).url, line.productUrl)
            assertTrue("product page link expected for ${line.ingredientId}", line.productUrl.startsWith("https://magnit.ru/product/"))
        }
    }
}
