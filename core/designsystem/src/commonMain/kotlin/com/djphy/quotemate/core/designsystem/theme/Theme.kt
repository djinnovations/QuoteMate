package com.djphy.quotemate.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

private val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }
private val LocalMonoTypography = staticCompositionLocalOf<MonoTypography> { error("QuoteMateTheme is missing") }

private val QuoteMateShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val section = 32.dp
}

@Composable
fun QuoteMateTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalStatusColors provides if (darkTheme) DarkStatusColors else LightStatusColors,
        LocalMonoTypography provides quoteMateMono(),
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = quoteMateTypography(),
            shapes = QuoteMateShapes,
            content = content,
        )
    }
}

/** Theme values beyond Material's own, e.g. `QuoteMateTheme.mono.large`. */
object QuoteMateTheme {
    val status: StatusColors
        @Composable @ReadOnlyComposable get() = LocalStatusColors.current
    val mono: MonoTypography
        @Composable @ReadOnlyComposable get() = LocalMonoTypography.current
}
