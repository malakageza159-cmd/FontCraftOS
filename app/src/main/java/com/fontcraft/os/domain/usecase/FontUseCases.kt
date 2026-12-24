package com.fontcraft.os.domain.usecase

import com.fontcraft.os.domain.model.DeviceProfile
import com.fontcraft.os.domain.model.FontFilterQuery
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.FontStyleConfig
import com.fontcraft.os.domain.model.GeneratedPackage
import com.fontcraft.os.domain.model.InstallMethod
import com.fontcraft.os.domain.model.ThemePaletteSuggestion
import com.fontcraft.os.domain.repository.BackupRepository
import com.fontcraft.os.domain.repository.DeviceRepository
import com.fontcraft.os.domain.repository.FontRepository
import com.fontcraft.os.domain.repository.InstallerRepository
import kotlinx.coroutines.flow.Flow

class GetFontsUseCase(private val fontRepository: FontRepository) {
    operator fun invoke(query: FontFilterQuery): Flow<List<FontItem>> = fontRepository.observeFonts(query)
}

class ToggleFavoriteUseCase(private val fontRepository: FontRepository) {
    suspend operator fun invoke(fontId: String) = fontRepository.toggleFavorite(fontId)
}

class GetDeviceProfileUseCase(private val deviceRepository: DeviceRepository) {
    suspend operator fun invoke(simulatedSkinOverride: String? = null): DeviceProfile =
        deviceRepository.detectDevice(simulatedSkinOverride)
}

class SuggestThemeColorsUseCase(private val deviceRepository: DeviceRepository) {
    suspend operator fun invoke(isDarkMode: Boolean): List<ThemePaletteSuggestion> =
        deviceRepository.suggestThemeColors(isDarkMode)
}

class BuildFontPackageUseCase(
    private val installerRepository: InstallerRepository,
    private val backupRepository: BackupRepository
) {
    suspend operator fun invoke(
        font: FontItem,
        styleConfig: FontStyleConfig,
        method: InstallMethod,
        profile: DeviceProfile
    ): Result<GeneratedPackage> {
        val result = installerRepository.buildPackage(font, styleConfig, method, profile)
        if (result.isSuccess) {
            backupRepository.recordAppliedFont(font, profile, method)
        }
        return result
    }
}

class RestoreDefaultFontUseCase(private val backupRepository: BackupRepository) {
    suspend operator fun invoke(profile: DeviceProfile): Result<String> =
        backupRepository.restoreDefaultSystemFont(profile)
}
