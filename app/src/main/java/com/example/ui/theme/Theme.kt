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
    primaryContainer = MoneyTrackBlueSoft,
    onPrimaryContainer = MoneyTrackBlueNavy,
    secondary = MoneyTrackBlueDark,
    onSecondary = Color.White,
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
    surfaceContainerLow = Color(0xFFF8FBFD),
    surfaceContainer = Color(0xFFEEF5FA),
    surfaceContainerHigh = Color(0xFFE3EEF6),
    surfaceContainerHighest = Color(0xFFD7E6F2),
)

private val DarkColorScheme = darkColorScheme(
    primary = MoneyTrackBlue,
    onPrimary = Color(0xFF061E30),
    primaryContainer = Color(0xFF1F4C6E),
    onPrimaryContainer = Color(0xFFD6EBF9),
    secondary = Color(0xFF8ABCE0),
    onSecondary = Color(0xFF0B2538),
    secondaryContainer = Color(0xFF19374F),
    onSecondaryContainer = Color(0xFFCDE5F6),
    tertiary = Color(0xFF47C794),
    onTertiary = Color(0xFF06291B),
    tertiaryContainer = IncomeEmeraldDark,
    onTertiaryContainer = Color(0xFFB3F0D4),
    error = Color(0xFFFF7A85),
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
    surfaceContainerLowest = Color(0xFF081018),
    surfaceContainerLow = Color(0xFF101D29),
    surfaceContainer = Color(0xFF152534),
    surfaceContainerHigh = Color(0xFF1C3042),
    surfaceContainerHighest = Color(0xFF233B50),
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
