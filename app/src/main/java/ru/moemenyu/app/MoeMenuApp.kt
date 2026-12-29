package ru.moemenyu.app

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import ru.moemenyu.app.data.AnalyticsEvents
import ru.moemenyu.app.data.MoeAnalytics
import ru.moemenyu.app.data.NotificationPollWorker
import ru.moemenyu.app.data.NotificationsHelper
import java.util.concurrent.TimeUnit

class MoeMenuApp : Application() {
    val analytics: MoeAnalytics by lazy { MoeAnalytics(this) }

    /** 0 = app process just started; every later foreground entry logs its own app_open. */
    private var foregroundStarts = 0

    override fun onCreate() {
        super.onCreate()
        // Initialize analytics before the first Activity so Firebase gets all lifecycle events.
        analytics.prepareForLifecycle()
        NotificationsHelper.ensureChannel(this)
        scheduleNotificationPoll()
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                // First start is logged by AppViewModel.init after the stored analytics setting
                // is applied; returning from background is a new app_open too.
                if (foregroundStarts > 0) analytics.track(AnalyticsEvents.appOpen())
                foregroundStarts++
            }
        })
    }

    private fun scheduleNotificationPoll() {
        val request = PeriodicWorkRequestBuilder<NotificationPollWorker>(30, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        runCatching {
            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "community_notifications",
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
