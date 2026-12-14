# Tracmio: Google AI Studio Imported-Project Implementation Plan

> **Workflow-specific revision, 14 December 2026**
>
> This plan assumes the user imported the existing Tracmio Android project into Google AI Studio. The imported project is the active working copy. This is not a greenfield rebuild and not an instruction to recreate the app from the HTML prototype.

## Google AI Studio Workflow: Authoritative Execution Rules

These rules take precedence over any older statement in this document that assumes a local `/app/applet` workspace, a missing `.git` directory, a particular filesystem layout, or a specific export mechanism.

1. **Continue the imported project in place.** Treat the project currently open in Google AI Studio as the working source of truth. Do not create a second Tracmio app, replace the project scaffold, or start a new project unless the user explicitly approves.
2. **Establish the imported baseline before editing.** Inspect the visible project tree and all relevant source/configuration files. Identify the Android application module, package/application ID, Kotlin and Compose versions, Gradle wrapper and plugins, Room/SQLCipher setup, manifest, resources, navigation, database entities/DAOs/migrations, backup code, tests, and current build state.
3. **Verify repository provenance.** Determine, using the controls and information actually available in this AI Studio workspace, whether the imported project is connected to GitHub, which repository/branch/commit it came from, whether changes are tracked, and whether there are uncommitted or AI Studio-generated changes. Record only what can be verified. Never assume the imported workspace is synchronized with the latest GitHub branch.
4. **Protect the baseline.** Before changes, record the starting commit/hash if available, or create a clearly named baseline export/backup if Git metadata is unavailable. Do not overwrite the only copy. Do not reset, force-push, rebase, merge, or switch branches without explicit approval.
5. **Work in small, reviewable milestones.** Make focused changes in the imported project. After each milestone, inspect the diff/change summary, compile the affected module where supported, run relevant tests, and report changed files and outcomes. Avoid broad rewrites and mass file replacement.
6. **Use AI Studio capabilities only when confirmed in this workspace.** Check whether this project session actually provides file editing, terminal/build commands, Android emulator, device install, GitHub synchronization, and ZIP export. Do not claim a command ran, a build passed, an APK exists, or a commit/push occurred unless the relevant capability returned evidence.
7. **Do not silently change project architecture.** Preserve the existing native Kotlin + Jetpack Compose application, application ID, Room + SQLCipher financial store, integer-paise accounting, offline-first behavior, and established navigation unless inspection proves a specific issue and the change is justified. The HTML prototype remains a visual/interaction reference, not a production runtime.
8. **No unverified path assumptions.** The old plan's `/app/tracmio_archives/...` destination and `/app/applet` workspace description are historical environment-specific values, not guaranteed AI Studio paths. First verify the actual writable/exportable location and whether it persists outside the current session. If a secure archive cannot be created and verified in the workspace, prepare a precise archive manifest and request a safe export workflow; do not pretend the archive exists.
9. **GitHub handoff is controlled.** If the imported project is connected to GitHub, inspect the target repository and branch before syncing. Prefer a feature branch or reviewable pull request. Never push directly to `main`, merge a PR, or publish a release without approval. If no Git integration is available, export the complete changed project or a patch and provide exact handoff instructions.
10. **Keep user data separate from source control.** Never commit a live Room/SQLCipher database, personal financial records, encryption keys, archive passwords, signing credentials, or keystores. Do not copy production data into test fixtures. Use synthetic test data only in isolated tests.

## Mandatory AI Studio Baseline Inspection Report

Before implementation, produce a concise, evidence-based report with these sections:

- **Import identity:** repository URL (if visible), branch, commit/hash, import date/context if visible, and sync status. Mark unavailable fields as unknown.
- **Project structure:** actual module and source paths; manifest; Gradle files; resources; tests; documentation.
- **Build environment:** available JDK/Gradle/Android SDK versions and whether AI Studio exposes a terminal/build runner. Record actual outputs, not assumptions.
- **Current app architecture:** activity/navigation, Compose screens, ViewModels, repositories, Room database version, entities/DAOs, SQLCipher configuration, backup/restore service, permissions.
- **Existing user-data protections:** migration strategy, destructive migration usage, database reset/seed behavior, transaction atomicity, backup behavior.
- **Prototype comparison:** locate the supplied HTML and assets if they were imported; map its screens/components to existing native screens. Do not assume prototype files exist at the old paths.
- **Build and test baseline:** run only commands supported by the workspace. Record exact commands and pass/fail/error output. If unavailable, state that verification must be completed after export to Android Studio.
- **Risk register:** missing source files, unresolved dependencies, import conflicts, Git sync uncertainty, build blockers, archive-storage limitations, and any mismatch between this plan and the actual imported project.

No implementation or cleanup starts until this report is complete and the user has been shown any material discrepancy from the expected native project.

## Revised Phase Sequence for an Imported AI Studio Project

### Phase 0 — Imported Project Identity and Preservation Gate
- Confirm the active workspace is the imported existing Tracmio project, not a new generated app.
- Inspect import provenance, Git connection/branch/commit, project tree, build configuration, and baseline build/test status.
- Create or verify a recoverable baseline copy before edits.
- Stop if the imported project is not the expected native Tracmio app, if source files are incomplete, or if the working copy cannot be safely recovered. Report the issue instead of rebuilding over it.

### Phase 1 — Plan and Baseline Reconciliation
- Compare this plan against the actual imported source. Mark each requirement as present, partial, absent, or contradicted by code.
- Reconcile stale historical workspace statements and file paths with the actual AI Studio environment.
- Confirm the package ID and database schema from source. Treat earlier values such as `com.tracmio.app`, Room version 10, exact theme counts, icon counts, and prototype asset counts as claims to re-verify, not permission to hardcode.
- Present a short implementation sequence and any material architecture/data risks before source changes.

### Phase 2 — Repository and Prototype Inspection Verification
- Complete the source audit and 10-point safety gate audit across existing Compose screens/dialogs.
- Extract exact design tokens, typography presets, theme templates, icon entries, and image assets from the HTML only after confirming the actual imported prototype file and its content.
- Build a screen-to-native-component mapping. Preserve working native components and replace only verified gaps.
- Identify all prototype behaviors that require native equivalents; mark browser-only behaviors that cannot or should not be copied.

### Phase 3 — Data Safety and Historical Archive Preparation
- Confirm current database, migration, backup, and restore behavior before any data-related edit.
- Confirm the user-approved archive password/key-management method only when archive creation is ready.
- Verify the actual AI Studio storage/export model before selecting an archive destination. The archive must be outside app source, APK packaging, and Git. If AI Studio storage is temporary or unsuitable, create the archive through a verified external/local export workflow instead.
- Encrypt unique historical assets using the specified authenticated AES-256-GCM workflow; verify authentication, clean extraction, and SHA-256 manifest parity.
- Do not delete canonical or duplicate files until the archive is independently recoverable and the user approves cleanup.

### Phase 4 — Native Implementation and Prototype-Parity Integration
- Implement against the existing imported Kotlin/Compose architecture, using existing modules, naming conventions, state patterns, and dependency versions.
- Add or update Room entities/migrations only when required; never destructively reset or replace the user's database.
- Implement assets, fonts, themes, Money Typography, Icon Studio, personal photo settings, card geometry, dashboard customization, and opt-in onboarding in focused commits/patches.
- Keep all financial screens on the single authoritative Room + SQLCipher database and all monetary arithmetic in integer paise.
- Update `TRACMIO_IMPLEMENTATION_GUIDE.md` after each completed milestone, documenting only behavior verified in code.

### Phase 5 — Incremental Testing and Correction
- Run the smallest relevant compile/test after each change, followed by the full available test/build suite.
- Use the AI Studio emulator/device preview only if it is actually available and supports this imported project. Test on a physical Android device or in Android Studio after export when AI Studio cannot validate a requirement.
- Verify database migrations with representative prior-schema fixtures and ensure existing user data is preserved.
- Test atomic financial operations, empty fresh install, opt-in starter accounts, all supported themes/studios, backup/restore, wrong-password/corrupt-backup handling, and UI regressions.
- Record exact test commands and results. A feature is not “tested” merely because code was generated or previewed.

### Phase 6 — Final Review, Export and Controlled GitHub Handoff
- Review the complete diff against the recorded baseline. Remove accidental generated files, secrets, temporary exports, duplicate resources, and unrelated changes.
- Run available debug/release compilation, APK assembly, unit/Robolectric/instrumentation tests. Clearly mark anything that requires Android Studio or a physical device.
- Update `TRACMIO_IMPLEMENTATION_GUIDE.md` with actual architecture, schema, migrations, permissions, implemented features, test evidence, build limitations, and unresolved work.
- If GitHub integration is verified, prepare changes on a feature branch and request approval before PR creation/merge or syncing to protected branches. Never push to `main` or release without approval.
- If GitHub integration is unavailable, export a verified project ZIP or patch from AI Studio and provide its checksum, contents, and import instructions. Verify the exported artifact exists before linking or claiming delivery.

## Revised Status Labels

Use only these labels in progress reports and `TRACMIO_IMPLEMENTATION_GUIDE.md`:

- `Implemented and tested`
- `Implemented, testing incomplete`
- `Partially implemented`
- `Not implemented`
- `Failed verification`
- `Not applicable`

For every test/build claim, include the actual command or test action, environment, and result. Distinguish AI Studio preview validation from Gradle compilation, emulator testing, physical-device testing, and release APK verification.

## Imported-Project Stop Conditions

Stop and report before making changes if any of the following occurs:

- The imported project is a web app, a different Tracmio branch/version, or not the expected native Android project.
- The import is incomplete or critical Gradle/source/database files are missing.
- The current project cannot be backed up or recovered before editing.
- The AI Studio workspace shows unexpected Git divergence or uncommitted user changes.
- A proposed change would reset, overwrite, destructively migrate, or silently transform existing financial data.
- A requested operation requires unavailable terminal, filesystem, emulator, signing, archive, or GitHub capabilities.
- The only available archive location is temporary, inside the repository, or included in APK packaging.

In these cases, do not improvise destructive workarounds. Explain the exact blocker and request the minimum decision or external handoff needed.

---


---

# Original implementation specification (retained)

# Tracmio: Complete Prototype-to-Native Application Integration Plan

Transforms the native Android Tracmio application (`com.tracmio.app`) into full visual, interactive, and customization parity with the supplied standalone HTML prototype while preserving the authoritative Room + SQLCipher offline financial engine, atomic integer-paise accounting, encrypted backups, and zero-network privacy posture.

---

## Summary of the Four Plan Corrections Applied

> [!IMPORTANT]
> This revision resolves all four safety, security, and consistency issues identified in review while preserving the complete technical architecture, prototype parity scope, and verified workspace findings.

1. **Correction A — Verified AEAD Archive Encryption (No `openssl enc` GCM)**:
   - Removed the invalid reference to `openssl enc` with AES-256-GCM (`openssl enc` CLI does not support GCM/AEAD mode).
   - Specified a verified authenticated encryption workflow using OpenJDK `javax.crypto` (`PBKDF2WithHmacSHA256`, 600,000 iterations, random 16-byte salt + `AES/GCM/NoPadding` 256-bit key, unique cryptographic 12-byte nonce per encryption via `SecureRandom`, and 128-bit GCM authentication tag) or an equivalent OpenSSL 3.0 `EVP_aes_256_gcm` tool.
   - Enforces user-approved password/key entry via non-logged runtime input, tag verification before extraction, clean temporary directory decryption/extraction checks, and SHA-256 manifest verification prior to any duplicate deletion.
2. **Correction B — Resolved Duplicate Historical File Classification (`recovered/Tracmio_v2.5_Original_UI.html`)**:
   - Eliminated the contradiction where `recovered/Tracmio_v2.5_Original_UI.html` appeared in both duplicate and unique lists.
   - Based on exact byte content and SHA-256 digest (`2d08f92336661fa2...`, 977,920 bytes), `recovered/Tracmio_v2.5_Original_UI.html` is designated as the **canonical copy** to preserve **once** inside the encrypted archive, and `public/assets/aistudio/Tracmio___Personal_Finance___Budget_Tracker___v1.00__6__2d08f923.html` is classified as its **byte-identical duplicate candidate** for removal only after archive verification and user approval.
   - Similarly, `public/assets/aistudio/tracmio_finance_expenses_tracker_6a3e0e55.html` (`6a3e0e550dd863b3...`, 5,140,430 bytes) is designated as the canonical prototype reference, and `public/assets/aistudio/Tracmio___Finance___Expenses_Tracker__2__6a3e0e55.html` as its byte-identical duplicate candidate.
3. **Correction C — External Archive Storage Location**:
   - Moved the archive destination strictly **outside** the Android app source, APK assets/resources, and workspace/Git repository root to `/app/tracmio_archives/tracmio_historical_reference.tar.gz.enc` (verified parent directory `/app` is writable outside `/app/applet`), with explicit exclusion of `debug.keystore`, `debug.keystore.base64`, signing configs, passwords, encryption keys, and any Room/SQLCipher financial database.
4. **Correction D — Clean Fresh-Install & Opt-In Onboarding Account Creation**:
   - Distinguished prohibited automatic starter/demo seeding from optional user-initiated account setup.
   - Removes automatic insertion of `"Cash Wallet"` and `"Primary Bank"` in `NativeTracmioViewModel.initializeVault()` on fresh installs.
   - Replaces it with explicit, **opt-in** starter wallet checkboxes/toggles inside `OnboardingDialog` (e.g., `Cash Wallet`, `Primary Bank`) paired with an immediate **Skip / Enter Empty App** option so zero accounts are inserted unless the user explicitly selects them—while preserving 100% of existing accounts and data on upgrades/restores.

---

## Confirmed Decision Register & Pre-Cleanup Approval

> [!IMPORTANT]
> The following decisions are final and govern every phase of execution:

| # | Decision Area | Locked Choice |
|---|---|---|
| **1** | **Deliverable** | Complete native Android Tracmio application (`com.tracmio.app`) in Kotlin and Jetpack Compose; never a WebView or separate HTML/localStorage ledger. |
| **2** | **HTML Prototype Role** | Visual and interaction source of truth (`public/assets/aistudio/tracmio_finance_expenses_tracker_6a3e0e55.html`) driving native Compose UI parity across all screens and studios. |
| **3** | **Historical Files** | Preserve one verified copy of every unique historical asset in a separately encrypted, recoverable AES-256-GCM archive outside the app source, APK, and repository root. |
| **4** | **Existing Financial Data** | Preserve 100% of existing user accounts, balances, transactions, categories, loans, Khata, attachments, and preferences. Never wipe DBs or use `fallbackToDestructiveMigration`. |
| **5** | **Fresh Installations** | Zero automatic fake or starter records inserted at startup; onboarding offers optional user-selected starter wallets with full ability to skip into an empty app. |
| **6** | **Repository & Workflow** | Native implementation belongs in the existing `devilcharan1613/Tracmio` project. Do not push the HTML prototype as a separate product, do not push directly to `main`, and report VCS limitations honestly when `.git` is unavailable. |

> [!WARNING]
> **Remaining User Decision Required Before Phase 3 Cleanup**: Please provide or confirm your preferred archive passphrase/key-management method when ready to execute historical file archiving. Native Android code integration (after plan approval) does not require waiting to begin inspection-backed Compose work, **provided zero historical files are deleted until archive encryption, decryption, and SHA-256 verification succeed and cleanup is approved.**

---

## 1. Overview & Core Concept

- **What It Does**: Unifies the expressive **Aurora Teal Liquid Glass** interface of the Tracmio HTML prototype with the production **native Kotlin & Jetpack Compose** offline financial engine (`com.tracmio.app`). Users manage multi-account balances (Bank, Cash, Savings, Credit Cards, Wallets), log 5 transaction types (`Expense`, `Income`, `Transfer`, `Borrow`, `Lend`), track budgets/goals/loans/subscriptions/Khata, inspect visual intelligence reports, customize every visual surface via the Liquid Glass & Icon Studios, and protect everything with SQLCipher, App Lock, and AES-256-GCM backups.
- **Target Audience / Persona**: Privacy-conscious personal finance users who want fast, tactile, offline-first daily expense logging, credit card and cash reconciliation, informal lending/Khata tracking, and deep aesthetic personalization without cloud accounts or network permissions.
- **Key Value**: Eliminates split UI or generic Material fallbacks—prototype screens and customization studios are implemented natively against one authoritative encrypted Room database, maintaining atomic integer-paise financial accuracy and verified offline privacy.

---

## 2. User Experience & Visual Design

### Key User Flows

1. **First Launch & Security Gate**:
   - If App Lock is enabled, the frosted PIN/Biometric overlay gates access with escalating lockout and recovery key support before any financial figure renders.
   - On a clean first install, the animated **Welcome Splash Overlay** (`OnboardingDialog`) presents the floating 3D emerald badge, sonar pulse rings, shimmer wordmark (`Trac`mio with leaf-accented `ı`), quick value highlights, name input (without pre-filling another person's hardcoded name as an automatic fallback), currency picker (`₹`, `$`, `€`, `£`, `AED`, `¥`, or custom), and **optional, unchecked-by-default** starter wallet creation (`Cash Wallet`, `Primary Bank`) with an explicit **"Skip & Start Empty"** option—never injecting fake balances, sample transactions, or unwanted accounts.
2. **Primary 5-Slot Navigation Shell**:
   - Enclosed in a safe-area-aware cyan-rimmed glass shell with a fixed greeting TopBar (3D brand badge or optional personal photo avatar, dynamic greeting, Privacy Eye with single-tap mask & triple-tap Stealth Mode, Reminders bell, and `+ Add` pill) and a floating 5-slot glass bottom dock (`Home`, `Accounts`, elevated glowing center `+` FAB, `Transactions`, `More`).
   - Scroll-responsive dock visibility hides smoothly on downward scroll and restores on upward scroll or IME dismissal.
3. **Home Dashboard & Live Customization**:
   - Aligns default dashboard order and layout to the prototype: **Net Worth Hero Card** (Aurora wave backdrop, optional subtle personal photo overlay, Income/Expense/Savings pills) → **Monthly Spending Donut & Cash Flow 3D Columns** → **Monthly Pace Meter & Safe-to-Spend Today** → **Quick Stats 2×2** → **Quick Actions 6-Tile Neon Grid** → **Recent Transactions** → **1-Tap Quick Spend Chips** → **Accounts Strip** → **Offline SMS/UPI Quick-Log**.
   - **Customize Dashboard** sheet allows toggling visibility, reordering cards, switching density (`Compact` / `Standard` / `Expanded`), jumping to Money Typography, and resetting defaults.
4. **Accounts, Ledger, Planning & Tools Hub**:
   - **Accounts**: Bank, Cash, Savings, Credit Card (>30% utilization warnings, billing/due day badges), Allocations & Auto-Split %, 1-tap ATM/Transfer shortcuts, Balance Reconciliation, 3-Step Cash Counter (notes + coins), Account Details & History sheet with Delete Confirmation, and per-account statement export.
   - **Transactions**: Full-featured ledger with inline search, active-filter count badge, removable filter chips, sort selector (Newest/Oldest/Highest/Lowest), multi-criteria filter sheet (Type, Account, Category, Subcategory, Payment Method, Date presets & custom range, Min/Max amount, Hashtags), digital Receipt Modal (top-left delete, edit, `↻ Repeat`, Print PDF), and **Export Bottom Sheet** (XLSX/PDF/CSV with live preview + Save/Share/Open via `FileProvider`).
   - **More & Tools Hub**: Single unified **Tools Hub** launcher (24 categorized tools with search and `⇄ Organize` pin mode), 4 core workflow cards (`Planning & Budgets`, `People & Khata`, `3-Step Cash Counter`, `App Guide`), and dedicated **Settings** screen.
5. **Personalization Studios (`Themes`, `Custom Themes`, `Icon Studio`, `Money Typography`, `Personal Photo`)**:
   - **Themes & Liquid Glass Studio**: Live interactive preview card, **15 preset themes** grouped into *Tracmio Original (11)* and *Apple Liquid Glass (4)*, **Saved Custom Themes** manager (4 starter templates + create, mode, primary/secondary/bg/surface/border/text hex + glass/border opacity + duplicate/apply/delete/JSON share), **10 Glass UI styles (`ui1`–`ui10`)**, **10 Screen Animations (`anim1`–`anim10`)**, **10 Mesh Wallpapers (`wp1`–`wp10`)** + gallery Photo Picker / optional camera wallpaper, **Apple Liquid Glass selective toggles** (Icons, Dashboard Cards, Transaction Cards, Navigation, Surfaces, Blur & Tint), **Card Geometry** (size, shape, radius, border width/opacity), **UI Scale (`3..7` mapped cleanly to `0.82×–1.18×`)**, and **Tilt Parallax**.
   - **Icon Studio**: Live showcase of the **48-Icon Neon Glass catalog** backed by the **52 extracted PNG artwork drawables**, with global **Icon Scale %**, **Frame Style** (`Glass`, `Minimal`, `Outline`, `Pill`), and **Aurora Glow %** controls applied consistently across navigation, quick actions, tools, and headers.
   - **Money Typography & Colors**: 5 presets (`Tracmio Adaptive`, `Emerald Glass`, `Royal Gold`, `Ocean Cyan`, `High Contrast`) plus custom font family (`Display` / `Editorial` / `Mono`), weight, size scale, letter spacing, treatment (`Solid`, `Gradient`, `Glass Glow`), and per-role colors (Income, Expense, Savings, Balance, Net Worth).

### Visual Identity & Theme

- **Aesthetic Direction**: Bioluminescent **Aurora Teal Liquid Glass** paired with Apple-inspired frosted spatial glass presets—translucent layered surfaces, top specular rim highlights, radial mesh aurora backdrops, and 3D glass icon badges.
- **Color Tokens (`Theme.kt` / `MaterialTheme.colorScheme`)**: All 15 theme palettes + dynamic `CustomTheme` overrides map cleanly to semantic `primary`, `secondary`, `tertiary`, `background`, `surface`, `surfaceElevated`, `surfaceBorder`, `textPrimary`, `textSecondary`, `meshGlow1`, `meshGlow2`, and light/dark `isLight` contrast guards.
- **Typography & Bundled Fonts**: Local `.ttf` font assets (`Space Grotesk`, `Plus Jakarta Sans`, `Inter`, `Nunito`, `JetBrains Mono`) bundled in `res/font/`—wiring genuine `R.font.nunito` and `R.font.plus_jakarta_sans` (replacing placeholder aliases in `Theme.kt`) plus `Editorial` serif/display and `Mono` tabular numerals (`fontFeatureSettings = "tnum"`), driven by **Money Display Style** and **UI Scale**.
- **Interactive Feedback & Motion**: Tactile press-scale springs (`0.96f`), staggered card/row entrances, animated currency count-ups, smooth `AnimatedContent` transitions (`anim1`–`anim10`), and full **Reduced Motion** compliance (disabling infinite loops, parallax, and heavy transitions when OS animator scale is zero).

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Pre-bundled 52 Neon Glass PNG Icons vs. Pure Vector Icons**:
  - *Chosen Approach*: Extract the **52** PNG icon assets embedded inside `window.__TRACMIO_ASSETS__` of the HTML prototype into Android `res/drawable-nodpi/ic_tracmio_*.png` resources and wrap them in a unified `TracmioIconBadge` composable honoring Icon Studio's scale, frame style, and glow settings, with vector fallbacks where appropriate.
  - *Why*: Guarantees pixel-accurate visual parity with the prototype's 3D glass icon artwork without WebView rendering or emoji substitution.
  - *Alternatives Considered*: Re-authoring all 48+ icons as Compose `Canvas` vectors—rejected due to loss of subtle glass bevels and specular gradients.
- **Decision 2 — Extending `PreferencesAndThemeStore` & Backup Payload vs. Breaking Room Schema**:
  - *Chosen Approach*: Persist all visual/studio preferences (`moneyStyle`, `personalPhoto` local file path + zoom/posX/posY/shape/overlay/placements, `iconScalePct`, `iconFrameStyle`, `iconGlowPct`, `cardSize/Shape/Radius/Border`, `liquidGlass` toggles, `customThemes` list, and `dashboardCards` alignment) in `PreferencesAndThemeStore` AND include them in `NativeBackupService` v2 JSON preferences (with Personal Photo file included via `attachments`), keeping Room v10 (`19` entities) backward-compatible without schema disruption.
  - *Why*: Zero risk to existing user SQLCipher databases and migrations (`MIGRATION_1_2`..`9_10`), while guaranteeing studio customizations survive upgrades and encrypted backup/restore.
  - *Alternatives Considered*: Adding Room tables for theme JSON—unnecessary complexity for compact visual configuration state.
- **Decision 3 — Minimal-Permission Media Selection & Honest Permission Disclosures**:
  - *Chosen Approach*: Use Android Photo Picker (`PickVisualMedia`) for gallery photos and wallpapers, copying verified images into app-private storage (`filesDir/`). Direct camera capture (`TakePicture` + `FileProvider`) uses runtime `CAMERA` permission only on user trigger; reminders use `POST_NOTIFICATIONS` + `RECEIVE_BOOT_COMPLETED`. Never request `READ_MEDIA_IMAGES` or `READ_SMS`.
  - *Why*: Minimizes sensitive permissions while remaining strictly accurate about actual runtime permissions.
- **Decision 4 — Offline-First Architecture With Zero Network Permissions**:
  - *Chosen Approach*: Preserve `AndroidManifest.xml` without `INTERNET` or `ACCESS_NETWORK_STATE`. Keep all financial calculations, exports, charts, SMS paste parsing (user-pasted text only), and backups 100% local.
  - *Why*: Preserves Tracmio's zero-network offline vault design.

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
│  │ PIN/Bio/Key  │  │ (Opt-In Wallets)  │  │ TopBar + 5-Slot Glass Dock  │  │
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
  - Preserves all 19 verified entities and `MoneyPaise` (`Long` paise + `BigDecimal` conversions) for `INCOME`, `EXPENSE`, `TRANSFER`, `BORROW`, `LEND`, `@Transaction` atomic balance mutations, account balance reconciliation, credit card utilization/cycles, budgets, goals, loans, Khata, subscriptions, trackers, and custom categories (`CategoryEntity`).
  - **Clean Startup Behavior**: Remove automatic starter account creation in `NativeTracmioViewModel.initializeVault()`. New installations enter an empty vault unless the user explicitly checks optional starter accounts during onboarding; existing databases and restored backups retain 100% of existing accounts and data.
- **Extended Visual & Studio State (`LiquidGlassSettings` + `PreferencesAndThemeStore`)**:
  - **Themes & Saved Designs**: `themePreset` supports all 15 built-in IDs + `"custom"`, paired with `activeCustomThemeId` and `customThemes: List<CustomThemeDesign>`.
  - **Liquid Glass & Card Optics**: `liquidGlassConfig` (`enabled`, `icons`, `dashboardCards`, `transactionCards`, `navigation`, `surfaces`, `blurPx`, `tintOpacity`), `cardSize`, `cardShape` (`squircle`/`rounded`/`sharp`/`pill`), `cardRadiusPx`, `cardBorderWidthPx`, `cardBorderOpacity`, `uiScaleLevel` (`3..7` mapped via `1.0f + (level - 5) * 0.09f` = `0.82f..1.18f`), and `parallaxIntensity`.
  - **Icon Studio**: `iconScalePct` (`75..130`), `iconFrameStyle` (`glass`/`minimal`/`outline`/`pill`), `iconGlowPct` (`0..150`).
  - **Money Display Style (`MoneyDisplayStyle`)**: `preset`, `fontFamily`, `fontWeight`, `sizeScalePct`, `letterSpacing`, `treatment` (`solid`/`gradient`/`glass_glow`), and optional semantic overrides (`incomeColor`, `expenseColor`, `savingsColor`, `balanceColor`, `netWorthColor`).
  - **Personal Photo (`PersonalPhotoConfig`)**: `localPath`, `zoomPct`, `posX`, `posY`, `shape`, `overlayStrength`, `showInProfile`, `showInWelcome`, `showInNetWorthCard`.
  - **Dashboard Card Order Alignment**: Update `DEFAULT_DASHBOARD_CARDS` and card rendering so `TOTAL_BALANCE` (Net Worth Hero), `MONTHLY_SPENDING` + `CASH_FLOW` (Neon Donut + 3D Columns), `MONTHLY_PACE` + `SAFE_TO_SPEND`, `QUICK_STATS`, `QUICK_ACTIONS` (Neon 6-tile), `RECENT_TRANSACTIONS`, `QUICK_SPEND_CHIPS`, `ACCOUNTS_STRIP`, and `SMS_QUICK_LOG` match the prototype visual hierarchy while staying customizable.

---

## 5. Pre-Implementation Safety Gate, Verified Findings & Data/Archive Procedures

### 5.1 Strict 10-Point Implementation Safety Gate (Before Modifying Source or Deleting Files)

Before editing Kotlin/resource files or removing any historical file, verify and maintain:
1. Complete inspection of existing Android project modules (`data/`, `ui/nativeapp/`, receivers/scheduler, tests).
2. Complete inspection of supplied HTML prototype (`tracmio_finance_expenses_tracker_6a3e0e55.html`) and embedded PNG assets.
3. Database schema version, entity list, migration chain (`MIGRATION_1_2`..`9_10`), and SQLCipher initialization verification.
4. Verification of all existing user-data storage locations (Room DB, `EncryptedSharedPreferences`, regular preferences, `filesDir` attachments).
5. Verification of Git working-copy and GitHub write access (`Has .git` check).
6. Identification of open PRs and overlapping changes (when Git/GitHub access exists; explicitly recorded when absent).
7. Full SHA-256 hash inventory of historical files and verification that active Gradle/app source does not reference duplicate candidates.
8. Screen-by-screen HTML-to-Compose mapping covering layout hierarchy, cards, dialogs, and responsive behavior.
9. Explicit feature gap classification (`implemented`, `partial`, `missing`, `not applicable`, `needs verification`).
10. Dependency-ordered implementation sequence and objective verification criteria.

**Hard Safety Prohibitions**:
- Never begin destructive historical cleanup before archive encryption, tag authentication, temporary extraction, and SHA-256 hash verification succeed and the user approves cleanup.
- Never run `fallbackToDestructiveMigration`, wipe existing user DBs, or clear app data as a shortcut.

### 5.2 Verified Repository Inspection & Blockers

1. **VCS & Repository Baseline**:
   - **Verified Status**: Local `.git` directory is **absent** (`Has .git: False`), and remote GitHub `devilcharan1613/Tracmio` branch/HEAD/open PRs cannot be fetched from inside this container.
   - **Blocker Impact & Handling**: Changes will be implemented cleanly in-place, documented incrementally in `TRACMIO_IMPLEMENTATION_GUIDE.md`, and delivered with a verified handoff summary/change inventory—without claiming a Git branch, commit, or push occurred.
2. **Database & Backup Verification**:
   - **Room Database**: Confirmed `version = 10` with **19 `@Entity` classes**, deterministic migrations `MIGRATION_1_2`..`MIGRATION_9_10`, `net.zetetic:sqlcipher-android:4.6.1`, and Android Keystore `MasterKey` passphrase vault (`TracmioDatabase.kt`).
   - **Monetary Arithmetic**: Confirmed `MoneyPaise.kt` uses `BigDecimal` -> `Long` paise (`toPaise`, `toRupees`).
   - **Backup Format**: Confirmed `NativeBackupService.BACKUP_FORMAT_VERSION = 2`, AES-256-GCM + PBKDF2 encryption via `TracmioSecurityEngine`, Safe Merge / Clean Replace modes, and attachment embedding (`<=2MB` per file, `<=12MB` total, canonical path check).
   - **Data Provenance**: Confirmed `NativeTracmioViewModel.kt:319` currently seeds 2 zero-balance starter accounts (`Cash Wallet`, `Primary Bank`) when `existingAccounts.isEmpty() && !prefsStore.hasSeededDefaults()`. Zero fake transactions or fake balances are seeded. Removal of automatic seeding applies to fresh installs only, paired with opt-in onboarding checkboxes.
3. **HTML Prototype Verified Counts (`public/assets/aistudio/tracmio_finance_expenses_tracker_6a3e0e55.html`)**:
   - **Themes**: **15** built-in presets (`dark`, `tracmio`, `obsidian`, `sapphire`, `light`, `ruby`, `emerald`, `amethyst`, `titanium`, `ocean`, `custom`, `apple_frost`, `apple_obsidian`, `apple_aurora`, `apple_rose`) + **4** Saved Custom Theme templates (`bx`).
   - **Optics & Wallpapers**: **10** Glass UI styles (`ui1`–`ui10`), **10** Animations (`1`–`10`), **10** Mesh Wallpapers (`wp1`–`wp10`), UI Scale Level `3..7` (`1.0 + (level - 5) * 0.09` -> `0.82×` to `1.18×`).
   - **Assets & Icons**: **52** PNG icon assets in `window.__TRACMIO_ASSETS__` + **1** showcase graphic; **48** Icon Studio entries (`vx`).
   - **Money Typography**: **5** presets (`B0`: `default`, `emerald_glass`, `royal_gold`, `ocean_cyan`, `high_contrast`) + custom overrides.
4. **Screen-by-Screen HTML-to-Compose Feature Gap Status**:
   - **Implemented**: App Lock & Biometrics; Core TopBar + 5-slot floating dock shell; Accounts (Bank/Cash/Savings/CC/Transfers/Reconcile/3-Step Cash Counter/Details/Delete); Transactions (Multi-Filter/Sort/Receipt Modal/Print PDF/Export XLSX-PDF-CSV); More + 24-Tool Hub + Guide + Settings; Planning/Budgets/Goals/Loans/Runway/Debt Planner/Wishlist/Cashback/PPU/Round-Up; People/Khata/Smart Split; Reports/X-Ray/Money Story/Spending DNA/Calendar; Custom Trackers/Time Machine; Reminders/Warranty; Encrypted Backup/Restore; 11 base themes + 10 glass UI + 10 animations + 10 wallpapers.
   - **Missing / Needs Integration**:
     - **4 Apple Liquid Glass themes** (`apple_frost`, `apple_obsidian`, `apple_aurora`, `apple_rose`) — *Missing*.
     - **52 Neon Glass PNG icons + Icon Studio screen** (`iconScalePct`, `iconFrameStyle`, `iconGlowPct`) — *Missing*.
     - **Saved Custom Themes manager** (`customThemes` CRUD + 4 starter templates + JSON import/export) — *Missing*.
     - **Money Typography & Display Styles** (`B0` presets + font/weight/scale/spacing/treatment/semantic colors + live `MoneyText` integration) — *Missing*.
     - **Personal Photo customization** (TopBar avatar, Welcome overlay, Net Worth hero card backdrop with zoom/posX/posY/shape/overlayStrength via Photo Picker) — *Missing*.
     - **Liquid Glass selective toggles & Card Geometry** (`cardShape`, `cardSize`, `cardRadiusPx`, `cardBorderWidthPx`, `cardBorderOpacity`, `uiScaleLevel` 3–7, `liquidGlass` per-surface flags) — *Missing / Partial*.
     - **Default Dashboard card alignment** (Hero -> Monthly Spending + Cash Flow -> Monthly Pace + Safe to Spend -> Quick Stats -> Quick Actions -> Recent Txns) — *Partial*.
     - **Opt-in Starter Account Onboarding** (replace automatic DB seeding with explicit onboarding checkboxes + skip path) — *Missing*.
5. **Permission & Offline Capability Matrix**:
   - **Network Permissions**: None (`INTERNET` and `ACCESS_NETWORK_STATE` absent in `AndroidManifest.xml`).
   - **Media / Hardware / OS Permissions**: `PickVisualMedia` (photo picker without storage permission), `CAMERA` (`required="false"`, optional receipt/wallpaper capture), `POST_NOTIFICATIONS` (optional daily/backup alerts), `RECEIVE_BOOT_COMPLETED` (reminder reschedule), `BiometricPrompt` (hardware lock), manual SMS text paste only (no `READ_SMS`).
6. **Build & Test Tooling Verified Available**:
   - `./gradlew :app:compileDebugKotlin`, `./gradlew :app:testDebugUnitTest`, `./gradlew :app:assembleDebug`, `./gradlew :app:compileReleaseKotlin`, `compile_applet`, `OpenJDK 21` (`javax.crypto`), and `OpenSSL 3.0.22`.

### 5.3 Verified Historical File Inventory, SHA-256 Duplicate Resolution & Archive Procedure

Verified via `sha256sum` and workspace `grep` (zero build, CI, or Android source references found to any file below):

| File Path | Size / SHA-256 Prefix | Classification | Archive & Cleanup Action |
|---|---|---|---|
| `public/assets/aistudio/tracmio_finance_expenses_tracker_6a3e0e55.html` | 5,140,430 B · `6a3e0e550dd863b3...` | **Canonical Prototype Reference** | Preserve **one** copy in encrypted archive; keep local reference only until integration completes. |
| `public/assets/aistudio/Tracmio___Finance___Expenses_Tracker__2__6a3e0e55.html` | 5,140,430 B · `6a3e0e550dd863b3...` | **Byte-Identical Duplicate** of above | Do not duplicate in archive; **remove candidate** after archive verification & approval. |
| `recovered/Tracmio_v2.5_Original_UI.html` | 977,920 B · `2d08f92336661fa2...` | **Canonical Historical Asset** (v2.5 UI) | Preserve **one** verified copy in encrypted archive; exclude from production APK. |
| `public/assets/aistudio/Tracmio___Personal_Finance___Budget_Tracker___v1.00__6__2d08f923.html` | 977,920 B · `2d08f92336661fa2...` | **Byte-Identical Duplicate** of `Tracmio_v2.5_Original_UI.html` | Do not duplicate in archive; **remove candidate** after archive verification & approval. |
| `Tracmio_Complete_App_v16.13.html` | `491249e8...` | **Unique Historical Asset** | Preserve in encrypted archive. |
| `TRACMIO_EMD_PRD_v16.13.md` | `e3ee560d...` | **Unique Historical Asset** | Preserve in encrypted archive. |
| `TRACMIO_UI_UX_MASTER_SPEC.md` | `0272509d...` | **Unique Historical Asset** | Preserve in encrypted archive. |
| `TRACMIO_16_13_MISSING_FEATURES_AUDIT.md` | `67be907e...` | **Unique Historical Asset** | Preserve in encrypted archive. |
| `public/assets/aistudio/Tracmio_Developer_Guide_958103fc.pdf` | `958103fc...` | **Unique Historical Asset** | Preserve in encrypted archive. |
| `public/assets/aistudio/Tracmio_Master_Build_Prompt__1__c1a92df0.md` | `c1a92df0...` | **Unique Historical Asset** | Preserve in encrypted archive. |
| `public/assets/aistudio/Tracmio_V16_13_Master_Prd_55a31a00.md` | `55a31a00...` | **Unique Historical Asset** | Preserve in encrypted archive. |
| `public/assets/aistudio/Tracmio_Updated_Implementation_Plan_b2597e96.md` | `b2597e96...` | **Unique Historical Asset** | Preserve in encrypted archive. |
| `public/assets/aistudio/Screenshot_2026-11-12-05-17-58-10_3d73e98b1ad3bd2575f7a56513d89a0c_38061c05.jpg` | `38061c05...` | **Unique Screenshot** | Preserve in encrypted archive. |
| `public/assets/aistudio/file_0000000030648211a59e9e3bf237cf68_d17ce2ee.png` | `d17ce2ee...` | **Unique Screenshot / Image** | Preserve in encrypted archive. |

- **Excluded Never-Archive Items**: `debug.keystore`, `debug.keystore.base64`, signing configurations, encryption keys/passphrases, and any existing user SQLCipher database.
- **Archive Destination**: `/app/tracmio_archives/tracmio_historical_reference.tar.gz.enc` (outside `app/`, `res/`, `assets/`, and workspace root `/app/applet`, excluded from Git commits and APK packaging).
- **Verified Archive Encryption & Recovery Protocol**:
  1. Generate a deterministic `.tar.gz` plus `ARCHIVE_MANIFEST.sha256` inside a clean staging directory from the canonical unique historical files above.
  2. Encrypt using OpenJDK `javax.crypto` (`PBKDF2WithHmacSHA256`, 600,000 iterations, random 16-byte salt -> 256-bit AES key; `AES/GCM/NoPadding` with a fresh cryptographic 12-byte nonce per run and 128-bit authentication tag) or an equivalent OpenSSL 3.0 `EVP_aes_256_gcm` binary, reading the user-approved password securely via non-echoed prompt/env without storing or logging the secret.
  3. Verify authentication tag decryption and unpack to an isolated clean temp directory (`/tmp/tracmio_archive_verify_*`), then compare every extracted file's `sha256sum` against `ARCHIVE_MANIFEST.sha256`.
  4. Record archive path, AEAD format metadata, verified digest summary, and non-secret recovery instructions in `TRACMIO_IMPLEMENTATION_GUIDE.md`.
  5. Only after verification passes and user approves cleanup, remove confirmed duplicate files (`Tracmio___Finance___Expenses_Tracker__2__6a3e0e55.html`, `Tracmio___Personal_Finance___Budget_Tracker___v1.00__6__2d08f923.html`) and approved non-production historical clutter.

---

## 6. Phase-by-Phase Execution Roadmap

1. **Phase 1 — Plan Correction & Verification** *(Current Gate)*:
   - Apply Corrections A–D, lock Confirmed Decision Register, align safety gates and 6-phase sequence, and await user plan approval (`Proceed`) prior to source changes or cleanup.
2. **Phase 2 — Repository & Prototype Inspection Verification**:
   - Complete the 10-point safety gate audit across all existing Compose screens/dialogs and extract exact theme hex tokens, Money Typography presets (`B0`), Custom Theme templates (`bx`), Icon Studio entries (`vx`), and the 52 PNG data URIs from the HTML prototype.
3. **Phase 3 — Data Safety & Archive Preparation**:
   - Confirm user-approved archive password, bundle unique historical assets + SHA-256 manifest into `/app/tracmio_archives/tracmio_historical_reference.tar.gz.enc` via AEAD AES-256-GCM, verify tag authentication + temp extraction + hash parity, and await final approval before removing duplicates.
4. **Phase 4 — Native Implementation & Parity Integration**:
   - **Assets & Fonts**: Bundle the 52 extracted PNGs under `res/drawable-nodpi/ic_tracmio_*.png` and wire authentic `Nunito` & `Plus Jakarta Sans` `.ttf` resources in `Theme.kt`.
   - **Data & Onboarding**: Add all 15 themes (including 4 Apple Liquid Glass themes), Saved Custom Themes CRUD + templates, Money Display Styles (`B0` presets), Personal Photo metadata + storage, Icon Studio configs, Card Geometry, UI Scale (`3..7`), Liquid Glass selective flags, dashboard card defaults, `NativeBackupService` v2 studio/photo serialization, and opt-in onboarding wallet creation (zero automatic seeding).
   - **Native Compose UI**: Implement `TracmioIconBadge`, dedicated **Icon Studio** screen, **Saved Custom Themes** & **Money Typography** & **Personal Photo** studio editors inside `ToolsAndSettingsScreens.kt`, TopBar/Welcome/Hero photo rendering, MoneyTypography-styled `MoneyText`/`AnimatedCurrencyText`, and visual/layout alignment across all tabs and dialogs (`testTag`, `contentDescription`, 48dp touch targets, `BackHandler`, Reduced Motion).
   - Initialize and update `TRACMIO_IMPLEMENTATION_GUIDE.md` after every milestone.
5. **Phase 5 — Testing & Correction**:
   - Build `:app:compileDebugKotlin`, `:app:compileReleaseKotlin`, `:app:assembleDebug`, and run `./gradlew :app:testDebugUnitTest` (Robolectric + unit suites).
   - Add/verify automated tests covering: integer-paise financial engine & atomic transfers, Room schema/migration preservation, fresh-install empty state vs. opt-in wallets, all 15 themes + Custom Themes CRUD + Money Typography + Icon Studio + Personal Photo persistence, and encrypted `.tracmio.json` backup/restore (valid password, wrong password, corrupt payload, Safe Merge/Clean Replace, attachment/photo restoration).
   - Fix any identified bugs or layout regressions without relaxing financial or security checks.
6. **Phase 6 — Final Delivery & Honest Handoff**:
   - Finalize `TRACMIO_IMPLEMENTATION_GUIDE.md` with exact status labels, actual command outputs, environment details, remaining limitations, archive recovery steps (no secrets), APK build verification, and a Git/GitHub handoff change summary (since local `.git` is absent).

---

## 7. Implementation Status Reporting & 12-Gate Acceptance Checklist

### Honest Reporting Rule

Every feature and milestone in `TRACMIO_IMPLEMENTATION_GUIDE.md` and final responses will strictly use one of the six verified categories: `Implemented and tested`, `Implemented, testing incomplete`, `Partially implemented`, `Not implemented`, `Failed verification`, or `Not applicable`—citing only actually executed commands, real tool outputs, and verified environment bounds.

### Final 12-Gate Acceptance Checklist (All Pending Verification Until Phases 3–5 Complete)

- [ ] **Gate 1**: Native Compose UI visually matches the approved HTML prototype across the verified screen inventory (all 15 themes, studios, 52 icons, hero/charts/dock).
- [ ] **Gate 2**: Every required interactive control has complete native behavior or an explicitly documented limitation.
- [ ] **Gate 3**: All financial screens consume the single authoritative Room + SQLCipher vault (`TracmioDatabase`).
- [ ] **Gate 4**: Existing user financial data, balances, transactions, and preferences survive upgrades and migrations untouched; fresh installs start empty unless user opts in.
- [ ] **Gate 5**: Financial mutations are atomic (`@Transaction`) and use `Long` integer paise (`MoneyPaise`).
- [ ] **Gate 6**: Core workflows operate 100% offline with zero network permissions and accurate disclosures for runtime permissions (`CAMERA`, `POST_NOTIFICATIONS`, biometrics, `PickVisualMedia`).
- [ ] **Gate 7**: Backup export, PBKDF2 + AES-256-GCM decryption, wrong-password rejection, Safe Merge / Clean Replace, and restored-data verification pass.
- [ ] **Gate 8**: 15 themes, Saved Custom Themes, Money Typography, Icon Studio, Personal Photo, and Liquid Glass settings persist and round-trip in supported backups.
- [ ] **Gate 9**: Historical archive at `/app/tracmio_archives/tracmio_historical_reference.tar.gz.enc` is AEAD-verified, hash-checked via temp extraction, recoverable without repo secrets, and approved duplicate cleanup is complete.
- [ ] **Gate 10**: Android debug & release Kotlin compilation, APK build, and unit/Robolectric tests run and pass with exact recorded logs.
- [ ] **Gate 11**: `TRACMIO_IMPLEMENTATION_GUIDE.md` accurately reflects delivered behavior, schema, permissions, tests, and any unresolved limitations.
- [ ] **Gate 12**: Zero WebView or standalone HTML ledger replaces the native Kotlin/Jetpack Compose application.
