# Tracmio: Complete Prototype-to-Native Application Integration Plan

Transforms the native Android Tracmio application into full visual, interactive, and customization parity with the supplied standalone HTML prototype while preserving the authoritative Room + SQLCipher offline financial engine, atomic integer-paise accounting, encrypted backups, and zero-network privacy guarantees.

## User Review & Critical Decisions

> [!IMPORTANT]
> All Phase 1 user clarifications are locked in as highest-precedence requirements and reconciled with the existing native financial engine and workspace constraints.

- **Confirmed Decision 1 — Full Prototype Visual & Studio Parity**: Implement all **15 color themes** (11 Tracmio Original + 4 Apple Liquid Glass presets: Liquid Frost, Midnight Liquid, Spatial Aurora, Titanium Rose), **Saved Custom Themes** (create, duplicate, delete, import/export JSON), **Personal Photo Customization** (avatar and Net Worth hero card accent with zoom/position/shape/overlay), **Money Typography & Display Styles** (font family, weight, size scale, letter spacing, solid/gradient/glow treatment, per-role semantic colors), **48-Icon Neon Glass System** with dedicated **Icon Studio** (scale, frame style, glow intensity), **Liquid Glass Fine-Grain Toggles**, and **Card Geometry & Motion Optics** (`ui1`–`ui10`, `anim1`–`anim10`, card shape/radius/border, 3.0–7.0 UI scale, tilt parallax).
- **Confirmed Decision 2 — Native Android Deliverable**: The final product is the native Android Tracmio application in the existing `devilcharan1613/Tracmio` repository. The supplied standalone HTML file is the visual and interaction reference, not the production Android runtime. Rebuild its approved screens and interactions natively in Kotlin/Jetpack Compose, connected to the existing financial engine. Do not substitute a WebView or a second HTML/localStorage ledger for the native app.
- **Confirmed Decision 3 — Encrypted Historical Archive & Duplicate Cleanup**: Preserve unique historical HTML prototypes, screenshots, developer guides, and superseded specifications in a separately encrypted archive outside the Android app source and APK bundle. Use a user-approved archive password or key-management method; never invent, silently generate, or commit the password/key. Verify decryption and extraction integrity before removing any original. Remove only confirmed byte-identical duplicates and files proven unnecessary. Keep the archive recoverable and document its location and recovery procedure without putting secrets in the repository.
- **Confirmed Decision 4 — Preserve Existing Financial Data**: Preserve every existing user's financial records, account balances, transaction history, attachments, and preferences. Remove automatic demo/sample-data seeding only for genuinely fresh installations. Never clear, reset, migrate destructively, or overwrite an existing user's database as a way to obtain a clean onboarding experience. If demo records are found in an existing database, identify them and request an explicit, backed-up, user-approved cleanup process rather than deleting them automatically.
- **Confirmed Decision 5 — Native Repository Workflow**: Implement native application changes in the existing Tracmio repository. Keep the supplied standalone HTML prototype as a local/reference input unless the user explicitly approves committing it. Do not push the standalone HTML app as a separate product. Use a feature branch and reviewable changes when a Git working copy and credentials are available; never push directly to `main` or publish a release without approval. If the execution workspace has no `.git` directory or GitHub write access, do not claim that a branch, commit, or push occurred. Produce a reviewable patch/change set and document the exact handoff steps instead.
- **Architecture & VCS Note**: The implementation agent must inspect whether its workspace has a local `.git` repository and authorized GitHub access before selecting a workflow. Maintain incremental milestones in `TRACMIO_IMPLEMENTATION_GUIDE.md` regardless of the available VCS capability.

---

## 1. Overview & Core Concept

- **What It Does**: Unifies the expressive **Aurora Teal Liquid Glass** interface of the Tracmio HTML prototype with the production **native Kotlin & Jetpack Compose** offline financial engine (`com.tracmio.app`). Users manage multi-account balances (Bank, Cash, Savings, Credit Cards, Wallets), log 5 transaction types (`Expense`, `Income`, `Transfer`, `Borrow`, `Lend`), track budgets/goals/loans/subscriptions/Khata, inspect visual intelligence reports, customize every visual surface via the Liquid Glass & Icon Studios, and protect everything with SQLCipher, App Lock, and AES-256-GCM backups.
- **Target Audience / Persona**: Privacy-conscious personal finance users who want fast, tactile, offline-first daily expense logging, credit card and cash reconciliation, informal lending/Khata tracking, and deep aesthetic personalization without cloud accounts or network permissions.
- **Key Value**: Eliminates split functionality or simplified Material fallbacks—prototype screens and interactions are recreated natively against one authoritative encrypted Room database. Target smooth rendering (including 60/120 Hz devices where supported), but measure performance on representative devices and do not promise a fixed frame rate without profiling.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **First Launch & Security Gate**:
   - If App Lock is enabled, the frosted PIN/Biometric overlay gates access with escalating lockout and recovery key support before any financial figure renders.
   - On a clean first install, the animated **Welcome Splash Overlay** introduces the floating 3D emerald badge, sonar pulse rings, shimmer wordmark (`Trac`mio with leaf-accented `ı`), quick value highlights, name input, currency picker (`₹`, `$`, `€`, `£`, `AED`, `¥`, or custom), and optional first-wallet starter prompt—never injecting fake balances or sample transactions.
2. **Primary 5-Slot Navigation Shell**:
   - Enclosed in a safe-area-aware cyan-rimmed glass shell with a fixed greeting TopBar (3D brand badge or optional personal avatar, dynamic greeting, Privacy Eye with single-tap mask & triple-tap Stealth Mode, Reminders bell, and `+ Add` pill) and a floating 5-slot glass bottom dock (`Home`, `Accounts`, elevated glowing center `+` FAB, `Transactions`, `More`).
   - Scroll-responsive dock visibility hides smoothly on downward scroll and restores on upward scroll or IME dismissal.
3. **Home Dashboard & Live Customization**:
   - Follows the prototype's visual hierarchy: **Net Worth Hero Card** (Aurora wave backdrop, optional subtle personal photo overlay, Income/Expense/Savings pills) → **Monthly Spending Donut & Cash Flow 3D Columns** → **Monthly Pace Meter & Safe-to-Spend Today** → **Quick Stats 2×2** → **Quick Actions 6-Tile Neon Grid** → **Recent Transactions** → **1-Tap Quick Spend Chips** → **Accounts Strip** → **Offline SMS/UPI Quick-Log**.
   - **Customize Dashboard** sheet allows toggling visibility, reordering cards, switching density (`Compact` / `Standard` / `Expanded`), jumping to Money Typography, and resetting defaults.
4. **Accounts, Ledger, Planning & Tools Hub**:
   - **Accounts**: Bank, Cash, Savings, Credit Card (>30% utilization warnings, billing/due day badges), Allocations & Auto-Split %, 1-tap ATM/Transfer shortcuts, Balance Reconciliation, 3-Step Cash Counter (notes + coins), Account Details & History sheet with Delete Confirmation, and per-account statement export.
   - **Transactions**: Full-featured ledger with inline search, active-filter count badge, removable filter chips, sort selector (Newest/Oldest/Highest/Lowest), multi-criteria filter sheet (Type, Account, Category, Subcategory, Payment Method, Date presets & custom range, Min/Max amount, Hashtags), digital Receipt Modal (top-left delete, edit, `↻ Repeat`, Print PDF), and **Export Bottom Sheet** (XLSX/PDF/CSV with live preview + Save/Share/Open via `FileProvider`).
   - **More & Tools Hub**: Single unified **Tools Hub** launcher (24 categorized tools with search and `⇄ Organize` pin mode), 4 core workflow cards (`Planning & Budgets`, `People & Khata`, `3-Step Cash Counter`, `App Guide`), and dedicated **Settings** screen.
5. **Personalization Studios (`Themes`, `Custom Themes`, `Icon Studio`, `Money Typography`, `Personal Photo`)**:
   - **Themes & Liquid Glass Studio**: Live interactive preview card, **15 preset themes** grouped into *Tracmio Original (11)* and *Apple Liquid Glass (4)*, **Saved Custom Themes** manager (name, mode, primary/secondary/bg/surface/border/text hex + glass/border opacity + duplicate/apply/delete/JSON share), **10 Glass UI styles (`ui1`–`ui10`)**, **10 Screen Animations (`anim1`–`anim10`)**, **10 Mesh Wallpapers** + local photo/camera picker (zero-permission Android Photo Picker), **Apple Liquid Glass selective toggles** (Icons, Dashboard Cards, Transaction Cards, Navigation, Surfaces, Blur & Tint), **Card Geometry** (size, shape, radius, border width/opacity), **UI Scale (3.0–7.0)**, and **Tilt Parallax**.
   - **Icon Studio**: Live showcase of all **48+ Neon Glass icons** extracted from the prototype as native Android drawable assets, with global **Icon Scale %**, **Frame Style** (`Glass`, `Minimal`, `Outline`, `Pill`), and **Aurora Glow %** controls applied consistently across navigation, quick actions, tools, and headers.
   - **Money Typography & Colors**: Presets (`Tracmio Adaptive`, `Emerald Glass`, `Royal Gold`, `Ocean Cyan`, `High Contrast`) plus custom font family (`Display` / `Editorial` / `Mono`), weight, size scale, letter spacing, treatment (`Solid`, `Gradient`, `Glass Glow`), and per-role colors (Income, Expense, Savings, Balance, Net Worth).

### Visual Identity & Theme

- **Aesthetic Direction**: Bioluminescent **Aurora Teal Liquid Glass** paired with Apple-inspired frosted spatial glass presets—translucent layered surfaces, top specular rim highlights, radial mesh aurora backdrops, and 3D glass icon badges.
- **Color Tokens (`Theme.kt` / `MaterialTheme.colorScheme`)**: All 15 theme palettes + dynamic `CustomTheme` overrides map cleanly to semantic `primary`, `secondary`, `tertiary`, `background`, `surface`, `surfaceElevated`, `surfaceBorder`, `textPrimary`, `textSecondary`, `meshGlow1`, `meshGlow2`, and light/dark `isLight` contrast guards.
- **Typography & Bundled Fonts**: Local `.ttf` font assets (`Space Grotesk`, `Plus Jakarta Sans`, `Inter`, `Nunito`, `JetBrains Mono`) bundled in `res/font/` and applied dynamically across headings, body copy, and tabular numerals (`fontFeatureSettings = "tnum"`), driven by the user's selected **Money Display Style** and **UI Scale**.
- **Interactive Feedback & Motion**: Tactile press-scale springs (`0.96f`), staggered card/row entrances, animated currency count-ups, smooth `AnimatedContent` transitions (`anim1`–`anim10`), and full **Reduced Motion** compliance (disabling infinite loops, parallax, and heavy transitions when OS animator scale is zero).

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Pre-bundled 48+ Neon Glass PNG Icons vs. Pure Vector Icons**
  - *Chosen Approach*: Extract the exact 52 PNG icon assets embedded inside the HTML prototype into Android `res/drawable-nodpi/` resources and wrap them in a unified `TracmioIconBadge` composable that honors Icon Studio's scale, frame style, and glow settings, with vector fallbacks where appropriate.
  - *Why*: Guarantees pixel-accurate visual parity with the prototype's custom 3D glass icon artwork without runtime WebView rendering or emoji substitution.
  - *Alternatives Considered*: Re-authoring all 48 icons as Compose `Canvas` vectors—rejected because subtle glass bevels, specular gradients, and inner reflections in the prototype artwork would lose fidelity.
- **Decision 2 — Extending `PreferencesAndThemeStore` & Encrypted Backup Payload vs. Breaking Room Schema**
  - *Chosen Approach*: Persist new visual/studio preferences (`moneyStyle`, `personalPhoto` local file path + crop/zoom/placement metadata, `iconScalePct`, `iconFrameStyle`, `iconGlowPct`, `cardShape/Size/Radius/Border`, `liquidGlass` flags, `customThemes` list, and `dashboardCards` alignment) in `PreferencesAndThemeStore` AND include them in `NativeBackupService` v2 JSON preferences, keeping Room v10 (`19` tables) schema-compatible unless a relational gap genuinely requires a migration.
  - *Why*: Zero risk to existing user SQLCipher vaults and migrations (`MIGRATION_1_2`..`9_10`), while ensuring full theme/studio state survives app restarts and encrypted backup restoration.
  - *Alternatives Considered*: Adding extra Room tables for theme JSON—unnecessary overhead since theme presets and design slots are compact preference structures.
- **Decision 5 — Minimal-Permission Media Selection**
  - *Chosen Approach*: Use Android Photo Picker (`PickVisualMedia`) for gallery photo and wallpaper selection, storing validated copies in app-private storage. If a camera feature is present, explicitly document and test its capture mechanism and permission needs.
  - *Why*: Avoid broad media-library permissions when the system picker is sufficient.
  - *Alternatives Considered*: Broad MediaStore access—avoid unless a verified product requirement needs it.
- **Decision 6 — Offline-First, No Unnecessary Network Access**
  - *Chosen Approach*: Inspect the actual manifest and dependencies. Preserve the no-network-permission posture if the existing app and all required features support it. Do not add `INTERNET` or `ACCESS_NETWORK_STATE` without an explicit, approved requirement. Keep core financial calculations, exports, charts, and backups local.
  - *Why*: Matches Tracmio's offline-vault privacy promise.
  - *Important qualification*: SMS reading, notifications, biometrics, camera capture, and scheduled reminders have separate Android permission/role/API requirements. Document and request only what is necessary. Do not describe the whole app as "zero permission" if any feature needs a runtime permission or special access.

---

## 4. Technical Architecture & Data Strategy

### Architecture & Component Diagram

```text
┌────────────────────────────────────────────────────────────────────────────┐
│                        MainActivity & Host Bridges                         │
│  (Edge-to-Edge · Photo Picker · Camera · SAF Export/Import · Biometrics)   │
└────────────────────────────────────┬───────────────────────────────────────┘
                                     │
┌────────────────────────────────────▼───────────────────────────────────────┐
│                   NativeTracmioApp Shell (Compose + M3)                    │
│  ┌──────────────┐  ┌───────────────────┐  ┌─────────────────────────────┐  │
│  │ AppLock Gate │  │  Welcome Overlay  │  │ Safe-Inset Cyan Glass Shell │  │
│  │ PIN/Bio/Key  │  │  (Zero Fake Data) │  │ TopBar + 5-Slot Glass Dock  │  │
│  └──────────────┘  └───────────────────┘  └──────────────┬──────────────┘  │
│                                                          │                 │
│  ┌───────────────────────────────────────────────────────▼──────────────┐  │
│  │                    Screen & Modal Destinations                       │  │
│  │  • Home (Customizable 9-Card Grid + Aurora Wave + Monthly Pace)      │  │
│  │  • Accounts (Details Sheet, CC Cycle, Reconcile, 3-Step Cash Count)  │  │
│  │  • Transactions (Multi-Filter, Sort, Receipt Modal, Export Sheet)    │  │
│  │  • More / Tools Hub (24 Tools, Pin/Organize, Guide, Settings)        │  │
│  │  • Studios (15 Themes, Saved Designs, Icon Studio, Money Typography) │  │
│  │  • Planning, People/Khata, Reports/X-Ray/DNA/Calendar, Time Machine  │  │
│  └───────────────────────────────────────────────────────┬──────────────┘  │
└──────────────────────────────────────────────────────────┼─────────────────┘
                                                           │ StateFlow / Events
┌──────────────────────────────────────────────────────────▼─────────────────┐
│                       NativeTracmioViewModel                               │
│  (Combines Room Flows + Studio Settings + Calculators + Undo/Backup)       │
└──────────────┬───────────────────────────────────────┬─────────────────────┘
               │                                       │
┌──────────────▼─────────────────┐     ┌───────────────▼─────────────────────┐
│       FinanceRepository        │     │     PreferencesAndThemeStore        │
│ (Atomic Room Txns + MoneyPaise)│     │ (15 Themes, Custom Designs, Photo,  │
└──────────────┬─────────────────┘     │  MoneyStyle, Icon Studio, Glass UI) │
               │                       └─────────────────────────────────────┘
┌──────────────▼─────────────────────────────────────────────────────────────┐
│        TracmioDatabase (Room v10 · 19 Entities · SQLCipher + Keystore)     │
│  Accounts · Transactions · Categories · Budgets · Goals · Loans · People   │
│  Trackers · Subscriptions · Reminders · Khata · Wishlist · Cashback · PPU  │
└────────────────────────────────────────────────────────────────────────────┘
```

### Data Model & State

- **Authoritative Financial Ledger (Room v10 + SQLCipher)**:
  - Preserve the verified existing entities and `MoneyPaise` representation. Use integer paise (`Long`) as the authoritative amount for INR calculations wherever the existing model supports it; do not use floating-point rupees as the source of truth. Convert to decimal/display values only at validated input/output boundaries. Verify the actual entity/table count and schema version in source before relying on the currently documented Room v10 / 19-entity figures.
  - **Clean Startup Behavior**: Remove automatic demo/fake record seeding for new installations only. Existing installations and restored databases must retain all existing records and balances. Do not run a destructive database reset or delete records during onboarding or upgrades.
- **Extended Visual & Studio State (`LiquidGlassSettings` + `PreferencesAndThemeStore`)**:
  - **Themes & Saved Designs**: `themePreset` supports all 15 built-in IDs + `"custom"`, paired with `activeCustomThemeId` and `customThemes: List<CustomThemeDesign>` (name, light/dark mode, primary, secondary, background, surface, border, text colors, glass/border opacity).
  - **Liquid Glass & Card Optics**: `liquidGlassConfig` (enabled, icons, dashboardCards, transactionCards, navigation, surfaces, blurPx, tintOpacity), `cardSize`, `cardShape` (`squircle`/`rounded`/`sharp`/`pill`), `cardRadiusPx`, `cardBorderWidthPx`, `cardBorderOpacity`, and `parallaxIntensity`. The prototype's UI scale values (3.0–7.0) must first be inspected to determine their actual unit and mapping. Do not interpret them as 300–700% zoom. Define a safe, accessible mapping with a sensible default, bounds, live preview, reset, and overflow testing.
  - **Icon Studio**: `iconScalePct` (75–130), `iconFrameStyle` (`glass`/`minimal`/`outline`/`pill`), `iconGlowPct` (0–150).
  - **Money Display Style (`MoneyDisplayStyle`)**: `preset`, `fontFamily`, `fontWeight`, `sizeScalePct`, `letterSpacing`, `treatment` (`solid`/`gradient`/`glass_glow`), and optional overrides for `incomeColor`, `expenseColor`, `savingsColor`, `balanceColor`, `netWorthColor`.
  - **Personal Photo (`PersonalPhotoConfig`)**: `localPath`, `zoomPct`, `posX`, `posY`, `shape`, `overlayStrength`, `showInProfile`, `showInWelcome`, `showInNetWorthCard`. Prefer Android Photo Picker for gallery selection. If direct camera capture is required, inspect the chosen capture mechanism and request only the minimum necessary permission; do not claim all media operations are permission-free without verifying the implementation.
  - **Dashboard Card Order Alignment**: Update `DEFAULT_DASHBOARD_CARDS` and card rendering so `TOTAL_BALANCE` (Net Worth Hero), `SPENDING_CASHFLOW` (Neon Donut + 3D Columns), `PACE_SAFE_ROW` / `MONTHLY_PACE` + `SAFE_TO_SPEND`, `QUICK_STATS`, `QUICK_ACTIONS` (Neon 6-tile), `RECENT_TRANSACTIONS`, `QUICK_SPEND_CHIPS`, `ACCOUNTS_STRIP`, and `SMS_QUICK_LOG` match the HTML prototype layout and remain fully customizable.

### Interactive Component & State Mapping

- **Dashboard**: Card visibility toggles and reordering immediately persist via `PreferencesAndThemeStore` and recompose `Home`; tapping `Net Worth` / `Borrowed` / `Lent` / `Transactions` tiles navigates directly to `financial_xray`, `loans`, `people`, and `transactions`; `Quick Spend` chips log real atomic transactions via `FinanceRepository`.
- **Add/Edit Transaction & Categories**: `AddEditTransactionSheet` supports all 5 types, inline expression calculator (`FinancialCalculator`), inline `+ Wallet`, `+ Category` / Manage Categories (`CategoryEntity` in Room), Subcategory presets, Hashtag chips, Cash+UPI split, Tracker assignment, Camera/Photo Picker receipt capture, and Warranty date—propagating instantaneously across Home, Accounts, Reports, Budgets, Calendar, and Trackers.
- **Themes, Saved Designs, Icon Studio & Photo Editor**: Every slider, color hex editor, theme chip, card geometry selector, and saved design action updates `settingsFlow` reactively, previews live in the Studio card, persists across restarts, and exports/imports cleanly inside `NativeBackupService` v2 JSON (including encrypted `.tracmio.json` backups).
- **Backup, Restore & Verification**: Test plain JSON & AES-256-GCM encrypted backup/restore (valid password, wrong password rejection, corrupted/truncated file rejection, Safe Merge vs Clean Replace, duplicate `stableUid` prevention, attachment restoration) plus Robolectric UI/navigation tests and financial regression tests.
- **Historical File Archival & Cleanup**:
  1. Inventory non-production HTML, PDF, Markdown, screenshots, APKs, and generated files; classify active source, required assets, unique history, duplicates, and disposable artifacts.
  2. Identify byte-identical duplicates using hashes and inspect references before classifying anything as obsolete. Similar filenames or old version numbers are not sufficient evidence for deletion.
  3. Prepare the archive manifest and proposed removal list for review. Keep signing credentials, keystore files, passwords, encryption keys, personal information, and financial databases out of the historical archive unless the user explicitly requests a separate secure data-export process.
  4. Create a strong authenticated encrypted archive (AES-256-based authenticated encryption, such as AES-256-GCM) outside the Android app source and APK bundle, preferably outside the repository. Use a user-approved password or key-management method. Never use an undisclosed ephemeral password, display a secret in logs, or store the key/password in the repository.
  5. Verify archive integrity by decrypting and extracting to a temporary location, then compare the extracted file manifest and hashes with the originals. Record the archive location, algorithm/tool, recovery steps, and verification result without recording secrets.
  6. Only after successful verification and approval, remove confirmed duplicates/obsolete files. Preserve all unique historical material and all existing user financial data. Never place the archive in `app/src/main/assets`, `res/`, or any APK-bundled location.


---

## 5. Confirmed User Decisions, Blockers & Implementation Gates

### 5.1 Locked User Decisions

These decisions override any conflicting default or earlier assumption in this plan:

1. **Deliverable: Native Android application.** The final deliverable is the existing Tracmio Android app, implemented natively in Kotlin/Jetpack Compose. The standalone HTML prototype is a visual and interaction reference, not a separate production deliverable and not a WebView replacement.
2. **Historical files: Encrypted archive.** Preserve unique historical files in a separately encrypted, recoverable archive outside the app source and APK. Verify decryption and extraction before removing approved duplicates or obsolete files.
3. **Financial data: Preserve.** Preserve all existing user accounts, balances, transactions, attachments, preferences, and other financial records. Remove demo-data seeding only for fresh installs. Never clear an existing database automatically.
4. **Repository work: Native code only.** Native implementation belongs in the existing Tracmio repository. Do not commit or push the standalone HTML prototype as a separate application unless the user explicitly authorizes it. Do not push directly to `main`, create a public release, or expose signing secrets.

### 5.2 Blockers That Must Be Resolved During Initial Inspection

The following are not confirmed facts yet. The implementation agent must verify them before relying on them:

- **Git working-copy availability:** The earlier plan states that the workspace may not contain `.git`. Check the actual workspace. If Git metadata or authorized GitHub write access is unavailable, stop short of claiming a branch/commit/push; produce a patch or clearly documented handoff instead.
- **Current repository baseline:** Fetch or inspect the current default branch, HEAD, open PRs, and overlapping changes. The previously observed commit is only a historical baseline and must not be assumed current.
- **Prototype inventory:** Inspect the supplied HTML and enumerate actual screens, controls, themes, icon assets, animation presets, and workflows. Verify the claimed 15 themes, 48+ icons/52 PNGs, 24 tools, 10 glass styles, 10 animations, and 10 wallpapers. Do not implement or report counts solely because this plan mentions them.
- **Database facts:** Verify Room schema version, entity/table count, migration chain, SQLCipher setup, `MoneyPaise` representation, and whether all listed feature entities actually exist. Do not assume Room v10 / 19 tables remain current.
- **Data provenance:** Determine whether any existing seeded/demo records are present and how they are distinguished from real user records. Never infer that a record is fake from its amount, date, or appearance. Preserve uncertain records.
- **Archive credentials and destination:** Obtain user-approved password/key handling and confirm a destination outside the APK. Do not begin destructive cleanup until the archive is recoverable and the removal list is approved.
- **Permission/API inventory:** Verify actual requirements for SMS parsing, notifications, reminders, biometrics, camera, and photo selection. No-network does not mean no Android permissions.
- **Backup compatibility:** Verify the current backup format/version, encryption parameters, attachment handling, and restore behavior before extending the payload. A version label such as "v2" must be confirmed in source.
- **Prototype-to-native mapping:** Identify which prototype controls have no native equivalent, which native features are absent from the prototype, and which current PRs overlap. Resolve ownership and dependencies before implementing duplicate screens or repositories.

### 5.3 Mandatory Pre-Implementation Gate

Before modifying application source or deleting files, deliver an inspection report containing:

- Verified repository branch/HEAD and VCS access status.
- Source architecture and module map.
- Database schema/migration inventory.
- Existing-data preservation strategy.
- Screen-by-screen HTML-to-Compose mapping.
- Feature inventory with `implemented`, `partial`, `missing`, `not applicable`, and `needs verification` statuses.
- Open PR overlap/dependency assessment.
- Asset/theme/icon counts verified against source.
- Permission and offline capability matrix.
- Archive inventory, proposed destination, encryption/recovery approach, and removal candidates.
- Build/test commands available in the workspace.

Do not start destructive cleanup or broad refactoring before this gate is reviewed.

### 5.4 Data Preservation and Fresh-Install Rules

- Fresh installations must not be populated with fake balances, transactions, budgets, or people records.
- Existing installations must retain their database and all user-created records.
- Database migrations must be additive or demonstrably data-preserving; test migrations using representative pre-upgrade databases.
- Back up user data before any operation that could modify or replace it.
- Never use `fallbackToDestructiveMigration`, database deletion, app-data clearing, or equivalent destructive shortcuts as a migration strategy.
- If sample/demo records cannot be distinguished reliably from user records, preserve them and report the ambiguity.
- Clean onboarding must be achieved through empty-state UI and first-run setup, not by wiping stored data.

### 5.5 Archive and Cleanup Acceptance

- A file inventory and removal proposal exist.
- The user-approved archive password/key is not committed, logged, or bundled in the app.
- Archive encryption and integrity checks succeed.
- Decryption and extraction succeed in a clean temporary directory.
- Extracted files match the source manifest and hashes.
- Existing financial databases and signing credentials are excluded from historical cleanup.
- Only approved, verified duplicates/obsolete files are removed.
- The app builds without relying on archived files.

### 5.6 Implementation Status Reporting

For every feature and milestone, report one of:

- Implemented and tested.
- Implemented, testing incomplete.
- Partially implemented.
- Not implemented.
- Failed verification.
- Not applicable.

For every test, record the command/device/environment, result, and any failure. Do not claim a test passed if it was not run. Keep `TRACMIO_IMPLEMENTATION_GUIDE.md` synchronized with actual code and verified behavior after every meaningful change.

### 5.7 Final Acceptance Gates

The project is complete only when:

1. The native app visually matches the approved HTML reference across the verified screen inventory.
2. All required controls have working native behavior or a clearly documented limitation.
3. All financial screens use the single authoritative Room/SQLCipher data source.
4. Existing user data survives upgrades and migrations.
5. Financial operations are atomic and use correct integer-paise arithmetic.
6. Core workflows work offline, with all permission and online dependencies disclosed accurately.
7. Backup creation, decryption, restoration, and restored-data verification pass.
8. Themes, custom designs, icons, photos, and preferences persist and are included in supported backup/restore.
9. The historical archive is independently recoverable and approved cleanup is complete.
10. The app builds and the available automated/device tests are reported truthfully.
11. The implementation guide documents actual delivered behavior and remaining limitations.
12. No standalone HTML application has been substituted for the native Android deliverable.
