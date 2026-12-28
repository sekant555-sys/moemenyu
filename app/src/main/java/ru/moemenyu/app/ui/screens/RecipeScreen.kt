@file:OptIn(ExperimentalLayoutApi::class)

package ru.moemenyu.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.moemenyu.app.R
import ru.moemenyu.app.data.Appliances
import ru.moemenyu.app.data.Cuisines
import ru.moemenyu.app.data.Diet
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.Ingredient
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PinnedMeals
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.data.Recipe
import ru.moemenyu.app.data.Tags
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.DAY_FULL
import ru.moemenyu.app.ui.DAY_WHEN
import ru.moemenyu.app.ui.components.CircleIconButton
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.Pill
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SecondaryButton
import ru.moemenyu.app.ui.components.SectionTitle
import ru.moemenyu.app.ui.components.SoftCard

@Composable
fun RecipeScreen(vm: AppViewModel, recipeId: String, day: Int?, mealType: String?) {
    val colors = MaterialTheme.colorScheme
    val recipe = vm.recipe(recipeId)
    if (recipe == null) {
        Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding().padding(20.dp)) {
            ScreenHeader(title = "Рецепт", onBack = { vm.back() })
            Text("Рецепт не найден", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 20.dp))
        }
        return
    }
    val profile = vm.profile
    val plan = vm.plan
    val slot = if (day != null && mealType != null) plan?.slot(day, mealType) else null
    val pinnedHere = day != null && mealType != null && PinnedMeals.key(day, mealType) in vm.pinnedMeals
    val displayServings = slot?.portions ?: recipe.servings.toDouble()
    val scale = displayServings / recipe.servings
    val favorite = recipe.id in vm.favorites
    val listState = rememberLazyListState()
    LaunchedEffect(recipeId) { listState.scrollToItem(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleIconButton(R.drawable.ic_back, "Назад", { vm.back() })
            Spacer(Modifier.weight(1f))
            CircleIconButton(
                iconRes = if (favorite) R.drawable.ic_heart_filled else R.drawable.ic_heart,
                contentDescription = if (favorite) "Убрать из избранного" else "В избранное",
                onClick = { vm.toggleFavorite(recipe.id) },
                container = if (favorite) colors.primaryContainer else colors.surfaceContainerLowest,
                tint = if (favorite) colors.primary else colors.onSurface,
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiTile(
                        emoji = recipe.emoji,
                        size = 84.dp,
                        emojiSize = 44,
                        background = colors.primaryContainer.copy(alpha = 0.6f),
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(recipe.title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(recipe.description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
            }
            item { RecipeChips(recipe, profile) }
            if (slot != null) {
                item {
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.primaryContainer.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = if (slot.isLeftover) {
                                "В меню: ${DAY_FULL[slot.day].lowercase()}, ${MealTypes.label(slot.mealType).lowercase()} · приготовлено впрок ${DAY_WHEN[slot.leftoverOfDay]}"
                            } else {
                                "В меню: ${DAY_FULL[slot.day]}, ${MealTypes.label(slot.mealType).lowercase()} · ${Fmt.portions(slot.portions)}" +
                                    if (pinnedHere) " · 📌 закреплено" else ""
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onPrimaryContainer,
                        )
                    }
                }
            }
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Text("На одну порцию", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NutritionCell("ккал", recipe.kbju.kcal.toString(), Modifier.weight(1f))
                        NutritionCell("белки", "${Fmt.decimal(recipe.kbju.protein, 1)} г", Modifier.weight(1f))
                        NutritionCell("жиры", "${Fmt.decimal(recipe.kbju.fat, 1)} г", Modifier.weight(1f))
                        NutritionCell("углеводы", "${Fmt.decimal(recipe.kbju.carbs, 1)} г", Modifier.weight(1f))
                    }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant.copy(alpha = 0.6f))
                    Text(
                        "≈ ${Fmt.money(recipe.costPerServing)} за порцию по ценам «Магнита»",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            item {
                SectionTitle(
                    text = "Ингредиенты",
                    trailing = { Text("на ${Fmt.portions(displayServings)}", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant) },
                )
            }
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
                    recipe.ingredients.forEachIndexed { index, ri ->
                        val ingredient = vm.ingredient(ri.ingredientId)
                        if (ingredient != null) {
                            IngredientRow(
                                ingredient = ingredient,
                                amount = ri.amount * scale,
                                hint = ingredientHint(ingredient, profile),
                            )
                            if (index != recipe.ingredients.lastIndex) {
                                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
                            }
                        }
                    }
                }
            }
            item { SectionTitle(text = "Как готовить") }
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    recipe.steps.forEachIndexed { index, step ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.primaryContainer,
                                contentColor = colors.onPrimaryContainer,
                                modifier = Modifier.size(28.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${index + 1}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(step, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            item {
                Text(
                    "Стоимость порции — по ценам magnit.ru пропорционально количеству продуктов. В списке покупок упаковки округляются вверх и делятся на все блюда недели.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        Surface(color = colors.background) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 6.dp, bottom = 10.dp)) {
                PrimaryButton(
                    text = "Готовить по шагам",
                    onClick = { vm.openCooking(recipeId) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                )
                if (slot != null) {
                    Spacer(Modifier.height(8.dp))
                    if (slot.isLeftover) {
                        Text(
                            "Это блюдо готовится впрок: ${DAY_WHEN[slot.leftoverOfDay]} вы приготовите его сразу на два дня.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryButton(
                                text = if (pinnedHere) "Открепить" else "Закрепить",
                                onClick = {
                                    if (pinnedHere) vm.unpinMeal(slot.day, slot.mealType)
                                    else vm.pinMeal(slot.day, slot.mealType, recipeId)
                                },
                                modifier = Modifier.weight(1f),
                                iconRes = R.drawable.ic_pin,
                                height = 48.dp,
                            )
                            SecondaryButton(
                                text = "Заменить",
                                onClick = { vm.swapFromRecipeScreen(slot.day, slot.mealType) },
                                modifier = Modifier.weight(1f),
                                iconRes = R.drawable.ic_swap,
                                height = 48.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun ingredientHint(ingredient: Ingredient, profile: Profile?): String? {
    if (profile == null) return null
    if (ingredient.id in profile.pantry) return "есть дома"
    if (ingredient.homemade) {
        val amount = profile.stock[ingredient.id] ?: 0.0
        if (amount > 0.0 && ingredient.stockStep > 0.0) {
            val count = Math.round(amount / ingredient.stockStep)
            return "заготовка: $count × ${ingredient.stockLabel}"
        }
    }
    return null
}

@Composable
private fun RecipeChips(recipe: Recipe, profile: Profile?) {
    val colors = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        InfoChip("⏱ ${recipe.timeMin} мин")
        recipe.cuisines.forEach { cuisine ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.primaryContainer.copy(alpha = 0.55f),
                contentColor = colors.onPrimaryContainer,
            ) {
                Text(
                    "${Cuisines.emoji(cuisine)} ${Cuisines.title(cuisine)}",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        if (recipe.appliances.isEmpty()) {
            InfoChip("🥗 без готовки")
        } else {
            recipe.appliances.take(3).forEach { appliance ->
                val option = Appliances.option(appliance)
                InfoChip("${option?.emoji.orEmpty()} ${option?.title ?: appliance}")
            }
            if (recipe.appliances.size > 3) InfoChip("+ ещё ${recipe.appliances.size - 3}")
        }
        recipe.tags.forEach { tag ->
            val label = Tags.label(tag) ?: return@forEach
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.secondaryContainer.copy(alpha = 0.65f),
                contentColor = colors.onSecondaryContainer,
            ) {
                Text(
                    "${Tags.emoji(tag)} $label",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
        val dietLabels = recipe.diet
            .filter { it != "homemade" }
            .filterNot { it == "vegetarian" && "vegan" in recipe.diet }
            .filterNot { it == "lean" && "vegan" in recipe.diet }
            .take(3)
        dietLabels.forEach { diet ->
            Pill(
                text = "${Diet.emoji(diet)} ${Diet.title(diet)}",
                container = colors.surfaceContainerLowest,
                content = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoChip(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceContainerLowest,
        border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.7f)),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun NutritionCell(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier, horizontalAlignment = Alignment.Start) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.onSurface, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun IngredientRow(ingredient: Ingredient, amount: Double, hint: String?) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(ingredient.emoji, fontSize = 19.sp, lineHeight = 24.sp, modifier = Modifier.width(30.dp))
        Column(Modifier.weight(1f)) {
            Text(ingredient.name, style = MaterialTheme.typography.bodyLarge)
            if (hint != null) {
                Text(hint, style = MaterialTheme.typography.labelSmall, color = colors.tertiary)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(Fmt.quantity(amount, ingredient.unit), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
    }
}
