package com.handoff.app.core

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.handoff.app.core.theme.HandoffColors
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class ThemeContrastTest {
    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = a.luminance().toDouble()
        val l2 = b.luminance().toDouble()
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    @Test
    fun primaryAndMutedTextMeetWcagAaOnDarkSurfaces() {
        assertTrue(contrastRatio(HandoffColors.TextPrimary, HandoffColors.Background) >= 4.5)
        assertTrue(contrastRatio(HandoffColors.TextPrimary, HandoffColors.Surface) >= 4.5)
        assertTrue(contrastRatio(HandoffColors.TextMuted, HandoffColors.Background) >= 4.5)
        assertTrue(contrastRatio(HandoffColors.TextMuted, HandoffColors.Surface) >= 4.5)
    }

    @Test
    fun darkTextOnAllFilledGameAccentsAndFlashStatesMeetsWcagAa() {
        val accents = listOf(
            "SayAThing" to HandoffColors.SayAThing,
            "Contact" to HandoffColors.Contact,
            "Impostor" to HandoffColors.Impostor,
            "BlindTime" to HandoffColors.BlindTime,
            "Forehead" to HandoffColors.Forehead,
            "Spectrum" to HandoffColors.Spectrum,
            "Alert" to HandoffColors.Alert,
            "ForeheadGotIt" to HandoffColors.ForeheadGotIt,
            "ForeheadPass" to HandoffColors.ForeheadPass,
        )
        accents.forEach { (name, color) ->
            val ratio = contrastRatio(HandoffColors.OnAccent, color)
            assertTrue("Contrast for OnAccent on $name was $ratio (< 4.5)", ratio >= 4.5)
        }
    }
}
