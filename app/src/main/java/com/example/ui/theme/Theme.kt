package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CampusLightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = PureWhite,
    primaryContainer = CobaltContainer,
    onPrimaryContainer = CobaltDark,
    secondary = InkSecondary,
    onSecondary = PureWhite,
    secondaryContainer = SubtleSurface,
    onSecondaryContainer = InkPrimary,
    tertiary = VerifiedEmerald,
    onTertiary = PureWhite,
    tertiaryContainer = VerifiedEmeraldBg,
    onTertiaryContainer = VerifiedEmerald,
    background = CoolAlabaster,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SubtleSurface,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = CoolAlabaster,
    surfaceContainer = SubtleSurface,
    outline = HairlineStrong,
    outlineVariant = HairlineOutline,
    error = AlertCrimson,
    onError = PureWhite,
    errorContainer = AlertCrimsonBg,
    onErrorContainer = AlertCrimson
)

val CampusShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun CampusBridgeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CampusLightColorScheme,
        typography = CampusTypography,
        shapes = CampusShapes,
        content = content
    )
}
