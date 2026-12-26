package ru.moemenyu.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.moemenyu.app.R
import ru.moemenyu.app.data.Diet
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.Recipe
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.Tabs
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.EmptyState
import ru.moemenyu.app.ui.components.Pill
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SoftCard
import ru.moemenyu.app.ui.dishWord

@Composable
fun FavoritesScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val profile = vm.profile
    val recipes = vm.catalogData.recipes.filter { it.id in vm.favorites }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                title = "Избранное",
                subtitle = "Рецепты, которые вы отметили сердечком",
            )
        }
        item {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                color = colors.secondaryContainer.copy(alpha = 0.45f),
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Чаще выбирать из любимых", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Учитывать избранное при подборе меню",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = profile?.favorFavorites == true,
                        onCheckedChange = vm::setFavorFavorites,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onPrimary,
                            checkedTrackColor = colors.primary,
                        ),
                    )
                }
            }
        }
        if (recipes.isEmpty()) {
            item {
                EmptyState(
                    emoji = "❤️",
                    title = "Пока пусто",
                    text = "Нажмите на сердечко у любого блюда в меню или на странице рецепта — оно появится здесь. Генератор чаще выбирает любимые блюда, когда включён переключатель выше.",
                    actionText = "Открыть меню",
                    onAction = { vm.switchTab(Tabs.MENU) },
                )
            }
        } else {
            item {
                Text(
                    "${recipes.size} ${dishWord(recipes.size)} в избранном",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                )
            }
            items(recipes.size, key = { recipes[it].id }) { index ->
                val recipe = recipes[index]
                FavoriteRecipeCard(
                    recipe = recipe,
                    onOpen = { vm.openRecipe(recipe.id) },
                    onToggle = { vm.toggleFavorite(recipe.id) },
                )
            }
        }
    }
}

@Composable
private fun FavoriteRecipeCard(recipe: Recipe, onOpen: () -> Unit, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiTile(recipe.emoji, size = 56.dp, emojiSize = 28, background = colors.primaryContainer.copy(alpha = 0.55f))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    recipe.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "⏱ ${recipe.timeMin} мин · ${recipe.kbju.kcal} ккал · ≈ ${Fmt.money(recipe.costPerServing)}/порция",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    recipe.mealTypes.take(2).forEach { meal ->
                        Pill(
                            text = MealTypes.label(meal),
                            container = colors.surfaceContainer,
                            content = colors.onSurfaceVariant,
                        )
                    }
                    val dietLabel = recipe.diet.firstOrNull { it != "homemade" && it != "vegetarian" && it != "lean" }
                        ?: recipe.diet.firstOrNull { it != "homemade" }
                    if (dietLabel != null) {
                        Pill(
                            text = "🌿 ${Diet.title(dietLabel)}",
                            container = colors.tertiaryContainer.copy(alpha = 0.7f),
                            content = colors.onTertiaryContainer,
                        )
                    }
                }
            }
            IconButton(onClick = onToggle, modifier = Modifier.size(40.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_heart_filled),
                    contentDescription = "Убрать из избранного",
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
