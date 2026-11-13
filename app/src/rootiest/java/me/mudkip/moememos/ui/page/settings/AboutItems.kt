package me.mudkip.moememos.ui.page.settings

// The About rows in Settings for Rootiest Notes, added for the rootiest build flavor on 2026-11-11 in place of Moe Memos'
// (the upstream flavor's file of the same name): the app's version (added on 2026-11-12), where the app comes from, its
// source code (GPLv3), the Rootiest privacy notices, upstream's acknowledgements (this build adds no libraries, only
// Tabler Icons for these rows, credited in the README), and a support desk ticket for problems.

import android.content.Context
import android.content.pm.PackageInfo
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
        // not a link: it only shows the version, as Settings > About does in Rootiest Status
        val app = packageInfo(LocalContext.current)
        ListItem(
            headlineContent = { Text(R.string.version.string) },
            supportingContent = { Text("${app.versionName} (${PackageInfoCompat.getLongVersionCode(app)})") },
            leadingContent = { Icon(SettingIcons.version, contentDescription = null) },
            colors = ListItemDefaults.colors(
                supportingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                leadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }

    item {
        SettingItem(icon = SettingIcons.website, text = R.string.based_on_moe_memos.string, subtitle = "memos.moe") {
            uriHandler.openUri(UPSTREAM)
        }
    }

    item {
        SettingItem(icon = SettingIcons.sourceCode, text = R.string.source_code.string, subtitle = "GNU GPL v3") {
            uriHandler.openUri(SOURCE)
        }
    }

    item {
        SettingItem(icon = SettingIcons.privacyPolicy, text = R.string.privacy_policy.string) {
            uriHandler.openUri(PRIVACY)
        }
    }

    item {
        SettingItem(icon = SettingIcons.acknowledgements, text = R.string.acknowledgements.string) {
            uriHandler.openUri(ACKNOWLEDGEMENTS)
        }
    }

    item {
        val context = LocalContext.current
        SettingItem(icon = SettingIcons.reportAnIssue, text = R.string.report_an_issue.string) {
            uriHandler.openUri(reportLink(context))
        }
    }
}

// A new support desk ticket about the Notes service, filled in with the app, Android and device versions. The desk only
// fills in its form from these; the person still reads it, describes the problem and sends it.
private fun reportLink(context: Context): String {
    val app = packageInfo(context)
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

@Suppress("DEPRECATION") // the flags overload is Android 13+; this one still works there
private fun packageInfo(context: Context): PackageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
