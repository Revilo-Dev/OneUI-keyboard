package org.futo.inputmethod.latin.uix.theme.presets

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import org.futo.inputmethod.latin.R
import org.futo.inputmethod.latin.uix.KeyboardColorScheme
import org.futo.inputmethod.latin.uix.theme.AdvancedThemeOptions
import org.futo.inputmethod.latin.uix.theme.OneUiKeyAppearance
import org.futo.inputmethod.latin.uix.theme.ThemeOption
import org.futo.inputmethod.latin.uix.wrapLightColorScheme

private fun keyboardPalette(
    base: ColorScheme,
    background: Color,
    keys: Color,
    functions: Color,
    text: Color,
    secondaryText: Color,
    border: Color,
): KeyboardColorScheme {
    val pressed = lerp(keys, base.primary, 0.25f)
    val extended = wrapLightColorScheme(base).extended.copy(
        keyboardSurface = background,
        keyboardSurfaceDim = background,
        keyboardContainer = keys,
        keyboardContainerVariant = functions,
        onKeyboardContainer = text,
        keyboardPress = pressed,
        keyboardContainerPressed = pressed,
        hintColor = secondaryText,
        advancedThemeOptions = AdvancedThemeOptions(
            oneUiKeys = OneUiKeyAppearance(strokeColor = border.toArgb()),
        ),
    )
    return KeyboardColorScheme(base, extended)
}

private val light = keyboardPalette(
    lightColorScheme(primary = Color(0xFF1461C2), surface = Color(0xFFF6F6F6)),
    background = Color(0xFFE7E9ED), keys = Color.White, functions = Color(0xFFCDD2DA),
    text = Color(0xFF202124), secondaryText = Color(0xFF737780), border = Color(0xFFD1D5DB),
)

private val dark = keyboardPalette(
    darkColorScheme(primary = Color(0xFF9CC8FF), surface = Color(0xFF121212)),
    background = Color(0xFF202124), keys = Color(0xFF3B3D41), functions = Color(0xFF2D3035),
    text = Color(0xFFF4F4F5), secondaryText = Color(0xFFA5A8B0), border = Color(0xFF484A4E),
)

private val amoled = keyboardPalette(
    darkColorScheme(primary = Color(0xFF9CC8FF), surface = Color.Black),
    background = Color.Black, keys = Color(0xFF222222), functions = Color(0xFF131313),
    text = Color.White, secondaryText = Color(0xFF888888), border = Color(0xFF303030),
)

private fun Context.isNightMode(): Boolean =
    resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

val OneUiSystem = ThemeOption(true, "OneUiSystem", R.string.oneui_theme_system, { true }) {
    if (it.isNightMode()) dark else light
}
val OneUiLight = ThemeOption(false, "OneUiLight", R.string.oneui_theme_light, { true }) { light }
val OneUiDark = ThemeOption(false, "OneUiDark", R.string.oneui_theme_dark, { true }) { dark }
val OneUiAmoled = ThemeOption(false, "OneUiAmoled", R.string.oneui_theme_amoled, { true }) { amoled }
val OneUiDynamic = ThemeOption(true, "OneUiDynamic", R.string.oneui_theme_dynamic, { true }) {
    val night = it.isNightMode()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val colors = if (night) dynamicDarkColorScheme(it) else dynamicLightColorScheme(it)
        keyboardPalette(
            colors, colors.surfaceContainerLow, colors.surfaceBright, colors.surfaceContainerHighest,
            colors.onSurface, colors.onSurfaceVariant, colors.outlineVariant,
        )
    } else if (night) dark else light
}
