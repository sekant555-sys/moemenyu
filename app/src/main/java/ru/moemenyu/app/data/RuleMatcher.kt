package ru.moemenyu.app.data

import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln

/** One product found by the magnit.ru search API (price is in kopecks, as the API returns it). */
data class MagnitItem(
    val name: String,
    val priceKopecks: Int,
    val oldPriceKopecks: Int?,
    val discountPercent: Int,
    val weighted: Boolean,
    val shelfWeight: Double?,
    val shelfLabel: String?,
    val id: String = "",
    val seoCode: String = "",
)

data class PickedProduct(
    val title: String,
    val packSize: Double,
    val packLabel: String,
    val price: Double,
    val oldPrice: Double?,
    val discountPercent: Int,
    val productId: String = "",
    val url: String = "",
)

/**
 * Pure matching logic shared by the build-time fetcher and the in-app live refresh:
 * applies tools/magnit_rules.json to real magnit.ru search results.
 */
object RuleMatcher {

    data class Rule(
        val queries: List<String>,
        /** Broad queries used only to collect alternatives (e.g. "молоко" for milk). */
        val altQueries: List<String> = emptyList(),
        val altLimit: Int = 24,
        val maxAlternatives: Int = 12,
        val requireGroups: List<List<String>> = emptyList(),
        val forbid: List<String> = emptyList(),
        val targetPack: Double? = null,
        val packSizeOverride: Double? = null,
        val packLabelOverride: String? = null,
    )

    private val MULTI_RE = Regex("(\\d+)\\s*(?:шт|пак[а-я]*|уп[а-я]*)?\\s*[*xх]\\s*(\\d+(?:[.,]\\d+)?)\\s*(кг|г|гр|мл|л)")
    private val PACK_RE = Regex("(\\d+(?:[.,]\\d+)?)\\s*(кг|г|гр|мл|л)(?![а-яa-z])")
    private val COUNT_RE = Regex("(\\d+)\\s*шт")

    fun norm(text: String): String =
        text.lowercase(Locale.ROOT).replace('ё', 'е').replace(',', '.').replace(Regex("\\s+"), " ").trim()

    private fun toBase(value: Double, unit: String): Double = when (unit) {
        "кг", "л" -> value * 1000.0
        else -> value
    }

    /** Pack size in the ingredient's base unit (g / ml / pcs), parsed from the real product name. */
    fun parsePack(name: String, unit: String, weighted: Boolean, shelfWeight: Double?): Double? {
        if (weighted) {
            if (unit == "pcs") return null
            return shelfWeight?.takeIf { it > 0.0 }
        }
        val text = norm(name)
        if (unit == "pcs") {
            val match = COUNT_RE.find(text) ?: return null
            return match.groupValues[1].toDoubleOrNull()
        }
        val multi = MULTI_RE.find(text)
        if (multi != null) {
            val count = multi.groupValues[1].toDoubleOrNull() ?: return null
            val amount = multi.groupValues[2].toDoubleOrNull() ?: return null
            return (toBase(amount, multi.groupValues[3]) * count).takeIf { it > 0.0 }
        }
        val last = PACK_RE.findAll(text).lastOrNull() ?: return null
        val amount = last.groupValues[1].toDoubleOrNull() ?: return null
        return toBase(amount, last.groupValues[2]).takeIf { it > 0.0 }
    }

    fun defaultPackLabel(pack: Double, unit: String, weighted: Boolean, shelfLabel: String?): String = when {
        weighted -> "весовой, " + (shelfLabel?.takeIf { it.isNotBlank() } ?: Fmt.quantity(pack, unit))
        unit == "pcs" -> "${Math.round(pack)} шт"
        else -> "упаковка " + Fmt.quantity(pack, unit)
    }

    /** Canonical product page on magnit.ru: /product/<id>-<seoCode> (redirects from /product/<id>). */
    fun productPageUrl(item: MagnitItem): String {
        val id = item.id.trim()
        if (id.isEmpty() || !id.all { it.isDigit() }) return ""
        val seo = item.seoCode.trim()
        if (seo.isEmpty()) return "https://magnit.ru/product/$id"
        val encoded = java.net.URLEncoder.encode(seo, "UTF-8").replace("+", "%20")
        return "https://magnit.ru/product/$id-$encoded"
    }

    fun offerFromItem(ingredient: Ingredient, rule: Rule, item: MagnitItem): PickedProduct? {
        val name = item.name.trim()
        if (name.isEmpty()) return null
        val normalized = norm(name)
        for (group in rule.requireGroups) {
            if (group.none { norm(it) in normalized }) return null
        }
        for (bad in rule.forbid) {
            if (norm(bad) in normalized) return null
        }
        if (item.priceKopecks <= 0) return null
        if (item.weighted && ingredient.unit == "pcs") return null
        val pack = rule.packSizeOverride
            ?: parsePack(name, ingredient.unit, item.weighted, item.shelfWeight)
            ?: return null
        if (pack <= 0.0) return null

        val price = roundMoney(item.priceKopecks / 100.0)
        var oldPrice: Double? = null
        var discount = 0
        val oldKop = item.oldPriceKopecks
        if (oldKop != null && oldKop > item.priceKopecks) {
            val percent = if (item.discountPercent > 0) item.discountPercent
            else Math.round((1.0 - item.priceKopecks.toDouble() / oldKop) * 100).toInt()
            if (percent > 0) {
                oldPrice = roundMoney(oldKop / 100.0)
                discount = percent
            }
        }
        val label = rule.packLabelOverride
            ?: defaultPackLabel(pack, ingredient.unit, item.weighted, item.shelfLabel)
        return PickedProduct(
            title = name,
            packSize = pack,
            packLabel = label,
            price = price,
            oldPrice = oldPrice,
            discountPercent = discount,
            productId = item.id.trim(),
            url = productPageUrl(item),
        )
    }

    /**
     * Chooses the cheapest product among candidates whose pack size is comparable
     * (within ~22%) to the closest matching pack. Mirrors tools/fetch_magnit.py.
     */
    fun pickOffer(ingredient: Ingredient, rule: Rule, items: List<MagnitItem>): PickedProduct? =
        pickOffers(ingredient, rule, items, 1).firstOrNull()

    /**
     * Returns the default product first (same choice as [pickOffer]), followed by all other
     * matching products sorted by pack closeness and price (up to [limit]).
     */
    fun pickOffers(
        ingredient: Ingredient,
        rule: Rule,
        items: List<MagnitItem>,
        limit: Int = rule.maxAlternatives,
    ): List<PickedProduct> {
        if (items.isEmpty()) return emptyList()
        val target = rule.targetPack ?: 1000.0
        data class Candidate(val offer: PickedProduct, val dist: Double, val order: Int)
        val candidates = ArrayList<Candidate>(items.size)
        items.forEachIndexed { index, item ->
            val offer = offerFromItem(ingredient, rule, item) ?: return@forEachIndexed
            candidates.add(Candidate(offer, abs(ln(offer.packSize / target)), index))
        }
        if (candidates.isEmpty()) return emptyList()
        val bestDist = candidates.minOf { it.dist }
        val default = candidates
            .filter { it.dist <= bestDist + 0.2 + 1e-9 }
            .sortedWith(compareBy<Candidate> { it.offer.price }.thenBy { it.order })
            .first()
        val rest = candidates
            .filter { it !== default }
            .sortedWith(compareBy<Candidate> { it.dist }.thenBy { it.offer.price }.thenBy { it.order })
        return (listOf(default) + rest).take(limit.coerceAtLeast(1)).map { it.offer }
    }

    private fun offerKey(offer: PickedProduct): String =
        offer.productId.ifBlank { offer.title + "|" + offer.price }

    /**
     * Combines offers collected from the main query and the broad alternatives queries:
     * keeps [default] first and sorts all other unique offers by pack closeness and price.
     * Mirrors the ordering in tools/fetch_magnit.py.
     */
    fun orderOffers(
        rule: Rule,
        offers: List<PickedProduct>,
        default: PickedProduct,
        limit: Int = rule.maxAlternatives,
    ): List<PickedProduct> {
        val target = rule.targetPack ?: 1000.0
        val unique = LinkedHashMap<String, PickedProduct>()
        unique[offerKey(default)] = default
        for (offer in offers) unique.putIfAbsent(offerKey(offer), offer)
        val rest = unique.values
            .filter { it !== default }
            .sortedWith(compareBy<PickedProduct> { abs(ln(it.packSize / target)) }.thenBy { it.price })
        return (listOf(default) + rest).take(limit.coerceAtLeast(1))
    }

    fun toProduct(ingredient: Ingredient, offer: PickedProduct): Product = Product(
        ingredientId = ingredient.id,
        productId = offer.productId,
        title = offer.title,
        packSize = offer.packSize,
        packLabel = offer.packLabel,
        unit = ingredient.unit,
        price = offer.price,
        oldPrice = offer.oldPrice,
        discountPercent = offer.discountPercent,
        url = offer.url,
    )

    /** Parses one item of /webgate/v2/goods/search response. */
    fun parseItem(json: JSONObject): MagnitItem {
        val promotion = json.optJSONObject("promotion")
        val weighted = json.optJSONObject("weighted")
        val shelfWeight = weighted?.optDouble("shelfWeight", Double.NaN)?.takeIf { !it.isNaN() && it > 0.0 }
        val shelfLabel = weighted?.optString("shelfLabel", "")?.takeIf { it.isNotBlank() }
        val price = Math.round(json.optDouble("price", 0.0)).toInt()
        val oldPrice = if (promotion != null && !promotion.isNull("oldPrice")) {
            Math.round(promotion.optDouble("oldPrice", 0.0)).toInt().takeIf { it > 0 }
        } else null
        return MagnitItem(
            name = json.optString("name", ""),
            priceKopecks = price,
            oldPriceKopecks = oldPrice,
            discountPercent = if (promotion != null && !promotion.isNull("discountPercent")) promotion.optInt("discountPercent", 0) else 0,
            weighted = weighted?.optBoolean("isWeighted", false) == true,
            shelfWeight = shelfWeight,
            shelfLabel = shelfLabel,
            id = json.optString("id", "").ifBlank { json.optString("productId", "") },
            seoCode = json.optString("seoCode", ""),
        )
    }
}
