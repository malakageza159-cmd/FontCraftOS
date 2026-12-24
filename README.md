# FontCraft OS (`com.fontcraft.os`)

Modern Android typography customization app built with **Kotlin**, **Jetpack Compose**, **Material You (Dynamic Color)**, **MVVM + Clean Architecture**, and full **RTL (Arabic) / LTR (English)** layout support (`minSdk 26` Android 8.0+ through `compileSdk 35` / Android 15–17 skins).

---

## Architecture (MVVM + Clean Architecture)

```text
app/src/main/java/com/fontcraft/os/
├── FontCraftApp.kt                     # Application entry point
├── MainActivity.kt                     # Edge-to-edge Scaffold, 4-tab NavigationBar, TTF picker
├── di/AppContainer.kt                  # Manual DI container (easy to swap with Hilt)
├── domain/
│   ├── model/
│   │   ├── FontModels.kt               # Categories, languages, weights, COLRv1/SVG, Emoji packs
│   │   ├── StudioModels.kt             # Live preview config & WCAG palette suggestions
│   │   └── DeviceModels.kt             # UiSkin, InstallMethod, DeviceProfile, BackupRecord
│   ├── repository/Repositories.kt      # Clean Architecture contracts
│   └── usecase/FontUseCases.kt         # Single-responsibility business use cases
├── data/
│   ├── engine/
│   │   ├── TtfMetadataParser.kt        # Binary sfnt parser (family, weight, GPOS/GSUB, COLR/CPAL/SVG)
│   │   ├── FontPackageBuilder.kt       # Samsung FlipFont APK skeleton + standalone TTF packager
│   │   ├── OemThemeGenerator.kt        # Xiaomi .mtz, OPlus .theme, Vivo .itz ZIP generators
│   │   ├── MagiskModuleGenerator.kt    # Systemless Magisk / KernelSU / APatch ZIP builder
│   │   ├── DeviceDetector.kt           # Brand / Android version / One UI 9.5 & OEM skin classifier
│   │   ├── PlatformInstallerEngine.kt  # Samsung Cloud flow, Theme Manager intents, Shizuku runner
│   │   └── WallpaperThemeMatcher.kt    # WallpaperManager + AndroidX Palette + WCAG contrast tuner
│   ├── local/
│   │   ├── FontLocalCatalog.kt         # Curated bilingual library (Arabic, Latin, COLRv1, Emoji)
│   │   └── PreferencesStore.kt         # DataStore Preferences (theme, locale, favorites, backups)
│   ├── remote/
│   │   └── GoogleFontsApiService.kt    # OkHttp client for Google Fonts Developer API v1
│   └── repository/RepositoryImpls.kt   # Concrete repositories & pure filter/sort engine
└── presentation/
    ├── theme/Theme.kt                  # Material You Dynamic Color + Dark/Light fallbacks + RTL/LTR
    ├── strings/AppStrings.kt           # Live switchable English & Arabic string catalogs
    ├── components/FontCraftComponents.kt
    ├── viewmodel/FontCraftViewModels.kt
    └── screens/
        ├── ExploreScreen.kt            # Library, search, filters, API sync, local TTF import
        ├── StudioScreen.kt             # Live AR/EN editor, gradients, neon glow, Smart Theme Matcher
        ├── MyFontsScreen.kt            # Downloads, Favorites, Packages, One-Click Restore
        └── ApplyWizardScreen.kt        # Device detector, skin simulator, guided installer steps
```

---

## Bundled Fonts & Local Custom Font Assets

Four openly licensed **DejaVu** TTF files (including Arabic glyph shaping coverage) are bundled in `app/src/main/assets/fonts/` so offline previews, `TtfMetadataParser`, and package exports work immediately:

- `fontcraft_sans_regular.ttf`
- `fontcraft_sans_bold.ttf`
- `fontcraft_serif_regular.ttf`
- `fontcraft_tech_mono.ttf`

To add your own `.ttf`, `.otf`, `COLRv1`, or `SVG OpenType` font assets:
1. Copy the file into `app/src/main/assets/fonts/` (e.g., `amiri_regular.ttf`).
2. Add or update its entry in `FontLocalCatalog.kt` setting `assetFileName = "fonts/amiri_regular.ttf"`.
3. Users can also import any `.ttf`/`.otf` at runtime using the **Import TTF** chip in the **Explore** tab.

---

## Integrating Google Fonts Developer API v1

1. Enable **Google Fonts Developer API** in Google Cloud Console and generate an API key.
2. Add your key to `<project-root>/local.properties` (never commit secrets):
   ```properties
   GOOGLE_FONTS_API_KEY=AIzaYourKeyHere
   ```
3. Rebuild the app — `BuildConfig.GOOGLE_FONTS_API_KEY` is injected automatically by `app/build.gradle.kts`.
4. Tap **Sync API** inside the **Explore** screen to fetch live fonts (with automatic Arabic/Latin subset detection and weight parsing).

When no API key is provided, FontCraft OS runs smoothly offline with its curated catalog and bundled assets.

---

## Signing Samsung One UI 9.5 FlipFont APKs

`FontPackageBuilder` constructs a FlipFont package (`com.monotype.android.font.<slug>`) containing `assets/fonts/<slug>.ttf`, `assets/xml/<slug>.xml`, `AndroidManifest.xml`, and `assets/fontcraft_style.json`.

For production sideloading on **Samsung One UI 9.5+**:
- Android requires **binary AXML** inside `AndroidManifest.xml` and **APK Signature Scheme v2/v3**.
- In production, keep a precompiled minimal template APK (binary manifest + `resources.arsc`), replace `assets/fonts/<slug>.ttf` and `assets/xml/<slug>.xml`, then sign using `com.android.apksig.ApkSigner` (or `apksigner sign --ks release.jks`).

---

## Shizuku Setup (Rootless Pixel / Stock Android)

1. Install **Shizuku** (`moe.shizuku.privileged.api`) and start it via Wireless Debugging (Android 11+) or USB ADB (Android 8–10).
2. Open **Apply** tab in FontCraft OS, select **Shizuku / ADB Overlay Engine**, build the package, and tap **Apply via Shizuku**.
3. Approve the one-time Shizuku Binder permission dialog.

---

## Build & Verify

```bash
gradle testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.
