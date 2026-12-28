package ru.moemenyu.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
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
            val alternatives = File(dir, "product_alternatives.json").takeIf { it.exists() }?.readText(Charsets.UTF_8)
            CatalogLoader.parse(
                text("departments.json"), text("ingredients.json"),
                text("products.json"), text("recipes.json"), text("magnet_meta.json"), alternatives,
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

    @Test
    fun snapshotContainsProductAlternativesForEveryIngredient() {
        val meta = catalog.meta!!
        val alternatives = catalog.alternatives
        val productUrlPattern = Regex("^https://magnit\\.ru/product/\\d+(-[A-Za-z0-9_%.\\-]+)?$")
        assertTrue("expected at least 60 ingredients with alternatives, got ${alternatives.size}", alternatives.size >= 60)
        var total = 0
        var withMultiple = 0
        for (ingredient in catalog.ingredients) {
            if (ingredient.staple) continue
            val options = alternatives[ingredient.id]
            assertNotNull("no alternatives for ${ingredient.id}", options)
            assertTrue("${ingredient.id}: at least one option expected", options!!.isNotEmpty())
            if (options.size >= 2) withMultiple++
            total += options.size
            val defaultProduct = catalog.product(ingredient.id)
            assertEquals("${ingredient.id}: default product must be first", defaultProduct.productId, options[0].productId)
            assertEquals("${ingredient.id}: default title must match products.json", defaultProduct.title, options[0].title)
            assertEquals("${ingredient.id}: default price must match products.json", defaultProduct.price, options[0].price, 1e-9)
            val ids = options.map { it.productId }.toSet()
            assertEquals("${ingredient.id}: productId must be unique and non-blank", options.size, ids.size)
            assertFalse("${ingredient.id}: blank productId", ids.contains(""))
            for (option in options) {
                assertEquals("${ingredient.id}: option ingredientId", ingredient.id, option.ingredientId)
                assertEquals("${ingredient.id}: option unit", ingredient.unit, option.unit)
                assertTrue("${ingredient.id}: option price must be positive", option.price > 0.0)
                assertTrue("${ingredient.id}: option pack must be positive", option.packSize > 0.0)
                assertTrue("${ingredient.id}: numeric magnit productId expected, got '${option.productId}'", option.productId.matches(Regex("\\d+")))
                assertTrue("${ingredient.id}: option url '${option.url}'", productUrlPattern.matches(option.url))
            }
        }
        assertEquals("meta.alternativesCount", total, meta.alternativesCount)
        assertTrue("alternativesCount in meta must be positive", meta.alternativesCount > 0)
        assertTrue("expected at least 30 ingredients with 2+ options, got $withMultiple", withMultiple >= 30)
        assertTrue("expected at least 250 product variants, got $total", total >= 250)

        val milk = alternatives["milk"]!!
        assertTrue("milk should offer many drinking milk kinds, got ${milk.size}", milk.size >= 10)
        val forbiddenMilk = listOf("сгущ", "сух", "кокос", "миндал", "овсян", "соев", "кефир", "йогурт", "сливк", "смесь", "какао")
        for (option in milk) {
            val name = option.title.lowercase()
            assertTrue("milk: unexpected product '${option.title}'", name.contains("молоко") && forbiddenMilk.none { name.contains(it) })
        }
    }

    @Test
    fun pickOffersReturnsBestFirstAndAllAlternatives() {
        val rule = RuleMatcher.Rule(
            queries = listOf("молоко 3,2% 900мл"),
            requireGroups = listOf(listOf("молоко")),
            forbid = listOf("сгущ"),
            targetPack = 900.0,
            maxAlternatives = 12,
        )
        val items = listOf(
            MagnitItem("Молоко 500мл", 5000, null, 0, false, null, null, id = "1"),
            MagnitItem("Молоко 900мл", 8999, null, 0, false, null, null, id = "2"),
            MagnitItem("Молоко 930мл", 10499, null, 0, false, null, null, id = "3"),
            MagnitItem("Молоко 1л", 9500, null, 0, false, null, null, id = "4"),
            MagnitItem("Молоко 1,4л", 14000, null, 0, false, null, null, id = "5"),
            MagnitItem("Молоко сгущённое 900г", 6000, null, 0, false, null, null, id = "6"),
            MagnitItem("Кефир 900мл", 7000, null, 0, false, null, null, id = "7"),
        )
        val offers = RuleMatcher.pickOffers(milkIngredient, rule, items)
        assertEquals(5, offers.size)
        assertEquals("Молоко 900мл", offers[0].title)
        assertEquals(offers[0], RuleMatcher.pickOffer(milkIngredient, rule, items))
        assertEquals("2", offers[0].productId)
        // after the default, closest pack sizes come first: 900, 930, 1000, 1400, 500 мл
        assertEquals(listOf("2", "3", "4", "5", "1"), offers.map { it.productId })
        assertTrue(offers.all { it.productId != "6" && it.productId != "7" })

        // limit is respected
        assertEquals(2, RuleMatcher.pickOffers(milkIngredient, rule, items, limit = 2).size)
        // empty input
        assertTrue(RuleMatcher.pickOffers(milkIngredient, rule, emptyList()).isEmpty())
    }

    @Test
    fun orderOffersCombinesQueriesWithDefaultFirst() {
        val rule = RuleMatcher.Rule(
            queries = listOf("молоко"), requireGroups = listOf(listOf("молоко")),
            targetPack = 900.0, maxAlternatives = 4,
        )
        fun offer(id: String, title: String, pack: Double, price: Double) =
            ru.moemenyu.app.data.PickedProduct(title, pack, "упаковка $pack мл", price, null, 0, id, "https://magnit.ru/product/$id")
        val default = offer("1", "Молоко 900мл", 900.0, 89.99)
        val collected = listOf(
            offer("3", "Молоко 500мл", 500.0, 50.0),
            default,
            offer("2", "Молоко 1л", 1000.0, 95.0),
            offer("4", "Молоко 930мл", 930.0, 104.99),
            offer("5", "Молоко 1,4л", 1400.0, 140.0),
            offer("1", "Молоко 900мл (дубль)", 900.0, 89.99),
        )
        val ordered = RuleMatcher.orderOffers(rule, collected, default, rule.maxAlternatives)
        assertEquals(4, ordered.size)
        // 930 мл, 1 л, 1.4 л — ближе всего к целевым 900 мл; 500 мл не помещается в лимит 4
        assertEquals(listOf("1", "4", "2", "5"), ordered.map { it.productId })
        assertEquals(default, ordered[0])
    }

    @Test
    fun selectingAlternativeProductUpdatesCartAndRecipeCosts() {
        val options = catalog.alternatives["milk"]!!
        assertTrue("milk needs alternatives", options.size >= 2)
        val current = catalog.product("milk")
        val alternative = options.firstOrNull { it.productId != current.productId && it.price != current.price }
            ?: options.first { it.productId != current.productId }
        val updated = catalog.selectProduct("milk", alternative.productId)
        assertEquals(alternative.productId, updated.product("milk").productId)
        assertEquals(alternative.title, updated.product("milk").title)
        assertEquals(alternative.url, updated.product("milk").url)
        assertEquals(alternative.price, updated.product("milk").price, 1e-9)
        assertEquals(options, updated.optionsFor("milk"))

        // unknown product or ingredient does not change anything
        assertSame(catalog, catalog.selectProduct("milk", "no-such-id"))
        assertSame(catalog, catalog.selectProduct("no-such-ingredient", alternative.productId))

        // recipe cost follows the new product
        val recipeBefore = catalog.recipe("oatmeal_jam")
        val recipeAfter = updated.recipe("oatmeal_jam")
        assertEquals(updated.indicativeCost(recipeAfter), recipeAfter.costPerServing, 1e-9)
        val milkAmount = recipeAfter.ingredients.first { it.ingredientId == "milk" }.amount
        val expectedDelta = (alternative.price / alternative.packSize - current.price / current.packSize) * milkAmount / recipeAfter.servings
        assertEquals(expectedDelta, recipeAfter.costPerServing - recipeBefore.costPerServing, 0.02)

        // cart line, packs and totals follow the new product
        val profile = Profile(adults = 2, kids = 1, mealsPerDay = 2, budget = 20000, autoRefreshPrices = false)
        val plan = WeekPlan(1, true, listOf(PlannedSlot(0, MealTypes.BREAKFAST, "oatmeal_jam", 1.0)))
        val cartBefore = MenuGenerator(catalog).buildCart(profile, plan)
        val cartAfter = MenuGenerator(updated).buildCart(profile, plan)
        val lineBefore = cartBefore.lines.first { it.ingredientId == "milk" }
        val lineAfter = cartAfter.lines.first { it.ingredientId == "milk" }
        assertEquals(alternative.title, lineAfter.productTitle)
        assertEquals(alternative.url, lineAfter.productUrl)
        assertEquals(alternative.price, lineAfter.price, 1e-9)
        assertEquals(lineBefore.needAmount, lineAfter.needAmount, 1e-9)
        assertEquals(Math.ceil(lineAfter.needAmount / alternative.packSize - 1e-9).toInt().coerceAtLeast(1), lineAfter.packs)
        assertEquals(roundMoney(lineAfter.packs * alternative.price), lineAfter.lineTotal, 0.01)
        assertEquals(roundMoney(cartBefore.total - lineBefore.lineTotal + lineAfter.lineTotal), cartAfter.total, 0.02)
        // the original catalog is untouched
        assertEquals(current.productId, catalog.product("milk").productId)
        assertNotEquals(alternative.productId, catalog.product("milk").productId)

        // default option restores the best product
        val restored = updated.selectProduct("milk", options[0].productId)
        assertEquals(options[0].productId, restored.product("milk").productId)
        assertEquals(catalog.product("milk").price, restored.product("milk").price, 1e-9)
    }

    @Test
    fun legacyCatalogWithoutAlternativesStillWorks() {
        val legacy = CatalogLoader.parse(
            text("departments.json"), text("ingredients.json"),
            text("products.json"), text("recipes.json"), text("magnet_meta.json"), null,
        )
        assertTrue(legacy.alternatives.isEmpty())
        assertEquals(listOf(legacy.product("milk")), legacy.optionsFor("milk"))
        assertSame(legacy, legacy.selectProduct("milk", "123"))
    }
}
