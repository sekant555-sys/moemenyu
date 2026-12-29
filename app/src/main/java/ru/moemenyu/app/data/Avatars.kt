package ru.moemenyu.app.data

/** Themed cooking avatar shown next to the user's nickname in the community ideas section. */
data class Avatar(val id: String, val emoji: String)

/** Profile identity for the community ideas board: nickname + one of the preset cooking avatars. */
data class UserIdentity(
    val nickname: String = "",
    val avatar: String = Avatars.DEFAULT,
) {
    val hasNickname: Boolean get() = nickname.isNotBlank()
    val emoji: String get() = Avatars.emoji(avatar)
}

object Avatars {
    const val DEFAULT = "pan"

    val all: List<Avatar> = listOf(
        Avatar("pan", "🍳"),
        Avatar("pot", "🥘"),
        Avatar("soup", "🍲"),
        Avatar("salad", "🥗"),
        Avatar("pasta", "🍝"),
        Avatar("pancakes", "🥞"),
        Avatar("noodles", "🍜"),
        Avatar("pizza", "🍕"),
        Avatar("pie", "🥧"),
        Avatar("apple", "🍎"),
    )

    private val ids = all.map { it.id }.toSet()

    fun emoji(id: String?): String = all.firstOrNull { it.id == id }?.emoji ?: all.first().emoji

    fun normalize(id: String?): String = if (id != null && id in ids) id else DEFAULT
}
