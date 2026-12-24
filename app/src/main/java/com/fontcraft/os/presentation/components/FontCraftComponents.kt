package com.fontcraft.os.presentation.components

import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fontcraft.os.domain.model.ColorEffectMode
import com.fontcraft.os.domain.model.ColorFontFormat
import com.fontcraft.os.domain.model.DeviceProfile
import com.fontcraft.os.domain.model.FontCategory
import com.fontcraft.os.domain.model.FontItem
import com.fontcraft.os.domain.model.FontStyleConfig
import com.fontcraft.os.domain.model.PreviewRenderHint
import com.fontcraft.os.domain.model.ThemePaletteSuggestion
import com.fontcraft.os.presentation.strings.LocalAppStrings
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val typefaceCache = mutableMapOf<String, FontFamily>()

/**
 * Loads the font's real embedded asset or locally imported `.ttf`/`.otf` as a Compose [FontFamily].
 * Falls back cleanly to Android system families if an asset is absent.
 */
@Composable
fun rememberFontFamily(item: FontItem?): FontFamily {
    val context = LocalContext.current
    return remember(item?.id, item?.localFilePath, item?.assetFileName) {
        if (item == null) return@remember FontFamily.SansSerif
        val cacheKey = "${item.id}|${item.localFilePath}|${item.assetFileName}"
        typefaceCache[cacheKey]?.let { return@remember it }

        val loaded = runCatching {
            val tf = when {
                !item.localFilePath.isNullOrBlank() && File(item.localFilePath).exists() ->
                    Typeface.createFromFile(item.localFilePath)
                !item.assetFileName.isNullOrBlank() ->
                    Typeface.createFromAsset(context.assets, item.assetFileName)
                else -> null
            }
            tf?.let { FontFamily(it) }
        }.getOrNull()

        val resolved = loaded ?: when (item.fallbackRenderHint) {
            PreviewRenderHint.SERIF -> FontFamily.Serif
            PreviewRenderHint.MONOSPACE -> FontFamily.Monospace
            PreviewRenderHint.CURSIVE -> FontFamily.Cursive
            PreviewRenderHint.SANS -> FontFamily.SansSerif
        }
        typefaceCache[cacheKey] = resolved
        resolved
    }
}

/**
 * Renders live customizable typography supporting:
 *  - Solid colors
 *  - Dual-tone angled gradients
 *  - Neon glow multi-offset bloom shadow
 *  - COLRv1 / SVG Color Fusion rainbow blend
 *  - Faux stroke thickness outline layering
 */
@Composable
fun StyledFontPreviewText(
    text: String,
    fontItem: FontItem?,
    config: FontStyleConfig,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center
) {
    val fontFamily = rememberFontFamily(fontItem)
    val primary = Color(config.primaryColorHex)
    val secondary = Color(config.secondaryColorHex)
    val fontWeight = FontWeight(config.weightValue.coerceIn(100, 900))
    val fontStyle = if (config.isItalic) FontStyle.Italic else FontStyle.Normal

    val angleRad = config.gradientAngleDeg * PI.toFloat() / 180f
    val dx = cos(angleRad) * 600f
    val dy = sin(angleRad) * 320f

    val baseBrush: Brush? = when (config.colorMode) {
        ColorEffectMode.SOLID -> null
        ColorEffectMode.DUAL_GRADIENT -> Brush.linearGradient(
            colors = listOf(primary, secondary),
            start = Offset(0f, 0f),
            end = Offset(dx.coerceAtLeast(180f), dy.coerceAtLeast(80f))
        )
        ColorEffectMode.COLOR_FUSION -> Brush.linearGradient(
            colors = listOf(primary, secondary, Color(0xFFFFD166), primary),
            start = Offset(0f, 0f),
            end = Offset(720f, 260f)
        )
        ColorEffectMode.NEON_GLOW -> Brush.linearGradient(
            colors = listOf(primary.copy(alpha = 0.96f), secondary.copy(alpha = 0.96f))
        )
    }

    val neonShadow = if (config.colorMode == ColorEffectMode.NEON_GLOW) {
        Shadow(
            color = primary.copy(alpha = (0.35f + config.glowIntensity * 0.6f).coerceIn(0f, 1f)),
            offset = Offset.Zero,
            blurRadius = 18f + config.glowIntensity * 34f
        )
    } else null

    val fillStyle = TextStyle(
        fontFamily = fontFamily,
        fontSize = config.fontSizeSp.sp,
        letterSpacing = config.letterSpacingSp.sp,
        lineHeight = (config.fontSizeSp * config.lineHeightMultiplier).sp,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        textAlign = textAlign,
        shadow = neonShadow
    ).let {
        if (baseBrush != null) it.copy(brush = baseBrush) else it.copy(color = primary)
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Optional subtle neon halo layer behind primary text
        if (config.colorMode == ColorEffectMode.NEON_GLOW && config.glowIntensity > 0.1f) {
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = config.fontSizeSp.sp,
                    letterSpacing = config.letterSpacingSp.sp,
                    lineHeight = (config.fontSizeSp * config.lineHeightMultiplier).sp,
                    fontWeight = fontWeight,
                    fontStyle = fontStyle,
                    textAlign = textAlign,
                    color = secondary.copy(alpha = 0.35f * config.glowIntensity),
                    shadow = Shadow(
                        color = secondary.copy(alpha = 0.85f * config.glowIntensity),
                        offset = Offset.Zero,
                        blurRadius = 28f + config.glowIntensity * 40f
                    )
                )
            )
        }

        // Optional faux stroke thickness pass
        if (config.strokeThicknessDp > 0.2f) {
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = fontFamily,
                    fontSize = config.fontSizeSp.sp,
                    letterSpacing = config.letterSpacingSp.sp,
                    lineHeight = (config.fontSizeSp * config.lineHeightMultiplier).sp,
                    fontWeight = fontWeight,
                    fontStyle = fontStyle,
                    textAlign = textAlign,
                    color = primary.copy(alpha = 0.85f),
                    drawStyle = Stroke(
                        width = config.strokeThicknessDp * 2.2f,
                        join = StrokeJoin.Round
                    )
                )
            )
        }

        Text(text = text, style = fillStyle)
    }
}

@Composable
fun CategoryChipRow(
    selected: FontCategory,
    onSelect: (FontCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(Modifier.width(8.dp))
        FontCategory.entries.forEach { cat ->
            val isSelected = cat == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(cat) },
                label = {
                    Text(
                        text = if (strings.isArabic) cat.displayNameAr else cat.displayNameEn,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
fun FontLibraryCard(
    font: FontItem,
    isActive: Boolean,
    onFavoriteClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onCustomizeClick: () -> Unit,
    onApplyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val family = rememberFontFamily(font)
    val accent = Color(font.accentHex)
    val secondary = Color(font.secondaryHex)
    val displayTitle = if (strings.isArabic) font.arabicDisplayName else font.name
    val previewSample = when {
        font.isEmojiPack -> font.emojiPreviewGlyphs
        strings.isArabic && font.isArabicCapable -> font.sampleArabic
        else -> font.sampleEnglish
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) accent.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onCustomizeClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = if (isActive) 4.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (font.format != ColorFontFormat.STANDARD) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = accent.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = font.format.badge,
                                    color = accent,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${font.designer} • ${font.downloadsLabel} • ${font.sizeKb} KB",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onFavoriteClick) {
                    Icon(
                        imageVector = if (font.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = strings.favorite,
                        tint = if (font.isFavorite) Color(0xFFFF6B9D) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Specimen preview surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.09f),
                                secondary.copy(alpha = 0.06f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                val sampleStyle = TextStyle(
                    fontFamily = family,
                    fontSize = if (font.isEmojiPack) 24.sp else 20.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight(font.defaultWeight.coerceIn(300, 800))
                ).let {
                    if (font.isColorFusion) {
                        it.copy(brush = Brush.linearGradient(listOf(accent, secondary)))
                    } else {
                        it.copy(color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Text(
                    text = previewSample,
                    style = sampleStyle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Language & weight pills
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = if (strings.isArabic) font.language.labelAr else font.language.labelEn,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    val range = "${font.availableWeights.min()}–${font.availableWeights.max()}"
                    Text(
                        text = range,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(Modifier.weight(1f))

                FilledTonalButton(
                    onClick = onCustomizeClick,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Brush, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.openInStudio, maxLines = 1)
                }

                Button(
                    onClick = if (font.isDownloaded) onApplyClick else onDownloadClick,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (font.isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(
                        imageVector = if (font.isDownloaded) Icons.Filled.CheckCircle else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (font.isDownloaded) strings.quickApply else strings.download, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun DeviceBannerCard(
    profile: DeviceProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = profile.skinBannerTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "${profile.model} • Android ${profile.androidRelease} (SDK ${profile.sdkInt})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f)
            ) {
                Text(
                    text = profile.uiSkin.packageExtension.uppercase(),
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun PaletteSuggestionChip(
    suggestion: ThemePaletteSuggestion,
    selected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Color(suggestion.primaryHex) else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            ),
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(suggestion.primaryHex), Color(suggestion.secondaryHex))
                        )
                    )
            )
            Column {
                Text(
                    text = if (strings.isArabic) suggestion.labelAr else suggestion.labelEn,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
                Text(
                    text = "WCAG ${"%.1f".format(suggestion.contrastRatio)}:1",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HeroBadge(text: String) {
    AssistChip(
        onClick = {},
        label = { Text(text, style = MaterialTheme.typography.labelMedium) },
        leadingIcon = {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    )
}
