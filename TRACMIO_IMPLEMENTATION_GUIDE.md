# TRACMIO NATIVE ANDROID IMPLEMENTATION GUIDE

**Application Identity:** `com.tracmio.app` · `versionCode = 31` · `versionName = "16.13"` · `minSdk = 26` · `targetSdk = 35` · Kotlin + Jetpack Compose (Material 3)

---

## 1. Architecture Overview

Tracmio is a 100% offline-first native Android personal finance application combining **Aurora Teal & Apple Liquid Glass** visual customization with a single authoritative **Room v10 + SQLCipher** encrypted financial engine. Zero `WebView` or browser/JS financial engines exist in production code.

```text
MainActivity + NativeHostCallbacksImpl (Photo Picker · Camera · SAF · Biometrics · Print/Export)
  └── NativeTracmioApp (Safe-Inset Shell · TopBar · Floating 5-Slot Dock · Navigation)
        ├── AppLock Gate (4/6-digit PIN · BiometricPrompt · Recovery Key)
        ├── Clean Onboarding Overlay (Zero fake records · Opt-in Cash/Bank starter wallets)
        ├── Primary Tabs (Home Dashboard · Accounts · + Transaction Modal · Ledger · More Hub)
        ├── Studios (Themes Studio · 48-Icon Studio · Money Typography · Personal Photo · Custom Themes)
        └── 24 Tools, Reports, X-Ray, Money Story, Spending DNA, Calendar, Time Machine, Settings
              │
              ▼
      NativeTracmioViewModel (StateFlow + Coroutines)
        ├── FinanceRepository ──▶ TracmioDatabase (Room v10 · 19 Entities · SQLCipher · Keystore)
        ├── PreferencesAndThemeStore (SharedPreferences · 15 Themes · Studios · Dashboard Layout)
        └── NativeBackupService (v2 JSON & PBKDF2-HMAC-SHA256 + AES-256-GCM Encrypted Backups)
```

---

## 2. Database, Monetary Precision & Migration Rules

- **Database (`TracmioDatabase.kt`)**: Room `version = 10`, `exportSchema = true`, **19 `@Entity` tables** (`AccountEntity`, `TransactionEntity`, `BudgetEntity`, `GoalEntity`, `GoalContributionEntity`, `LoanEntity`, `LoanPaymentEntity`, `PersonEntity`, `CategoryEntity`, `CustomTrackerEntity`, `CustomTrackerEntryEntity`, `TrackerFolderEntity`, `SubscriptionEntity`, `AcademicEventEntity`, `ReminderItemEntity`, `KhataEntryEntity`, `WishlistCooldownEntity`, `CashbackRewardEntity`, `PricePerUseEntity`).
- **Deterministic Migrations**: `MIGRATION_1_2` through `MIGRATION_9_10` preserve all existing user accounts, balances, transactions, attachments, and preferences. `fallbackToDestructiveMigration` is **never** used.
- **Passphrase Security**: Encrypted via `net.zetetic:sqlcipher-android:4.6.1` with key storage in `EncryptedSharedPreferences` backed by Android Keystore (`MasterKey`) and fail-closed startup error recovery UI (`VaultSecurityException`).
- **Monetary Precision (`MoneyPaise.kt`)**: All financial calculations use exact `BigDecimal` conversions to `Long` paise (`balancePaise`, `amountPaise`).
- **Clean Onboarding Rule**: `NativeTracmioViewModel.initializeVault()` and `resetAllVaultData()` **never** auto-seed fake or starter accounts (`"Cash Wallet"`, `"Primary Bank"`). Fresh installs enter an empty vault unless the user explicitly selects optional starter wallets in `OnboardingDialog`, while existing non-empty user vaults remain untouched across upgrades.

---

## 3. Prototype-Parity Visual & Studio Systems

| Subsystem | Source Files | Verified Implementation |
|---|---|---|
| **15 Theme Presets** | `Theme.kt` (`ThemePresets.ALL_THEMES`) | **11 Tracmio Original** (`dark`, `tracmio`, `obsidian`, `sapphire`, `light`, `ruby`, `emerald`, `amethyst`, `titanium`, `ocean`, `custom`) + **4 Apple Liquid Glass** (`apple_frost`, `apple_obsidian`, `apple_aurora`, `apple_rose`). |
| **Saved Custom Themes** | `StudioModels.kt`, `CustomizationStudios.kt`, `NativeTracmioViewModel.kt` | 4 starter templates (`SavedCustomThemeTemplates.STARTERS`), 9-token color/glass/border editor, duplicate, delete, JSON export/import, and `resolveEffectivePalette(settings)`. |
| **48-Icon Glass System & Studio** | `TracmioIconBadge.kt`, `CustomizationStudios.kt`, `res/drawable-nodpi/ic_tracmio_*.png` | **52** PNG drawables (`48` domain/tool icons + `4` navigation dock drawables), searchable/filterable 4-column `IconStudioScreen`, frame styles (`glass`, `neon`, `minimal`), scale (`80..120%`), glow (`0..150%`). |
| **Money Typography Studio** | `StudioModels.kt`, `CustomizationStudios.kt`, `LiquidGlassComponents.kt`, `res/font/*.ttf` | 5 presets (`default`, `emerald_glass`, `royal_gold`, `ocean_cyan`, `high_contrast`), local fonts (`Space Grotesk`, `Plus Jakarta Sans`, `Inter`, `Nunito`, `JetBrains Mono`), 700/800 weight, scale (`90..115%`), letter spacing, `solid`/`gradient`/`glass_glow` treatments, and 5 role hex overrides (`NET_WORTH`, `INCOME`, `EXPENSE`, `SAVINGS`, `BALANCE`). |
| **Personal Photo Studio** | `NativeHostCallbacksImpl.kt`, `CustomizationStudios.kt`, `TracmioIconBadge.kt` | Zero-permission `ActivityResultContracts.PickVisualMedia` copying image to private `filesDir/personal_photo/`, zoom (`100..220%`), pan X/Y, circle/squircle/rounded shapes, soft/balanced/deep overlay, and TopBar/Welcome/Net-Worth placements. |
| **Selective Liquid Glass & Optics** | `StudioModels.kt`, `Theme.kt`, `ToolsAndSettingsScreens.kt` | Selective toggles (`enabled`, `icons`, `dashboardCards`, `transactionCards`, `navigation`, `surfaces`, `blurPx`, `tintOpacity`), Card Geometry (`cardSize`, `cardShape`, `cardRadiusPx`, `cardBorderWidthPx`, `cardBorderOpacity`), UI Scale Level `3.0..7.0` (`0.82f..1.18f` + `5.5` preset + reset), and Tilt Parallax (`0..150%`). |
| **Backup v2 Studio Round-Trip** | `PreferencesAndThemeStore.kt`, `NativeBackupService.kt`, `NativeTracmioViewModel.kt` | Serializes and restores all 15 studio fields (`activeCustomThemeId`, `customThemes`, `moneyStyle`, `personalPhoto`, `iconScalePct`, `iconFrameStyle`, `iconGlowPct`, `cardSize/Shape/Radius/BorderWidth/BorderOpacity`, `uiScaleLevel`, `parallaxIntensity`, `liquidGlass`), embeds valid `personalPhoto.localPath` into `attachments`, and sanitizes restored paths against `appContext.filesDir.canonicalPath`. |

---

## 4. Permissions & Zero-Network Security

- **Declared in `AndroidManifest.xml`**:
  - `POST_NOTIFICATIONS` (optional local daily/backup reminders)
  - `CAMERA` (`android:required="false"`, optional receipt & wallpaper capture)
  - `RECEIVE_BOOT_COMPLETED` (local `AlarmManager` reminder rescheduling)
- **Strictly Omitted**: Zero `INTERNET`, `ACCESS_NETWORK_STATE`, `READ_MEDIA_IMAGES`, `READ_EXTERNAL_STORAGE`, or `READ_SMS` permissions. Media selection uses Android Photo Picker (`PickVisualMedia`) and Storage Access Framework (`CreateDocument` / `OpenDocument`).

---

## 5. Build, Verification & Environment Boundaries

### Executed Verification Commands (Verified Passing)
- `./gradlew :app:testDebugUnitTest --no-daemon` → **`BUILD SUCCESSFUL`** (10 test suites, **87 tests passed**, 0 failed, 0 errors, 0 skipped, including 9 tests in `TracmioPrototypeParityTest` and `PreferencesAndThemeStorePersistenceTest`).
- `compile_applet` → **Build succeeded**.
- `./gradlew :app:assembleDebug :app:compileReleaseKotlin --no-daemon` → **`BUILD SUCCESSFUL`**; produced `app/build/outputs/apk/debug/Tracmio-16.13.apk` (`45,908,914` bytes, SHA-256: `377d0c7ec6e637b9c44458465e5a206ba81233e26f39adf3ebf54faadc0e7da5`).

### Manual Device / Handoff Steps Outside Container
1. **Emulator / Physical Device QA**: This container has no Android Emulator or ADB runtime. Install `Tracmio-16.13.apk` on a physical Android device or Android Studio emulator to visually verify `BiometricPrompt`, hardware `Camera`, OS `Photo Picker`, `AlarmManager` exact alarms, PDF print preview, and live Tilt sensor feel.
2. **External Encrypted Historical Archive (AEAD AES-256-GCM)**: Historical prototype HTMLs, screenshots, and planning PDFs/MDs remain preserved intact in `/recovered/`, `/public/assets/aistudio/`, and workspace root docs because no persistent external host directory or user-supplied archive passphrase exists inside this ephemeral container. After exporting the workspace, archive unique historical assets outside the app/repo using a verified AEAD AES-256-GCM workflow (OpenJDK `javax.crypto` PBKDF2WithHmacSHA256 + `AES/GCM/NoPadding` with a fresh 12-byte nonce, or OpenSSL 3.0 `EVP_aes_256_gcm` API—**never** `openssl enc`, which does not support GCM), verify clean extraction + `ARCHIVE_MANIFEST.sha256` parity, store your passphrase externally, and remove confirmed byte-identical duplicates (`Tracmio___Finance___Expenses_Tracker__2__6a3e0e55.html`, `Tracmio___Personal_Finance___Budget_Tracker___v1.00__6__2d08f923.html`).
3. **Controlled GitHub Integration**: Local `.git` metadata is absent in the imported container. Sync verified source changes onto a reviewable feature branch of `devilcharan1613/Tracmio` (keeping `debug.keystore`, secrets, and personal databases excluded).
