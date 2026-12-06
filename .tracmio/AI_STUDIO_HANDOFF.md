# Tracmio v16.13 — Google AI Studio UI polish handoff

> **Purpose:** Continue the existing Android repository, not generate a replacement app. Treat this file and the checked-in source as the working brief. The supplied screenshots are the current visual reference and defect evidence. A separate concept image may be attached by the project owner; treat it as a visual direction only, never as a source of product data.

## Non-negotiable repository and data-safety rules

1. Work in the existing native Android project. Keep the application ID `com.tracmio.app`, Kotlin, Jetpack Compose, Material 3, existing architecture, navigation, ViewModels, repositories, Room database, and current version metadata unless a separately reviewed change is necessary.
2. **Do not rebuild this as a WebView, HTML/CSS app, React app, or a new project.** Do not replace the existing app with a generated template.
3. Preserve all user data and contracts: Room database version 10, entities, SQLCipher, Android Keystore, App Lock, encrypted backup/restore formats, migrations, transaction IDs, account IDs, paise fields, transfer-pair metadata, reminders, and export/import compatibility.
4. Keep the app offline. Do not add INTERNET / ACCESS_NETWORK_STATE permissions, cloud sync, telemetry, analytics, ads, or remote dependencies.
5. Do not delete source, tests, assets, documentation, Gradle files, schemas, migrations, or Git history to make the repository look clean. Safe cleanup only. Remove a file only after proving it is generated, tracked, unused, and not referenced; list every deletion and evidence.
6. Do not rename or remove existing routes, data fields, preference keys, database columns, backup keys, or test tags casually. Prefer UI-only changes and backward-compatible preference defaults.
7. Work on the supplied feature branch or a new branch created from it. Never modify `main`, Antigravity, or another contributor's branch. Do not force-push, rewrite history, merge, publish, or expose signing credentials.
8. Do not claim an emulator/device/screenshot test unless it was actually run. Report each command, result, skipped check, and blocker honestly.

## Existing source areas to inspect first

- Onboarding and welcome: `app/src/main/java/com/tracmio/app/ui/nativeapp/OnboardingDialog.kt`
- Settings, themes, reminders and security cards: `app/src/main/java/com/tracmio/app/ui/nativeapp/ToolsAndSettingsScreens.kt`
- Reports and intelligence: `app/src/main/java/com/tracmio/app/ui/nativeapp/ReportsAndIntelligenceScreens.kt`
- Transactions and add/edit sheet: `app/src/main/java/com/tracmio/app/ui/nativeapp/TransactionsAndAddEditModal.kt`
- App shell and bottom navigation: `app/src/main/java/com/tracmio/app/ui/nativeapp/NativeTracmioApp.kt`
- Search the repository for the actual dashboard composable, theme studio route, animation preference models, brand badge, launcher assets, and reminder scheduler before changing anything. Do not assume a guessed filename exists.
- Existing integration work is in PR #33; this handoff branch is PR #34. Read both diffs and the latest branch heads before editing.

## Visual direction: Aurora Teal, refined and human-designed

Create a coherent, production-quality personal finance interface. Keep the Tracmio brand and Aurora identity, but reduce visual noise. The UI should feel intentionally designed by a careful product team, not like a generic AI-generated dashboard.

### Design tokens

- Background: deep ink/navy with subtle teal undertones. Use restrained gradient depth, not a bright glow behind every element.
- Primary: vivid but readable teal/mint. Secondary accents: violet only for selected analytical emphasis; green for income/success; coral/red for expense/destructive actions; amber for caution.
- Cards: consistent 18–24 dp corner radii, subtle borders, restrained elevation, consistent internal padding. Avoid nested cards inside cards unless the hierarchy needs it.
- Typography: use the existing type system. Establish clear title, section, label, amount and helper-text levels. Avoid all-caps on long labels, tiny text, and inconsistent font weights.
- Spacing: use a consistent 4/8 dp rhythm. Align card edges, section headings, fields, chips and bottom navigation.
- Icons: use a consistent Material Symbols/Material Icons family with consistent stroke/weight/size and meaningful content descriptions. Replace emoji used as functional icons. Keep emoji only in user-generated text or where genuinely appropriate.
- Accessibility: maintain readable contrast, minimum touch targets, TalkBack labels, scalable text, keyboard visibility, edge-to-edge insets and reduced-motion support.
- Motion: short, purposeful transitions only. Respect Android's system animator/reduced-motion setting. Never make essential information depend on animation.

## Required screen refinements

### 1. Launcher icon, brand badge and welcome screen

- Inspect the current vector/raster logo source and all adaptive icon layers. Correct the bar chart and rising arrow artwork, proportions, centering and safe-zone padding. Ensure the arrow is not clipped by circle/squircle masks.
- Make launcher foreground, background, monochrome icon, notification small icon, in-app brand badge and splash artwork consistent. Do not draw unrelated alternate logo versions.
- Welcome screen must be an opaque, deliberate first-run surface. The underlying Home screen must not show through the welcome card or compete with it.
- Keep the existing name, currency and Home-layout choices. Make the scroll area usable on small phones and with the keyboard open. Keep the primary CTA visible/reachable and give it a strong enabled/disabled state.
- Make the logo and entrance motion subtle; avoid perpetual large pulsing rings. Respect reduced motion.

### 2. Home dashboard

Use the supplied Home screenshots as the structure reference, not as exact pixel-perfect content:
- Brand row with logo/name, privacy/visibility control and Add action.
- Greeting and a clear Overview heading with Customize action.
- One strong Total Balance hero with separate Income and Expense summaries.
- Safe-to-Spend card with clear labels and a short explanation of how the value is calculated.
- Monthly Pace with current period, spent/target values, and an honest no-budget state. Never invent a default budget or fabricate financial values.
- Quick Stats in a consistent 2×2 grid, Recent Transactions, and Accounts & Wallets.
- Keep the existing bottom navigation and quick-add action. Respect the current dashboard customization and compact/focus layout preferences.
- Fix clipping, horizontal overflow, uneven card heights, crowded labels, excessive empty space and overlapping bottom navigation.

### 3. Add Transaction and transaction list

- Preserve the existing transaction types and behavior: Income, Expense, Transfer, Borrow and Lend.
- Replace emoji or inconsistent icons with a stable semantic icon mapping for each type, category, account, payment method and action. The same concept must use the same icon everywhere.
- Make the selected type visually unmistakable without making the other options look disabled.
- Improve amount entry, calculator affordance, account selection, category/subcategory selection, payment method, notes/tags, due date and receipt attachment layout.
- Use responsive rows that wrap on narrow screens; no clipped labels or sideways scrolling for essential controls.
- Distinguish destructive actions from normal actions. Provide clear validation and error text. Preserve transfer pairing and Borrow/Lend person-ledger semantics.
- Do not change financial calculations or transaction persistence merely to achieve a visual result.

### 4. Daily Expense Check-In reminder

- Explain in plain language: “Choose the time when Tracmio should remind you to review today's spending. This reminder is scheduled on this device.”
- Replace manual hour/minute editing with a native Material 3 time picker or the project's existing time-picker component. Display the selected time in localized 12/24-hour format.
- Provide clear steps: turn reminder on, choose time, preview notification, save schedule. Make Save state and scheduling feedback obvious.
- Add accessible labels and helper text; handle notification permission denial gracefully and explain how to enable it in Android settings.
- Show the saved schedule and enabled/disabled state accurately. Do not claim a reminder is scheduled if the scheduler reports failure.
- Preserve exact-alarm/inexact scheduling policy, boot rescheduling and notification action behavior.

### 5. Reports & Charts

- Audit every chart's data source, period filter, date boundaries, aggregation, category mapping, income/expense selection and empty state before changing its visuals.
- Use one consistent report header, period selector and date-range control. Clearly show the active period and exact date span.
- Charts need readable axes, units, labels, legends, tooltips/details, category colors and no clipped/rotated text that becomes unreadable.
- Do not show flat placeholder lines or example values as real data. Empty datasets must show a useful empty state.
- Make totals reconcile with the transaction ledger and selected date range. Keep paise precision and avoid Double-only financial aggregation.
- Make export controls obvious and ensure the exported range matches the report currently shown. Preserve CSV/XLSX/PDF export behavior.
- Make long report pages scroll naturally without content hidden behind the bottom navigation.

### 6. Themes Studio and animation page

- Inspect current navigation and preference state first. The user reports the animation page is missing; determine whether the animation controls exist but are hidden, not routed, or rendered below the fold.
- Provide a clear Themes Studio with separate tabs/sections for **Themes**, **Glass Style**, **Motion**, and **Wallpaper** if those features already exist in the model. Do not create duplicate preference systems.
- Motion page should show available existing animation presets with a short preview and selected state. Add a global Reduce Motion option that respects Android accessibility settings.
- Preview must be temporary until Apply; Cancel/Back must not persist accidental changes. Preserve current theme and animation preference keys.
- Show a live preview and clear active state. Ensure all cards and controls fit small screens and are scrollable.

### 7. Consistency across the app

- Apply shared components for section headers, cards, chips, buttons, form fields, empty states, confirmation dialogs and icon badges.
- Use the same icon language and spacing across Home, Accounts, Transactions, Tools, Settings and Reports.
- Fix status/navigation bar contrast, IME/keyboard insets, bottom dock overlap, small-device layout and large-font layout.
- Avoid ornamental text, fake data, placeholder controls, dead buttons and misleading success states.

## Implementation process

1. Fetch latest `main`, PR #33, PR #34 and the working branch. Record the exact base and head SHAs. Do not overwrite concurrent work.
2. Inventory current Compose screens, route handlers, theme/animation preference keys, icons/assets, reminder scheduler, report calculators and relevant tests.
3. Make a screen-by-screen issue list with exact file paths and the cause of each defect. Distinguish a real bug from a screenshot-only appearance concern.
4. Implement the smallest safe set of UI changes. Reuse existing ViewModels, state, repositories and components. No data-layer refactor unless a demonstrated defect requires it.
5. Add or update Compose/Robolectric tests for route visibility, selected icon semantics, welcome CTA, reminder time selection, theme/motion navigation, report empty state and filter consistency.
6. Run the checked-in Gradle wrapper tasks:
   `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:compileReleaseKotlin`
   Also run any focused tests added. If the environment cannot run them, state that clearly and provide the exact commands.
7. Review the final diff for accidental data-contract, permission, signing, migration, dependency or unrelated file changes.
8. Capture actual emulator screenshots if an emulator is available. Never fabricate screenshots or claim device validation without it.
9. Update this handoff with implemented files, deleted files (or “None”), tests and results, outstanding device checks, commit SHA and PR URL.

## Definition of done

- Existing features and user data remain intact.
- All requested UI areas are reviewed and any implemented change has a clear before/after rationale.
- No placeholder chart data, dead controls, clipped essential content or fake reminder success.
- Launcher branding is consistent across adaptive icon, splash and in-app badge.
- Animation controls are reachable and have preview/apply behavior.
- Report totals and periods reconcile with source transactions.
- CI passes on the exact final commit, or failures are reported precisely.
- Physical-device checks are explicitly marked pending until actually performed.

## Final response required from the coding agent

Provide:
- Branch, base SHA, final SHA and PR link.
- Exact list of changed files and what changed in each.
- Exact list of deleted files and reason; say “None” if no deletions.
- Commands run and pass/fail results.
- CI run link and exact-head status.
- APK link only if an artifact was actually produced by the final commit; label debug vs release.
- Remaining manual device checks.
- Any issue intentionally left unchanged and why.

**Polished master instruction:** Make Tracmio feel like a carefully crafted, reliable offline-first finance app. Improve the design without changing the financial truth, user data, privacy guarantees or established product behavior. Favor clarity, consistency, restraint and accessibility over visual effects. Inspect first, make minimal evidence-based changes, test, and document everything.
