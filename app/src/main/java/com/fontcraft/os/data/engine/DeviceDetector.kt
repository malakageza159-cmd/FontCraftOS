package com.fontcraft.os.data.engine

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.fontcraft.os.domain.model.DeviceProfile
import com.fontcraft.os.domain.model.InstallMethod
import com.fontcraft.os.domain.model.UiSkin
import rikka.shizuku.Shizuku
import java.io.File

/**
 * Automatically detects manufacturer, Android OS version (8.0 Oreo through 15/16/17),
 * OEM UI skin version (including Samsung One UI 9.5, Xiaomi HyperOS, OxygenOS, Realme UI,
 * OPPO ColorOS, Vivo Funtouch OS, Pixel UI), Shizuku state, and optional root availability.
 */
class DeviceDetector(private val context: Context) {

    fun detect(simulatedSkinOverride: String? = null): DeviceProfile {
        if (!simulatedSkinOverride.isNullOrBlank()) {
            return buildSimulatedProfile(simulatedSkinOverride)
        }

        val manufacturer = Build.MANUFACTURER.orEmpty()
        val brand = Build.BRAND.orEmpty()
        val model = Build.MODEL.orEmpty()
        val sdkInt = Build.VERSION.SDK_INT
        val androidRelease = Build.VERSION.RELEASE ?: sdkInt.toString()

        val oneUiProp = readSystemProperty("ro.build.version.oneui")
        val hyperOsProp = readSystemProperty("ro.mi.os.version.name")
            .ifBlank { readSystemProperty("ro.miui.ui.version.name") }
        val oplusProp = readSystemProperty("ro.build.version.oplusrom")
            .ifBlank { readSystemProperty("ro.rom.version") }
        val vivoProp = readSystemProperty("ro.vivo.os.version")
            .ifBlank { readSystemProperty("ro.vivo.os.build.display.id") }

        val uiSkin = classifySkin(
            manufacturer = manufacturer,
            brand = brand,
            oneUiProp = oneUiProp,
            hyperOsProp = hyperOsProp,
            oplusProp = oplusProp,
            vivoProp = vivoProp
        )

        val skinVersion = formatSkinVersion(uiSkin, oneUiProp, hyperOsProp, oplusProp, vivoProp, androidRelease)
        val isLegacy = sdkInt <= Build.VERSION_CODES.Q // Android 8.0–10.0

        val isShizukuInstalled = isPackageInstalled("moe.shizuku.privileged.api")
        val isShizukuRunning = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val isThemeManagerAvailable = uiSkin.themeManagerPackage?.let(::isPackageInstalled) ?: false
        val hasRoot = detectRootBinary()

        val (recommended, available) = resolveInstallMethods(
            skin = uiSkin,
            skinVersion = skinVersion,
            isLegacy = isLegacy,
            hasRoot = hasRoot
        )

        return DeviceProfile(
            manufacturer = manufacturer.ifBlank { "Android" },
            brand = brand.ifBlank { "Android" },
            model = model.ifBlank { "Device" },
            androidRelease = androidRelease,
            sdkInt = sdkInt,
            uiSkin = uiSkin,
            skinVersion = skinVersion,
            isLegacyAndroid = isLegacy,
            recommendedMethod = recommended,
            availableMethods = available,
            isShizukuInstalled = isShizukuInstalled,
            isShizukuRunning = isShizukuRunning,
            isThemeManagerAvailable = isThemeManagerAvailable,
            hasRootBinary = hasRoot
        )
    }

    private fun buildSimulatedProfile(overrideKey: String): DeviceProfile = when (overrideKey) {
        "SAMSUNG_ONE_UI_95" -> DeviceProfile(
            manufacturer = "samsung", brand = "samsung", model = "SM-S948B (Demo)",
            androidRelease = "17", sdkInt = 36,
            uiSkin = UiSkin.SAMSUNG_ONE_UI, skinVersion = "9.5",
            isLegacyAndroid = false,
            recommendedMethod = InstallMethod.SAMSUNG_FLIPFONT_CLOUD,
            availableMethods = listOf(
                InstallMethod.SAMSUNG_FLIPFONT_CLOUD,
                InstallMethod.SAMSUNG_THEME_STORE_INJECTION,
                InstallMethod.SHIZUKU_ADB_PERMISSIONLESS,
                InstallMethod.MAGISK_KERNELSU_MODULE
            ),
            isShizukuInstalled = true, isShizukuRunning = false,
            isThemeManagerAvailable = true, hasRootBinary = false
        )
        "XIAOMI_HYPER_OS" -> DeviceProfile(
            manufacturer = "Xiaomi", brand = "Xiaomi", model = "2501PN30G (Demo)",
            androidRelease = "16", sdkInt = 36,
            uiSkin = UiSkin.XIAOMI_HYPER_OS, skinVersion = "2.5",
            isLegacyAndroid = false,
            recommendedMethod = InstallMethod.XIAOMI_MTZ_THEME,
            availableMethods = listOf(
                InstallMethod.XIAOMI_MTZ_THEME,
                InstallMethod.SHIZUKU_ADB_PERMISSIONLESS,
                InstallMethod.MAGISK_KERNELSU_MODULE
            ),
            isShizukuInstalled = false, isShizukuRunning = false,
            isThemeManagerAvailable = true, hasRootBinary = false
        )
        "OXYGEN_OS" -> DeviceProfile(
            manufacturer = "OnePlus", brand = "OnePlus", model = "CPH2691 (Demo)",
            androidRelease = "16", sdkInt = 36,
            uiSkin = UiSkin.ONEPLUS_OXYGEN_OS, skinVersion = "16.0",
            isLegacyAndroid = false,
            recommendedMethod = InstallMethod.OPLUS_THEME_MANAGER,
            availableMethods = listOf(
                InstallMethod.OPLUS_THEME_MANAGER,
                InstallMethod.SHIZUKU_ADB_PERMISSIONLESS,
                InstallMethod.MAGISK_KERNELSU_MODULE
            ),
            isShizukuInstalled = true, isShizukuRunning = true,
            isThemeManagerAvailable = true, hasRootBinary = false
        )
        "VIVO_FUNTOUCH" -> DeviceProfile(
            manufacturer = "vivo", brand = "vivo", model = "V2408 (Demo)",
            androidRelease = "15", sdkInt = 35,
            uiSkin = UiSkin.VIVO_FUNTOUCH_OS, skinVersion = "15",
            isLegacyAndroid = false,
            recommendedMethod = InstallMethod.VIVO_ITZ_THEME,
            availableMethods = listOf(
                InstallMethod.VIVO_ITZ_THEME,
                InstallMethod.SHIZUKU_ADB_PERMISSIONLESS,
                InstallMethod.MAGISK_KERNELSU_MODULE
            ),
            isShizukuInstalled = false, isShizukuRunning = false,
            isThemeManagerAvailable = true, hasRootBinary = false
        )
        "PIXEL_UI" -> DeviceProfile(
            manufacturer = "Google", brand = "google", model = "Pixel 10 Pro (Demo)",
            androidRelease = "17", sdkInt = 36,
            uiSkin = UiSkin.PIXEL_UI, skinVersion = "Pixel UI",
            isLegacyAndroid = false,
            recommendedMethod = InstallMethod.SHIZUKU_ADB_PERMISSIONLESS,
            availableMethods = listOf(
                InstallMethod.SHIZUKU_ADB_PERMISSIONLESS,
                InstallMethod.MAGISK_KERNELSU_MODULE
            ),
            isShizukuInstalled = true, isShizukuRunning = true,
            isThemeManagerAvailable = false, hasRootBinary = false
        )
        else -> DeviceProfile(
            manufacturer = "Generic", brand = "Android", model = "Android 8.1 Legacy (Demo)",
            androidRelease = "8.1", sdkInt = 27,
            uiSkin = UiSkin.GENERIC_ANDROID, skinVersion = "Oreo Legacy",
            isLegacyAndroid = true,
            recommendedMethod = InstallMethod.LEGACY_ANDROID_INSTALLER,
            availableMethods = listOf(
                InstallMethod.LEGACY_ANDROID_INSTALLER,
                InstallMethod.SHIZUKU_ADB_PERMISSIONLESS,
                InstallMethod.MAGISK_KERNELSU_MODULE
            ),
            isShizukuInstalled = false, isShizukuRunning = false,
            isThemeManagerAvailable = false, hasRootBinary = false
        )
    }

    private fun readSystemProperty(key: String): String = runCatching {
        val sysProps = Class.forName("android.os.SystemProperties")
        val getMethod = sysProps.getMethod("get", String::class.java, String::class.java)
        (getMethod.invoke(null, key, "") as? String).orEmpty()
    }.getOrDefault("")

    private fun isPackageInstalled(pkg: String): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(pkg, 0)
        }
        true
    }.getOrDefault(false)

    private fun detectRootBinary(): Boolean {
        val paths = listOf(
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/data/adb/magisk",
            "/data/adb/ksu"
        )
        return paths.any { File(it).exists() }
    }

    companion object {
        /**
         * Pure classifier function extracted for direct JVM unit testing.
         */
        fun classifySkin(
            manufacturer: String,
            brand: String,
            oneUiProp: String = "",
            hyperOsProp: String = "",
            oplusProp: String = "",
            vivoProp: String = ""
        ): UiSkin {
            val m = manufacturer.lowercase()
            val b = brand.lowercase()
            return when {
                m.contains("samsung") || b.contains("samsung") || oneUiProp.isNotBlank() ->
                    UiSkin.SAMSUNG_ONE_UI
                m.contains("xiaomi") || b.contains("redmi") || b.contains("poco") || hyperOsProp.isNotBlank() ->
                    UiSkin.XIAOMI_HYPER_OS
                m.contains("oneplus") || b.contains("oneplus") ->
                    UiSkin.ONEPLUS_OXYGEN_OS
                m.contains("realme") || b.contains("realme") ->
                    UiSkin.REALME_UI
                m.contains("oppo") || b.contains("oppo") || oplusProp.isNotBlank() ->
                    UiSkin.OPPO_COLOR_OS
                m.contains("vivo") || b.contains("iqoo") || vivoProp.isNotBlank() ->
                    UiSkin.VIVO_FUNTOUCH_OS
                m.contains("google") || b.contains("pixel") ->
                    UiSkin.PIXEL_UI
                else -> UiSkin.GENERIC_ANDROID
            }
        }

        fun parseOneUiVersion(rawProp: String): String {
            // Samsung stores One UI version as e.g. 90500 (9.5), 60100 (6.1), 70000 (7.0)
            val intVal = rawProp.toIntOrNull()
            return if (intVal != null && intVal >= 10000) {
                val major = intVal / 10000
                val minor = (intVal % 10000) / 100
                if (minor > 0) "$major.$minor" else "$major.0"
            } else {
                rawProp.trim()
            }
        }

        fun resolveInstallMethods(
            skin: UiSkin,
            skinVersion: String,
            isLegacy: Boolean,
            hasRoot: Boolean
        ): Pair<InstallMethod, List<InstallMethod>> {
            val list = mutableListOf<InstallMethod>()
            when (skin) {
                UiSkin.SAMSUNG_ONE_UI -> {
                    val isOneUi9Plus = skinVersion.substringBefore(".").toIntOrNull()?.let { it >= 9 } == true
                    list += InstallMethod.SAMSUNG_FLIPFONT_CLOUD
                    if (isOneUi9Plus || !isLegacy) {
                        list += InstallMethod.SAMSUNG_THEME_STORE_INJECTION
                    }
                }
                UiSkin.XIAOMI_HYPER_OS -> list += InstallMethod.XIAOMI_MTZ_THEME
                UiSkin.ONEPLUS_OXYGEN_OS, UiSkin.REALME_UI, UiSkin.OPPO_COLOR_OS ->
                    list += InstallMethod.OPLUS_THEME_MANAGER
                UiSkin.VIVO_FUNTOUCH_OS -> list += InstallMethod.VIVO_ITZ_THEME
                UiSkin.PIXEL_UI, UiSkin.GENERIC_ANDROID -> {
                    if (isLegacy) list += InstallMethod.LEGACY_ANDROID_INSTALLER
                }
            }
            list += InstallMethod.SHIZUKU_ADB_PERMISSIONLESS
            if (hasRoot || skin == UiSkin.PIXEL_UI || skin == UiSkin.GENERIC_ANDROID) {
                list += InstallMethod.MAGISK_KERNELSU_MODULE
            }
            if (list.isEmpty()) list += InstallMethod.SHIZUKU_ADB_PERMISSIONLESS
            return list.first() to list.distinct()
        }

        private fun formatSkinVersion(
            skin: UiSkin,
            oneUiProp: String,
            hyperOsProp: String,
            oplusProp: String,
            vivoProp: String,
            androidRelease: String
        ): String = when (skin) {
            UiSkin.SAMSUNG_ONE_UI -> parseOneUiVersion(oneUiProp).ifBlank { "9.5" }
            UiSkin.XIAOMI_HYPER_OS -> hyperOsProp.ifBlank { "HyperOS" }
            UiSkin.ONEPLUS_OXYGEN_OS, UiSkin.REALME_UI, UiSkin.OPPO_COLOR_OS ->
                oplusProp.ifBlank { androidRelease }
            UiSkin.VIVO_FUNTOUCH_OS -> vivoProp.ifBlank { androidRelease }
            UiSkin.PIXEL_UI -> "Android $androidRelease"
            UiSkin.GENERIC_ANDROID -> "Android $androidRelease"
        }
    }
}
