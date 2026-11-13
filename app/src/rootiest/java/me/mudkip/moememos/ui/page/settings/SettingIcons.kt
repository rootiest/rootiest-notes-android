package me.mudkip.moememos.ui.page.settings

// The Settings icons for Rootiest Notes, added for the rootiest build flavor on 2026-11-12 in place of Moe Memos'
// Material icons (the upstream flavor's file of the same name): Tabler Icons outlines, as in other Rootiest projects.
// The drawables are app/src/rootiest/res/drawable/ic_tabler_*.xml.

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import me.mudkip.moememos.R

object SettingIcons {
    val localAccount: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_home)
    val addAccount: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_user_plus)
    val selected: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_check)
    val language: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_language)
    val editGesture: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_pencil)
    val autosave: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_device_floppy)
    val archived: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_archive)
    val appLock: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_lock)
    val clientCertificate: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_certificate)
    val removeClientCertificate: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_certificate_off)

    // the rootiest flavor's own rows
    val colors: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_palette)
    val version: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_info_circle)
    val website: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_world_www)
    val sourceCode: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_code)
    val privacyPolicy: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_shield_lock)
    val acknowledgements: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_license)
    val reportAnIssue: ImageVector @Composable get() = tabler(R.drawable.ic_tabler_bug)

    @Composable
    private fun tabler(id: Int): ImageVector = ImageVector.vectorResource(id)
}
