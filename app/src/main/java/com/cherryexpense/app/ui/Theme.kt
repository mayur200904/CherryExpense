package com.cherryexpense.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val CherryPrimary = Color(0xFFBE123C)
val CherryPrimaryDark = Color(0xFFFB7185)
val CherryContainerLight = Color(0xFFFFF1F2)
val CherryContainerDark = Color(0xFF3B1220)

val HeroDarkStart = Color(0xFF1A1015)
val HeroDarkMid = Color(0xFF3E0F21)
val HeroDarkEnd = Color(0xFF701430)

val TealPrimary = CherryPrimary
val CoralExpense = Color(0xFFDC2626)
val CoralExpenseDark = Color(0xFFF87171)
val EmeraldIncome = Color(0xFF047857)
val EmeraldIncomeDark = Color(0xFF34D399)
val AmberWarn = Color(0xFFB45309)
val AmberWarnDark = Color(0xFFFBBF24)
val TransferTeal = Color(0xFF0F766E)
val TransferTealDark = Color(0xFF2DD4BF)
val SavingIndigo = Color(0xFF4F46E5)
val SavingIndigoDark = Color(0xFF818CF8)

@Immutable
data class CherryExtendedColors(
    val isDark: Boolean,
    val canvas: Color,
    val surfaceCard: Color,
    val surfaceSubtle: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val expense: Color,
    val expenseSoft: Color,
    val saving: Color,
    val savingSoft: Color,
    val income: Color,
    val incomeSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val transfer: Color,
    val transferSoft: Color,
    val accent: Color,
    val accentSoft: Color
)

private val LightExtendedColors = CherryExtendedColors(
    isDark = false,
    canvas = Color(0xFFF6F7F9),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF1F3F6),
    hairline = Color(0xFFE6EAF0),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    textMuted = Color(0xFF64748B),
    expense = CoralExpense,
    expenseSoft = Color(0xFFFEF2F2),
    saving = SavingIndigo,
    savingSoft = Color(0xFFEEF2FF),
    income = EmeraldIncome,
    incomeSoft = Color(0xFFECFDF5),
    warning = AmberWarn,
    warningSoft = Color(0xFFFFFBEB),
    transfer = TransferTeal,
    transferSoft = Color(0xFFF0FDFA),
    accent = CherryPrimary,
    accentSoft = CherryContainerLight
)

private val DarkExtendedColors = CherryExtendedColors(
    isDark = true,
    canvas = Color(0xFF0B0E14),
    surfaceCard = Color(0xFF141923),
    surfaceSubtle = Color(0xFF1C2331),
    hairline = Color(0xFF252E3F),
    textPrimary = Color(0xFFF4F6FA),
    textSecondary = Color(0xFFA6B2C5),
    textMuted = Color(0xFF7B879B),
    expense = CoralExpenseDark,
    expenseSoft = Color(0xFF2F1519),
    saving = SavingIndigoDark,
    savingSoft = Color(0xFF1B1E3C),
    income = EmeraldIncomeDark,
    incomeSoft = Color(0xFF0F2B24),
    warning = AmberWarnDark,
    warningSoft = Color(0xFF2D220E),
    transfer = TransferTealDark,
    transferSoft = Color(0xFF102A2B),
    accent = CherryPrimaryDark,
    accentSoft = CherryContainerDark
)

val LocalCherryColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = CherryPrimary,
    onPrimary = Color.White,
    primaryContainer = CherryContainerLight,
    onPrimaryContainer = Color(0xFF881337),
    secondary = TransferTeal,
    onSecondary = Color.White,
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F3F6),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE6EAF0)
)

private val DarkColorScheme = darkColorScheme(
    primary = CherryPrimaryDark,
    onPrimary = Color(0xFF3F0716),
    primaryContainer = CherryContainerDark,
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = TransferTealDark,
    onSecondary = Color(0xFF042F2E),
    background = Color(0xFF0B0E14),
    onBackground = Color(0xFFF4F6FA),
    surface = Color(0xFF141923),
    onSurface = Color(0xFFF4F6FA),
    surfaceVariant = Color(0xFF1C2331),
    onSurfaceVariant = Color(0xFFA6B2C5),
    outline = Color(0xFF364154),
    outlineVariant = Color(0xFF252E3F)
)

private val CherryTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun CherryExpenseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val extended = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalCherryColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CherryTypography,
            content = content
        )
    }
}
