package com.djphy.quotemate.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.djphy.quotemate.core.designsystem.resources.Res
import com.djphy.quotemate.core.designsystem.resources.fira_code
import com.djphy.quotemate.core.designsystem.resources.outfit
import com.djphy.quotemate.core.designsystem.resources.radio_canada_big
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

/** Fira Code styles for quantities, dimensions and money, so digits line up. */
@Immutable
data class MonoTypography(val large: TextStyle, val medium: TextStyle, val small: TextStyle)

@Composable
private fun variableFamily(resource: FontResource, vararg weights: FontWeight): FontFamily = FontFamily(
    weights.map { weight ->
        Font(resource, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    },
)

private fun style(family: FontFamily, size: Int, weight: FontWeight, lineHeight: Int, spacing: Double = 0.0) =
    TextStyle(
        fontFamily = family,
        fontSize = size.sp,
        fontWeight = weight,
        lineHeight = lineHeight.sp,
        letterSpacing = spacing.sp,
    )

@Composable
internal fun quoteMateTypography(): Typography {
    val heading = variableFamily(Res.font.radio_canada_big, FontWeight.SemiBold, FontWeight.Bold)
    val body = variableFamily(Res.font.outfit, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold)
    return Typography(
        displayLarge = style(heading, 40, FontWeight.Bold, 46, -0.5),
        displayMedium = style(heading, 28, FontWeight.Bold, 34, -0.4),
        displaySmall = style(heading, 28, FontWeight.Bold, 34, -0.4),
        headlineLarge = style(heading, 34, FontWeight.Bold, 40, -0.3),
        headlineMedium = style(heading, 24, FontWeight.Bold, 30, -0.25),
        headlineSmall = style(heading, 20, FontWeight.SemiBold, 26, -0.2),
        titleLarge = style(body, 18, FontWeight.SemiBold, 24),
        titleMedium = style(body, 16, FontWeight.SemiBold, 22),
        titleSmall = style(body, 14, FontWeight.SemiBold, 20),
        bodyLarge = style(body, 16, FontWeight.Normal, 24),
        bodyMedium = style(body, 14, FontWeight.Normal, 20),
        bodySmall = style(body, 12, FontWeight.Normal, 16, 0.1),
        labelLarge = style(body, 14, FontWeight.SemiBold, 20, 0.1),
        labelMedium = style(body, 12, FontWeight.SemiBold, 16, 0.2),
        labelSmall = style(body, 12, FontWeight.SemiBold, 14, 0.3),
    )
}

@Composable
internal fun quoteMateMono(): MonoTypography {
    val mono = variableFamily(Res.font.fira_code, FontWeight.Medium, FontWeight.SemiBold)
    return MonoTypography(
        large = style(mono, 20, FontWeight.SemiBold, 26, -0.3),
        medium = style(mono, 14, FontWeight.Medium, 20),
        small = style(mono, 12, FontWeight.Medium, 16),
    )
}
