package ru.moemenyu.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Opens an external link (GitHub release page / APK download) in the browser. */
fun openExternalUrl(context: Context, url: String): Boolean =
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)
