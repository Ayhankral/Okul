package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EduCoreLightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = PureWhite,
    primaryContainer = SkyLightContainer,
    onPrimaryContainer = NavyDeep,
    secondary = SkyPrimary,
    onSecondary = PureWhite,
    secondaryContainer = InfoContainerLight,
    onSecondaryContainer = NavyRoyal,
    tertiary = SuccessEmerald,
    onTertiary = PureWhite,
    tertiaryContainer = SuccessContainerLight,
    onTertiaryContainer = SuccessEmerald,
    background = IceBackground,
    onBackground = SlateTextPrimary,
    surface = PureWhite,
    onSurface = SlateTextPrimary,
    surfaceVariant = IceSurfaceVariant,
    onSurfaceVariant = SlateTextSecondary,
    outline = IceBorder,
    outlineVariant = IceSurfaceVariant,
    error = ErrorCrimson,
    onError = PureWhite,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorCrimson,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = ColorCompat.SurfaceLowLight,
    surfaceContainer = IceSurfaceVariant,
    surfaceContainerHigh = ColorCompat.SurfaceHighLight,
    surfaceContainerHighest = IceBorder,
)

private val EduCoreDarkColorScheme = darkColorScheme(
    primary = SkyBright,
    onPrimary = NavyBackgroundDark,
    primaryContainer = NavyRoyal,
    onPrimaryContainer = SlateTextDarkPrimary,
    secondary = SkyPrimary,
    onSecondary = PureWhite,
    secondaryContainer = NavyElevatedDark,
    onSecondaryContainer = SkyLightContainer,
    tertiary = SuccessEmerald,
    onTertiary = PureWhite,
    tertiaryContainer = SuccessContainerDark,
    onTertiaryContainer = SuccessContainerLight,
    background = NavyBackgroundDark,
    onBackground = SlateTextDarkPrimary,
    surface = NavySurfaceDark,
    onSurface = SlateTextDarkPrimary,
    surfaceVariant = NavyCardDark,
    onSurfaceVariant = SlateTextDarkSecondary,
    outline = IceBorderDark,
    outlineVariant = NavyCardDark,
    error = ColorCompat.ErrorDarkAccent,
    onError = NavyBackgroundDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorContainerLight,
    surfaceContainerLowest = NavyBackgroundDark,
    surfaceContainerLow = NavySurfaceDark,
    surfaceContainer = NavyCardDark,
    surfaceContainerHigh = NavyElevatedDark,
    surfaceContainerHighest = IceBorderDark,
)

private object ColorCompat {
    val SurfaceLowLight = androidx.compose.ui.graphics.Color(0xFFF9FBFD)
    val SurfaceHighLight = androidx.compose.ui.graphics.Color(0xFFE1EBF5)
    val ErrorDarkAccent = androidx.compose.ui.graphics.Color(0xFFFF8A80)
}

val EduCoreShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun EduCoreUltraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EduCoreDarkColorScheme else EduCoreLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EduCoreTypography,
        shapes = EduCoreShapes,
        content = content
    )
}
