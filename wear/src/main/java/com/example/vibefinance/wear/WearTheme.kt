package com.example.vibefinance.wear

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.Typography
import androidx.wear.compose.material3.dynamicColorScheme

@OptIn(ExperimentalTextApi::class)
internal val WearGoogleSansFlexFontFamily: FontFamily = FontFamily(
    Font(
        R.font.google_sans_flex,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.Setting("opsz", 16f),
            FontVariation.Setting("ROND", 0f),
            FontVariation.Setting("wdth", 100f)
        )
    ),
    Font(
        R.font.google_sans_flex,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(500),
            FontVariation.Setting("opsz", 18f),
            FontVariation.Setting("ROND", 8f),
            FontVariation.Setting("wdth", 100f)
        )
    ),
    Font(
        R.font.google_sans_flex,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.Setting("opsz", 22f),
            FontVariation.Setting("ROND", 12f),
            FontVariation.Setting("wdth", 100f)
        )
    ),
    Font(
        R.font.google_sans_flex,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.Setting("opsz", 26f),
            FontVariation.Setting("ROND", 16f),
            FontVariation.Setting("wdth", 100f)
        )
    ),
)

@OptIn(ExperimentalTextApi::class)
internal val WearGoogleSansFlexDisplayFontFamily: FontFamily = FontFamily(
    Font(
        R.font.google_sans_flex,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(500),
            FontVariation.Setting("opsz", 24f),
            FontVariation.Setting("ROND", 10f),
            FontVariation.Setting("wdth", 100f)
        )
    ),
    Font(
        R.font.google_sans_flex,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.Setting("opsz", 28f),
            FontVariation.Setting("ROND", 12f),
            FontVariation.Setting("wdth", 100f)
        )
    ),
    Font(
        R.font.google_sans_flex,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.Setting("opsz", 40f),
            FontVariation.Setting("ROND", 16f),
            FontVariation.Setting("wdth", 100f)
        )
    ),
    Font(
        R.font.google_sans_flex,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(760),
            FontVariation.Setting("opsz", 44f),
            FontVariation.Setting("ROND", 18f),
            FontVariation.Setting("wdth", 100f)
        )
    ),
)

private val BaseWearFlexTypography = Typography(defaultFontFamily = WearGoogleSansFlexFontFamily)

internal val VibeWearTypography: Typography = BaseWearFlexTypography.copy(
    arcLarge = BaseWearFlexTypography.arcLarge.copy(fontFamily = WearGoogleSansFlexFontFamily),
    arcMedium = BaseWearFlexTypography.arcMedium.copy(fontFamily = WearGoogleSansFlexFontFamily),
    arcSmall = BaseWearFlexTypography.arcSmall.copy(fontFamily = WearGoogleSansFlexFontFamily),
    displayLarge = BaseWearFlexTypography.displayLarge.copy(fontFamily = WearGoogleSansFlexDisplayFontFamily),
    displayMedium = BaseWearFlexTypography.displayMedium.copy(fontFamily = WearGoogleSansFlexDisplayFontFamily),
    displaySmall = BaseWearFlexTypography.displaySmall.copy(fontFamily = WearGoogleSansFlexDisplayFontFamily),
    titleLarge = BaseWearFlexTypography.titleLarge.copy(fontFamily = WearGoogleSansFlexFontFamily),
    titleMedium = BaseWearFlexTypography.titleMedium.copy(fontFamily = WearGoogleSansFlexFontFamily),
    titleSmall = BaseWearFlexTypography.titleSmall.copy(fontFamily = WearGoogleSansFlexFontFamily),
    labelLarge = BaseWearFlexTypography.labelLarge.copy(fontFamily = WearGoogleSansFlexFontFamily),
    labelMedium = BaseWearFlexTypography.labelMedium.copy(fontFamily = WearGoogleSansFlexFontFamily),
    labelSmall = BaseWearFlexTypography.labelSmall.copy(fontFamily = WearGoogleSansFlexFontFamily),
    bodyLarge = BaseWearFlexTypography.bodyLarge.copy(fontFamily = WearGoogleSansFlexFontFamily),
    bodyMedium = BaseWearFlexTypography.bodyMedium.copy(fontFamily = WearGoogleSansFlexFontFamily),
    bodySmall = BaseWearFlexTypography.bodySmall.copy(fontFamily = WearGoogleSansFlexFontFamily),
    bodyExtraSmall = BaseWearFlexTypography.bodyExtraSmall.copy(fontFamily = WearGoogleSansFlexFontFamily),
    numeralExtraLarge = BaseWearFlexTypography.numeralExtraLarge.copy(
        fontFamily = WearGoogleSansFlexDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    ),
    numeralLarge = BaseWearFlexTypography.numeralLarge.copy(
        fontFamily = WearGoogleSansFlexDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    ),
    numeralMedium = BaseWearFlexTypography.numeralMedium.copy(
        fontFamily = WearGoogleSansFlexDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontFeatureSettings = "tnum"
    ),
    numeralSmall = BaseWearFlexTypography.numeralSmall.copy(
        fontFamily = WearGoogleSansFlexDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
    numeralExtraSmall = BaseWearFlexTypography.numeralExtraSmall.copy(
        fontFamily = WearGoogleSansFlexDisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum"
    ),
)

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
