package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class FinanceColors(
    val income: Color,
    val incomeContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val overspend: Color,
    val overspendContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val cardBorder: Color,
    val circleTileBg: Color,
    val floatingBarBg: Color
)

val LightFinanceColors = FinanceColors(
    income = IncomeGreen,
    incomeContainer = IncomeGreenContainer,
    warning = WarningOrange,
    warningContainer = WarningOrangeContainer,
    overspend = OverspendCoral,
    overspendContainer = OverspendCoralContainer,
    heroStart = Color(0xFF6555E8),
    heroEnd = Color(0xFF292D83),
    cardBorder = SoftBorder,
    circleTileBg = Color(0xFFE9EAF8),
    floatingBarBg = Color(0xFFFDFDFC)
)

val DarkFinanceColors = FinanceColors(
    income = IncomeGreenLight,
    incomeContainer = IncomeGreenContainerDark,
    warning = WarningOrange,
    warningContainer = WarningOrangeContainerDark,
    overspend = OverspendCoralDark,
    overspendContainer = OverspendCoralContainerDark,
    heroStart = Color(0xFF6555E8),
    heroEnd = Color(0xFF292D83),
    cardBorder = DarkBorder,
    circleTileBg = Color(0xFF252B3E),
    floatingBarBg = Color(0xFF202638)
)

val LocalFinanceColors = staticCompositionLocalOf { DarkFinanceColors }

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF5144C9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E0FF),
    onPrimaryContainer = Color(0xFF2D226E),
    secondary = MintTeal,
    onSecondary = Color.White,
    secondaryContainer = SoftSurfaceVariant,
    onSecondaryContainer = InkPrimary,
    tertiary = OverspendCoral,
    onTertiary = Color.White,
    tertiaryContainer = OverspendCoralContainer,
    onTertiaryContainer = Color(0xFF6B2017),
    background = OffWhiteBg,
    onBackground = InkPrimary,
    surface = CardWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = SoftBorder,
    error = OverspendCoral,
    onError = Color.White,
    errorContainer = OverspendCoralContainer,
    onErrorContainer = Color(0xFF6B2017)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFAAA0FF),
    onPrimary = Color(0xFF21165A),
    primaryContainer = Color(0xFF37306D),
    onPrimaryContainer = Color(0xFFE4DFFF),
    secondary = MintTeal,
    onSecondary = Color(0xFF062626),
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = LightInkPrimary,
    tertiary = OverspendCoralDark,
    onTertiary = Color(0xFF47120B),
    tertiaryContainer = OverspendCoralContainerDark,
    onTertiaryContainer = Color(0xFFFFB5A9),
    background = DarkBg,
    onBackground = LightInkPrimary,
    surface = DarkSurface,
    onSurface = LightInkPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = LightInkSecondary,
    outline = DarkBorder,
    error = OverspendCoralDark,
    onError = Color(0xFF47120B),
    errorContainer = OverspendCoralContainerDark,
    onErrorContainer = Color(0xFFFFB5A9)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WhereDidItGoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val financeColors = if (darkTheme) DarkFinanceColors else LightFinanceColors

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
