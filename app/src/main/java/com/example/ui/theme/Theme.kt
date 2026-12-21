package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = MoneyTrackBlue,
    onPrimary = Color.White,
    primaryContainer = MoneyTrackBluePastel,
    onPrimaryContainer = MoneyTrackBlueNavy,
    secondary = MoneyTrackBlueSoft,
    onSecondary = MoneyTrackBlueNavy,
    secondaryContainer = MoneyTrackBlueMist,
    onSecondaryContainer = MoneyTrackBlueDeep,
    tertiary = IncomeEmerald,
    onTertiary = Color.White,
    tertiaryContainer = IncomeEmeraldLight,
    onTertiaryContainer = Color(0xFF0B3B28),
    error = ExpenseCoral,
    onError = Color.White,
    errorContainer = ExpenseCoralLight,
    onErrorContainer = Color(0xFF5D131A),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFDFF),
    surfaceContainer = Color(0xFFF1F8FE),
    surfaceContainerHigh = Color(0xFFE6F2FB),
    surfaceContainerHighest = Color(0xFFDAEBF8),
)

private val DarkColorScheme = darkColorScheme(
    primary = MoneyTrackBlueSoft,
    onPrimary = Color(0xFF072136),
    primaryContainer = Color(0xFF1F4F73),
    onPrimaryContainer = Color(0xFFDDF0FC),
    secondary = MoneyTrackBlue,
    onSecondary = Color(0xFF0B2538),
    secondaryContainer = Color(0xFF193952),
    onSecondaryContainer = Color(0xFFD3E9F9),
    tertiary = Color(0xFF47C794),
    onTertiary = Color(0xFF06291B),
    tertiaryContainer = IncomeEmeraldDark,
    onTertiaryContainer = Color(0xFFB3F0D4),
    error = Color(0xFFFF828D),
    onError = Color(0xFF3E0A0F),
    errorContainer = ExpenseCoralDark,
    onErrorContainer = Color(0xFFFFD6D9),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceContainerLowest = Color(0xFF08111A),
    surfaceContainerLow = Color(0xFF101F2D),
    surfaceContainer = Color(0xFF162838),
    surfaceContainerHigh = Color(0xFF1E3448),
    surfaceContainerHighest = Color(0xFF254057),
)

val MoneyTrackShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MoneyTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = MoneyTrackShapes,
        content = content,
    )
}
