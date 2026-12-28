@file:OptIn(ExperimentalLayoutApi::class)

package ru.moemenyu.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.moemenyu.app.R
import ru.moemenyu.app.data.Cart
import ru.moemenyu.app.data.CartLine
import ru.moemenyu.app.data.CartSection
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.Pantry
import ru.moemenyu.app.data.Product
import ru.moemenyu.app.data.StockUse
import ru.moemenyu.app.domain.ShoppingListShare
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.Tabs
import ru.moemenyu.app.ui.components.BudgetBar
import ru.moemenyu.app.ui.components.EmptyState
import ru.moemenyu.app.ui.components.Pill
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SoftCard
import ru.moemenyu.app.ui.components.openInBrowser
import ru.moemenyu.app.ui.components.pantryLabel
import ru.moemenyu.app.ui.productWord
import kotlin.math.abs

@Composable
fun CartScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val profile = vm.profile ?: return
    val cart = vm.cart ?: return
    val checked = vm.checked
    var replaceIngredientId by remember { mutableStateOf<String?>(null) }

    if (cart.lines.isEmpty() && cart.stockUsed.isEmpty() && cart.pantryUsed.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(8.dp))
            ScreenHeader(title = "Список покупок", subtitle = "«Магнит» · ${profile.peopleLabel}")
            EmptyState(
                emoji = "🛒",
                title = "Покупать нечего",
                text = "Всё нужное уже есть дома и в заготовках. Можно собрать другое меню.",
                actionText = "Другое меню",
                onAction = vm::regenerate,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                title = "Список покупок",
                subtitle = "«Магнит» · ${profile.peopleLabel} · 7 дней",
            )
        }
        item { CartSummaryCard(cart = cart, checked = checked) }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val markdown = ShoppingListShare.toMarkdown(cart, checked, profile)
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Список покупок на неделю")
                                putExtra(Intent.EXTRA_TEXT, markdown)
                            }
                            val chooser = Intent.createChooser(send, "Поделиться списком")
                            runCatching { context.startActivity(chooser) }
                                .onFailure { vm.message = "Не удалось поделиться списком" }
                        }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share),
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Поделиться списком",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (checked.isNotEmpty()) {
                    Text(
                        "Сбросить отметки",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = vm::clearChecked)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
        if (cart.lines.isEmpty()) {
            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Text("🎉 Всё нужное уже есть дома", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Продукты из списка ниже не нужно покупать — они отмечены как имеющиеся.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
        cart.sections.forEach { section ->
            item(key = "header-${section.department.id}") { DepartmentHeader(section) }
            item(key = "card-${section.department.id}") {
                SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp)) {
                    section.lines.forEachIndexed { index, line ->
                        CartLineRow(
                            line = line,
                            checked = line.ingredientId in checked,
                            alternativesCount = vm.catalogData.optionsFor(line.ingredientId).size,
                            onToggle = { vm.toggleChecked(line.ingredientId) },
                            onChangeProduct = { replaceIngredientId = line.ingredientId },
                            onOpenProduct = {
                                if (line.productUrl.isNotBlank() && !openInBrowser(context, line.productUrl)) {
                                    vm.message = "Не удалось открыть страницу товара на magnit.ru"
                                }
                            },
                        )
                        if (index != section.lines.lastIndex) {
                            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
        if (cart.stockUsed.isNotEmpty()) {
            item(key = "stock-used") { StockUsedCard(cart.stockUsed) }
        }
        if (cart.pantryUsed.isNotEmpty()) {
            item(key = "pantry-used") { PantryUsedCard(cart.pantryUsed, vm) }
        }
        item {
            Text(
                "Нажмите на товар, чтобы открыть его страницу на magnit.ru в браузере (не в приложении «Магнит»); галочка отмечает покупку; кнопка ⇄ рядом с галочкой показывает все варианты этого товара для замены. Цены, фасовка и акции — из поиска magnit.ru на дату обновления; в магазине они могут отличаться. Упаковки округляем вверх: остатки пригодятся на следующую неделю.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }

    replaceIngredientId?.let { ingredientId ->
        ReplaceProductDialog(vm = vm, ingredientId = ingredientId, onDismiss = { replaceIngredientId = null })
    }
}

@Composable
private fun CartSummaryCard(cart: Cart, checked: Set<String>) {
    val colors = MaterialTheme.colorScheme
    val unchecked = cart.uncheckedTotal(checked)
    val mainAmount = if (checked.isEmpty()) cart.total else unchecked
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (checked.isEmpty()) "Итого за неделю" else "Осталось купить",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(Fmt.money(mainAmount), style = MaterialTheme.typography.headlineLarge)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Бюджет", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Text(Fmt.money(cart.budget), style = MaterialTheme.typography.titleMedium)
            }
        }
        Spacer(Modifier.height(10.dp))
        BudgetBar(
            fraction = (cart.total / cart.budget.coerceAtLeast(1)).toFloat(),
            withinBudget = cart.withinBudget,
            trackColor = colors.surfaceVariant,
            fillColor = if (cart.withinBudget) colors.tertiary else colors.error,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (cart.withinBudget) "В бюджете · остаток ${Fmt.money(cart.budgetLeft)}"
                else "Перерасход ${Fmt.money(abs(cart.budgetLeft))}",
                style = MaterialTheme.typography.bodySmall,
                color = if (cart.withinBudget) colors.tertiary else colors.error,
                modifier = Modifier.weight(1f),
            )
            Text(
                "≈ ${Fmt.money(cart.costPerPortion)} за порцию",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        if (cart.savings > 0) {
            Spacer(Modifier.height(10.dp))
            Surface(color = colors.tertiaryContainer.copy(alpha = 0.7f), shape = RoundedCornerShape(12.dp)) {
                Text(
                    "🎉 Выгода по акциям недели — ${Fmt.money(cart.savings)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                )
            }
        }
        if (checked.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Куплено ${checked.size} из ${cart.lines.size} ${productWord(cart.lines.size)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DepartmentHeader(section: CartSection) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${section.department.emoji}  ${section.department.title}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text(Fmt.money(section.total), style = MaterialTheme.typography.titleSmall, color = colors.primary)
    }
}

@Composable
private fun CartLineRow(
    line: CartLine,
    checked: Boolean,
    alternativesCount: Int,
    onToggle: () -> Unit,
    onChangeProduct: () -> Unit,
    onOpenProduct: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val hasLink = line.productUrl.isNotBlank()
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        val boxShape = RoundedCornerShape(8.dp)
        // Checkbox area: tapping here marks the product as bought (the row itself opens the product page).
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() }),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(boxShape)
                    .background(if (checked) colors.primary else colors.surfaceContainerLow)
                    .border(1.5.dp, if (checked) colors.primary else colors.outline, boxShape),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = "Куплено", tint = colors.onPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
        if (alternativesCount > 1) {
            // Product swap button right next to the checkbox.
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onChangeProduct),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.secondaryContainer.copy(alpha = 0.7f),
                    contentColor = colors.onSecondaryContainer,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_swap),
                            contentDescription = "Заменить товар (${alternativesCount} ${variantWord(alternativesCount)})",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        } else {
            Spacer(Modifier.width(36.dp))
        }
        Spacer(Modifier.width(2.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .then(if (hasLink) Modifier.clickable(role = Role.Button, onClick = onOpenProduct) else Modifier)
                .padding(vertical = 4.dp),
        ) {
            Text(
                text = line.productTitle,
                style = MaterialTheme.typography.titleSmall,
                textDecoration = if (checked) TextDecoration.LineThrough else null,
                color = if (checked) colors.onSurfaceVariant else colors.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "${line.packs} × ${Fmt.quantity(line.packSize, line.unit)} · нужно ${Fmt.quantity(line.needAmount, line.unit)}",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (line.partialHomemade) {
                Spacer(Modifier.height(3.dp))
                Text(
                    "🏠 ${Fmt.quantity(line.coveredByStock, line.unit)} из заготовок — докупить остаток",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.tertiary,
                )
            }
            if (line.hasPromo) {
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(text = "−${line.discountPercent}%", container = colors.primary, content = colors.onPrimary)
                    Text(
                        Fmt.money(line.oldPrice ?: line.price),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough,
                    )
                }
            }
            if (hasLink) {
                Spacer(Modifier.height(5.dp))
                Text(
                    "Открыть на magnit.ru ↗",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.primary,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(top = 4.dp)) {
            Text(
                Fmt.money(line.lineTotal),
                style = MaterialTheme.typography.titleMedium,
                color = if (checked) colors.onSurfaceVariant else colors.onSurface,
            )
            if (line.hasPromo) {
                Text(
                    "выгода ${Fmt.money(line.lineSavings)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.tertiary,
                )
            }
        }
    }
}

@Composable
private fun StockUsedCard(items: List<StockUse>) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth(), color = colors.tertiaryContainer.copy(alpha = 0.45f)) {
        Text("🏠 Из домашних заготовок", style = MaterialTheme.typography.titleMedium, color = colors.onTertiaryContainer)
        Spacer(Modifier.height(4.dp))
        Text(
            "Эти продукты не покупаем — берём из запасов. Если заготовки закончатся, добавьте их в список вручную.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        items.forEach { item ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(item.emoji, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.width(8.dp))
                Text(stockUseName(item.name), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(
                    "используем ${Fmt.quantity(item.used, item.unit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onTertiaryContainer,
                )
            }
        }
    }
}

private fun stockUseName(name: String): String =
    name.replace(" (домашние)", "").replace(" (домашний)", "")

@Composable
private fun PantryUsedCard(pantryUsed: List<String>, vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    SoftCard(modifier = Modifier.fillMaxWidth(), color = colors.surfaceContainer) {
        Text("🏠 Уже есть дома", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Эти продукты не попали в список покупок.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            pantryUsed.forEach { id ->
                val ingredient = vm.ingredient(id) ?: return@forEach
                Surface(color = colors.surfaceContainerLowest, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        "${ingredient.emoji} ${pantryLabel(ingredient)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Изменить список можно в профиле → «Продукты дома».",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

private fun variantWord(n: Int): String = when {
    n % 10 == 1 && n % 100 != 11 -> "вариант"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "варианта"
    else -> "вариантов"
}

@Composable
private fun ReplaceProductDialog(vm: AppViewModel, ingredientId: String, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val ingredient = vm.ingredient(ingredientId)
    val options = vm.catalogData.optionsFor(ingredientId)
    val current = vm.catalogData.productByIngredient[ingredientId]
    val defaultOption = options.firstOrNull()
    val isCustomChoice = current != null && defaultOption != null && current.productId != defaultOption.productId

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceContainerLowest,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text("Заменить товар", style = MaterialTheme.typography.titleLarge)
                if (ingredient != null) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "${ingredient.emoji} ${ingredient.name} · ${options.size} ${variantWord(options.size)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                options.forEachIndexed { index, product ->
                    val selected = current != null && product.productId == current.productId
                    ProductOptionRow(
                        product = product,
                        selected = selected,
                        isDefault = index == 0,
                        onClick = {
                            vm.chooseProduct(ingredientId, product.productId)
                            onDismiss()
                        },
                    )
                    if (index != options.lastIndex) {
                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                    }
                }
                if (isCustomChoice) {
                    Spacer(Modifier.height(6.dp))
                    TextButton(
                        onClick = {
                            vm.resetProductChoice(ingredientId)
                            onDismiss()
                        },
                    ) {
                        Text("Вернуть лучший вариант", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        },
    )
}

@Composable
private fun ProductOptionRow(product: Product, selected: Boolean, isDefault: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val oldPrice = product.oldPrice
    val hasPromo = oldPrice != null && oldPrice > product.price && product.discountPercent > 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = product.title,
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.primary else colors.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            val details = buildString {
                append(Fmt.quantity(product.packSize, product.unit))
                if (hasPromo) append(" · −${product.discountPercent}%")
                if (isDefault) append(" · лучший выбор")
            }
            Text(details, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                Fmt.money(product.price),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) colors.primary else colors.onSurface,
            )
            if (hasPromo && oldPrice != null) {
                Text(
                    Fmt.money(oldPrice),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    textDecoration = TextDecoration.LineThrough,
                )
            }
        }
    }
}

