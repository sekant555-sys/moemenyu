package ru.moemenyu.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.CartLine
import ru.moemenyu.app.data.CartSection
import ru.moemenyu.app.data.Department
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.domain.ShoppingListShare

class ShoppingListShareTest {

    private val milkLine = CartLine(
        ingredientId = "milk",
        name = "Молоко",
        emoji = "🥛",
        productTitle = "Молоко Агрокомплекс пастеризованное 3.2% 900мл",
        packs = 2,
        packSize = 900.0,
        packLabel = "упаковка 900 мл",
        unit = "ml",
        needAmount = 1500.0,
        coveredByStock = 0.0,
        buyAmount = 1500.0,
        price = 82.99,
        oldPrice = 99.99,
        lineTotal = 165.98,
        lineOldTotal = 199.98,
        departmentId = "dairy",
        discountPercent = 17,
        productUrl = "https://magnit.ru/product/1",
    )

    private val breadLine = CartLine(
        ingredientId = "bread_sliced",
        name = "Хлеб",
        emoji = "🍞",
        productTitle = "Батон нарезной 350г",
        packs = 1,
        packSize = 350.0,
        packLabel = "упаковка 350 г",
        unit = "g",
        needAmount = 300.0,
        coveredByStock = 0.0,
        buyAmount = 300.0,
        price = 55.49,
        oldPrice = null,
        lineTotal = 55.49,
        lineOldTotal = 55.49,
        departmentId = "bakery",
        discountPercent = 0,
    )

    private val cart = Cart(
        lines = listOf(milkLine, breadLine),
        sections = listOf(
            CartSection(Department("dairy", "Молочная продукция", "🥛"), listOf(milkLine), 165.98),
            CartSection(Department("bakery", "Хлеб и выпечка", "🍞"), listOf(breadLine), 55.49),
        ),
        stockUsed = emptyList(),
        pantryUsed = emptyList(),
        total = 221.47,
        oldTotal = 255.47,
        savings = 34.0,
        portionsTotal = 14.0,
        budget = 7000,
    )

    private val profile = Profile(adults = 2, kids = 0, mealsPerDay = 2, budget = 7000)

    @Test
    fun markdownContainsSectionsTotalsAndCheckboxes() {
        val md = ShoppingListShare.toMarkdown(cart, checked = setOf("milk"), profile = profile)
        assertTrue(md.startsWith("Список покупок на неделю"))
        assertTrue(md.contains("Магнит · 2 взрослых · 2 приёма пищи в день"))
        assertFalse("no quote marks", md.contains("«") || md.contains("»") || md.contains("\""))
        assertFalse("no markdown markers", md.contains("*") || md.contains("#") || md.contains("["))
        assertTrue(md.contains("Куплено: 1 из 2 · Итого: 221,47 ₽ · Выгода: 34 ₽"))
        assertTrue(md.contains("🥛 Молочная продукция — 165,98 ₽"))
        assertTrue(md.contains("🍞 Хлеб и выпечка — 55,49 ₽"))
        assertTrue(
            md.contains(
                "☑ Молоко Агрокомплекс пастеризованное 3.2% 900мл — 2 × 900 мл (нужно 1,5 л) — " +
                    "82,99 ₽ × 2 = 165,98 ₽ (−17%, было 99,99 ₽, выгода 34 ₽)"
            )
        )
        assertTrue(
            md.contains("☐ Батон нарезной 350г — 350 г (нужно 300 г) — 55,49 ₽")
        )
        assertTrue(md.contains("Итого: 221,47 ₽ · выгода по акциям: 34 ₽"))
        assertTrue(md.contains("Бюджет: 7 000 ₽ · остаток 6 778,53 ₽"))
        assertFalse("no HTML", md.contains("<"))
        assertFalse("no personal data", md.contains("https://"))
    }

    @Test
    fun markdownHandlesOverBudgetAndNoPromo() {
        val over = cart.copy(total = 7500.0, savings = 0.0, budget = 7000)
        val md = ShoppingListShare.toMarkdown(over, checked = emptySet(), profile = profile)
        assertTrue(md.contains("Куплено: 0 из 2 · Итого: 7 500 ₽"))
        assertTrue(md.contains("☐ Молоко"))
        assertFalse(md.contains("выгода по акциям"))
        assertTrue(md.contains("Бюджет: 7 000 ₽ · перерасход 500 ₽"))
        assertFalse(md.contains("☑"))
        assertFalse("no markdown markers", md.contains("*") || md.contains("#") || md.contains("["))
    }

    @Test
    fun emptyCartStillProducesHeader() {
        val empty = Cart(emptyList(), emptyList(), emptyList(), emptyList(), 0.0, 0.0, 0.0, 0.0, 7000)
        val md = ShoppingListShare.toMarkdown(empty, checked = emptySet(), profile = profile)
        assertTrue(md.startsWith("Список покупок на неделю"))
        assertTrue(md.contains("Куплено: 0 из 0"))
        assertTrue(md.contains("Итого: 0 ₽"))
        assertFalse("no markdown markers", md.contains("*") || md.contains("#") || md.contains("["))
    }
}
