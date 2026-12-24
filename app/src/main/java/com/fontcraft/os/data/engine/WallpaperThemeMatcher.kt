package com.fontcraft.os.data.engine

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.palette.graphics.Palette
import com.fontcraft.os.domain.model.ColorEffectMode
import com.fontcraft.os.domain.model.ThemePaletteSuggestion
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Smart Theme Matcher:
 * Extracts vibrant/dominant swatches from the user's current wallpaper via AndroidX Palette API
 * (when permitted by the OS) and computes WCAG luminance contrast ratios against dark/light
 * surfaces. Falls back gracefully to curated Material You palettes if wallpaper access is
 * restricted (e.g., Android 13+ scoped media policies or live wallpapers).
 */
class WallpaperThemeMatcher(private val context: Context) {

    fun suggestPalettes(isDarkMode: Boolean): List<ThemePaletteSuggestion> {
        val surface = if (isDarkMode) 0xFF0E1019L else 0xFFF6F7FCL
        val extracted = extractWallpaperSwatches()

        val suggestions = mutableListOf<ThemePaletteSuggestion>()
        if (extracted != null) {
            val primary = adjustForContrast(extracted.first, surface, 4.5f, isDarkMode)
            val secondary = adjustForContrast(extracted.second, surface, 4.0f, isDarkMode)
            suggestions += ThemePaletteSuggestion(
                id = "wallpaper_live",
                labelEn = "Wallpaper Match",
                labelAr = "مطابق لخلفيتك",
                source = "WallpaperManager + Palette",
                primaryHex = primary,
                secondaryHex = secondary,
                surfaceHintHex = surface,
                contrastRatio = contrastRatio(primary, surface),
                recommendedMode = ColorEffectMode.DUAL_GRADIENT
            )
        }

        // Always include curated dark/light Material You harmonious presets
        suggestions += if (isDarkMode) {
            listOf(
                ThemePaletteSuggestion(
                    id = "aurora_iris",
                    labelEn = "Aurora Iris",
                    labelAr = "أورورا بنفسجي",
                    source = "Material You Dark",
                    primaryHex = 0xFF9FB4FFL,
                    secondaryHex = 0xFF3CE3C5L,
                    surfaceHintHex = surface,
                    contrastRatio = contrastRatio(0xFF9FB4FFL, surface),
                    recommendedMode = ColorEffectMode.DUAL_GRADIENT
                ),
                ThemePaletteSuggestion(
                    id = "cyber_neon",
                    labelEn = "Cyber Neon",
                    labelAr = "نيون سيبراني",
                    source = "Gaming Glow",
                    primaryHex = 0xFF56F0FFL,
                    secondaryHex = 0xFFFF5CD1L,
                    surfaceHintHex = surface,
                    contrastRatio = contrastRatio(0xFF56F0FFL, surface),
                    recommendedMode = ColorEffectMode.NEON_GLOW
                ),
                ThemePaletteSuggestion(
                    id = "desert_gold",
                    labelEn = "Desert Calligra",
                    labelAr = "ذهب الخط العربي",
                    source = "Arabic Classic",
                    primaryHex = 0xFFFFD07AL,
                    secondaryHex = 0xFFFF8F66L,
                    surfaceHintHex = surface,
                    contrastRatio = contrastRatio(0xFFFFD07AL, surface),
                    recommendedMode = ColorEffectMode.DUAL_GRADIENT
                ),
                ThemePaletteSuggestion(
                    id = "crisp_mono",
                    labelEn = "Pure Contrast",
                    labelAr = "تباين نقي",
                    source = "Accessibility AAA",
                    primaryHex = 0xFFF2F5FFL,
                    secondaryHex = 0xFFB8C4E0L,
                    surfaceHintHex = surface,
                    contrastRatio = contrastRatio(0xFFF2F5FFL, surface),
                    recommendedMode = ColorEffectMode.SOLID
                )
            )
        } else {
            listOf(
                ThemePaletteSuggestion(
                    id = "cobalt_ink",
                    labelEn = "Cobalt Ink",
                    labelAr = "حبر كوبالت",
                    source = "Material You Light",
                    primaryHex = 0xFF2846B8L,
                    secondaryHex = 0xFF007A74L,
                    surfaceHintHex = surface,
                    contrastRatio = contrastRatio(0xFF2846B8L, surface),
                    recommendedMode = ColorEffectMode.DUAL_GRADIENT
                ),
                ThemePaletteSuggestion(
                    id = "emerald_script",
                    labelEn = "Emerald Script",
                    labelAr = "مخطوط زمردي",
                    source = "Arabic Editorial",
                    primaryHex = 0xFF0F6B56L,
                    secondaryHex = 0xFF8C5A00L,
                    surfaceHintHex = surface,
                    contrastRatio = contrastRatio(0xFF0F6B56L, surface),
                    recommendedMode = ColorEffectMode.DUAL_GRADIENT
                ),
                ThemePaletteSuggestion(
                    id = "crimson_display",
                    labelEn = "Velvet Plum",
                    labelAr = "برقوقي مخملي",
                    source = "Display Light",
                    primaryHex = 0xFF6B21A8L,
                    secondaryHex = 0xFFBE185DL,
                    surfaceHintHex = surface,
                    contrastRatio = contrastRatio(0xFF6B21A8L, surface),
                    recommendedMode = ColorEffectMode.DUAL_GRADIENT
                ),
                ThemePaletteSuggestion(
                    id = "obsidian_ink",
                    labelEn = "Obsidian Ink",
                    labelAr = "حبر داكن",
                    source = "Accessibility AAA",
                    primaryHex = 0xFF141824L,
                    secondaryHex = 0xFF394158L,
                    surfaceHintHex = surface,
                    contrastRatio = contrastRatio(0xFF141824L, surface),
                    recommendedMode = ColorEffectMode.SOLID
                )
            )
        }
        return suggestions.take(4)
    }

    private fun extractWallpaperSwatches(): Pair<Long, Long>? = runCatching {
        val manager = WallpaperManager.getInstance(context)
        val drawable: Drawable = manager.drawable ?: return@runCatching null
        val bitmap = if (drawable is BitmapDrawable && drawable.bitmap != null) {
            Bitmap.createScaledBitmap(drawable.bitmap, 128, 128, true)
        } else {
            val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bmp
        }
        val palette = Palette.from(bitmap).generate()
        val first = palette.getVibrantColor(palette.getDominantColor(0xFF7C9BFF.toInt()))
        val second = palette.getLightVibrantColor(palette.getMutedColor(0xFF3CE3C5.toInt()))
        (first.toLong() and 0xFFFFFFFFL) or 0xFF000000L to
            ((second.toLong() and 0xFFFFFFFFL) or 0xFF000000L)
    }.getOrNull()

    companion object {
        /**
         * WCAG 2.1 contrast ratio helper (extracted for unit tests).
         */
        fun contrastRatio(fgArgb: Long, bgArgb: Long): Float {
            val l1 = relativeLuminance(fgArgb)
            val l2 = relativeLuminance(bgArgb)
            val lighter = max(l1, l2)
            val darker = min(l1, l2)
            return ((lighter + 0.05) / (darker + 0.05)).toFloat()
        }

        fun relativeLuminance(argb: Long): Double {
            fun channel(shift: Int): Double {
                val c = ((argb shr shift) and 0xFF).toDouble() / 255.0
                return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
            }
            val r = channel(16)
            val g = channel(8)
            val b = channel(0)
            return 0.2126 * r + 0.7152 * g + 0.0722 * b
        }

        fun adjustForContrast(
            colorArgb: Long,
            bgArgb: Long,
            targetRatio: Float,
            lighten: Boolean
        ): Long {
            var current = colorArgb
            repeat(6) {
                if (contrastRatio(current, bgArgb) >= targetRatio) return current
                val r = ((current shr 16) and 0xFF).toInt()
                val g = ((current shr 8) and 0xFF).toInt()
                val b = (current and 0xFF).toInt()
                val nr = if (lighten) r + ((255 - r) * 0.25f).toInt() else (r * 0.75f).toInt()
                val ng = if (lighten) g + ((255 - g) * 0.25f).toInt() else (g * 0.75f).toInt()
                val nb = if (lighten) b + ((255 - b) * 0.25f).toInt() else (b * 0.75f).toInt()
                current = 0xFF000000L or ((nr.toLong() and 0xFF) shl 16) or ((ng.toLong() and 0xFF) shl 8) or (nb.toLong() and 0xFF)
            }
            return current
        }
    }
}
