# Tracmio 2.0 Fast-Track Baseline Audit

Audit base: `ui/aurora-dashboard-reference`  
Audit commit: `441e37dba519a0d9dacfbf937489f893126d62f6`  
Audit date: 2026-12-03

## 1. Current repository baseline

- Native Android application using Kotlin and Jetpack Compose.
- Application ID: `com.tracmio.app`.
- Current app version: `16.13`, version code `30`.
- Minimum SDK: 26; compile/target SDK: 35; Java target: 17.
- Single application module: `:app`.
- Existing UI uses a shared Aurora/Liquid Glass theme and native Compose screen modules.
- Current PR #8 remains open and draft. It contains a limited Quick Stats card styling change, not a complete app-wide redesign.
- CI for baseline commit `441e37dba519a0d9dacfbf937489f893126d62f6` completed successfully (workflow run #381).

## 2. Existing functionality to preserve

The repository README documents these existing feature groups:

- Dashboard, onboarding, Safe-to-Spend, Quick Stats and privacy/stealth controls.
- Accounts, wallets, allocations, reconciliation, credit-card cycle details and transfers.
- Expense, income, borrow, lend and transfer transactions, receipts, filters and exports.
- Budgets, goals, loans, people/settlements, subscriptions and custom trackers.
- Reports, Financial X-Ray, Money Story, Spending DNA, Time Machine and calendar.
- Local reminders and offline backup/restore.

These are preservation requirements. Do not replace a working screen with a visual-only mock or remove a feature to simplify a redesign.

## 3. Data and security baseline

- Room database schema is currently version 10, with exported schema JSON and explicit migrations from versions 1 through 10.
- SQLCipher is configured for encrypted Room storage; database key material is handled through the existing secure preferences/Keystore flow.
- The manifest currently has no INTERNET or ACCESS_NETWORK_STATE permission. Preserve this offline-first property.
- The manifest disables Android cloud backup with `allowBackup=false`; use the app's explicit encrypted backup/restore flow.
- `MoneyPaise` provides integer-paise conversion and formatting helpers.
- `TransactionEntity` currently stores both `amount: Double` and `amountPaise: Long`; the latter defaults from the former. Audit all reads/writes before changing the model or schema. Do not remove legacy fields without a tested migration and reconciliation policy.
- Existing backup JSON exports both rupee and paise representations. Preserve compatibility with existing backups.

## 4. Existing quality checks

Relevant test sources present in the repository include:

- `FinancialCalculatorTest.kt`
- `TracmioAuditRemediationRobolectricTest.kt`
- `TracmioRestoredUiRobolectricTest.kt`
- `TracmioSecurityEngineTest.kt`
- `TracmioVaultRobolectricTest.kt`
- `TracmioDatabaseTest.kt`

Baseline CI run: [Build Tracmio APK #381](https://github.com/devilcharan1613/Tracmio/actions/runs/47121208402) — success.

Build command documented in README:

```bash
gradle :app:testDebugUnitTest assembleDebug
```

## 5. Fast-track implementation decisions

1. Keep the existing Room schema and current features unless a demonstrated defect requires a change.
2. Complete the Aurora redesign by reusing existing theme tokens and shared components. Refactor screens in place; do not rebuild the navigation or data layer unnecessarily.
3. Keep integer paise as the financial calculation standard, but first audit and test legacy Double compatibility.
4. Extend existing budgets, subscriptions, reporting, and intelligence code instead of creating duplicate systems.
5. Keep intelligence local and deterministic for the first personal-use release. Defer large on-device language models.
6. Every implementation batch must compile, pass relevant tests, and preserve backup/restore compatibility.
7. Produce and install a debug APK for personal use before spending time on optional polish.

## 6. Execution order

- Execution 1 — baseline audit: completed by this document and branch creation.
- Execution 2 — complete Aurora UI across existing screens and shared dialogs.
- Execution 3 — financial correctness, security and backup/restore verification.
- Execution 4 — budgets/net worth/recurring/reporting gaps, offline insights and release quality.
- Final — build, install and smoke-test the APK on the target phone.

## 7. Known verification boundary

This audit is based on the repository files, tree, pull request and CI run listed above. It is not a claim that every feature has been manually exercised on a physical device. Physical-device smoke testing remains part of the final release gate.
