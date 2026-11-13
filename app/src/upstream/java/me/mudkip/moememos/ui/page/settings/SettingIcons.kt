package me.mudkip.moememos.ui.page.settings

// The upstream build flavor's Settings icons: Moe Memos' own Material icons, moved behind this object on 2026-11-12 so
// each flavor can draw its own. The rootiest flavor's file of the same name has the Rootiest Notes icons.

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Save
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

object SettingIcons {
    val localAccount: ImageVector @Composable get() = Icons.Outlined.Home
    val addAccount: ImageVector @Composable get() = Icons.Outlined.PersonAdd
    val selected: ImageVector @Composable get() = Icons.Outlined.Check
    val language: ImageVector @Composable get() = Icons.Outlined.Language
    val editGesture: ImageVector @Composable get() = Icons.Outlined.Edit
    val autosave: ImageVector @Composable get() = Icons.Outlined.Save
    val archived: ImageVector @Composable get() = Icons.Outlined.Archive
    val appLock: ImageVector @Composable get() = Icons.Outlined.Lock
    val clientCertificate: ImageVector @Composable get() = Icons.Outlined.Lock
    val removeClientCertificate: ImageVector @Composable get() = Icons.Outlined.Lock
}
