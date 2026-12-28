package ru.moemenyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.GradientSurface
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.SoftCard
import ru.moemenyu.app.ui.theme.BrandGradient

@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GradientSurface(modifier = Modifier.size(56.dp), shape = CircleShape) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    Text("М", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("МоеМеню", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "неделя еды без лишних хлопот",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            text = "Меню на неделю\nпод ваш бюджет",
            style = MaterialTheme.typography.displaySmall,
            color = colors.onBackground,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Рецепты и список покупок в «Магните»: с ценами, акциями недели и отделами магазина. Под вашу семью, кухню и вкусы.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )

        Spacer(Modifier.height(22.dp))
        GradientSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(22.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Неделя в «Магните»",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "от 140 ₽/порция",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "меню на неделю и список покупок в «Магните»",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Text(text = "🍲", fontSize = 58.sp, lineHeight = 64.sp)
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroFact("100", "рецептов")
                    HeroFact("28", "акций недели")
                    HeroFact("7", "отделов")
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        FeatureRow("🛒", "Только «Магнит»", "Реальные цены, скидки и фасовка из поиска magnit.ru")
        Spacer(Modifier.height(10.dp))
        FeatureRow("🍳", "Под вашу кухню и вкусы", "Учитываем технику, аллергии, нелюбимые продукты и заготовки")
        Spacer(Modifier.height(10.dp))
        FeatureRow("💸", "Список покупок и бюджет", "Считаем упаковки, вычитаем то, что есть дома, и следим за суммой")

        Spacer(Modifier.height(24.dp))
        PrimaryButton(text = "Начать", onClick = onStart, modifier = Modifier.fillMaxWidth(), height = 58.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Без подписок и рекламы · работает офлайн\nДанные хранятся только на вашем телефоне",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun HeroFact(value: String, label: String) {
    Column(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun FeatureRow(emoji: String, title: String, text: String) {
    SoftCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiTile(emoji = emoji, size = 48.dp, emojiSize = 24, background = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
