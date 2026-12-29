package ru.moemenyu.app.domain

import java.util.Locale
import ru.moemenyu.app.data.Avatars
import ru.moemenyu.app.data.CommunityIdea
import ru.moemenyu.app.data.IdeaStatus

/** One community idea stored in Firestore: weeks/{weekId}/ideas/{uid}. */
data class IdeaDraft(
    val text: String = "",
    val authorUid: String = "",
    val authorNickname: String = "",
    val authorAvatar: String = Avatars.DEFAULT,
)

object IdeaRules {
    const val MAX_IDEA_LENGTH = 280
    const val MAX_COMMENT_LENGTH = 200
    const val MIN_NICKNAME_LENGTH = 2
    const val MAX_NICKNAME_LENGTH = 20
    const val MAX_REPORTS = 3

    private val nicknameRegex = Regex("^[A-Za-zА-Яа-яЁё0-9_-]+$")
    private val linkRegex = Regex("""(https?://|www\.|\bt\.me/|\.ru\b|\.com\b|\.net\b)""", RegexOption.IGNORE_CASE)

    /** Roots are matched as substrings so inflections are caught too. */
    private val bannedRoots = listOf(
        "хуй", "хуя", "хуе", "хуё", "пизд", "ебат", "еба", "ебал", "ебан", "ебуч",
        "бля", "бляд", "блят", "блядь", "мудак", "мудил", "сука", "гандон", "гондон", "залуп",
        "нахуй", "похуй", "охуе", "fuck", "shit", "bitch", "cunt", "asshole", "dick",
    )

    private fun normalizeForFilter(raw: String): String =
        raw.lowercase(Locale.ROOT).replace('ё', 'е').replace('0', 'о').replace('1', 'и')

    fun hasProfanity(raw: String): Boolean {
        val text = normalizeForFilter(raw)
        return bannedRoots.any { root ->
            val normalizedRoot = normalizeForFilter(root)
            text.contains(normalizedRoot)
        }
    }

    /** Returns a user-facing error message or null when the nickname is valid. */
    fun validateNickname(raw: String): String? {
        val nickname = raw.trim()
        if (nickname.length < MIN_NICKNAME_LENGTH) return "Ник — от 2 до 20 символов"
        if (nickname.length > MAX_NICKNAME_LENGTH) return "Ник — от 2 до 20 символов"
        if (!nicknameRegex.matches(nickname)) return "В нике можно буквы, цифры, _ и -"
        if (hasProfanity(nickname)) return "Выберите ник без грубых слов"
        return null
    }

    /** Key used for the unique-nickname reservation document. */
    fun nicknameKey(raw: String): String = raw.trim().lowercase(Locale.ROOT)

    /** Returns a user-facing error message or null when the idea text is valid. */
    fun validateIdea(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return "Напишите идею"
        if (text.length > MAX_IDEA_LENGTH) return "Слишком длинная идея — до $MAX_IDEA_LENGTH символов"
        if (linkRegex.containsMatchIn(text)) return "Ссылки в идее не нужны"
        if (hasProfanity(text)) return "Уберите грубые слова"
        return null
    }

    /** Returns a user-facing error message or null when a comment text is valid. */
    fun validateComment(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return "Напишите комментарий"
        if (text.length > MAX_COMMENT_LENGTH) return "Слишком длинный комментарий — до $MAX_COMMENT_LENGTH символов"
        if (linkRegex.containsMatchIn(text)) return "Ссылки в комментариях не нужны"
        if (hasProfanity(text)) return "Уберите грубые слова"
        return null
    }

    /** Current-week ideas sorted by likes (desc), earlier ideas first on a tie. */
    fun sortedForVoting(ideas: List<CommunityIdea>): List<CommunityIdea> =
        ideas.filter { !it.hidden && it.status != IdeaStatus.DONE }
            .sortedWith(
                compareByDescending<CommunityIdea> { it.likeCount }
                    .thenBy { it.createdAt }
                    .thenBy { it.id }
            )

    /** Winner of the week: most liked idea, earlier submission breaks a tie. */
    fun pickWinner(ideas: List<CommunityIdea>): CommunityIdea? = sortedForVoting(ideas).firstOrNull()
}
