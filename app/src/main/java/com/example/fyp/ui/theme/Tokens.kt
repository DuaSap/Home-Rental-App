package com.example.fyp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Semantic colour tokens, copied 1:1 from the Figma "Color" collection (Light mode).
 * Names follow the Figma variable path: bg/surface -> bgSurface.
 */
@Immutable
object SunColors {
    // bg/*
    val bgCanvas = Color(0xFFF7F5F0)
    val bgSurface = Color(0xFFFFFFFF)
    val bgSubtle = Color(0xFFEFEBE3)
    val bgSunken = Color(0xFFE1DCD2)
    val bgInverse = Color(0xFF161514)
    val bgInverseRaised = Color(0xFF2A2825)
    val bgInverseAlt = Color(0xFF1C2623)
    val bgAccent = Color(0xFFF2DA4A)
    val bgAccentSoft = Color(0xFFFBF3C4)
    val bgSuccessSoft = Color(0xFFE3EFE3)
    val bgDangerSoft = Color(0xFFF8E3DE)
    val bgInfoSoft = Color(0xFFE2ECF1)
    val bgDanger = Color(0xFFB3261E)
    val bgSuccess = Color(0xFF2F6B3A)

    // action/*
    val actionPrimary = Color(0xFF161514)
    val actionPrimaryPressed = Color(0xFF2A2825)
    val actionAccent = Color(0xFFF2DA4A)
    val actionAccentPressed = Color(0xFFD9B800)
    val actionDisabled = Color(0xFFE1DCD2)

    // text/*
    val textPrimary = Color(0xFF161514)
    val textSecondary = Color(0xFF5E5A54)
    val textDisabled = Color(0xFF8F887C)
    val textOnInverse = Color(0xFFF7F5F0)
    val textOnInverseMuted = Color(0xFFC9C2B4)
    val textOnAccent = Color(0xFF161514)
    val textAccentStrong = Color(0xFF6E5B00)
    val textSuccess = Color(0xFF2F6B3A)
    val textDanger = Color(0xFFB3261E)
    val textInfo = Color(0xFF3F5E70)
    val textOnDanger = Color(0xFFFFFFFF)

    // border/*
    val borderDefault = Color(0xFFE1DCD2)
    val borderStrong = Color(0xFF8F887C)
    val borderFocus = Color(0xFF161514)
    val borderDanger = Color(0xFFB3261E)
    val borderOnInverse = Color(0xFF3D3A36)

    /** Dialog / sheet scrim (bg/inverse at 55% in Figma). */
    val scrim = Color(0x8C161514)
}

/** Figma "Dimension" collection. */
object Space {
    val s1 = 4.dp
    val s2 = 8.dp
    val s3 = 12.dp
    val s4 = 16.dp
    val s5 = 20.dp
    val s6 = 24.dp
    val s8 = 32.dp
    val s10 = 40.dp
    val s12 = 48.dp
}

object Radius {
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
}

object Size {
    val touchMin = 48.dp
    val control = 56.dp
    /** Horizontal page padding used by every screen body. */
    val pagePadding = 20.dp
}
