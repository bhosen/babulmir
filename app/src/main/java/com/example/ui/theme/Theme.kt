package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightAtelierColors = lightColorScheme(
    primary = MulberryPrimary,
    onPrimary = OnMulberryPrimary,
    primaryContainer = BlushContainer,
    onPrimaryContainer = OnBlushContainer,
    secondary = ChampagneSecondary,
    onSecondary = OnChampagneSecondary,
    secondaryContainer = ChampagneContainer,
    onSecondaryContainer = OnChampagneContainer,
    tertiary = SageTertiary,
    onTertiary = OnSageTertiary,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    background = IvoryBackground,
    onBackground = EspressoOnBackground,
    surface = SilkSurface,
    onSurface = EspressoOnBackground,
    surfaceVariant = SilkSurfaceVariant,
    onSurfaceVariant = WarmTaupeOnSurfaceVariant,
    outline = SilkOutline,
    outlineVariant = SilkOutlineVariant,
    error = ErrorCrimson,
    onError = OnErrorWhite,
    errorContainer = ErrorBlush,
    onErrorContainer = OnErrorCrimson
)

private val DarkAtelierColors = darkColorScheme(
    primary = RoseMulberryDark,
    onPrimary = OnRoseMulberryDark,
    primaryContainer = MulberryContainerDark,
    onPrimaryContainer = OnMulberryContainerDark,
    secondary = ChampagneDark,
    onSecondary = OnChampagneDark,
    secondaryContainer = ChampagneContainerDark,
    onSecondaryContainer = OnChampagneContainerDark,
    tertiary = SageDark,
    onTertiary = OnSageDark,
    tertiaryContainer = SageContainerDark,
    onTertiaryContainer = OnSageContainerDark,
    background = VelvetDarkBackground,
    onBackground = IvoryOnDark,
    surface = VelvetDarkSurface,
    onSurface = IvoryOnDark,
    surfaceVariant = VelvetDarkSurfaceVariant,
    onSurfaceVariant = MauveOnDarkSurfaceVariant,
    outline = VelvetOutlineDark,
    outlineVariant = VelvetOutlineVariantDark
)

val AtelierShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SilkAndStitchTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkAtelierColors else LightAtelierColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AtelierShapes,
        content = content
    )
}
