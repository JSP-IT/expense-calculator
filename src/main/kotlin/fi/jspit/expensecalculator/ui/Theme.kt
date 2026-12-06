package fi.jspit.expensecalculator.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import fi.jspit.expensecalculator.data.ThemeMode

/** Category colours. Each has a light and a dark variant with enough contrast against the surface. */
val CategoryPalette = listOf(
    Color(0xFF0F766E) to Color(0xFF2DD4BF),
    Color(0xFF2563EB) to Color(0xFF60A5FA),
    Color(0xFF7C3AED) to Color(0xFFA78BFA),
    Color(0xFFE11D48) to Color(0xFFFB7185),
    Color(0xFFEA580C) to Color(0xFFFB923C),
    Color(0xFFB45309) to Color(0xFFFBBF24),
    Color(0xFF15803D) to Color(0xFF4ADE80),
    Color(0xFF475569) to Color(0xFF94A3B8),
)

val UncategorizedColor = Color(0xFF9CA3AF)

/** Extra colours for figures: gains, losses and chart lines. */
data class ExtraColors(
    val positive: Color,
    val negative: Color,
    val revenue: Color,
    val cost: Color,
    val grid: Color,
    val dark: Boolean,
)

val LocalExtraColors = staticCompositionLocalOf {
    ExtraColors(Color(0xFF15803D), Color(0xFFB91C1C), Color(0xFF0F766E), Color(0xFFEA580C), Color(0xFFE5E7EB), false)
}

fun categoryColor(index: Int?, dark: Boolean): Color =
    if (index == null) UncategorizedColor else CategoryPalette[index.mod(CategoryPalette.size)].let { if (dark) it.second else it.first }

private val Light: ColorScheme = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF334155),
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFFB45309),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF4B5563),
    surfaceContainer = Color(0xFFF1F5F4),
    surfaceContainerHigh = Color(0xFFE9EEED),
    surfaceContainerLow = Color.White,
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE5E7EB),
    error = Color(0xFFB91C1C),
)

private val Dark: ColorScheme = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF134E4A),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFFCBD5E1),
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFFBBF24),
    background = Color(0xFF0B1120),
    onBackground = Color(0xFFE5E7EB),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFE5E7EB),
    surfaceVariant = Color(0xFF1F2937),
    onSurfaceVariant = Color(0xFF9CA3AF),
    surfaceContainer = Color(0xFF162030),
    surfaceContainerHigh = Color(0xFF1E293B),
    surfaceContainerLow = Color(0xFF111827),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF1F2937),
    error = Color(0xFFF87171),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Medium),
    )
}

/** Large figures on key figure cards. Tabular numbers keep columns of amounts aligned. */
val FigureStyle = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
val NumberStyle = TextStyle(fontFeatureSettings = "tnum")

@Composable
fun AppTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val extra = if (dark) {
        ExtraColors(Color(0xFF4ADE80), Color(0xFFF87171), Color(0xFF5EEAD4), Color(0xFFFB923C), Color(0xFF263244), true)
    } else {
        ExtraColors(Color(0xFF15803D), Color(0xFFB91C1C), Color(0xFF0F766E), Color(0xFFEA580C), Color(0xFFE5E7EB), false)
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalExtraColors provides extra) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = AppTypography, content = content)
    }
}
