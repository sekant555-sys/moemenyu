package ru.moemenyu.app

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.moemenyu.app.data.AppNotification
import ru.moemenyu.app.data.NotificationType
import ru.moemenyu.app.domain.NotificationFormat

class NotificationFormatTest {

    @Test
    fun likeNotificationNamesActorAndIdea() {
        val n = AppNotification(
            type = NotificationType.LIKE,
            ideaText = "Таймер для нескольких блюд",
            actorNickname = "Аня",
            actorAvatar = "salad",
        )
        assertEquals("❤️", NotificationFormat.emoji(n))
        assertEquals("Аня лайкнул(а) вашу идею", NotificationFormat.title(n))
        assertEquals("Таймер для нескольких блюд", NotificationFormat.body(n))
        assertEquals("🥗", n.actorEmoji)
    }

    @Test
    fun blankActorFallsBackToAnonymousLabel() {
        val n = AppNotification(type = NotificationType.LIKE, ideaText = "Идея", actorNickname = "")
        assertEquals("Кто-то лайкнул(а) вашу идею", NotificationFormat.title(n))
        assertEquals("🍳", n.actorEmoji)
    }

    @Test
    fun commentNotificationShowsCommentTextAsBody() {
        val n = AppNotification(
            type = NotificationType.COMMENT,
            ideaText = "Экспорт списка",
            commentText = "Очень полезно, поддерживаю",
            actorNickname = "Дмитрий",
        )
        assertEquals("💬", NotificationFormat.emoji(n))
        assertEquals("Дмитрий прокомментировал(а)", NotificationFormat.title(n))
        assertEquals("Очень полезно, поддерживаю", NotificationFormat.body(n))
    }

    @Test
    fun statusAndWinnerNotifications() {
        val inProgress = AppNotification(type = NotificationType.IN_PROGRESS, ideaText = "Моя идея")
        assertEquals("🛠", NotificationFormat.emoji(inProgress))
        assertEquals("Ваша идея в работе", NotificationFormat.title(inProgress))

        val done = AppNotification(type = NotificationType.DONE, ideaText = "Моя идея", doneVersion = "1.8")
        assertEquals("✅", NotificationFormat.emoji(done))
        assertEquals("Ваша идея сделана в версии 1.8", NotificationFormat.title(done))

        val doneNoVersion = AppNotification(type = NotificationType.DONE, ideaText = "Моя идея")
        assertEquals("Ваша идея сделана", NotificationFormat.title(doneNoVersion))

        val winner = AppNotification(type = NotificationType.WINNER, ideaText = "Моя идея")
        assertEquals("🏆", NotificationFormat.emoji(winner))
        assertEquals("Ваша идея победила на неделе", NotificationFormat.title(winner))
    }

    @Test
    fun timeAgoFormatsMinutesHoursDays() {
        val now = 1_800_000_000_000L
        assertEquals("", NotificationFormat.timeAgo(0L, now))
        assertEquals("только что", NotificationFormat.timeAgo(now - 10_000L, now))
        assertEquals("5 мин назад", NotificationFormat.timeAgo(now - 5 * 60_000L, now))
        assertEquals("2 ч назад", NotificationFormat.timeAgo(now - 2 * 3_600_000L, now))
        assertEquals("вчера", NotificationFormat.timeAgo(now - 30 * 3_600_000L, now))
        assertEquals("3 дн назад", NotificationFormat.timeAgo(now - 3 * 86_400_000L, now))
    }

    @Test
    fun systemSummaryListsFirstThreeTitles() {
        val items = listOf(
            AppNotification(type = NotificationType.LIKE, actorNickname = "Аня", ideaText = "A"),
            AppNotification(type = NotificationType.COMMENT, actorNickname = "Дима", ideaText = "B"),
            AppNotification(type = NotificationType.WINNER, ideaText = "C"),
            AppNotification(type = NotificationType.DONE, ideaText = "D"),
        )
        val lines = NotificationFormat.systemSummary(items).split("\n")
        assertEquals(3, lines.size)
        assertEquals("Аня лайкнул(а) вашу идею", lines[0])
        assertEquals("Дима прокомментировал(а)", lines[1])
        assertEquals("Ваша идея победила на неделе", lines[2])
    }
}
