package com.example.vibefinance.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.vibefinance.R

@OptIn(ExperimentalTextApi::class)
private fun buildGoogleSansFlexBodyFamily(): FontFamily =
    if (Build.VERSION.SDK_INT >= 26) {
        FontFamily(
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
            Font(
                R.font.google_sans_flex,
                weight = FontWeight.ExtraBold,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(780),
                    FontVariation.Setting("opsz", 32f),
                    FontVariation.Setting("ROND", 18f),
                    FontVariation.Setting("wdth", 100f)
                )
            ),
            Font(
                R.font.google_sans_flex,
                weight = FontWeight.Black,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(840),
                    FontVariation.Setting("opsz", 36f),
                    FontVariation.Setting("ROND", 20f),
                    FontVariation.Setting("wdth", 100f)
                )
            )
        )
    } else {
        FontFamily(
            Font(R.font.google_sans_flex_regular, weight = FontWeight.Normal),
            Font(R.font.google_sans_flex_regular, weight = FontWeight.Medium),
            Font(R.font.google_sans_flex_bold, weight = FontWeight.SemiBold),
            Font(R.font.google_sans_flex_bold, weight = FontWeight.Bold),
            Font(R.font.google_sans_flex_bold, weight = FontWeight.ExtraBold),
            Font(R.font.google_sans_flex_bold, weight = FontWeight.Black)
        )
    }

@OptIn(ExperimentalTextApi::class)
private fun buildGoogleSansFlexDisplayFamily(): FontFamily =
    if (Build.VERSION.SDK_INT >= 26) {
        FontFamily(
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
            Font(
                R.font.google_sans_flex,
                weight = FontWeight.Black,
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(800),
                    FontVariation.Setting("opsz", 48f),
                    FontVariation.Setting("ROND", 20f),
                    FontVariation.Setting("wdth", 100f)
                )
            )
        )
    } else {
        FontFamily(
            Font(R.font.google_sans_flex_regular, weight = FontWeight.Medium),
            Font(R.font.google_sans_flex_bold, weight = FontWeight.SemiBold),
            Font(R.font.google_sans_flex_bold, weight = FontWeight.Bold),
            Font(R.font.google_sans_flex_bold, weight = FontWeight.ExtraBold),
            Font(R.font.google_sans_flex_bold, weight = FontWeight.Black)
        )
    }

val GoogleSansFlexFontFamily: FontFamily = buildGoogleSansFlexBodyFamily()
val GoogleSansFlexDisplayFontFamily: FontFamily = buildGoogleSansFlexDisplayFamily()

// Preserve legacy token names mapped onto Google Sans Flex so existing call sites upgrade automatically.
val Inter = GoogleSansFlexFontFamily
val InterFontFamily = GoogleSansFlexFontFamily
val JetBrainsMono = GoogleSansFlexDisplayFontFamily
val JetBrainsMonoFontFamily = GoogleSansFlexDisplayFontFamily

val Typography = Typography(
    // displayLarge (42sp, Google Sans Flex Display, Bold, tabular numerals)
    displayLarge = TextStyle(
        fontFamily = GoogleSansFlexDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum"
    ),
    // displayMedium (32sp, Google Sans Flex Display, Bold, tabular numerals)
    displayMedium = TextStyle(
        fontFamily = GoogleSansFlexDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum"
    ),
    // displaySmall (28sp, Google Sans Flex Display, Bold, tabular numerals)
    displaySmall = TextStyle(
        fontFamily = GoogleSansFlexDisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.15).sp,
        fontFeatureSettings = "tnum"
    ),
    // headlineLarge (32sp, Google Sans Flex, SemiBold)
    headlineLarge = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 0.sp
    ),
    // headlineMedium (24sp, Google Sans Flex, SemiBold)
    headlineMedium = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp
    ),
    // headlineSmall (20sp, Google Sans Flex, SemiBold)
    headlineSmall = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    // titleLarge (20sp, Google Sans Flex, Medium)
    titleLarge = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    // titleMedium (16sp, Google Sans Flex, Medium)
    titleMedium = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp
    ),
    // titleSmall (14sp, Google Sans Flex, Medium)
    titleSmall = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    // bodyLarge (16sp, Google Sans Flex, Normal)
    bodyLarge = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.25.sp
    ),
    // bodyMedium (14sp, Google Sans Flex, Normal)
    bodyMedium = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    // bodySmall (12sp, Google Sans Flex, Normal)
    bodySmall = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    // labelLarge (14sp, Google Sans Flex, Medium)
    labelLarge = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    // labelMedium (12sp, Google Sans Flex, Medium)
    labelMedium = TextStyle(
        fontFamily = GoogleSansFlexFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    // labelSmall (12sp, Google Sans Flex Display, Medium, tabular numerals)
    labelSmall = TextStyle(
        fontFamily = GoogleSansFlexDisplayFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum"
    )
)

