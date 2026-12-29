package ru.moemenyu.app.data

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import ru.moemenyu.app.domain.IdeaRules
import ru.moemenyu.app.domain.Weeks

/**
 * Firestore-backed community ideas board.
 *
 * Collections:
 *  users/{uid}                         nickname, nicknameKey, avatar, updatedAt
 *  nicknames/{lowercaseNickname}       uid, nickname, updatedAt (uniqueness reservation)
 *  weeks/{2026-W53}/ideas/{uid}        one idea per account per week
 *  weeks/{...}/ideas/{uid}/likes/{uid} one like per account per idea
 *  weeks/{...}/ideas/{uid}/reports/{uid}
 *  doneIdeas/{id}                      implemented requests (written from Firebase Console)
 */
class FirebaseCommunityRepository(context: Context) : CommunityRepository {
    private val appContext = context.applicationContext

    private fun firebaseApp() = FirebaseSetup.app(appContext)
        ?: throw CommunityUnavailableException()

    private fun auth(): FirebaseAuth = FirebaseAuth.getInstance(firebaseApp())

    private fun db(): FirebaseFirestore = FirebaseFirestore.getInstance(firebaseApp())

    override suspend fun signIn(): String {
        val auth = auth()
        auth.currentUser?.let { return it.uid }
        val result = auth.signInAnonymously().awaitResult()
        return result.user?.uid ?: throw CommunityUnavailableException()
    }

    override suspend fun saveIdentity(nickname: String, avatarId: String): Result<Unit> = runCatching {
        val uid = signIn()
        val firestore = db()
        val cleanNickname = nickname.trim()
        val key = IdeaRules.nicknameKey(cleanNickname)
        val userRef = firestore.collection("users").document(uid)
        val newNickRef = firestore.collection("nicknames").document(key)

        var oldKey = ""
        val saved = firestore.runTransaction { tx ->
            val userSnap = tx.get(userRef)
            oldKey = userSnap.getString("nicknameKey") ?: ""
            val holder = tx.get(newNickRef)
            if (holder.exists() && holder.getString("uid") != uid) {
                false
            } else {
                tx.set(
                    newNickRef,
                    mapOf(
                        "uid" to uid,
                        "nickname" to cleanNickname,
                        "nicknameKey" to key,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                tx.set(
                    userRef,
                    mapOf(
                        "nickname" to cleanNickname,
                        "nicknameKey" to key,
                        "avatar" to avatarId,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                true
            }
        }.awaitResult()

        if (!saved) throw NicknameTakenException()

        // Free the previous nickname reservation (best effort).
        if (oldKey.isNotBlank() && oldKey != key) {
            runCatching {
                val oldRef = firestore.collection("nicknames").document(oldKey)
                firestore.runTransaction { tx ->
                    val snap = tx.get(oldRef)
                    if (snap.exists() && snap.getString("uid") == uid) tx.delete(oldRef)
                    null
                }.awaitResult()
            }
        }
        // Keep the author label of this week's own idea in sync with the new identity.
        runCatching {
            val ideaRef = firestore.collection("weeks").document(Weeks.weekId())
                .collection("ideas").document(uid)
            firestore.runTransaction { tx ->
                if (tx.get(ideaRef).exists()) {
                    tx.update(
                        ideaRef,
                        mapOf(
                            "authorNickname" to cleanNickname,
                            "authorAvatar" to avatarId,
                        ),
                    )
                }
                null
            }.awaitResult()
        }
        Unit
    }

    override suspend fun submitIdea(text: String, nickname: String, avatarId: String): Result<Unit> = runCatching {
        val uid = signIn()
        val firestore = db()
        val week = Weeks.weekId()
        val ideaRef = firestore.collection("weeks").document(week).collection("ideas").document(uid)
        val created = firestore.runTransaction { tx ->
            val existing = tx.get(ideaRef)
            if (existing.exists()) {
                false
            } else {
                tx.set(
                    ideaRef,
                    mapOf(
                        "text" to text.trim(),
                        "authorUid" to uid,
                        "authorNickname" to nickname.trim(),
                        "authorAvatar" to avatarId,
                        "likeCount" to 0,
                        "status" to IdeaStatus.OPEN,
                        "doneVersion" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "reportCount" to 0,
                        "hidden" to false,
                    ),
                )
                true
            }
        }.awaitResult()
        if (!created) throw IdeaAlreadySubmittedException()
        Unit
    }

    override suspend fun loadWeek(weekId: String): Result<List<CommunityIdea>> = runCatching {
        val uid = signIn()
        val firestore = db()
        val snapshot = firestore.collection("weeks").document(weekId).collection("ideas")
            .whereEqualTo("hidden", false)
            .get()
            .awaitResult()
        val ideas = ArrayList<CommunityIdea>()
        for (doc in snapshot.documents) {
            val idea = parseIdea(doc, weekId) ?: continue
            val liked = runCatching {
                doc.reference.collection("likes").document(uid).get().awaitResult().exists()
            }.getOrDefault(false)
            ideas.add(idea.copy(likedByMe = liked))
        }
        ideas
    }

    override suspend fun setLike(idea: CommunityIdea, liked: Boolean): Result<Unit> = runCatching {
        val uid = signIn()
        val firestore = db()
        val ideaRef = firestore.collection("weeks").document(idea.weekId)
            .collection("ideas").document(idea.id)
        val likeRef = ideaRef.collection("likes").document(uid)
        firestore.runTransaction { tx ->
            val ideaSnap = tx.get(ideaRef)
            if (!ideaSnap.exists()) return@runTransaction null
            val likeSnap = tx.get(likeRef)
            val current = ideaSnap.getLong("likeCount")?.toInt() ?: 0
            val addLike = liked && !likeSnap.exists()
            val authorUid = ideaSnap.getString("authorUid") ?: ideaRef.id
            val notifRef = if (addLike && authorUid != uid) {
                firestore.collection("users").document(authorUid)
                    .collection("notifications").document("like_${ideaRef.id}_$uid")
            } else null
            val notifSnap = notifRef?.let { tx.get(it) }
            val actorSnap = if (notifRef != null && notifSnap?.exists() == false) {
                tx.get(firestore.collection("users").document(uid))
            } else null
            if (addLike) {
                tx.set(likeRef, mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
                tx.update(ideaRef, "likeCount", current + 1)
                if (notifRef != null && notifSnap?.exists() == false) {
                    val text = (ideaSnap.getString("text") ?: idea.text).trim().take(120)
                    tx.set(
                        notifRef,
                        notificationFields(
                            actorUid = uid,
                            type = NotificationType.LIKE,
                            ideaId = ideaRef.id,
                            weekId = idea.weekId,
                            ideaText = text,
                            actorNickname = actorSnap?.getString("nickname").orEmpty(),
                            actorAvatar = Avatars.normalize(actorSnap?.getString("avatar")),
                        ),
                    )
                }
            } else if (!liked && likeSnap.exists()) {
                tx.delete(likeRef)
                tx.update(ideaRef, "likeCount", (current - 1).coerceAtLeast(0))
            }
            null
        }.awaitResult()
        Unit
    }

    override suspend fun reportIdea(idea: CommunityIdea): Result<Unit> = runCatching {
        val uid = signIn()
        val firestore = db()
        val ideaRef = firestore.collection("weeks").document(idea.weekId)
            .collection("ideas").document(idea.id)
        val reportRef = ideaRef.collection("reports").document(uid)
        firestore.runTransaction { tx ->
            val reportSnap = tx.get(reportRef)
            if (reportSnap.exists()) return@runTransaction null
            val ideaSnap = tx.get(ideaRef)
            if (!ideaSnap.exists()) return@runTransaction null
            val count = (ideaSnap.getLong("reportCount")?.toInt() ?: 0) + 1
            tx.set(reportRef, mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
            val updates = mutableMapOf<String, Any>("reportCount" to count)
            if (count >= IdeaRules.MAX_REPORTS) updates["hidden"] = true
            tx.update(ideaRef, updates)
            null
        }.awaitResult()
        Unit
    }

    override suspend fun loadComments(idea: CommunityIdea): Result<List<CommunityComment>> = runCatching {
        signIn()
        val snapshot = db().collection("weeks").document(idea.weekId)
            .collection("ideas").document(idea.id)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(100)
            .get()
            .awaitResult()
        snapshot.documents.mapNotNull { doc ->
            val text = doc.getString("text")?.trim().orEmpty()
            if (text.isEmpty()) return@mapNotNull null
            CommunityComment(
                id = doc.id,
                ideaId = idea.id,
                weekId = idea.weekId,
                text = text,
                authorUid = doc.getString("authorUid").orEmpty(),
                authorNickname = doc.getString("authorNickname").orEmpty(),
                authorAvatar = Avatars.normalize(doc.getString("authorAvatar")),
                createdAt = readTimestamp(doc.get("createdAt")),
            )
        }
    }

    override suspend fun addComment(
        idea: CommunityIdea,
        text: String,
        nickname: String,
        avatarId: String,
    ): Result<Unit> = runCatching {
        val uid = signIn()
        val firestore = db()
        val commentRef = firestore.collection("weeks").document(idea.weekId)
            .collection("ideas").document(idea.id)
            .collection("comments").document()
        val batch = firestore.batch()
        batch.set(
            commentRef,
            mapOf(
                "text" to text.trim(),
                "authorUid" to uid,
                "authorNickname" to nickname.trim(),
                "authorAvatar" to avatarId,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        )
        if (idea.authorUid.isNotBlank() && idea.authorUid != uid) {
            val notifRef = firestore.collection("users").document(idea.authorUid)
                .collection("notifications").document("comment_${commentRef.id}")
            batch.set(
                notifRef,
                notificationFields(
                    actorUid = uid,
                    type = NotificationType.COMMENT,
                    ideaId = idea.id,
                    weekId = idea.weekId,
                    ideaText = idea.text.trim().take(120),
                    actorNickname = nickname,
                    actorAvatar = avatarId,
                    commentText = text.trim().take(200),
                    commentId = commentRef.id,
                ),
            )
        }
        batch.commit().awaitResult()
        Unit
    }

    override suspend fun deleteComment(comment: CommunityComment): Result<Unit> = runCatching {
        signIn()
        db().collection("weeks").document(comment.weekId)
            .collection("ideas").document(comment.ideaId)
            .collection("comments").document(comment.id)
            .delete()
            .awaitResult()
        Unit
    }

    override suspend fun loadNotifications(): Result<List<AppNotification>> = runCatching {
        val uid = signIn()
        val snapshot = db().collection("users").document(uid).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .awaitResult()
        snapshot.documents.mapNotNull { doc ->
            val type = doc.getString("type") ?: return@mapNotNull null
            AppNotification(
                id = doc.id,
                type = type,
                ideaId = doc.getString("ideaId").orEmpty(),
                weekId = doc.getString("weekId").orEmpty(),
                ideaText = doc.getString("ideaText").orEmpty(),
                actorUid = doc.getString("actorUid").orEmpty(),
                actorNickname = doc.getString("actorNickname").orEmpty(),
                actorAvatar = Avatars.normalize(doc.getString("actorAvatar")),
                commentText = doc.getString("commentText").orEmpty(),
                commentId = doc.getString("commentId").orEmpty(),
                doneVersion = doc.getString("doneVersion").orEmpty(),
                read = doc.getBoolean("read") ?: false,
                createdAt = readTimestamp(doc.get("createdAt")),
            )
        }
    }

    override suspend fun markNotificationRead(id: String): Result<Unit> = runCatching {
        val uid = signIn()
        db().collection("users").document(uid).collection("notifications")
            .document(id).update("read", true).awaitResult()
        Unit
    }

    override suspend fun markAllNotificationsRead(): Result<Unit> = runCatching {
        val uid = signIn()
        val firestore = db()
        val snapshot = firestore.collection("users").document(uid).collection("notifications")
            .whereEqualTo("read", false)
            .limit(100)
            .get()
            .awaitResult()
        if (snapshot.isEmpty) return@runCatching
        val batch = firestore.batch()
        for (doc in snapshot.documents) batch.update(doc.reference, "read", true)
        batch.commit().awaitResult()
        Unit
    }

    override suspend fun ensureOwnNotifications(
        ideas: List<CommunityIdea>,
        winner: CommunityIdea?,
        winnerWeekId: String,
    ): Result<Unit> = runCatching {
        val uid = signIn()
        val firestore = db()
        val items = LinkedHashMap<String, Map<String, Any?>>()
        for (idea in ideas) {
            if (idea.authorUid != uid) continue
            when (idea.status) {
                IdeaStatus.IN_PROGRESS -> items["status_in_progress_${idea.id}"] = notificationFields(
                    actorUid = uid,
                    type = NotificationType.IN_PROGRESS,
                    ideaId = idea.id,
                    weekId = idea.weekId,
                    ideaText = idea.text.trim().take(120),
                )
                IdeaStatus.DONE -> items["status_done_${idea.id}_${idea.doneVersion}"] = notificationFields(
                    actorUid = uid,
                    type = NotificationType.DONE,
                    ideaId = idea.id,
                    weekId = idea.weekId,
                    ideaText = idea.text.trim().take(120),
                    doneVersion = idea.doneVersion,
                )
            }
        }
        if (winner != null && winner.authorUid == uid) {
            items["winner_${winnerWeekId}_${winner.id}"] = notificationFields(
                actorUid = uid,
                type = NotificationType.WINNER,
                ideaId = winner.id,
                weekId = winnerWeekId,
                ideaText = winner.text.trim().take(120),
            )
        }
        for ((notifId, fields) in items) {
            val ref = firestore.collection("users").document(uid)
                .collection("notifications").document(notifId)
            firestore.runTransaction { tx ->
                if (!tx.get(ref).exists()) tx.set(ref, fields)
                null
            }.awaitResult()
        }
        Unit
    }

    override suspend fun loadDoneIdeas(): Result<List<DoneIdea>> = runCatching {
        signIn()
        val snapshot = db().collection("doneIdeas")
            .orderBy("doneAt", Query.Direction.DESCENDING)
            .limit(100)
            .get()
            .awaitResult()
        snapshot.documents.mapNotNull { doc ->
            val text = doc.getString("text")?.trim().orEmpty()
            if (text.isEmpty()) return@mapNotNull null
            DoneIdea(
                id = doc.id,
                text = text,
                authorNickname = doc.getString("authorNickname").orEmpty(),
                authorAvatar = Avatars.normalize(doc.getString("authorAvatar")),
                likeCount = (doc.getLong("likeCount") ?: 0L).toInt(),
                doneVersion = doc.getString("doneVersion").orEmpty(),
                weekId = doc.getString("weekId").orEmpty(),
                doneAt = readTimestamp(doc.get("doneAt")),
            )
        }
    }

    private fun parseIdea(doc: com.google.firebase.firestore.DocumentSnapshot, weekId: String): CommunityIdea? {
        val text = doc.getString("text")?.trim().orEmpty()
        if (text.isEmpty()) return null
        return CommunityIdea(
            id = doc.id,
            weekId = weekId,
            text = text,
            authorUid = doc.getString("authorUid") ?: doc.id,
            authorNickname = doc.getString("authorNickname").orEmpty(),
            authorAvatar = Avatars.normalize(doc.getString("authorAvatar")),
            likeCount = (doc.getLong("likeCount") ?: 0L).toInt(),
            status = doc.getString("status") ?: IdeaStatus.OPEN,
            doneVersion = doc.getString("doneVersion").orEmpty(),
            createdAt = readTimestamp(doc.get("createdAt")),
            reportCount = (doc.getLong("reportCount") ?: 0L).toInt(),
            hidden = doc.getBoolean("hidden") ?: false,
        )
    }

    private fun notificationFields(
        actorUid: String,
        type: String,
        ideaId: String,
        weekId: String,
        ideaText: String,
        actorNickname: String = "",
        actorAvatar: String = Avatars.DEFAULT,
        commentText: String = "",
        commentId: String = "",
        doneVersion: String = "",
    ): Map<String, Any?> = mapOf(
        "type" to type,
        "ideaId" to ideaId,
        "weekId" to weekId,
        "ideaText" to ideaText,
        "actorUid" to actorUid,
        "actorNickname" to actorNickname.trim(),
        "actorAvatar" to Avatars.normalize(actorAvatar),
        "commentText" to commentText,
        "commentId" to commentId,
        "doneVersion" to doneVersion,
        "read" to false,
        "createdAt" to FieldValue.serverTimestamp(),
    )

    private fun readTimestamp(value: Any?): Long = when (value) {
        is com.google.firebase.Timestamp -> value.toDate().time
        is Number -> value.toLong()
        else -> 0L
    }
}
