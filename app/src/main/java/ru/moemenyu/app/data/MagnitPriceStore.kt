package ru.moemenyu.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Persists the last live price snapshot fetched from magnit.ru (so it works offline afterwards). */
class MagnitPriceStore(context: Context) {
    private val file = File(context.filesDir, "magnit_prices.json")

    fun load(): Pair<MagnetMeta, List<Product>>? {
        return runCatching {
            if (!file.exists()) return null
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val arr = root.optJSONArray("products") ?: return null
            val products = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                Product(
                    ingredientId = o.getString("ingredientId"),
                    title = o.getString("title"),
                    packSize = o.getDouble("packSize"),
                    packLabel = o.optString("packLabel", ""),
                    unit = o.getString("unit"),
                    price = o.getDouble("price"),
                    oldPrice = if (o.isNull("oldPrice")) null else o.getDouble("oldPrice"),
                    discountPercent = o.optInt("discountPercent", 0),
                    url = o.optString("url", ""),
                )
            }
            if (products.isEmpty()) return null
            val meta = MagnetMeta(
                storeCode = root.optString("storeCode", ""),
                storeVersion = root.optString("storeVersion", ""),
                source = root.optString("source", "magnit.ru"),
                fetchedAt = root.optLong("fetchedAt", 0L),
                productsCount = root.optInt("productsCount", products.size),
                totalCount = root.optInt("totalCount", products.size),
                live = true,
            )
            meta to products
        }.getOrNull()
    }

    fun save(meta: MagnetMeta, products: List<Product>) {
        runCatching {
            val root = JSONObject()
            root.put("storeCode", meta.storeCode)
            root.put("storeVersion", meta.storeVersion)
            root.put("source", meta.source)
            root.put("fetchedAt", meta.fetchedAt)
            root.put("productsCount", meta.productsCount)
            root.put("totalCount", meta.totalCount)
            val arr = JSONArray()
            products.forEach { p ->
                val o = JSONObject()
                o.put("ingredientId", p.ingredientId)
                o.put("title", p.title)
                o.put("packSize", p.packSize)
                o.put("packLabel", p.packLabel)
                o.put("unit", p.unit)
                o.put("price", p.price)
                if (p.oldPrice != null) o.put("oldPrice", p.oldPrice) else o.put("oldPrice", JSONObject.NULL)
                o.put("discountPercent", p.discountPercent)
                o.put("url", p.url)
                arr.put(o)
            }
            root.put("products", arr)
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
}
