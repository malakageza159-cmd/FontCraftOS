package com.fontcraft.os.domain.model

enum class UiSkin(
    val displayName: String,
    val arabicName: String,
    val packageExtension: String,
    val themeManagerPackage: String?
) {
    SAMSUNG_ONE_UI("Samsung One UI", "سامسونج One UI", ".apk", "com.samsung.android.themestore"),
    XIAOMI_HYPER_OS("Xiaomi HyperOS", "شاومي HyperOS", ".mtz", "com.android.thememanager"),
    ONEPLUS_OXYGEN_OS("OnePlus OxygenOS", "ون بلس OxygenOS", ".theme", "com.heytap.themestore"),
    REALME_UI("Realme UI", "ريلمي UI", ".theme", "com.heytap.themestore"),
    OPPO_COLOR_OS("OPPO ColorOS", "أوبو ColorOS", ".theme", "com.heytap.themestore"),
    VIVO_FUNTOUCH_OS("Vivo Funtouch OS", "فيفو Funtouch OS", ".itz", "com.bbk.theme"),
    PIXEL_UI("Google Pixel UI", "بيكسل UI", ".zip", null),
    GENERIC_ANDROID("Android (Generic)", "أندرويد قياسي", ".zip", null)
}

enum class InstallMethod(
    val labelEn: String,
    val labelAr: String,
    val requiresRoot: Boolean = false,
    val requiresShizuku: Boolean = false
) {
    SAMSUNG_FLIPFONT_CLOUD(
        "Samsung Cloud Backup & FlipFont APK",
        "نسخة سامسونج السحابية + حزمة FlipFont APK"
    ),
    SAMSUNG_THEME_STORE_INJECTION(
        "One UI 9.5+ Theme Store Injection",
        "حقن متجر ثيمات سامسونج One UI 9.5+"
    ),
    XIAOMI_MTZ_THEME(
        "HyperOS .mtz Theme Manager Import",
        "استيراد ثيم .mtz عبر مدير ثيمات شاومي"
    ),
    OPLUS_THEME_MANAGER(
        "ColorOS / OxygenOS / Realme .theme Engine",
        "محرّك ثيمات .theme لـ OxygenOS / Realme / OPPO"
    ),
    VIVO_ITZ_THEME(
        "Vivo iTheme .itz Font Package",
        "حزمة خط .itz لمدير ثيمات Vivo iTheme"
    ),
    SHIZUKU_ADB_PERMISSIONLESS(
        "Shizuku / ADB Overlay Engine (No Root)",
        "محرّك Shizuku / ADB بدون روت",
        requiresShizuku = true
    ),
    MAGISK_KERNELSU_MODULE(
        "Magisk / KernelSU Systemless Module",
        "وحدة Magisk / KernelSU للنظام",
        requiresRoot = true
    ),
    LEGACY_ANDROID_INSTALLER(
        "Legacy Android 8–10 Font Package",
        "حزمة خطوط أندرويد القديم 8–10"
    )
}

data class DeviceProfile(
    val manufacturer: String,
    val brand: String,
    val model: String,
    val androidRelease: String,
    val sdkInt: Int,
    val uiSkin: UiSkin,
    val skinVersion: String,
    val isLegacyAndroid: Boolean,
    val recommendedMethod: InstallMethod,
    val availableMethods: List<InstallMethod>,
    val isShizukuInstalled: Boolean,
    val isShizukuRunning: Boolean,
    val isThemeManagerAvailable: Boolean,
    val hasRootBinary: Boolean
) {
    val skinBannerTitle: String
        get() = if (skinVersion.isNotBlank()) "${uiSkin.displayName} $skinVersion" else uiSkin.displayName
}

data class InstallStep(
    val order: Int,
    val titleEn: String,
    val titleAr: String,
    val descriptionEn: String,
    val descriptionAr: String,
    val adbCommand: String? = null,
    val isCompleted: Boolean = false
)

data class GeneratedPackage(
    val id: String,
    val fontId: String,
    val fontName: String,
    val formatLabel: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val method: InstallMethod,
    val createdAtMillis: Long,
    val isSignedHint: Boolean = false,
    val notes: String = "",
    val publicExportPath: String? = null
)

data class BackupRecord(
    val id: String,
    val previousFontName: String,
    val appliedFontName: String,
    val appliedFontId: String,
    val skinSnapshot: String,
    val installMethod: InstallMethod,
    val revertCommand: String,
    val createdAtMillis: Long
)

data class TtfMetadata(
    val isValidSfnt: Boolean,
    val sfntType: String,
    val familyName: String?,
    val weightClass: Int,
    val hasArabicGlyphTableHint: Boolean,
    val hasColrTable: Boolean,
    val hasCpalTable: Boolean,
    val hasSvgTable: Boolean,
    val tableTags: List<String>
) {
    val isColorFont: Boolean get() = hasSvgTable || (hasColrTable && hasCpalTable)
}
