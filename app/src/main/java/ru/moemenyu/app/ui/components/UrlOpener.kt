package ru.moemenyu.app.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri

/** Opens an external link (GitHub release page / APK download) in the browser/chooser. */
fun openExternalUrl(context: Context, url: String): Boolean =
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

/**
 * Opens a web page strictly in a browser, bypassing the native «Магнит» app even if it
 * registered itself for https://magnit.ru links (Android App Links):
 * - handlers whose package or label mentions «Магнит»/«Magnit» are excluded;
 * - one browser -> launched directly via explicit component;
 * - several browsers -> system chooser containing only browsers.
 */
fun openInBrowser(context: Context, url: String): Boolean = runCatching {
    val uri = Uri.parse(url)
    val pm = context.packageManager
    val base = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
    // Do NOT use MATCH_DEFAULT_ONLY here: for a verified App Link domain (magnit.ru)
    // it filters the browser out when the link-owning app is not visible to us,
    // returning 0 handlers and making the fallback open the native app instead.
    val handlers: List<ResolveInfo> = runCatching {
        pm.queryIntentActivities(base, 0)
    }.getOrDefault(emptyList())

    fun isMagnitApp(info: ResolveInfo): Boolean {
        val pkg = info.activityInfo?.packageName.orEmpty()
        if (pkg.contains("magnit", ignoreCase = true)) return true
        val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault("")
        return label.contains("магнит", ignoreCase = true) || label.contains("magnit", ignoreCase = true)
    }

    val magnitHandlers = handlers.filter { isMagnitApp(it) }
    val browserHandlers = handlers.filterNot { isMagnitApp(it) }
    when {
        browserHandlers.size == 1 -> {
            val ai = browserHandlers.first().activityInfo
            val direct = Intent(Intent.ACTION_VIEW, uri)
                .setClassName(ai.packageName, ai.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(direct)
            true
        }
        browserHandlers.size > 1 -> {
            val excluded = magnitHandlers.mapNotNull { info ->
                info.activityInfo?.let { ComponentName(it.packageName, it.name) }
            }.toTypedArray()
            val target = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
            val chooser = Intent.createChooser(target, "Открыть на сайте magnit.ru")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (excluded.isNotEmpty()) chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, excluded)
            context.startActivity(chooser)
            true
        }
        else -> openExternalUrl(context, url)
    }
}.getOrDefault(false)
