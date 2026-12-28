package ru.moemenyu.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Persists the last live price snapshot fetched from magnit.ru, including all product
 * alternatives per ingredient, so switching products and offline work keep using real data.
 */
class MagnitPriceStore(context: Context) {
    private val file = File(context.filesDir, "magnit_prices.json")

    data class Snapshot(
        val meta: MagnetMeta,
        val defaults: List<Product>,
        val alternatives: Map<String, List<Product>>,
    )

    fun load(): Snapshot? {
        return runCatching {
            if (!file.exists()) return null
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val altRoot = root.optJSONObject("alternatives") ?: return null
            val alternatives = LinkedHashMap<String, List<Product>>()
            for (key in altRoot.keys()) {
                val arr = altRoot.optJSONArray(key) ?: continue
                val list = (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { runCatching { CatalogLoader.parseProduct(it) }.getOrNull() }
                }
                if (list.isNotEmpty()) alternatives[key] = list
            }
            if (alternatives.isEmpty()) return null
            val defaultsArr = root.optJSONArray("products") ?: JSONArray()
            val defaults = (0 until defaultsArr.length()).mapNotNull { i ->
                defaultsArr.optJSONObject(i)?.let { runCatching { CatalogLoader.parseProduct(it) }.getOrNull() }
            }
            val meta = MagnetMeta(
                storeCode = root.optString("storeCode", ""),
                storeVersion = root.optString("storeVersion", ""),
                source = root.optString("source", "magnit.ru"),
                fetchedAt = root.optLong("fetchedAt", 0L),
                productsCount = root.optInt("productsCount", alternatives.size),
                alternativesCount = root.optInt("alternativesCount", alternatives.values.sumOf { it.size }),
                totalCount = root.optInt("totalCount", defaults.size),
                live = true,
            )
            Snapshot(meta = meta, defaults = defaults, alternatives = alternatives)
        }.getOrNull()
    }

    fun save(meta: MagnetMeta, defaults: List<Product>, alternatives: Map<String, List<Product>>) {
        runCatching {
            val root = JSONObject()
            root.put("storeCode", meta.storeCode)
            root.put("storeVersion", meta.storeVersion)
            root.put("source", meta.source)
            root.put("fetchedAt", meta.fetchedAt)
            root.put("productsCount", meta.productsCount)
            root.put("alternativesCount", alternatives.values.sumOf { it.size })
            root.put("totalCount", defaults.size)
            val productsArr = JSONArray()
            defaults.forEach { productsArr.put(productToJson(it)) }
            root.put("products", productsArr)
            val altRoot = JSONObject()
            for ((ingredientId, list) in alternatives) {
                val arr = JSONArray()
                list.forEach { arr.put(productToJson(it)) }
                altRoot.put(ingredientId, arr)
            }
            root.put("alternatives", altRoot)
            val tmp = File(file.parentFile, "magnit_prices.json.tmp")
            tmp.writeText(root.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(root.toString(), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun clear() {
        runCatching { file.delete() }
    }

    private fun productToJson(p: Product): JSONObject = JSONObject().apply {
        put("ingredientId", p.ingredientId)
        put("productId", p.productId)
        put("title", p.title)
        put("packSize", p.packSize)
        put("packLabel", p.packLabel)
        put("unit", p.unit)
        put("price", p.price)
        if (p.oldPrice != null) put("oldPrice", p.oldPrice) else put("oldPrice", JSONObject.NULL)
        put("discountPercent", p.discountPercent)
        put("url", p.url)
    }
}
