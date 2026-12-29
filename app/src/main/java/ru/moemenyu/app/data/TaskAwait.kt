package ru.moemenyu.app.data

import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Minimal await for Google Play Services Task without an extra coroutines artifact. */
suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        if (!cont.isActive) return@addOnCompleteListener
        val exception = task.exception
        if (exception != null) {
            cont.resumeWithException(exception)
        } else {
            @Suppress("UNCHECKED_CAST")
            cont.resume(task.result as T)
        }
    }
}
