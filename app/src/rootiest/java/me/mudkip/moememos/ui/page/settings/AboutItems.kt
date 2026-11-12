package me.mudkip.moememos.ui.page.settings

// The About rows in Settings for Rootiest Notes, added for the rootiest build flavor on 2026-11-11 in place of Moe Memos'
// (the upstream flavor's file of the same name): where the app comes from, its source code (GPLv3), the Rootiest
// privacy notices, upstream's acknowledgements (this build adds no libraries), and a support desk ticket for problems.

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material.icons.outlined.Web
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.UriHandler
import androidx.core.content.pm.PackageInfoCompat
import me.mudkip.moememos.R
import me.mudkip.moememos.ext.string

private const val UPSTREAM = "https://memos.moe"
private const val SOURCE = "https://git.rootiest.dev/rootiest/rootiest-notes-android"
private const val PRIVACY = "https://rootiest.com/privacy/notes-app"
private const val ACKNOWLEDGEMENTS = "https://memos.moe/android-acknowledgements"
private const val SUPPORT = "https://support.rootiest.dev/new"

fun LazyListScope.aboutItems(uriHandler: UriHandler) {
    item {
        SettingItem(icon = Icons.Outlined.Web, text = R.string.based_on_moe_memos.string, subtitle = "memos.moe") {
            uriHandler.openUri(UPSTREAM)
        }
    }

    item {
        SettingItem(icon = Icons.Outlined.Code, text = R.string.source_code.string, subtitle = "GNU GPL v3") {
            uriHandler.openUri(SOURCE)
        }
    }

    item {
        SettingItem(icon = Icons.Outlined.Lock, text = R.string.privacy_policy.string) {
            uriHandler.openUri(PRIVACY)
        }
    }

    item {
        SettingItem(icon = Icons.Outlined.Source, text = R.string.acknowledgements.string) {
            uriHandler.openUri(ACKNOWLEDGEMENTS)
        }
    }

    item {
        val context = LocalContext.current
        SettingItem(icon = Icons.Outlined.BugReport, text = R.string.report_an_issue.string) {
            uriHandler.openUri(reportLink(context))
        }
    }
}

// A new support desk ticket about the Notes service, filled in with the app, Android and device versions. The desk only
// fills in its form from these; the person still reads it, describes the problem and sends it.
private fun reportLink(context: Context): String {
    @Suppress("DEPRECATION") // the flags overload is Android 13+; this one still works there
    val app = context.packageManager.getPackageInfo(context.packageName, 0)
    val body = """
        **App:** Rootiest Notes ${app.versionName} (${PackageInfoCompat.getLongVersionCode(app)})
        **Android:** ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
        **Device:** ${Build.MANUFACTURER} ${Build.MODEL}

        **What happened?**


    """.trimIndent()
    return Uri.parse(SUPPORT).buildUpon()
        .appendQueryParameter("category", "problem")
        .appendQueryParameter("service", "notes")
        .appendQueryParameter("subject", "Rootiest Notes for Android: ")
        .appendQueryParameter("body", body)
        .build()
        .toString()
}
