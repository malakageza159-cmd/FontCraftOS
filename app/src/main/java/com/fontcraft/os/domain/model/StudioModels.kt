package com.fontcraft.os.domain.model

enum class ColorEffectMode(val labelEn: String, val labelAr: String) {
    SOLID("Solid", "لون ثابت"),
    DUAL_GRADIENT("Dual Gradient", "تدرّج ثنائي"),
    NEON_GLOW("Neon Glow", "توهّج نيون"),
    COLOR_FUSION("COLRv1 Fusion", "دمج لوني")
}

/**
 * Real-time customization state managed in the Custom Studio screen.
 */
data class FontStyleConfig(
    val fontSizeSp: Float = 30f,
    val letterSpacingSp: Float = 0f,
    val lineHeightMultiplier: Float = 1.4f,
    val strokeThicknessDp: Float = 0f,
    val weightValue: Int = 400,
    val colorMode: ColorEffectMode = ColorEffectMode.DUAL_GRADIENT,
    val primaryColorHex: Long = 0xFF8DA2FF,
    val secondaryColorHex: Long = 0xFF3CE3C5,
    val glowIntensity: Float = 0.7f,
    val gradientAngleDeg: Float = 35f,
    val isItalic: Boolean = false,
    val previewLanguageIsArabic: Boolean = true,
    val customText: String = "الجمال في تفاصيل الحرف العربي\nFontCraft OS 2026"
)

/**
 * Accessible color suggestion produced by the Smart Theme Matcher (wallpaper or system theme).
 */
data class ThemePaletteSuggestion(
    val id: String,
    val labelEn: String,
    val labelAr: String,
    val source: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val surfaceHintHex: Long,
    val contrastRatio: Float,
    val recommendedMode: ColorEffectMode
)
