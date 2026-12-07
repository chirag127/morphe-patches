---
type: Architecture
description: Layout and data flow of the Morphe patch bundle repository.
tags: [morphe, android, gradle, kotlin, chrome]
generated: {by: claude-code, at: 2026-12-07}
---

# Architecture

- `patches/`: Gradle module with Kotlin patches. Own code is under `patches/src/main/kotlin/app/chirag127/` and `app/matthew/` (reused MIT Chrome patches). Under `app/chirag127/morphe/patches/`: `targets/<app>/` (standalone app patches), `on-top/<upstream>/` (layers over adobo, bufferk, brosssh, piko, morphe-youtube, icysymmetra; icysymmetra has no `upstream/` subtree) , `universal/` (build-fingerprint spoof, hasSystemFeature bypass, root-detection strip) and `shared/` (`PatchPrecedence.kt`). `settings.gradle.kts` still names the root project `morphe-patches-template` (template leftover). `util/PatchListGenerator.kt` generates the patch list.
- `extensions/chrome/`, `extensions/extension/`: Gradle extension modules bundled with patches.
- `upstream/`: subtreed third-party bundles (rushi, hoodle, piko, morphe-upstream, and others).
- `chrome/`: Node DNS-ad whitespace cleanup userscript and its Playwright tests; `chrome/android/` holds device probes (`device.py`, `hosted_probe.py`) and `evidence/`.
- `tools/pixel/`: Recorder regression harness (`recorder_regression.py`, `RecorderFixture.java`).
- `docs/`: Chrome research, Chrome and Pixel acceptance reports.
- `patches-list.json`, `patches-bundle.json`: generated catalog files.
- `.github/workflows/`: build-and-release (daily cron), verify, release, megalinter, chrome-cleanup, chrome-hosted-probe, disassemble, gen-keystore and open_pull_request. No workflow syncs `upstream/` subtrees.

The build uses the `app.morphe.patches` Gradle plugin 1.3.4 from GitHub Packages. Output is one `.mpp` bundle for Morphe Manager. Version is set in `gradle.properties` (1.7.0 at time of writing).
