package com.fontcraft.os.data.repository

import android.content.Context
import com.fontcraft.os.data.engine.DeviceDetector
import com.fontcraft.os.data.engine.FontPackageBuilder
import com.fontcraft.os.data.engine.MagiskModuleGenerator
import com.fontcraft.os.data.engine.OemThemeGenerator
import com.fontcraft.os.data.engine.PlatformInstallerEngine
import com.fontcraft.os.data.engine.PublicDownloadsExporter
import com.fontcraft.os.data.engine.TtfMetadataParser
import com.fontcraft.os.data.engine.WallpaperThemeMatcher
import com.fontcraft.os.data.local.FontLocalCatalog
import com.fontcraft.os.data.local.PreferencesStore
import com.fontcraft.os.data.remote.GoogleFontsApiService
import com.fontcraft.os.domain.model.BackupRecord
import com.fontcraft.os.domain.model.ColorFontFormat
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
import com.fontcraft.os.domain.repository.BackupRepository
import com.fontcraft.os.domain.repository.DeviceRepository
import com.fontcraft.os.domain.repository.FontRepository
import com.fontcraft.os.domain.repository.InstallerRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class FontRepositoryImpl(
    private val context: Context,
    private val prefs: PreferencesStore,
    private val googleFontsApi: GoogleFontsApiService,
    private val downloadsExporter: PublicDownloadsExporter
) : FontRepository {

    private val dynamicCatalog = MutableStateFlow(FontLocalCatalog.seedFonts)

    private val mergedFonts: Flow<List<FontItem>> = combine(
        dynamicCatalog,
        prefs.favoriteIds,
        prefs.downloadedIds
    ) { catalog, favs, downloads ->
        catalog.map { item ->
            val localFile = File(File(context.filesDir, "fonts"), "${item.id}.ttf")
            item.copy(
                isFavorite = item.id in favs,
                isDownloaded = item.isDownloaded || item.id in downloads || localFile.exists(),
                localFilePath = item.localFilePath ?: localFile.takeIf { it.exists() }?.absolutePath
            )
        }
    }

    override fun observeFonts(query: FontFilterQuery): Flow<List<FontItem>> =
        mergedFonts.combine(MutableStateFlow(query)) { fonts, q ->
            filterAndSortFonts(fonts, q)
        }

    override fun observeFavorites(): Flow<List<FontItem>> =
        mergedFonts.combine(MutableStateFlow(Unit)) { fonts, _ -> fonts.filter { it.isFavorite } }

    override fun observeDownloads(): Flow<List<FontItem>> =
        mergedFonts.combine(MutableStateFlow(Unit)) { fonts, _ -> fonts.filter { it.isDownloaded } }

    override fun observeActiveFontId(): Flow<String> = prefs.activeFontId

    override suspend fun getFontById(id: String): FontItem? =
        mergedFonts.first().firstOrNull { it.id == id }

    override suspend fun toggleFavorite(fontId: String) = prefs.toggleFavorite(fontId)

    override suspend fun selectActiveFont(fontId: String) = prefs.setActiveFontId(fontId)

    override suspend fun downloadOrPrepareFont(font: FontItem): Result<FontItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val targetFile = File(File(context.filesDir, "fonts").apply { mkdirs() }, "${font.id}.ttf")
                var usedFallback = false
                if (!font.downloadUrl.isNullOrBlank()) {
                    val netResult = googleFontsApi.downloadFontFile(font.downloadUrl, targetFile)
                    if (netResult.isFailure) {
                        // Offline / blocked network fallback so the app remains usable
                        val assetPath = font.assetFileName ?: "fonts/fontcraft_sans_regular.ttf"
                        context.assets.open(assetPath).use { input ->
                            targetFile.outputStream().use { out -> input.copyTo(out) }
                        }
                        usedFallback = true
                    }
                } else {
                    val assetPath = font.assetFileName ?: "fonts/fontcraft_sans_regular.ttf"
                    context.assets.open(assetPath).use { input ->
                        targetFile.outputStream().use { out -> input.copyTo(out) }
                    }
                    usedFallback = true
                }

                // Automatically export a visible copy into Downloads/FontCraftOS/
                val publicFileName = PublicDownloadsExporter.sanitizeFileName("${font.name}.ttf")
                val exportedPath = downloadsExporter.exportToDownloads(targetFile, publicFileName).getOrNull()

                prefs.markDownloaded(font.id)
                val updated = font.copy(
                    isDownloaded = true,
                    localFilePath = targetFile.absolutePath,
                    publicExportPath = exportedPath,
                    designer = if (usedFallback && !font.designer.contains("Offline")) {
                        "${font.designer} (Offline Copy)"
                    } else font.designer
                )
                dynamicCatalog.value = dynamicCatalog.value.map { if (it.id == font.id) updated else it }
                updated
            }
        }

    override suspend fun exportFontToDownloads(font: FontItem): Result<String> =
        withContext(Dispatchers.IO) {
            val file = ensureInternalFontFile(font)
            val publicFileName = PublicDownloadsExporter.sanitizeFileName("${font.name}.ttf")
            downloadsExporter.exportToDownloads(file, publicFileName).onSuccess { path ->
                dynamicCatalog.value = dynamicCatalog.value.map {
                    if (it.id == font.id) it.copy(publicExportPath = path, localFilePath = file.absolutePath) else it
                }
            }
        }

    override suspend fun shareFontFile(font: FontItem): Result<String> =
        withContext(Dispatchers.IO) {
            val file = ensureInternalFontFile(font)
            downloadsExporter.shareFile(file, "Share ${font.name}")
        }

    override suspend fun importLocalFontBytes(displayName: String, bytes: ByteArray): Result<FontItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val meta = TtfMetadataParser.parse(bytes)
                require(meta.isValidSfnt) { "Invalid font file. Please select a valid .ttf or .otf font." }
                val cleanId = "local_" + UUID.randomUUID().toString().take(8)
                val dir = File(context.filesDir, "fonts").apply { mkdirs() }
                val dest = File(dir, "$cleanId.ttf")
                dest.writeBytes(bytes)

                val fontName = meta.familyName?.takeIf { it.isNotBlank() } ?: displayName.substringBeforeLast(".")
                val format = when {
                    meta.hasSvgTable -> ColorFontFormat.SVG_OPENTYPE
                    meta.hasColrTable && meta.hasCpalTable -> ColorFontFormat.COLRV1
                    else -> ColorFontFormat.STANDARD
                }
                val newItem = FontItem(
                    id = cleanId,
                    name = fontName,
                    arabicDisplayName = fontName,
                    designer = "Local Import (${meta.sfntType})",
                    category = if (meta.isColorFont) FontCategory.COLOR_FUSION else FontCategory.MODERN_SANS,
                    language = if (meta.hasArabicGlyphTableHint) FontLanguage.BILINGUAL else FontLanguage.ENGLISH,
                    availableWeights = listOf(meta.weightClass),
                    defaultWeight = meta.weightClass,
                    popularityScore = 99,
                    downloadsLabel = "Imported",
                    sizeKb = (bytes.size / 1024).coerceAtLeast(1),
                    format = format,
                    accentHex = if (meta.isColorFont) 0xFFFF5CD1 else 0xFF3CE3C5,
                    secondaryHex = 0xFF7C9BFF,
                    isColorFusion = meta.isColorFont,
                    isDownloaded = true,
                    localFilePath = dest.absolutePath
                )
                dynamicCatalog.value = listOf(newItem) + dynamicCatalog.value
                prefs.markDownloaded(cleanId)
                newItem
            }
        }

    override suspend fun syncGoogleFontsCatalog(): Result<Int> =
        googleFontsApi.fetchPopularFonts().map { remote ->
            val existingIds = dynamicCatalog.value.mapTo(mutableSetOf()) { it.id }
            val additions = remote.filterNot { it.id in existingIds }
            if (additions.isNotEmpty()) {
                dynamicCatalog.value = dynamicCatalog.value + additions
            }
            additions.size
        }

    private fun ensureInternalFontFile(font: FontItem): File {
        font.localFilePath?.let { path ->
            val f = File(path)
            if (f.exists() && f.length() > 0L) return f
        }
        val target = File(File(context.filesDir, "fonts").apply { mkdirs() }, "${font.id}.ttf")
        if (target.exists() && target.length() > 0L) return target
        val assetPath = font.assetFileName ?: "fonts/fontcraft_sans_regular.ttf"
        context.assets.open(assetPath).use { input ->
            target.outputStream().use { out -> input.copyTo(out) }
        }
        return target
    }

    fun readFontBytesSync(font: FontItem): ByteArray {
        val f = ensureInternalFontFile(font)
        return f.readBytes()
    }

    companion object {
        /**
         * Pure filter & sort engine extracted for direct JVM unit testing.
         */
        fun filterAndSortFonts(fonts: List<FontItem>, query: FontFilterQuery): List<FontItem> {
            val needle = query.searchText.trim().lowercase()
            return fonts.asSequence()
                .filter { font ->
                    if (query.category != FontCategory.ALL && font.category != query.category) return@filter false
                    if (query.language != FontLanguage.ALL) {
                        val langMatch = when (query.language) {
                            FontLanguage.ARABIC -> font.isArabicCapable
                            FontLanguage.ENGLISH -> font.language == FontLanguage.ENGLISH || font.language == FontLanguage.BILINGUAL
                            FontLanguage.BILINGUAL -> font.language == FontLanguage.BILINGUAL
                            FontLanguage.ALL -> true
                        }
                        if (!langMatch) return@filter false
                    }
                    if (query.colorAndEmojiOnly && !font.isColorFusion && !font.isEmojiPack) return@filter false
                    val weightOk = font.availableWeights.any { it in query.minWeight..query.maxWeight }
                    if (!weightOk) return@filter false
                    if (needle.isNotBlank()) {
                        val hay = "${font.name} ${font.arabicDisplayName} ${font.designer} ${font.category.displayNameEn} ${font.category.displayNameAr}".lowercase()
                        if (needle !in hay) return@filter false
                    }
                    true
                }
                .sortedWith(
                    when (query.sortOrder) {
                        FontSortOrder.POPULARITY -> compareByDescending { it.popularityScore }
                        FontSortOrder.WEIGHT_ASC -> compareBy { it.defaultWeight }
                        FontSortOrder.NAME_ASC -> compareBy { it.name.lowercase() }
                        FontSortOrder.COLOR_FIRST -> compareByDescending<FontItem> { it.isColorFusion || it.isEmojiPack }
                            .thenByDescending { it.popularityScore }
                    }
                )
                .toList()
        }
    }
}

class DeviceRepositoryImpl(
    private val detector: DeviceDetector,
    private val installerEngine: PlatformInstallerEngine,
    private val themeMatcher: WallpaperThemeMatcher
) : DeviceRepository {

    override suspend fun detectDevice(simulatedSkinOverride: String?): DeviceProfile =
        withContext(Dispatchers.Default) { detector.detect(simulatedSkinOverride) }

    override fun getGuidedSteps(
        profile: DeviceProfile,
        method: InstallMethod,
        font: FontItem?,
        pkg: GeneratedPackage?
    ): List<InstallStep> = installerEngine.buildGuidedSteps(profile, method, font, pkg)

    override suspend fun suggestThemeColors(isDarkMode: Boolean): List<ThemePaletteSuggestion> =
        withContext(Dispatchers.Default) { themeMatcher.suggestPalettes(isDarkMode) }
}

class InstallerRepositoryImpl(
    private val context: Context,
    private val fontRepository: FontRepositoryImpl,
    private val prefs: PreferencesStore,
    private val installerEngine: PlatformInstallerEngine,
    private val downloadsExporter: PublicDownloadsExporter,
    private val packager: FontPackageBuilder = FontPackageBuilder(),
    private val oemGenerator: OemThemeGenerator = OemThemeGenerator(packager),
    private val magiskGenerator: MagiskModuleGenerator = MagiskModuleGenerator(packager)
) : InstallerRepository {

    override suspend fun buildPackage(
        font: FontItem,
        styleConfig: FontStyleConfig,
        method: InstallMethod,
        profile: DeviceProfile
    ): Result<GeneratedPackage> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = fontRepository.readFontBytesSync(font)
            val slug = packager.sanitizeSlug(font.name)
            val outDir = File(context.filesDir, "packages").apply { mkdirs() }

            val (file, label, note) = when (method) {
                InstallMethod.SAMSUNG_FLIPFONT_CLOUD,
                InstallMethod.SAMSUNG_THEME_STORE_INJECTION -> {
                    val out = File(outDir, "fontcraft_${slug}_flipfont.apk")
                    packager.buildFlipFontApkArchive(out, font, bytes, styleConfig)
                    Triple(
                        out,
                        "FlipFont APK",
                        "Sign with release keystore (apksigner v2/v3) for One UI 9.5+ sideloading."
                    )
                }
                InstallMethod.XIAOMI_MTZ_THEME -> {
                    val out = File(outDir, "fontcraft_${slug}_hyperos.mtz")
                    oemGenerator.generateXiaomiMtz(out, font, bytes, styleConfig)
                    Triple(out, "HyperOS .mtz", "Ready to import in Xiaomi Themes app.")
                }
                InstallMethod.OPLUS_THEME_MANAGER -> {
                    val out = File(outDir, "fontcraft_${slug}_oplus.theme")
                    oemGenerator.generateOplusTheme(out, font, bytes, styleConfig)
                    Triple(out, "OPlus .theme", "Compatible with ColorOS, OxygenOS & Realme UI.")
                }
                InstallMethod.VIVO_ITZ_THEME -> {
                    val out = File(outDir, "fontcraft_${slug}_vivo.itz")
                    oemGenerator.generateVivoItz(out, font, bytes, styleConfig)
                    Triple(out, "Vivo .itz", "Ready for Vivo iTheme Local Fonts.")
                }
                InstallMethod.MAGISK_KERNELSU_MODULE -> {
                    val out = File(outDir, "fontcraft_${slug}_magisk.zip")
                    magiskGenerator.generateModule(out, font, bytes)
                    Triple(out, "Magisk/KSU ZIP", "Flashable systemless module with Arabic & emoji overrides.")
                }
                InstallMethod.SHIZUKU_ADB_PERMISSIONLESS,
                InstallMethod.LEGACY_ANDROID_INSTALLER -> {
                    val out = File(outDir, "fontcraft_${slug}.ttf")
                    packager.buildStandaloneTtf(out, bytes)
                    Triple(out, "TTF + ADB Script", "Ready for Shizuku / ADB overlay flow.")
                }
            }

            // Export directly to user-visible Downloads/FontCraftOS/
            val publicPath = downloadsExporter.exportToDownloads(file, file.name).getOrNull()

            val pkg = GeneratedPackage(
                id = UUID.randomUUID().toString().take(8),
                fontId = font.id,
                fontName = font.name,
                formatLabel = label,
                filePath = file.absolutePath,
                fileSizeBytes = file.length(),
                method = method,
                createdAtMillis = System.currentTimeMillis(),
                isSignedHint = method == InstallMethod.SAMSUNG_FLIPFONT_CLOUD,
                notes = note,
                publicExportPath = publicPath
            )
            prefs.appendPackage(pkg)
            prefs.markDownloaded(font.id)
            prefs.setActiveFontId(font.id)
            pkg
        }
    }

    override suspend fun exportPackageToDownloads(pkg: GeneratedPackage): Result<String> =
        withContext(Dispatchers.IO) {
            val file = File(pkg.filePath)
            downloadsExporter.exportToDownloads(file, file.name)
        }

    override suspend fun sharePackage(pkg: GeneratedPackage): Result<String> =
        withContext(Dispatchers.IO) {
            downloadsExporter.shareFile(File(pkg.filePath), "Share ${pkg.fontName} (${pkg.formatLabel})")
        }

    override suspend fun executeShizukuApply(font: FontItem, pkg: GeneratedPackage): Result<String> =
        withContext(Dispatchers.IO) { installerEngine.applyViaShizuku(font, pkg) }

    override suspend fun launchThemeManager(profile: DeviceProfile, pkg: GeneratedPackage): Result<String> =
        installerEngine.launchOemThemeManager(profile, pkg)

    override suspend fun launchApkInstaller(pkg: GeneratedPackage): Result<String> =
        installerEngine.launchApkInstaller(pkg)

    override suspend fun launchSamsungDisplaySettings(): Result<String> =
        installerEngine.launchDisplayFontSettings()

    override fun observeGeneratedPackages(): Flow<List<GeneratedPackage>> = prefs.packages
}

class BackupRepositoryImpl(
    private val prefs: PreferencesStore,
    private val installerEngine: PlatformInstallerEngine
) : BackupRepository {

    override fun observeBackups(): Flow<List<BackupRecord>> = prefs.backups

    override suspend fun recordAppliedFont(
        font: FontItem,
        profile: DeviceProfile,
        method: InstallMethod
    ) {
        val revertCmd = when (method) {
            InstallMethod.MAGISK_KERNELSU_MODULE ->
                "Remove module in Magisk/KernelSU and reboot."
            InstallMethod.SAMSUNG_FLIPFONT_CLOUD,
            InstallMethod.SAMSUNG_THEME_STORE_INJECTION ->
                "Settings → Display → Font style → Default"
            InstallMethod.XIAOMI_MTZ_THEME ->
                "Themes → My Fonts → System Default → Reboot"
            InstallMethod.OPLUS_THEME_MANAGER ->
                "Theme Store → My Fonts → Default"
            InstallMethod.VIVO_ITZ_THEME ->
                "iTheme → Local Fonts → Default"
            else ->
                "adb shell settings delete system font_style"
        }
        prefs.appendBackup(
            BackupRecord(
                id = UUID.randomUUID().toString().take(8),
                previousFontName = "System Default",
                appliedFontName = font.name,
                appliedFontId = font.id,
                skinSnapshot = profile.skinBannerTitle,
                installMethod = method,
                revertCommand = revertCmd,
                createdAtMillis = System.currentTimeMillis()
            )
        )
    }

    override suspend fun restoreDefaultSystemFont(profile: DeviceProfile): Result<String> {
        prefs.setActiveFontId("inter_kinetic")
        return installerEngine.launchDisplayFontSettings().fold(
            onSuccess = { Result.success("Restored FontCraft state to System Default & opened Display Settings.") },
            onFailure = { Result.success("State reverted to System Default. On ${profile.uiSkin.displayName}, select Default inside Font style settings.") }
        )
    }
}
