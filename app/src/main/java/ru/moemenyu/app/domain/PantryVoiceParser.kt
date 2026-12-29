package ru.moemenyu.app.domain

/** Result of parsing a spoken pantry phrase: products to mark / unmark in "Есть дома". */
data class PantryVoiceResult(
    val rawText: String,
    val add: Set<String>,
    val remove: Set<String>,
) {
    val isEmpty: Boolean get() = add.isEmpty() && remove.isEmpty()
}

/**
 * Turns a Russian ASR phrase like "дома есть яйца, молоко и гречка" into pantry ingredient ids.
 * Pure Kotlin, no Android dependencies — fully covered by JVM tests.
 */
object PantryVoiceParser {
    private data class Entry(
        val id: String,
        val phrases: List<String> = emptyList(),
        val stems: List<String> = emptyList(),
    )

    private val entries: List<Entry> = listOf(
        Entry("eggs", stems = listOf("яйц", "яичк", "яйк")),
        Entry("milk", stems = listOf("молок", "молочк")),
        Entry("butter", phrases = listOf("сливочное масло", "масло сливочное"), stems = listOf("масл")),
        Entry("cheese", stems = listOf("сыр")),
        Entry("sour_cream", stems = listOf("сметан")),
        Entry("cottage_cheese", stems = listOf("творог", "творож")),
        Entry("yogurt", stems = listOf("йогурт")),
        Entry(
            "chicken_fillet",
            phrases = listOf("куриное филе", "куриная грудка", "куриной грудки", "филе курицы", "грудка курицы", "куриное мясо"),
            stems = listOf("филе", "грудк", "куриц", "курин"),
        ),
        Entry(
            "chicken_thigh",
            phrases = listOf("куриные бедра", "куриное бедро", "куриные голени", "куриные окорочка", "окорочка куриные", "бедро курицы"),
            stems = listOf("бедр", "голен", "окорочк"),
        ),
        Entry("minced_meat", phrases = listOf("мясной фарш", "фарш мясной"), stems = listOf("фарш")),
        Entry("sausages", stems = listOf("сосиск")),
        Entry("ham", stems = listOf("ветчин", "бекон")),
        Entry("potato", stems = listOf("картош", "картофел")),
        Entry("onion", stems = listOf("лук", "луков")),
        Entry("carrot", stems = listOf("морков", "моркв")),
        Entry("tomato", stems = listOf("помидор", "томат")),
        Entry("cucumber", stems = listOf("огурц", "огурчик")),
        Entry("cabbage", stems = listOf("капуст")),
        Entry("zucchini", stems = listOf("кабач")),
        Entry(
            "bell_pepper",
            phrases = listOf("болгарский перец", "перец болгарский", "сладкий перец", "перец сладкий"),
            stems = listOf("болгарск"),
        ),
        Entry("mushrooms", stems = listOf("гриб", "шампиньон", "опят")),
        Entry("garlic", stems = listOf("чеснок", "чесноч")),
        Entry(
            "greens",
            phrases = listOf("зеленый лук", "лук зеленый", "свежая зелень"),
            stems = listOf("зелен", "зелень", "укроп", "петрушк", "базилик"),
        ),
        Entry("rice", stems = listOf("рис")),
        Entry("buckwheat", stems = listOf("гречк", "греча", "гречнев")),
        Entry("oatmeal", phrases = listOf("овсяные хлопья", "овсяная каша"), stems = listOf("овсянк", "овсян", "геркулес", "хлопь")),
        Entry("pasta", stems = listOf("макарон", "паст", "спагетт", "вермишел")),
        Entry("flour", stems = listOf("мук")),
        Entry("sugar", stems = listOf("сахар")),
        Entry("salt", stems = listOf("соль", "соли", "сол")),
        Entry(
            "black_pepper",
            phrases = listOf("черный перец", "перец черный", "молотый перец", "перец молотый"),
            stems = listOf("перец", "перч", "перц"),
        ),
        Entry(
            "veg_oil",
            phrases = listOf("растительное масло", "масло растительное", "подсолнечное масло", "масло подсолнечное", "оливковое масло", "масло оливковое"),
            stems = listOf("растительн", "подсолнечн", "оливков"),
        ),
        Entry(
            "tomato_paste",
            phrases = listOf("томатная паста", "паста томатная", "томат паста"),
            stems = listOf("томатн"),
        ),
        Entry(
            "canned_tomatoes",
            phrases = listOf("томаты в собственном соку", "консервированные томаты", "банка томатов", "томаты консервированные"),
            stems = listOf("консервированн"),
        ),
        Entry("honey", stems = listOf("мед", "медов")),
        Entry("walnuts", phrases = listOf("грецкие орехи", "грецкий орех", "орехи грецкие"), stems = listOf("орех", "грецк")),
        Entry("beans_canned", phrases = listOf("консервированная фасоль", "фасоль консервированная"), stems = listOf("фасол", "фасоль")),
        Entry("lentils", stems = listOf("чечевиц")),
        Entry("bread_sliced", phrases = listOf("хлеб в нарезке", "нарезной хлеб", "белый хлеб"), stems = listOf("хлеб", "батон")),
        Entry("lavash", stems = listOf("лаваш")),
        Entry(
            "frozen_veg",
            phrases = listOf("замороженные овощи", "овощи замороженные", "овощная смесь", "замороженная овощная смесь"),
            stems = listOf("овощн"),
        ),
        Entry(
            "frozen_berries",
            phrases = listOf("замороженные ягоды", "ягоды замороженные", "замороженная ягода"),
            stems = listOf("ягод"),
        ),
        Entry("banana", stems = listOf("банан")),
        Entry("apple", stems = listOf("яблок", "яблоч")),
    )

    private val removePrefixes = listOf(
        "убери", "убрат", "удали", "удал", "нет", "законч", "кончил", "вычерк", "сотри", "минус",
    )

    fun parse(rawText: String): PantryVoiceResult {
        val tokens = normalize(rawText).split(' ').filter { it.isNotEmpty() }
        val used = BooleanArray(tokens.size)
        val found = LinkedHashSet<String>()

        // 1) Multi-word phrases first (longest first): "растительное масло", "зеленый лук", etc.
        val phrases = entries.flatMap { e -> e.phrases.map { e.id to it } }
            .map { (id, phrase) -> id to phrase.split(' ').filter { it.isNotEmpty() } }
            .filter { it.second.size >= 2 }
            .sortedByDescending { it.second.size }
        for ((id, phrase) in phrases) {
            var i = 0
            while (i + phrase.size <= tokens.size) {
                var matches = true
                for (j in phrase.indices) {
                    if (used[i + j] || tokens[i + j] != phrase[j]) {
                        matches = false
                        break
                    }
                }
                if (matches) {
                    for (j in phrase.indices) used[i + j] = true
                    found.add(id)
                    i += phrase.size
                } else {
                    i++
                }
            }
        }

        // 2) Single tokens by stem prefix.
        for (idx in tokens.indices) {
            if (used[idx]) continue
            val token = tokens[idx]
            if (token.length < 3) continue
            for (entry in entries) {
                val hit = entry.stems.any { stem -> token.startsWith(stem) }
                if (hit) {
                    found.add(entry.id)
                    used[idx] = true
                    break
                }
            }
        }

        val removeIntent = tokens.any { token -> removePrefixes.any { token.startsWith(it) } }
        return if (removeIntent) {
            PantryVoiceResult(rawText, emptySet(), found)
        } else {
            PantryVoiceResult(rawText, found, emptySet())
        }
    }

    private fun normalize(raw: String): String {
        val lower = raw.lowercase().replace('ё', 'е')
        val sb = StringBuilder(lower.length)
        for (ch in lower) {
            if (ch.isLetterOrDigit()) sb.append(ch) else sb.append(' ')
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }
}
