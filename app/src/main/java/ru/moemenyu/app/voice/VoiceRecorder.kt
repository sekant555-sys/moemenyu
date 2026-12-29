package ru.moemenyu.app.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Records mono 16 kHz PCM from the microphone for tinyasr (caller must hold RECORD_AUDIO). */
object VoiceRecorder {
    @SuppressLint("MissingPermission")
    suspend fun record(seconds: Int = 5): FloatArray = withContext(Dispatchers.IO) {
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuf, sampleRate * 2),
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("Не удалось открыть микрофон")
        }
        val total = ShortArray(sampleRate * seconds)
        var filled = 0
        try {
            recorder.startRecording()
            val buf = ShortArray(1600)
            val deadline = System.currentTimeMillis() + seconds * 1000L
            while (filled < total.size && System.currentTimeMillis() < deadline) {
                val n = recorder.read(buf, 0, buf.size)
                if (n > 0) {
                    val copy = minOf(n, total.size - filled)
                    System.arraycopy(buf, 0, total, filled, copy)
                    filled += copy
                }
            }
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
        FloatArray(filled) { total[it] / 32768f }
    }
}
