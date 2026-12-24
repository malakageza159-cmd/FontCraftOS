package com.fontcraft.os.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fontcraft.os.domain.model.BackupRecord
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.GeneratedPackage
import com.fontcraft.os.presentation.components.FontLibraryCard
import com.fontcraft.os.presentation.strings.LocalAppStrings
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyFontsScreen(
    downloadedFonts: List<FontItem>,
    favoriteFonts: List<FontItem>,
    packages: List<GeneratedPackage>,
    backups: List<BackupRecord>,
    activeFontId: String,
    onToggleFavorite: (String) -> Unit,
    onDownloadFont: (FontItem) -> Unit,
    onSaveFontToDownloads: (FontItem) -> Unit,
    onShareFont: (FontItem) -> Unit,
    onSavePackageToDownloads: (GeneratedPackage) -> Unit,
    onSharePackage: (GeneratedPackage) -> Unit,
    onOpenInStudio: (FontItem) -> Unit,
    onQuickApply: (FontItem) -> Unit,
    onRestoreDefault: () -> Unit
) {
    val strings = LocalAppStrings.current
    var tabIndex by remember { mutableIntStateOf(0) }
    val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.myFontsTitle, style = MaterialTheme.typography.headlineMedium)
        }

        // One-Click Backup & Restore Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        strings.restoreDefaultBtn,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        strings.restoreDefaultSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                    Button(
                        onClick = onRestoreDefault,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.restoreDefaultBtn)
                    }
                }
            }
        }

        item {
            PrimaryTabRow(selectedTabIndex = tabIndex) {
                val tabs = listOf(strings.tabDownloads, strings.tabFavorites, strings.tabPackages, strings.tabBackups)
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        when (tabIndex) {
            0 -> {
                if (downloadedFonts.isEmpty()) {
                    item {
                        EmptyPlaceholder(
                            if (strings.isArabic) "اضغط «تحميل» على أي خط في استكشاف ليظهر هنا وفي مجلد Downloads/FontCraftOS."
                            else "Tap Get on any font in Explore to download it here and into Downloads/FontCraftOS."
                        )
                    }
                } else {
                    items(downloadedFonts, key = { it.id }) { font ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FontLibraryCard(
                                font = font,
                                isActive = font.id == activeFontId,
                                onFavoriteClick = { onToggleFavorite(font.id) },
                                onDownloadClick = { onSaveFontToDownloads(font) },
                                onCustomizeClick = { onOpenInStudio(font) },
                                onApplyClick = { onQuickApply(font) }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onSaveFontToDownloads(font) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.saveToDownloads, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(onClick = { onShareFont(font) }) {
                                    Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.shareBtn, maxLines = 1)
                                }
                            }
                            font.publicExportPath?.let { path ->
                                Text(
                                    text = "${strings.savedPathPrefix} $path",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                if (favoriteFonts.isEmpty()) {
                    item { EmptyPlaceholder(strings.emptyFavorites) }
                } else {
                    items(favoriteFonts, key = { it.id }) { font ->
                        FontLibraryCard(
                            font = font,
                            isActive = font.id == activeFontId,
                            onFavoriteClick = { onToggleFavorite(font.id) },
                            onDownloadClick = { onDownloadFont(font) },
                            onCustomizeClick = { onOpenInStudio(font) },
                            onApplyClick = { onQuickApply(font) }
                        )
                    }
                }
            }
            2 -> {
                if (packages.isEmpty()) {
                    item { EmptyPlaceholder(strings.emptyPackages) }
                } else {
                    items(packages, key = { it.id }) { pkg ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Archive, null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${pkg.fontName} • ${pkg.formatLabel}", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${File(pkg.filePath).name} • ${(pkg.fileSizeBytes / 1024).coerceAtLeast(1)} KB",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (!pkg.publicExportPath.isNullOrBlank()) {
                                            Text(
                                                "${strings.savedPathPrefix} ${pkg.publicExportPath}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            pkg.notes,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { onSavePackageToDownloads(pkg) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.saveToDownloads, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(onClick = { onSharePackage(pkg) }) {
                                        Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.shareBtn, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                if (backups.isEmpty()) {
                    item { EmptyPlaceholder(strings.emptyBackups) }
                } else {
                    items(backups, key = { it.id }) { b ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(b.appliedFontName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        dateFmt.format(Date(b.createdAtMillis)),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "${b.skinSnapshot} • ${if (strings.isArabic) b.installMethod.labelAr else b.installMethod.labelEn}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Revert: ${b.revertCommand}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun EmptyPlaceholder(message: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp)
        )
    }
}
