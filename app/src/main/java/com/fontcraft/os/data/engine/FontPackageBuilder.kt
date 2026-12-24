package com.fontcraft.os.data.engine

import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.FontStyleConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Builds dynamic font packages for:
 *  1) Raw customized `.ttf` bundle + style manifest JSON
 *  2) Samsung FlipFont / Monotype-compatible `.apk` package skeleton
 *     (package name `com.monotype.android.font.<slug>`).
 *
 * Production signing note for Samsung One UI:
 * Samsung's package installer verifies APK Signature Scheme v2/v3 signatures.
 * In a full production build, feed the output APK bytes from [buildFlipFontApkArchive]
 * through `com.android.apksig.ApkSigner` (or Android Keystore + `apksigner` / `ZipSigner`)
 * using a dedicated release keystore, or delegate compiled resource packaging to an on-device
 * AAPT2/base-template patcher (zFont / Mono# architecture).
 */
class FontPackageBuilder {

    /**
     * Produces a slug suitable for Android package names and XML font descriptors.
     */
    fun sanitizeSlug(rawName: String): String =
        rawName.lowercase()
            .replace(Regex("[^a-z0-9]+"), "")
            .ifBlank { "customfont" }
            .take(28)

    /**
     * Generates a Samsung FlipFont XML descriptor (`assets/xml/<slug>.xml`).
     */
    fun generateFlipFontXml(font: FontItem, slug: String): String {
        val ttfName = "$slug.ttf"
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <font displayname="${escapeXml(font.name)}">
                <sans>
                    <file>
                        <filename>$ttfName</filename>
                        <droidname>DroidSans.ttf</droidname>
                    </file>
                    <file>
                        <filename>$ttfName</filename>
                        <droidname>DroidSans-Bold.ttf</droidname>
                    </file>
                </sans>
                <monospace>
                    <file>
                        <filename>$ttfName</filename>
                        <droidname>DroidSansMono.ttf</droidname>
                    </file>
                </monospace>
            </font>
        """.trimIndent()
    }

    /**
     * Generates the source AndroidManifest descriptor embedded inside the FlipFont APK template.
     * Note: Android's OS requires binary AXML for sideloading; when shipping a production
     * installer, clone a precompiled signed template APK's binary `AndroidManifest.xml` &
     * `resources.arsc`, swap `assets/fonts/<slug>.ttf` and `assets/xml/<slug>.xml`, then sign
     * with APK Signature Scheme v2/v3 (`apksigner`).
     */
    fun generateFlipFontManifestSource(font: FontItem, slug: String): String {
        val pkg = "com.monotype.android.font.$slug"
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android"
                package="$pkg"
                android:versionCode="1"
                android:versionName="1.0">
                <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="35" />
                <application
                    android:label="${escapeXml(font.name)}"
                    android:allowBackup="true"
                    android:hasCode="false">
                    <meta-data
                        android:name="fontcraft.engine"
                        android:value="flipfont-oneui-9.5" />
                    <meta-data
                        android:name="fontcraft.color_format"
                        android:value="${font.format.badge}" />
                </application>
            </manifest>
        """.trimIndent()
    }

    /**
     * Writes an aligned FlipFont APK archive containing the real font bytes, FlipFont XML,
     * source manifest descriptor, styling metadata, and JAR manifest stub.
     */
    fun buildFlipFontApkArchive(
        outputFile: File,
        font: FontItem,
        fontBytes: ByteArray,
        styleConfig: FontStyleConfig
    ): File {
        outputFile.parentFile?.mkdirs()
        val slug = sanitizeSlug(font.name)
        val xml = generateFlipFontXml(font, slug)
        val manifestXml = generateFlipFontManifestSource(font, slug)
        val styleJson = buildStyleMetadataJson(font, styleConfig)
        val jarManifest = """
            Manifest-Version: 1.0
            Created-By: FontCraft OS FlipFont Packager 1.0
            X-FontCraft-Package: com.monotype.android.font.$slug
            X-FontCraft-Target: Samsung-OneUI-8.0-to-9.5
        """.trimIndent() + "\r\n"

        ZipOutputStream(outputFile.outputStream().buffered()).use { zip ->
            // Store font bytes uncompressed for zero-copy AssetManager mmap performance
            writeStoredEntry(zip, "assets/fonts/$slug.ttf", fontBytes)
            writeDeflatedEntry(zip, "assets/xml/$slug.xml", xml.toByteArray(StandardCharsets.UTF_8))
            writeDeflatedEntry(zip, "AndroidManifest.xml", manifestXml.toByteArray(StandardCharsets.UTF_8))
            writeDeflatedEntry(zip, "assets/fontcraft_style.json", styleJson.toByteArray(StandardCharsets.UTF_8))
            writeDeflatedEntry(zip, "META-INF/MANIFEST.MF", jarManifest.toByteArray(StandardCharsets.UTF_8))
        }
        return outputFile
    }

    /**
     * Exports a standalone TTF file paired with a sidecar JSON config if the user wants
     * to load the font manually or feed it into a desktop variable-font tool.
     */
    fun buildStandaloneTtf(
        outputFile: File,
        fontBytes: ByteArray
    ): File {
        outputFile.parentFile?.mkdirs()
        outputFile.writeBytes(fontBytes)
        return outputFile
    }

    fun buildStyleMetadataJson(font: FontItem, cfg: FontStyleConfig): String {
        val primary = "#%08X".format(cfg.primaryColorHex)
        val secondary = "#%08X".format(cfg.secondaryColorHex)
        return """
            {
              "fontId": "${font.id}",
              "fontName": "${font.name.replace("\"", "\\\"")}",
              "format": "${font.format.badge}",
              "fontSizeSp": ${cfg.fontSizeSp},
              "letterSpacingSp": ${cfg.letterSpacingSp},
              "lineHeightMultiplier": ${cfg.lineHeightMultiplier},
              "strokeThicknessDp": ${cfg.strokeThicknessDp},
              "weight": ${cfg.weightValue},
              "colorMode": "${cfg.colorMode.name}",
              "primaryColor": "$primary",
              "secondaryColor": "$secondary",
              "glowIntensity": ${cfg.glowIntensity},
              "gradientAngleDeg": ${cfg.gradientAngleDeg},
              "isArabic": ${cfg.previewLanguageIsArabic}
            }
        """.trimIndent()
    }

    private fun writeStoredEntry(zip: ZipOutputStream, name: String, data: ByteArray) {
        val crc = CRC32().apply { update(data) }.value
        val entry = ZipEntry(name).apply {
            method = ZipEntry.STORED
            size = data.size.toLong()
            compressedSize = data.size.toLong()
            this.crc = crc
        }
        zip.putNextEntry(entry)
        zip.write(data)
        zip.closeEntry()
    }

    private fun writeDeflatedEntry(zip: ZipOutputStream, name: String, data: ByteArray) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(data)
        zip.closeEntry()
    }

    private fun escapeXml(input: String): String =
        input.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
