package com.fontcraft.os.data.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.fontcraft.os.domain.model.DeviceProfile
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.GeneratedPackage
import com.fontcraft.os.domain.model.InstallMethod
import com.fontcraft.os.domain.model.InstallStep
import rikka.shizuku.Shizuku
import java.io.File

/**
 * Coordinates OEM-specific guided flows:
 *  - Samsung One UI 9.5 & legacy FlipFont / Samsung Cloud Settings Backup & Restore workaround
 *  - Samsung Theme Store font preview injection intent
 *  - Xiaomi HyperOS `.mtz`, OPlus `.theme`, Vivo `.itz` Theme Manager launches
 *  - Shizuku permissionless ADB command runner (`settings put system` / `cmd overlay`)
 */
class PlatformInstallerEngine(private val context: Context) {

    fun buildGuidedSteps(
        profile: DeviceProfile,
        method: InstallMethod,
        font: FontItem?,
        pkg: GeneratedPackage?
    ): List<InstallStep> {
        val fontName = font?.name ?: "Custom Font"
        val fileName = pkg?.filePath?.let { File(it).name } ?: "fontcraft_package${profile.uiSkin.packageExtension}"
        val slug = fontName.lowercase().replace(Regex("[^a-z0-9]+"), "").ifBlank { "customfont" }

        return when (method) {
            InstallMethod.SAMSUNG_FLIPFONT_CLOUD -> listOf(
                InstallStep(
                    1, "Generate FlipFont APK", "إنشاء حزمة FlipFont APK",
                    "Builds com.monotype.android.font.$slug containing $fontName and FlipFont XML descriptors. Sign with a release keystore (apksigner v2/v3) before sideloading on One UI 9.5.",
                    "يقوم التطبيق بإنشاء حزمة com.monotype.android.font.$slug وتضمين ملفات XML المطلوبة. قم بتوقيعها بمفتاح الإصدار قبل التثبيت على One UI 9.5."
                ),
                InstallStep(
                    2, "Backup Settings via Samsung Cloud", "نسخ الإعدادات عبر Samsung Cloud",
                    "Open Settings → Accounts and backup → Back up data and select ONLY 'Settings'. Wait until the cloud backup finishes.",
                    "افتح الإعدادات ← الحسابات والنسخ الاحتياطي ← نسخ البيانات احتياطياً واختر «الإعدادات» فقط ثم انتظر الاكتمال."
                ),
                InstallStep(
                    3, "Install & Select SamsungSans Base", "تثبيت الحزمة واختيار SamsungSans",
                    "Install $fileName, then set Display → Font size and style → Font style to 'SamsungSans' temporarily.",
                    "قم بتثبيت $fileName ثم اختر خط SamsungSans مؤقتاً من إعدادات الشاشة ← حجم ونمط الخط."
                ),
                InstallStep(
                    4, "Restore Settings Only", "استعادة الإعدادات فقط",
                    "Uninstall the temporary base if prompted, install the custom FlipFont APK, then restore ONLY 'Settings' from Samsung Cloud. $fontName stays applied system-wide!",
                    "استعد «الإعدادات» فقط من Samsung Cloud ليتم تفعيل خط $fontName على كامل النظام حتى في One UI 9.5."
                )
            )

            InstallMethod.SAMSUNG_THEME_STORE_INJECTION -> listOf(
                InstallStep(
                    1, "Build Theme Store Package", "تجهيز حزمة متجر الثيمات",
                    "Creates $fileName with Samsung FlipFont metadata compatible with One UI 9.5 Theme Store font previews.",
                    "ينشئ حزمة $fileName متوافقة مع معاينة الخطوط في متجر ثيمات سامسونج One UI 9.5."
                ),
                InstallStep(
                    2, "Open Galaxy Themes", "فتح متجر Galaxy Themes",
                    "Navigate to Galaxy Themes → My Stuff → Fonts and confirm your trial/owned font slot before swapping.",
                    "انتقل إلى Galaxy Themes ← محتوياتي ← الخطوط لتحضير خانة التبديل."
                ),
                InstallStep(
                    3, "Switch Font Style & Restart UI", "تبديل الخط وإعادة تشغيل الواجهة",
                    "Tap Apply from Display Settings. Reboot only if older cached widgets still show the previous glyph metrics.",
                    "اضغط تطبيق من إعدادات الخطوط وأعد تشغيل الجهاز فقط إن بقيت بعض الأدوات بالخط القديم."
                )
            )

            InstallMethod.XIAOMI_MTZ_THEME -> listOf(
                InstallStep(
                    1, "Generate HyperOS .mtz File", "إنشاء ملف .mtz لنظام HyperOS",
                    "Packages Roboto-Regular, MiSans-Regular, and NotoSansArabic into $fileName with HyperOS theme metadata.",
                    "يدمج الخطوط اللاتينية والعربية في ملف $fileName بصيغة HyperOS الرسمية."
                ),
                InstallStep(
                    2, "Import in Xiaomi Themes App", "استيراد الملف في تطبيق الثيمات",
                    "Tap 'Apply via Theme Manager' → My Account → Themes → Import, and pick $fileName from your shared storage.",
                    "اضغط «التطبيق عبر مدير الثيمات» ← حسابي ← الثيمات ← استيراد واختر $fileName."
                ),
                InstallStep(
                    3, "Apply Font & Reboot (Recommended)", "تطبيق الخط وإعادة التشغيل",
                    "Select $fontName inside Fonts and reboot once so SystemUI, HyperOS Control Center, and Arabic keyboards reload cleanly.",
                    "اختر خط $fontName من قسم الخطوط وأعد تشغيل الهاتف لتحديث مركز التحكم ولوحة المفاتيح."
                )
            )

            InstallMethod.OPLUS_THEME_MANAGER -> listOf(
                InstallStep(
                    1, "Generate .theme Package", "إنشاء حزمة .theme",
                    "Packages $fontName with ColorOS/OxygenOS/Realme UI font manifest inside $fileName.",
                    "يجهّز ملف $fileName المتوافق مع ColorOS و OxygenOS و Realme UI."
                ),
                InstallStep(
                    2, "Set Region to Myanmar / India (if restricted)", "تفعيل دعم الخطوط في المنطقة",
                    "On older ColorOS/Realme builds, enabling 'Support Dai Characters' under Language & Region unlocks third-party font toggles.",
                    "في بعض الإصدارات، يساعد تفعيل خيار «دعم أحرف Dai» في اللغة والمنطقة على إظهار الخطوط المخصصة."
                ),
                InstallStep(
                    3, "Apply via Theme Store", "التطبيق عبر متجر الثيمات",
                    "Launch Theme Store → Me → My Fonts and apply $fontName without rebooting.",
                    "افتح متجر الثيمات ← أنا ← خطوطي وقم بتفعيل $fontName مباشرة."
                )
            )

            InstallMethod.VIVO_ITZ_THEME -> listOf(
                InstallStep(
                    1, "Generate Vivo .itz Font", "إنشاء حزمة .itz لهواتف Vivo",
                    "Creates $fileName containing VivoFont-Regular.ttf, DroidSansFallback.ttf, and Arabic fallback glyphs.",
                    "ينشئ حزمة $fileName شاملة للخط العربي والإنجليزي لمدير iTheme."
                ),
                InstallStep(
                    2, "Open iTheme Local Fonts", "فتح الخطوط المحلية في iTheme",
                    "Open iTheme → Me → Local → Local Fonts (or import using zFile/File Manager to .dwd/c/o/m/b/b/k/theme/F/).",
                    "افتح iTheme ← أنا ← محلي ← الخطوط المحلية لاستيراد الخط وتفعيله."
                ),
                InstallStep(
                    3, "Apply Font", "تطبيق الخط",
                    "Tap Apply on $fontName and clear recent apps cache so all surfaces refresh.",
                    "اضغط تطبيق على $fontName وأغلق التطبيقات الحديثة لتحديث الخط في النظام."
                )
            )

            InstallMethod.SHIZUKU_ADB_PERMISSIONLESS -> listOf(
                InstallStep(
                    1, "Start Shizuku Service", "تشغيل خدمة Shizuku",
                    "Enable Wireless Debugging on Android 11+ (or USB ADB on Android 8–10) and start Shizuku.",
                    "فعّل تصحيح الأخطاء اللاسلكي في أندرويد 11+ أو USB ADB في أندرويد 8–10 ثم شغّل Shizuku."
                ),
                InstallStep(
                    2, "Grant FontCraft OS Permission", "منح صلاحية Shizuku للتطبيق",
                    "Approve the one-time Shizuku Binder dialog so FontCraft OS can apply system font settings and RRO overlays.",
                    "وافق على طلب صلاحية Shizuku لتمكين التطبيق من تغيير إعدادات الخطوط بدون روت."
                ),
                InstallStep(
                    3, "Apply Overlay / System Settings", "تفعيل طبقة الخط عبر ADB",
                    "Run the permissionless command below (or tap 'Run via Shizuku' once connected):",
                    "نفّذ الأمر التالي تلقائياً عبر Shizuku أو يدوياً عبر ADB:",
                    adbCommand = "adb shell settings put system font_style \"$slug\" && adb shell cmd overlay enable com.fontcraft.font.$slug"
                )
            )

            InstallMethod.MAGISK_KERNELSU_MODULE -> listOf(
                InstallStep(
                    1, "Build Systemless Module ZIP", "إنشاء وحدة Magisk / KernelSU",
                    "Generates $fileName with module.prop, customize.sh, fonts_customization.xml, Latin, Arabic, and optional emoji overrides.",
                    "يولّد ملف $fileName كاملاً ومتوافقاً مع Magisk و KernelSU و APatch."
                ),
                InstallStep(
                    2, "Flash in Module Manager", "تفليش الوحدة",
                    "Open Magisk / KernelSU / APatch → Modules → Install from storage → select $fileName.",
                    "افتح Magisk أو KernelSU ← الوحدات ← تثبيت من التخزين واختر $fileName."
                ),
                InstallStep(
                    3, "Reboot Device", "إعادة تشغيل الجهاز",
                    "Reboot once to activate the systemless mount. Disable the module anytime to revert instantly.",
                    "أعد التشغيل لتفعيل الخط. يمكنك تعطيل الوحدة في أي وقت للرجوع للخط الأصلي."
                )
            )

            InstallMethod.LEGACY_ANDROID_INSTALLER -> listOf(
                InstallStep(
                    1, "Export Legacy Font Package", "تصدير حزمة أندرويد 8–10",
                    "Creates a backwards-compatible TTF/APK bundle for Android 8.0–10.0 devices without Scoped Storage locks.",
                    "ينشئ حزمة متوافقة مع أجهزة أندرويد 8.0 إلى 10.0."
                ),
                InstallStep(
                    2, "Apply via System Display or ADB", "التطبيق عبر الشاشة أو ADB",
                    "Install the APK or run the legacy ADB font_style setting below.",
                    "ثبّت الحزمة أو استخدم أمر ADB المخصّص للإصدارات القديمة:",
                    adbCommand = "adb shell settings put system font_style \"$slug\""
                )
            )
        }
    }

    fun applyViaShizuku(font: FontItem, pkg: GeneratedPackage): Result<String> = runCatching {
        val slug = font.name.lowercase().replace(Regex("[^a-z0-9]+"), "").ifBlank { "customfont" }
        check(runCatching { Shizuku.pingBinder() }.getOrDefault(false)) {
            "Shizuku service is not running. Start Shizuku via Wireless Debugging or copy the ADB command."
        }
        val perm = Shizuku.checkSelfPermission()
        if (perm != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(SHIZUKU_REQ_CODE)
            return@runCatching "Permission prompt sent to Shizuku. Tap Allow, then press Apply again."
        }

        // Real Shizuku Binder execution path: invokes `settings` via shizuku newProcess reflection
        // Note: Rikka Shizuku exposes `newProcess` for shell commands inprivileged contexts.
        val cmd = arrayOf("sh", "-c", "settings put system font_style $slug")
        val processMethod = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        processMethod.isAccessible = true
        val proc = processMethod.invoke(null, cmd, null, null) as Process
        val exitCode = proc.waitFor()
        if (exitCode == 0) {
            "Applied '$slug' system setting via Shizuku (package: ${File(pkg.filePath).name})."
        } else {
            "Shizuku executed command with code $exitCode. You can also run the overlay command via ADB."
        }
    }

    fun launchOemThemeManager(profile: DeviceProfile, pkg: GeneratedPackage): Result<String> = runCatching {
        val targetPkg = profile.uiSkin.themeManagerPackage
        val file = File(pkg.filePath)
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val shareIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeForFile(file.extension))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            if (!targetPkg.isNullOrBlank()) setPackage(targetPkg)
        }

        if (shareIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(shareIntent)
            "Opened ${profile.uiSkin.displayName} Theme Manager with ${file.name}."
        } else if (!targetPkg.isNullOrBlank()) {
            val launch = context.packageManager.getLaunchIntentForPackage(targetPkg)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (launch != null) {
                context.startActivity(launch)
                "Opened Theme Manager. Import '${file.name}' from FontCraft OS exports."
            } else {
                openGenericShareSheet(uri, file)
            }
        } else {
            openGenericShareSheet(uri, file)
        }
    }

    fun launchApkInstaller(pkg: GeneratedPackage): Result<String> = runCatching {
        val file = File(pkg.filePath)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Launched Android package installer for ${file.name}. Ensure APK is v2/v3 signed on One UI 9.5+."
    }

    fun launchDisplayFontSettings(): Result<String> = runCatching {
        val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        "Opened Display Settings — select 'Font size and style'."
    }

    private fun openGenericShareSheet(uri: Uri, file: File): String {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeForFile(file.extension)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(send, "Open ${file.name}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        return "Shared ${file.name} via system chooser."
    }

    private fun mimeForFile(ext: String): String = when (ext.lowercase()) {
        "apk" -> "application/vnd.android.package-archive"
        "mtz", "itz", "theme", "zip" -> "application/zip"
        "ttf", "otf" -> "font/ttf"
        else -> "application/octet-stream"
    }

    companion object {
        const val SHIZUKU_REQ_CODE = 4201
    }
}
