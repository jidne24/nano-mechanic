package com.nanomechanic.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NanoBlue = Color(0xFF2764E7)
val NanoInk = Color(0xFF152238)
val NanoMuted = Color(0xFF667085)
val NanoSurface = Color(0xFFF5F7FA)

private val LightColors = lightColorScheme(
    primary = NanoBlue,
    onPrimary = Color.White,
    secondary = Color(0xFF12A594),
    background = NanoSurface,
    surface = Color.White,
    onBackground = NanoInk,
    onSurface = NanoInk,
    onSurfaceVariant = NanoMuted,
    outline = Color(0xFFE1E6EF),
)

private val BaseTypography = Typography()
private val AppFontFamily = FontFamily.SansSerif
private val AppTypography = Typography(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = AppFontFamily),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = AppFontFamily),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = AppFontFamily),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium),
    titleLarge = BaseTypography.titleLarge.copy(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
    ),
    titleMedium = BaseTypography.titleMedium.copy(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = AppFontFamily, fontWeight = FontWeight.Medium),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = AppFontFamily),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = AppFontFamily),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = AppFontFamily),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = AppFontFamily),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = AppFontFamily),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = AppFontFamily),
)

@Composable
fun NanoMechanicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        content = content,
    )
}
