@file:OptIn(ExperimentalLayoutApi::class)

package ru.moemenyu.app.ui.screens

import android.media.RingtoneManager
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.moemenyu.app.R
import ru.moemenyu.app.data.Fmt
import ru.moemenyu.app.data.Recipe
import ru.moemenyu.app.domain.CookingSteps
import ru.moemenyu.app.domain.StepTimer
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.components.CircleIconButton
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.SoftCard
import java.util.Locale

@Composable
fun CookingScreen(vm: AppViewModel, recipeId: String) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val recipe = vm.recipe(recipeId)
    if (recipe == null) {
        Column(Modifier.fillMaxSize().background(colors.background).statusBarsPadding().padding(20.dp)) {
            CircleIconButton(R.drawable.ic_back, "Назад", { vm.back() })
            Text("Рецепт не найден", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 20.dp))
        }
        return
    }
    val done = vm.cookingProgress[recipeId].orEmpty()
    val steps = recipe.steps
    val progress = if (steps.isEmpty()) 0f else done.size.toFloat() / steps.size

    // One active timer for this cooking session; deadline survives rotation/background.
    var timerStep by rememberSaveable { mutableStateOf(-1) }
    var timerLabel by rememberSaveable { mutableStateOf("") }
    var timerTotalSeconds by rememberSaveable { mutableStateOf(0) }
    var timerEndAt by rememberSaveable { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(timerEndAt) {
        if (timerEndAt <= 0L) return@LaunchedEffect
        now = System.currentTimeMillis()
        while (true) {
            now = System.currentTimeMillis()
            if (now >= timerEndAt) {
                runCatching {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    RingtoneManager.getRingtone(context, uri)?.play()
                }
                break
            }
            delay(250)
        }
    }

    val remainingMillis = (timerEndAt - now).coerceAtLeast(0L)
    val timerFinished = timerEndAt > 0L && remainingMillis == 0L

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
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(recipe.title, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Text(
                    "Готовим по шагам · ${done.size} из ${steps.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp).height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = colors.primary,
            trackColor = colors.surfaceVariant,
        )

        if (timerEndAt > 0L) {
            TimerBanner(
                stepIndex = timerStep,
                label = timerLabel,
                remainingMillis = remainingMillis,
                finished = timerFinished,
                onReset = {
                    timerEndAt = 0L
                    timerStep = -1
                    timerLabel = ""
                    timerTotalSeconds = 0
                    now = System.currentTimeMillis()
                },
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (steps.isEmpty()) {
                item { Text("В этом рецепте нет шагов.", style = MaterialTheme.typography.bodyLarge) }
            }
            itemsIndexed(steps) { index, step ->
                val checked = index in done
                val timers = CookingSteps.timers(step)
                CookingStepCard(
                    index = index,
                    step = step,
                    checked = checked,
                    timers = timers,
                    activeTimerStep = if (timerEndAt > 0L && !timerFinished) timerStep else -1,
                    onToggle = { vm.toggleCookingStep(recipeId, index) },
                    onStartTimer = { timer ->
                        timerStep = index
                        timerLabel = timer.label
                        timerTotalSeconds = timer.seconds
                        timerEndAt = System.currentTimeMillis() + timer.seconds * 1000L
                        now = System.currentTimeMillis()
                    },
                )
            }
        }

        if (done.isNotEmpty()) {
            Surface(color = colors.background) {
                PrimaryButton(
                    text = "Сбросить прогресс готовки",
                    onClick = { vm.resetCookingProgress(recipeId) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    container = colors.surfaceContainerLowest,
                    contentColor = colors.onSurface,
                    height = 48.dp,
                )
            }
        }
    }
}

@Composable
private fun TimerBanner(
    stepIndex: Int,
    label: String,
    remainingMillis: Long,
    finished: Boolean,
    onReset: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val totalSeconds = (remainingMillis + 999L) / 1000L
    SoftCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
        color = colors.primaryContainer.copy(alpha = 0.65f),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (stepIndex >= 0) "Шаг ${stepIndex + 1} · $label" else label,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onPrimaryContainer,
                )
                Text(
                    if (finished) "Время вышло!" else formatClock(totalSeconds),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (finished) colors.error else colors.onPrimaryContainer,
                )
            }
            TextButton(onClick = onReset) {
                Text("Сбросить", color = colors.primary)
            }
        }
    }
}

@Composable
private fun CookingStepCard(
    index: Int,
    step: String,
    checked: Boolean,
    timers: List<StepTimer>,
    activeTimerStep: Int,
    onToggle: () -> Unit,
    onStartTimer: (StepTimer) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onToggle,
        color = if (checked) colors.secondaryContainer.copy(alpha = 0.45f) else colors.surfaceContainerLowest,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (checked) colors.primary else colors.surfaceContainerLow)
                    .border(1.5.dp, if (checked) colors.primary else colors.outline, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = "Шаг выполнен",
                        tint = colors.onPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                } else {
                    Text(
                        "${index + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    step,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp, lineHeight = 29.sp),
                    fontWeight = if (checked) FontWeight.Normal else FontWeight.Medium,
                    color = if (checked) colors.onSurfaceVariant else colors.onSurface,
                )
                if (timers.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        timers.forEach { timer ->
                            val active = activeTimerStep == index
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) colors.primary else colors.primaryContainer,
                                contentColor = if (active) colors.onPrimary else colors.onPrimaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button) { onStartTimer(timer) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_timer),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Таймер ${timer.label}", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatClock(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, secs)
    }
}
