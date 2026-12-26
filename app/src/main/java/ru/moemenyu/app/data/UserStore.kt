package ru.moemenyu.app.data

import android.content.Context
import java.io.File

/** Tiny file-based store: state.json lives in the app's private files dir (offline-only). */
class UserStore(context: Context) {
    private val file = File(context.filesDir, "user_state.json")

    fun load(): PersistedState {
        return try {
            if (!file.exists()) PersistedState()
            else UserStateCodec.decode(file.readText(Charsets.UTF_8)) ?: PersistedState()
        } catch (e: Exception) {
            PersistedState()
        }
    }

    fun save(state: PersistedState) {
        runCatching {
            val tmp = File(file.parentFile, "user_state.json.tmp")
            tmp.writeText(UserStateCodec.encode(state), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun clear() {
        runCatching { file.delete() }
    }
}
