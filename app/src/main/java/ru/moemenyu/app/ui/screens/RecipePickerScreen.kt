package ru.moemenyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.moemenyu.app.R
import ru.moemenyu.app.data.Cuisines
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PinnedMeals
import ru.moemenyu.app.data.Recipe
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.DAY_FULL
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SoftCard

@Composable
fun RecipePickerScreen(vm: AppViewModel, day: Int, mealType: String) {
    val colors = MaterialTheme.colorScheme
    vm.profile ?: return
    val all = vm.eligibleRecipesFor(mealType).sortedWith(
        compareByDescending<Recipe> { it.id in vm.favorites }.thenBy { it.title }
    )
    val favCount = all.count { it.id in vm.favorites }
    var onlyFavorites by remember { mutableStateOf(false) }
    val showFavorites = onlyFavorites && favCount > 0
    val recipes = if (showFavorites) all.filter { it.id in vm.favorites } else all
    val pinnedKey = PinnedMeals.key(day, mealType)
    val pinnedId = vm.pinnedMeals[pinnedKey]

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                title = "Закрепить блюдо",
                subtitle = "${DAY_FULL[day.coerceIn(0, 6)]} · ${MealTypes.label(mealType)}",
                onBack = { vm.back() },
            )
        }
        item {
            Text(
                "Выберите блюдо из избранного или каталога — оно останется на этом месте при «Другом меню».",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PickerTab(
                    text = "Избранное ($favCount)",
                    selected = showFavorites,
                    enabled = favCount > 0,
                    onClick = { onlyFavorites = true },
                )
                PickerTab(
                    text = "Все (${all.size})",
                    selected = !showFavorites,
                    enabled = true,
                    onClick = { onlyFavorites = false },
                )
            }
        }
        if (pinnedId != null) {
            val pinnedRecipe = vm.recipe(pinnedId)
            if (pinnedRecipe != null) {
                item {
                    SoftCard(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.primaryContainer.copy(alpha = 0.45f),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "📌 Закреплено: ${pinnedRecipe.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            TextButton(onClick = { vm.unpinMeal(day, mealType) }) {
                                Text("Открепить")
                            }
                        }
                    }
                }
            }
        }
        if (recipes.isEmpty()) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (showFavorites) "В избранном пока нет подходящих блюд для этого приёма пищи."
                        else "Для этого приёма пищи пока нет подходящих блюд. Проверьте настройки профиля.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(recipes.size, key = { recipes[it].id }) { index ->
                val recipe = recipes[index]
                PickRecipeRow(
                    recipe = recipe,
                    favorite = recipe.id in vm.favorites,
                    pinned = recipe.id == pinnedId,
                    onClick = {
                        if (vm.pinMeal(day, mealType, recipe.id)) vm.showMenuDay(day)
                    },
                    onToggleFavorite = { vm.toggleFavorite(recipe.id) },
                )
            }
        }
    }
}

@Composable
private fun PickerTab(text: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = if (selected) colors.primary else colors.surfaceContainerLowest,
        contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
        modifier = Modifier
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun PickRecipeRow(
    recipe: Recipe,
    favorite: Boolean,
    pinned: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        color = if (pinned) colors.primaryContainer.copy(alpha = 0.35f) else colors.surfaceContainerLowest,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiTile(
                emoji = recipe.emoji,
                size = 48.dp,
                emojiSize = 26,
                background = colors.primaryContainer.copy(alpha = 0.55f),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    recipe.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "⏱ ${recipe.timeMin} мин · ${recipe.kbju.kcal} ккал · ${Fmt.money(recipe.costPerServing)}/порция",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (recipe.cuisines.isNotEmpty()) {
                    Text(
                        recipe.cuisines.joinToString(" · ") { "${Cuisines.emoji(it)} ${Cuisines.title(it)}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (pinned) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "📌 закреплено",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                    )
                }
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
                Icon(
                    painter = painterResource(if (favorite) R.drawable.ic_heart_filled else R.drawable.ic_heart),
                    contentDescription = if (favorite) "Убрать из избранного" else "В избранное",
                    tint = if (favorite) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
