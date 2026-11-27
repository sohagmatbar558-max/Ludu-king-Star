package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val DarkRoyalScheme = darkColorScheme(
    primary = StarGold,
    onPrimary = MidnightVelvet,
    primaryContainer = CardSurfaceElevated,
    onPrimaryContainer = StarGoldBright,
    secondary = LudoBlue,
    onSecondary = Color.White,
    secondaryContainer = RoyalIndigoLight,
    onSecondaryContainer = TextOnDark,
    tertiary = LudoGreen,
    onTertiary = Color.White,
    background = MidnightVelvet,
    onBackground = TextOnDark,
    surface = RoyalIndigo,
    onSurface = TextOnDark,
    surfaceVariant = CardSurfaceDark,
    onSurfaceVariant = TextMutedOnDark,
    outline = Color(0xFF473FA1),
    error = LudoRed,
    onError = Color.White
)

private val LightRoyalScheme = lightColorScheme(
    primary = RoyalIndigoLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4DFFF),
    onPrimaryContainer = RoyalIndigo,
    secondary = StarGoldDeep,
    onSecondary = Color.White,
    secondaryContainer = LudoYellowSoft,
    onSecondaryContainer = Color(0xFF3E2700),
    tertiary = LudoGreen,
    onTertiary = Color.White,
    background = SoftCream,
    onBackground = TextOnLight,
    surface = LightSurface,
    onSurface = TextOnLight,
    surfaceVariant = LightCard,
    onSurfaceVariant = TextMutedOnLight,
    outline = Color(0xFFC5BFE0),
    error = LudoRed,
    onError = Color.White
)

val LudoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LudoKingStarTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkRoyalScheme else LightRoyalScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LudoTypography,
        shapes = LudoShapes,
        content = content
    )
}
