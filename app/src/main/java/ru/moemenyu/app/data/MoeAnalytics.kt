package ru.moemenyu.app.data

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Thin wrapper around Firebase Analytics.
 *
 * Firebase is initialized manually from the values extracted from app/google-services.json
 * at build time. When the file is absent (e.g. a local build without Firebase config) or
 * Google Play Services is unavailable, every call becomes a safe no-op and the app keeps
 * working offline as before.
 */
class MoeAnalytics(context: Context) {
    private val appContext: Context = context.applicationContext
    private var firebaseReady = false
    private var firebaseInstance: FirebaseAnalytics? = null
    private var enabled: Boolean = true

    private fun firebase(): FirebaseAnalytics? {
        if (!firebaseReady) {
            firebaseReady = true
            firebaseInstance = initFirebase()
        }
        return firebaseInstance
    }

    private fun initFirebase(): FirebaseAnalytics? = runCatching {
        if (FirebaseSetup.app(appContext) == null) return@runCatching null
        FirebaseAnalytics.getInstance(appContext)
    }.getOrNull()

    /**
     * Called from Application.onCreate(): initialize Firebase before any Activity starts so the
     * SDK receives its lifecycle callbacks (otherwise the first screen_view is treated as
     * background and dropped). Collection stays off until setEnabled(enabled) is applied.
     */
    fun prepareForLifecycle() {
        if (!firebaseReady) firebase()
        runCatching { firebaseInstance?.setAnalyticsCollectionEnabled(false) }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        // Don't even initialize Firebase when analytics is off and has never been used.
        if (!firebaseReady && !value) return
        runCatching { firebase()?.setAnalyticsCollectionEnabled(value) }
    }

    fun track(event: AnalyticsEvent) {
        if (!enabled) return
        runCatching {
            val analytics = firebase() ?: return
            val bundle = Bundle()
            for ((key, value) in event.params) {
                when (value) {
                    is Int -> bundle.putInt(key, value)
                    is Long -> bundle.putLong(key, value)
                    is Double -> bundle.putDouble(key, value)
                    is Float -> bundle.putFloat(key, value)
                    is String -> bundle.putString(key, value)
                    is Boolean -> bundle.putString(key, if (value) "1" else "0")
                    else -> bundle.putString(key, value.toString())
                }
            }
            analytics.logEvent(event.name, bundle)
        }
    }
}
