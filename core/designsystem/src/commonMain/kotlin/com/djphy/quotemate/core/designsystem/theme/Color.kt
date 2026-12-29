package com.djphy.quotemate.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Values come from quotemate_design_system.md ("QuoteMate Field Craft"). */
internal val LightColors = lightColorScheme(
    primary = Color(0xFF0037B0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF1D4ED8),
    onPrimaryContainer = Color(0xFFCAD3FF),
    secondary = Color(0xFF805600),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEB63C),
    onSecondaryContainer = Color(0xFF6E4900),
    tertiary = Color(0xFF7F2500),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFA73400),
    onTertiaryContainer = Color(0xFFFFC9B7),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFF7F9FB),
    onBackground = Color(0xFF191C1E),
    surface = Color(0xFFF7F9FB),
    surfaceDim = Color(0xFFD8DADC),
    surfaceBright = Color(0xFFF7F9FB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F4F6),
    surfaceContainer = Color(0xFFECEEF0),
    surfaceContainerHigh = Color(0xFFE6E8EA),
    surfaceContainerHighest = Color(0xFFE0E3E5),
    onSurface = Color(0xFF191C1E),
    surfaceVariant = Color(0xFFE0E1F4),
    onSurfaceVariant = Color(0xFF434655),
    outline = Color(0xFF747686),
    outlineVariant = Color(0xFFC4C5D7),
    inverseSurface = Color(0xFF2D3133),
    inverseOnSurface = Color(0xFFEFF1F3),
    inversePrimary = Color(0xFFB7C4FF),
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFFB7C4FF),
    onPrimary = Color(0xFF002682),
    primaryContainer = Color(0xFF1D4ED8),
    onPrimaryContainer = Color(0xFFCAD3FF),
    secondary = Color(0xFFFFBA46),
    onSecondary = Color(0xFF442C00),
    secondaryContainer = Color(0xFFC68700),
    onSecondaryContainer = Color(0xFF3E2800),
    tertiary = Color(0xFFFFB59C),
    onTertiary = Color(0xFF5C1900),
    tertiaryContainer = Color(0xFFA73400),
    onTertiaryContainer = Color(0xFFFFC9B7),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF101415),
    onBackground = Color(0xFFE0E3E5),
    surface = Color(0xFF101415),
    surfaceDim = Color(0xFF101415),
    surfaceBright = Color(0xFF363A3B),
    surfaceContainerLowest = Color(0xFF0B0F10),
    surfaceContainerLow = Color(0xFF191C1E),
    surfaceContainer = Color(0xFF1D2022),
    surfaceContainerHigh = Color(0xFF272A2C),
    surfaceContainerHighest = Color(0xFF323537),
    onSurface = Color(0xFFE0E3E5),
    surfaceVariant = Color(0xFF434655),
    onSurfaceVariant = Color(0xFFC4C5D7),
    outline = Color(0xFF8E90A0),
    outlineVariant = Color(0xFF434655),
    inverseSurface = Color(0xFFE0E3E5),
    inverseOnSurface = Color(0xFF2D3133),
    inversePrimary = Color(0xFF2151DA),
)

/** Colours Material has no slot for. Reserved for tax states, stock alerts and payment status. */
@Immutable
data class StatusColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

internal val LightStatusColors = StatusColors(
    success = Color(0xFF15803D),
    successContainer = Color(0xFFDCFCE7),
    onSuccessContainer = Color(0xFF14532D),
    warning = Color(0xFFB45309),
    warningContainer = Color(0xFFFEF3C7),
    onWarningContainer = Color(0xFF78350F),
)

/** The spec defines one set; the two text colours are lightened here to stay readable on dark surfaces. */
internal val DarkStatusColors = LightStatusColors.copy(success = Color(0xFF86EFAC), warning = Color(0xFFFCD34D))
