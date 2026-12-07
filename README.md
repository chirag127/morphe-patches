

# Morphe Patches — chirag127

[![License: GPL-3.0-or-later](https://img.shields.io/badge/license-GPL--3.0--or--later-blue?style=flat-square)](./LICENSE)
[![GitHub stars](https://img.shields.io/github/stars/chirag127/morphe-patches?style=flat-square)](https://github.com/chirag127/morphe-patches/stargazers)
[![Last commit](https://img.shields.io/github/last-commit/chirag127/morphe-patches?style=flat-square)](https://github.com/chirag127/morphe-patches/commits/main)
[![Build & release](https://github.com/chirag127/morphe-patches/actions/workflows/build-and-release.yml/badge.svg)](https://github.com/chirag127/morphe-patches/actions/workflows/build-and-release.yml)
[![Kotlin](https://img.shields.io/badge/Kotlin-JDK%2021-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)

> ⭐ If this bundle is useful, please **star the repo** — it helps others find it.

## Chrome additions

All Android app patches remain in this single repository. It is registered as
the workspace submodule `repos/own/public/morphe-patches`.

- [Chrome DNS-ad whitespace cleanup](chrome/README.md): integrated cosmetic
  cleanup on this development branch, alongside your existing DNS filtering.
  Android behavior remains unverified; release v1.7.0 has only the standalone companion.
- [Chrome patch research](docs/chrome-research.md): reviewed upstream projects,
  side-by-side installation, MicroG sign-in, password/autofill evidence, and
  remaining native-integration requirements.

The native source includes four patches reused from the MIT-licensed
`matthewclso/chrome-morphe` revision `c927ce7593f3c80eabe8d58067feab7d02e7c0d8`:

| Patch | Default | Purpose |
| --- | --- | --- |
| Chrome customization | Enabled | Settings, Incognito switch, remembered mode, black theme and bottom controls |
| Android autofill | Disabled | System-provider autofill in regular tabs only |
| MicroG sign-in | Disabled | Optional Morphe MicroG account integration |
| Separate Chrome Morphe installation | Disabled | Side-by-side package identity; also a customization dependency |

All four target **Chrome 153.0.8010.53 / 801005304 / ARM64** only.
Customization includes separate installation as a dependency. Use Morphe MicroG
7.1.1 or newer for sign-in and follow the linked upstream setup instructions.
The development integration embeds cleanup without a separate userscript host;
the standalone companion still requires one. The exact APK was
patched, signed and installed alongside stock Chrome on Android emulators.
Selected native controls passed smoke checks, but both stock and patched Chrome
encountered emulator native crashes. Full device acceptance and sync parity
remain blocked; see the [Android test report](docs/chrome-android-acceptance.md).

## What this is

Unofficial Morphe/ReVanced-lineage patch bundle for ~30 Android apps, targeting Poco F7 (HyperOS 3 / Android 15) but device-agnostic across Android 12+. GPL-3.0-or-later.

This repo produces a single `.mpp` (Morphe patch bundle) you feed to Morphe Manager. Patches strip ads, unlock Pixel-exclusive apps on non-Pixel hardware, override themes, and add small quality-of-life features on top of Piko/Morphe/Rushi/Hoodle patch stacks.

Nothing here is affiliated with ReVanced, Morphe, or any of the upstream authors we subtree from. This is a personal fork bundle — use at your own risk.

---

## How it fits together

```mermaid
flowchart TD
    subgraph Upstream["upstream/ (10 subtreed bundles, manual sync)"]
        U1[Rushi · 89 apps]
        U2[Hoodle · 52 apps]
        U3[Piko · Twitter/X]
        U4[MorpheApp base framework]
        U5[…6 more]
    end
    subgraph OnTop["app/chirag127/ (our patches: on-top/ + targets/)"]
        P1[Truecaller · 20 patch files incl. all-in-one]
        P2[Pixel-app device-check bypass]
        P3[YouTube / GitHub / News layers]
    end
    Upstream --> PREC{PatchPrecedence.kt\nconflict resolution}
    OnTop --> PREC
    PREC --> GRADLE["./gradlew :patches:buildAndroid\n(JDK 21)"]
    GRADLE --> MPP["patches-&lt;version&gt;.mpp"]
    MPP --> MM[Morphe Manager on device]
    APK[Official APK\napkmirror / apkpure] --> MM
    MM --> OUT[Signed patched APK installed]
```

---

## Installation (one-time setup)

1. **Install Obtainium** — [releases](https://github.com/ImranR98/Obtainium/releases) (or via F-Droid, or direct APK). Obtainium is the source-agnostic APK updater; we use it to keep Morphe Manager + the patched APKs fresh.
2. **Install Morphe Manager** — [releases](https://github.com/MorpheApp/morphe-manager/releases). This is the runner that consumes `.mpp` bundles and produces installable patched APKs.
3. **Grant Morphe Manager** the following permissions when it prompts:
   - Storage access (read APKs, write output)
   - Install unknown apps (needed to sign + install patched APKs)
   - Optional: notification access (progress toasts during long patches)
4. **(Optional) Magisk + MicroG spoof** — required only if you plan to patch apps that hard-check Play Integrity (some banking / streaming apps). For the current app coverage below, this is NOT required. Only Truecaller checks integrity and our patch removes that check.

---

## Auto-updated patched APKs (recommended)

The simplest flow: subscribe Obtainium to the pre-built releases repo and let it push updates.

**Obtainium subscribe URL:**

```
https://github.com/chirag127/morphe-releases
```

> **Note:** the releases repo is **private** per personal policy — request access via a GitHub issue on this repo (include your GitHub username) and you'll be added as a collaborator. The releases repo mirrors this repo's `.mpp` + pre-patched APKs per app per version.
>
> **Public alternative:** clone this repo, build the `.mpp` locally (see "Building from source" below), then use Morphe Manager to apply it against your own APKs. This is the always-available path and does not require repo access.

Once subscribed, Obtainium will pull the latest patched APK on its normal schedule (default: daily). It will prompt on install because non-Play-Store APKs need user consent per install.

---

## Manual usage (advanced)

Prefer this route if you want per-patch control, or you want to avoid the releases repo entirely.

1. **Download the app's OFFICIAL APK** from a mirror site: [apkpure.com](https://apkpure.com) or [apkmirror.com](https://apkmirror.com). Get the exact version tag listed under the patch's `@CompatiblePackage` block. **Do NOT download modded / cracked / "premium unlocked" APKs floating around Telegram or shady sites** — those have their own tampering baked in and our fingerprints will not match. We only patch official APKs.
2. **Download the latest `.mpp`** from this repo's [Releases tab](https://github.com/chirag127/morphe-patches/releases). Look for the `patches-<version>.mpp` asset attached to the newest tag.
3. **Open Morphe Manager** on your device → tap the `+` in the top-right → **Import Patches** → select the `.mpp` you just downloaded.
4. **Import the APK** → **Select patches to enable** — see the per-app section below for which patches to toggle and their side-effects. Some patches (e.g. Truecaller's "remove device check") are required for the others in that app to work; others (e.g. Truecaller's "unlock premium") are opt-in.
5. **Apply patches** → **Sign + install**. Morphe Manager signs with its own debug key, so you cannot install over the Play Store version — uninstall the Play Store version first (backup your data if the app supports export).

---

## App coverage table

Legend for the **Status** column:

- **WORKING** — patch applies cleanly against the currently-listed version and produces a running app.
- **STUB** — patch scaffold + name are in the repo but fingerprints are pending (patch will no-op or fail-soft; safe to leave enabled while we wait for upstream).
- **BROKEN** — patch applies but the resulting app crashes on launch or a critical screen. Do NOT enable.

### Pixel-only apps (Poco F7 unlock)

| App | Package | Patches available | Notes | Status |
|---|---|---|---|---|
| Pixel Recorder | `com.google.android.apps.recorder` | Exact legacy startup-gate patch | Only 1.1.289058594 (11007013); emulator startup, record/save and playback controls tested; speech/transcription and POCO acceptance pending | EXPERIMENTAL - [test report](docs/pixel-apps-acceptance.md) |
| Google / Pixel Journal | `com.google.android.apps.pixel.aurelius` | Stock baseline tested; no patch needed for observed core flows | Original 2025.11.25.836536576 (30055) supports local create/edit/search on non-Pixel emulator; AI and POCO acceptance pending | NO PATCH IMPLEMENTED - [test report](docs/pixel-apps-acceptance.md) |
| Pixel Weather | `com.google.android.apps.weather` | Bypass device check | Uses Google's weather backend | BROKEN — crash on launch (no issue filed yet) |
| Pixel Screenshots | `com.google.android.apps.pixel.agent` | Bypass device check | On-device Gemini OCR | BROKEN — crash on launch (no issue filed yet) |
| Pixel Studio | `com.google.android.apps.pixel.creativeassistant` | Bypass device check | On-device image gen | BROKEN — crash on launch (no issue filed yet) |

These apps have separate compatibility requirements. Legacy Recorder's observed
startup rejection is a local Pixel system-feature check. A shared hardware
attestation cause has not been established. Patching a device check does not
establish transcription, AI, account backup, or other service availability.

### Truecaller (flagship)

| App | Package | Patches available | Notes | Status |
|---|---|---|---|---|
| Truecaller | `com.truecaller` | 20 patch files (19 atomic + `TruecallerAllPatch`) [GUESS] | Device-detection removal, ad removal, analytics kill, premium unlock, gold unlock, family-plan unlock, spam-badge always-on, caller-ID override, dialer skin unlock, backup unlock, WhoSearchedForMe unlock, contact-request unlock, ghost-call unlock, incognito unlock | WORKING — primary flagship patch |

The Truecaller stack is the most-tested surface in this bundle. All 21 patches are atomic — enable individually or all-at-once. Recommended set for daily use: `remove-device-check` + `remove-ads` + `unlock-premium` + `spam-badge-always-on`. The `unlock-gold` and `unlock-family` patches are on-by-default in the release build.

### News & code

| App | Package | Patches available | Notes | Status |
|---|---|---|---|---|
| Google News | `com.google.android.apps.magazines` | Ad-strip | Removes home-feed sponsored cards + article-body inline ads | STUB — fingerprints pending upstream |
| GitHub Android | `com.github.android` | AMOLED palette override, comment-surface theme | Palette works; comment-surface fingerprint still drifting per version | WORKING (palette) / STUB (comment surface) |

### YouTube proposals (not implemented)

These are unimplemented proposals, not working additions to a YouTube bundle.
The like/dislike patches have empty execution bodies and are disabled by default.
No upstream approval was verified for these three proposals. The previously
linked [Rushi request #182](https://github.com/rushiforai/morphe-patches/issues/182)
was withdrawn by its author and closed as not planned, with no maintainer comments.
That closure does not establish that the author was blocked.

| App | Package | Patches available | Notes | Status |
|---|---|---|---|---|
| YouTube | `com.google.android.youtube` | Like/dislike → auto-next | Proposed long-press action | STUB — no verified upstream approval |
| YouTube | `com.google.android.youtube` | Playlist download | Proposed bulk offline download | NOT IMPLEMENTED — no verified upstream approval |
| YouTube | `com.google.android.youtube` | Playlist total time | Proposed duration sum in playlist header | NOT IMPLEMENTED — no verified upstream approval |

### Social

| App | Package | Patches available | Notes | Status |
|---|---|---|---|---|
| Twitter / X | `com.twitter.android` | Piko-derived (ad-strip, chronological feed, undo tweet, hide promoted, custom download folder) | Layered on top of Piko | STUB |
| Instagram | `com.instagram.android` | Brosssh-derived (distraction-free feed, hide stories, hide reels, download button, ghost mode) | Layered on top of Brosssh | STUB |
| TikTok | `com.zhiliaoapp.musically` | icysymmetra-derived (region unlock, ad-strip, download unwatermarked, timer removal) | Layered on top of icysymmetra | STUB |
| Reddit | `com.reddit.frontpage` | Adobo-derived (ad-strip, old-Reddit UX polish, chat-tab hide, NSFW unlock) | Layered on top of Adobo | STUB |
| Snapchat | `com.snapchat.android` | Ghost-mode, save-to-camera-roll, streak-preserve | | STUB |
| WhatsApp | `com.whatsapp` | Anti-delete, read-receipt hide, view-once bypass | | STUB |
| LinkedIn | `com.linkedin.android` | Ad-strip, promoted-post hide, disable read receipts | | STUB |
| Threads | `com.instagram.barcelona` | Ad-strip, chronological feed | | STUB |
| Facebook | `com.facebook.katana` | Ad-strip, sponsored hide, story-view hide | | STUB |

### Media

| App | Package | Patches available | Notes | Status |
|---|---|---|---|---|
| Spotify | `com.spotify.music` | Ad-strip, unlimited skips, seek unlock, download unlock | | STUB |
| Prime Video | `com.amazon.avod.thirdpartyclient` | Ad-strip, X-Ray always on, subtitle override | | STUB |
| MIUI Music | `com.miui.player` | Ad-strip, disable analytics | | STUB |
| MIUI Weather | `com.miui.weather2` | Ad-strip, remove sponsored cards | | STUB |

### Productivity

| App | Package | Patches available | Notes | Status |
|---|---|---|---|---|
| Notion | `notion.id` | Unlock unlimited blocks, offline mode | | STUB |
| Todoist | `com.todoist` | Premium unlock (labels, filters, reminders) | | STUB |
| Any.do | `com.anydo` | Premium unlock (recurring tasks, subtasks) | | STUB |
| Moon+ Reader Pro | `com.flyersoft.moonreaderp` | Unlock Pro features on free version | | STUB |

### Shopping & travel

| App | Package | Patches available | Notes | Status |
|---|---|---|---|---|
| Amazon Shopping | `in.amazon.mShop.android.shopping` | Ad-strip, sponsored-strip, hide promoted-search | | STUB |
| Google Maps | `com.google.android.apps.maps` | Ad-strip on search, hide sponsored pins, hide promoted businesses | | STUB |

### Language learning

| App | Package | Patches available | Notes | Status |
|---|---|---|---|---|
| Duolingo | `com.duolingo` | Bufferk-derived Super Max unlock, streak spoof, ad-strip, hearts unlock | Layered on top of Bufferk | STUB |

---

## Known broken

The Pixel-app crashes are the only currently-tracked hard breakages. No GitHub issues are filed for them yet:

- Pixel Weather crash on launch (no issue filed yet)
- Pixel Screenshots + Studio crash on launch (shared root cause [GUESS]; no issue filed yet)

The historical hardware-attestation explanation is unverified. Pixel Recorder is no longer listed here: version 1.1.289058594 is EXPERIMENTAL
(see the table above). For Recorder, the reproduced stock exception is `Cannot start Recorder on unsupported device`
in `RecorderApplication.onCreate`; see the version-specific test report above.

---

## Fork strategy

This bundle subtrees 10 active upstream bundles under `upstream/` and layers our own patches under `patches/src/main/kotlin/app/chirag127/morphe/patches/` (`on-top/<upstream>/` for layers over an upstream bundle, `targets/<app>/` for standalone app patches). Subtrees are synced manually; no workflow pulls them (the only cron, in `build-and-release.yml`, builds and releases).

**Conflict resolution.** When two upstream bundles patch the same fingerprint (e.g. Rushi's YouTube ad-strip vs Hoodle's YouTube ad-strip, both live), an explicit precedence table in `patches/src/main/kotlin/app/chirag127/morphe/patches/shared/PatchPrecedence.kt` picks the winner per package. On-top patches ALWAYS win over upstream when the same fingerprint is patched twice.

**Subtreed bundles** (activity-ranked by patch count as of last audit):

1. **Rushi** — [rushiranpise/morphe-patches](https://github.com/rushiranpise/morphe-patches) — 89 apps, primary content source
2. **Hoodle** — [hoo-dles/morphe-patches](https://github.com/hoo-dles/morphe-patches) — 52 apps
3. **Hooman** — [arandomhooman/hoomans-morphe-patches](https://github.com/arandomhooman/hoomans-morphe-patches) — 41 apps
4. **kondratjev** — [kondratjev/morphe-patches](https://github.com/kondratjev/morphe-patches) — 14 apps (health / fitness cluster)
5. **androidtv-ajstrick** — [ajstrick81/morphe-androidtv-patches](https://github.com/ajstrick81/morphe-androidtv-patches) — 12 apps (Android TV cluster)
6. **MorpheApp** — [MorpheApp/morphe-patches](https://github.com/MorpheApp/morphe-patches) — 7 apps (base framework + reference impls)
7. **Bufferk** — [bufferk/morphe-patches](https://github.com/bufferk/morphe-patches) — 7 apps (Duolingo lineage)
8. **Adobo** — [jkennethcarino/adobo](https://github.com/jkennethcarino/adobo) — 7 apps (Reddit UX polish specialist)
9. **Brosssh** — [brosssh/morphe-patches](https://github.com/brosssh/morphe-patches) — 6 apps (Instagram distraction-free specialist)
10. **Piko** — [crimera/piko](https://github.com/crimera/piko) — 4 apps (Twitter/X specialist)

**Why subtree instead of submodule.** Subtrees flatten into our history so a single `.mpp` build works end-to-end without recursive checkouts. Submodules would force every consumer of the `.mpp` to also `--recurse-submodules` when cloning the repo, which is a foot-gun.

**Trust boundary.** We do not verify signatures on upstream commits. If any upstream repo is compromised, we absorb it on next auto-sync. Consider this before running the built `.mpp` against sensitive apps (banking, password managers). None of the currently-patched apps handle high-sensitivity data.

---

## Generated patch catalog

Generated from the compiled bundle during release; inclusion is not device acceptance.

<!-- PATCHES_START -->
> **[v1.7.1](https://github.com/chirag127/morphe-patches/releases/tag/v1.7.1)**&nbsp;&nbsp;•&nbsp;&nbsp;`main`&nbsp;&nbsp;•&nbsp;&nbsp;65 patches total
<details>
<summary>📦 com.reddit.frontpage&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [AdoboColorizeCommentIndentLines (STUB)](#adobocolorizecommentindentlines-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.reddit.frontpage. |  |

</details>

<details>
<summary>📦 in.amazon.mShop.android.shopping&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [AmazonShoppingRemoveSponsoredProducts (STUB)](#amazonshoppingremovesponsoredproducts-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on in.amazon.mShop.android.shopping. |  |

</details>

<details>
<summary>📦 Chrome&nbsp;&nbsp;•&nbsp;&nbsp;4 patches</summary>
<br>

**🎯 Supported versions:**

| 153.0.8010.53 |
| :---: |

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Android autofill](#android-autofill) | Allows Google's system autofill service in regular tabs only. Enable Autofill using another service in Chrome settings. Android autofill is disabled in Incognito. |  |
| [Chrome customization](#chrome-customization) | Morphe settings, Incognito toolbar switch, remembered browsing mode, black theme and true bottom controls. |  |
| [MicroG sign-in](#microg-sign-in) | Routes Chrome account sign-in through Morphe MicroG. Requires separate account setup in Morphe settings. |  |
| [Separate Chrome Morphe installation](#separate-chrome-morphe-installation) | Installs as Chrome Morphe alongside stock Chrome. Exact-build only. |  |

</details>

<details>
<summary>📦 com.duolingo&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [DuolingoStreakShieldSpoof (STUB)](#duolingostreakshieldspoof-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.duolingo. |  |
| [DuolingoSuperMaxUnlock (STUB)](#duolingosupermaxunlock-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.duolingo. |  |

</details>

<details>
<summary>📦 com.facebook.katana&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [FacebookRemoveSponsoredPosts (STUB)](#facebookremovesponsoredposts-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.facebook.katana. |  |

</details>

<details>
<summary>📦 com.github.android&nbsp;&nbsp;•&nbsp;&nbsp;5 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [GitHub — AMOLED comment surface (STUB)](#github-amoled-comment-surface-stub) | STUB: extend AMOLED theme to comment-card backgrounds. Depends on base AMOLED patch; ViewHolder fingerprints pending. |  |
| [GitHub — AMOLED dark theme (STUB)](#github-amoled-dark-theme-stub) | STUB: rewrite dark-theme backgrounds to true-black #000000. Resource-XML overrides pending; see file-level TODO. |  |
| [GitHub — all patches](#github-all-patches) | Enables AMOLED theme + comment surface + telemetry strip. Water-only; no behavior or network changes. |  |
| [GitHub — extended comment UX (STUB)](#github-extended-comment-ux-stub) | STUB placeholder for opt-in comment-UX enhancements (reactions summary, author-association badge, etc.). No behavior/network changes. |  |
| [GitHub — telemetry strip (STUB)](#github-telemetry-strip-stub) | STUB: no-op Firebase Analytics logEvent/setUserProperty/setUserId. No network interception; water-only. |  |

</details>

<details>
<summary>📦 com.google.android.apps.magazines&nbsp;&nbsp;•&nbsp;&nbsp;3 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Google News — all patches](#google-news-all-patches) | Enables every atomic Google News patch above. Toggle individual patches to opt out. |  |
| [Google News — hide sponsored article cards (STUB)](#google-news-hide-sponsored-article-cards-stub) | STUB: hide SPONSORED_ARTICLE_AD feed cards. Fingerprints not yet authored. |  |
| [Google News — remove ads (STUB)](#google-news-remove-ads-stub) | STUB: no-op ad-loader init methods for the news feed. Fingerprints not yet authored. |  |

</details>

<details>
<summary>📦 com.google.android.apps.maps&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [GoogleMapsAdStripDirections (STUB)](#googlemapsadstripdirections-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.google.android.apps.maps. |  |
| [GoogleMapsHideSponsoredPOIs (STUB)](#googlemapshidesponsoredpois-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.google.android.apps.maps. |  |

</details>

<details>
<summary>📦 com.instagram.android&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [InstagramHideReelsCompletely (STUB)](#instagramhidereelscompletely-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.instagram.android. |  |

</details>

<details>
<summary>📦 com.linkedin.android&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [LinkedInRemovePromotedPosts (STUB)](#linkedinremovepromotedposts-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.linkedin.android. |  |

</details>

<details>
<summary>📦 com.flyersoft.moonreaderp&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [MoonReaderObsidianExport (STUB)](#moonreaderobsidianexport-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.flyersoft.moonreaderp. |  |
| [MoonReaderReadingTimeTracker (STUB)](#moonreaderreadingtimetracker-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.flyersoft.moonreaderp. |  |

</details>

<details>
<summary>📦 com.twitter.android&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [PikoInlineThreadExpansion (STUB)](#pikoinlinethreadexpansion-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.twitter.android. |  |
| [PikoQuoteTweetWithoutRetweet (STUB)](#pikoquotetweetwithoutretweet-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.twitter.android. |  |

</details>

<details>
<summary>📦 com.google.android.apps.recorder&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

**🎯 Supported versions:**

| 1.1.289058594 |
| :---: |

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Pixel Recorder unlock (Poco F7)](#pixel-recorder-unlock-poco-f7) | Legacy Recorder 1.1.289058594 only: replace its Pixel startup requirement with a microphone check. Device feature acceptance is experimental. |  |

</details>

<details>
<summary>📦 com.google.android.apps.pixel.agent&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Pixel Screenshots unlock (Poco F7) — EXPERIMENTAL](#pixel-screenshots-unlock-poco-f7-experimental) | Bypass in-APK Pixel-only gates on Pixel Screenshots. AI indexing (on-device Gemini Nano) requires Tensor G3+ and will not work on Snapdragon. |  |

</details>

<details>
<summary>📦 com.google.android.apps.pixel.creativeassistant&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Pixel Studio unlock (Poco F7)](#pixel-studio-unlock-poco-f7) | Bypass in-APK Pixel-only gates on Poco F7. Uses narrowed fingerprints to avoid lifecycle-callback match. Server-side Play Integrity NOT bypassed. |  |

</details>

<details>
<summary>📦 com.google.android.apps.weather&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Pixel Weather unlock (Poco F7)](#pixel-weather-unlock-poco-f7) | Bypass in-APK Pixel-only gates on Pixel Weather for non-Pixel devices. |  |

</details>

<details>
<summary>📦 com.amazon.avod.thirdpartyclient&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [PrimeVideoRegionUnlock (STUB)](#primevideoregionunlock-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.amazon.avod.thirdpartyclient. |  |
| [PrimeVideoRemoveFreeTierAds (STUB)](#primevideoremovefreetierads-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.amazon.avod.thirdpartyclient. |  |

</details>

<details>
<summary>📦 com.snapchat.android&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [SnapchatRemoveAds (STUB)](#snapchatremoveads-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.snapchat.android. |  |
| [SnapchatSaveWithoutNotif (STUB)](#snapchatsavewithoutnotif-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.snapchat.android. |  |

</details>

<details>
<summary>📦 com.spotify.music&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [SpotifyNoAds (STUB)](#spotifynoads-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.spotify.music. |  |
| [SpotifyPremiumUnlock (STUB)](#spotifypremiumunlock-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.spotify.music. |  |

</details>

<details>
<summary>📦 com.instagram.barcelona&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [ThreadsDistractionFree (STUB)](#threadsdistractionfree-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.instagram.barcelona. |  |
| [ThreadsNoAds (STUB)](#threadsnoads-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.instagram.barcelona. |  |

</details>

<details>
<summary>📦 com.zhiliaoapp.musically&nbsp;&nbsp;•&nbsp;&nbsp;1 patch</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [TikTokIndiaRegionUnlock (STUB)](#tiktokindiaregionunlock-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.zhiliaoapp.musically. |  |

</details>

<details>
<summary>📦 com.truecaller&nbsp;&nbsp;•&nbsp;&nbsp;20 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Truecaller — GMS sign-in bypass](#truecaller-gms-sign-in-bypass) | Forces SMS-based OTP verification instead of GMS SmsRetriever, fixing sign-in on re-signed APKs. |  |
| [Truecaller — Google Drive sync fix (STUB)](#truecaller-google-drive-sync-fix-stub) | STUB (requires MicroG-RE): restore Google Drive backup / sync on re-signed APKs. Fingerprints not yet discovered. |  |
| [Truecaller — Premium unlock](#truecaller-premium-unlock) | Unlocks premium features (GOLD tier + all features + block server revocation + block expired-notification worker). |  |
| [Truecaller — all patches](#truecaller-all-patches) | Enables every atomic Truecaller patch above. Toggle individual patches to opt out. |  |
| [Truecaller — disable contact upload (STUB)](#truecaller-disable-contact-upload-stub) | STUB: prevent local contact book from being uploaded to Truecaller servers. Fingerprints not yet discovered. |  |
| [Truecaller — disable telemetry](#truecaller-disable-telemetry) | Disables AppStartTracker and other telemetry points. |  |
| [Truecaller — disable update check](#truecaller-disable-update-check) | Disables the in-app update check / update nag. |  |
| [Truecaller — hide Assistant tab](#truecaller-hide-assistant-tab) | Hides the Assistant tab from the bottom navigation bar. |  |
| [Truecaller — hide Family Protection button](#truecaller-hide-family-protection-button) | Hides the Family Protection button from the bottom navigation bar. |  |
| [Truecaller — hide Get Premium banners](#truecaller-hide-get-premium-banners) | Immediately finishes the full-screen paywall activity so promotional banners never render. |  |
| [Truecaller — hide Premium from settings](#truecaller-hide-premium-from-settings) | Hides the Premium options from the settings and user details pages. |  |
| [Truecaller — hide Premium tab](#truecaller-hide-premium-tab) | Hides the Premium tab from the bottom navigation bar. |  |
| [Truecaller — hide Premium upgrade UI](#truecaller-hide-premium-upgrade-ui) | Kills paywall activity onCreate as a safety-net when Premium unlock is enabled. |  |
| [Truecaller — hide Scams tab](#truecaller-hide-scams-tab) | Hides the Scams tab from the bottom navigation bar. |  |
| [Truecaller — mock Premium badge only](#truecaller-mock-premium-badge-only) | Paints the Premium badge in UI without unlocking features (cosmetic-only variant of Premium unlock). |  |
| [Truecaller — region unlock (STUB)](#truecaller-region-unlock-stub) | STUB: unlock region-locked features. Fingerprints not yet discovered. |  |
| [Truecaller — remove Premium UI (nav drawer + tab)](#truecaller-remove-premium-ui-nav-drawer-tab) | Hides bottom-nav Premium tab + PremiumNavDrawerItemView (sets GONE in onAttachedToWindow). |  |
| [Truecaller — remove ads](#truecaller-remove-ads) | No-ops after-call ad update sites (Lcom/truecaller/acs/ui/baz;->Rh and Ltw1/f;->Th). |  |
| [Truecaller — strip outbound SMS watermark (STUB)](#truecaller-strip-outbound-sms-watermark-stub) | STUB: remove the "Sent via Truecaller" trailer from outbound SMS. Fingerprints not yet discovered. |  |
| [Truecaller — strip third-party analytics + ad SDKs](#truecaller-strip-third-party-analytics-ad-sdks) | No-ops third-party telemetry, ad-network, and tracking SDK init calls (Clarity, CleverTap, AppsFlyer, Moloco, HMS, Freshchat, InMobi, Appnext, Vungle, Fyber, Mintegral, IronSource, HyBid, MLKit, Presence stream). |  |

</details>

<details>
<summary>📦 com.whatsapp&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [WhatsAppDualAccount (STUB)](#whatsappdualaccount-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.whatsapp. |  |
| [WhatsAppReadReceiptSpoof (STUB)](#whatsappreadreceiptspoof-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.whatsapp. |  |

</details>

<details>
<summary>📦 com.google.android.youtube&nbsp;&nbsp;•&nbsp;&nbsp;2 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [YouTubeDislikeAutoNext (STUB)](#youtubedislikeautonext-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.google.android.youtube. |  |
| [YouTubeLikeAutoNext (STUB)](#youtubelikeautonext-stub) | STUB placeholder. Real behavior authored after disassemble.yml runs on com.google.android.youtube. |  |

</details>

<details>
<summary>🌐 Universal&nbsp;&nbsp;•&nbsp;&nbsp;3 patches</summary>
<br>

| 💊&nbsp;Patch | 📜&nbsp;Description | ⚙️&nbsp;Options |
|----------|----------------|-----------|
| [Force hasSystemFeature true (narrow)](#force-hassystemfeature-true-narrow) | Return true from public static boolean methods calling PackageManager.hasSystemFeature with a String arg. Narrow-scoped to avoid lifecycle callbacks. |  |
| [Spoof Pixel model check (narrow)](#spoof-pixel-model-check-narrow) | In-APK utility methods checking Pixel model return true. Narrow-scoped to avoid lifecycle callbacks. |  |
| [Strip root detection (narrow)](#strip-root-detection-narrow) | Force public static boolean methods referencing "Magisk" to return false. Narrow-scoped. |  |

</details>

<!-- PATCHES_END -->

## Building from source

**Prerequisites**

- **JDK 21** — the Morphe Gradle plugin requires exactly 21 (not 17, not 22). On Windows, [Temurin 21](https://adoptium.net/temurin/releases/?version=21) works. Verify with `java -version` → should read `openjdk version "21.x.x"`.
- **Gradle 9.6.1** (pinned by the wrapper) — the wrapper (`./gradlew`) ships with the correct version; you don't need a system Gradle.
- **GITHUB_TOKEN env var** with `read:packages` scope — the Morphe Gradle plugin lives on GitHub Packages and requires auth even for public reads. Create at [github.com/settings/tokens](https://github.com/settings/tokens) → generate classic token → check `read:packages` → set `GITHUB_TOKEN=ghp_...` in your shell environment.
- **npm** (Node.js) — used for the release-tooling scripts (not the Gradle build itself); the repo ships `package-lock.json`.

**Build steps**

```sh
git clone https://github.com/chirag127/morphe-patches.git
cd morphe-patches
npm install
./gradlew :patches:buildAndroid
```

Output lands at `patches/build/libs/patches-<version>.mpp`. Copy this to your device (ADB, Syncthing, Nearby Share, whatever) and import via Morphe Manager → Import Patches.

**Rebuilding after changing a patch.** `./gradlew :patches:buildAndroid` again — Gradle handles incremental compilation. First build takes ~2 minutes on cold cache; subsequent builds are ~15 seconds.

**Running tests** — there are no Gradle unit tests (`patches/` and `extensions/` have no `src/test`), so `./gradlew test` runs nothing useful; the patch itself is tested in production by applying against real APKs.

---

## Contributing

**New patch shape.** Write an app-specific fingerprint + patch in `patches/src/main/kotlin/app/chirag127/morphe/patches/targets/<app>/<Patch>.kt`, or, when it layers on an upstream bundle, in `.../patches/on-top/<upstream>/<Patch>.kt`.

Template:

```kotlin
@Suppress("unused")
val myFeaturePatch = bytecodePatch(
    name = "My feature",
    description = "One-sentence description shown in Morphe Manager UI.",
) {
    compatibleWith("com.example.app"("1.2.3"))

    val fingerprint by fingerprint {
        // fingerprint definition
    }

    execute {
        try {
            val method = fingerprint.method
            // patch bytecode
        } catch (e: PatchException) {
            // fail-soft — log and continue, do not hard-fail the whole bundle
            println("[my-feature] skip: ${e.message}")
        }
    }
}
```

**Fail-soft rule.** New patches should wrap its bytecode-mutation section in `try/catch(PatchException)` so a fingerprint drift on one app doesn't hard-fail the entire `.mpp` build. Not all existing patches follow it yet (for example `on-top/adobo/AdoboColorizeCommentIndentLinesPatch.kt`, `on-top/bufferk/DuolingoSuperMaxUnlockPatch.kt`, `on-top/piko/PikoQuoteTweetWithoutRetweetPatch.kt`, `targets/amazonshopping/AmazonShoppingRemoveSponsoredProductsPatch.kt`). This is the pattern the Truecaller patches use — see `patches/src/main/kotlin/app/chirag127/morphe/patches/targets/truecaller/` for the reference shape.

**Fingerprints.** Prefer opcode-list fingerprints over string-literal fingerprints when possible — string literals get obfuscated across versions and break your patch on every app update; opcode lists are more stable.

**Feature requests.** Check the upstream's scope and existing issues before filing a focused request. The old cross-bundle request [#182](https://github.com/rushiforai/morphe-patches/issues/182) was withdrawn; it is not an active request or an approval.

**Pull requests.** Prefixed conventional commits: `feat(<app>): add <patch>`, `fix(<app>): repair <patch> against <version>`, `chore(subtree): sync <upstream>`. One patch per PR. Include the target APK version + a before/after screenshot when the patch has visible UI effect.

---

## License

**GPL-3.0-or-later.** See [LICENSE](./LICENSE) for the full text and [NOTICE](./NOTICE) for third-party attributions.

The GPL-3.0 §7c fork-name-restriction obligation is met by the ReVanced → Morphe rename applied by the base Morphe bundle. Downstream forks of THIS repo must retain the "Morphe" name lineage; a further rename would require another §7c-compliant relabelling.

**No warranty.** Patched APKs may violate the target app's Terms of Service and may result in your account being flagged, throttled, or banned. Use on throwaway accounts first. We accept no liability for account loss, device damage, or data loss.

---

## Credits

Every upstream bundle we subtree, in reverse-dependency order:

- **[MorpheApp/morphe-patches](https://github.com/MorpheApp/morphe-patches)** — base framework, Gradle plugin, reference implementations. Everything here depends on this.
- **[ReVanced/revanced-patches](https://github.com/ReVanced/revanced-patches)** — lineage ancestor of the entire Morphe ecosystem. Morphe is a rebrand fork of ReVanced-patches to comply with the ReVanced trademark posture.
- **[rushiranpise/morphe-patches](https://github.com/rushiranpise/morphe-patches)** — 89 apps, primary content source. Most of the useful non-YouTube patches in this bundle come from Rushi.
- **[hoo-dles/morphe-patches](https://github.com/hoo-dles/morphe-patches)** — 52 apps. Overlaps Rushi on many surfaces; Hoodle is the secondary source when Rushi is behind on a version.
- **[arandomhooman/hoomans-morphe-patches](https://github.com/arandomhooman/hoomans-morphe-patches)** — 41 apps. Independent maintainer, unique coverage of some niche apps.
- **[kondratjev/morphe-patches](https://github.com/kondratjev/morphe-patches)** — 14 apps, health / fitness cluster (Google Fit, Samsung Health, Strava).
- **[ajstrick81/morphe-androidtv-patches](https://github.com/ajstrick81/morphe-androidtv-patches)** — 12 apps, Android TV cluster (Prime Video TV, YouTube TV, Google TV).
- **[bufferk/morphe-patches](https://github.com/bufferk/morphe-patches)** — 7 apps, Duolingo lineage. Super Max unlock originates here.
- **[jkennethcarino/adobo](https://github.com/jkennethcarino/adobo)** — 7 apps, Reddit UX polish specialist. Old-Reddit-style patches for the modern Reddit app.
- **[brosssh/morphe-patches](https://github.com/brosssh/morphe-patches)** — 6 apps, Instagram distraction-free specialist. Hide-reels, hide-stories, ghost-mode.
- **[crimera/piko](https://github.com/crimera/piko)** — 4 apps, Twitter/X specialist. Reference for Twitter patches; no YouTube base integration is established here.
- **[binarymend/morphe-patches](https://github.com/binarymend/morphe-patches)** — generalist maintainer, wide but shallow coverage. Fingerprint-diversity source.
- **[andronedev/morphe-patches](https://github.com/andronedev/morphe-patches)** — experimental patches, high-churn. Watched but not subtreed by default.
- **[anddea/revanced-patches](https://github.com/anddea/revanced-patches)** — RVX active fork. Alternative lineage; watched for patches that ReVanced-mainline drops.

Thanks to every maintainer above for the work they do in the open. Every patch in this bundle rests on the shoulders of theirs.

---

## Contact

Issues, feature requests, or a request for access to the private releases repo: file a [GitHub issue](https://github.com/chirag127/morphe-patches/issues). Please include your Android version, device model, target app + version, and (for bug reports) a Morphe Manager log or `logcat` output around the crash.

No email / no Telegram / no Discord — issues on this repo are the only support surface.

## Hire me

I am Chirag Singhal, a software engineer at TCS in India. I build free, open APIs, MCP servers and browser extensions at [oriz.in](https://oriz.in). I am available for hire.

- Email: <chirag@oriz.in>
- Resume: [me.oriz.in/resume](https://me.oriz.in/resume)
- Portfolio: [me.oriz.in](https://me.oriz.in)
- LinkedIn: [linkedin.com/in/chirag127](https://www.linkedin.com/in/chirag127/)
- GitHub: [github.com/chirag127](https://github.com/chirag127)

<details>
<summary>More links</summary>

- Open source work: [me.oriz.in/work/open-source](https://me.oriz.in/work/open-source)
- npm packages: [npmjs.com/~chirag127](https://www.npmjs.com/~chirag127)
- X: [x.com/singhal127](https://x.com/singhal127)
- YouTube: [youtube.com/@ChiragSinghal127](https://www.youtube.com/@ChiragSinghal127)
- Sponsor my work: [GitHub Sponsors](https://github.com/sponsors/chirag127) or [Buy me a coffee](https://buymeacoffee.com/chirag127)

</details>

## Project knowledge

Agent and maintainer notes live in [okf/index.md](okf/index.md). Chrome cleanup checks: `cd chrome && npm run check` and `npm test`.
