package me.mudkip.moememos.ui.theme

// Rootiest Notes colors, added for the rootiest build flavor on 2026-11-11: Catppuccin, Latte when light and Mocha when
// dark, as on the other Rootiest apps. On Android 12 and later a setting switches back to wallpaper (dynamic) colors.
// The upstream flavor has a file of the same name whose hooks keep Moe Memos' own colors.

import android.content.Context
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders
import me.mudkip.moememos.R
import me.mudkip.moememos.ext.string
import me.mudkip.moememos.ui.page.settings.SettingSwitchItem
import me.mudkip.moememos.widget.WidgetUpdater

// ── Palettes ──────────────────────────────────────────────────────────────────────────────────────────────────────

private class Catppuccin(
    val base: Color,
    val mantle: Color,
    val crust: Color,
    val surface0: Color,
    val surface1: Color,
    val overlay0: Color,
    val subtext0: Color,
    val text: Color,
    val mauve: Color,
    val lavender: Color,
    val blue: Color,
    val teal: Color,
    val red: Color,
)

private val Latte = Catppuccin(
    base = Color(0xFFEFF1F5),
    mantle = Color(0xFFE6E9EF),
    crust = Color(0xFFDCE0E8),
    surface0 = Color(0xFFCCD0DA),
    surface1 = Color(0xFFBCC0CC),
    overlay0 = Color(0xFF9CA0B0),
    subtext0 = Color(0xFF6C6F85),
    text = Color(0xFF4C4F69),
    mauve = Color(0xFF8839EF),
    lavender = Color(0xFF7287FD),
    blue = Color(0xFF1E66F5),
    teal = Color(0xFF179299),
    red = Color(0xFFD20F39),
)

private val Mocha = Catppuccin(
    base = Color(0xFF1E1E2E),
    mantle = Color(0xFF181825),
    crust = Color(0xFF11111B),
    surface0 = Color(0xFF313244),
    surface1 = Color(0xFF45475A),
    overlay0 = Color(0xFF6C7086),
    subtext0 = Color(0xFFA6ADC8),
    text = Color(0xFFCDD6F4),
    mauve = Color(0xFFCBA6F7),
    lavender = Color(0xFFB4BEFE),
    blue = Color(0xFF89B4FA),
    teal = Color(0xFF94E2D5),
    red = Color(0xFFF38BA8),
)

// ── Color schemes ─────────────────────────────────────────────────────────────────────────────────────────────────

// Material roles from a Catppuccin flavor: mauve is the accent, containers are the accent mixed into base, and the
// surface containers step through Catppuccin's layers (cards use the highest: surface0 on Mocha, a light gray on Latte).
private fun Catppuccin.scheme(dark: Boolean, inverse: Catppuccin): ColorScheme {
    fun tint(color: Color, amount: Float) = lerp(base, color, amount)
    val onAccent = if (dark) crust else base
    val mix = if (dark) 0.3f else 0.2f
    return (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = mauve,
        onPrimary = onAccent,
        primaryContainer = tint(mauve, mix),
        onPrimaryContainer = text,
        inversePrimary = inverse.mauve,
        secondary = blue,
        onSecondary = onAccent,
        secondaryContainer = tint(lavender, mix),
        onSecondaryContainer = text,
        tertiary = teal,
        onTertiary = onAccent,
        tertiaryContainer = tint(teal, mix),
        onTertiaryContainer = text,
        error = red,
        onError = onAccent,
        errorContainer = tint(red, mix),
        onErrorContainer = text,
        background = base,
        onBackground = text,
        surface = base,
        onSurface = text,
        surfaceVariant = surface0,
        onSurfaceVariant = subtext0,
        surfaceTint = mauve,
        inverseSurface = text,
        inverseOnSurface = base,
        outline = overlay0,
        outlineVariant = surface1,
        surfaceDim = crust,
        surfaceBright = if (dark) surface1 else base,
        surfaceContainerLowest = if (dark) crust else lerp(base, Color.White, 0.6f),
        surfaceContainerLow = mantle,
        surfaceContainer = if (dark) lerp(base, surface0, 0.5f) else lerp(mantle, crust, 0.5f),
        surfaceContainerHigh = if (dark) lerp(base, surface0, 0.75f) else crust,
        surfaceContainerHighest = if (dark) surface0 else lerp(crust, surface0, 0.35f),
    )
}

private val LightScheme = Latte.scheme(dark = false, inverse = Mocha)
private val DarkScheme = Mocha.scheme(dark = true, inverse = Latte)

// ── Wallpaper-colors setting ──────────────────────────────────────────────────────────────────────────────────────

private const val PREFERENCES = "rootiest"
private const val WALLPAPER_COLORS = "wallpaper_colors"

// Wallpaper colors exist from Android 12.
private val wallpaperColorsAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

// Read once per process, synchronously, so the first frame already has the right colors; every activity shares it.
private var wallpaperColorsState: MutableState<Boolean>? = null

private fun wallpaperColors(context: Context): MutableState<Boolean> = wallpaperColorsState
    ?: mutableStateOf(
        wallpaperColorsAvailable &&
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getBoolean(WALLPAPER_COLORS, false)
    ).also { wallpaperColorsState = it }

private fun setWallpaperColors(context: Context, enabled: Boolean) {
    wallpaperColors(context).value = enabled
    context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit { putBoolean(WALLPAPER_COLORS, enabled) }
    WidgetUpdater.updateWidgets(context)
}

// ── Hooks ─────────────────────────────────────────────────────────────────────────────────────────────────────────

/** The app's color scheme, or null for upstream's choice (here: wallpaper colors, when the setting asks for them). */
@Composable
fun brandColorScheme(darkTheme: Boolean, dynamicColor: Boolean): ColorScheme? {
    if (dynamicColor && wallpaperColors(LocalContext.current).value) return null
    return if (darkTheme) DarkScheme else LightScheme
}

/** The widgets' colors, or null for upstream's (here: wallpaper colors, when the setting asks for them). */
fun brandWidgetColors(context: Context): ColorProviders? =
    if (wallpaperColors(context).value) null else ColorProviders(light = LightScheme, dark = DarkScheme)

/** The wallpaper-colors switch in Settings > Preferences; nothing before Android 12, which has no wallpaper colors. */
@Composable
fun BrandColorsSetting() {
    if (!wallpaperColorsAvailable) return
    val context = LocalContext.current
    SettingSwitchItem(
        icon = Icons.Outlined.Palette,
        text = R.string.wallpaper_colors.string,
        subtitle = R.string.wallpaper_colors_summary.string,
        checked = wallpaperColors(context).value,
        onCheckedChange = { setWallpaperColors(context, it) },
    )
}
