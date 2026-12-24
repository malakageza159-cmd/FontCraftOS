package com.fontcraft.os

import android.Manifest
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import com.fontcraft.os.presentation.screens.ApplyWizardScreen
import com.fontcraft.os.presentation.screens.ExploreScreen
import com.fontcraft.os.presentation.screens.MyFontsScreen
import com.fontcraft.os.presentation.screens.StudioScreen
import com.fontcraft.os.presentation.strings.LocalAppStrings
import com.fontcraft.os.presentation.theme.FontCraftOSTheme
import com.fontcraft.os.presentation.viewmodel.FontCraftMainViewModel

private enum class AppTab(val icon: ImageVector) {
    EXPLORE(Icons.Rounded.Explore),
    STUDIO(Icons.Rounded.Brush),
    MY_FONTS(Icons.Rounded.Bookmark),
    APPLY(Icons.Rounded.AutoAwesome)
}

class MainActivity : ComponentActivity() {

    private val viewModel: FontCraftMainViewModel by viewModels {
        FontCraftMainViewModel.Factory((application as FontCraftApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            val useDynamicColor by viewModel.useDynamicColor.collectAsState()
            val appLanguage by viewModel.appLanguage.collectAsState()

            FontCraftOSTheme(
                darkTheme = isDarkMode,
                dynamicColor = useDynamicColor,
                languageCode = appLanguage
            ) {
                FontCraftRootShell(viewModel = viewModel, isDarkMode = isDarkMode, useDynamicColor = useDynamicColor)
            }
        }
    }
}

@Composable
private fun FontCraftRootShell(
    viewModel: FontCraftMainViewModel,
    isDarkMode: Boolean,
    useDynamicColor: Boolean
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(AppTab.EXPLORE) }
    val snackbarHostState = remember { SnackbarHostState() }

    val fonts by viewModel.filteredFonts.collectAsState()
    val favorites by viewModel.favoriteFonts.collectAsState()
    val downloads by viewModel.downloadedFonts.collectAsState()
    val packages by viewModel.generatedPackages.collectAsState()
    val backups by viewModel.backupHistory.collectAsState()
    val filterQuery by viewModel.filterQuery.collectAsState()
    val activeFontId by viewModel.activeFontId.collectAsState()
    val selectedFont by viewModel.selectedFont.collectAsState()
    val styleConfig by viewModel.styleConfig.collectAsState()
    val paletteSuggestions by viewModel.paletteSuggestions.collectAsState()
    val deviceProfile by viewModel.deviceProfile.collectAsState()
    val selectedMethod by viewModel.selectedMethod.collectAsState()
    val latestPackage by viewModel.latestPackage.collectAsState()
    val guidedSteps by viewModel.guidedSteps.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val isBusy by viewModel.isBusy.collectAsState()

    var pendingLegacyWriteAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingLegacyWriteAction
        pendingLegacyWriteAction = null
        if (granted) {
            action?.invoke()
        }
    }

    fun runWithDownloadsPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q || viewModel.hasLegacyWritePermission()) {
            action()
        } else {
            pendingLegacyWriteAction = action
            legacyStoragePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val displayName = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && idx >= 0) c.getString(idx) else null
                } ?: "custom_font.ttf"
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null) {
                    viewModel.importLocalFont(displayName, bytes)
                }
            }
        }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEach { tab ->
                    val label = when (tab) {
                        AppTab.EXPLORE -> strings.navExplore
                        AppTab.STUDIO -> strings.navStudio
                        AppTab.MY_FONTS -> strings.navMyFonts
                        AppTab.APPLY -> strings.navApply
                    }
                    NavigationBarItem(
                        selected = currentTab == tab,
                        onClick = { currentTab = tab },
                        icon = { Icon(tab.icon, contentDescription = label) },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(targetState = currentTab, label = "tabCrossfade") { tab ->
                when (tab) {
                    AppTab.EXPLORE -> ExploreScreen(
                        fonts = fonts,
                        filterQuery = filterQuery,
                        activeFontId = activeFontId,
                        deviceProfile = deviceProfile,
                        isDarkMode = isDarkMode,
                        useDynamicColor = useDynamicColor,
                        isBusy = isBusy,
                        onSearchChange = viewModel::updateSearch,
                        onCategoryChange = viewModel::updateCategory,
                        onLanguageChange = viewModel::updateLanguageFilter,
                        onSortChange = viewModel::updateSortOrder,
                        onWeightRangeChange = viewModel::updateWeightRange,
                        onToggleColorEmojiOnly = viewModel::toggleColorEmojiOnly,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onDownloadFont = { font -> runWithDownloadsPermission { viewModel.downloadFont(font) } },
                        onOpenInStudio = {
                            viewModel.selectFont(it)
                            currentTab = AppTab.STUDIO
                        },
                        onQuickApply = {
                            viewModel.selectFont(it)
                            currentTab = AppTab.APPLY
                        },
                        onOpenApplyWizard = { currentTab = AppTab.APPLY },
                        onToggleDarkMode = viewModel::toggleDarkMode,
                        onToggleDynamicColor = viewModel::toggleDynamicColor,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onSyncGoogleFonts = viewModel::syncGoogleFonts,
                        onImportLocalFontClick = {
                            fontPickerLauncher.launch(arrayOf("font/ttf", "font/otf", "application/octet-stream", "*/*"))
                        }
                    )

                    AppTab.STUDIO -> StudioScreen(
                        selectedFont = selectedFont,
                        styleConfig = styleConfig,
                        paletteSuggestions = paletteSuggestions,
                        onStyleChange = viewModel::updateStyle,
                        onApplyPalette = viewModel::applyPaletteSuggestion,
                        onRefreshPalette = { viewModel.refreshThemeSuggestions(isDarkMode) },
                        onProceedToApply = { currentTab = AppTab.APPLY }
                    )

                    AppTab.MY_FONTS -> MyFontsScreen(
                        downloadedFonts = downloads,
                        favoriteFonts = favorites,
                        packages = packages,
                        backups = backups,
                        activeFontId = activeFontId,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onDownloadFont = { font -> runWithDownloadsPermission { viewModel.downloadFont(font) } },
                        onSaveFontToDownloads = { font -> runWithDownloadsPermission { viewModel.exportFontToDownloads(font) } },
                        onShareFont = viewModel::shareFont,
                        onSavePackageToDownloads = { pkg -> runWithDownloadsPermission { viewModel.exportPackageToDownloads(pkg) } },
                        onSharePackage = viewModel::sharePackage,
                        onOpenInStudio = {
                            viewModel.selectFont(it)
                            currentTab = AppTab.STUDIO
                        },
                        onQuickApply = {
                            viewModel.selectFont(it)
                            currentTab = AppTab.APPLY
                        },
                        onRestoreDefault = viewModel::restoreDefaultSystemFont
                    )

                    AppTab.APPLY -> ApplyWizardScreen(
                        selectedFont = selectedFont,
                        profile = deviceProfile,
                        selectedMethod = selectedMethod,
                        latestPackage = latestPackage,
                        guidedSteps = guidedSteps,
                        isBusy = isBusy,
                        onSimulateSkin = viewModel::refreshDeviceProfile,
                        onSelectMethod = viewModel::selectInstallMethod,
                        onBuildPackage = { runWithDownloadsPermission { viewModel.buildCurrentPackage() } },
                        onSaveToDownloads = { pkg -> runWithDownloadsPermission { viewModel.exportPackageToDownloads(pkg) } },
                        onSharePackage = viewModel::sharePackage,
                        onLaunchThemeManager = viewModel::launchThemeManager,
                        onInstallApk = viewModel::launchApkInstaller,
                        onRunShizuku = viewModel::runShizukuApply,
                        onOpenDisplaySettings = viewModel::openDisplaySettings
                    )
                }
            }
        }
    }
}
