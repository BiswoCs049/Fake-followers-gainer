package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class GrowthExtendedColors(
    val positive: Color,
    val positiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val cardBorder: Color,
    val heroBackdrop: Color,
    val chartCoral: Color,
    val chartViolet: Color,
    val chartAmber: Color,
    val chartTeal: Color,
    val isDark: Boolean
)

val LocalGrowthColors = staticCompositionLocalOf {
    GrowthExtendedColors(
        positive = EmeraldGrowth,
        positiveContainer = EmeraldGrowthLight,
        warning = WarningAmber,
        warningContainer = WarningAmberContainer,
        cardBorder = LightOutline,
        heroBackdrop = HeroIndigo,
        chartCoral = ChartCoral,
        chartViolet = ChartViolet,
        chartAmber = ChartAmber,
        chartTeal = ChartTeal,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = CoralPrimaryContainer,
    onPrimaryContainer = CoralOnPrimaryContainer,
    secondary = SunsetSecondary,
    onSecondary = Color.White,
    secondaryContainer = SunsetSecondaryContainer,
    onSecondaryContainer = SunsetOnSecondaryContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = AmberTertiaryContainer,
    onTertiaryContainer = AmberOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonErrorContainer,
    onErrorContainer = CrimsonError
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = Color(0xFF3E001D),
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = Color(0xFF21104C),
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = ChartAmber,
    onTertiary = Color(0xFF3B1E00),
    tertiaryContainer = Color(0xFF532C00),
    onTertiaryContainer = AmberTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = CrimsonErrorDark,
    onError = Color(0xFF450A0A),
    errorContainer = CrimsonErrorDarkContainer,
    onErrorContainer = Color(0xFFFEE2E2)
)

val GramPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun GramPulseTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val extendedColors = if (darkTheme) {
        GrowthExtendedColors(
            positive = EmeraldGrowthDark,
            positiveContainer = EmeraldGrowthDarkContainer,
            warning = ChartAmber,
            warningContainer = Color(0xFF452400),
            cardBorder = DarkOutline,
            heroBackdrop = HeroIndigo,
            chartCoral = ChartCoral,
            chartViolet = DarkSecondary,
            chartAmber = ChartAmber,
            chartTeal = ChartTeal,
            isDark = true
        )
    } else {
        GrowthExtendedColors(
            positive = EmeraldGrowth,
            positiveContainer = EmeraldGrowthLight,
            warning = WarningAmber,
            warningContainer = WarningAmberContainer,
            cardBorder = LightOutline,
            heroBackdrop = HeroIndigo,
            chartCoral = CoralPrimary,
            chartViolet = SunsetSecondary,
            chartAmber = AmberTertiary,
            chartTeal = ChartTeal,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalGrowthColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = GramPulseShapes,
            content = content
        )
    }
}
