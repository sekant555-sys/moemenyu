package ru.moemenyu.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.moemenyu.app.data.Ingredient
import kotlin.math.roundToInt

fun stockDisplayName(ingredient: Ingredient): String =
    ingredient.name
        .replace(Regex("\\s*\\(домашн[а-яё]+\\)", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+домашн[а-яё]+$", RegexOption.IGNORE_CASE), "")

/** Short, human-friendly labels for the "already at home" chips and cart card. */
fun pantryLabel(ingredient: Ingredient): String = when (ingredient.id) {
    "eggs" -> "Яйца"
    "milk" -> "Молоко"
    "butter" -> "Сливочное масло"
    "cheese" -> "Сыр"
    "sour_cream" -> "Сметана"
    "cottage_cheese" -> "Творог"
    "yogurt" -> "Йогурт"
    "chicken_fillet" -> "Куриное филе"
    "chicken_thigh" -> "Куриные бёдра"
    "minced_meat" -> "Фарш"
    "sausages" -> "Сосиски"
    "ham" -> "Ветчина"
    "potato" -> "Картофель"
    "onion" -> "Лук"
    "carrot" -> "Морковь"
    "tomato" -> "Помидоры"
    "cucumber" -> "Огурцы"
    "cabbage" -> "Капуста"
    "zucchini" -> "Кабачки"
    "bell_pepper" -> "Болгарский перец"
    "mushrooms" -> "Грибы"
    "garlic" -> "Чеснок"
    "greens" -> "Зелень"
    "rice" -> "Рис"
    "buckwheat" -> "Гречка"
    "oatmeal" -> "Овсянка"
    "pasta" -> "Макароны"
    "flour" -> "Мука"
    "sugar" -> "Сахар"
    "salt" -> "Соль"
    "black_pepper" -> "Перец чёрный"
    "veg_oil" -> "Растительное масло"
    "tomato_paste" -> "Томатная паста"
    "canned_tomatoes" -> "Томаты резаные"
    "honey" -> "Мёд"
    "walnuts" -> "Грецкие орехи"
    "beans_canned" -> "Фасоль консерв."
    "lentils" -> "Чечевица"
    "bread_sliced" -> "Хлеб белый"
    "lavash" -> "Лаваш"
    "frozen_veg" -> "Овощная смесь"
    "frozen_berries" -> "Замороженные ягоды"
    "banana" -> "Бананы"
    "apple" -> "Яблоки"
    else -> ingredient.name
}

/** Rows of homemade stock items with a "count of jars/portions" stepper. */
@Composable
fun HomemadeStockRows(
    ingredients: List<Ingredient>,
    stock: Map<String, Double>,
    onChange: (Ingredient, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        ingredients.forEachIndexed { index, ingredient ->
            val step = ingredient.stockStep.coerceAtLeast(1.0)
            val count = ((stock[ingredient.id] ?: 0.0) / step).roundToInt()
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EmojiTile(
                    emoji = ingredient.emoji,
                    size = 44.dp,
                    emojiSize = 22,
                    background = if (count > 0) colors.tertiaryContainer else colors.surfaceContainer,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stockDisplayName(ingredient), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (count > 0) "Есть: $count × ${ingredient.stockLabel}" else "Нет в запасах",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (count > 0) colors.tertiary else colors.onSurfaceVariant,
                    )
                }
                CounterStepper(
                    value = count,
                    onChange = { onChange(ingredient, it) },
                    min = 0,
                    max = 20,
                    contentDescriptionPrefix = stockDisplayName(ingredient),
                )
            }
            if (index != ingredients.lastIndex) {
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            }
        }
    }
}
