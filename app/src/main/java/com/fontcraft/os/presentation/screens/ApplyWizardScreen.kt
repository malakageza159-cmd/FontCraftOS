package com.fontcraft.os.presentation.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Launch
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.fontcraft.os.domain.model.DeviceProfile
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.GeneratedPackage
import com.fontcraft.os.domain.model.InstallMethod
import com.fontcraft.os.domain.model.InstallStep
import com.fontcraft.os.presentation.components.DeviceBannerCard
import com.fontcraft.os.presentation.strings.LocalAppStrings
import java.io.File

private val skinSimulations = listOf(
    null to "Actual",
    "SAMSUNG_ONE_UI_95" to "One UI 9.5",
    "XIAOMI_HYPER_OS" to "HyperOS",
    "OXYGEN_OS" to "OxygenOS",
    "VIVO_FUNTOUCH" to "Funtouch OS",
    "PIXEL_UI" to "Pixel UI",
    "LEGACY_ANDROID_8" to "Android 8.1"
)

@Composable
fun ApplyWizardScreen(
    selectedFont: FontItem?,
    profile: DeviceProfile?,
    selectedMethod: InstallMethod?,
    latestPackage: GeneratedPackage?,
    guidedSteps: List<InstallStep>,
    isBusy: Boolean,
    onSimulateSkin: (String?) -> Unit,
    onSelectMethod: (InstallMethod) -> Unit,
    onBuildPackage: () -> Unit,
    onSaveToDownloads: (GeneratedPackage) -> Unit,
    onSharePackage: (GeneratedPackage) -> Unit,
    onLaunchThemeManager: () -> Unit,
    onInstallApk: () -> Unit,
    onRunShizuku: () -> Unit,
    onOpenDisplaySettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(strings.applyWizardTitle, style = MaterialTheme.typography.headlineMedium)

        profile?.let { dev ->
            DeviceBannerCard(profile = dev, onClick = { onSimulateSkin(null) })

            // Status pills (Shizuku / Legacy / Theme Manager)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusChip(
                    label = if (dev.isShizukuRunning) strings.shizukuRunning else strings.shizukuStopped,
                    positive = dev.isShizukuRunning
                )
                if (dev.isLegacyAndroid) {
                    StatusChip(label = strings.legacySupportBadge, positive = true)
                }
                StatusChip(
                    label = if (dev.isThemeManagerAvailable) "Theme Manager Found" else "Universal Engine",
                    positive = dev.isThemeManagerAvailable
                )
                StatusChip(
                    label = if (dev.hasRootBinary) "Root / Magisk Ready" else "Rootless Mode",
                    positive = true
                )
            }
        }

        // Skin simulation bar so users & reviewers can preview any OEM wizard immediately
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                strings.simulateSkin,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                skinSimulations.forEach { (key, label) ->
                    FilterChip(
                        selected = (key == null && profile?.model?.contains("(Demo)") != true) ||
                            (key != null && profile?.model?.contains("(Demo)") == true &&
                                ((key == "SAMSUNG_ONE_UI_95" && profile.skinVersion == "9.5") ||
                                    (key == "XIAOMI_HYPER_OS" && profile.uiSkin.displayName.contains("Xiaomi")) ||
                                    (key == "OXYGEN_OS" && profile.uiSkin.displayName.contains("OnePlus")) ||
                                    (key == "VIVO_FUNTOUCH" && profile.uiSkin.displayName.contains("Vivo")) ||
                                    (key == "PIXEL_UI" && profile.uiSkin.displayName.contains("Pixel")) ||
                                    (key == "LEGACY_ANDROID_8" && profile.isLegacyAndroid))),
                        onClick = { onSimulateSkin(key) },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Active Font summary + Install Method chooser
        if (profile != null) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "${strings.installMethod} • ${selectedFont?.name ?: "Cairo Neo"}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    profile.availableMethods.forEach { method ->
                        val isSelected = method == selectedMethod
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectMethod(method) }
                                .border(
                                    width = if (isSelected) 1.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = isSelected, onClick = { onSelectMethod(method) })
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isArabic) method.labelAr else method.labelEn,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                val tag = when {
                                    method.requiresRoot -> if (strings.isArabic) "يتطلب Magisk / KernelSU" else "Requires Root (Magisk / KernelSU)"
                                    method.requiresShizuku -> if (strings.isArabic) "بدون روت عبر Shizuku / ADB" else "No Root via Shizuku / ADB"
                                    else -> if (strings.isArabic) "بدون روت — موصى به" else "No Root — Recommended"
                                }
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Primary Build & Contextual Apply Actions
        Button(
            onClick = onBuildPackage,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Rounded.Build, null)
            Spacer(Modifier.width(8.dp))
            Text(strings.buildPackageBtn, style = MaterialTheme.typography.titleMedium)
        }

        if (latestPackage != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${latestPackage.formatLabel}: ${File(latestPackage.filePath).name}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (!latestPackage.publicExportPath.isNullOrBlank()) {
                                Text(
                                    "${strings.savedPathPrefix} ${latestPackage.publicExportPath}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                latestPackage.notes,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onSaveToDownloads(latestPackage) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.saveToDownloads, maxLines = 1)
                        }
                        OutlinedButton(onClick = { onSharePackage(latestPackage) }) {
                            Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.shareBtn, maxLines = 1)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (selectedMethod) {
                InstallMethod.SAMSUNG_FLIPFONT_CLOUD,
                InstallMethod.SAMSUNG_THEME_STORE_INJECTION -> {
                    FilledTonalButton(onClick = onInstallApk, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.InstallMobile, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.installApkBtn, maxLines = 1)
                    }
                }
                InstallMethod.XIAOMI_MTZ_THEME,
                InstallMethod.OPLUS_THEME_MANAGER,
                InstallMethod.VIVO_ITZ_THEME -> {
                    FilledTonalButton(onClick = onLaunchThemeManager, modifier = Modifier.weight(1f)) {
                        Icon(Icons.AutoMirrored.Rounded.Launch, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.launchThemeManagerBtn, maxLines = 1)
                    }
                }
                InstallMethod.SHIZUKU_ADB_PERMISSIONLESS -> {
                    FilledTonalButton(onClick = onRunShizuku, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.Terminal, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.runShizukuBtn, maxLines = 1)
                    }
                }
                else -> {}
            }

            OutlinedButton(onClick = onOpenDisplaySettings) {
                Icon(Icons.Rounded.Settings, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.openDisplaySettingsBtn, maxLines = 1)
            }
        }

        // Guided step-by-step instructions
        Text(strings.guidedStepsTitle, style = MaterialTheme.typography.titleLarge)

        guidedSteps.forEach { step ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape) {
                                Text(
                                    text = step.order.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            text = if (strings.isArabic) step.titleAr else step.titleEn,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = if (strings.isArabic) step.descriptionAr else step.descriptionEn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!step.adbCommand.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = step.adbCommand,
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(onClick = { clipboard.setText(AnnotatedString(step.adbCommand)) }) {
                                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.copyAdbBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StatusChip(label: String, positive: Boolean) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = if (positive) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (positive) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
