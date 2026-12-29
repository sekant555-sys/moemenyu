@file:OptIn(ExperimentalLayoutApi::class)

package ru.moemenyu.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.moemenyu.app.R
import ru.moemenyu.app.data.Allergens
import ru.moemenyu.app.data.Appliances
import ru.moemenyu.app.data.Cuisines
import ru.moemenyu.app.data.Diet
import ru.moemenyu.app.data.Dislikes
import ru.moemenyu.app.data.Fmt
import androidx.core.content.ContextCompat
import ru.moemenyu.app.data.Ingredient
import ru.moemenyu.app.data.MealTypes
import ru.moemenyu.app.domain.PantryVoiceResult
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.components.ChipButton
import ru.moemenyu.app.ui.components.CircleIconButton
import ru.moemenyu.app.ui.components.CounterStepper
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.HomemadeStockRows
import ru.moemenyu.app.ui.components.Pill
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.SecondaryButton
import ru.moemenyu.app.ui.components.SoftCard
import ru.moemenyu.app.ui.components.pantryLabel
import kotlin.math.roundToInt

private val STEP_TITLES = listOf("Семья и бюджет", "Техника на кухне", "Питание", "Вкусы", "Запасы дома")

@Composable
fun OnboardingScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val step = vm.onboardingStep
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (vm.onboardingCanGoBack()) {
                    CircleIconButton(R.drawable.ic_back, "Назад", { vm.onboardingBack() })
                    Spacer(Modifier.width(12.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "Шаг ${step + 1} из 5",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary,
                    )
                    Text(STEP_TITLES[step], style = MaterialTheme.typography.headlineMedium)
                }
                if (vm.editing) {
                    Pill(text = "Изменения", container = colors.primaryContainer, content = colors.onPrimaryContainer)
                }
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { (step + 1) / 5f },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                color = colors.primary,
                trackColor = colors.surfaceVariant,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (step) {
                0 -> FamilyStep(vm)
                1 -> KitchenStep(vm)
                2 -> DietStep(vm)
                3 -> TasteStep(vm)
                else -> PantryStep(vm)
            }
        }

        Surface(color = colors.background) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp, bottom = 10.dp)) {
                vm.onboardingError?.let { error ->
                    Surface(
                        color = colors.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    ) {
                        Text(
                            error,
                            color = colors.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (step == 3) {
                        SecondaryButton("Пропустить", { vm.onboardingNext() }, Modifier.weight(1f))
                    }
                    PrimaryButton(
                        text = when {
                            step < 4 -> "Далее"
                            vm.editing -> "Сохранить и пересобрать"
                            else -> "Собрать неделю"
                        },
                        onClick = { vm.onboardingNext() },
                        modifier = if (step == 3) Modifier.weight(1.7f) else Modifier.fillMaxWidth(),
                        iconRes = if (step == 4) R.drawable.ic_check else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun HintCard(emoji: String, text: String, container: Color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)) {
    Surface(color = container, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, fontSize = 22.sp, lineHeight = 26.sp)
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun OptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    subtitle: String? = null,
    leadingEmoji: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val container = if (selected) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceContainerLow
    val borderColor = if (selected) colors.primary else colors.outlineVariant.copy(alpha = 0.7f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingEmoji != null) {
            Text(leadingEmoji, fontSize = 20.sp, lineHeight = 24.sp)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(2.dp, if (selected) colors.primary else colors.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(colors.primary))
            }
        }
    }
}

// ---------------------------------- Step 1 ----------------------------------

@Composable
private fun FamilyStep(vm: AppViewModel) {
    val draft = vm.draft
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text("Кому готовим?", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiTile("🧑", size = 44.dp, emojiSize = 22)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Взрослые", style = MaterialTheme.typography.titleMedium)
                        Text("Полная порция", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    CounterStepper(
                        value = draft.adults,
                        onChange = { v -> vm.updateDraft { it.copy(adults = v) } },
                        min = 1, max = 6, contentDescriptionPrefix = "взрослых",
                    )
                }
                HorizontalDivider(Modifier.padding(vertical = 10.dp), color = colors.outlineVariant.copy(alpha = 0.6f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiTile("🧒", size = 44.dp, emojiSize = 22)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Дети", style = MaterialTheme.typography.titleMedium)
                        Text("Половина порции", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    CounterStepper(
                        value = draft.kids,
                        onChange = { v -> vm.updateDraft { it.copy(kids = v) } },
                        min = 0, max = 6, contentDescriptionPrefix = "детей",
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "В неделю выходит ${Fmt.portions(draft.totalPortions)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.primary,
                )
            }
        }
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text("Сколько раз в день едим?", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                MealTypes.mealTimeOptions().forEachIndexed { index, (count, label) ->
                    val word = when (count) {
                        2 -> "2 приёма"
                        4 -> "4 приёма"
                        else -> "3 приёма"
                    }
                    OptionRow(
                        title = "$word в день",
                        subtitle = label,
                        selected = draft.mealsPerDay == count,
                        onClick = { vm.updateDraft { it.copy(mealsPerDay = count) } },
                    )
                    if (index != 2) Spacer(Modifier.height(8.dp))
                }
            }
        }
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Бюджет на неделю", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "≈ ${Fmt.money(draft.budget / 7)} в день",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Text(Fmt.money(draft.budget), style = MaterialTheme.typography.headlineSmall, color = colors.primary)
                }
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = draft.budget.toFloat(),
                    onValueChange = { value ->
                        val rounded = ((value / 500f).roundToInt() * 500).coerceIn(3000, 15000)
                        vm.updateDraft { it.copy(budget = rounded) }
                    },
                    valueRange = 3000f..15000f,
                    steps = 23,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.primary,
                        activeTrackColor = colors.primary,
                        inactiveTrackColor = colors.surfaceVariant,
                    ),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("3 000 ₽", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    Text("15 000 ₽", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Это сумма на все продукты недели. Если меню не поместится в бюджет, подберём самое доступное и честно покажем нехватку.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        item {
            HintCard("👨‍👩‍👧", "Порции посчитаем сами: взрослому — полная, ребёнку — половина. Рецепты и список покупок подстроятся под состав семьи.")
        }
    }
}

// ---------------------------------- Step 2 ----------------------------------

@Composable
private fun KitchenStep(vm: AppViewModel) {
    val draft = vm.draft
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                "Отметьте технику, которая есть на кухне. Рецепты подстроятся под неё, а салаты и бутерброды доступны в любом случае.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Моя кухня", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Text(
                        "${draft.appliances.size} из ${Appliances.options.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                }
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Appliances.options.forEach { option ->
                        ChipButton(
                            text = option.title,
                            emoji = option.emoji,
                            selected = option.id in draft.appliances,
                            onClick = {
                                vm.updateDraft { p ->
                                    p.copy(appliances = if (option.id in p.appliances) p.appliances - option.id else p.appliances + option.id)
                                }
                            },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Выбрать всё",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { vm.updateDraft { it.copy(appliances = Appliances.ids.toSet()) } }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Сбросить",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { vm.updateDraft { it.copy(appliances = emptySet()) } }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
        item {
            if (draft.appliances.isEmpty()) {
                HintCard("🥗", "Техника не выбрана — останутся только салаты, бутерброды и другие блюда без готовки.")
            } else {
                HintCard("💡", "Чем больше техники, тем разнообразнее меню. Если у блюда указано несколько приборов, подойдёт любой из них.")
            }
        }
    }
}

// ---------------------------------- Step 3 ----------------------------------

@Composable
private fun DietStep(vm: AppViewModel) {
    val draft = vm.draft
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Text("Как вы питаетесь?", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                Diet.options.forEachIndexed { index, option ->
                    OptionRow(
                        title = option.title,
                        subtitle = option.note,
                        leadingEmoji = option.emoji,
                        selected = draft.diet == option.id,
                        onClick = { vm.updateDraft { it.copy(diet = option.id) } },
                    )
                    if (index != Diet.options.lastIndex) Spacer(Modifier.height(8.dp))
                }
            }
        }
        item {
            Text("Аллергии и непереносимость", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "Отметьте, если нужно исключить продукты. Блюда с ними не попадём в меню.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Allergens.options.forEach { allergen ->
                    ChipButton(
                        text = allergen.title,
                        emoji = allergen.emoji,
                        selected = allergen.id in draft.allergens,
                        onClick = {
                            vm.updateDraft { p ->
                                p.copy(allergens = if (allergen.id in p.allergens) p.allergens - allergen.id else p.allergens + allergen.id)
                            }
                        },
                    )
                }
            }
        }
        item {
            HintCard("🛡️", "Если аллергий нет — ничего не отмечайте. Список блюд сразу пересчитается, а на следующем шаге можно убрать нелюбимые продукты.")
        }
    }
}

// ---------------------------------- Step 4 ----------------------------------

@Composable
private fun TasteStep(vm: AppViewModel) {
    val draft = vm.draft
    val colors = MaterialTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                "Отметьте продукты, которые не любите. Блюда с ними не появятся в меню — это можно пропустить.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Dislikes.options.forEach { item ->
                    ChipButton(
                        text = item.title,
                        emoji = item.emoji,
                        selected = item.id in draft.dislikes,
                        onClick = {
                            vm.updateDraft { p ->
                                p.copy(dislikes = if (item.id in p.dislikes) p.dislikes - item.id else p.dislikes + item.id)
                            }
                        },
                    )
                }
            }
        }
        item {
            if (draft.dislikes.isEmpty()) {
                HintCard("😋", "Пока ничего не исключено. Если отметите, например, лук или грибы, они исчезнут из всех рецептов меню.")
            } else {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Исключаем: ${draft.dislikes.size}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                draft.dislikes.joinToString(", ") { Dislikes.title(it).lowercase() },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        Text(
                            "Сбросить",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { vm.updateDraft { it.copy(dislikes = emptySet()) } }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
        item {
            Text("Любимые кухни", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "Отметьте одну или несколько кухонь — генератор чаще будет выбирать такие блюда. Если ничего не выбрано, подойдут любые кухни.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Cuisines.options.forEach { cuisine ->
                    ChipButton(
                        text = cuisine.title,
                        emoji = cuisine.emoji,
                        selected = cuisine.id in draft.preferredCuisines,
                        onClick = {
                            vm.updateDraft { p ->
                                val next = if (cuisine.id in p.preferredCuisines) p.preferredCuisines - cuisine.id else p.preferredCuisines + cuisine.id
                                p.copy(preferredCuisines = next, strictCuisines = if (next.isEmpty()) false else p.strictCuisines)
                            }
                        },
                    )
                }
            }
        }
        item {
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Только выбранные кухни", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (draft.preferredCuisines.isEmpty()) "Сначала выберите хотя бы одну кухню"
                            else "В меню попадут только блюда отмеченных кухонь",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = draft.strictCuisines && draft.preferredCuisines.isNotEmpty(),
                        enabled = draft.preferredCuisines.isNotEmpty(),
                        onCheckedChange = { checked -> vm.updateDraft { it.copy(strictCuisines = checked) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onPrimary,
                            checkedTrackColor = colors.primary,
                        ),
                    )
                }
            }
        }
    }
}

// ---------------------------------- Step 5 ----------------------------------

@Composable
private fun PantryStep(vm: AppViewModel) {
    val draft = vm.draft
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) vm.startPantryVoice() else vm.message = "Без разрешения на микрофон голосовой ввод недоступен"
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                "Что уже есть дома? Отметьте продукты — не будем добавлять их в список покупок.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EmojiTile(
                        emoji = "🎤",
                        size = 44.dp,
                        emojiSize = 22,
                        background = colors.primaryContainer.copy(alpha = 0.6f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Сказать голосом", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Например: «дома есть яйца, молоко и гречка»",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                PrimaryButton(
                    text = if (vm.voiceBusy) vm.voiceStage ?: "Слушаю…" else "🎤 Сказать, что есть дома",
                    onClick = {
                        if (hasMicPermission) vm.startPantryVoice() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    enabled = !vm.voiceBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Распознавание работает офлайн на телефоне, запись не сохраняется и никуда не отправляется.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        item {
            SoftCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Продукты дома", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    if (draft.pantry.isNotEmpty()) {
                        Text(
                            "${draft.pantry.size} отмечено",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    vm.pantryIngredients().forEach { ingredient ->
                        ChipButton(
                            text = pantryLabel(ingredient),
                            emoji = ingredient.emoji,
                            selected = ingredient.id in draft.pantry,
                            onClick = {
                                vm.updateDraft { p ->
                                    p.copy(pantry = if (ingredient.id in p.pantry) p.pantry - ingredient.id else p.pantry + ingredient.id)
                                }
                            },
                        )
                    }
                }
            }
        }
        item {
            Text("Домашние заготовки", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(
                "Варенье, соленья, бульон, соус и котлеты: укажите, сколько есть. Вычтем их из списка покупок и чаще подберём блюда с ними.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        item {
            SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                HomemadeStockRows(
                    ingredients = vm.catalogData.homemadeIngredients,
                    stock = draft.stock,
                    onChange = { ingredient, count -> vm.updateDraftStock(ingredient, count) },
                )
            }
        }
        item {
            HintCard("🏠", "Заготовки можно добавить и позже — в профиле, в разделе «Домашние заготовки». Указывайте количество на неделю.", container = colors.tertiaryContainer.copy(alpha = 0.55f))
        }
    }
    vm.voiceResult?.let { result ->
        PantryVoiceDialog(vm, result)
    }
}

@Composable
private fun PantryVoiceDialog(vm: AppViewModel, result: PantryVoiceResult) {
    val colors = MaterialTheme.colorScheme
    var addSelected by remember(result) { mutableStateOf(result.add) }
    var removeSelected by remember(result) { mutableStateOf(result.remove) }
    AlertDialog(
        onDismissRequest = { if (!vm.voiceBusy) vm.dismissPantryVoice() },
        containerColor = colors.surfaceContainerLowest,
        shape = RoundedCornerShape(28.dp),
        title = { Text(if (result.isEmpty) "Не расслышал продукты" else "Что я услышал") },
        text = {
            Column {
                Text(
                    "«${result.rawText.ifBlank { "…" }}»",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                if (result.isEmpty) {
                    Text(
                        "Попробуйте сказать иначе, например: «дома есть яйца, молоко и гречка».",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    Text("Отметьте, что применить:", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        addSelected.sorted().forEach { id ->
                            val ingredient = vm.ingredient(id) ?: return@forEach
                            val on = id in addSelected
                            ChipButton(
                                text = "+ ${pantryLabel(ingredient)}",
                                emoji = ingredient.emoji,
                                selected = on,
                                onClick = { addSelected = if (on) addSelected - id else addSelected + id },
                            )
                        }
                        removeSelected.sorted().forEach { id ->
                            val ingredient = vm.ingredient(id) ?: return@forEach
                            val on = id in removeSelected
                            ChipButton(
                                text = "− ${pantryLabel(ingredient)}",
                                emoji = ingredient.emoji,
                                selected = on,
                                onClick = { removeSelected = if (on) removeSelected - id else removeSelected + id },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (result.isEmpty) {
                TextButton(onClick = {
                    vm.dismissPantryVoice()
                    vm.startPantryVoice()
                }) { Text("Повторить", fontWeight = FontWeight.SemiBold) }
            } else {
                TextButton(onClick = {
                    vm.applyPantryVoice(addSelected, removeSelected)
                }) { Text("Применить", fontWeight = FontWeight.SemiBold) }
            }
        },
        dismissButton = {
            TextButton(onClick = { vm.dismissPantryVoice() }) {
                Text(if (result.isEmpty) "Закрыть" else "Отмена")
            }
        },
    )
}
