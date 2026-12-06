# Repository cleanup record

## Scope

Safe cleanup only. Preserve all application source, resources, Gradle configuration, Room schemas and migrations, SQLCipher/Keystore code, backup/restore formats, tests, assets used by the app, and Git history.

## Inspected findings

- `README.md` advertised versionCode 30 while the candidate Gradle configuration sets versionCode 31.
- `TRACMIO_EMD_PRD_v16.13.md` also contained the stale versionCode 30 value and an outdated fixed theme-count statement.
- `TRACMIO_16_13_MISSING_FEATURES_AUDIT.md` contains older findings that conflict with later implementation work. It is retained, not deleted, and marked as a historical snapshot.
- `TRACMIO_UI_UX_MASTER_SPEC.md` and the `public/assets/aistudio/` reference material are retained as design/reference history. Their presence alone is not evidence that they are safe to delete.
- Build output and local machine files are already excluded by `.gitignore` patterns such as `**/build/`, `.gradle/`, `local.properties`, APK/AAB files, logs, and temporary files.

## Changes made on this branch

1. Correct README version metadata to versionName 16.13 / versionCode 31.
2. Update README build instructions to use the repository Gradle wrapper and include unit tests, lint, debug APK assembly, and release Kotlin compilation.
3. Correct the EMD versionCode to 31 and remove its stale fixed theme-count claim in favor of the source-of-truth theme catalog.
4. Add a warning to the old missing-features audit explaining that it is historical and must be checked against current source before action.
5. Add hidden project history under `.tracmio/`.

## Deletions

**None.** No file deletion or destructive cleanup was justified by the available inspection. No generated artifact was found to be both tracked and demonstrably unused in the inspected evidence.

## Protected areas

No changes to Kotlin application logic, Room schema/version/migrations, SQLCipher, Android Keystore, App Lock, backup/restore contracts, Android manifest permissions, signing configuration, user data, or Git history.

## Follow-up before any deletion

A complete tracked-file inventory and reference scan is required before removing any candidate asset/document. Build outputs should remain ignored rather than committed. Secrets, if ever discovered, must be rotated and removed from active history only through a separately approved security process; this cleanup does not rewrite history.
