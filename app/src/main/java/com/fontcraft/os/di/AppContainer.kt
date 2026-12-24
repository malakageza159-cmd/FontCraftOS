package com.fontcraft.os.di

import android.content.Context
import com.fontcraft.os.data.engine.DeviceDetector
import com.fontcraft.os.data.engine.PlatformInstallerEngine
import com.fontcraft.os.data.engine.PublicDownloadsExporter
import com.fontcraft.os.data.engine.WallpaperThemeMatcher
import com.fontcraft.os.data.local.PreferencesStore
import com.fontcraft.os.data.remote.GoogleFontsApiService
import com.fontcraft.os.data.repository.BackupRepositoryImpl
import com.fontcraft.os.data.repository.DeviceRepositoryImpl
import com.fontcraft.os.data.repository.FontRepositoryImpl
import com.fontcraft.os.data.repository.InstallerRepositoryImpl
import com.fontcraft.os.domain.usecase.BuildFontPackageUseCase
import com.fontcraft.os.domain.usecase.GetDeviceProfileUseCase
import com.fontcraft.os.domain.usecase.GetFontsUseCase
import com.fontcraft.os.domain.usecase.RestoreDefaultFontUseCase
import com.fontcraft.os.domain.usecase.SuggestThemeColorsUseCase
import com.fontcraft.os.domain.usecase.ToggleFavoriteUseCase

/**
 * Lightweight manual dependency container (Clean Architecture wiring).
 *
 * Keeps builds fast and free of annotation-processor overhead. To migrate to Hilt later,
 * replace each lazy property with `@Provides @Singleton` bindings in a `@Module`.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val prefs = PreferencesStore(appContext)
    val googleFontsApi = GoogleFontsApiService()
    val deviceDetector = DeviceDetector(appContext)
    val installerEngine = PlatformInstallerEngine(appContext)
    val downloadsExporter = PublicDownloadsExporter(appContext)
    val themeMatcher = WallpaperThemeMatcher(appContext)

    val fontRepository = FontRepositoryImpl(appContext, prefs, googleFontsApi, downloadsExporter)
    val deviceRepository = DeviceRepositoryImpl(deviceDetector, installerEngine, themeMatcher)
    val backupRepository = BackupRepositoryImpl(prefs, installerEngine)
    val installerRepository = InstallerRepositoryImpl(appContext, fontRepository, prefs, installerEngine, downloadsExporter)

    val getFontsUseCase = GetFontsUseCase(fontRepository)
    val toggleFavoriteUseCase = ToggleFavoriteUseCase(fontRepository)
    val getDeviceProfileUseCase = GetDeviceProfileUseCase(deviceRepository)
    val suggestThemeColorsUseCase = SuggestThemeColorsUseCase(deviceRepository)
    val buildFontPackageUseCase = BuildFontPackageUseCase(installerRepository, backupRepository)
    val restoreDefaultFontUseCase = RestoreDefaultFontUseCase(backupRepository)
}
