package ru.moemenyu.app.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import ru.moemenyu.app.BuildConfig

/**
 * Single place where the default FirebaseApp is created from google-services.json values baked
 * into BuildConfig. Analytics, Auth and Firestore all share this app instance. When the build
 * has no Firebase config, [app] returns null and callers degrade gracefully.
 */
object FirebaseSetup {
    @Volatile
    private var cached: FirebaseApp? = null

    fun app(context: Context): FirebaseApp? {
        cached?.let { return it }
        val appContext = context.applicationContext
        val existing = runCatching { FirebaseApp.getApps(appContext).firstOrNull() }.getOrNull()
        if (existing != null) {
            cached = existing
            return existing
        }
        val appId = BuildConfig.FIREBASE_APP_ID
        if (appId.isBlank()) return null
        return runCatching {
            val builder = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID)
                .setGcmSenderId(BuildConfig.FIREBASE_SENDER_ID)
            if (BuildConfig.FIREBASE_STORAGE_BUCKET.isNotBlank()) {
                builder.setStorageBucket(BuildConfig.FIREBASE_STORAGE_BUCKET)
            }
            FirebaseApp.initializeApp(appContext, builder.build()).also { cached = it }
        }.getOrNull()
    }
}
