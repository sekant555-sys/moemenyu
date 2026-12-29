package ru.moemenyu.app.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Background check for new likes/comments (no server push on the free plan).
 * Runs about every 30 minutes with network; shows one local system notification for new items.
 */
class NotificationPollWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val state = UserStore(ctx).load()
        if (!state.identity.hasNickname) return Result.success()
        val notifications = FirebaseCommunityRepository(ctx).loadNotifications().getOrNull()
            ?: return Result.success()
        val prefs = ctx.getSharedPreferences("community_notifications", Context.MODE_PRIVATE)
        val seen = prefs.getStringSet("seen_ids", emptySet()).orEmpty().toMutableSet()
        val fresh = notifications.filter { !it.read && it.id !in seen }
        if (fresh.isNotEmpty()) NotificationsHelper.showNewNotifications(ctx, fresh)
        val keep = (seen + notifications.map { it.id }).toList().takeLast(200).toSet()
        prefs.edit().putStringSet("seen_ids", keep).apply()
        return Result.success()
    }
}
