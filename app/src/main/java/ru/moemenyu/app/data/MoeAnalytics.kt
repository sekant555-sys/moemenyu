package ru.moemenyu.app.data

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.analytics.FirebaseAnalytics
import ru.moemenyu.app.BuildConfig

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
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            val appId = BuildConfig.FIREBASE_APP_ID
            if (appId.isBlank()) return@runCatching null
            val builder = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
            if (BuildConfig.FIREBASE_STORAGE_BUCKET.isNotBlank()) {
                builder.setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
            }
            FirebaseApp.initializeApp(appContext, builder.build())
        }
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
