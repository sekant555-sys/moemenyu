package ru.moemenyu.app.data

class NicknameTakenException : Exception("Этот ник уже занят — выберите другой")
class IdeaAlreadySubmittedException : Exception("Вы уже предложили идею на этой неделе")
class CommunityUnavailableException : Exception("Раздел идей недоступен: нет подключения к Firebase")

interface CommunityRepository {
    /** Signs in anonymously (no personal data) and returns the stable account id. */
    suspend fun signIn(): String

    /** Reserves a unique nickname and stores the avatar; updates the current week's own idea too. */
    suspend fun saveIdentity(nickname: String, avatarId: String): Result<Unit>

    suspend fun submitIdea(text: String, nickname: String, avatarId: String): Result<Unit>

    suspend fun loadWeek(weekId: String): Result<List<CommunityIdea>>

    suspend fun setLike(idea: CommunityIdea, liked: Boolean): Result<Unit>

    suspend fun reportIdea(idea: CommunityIdea): Result<Unit>

    suspend fun loadComments(idea: CommunityIdea): Result<List<CommunityComment>>

    suspend fun addComment(idea: CommunityIdea, text: String, nickname: String, avatarId: String): Result<Unit>

    suspend fun deleteComment(comment: CommunityComment): Result<Unit>

    suspend fun loadNotifications(): Result<List<AppNotification>>

    suspend fun markNotificationRead(id: String): Result<Unit>

    suspend fun markAllNotificationsRead(): Result<Unit>

    /** Creates notifications for the owner's ideas that changed status / won the week. */
    suspend fun ensureOwnNotifications(
        ideas: List<CommunityIdea>,
        winner: CommunityIdea?,
        winnerWeekId: String,
    ): Result<Unit>

    suspend fun loadDoneIdeas(): Result<List<DoneIdea>>
}
