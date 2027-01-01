package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal, FontWeight.SemiBold),
    Font(R.font.tajawal, FontWeight.Bold),
)

fun createAppTypography(scale: Float = 1.0f): Typography {
    fun s(base: Float) = (base * scale).sp

    return Typography(
        headlineLarge = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(28f),
            lineHeight = s(36f),
        ),
        headlineMedium = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(24f),
            lineHeight = s(32f),
        ),
        headlineSmall = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(20f),
            lineHeight = s(28f),
        ),
        titleLarge = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(18f),
            lineHeight = s(26f),
        ),
        titleMedium = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(16f),
            lineHeight = s(24f),
        ),
        titleSmall = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(14f),
            lineHeight = s(20f),
        ),
        bodyLarge = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(16f),
            lineHeight = s(24f),
        ),
        bodyMedium = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(14f),
            lineHeight = s(20f),
        ),
        bodySmall = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(12f),
            lineHeight = s(18f),
        ),
        labelLarge = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(15f),
            lineHeight = s(20f),
        ),
        labelMedium = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(12f),
            lineHeight = s(16f),
        ),
        labelSmall = TextStyle(
            fontFamily = TajawalFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(11f),
            lineHeight = s(14f),
        ),
    )
}
