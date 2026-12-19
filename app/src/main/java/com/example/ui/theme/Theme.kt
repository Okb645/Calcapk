package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class CalculatorColors(
    val background: Color,
    val surface: Color,
    val keyDigit: Color,
    val keyDigitBorder: Color,
    val keyDigitContent: Color,
    val keyUtility: Color,
    val keyUtilityContent: Color,
    val keyOperator: Color,
    val keyOperatorContent: Color,
    val keyOperatorActive: Color,
    val keyOperatorActiveContent: Color,
    val keyEquals: Color,
    val keyEqualsContent: Color,
    val displayPrimary: Color,
    val displaySecondary: Color,
    val divider: Color,
    val error: Color,
    val isDark: Boolean,
)

private val LightCalculatorColors = CalculatorColors(
    background = ChalkBackground,
    surface = ChalkSurface,
    keyDigit = ChalkKeyDigit,
    keyDigitBorder = ChalkKeyDigitBorder,
    keyDigitContent = ChalkInk,
    keyUtility = ChalkKeyUtility,
    keyUtilityContent = ChalkInk,
    keyOperator = ChalkKeyOperator,
    keyOperatorContent = ChalkVermilion,
    keyOperatorActive = ChalkVermilion,
    keyOperatorActiveContent = Color.White,
    keyEquals = ChalkVermilion,
    keyEqualsContent = Color.White,
    displayPrimary = ChalkInk,
    displaySecondary = ChalkInkMuted,
    divider = ChalkDivider,
    error = ChalkError,
    isDark = false,
)

private val DarkCalculatorColors = CalculatorColors(
    background = ObsidianBackground,
    surface = ObsidianSurface,
    keyDigit = ObsidianKeyDigit,
    keyDigitBorder = ObsidianKeyDigitBorder,
    keyDigitContent = ObsidianInk,
    keyUtility = ObsidianKeyUtility,
    keyUtilityContent = ObsidianInk,
    keyOperator = ObsidianKeyOperator,
    keyOperatorContent = ObsidianEmberText,
    keyOperatorActive = ObsidianEmber,
    keyOperatorActiveContent = Color.White,
    keyEquals = ObsidianEmber,
    keyEqualsContent = Color.White,
    displayPrimary = ObsidianInk,
    displaySecondary = ObsidianInkMuted,
    divider = ObsidianDivider,
    error = ObsidianError,
    isDark = true,
)

val LocalCalculatorColors = staticCompositionLocalOf { LightCalculatorColors }

private val LightColorScheme = lightColorScheme(
    primary = ChalkVermilion,
    onPrimary = Color.White,
    primaryContainer = ChalkKeyOperator,
    onPrimaryContainer = ChalkVermilion,
    secondary = ChalkKeyUtility,
    onSecondary = ChalkInk,
    background = ChalkBackground,
    onBackground = ChalkInk,
    surface = ChalkSurface,
    onSurface = ChalkInk,
    surfaceVariant = ChalkKeyUtility,
    onSurfaceVariant = ChalkInkMuted,
    outlineVariant = ChalkDivider,
    error = ChalkError,
)

private val DarkColorScheme = darkColorScheme(
    primary = ObsidianEmber,
    onPrimary = Color.White,
    primaryContainer = ObsidianKeyOperator,
    onPrimaryContainer = ObsidianEmberText,
    secondary = ObsidianKeyUtility,
    onSecondary = ObsidianInk,
    background = ObsidianBackground,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianKeyUtility,
    onSurfaceVariant = ObsidianInkMuted,
    outlineVariant = ObsidianDivider,
    error = ObsidianError,
)

val CalculatorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun CalculatorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val calculatorColors = if (darkTheme) DarkCalculatorColors else LightCalculatorColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalCalculatorColors provides calculatorColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CalculatorTypography,
            shapes = CalculatorShapes,
            content = content,
        )
    }
}
