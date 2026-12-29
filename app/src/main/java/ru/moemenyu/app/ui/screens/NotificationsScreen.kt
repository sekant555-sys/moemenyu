package ru.moemenyu.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.moemenyu.app.data.AppNotification
import ru.moemenyu.app.data.NotificationType
import ru.moemenyu.app.data.NotificationsHelper
import ru.moemenyu.app.domain.NotificationFormat
import ru.moemenyu.app.ui.AppViewModel
import ru.moemenyu.app.ui.components.EmojiTile
import ru.moemenyu.app.ui.components.EmptyState
import ru.moemenyu.app.ui.components.PrimaryButton
import ru.moemenyu.app.ui.components.ScreenHeader
import ru.moemenyu.app.ui.components.SoftCard

@Composable
fun NotificationsScreen(vm: AppViewModel) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        vm.loadNotifications()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationsHelper.canPost(context)) {
            runCatching { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenHeader(
                    title = "Уведомления",
                    subtitle = if (vm.unreadNotifications > 0) {
                        "Непрочитанных: ${vm.unreadNotifications}"
                    } else {
                        "Лайки и комментарии к вашим идеям"
                    },
                    onBack = { vm.back() },
                    trailing = {
                        if (vm.unreadNotifications > 0) {
                            TextButton(onClick = vm::markAllNotificationsRead) {
                                Text("Прочитать все")
                            }
                        }
                    },
                )
            }
            when {
                vm.notificationsLoading && vm.notifications.isEmpty() -> item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.primary)
                        Spacer(Modifier.height(8.dp))
                        Text("Загружаем уведомления…", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                }
                vm.notifications.isEmpty() && vm.notificationsError != null -> item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            vm.notificationsError ?: "Не удалось загрузить уведомления",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        PrimaryButton(
                            text = "Повторить",
                            onClick = vm::loadNotifications,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                vm.notifications.isEmpty() -> item {
                    EmptyState(
                        emoji = "🔔",
                        title = "Пока нет уведомлений",
                        text = "Здесь появятся лайки и комментарии к вашим идеям, а также новости о статусе и победе в голосовании.",
                    )
                }
                else -> items(vm.notifications, key = { it.id }) { notification ->
                    NotificationCard(
                        notification = notification,
                        onClick = { vm.openNotification(notification) },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(notification: AppNotification, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val unread = !notification.read
    val emoji = when (notification.type) {
        NotificationType.LIKE, NotificationType.COMMENT -> notification.actorEmoji
        else -> NotificationFormat.emoji(notification)
    }
    SoftCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        color = if (unread) colors.primaryContainer.copy(alpha = 0.38f) else colors.surfaceContainerLowest,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            EmojiTile(
                emoji = emoji,
                size = 42.dp,
                emojiSize = 21,
                background = if (unread) colors.surfaceContainerLowest else colors.surfaceContainer,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        NotificationFormat.emoji(notification) + " " + NotificationFormat.title(notification),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    if (unread) {
                        Box(
                            Modifier
                                .padding(start = 6.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(colors.primary)
                        )
                    }
                }
                val body = NotificationFormat.body(notification)
                if (body.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (notification.type == NotificationType.COMMENT) "«$body»" else body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                    )
                }
                val time = NotificationFormat.timeAgo(notification.createdAt)
                if (time.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(time, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }
}
