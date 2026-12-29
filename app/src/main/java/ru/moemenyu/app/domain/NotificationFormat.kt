package ru.moemenyu.app.domain

import ru.moemenyu.app.data.AppNotification
import ru.moemenyu.app.data.NotificationType

/** Pure text formatting for the notifications center and system notifications. */
object NotificationFormat {
    private fun actor(notification: AppNotification): String =
        notification.actorNickname.ifBlank { "Кто-то" }

    fun emoji(notification: AppNotification): String = when (notification.type) {
        NotificationType.LIKE -> "❤️"
        NotificationType.COMMENT -> "💬"
        NotificationType.IN_PROGRESS -> "🛠"
        NotificationType.DONE -> "✅"
        NotificationType.WINNER -> "🏆"
        else -> "🔔"
    }

    fun title(notification: AppNotification): String = when (notification.type) {
        NotificationType.LIKE -> "${actor(notification)} лайкнул(а) вашу идею"
        NotificationType.COMMENT -> "${actor(notification)} прокомментировал(а)"
        NotificationType.IN_PROGRESS -> "Ваша идея в работе"
        NotificationType.DONE -> if (notification.doneVersion.isNotBlank()) {
            "Ваша идея сделана в версии ${notification.doneVersion}"
        } else {
            "Ваша идея сделана"
        }
        NotificationType.WINNER -> "Ваша идея победила на неделе"
        else -> "Новое уведомление"
    }

    fun body(notification: AppNotification): String = when (notification.type) {
        NotificationType.COMMENT -> notification.commentText.ifBlank { notification.ideaText }
        else -> notification.ideaText
    }

    /** Compact human time: "только что", "5 мин назад", "2 ч назад", "вчера", "3 дн назад". */
    fun timeAgo(createdAt: Long, now: Long = System.currentTimeMillis()): String {
        if (createdAt <= 0L) return ""
        val diff = (now - createdAt).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = diff / 3_600_000L
        val days = diff / 86_400_000L
        return when {
            minutes < 1 -> "только что"
            minutes < 60 -> "$minutes мин назад"
            hours < 24 -> "$hours ч назад"
            days == 1L -> "вчера"
            else -> "$days дн назад"
        }
    }

    /** Text of a system notification when several unread items arrived at once. */
    fun systemSummary(items: List<AppNotification>): String =
        items.take(3).joinToString("\n") { title(it) }
}
