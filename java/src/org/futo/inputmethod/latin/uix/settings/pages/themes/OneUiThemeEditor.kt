package org.futo.inputmethod.latin.uix.settings.pages.themes

import android.content.Context
import android.view.ContextThemeWrapper
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavHostController
import dev.oneuiproject.oneui.widget.OneUISlider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.futo.inputmethod.latin.R
import org.futo.inputmethod.latin.uix.BasicThemeProvider
import org.futo.inputmethod.latin.uix.DynamicThemeProviderOwner
import org.futo.inputmethod.latin.uix.KeyboardColorScheme
import org.futo.inputmethod.latin.uix.KeyboardLayoutPreview
import org.futo.inputmethod.latin.uix.LocalKeyboardScheme
import org.futo.inputmethod.latin.uix.THEME_KEY
import org.futo.inputmethod.latin.uix.setSetting
import org.futo.inputmethod.latin.uix.settings.NavigationItem
import org.futo.inputmethod.latin.uix.settings.NavigationItemStyle
import org.futo.inputmethod.latin.uix.settings.ScreenTitle
import org.futo.inputmethod.latin.uix.theme.GenericPalette
import org.futo.inputmethod.latin.uix.theme.OneUiKeyAppearance
import org.futo.inputmethod.latin.uix.theme.ThemeDecodingContext
import org.futo.inputmethod.latin.uix.theme.ZipThemes
import org.futo.inputmethod.latin.uix.theme.serialization.initBasicSerializableThemeFromKeyboardScheme
import java.io.IOException
import java.util.UUID
import kotlin.math.roundToInt

private enum class ColorRole(@StringRes val title: Int) {
    Background(R.string.oneui_color_background), Keys(R.string.oneui_color_keys),
    Function(R.string.oneui_color_function), Text(R.string.oneui_color_text),
    Hints(R.string.oneui_color_hints), Accent(R.string.oneui_color_accent),
    Pressed(R.string.oneui_color_pressed), Border(R.string.oneui_color_border),
    Toolbar(R.string.oneui_color_toolbar), Suggestions(R.string.oneui_color_suggestions),
}

private fun KeyboardColorScheme.editorColors() = mapOf(
    ColorRole.Background to keyboardSurface,
    ColorRole.Keys to keyboardContainer,
    ColorRole.Function to keyboardContainerVariant,
    ColorRole.Text to onKeyboardContainer,
    ColorRole.Hints to (hintColor ?: onSurfaceVariant),
    ColorRole.Accent to primary,
    ColorRole.Pressed to keyboardPress,
    ColorRole.Border to (extended.advancedThemeOptions.oneUiKeys?.strokeColor?.let(::Color) ?: outline),
    ColorRole.Toolbar to (extended.advancedThemeOptions.oneUiKeys?.toolbarColor?.let(::Color) ?: onBackground),
    ColorRole.Suggestions to (extended.advancedThemeOptions.oneUiKeys?.suggestionColor?.let(::Color) ?: onSurfaceVariant),
)

private fun applyEditor(
    source: KeyboardColorScheme,
    colors: Map<ColorRole, Color>,
    style: OneUiKeyAppearance,
    opacity: Int,
): KeyboardColorScheme {
    val accent = colors.getValue(ColorRole.Accent)
    val background = colors.getValue(ColorRole.Background)
    val pressed = colors.getValue(ColorRole.Pressed)
    val keyAlpha = opacity / 100f
    return source.copy(
        base = source.base.copy(primary = accent, onPrimary = if (accent.luminance() > 0.18f) Color.Black else Color.White),
        extended = source.extended.copy(
            keyboardSurface = background,
            keyboardSurfaceDim = background,
            keyboardContainer = colors.getValue(ColorRole.Keys).copy(alpha = keyAlpha),
            keyboardContainerVariant = colors.getValue(ColorRole.Function).copy(alpha = keyAlpha),
            onKeyboardContainer = colors.getValue(ColorRole.Text),
            hintColor = colors.getValue(ColorRole.Hints),
            keyboardPress = pressed,
            keyboardContainerPressed = pressed,
            keyboardBackgroundGradient = null,
            advancedThemeOptions = source.extended.advancedThemeOptions.copy(
                backgroundImage = null,
                backgroundShader = null,
                keyBackgrounds = null,
                keyIcons = null,
                font = null,
                keyBorders = true,
                oneUiKeys = style.copy(
                    strokeColor = colors.getValue(ColorRole.Border).toArgb(),
                    toolbarColor = colors.getValue(ColorRole.Toolbar).toArgb(),
                    suggestionColor = colors.getValue(ColorRole.Suggestions).toArgb(),
                ),
            ),
        ),
    )
}

@Composable
fun OneUiThemeEditor(nav: NavHostController) {
    val context = LocalContext.current
    val active = LocalKeyboardScheme.current
    val source = remember { active }
    val initialColors = remember(source) { source.editorColors() }
    val initialStyle = source.extended.advancedThemeOptions.oneUiKeys ?: OneUiKeyAppearance()
    val initialOpacity = (source.keyboardContainer.alpha * 100f).roundToInt().coerceIn(10, 100)
    var colors by remember { mutableStateOf(initialColors) }
    var style by remember { mutableStateOf(initialStyle) }
    var opacity by remember { mutableStateOf(initialOpacity) }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf<ColorRole?>(null) }
    var keyLabel by remember { mutableStateOf("") }
    var keyToEdit by remember { mutableStateOf<Int?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val preview = remember(source, colors, style, opacity) { applyEditor(source, colors, style, opacity) }
    val previewContext = remember(context, preview) {
        object : ContextThemeWrapper(context, R.style.KeyboardTheme_LXX_Light), DynamicThemeProviderOwner {
            private val provider = BasicThemeProvider(context, preview)
            override fun getDrawableProvider() = provider
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTitle(stringResource(R.string.oneui_create_color_theme), showBack = true, nav)
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Surface(color = preview.keyboardSurface, shape = RoundedCornerShape(14.dp)) {
                KeyboardLayoutPreview("qwerty", maxWidth.coerceAtMost(260.dp), customThemeCtx = previewContext)
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it.take(64) }, label = { Text(stringResource(R.string.oneui_theme_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            ColorRole.entries.forEach { entry ->
                val swatch = colors.getValue(entry)
                NavigationItem(
                    title = stringResource(entry.title),
                    style = NavigationItemStyle.Misc,
                    subtitle = "#%06X".format(swatch.toArgb() and 0xFFFFFF),
                    navigate = { role = entry },
                )
            }
            val keyCode = keyLabel.takeIf { it.codePointCount(0, it.length) == 1 }
                ?.codePointAt(0)?.takeIf { Character.isLetterOrDigit(it) }?.let { Character.toLowerCase(it) }
            OutlinedTextField(keyLabel, { keyLabel = it.take(2) }, label = {
                Text(stringResource(R.string.oneui_key_character))
            }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row {
                TextButton(enabled = keyCode != null, onClick = { keyToEdit = keyCode }) {
                    Text(stringResource(R.string.oneui_change_key_color))
                }
                TextButton(enabled = keyCode != null && keyCode in style.keyColors, onClick = {
                    if (keyCode != null) style = style.copy(keyColors = style.keyColors - keyCode)
                }) { Text(stringResource(R.string.oneui_remove_key_color)) }
            }
            ThemeSlider(R.string.oneui_key_radius, style.cornerRadiusDp, 0..24) { style = style.copy(cornerRadiusDp = it) }
            ThemeSlider(R.string.oneui_key_gap_horizontal, style.horizontalGapDp, 0..8) { style = style.copy(horizontalGapDp = it) }
            ThemeSlider(R.string.oneui_key_gap_vertical, style.verticalGapDp, 0..12) { style = style.copy(verticalGapDp = it) }
            ThemeSlider(R.string.oneui_legend_size, style.letterSizeSp, 12..30) { style = style.copy(letterSizeSp = it) }
            ThemeSlider(R.string.oneui_hint_size, style.hintSizeSp, 8..16) { style = style.copy(hintSizeSp = it) }
            ThemeSlider(R.string.oneui_key_opacity, opacity, 10..100) { opacity = it }
            ThemeSlider(R.string.oneui_border_width, style.strokeWidthTenths, 0..25, display = "${style.strokeWidthTenths / 10f}") { style = style.copy(strokeWidthTenths = it) }
            ThemeSlider(R.string.oneui_shadow_intensity, style.shadowPercent, 0..40) { style = style.copy(shadowPercent = it) }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.End) {
            TextButton(enabled = !isSaving, onClick = {
                colors = initialColors
                style = initialStyle
                opacity = initialOpacity
            }) { Text(stringResource(R.string.oneui_reset_theme)) }
            Button(enabled = !isSaving && name.isNotBlank(), onClick = {
                isSaving = true
                scope.launch {
                    try {
                        val archive = withContext(Dispatchers.IO) { saveColorTheme(context, name.trim(), preview) }
                        context.setSetting(THEME_KEY, archive.toSetting())
                        nav.navigateUp()
                    } catch (_: IOException) {
                        saveFailed = true
                    } finally {
                        isSaving = false
                    }
                }
            }) { Text(stringResource(R.string.oneui_save_theme)) }
        }
    }
    role?.let { entry ->
        ThemeColorDialog(entry.title, colors.getValue(entry), onDismiss = { role = null }) {
            colors = colors + (entry to it)
            role = null
        }
    }
    keyToEdit?.let { keyCode ->
        val color = style.keyColors[keyCode]?.let(::Color) ?: colors.getValue(ColorRole.Keys)
        ThemeColorDialog(R.string.oneui_change_key_color, color, onDismiss = { keyToEdit = null }) {
            style = style.copy(keyColors = style.keyColors + (keyCode to it.toArgb())).bounded()
            keyToEdit = null
        }
    }
    if (saveFailed) AlertDialog(
        onDismissRequest = { saveFailed = false },
        text = { Text(stringResource(R.string.oneui_theme_save_failed)) },
        confirmButton = { TextButton(onClick = { saveFailed = false }) { Text(stringResource(android.R.string.ok)) } },
    )
}

private fun saveColorTheme(context: Context, title: String, scheme: KeyboardColorScheme): ZipThemes.ThemeFileName {
    val archive = ZipThemes.custom(UUID.randomUUID().toString())
    val decoding = object : ThemeDecodingContext {
        override val context = context.applicationContext
        override val palette = lazyOf(GenericPalette)
        override fun getFileBytes(path: String): ByteArray? = null
        override fun getFileHash(path: String): String? = null
        override fun close() = Unit
    }
    val theme = initBasicSerializableThemeFromKeyboardScheme(scheme).copy(
        name = title,
        id = archive.name,
        keyBorders = true,
        oneUiKeys = scheme.extended.advancedThemeOptions.oneUiKeys,
    )
    ZipThemes.save(decoding, theme, archive)
    return archive
}

@Composable
private fun ThemeColorDialog(@StringRes title: Int, color: Color, onDismiss: () -> Unit, onSave: (Color) -> Unit) {
    val argb = color.toArgb()
    var red by remember { mutableStateOf(android.graphics.Color.red(argb)) }
    var green by remember { mutableStateOf(android.graphics.Color.green(argb)) }
    var blue by remember { mutableStateOf(android.graphics.Color.blue(argb)) }
    val result = Color(android.graphics.Color.rgb(red, green, blue))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(Modifier.size(44.dp), color = result, shape = RoundedCornerShape(12.dp)) { }
                ThemeSlider(R.string.oneui_color_red, red, 0..255) { red = it }
                ThemeSlider(R.string.oneui_color_green, green, 0..255) { green = it }
                ThemeSlider(R.string.oneui_color_blue, blue, 0..255) { blue = it }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(result) }) { Text(stringResource(android.R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}

@Composable
private fun ThemeSlider(@StringRes label: Int, value: Int, range: IntRange, display: String = value.toString(), onValue: (Int) -> Unit) {
    val title = stringResource(label)
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Text("$title  $display", style = MaterialTheme.typography.bodyMedium)
        AndroidView(
            factory = { OneUISlider(it) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            update = { slider ->
                slider.contentDescription = title
                if (slider.minValue != range.first || slider.maxValue != range.last) slider.setRange(range.first, range.last)
                slider.setActiveColor(colors.primary.toArgb())
                slider.setThumbFillColor(colors.surface.toArgb())
                slider.setValue(value)
                slider.setOnValueChangeListener { _, next, fromUser -> if (fromUser) onValue(next) }
            },
        )
    }
}
