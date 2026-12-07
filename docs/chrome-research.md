# Chrome patch research and integration boundary

Reviewed December 2, 2026. All Android app patches stay in this repository,
registered once in the workspace at `repos/own/public/morphe-patches`.
Chrome-specific additions live in `chrome/`; existing Kotlin patches remain in
`patches/`. A source review is not device acceptance.

## Existing projects to reuse

| Project and reviewed revision | Existing functionality | Integration decision |
| --- | --- | --- |
| [matthewclso/chrome-morphe](https://github.com/matthewclso/chrome-morphe/tree/c927ce7593f3c80eabe8d58067feab7d02e7c0d8) | Exact-build Chrome customization, separate installation, optional MicroG sign-in and Android autofill | Preferred reference for native Chrome patches; do not reimplement its account and package hooks without a target APK and regression tests. |
| [Alastor-Kaneki/Morphe-Patches](https://github.com/Alastor-Kaneki/Morphe-Patches/tree/b99843d5145c4ac8b8e3cf17d807dc8df5b96c9d) | MonkeyScript userscript manager and configurable Chrome clone identity | Candidate userscript host; reviewed source targets Chrome 150. Composition with the Chrome 153 patches above is unverified. |
| [JingMatrix/ChromeXt](https://github.com/JingMatrix/ChromeXt/tree/b71fc3efba3f1cf7c42a37f561daa3bc1195bf19) | Userscripts, DevTools, manual cosmetic filters; Xposed/Vector and rootless LSPatch routes | Reuse its userscript host for the new cleanup companion. No ChromeXt source is vendored. |
| [uazo/cromite](https://github.com/uazo/cromite/blob/master/docs/PATCHES.md) | Chromium source-patch collection, including browser filtering improvements | Architectural reference, not a drop-in Morphe APK patch or evidence of Google Sync parity. |

The first three revisions were resolved through GitHub and their relevant
README/source files read. Cromite was identified through web research; its
implementation was not audited in this task. Current ReVanced source access
returned HTTP 451 during research, so no claim is made about its current coverage.

## What can actually be claimed about Chrome features

The reviewed Chrome Morphe source supports **Chrome 153.0.8010.53**, version code
**801005304**, **ARM64**, with package **`app.matthew.chrome.test`**. Upstream
acceptance is on an unrooted Galaxy S26 / Android 16 / 4 KB pages. That does not
establish compatibility with a Poco F7, other builds, or 16 KB pages.

| Requirement | Evidence and remaining boundary |
| --- | --- |
| Install beside stock Chrome | Separate stock and patched packages were installed on Android emulators; the cleanup development APK also installed successfully. Rendering acceptance remains blocked by ARM translation crashes. |
| Google sign-in | Upstream documents the optional MicroG sign-in patch with Morphe MicroG 7.1.1 or newer, account permission and explicit login/consent. |
| Bookmark sync | Upstream records successful sign-in, encrypted-data verification and existing bookmarks appearing. |
| Password viewing, saving and filling | Upstream records the protected Android Google Password Manager viewer and regular-tab Android autofill while signed in through MicroG. This is the system provider route, not restoration of Chrome's first-party password backend. |
| Every Chrome sync feature | **Not established.** History, open tabs, settings, passwords across devices, custom passphrases, managed/supervised accounts and Wallet require individual end-to-end acceptance. |
| Native account integration after arbitrary APK cloning | **Not established.** Renaming/re-signing changes the identity Google Play Services validates. MicroG integration is app-specific. |
| DNS-blocked ad whitespace | The local companion targets marked ad containers in the page DOM. See [installation and tests](../chrome/README.md). |

Primary evidence:

- [MicroG implementation and acceptance](https://github.com/matthewclso/chrome-morphe/blob/c927ce7593f3c80eabe8d58067feab7d02e7c0d8/docs/MICROG.md)
- [Android autofill acceptance and Incognito exclusions](https://github.com/matthewclso/chrome-morphe/blob/c927ce7593f3c80eabe8d58067feab7d02e7c0d8/docs/ANDROID_AUTOFILL.md)
- [Chrome behavior contract](https://github.com/matthewclso/chrome-morphe/blob/c927ce7593f3c80eabe8d58067feab7d02e7c0d8/docs/BEHAVIOR_CONTRACT.md)
- [ChromeXt rootless sign-in failure, issue 89](https://github.com/JingMatrix/ChromeXt/issues/89)

## New work and reuse boundary

DNS filtering stops selected network requests but does not remove the page's
reserved layout. The shared code in `chrome/` supplies cosmetic cleanup through
either its standalone userscript adapter or the native integration below. It
does not duplicate a network blocker or change authentication. Script-owned
stylesheets let either adapter restore the page without writing ChromeXt's
permanent cosmetic-filter store.

ChromeXt already offers manual element selection through Eruda. Its
`GM.ChromeXt.filters` API accepts CSS selectors and persists them per origin;
adding a filter does not itself reapply filtering to the current document.
The companion can use ordinary DOM APIs and GM storage/menu APIs instead.
See [ChromeXt API source](https://github.com/JingMatrix/ChromeXt/blob/b71fc3efba3f1cf7c42a37f561daa3bc1195bf19/app/src/main/assets/GM.js).

Stock Chrome does not run userscripts by itself. ChromeXt installation requires
a supported Xposed environment or APK embedding; rootless embedding re-signs
the APK and has documented sign-in limitations. A userscript companion must not
be advertised as a completed rootless Chrome clone with full synchronization.

## Native source integration

For the reviewed Chrome 153 build, the upstream Manager source is
`https://github.com/matthewclso/chrome-morphe`. Select **Chrome customization**,
plus **MicroG sign-in** and **Android autofill** if those integrations are wanted.
The customization dependency supplies the separate `app.matthew.chrome.test`
identity. Preserve the signing key for subsequent updates. Follow upstream's
linked MicroG and autofill setup instructions; its accepted device is the S26,
not this user's device.

The four public patches originate from the pinned MIT source in
`patches/src/main/kotlin/app/matthew/chrome/patches`. Customization now also
depends on the local internal `DnsCleanupPatch.kt`.
The runtime is in `extensions/chrome`, producing `extensions/chrome.mpe` inside
this repository's single bundle. Original package identities and exact-target
guards are retained. Licenses in `licenses/` are also bundled. The build uses
Morphe plugin 1.3.4 and patcher 1.14.1 to match the source requirements.
The release verification checks all four public names, defaults, exact target,
runtime, licenses and equality of bundled cleanup with the tested source in
the generated catalog/bundle. Source reuse does not
imply upstream approval of this combined bundle.

### Native cleanup source and evidence boundary

`DnsCleanupPatch.kt` replaces `CleanupBridge` stubs and hooks observer
registration, primary document availability, primary-page changes and contents
destruction. The exact DEX inspection identified these mappings:

| Hook | Static evidence used |
| --- | --- |
| `WebContentsImpl.i()` | JNI `OJ` selector 108; incoming primary-main-frame navigation/page callers, distinct from focused-frame accessor `s2()` (105). |
| `RenderFrameHostImpl.n()` | Committed-URL accessor, JNI `OJ` selector 97, with a native-pointer guard. |
| `RenderFrameHostImpl.l(String, JavaScriptCallback)` | Seven-instruction body, nine registers, JNI `VIJOO` selector 21 with folded isolated-world ID 4. |
| `Lydu.c(WebContents)` | Observer registration writes `S`; the proxy's inherited `S` is not populated. Read the real observer after registration to weakly associate its contents with the proxy. |
| `WebContentsObserverProxy` | Preserve existing dispatch bodies and insert callbacks for document availability, primary-page change and destruction. |

The extension reads settings only for regular HTTP(S) primary frames. Destroyed
contents and Incognito are excluded; frame execution checks the native pointer.
Configuration is passed lexically into the isolated world, with a second
origin/private/top-frame guard in JavaScript. There is no page-callable Java
bridge. Native per-origin controls are under the toolbar toggle's long-press
menu, and tracked regular tabs refresh after changes.

All four patches applied successfully to the exact target, and the rebuilt,
aligned and signed cleanup APK installed on Android 16. These checks do not
establish working Android cleanup. All 14 browser tests pass, including five
isolated-world adapter tests. The [development CI build](https://github.com/chirag127/morphe-patches/actions/runs/47066417420)
at `e9f6292` compiled the Kotlin/Android integration and passed the bundle/catalog
checks. The renderer again crashed in ARM translation; see the
[development acceptance evidence](chrome-android-acceptance.md#native-cleanup-development-verification---december-3-2026).
Device acceptance of these new hooks is still pending. The published v1.7.0 bundle predates
native cleanup. Standalone userscript installation still requires a compatible
host. Do not stack the Chrome 150 MonkeyScript clone patch onto this Chrome 153
bundle: their composition has not been verified.

## Android acceptance still required

Before claiming this combined bundle works on the user's device:

1. Obtain the exact unmodified target APK/APKS and matching native libraries;
   record version, version code, ABI, signing identity and file digest.
2. Apply the combined bundle to that exact target and inspect patch output.
   Do not combine two independent clone patches.
3. Validate the new exact-build injection hooks on Android, exercising
   navigation, frames, private tabs, site exclusions and script cleanup.
4. On a working ARM64 Android runtime, compare stock and patched rendering,
   then verify cold starts, updates, autofill origin/private boundaries and
   integrated cleanup. Account testing is excluded from the current request;
   authenticated sync remains unverified.

The exact target APK has now been patched and installed on Android 15 and 16
emulators. Android 16 exposed the native settings and toolbar, but both original
and patched Chrome suffered native crashes under ARM translation. See the
[Android acceptance report](chrome-android-acceptance.md) for artifact identities,
observations and remaining tests. Full-sync acceptance remains unverified.
Submit a focused upstream PR only after an independently tested integration
exists and open/closed issues and PRs have been checked for duplicates.

### Local build blocker

The native-cleanup build attempt on December 3, 2026 also failed at
`settings.gradle.kts:19`, now resolving `app.morphe.patches:1.3.4`, even with
GitHub credentials supplied. Failure occurred before Kotlin/Java compilation.
The subsequent CI build succeeded and produced a development bundle, including
the shared cleanup source verified by the extended bundle checker. The local
dependency-resolution failure therefore does not block CI compilation.
The following build/release history concerns the earlier native features.

The existing Gradle build was attempted on December 2, 2026 using the installed
Android Studio JBR 25. Gradle 9.6.1 downloaded successfully, but configuration
failed at `settings.gradle.kts:19`: plugin `app.morphe.patches:1.3.2` could not
be resolved from the configured repositories. No Kotlin tests or Android bundle
build completed locally. The earlier companion commit did compile in GitHub
Actions; its release failed at missing README catalog markers, now restored.
The integrated source subsequently compiled in GitHub Actions with plugin 1.3.4
and patcher 1.14.1, and the tag-built v1.7.0 bundle was published. Android SDK
tools were installed locally for actual APK patching and emulator testing. The
earlier local resolution error alone does not identify whether the plugin version
or registry credentials caused the failure.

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
