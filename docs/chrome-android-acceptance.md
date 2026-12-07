# Chrome Android acceptance — December 2, 2026

**Result: partial smoke checks passed; full acceptance is blocked.** These tests
applied the published combined bundle to the real, exact-target Chrome APK and
installed it on Android emulators. They do not certify everyday browsing,
Google sign-in, password synchronization, or all Chrome features.

## Native cleanup development verification - December 3, 2026

Source: `e9f6292c422d57193251c2445d8cf8747a6d148a` on
`chrome-native-cleanup`. This development bundle is not the published v1.7.0
bundle, despite sharing its version filename.

| Check | Observed result |
| --- | --- |
| Kotlin/Java build and bundle/catalog checks | Passed in [run 47066417420](https://github.com/chirag127/morphe-patches/actions/runs/47066417420) |
| Browser behavior tests | 14 passed locally and in [run 47066417474](https://github.com/chirag127/morphe-patches/actions/runs/47066417474); desktop isolated worlds, not Android hooks |
| Exact-target patch application | Four applied; zero failed; patching, rebuilding and signing completed |
| Final APK signature | Verified, v3 signature, same Morphe signer as the earlier installed patch |
| Final APK ZIP alignment | `zipalign -c -P 16 4` passed; this is not a 16 KB device-compatibility test |
| Android 16 installation | Succeeded alongside the stock package |
| Launch/UI evidence | UI capture failed after three bounded attempts; sandboxed renderer crashed with `SIGSEGV / SEGV_ACCERR` in `libndk_translation.so`, `berberis_HandleNoExec+229` |
| Native cleanup, navigation, private boundaries, autofill | Not verified; rendering remains blocked |

Development bundle SHA-256:
`b87743b0c2cbbce51d7b58daddd8dafd08a314cd9d504f75dbe7e7c9508e4060`.
Final APK (`chrome-cleanup-final.apk`, 239027802 bytes) SHA-256:
`af11db4d5ed3e4ef6b586a6db63bbaa92ad1abff0b3941f915d5a83e5a7f5183`.
Signer SHA-256:
`e7a68f3f2f8bda29b1c2766ea0632e6163bd30d0ca5eb57a5d77b248eae3fab8`.
The input is the same exact Chrome APKM identified below.

The patcher's first signed output did not pass 16 KB ZIP alignment. The final
APK was realigned and re-signed with alignment preservation before verification
and installation. Intermediate APKs are not acceptance artifacts.

The earlier stock-browser control also failed in ARM translation. This prevents
attributing the observed renderer failure to cleanup and does not establish that
the new hooks are correct at runtime. No Google account testing was performed.
The integration remains on its development branch, without a new release.
See the [retained patch and artifact evidence](../chrome/android/evidence/2026-12-03-cleanup/).

## Published v1.7.0 artifact identity

Follow-up: the [free hosted ARM64 probe](chrome-hosted-testing.md) also failed
to provide a bootable Android runtime. Its successful Actions jobs record
completed measurements, not successful APK tests. Account testing is excluded
from the current work at the user's request; authenticated sync remains
unverified.

| Artifact | Identity |
| --- | --- |
| Combined bundle | v1.7.0, source/tag commit `62674ea55810a8fe78433d5f4a48b7bc0119e08d` |
| Bundle SHA-256 | `c5ee98fd50d7640722c598876aecb7db83d8d081df4ad75bfa6adcf05b9eafcd` |
| Input | Chrome 153.0.8010.53, version code 801005304, ARM64; APKMirror eight-split APKM |
| Input APKM SHA-256 | `e4008609705cbfc1a288b8750fe546c0c1a51e89227e09a6889e6b6e4009c3f5` |
| Original signer SHA-1 | `38918a453d07199354f8b19af05ec6562ced5788` |
| Patched package | `app.matthew.chrome.test`, separate from `com.android.chrome` |
| Patched APK SHA-256 | `ea481122b4a03c6169e0cce9092ac1870bf81a466d9a84447ebb4efcaef81df5` |
| Patched signer SHA-256 | `e7a68f3f2f8bda29b1c2766ea0632e6163bd30d0ca5eb57a5d77b248eae3fab8` |
| Patching tool | Morphe Desktop v1.17.0, FULL bytecode mode |

All four public patches were explicitly selected: Chrome customization, Android
autofill, MicroG sign-in, and Separate Chrome Morphe installation. Patching,
resource rebuilding, alignment and signing succeeded; `failedPatches` was empty.
`apksigner` verified the input and output signatures; `zipalign` passed. The
upstream `TintHookRegression` check passed for both native Icon tint calls and
their result consumers. These checks establish artifact integrity and selected
bytecode invariants, not runtime feature acceptance.

## Android environments and control experiment

Both AVDs used Emulator 37.3.10, Windows Hypervisor Platform, four cores, 4 GB
RAM, SwiftShader, and Google APIs x86_64 images advertising ARM64 translation
through `libndk_translation.so`. No physical device was connected.

| Environment | Observed result |
| --- | --- |
| Android 15 / API 35, image revision 9 | Both patched and exact unmodified Chrome installed, then crashed at startup with SIGSEGV / SEGV_ACCERR. Both had guest frame `pc 0x4b289f0` in their APK. |
| Android 16 / API 36, image revision 7 | Both installed side by side and reached first-run/native browser UI. Both produced repeated sandboxed-renderer SIGSEGVs with `libndk_translation.so` / `berberis_HandleNoExec` in the stack. |

The Android 16 fingerprint was
`google/sdk_gphone64_x86_64/emu64xa:16/BE2A.250530.026.F3/13894323:userdebug/dev-keys`.
The Android 15 fingerprint was
`google/sdk_gphone64_x86_64/emu64xa:15/AE3A.240806.043/12960925:userdebug/dev-keys`.

The control was the exact Google-signed split APK set, installed into the
disposable emulator, not a different x86 Chrome version. Matching failures in
unmodified Chrome indicate an environment/translation problem. They do not rule
out additional patch defects. Android 16 later disappeared from ADB and its
emulator process exited during the attempted Incognito-switch check; its host
log contained SwiftShader warnings but did not establish the exit's cause.

## Follow-up: Vulkan-disabled control

The API 36 AVD was restarted with `-feature -Vulkan`, following the
[Android emulator troubleshooting guidance](https://developer.android.com/studio/run/emulator-troubleshooting).
After boot completed, the exact unmodified `com.android.chrome` was launched
with an HTTPS URL. Its renderer again died with SIGSEGV / SEGV_ACCERR in
`libndk_translation.so` (`berberis_HandleNoExec+229`).
[Two bounded control crash excerpts](../chrome/android/evidence/2026-12-02/novulkan-control-crash.txt)
record the result. System UI also displayed an unresponsive-app dialog.
Disabling Vulkan did not provide a usable rendering baseline, so this attempt
does not upgrade any blocked feature to PASS. No alternate connected ARM64
machine or physical Android device was available.

## Feature results

| Check | Status and scope |
| --- | --- |
| Apply all four patches to exact target | PASS — no failed patches; rebuilt/signed APK |
| Install alongside original Chrome | PASS — distinct packages installed on API 35 and 36 |
| First-run signed-out flow | PASS on API 36 — reached browser native UI |
| Morphe settings entry | PASS — toolbar long-press reached settings |
| Initial settings values | PASS — button/bottom/remember enabled; black/picker disabled |
| Bottom setting and picker dependency | PASS — turning bottom off disabled picker; restoring bottom re-enabled it |
| Enable tab picker | PASS, limited — new-tab title and close control appeared above bottom toolbar |
| Missing MicroG guidance | PASS, limited — settings displayed installation requirement |
| Ordinary page rendering | FAIL in test environment — native renderer crashes in both original and patched builds |
| Incognito switch/session isolation | BLOCKED — emulator disconnected during switch; no completed assertion |
| Remember mode after cold start/external intents | NOT TESTED |
| Black theme, rotation, keyboard, share, tab close/Undo/favicons | NOT TESTED end to end |
| Android autofill save/fill and negative-origin/private tests | BLOCKED — rendering unavailable; no configured provider/test credentials |
| MicroG login, encrypted recovery and each sync data type | NOT TESTED — no authenticated test account or working rendering environment |
| Whitespace cleanup in an actual Android userscript host | NOT TESTED — no host integrated or installed |
| Cosmetic companion desktop browser suite | Previously PASS — 9 tests; not Android host acceptance |

## Reproduce and continue

Use the [ADB evidence helper](../chrome/android/device.py) on a dedicated test
device. It records UI XML, screenshots, package details, crash buffer, exit
history and fingerprint. An exact-label tap fails if the target is missing or
ambiguous. Successful evidence capture is not a test assertion.

```powershell
python chrome/android/device.py --serial DEVICE_SERIAL --out C:/test-evidence/settings --launch
python chrome/android/device.py --serial DEVICE_SERIAL --out C:/test-evidence/open-settings --tap "Switch to Incognito tabs" --long-press
python chrome/android/device.py --serial DEVICE_SERIAL --out C:/test-evidence/bottom-off --tap "True bottom address bar"
```

Select a new output directory for each operation. The helper never installs
APKs, clears app data, or signs in. Review recordings before sharing; they can
contain page/account information. The small committed evidence set contains
only [patch results, selected settings observations and crash signatures](../chrome/android/evidence/2026-12-02/). Full
local artifacts remain under the session's `chrome-android-acceptance` temporary
workspace; APKs and signing keys are not committed.

The next acceptance run needs a connected native ARM64 Android device (or
ARM64-hosted Android emulator), this exact APK and the same bundle. First prove
unmodified Chrome renders a controlled page. Then test the patched browser,
native controls, private storage teardown, update persistence, autofill
origin/private boundaries and integrated cleanup navigation. Account testing
is excluded from the current request, so authenticated sync remains unverified.

See [source research](chrome-research.md) for upstream compatibility and
account-integration limitations.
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

