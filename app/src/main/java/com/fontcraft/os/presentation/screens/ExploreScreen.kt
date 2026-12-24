package com.fontcraft.os.presentation.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fontcraft.os.domain.model.DeviceProfile
import com.fontcraft.os.domain.model.FontFilterQuery
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.FontLanguage
import com.fontcraft.os.domain.model.FontSortOrder
import com.fontcraft.os.presentation.components.CategoryChipRow
import com.fontcraft.os.presentation.components.DeviceBannerCard
import com.fontcraft.os.presentation.components.FontLibraryCard
import com.fontcraft.os.presentation.strings.LocalAppStrings

@Composable
fun ExploreScreen(
    fonts: List<FontItem>,
    filterQuery: FontFilterQuery,
    activeFontId: String,
    deviceProfile: DeviceProfile?,
    isDarkMode: Boolean,
    useDynamicColor: Boolean,
    isBusy: Boolean,
    onSearchChange: (String) -> Unit,
    onCategoryChange: (com.fontcraft.os.domain.model.FontCategory) -> Unit,
    onLanguageChange: (FontLanguage) -> Unit,
    onSortChange: (FontSortOrder) -> Unit,
    onWeightRangeChange: (Int, Int) -> Unit,
    onToggleColorEmojiOnly: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDownloadFont: (FontItem) -> Unit,
    onOpenInStudio: (FontItem) -> Unit,
    onQuickApply: (FontItem) -> Unit,
    onOpenApplyWizard: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onToggleDynamicColor: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSyncGoogleFonts: () -> Unit,
    onImportLocalFontClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    var sortMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Branded Material You Top Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.tagline,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onToggleLanguage) {
                                Icon(Icons.Rounded.Translate, contentDescription = "AR/EN")
                            }
                            IconButton(onClick = onToggleDynamicColor) {
                                Icon(
                                    Icons.Rounded.Palette,
                                    contentDescription = strings.dynamicColorToggle,
                                    tint = if (useDynamicColor) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = onToggleDarkMode) {
                                Icon(
                                    imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = strings.darkModeToggle
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    deviceProfile?.let { profile ->
                        DeviceBannerCard(profile = profile, onClick = onOpenApplyWizard)
                    }
                }
            }
        }

        // Loading indicator
        item {
            AnimatedVisibility(visible = isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(99.dp))
                )
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = filterQuery.searchText,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
        }

        // Quick action pills (Sync Google Fonts API, Import local TTF/OTF, Color/Emoji filter, Sort)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = onSyncGoogleFonts,
                    label = { Text(strings.syncGoogleFonts) },
                    leadingIcon = { Icon(Icons.Rounded.CloudSync, null, Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = onImportLocalFontClick,
                    label = { Text(strings.importLocalTtf) },
                    leadingIcon = { Icon(Icons.Rounded.FileOpen, null, Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = filterQuery.colorAndEmojiOnly,
                    onClick = onToggleColorEmojiOnly,
                    label = { Text(strings.colorAndEmojiOnly) },
                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(16.dp)) }
                )
                Box {
                    AssistChip(
                        onClick = { sortMenuExpanded = true },
                        label = { Text(if (strings.isArabic) filterQuery.sortOrder.labelAr else filterQuery.sortOrder.labelEn) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Sort, null, Modifier.size(16.dp)) }
                    )
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        FontSortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = { Text(if (strings.isArabic) order.labelAr else order.labelEn) },
                                onClick = {
                                    onSortChange(order)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // Category filter chips
        item {
            CategoryChipRow(selected = filterQuery.category, onSelect = onCategoryChange)
        }

        // Language & Weight band filter row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FontLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = filterQuery.language == lang,
                        onClick = { onLanguageChange(lang) },
                        label = { Text(if (strings.isArabic) lang.labelAr else lang.labelEn) }
                    )
                }
                Spacer(Modifier.width(4.dp))
                val isThinBand = filterQuery.minWeight == 100 && filterQuery.maxWeight == 300
                val isBoldBand = filterQuery.minWeight == 600 && filterQuery.maxWeight == 800
                FilterChip(
                    selected = isThinBand,
                    onClick = {
                        if (isThinBand) onWeightRangeChange(100, 800) else onWeightRangeChange(100, 300)
                    },
                    label = { Text(if (strings.isArabic) "رفيع 100–300" else "Thin 100–300") }
                )
                FilterChip(
                    selected = isBoldBand,
                    onClick = {
                        if (isBoldBand) onWeightRangeChange(100, 800) else onWeightRangeChange(600, 800)
                    },
                    label = { Text(if (strings.isArabic) "عريض 600–800" else "Bold 600–800") }
                )
            }
        }

        // Result count bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (strings.isArabic) "${fonts.size} خط جاهز" else "${fonts.size} typefaces available",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = if (strings.isArabic) "COLRv1 • SVG • عربي" else "COLRv1 • SVG • AR/EN",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Font cards
        items(fonts, key = { it.id }) { font ->
            FontLibraryCard(
                font = font,
                isActive = font.id == activeFontId,
                onFavoriteClick = { onToggleFavorite(font.id) },
                onDownloadClick = { onDownloadFont(font) },
                onCustomizeClick = { onOpenInStudio(font) },
                onApplyClick = { onQuickApply(font) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
