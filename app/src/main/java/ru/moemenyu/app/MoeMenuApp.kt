package ru.moemenyu.app

import android.app.Application
import ru.moemenyu.app.data.MoeAnalytics

class MoeMenuApp : Application() {
    val analytics: MoeAnalytics by lazy { MoeAnalytics(this) }

    override fun onCreate() {
        super.onCreate()
        // Initialize analytics before the first Activity so Firebase gets all lifecycle events.
        analytics.prepareForLifecycle()
    }
}
