# Tracmio development history

This file is a compact, human-maintained project timeline. Git commits and pull requests remain the authoritative, complete history. This hidden folder is an organizational archive, not a security boundary: GitHub users with repository access can still view it.

## Project invariants

- Android application ID and namespace: `com.tracmio.app`.
- Offline-first operation. Do not add network permissions, cloud sync, analytics, or remote dependencies without an explicit product decision.
- Preserve Room database version 10, all entities, migration paths, SQLCipher encryption, Android Keystore handling, App Lock, backup formats, and existing user data contracts unless a separately reviewed migration is proven necessary.
- Financial calculations must use authoritative paise values where present, preserve exact decimal parsing, and fail safely on overflow or malformed inputs.
- Keep the Aurora visual identity and existing theme customization. Prefer coherent native Compose components, restrained motion, readable hierarchy, and accessible contrast over decorative effects.
- Never rewrite Git history or modify another contributor's branch as part of cleanup.

## Verified milestones

### 2026-12-06

- Repository default branch inspected: `main`.
- Main baseline recorded by the integration PR: `9b278ab564705c8ad84e01fa1ad1ecbc6446bade`.
- ChatGPT-owned integration branch: `chatgpt/integrated-release-candidate`.
- Integration candidate head: `9be213b5fbfbef02fa1c6c4865d3686f7e5ea26c`.
- Draft integration PR: [#33](https://github.com/devilcharan1613/Tracmio/pull/33).
- Exact-head GitHub Actions run [#497](https://github.com/devilcharan1613/Tracmio/actions/runs/47602113347) completed successfully. This is CI evidence only, not physical-device validation.
- Integration candidate includes paise-authoritative financial aggregation, decimal/overflow protections, transfer edit policy, backup restore validation, dashboard customization/onboarding preferences, Aurora theme additions, adaptive launcher branding, and reminder scheduling improvements. See PR #33 for the exact file-level diff and review history.
- A separate ChatGPT-owned final-polish branch was created from the integration candidate. No main or contributor branch was modified by this work.

## Ongoing review gates

- Review all Tools Hub catalog entries against their actual route handlers; reconcile the historic 24-entry catalog with any newer product request before adding or removing tools.
- Finish source-level checks for Borrow/Lend person balances, category/budget reassignment, account currency parsing, export period consistency, restore failure paths, and notification/SAF flows.
- Physical-device checks remain necessary for install/upgrade data preservation, launcher masking, splash/onboarding, camera and document pickers, App Lock/biometrics, notification delivery, keyboard/insets, accessibility, and theme rendering.
- Do not call the app release-ready until a release-signed build and device acceptance checks are complete.

## Change log for this branch

- Initial branch created from integration candidate commit `9be213b5fbfbef02fa1c6c4865d3686f7e5ea26c`.
- Hidden project history and repository cleanup records added.
- Documentation metadata is being aligned to the verified Gradle version (16.13 / versionCode 31).
- Historical audit retained and explicitly labelled as a snapshot. No application source, database schema, migrations, backups, signing material, or user data files are removed by this documentation cleanup.
