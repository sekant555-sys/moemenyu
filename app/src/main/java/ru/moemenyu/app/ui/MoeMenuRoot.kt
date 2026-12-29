package ru.moemenyu.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.moemenyu.app.data.UpdateChecker
import ru.moemenyu.app.data.UpdateInfo
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.openExternalUrl
import ru.moemenyu.app.ui.screens.BudgetScreen
import ru.moemenyu.app.ui.screens.CookingScreen
import ru.moemenyu.app.ui.screens.OnboardingScreen
import ru.moemenyu.app.ui.screens.RecipePickerScreen
import ru.moemenyu.app.ui.screens.RecipeScreen
import ru.moemenyu.app.ui.screens.StockScreen
import ru.moemenyu.app.ui.screens.WelcomeScreen
import kotlin.math.roundToInt

@Composable
fun MoeMenuRoot(vm: AppViewModel) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = vm.message
    val context = LocalContext.current

    LaunchedEffect(message) {
        if (message != null) {
            snackbarHostState.showSnackbar(
                message = message,
                withDismissAction = false,
                duration = SnackbarDuration.Short,
            )
            vm.consumeMessage()
        }
    }

    // Single-activity Compose app: log screen views manually, keyed by the current screen.
    LaunchedEffect(vm.screen) {
        vm.trackScreen()
    }

    BackHandler(enabled = vm.canGoBack) { vm.back() }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (val current = vm.screen) {
            Screen.Welcome -> WelcomeScreen(onStart = vm::startOnboarding)
            Screen.Onboarding -> OnboardingScreen(vm)
            is Screen.Main -> MainScaffold(vm)
            is Screen.Recipe -> RecipeScreen(vm, current.recipeId, current.day, current.mealType)
            is Screen.Cooking -> CookingScreen(vm, current.recipeId)
            is Screen.RecipePicker -> RecipePickerScreen(vm, current.day, current.mealType)
            Screen.Budget -> BudgetScreen(vm)
            Screen.Stock -> StockScreen(vm)
            Screen.Week -> WeekScreen(vm)
            Screen.Notifications -> ru.moemenyu.app.ui.screens.NotificationsScreen(vm)
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .then(
                    when {
                        vm.screen is Screen.Main -> Modifier.padding(bottom = 84.dp)
                        vm.screen is Screen.Week -> Modifier.padding(bottom = 16.dp)
                        vm.screen is Screen.Recipe && (vm.screen as Screen.Recipe).day != null -> Modifier.padding(bottom = 72.dp)
                        else -> Modifier
                    }
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = RoundedCornerShape(16.dp),
            )
        }

        vm.updateInfo?.let { info ->
            val downloaded = vm.updateDownloadedVersion == info.version && !vm.updateDownloading
            UpdateAvailableDialog(
                info = info,
                currentVersion = vm.currentVersionName,
                downloading = vm.updateDownloading,
                progress = vm.updateDownloadProgress,
                downloadError = vm.updateDownloadError,
                downloaded = downloaded,
                canDownloadInApp = !info.apkUrl.isNullOrBlank(),
                onDownload = { vm.startUpdateDownload() },
                onCancelDownload = { vm.cancelUpdateDownload() },
                onInstall = { vm.installDownloadedUpdate() },
                onOpenInBrowser = {
                    val opened = openExternalUrl(context, info.downloadUrl)
                    if (!opened) vm.message = "Не удалось открыть ссылку — скачайте релиз на GitHub вручную"
                    vm.dismissUpdate()
                },
                onDismiss = vm::dismissUpdate,
            )
        }
    }
}

@Composable
private fun UpdateAvailableDialog(
    info: UpdateInfo,
    currentVersion: String,
    downloading: Boolean,
    progress: Float,
    downloadError: String?,
    downloaded: Boolean,
    canDownloadInApp: Boolean,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenInBrowser: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        containerColor = colors.surfaceContainerLowest,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiTile("⬆️", size = 44.dp, emojiSize = 22, background = colors.primaryContainer.copy(alpha = 0.65f))
                Spacer(Modifier.width(12.dp))
                Text("Новая версия ${info.version}", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column {
                Text(
                    when {
                        downloaded -> "Обновление скачано. Нажмите «Установить» — Android может попросить разрешить установку из этого источника."
                        downloading -> "Скачиваем обновление с GitHub в приложение…"
                        else -> "У вас установлена версия $currentVersion. Скачайте новую прямо в приложении — она установится поверх текущей, меню и настройки сохранятся."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                if (downloading) {
                    Spacer(Modifier.height(12.dp))
                    if (progress in 0f..1f) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = colors.primary,
                            trackColor = colors.surfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Скачано ${(progress * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = colors.primary,
                            trackColor = colors.surfaceVariant,
                        )
                    }
                }
                if (!downloading && downloadError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(downloadError, style = MaterialTheme.typography.bodySmall, color = colors.error)
                }
                val notes = UpdateChecker.plainNotes(info.notes)
                if (notes.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Что нового", style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        notes.take(360),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        confirmButton = {
            when {
                downloading -> TextButton(onClick = onCancelDownload) {
                    Text("Отменить загрузку")
                }
                downloaded -> TextButton(onClick = onInstall) {
                    Text("Установить", fontWeight = FontWeight.SemiBold)
                }
                !canDownloadInApp -> TextButton(onClick = onOpenInBrowser) {
                    Text("Открыть в браузере", fontWeight = FontWeight.SemiBold)
                }
                else -> TextButton(onClick = onDownload) {
                    Text(if (downloadError != null) "Повторить" else "Скачать", fontWeight = FontWeight.SemiBold)
                }
            }
        },
        dismissButton = {
            if (!downloading) {
                TextButton(onClick = onDismiss) {
                    Text("Позже")
                }
            }
        },
    )
}
