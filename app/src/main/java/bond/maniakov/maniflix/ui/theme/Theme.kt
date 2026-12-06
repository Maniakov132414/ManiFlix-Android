package bond.maniakov.maniflix.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import bond.maniakov.maniflix.data.AppPreferences
import bond.maniakov.maniflix.data.THEME_PRESETS
import bond.maniakov.maniflix.data.ThemeMode
import bond.maniakov.maniflix.data.ThemePalette

object ManiFlixColors {

    fun luminance(argb: Long): Float = AppPreferences.colorLuminance(argb)

    @Composable
    private fun systemPalette(): ThemePalette? {
        val preset = AppPreferences.findPreset(AppPreferences.activePresetId)
            ?: THEME_PRESETS.firstOrNull()
        return preset?.palette(!isSystemInDarkTheme())
    }

    @Composable
    fun isLight(): Boolean = when (AppPreferences.themeMode) {
        ThemeMode.LIGHT -> true
        ThemeMode.DARK, ThemeMode.OLED -> false
        ThemeMode.SYSTEM -> !isSystemInDarkTheme()
        ThemeMode.CUSTOM -> luminance(AppPreferences.customBgHex) > 0.52f
    }

    @Composable
    fun background(): Color = when (AppPreferences.themeMode) {
        ThemeMode.OLED -> Color(0xFF000000)
        ThemeMode.SYSTEM -> Color(systemPalette()?.bgHex ?: AppPreferences.customBgHex)
        ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.CUSTOM -> Color(AppPreferences.customBgHex)
    }

    @Composable
    fun surface(): Color = when (AppPreferences.themeMode) {
        ThemeMode.SYSTEM -> Color(systemPalette()?.surfaceHex ?: AppPreferences.customSurfaceHex)
        ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.OLED, ThemeMode.CUSTOM -> Color(AppPreferences.customSurfaceHex)
    }

    @Composable
    fun surfaceElevated(): Color {
        val base = surface()
        return if (isLight()) {
            lerp(base, Color.Black, 0.06f)
        } else {
            lerp(base, Color.White, 0.07f)
        }
    }

    @Composable
    fun textPrimary(): Color =
        if (isLight()) Color(0xFF111114) else Color(0xFFFFFFFF)

    @Composable
    fun textSecondary(): Color =
        if (isLight()) Color(0xFF5C5C66) else Color(0xFFAEAEB2)

    @Composable
    fun cardBorder(): Color =
        if (isLight()) Color(0x18000000) else Color(0x26FFFFFF)

    fun background(oled: Boolean): Color =
        when (AppPreferences.themeMode) {
            ThemeMode.OLED -> Color(0xFF000000)
            else -> if (oled) Color(0xFF000000) else Color(AppPreferences.customBgHex)
        }

    fun surface(oled: Boolean): Color =
        when (AppPreferences.themeMode) {
            ThemeMode.OLED -> Color(AppPreferences.customSurfaceHex)
            else -> if (oled) Color(0xFF0A0A0C) else Color(AppPreferences.customSurfaceHex)
        }

    fun surfaceElevated(oled: Boolean): Color {
        val base = surface(oled)
        return if (luminance(AppPreferences.customBgHex) > 0.52f) {
            lerp(base, Color.Black, 0.06f)
        } else {
            lerp(base, Color.White, 0.07f)
        }
    }

    @Composable
    fun accentHex(): Long = when (AppPreferences.themeMode) {
        ThemeMode.SYSTEM -> systemPalette()?.accentHex ?: AppPreferences.customAccentHex
        else -> AppPreferences.customAccentHex
    }

    @Composable
    fun accent2Hex(): Long = when (AppPreferences.themeMode) {
        ThemeMode.SYSTEM -> systemPalette()?.accent2Hex ?: AppPreferences.customAccent2Hex
        else -> AppPreferences.customAccent2Hex
    }

    @Composable
    fun accent(): Color = Color(accentHex())

    @Composable
    fun accent2(): Color = Color(accent2Hex())

    fun onAccent(hex: Long): Color =
        if (luminance(hex) > 0.52f) Color(0xFF14120A) else Color.White

    @Composable
    fun onAccent(): Color = onAccent(accentHex())
}

@Composable
fun ManiFlixTheme(content: @Composable () -> Unit) {
    val light = ManiFlixColors.isLight()
    val accent = ManiFlixColors.accent()
    val accent2 = ManiFlixColors.accent2()
    val onAccent = ManiFlixColors.onAccent()
    val bg = ManiFlixColors.background()
    val surface = ManiFlixColors.surface()
    val surfaceVariant = ManiFlixColors.surfaceElevated()
    val textPrimary = ManiFlixColors.textPrimary()
    val textSecondary = ManiFlixColors.textSecondary()
    val border = ManiFlixColors.cardBorder()

    val colorScheme = if (light) {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent2,
            onSecondary = onAccent,
            tertiary = accent2,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = textSecondary,
            outline = border,
            outlineVariant = Color(0x10000000)
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent2,
            onSecondary = onAccent,
            tertiary = accent2,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = textSecondary,
            outline = border,
            outlineVariant = Color(0x14FFFFFF)
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
