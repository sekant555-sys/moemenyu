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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.moemenyu.app.R
import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.CartLine
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PlannedSlot
import ru.moemenyu.app.data.Recipe
import ru.moemenyu.app.domain.TodayPlan
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.DAY_SHORT
import ru.moemenyu.app.ui.Tabs
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.EmptyState
import ru.moemenyu.app.ui.components.Pill
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SecondaryButton
import ru.moemenyu.app.ui.components.SoftCard
import ru.moemenyu.app.ui.productWord
import java.time.LocalDate

@Composable
fun TodayScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val profile = vm.profile ?: return
    val plan = vm.plan ?: return
    val cart = vm.cart ?: return
    val today = LocalDate.now()
    val todayIndex = TodayPlan.dayIndex(today)
    val slots = TodayPlan.slotsForDay(plan, todayIndex)
    val unchecked = TodayPlan.uncheckedLines(cart, vm.checked)
    val uncheckedTotal = cart.uncheckedTotal(vm.checked)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader(
                title = TodayPlan.todayHeading(today),
                subtitle = "${TodayPlan.formatDate(today)} · ${profile.peopleLabel}",
            )
        }
        if (slots.isEmpty()) {
            item {
                EmptyState(
                    emoji = "🍽️",
                    title = "На сегодня блюд нет",
                    text = "Загляните в меню на неделю или соберите другое меню.",
                )
            }
        }
        items(slots.size, key = { "${slots[it].day}-${slots[it].mealType}" }) { index ->
            val slot = slots[index]
            val recipe = vm.recipe(slot.recipeId) ?: return@items
            TodayMealCard(
                recipe = recipe,
                slot = slot,
                stepsDone = vm.cookingProgress[recipe.id]?.size ?: 0,
                hasStock = recipe.usesHomemade && recipe.ingredients.any { (profile.stock[it.ingredientId] ?: 0.0) > 0.0 },
                onOpen = { vm.openRecipe(recipe.id, slot.day, slot.mealType) },
                onCook = if (slot.isLeftover) null else ({ vm.openCooking(recipe.id) }),
            )
        }
        item {
            TodayShoppingCard(
                lines = unchecked,
                total = uncheckedTotal,
                onClick = { vm.switchTab(Tabs.CART) },
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SecondaryButton(
                    text = "Вся неделя",
                    onClick = { vm.openWeek(todayIndex) },
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    text = "Другое меню",
                    onClick = vm::regenerate,
                    modifier = Modifier.weight(1f),
                    iconRes = R.drawable.ic_refresh,
                )
            }
        }
        item {
            Text(
                "Блюда выбираются на день недели из меню на неделю. Цены и акции — с magnit.ru; перед покупкой сверяйтесь с ценниками.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun TodayMealCard(
    recipe: Recipe,
    slot: PlannedSlot,
    stepsDone: Int,
    hasStock: Boolean,
    onOpen: () -> Unit,
    onCook: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val heading = if (slot.isLeftover) {
        "${MealTypes.label(slot.mealType).uppercase()} · ВПРОК, ГОТОВИЛИ В ${DAY_SHORT[slot.leftoverOfDay.coerceIn(0, 6)].uppercase()}"
    } else {
        MealTypes.label(slot.mealType).uppercase()
    }
    val totalSteps = recipe.steps.size

    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onOpen,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            EmojiTile(
                emoji = recipe.emoji,
                size = 58.dp,
                emojiSize = 30,
                background = colors.primaryContainer.copy(alpha = 0.55f),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    heading,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    recipe.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "⏱ ${recipe.timeMin} мин · ${recipe.kbju.kcal} ккал · ${Fmt.money(recipe.costPerServing)}/порция",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hasStock || stepsDone > 0) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (stepsDone > 0 && totalSteps > 0) {
                            Pill(
                                text = if (stepsDone >= totalSteps) "✅ готово" else "👨‍🍳 шаг $stepsDone из $totalSteps",
                                container = colors.primaryContainer.copy(alpha = 0.7f),
                                content = colors.onPrimaryContainer,
                            )
                        }
                        if (hasStock) {
                            Pill(
                                text = "🏠 есть заготовка",
                                container = colors.tertiaryContainer.copy(alpha = 0.7f),
                                content = colors.onTertiaryContainer,
                            )
                        }
                    }
                }
            }
        }
        if (onCook != null) {
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = if (stepsDone > 0) "Продолжить готовить" else "Готовить",
                onClick = onCook,
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp,
                iconRes = R.drawable.ic_timer,
            )
        }
    }
}

@Composable
private fun TodayShoppingCard(
    lines: List<CartLine>,
    total: Double,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiTile(
                emoji = if (lines.isEmpty()) "🎉" else "🛒",
                size = 48.dp,
                emojiSize = 26,
                background = colors.tertiaryContainer.copy(alpha = 0.6f),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (lines.isEmpty()) "Всё куплено" else "Осталось купить",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (lines.isEmpty()) "Список покупок закрыт"
                    else "${lines.size} ${productWord(lines.size)} · ${Fmt.money(total)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = "Открыть список покупок",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        if (lines.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            val preview = lines.take(3).joinToString(", ") { it.name.lowercase() }
            Text(
                preview + if (lines.size > 3) "…" else "",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
