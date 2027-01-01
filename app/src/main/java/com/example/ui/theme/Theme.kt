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

private fun buildExtraColors(darkTheme: Boolean, colorTheme: com.example.data.model.AppColorTheme): AppExtraColors {
    return when (colorTheme) {
        com.example.data.model.AppColorTheme.ROYAL -> if (darkTheme) {
            DarkExtraColors
        } else {
            LightExtraColors
        }
        com.example.data.model.AppColorTheme.EMERALD -> if (darkTheme) {
            AppExtraColors(
                isDark = true,
                navyBackground = EmeraldDarkBg,
                cardBackground = EmeraldDarkCard,
                cardElevated = EmeraldDarkCardElevated,
                navPillBackground = EmeraldDarkNav,
                textPrimary = TextWhite,
                textSecondary = Color(0xFFB7E4E0),
                yellow = AccentYellow,
                pink = AccentPink,
                turquoise = AccentTurquoise,
                purple = AccentPurple,
                divider = EmeraldDarkDivider,
            )
        } else {
            AppExtraColors(
                isDark = false,
                navyBackground = EmeraldLightBg,
                cardBackground = EmeraldLightCard,
                cardElevated = EmeraldLightCardElevated,
                navPillBackground = EmeraldLightCard,
                textPrimary = EmeraldLightTextPrimary,
                textSecondary = EmeraldLightTextSecondary,
                yellow = AccentYellow,
                pink = AccentPink,
                turquoise = AccentTurquoise,
                purple = AccentPurple,
                divider = Color(0xFFC3EAE4),
            )
        }
        com.example.data.model.AppColorTheme.PLUM -> if (darkTheme) {
            AppExtraColors(
                isDark = true,
                navyBackground = PlumDarkBg,
                cardBackground = PlumDarkCard,
                cardElevated = PlumDarkCardElevated,
                navPillBackground = PlumDarkNav,
                textPrimary = TextWhite,
                textSecondary = Color(0xFFE0C8F2),
                yellow = AccentYellow,
                pink = AccentPink,
                turquoise = AccentTurquoise,
                purple = AccentPurple,
                divider = PlumDarkDivider,
            )
        } else {
            AppExtraColors(
                isDark = false,
                navyBackground = PlumLightBg,
                cardBackground = PlumLightCard,
                cardElevated = PlumLightCardElevated,
                navPillBackground = PlumLightCard,
                textPrimary = PlumLightTextPrimary,
                textSecondary = PlumLightTextSecondary,
                yellow = AccentYellow,
                pink = AccentPink,
                turquoise = AccentTurquoise,
                purple = AccentPurple,
                divider = Color(0xFFE5CCF5),
            )
        }
        com.example.data.model.AppColorTheme.OCEAN -> if (darkTheme) {
            AppExtraColors(
                isDark = true,
                navyBackground = OceanDarkBg,
                cardBackground = OceanDarkCard,
                cardElevated = OceanDarkCardElevated,
                navPillBackground = OceanDarkNav,
                textPrimary = TextWhite,
                textSecondary = Color(0xFFC2D9FA),
                yellow = AccentYellow,
                pink = AccentPink,
                turquoise = AccentTurquoise,
                purple = AccentPurple,
                divider = OceanDarkDivider,
            )
        } else {
            AppExtraColors(
                isDark = false,
                navyBackground = OceanLightBg,
                cardBackground = OceanLightCard,
                cardElevated = OceanLightCardElevated,
                navPillBackground = OceanLightCard,
                textPrimary = OceanLightTextPrimary,
                textSecondary = OceanLightTextSecondary,
                yellow = AccentYellow,
                pink = AccentPink,
                turquoise = AccentTurquoise,
                purple = AccentPurple,
                divider = Color(0xFFC8DDFC),
            )
        }
    }
}

@Composable
fun AnasheedTheme(
    darkTheme: Boolean = true,
    colorTheme: com.example.data.model.AppColorTheme = com.example.data.model.AppColorTheme.ROYAL,
    fontScale: Float = 1.0f,
    language: com.example.data.model.AppLanguage = com.example.data.model.AppLanguage.AR,
    content: @Composable () -> Unit,
) {
    val extraColors = buildExtraColors(darkTheme, colorTheme)
    val colorScheme = if (darkTheme) {
        AppDarkColorScheme.copy(
            background = extraColors.navyBackground,
            surface = extraColors.cardBackground,
            surfaceVariant = extraColors.cardElevated,
            onSurfaceVariant = extraColors.textSecondary,
            outline = extraColors.divider,
        )
    } else {
        AppLightColorScheme.copy(
            background = extraColors.navyBackground,
            onBackground = extraColors.textPrimary,
            surface = extraColors.cardBackground,
            onSurface = extraColors.textPrimary,
            surfaceVariant = extraColors.cardElevated,
            onSurfaceVariant = extraColors.textSecondary,
            outline = extraColors.divider,
        )
    }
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
