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
            if (liked && !likeSnap.exists()) {
                tx.set(likeRef, mapOf("uid" to uid, "createdAt" to FieldValue.serverTimestamp()))
                tx.update(ideaRef, "likeCount", current + 1)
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
        val commentRef = db().collection("weeks").document(idea.weekId)
            .collection("ideas").document(idea.id)
            .collection("comments").document()
        commentRef.set(
            mapOf(
                "text" to text.trim(),
                "authorUid" to uid,
                "authorNickname" to nickname.trim(),
                "authorAvatar" to avatarId,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).awaitResult()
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

    private fun readTimestamp(value: Any?): Long = when (value) {
        is com.google.firebase.Timestamp -> value.toDate().time
        is Number -> value.toLong()
        else -> 0L
    }
}
