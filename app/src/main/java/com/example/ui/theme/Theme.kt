package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TrimTrackLightColorScheme = lightColorScheme(
    primary = DeepForestGreen,
    onPrimary = WarmIvory,
    primaryContainer = SageSoft,
    onPrimaryContainer = DeepForestGreen,
    secondary = MutedSage,
    onSecondary = SoftCharcoal,
    secondaryContainer = ForestContainerLight,
    onSecondaryContainer = DeepForestGreen,
    tertiary = ChampagneGold,
    onTertiary = SoftCharcoal,
    tertiaryContainer = GoldContainerLight,
    onTertiaryContainer = SoftCharcoal,
    background = WarmIvory,
    onBackground = SoftCharcoal,
    surface = PureWhite,
    onSurface = SoftCharcoal,
    surfaceVariant = IvoryDim,
    onSurfaceVariant = MutedLightText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = WarmIvory,
    surfaceContainer = IvoryDim,
    surfaceContainerHigh = ColorIvoryHigh,
    surfaceContainerHighest = IvoryBorder,
    outline = IvoryBorder,
    outlineVariant = ColorIvorySubtle,
    error = StatusOverdueRed,
    onError = PureWhite
)

private val ColorIvoryHigh get() = androidx.compose.ui.graphics.Color(0xFFECE8DD)
private val ColorIvorySubtle get() = androidx.compose.ui.graphics.Color(0xFFEBE7DC)

private val TrimTrackDarkColorScheme = darkColorScheme(
    primary = MutedSage,
    onPrimary = ForestGreenDark,
    primaryContainer = ForestContainerDark,
    onPrimaryContainer = WarmIvory,
    secondary = ChampagneGold,
    onSecondary = SoftCharcoal,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = ChampagneLight,
    tertiary = ChampagneGold,
    onTertiary = SoftCharcoal,
    background = DarkBackground,
    onBackground = WarmIvory,
    surface = DarkSurface,
    onSurface = WarmIvory,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = MutedDarkText,
    surfaceContainerLowest = ColorDarkLowest,
    surfaceContainerLow = DarkBackground,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = CharcoalHigh,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = StatusOverdueRed,
    onError = PureWhite
)

private val ColorDarkLowest get() = androidx.compose.ui.graphics.Color(0xFF0F1311)

val TrimTrackShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun TrimTrackTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TrimTrackDarkColorScheme else TrimTrackLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = TrimTrackTypography,
        shapes = TrimTrackShapes,
        content = content
    )
}
