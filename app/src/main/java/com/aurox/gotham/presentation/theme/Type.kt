package com.aurox.gotham.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aurox.gotham.R

/** Overpass is an open descendant of Highway Gothic, the lettering on US street signs. */
@OptIn(ExperimentalTextApi::class)
private val Overpass = FontFamily(
    listOf(FontWeight.Normal, FontWeight.SemiBold, FontWeight.Bold, FontWeight.Black).map {
        Font(R.font.overpass, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
    }
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.0) = TextStyle(
    fontFamily = Overpass,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp
)

val Typography = Typography(
    displayLarge = style(56, 58, FontWeight.Black, -1.0),
    displayMedium = style(44, 46, FontWeight.Black, -0.8),
    displaySmall = style(36, 40, FontWeight.Black, -0.5),
    headlineLarge = style(32, 36, FontWeight.Black, -0.4),
    headlineMedium = style(28, 32, FontWeight.Black, -0.3),
    headlineSmall = style(24, 28, FontWeight.Black, -0.2),
    titleLarge = style(21, 26, FontWeight.Bold),
    titleMedium = style(17, 24, FontWeight.Bold),
    titleSmall = style(15, 20, FontWeight.Bold),
    bodyLarge = style(16, 24),
    bodyMedium = style(15, 22),
    bodySmall = style(13, 18),
    labelLarge = style(15, 20, FontWeight.SemiBold),
    labelMedium = style(13, 18, FontWeight.SemiBold),
    labelSmall = style(12, 16, FontWeight.SemiBold)
)
