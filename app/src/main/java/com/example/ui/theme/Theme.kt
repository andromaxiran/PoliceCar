package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val ArcadeDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightAsphalt,
    primaryContainer = PoliceBlue,
    onPrimaryContainer = TextPrimary,
    secondary = PersianGold,
    onSecondary = MidnightAsphalt,
    secondaryContainer = SaffronAmber,
    onSecondaryContainer = MidnightAsphalt,
    tertiary = SirenRed,
    onTertiary = TextPrimary,
    background = MidnightAsphalt,
    onBackground = TextPrimary,
    surface = DeepNavySurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = TextSecondary,
    outline = DividerGlow,
    error = SirenRed,
    onError = TextPrimary,
)

val ArcadeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun TaaghibDaghTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = ArcadeDarkColorScheme,
            typography = TaaghibTypography,
            shapes = ArcadeShapes,
            content = content,
        )
    }
}
