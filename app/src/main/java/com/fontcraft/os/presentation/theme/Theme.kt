package com.fontcraft.os.presentation.theme

import android.app.Activity
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.fontcraft.os.presentation.strings.AppStrings
import com.fontcraft.os.presentation.strings.ArabicStrings
import com.fontcraft.os.presentation.strings.EnglishStrings
import com.fontcraft.os.presentation.strings.LocalAppStrings

private val FontCraftDarkColors = darkColorScheme(
    primary = Color(0xFF9FB4FF),
    onPrimary = Color(0xFF0A1B5C),
    primaryContainer = Color(0xFF1F2D6B),
    onPrimaryContainer = Color(0xFFDCE3FF),
    secondary = Color(0xFF3CE3C5),
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF0F4C42),
    onSecondaryContainer = Color(0xFF8FFBE5),
    tertiary = Color(0xFFFF8F66),
    onTertiary = Color(0xFF4B1600),
    background = Color(0xFF0B0D14),
    onBackground = Color(0xFFEAEEF9),
    surface = Color(0xFF0F121B),
    onSurface = Color(0xFFEAEEF9),
    surfaceVariant = Color(0xFF191E2D),
    onSurfaceVariant = Color(0xFFA7B1CA),
    surfaceContainerLowest = Color(0xFF080A10),
    surfaceContainerLow = Color(0xFF121622),
    surfaceContainer = Color(0xFF161B29),
    surfaceContainerHigh = Color(0xFF1D2335),
    surfaceContainerHighest = Color(0xFF252C42),
    outline = Color(0xFF333C56),
    outlineVariant = Color(0xFF232A3E)
)

private val FontCraftLightColors = lightColorScheme(
    primary = Color(0xFF3551C4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDE3FF),
    onPrimaryContainer = Color(0xFF0B1C63),
    secondary = Color(0xFF007A68),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFA5F3E3),
    onSecondaryContainer = Color(0xFF00201A),
    tertiary = Color(0xFFB6451E),
    background = Color(0xFFF6F7FC),
    onBackground = Color(0xFF121624),
    surface = Color(0xFFF6F7FC),
    onSurface = Color(0xFF121624),
    surfaceVariant = Color(0xFFE6EAF5),
    onSurfaceVariant = Color(0xFF4B546E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F2FA),
    surfaceContainer = Color(0xFFEAEEF7),
    surfaceContainerHigh = Color(0xFFE2E7F3),
    surfaceContainerHighest = Color(0xFFD9DFF0),
    outline = Color(0xFF7B85A0),
    outlineVariant = Color(0xFFD0D6E6)
)

private val FontCraftTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)

@Composable
fun FontCraftOSTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = true,
    languageCode: String = "en",
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FontCraftDarkColors
        else -> FontCraftLightColors
    }

    val strings: AppStrings = if (languageCode == "ar") ArabicStrings else EnglishStrings
    val layoutDirection = if (languageCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FontCraftTypography,
            content = content
        )
    }
}
