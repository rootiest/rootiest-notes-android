package me.mudkip.moememos.ui.page.settings

// The upstream build flavor's About rows in Settings: Moe Memos' own, moved here unchanged on 2026-11-11 so each flavor
// can have its own. The rootiest flavor's file of the same name has the Rootiest Notes rows.

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material.icons.outlined.Web
import androidx.compose.ui.platform.UriHandler
import me.mudkip.moememos.R
import me.mudkip.moememos.ext.string

fun LazyListScope.aboutItems(uriHandler: UriHandler) {
    item {
        SettingItem(icon = Icons.Outlined.Web, text = R.string.website.string) {
            uriHandler.openUri("https://memos.moe")
        }
    }

    item {
        SettingItem(icon = Icons.Outlined.Lock, text = R.string.privacy_policy.string) {
            uriHandler.openUri("https://memos.moe/privacy")
        }
    }

    item {
        SettingItem(icon = Icons.Outlined.Source, text = R.string.acknowledgements.string) {
            uriHandler.openUri("https://memos.moe/android-acknowledgements")
        }
    }

    item {
        SettingItem(
            icon = Icons.Outlined.BugReport,
            text = R.string.report_an_issue.string
        ) {
            uriHandler.openUri("https://github.com/mudkipme/MoeMemosAndroid/issues")
        }
    }
}
