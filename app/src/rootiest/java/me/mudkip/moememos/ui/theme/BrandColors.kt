package me.mudkip.moememos.ui.theme

// Rootiest Notes colors, added for the rootiest build flavor on 2026-11-11: the Rootiest palette every Rootiest
// service shares (rootiest-icons themes/palette.toml), Catppuccin Mocha with the green accent when dark and Latte with
// the flamingo accent when light. The roles follow its Memos theme (themes/memos.css), so the app matches
// notes.rootiest.com. On Android 12 and later a setting switches back to wallpaper (dynamic) colors.
// The upstream flavor has a file of the same name whose hooks keep Moe Memos' own colors.

import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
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
import me.mudkip.moememos.ui.page.settings.SettingIcons
import me.mudkip.moememos.ui.page.settings.SettingSwitchItem
import me.mudkip.moememos.widget.WidgetUpdater

// ── Palette ───────────────────────────────────────────────────────────────────────────────────────────────────────

// One mode of the Rootiest palette: the Catppuccin colors it uses and its roles ([roles.*] in palette.toml).
private class Mode(
    val base: Color,
    val mantle: Color,
    val crust: Color,
    val surface0: Color,
    val surface1: Color,
    val overlay0: Color,
    val subtext0: Color,
    val text: Color,
    val red: Color,
    val teal: Color,
    val accent: Color,      // fills: buttons, highlights, badges
    val onAccent: Color,    // text on an accent fill
    val accentText: Color,  // accent-colored text on base
    val link: Color,
)

private val Dark = Mode(
    base = Color(0xFF1E1E2E),
    mantle = Color(0xFF181825),
    crust = Color(0xFF11111B),
    surface0 = Color(0xFF313244),
    surface1 = Color(0xFF45475A),
    overlay0 = Color(0xFF6C7086),
    subtext0 = Color(0xFFA6ADC8),
    text = Color(0xFFCDD6F4),
    red = Color(0xFFF38BA8),
    teal = Color(0xFF94E2D5),
    accent = Color(0xFFA6E3A1),      // green
    onAccent = Color(0xFF11111B),    // crust
    accentText = Color(0xFFA6E3A1),  // green
    link = Color(0xFF89B4FA),        // blue
)

private val Light = Mode(
    base = Color(0xFFEFF1F5),
    mantle = Color(0xFFE6E9EF),
    crust = Color(0xFFDCE0E8),
    surface0 = Color(0xFFCCD0DA),
    surface1 = Color(0xFFBCC0CC),
    overlay0 = Color(0xFF9CA0B0),
    subtext0 = Color(0xFF6C6F85),
    text = Color(0xFF4C4F69),
    red = Color(0xFFD20F39),
    teal = Color(0xFF179299),
    accent = Color(0xFFDD7878),      // flamingo: 2.6:1 on base, so for fills only
    onAccent = Color(0xFF11111B),    // Mocha crust: 6.3:1 on flamingo
    accentText = Color(0xFF9B5454),  // flamingo darkened 30%: 4.9:1 on base
    link = Color(0xFF1E66F5),        // blue
)

// ── Color schemes ─────────────────────────────────────────────────────────────────────────────────────────────────

// Material roles from a mode, as the Memos theme maps them. Material's primary is drawn both as text (text buttons,
// links, the pinned-note border) and as fills behind onPrimary, so it is the readable accent text; the container roles
// (the new-note button, highlights) take the accent fill. Cards, menus and dialogs are mantle on base, selections
// (the drawer's current item, chosen chips) surface0, borders surface0 and inputs surface1.
private fun Mode.scheme(dark: Boolean, inverse: Mode): ColorScheme =
    (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = accentText,
        onPrimary = if (dark) onAccent else base,
        primaryContainer = accent,
        onPrimaryContainer = onAccent,
        inversePrimary = inverse.accentText,
        secondary = link,
        onSecondary = if (dark) crust else base,
        secondaryContainer = surface0,
        onSecondaryContainer = text,
        tertiary = teal,
        onTertiary = if (dark) crust else base,
        tertiaryContainer = lerp(base, teal, 0.25f),
        onTertiaryContainer = text,
        error = red,
        onError = crust,
        errorContainer = lerp(base, red, 0.25f),
        onErrorContainer = text,
        background = base,
        onBackground = text,
        surface = base,
        onSurface = text,
        surfaceVariant = surface0,
        onSurfaceVariant = subtext0,
        surfaceTint = accentText,
        inverseSurface = text,
        inverseOnSurface = base,
        outline = overlay0,
        outlineVariant = surface0,
        surfaceDim = crust,
        surfaceBright = if (dark) surface0 else base,
        surfaceContainerLowest = if (dark) crust else base,
        surfaceContainerLow = mantle,
        surfaceContainer = mantle,
        surfaceContainerHigh = mantle,
        surfaceContainerHighest = mantle,
    )

private val LightScheme = Light.scheme(dark = false, inverse = Dark)
private val DarkScheme = Dark.scheme(dark = true, inverse = Light)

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

/** The activity chart's busiest color, or null for upstream's (here: the accent fill, under the Rootiest palette). */
@Composable
fun brandHeatmapAccent(): Color? {
    val scheme = MaterialTheme.colorScheme
    return if (scheme === LightScheme || scheme === DarkScheme) scheme.primaryContainer else null
}

/** The wallpaper-colors switch in Settings > Preferences; nothing before Android 12, which has no wallpaper colors. */
@Composable
fun BrandColorsSetting() {
    if (!wallpaperColorsAvailable) return
    val context = LocalContext.current
    SettingSwitchItem(
        icon = SettingIcons.colors,
        text = R.string.wallpaper_colors.string,
        subtitle = R.string.wallpaper_colors_summary.string,
        checked = wallpaperColors(context).value,
        onCheckedChange = { setWallpaperColors(context, it) },
    )
}
