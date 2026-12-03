---
type: Reference
description: Chrome cosmetic companion and native integration evidence boundaries.
sources:
  - id: acceptance
    resource: https://github.com/chirag127/morphe-patches/blob/main/docs/chrome-android-acceptance.md
    title: Exact-target Android emulator acceptance report
  - id: research
    resource: https://github.com/chirag127/morphe-patches/blob/main/docs/chrome-research.md
    title: Chrome source research
  - id: upstream
    resource: https://github.com/matthewclso/chrome-morphe/blob/c927ce7593f3c80eabe8d58067feab7d02e7c0d8/docs/MICROG.md
    title: Upstream account integration evidence
  - id: development
    resource: https://github.com/chirag127/morphe-patches/tree/chrome-native-cleanup/chrome/android/evidence/2026-12-03-cleanup
    title: Native cleanup development artifact verification
generated:
  by: "opencode/gpt-6-astra"
  at: "2026-12-03T08:39:20+00:00"
status: draft
---

# Chrome additions

Native Chrome source is vendored under `patches/src/main/kotlin/app/matthew/`
with its runtime under `extensions/chrome/`. The `chrome/` cosmetic
companion complements DNS filtering. Release v1.7.0 requires a separate
userscript runtime; the development branch embeds the shared cleanup script
through exact-build native hooks. Research and integration limits are recorded in
[the source review](../docs/chrome-research.md).[^research]

The reviewed upstream documents MicroG sign-in and bookmark synchronization.
This does not establish every Chrome sync feature or acceptance on this user's
device. Android acceptance remains pending.[^upstream]

The published v1.7.0 bundle was applied to the exact ARM64 APK and installed
alongside original Chrome on Android 15 and 16 emulators. Selected native
settings checks passed on Android 16. Both original and patched Chrome
exhibited native crashes under ARM translation; full acceptance, authenticated
sync, autofill boundaries and integrated Android cleanup remain
unverified. See the [test report](../docs/chrome-android-acceptance.md).[^acceptance]

Development source `e9f6292` compiled in CI and passed 14 desktop browser tests.
All four patches applied to the exact target. The final APK passed signature
and 16 KB ZIP-alignment checks and installed on Android 16. UI capture failed
and the renderer crashed under ARM translation, so Android feature acceptance
remains blocked. No account testing was performed and no new release was
published. This draft has no human verification.[^development]

[^research]: Chrome source research and integration boundary.
[^upstream]: Upstream MicroG implementation and acceptance report.
[^acceptance]: Local exact-target patching, emulator observations and blocked checks.
[^development]: Development artifact identities, patch results and signature evidence; not an Android feature pass.

<footer class="hire-me">
  <h3>Hire me</h3>
  <p>Chirag Singhal — building free, open APIs and tools.</p>
  <p class="hire-me__links">
    <a href="mailto:chirag@oriz.in" class="hire-me__primary">chirag@oriz.in</a> ·
    <a href="https://github.com/chirag127">GitHub</a> ·
    <a href="https://www.linkedin.com/in/chirag127/">LinkedIn</a> ·
    <a href="https://x.com/singhal127">X</a> ·
    <a href="https://www.youtube.com/@ChiragSinghal127">YouTube</a> ·
    <a href="https://www.instagram.com/chiragsinghal127/">Instagram</a> ·
    <a href="https://www.reddit.com/user/Far_Macaron_9910/">Reddit</a> ·
    <a href="https://buymeacoffee.com/chirag127">Buy me a coffee</a>
  </p>
</footer>
