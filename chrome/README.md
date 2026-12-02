# DNS Ad Whitespace Cleanup

An original cosmetic companion for pages where DNS filtering already blocks ad
requests. Install [dns-ad-cleanup.user.js](dns-ad-cleanup.user.js) in ChromeXt or
a compatible userscript runtime. This is a userscript, not a Morphe `.mpp` or
a native Chrome APK patch. Stock Chrome does not run userscripts by itself.

## Install

1. Set up a supported [ChromeXt](https://github.com/JingMatrix/ChromeXt)
   environment using its installation instructions, or a userscript runtime
   supporting synchronous `GM_getValue`, `GM_setValue` and
   `GM_registerMenuCommand`. ChromeXt's reviewed source revision is
   `b71fc3efba3f1cf7c42a37f561daa3bc1195bf19`.
2. Open the [raw userscript](https://raw.githubusercontent.com/chirag127/morphe-patches/main/chrome/dns-ad-cleanup.user.js)
   and accept the runtime's installation prompt. For a local checkout, import
   `dns-ad-cleanup.user.js` using the runtime's userscript installer.
3. Reload an ordinary HTTP or HTTPS page. Open the runtime's userscript menu
   to manage this companion.

The raw link serves the published main branch; local changes become available
there after publication. See [integration research](../docs/chrome-research.md)
for the native browser boundary. No APK/device acceptance, native sign-in or
Chrome sync parity is established by this companion's browser tests.

## What it collapses

The built-in rules target exactly these marked elements:

- `ins.adsbygoogle`
- `[data-ad-slot]`
- `div[id^="div-gpt-ad-"]`

A script-owned stylesheet sets eligible slots to `display: none !important`,
which removes their own height, minimum height, margins, padding and borders
from layout, including ordinary inline fixed heights. CSS matching updates
automatically for inserted nodes, changed attributes and SPA navigation. A
small mutation observer remounts the stylesheet if removed; it neither scans
every changed subtree nor retains a queue of page nodes.

There is no blank-space heuristic, ancestor climbing, remote filter download,
remote execution or network blocking. Arbitrary empty content, images and
iframes are not selected. Unmarked parent heights, grid tracks, gaps and page
padding remain: this cannot guarantee a gap-free layout on every site. Marked
slots are hidden whether or not their network requests were actually blocked.

The rules protect `html`, `body`, `main`, main-role landmarks, forms, form
controls, editable areas and textbox roles. Containers wrapping protected
content are also excluded. Ads inside a main landmark remain eligible, but
ads inside forms or editable areas are excluded. Custom selectors use these
same guards.

**Known CSS limitation:** an inline `display: block !important` (or another
visible display value with `!important`) wins over this stylesheet and the
slot remains visible. A browser test explicitly verifies this behavior. The
script preserves page inline styles rather than overwriting them.

## Per-site controls

Settings are stored through the userscript runtime, separately for each exact
origin (scheme, hostname and port), and apply immediately in the current tab:

- **Toggle on/off for this site:** removes or restores the script's stylesheet.
  Existing page styles and DOM content are preserved. The choice survives reload.
- **Custom selectors for this site:** adds one simple selector per line. Empty
  input clears custom rules; Cancel preserves them. For example:

      #sponsor-rail
      div.paid-placement
      div[data-placement="advertisement"]

- **Reset this site:** clears custom rules and re-enables the built-in rules.

Custom selectors are deliberately restricted to single compound selectors
containing a class, ID or attribute, optionally prefixed by a tag. Maximum:
20 unique selectors, 256 characters each, 5,120 input characters total. ASCII
identifiers and a restricted set of quoted attribute characters are accepted.
Combinators, selector lists, pseudo-classes, escapes, universal selectors and
bare tags are rejected. Invalid input leaves the previous settings intact.
Choose only known ad containers; a broad class can still hide useful content.

Other already-open tabs pick up saved settings on reload. To restore the
current page immediately, use the toggle. After uninstalling or disabling
the entire userscript in its runtime, reload existing pages to remove any
already-injected stylesheet. ChromeXt's privileged permanent filter store
is never used.

## Scope and verification

Only the top-level HTTP/HTTPS document is processed, at document start.
Browser-internal pages, iframe documents and shadow roots are outside scope.
Requires modern Chromium CSS support for `:is()` and `:has()` and a runtime
that permits injected styles. Page CSP or competing CSS can limit results.
Settings storage and menu availability depend on the userscript host.

Development requires Node.js 20 or newer:

    cd chrome
    npm ci
    npx playwright install chromium
    npm run check
    npm test

Playwright 1.65.2 is pinned with a lockfile. The Node test runner launches real
headless Chromium against local, intercepted HTML fixtures; GM storage and
menu APIs are simulated. No public website or Android device is exercised.

Verified locally: **9 tests passed, 0 failed**, plus the userscript syntax
check. Coverage includes fixed-height collapse and restoration; the inline
important limitation; preservation of unmarked content and ancestors;
protected landmarks/forms/editors; dynamic nodes and attributes; SPA
navigation; per-origin persistence and reset; custom-selector validation;
stylesheet recovery; 2,000-node mutation churn with no feedback writes; and
storage failure behavior. These results establish DOM behavior, not runtime
installation success on an Android device.

Licensed GPL-3.0-or-later, consistent with the repository.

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
