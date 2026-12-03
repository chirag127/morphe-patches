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

## Feature acceptance ledger

| App / behavior | Observed result | Remaining acceptance |
| --- | --- | --- |
| Recorder stock startup | Fails local Pixel-feature gate | Compare patched startup |
| Recorder patch build/application | Pending | Compile, apply nonzero patch set, inspect output DEX/manifest |
| Recorder record/pause/save/playback | Untested | Permission allow/deny, audible input/output, persistence |
| Recorder transcription/search/export | Untested | Known speech, offline repeat, exported content |
| Recorder background recording | Untested | Screen lock, permission revoke, HyperOS battery restrictions |
| Recorder modern AI/account backup | Not established for this legacy build | Inspect available version-specific features |
| Journal APK identity and stock baseline | Acquisition pending | Verify package, version, signing and split roles |
| Journal local entries/edit/search/export | Untested | Create, restart, edit, export and inspect content |
| Journal AI, backup and integrations | Untested | Establish dependencies and test each real operation |
| POCO F7 acceptance | Blocked: physical phone unavailable | Real ARM64/HyperOS test with the same artifact |

## Journal scope

Official package: `com.google.android.apps.pixel.aurelius`.
[Google's support page](https://support.google.com/pixelphone/answer/16512013?hl=en)
lists eligible Pixels and distinguishes AI eligibility. No Journal patch is
currently implemented. Identity spoofing alone does not supply AICore models,
privileged system services, account authorization, or hardware capabilities.

Acquire the official APK or complete split set, verify signatures, and test it
unmodified first. Identify the base by its manifest (absence of a split name),
not its size. Only implement a gate change when actual code and runtime evidence
show it is necessary. Keep core journaling and AI acceptance separate.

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
