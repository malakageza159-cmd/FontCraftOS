package com.fontcraft.os.domain.repository

import com.fontcraft.os.domain.model.BackupRecord
import com.fontcraft.os.domain.model.DeviceProfile
import com.fontcraft.os.domain.model.FontFilterQuery
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.FontStyleConfig
import com.fontcraft.os.domain.model.GeneratedPackage
import com.fontcraft.os.domain.model.InstallMethod
import com.fontcraft.os.domain.model.InstallStep
import com.fontcraft.os.domain.model.ThemePaletteSuggestion
import kotlinx.coroutines.flow.Flow

interface FontRepository {
    fun observeFonts(query: FontFilterQuery): Flow<List<FontItem>>
    fun observeFavorites(): Flow<List<FontItem>>
    fun observeDownloads(): Flow<List<FontItem>>
    fun observeActiveFontId(): Flow<String>
    suspend fun getFontById(id: String): FontItem?
    suspend fun toggleFavorite(fontId: String)
    suspend fun selectActiveFont(fontId: String)
    suspend fun downloadOrPrepareFont(font: FontItem): Result<FontItem>
    suspend fun exportFontToDownloads(font: FontItem): Result<String>
    suspend fun shareFontFile(font: FontItem): Result<String>
    suspend fun importLocalFontBytes(displayName: String, bytes: ByteArray): Result<FontItem>
    suspend fun syncGoogleFontsCatalog(): Result<Int>
}

interface DeviceRepository {
    suspend fun detectDevice(simulatedSkinOverride: String? = null): DeviceProfile
    fun getGuidedSteps(profile: DeviceProfile, method: InstallMethod, font: FontItem?, pkg: GeneratedPackage?): List<InstallStep>
    suspend fun suggestThemeColors(isDarkMode: Boolean): List<ThemePaletteSuggestion>
}

interface InstallerRepository {
    suspend fun buildPackage(
        font: FontItem,
        styleConfig: FontStyleConfig,
        method: InstallMethod,
        profile: DeviceProfile
    ): Result<GeneratedPackage>

    suspend fun exportPackageToDownloads(pkg: GeneratedPackage): Result<String>
    suspend fun sharePackage(pkg: GeneratedPackage): Result<String>
    suspend fun executeShizukuApply(font: FontItem, pkg: GeneratedPackage): Result<String>
    suspend fun launchThemeManager(profile: DeviceProfile, pkg: GeneratedPackage): Result<String>
    suspend fun launchApkInstaller(pkg: GeneratedPackage): Result<String>
    suspend fun launchSamsungDisplaySettings(): Result<String>
    fun observeGeneratedPackages(): Flow<List<GeneratedPackage>>
}

interface BackupRepository {
    fun observeBackups(): Flow<List<BackupRecord>>
    suspend fun recordAppliedFont(font: FontItem, profile: DeviceProfile, method: InstallMethod)
    suspend fun restoreDefaultSystemFont(profile: DeviceProfile): Result<String>
}
