package com.cherryexpense.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val TealPrimary = Color(0xFF0F766E)
val TealContainer = Color(0xFFCCFBF1)
val CoralExpense = Color(0xFFDC2626)
val EmeraldIncome = Color(0xFF059669)
val AmberWarn = Color(0xFFD97706)
val SlateSurface = Color(0xFFF8FAFC)

private val AppColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = Color(0xFF134E4A),
    background = SlateSurface,
    surface = Color.White,
    surfaceVariant = Color(0xFFF1F5F9)
)

@Composable
fun CherryExpenseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        content = content
    )
}
