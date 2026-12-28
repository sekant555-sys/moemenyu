package ru.moemenyu.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.Profile
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.components.BudgetBar
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SecondaryButton
import ru.moemenyu.app.ui.components.SoftCard
import kotlin.math.abs

@Composable
fun BudgetScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val profile = vm.profile ?: return
    val cart = vm.cart ?: return

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(colors.background).statusBarsPadding().navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            ScreenHeader(
                title = "Бюджет недели",
                subtitle = "«Магнит» · ${profile.peopleLabel}",
                onBack = { vm.back() },
            )
        }
        item { BudgetSummaryCard(cart) }
        item {
            if (cart.withinBudget) InBudgetCard(cart) else OverBudgetCard(cart, profile)
        }
        if (!cart.withinBudget) {
            item { TipsCard(cart, profile, onEdit = { vm.editProfile(0) }, onRegenerate = vm::regenerate) }
        }
        item { Text("Расходы по отделам", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp)) }
        item { DepartmentBreakdown(cart) }
        item { Text("Как мы считаем", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp)) }
        item {
            SoftCard(modifier = Modifier.fillMaxWidth(), color = colors.surfaceContainerLow) {
                val lines = listOf(
                    "Берём названия, фасовку, цены и акции из поиска magnit.ru (обновляются в профиле).",
                    "Округляем количество до целых упаковок — остатки останутся на следующую неделю.",
                    "Вычитаем продукты «есть дома» и домашние заготовки.",
                    "Считаем порции: взрослый — 1, ребёнок — 0,5.",
                    "Перебираем сочетания блюд, пока сумма не поместится в бюджет.",
                )
                lines.forEachIndexed { index, line ->
                    Row(modifier = Modifier.padding(vertical = 4.dp)) {
                        Text("•", style = MaterialTheme.typography.bodyMedium, color = colors.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(line, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    if (index != lines.lastIndex) Spacer(Modifier.height(2.dp))
                }
            }
        }
        item {
            Text(
                "Цены и акции — из magnit.ru на дату обновления; в магазине они могут отличаться.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BudgetSummaryCard(cart: Cart) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Text("Стоимость меню на 7 дней", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(Fmt.money(cart.total), style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(12.dp))
        BudgetBar(
            fraction = (cart.total / cart.budget.coerceAtLeast(1)).toFloat(),
            withinBudget = cart.withinBudget,
            trackColor = colors.surfaceVariant,
            fillColor = if (cart.withinBudget) colors.tertiary else colors.error,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (cart.withinBudget) "Укладывается в бюджет" else "Не помещается в бюджет",
                style = MaterialTheme.typography.labelLarge,
                color = if (cart.withinBudget) colors.tertiary else colors.error,
                modifier = Modifier.weight(1f),
            )
            Text("Бюджет ${Fmt.money(cart.budget)}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
        HorizontalDivider(Modifier.padding(vertical = 14.dp), color = colors.outlineVariant.copy(alpha = 0.6f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatColumn("За порцию", Fmt.money(cart.costPerPortion), Modifier.weight(1f))
            StatColumn("Порций", Fmt.decimal(cart.portionsTotal, 1), Modifier.weight(1f))
            StatColumn(
                label = "Выгода",
                value = Fmt.money(cart.savings),
                modifier = Modifier.weight(1f),
                valueColor = if (cart.savings > 0) colors.tertiary else colors.onSurface,
            )
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String, modifier: Modifier = Modifier, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InBudgetCard(cart: Cart) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth(), color = colors.tertiaryContainer.copy(alpha = 0.6f)) {
        Row(verticalAlignment = Alignment.Top) {
            Text("✅", fontSize = 24.sp, lineHeight = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "Меню в бюджете",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onTertiaryContainer,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (cart.budgetLeft > 0) {
                        "Остаётся ${Fmt.money(cart.budgetLeft)}. Можно добавить фрукты, сладкое к чаю или отложить на следующую неделю."
                    } else {
                        "Сумма совпала с бюджетом тютелька в тютельку — отличный результат."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
            }
        }
    }
}

@Composable
private fun OverBudgetCard(cart: Cart, profile: Profile) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth(), color = colors.errorContainer.copy(alpha = 0.75f)) {
        Row(verticalAlignment = Alignment.Top) {
            Text("⚠️", fontSize = 24.sp, lineHeight = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    "До бюджета не хватает ${Fmt.money(abs(cart.budgetLeft))}",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onErrorContainer,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Мы уже подобрали самые доступные сочетания из подходящих вам рецептов, но в ${Fmt.money(profile.budget)} меню не помещается: на неделю нужно минимум ${Fmt.money(cart.total)}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
            }
        }
    }
}

@Composable
private fun TipsCard(cart: Cart, profile: Profile, onEdit: () -> Unit, onRegenerate: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Text("Как уложиться в бюджет", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        val need = cart.total - profile.budget
        val tips = listOf(
            "Увеличьте бюджет на ${Fmt.money(need)} — или выберите сумму побольше на шаге «Семья и бюджет».",
            "Попробуйте 2 приёма пищи в день (обед и ужин) — это заметно снизит расходы.",
            "Отметьте продукты, которые уже есть дома, и добавьте домашние заготовки: варенье, соленья, бульон, соус, котлеты.",
            "Нажмите «Другое меню»: другой набор блюд может выйти дешевле.",
        )
        tips.forEachIndexed { index, tip ->
            Row(modifier = Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .width(22.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(7.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = colors.primary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                Text(tip, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(text = "Настроить", onClick = onEdit, modifier = Modifier.weight(1f))
            SecondaryButton(text = "Другое меню", onClick = onRegenerate, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DepartmentBreakdown(cart: Cart) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        val sorted = cart.sections.sortedByDescending { it.total }
        sorted.forEachIndexed { index, section ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${section.department.emoji}  ${section.department.title}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(Fmt.money(section.total), style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(6.dp))
            val ratio = if (cart.total > 0.0) section.total / cart.total else 0.0
            BudgetBar(
                fraction = ratio.toFloat(),
                withinBudget = true,
                trackColor = colors.surfaceVariant,
                fillColor = colors.primary,
                modifier = Modifier.height(6.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${(ratio * 100).toInt()}% от суммы · ${section.lines.size} ${ru.moemenyu.app.ui.productWord(section.lines.size)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (index != sorted.lastIndex) {
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.outlineVariant.copy(alpha = 0.6f))
            }
        }
    }
}
