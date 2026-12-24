package com.fontcraft.os.data.engine

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File

/**
 * Exports `.ttf`, `.otf`, `.apk`, `.mtz`, `.itz`, `.theme`, and Magisk `.zip` files
 * into the user-visible public folder `Downloads/FontCraftOS/`.
 *
 *  - Android 10+ (API 29+): uses Scoped Storage `MediaStore.Downloads` (no storage permission needed).
 *  - Android 8.0–9.0 (API 26–28): writes directly to `Environment.DIRECTORY_DOWNLOADS/FontCraftOS`
 *    when `WRITE_EXTERNAL_STORAGE` is granted, then triggers `MediaScannerConnection`.
 */
class PublicDownloadsExporter(private val context: Context) {

    fun hasLegacyWritePermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) true
        else ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED

    fun exportToDownloads(
        sourceFile: File,
        displayName: String = sourceFile.name,
        mimeType: String = mimeTypeForFileName(displayName)
    ): Result<String> = runCatching {
        require(sourceFile.exists() && sourceFile.length() > 0L) {
            "Source file missing: ${sourceFile.name}"
        }
        val safeName = sanitizeFileName(displayName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val relPath = "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_SUBFOLDER"

            // Best-effort cleanup of a previous export with the exact same name owned by this app
            runCatching {
                resolver.delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?",
                    arrayOf(safeName, "$relPath/")
                )
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$relPath/")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore could not create file in $relPath")

            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input -> input.copyTo(out) }
                } ?: error("Could not open MediaStore output stream for $safeName")

                val done = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }

            "$relPath/$safeName"
        } else {
            check(hasLegacyWritePermission()) {
                "Storage permission required on Android 8–9 to save in Downloads/$PUBLIC_SUBFOLDER."
            }
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val targetDir = File(downloadsDir, PUBLIC_SUBFOLDER).apply { mkdirs() }
            val dest = File(targetDir, safeName)
            sourceFile.copyTo(dest, overwrite = true)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(dest.absolutePath),
                arrayOf(mimeType),
                null
            )
            "Downloads/$PUBLIC_SUBFOLDER/$safeName"
        }
    }

    fun shareFile(sourceFile: File, chooserTitle: String = "Share ${sourceFile.name}"): Result<String> =
        runCatching {
            require(sourceFile.exists()) { "File not found: ${sourceFile.name}" }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                sourceFile
            )
            val mime = mimeTypeForFileName(sourceFile.name)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            "Opened share sheet for ${sourceFile.name}."
        }

    companion object {
        const val PUBLIC_SUBFOLDER = "FontCraftOS"

        fun sanitizeFileName(raw: String): String {
            val cleaned = raw.trim()
                .replace(Regex("[/\\\\:*?\"<>|\\s]+"), "_")
                .replace(Regex("_+"), "_")
                .replace(Regex("_+\\."), ".")
                .trim('_')
            return cleaned.ifBlank { "fontcraft_export.ttf" }.take(100)
        }

        fun mimeTypeForFileName(fileName: String): String =
            when (fileName.substringAfterLast('.', "").lowercase()) {
                "ttf" -> "font/ttf"
                "otf" -> "font/otf"
                "apk" -> "application/vnd.android.package-archive"
                "mtz", "itz", "theme", "zip" -> "application/zip"
                "json" -> "application/json"
                else -> "application/octet-stream"
            }
    }
}
