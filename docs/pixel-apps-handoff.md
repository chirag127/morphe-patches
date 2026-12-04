# Pixel apps continuation brief

Copy this task brief to an agent with access to the test artifacts and a connected
POCO F7. Read `docs/pixel-apps-acceptance.md` first for hashes and observed results.

## Task

Finish feature-by-feature verification of Pixel Recorder and Google/Pixel Journal
on POCO F7. Keep all patch code in this combined Morphe repository. Preserve
Chrome integration and its remaining Android acceptance. Do not infer service,
AI, transcription or sync success from installation, a visible toggle, or a
successful patch application. Do not promise a percentage of total coverage.

## Starting state

- Branch `chrome-native-cleanup`; Recorder implementation commit `63ff9e2`.
- Recorder exact target `com.google.android.apps.recorder`, version
  `1.1.289058594` / `11007013`. Opt-in patch name:
  `Pixel Recorder unlock (Poco F7)`.
- CI run `47170318056` passed; download `chrome-development-bundle` and choose
  `patches/build/libs/patches-1.7.0.mpp`, excluding sources/javadoc files. This
  development artifact differs from the published v1.7.0 bundle.
- Local originals, patched APK, bundle and runtime captures:
  `C:/Users/C5420321/AppData/Local/Temp/opencode/pixel-apps/`.
- CLI and dexlib2 inspection helper:
  `C:/Users/C5420321/AppData/Local/Temp/opencode/chrome-android-acceptance/`.
  Java is `C:/Program Files/Android/Android Studio/jbr/bin/java.exe`.
- Local Gradle cannot resolve Morphe plugin 1.3.4 even with the current GitHub
  credentials. Use the working CI path; do not repeat unchanged failed builds.
- The sole connected device during testing was Android 15 x86_64 emulator
  `emulator-5556`, with ARM translation. No physical POCO acceptance exists.
- Stock Recorder crashes on its Pixel feature check. Patched Recorder reaches
  UI, handles microphone denial, records/saves a 50-second item, retains it
  after restart, advances playback and opens an audio share sheet. Known speech
   and audible output have not been verified.
- Six compiled-bundle regression cases passed: baseline, already-patched,
  changed version name/code, changed opcode, and changed reference. All five
  negative cases exited 1 with zero applied patches and no output APK. Results:
  `regression-guards-02/summary.json` and per-case CLI JSON/logs. See
  [regression reproduction](pixel-apps-acceptance.md#reproduce-recorder-guard-regression)
  for prerequisites, hashes and command. Fixtures are unsigned; never install them.
- Original Journal base + ARM64 split, version `2025.11.25.836536576` / `30055`,
  pass signature checks and run accountlessly without spoofing. Local create,
  restart persistence, search and title edit were observed. There is no Journal
  patch yet because no core startup failure was demonstrated. AI requests
  Google sign-in; backup remained disabled; integrations are untested.

## Execute next

1. Use USB or paired Wireless debugging over a private authenticated tunnel.
   Record exact model, HyperOS/Android version and package/service versions.
   Do not clear or uninstall existing user data without a backup and explicit
   approval. The previous emulator installations contain disposable test data.
2. Verify APK hashes against the report. Install Recorder's patched artifact;
   for Journal install both original signed components together with
   `adb -s <serial> install-multiple base.apk split_config.arm64_v8a.apk`.
   Check signing/update conflicts before installation.
3. Recorder: allow/deny/revoke microphone permission; record a known spoken
   sentence; pause/resume; save/reopen; check audible playback and seek; validate
   transcript and matching/no-match searches; repeat offline; export the .m4a
   to a local receiving app and inspect actual bytes, duration and audio.
   Test screen-lock/background recording and HyperOS battery restrictions.
4. Journal: repeat create/edit/search/restart offline; test bookmarks, emotion,
   topics, deletion of a disposable entry, journal locking and attachments.
   Locate the export route available in this exact version, receive its output
   and compare contents with the source entries. A menu alone is insufficient.
5. With a user-authorized test account, test Journal backup then restore and
   actual AI generation. If unavailable, capture the exact failure and identify
   its app/service/model dependency before changing code. Exercise Photos,
   Maps, Health Connect and Recorder integrations individually. Request user
   sign-in if needed; never collect credentials in logs or documentation.
6. If a real incompatibility is found, inspect that exact APK/class/method.
   Preserve lifecycle and unrelated capability checks; use exact package,
   version and bytecode guards and fail closed on changed shapes. Do not add
   a broad Build spoof or successful-looking AI stub as proof of functionality.
   Extend the six-case Recorder regression harness for any changed guard or
   newly supported version, then rerun it against the rebuilt runtime bundle.
7. Build the combined bundle in CI, inspect the generated catalog, and require
   a nonzero intended patch set with no failed patches. Re-signing is not Google
   signing. Record both stock and patched results on the same runtime.
8. Update the acceptance ledger and commit/push verified work. Do not mark
   Chrome device acceptance complete: stock and patched ARM Chrome both failed
   in translated emulators. Repeat its native cleanup/autofill/Incognito tests
   on a usable ARM64 device before release or merge.

Deliver a matrix with passed, failed, partial, blocked and untested cases;
artifact hashes; source commit/build links; exact reproduction steps; and the
remaining prerequisite for each blocked case.
