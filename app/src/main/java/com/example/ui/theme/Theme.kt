package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class EmpireExtendedColors(
    val midnight: Color = MidnightBlack,
    val deepNavy: Color = DeepNavy,
    val glassPanel: Color = GlassNavy,
    val glassBorder: Color = GlassBorderLight,
    val goldBorder: Color = GlassBorderGold,
    val gold: Color = MetallicGold,
    val goldBright: Color = MetallicGoldBright,
    val goldDim: Color = MetallicGoldDim,
    val cyan: Color = CyanHighlight,
    val cyanGlow: Color = CyanGlow,
    val electricBlue: Color = ElectricBlue,
    val profit: Color = ProfitEmerald,
    val loss: Color = LossCrimson,
    val warning: Color = WarningAmber,
    val silverText: Color = SilverText,
    val mutedText: Color = MutedSlate
)

val LocalEmpireColors = staticCompositionLocalOf { EmpireExtendedColors() }

private val EmpireDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = PlatinumWhite,
    primaryContainer = ElevatedNavy,
    onPrimaryContainer = CyanHighlight,
    secondary = MetallicGold,
    onSecondary = MidnightBlack,
    secondaryContainer = Color(0xFF282010),
    onSecondaryContainer = MetallicGoldBright,
    tertiary = CyanHighlight,
    onTertiary = MidnightBlack,
    background = MidnightBlack,
    onBackground = PlatinumWhite,
    surface = DeepNavy,
    onSurface = PlatinumWhite,
    surfaceVariant = SurfaceNavy,
    onSurfaceVariant = SilverText,
    outline = GlassBorderLight,
    outlineVariant = DividerSubtle,
    error = LossCrimson,
    onError = PlatinumWhite
)

val EmpireShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object EmpireTheme {
    val colors: EmpireExtendedColors
        @Composable
        get() = LocalEmpireColors.current
}

@Composable
fun EmpireVerseTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalEmpireColors provides EmpireExtendedColors()) {
        MaterialTheme(
            colorScheme = EmpireDarkColorScheme,
            typography = EmpireTypography,
            shapes = EmpireShapes,
            content = content
        )
    }
}
