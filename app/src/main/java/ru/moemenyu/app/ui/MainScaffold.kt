package ru.moemenyu.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.moemenyu.app.R
import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.data.PinnedMeals
import ru.moemenyu.app.data.PlannedSlot
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.data.Recipe
import ru.moemenyu.app.ui.components.BudgetBar
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.GradientSurface
import ru.moemenyu.app.ui.components.Pill
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SecondaryButton
import ru.moemenyu.app.ui.components.SoftCard
import ru.moemenyu.app.ui.screens.CartScreen
import ru.moemenyu.app.ui.screens.FavoritesScreen
import ru.moemenyu.app.ui.screens.IdeasScreen
import ru.moemenyu.app.ui.screens.ProfileScreen
import ru.moemenyu.app.ui.screens.TodayScreen
import kotlin.math.abs

val DAY_SHORT = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
val DAY_FULL = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
val DAY_WHEN = listOf("в понедельник", "во вторник", "в среду", "в четверг", "в пятницу", "в субботу", "в воскресенье")

fun dishWord(n: Int): String = when {
    n % 10 == 1 && n % 100 != 11 -> "блюдо"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "блюда"
    else -> "блюд"
}

fun productWord(n: Int): String = when {
    n % 10 == 1 && n % 100 != 11 -> "позиция"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "позиции"
    else -> "позиций"
}

fun mealWord(n: Int): String = when {
    n % 10 == 1 && n % 100 != 11 -> "приём"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "приёма"
    else -> "приёмов"
}

private data class TabItem(val label: String, val icon: Int)

private val TABS = listOf(
    TabItem("Сегодня", R.drawable.ic_home),
    TabItem("Покупки", R.drawable.ic_cart),
    TabItem("Избранное", R.drawable.ic_heart_filled),
    TabItem("Идеи", R.drawable.ic_ideas),
    TabItem("Профиль", R.drawable.ic_person),
)

@Composable
fun MainScaffold(vm: AppViewModel) {
    val currentTab = (vm.screen as? Screen.Main)?.tab ?: Tabs.TODAY
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 0.dp,
                ) {
                    TABS.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = currentTab == index,
                            onClick = { vm.switchTab(index) },
                            icon = {
                                val showBadge = index == Tabs.IDEAS && vm.unreadNotifications > 0
                                if (showBadge) {
                                    BadgedBox(
                                        badge = {
                                            Badge {
                                                Text(
                                                    if (vm.unreadNotifications > 99) "99+" else vm.unreadNotifications.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(painterResource(item.icon), contentDescription = item.label, modifier = Modifier.size(24.dp))
                                    }
                                } else {
                                    Icon(painterResource(item.icon), contentDescription = item.label, modifier = Modifier.size(24.dp))
                                }
                            },
                            label = { Text(item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (currentTab) {
                Tabs.TODAY -> TodayScreen(vm)
                Tabs.CART -> CartScreen(vm)
                Tabs.FAVORITES -> FavoritesScreen(vm)
                Tabs.IDEAS -> IdeasScreen(vm)
                else -> ProfileScreen(vm)
            }
        }
    }
}

// ---------------------------------- Menu ------------------------------------

@Composable
fun WeekScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    Box(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        MenuScreen(vm, showBack = true)
    }
}

@Composable
fun MenuScreen(vm: AppViewModel, showBack: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val profile = vm.profile ?: return
    val plan = vm.plan ?: return
    val cart = vm.cart ?: return
    val day = vm.selectedDay.coerceIn(0, 6)
    val daySlots = plan.slots.filter { it.day == day }.sortedBy { MealTypes.all.indexOf(it.mealType) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader(
                title = "Меню на неделю",
                subtitle = "${profile.peopleLabel} · ${profile.mealsPerDay} ${mealWord(profile.mealsPerDay)} в день",
                onBack = if (showBack) ({ vm.back() }) else null,
            )
        }
        item { MenuBudgetCard(cart = cart, onClick = vm::openBudget) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = "В список покупок",
                    onClick = { vm.switchTab(Tabs.CART) },
                    modifier = Modifier.fillMaxWidth(),
                    iconRes = R.drawable.ic_cart,
                )
                SecondaryButton(
                    text = "Другое меню",
                    onClick = vm::regenerate,
                    modifier = Modifier.fillMaxWidth(),
                    iconRes = R.drawable.ic_refresh,
                )
            }
        }
        item { DaySelector(selected = day, onSelect = { vm.selectedDay = it }) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(DAY_FULL[day], style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${daySlots.size} ${dishWord(daySlots.size)} · ${Fmt.portions(profile.portionsPerMeal)} на приём пищи",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
        items(daySlots.size, key = { "${daySlots[it].day}-${daySlots[it].mealType}" }) { index ->
            val slot = daySlots[index]
            val recipe = vm.recipe(slot.recipeId) ?: return@items
            MealCard(
                recipe = recipe,
                slot = slot,
                profile = profile,
                favorite = recipe.id in vm.favorites,
                pinned = PinnedMeals.key(slot.day, slot.mealType) in vm.pinnedMeals,
                onOpen = { vm.openRecipe(recipe.id, slot.day, slot.mealType) },
                onToggleFavorite = { vm.toggleFavorite(recipe.id) },
                onPin = if (slot.isLeftover) null else ({ vm.openRecipePicker(slot.day, slot.mealType) }),
            )
        }
        item {
            Text(
                "Цены, фасовка и акции загружаются с magnit.ru; перед покупкой сверяйтесь с ценниками в «Магните». Обновить цены можно в профиле.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun MenuBudgetCard(cart: Cart, onClick: () -> Unit) {
    GradientSurface(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Неделя в «Магните»",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.weight(1f),
                )
                Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(10.dp)) {
                    Text(
                        "Бюджет ›",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    Fmt.money(cart.total),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        if (cart.withinBudget) "остаток" else "перерасход",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                    Text(
                        Fmt.money(abs(cart.budgetLeft)),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            BudgetBar(fraction = (cart.total / cart.budget.coerceAtLeast(1)).toFloat(), withinBudget = cart.withinBudget)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "≈ ${Fmt.money(cart.costPerPortion)} за порцию",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f),
                )
                Text("·", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                Text(
                    if (cart.savings > 0) "выгода по акциям ${Fmt.money(cart.savings)}" else "цены без акций",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f),
                )
            }
        }
    }
}

@Composable
private fun DaySelector(selected: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DAY_SHORT.forEachIndexed { index, label ->
            val isSelected = index == selected
            val shape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(shape)
                    .background(if (isSelected) colors.primary else colors.surfaceContainerLowest)
                    .border(1.dp, if (isSelected) colors.primary else colors.outlineVariant.copy(alpha = 0.7f), shape)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MealCard(
    recipe: Recipe,
    slot: PlannedSlot,
    profile: Profile,
    favorite: Boolean,
    pinned: Boolean,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPin: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    val heading = if (slot.isLeftover) {
        "${MealTypes.label(slot.mealType).uppercase()} · ВПРОК, ГОТОВИМ В ${DAY_SHORT[slot.leftoverOfDay].uppercase()}"
    } else {
        MealTypes.label(slot.mealType).uppercase()
    }
    val stockAvailable = recipe.usesHomemade && recipe.ingredients.any { (profile.stock[it.ingredientId] ?: 0.0) > 0.0 }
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
                Text(recipe.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text(
                    "⏱ ${recipe.timeMin} мин · ${recipe.kbju.kcal} ккал · ${Fmt.money(recipe.costPerServing)}/порция",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (stockAvailable || pinned) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (pinned) {
                            Pill(
                                text = "📌 закреплено",
                                container = colors.primaryContainer.copy(alpha = 0.7f),
                                content = colors.onPrimaryContainer,
                            )
                        }
                        if (stockAvailable) {
                            Pill(
                                text = "🏠 есть заготовка",
                                container = colors.tertiaryContainer.copy(alpha = 0.7f),
                                content = colors.onTertiaryContainer,
                            )
                        }
                    }
                }
            }
            if (onPin != null) {
                IconButton(onClick = onPin, modifier = Modifier.size(40.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_pin),
                        contentDescription = if (pinned) "Изменить закреплённое блюдо" else "Закрепить блюдо",
                        tint = if (pinned) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(40.dp)) {
                Icon(
                    painter = painterResource(if (favorite) R.drawable.ic_heart_filled else R.drawable.ic_heart),
                    contentDescription = if (favorite) "Убрать из избранного" else "В избранное",
                    tint = if (favorite) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}
