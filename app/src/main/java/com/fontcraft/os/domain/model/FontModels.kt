package com.fontcraft.os.domain.model

/**
 * Primary typographic categories supported by FontCraft OS.
 * Covers Latin, Arabic calligraphy/modern families, COLRv1/SVG Color Fusion, and Emoji packs.
 */
enum class FontCategory(
    val displayNameEn: String,
    val displayNameAr: String,
    val isArabicFocused: Boolean = false,
    val isSpecialPack: Boolean = false
) {
    ALL("All", "الكل"),
    MODERN_SANS("Modern Sans", "سانس عصري"),
    CLASSIC_SERIF("Classic Serif", "سيريف كلاسيكي"),
    CALLIGRAPHIC("Calligraphic", "خطي زخرفي"),
    HANDWRITTEN("Handwritten", "خط يدوي"),
    GAMING_TECH("Gaming / Tech", "ألعاب وتقنية"),
    ARABIC_NASKH("Arabic Naskh", "نسخ عربي", isArabicFocused = true),
    ARABIC_RUQAH("Arabic Ruq'ah", "رقعة عربي", isArabicFocused = true),
    ARABIC_KUFIC("Arabic Kufic", "كوفي عربي", isArabicFocused = true),
    ARABIC_DIWANI("Arabic Diwani", "ديواني عربي", isArabicFocused = true),
    ARABIC_MODERN("Arabic Modern", "عربي حديث", isArabicFocused = true),
    CUTE_ROUNDED("Cute / Rounded", "لطيف ومستدير"),
    BOLD_DISPLAY("Bold / Display", "عريض وعناوين"),
    MINIMALIST("Minimalist", "بسيط ومينيمال"),
    COLOR_FUSION("Color / COLRv1", "ملوّن COLRv1", isSpecialPack = true),
    EMOJI_PACK("Emoji Packs", "حزم إيموجي", isSpecialPack = true)
}

enum class FontLanguage(val labelEn: String, val labelAr: String) {
    ALL("All Languages", "كل اللغات"),
    ENGLISH("English", "الإنجليزية"),
    ARABIC("Arabic", "العربية"),
    BILINGUAL("AR + EN", "عربي + إنجليزي")
}

enum class FontWeightSpec(val cssWeight: Int, val labelEn: String, val labelAr: String) {
    THIN(100, "Thin", "رفيع جداً"),
    EXTRA_LIGHT(200, "ExtraLight", "خفيف جداً"),
    LIGHT(300, "Light", "خفيف"),
    REGULAR(400, "Regular", "عادي"),
    MEDIUM(500, "Medium", "متوسط"),
    SEMI_BOLD(600, "SemiBold", "نصف عريض"),
    BOLD(700, "Bold", "عريض"),
    EXTRA_BOLD(800, "ExtraBold", "شديد العُرض");

    companion object {
        fun fromCssWeight(weight: Int): FontWeightSpec =
            entries.minByOrNull { kotlin.math.abs(it.cssWeight - weight) } ?: REGULAR
    }
}

enum class FontSortOrder(val labelEn: String, val labelAr: String) {
    POPULARITY("Most Popular", "الأكثر شهرة"),
    WEIGHT_ASC("Weight (Light→Bold)", "الوزن (خفيف←عريض)"),
    NAME_ASC("Name (A–Z)", "الاسم (أ–ي)"),
    COLOR_FIRST("Color & Emoji First", "الملوّنة أولاً")
}

enum class ColorFontFormat(val badge: String) {
    STANDARD("TTF/OTF"),
    COLRV1("COLRv1"),
    SVG_OPENTYPE("SVG-OT"),
    EMOJI_CBDT("EMOJI")
}

enum class PreviewRenderHint {
    SANS,
    SERIF,
    MONOSPACE,
    CURSIVE
}

/**
 * Rich catalog entry representing a downloadable, bundled, or locally imported typeface/emoji pack.
 */
data class FontItem(
    val id: String,
    val name: String,
    val arabicDisplayName: String,
    val designer: String,
    val category: FontCategory,
    val language: FontLanguage,
    val availableWeights: List<Int>,
    val defaultWeight: Int = 400,
    val popularityScore: Int,
    val downloadsLabel: String,
    val sizeKb: Int,
    val format: ColorFontFormat = ColorFontFormat.STANDARD,
    val sampleEnglish: String = "Design speaks louder than words.",
    val sampleArabic: String = "الجمال في تفاصيل الحرف العربي.",
    val assetFileName: String? = null,
    val googleFontFamily: String? = null,
    val downloadUrl: String? = null,
    val fallbackRenderHint: PreviewRenderHint = PreviewRenderHint.SANS,
    val accentHex: Long = 0xFF7C9BFF,
    val secondaryHex: Long = 0xFF3CE3C5,
    val isColorFusion: Boolean = false,
    val isEmojiPack: Boolean = false,
    val emojiPreviewGlyphs: String = "",
    val isFavorite: Boolean = false,
    val isDownloaded: Boolean = false,
    val localFilePath: String? = null,
    val publicExportPath: String? = null
) {
    val isArabicCapable: Boolean
        get() = language == FontLanguage.ARABIC || language == FontLanguage.BILINGUAL
}

/**
 * Filter state passed from Explore UI to the repository/use case.
 */
data class FontFilterQuery(
    val searchText: String = "",
    val category: FontCategory = FontCategory.ALL,
    val language: FontLanguage = FontLanguage.ALL,
    val minWeight: Int = 100,
    val maxWeight: Int = 800,
    val colorAndEmojiOnly: Boolean = false,
    val sortOrder: FontSortOrder = FontSortOrder.POPULARITY
)
