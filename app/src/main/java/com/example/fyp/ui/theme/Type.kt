package com.example.fyp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.fyp.R

val BeVietnamPro = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
)

@OptIn(ExperimentalTextApi::class)
val GeistMono = FontFamily(
    Font(
        R.font.geist_mono_variable, FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        R.font.geist_mono_variable, FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
)

private val trim = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private fun style(
    family: FontFamily,
    weight: FontWeight,
    size: Int,
    lineHeight: Int,
    tracking: TextUnit = 0.em,
) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking,
    lineHeightStyle = trim,
)

/** Text styles copied from the Figma text styles (size/line height/tracking). */
@Immutable
data class SunTypography(
    val display: TextStyle = style(BeVietnamPro, FontWeight.SemiBold, 44, 48, (-0.025).em),
    val titleLarge: TextStyle = style(BeVietnamPro, FontWeight.SemiBold, 32, 38, (-0.015).em),
    val titleMedium: TextStyle = style(BeVietnamPro, FontWeight.SemiBold, 26, 32, (-0.01).em),
    val heading: TextStyle = style(BeVietnamPro, FontWeight.SemiBold, 20, 28, (-0.005).em),
    val bodyLarge: TextStyle = style(BeVietnamPro, FontWeight.Normal, 18, 28),
    val bodyLargeStrong: TextStyle = style(BeVietnamPro, FontWeight.Medium, 18, 28),
    val bodyMedium: TextStyle = style(BeVietnamPro, FontWeight.Normal, 16, 24),
    val label: TextStyle = style(BeVietnamPro, FontWeight.SemiBold, 16, 20),
    val caption: TextStyle = style(BeVietnamPro, FontWeight.Normal, 14, 20),
    /** Always render uppercase (Figma text case UPPER). */
    val overline: TextStyle = style(GeistMono, FontWeight.SemiBold, 13, 16, 0.08.em),
    val stat: TextStyle = style(BeVietnamPro, FontWeight.Medium, 40, 44, (-0.03).em),
    /** Room number plate. Uppercase. */
    val plate: TextStyle = style(GeistMono, FontWeight.Bold, 24, 28, 0.02.em),
    val plateSmall: TextStyle = style(GeistMono, FontWeight.Bold, 16, 20, 0.02.em),
)
