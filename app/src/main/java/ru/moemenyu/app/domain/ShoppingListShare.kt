package ru.moemenyu.app.domain

import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.CartLine
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.Profile

/**
 * Builds a clean shareable text checklist of the shopping list.
 * Plain text (no Markdown markers, quotes or links) so messengers and notes show it nicely.
 */
object ShoppingListShare {

    fun toMarkdown(cart: Cart, checked: Set<String>, profile: Profile): String {
        val sb = StringBuilder()
        sb.appendLine("Список покупок на неделю")
        sb.appendLine()
        sb.appendLine("Магнит · ${profile.peopleLabel} · ${profile.mealsPerDay} ${mealWord(profile.mealsPerDay)} в день")
        val bought = cart.lines.count { it.ingredientId in checked }
        val savingsPart = if (cart.savings > 0.0) " · Выгода: ${Fmt.money(cart.savings)}" else ""
        sb.appendLine("Куплено: $bought из ${cart.lines.size} · Итого: ${Fmt.money(cart.total)}$savingsPart")

        for (section in cart.sections) {
            sb.appendLine()
            sb.appendLine("${section.department.emoji} ${section.department.title} — ${Fmt.money(section.total)}")
            for (line in section.lines) {
                sb.appendLine(lineText(line, line.ingredientId in checked))
            }
        }

        sb.appendLine()
        val totalSavings = if (cart.savings > 0.0) " · выгода по акциям: ${Fmt.money(cart.savings)}" else ""
        sb.appendLine("Итого: ${Fmt.money(cart.total)}$totalSavings")
        val budgetTail = if (cart.withinBudget) {
            "остаток ${Fmt.money(cart.budgetLeft)}"
        } else {
            "перерасход ${Fmt.money(-cart.budgetLeft)}"
        }
        sb.appendLine("Бюджет: ${Fmt.money(cart.budget.toDouble())} · $budgetTail")
        return sb.toString().trimEnd()
    }

    private fun lineText(line: CartLine, checked: Boolean): String {
        val box = if (checked) "☑" else "☐"
        val pack = if (line.packs > 1) {
            "${line.packs} × ${Fmt.quantity(line.packSize, line.unit)}"
        } else {
            Fmt.quantity(line.packSize, line.unit)
        }
        val need = Fmt.quantity(line.needAmount, line.unit)
        val price = if (line.packs > 1) {
            "${Fmt.money(line.price)} × ${line.packs} = ${Fmt.money(line.lineTotal)}"
        } else {
            Fmt.money(line.lineTotal)
        }
        val promo = if (line.hasPromo && line.oldPrice != null) {
            " (−${line.discountPercent}%, было ${Fmt.money(line.oldPrice)}, выгода ${Fmt.money(line.lineSavings)})"
        } else {
            ""
        }
        return "$box ${line.productTitle} — $pack (нужно $need) — $price$promo"
    }

    private fun mealWord(n: Int): String = when {
        n % 10 == 1 && n % 100 != 11 -> "приём пищи"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "приёма пищи"
        else -> "приёмов пищи"
    }
}
