package com.fontcraft.os.data.engine

import com.fontcraft.os.domain.model.FontItem
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates a flashable systemless Magisk / KernelSU / APatch module ZIP.
 * Replaces Roboto and Arabic fallback system fonts non-destructively via overlayfs/magic mount.
 */
class MagiskModuleGenerator(
    private val packager: FontPackageBuilder = FontPackageBuilder()
) {

    fun generateModule(
        outputFile: File,
        font: FontItem,
        fontBytes: ByteArray
    ): File {
        outputFile.parentFile?.mkdirs()
        val slug = packager.sanitizeSlug(font.name)

        val moduleProp = """
            id=fontcraft_$slug
            name=FontCraft OS - ${font.name}
            version=v1.0
            versionCode=1
            author=${font.designer} (via FontCraft OS)
            description=Systemless ${font.format.badge} font replacement with Arabic & Latin coverage.
        """.trimIndent() + "\n"

        val customizeSh = """
            #!/system/bin/sh
            ui_print "****************************************"
            ui_print "   FontCraft OS Systemless Font Module  "
            ui_print "   Font: ${font.name}                   "
            ui_print "****************************************"
            set_perm_recursive ${'$'}MODPATH/system/fonts 0 0 0755 0644
            ui_print "- Ready. Reboot device to apply font."
        """.trimIndent() + "\n"

        val fontsCustomizationXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <fonts-modification version="1">
                <family customizationType="new-named-family" name="fontcraft-$slug">
                    <font weight="400" style="normal">Roboto-Regular.ttf</font>
                    <font weight="700" style="normal">Roboto-Bold.ttf</font>
                </family>
                <alias name="fontcraft-arabic" to="fontcraft-$slug" />
            </fonts-modification>
        """.trimIndent() + "\n"

        ZipOutputStream(outputFile.outputStream().buffered()).use { zip ->
            writeEntry(zip, "module.prop", moduleProp.toByteArray(StandardCharsets.UTF_8))
            writeEntry(zip, "customize.sh", customizeSh.toByteArray(StandardCharsets.UTF_8))
            writeEntry(zip, "system/etc/fonts_customization.xml", fontsCustomizationXml.toByteArray(StandardCharsets.UTF_8))
            writeEntry(zip, "system/fonts/Roboto-Regular.ttf", fontBytes)
            writeEntry(zip, "system/fonts/Roboto-Medium.ttf", fontBytes)
            writeEntry(zip, "system/fonts/Roboto-Bold.ttf", fontBytes)
            if (font.isArabicCapable) {
                writeEntry(zip, "system/fonts/NotoSansArabic-Regular.ttf", fontBytes)
                writeEntry(zip, "system/fonts/NotoSansArabic-Bold.ttf", fontBytes)
                writeEntry(zip, "system/fonts/NotoNaskhArabic-Regular.ttf", fontBytes)
            }
            if (font.isEmojiPack) {
                writeEntry(zip, "system/fonts/NotoColorEmoji.ttf", fontBytes)
            }
        }
        return outputFile
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, data: ByteArray) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(data)
        zip.closeEntry()
    }
}
