package com.example.vibefinance.wear

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.dynamicColorScheme

internal val VibeWearFallbackColorScheme = ColorScheme(
    primary = Color(0xFFB9F4CB),
    primaryDim = Color(0xFF9ED7B0),
    onPrimary = Color(0xFF00391E),
    primaryContainer = Color(0xFF14512E),
    onPrimaryContainer = Color(0xFFB9F4CB),
    secondary = Color(0xFFB7CCB9),
    secondaryDim = Color(0xFF9CB09E),
    onSecondary = Color(0xFF223527),
    secondaryContainer = Color(0xFF394B3D),
    onSecondaryContainer = Color(0xFFD3E8D5),
    tertiary = Color(0xFFA2CED9),
    tertiaryDim = Color(0xFF87B2BD),
    onTertiary = Color(0xFF013640),
    tertiaryContainer = Color(0xFF204D57),
    onTertiaryContainer = Color(0xFFBEEAF5),
    surfaceContainerLow = Color(0xFF141815),
    surfaceContainer = Color(0xFF1C211D),
    surfaceContainerHigh = Color(0xFF262B27),
    onSurface = Color(0xFFE3E9E2),
    onSurfaceVariant = Color(0xFFC1C9C0),
    outline = Color(0xFF8B938B),
    outlineVariant = Color(0xFF414942),
    background = Color.Black,
    onBackground = Color(0xFFE3E9E2),
    error = Color(0xFFFFB4AB),
    errorDim = Color(0xFFE59B92),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

internal fun vibeWearColorScheme(context: Context): ColorScheme =
    dynamicColorScheme(context) ?: VibeWearFallbackColorScheme

@Composable
internal fun rememberIsAmbient(): Boolean =
    LocalAmbientModeManager.current?.currentAmbientMode is AmbientMode.Ambient
