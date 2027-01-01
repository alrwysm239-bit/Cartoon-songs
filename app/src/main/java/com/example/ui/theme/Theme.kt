package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

@Immutable
data class AppExtraColors(
    val isDark: Boolean,
    val navyBackground: Color,
    val cardBackground: Color,
    val cardElevated: Color,
    val navPillBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val yellow: Color,
    val pink: Color,
    val turquoise: Color,
    val purple: Color,
    val divider: Color,
)

private val DarkExtraColors = AppExtraColors(
    isDark = true,
    navyBackground = NavyDeep,
    cardBackground = CardIndigo,
    cardElevated = CardIndigoElevated,
    navPillBackground = NavPillBg,
    textPrimary = TextWhite,
    textSecondary = TextLavender,
    yellow = AccentYellow,
    pink = AccentPink,
    turquoise = AccentTurquoise,
    purple = AccentPurple,
    divider = DividerIndigo,
)

private val LightExtraColors = AppExtraColors(
    isDark = false,
    navyBackground = LightBackground,
    cardBackground = LightSurface,
    cardElevated = LightSurfaceVariant,
    navPillBackground = LightNavPill,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    yellow = AccentYellow,
    pink = AccentPink,
    turquoise = AccentTurquoise,
    purple = AccentPurple,
    divider = LightDivider,
)

val LocalAppColors = staticCompositionLocalOf { DarkExtraColors }

private val AppDarkColorScheme = darkColorScheme(
    primary = AccentYellow,
    onPrimary = NavyDeep,
    secondary = AccentTurquoise,
    onSecondary = NavyDeep,
    tertiary = AccentPink,
    onTertiary = TextWhite,
    background = NavyDeep,
    onBackground = TextWhite,
    surface = CardIndigo,
    onSurface = TextWhite,
    surfaceVariant = CardIndigoElevated,
    onSurfaceVariant = TextLavender,
    outline = DividerIndigo,
)

private val AppLightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = TextWhite,
    secondary = AccentTurquoise,
    onSecondary = NavyDeep,
    tertiary = AccentPink,
    onTertiary = TextWhite,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightDivider,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AnasheedTheme(
    darkTheme: Boolean = true,
    fontScale: Float = 1.0f,
    language: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.AR,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) AppDarkColorScheme else AppLightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors
    val typography = createAppTypography(fontScale)
    val layoutDirection = if (language == com.example.data.model.AppLanguage.AR) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }
    val strings = if (language == com.example.data.model.AppLanguage.AR) {
        ArabicStrings
    } else {
        EnglishStrings
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppColors provides extraColors,
        LocalAppStrings provides strings,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
