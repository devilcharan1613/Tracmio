# TRACMIO 16.13 – MISSING FEATURES AUDIT & UI RESTORATION REPORT


> **Historical audit snapshot (not the current implementation checklist).** This report contains findings from an earlier source revision. Some items have since been implemented or superseded. Verify every item against the current Kotlin source, tests, and open pull requests before treating it as a defect or implementation request. Current integration candidate: `chatgpt/integrated-release-candidate` (commit `9be213b5fbfbef02fa1c6c4865d3686f7e5ea26c`); the final-polish branch is based on that candidate. Do not use this document as authority to delete, recreate, or migrate user data.

---

**Audit Scope:** Full repository inspection (`app/src/main/java/com/tracmio/app/`, `app/src/test/`, `AndroidManifest.xml`, `app/build.gradle.kts`) compared against Tracmio 2.5 (`public/assets/aistudio/Tracmio___Personal_Finance___Budget_Tracker___v1.00__6__2d08f923.html`, `Tracmio_Complete_App_v16.13.html`, `TRACMIO_UI_UX_MASTER_SPEC.md`, `TRACMIO_EMD_PRD_v16.13.md`).  
**Target Build:** `com.tracmio.app` · `versionCode = 31` · `versionName = "16.13"` · Room v10 (SQLCipher + Android Keystore) · Zero network permissions.

---

## Classification Legend
- **Already implemented and working** – Verified present in backend + Compose UI + persistence.
- **Implemented but UI button/action missing** – Backend logic/service exists, but user-facing trigger/button/menu is missing on the screen.
- **Implemented but inaccessible** – Repository/DAO/Preference plumbing exists, but ViewModel/StateFlow or UI navigation does not expose it.
- **Partially implemented** – Surface UI or partial backend exists, but key interactions/filters/persistence/confirmations are incomplete.
- **Missing and needs implementation** – Absent in both active UI and/or state layer.
- **Needs device testing** – Relies on Android OS hardware/picker/print/biometric/intent runtime unavailable in JVM/Robolectric environment (no emulator/ADB in cloud environment).

---

## 1. Architecture, Database, Security & Infrastructure Audit

| Feature / Module | Audited Location | Classification | Audit Notes & Findings |
|---|---|---|---|
| **Offline-Only Manifest & Security** | `AndroidManifest.xml`, `TracmioSecurityEngine.kt` | **Already implemented and working** | Zero `INTERNET` / `ACCESS_NETWORK_STATE`, `allowBackup="false"`, PBKDF2 + AES-256-GCM + CSV/XML formula injection sanitization. |
| **Room v10 + SQLCipher + Keystore Vault** | `TracmioDatabase.kt`, `MIGRATION_1_2`..`9_10` | **Already implemented and working** | All 19 tables, indices, `MoneyPaise` (`Long` paise + `Double` rupees) compatibility, and `PRAGMA integrity_check` preserved. |
| **App Lock & Biometric Gate** | `AppLockManager.kt`, `ToolsAndSettingsScreens.kt`, `MainActivity.kt` | **Already implemented and working** (Hardware auth: **Needs device testing**) | PIN (4/6 digit), escalating lockout, security question, `TRAC-XXXX-XXXX` recovery key implemented; fingerprint/face prompt requires physical device. |
| **JSON & Encrypted AES-256-GCM Backup / Restore** | `NativeBackupService.kt`, `FinanceRepository.kt`, `DataAndExportScreen` | **Already implemented and working** | Plain JSON, encrypted `.tracmio.json`, Safe Merge vs Clean Replace preview, Legacy migration wizard, CSV import. |
| **Category Room Storage (`CategoryEntity`)** | `FinanceDao.kt`, `FinanceRepository.kt`, `NativeTracmioViewModel.kt` | **Implemented but inaccessible** | `FinanceDao` & `FinanceRepository` expose `categories` Flow, `insertCategory`, `deleteCategory`, and backup serialization, and `ViewModel` collects `categoriesFlow` — **but `categoriesFlow` is never combined into `uiState`**, leaving `uiState.categories` stuck on the static 17-item default list with no Add/Edit/Delete UI! |
| **Export Engines (`XlsxExporter`, `CsvParser`, `NativeStatementPdf`)** | `XlsxExporter.kt`, `CsvParser.kt`, `NativeStatementPdf.kt` | **Already implemented and working** (Core engines) | All 3 exporters already accept filtered `List<TransactionEntity>` / `List<AccountEntity>`, though `NativeHostCallbacksImpl` only wired global unfiltered dump calls until upgraded. |
| **FileProvider Share / Open Exports (`exports/`)** | `res/xml/file_paths.xml`, `NativeHostCallbacksImpl.kt` | **Partially implemented** | `<cache-path name="exports" path="exports/" />` is configured in `file_paths.xml`, but Share (`Intent.ACTION_SEND`) and Open (`Intent.ACTION_VIEW`) actions for exported XLSX/PDF/CSV files are not yet exposed. |
| **Offline Reminders (`AlarmManager` & Boot Receiver)** | `DailyReminderReceiver.kt`, `EventReminderReceiver.kt`, `ReminderBootReceiver.kt` | **Already implemented and working** (OS alarm trigger: **Needs device testing**) | Custom daily time (`hour`/`minute`) and monthly backup reminders work in UI & scheduler; physical exact alarm firing needs device verification. |

---

## 2. Screen-by-Screen Feature Audit (Tracmio 2.5 vs. 16.13)

### A. Transactions Screen (`TransactionsAndAddEditModal.kt`)

| Feature | Classification | Audit Details |
|---|---|---|
| **Inline Search (`transactions_search_input`)** | **Already implemented and working** | Searches category, subcategory, note, hashtags, payment method, UPI app, type, account, amount. |
| **Account Filter & Quick Date Presets (`Today`, `Yesterday`, `7D`, `Month`)** | **Already implemented and working** | Present in inline collapsible drawer; Custom `From` / `To` dates present. |
| **Download / Export Icon in Top Header** | **Missing and needs implementation** | No Download/Export icon in Transactions screen header. |
| **Export Transactions Bottom Sheet (Presets + XLSX/PDF/CSV + Live Preview + Save/Share/Open)** | **Missing and needs implementation** | Needs dedicated sheet with Today / This Week / This Month / Custom range, Excel XLSX / PDF / CSV formats, live preview (count, income, expense, net), Save/Share/Open, and real success/error status. |
| **Active-Filter Count Badge & Active Filter Chips** | **Missing and needs implementation** | Filter button (`transactions_filter_button`) lacks active filter count badge; no removable active-filter chips row; no explicit result count indicator. |
| **Sort Control** | **Missing and needs implementation** | Hardcoded newest-first sort only; missing sort selector (Newest, Oldest, Highest Amount, Lowest Amount). |
| **Add Transaction Action on Transactions Screen / Empty State** | **Partially implemented** | Only global topbar/dock `+` exists; Transactions header & empty state lack a direct `+ Add` CTA button. |
| **Transaction Type Filter (`All`, `Income`, `Expense`, `Transfer`, `Borrow`, `Lend`)** | **Missing and needs implementation** | Not exposed on Transactions screen. |
| **Category & Subcategory Filters** | **Missing and needs implementation** | Cannot filter transactions by Category or Subcategory; Reports drill-down currently falls back to raw text search! |
| **Payment Method Filter** | **Missing and needs implementation** | Cannot filter by Cash / UPI / Card / Bank Transfer / NetBanking. |
| **Min & Max Amount Filters** | **Missing and needs implementation** | Missing numeric min/max range filter controls. |
| **Hashtag Filter Interaction** | **Partially implemented** | `#Hashtag` strip opens summary dialog only; tapping a chip does not filter the ledger directly. |
| **Clear All Filters** | **Partially implemented** | Only clears dates/account/search; needs to reset all newly added filters too. |
| **Expense Receipt Modal (`Delete`, `Edit`, `↻ Repeat`, `Print PDF`)** | **Already implemented and working** | Top-left Delete, top-right Edit, `↻ Repeat`, and Print Receipt are functional. |

### B. Dashboard (`DashboardAndAccountsScreens.kt`)

| Feature | Classification | Audit Details |
|---|---|---|
| **Primary Card Order** | **Partially implemented** | Current order puts `Monthly Pace` and `Quick Stats` + `Accounts Strip` ahead of `Safe to Spend Today` and puts `Recent Transactions` at step 7. Required order: **(1) Total Balance → (2) Safe to Spend Today → (3) Monthly Pace → (4) Quick Stats (2×2) → (5) Recent Transactions**, followed by Quick Spend Chips, Accounts Strip, Quick Intelligence, SMS Quick-Log. |
| **Customize Dashboard (Show/Hide, Reorder, Persist, Reset Default)** | **Missing and needs implementation** | No Customize Dashboard button, sheet, or `PreferencesAndThemeStore` persistence exists. |
| **Total Balance Hero, Monthly Pace Needle, 2×2 Quick Stats** | **Already implemented and working** | Matches v2.5 Aurora Wave, white needle target pace, Borrowed/Lent/Net Worth/Txns tiles. |
| **Quick Spend Chips, Quick Intelligence 2×2, Offline SMS Quick-Log** | **Already implemented and working** | Works offline without `READ_SMS` permission; add/remove custom Quick Spend chips persists. |

### C. Add / Edit Transaction (`TransactionsAndAddEditModal.kt`)

| Feature | Classification | Audit Details |
|---|---|---|
| **5 Transaction Types (`Expense`, `Income`, `Transfer`, `Borrow`, `Lend`)** | **Already implemented and working** | All 5 types and atomic balance/person updates work cleanly. |
| **Add / Edit / Delete Category (Room Persistence)** | **Implemented but inaccessible** | Missing `+ Category` / Manage Categories action; Room `CategoryEntity` DAO methods are not exposed to UI. |
| **Subcategory Selection + Add Subcategory** | **Partially implemented** | Only free-text `OutlinedTextField`; missing quick selectable subcategory chips and `+ Add Subcategory` persisted presets. |
| **Account & Destination Account + Inline Quick Account** | **Already implemented and working** | Supports `+ Wallet` inline creation and atomic Transfer destination selection. |
| **Payment Method & Cash/UPI Split** | **Already implemented and working** | Cash, UPI (+ GPay/PhonePe/Paytm/CRED/BHIM), Card, Bank, NetBanking, plus Half-Cash + Half-UPI split toggle. |
| **Person Selection, Notes, Hashtags, Receipt Photo, Warranty Date** | **Partially implemented** | Person, Notes, Receipt Photo (Camera/Photo Picker), and Warranty Date work; add dedicated Hashtags quick-tag chips helper alongside `Notes & #Hashtags` so hashtags are effortless. |
| **Tracker Assignment** | **Missing and needs implementation** | Cannot link/log a transaction directly into a Custom Tracker from Add/Edit Transaction sheet. |
| **Safe Inline Amount Calculator** | **Already implemented and working** | Uses `FinancialCalculator.evaluateMathExpression` safely; ensure graceful handling of empty/negative results. |

### D. Accounts (`DashboardAndAccountsScreens.kt`, `AccountEditDialog.kt`)

| Feature | Classification | Audit Details |
|---|---|---|
| **Add / Edit Account** | **Already implemented and working** | `AccountEditDialog` supports Bank, Wallet, Cash, Savings, Credit Card, UPI Lite. |
| **Delete Account with Confirmation** | **Partially implemented** | `AccountEditDialog` calls `onDelete()` **immediately without confirmation**, risking accidental cascade deletion of transactions! Must add confirmation dialog. |
| **Account Details & Transaction History Sheet** | **Missing and needs implementation** | Tapping an account card does nothing; missing details sheet showing live balance, CC billing cycle breakdown, account-filtered transaction history, and contextual shortcuts. |
| **Transfer Money Shortcut** | **Implemented but UI button/action missing** | `TRANSFER` type exists in Add Transaction, but Accounts screen lacks a 1-tap `⇄ Transfer` shortcut pre-filling source account. |
| **Reconcile Balance, Credit Card Cycle Details, Cash Counter, Allocations** | **Already implemented and working** | All 4 exist (`Reconcile`, 3-step `Cash Counter`, CC >30% alert + cycle days, `Allocations & Auto-Split %`). |
| **Account Statement Export (`XLSX` / `PDF` / `CSV`)** | **Implemented but UI button/action missing** | Export engines support account-filtered lists, but no per-account Export Statement button exists on Accounts or Account Details. |

### E. More / Tools Hub (`MoreHubAndToolsScreens.kt`, `PlanningAndPeopleScreens.kt`, `ToolsAndSettingsScreens.kt`)

| Feature | Classification | Audit Details |
|---|---|---|
| **24-Tool Catalogue + Organize/Pinning + Category Filter + Search** | **Already implemented and working** | Exact 24 tools preserved with no duplicates; Organize mode persists pinned tools cleanly. |
| **All 24 Tool Primary Actions, Empty States & Back Navigation** | **Already implemented and working** | `SmartSplitDialog` saves `LEND` & copies summary; Budgets, Goals, Loans, Debt Planner, Runway, Khata, People, Subs/SIM/Academic, Wishlist 24h Lock, Cashback, Price-Per-Use, Round-Up Jar, Refunds, Warranty Vault, Reminders, Trackers, Time Machine, Global Search all wired cleanly. Verify every empty state & back button. |

### F. Reports & Intelligence (`ReportsAndIntelligenceScreens.kt`)

| Feature | Classification | Audit Details |
|---|---|---|
| **Cashflow Charts (6M Pulse + 4 Switchable Styles)** | **Already implemented and working** | Interactive 6M SVG-style Canvas pulse + 4 chart styles. |
| **Income & Expense Breakdown + Category Reports** | **Partially implemented** | Shows Expense categories only; add Income vs Expense mode toggle cleanly, plus Month/Yearly summary toggle. |
| **Financial X-Ray, Money Story, Spending DNA, Calendar & Time Machine** | **Already implemented and working** | All 5 tabs/screens work with real repository calculations. |
| **Report Export** | **Implemented but UI button/action missing** | `NativeHostCallbacks.printCustomReport` & file export services exist, but `ReportsAndIntelligenceScreens.kt` has no Export/Share button! |
| **Tapping Report Category Opens Filtered Transactions** | **Partially implemented** | Currently maps to raw text search (`initialLedgerSearch = cat`) instead of exact structured **Category filter** (`selectedCategory = cat`)! |

### G. Settings & Security (`ToolsAndSettingsScreens.kt`, `Theme.kt`)

| Feature | Classification | Audit Details |
|---|---|---|
| **Light & Dark Theme Switching** | **Partially implemented** | `light` ("Arctic Pearl") exists among 11 themes in `ThemesStudioScreen`, but `SettingsScreen` & `ThemesStudioScreen` lack a dedicated quick Light/Dark toggle. |
| **Liquid Glass UI Studio (11 Themes, 10 Glass Styles, Custom Hex Pickers, Live Preview)** | **Already implemented and working** | Persisted via `PreferencesAndThemeStore`. |
| **UI Scale, Wallpaper & Blur, 10 Animations, Tilt Parallax** | **Already implemented and working** | All persisted and rendered dynamically (`TracmioNativeTheme`, `LiquidMeshBackground`, `tracmioTransitionSpec`). |
| **App Lock, Biometrics, Encrypted Backup & Restore, Offline Security Audit** | **Already implemented and working** (Biometrics/Camera/SAF pickers: **Needs device testing**) | Verified in unit/Robolectric tests; OS intents & biometric hardware prompts require real device verification. |

---

## 3. Immediate Phase 2 & 3 Implementation Plan
1. **Persistence & State (`PreferencesAndThemeStore`, `ModelsAndState`, `FinanceRepository`, `NativeTracmioViewModel`)**:
   - Add persisted `DashboardCardConfig` ordering & visibility (`Total Balance`, `Safe to Spend Today`, `Monthly Pace`, `Quick Stats`, `Recent Transactions`, `Accounts Strip`, `Quick Spend Chips`, `Quick Intelligence`, `SMS Quick-Log`) + Reset to Default.
   - Wire `repo.categories` into `uiState` merged cleanly with the 17 default categories; implement Add/Edit/Delete Category in Room + custom Subcategories persistence.
   - Support optional `assignedTrackerId` in `saveTransaction` so logging a transaction can update a Custom Tracker atomically.
   - Add real filtered XLSX/CSV/PDF Save, Share (`FileProvider`), and Open callbacks to `NativeHostCallbacks` & `NativeHostCallbacksImpl`.
2. **Transactions & Export Sheet**:
   - Add Header controls (Search toggle/field, Filter button with active count badge, Sort dropdown, Download/Export icon, `+ Add`), Active Filter Chips, Result Count, Full Filter Sheet (Type, Account, Category, Subcategory, Payment Method, Date range presets + custom, Min/Max Amount, Hashtag, Clear All), Hashtag chip direct filtering, and full **Export Transactions Bottom Sheet**.
3. **Dashboard, Add Transaction, Accounts, Reports, Settings**:
   - Reorder Dashboard default cards + add Customize Dashboard sheet.
   - Add `+ Category` / Manage Categories, `+ Subcategory` presets, Hashtag chips, and Tracker assignment inside `AddEditTransactionSheet`.
   - Add Delete Account confirmation, Account Details + History + Credit Card Cycle + Quick Shortcuts + Export Statement inside Accounts.
   - Fix Report category tap to apply exact Category filter, add Report Export + Monthly/Yearly & Income/Expense controls, and add Light/Dark quick mode toggle in Settings & Themes Studio.
