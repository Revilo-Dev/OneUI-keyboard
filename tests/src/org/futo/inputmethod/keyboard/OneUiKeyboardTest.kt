package org.futo.inputmethod.keyboard

import android.content.res.Configuration
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.AndroidJUnit4
import org.futo.inputmethod.keyboard.internal.KeyboardTextsTable
import org.futo.inputmethod.latin.uix.theme.OneUiKeyAppearance
import org.futo.inputmethod.latin.uix.theme.presets.OneUiDark
import org.futo.inputmethod.latin.uix.theme.presets.OneUiLight
import org.futo.inputmethod.latin.uix.theme.presets.OneUiSystem
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class OneUiKeyboardTest {
    @Test
    fun systemThemeUsesTheMatchingPalette() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val day = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_NO
        })
        val night = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or Configuration.UI_MODE_NIGHT_YES
        })
        assertEquals(OneUiLight.obtainColors(day).extended, OneUiSystem.obtainColors(day).extended)
        assertEquals(OneUiDark.obtainColors(night).extended, OneUiSystem.obtainColors(night).extended)
    }

    @Test
    fun importedThemeCannotSetUnboundedKeyGeometry() {
        val appearance = OneUiKeyAppearance(cornerRadiusDp = -1, horizontalGapDp = 100,
            verticalGapDp = 90, letterSizeSp = 100, hintSizeSp = 0).bounded()
        assertEquals(0, appearance.cornerRadiusDp)
        assertEquals(8, appearance.horizontalGapDp)
        assertEquals(12, appearance.verticalGapDp)
        assertEquals(30, appearance.letterSizeSp)
        assertEquals(8, appearance.hintSizeSp)
    }

    @Test
    fun polishLongPressTableContainsAllPolishLetters() {
        val table = KeyboardTextsTable.getTextsTable(Locale.forLanguageTag("pl-PL"))
        val expected = mapOf(
            "a" to setOf("ą"), "c" to setOf("ć"), "e" to setOf("ę"), "l" to setOf("ł"),
            "n" to setOf("ń"), "o" to setOf("ó"), "s" to setOf("ś"), "z" to setOf("ź", "ż"),
        )
        expected.forEach { (letter, variants) ->
            val text = KeyboardTextsTable.getText("morekeys_$letter", table, false)
            assertEquals(variants, text.split(',').toSet())
        }
    }
}
