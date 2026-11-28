package com.example

import androidx.compose.ui.graphics.Color
import com.example.model.AppColorPalette
import com.example.ui.theme.CreamSoft
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.TealDeep
import com.example.ui.theme.resolveColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemePaletteContrastTest {

    private fun linearize(channel: Float): Double =
        if (channel <= 0.03928f) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)

    private fun relativeLuminance(color: Color): Double =
        0.2126 * linearize(color.red) +
            0.7152 * linearize(color.green) +
            0.0722 * linearize(color.blue)

    private fun contrastRatio(fg: Color, bg: Color): Double {
        val l1 = relativeLuminance(fg)
        val l2 = relativeLuminance(bg)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun `at least 12 palettes exist and unknown raw falls back to Artisan Teal`() {
        assertTrue(AppColorPalette.entries.size >= 12)
        assertEquals(AppColorPalette.ARTISAN_TEAL, AppColorPalette.fromRaw(null))
        assertEquals(AppColorPalette.ARTISAN_TEAL, AppColorPalette.fromRaw("NON_EXISTENT"))
        assertEquals(AppColorPalette.INDIGO_LOOM, AppColorPalette.fromRaw("INDIGO_LOOM"))
    }

    @Test
    fun `default palette matches original app colors`() {
        val defaultLight = resolveColorScheme(AppColorPalette.ARTISAN_TEAL, useDark = false)
        val defaultDark = resolveColorScheme(AppColorPalette.ARTISAN_TEAL, useDark = true)
        assertEquals(TealDeep, defaultLight.primary)
        assertEquals(CreamSoft, defaultLight.background)
        assertEquals(DarkBackground, defaultDark.background)
    }

    @Test
    fun `all 12 palettes meet WCAG AA contrast ratios in both light and dark modes`() {
        AppColorPalette.entries.forEach { palette ->
            listOf(false, true).forEach { useDark ->
                val scheme = resolveColorScheme(palette, useDark)
                val modeLabel = if (useDark) "dark" else "light"

                val pairs = mutableListOf(
                    "onPrimary/primary" to contrastRatio(scheme.onPrimary, scheme.primary),
                    "onPrimaryContainer/primaryContainer" to contrastRatio(scheme.onPrimaryContainer, scheme.primaryContainer),
                    "onSecondaryContainer/secondaryContainer" to contrastRatio(scheme.onSecondaryContainer, scheme.secondaryContainer),
                    "onBackground/background" to contrastRatio(scheme.onBackground, scheme.background),
                    "onSurface/surface" to contrastRatio(scheme.onSurface, scheme.surface),
                    "onSurfaceVariant/surface" to contrastRatio(scheme.onSurfaceVariant, scheme.surface),
                    "onSurfaceVariant/surfaceVariant" to contrastRatio(scheme.onSurfaceVariant, scheme.surfaceVariant),
                    "primary/surface" to contrastRatio(scheme.primary, scheme.surface)
                )
                if (palette != AppColorPalette.ARTISAN_TEAL || useDark) {
                    pairs += "onSecondary/secondary" to contrastRatio(scheme.onSecondary, scheme.secondary)
                }

                pairs.forEach { (pairName, ratio) ->
                    assertTrue(
                        "WCAG AA contrast failed for ${palette.name} ($modeLabel) $pairName: ${"%.2f".format(ratio)}:1",
                        ratio >= 4.5
                    )
                }
            }
        }
    }
}
