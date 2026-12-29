package ru.moemenyu.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.moemenyu.app.data.Pantry
import ru.moemenyu.app.domain.PantryVoiceParser

class PantryVoiceParserTest {

    @Test
    fun parsesAddPhraseFromRecognizedSpeech() {
        val result = PantryVoiceParser.parse("Дома есть яйца, молоко и гречка.")
        assertEquals(setOf("eggs", "milk", "buckwheat"), result.add)
        assertTrue(result.remove.isEmpty())
    }

    @Test
    fun parsesRemovePhrase() {
        val result = PantryVoiceParser.parse("Убери молоко и яйца")
        assertEquals(setOf("milk", "eggs"), result.remove)
        assertTrue(result.add.isEmpty())
        val noResult = PantryVoiceParser.parse("У меня нет соли и черного перца")
        assertEquals(setOf("salt", "black_pepper"), noResult.remove)
    }

    @Test
    fun longerPhrasesWinOverGenericWords() {
        // "растительное масло" must not be counted as butter because of the word "масло".
        val oils = PantryVoiceParser.parse("Дома есть сливочное масло и растительное масло")
        assertEquals(setOf("butter", "veg_oil"), oils.add)

        val vegOnly = PantryVoiceParser.parse("подсолнечное масло")
        assertEquals(setOf("veg_oil"), vegOnly.add)

        val greens = PantryVoiceParser.parse("зеленый лук и лук")
        assertEquals(setOf("greens", "onion"), greens.add)

        val pepper = PantryVoiceParser.parse("болгарский перец и черный перец")
        assertEquals(setOf("bell_pepper", "black_pepper"), pepper.add)

        val tomato = PantryVoiceParser.parse("томатная паста и помидоры")
        assertEquals(setOf("tomato_paste", "tomato"), tomato.add)
    }

    @Test
    fun matchesInflectedAndColloquialForms() {
        val result = PantryVoiceParser.parse(
            "добавь картошку, морковку, куриное филе, куриные бедра, сметану, творог, сыр, макароны"
        )
        assertEquals(
            setOf("potato", "carrot", "chicken_fillet", "chicken_thigh", "sour_cream", "cottage_cheese", "cheese", "pasta"),
            result.add,
        )
    }

    @Test
    fun parsesAllPantryCategories() {
        val phrase = "яйца молоко сыр йогурт фарш сосиски ветчина капуста кабачки шампиньоны чеснок зелень рис " +
            "овсянка мука сахар соль подсолнечное масло томатная паста помидоры томаты консервированные мед грецкие орехи " +
            "фасоль чечевица хлеб лаваш замороженные овощи замороженные ягоды бананы яблоки"
        val result = PantryVoiceParser.parse(phrase)
        val expected = setOf(
            "eggs", "milk", "cheese", "yogurt", "minced_meat", "sausages", "ham", "cabbage", "zucchini",
            "mushrooms", "garlic", "greens", "rice", "oatmeal", "flour", "sugar", "salt", "veg_oil",
            "tomato_paste", "tomato", "canned_tomatoes", "honey", "walnuts", "beans_canned", "lentils",
            "bread_sliced", "lavash", "frozen_veg", "frozen_berries", "banana", "apple",
        )
        assertEquals(expected, result.add)
        // Every parsed id must exist in the real pantry list.
        assertTrue(Pantry.ids.containsAll(result.add))
    }

    @Test
    fun emptyOrUnrelatedSpeechProducesEmptyResult() {
        assertTrue(PantryVoiceParser.parse("").isEmpty)
        assertTrue(PantryVoiceParser.parse("привет как дела").isEmpty)
        val result = PantryVoiceParser.parse("дома есть картошка")
        assertEquals(setOf("potato"), result.add)
    }
}
