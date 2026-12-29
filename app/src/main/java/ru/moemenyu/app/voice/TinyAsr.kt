package ru.moemenyu.app.voice

/**
 * Thin JNI bridge to the bundled tinyasr library (libtinyasr_jni.so, arm64-v8a only).
 * All calls are wrapped by [VoiceModelManager]; when the native library is missing
 * (e.g. a 32-bit device) [available] is false and the UI shows a friendly message.
 */
object TinyAsr {
    val available: Boolean = runCatching { System.loadLibrary("tinyasr_jni") }.isSuccess

    fun version(): Int = if (available) runCatching { nativeVersion() }.getOrDefault(-1) else -1

    fun load(asrPath: String, vadPath: String): String =
        if (!available) "Голосовой ввод не поддерживается на этом устройстве"
        else runCatching { nativeLoad(asrPath, vadPath) }.getOrElse { it.message ?: "Не удалось загрузить модель" }

    /** Decodes mono 16 kHz float PCM in [-1, 1] and returns tinyasr JSON lines. */
    fun decode(pcm: FloatArray, lang: String = "ru"): String =
        if (!available) "" else runCatching { nativeDecode(pcm, lang) }.getOrDefault("")

    private external fun nativeVersion(): Int
    private external fun nativeLoad(asrPath: String, vadPath: String): String
    private external fun nativeDecode(pcm: FloatArray, lang: String): String
}
