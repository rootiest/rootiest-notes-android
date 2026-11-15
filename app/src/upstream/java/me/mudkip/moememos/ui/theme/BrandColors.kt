package me.mudkip.moememos.ui.theme

// The upstream build flavor's side of the brand color hooks, added on 2026-11-11: every hook keeps Moe Memos' own
// colors, so this flavor builds Moe Memos as upstream ships it. The rootiest flavor's file of the same name has the
// Rootiest Notes colors.

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProviders

/** The app's color scheme, or null for upstream's choice. */
@Suppress("UNUSED_PARAMETER")
@Composable
fun brandColorScheme(darkTheme: Boolean, dynamicColor: Boolean): ColorScheme? = null

/** The widgets' colors, or null for upstream's. */
@Suppress("UNUSED_PARAMETER")
fun brandWidgetColors(context: Context): ColorProviders? = null

/** The activity chart's busiest color, or null for upstream's. */
@Composable
fun brandHeatmapAccent(): Color? = null

/** A brand colors setting in Settings > Preferences: none here. */
@Composable
fun BrandColorsSetting() = Unit
