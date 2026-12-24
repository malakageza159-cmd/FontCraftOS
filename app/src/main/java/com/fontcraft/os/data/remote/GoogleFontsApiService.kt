package com.fontcraft.os.data.remote

import com.fontcraft.os.BuildConfig
import com.fontcraft.os.data.engine.TtfMetadataParser
import com.fontcraft.os.domain.model.ColorFontFormat
import com.fontcraft.os.domain.model.FontCategory
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.FontLanguage
import com.fontcraft.os.domain.model.PreviewRenderHint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Integrates with the official Google Fonts Developer API v1:
 *   https://www.googleapis.com/webfonts/v1/webfonts?key=YOUR_KEY&sort=popularity
 *
 * Setup instructions:
 *  1. Enable "Google Fonts Developer API" in Google Cloud Console.
 *  2. Add `GOOGLE_FONTS_API_KEY=AIza...` to `<project-root>/local.properties`.
 *  3. Rebuild the project so `BuildConfig.GOOGLE_FONTS_API_KEY` is populated.
 *
 * When no API key is configured, [fetchPopularFonts] returns a friendly empty failure so the app
 * continues working offline using its bundled `assets/fonts/` and local curated catalog.
 */
class GoogleFontsApiService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {

    suspend fun fetchPopularFonts(
        apiKey: String = BuildConfig.GOOGLE_FONTS_API_KEY,
        limit: Int = 35
    ): Result<List<FontItem>> = withContext(Dispatchers.IO) {
        runCatching {
            require(apiKey.isNotBlank()) {
                "Google Fonts API key not configured. Add GOOGLE_FONTS_API_KEY in local.properties to enable live syncing."
            }
            val url = "https://www.googleapis.com/webfonts/v1/webfonts?key=$apiKey&sort=popularity"
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful) {
                    "Google Fonts API returned HTTP ${response.code}"
                }
                val body = response.body?.string().orEmpty()
                parseCatalogJson(body, limit)
            }
        }
    }

    suspend fun downloadFontFile(url: String, destination: File): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                destination.parentFile?.mkdirs()
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "FontCraftOS/1.0 (Android)")
                    .get()
                    .build()
                client.newCall(request).execute().use { response ->
                    check(response.isSuccessful) { "Download failed (HTTP ${response.code})" }
                    val bytes = response.body?.bytes() ?: error("Empty font response")
                    val meta = TtfMetadataParser.parse(bytes)
                    check(meta.isValidSfnt) { "Downloaded file is not a valid TTF/OTF font." }
                    destination.writeBytes(bytes)
                }
                destination
            }
        }

    companion object {
        /**
         * Pure JSON parser extracted for direct JVM unit testing.
         */
        fun parseCatalogJson(jsonText: String, limit: Int = 35): List<FontItem> {
            val root = JSONObject(jsonText)
            val items = root.optJSONArray("items") ?: return emptyList()
            val results = mutableListOf<FontItem>()
            val count = minOf(items.length(), limit)
            for (i in 0 until count) {
                val obj = items.optJSONObject(i) ?: continue
                val family = obj.optString("family").takeIf { it.isNotBlank() } ?: continue
                val rawCategory = obj.optString("category", "sans-serif")
                val subsetsArray = obj.optJSONArray("subsets")
                val subsets = buildSet {
                    if (subsetsArray != null) {
                        for (s in 0 until subsetsArray.length()) add(subsetsArray.optString(s))
                    }
                }
                val hasArabic = "arabic" in subsets
                val variantsArray = obj.optJSONArray("variants")
                val weights = parseWeights(variantsArray)
                val filesObj = obj.optJSONObject("files")
                val regularUrl = filesObj?.optString("regular")
                    ?.takeIf { it.isNotBlank() }
                    ?: filesObj?.keys()?.asSequence()?.firstOrNull()?.let { filesObj.optString(it) }

                val category = mapCategory(rawCategory, hasArabic, family)
                val id = "gf_" + family.lowercase().replace(Regex("[^a-z0-9]+"), "_")
                results += FontItem(
                    id = id,
                    name = family,
                    arabicDisplayName = family,
                    designer = "Google Fonts",
                    category = category,
                    language = when {
                        hasArabic -> FontLanguage.BILINGUAL
                        else -> FontLanguage.ENGLISH
                    },
                    availableWeights = weights,
                    defaultWeight = if (400 in weights) 400 else weights.firstOrNull() ?: 400,
                    popularityScore = (100 - i).coerceAtLeast(30),
                    downloadsLabel = "API Live",
                    sizeKb = 180 + (weights.size * 35),
                    format = ColorFontFormat.STANDARD,
                    assetFileName = "fonts/fontcraft_sans_regular.ttf",
                    googleFontFamily = family,
                    downloadUrl = regularUrl,
                    fallbackRenderHint = when (rawCategory) {
                        "serif" -> PreviewRenderHint.SERIF
                        "monospace" -> PreviewRenderHint.MONOSPACE
                        "handwriting" -> PreviewRenderHint.CURSIVE
                        else -> PreviewRenderHint.SANS
                    },
                    accentHex = if (hasArabic) 0xFF3CE3C5 else 0xFF7C9BFF,
                    secondaryHex = if (hasArabic) 0xFF9FB4FF else 0xFFB388FF
                )
            }
            return results
        }

        private fun parseWeights(variants: org.json.JSONArray?): List<Int> {
            if (variants == null) return listOf(400, 700)
            val weights = sortedSetOf<Int>()
            for (i in 0 until variants.length()) {
                val v = variants.optString(i)
                when {
                    v == "regular" || v == "italic" -> weights += 400
                    else -> v.filter { it.isDigit() }.toIntOrNull()?.let {
                        if (it in 100..900) weights += it
                    }
                }
            }
            return weights.ifEmpty { listOf(400) }.toList()
        }

        private fun mapCategory(raw: String, hasArabic: Boolean, family: String): FontCategory {
            if (hasArabic) {
                return when {
                    family.contains("Naskh", true) -> FontCategory.ARABIC_NASKH
                    family.contains("Kufi", true) -> FontCategory.ARABIC_KUFIC
                    family.contains("Ruq", true) -> FontCategory.ARABIC_RUQAH
                    else -> FontCategory.ARABIC_MODERN
                }
            }
            return when (raw) {
                "serif" -> FontCategory.CLASSIC_SERIF
                "display" -> FontCategory.BOLD_DISPLAY
                "handwriting" -> FontCategory.HANDWRITTEN
                "monospace" -> FontCategory.GAMING_TECH
                else -> FontCategory.MODERN_SANS
            }
        }
    }
}
