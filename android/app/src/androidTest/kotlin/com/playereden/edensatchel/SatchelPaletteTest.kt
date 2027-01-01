package com.playereden.edensatchel

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SatchelPaletteTest {
    @Test fun explicitRoleColorsAndOpaqueContrast() {
        val colors = SatchelColors
        assertEquals("primary", Color(0xFFD7BD8A), colors.primary)
        assertEquals("onPrimary", Color(0xFF24251E), colors.onPrimary)
        assertEquals("primaryContainer", Color(0xFF635230), colors.primaryContainer)
        assertEquals("onPrimaryContainer", Color(0xFFFFF0CA), colors.onPrimaryContainer)
        assertEquals("secondary", Color(0xFFB9C4A0), colors.secondary)
        assertEquals("onSecondary", Color(0xFF25301F), colors.onSecondary)
        assertEquals("secondaryContainer", Color(0xFF43513B), colors.secondaryContainer)
        assertEquals("onSecondaryContainer", Color(0xFFE0E8CF), colors.onSecondaryContainer)
        assertEquals("tertiary", Color(0xFFD6A77D), colors.tertiary)
        assertEquals("onTertiary", Color(0xFF362318), colors.onTertiary)
        assertEquals("tertiaryContainer", Color(0xFF63422D), colors.tertiaryContainer)
        assertEquals("onTertiaryContainer", Color(0xFFFFE0C4), colors.onTertiaryContainer)
        assertEquals("background", Color(0xFF24251E), colors.background)
        assertEquals("onBackground", Color(0xFFE6D4AE), colors.onBackground)
        assertEquals("surface", Color(0xFF34382D), colors.surface)
        assertEquals("onSurface", Color(0xFFE6D4AE), colors.onSurface)
        assertEquals("surfaceVariant", Color(0xFF414034), colors.surfaceVariant)
        assertEquals("onSurfaceVariant", Color(0xFFC6C3AE), colors.onSurfaceVariant)
        assertEquals("surfaceDim", Color(0xFF24251E), colors.surfaceDim)
        assertEquals("surfaceBright", Color(0xFF4C5041), colors.surfaceBright)
        assertEquals("surfaceContainerLowest", Color(0xFF1B1D16), colors.surfaceContainerLowest)
        assertEquals("surfaceContainerLow", Color(0xFF2D3025), colors.surfaceContainerLow)
        assertEquals("surfaceContainer", Color(0xFF34382D), colors.surfaceContainer)
        assertEquals("surfaceContainerHigh", Color(0xFF3C4033), colors.surfaceContainerHigh)
        assertEquals("surfaceContainerHighest", Color(0xFF484B3D), colors.surfaceContainerHighest)
        assertEquals("outline", Color(0xFF9B906E), colors.outline)
        assertEquals("outlineVariant", Color(0xFF6D705C), colors.outlineVariant)
        assertEquals("inverseSurface", Color(0xFFE6D4AE), colors.inverseSurface)
        assertEquals("inverseOnSurface", Color(0xFF292C22), colors.inverseOnSurface)
        assertEquals("inversePrimary", Color(0xFF67532D), colors.inversePrimary)
        assertEquals("error", Color(0xFFF3B5A7), colors.error)
        assertEquals("onError", Color(0xFF4C1F19), colors.onError)
        assertEquals("errorContainer", Color(0xFF71372D), colors.errorContainer)
        assertEquals("onErrorContainer", Color(0xFFFFE1D9), colors.onErrorContainer)
        assertEquals("surfaceTint", Color(0xFFD7BD8A), colors.surfaceTint)
        assertEquals("scrim", Color(0xFF000000), colors.scrim)
        // These are solid color checks: opacity, images, state, and real screen pixels need visual QA.
        val pairs = listOf(
            "onPrimary / primary" to (colors.onPrimary to colors.primary),
            "onPrimaryContainer / primaryContainer" to (colors.onPrimaryContainer to colors.primaryContainer),
            "onSecondary / secondary" to (colors.onSecondary to colors.secondary),
            "onSecondaryContainer / secondaryContainer" to (colors.onSecondaryContainer to colors.secondaryContainer),
            "onTertiary / tertiary" to (colors.onTertiary to colors.tertiary),
            "onTertiaryContainer / tertiaryContainer" to (colors.onTertiaryContainer to colors.tertiaryContainer),
            "onBackground / background" to (colors.onBackground to colors.background),
            "onSurface / surface" to (colors.onSurface to colors.surface),
            "onSurfaceVariant / surfaceVariant" to (colors.onSurfaceVariant to colors.surfaceVariant),
            "onSurface / surfaceDim" to (colors.onSurface to colors.surfaceDim),
            "onSurface / surfaceBright" to (colors.onSurface to colors.surfaceBright),
            "onSurface / surfaceContainerLowest" to (colors.onSurface to colors.surfaceContainerLowest),
            "onSurface / surfaceContainerLow" to (colors.onSurface to colors.surfaceContainerLow),
            "onSurface / surfaceContainer" to (colors.onSurface to colors.surfaceContainer),
            "onSurface / surfaceContainerHigh" to (colors.onSurface to colors.surfaceContainerHigh),
            "onSurface / surfaceContainerHighest" to (colors.onSurface to colors.surfaceContainerHighest),
            "inverseOnSurface / inverseSurface" to (colors.inverseOnSurface to colors.inverseSurface),
            "inversePrimary / inverseSurface" to (colors.inversePrimary to colors.inverseSurface),
            "onError / error" to (colors.onError to colors.error),
            "onErrorContainer / errorContainer" to (colors.onErrorContainer to colors.errorContainer),
            "primary / background" to (colors.primary to colors.background),
            "primary / surfaceContainerHighest" to (colors.primary to colors.surfaceContainerHighest),
            "outline / background" to (colors.outline to colors.background)
        )
        for ((label, pair) in pairs) {
            val a = pair.first.luminance()
            val b = pair.second.luminance()
            val contrast = (maxOf(a, b) + .05f) / (minOf(a, b) + .05f)
            assertTrue("$label contrast $contrast", contrast >= 4.5f)
        }
    }
}
