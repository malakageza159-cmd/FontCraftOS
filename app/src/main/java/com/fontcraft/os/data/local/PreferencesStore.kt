package com.fontcraft.os.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.fontcraft.os.domain.model.BackupRecord
import com.fontcraft.os.domain.model.GeneratedPackage
import com.fontcraft.os.domain.model.InstallMethod
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.fontCraftDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "fontcraft_prefs"
)

/**
 * Persists user theme, language (AR/EN), favorites, downloads, active font ID,
 * backup history, and generated package metadata using AndroidX DataStore Preferences.
 */
class PreferencesStore(private val context: Context) {

    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val APP_LANGUAGE = stringPreferencesKey("app_language") // "en" or "ar"
        val ACTIVE_FONT_ID = stringPreferencesKey("active_font_id")
        val FAVORITE_IDS = stringSetPreferencesKey("favorite_ids")
        val DOWNLOADED_IDS = stringSetPreferencesKey("downloaded_ids")
        val BACKUPS_JSON = stringPreferencesKey("backups_json")
        val PACKAGES_JSON = stringPreferencesKey("packages_json")
    }

    val isDarkMode: Flow<Boolean> = context.fontCraftDataStore.data.map { it[Keys.DARK_MODE] ?: true }
    val useDynamicColor: Flow<Boolean> = context.fontCraftDataStore.data.map { it[Keys.DYNAMIC_COLOR] ?: true }
    val appLanguage: Flow<String> = context.fontCraftDataStore.data.map { it[Keys.APP_LANGUAGE] ?: "en" }
    val activeFontId: Flow<String> = context.fontCraftDataStore.data.map { it[Keys.ACTIVE_FONT_ID] ?: "cairo_neo" }
    val favoriteIds: Flow<Set<String>> = context.fontCraftDataStore.data.map { it[Keys.FAVORITE_IDS] ?: setOf("cairo_neo", "nabla_colrv1") }
    val downloadedIds: Flow<Set<String>> = context.fontCraftDataStore.data.map {
        it[Keys.DOWNLOADED_IDS] ?: emptySet()
    }

    val backups: Flow<List<BackupRecord>> = context.fontCraftDataStore.data.map { prefs ->
        decodeBackups(prefs[Keys.BACKUPS_JSON].orEmpty())
    }

    val packages: Flow<List<GeneratedPackage>> = context.fontCraftDataStore.data.map { prefs ->
        decodePackages(prefs[Keys.PACKAGES_JSON].orEmpty())
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.fontCraftDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.fontCraftDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setAppLanguage(langCode: String) {
        context.fontCraftDataStore.edit { it[Keys.APP_LANGUAGE] = langCode }
    }

    suspend fun setActiveFontId(fontId: String) {
        context.fontCraftDataStore.edit { it[Keys.ACTIVE_FONT_ID] = fontId }
    }

    suspend fun toggleFavorite(fontId: String) {
        context.fontCraftDataStore.edit { prefs ->
            val current = (prefs[Keys.FAVORITE_IDS] ?: setOf("cairo_neo", "nabla_colrv1")).toMutableSet()
            if (!current.add(fontId)) current.remove(fontId)
            prefs[Keys.FAVORITE_IDS] = current
        }
    }

    suspend fun markDownloaded(fontId: String) {
        context.fontCraftDataStore.edit { prefs ->
            val current = (prefs[Keys.DOWNLOADED_IDS] ?: emptySet()).toMutableSet()
            current += fontId
            prefs[Keys.DOWNLOADED_IDS] = current
        }
    }

    suspend fun appendBackup(record: BackupRecord) {
        context.fontCraftDataStore.edit { prefs ->
            val updated = listOf(record) + decodeBackups(prefs[Keys.BACKUPS_JSON].orEmpty()).take(19)
            prefs[Keys.BACKUPS_JSON] = encodeBackups(updated)
        }
    }

    suspend fun appendPackage(pkg: GeneratedPackage) {
        context.fontCraftDataStore.edit { prefs ->
            val updated = listOf(pkg) + decodePackages(prefs[Keys.PACKAGES_JSON].orEmpty()).take(24)
            prefs[Keys.PACKAGES_JSON] = encodePackages(updated)
        }
    }

    private fun encodeBackups(list: List<BackupRecord>): String {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("previousFontName", b.previousFontName)
                put("appliedFontName", b.appliedFontName)
                put("appliedFontId", b.appliedFontId)
                put("skinSnapshot", b.skinSnapshot)
                put("installMethod", b.installMethod.name)
                put("revertCommand", b.revertCommand)
                put("createdAtMillis", b.createdAtMillis)
            })
        }
        return arr.toString()
    }

    private fun decodeBackups(raw: String): List<BackupRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        BackupRecord(
                            id = o.optString("id"),
                            previousFontName = o.optString("previousFontName", "System Default"),
                            appliedFontName = o.optString("appliedFontName"),
                            appliedFontId = o.optString("appliedFontId"),
                            skinSnapshot = o.optString("skinSnapshot"),
                            installMethod = runCatching { InstallMethod.valueOf(o.optString("installMethod")) }
                                .getOrDefault(InstallMethod.SHIZUKU_ADB_PERMISSIONLESS),
                            revertCommand = o.optString("revertCommand"),
                            createdAtMillis = o.optLong("createdAtMillis")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodePackages(list: List<GeneratedPackage>): String {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("fontId", p.fontId)
                put("fontName", p.fontName)
                put("formatLabel", p.formatLabel)
                put("filePath", p.filePath)
                put("fileSizeBytes", p.fileSizeBytes)
                put("method", p.method.name)
                put("createdAtMillis", p.createdAtMillis)
                put("isSignedHint", p.isSignedHint)
                put("notes", p.notes)
                put("publicExportPath", p.publicExportPath.orEmpty())
            })
        }
        return arr.toString()
    }

    private fun decodePackages(raw: String): List<GeneratedPackage> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        GeneratedPackage(
                            id = o.optString("id"),
                            fontId = o.optString("fontId"),
                            fontName = o.optString("fontName"),
                            formatLabel = o.optString("formatLabel"),
                            filePath = o.optString("filePath"),
                            fileSizeBytes = o.optLong("fileSizeBytes"),
                            method = runCatching { InstallMethod.valueOf(o.optString("method")) }
                                .getOrDefault(InstallMethod.SHIZUKU_ADB_PERMISSIONLESS),
                            createdAtMillis = o.optLong("createdAtMillis"),
                            isSignedHint = o.optBoolean("isSignedHint"),
                            notes = o.optString("notes"),
                            publicExportPath = o.optString("publicExportPath").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
