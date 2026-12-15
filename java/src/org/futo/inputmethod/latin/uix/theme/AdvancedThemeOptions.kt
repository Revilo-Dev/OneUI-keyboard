package org.futo.inputmethod.latin.uix.theme

import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable

data class KeyBackground(
    val foregroundColor: Int?,
    val outlineColor: Int?,
    val outlineWidth: Dp = 3.dp,
    val padding: Rect = Rect(0,0,0,0),
    val gap: RectF = RectF(1.0f,1.0f,1.0f,1.0f),
    val background: Drawable
)

data class KeyIcon(
    val drawable: Drawable
)

@Serializable
data class OneUiKeyAppearance(
    val cornerRadiusDp: Int = 6,
    val horizontalGapDp: Int = 4,
    val verticalGapDp: Int = 5,
    val letterSizeSp: Int = 22,
    val hintSizeSp: Int = 10,
    val strokeColor: Int? = null,
    val strokeWidthTenths: Int = 5,
    val shadowPercent: Int = 0,
    val toolbarColor: Int? = null,
    val suggestionColor: Int? = null,
    val keyColors: Map<Int, Int> = emptyMap(),
) {
    fun bounded() = copy(
        cornerRadiusDp = cornerRadiusDp.coerceIn(0, 24),
        horizontalGapDp = horizontalGapDp.coerceIn(0, 8),
        verticalGapDp = verticalGapDp.coerceIn(0, 12),
        letterSizeSp = letterSizeSp.coerceIn(12, 30),
        hintSizeSp = hintSizeSp.coerceIn(8, 16),
        strokeWidthTenths = strokeWidthTenths.coerceIn(0, 25),
        shadowPercent = shadowPercent.coerceIn(0, 40),
        keyColors = keyColors.entries.asSequence().filter { Character.isLetterOrDigit(it.key) }
            .take(128).associate { Character.toLowerCase(it.key) to it.value },
    )
}

data class AdvancedThemeOptions(
    val backgroundShader: String? = null,
    val backgroundImage: ImageBitmap? = null,
    val backgroundImageVisibleArea: Rect? = null,
    val thumbnailImage: ImageBitmap? = null,
    val thumbnailScale: Float = 1.0f,
    val keyRoundness: Float = 1.0f,
    val actionBarOpacity: Float = 0.5f,
    val keyBorders: Boolean? = null,
    val keyBackgrounds: KeyedBitmaps<KeyBackground>? = null,
    val keyIcons: KeyedBitmaps<KeyIcon>? = null,
    val font: Typeface? = null,
    val themeName: String? = null,
    val themeAuthor: String? = null,

    val textSizeMultiplier: Float = 1.0f,
    val hintSizeMultiplier: Float = 1.0f,
    val textWeight: Float? = null,
    val hintWeight: Float? = null,

    val centerHints: Boolean = false,
    val oneUiKeys: OneUiKeyAppearance? = null,
)
