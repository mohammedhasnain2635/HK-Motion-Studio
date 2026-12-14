package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioColorScheme = darkColorScheme(
    primary = StudioRoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = StudioBlueContainer,
    onPrimaryContainer = StudioBlueGlow,
    secondary = StudioGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = StudioGoldContainer,
    onSecondaryContainer = StudioGoldBright,
    tertiary = StudioBlueBright,
    onTertiary = PureWhite,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = ObsidianElevated,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = ObsidianElevated,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = ErrorRose,
    onError = PureWhite
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HKMotionStudioTheme(
    languageCode: String = "en",
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        typography = studioTypography(languageCode),
        shapes = StudioShapes,
        content = content
    )
}
