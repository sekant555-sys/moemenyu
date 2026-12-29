package ru.moemenyu.app.data

object IdeaStatus {
    const val OPEN = "open"
    const val IN_PROGRESS = "in_progress"
    const val DONE = "done"
}

/** One community idea. Stored in Firestore under weeks/{weekId}/ideas/{uid}. */
data class CommunityIdea(
    val id: String = "",
    val weekId: String = "",
    val text: String = "",
    val authorUid: String = "",
    val authorNickname: String = "",
    val authorAvatar: String = Avatars.DEFAULT,
    val likeCount: Int = 0,
    val likedByMe: Boolean = false,
    val status: String = IdeaStatus.OPEN,
    val doneVersion: String = "",
    val createdAt: Long = 0L,
    val reportCount: Int = 0,
    val hidden: Boolean = false,
) {
    val isDone: Boolean get() = status == IdeaStatus.DONE
    val isInProgress: Boolean get() = status == IdeaStatus.IN_PROGRESS
    val authorEmoji: String get() = Avatars.emoji(authorAvatar)
}

/** A comment under an idea. Stored in weeks/{weekId}/ideas/{ideaId}/comments/{commentId}. */
data class CommunityComment(
    val id: String = "",
    val ideaId: String = "",
    val weekId: String = "",
    val text: String = "",
    val authorUid: String = "",
    val authorNickname: String = "",
    val authorAvatar: String = Avatars.DEFAULT,
    val createdAt: Long = 0L,
) {
    val authorEmoji: String get() = Avatars.emoji(authorAvatar)
}

object NotificationType {
    const val LIKE = "like"
    const val COMMENT = "comment"
    const val IN_PROGRESS = "in_progress"
    const val DONE = "done"
    const val WINNER = "winner"
}

/** A community notification stored in users/{uid}/notifications/{id}. */
data class AppNotification(
    val id: String = "",
    val type: String = "",
    val ideaId: String = "",
    val weekId: String = "",
    val ideaText: String = "",
    val actorUid: String = "",
    val actorNickname: String = "",
    val actorAvatar: String = Avatars.DEFAULT,
    val commentText: String = "",
    val commentId: String = "",
    val doneVersion: String = "",
    val read: Boolean = false,
    val createdAt: Long = 0L,
) {
    val actorEmoji: String get() = Avatars.emoji(actorAvatar)
}

/** An implemented request shown in the "Сделано" section. Stored in Firestore doneIdeas/{id}. */
data class DoneIdea(
    val id: String = "",
    val text: String = "",
    val authorNickname: String = "",
    val authorAvatar: String = Avatars.DEFAULT,
    val likeCount: Int = 0,
    val doneVersion: String = "",
    val weekId: String = "",
    val doneAt: Long = 0L,
) {
    val authorEmoji: String get() = Avatars.emoji(authorAvatar)
}
