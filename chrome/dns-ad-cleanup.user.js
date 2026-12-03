// ==UserScript==
// @name         DNS Ad Whitespace Cleanup
// @namespace    https://github.com/chirag127/morphe-patches
// @version      1.0.0
// @description  Collapse explicitly marked ad slots after DNS blocking, with reversible per-site controls.
// @license      GPL-3.0-or-later
// @match        http://*/*
// @match        https://*/*
// @run-at       document-start
// @noframes
// @grant        GM_getValue
// @grant        GM_setValue
// @grant        GM_registerMenuCommand
// ==/UserScript==

(() => {
  "use strict";
  if (window.top !== window.self || !/^https?:$/.test(location.protocol)) return;
  // Native configuration is a lexical argument in an isolated world, never a
  // page global or a Java bridge. Reject stale navigation before touching state.
  const native = typeof __morpheDnsConfig === "object" ? __morpheDnsConfig : null;
  if (native && (native.origin !== location.origin || native.private)) return;
  const runtimeKey = "__morpheDnsCleanupV1";
  if (native) globalThis[runtimeKey]?.dispose();

  const key = `dns-ad-cleanup:v1:${location.origin}`;
  const defaults = ["ins.adsbygoogle", "[data-ad-slot]", 'div[id^="div-gpt-ad-"]'];
  // Protect landmarks themselves, interactive areas and containers wrapping them.
  // Ads *inside* main remain eligible; main itself can never be hidden.
  const landmarks = "html,body,main,[role=main]";
  const interactive = "form,input,textarea,select,button,option,fieldset,[contenteditable]:not([contenteditable=false]),[role=textbox]";
  const protectedContent = `${landmarks},${interactive}`;
  const guard = `:not(:is(${protectedContent})):not(:is(${interactive}) *):not(:has(:is(main,[role=main],${interactive})))`;
  const style = document.createElement("style");
  style.dataset.dnsAdCleanup = "1";

  // Deliberately accept only a single compound selector per line. No CSS rules,
  // pseudo-classes, combinators, escapes or universal/bare tag selectors.
  const ident = "[a-zA-Z_][a-zA-Z0-9_-]*";
  const attribute = String.raw`\[${ident}(?:[~|^$*]?=(?:${ident}|"[a-zA-Z0-9_ .:/-]+"|'[a-zA-Z0-9_ .:/-]+'))?\]`;
  const compound = new RegExp(`^(?:${ident})?(?:[.#]${ident}|${attribute})+$`);
  function validate(text) {
    if (typeof text !== "string" || text.length > 5120) throw new Error("Use at most 20 selectors, 256 characters each.");
    const lines = [...new Set(text.split(/\r?\n/).map(line => line.trim()).filter(Boolean))];
    if (lines.length > 20) throw new Error("Use at most 20 selectors.");
    for (const line of lines) {
      if (line.length > 256 || !compound.test(line)) {
        throw new Error(`Unsupported selector: ${line}. Use a simple #id, .class or [attribute] selector, one per line.`);
      }
      document.querySelector(line);
    }
    return lines;
  }

  let state = { disabled: false, selectors: [] };
  try {
    const saved = native ? native.state : GM_getValue(key, null);
    if (saved && typeof saved === "object") {
      // A malformed selector list must never undo an explicit site opt-out.
      state.disabled = saved.disabled === true;
      if (Array.isArray(saved.selectors)) state.selectors = validate(saved.selectors.join("\n"));
    }
  } catch (error) {
    console.warn("DNS Ad Whitespace Cleanup: ignoring invalid saved settings.", error);
  }

  function mount() {
    if (!state.disabled && document.documentElement && !style.isConnected) {
      document.documentElement.append(style);
    }
  }

  // CSS does the matching, including attribute updates and SPA-created nodes.
  // This observer only remounts our stylesheet after document/head replacement;
  // no page nodes are retained and our own insertion causes no further writes.
  const observer = new MutationObserver(mount);
  function apply() {
    observer.disconnect();
    style.remove();
    if (state.disabled) return;
    style.textContent = [...defaults, ...state.selectors]
      .map(selector => `${selector}${guard} { display: none !important; }`).join("\n");
    observer.observe(document, { childList: true, subtree: true });
    mount();
  }

  function save(next) {
    try {
      GM_setValue(key, next);
    } catch (error) {
      alert("Could not save cleanup settings. Check your userscript runtime storage.");
      return false;
    }
    state = next;
    apply();
    return true;
  }

  if (native) {
    globalThis[runtimeKey] = Object.freeze({
      dispose() { observer.disconnect(); style.remove(); },
    });
    apply();
    return;
  }

  GM_registerMenuCommand("DNS cleanup: toggle on/off for this site", () => {
    if (save({ ...state, disabled: !state.disabled })) {
      alert(`DNS cleanup is ${state.disabled ? "OFF" : "ON"} for ${location.origin}.`);
    }
  });
  GM_registerMenuCommand("DNS cleanup: custom selectors for this site", () => {
    const text = prompt("Extra ad-slot selectors for this site (one simple selector per line; empty clears).", state.selectors.join("\n"));
    if (text === null) return;
    try {
      save({ ...state, selectors: validate(text) });
    } catch (error) {
      alert(error.message);
    }
  });
  GM_registerMenuCommand("DNS cleanup: reset this site", () => {
    save({ disabled: false, selectors: [] });
  });
  apply();
})();
