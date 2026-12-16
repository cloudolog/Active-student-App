package com.anurag.activestudent.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// OLED monochrome + Material blue (from the KONKT M3 mockup). Flat surfaces, no gradients.
private val DarkColors = darkColorScheme(
    primary = Color(0xFF0A84FF), onPrimary = Color.White,
    primaryContainer = Color(0xFF0D253F), onPrimaryContainer = Color(0xFF4DA6FF),
    secondary = Color(0xFF9E9E9E), onSecondary = Color.Black,
    secondaryContainer = Color(0xFF1E1E1E), onSecondaryContainer = Color.White,
    tertiary = Color(0xFF4DA6FF), onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF0D253F), onTertiaryContainer = Color(0xFF4DA6FF),
    error = Color(0xFFFF453A), onError = Color.White,
    errorContainer = Color(0xFF3A0D0B), onErrorContainer = Color(0xFFFF8A80),
    background = Color.Black, onBackground = Color.White,
    surface = Color.Black, onSurface = Color.White,
    surfaceVariant = Color(0xFF1E1E1E), onSurfaceVariant = Color(0xFF9E9E9E),
    outline = Color(0xFF3A3A3C), outlineVariant = Color(0xFF2A2A2A),
    inverseSurface = Color.White, inverseOnSurface = Color(0xFF121212), inversePrimary = Color(0xFF0062CC),
    surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF0D0D0D),
    surfaceContainer = Color(0xFF121212), surfaceContainerHigh = Color(0xFF141414),
    surfaceContainerHighest = Color(0xFF1E1E1E),
    surfaceTint = Color.Transparent
)

// Light counterpart with the same structure.
private val LightColors = lightColorScheme(
    primary = Color(0xFF0062CC), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF), onPrimaryContainer = Color(0xFF003A7A),
    secondary = Color(0xFF5F5F66), onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDEDF0), onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF0062CC), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDCEBFF), onTertiaryContainer = Color(0xFF003A7A),
    error = Color(0xFFD70015), onError = Color.White,
    errorContainer = Color(0xFFFFE5E3), onErrorContainer = Color(0xFF8A000D),
    background = Color.White, onBackground = Color.Black,
    surface = Color.White, onSurface = Color.Black,
    surfaceVariant = Color(0xFFEDEDF0), onSurfaceVariant = Color(0xFF5F5F66),
    outline = Color(0xFFC7C7CC), outlineVariant = Color(0xFFE3E3E8),
    inverseSurface = Color(0xFF121212), inverseOnSurface = Color.White, inversePrimary = Color(0xFF0A84FF),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF5F5F7), surfaceContainerHigh = Color(0xFFF0F0F2),
    surfaceContainerHighest = Color(0xFFE8E8ED),
    surfaceTint = Color.Transparent
)

private val AppTypography = Typography().run {
    copy(
        titleLarge = titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
        titleMedium = titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        titleSmall = titleSmall.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
        bodyMedium = bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp, letterSpacing = 0.sp),
        bodySmall = bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp),
        labelLarge = labelLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
        labelSmall = labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private val ColorScheme.isDark get() = surface.luminance() < 0.5f

/** Material has no "success" role: green status dot / credit amounts. */
val ColorScheme.success: Color get() = if (isDark) Color(0xFF30D158) else Color(0xFF1E7E34)

/** Brighter blue for prices, active nav, verified badges. */
val ColorScheme.primaryBright: Color get() = if (isDark) Color(0xFF2997FF) else primary

/** Nav bar top border. */
val ColorScheme.navBorder: Color get() = if (isDark) Color(0xFF222222) else outlineVariant

/** Muted meta text (dates, "Posted by"). */
val ColorScheme.muted: Color get() = if (isDark) Color(0xFF6E6E73) else Color(0xFF8E8E93)

/** Small 11sp caps label above a metric value. */
val MetricLabelStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp)

@Composable
fun ActiveStudentTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
