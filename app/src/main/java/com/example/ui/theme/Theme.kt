package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ZapDarkColorScheme = darkColorScheme(
    primary = EmeraldVibrant,
    onPrimary = Color(0xFF002414),
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = EmeraldSoft,
    secondary = CyanAccent,
    onSecondary = Color(0xFF001E2E),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = CyanSoft,
    tertiary = AmberHighlight,
    onTertiary = Color(0xFF2B1800),
    background = DarkBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    error = CoralAlert,
    onError = Color.White,
    outline = Color(0xFF28483A)
)

private val ZapLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = CyanAccent,
    onSecondary = Color.White,
    secondaryContainer = CyanSoft,
    onSecondaryContainer = Color(0xFF075985),
    tertiary = AmberHighlight,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    error = CoralAlert,
    onError = Color.White,
    outline = Color(0xFFCBDAD2)
)

@Composable
fun ZapFlowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ZapDarkColorScheme else ZapLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ZapFlowTypography,
        content = content
    )
}
