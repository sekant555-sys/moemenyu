package ru.moemenyu.app.voice

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Extracts the bundled tinyasr language pack and Silero VAD from assets on first use
 * and loads them through JNI once per process. The Gradle/aapt build transparently
 * decompresses `.gz` assets and drops the extension, so asset names here have no `.gz`.
 */
object VoiceModelManager {
    private val mutex = Mutex()

    @Volatile
    private var loaded = false

    suspend fun ensureLoaded(context: Context): Result<Unit> = mutex.withLock {
        if (loaded) return@withLock Result.success(Unit)
        withContext(Dispatchers.IO) {
            runCatching {
                check(TinyAsr.available) { "Голосовой ввод не поддерживается на этом устройстве" }
                val dir = File(context.filesDir, "voice_model").apply { mkdirs() }
                val asr = File(dir, "en-ru-uk.tzf")
                val vad = File(dir, "silero_vad.onnx")
                if (!asr.isFile || asr.length() == 0L) extract(context, "voice/en-ru-uk.tzf", asr)
                if (!vad.isFile || vad.length() == 0L) extract(context, "voice/silero_vad.onnx", vad)
                val res = TinyAsr.load(asr.absolutePath, vad.absolutePath)
                check(res == "OK") { res }
                loaded = true
            }
        }
    }

    private fun extract(context: Context, assetPath: String, dest: File) {
        val tmp = File(dest.parentFile, dest.name + ".tmp")
        context.assets.open(assetPath).use { input ->
            tmp.outputStream().use { out -> input.copyTo(out) }
        }
        if (dest.exists()) dest.delete()
        if (!tmp.renameTo(dest)) {
            tmp.copyTo(dest, overwrite = true)
            tmp.delete()
        }
    }
}
