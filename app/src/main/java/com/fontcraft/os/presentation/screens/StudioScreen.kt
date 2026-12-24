package com.fontcraft.os.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fontcraft.os.domain.model.ColorEffectMode
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.FontStyleConfig
import com.fontcraft.os.domain.model.ThemePaletteSuggestion
import com.fontcraft.os.presentation.components.PaletteSuggestionChip
import com.fontcraft.os.presentation.components.StyledFontPreviewText
import com.fontcraft.os.presentation.strings.LocalAppStrings

private val swatchPalette = listOf(
    0xFF9FB4FFL,
    0xFF3CE3C5L,
    0xFFFF5CD1L,
    0xFFFFCF70L,
    0xFFFF8F66L,
    0xFF56F0FFL,
    0xFFA78BFAL,
    0xFFF2F5FFL,
    0xFF1A2033L
)

@Composable
fun StudioScreen(
    selectedFont: FontItem?,
    styleConfig: FontStyleConfig,
    paletteSuggestions: List<ThemePaletteSuggestion>,
    onStyleChange: ((FontStyleConfig) -> FontStyleConfig) -> Unit,
    onApplyPalette: (ThemePaletteSuggestion) -> Unit,
    onRefreshPalette: () -> Unit,
    onProceedToApply: () -> Unit
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(strings.studioTitle, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = selectedFont?.let {
                        if (strings.isArabic) "${it.arabicDisplayName} • ${it.format.badge}"
                        else "${it.name} • ${it.format.badge}"
                    } ?: "Select a font from Explore",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            FilterChip(
                selected = styleConfig.isItalic,
                onClick = { onStyleChange { it.copy(isItalic = !it.isItalic) } },
                label = { Text("Italic") },
                leadingIcon = { Icon(Icons.Rounded.FormatItalic, null, Modifier.size(16.dp)) }
            )
        }

        // Live preview canvas
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(26.dp)
                ),
            color = MaterialTheme.colorScheme.surfaceContainerLowest
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(styleConfig.primaryColorHex).copy(alpha = 0.16f),
                                Color(styleConfig.secondaryColorHex).copy(alpha = 0.06f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                StyledFontPreviewText(
                    text = styleConfig.customText.ifBlank { "FontCraft OS" },
                    fontItem = selectedFont,
                    config = styleConfig,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Editable live test text + presets
        OutlinedTextField(
            value = styleConfig.customText,
            onValueChange = { txt -> onStyleChange { it.copy(customText = txt) } },
            placeholder = { Text(strings.previewPlaceholder) },
            maxLines = 3,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    onStyleChange {
                        it.copy(
                            previewLanguageIsArabic = true,
                            customText = "الخط العربي فنٌّ وهندسة\nتصميم أنيق لكل نظام"
                        )
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) { Text(strings.presetArabic) }
            OutlinedButton(
                onClick = {
                    onStyleChange {
                        it.copy(
                            previewLanguageIsArabic = false,
                            customText = "Crafted Typography\nOne UI • HyperOS • Pixel"
                        )
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) { Text(strings.presetEnglish) }
            OutlinedButton(
                onClick = {
                    onStyleChange {
                        it.copy(
                            previewLanguageIsArabic = true,
                            customText = "فونت كرافت OS • 2026\nType with Personality"
                        )
                    }
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) { Text(strings.presetMixed) }
        }

        // Smart Theme Matcher
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.smartThemeMatcher, style = MaterialTheme.typography.titleMedium)
                        Text(
                            strings.smartThemeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = onRefreshPalette) {
                        Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (strings.isArabic) "تحديث" else "Match")
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    paletteSuggestions.forEach { s ->
                        PaletteSuggestionChip(
                            suggestion = s,
                            selected = styleConfig.primaryColorHex == s.primaryHex && styleConfig.secondaryColorHex == s.secondaryHex,
                            onClick = { onApplyPalette(s) }
                        )
                    }
                }
            }
        }

        // Color Effect Modes & Dual Swatches
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.colorMode, style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColorEffectMode.entries.forEach { mode ->
                        FilterChip(
                            selected = styleConfig.colorMode == mode,
                            onClick = { onStyleChange { it.copy(colorMode = mode) } },
                            label = { Text(if (strings.isArabic) mode.labelAr else mode.labelEn) }
                        )
                    }
                }

                Text(
                    if (strings.isArabic) "اللون الأساسي" else "Primary Color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ColorSwatchStrip(
                    selectedHex = styleConfig.primaryColorHex,
                    onPick = { hex -> onStyleChange { it.copy(primaryColorHex = hex) } }
                )

                if (styleConfig.colorMode != ColorEffectMode.SOLID) {
                    Text(
                        if (strings.isArabic) "اللون الثانوي / التوهّج" else "Secondary / Glow Color",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ColorSwatchStrip(
                        selectedHex = styleConfig.secondaryColorHex,
                        onPick = { hex -> onStyleChange { it.copy(secondaryColorHex = hex) } }
                    )
                }
            }
        }

        // Typography metric sliders
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioSlider(
                    label = strings.fontSize,
                    valueLabel = "${styleConfig.fontSizeSp.toInt()} sp",
                    value = styleConfig.fontSizeSp,
                    range = 16f..60f,
                    onChange = { v -> onStyleChange { it.copy(fontSizeSp = v) } }
                )
                StudioSlider(
                    label = strings.weight,
                    valueLabel = "${((styleConfig.weightValue / 100) * 100)}",
                    value = styleConfig.weightValue.toFloat(),
                    range = 100f..800f,
                    steps = 6,
                    onChange = { v -> onStyleChange { it.copy(weightValue = (v / 100f).toInt() * 100) } }
                )
                StudioSlider(
                    label = strings.letterSpacing,
                    valueLabel = "${"%.1f".format(styleConfig.letterSpacingSp)} sp",
                    value = styleConfig.letterSpacingSp,
                    range = -2f..10f,
                    onChange = { v -> onStyleChange { it.copy(letterSpacingSp = v) } }
                )
                StudioSlider(
                    label = strings.lineHeight,
                    valueLabel = "${"%.2f".format(styleConfig.lineHeightMultiplier)}x",
                    value = styleConfig.lineHeightMultiplier,
                    range = 1.0f..2.2f,
                    onChange = { v -> onStyleChange { it.copy(lineHeightMultiplier = v) } }
                )
                StudioSlider(
                    label = strings.strokeThickness,
                    valueLabel = "${"%.1f".format(styleConfig.strokeThicknessDp)} dp",
                    value = styleConfig.strokeThicknessDp,
                    range = 0f..4f,
                    onChange = { v -> onStyleChange { it.copy(strokeThicknessDp = v) } }
                )
                if (styleConfig.colorMode == ColorEffectMode.NEON_GLOW) {
                    StudioSlider(
                        label = strings.glowIntensity,
                        valueLabel = "${(styleConfig.glowIntensity * 100).toInt()}%",
                        value = styleConfig.glowIntensity,
                        range = 0.1f..1.0f,
                        onChange = { v -> onStyleChange { it.copy(glowIntensity = v) } }
                    )
                }
                if (styleConfig.colorMode == ColorEffectMode.DUAL_GRADIENT) {
                    StudioSlider(
                        label = strings.gradientAngle,
                        valueLabel = "${styleConfig.gradientAngleDeg.toInt()}°",
                        value = styleConfig.gradientAngleDeg,
                        range = 0f..180f,
                        onChange = { v -> onStyleChange { it.copy(gradientAngleDeg = v) } }
                    )
                }
            }
        }

        Button(
            onClick = onProceedToApply,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(Icons.Rounded.RocketLaunch, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.sendToApplyWizard, style = MaterialTheme.typography.titleMedium)
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ColorSwatchStrip(
    selectedHex: Long,
    onPick: (Long) -> Unit
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        swatchPalette.forEach { hex ->
            val selected = hex == selectedHex
            Box(
                modifier = Modifier
                    .size(if (selected) 36.dp else 32.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.25f),
                        shape = CircleShape
                    )
                    .clickable { onPick(hex) }
            )
        }
    }
}

@Composable
private fun StudioSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            steps = steps
        )
    }
}
