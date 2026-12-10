package com.example.fyp.ui.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

val LocalSunType = staticCompositionLocalOf { SunTypography() }

/** User-chosen text size (O33/T27). "Lớn" is the default, as recommended for older users. */
enum class TextScale(val factor: Float, val label: String, val sample: String) {
    Medium(16f / 18f, "Vừa", "Chữ thân 16"),
    Large(1f, "Lớn", "Chữ thân 18 · khuyên dùng"),
    ExtraLarge(22f / 18f, "Rất lớn", "Chữ thân 22, nút to hơn"),
}

object SunTheme {
    val type: SunTypography
        @Composable get() = LocalSunType.current
}

@Composable
fun SunlitTheme(textScale: TextScale = TextScale.Large, content: @Composable () -> Unit) {
    val material = lightColorScheme(
        primary = SunColors.actionPrimary,
        onPrimary = SunColors.textOnInverse,
        secondary = SunColors.actionAccent,
        onSecondary = SunColors.textOnAccent,
        background = SunColors.bgCanvas,
        onBackground = SunColors.textPrimary,
        surface = SunColors.bgSurface,
        onSurface = SunColors.textPrimary,
        surfaceVariant = SunColors.bgSubtle,
        onSurfaceVariant = SunColors.textSecondary,
        outline = SunColors.borderStrong,
        outlineVariant = SunColors.borderDefault,
        error = SunColors.textDanger,
        onError = SunColors.textOnDanger,
        scrim = SunColors.scrim,
    )
    val density = LocalDensity.current
    CompositionLocalProvider(
        // The design is built at 18sp body; the setting scales text on top of the system font scale.
        LocalDensity provides Density(density.density, density.fontScale * textScale.factor),
        LocalSunType provides SunTypography(),
        LocalContentColor provides SunColors.textPrimary,
        LocalTextSelectionColors provides TextSelectionColors(
            handleColor = SunColors.textPrimary,
            backgroundColor = SunColors.bgAccent.copy(alpha = 0.6f)
        ),
    ) {
        MaterialTheme(colorScheme = material, content = content)
    }
}
