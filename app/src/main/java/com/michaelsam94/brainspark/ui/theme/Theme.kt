package com.michaelsam94.brainspark.ui.theme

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
data class BrainSparkAccents(
    val sparkAmber: Color,
    val sparkAmberContainer: Color,
    val onSparkAmberContainer: Color,
    val vitalityEmerald: Color,
    val vitalityEmeraldContainer: Color,
    val onVitalityEmeraldContainer: Color,
    val dualViolet: Color,
    val cyanBeacon: Color,
    val cardBorder: Color,
    val heroStart: Color,
    val heroEnd: Color
)

val LocalBrainSparkAccents = staticCompositionLocalOf {
    BrainSparkAccents(
        sparkAmber = SparkAmber,
        sparkAmberContainer = AmberContainerLight,
        onSparkAmberContainer = Color(0xFF78350F),
        vitalityEmerald = VitalityEmerald,
        vitalityEmeraldContainer = EmeraldContainerLight,
        onVitalityEmeraldContainer = Color(0xFF065F46),
        dualViolet = DualViolet,
        cyanBeacon = CyanBeacon,
        cardBorder = SubtleBorderLight,
        heroStart = MidnightNavy,
        heroEnd = Color(0xFF172554)
    )
}

private val LightColorScheme = lightColorScheme(
    primary = ElectricCobalt,
    onPrimary = Color.White,
    primaryContainer = CobaltContainerLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = VitalityEmerald,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = SparkAmber,
    onTertiary = MidnightNavy,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    background = AlabasterSurface,
    onBackground = InkPrimaryLight,
    surface = PureWhiteCard,
    onSurface = InkPrimaryLight,
    surfaceVariant = SoftCoolSurface,
    onSurfaceVariant = InkSecondaryLight,
    outline = SubtleBorderLight,
    error = CoralAlert,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCobaltLight,
    onPrimary = MidnightNavy,
    primaryContainer = CobaltContainerDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = VitalityEmeraldLight,
    onSecondary = MidnightNavy,
    secondaryContainer = EmeraldContainerDark,
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = SparkAmberLight,
    onTertiary = MidnightNavy,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = MidnightNavy,
    onBackground = InkPrimaryDark,
    surface = DeepSlate,
    onSurface = InkPrimaryDark,
    surfaceVariant = SlateCardDark,
    onSurfaceVariant = InkSecondaryDark,
    outline = SlateBorderDark,
    error = CoralAlert,
    onError = Color.White
)

private val BrainSparkShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BrainSparkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val accents = if (darkTheme) {
        BrainSparkAccents(
            sparkAmber = SparkAmberLight,
            sparkAmberContainer = AmberContainerDark,
            onSparkAmberContainer = Color(0xFFFEF3C7),
            vitalityEmerald = VitalityEmeraldLight,
            vitalityEmeraldContainer = EmeraldContainerDark,
            onVitalityEmeraldContainer = Color(0xFFD1FAE5),
            dualViolet = DualVioletLight,
            cyanBeacon = Color(0xFF22D3EE),
            cardBorder = SlateBorderDark,
            heroStart = Color(0xFF0F172A),
            heroEnd = Color(0xFF1E293B)
        )
    } else {
        BrainSparkAccents(
            sparkAmber = SparkAmber,
            sparkAmberContainer = AmberContainerLight,
            onSparkAmberContainer = Color(0xFF78350F),
            vitalityEmerald = VitalityEmerald,
            vitalityEmeraldContainer = EmeraldContainerLight,
            onVitalityEmeraldContainer = Color(0xFF065F46),
            dualViolet = DualViolet,
            cyanBeacon = CyanBeacon,
            cardBorder = SubtleBorderLight,
            heroStart = MidnightNavy,
            heroEnd = Color(0xFF1E3A8A)
        )
    }

    CompositionLocalProvider(LocalBrainSparkAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BrainSparkTypography,
            shapes = BrainSparkShapes,
            content = content
        )
    }
}
