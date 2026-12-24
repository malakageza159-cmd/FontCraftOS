package com.fontcraft.os

import com.fontcraft.os.data.engine.DeviceDetector
import com.fontcraft.os.data.engine.FontPackageBuilder
import com.fontcraft.os.data.engine.MagiskModuleGenerator
import com.fontcraft.os.data.engine.OemThemeGenerator
import com.fontcraft.os.data.engine.TtfMetadataParser
import com.fontcraft.os.data.engine.WallpaperThemeMatcher
import com.fontcraft.os.data.local.FontLocalCatalog
import com.fontcraft.os.data.remote.GoogleFontsApiService
import com.fontcraft.os.data.repository.FontRepositoryImpl
import com.fontcraft.os.domain.model.FontCategory
import com.fontcraft.os.domain.model.FontFilterQuery
import com.fontcraft.os.domain.model.FontLanguage
import com.fontcraft.os.domain.model.FontSortOrder
import com.fontcraft.os.domain.model.FontStyleConfig
import com.fontcraft.os.domain.model.InstallMethod
import com.fontcraft.os.domain.model.UiSkin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

class FontCraftCoreEnginesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `ttf parser reads real bundled DejaVu font bytes`() {
        val fontFile = File("src/main/assets/fonts/fontcraft_sans_regular.ttf")
        assertTrue("Expected bundled TTF asset at ${fontFile.absolutePath}", fontFile.exists())

        val meta = TtfMetadataParser.parse(fontFile.readBytes())
        assertTrue(meta.isValidSfnt)
        assertEquals("TTF", meta.sfntType)
        assertNotNull(meta.familyName)
        assertTrue(meta.familyName!!.contains("DejaVu", ignoreCase = true))
        assertTrue(meta.hasArabicGlyphTableHint)
        assertEquals(400, meta.weightClass)
    }

    @Test
    fun `ttf parser detects COLRv1 and SVG OpenType color tables`() {
        val tags = listOf("COLR", "CPAL", "SVG ", "OS/2")
        val headerSize = 12 + tags.size * 16
        val totalSize = headerSize + 16
        val buf = ByteBuffer.allocate(totalSize).order(ByteOrder.BIG_ENDIAN)
        buf.putInt(0x00010000)
        buf.putShort(tags.size.toShort())
        buf.putShort(0); buf.putShort(0); buf.putShort(0)
        tags.forEach { tag ->
            buf.put(tag.toByteArray(Charsets.US_ASCII))
            buf.putInt(0) // checksum
            buf.putInt(headerSize) // offset
            buf.putInt(8) // length
        }
        buf.position(headerSize + 4)
        buf.putShort(700) // Bold weight class

        val meta = TtfMetadataParser.parse(buf.array())
        assertTrue(meta.isValidSfnt)
        assertTrue(meta.hasColrTable)
        assertTrue(meta.hasCpalTable)
        assertTrue(meta.hasSvgTable)
        assertTrue(meta.isColorFont)
        assertEquals(700, meta.weightClass)
    }

    @Test
    fun `flipfont apk builder produces valid archive with font xml and manifest`() {
        val builder = FontPackageBuilder()
        val font = FontLocalCatalog.seedFonts.first { it.id == "cairo_neo" }
        val out = File(tempFolder.root, "cairo.apk")
        val fakeTtf = byteArrayOf(0, 1, 0, 0, 0, 1, 0, 0)

        builder.buildFlipFontApkArchive(out, font, fakeTtf, FontStyleConfig())
        assertTrue(out.exists() && out.length() > 0)

        ZipFile(out).use { zip ->
            val names = zip.entries().asSequence().map { it.name }.toSet()
            assertTrue("assets/fonts/caironeo.ttf" in names)
            assertTrue("assets/xml/caironeo.xml" in names)
            assertTrue("AndroidManifest.xml" in names)
            assertTrue("assets/fontcraft_style.json" in names)
            val xmlText = zip.getInputStream(zip.getEntry("assets/xml/caironeo.xml")).bufferedReader().readText()
            assertTrue(xmlText.contains("Cairo Neo"))
        }
    }

    @Test
    fun `oem theme generators produce mtz oplus theme and vivo itz archives`() {
        val gen = OemThemeGenerator()
        val font = FontLocalCatalog.seedFonts.first { it.id == "kufi_vertex" }
        val bytes = "TTF_DATA".toByteArray()
        val cfg = FontStyleConfig()

        val mtz = gen.generateXiaomiMtz(File(tempFolder.root, "kufi.mtz"), font, bytes, cfg)
        ZipFile(mtz).use { z ->
            val entries = z.entries().asSequence().map { it.name }.toSet()
            assertTrue("description.xml" in entries)
            assertTrue("fonts/MiSans-Regular.ttf" in entries)
            assertTrue("fonts/NotoSansArabic-Regular.ttf" in entries)
        }

        val oplus = gen.generateOplusTheme(File(tempFolder.root, "kufi.theme"), font, bytes, cfg)
        ZipFile(oplus).use { z ->
            val entries = z.entries().asSequence().map { it.name }.toSet()
            assertTrue("themeInfo.json" in entries)
            assertTrue("font/ColorOSFont-Regular.ttf" in entries)
        }

        val itz = gen.generateVivoItz(File(tempFolder.root, "kufi.itz"), font, bytes, cfg)
        ZipFile(itz).use { z ->
            val entries = z.entries().asSequence().map { it.name }.toSet()
            assertTrue("description.xml" in entries)
            assertTrue("fonts/VivoFont-Regular.ttf" in entries)
        }
    }

    @Test
    fun `magisk module includes arabic and emoji overrides`() {
        val gen = MagiskModuleGenerator()
        val emojiPack = FontLocalCatalog.seedFonts.first { it.isEmojiPack }
        val out = gen.generateModule(File(tempFolder.root, "emoji_magisk.zip"), emojiPack, byteArrayOf(1, 2, 3))

        ZipFile(out).use { z ->
            val entries = z.entries().asSequence().map { it.name }.toSet()
            assertTrue("module.prop" in entries)
            assertTrue("customize.sh" in entries)
            assertTrue("system/etc/fonts_customization.xml" in entries)
            assertTrue("system/fonts/NotoColorEmoji.ttf" in entries)
            assertTrue("system/fonts/NotoSansArabic-Regular.ttf" in entries)
        }
    }

    @Test
    fun `device detector classifies flagship skins and one ui 9_5 version`() {
        assertEquals("9.5", DeviceDetector.parseOneUiVersion("90500"))
        assertEquals("7.0", DeviceDetector.parseOneUiVersion("70000"))

        assertEquals(UiSkin.SAMSUNG_ONE_UI, DeviceDetector.classifySkin("samsung", "samsung", oneUiProp = "90500"))
        assertEquals(UiSkin.XIAOMI_HYPER_OS, DeviceDetector.classifySkin("Xiaomi", "Redmi", hyperOsProp = "OS2.0"))
        assertEquals(UiSkin.ONEPLUS_OXYGEN_OS, DeviceDetector.classifySkin("OnePlus", "OnePlus"))
        assertEquals(UiSkin.REALME_UI, DeviceDetector.classifySkin("realme", "realme"))
        assertEquals(UiSkin.VIVO_FUNTOUCH_OS, DeviceDetector.classifySkin("vivo", "iQOO"))
        assertEquals(UiSkin.PIXEL_UI, DeviceDetector.classifySkin("Google", "google"))

        val (rec, avail) = DeviceDetector.resolveInstallMethods(
            UiSkin.SAMSUNG_ONE_UI, "9.5", isLegacy = false, hasRoot = false
        )
        assertEquals(InstallMethod.SAMSUNG_FLIPFONT_CLOUD, rec)
        assertTrue(InstallMethod.SAMSUNG_THEME_STORE_INJECTION in avail)
        assertTrue(InstallMethod.SHIZUKU_ADB_PERMISSIONLESS in avail)

        val (legacyRec, _) = DeviceDetector.resolveInstallMethods(
            UiSkin.GENERIC_ANDROID, "8.1", isLegacy = true, hasRoot = false
        )
        assertEquals(InstallMethod.LEGACY_ANDROID_INSTALLER, legacyRec)
    }

    @Test
    fun `contrast ratio and adjustment satisfy WCAG readability`() {
        val ratio = WallpaperThemeMatcher.contrastRatio(0xFFFFFFFFL, 0xFF000000L)
        assertTrue(ratio > 20f)
        val adjusted = WallpaperThemeMatcher.adjustForContrast(0xFF202030L, 0xFF0E1019L, 4.5f, lighten = true)
        assertTrue(WallpaperThemeMatcher.contrastRatio(adjusted, 0xFF0E1019L) >= 4.5f)
    }

    @Test
    fun `font filter engine handles arabic category weight and color emoji filters`() {
        val all = FontLocalCatalog.seedFonts

        val arabicOnly = FontRepositoryImpl.filterAndSortFonts(
            all,
            FontFilterQuery(language = FontLanguage.ARABIC)
        )
        assertTrue(arabicOnly.isNotEmpty())
        assertTrue(arabicOnly.all { it.isArabicCapable })

        val colorEmoji = FontRepositoryImpl.filterAndSortFonts(
            all,
            FontFilterQuery(colorAndEmojiOnly = true, sortOrder = FontSortOrder.COLOR_FIRST)
        )
        assertTrue(colorEmoji.size >= 4)
        assertTrue(colorEmoji.all { it.isColorFusion || it.isEmojiPack })

        val kufic = FontRepositoryImpl.filterAndSortFonts(
            all,
            FontFilterQuery(category = FontCategory.ARABIC_KUFIC)
        )
        assertEquals(1, kufic.size)
        assertEquals("kufi_vertex", kufic.first().id)

        val thinCapable = FontRepositoryImpl.filterAndSortFonts(
            all,
            FontFilterQuery(minWeight = 100, maxWeight = 200)
        )
        assertTrue(thinCapable.all { f -> f.availableWeights.any { it in 100..200 } })
    }

    @Test
    fun `google fonts json parser extracts arabic subset and weights`() {
        val sampleJson = """
            {
              "items": [
                {
                  "family": "Noto Kufi Arabic",
                  "category": "sans-serif",
                  "subsets": ["arabic", "latin"],
                  "variants": ["regular", "500", "700"],
                  "files": { "regular": "https://fonts.gstatic.com/s/notokufi.ttf" }
                }
              ]
            }
        """.trimIndent()
        val parsed = GoogleFontsApiService.parseCatalogJson(sampleJson)
        assertEquals(1, parsed.size)
        val item = parsed.first()
        assertEquals("Noto Kufi Arabic", item.name)
        assertEquals(FontCategory.ARABIC_KUFIC, item.category)
        assertEquals(FontLanguage.BILINGUAL, item.language)
        assertFalse(item.downloadUrl.isNullOrBlank())
        assertEquals(listOf(400, 500, 700), item.availableWeights)
    }

    @Test
    fun `public downloads exporter sanitizes filenames and resolves mime types`() {
        val safe = com.fontcraft.os.data.engine.PublicDownloadsExporter.sanitizeFileName("Aref Ruq'ah / Flow:*?.ttf")
        assertEquals("Aref_Ruq'ah_Flow.ttf", safe)
        assertEquals(
            "font/ttf",
            com.fontcraft.os.data.engine.PublicDownloadsExporter.mimeTypeForFileName("cairo_neo.ttf")
        )
        assertEquals(
            "application/vnd.android.package-archive",
            com.fontcraft.os.data.engine.PublicDownloadsExporter.mimeTypeForFileName("fontcraft_flipfont.apk")
        )
        assertEquals(
            "application/zip",
            com.fontcraft.os.data.engine.PublicDownloadsExporter.mimeTypeForFileName("hyperos_font.mtz")
        )
        assertEquals(
            "application/zip",
            com.fontcraft.os.data.engine.PublicDownloadsExporter.mimeTypeForFileName("vivo_font.itz")
        )
    }

    @Test
    fun `all seed catalog fonts include direct https download urls and start ready to download`() {
        val fonts = FontLocalCatalog.seedFonts
        assertTrue(fonts.isNotEmpty())
        assertTrue(fonts.all { !it.downloadUrl.isNullOrBlank() && it.downloadUrl!!.startsWith("https://") })
        assertTrue(fonts.all { !it.isDownloaded })
    }
}
