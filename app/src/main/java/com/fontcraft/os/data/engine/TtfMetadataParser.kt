package com.fontcraft.os.data.engine

import com.fontcraft.os.domain.model.TtfMetadata
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

/**
 * Lightweight pure-JVM TrueType / OpenType binary parser.
 *
 * Reads the sfnt offset table and directory records to detect:
 *  - Font container validity (TrueType 0x00010000 / 'true' or OpenType CFF 'OTTO')
 *  - Font family name from the `name` table (nameID = 1)
 *  - Weight class (100..900) from the `OS/2` table
 *  - Color Font capabilities (`COLR` + `CPAL` for COLRv0/COLRv1, `SVG ` for SVG OpenType)
 *  - Presence of `GPOS`/`GSUB` shaping tables commonly used for Arabic contextual shaping
 */
object TtfMetadataParser {

    fun parse(bytes: ByteArray): TtfMetadata {
        if (bytes.size < 12) {
            return emptyInvalid()
        }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        val sfntVersion = buffer.getInt(0)
        val sfntType = when (sfntVersion) {
            0x00010000, 0x74727565 /* 'true' */ -> "TTF"
            0x4F54544F /* 'OTTO' */ -> "OTF-CFF"
            else -> return emptyInvalid()
        }

        val numTables = buffer.getShort(4).toInt() and 0xFFFF
        if (bytes.size < 12 + numTables * 16) {
            return emptyInvalid()
        }

        val tables = LinkedHashMap<String, Pair<Int, Int>>(numTables)
        for (i in 0 until numTables) {
            val recordOffset = 12 + i * 16
            val tagBytes = ByteArray(4)
            System.arraycopy(bytes, recordOffset, tagBytes, 0, 4)
            val tag = String(tagBytes, StandardCharsets.US_ASCII)
            val offset = buffer.getInt(recordOffset + 8)
            val length = buffer.getInt(recordOffset + 12)
            if (offset >= 0 && length >= 0 && offset + length <= bytes.size) {
                tables[tag] = offset to length
            }
        }

        val weightClass = tables["OS/2"]?.let { (offset, length) ->
            if (length >= 6) {
                val rawWeight = buffer.getShort(offset + 4).toInt() and 0xFFFF
                rawWeight.coerceIn(100, 900)
            } else 400
        } ?: 400

        val familyName = tables["name"]?.let { (offset, length) ->
            readFamilyName(bytes, buffer, offset, length)
        }

        return TtfMetadata(
            isValidSfnt = true,
            sfntType = sfntType,
            familyName = familyName,
            weightClass = weightClass,
            hasArabicGlyphTableHint = tables.containsKey("GSUB") && tables.containsKey("GPOS"),
            hasColrTable = tables.containsKey("COLR"),
            hasCpalTable = tables.containsKey("CPAL"),
            hasSvgTable = tables.containsKey("SVG "),
            tableTags = tables.keys.toList()
        )
    }

    private fun readFamilyName(
        bytes: ByteArray,
        buffer: ByteBuffer,
        tableOffset: Int,
        tableLength: Int
    ): String? {
        if (tableLength < 6) return null
        val count = buffer.getShort(tableOffset + 2).toInt() and 0xFFFF
        val stringStorageOffset = tableOffset + (buffer.getShort(tableOffset + 4).toInt() and 0xFFFF)

        var fallbackAscii: String? = null
        for (i in 0 until count) {
            val recPos = tableOffset + 6 + i * 12
            if (recPos + 12 > tableOffset + tableLength) break
            val platformId = buffer.getShort(recPos).toInt() and 0xFFFF
            val nameId = buffer.getShort(recPos + 6).toInt() and 0xFFFF
            val strLen = buffer.getShort(recPos + 8).toInt() and 0xFFFF
            val strOff = buffer.getShort(recPos + 10).toInt() and 0xFFFF

            if (nameId != 1 && nameId != 16) continue
            val absStart = stringStorageOffset + strOff
            if (absStart < 0 || absStart + strLen > bytes.size) continue

            if (platformId == 3 || platformId == 0) {
                val value = String(bytes, absStart, strLen, StandardCharsets.UTF_16BE).trim()
                if (value.isNotEmpty()) return value
            } else if (platformId == 1 && fallbackAscii == null) {
                fallbackAscii = String(bytes, absStart, strLen, StandardCharsets.ISO_8859_1).trim()
            }
        }
        return fallbackAscii
    }

    private fun emptyInvalid() = TtfMetadata(
        isValidSfnt = false,
        sfntType = "UNKNOWN",
        familyName = null,
        weightClass = 400,
        hasArabicGlyphTableHint = false,
        hasColrTable = false,
        hasCpalTable = false,
        hasSvgTable = false,
        tableTags = emptyList()
    )
}
