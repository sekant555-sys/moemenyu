import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// google-services.json is optional (gitignored). When present, the official plugin generates
// the google_app_id / google_api_key resources required by Firebase Analytics; otherwise the
// app still builds and analytics stays inactive.
if (file("google-services.json").isFile) {
    apply(plugin = "com.google.gms.google-services")
}

val appVersionName = providers.gradleProperty("APP_VERSION_NAME").orElse("1.0")
val appVersionCode = providers.gradleProperty("APP_VERSION_CODE").orElse("1").map { it.toInt() }
val appId = "ru.moemenyu.app"

data class FirebaseClientConfig(
    val appId: String = "",
    val apiKey: String = "",
    val projectId: String = "",
    val senderId: String = "",
    val storageBucket: String = "",
)

/**
 * Reads app/google-services.json at build time (if present) and turns it into BuildConfig fields.
 * Firebase is then initialized manually in MoeAnalytics, so the project builds and works even
 * without google-services.json (analytics is simply inactive in such builds).
 */
fun readFirebaseConfig(): FirebaseClientConfig {
    val file = file("google-services.json")
    if (!file.isFile) return FirebaseClientConfig()
    return runCatching {
        @Suppress("UNCHECKED_CAST")
        val root = JsonSlurper().parse(file, "UTF-8") as Map<String, Any?>
        val projectInfo = root["project_info"] as? Map<String, Any?> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val clients = root["client"] as? List<Map<String, Any?>> ?: emptyList()
        val client = clients.firstOrNull { c ->
            val info = c["client_info"] as? Map<String, Any?>
            val android = info?.get("android_client_info") as? Map<String, Any?>
            android?.get("package_name") == appId
        } ?: clients.firstOrNull() ?: return FirebaseClientConfig()
        val clientInfo = client["client_info"] as? Map<String, Any?> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val apiKey = ((client["api_key"] as? List<Map<String, Any?>>)?.firstOrNull()?.get("current_key") as? String).orEmpty()
        FirebaseClientConfig(
            appId = (clientInfo["mobilesdk_app_id"] as? String).orEmpty(),
            apiKey = apiKey,
            projectId = (projectInfo["project_id"] as? String).orEmpty(),
            senderId = (projectInfo["project_number"] as? String).orEmpty(),
            storageBucket = (projectInfo["storage_bucket"] as? String).orEmpty(),
        )
    }.getOrDefault(FirebaseClientConfig())
}

val firebaseConfig = readFirebaseConfig()

fun String.asBuildConfigString(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = appId
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = appId
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode.get()
        versionName = appVersionName.get()
        buildConfigField("String", "FIREBASE_APP_ID", firebaseConfig.appId.asBuildConfigString())
        buildConfigField("String", "FIREBASE_API_KEY", firebaseConfig.apiKey.asBuildConfigString())
        buildConfigField("String", "FIREBASE_PROJECT_ID", firebaseConfig.projectId.asBuildConfigString())
        buildConfigField("String", "FIREBASE_SENDER_ID", firebaseConfig.senderId.asBuildConfigString())
        buildConfigField("String", "FIREBASE_STORAGE_BUCKET", firebaseConfig.storageBucket.asBuildConfigString())
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.work)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    testImplementation(libs.junit)
    testImplementation(libs.json)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
