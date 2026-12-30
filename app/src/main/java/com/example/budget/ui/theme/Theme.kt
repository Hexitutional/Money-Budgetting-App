package com.example.budget.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Semantic colours for signed amounts, layered on top of the single accent colour. */
data class AmountColors(
    val expense: Color,
    val income: Color,
)

/** Gradient stops used for accent-filled controls (FAB, progress bars, primary buttons). */
data class AccentGradient(
    val start: Color,
    val end: Color,
)

private val DarkAmountColors = AmountColors(
    expense = ExpenseAmountDark,
    income = IncomeAmountDark,
)

private val LightAmountColors = AmountColors(
    expense = ExpenseAmountLight,
    income = IncomeAmountLight,
)

private val DarkAccentGradient = AccentGradient(
    start = AccentYellow,
    end = AccentYellowGradientEnd,
)

private val LightAccentGradient = AccentGradient(
    start = AccentAmberLight,
    end = AccentAmberLightGradientEnd,
)

/** Amount colours for the current theme; provided by [BudgetTheme]. */
val LocalAmountColors = staticCompositionLocalOf { DarkAmountColors }

/** Accent gradient for the current theme; provided by [BudgetTheme]. */
val LocalAccentGradient = staticCompositionLocalOf { DarkAccentGradient }

private val BudgetDarkColorScheme = darkColorScheme(
    primary = AccentYellow,
    onPrimary = OnAccentDark,
    secondary = AccentYellow,
    onSecondary = OnAccentDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnBackgroundDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
)

private val BudgetLightColorScheme = lightColorScheme(
    primary = AccentAmberLight,
    onPrimary = Color.White,
    secondary = AccentAmberLight,
    onSecondary = Color.White,
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnBackgroundLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
)

/**
 * App theme with dark as the design baseline and light following the system setting.
 * Dynamic Material You colour is intentionally disabled to keep the single accent colour.
 */
@Composable
fun BudgetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) BudgetDarkColorScheme else BudgetLightColorScheme
    val amountColors = if (darkTheme) DarkAmountColors else LightAmountColors
    val accentGradient = if (darkTheme) DarkAccentGradient else LightAccentGradient
    CompositionLocalProvider(
        LocalAmountColors provides amountColors,
        LocalAccentGradient provides accentGradient,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BudgetTypography,
            content = content,
        )
    }
}
