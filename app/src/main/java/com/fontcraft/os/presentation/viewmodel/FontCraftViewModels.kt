package com.fontcraft.os.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fontcraft.os.di.AppContainer
import com.fontcraft.os.domain.model.BackupRecord
import com.fontcraft.os.domain.model.ColorEffectMode
import com.fontcraft.os.domain.model.DeviceProfile
import com.fontcraft.os.domain.model.FontCategory
import com.fontcraft.os.domain.model.FontFilterQuery
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.FontLanguage
import com.fontcraft.os.domain.model.FontSortOrder
import com.fontcraft.os.domain.model.FontStyleConfig
import com.fontcraft.os.domain.model.GeneratedPackage
import com.fontcraft.os.domain.model.InstallMethod
import com.fontcraft.os.domain.model.InstallStep
import com.fontcraft.os.domain.model.ThemePaletteSuggestion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Shared coordinator holding Material You theme prefs, active RTL/LTR language,
 * detected device profile, selected font for Studio/Apply, and transient toast banners.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FontCraftMainViewModel(private val container: AppContainer) : ViewModel() {

    val isDarkMode: StateFlow<Boolean> = container.prefs.isDarkMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val useDynamicColor: StateFlow<Boolean> = container.prefs.useDynamicColor
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val appLanguage: StateFlow<String> = container.prefs.appLanguage
        .stateIn(viewModelScope, SharingStarted.Eagerly, "en")

    val activeFontId: StateFlow<String> = container.fontRepository.observeActiveFontId()
        .stateIn(viewModelScope, SharingStarted.Eagerly, "cairo_neo")

    private val _filterQuery = MutableStateFlow(FontFilterQuery())
    val filterQuery: StateFlow<FontFilterQuery> = _filterQuery.asStateFlow()

    val filteredFonts: StateFlow<List<FontItem>> = _filterQuery
        .flatMapLatest { container.getFontsUseCase(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteFonts: StateFlow<List<FontItem>> = container.fontRepository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloadedFonts: StateFlow<List<FontItem>> = container.fontRepository.observeDownloads()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val generatedPackages: StateFlow<List<GeneratedPackage>> =
        container.installerRepository.observeGeneratedPackages()
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val backupHistory: StateFlow<List<BackupRecord>> = container.backupRepository.observeBackups()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedFont = MutableStateFlow<FontItem?>(null)
    val selectedFont: StateFlow<FontItem?> = _selectedFont.asStateFlow()

    private val _styleConfig = MutableStateFlow(FontStyleConfig())
    val styleConfig: StateFlow<FontStyleConfig> = _styleConfig.asStateFlow()

    private val _paletteSuggestions = MutableStateFlow<List<ThemePaletteSuggestion>>(emptyList())
    val paletteSuggestions: StateFlow<List<ThemePaletteSuggestion>> = _paletteSuggestions.asStateFlow()

    private val _deviceProfile = MutableStateFlow<DeviceProfile?>(null)
    val deviceProfile: StateFlow<DeviceProfile?> = _deviceProfile.asStateFlow()

    private val _selectedMethod = MutableStateFlow<InstallMethod?>(null)
    val selectedMethod: StateFlow<InstallMethod?> = _selectedMethod.asStateFlow()

    private val _latestPackage = MutableStateFlow<GeneratedPackage?>(null)
    val latestPackage: StateFlow<GeneratedPackage?> = _latestPackage.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val guidedSteps: StateFlow<List<InstallStep>> = combine(
        _deviceProfile,
        _selectedMethod,
        _selectedFont,
        _latestPackage
    ) { profile, method, font, pkg ->
        if (profile == null || method == null) emptyList()
        else container.deviceRepository.getGuidedSteps(profile, method, font, pkg)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            val initialFont = container.fontRepository.getFontById("cairo_neo")
            _selectedFont.value = initialFont
            refreshDeviceProfile()
            refreshThemeSuggestions(isDark = true)
        }
    }

    fun toggleDarkMode() = viewModelScope.launch {
        val next = !isDarkMode.value
        container.prefs.setDarkMode(next)
        refreshThemeSuggestions(next)
    }

    fun toggleDynamicColor() = viewModelScope.launch {
        container.prefs.setDynamicColor(!useDynamicColor.value)
    }

    fun toggleLanguage() = viewModelScope.launch {
        val next = if (appLanguage.value == "ar") "en" else "ar"
        container.prefs.setAppLanguage(next)
        _styleConfig.update { it.copy(previewLanguageIsArabic = next == "ar") }
    }

    fun clearStatusMessage() { _statusMessage.value = null }

    // --- Explore filters ---
    fun updateSearch(text: String) = _filterQuery.update { it.copy(searchText = text) }
    fun updateCategory(cat: FontCategory) = _filterQuery.update { it.copy(category = cat) }
    fun updateLanguageFilter(lang: FontLanguage) = _filterQuery.update { it.copy(language = lang) }
    fun updateSortOrder(order: FontSortOrder) = _filterQuery.update { it.copy(sortOrder = order) }
    fun toggleColorEmojiOnly() = _filterQuery.update { it.copy(colorAndEmojiOnly = !it.colorAndEmojiOnly) }
    fun updateWeightRange(minW: Int, maxW: Int) = _filterQuery.update { it.copy(minWeight = minW, maxWeight = maxW) }

    fun toggleFavorite(fontId: String) = viewModelScope.launch {
        container.toggleFavoriteUseCase(fontId)
    }

    fun selectFont(font: FontItem) {
        _selectedFont.value = font
        _styleConfig.update { cfg ->
            cfg.copy(
                weightValue = font.defaultWeight,
                primaryColorHex = font.accentHex,
                secondaryColorHex = font.secondaryHex,
                colorMode = if (font.isColorFusion) ColorEffectMode.COLOR_FUSION else cfg.colorMode,
                previewLanguageIsArabic = font.isArabicCapable && appLanguage.value == "ar",
                customText = when {
                    font.isEmojiPack -> "${font.emojiPreviewGlyphs}\nFontCraft Emoji Pack"
                    font.isArabicCapable -> "${font.sampleArabic}\n${font.sampleEnglish}"
                    else -> font.sampleEnglish
                }
            )
        }
    }

    fun downloadFont(font: FontItem) = viewModelScope.launch {
        _isBusy.value = true
        container.fontRepository.downloadOrPrepareFont(font)
            .onSuccess {
                _selectedFont.value = it
                val dest = it.publicExportPath?.let { p -> " → $p" } ?: " (app storage only; grant permission on Android 8–9)"
                val prefix = if (it.designer.contains("Offline Copy")) "Offline copy saved: " else "Downloaded "
                _statusMessage.value = "$prefix${it.name}$dest"
            }
            .onFailure { _statusMessage.value = it.message ?: "Download failed." }
        _isBusy.value = false
    }

    fun exportFontToDownloads(font: FontItem) = viewModelScope.launch {
        _isBusy.value = true
        container.fontRepository.exportFontToDownloads(font)
            .onSuccess { path -> _statusMessage.value = "Saved to $path" }
            .onFailure { err -> _statusMessage.value = err.message ?: "Export failed." }
        _isBusy.value = false
    }

    fun shareFont(font: FontItem) = viewModelScope.launch {
        container.fontRepository.shareFontFile(font)
            .onFailure { err -> _statusMessage.value = err.message ?: "Share failed." }
    }

    fun hasLegacyWritePermission(): Boolean = container.downloadsExporter.hasLegacyWritePermission()

    fun syncGoogleFonts() = viewModelScope.launch {
        _isBusy.value = true
        container.fontRepository.syncGoogleFontsCatalog()
            .onSuccess { count ->
                _statusMessage.value = "Synced $count fonts from Google Fonts API."
            }
            .onFailure { err ->
                _statusMessage.value = err.message ?: "Offline catalog active."
            }
        _isBusy.value = false
    }

    fun importLocalFont(displayName: String, bytes: ByteArray) = viewModelScope.launch {
        _isBusy.value = true
        container.fontRepository.importLocalFontBytes(displayName, bytes)
            .onSuccess { font ->
                selectFont(font)
                _statusMessage.value = "Imported '${font.name}' (${font.format.badge})!"
            }
            .onFailure { err ->
                _statusMessage.value = err.message ?: "Could not parse font file."
            }
        _isBusy.value = false
    }

    // --- Studio customization ---
    fun updateStyle(transform: (FontStyleConfig) -> FontStyleConfig) {
        _styleConfig.update(transform)
    }

    fun applyPaletteSuggestion(suggestion: ThemePaletteSuggestion) {
        _styleConfig.update {
            it.copy(
                primaryColorHex = suggestion.primaryHex,
                secondaryColorHex = suggestion.secondaryHex,
                colorMode = suggestion.recommendedMode
            )
        }
    }

    fun refreshThemeSuggestions(isDark: Boolean = isDarkMode.value) = viewModelScope.launch {
        _paletteSuggestions.value = container.suggestThemeColorsUseCase(isDark)
    }

    // --- Device detection & Apply Wizard ---
    fun refreshDeviceProfile(simulatedSkinOverride: String? = null) = viewModelScope.launch {
        val profile = container.getDeviceProfileUseCase(simulatedSkinOverride)
        _deviceProfile.value = profile
        _selectedMethod.value = profile.recommendedMethod
    }

    fun selectInstallMethod(method: InstallMethod) {
        _selectedMethod.value = method
    }

    fun buildCurrentPackage() = viewModelScope.launch {
        val font = _selectedFont.value ?: return@launch
        val profile = _deviceProfile.value ?: return@launch
        val method = _selectedMethod.value ?: profile.recommendedMethod
        _isBusy.value = true
        container.buildFontPackageUseCase(font, _styleConfig.value, method, profile)
            .onSuccess { pkg ->
                _latestPackage.value = pkg
                val dest = pkg.publicExportPath?.let { " → $it" } ?: ""
                _statusMessage.value = "Built ${pkg.formatLabel} (${(pkg.fileSizeBytes / 1024).coerceAtLeast(1)} KB)$dest"
            }
            .onFailure { err ->
                _statusMessage.value = err.message ?: "Package build failed."
            }
        _isBusy.value = false
    }

    fun exportPackageToDownloads(pkg: GeneratedPackage) = viewModelScope.launch {
        _isBusy.value = true
        container.installerRepository.exportPackageToDownloads(pkg)
            .onSuccess { path -> _statusMessage.value = "Saved to $path" }
            .onFailure { err -> _statusMessage.value = err.message ?: "Save failed." }
        _isBusy.value = false
    }

    fun sharePackage(pkg: GeneratedPackage) = viewModelScope.launch {
        container.installerRepository.sharePackage(pkg)
            .onFailure { err -> _statusMessage.value = err.message ?: "Share failed." }
    }

    fun launchThemeManager() = viewModelScope.launch {
        val profile = _deviceProfile.value ?: return@launch
        val pkg = _latestPackage.value ?: run {
            _statusMessage.value = "Generate the font package first."
            return@launch
        }
        container.installerRepository.launchThemeManager(profile, pkg)
            .onSuccess { _statusMessage.value = it }
            .onFailure { _statusMessage.value = it.message }
    }

    fun launchApkInstaller() = viewModelScope.launch {
        val pkg = _latestPackage.value ?: run {
            _statusMessage.value = "Generate the FlipFont APK package first."
            return@launch
        }
        container.installerRepository.launchApkInstaller(pkg)
            .onSuccess { _statusMessage.value = it }
            .onFailure { _statusMessage.value = it.message }
    }

    fun runShizukuApply() = viewModelScope.launch {
        val font = _selectedFont.value ?: return@launch
        val pkg = _latestPackage.value ?: run {
            _statusMessage.value = "Generate the font package first."
            return@launch
        }
        _isBusy.value = true
        container.installerRepository.executeShizukuApply(font, pkg)
            .onSuccess { _statusMessage.value = it }
            .onFailure { _statusMessage.value = it.message }
        _isBusy.value = false
    }

    fun openDisplaySettings() = viewModelScope.launch {
        container.installerRepository.launchSamsungDisplaySettings()
            .onSuccess { _statusMessage.value = it }
            .onFailure { _statusMessage.value = it.message }
    }

    fun restoreDefaultSystemFont() = viewModelScope.launch {
        val profile = _deviceProfile.value ?: return@launch
        container.restoreDefaultFontUseCase(profile)
            .onSuccess { _statusMessage.value = it }
            .onFailure { _statusMessage.value = it.message }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FontCraftMainViewModel(container) as T
        }
    }
}
