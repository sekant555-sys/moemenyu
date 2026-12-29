package ru.moemenyu.app.ui.screens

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.moemenyu.app.R
import ru.moemenyu.app.data.Avatars
import ru.moemenyu.app.data.Cuisines
import ru.moemenyu.app.data.Diet
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.Ingredient
import ru.moemenyu.app.domain.IdeaRules
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.Tabs
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.GradientSurface
import ru.moemenyu.app.ui.components.HomemadeStockRows
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SoftCard
import ru.moemenyu.app.ui.components.openExternalUrl
import ru.moemenyu.app.ui.mealWord
import ru.moemenyu.app.ui.productWord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StockScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val profile = vm.profile ?: return
    val ingredients = vm.catalogData.homemadeIngredients
    val count = profile.stockCount(ingredients)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader(
                title = "Домашние заготовки",
                subtitle = "Что уже приготовлено и стоит в кладовке",
                onBack = { vm.back() },
            )
        }
        item {
            GradientSurface(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text(
                        "Запасы на неделю",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (count == 0) "Пока ничего не указано" else "$count ${productWord(count)} в запасах",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Вычитаем заготовки из списка покупок и чаще подбираем блюда с ними.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
        }
        item {
            Text(
                "Укажите, сколько банок, порций или литров у вас есть. Если заготовок не хватит на блюдо, в список покупок попадёт только остаток.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                HomemadeStockRows(
                    ingredients = ingredients,
                    stock = profile.stock,
                    onChange = { ingredient, value -> vm.updateStock(ingredient, value) },
                )
            }
        }
        item {
            Text(
                "Например, одна банка варенья — 0,5 л. Если варенья нет, оставьте 0: при необходимости оно появится в списке покупок по цене «Магнита».",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            SoftCard(
                modifier = Modifier.fillMaxWidth(),
                color = colors.tertiaryContainer.copy(alpha = 0.5f),
                contentPadding = PaddingValues(14.dp),
            ) {
                Text(
                    "💡 Список покупок и сумма в меню пересчитываются сразу после каждого изменения.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
            }
        }
    }
}

@Composable
fun ProfileScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val profile = vm.profile ?: return
    val catalog = vm.catalogData
    var showAnalyticsOffDialog by remember { mutableStateOf(false) }
    var showIdentityDialog by remember { mutableStateOf(false) }
    val homemade = catalog.homemadeIngredients
    val stockCount = profile.stockCount(homemade)
    val favoriteCount = vm.favorites.size
    val context = LocalContext.current

    Box(Modifier.fillMaxSize().background(colors.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                ScreenHeader(title = "Профиль", subtitle = "Настройки меню и покупок")
            }
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientSurface(modifier = Modifier.size(58.dp), shape = RoundedCornerShape(18.dp)) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("🍽️", fontSize = 28.sp, lineHeight = 32.sp)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(profile.peopleLabel, style = MaterialTheme.typography.titleLarge)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${profile.mealsPerDay} ${mealWord(profile.mealsPerDay)} в день · бюджет ${Fmt.money(profile.budget)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // ------------------------- Community identity --------------------
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiTile(
                            emoji = vm.identity.emoji,
                            size = 52.dp,
                            emojiSize = 26,
                            background = colors.primaryContainer.copy(alpha = 0.6f),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Вы в идеях сообщества", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (vm.identity.hasNickname) "Ник: ${vm.identity.nickname}"
                                else "Ник не выбран — нужен, чтобы предложить идею",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        SettingsAction(
                            text = if (vm.identity.hasNickname) "Изменить" else "Выбрать",
                            onClick = {
                                vm.clearIdentityError()
                                showIdentityDialog = true
                            },
                        )
                    }
                }
            }

            // ------------------------- Family & diet -------------------------
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Семья и бюджет", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        SettingsAction(text = "Изменить", onClick = { vm.editProfile(0) })
                    }
                    Spacer(Modifier.height(6.dp))
                    ProfileInfoRow("Состав семьи", profile.peopleLabel)
                    ProfileInfoRow("Приёмов пищи", "${profile.mealsPerDay} ${mealWord(profile.mealsPerDay)} в день")
                    ProfileInfoRow("Бюджет на неделю", Fmt.money(profile.budget))
                    ProfileInfoRow("Питание", "${Diet.emoji(profile.diet)} ${Diet.title(profile.diet)}")
                    ProfileInfoRow(
                        "Кухни",
                        when {
                            profile.preferredCuisines.isEmpty() -> "любые"
                            else -> profile.preferredCuisines.joinToString(", ") { Cuisines.title(it).lowercase() } +
                                if (profile.strictCuisines) " · только они" else " · любимые"
                        },
                    )
                    ProfileInfoRow(
                        "Аллергии",
                        if (profile.allergens.isEmpty()) "не выбраны" else profile.allergens.joinToString(", ") { ru.moemenyu.app.data.Allergens.title(it).lowercase() },
                    )
                    ProfileInfoRow(
                        "Нелюбимые продукты",
                        if (profile.dislikes.isEmpty()) "нет" else "${profile.dislikes.size} ${productWord(profile.dislikes.size)}: " +
                            profile.dislikes.take(3).joinToString(", ") { ru.moemenyu.app.data.Dislikes.title(it).lowercase() } +
                            if (profile.dislikes.size > 3) "…" else "",
                    )
                    ProfileInfoRow(
                        "Техника",
                        when {
                            profile.appliances.isEmpty() -> "без техники"
                            profile.appliances.size == ru.moemenyu.app.data.Appliances.options.size -> "вся техника (${profile.appliances.size} из ${ru.moemenyu.app.data.Appliances.options.size})"
                            else -> profile.appliances.joinToString(", ") { ru.moemenyu.app.data.Appliances.title(it).lowercase() }
                        },
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        SettingsAction(text = "Выбрать кухни", onClick = { vm.editProfile(3) })
                    }
                }
            }

            // ---------------------------- Supplies ---------------------------
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(
                        "Запасы",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 2.dp, top = 10.dp, bottom = 4.dp),
                    )
                    SuppliesRow(
                        emoji = "🥫",
                        title = "Продукты дома",
                        subtitle = if (profile.pantry.isEmpty()) "Ничего не отмечено — отметьте, что уже есть" else "Отмечено ${profile.pantry.size} ${productWord(profile.pantry.size)}",
                        onClick = { vm.editProfile(4) },
                    )
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.55f))
                    SuppliesRow(
                        emoji = "🍯",
                        title = "Домашние заготовки",
                        subtitle = if (stockCount == 0) "Пока не указаны — добавьте варенье, соленья, бульон" else "Указано ${stockCount} ${productWord(stockCount)}: вычитаем из покупок",
                        onClick = { vm.openStock() },
                    )
                }
            }

            // ----------------------------- Menu ------------------------------
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Меню", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    SuppliesRow(
                        emoji = "❤️",
                        title = "Избранное",
                        subtitle = if (favoriteCount == 0) "Пока пусто — отмечайте любимые блюда" else "$favoriteCount ${productWord(favoriteCount)} · генератор чаще выбирает их",
                        onClick = { vm.switchTab(Tabs.FAVORITES) },
                        horizontalPadding = 0.dp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.primary)
                                .clickable(onClick = vm::regenerate)
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(painterResource(R.drawable.ic_refresh), null, tint = colors.onPrimary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Пересобрать меню", style = MaterialTheme.typography.titleSmall, color = colors.onPrimary)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Сбросить все данные",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { vm.showResetDialog = true }
                            .padding(vertical = 10.dp),
                    )
                }
            }

            // ------------------------ Magnit prices -------------------------
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EmojiTile(
                            emoji = "🛒",
                            size = 42.dp,
                            emojiSize = 21,
                            background = colors.primaryContainer.copy(alpha = 0.6f),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Цены и акции «Магнита»", style = MaterialTheme.typography.titleLarge)
                            Text(
                                priceSourceText(vm),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = if (vm.magnitRefreshing) "Обновляем… ${vm.magnitProgress} из ${vm.magnitTotal}"
                        else "Обновить цены из «Магнита»",
                        onClick = { vm.refreshMagnitPrices(manual = true) },
                        enabled = !vm.magnitRefreshing,
                        modifier = Modifier.fillMaxWidth(),
                        iconRes = R.drawable.ic_refresh,
                        height = 50.dp,
                    )
                    if (vm.magnitRefreshing && vm.magnitTotal > 0) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { vm.magnitProgress.toFloat() / vm.magnitTotal },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                            color = colors.primary,
                            trackColor = colors.surfaceVariant,
                        )
                    }
                    vm.magnitRefreshError?.let { error ->
                        Spacer(Modifier.height(6.dp))
                        Text(error, style = MaterialTheme.typography.bodySmall, color = colors.error)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Обновлять при запуске", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Если данным больше суток, цены и акции подтянутся с magnit.ru",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = profile.autoRefreshPrices,
                            onCheckedChange = vm::setAutoRefreshPrices,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onPrimary,
                                checkedTrackColor = colors.primary,
                            ),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Названия, фасовка, цены и скидки берутся из поиска magnit.ru для магазина, который сайт определяет по вашему подключению. Без интернета используются последние загруженные данные.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            // ----------------------------- About -----------------------------
            item {
                SoftCard(modifier = Modifier.fillMaxWidth(), color = colors.surfaceContainerLow) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GradientSurface(modifier = Modifier.size(40.dp), shape = RoundedCornerShape(12.dp)) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("М", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("МоеМеню", style = MaterialTheme.typography.titleMedium)
                            Text("Версия ${vm.currentVersionName} · данные на устройстве", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Неофициальное приложение-помощник для планирования покупок в сети «Магнит». Цены, акции, фасовка и названия товаров загружаются с magnit.ru и могут отличаться от ценников в вашем магазине — сверяйтесь при покупке. Меню, покупки и настройки хранятся только на вашем устройстве. При включённой анонимной статистике обезличенные события использования отправляются в Google Analytics for Firebase.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "В каталоге: ${catalog.recipes.size} ${recipeWord(catalog.recipes.size)}, ${catalog.products.size} ${productWord(catalog.products.size)}, ${catalog.departments.size} отделов «Магнита».",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Анонимная статистика", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Помогает делать приложение лучше: обезличенные события использования, без имён, рецептов и списка покупок.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = profile.analyticsEnabled,
                            onCheckedChange = { checked ->
                                if (checked) vm.setAnalyticsEnabled(true) else showAnalyticsOffDialog = true
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onPrimary,
                                checkedTrackColor = colors.primary,
                            ),
                        )
                    }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant.copy(alpha = 0.6f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Обновления", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = updateStatusText(vm, profile.checkUpdates),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (vm.lastUpdateCheck?.startsWith("Доступна") == true) colors.primary else colors.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = profile.checkUpdates,
                            onCheckedChange = vm::setCheckUpdates,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onPrimary,
                                checkedTrackColor = colors.primary,
                            ),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Column {
                        SettingsAction(
                            text = if (vm.updateChecking) "Проверяем…" else "Проверить обновления",
                            onClick = { vm.checkForUpdatesManually() },
                        )
                        SettingsAction(
                            text = "Релизы на GitHub ↗",
                            onClick = {
                                if (!openExternalUrl(context, vm.releasePageUrl())) vm.message = "Не удалось открыть ссылку"
                            },
                        )
                    }
                }
            }
            item {
                Text(
                    "Приятных домашних ужинов ❤️",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                )
            }
        }

        if (showAnalyticsOffDialog) {
            AlertDialog(
                onDismissRequest = { showAnalyticsOffDialog = false },
                containerColor = colors.surfaceContainerLowest,
                shape = RoundedCornerShape(28.dp),
                title = { Text("Отключить статистику?") },
                text = {
                    Text(
                        "Отключая статистику, вы перестанете помогать нам делать приложение лучше.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showAnalyticsOffDialog = false
                        vm.setAnalyticsEnabled(false)
                    }) {
                        Text("Отключить", color = colors.error, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAnalyticsOffDialog = false }) {
                        Text("Отмена")
                    }
                },
            )
        }

        if (showIdentityDialog) {
            IdentityDialog(
                vm = vm,
                onDismiss = {
                    vm.clearIdentityError()
                    showIdentityDialog = false
                },
            )
        }

        if (vm.showResetDialog) {
            AlertDialog(
                onDismissRequest = { vm.showResetDialog = false },
                containerColor = colors.surfaceContainerLowest,
                shape = RoundedCornerShape(28.dp),
                title = { Text("Сбросить всё?") },
                text = {
                    Text(
                        "Меню, избранное, настройки, заготовки и отметки в списке покупок будут удалены. Это действие нельзя отменить.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                },
                confirmButton = {
                    TextButton(onClick = { vm.resetAll() }) {
                        Text("Сбросить", color = colors.error, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { vm.showResetDialog = false }) {
                        Text("Отмена")
                    }
                },
            )
        }
    }
}

@Composable
private fun IdentityDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var nickname by remember { mutableStateOf(vm.identity.nickname) }
    var avatar by remember { mutableStateOf(vm.identity.avatar) }
    val validation = IdeaRules.validateNickname(nickname)
    val errorText = vm.identityError ?: validation
    AlertDialog(
        onDismissRequest = { if (!vm.identitySaving) onDismiss() },
        containerColor = colors.surfaceContainerLowest,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Ник и аватар") },
        text = {
            Column {
                Text(
                    "Ник и аватар видны рядом с вашими идеями в разделе «Идеи». Можно менять в любое время.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = nickname,
                    onValueChange = {
                        nickname = it.take(IdeaRules.MAX_NICKNAME_LENGTH + 4)
                        vm.clearIdentityError()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Ник") },
                    isError = errorText != null,
                    supportingText = {
                        Text(errorText ?: "${nickname.trim().length}/${IdeaRules.MAX_NICKNAME_LENGTH} · буквы, цифры, _ и -")
                    },
                )
                Spacer(Modifier.height(10.dp))
                Text("Аватар", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Avatars.all.chunked(5).forEach { rowAvatars ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowAvatars.forEach { option ->
                            val selected = option.id == avatar
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) colors.primaryContainer else colors.surfaceContainer)
                                    .then(
                                        if (selected) Modifier.border(1.5.dp, colors.primary, RoundedCornerShape(14.dp))
                                        else Modifier
                                    )
                                    .clickable { avatar = option.id },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(option.emoji, fontSize = 24.sp, lineHeight = 28.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    vm.saveIdentity(nickname, avatar) { ok, _ ->
                        if (ok) onDismiss()
                    }
                },
                enabled = validation == null && !vm.identitySaving,
            ) {
                Text(if (vm.identitySaving) "Сохраняем…" else "Сохранить", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !vm.identitySaving) { Text("Отмена") }
        },
    )
}

private fun priceSourceText(vm: AppViewModel): String {
    val meta = vm.magnitMeta ?: return "Каталог без данных «Магнита»"
    val origin = if (meta.live) "загружено с magnit.ru" else "снимок magnit.ru"
    val whenText = formatFetchedAt(meta.fetchedAt)
    val tail = if (whenText.isNotEmpty()) " · обновлено $whenText" else ""
    return "Магазин ${meta.storeCode} · $origin$tail"
}

private fun formatFetchedAt(millis: Long): String {
    if (millis <= 0L) return ""
    return runCatching { SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale("ru")).format(Date(millis)) }.getOrDefault("")
}

private fun updateStatusText(vm: AppViewModel, checkUpdates: Boolean): String = when {
    vm.updateChecking -> "Проверяем GitHub Releases…"
    vm.lastUpdateCheck != null -> vm.lastUpdateCheck!!
    checkUpdates -> "Проверять при запуске и писать о новых версиях"
    else -> "Проверка при запуске выключена"
}

private fun recipeWord(n: Int): String = when {
    n % 10 == 1 && n % 100 != 11 -> "рецепт"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "рецепта"
    else -> "рецептов"
}

@Composable
private fun SettingsAction(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(140.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SuppliesRow(
    emoji: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EmojiTile(emoji = emoji, size = 42.dp, emojiSize = 21, background = colors.surfaceContainer)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Icon(
            painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
    }
}
