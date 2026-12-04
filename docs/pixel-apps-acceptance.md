# Pixel apps: non-Pixel acceptance

Development work for POCO F7. No physical POCO is connected; the available
Android 15 emulator reports `sdk_gphone64_x86_64`. An emulator profile does not
reproduce HyperOS, Snapdragon native execution, or device/service eligibility.
There is no measured percentage of whole-app coverage.

## Recorder target and baseline

- Package: `com.google.android.apps.recorder`
- Version: `1.1.289058594` / `11007013`, ARM64, minimum Android 9.
- Input SHA-256: `04846f5028667422fa175b115737065edee6a134bb25f240a7a35409de0962a0`
- Source: [pinned original APK](https://raw.githubusercontent.com/Xmader/google-recorder/ade45992fc89acb72868a39e37b838d7a7b5162a/com.google.android.apps.recorder.11007013.apk)
- `apksigner` verified v3; signer certificate SHA-256:
  `26ec42c1c3f78b73d29042b06c7d9b2349e0911ae510f1adce745f9c699856f9`.
- Stock installation succeeded. Explicitly launching
  `com.google.android.apps.recorder.ui.recordings.MainActivity` succeeded in
  resolving the activity, then the process crashed with
  `IllegalStateException: Cannot start Recorder on unsupported device` during
  `RecorderApplication.onCreate`. A successful `am start` is not startup acceptance.

The opt-in patch checks package, version name/code, superclass, opcodes and
references before replacing one Pixel feature literal with
`android.hardware.microphone`. It makes the manifest's Pixel feature optional.
It preserves the superclass lifecycle call and subsequent initialization.
Unsupported versions and changed gate shapes must fail explicitly.

Local Gradle plugin resolution failed before compilation for
`app.morphe.patches:1.3.4`, including with GitHub authentication. The established
GitHub Actions development build is used for compilation and catalog checks.

### Verified development artifact (December 3–4, 2026)

- Implementation commit: `63ff9e2f320d16232e66377659909773f5211724` on
  `chrome-native-cleanup`.
- [CI run 47170318056](https://github.com/chirag127/morphe-patches/actions/runs/47170318056)
  passed compilation, bundle generation, and combined Chrome catalog checks.
- Runtime bundle: `patches-1.7.0.mpp` in that run's
  `chrome-development-bundle` artifact. This is a development build, not the
  published v1.7.0 release; exclude `sources` and `javadoc` bundles.
- Morphe CLI 1.17.0 applied exactly one public patch, with `failedPatches: []`.
  Patching, rebuilding and signing all succeeded. Output DEX retains the
  lifecycle/initialization sequence and changes the checked feature literal;
  the output manifest marks the Pixel feature optional.
- Patched APK SHA-256:
  `c9abebc7f41f3db429dba6a5934db9e819355d9506addf2e56a5f5bdbbec5cbd`.
  `apksigner` verified v3, and installation succeeded.
- Patched startup reached onboarding and the recording list. Denying microphone
  permission showed `Microphone blocked on this device` rather than crashing.
  After granting permission, the recording timer advanced; pause, naming and
  save produced `MorpheRecorderAcceptance`, duration 50 seconds.
- After force-stop/relaunch, the item remained. Playback advanced to 00:40 and
  subsequently ended at 00:50. This verifies playback controls/timing, not
  audible fidelity: no known speech signal was supplied and the waveform was flat.
- Share → Audio file reached Android's share sheet with
  `MorpheRecorderAcceptance.m4a`. A receiving app/file-content round trip was
  not performed; this is partial export acceptance.
- Six APK-derived regression cases passed against the compiled development
  bundle: baseline, already-patched, changed version name, changed version code,
  changed opcode, and changed reference. Every negative case exited 1, applied
  zero patches, reported the expected guard failure, and produced no output APK.

### Reproduce Recorder guard regression

Run `tools/pixel/recorder_regression.py` from the repository root with Python
3.11+, Java and `javac` (the tested Android Studio JBR provides both), Morphe CLI
1.17.0, the runtime bundle above, and the exact original APK. The harness uses
Python's standard library and dexlib2 from the CLI; no Python packages are needed.
Choose a **new output directory** for each run. Fixtures and baseline outputs
are unsigned regression artifacts and must not be installed.

```powershell
$artifacts = "$env:LOCALAPPDATA/Temp/opencode"
$jbr = "C:/Program Files/Android/Android Studio/jbr/bin"
python tools/pixel/recorder_regression.py `
  --java "$jbr/java.exe" --javac "$jbr/javac.exe" `
  --cli "$artifacts/chrome-android-acceptance/morphe-desktop.jar" `
  --bundle "$artifacts/pixel-apps/build-63ff9e2/patches/build/libs/patches-1.7.0.mpp" `
  --original "$artifacts/pixel-apps/recorder-11007013.apk" `
  --out "$artifacts/pixel-apps/regression-guards-03"
```

Verified run: `pixel-apps/regression-guards-02/summary.json`, `success: true`.
Each case retains its CLI JSON result and process log in that directory.

| Case | Exit / output APK | Expected result |
| --- | --- | --- |
| Original baseline | 0 / created | Only `Pixel Recorder unlock (Poco F7)` applied; patching/rebuilding succeed |
| Already patched | 1 / absent | `Recorder startup references changed` |
| Changed version name | 1 / absent | `Recorder requires` |
| Changed version code | 1 / absent | `Recorder requires` |
| Changed opcode | 1 / absent | `Recorder startup gate changed` |
| Changed reference | 1 / absent | `Recorder startup references changed` |

Both version fixtures use CLI `--force` to exercise the patch's own guards.
The already-patched fixture uses the unsigned baseline output, whose SHA-256
is distinct from the signed APK installed for runtime testing.

| Regression artifact | SHA-256 |
| --- | --- |
| Runtime bundle | `2ad5f609b0bd0adc921e6d56599ca1326c5442d8a40eabc1e413b0d26792d0b5` |
| CLI | `8cf6a9eab4ee9dab146bddc24681897851564f53116baec11f36ba2fa2f589be` |
| Unsigned baseline output | `29d5cedbfc1577fb2744f79cc9d9fc2767566d2d12750ef9d92736c4c2e75f65` |

The original APK hash is pinned above; fixture hashes and result filenames are
recorded in `summary.json`. These six cases establish the tested guard behavior,
not exhaustive rejection of every possible APK mutation.

## Feature acceptance ledger

| App / behavior | Observed result | Remaining acceptance |
| --- | --- | --- |
| Recorder stock/patched startup | Stock fails Pixel gate; patched reaches recording UI | Repeat on POCO |
| Recorder patch build/application | CI passed; signature, DEX and manifest checked; all six APK-derived regression cases passed | Extend fixtures when changing supported targets or guard logic |
| Recorder record/pause/save/playback | 50-second item saved, survives restart; playback timer advances; permission denial handled | Known audible input/output, resume, permission revoke |
| Recorder transcription/search | No known speech supplied; unverified | Known speech, transcript correctness, matching/no-match queries, offline repeat |
| Recorder export | Audio share sheet contains named .m4a | Receive file, inspect duration/codec and audible contents |
| Recorder background recording | Untested | Screen lock, permission revoke, HyperOS battery restrictions |
| Recorder modern AI/account backup | Not established for this legacy build | Inspect available version-specific features |
| Journal APK identity and stock baseline | Verified original base + ARM64 split; stock launches without Pixel spoofing | Repeat on POCO |
| Journal local entries/edit/search | Create/save, force-stop/relaunch persistence, marker search and title edit observed | Offline repeat, no-match search, deletion, locking, attachments |
| Journal export | No export completed in inspected build | Locate version-specific export path and inspect resulting contents |
| Journal AI | Settings explicitly requires Google sign-in; no AI generation tested | Authorized account, service/model eligibility and actual generation |
| Journal backup | Disabled during accountless test; no restore tested | Authorized test account and backup/restore round trip |
| Journal integrations | Photos/Health Connect access requested; not granted | Actual Photos, Maps, Health Connect and Recorder operations |
| POCO F7 acceptance | Blocked: physical phone unavailable | Real ARM64/HyperOS test with the same artifact |

## Journal scope

Official package: `com.google.android.apps.pixel.aurelius`.
[Google's support page](https://support.google.com/pixelphone/answer/16512013?hl=en)
lists eligible Pixels and distinguishes AI eligibility.

Inspected and installed the original `2025.11.25.836536576` / `30055`, minimum
Android 15, from [APKMirror](https://www.apkmirror.com/apk/google-inc/google-journal/google-journal-2025-11-25-836536576-release/google-journal-2025-11-25-836536576-android-apk-download/).
The base was identified by its manifest, not its size. Both APKs passed v3 and
source-stamp verification and share signer certificate SHA-256
`3a4b5f383bbbe6dfada06295dc3575eb1095dee017cffce03102e23d969b9105`.

| Component | SHA-256 |
| --- | --- |
| `base.apk` | `8b47ca27c1cdc455a466235807a9fd4acd9a02207f1a5a4a471c9012883c8292` |
| `split_config.arm64_v8a.apk` | `29ba4d678f8ecf93243492d410a5ec72388ca5a983b169fe22d18c5db9814385` |

Despite declaring `com.google.android.feature.PIXEL_2023_EXPERIENCE`, this split
set installed via ADB and launched `com.google.android.apps.pixel.aurelius.app.TeaspoonActivity`
on the non-Pixel emulator without modification. Accountless onboarding completed.
The test body `Local test entry with marker JOURNAL-30055.` was saved, survived
force-stop/relaunch, and appeared under Search results for `JOURNAL-30055`.
Editing its title to `MorpheJournalEdited` updated the list and search result.

No Journal patch is currently implemented: these core flows do not demonstrate
a startup gate that needs bypassing. This does not establish Play Store device
eligibility or POCO compatibility. The AI screen says
`To access the AI features, sign in to your Google Account`; no account was used.
Identity spoofing alone does not supply AICore models, privileged system services,
account authorization, or hardware capabilities. Implement additional changes
only against a demonstrated failure and an exact inspected version.

## Evidence and continuation

Local test artifacts are under
`C:/Users/C5420321/AppData/Local/Temp/opencode/pixel-apps/`.
Relevant evidence includes `recorder-patch-result.json`, `recorder-live.xml`,
`recorder-negative-repatch-result.json`,
`recorder-permission-denied.xml`, `recorder-recording.xml`, `recorder-save.xml`,
`recorder-saved.xml`, `recorder-restart-play.xml`, `pixel-current.png`
(playback at 00:40), `final-export.xml`, `journal-list.xml`, `journal-query.xml`,
`journal-edited.xml`, `journal-ai.xml`, `journal-backup.xml`, and
`regression-guards-02/summary.json` with its per-case results/logs.
These are local captures, not bundled APKs or a claim of complete coverage.

See [the continuation brief](pixel-apps-handoff.md) for reproducible artifact
selection and the remaining device/service tests. Chrome's outstanding Android
acceptance remains in [its separate report](chrome-android-acceptance.md).

## Real-phone test route

Use USB debugging or Android's paired Wireless debugging on the POCO. For a
remote host, carry ADB over a private authenticated tunnel; do not expose port
5555 publicly. Android's Wireless debugging uses separate pairing and connection
ports shown on the phone; legacy `adb tcpip 5555` is a different mode.

Record model, Android/HyperOS version, app and APK digests, permissions, network
state, exact steps, screenshot/log evidence, and the actual output for each
case. Do not uninstall a user's existing app or clear its data without a backup
and an explicit decision. Cloud physical-device testing only substitutes for
POCO testing if that exact device and OS are actually available.
