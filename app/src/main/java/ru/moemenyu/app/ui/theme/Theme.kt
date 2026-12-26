package ru.moemenyu.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Brand palette (own style of «МоеМеню», not the official Magnit identity)
val BrandRed = Color(0xFFD7263D)
val BrandCoral = Color(0xFFF26A4B)
val BrandCream = Color(0xFFFFF8F2)
val BrandPeach = Color(0xFFFFE9DC)
val BrandGreen = Color(0xFF2E7D52)
val BrandGreenSoft = Color(0xFFDDF3E5)
val BrandAmber = Color(0xFFF5A524)

val BrandGradient: List<Color> = listOf(Color(0xFFD7263D), Color(0xFFF26A4B))
val GreenGradient: List<Color> = listOf(Color(0xFF2E7D52), Color(0xFF4FA36F))

private val LightColors = lightColorScheme(
    primary = Color(0xFFD7263D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDADF),
    onPrimaryContainer = Color(0xFF5A0A16),
    inversePrimary = Color(0xFFFFB3BC),
    secondary = Color(0xFF9A5426),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCC8),
    onSecondaryContainer = Color(0xFF3A1600),
    tertiary = Color(0xFF2E7D52),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC9F2DA),
    onTertiaryContainer = Color(0xFF06301B),
    background = Color(0xFFFFF8F2),
    onBackground = Color(0xFF241816),
    surface = Color(0xFFFFF8F2),
    onSurface = Color(0xFF241816),
    surfaceVariant = Color(0xFFF4E4DB),
    onSurfaceVariant = Color(0xFF74625B),
    outline = Color(0xFFA89289),
    outlineVariant = Color(0xFFE9D7CE),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF5EF),
    surfaceContainer = Color(0xFFFCEFE7),
    surfaceContainerHigh = Color(0xFFF7E8DF),
    surfaceContainerHighest = Color(0xFFF2E1D7),
    inverseSurface = Color(0xFF3A2E2B),
    inverseOnSurface = Color(0xFFFCEEE9),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB3BC),
    onPrimary = Color(0xFF680018),
    primaryContainer = Color(0xFF8E1022),
    onPrimaryContainer = Color(0xFFFFDADF),
    inversePrimary = Color(0xFFD7263D),
    secondary = Color(0xFFFFB68E),
    onSecondary = Color(0xFF552000),
    secondaryContainer = Color(0xFF783700),
    onSecondaryContainer = Color(0xFFFFDCC8),
    tertiary = Color(0xFF8FD9B2),
    onTertiary = Color(0xFF003822),
    tertiaryContainer = Color(0xFF0E5033),
    onTertiaryContainer = Color(0xFFC9F2DA),
    background = Color(0xFF1B1210),
    onBackground = Color(0xFFF5E5E0),
    surface = Color(0xFF1B1210),
    onSurface = Color(0xFFF5E5E0),
    surfaceVariant = Color(0xFF3A2D29),
    onSurfaceVariant = Color(0xFFD7C2BA),
    outline = Color(0xFF9F8B83),
    outlineVariant = Color(0xFF4E3F3A),
    surfaceContainerLowest = Color(0xFF160D0B),
    surfaceContainerLow = Color(0xFF231917),
    surfaceContainer = Color(0xFF271D1A),
    surfaceContainerHigh = Color(0xFF322724),
    surfaceContainerHighest = Color(0xFF3D312E),
    inverseSurface = Color(0xFFF5E5E0),
    inverseOnSurface = Color(0xFF3A2E2B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF000000),
)

val MoeTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.6).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.4).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 22.sp, lineHeight = 28.sp, letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 20.sp, lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 12.sp, lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp, lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 13.sp, lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.4.sp,
    ),
)

private val MoeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MoeMenuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MoeTypography,
        shapes = MoeShapes,
        content = content,
    )
}
