import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { after, before, test } from "node:test";
import { chromium } from "playwright";

const source = readFileSync(new URL("../dns-ad-cleanup.user.js", import.meta.url), "utf8");
let browser;
before(async () => { browser = await chromium.launch({ headless: true }); });
after(async () => { await browser?.close(); });

async function fixture(t, html, saved = null) {
  const context = await browser.newContext();
  t.after(() => context.close());
  const page = await context.newPage();
  const errors = [];
  page.on("pageerror", error => errors.push(error.message));
  t.after(() => assert.deepEqual(errors, []));
  await context.route("**/*", route => route.fulfill({
    contentType: "text/html", body: "<!doctype html><html><head></head><body>" + html + "</body></html>"
  }));
  await context.addInitScript(initial => {
    window.menu = {};
    window.alerts = [];
    window.answer = null;
    window.failSave = false;
    window.alert = value => window.alerts.push(value);
    window.prompt = () => window.answer;
    window.GM_getValue = (key, fallback) => {
      const stored = localStorage.getItem(key);
      return stored === null ? (initial ?? fallback) : JSON.parse(stored);
    };
    window.GM_setValue = (key, value) => {
      if (window.failSave) throw new Error("Storage unavailable");
      localStorage.setItem(key, JSON.stringify(value));
    };
    window.GM_registerMenuCommand = (label, callback) => { window.menu[label] = callback; };
  }, saved);
  await context.addInitScript({ content: source });
  await page.goto("https://cleanup.test/article");
  return page;
}

async function command(page, name, answer = null) {
  await page.evaluate(({ name, answer }) => {
    window.answer = answer;
    const label = Object.keys(window.menu).find(value => value.includes(name));
    if (!label) throw new Error("Missing menu: " + name);
    window.menu[label]();
  }, { name, answer });
}

async function display(page, selector) {
  return page.locator(selector).evaluate(element => getComputedStyle(element).display);
}

test("marked slots collapse fixed inline heights without changing page styles or unmarked wrappers", async t => {
  const page = await fixture(t, '<div id="wrapper" style="min-height:60px"><ins id="adsense" class="adsbygoogle" style="display:block;height:250px;min-height:250px!important"></ins></div><div id="slot" data-ad-slot="123" style="height:300px;padding:20px;margin:20px;border:2px solid"></div><div id="div-gpt-ad-example" style="height:90px"></div><p id="after">Article</p>');
  for (const selector of ["#adsense", "#slot", "#div-gpt-ad-example"]) {
    assert.equal(await display(page, selector), "none");
    assert.equal(await page.locator(selector).evaluate(el => el.getBoundingClientRect().height), 0);
  }
  assert.equal(await page.locator("#wrapper").evaluate(el => el.getBoundingClientRect().height), 60);
  const original = await page.locator("#slot").getAttribute("style");
  await command(page, "toggle");
  assert.equal(await display(page, "#slot"), "block");
  assert.equal(await page.locator("#slot").getAttribute("style"), original);
  assert.equal(await page.locator("style[data-dns-ad-cleanup]").count(), 0);
  await command(page, "toggle");
  assert.equal(await display(page, "#slot"), "none");
});

test("inline display important is preserved as a documented limitation", async t => {
  const page = await fixture(t, '<div id="important" data-ad-slot="1" style="display:block!important;height:120px"></div>');
  assert.equal(await display(page, "#important"), "block");
  assert.equal(await page.locator("#important").evaluate(el => el.getBoundingClientRect().height), 120);
  await command(page, "toggle");
  assert.equal(await page.locator("#important").getAttribute("style"), "display:block!important;height:120px");
});

test("blank content, arbitrary images and iframes remain intact", async t => {
  const page = await fixture(t, '<div id="blank" style="height:80px"></div><img id="photo" alt="" width="20" height="20"><iframe id="frame" src="about:blank"></iframe><div id="advice">Advice</div>');
  for (const selector of ["#blank", "#photo", "#frame", "#advice"]) {
    assert.notEqual(await display(page, selector), "none");
  }
  assert.equal(await page.locator("#blank").evaluate(el => el.getBoundingClientRect().height), 80);
});

test("body, main, forms, editors and their marked containers are protected", async t => {
  const page = await fixture(t, '<main id="main" data-ad-slot="1"><div id="inside-main" data-ad-slot="2"></div>Content</main><form id="form" data-ad-slot="1"><div id="inside-form" data-ad-slot="1">Input help</div><input></form><div id="editor" contenteditable="true" data-ad-slot="1"><div id="inside-editor" data-ad-slot="1">Edit</div></div><div id="wrapper" data-ad-slot="1"><button>Buy</button></div><div id="landmark-wrapper" data-ad-slot="1"><section role="main">Text</section></div>');
  await page.evaluate(() => { document.body.dataset.adSlot = "1"; document.documentElement.dataset.adSlot = "1"; });
  for (const selector of ["html", "body", "#main", "#form", "#inside-form", "#editor", "#inside-editor", "#wrapper", "#landmark-wrapper"]) {
    assert.notEqual(await display(page, selector), "none", selector);
  }
  assert.equal(await display(page, "#inside-main"), "none");
});

test("dynamic nodes, attributes and SPA navigation update matching and protective guards", async t => {
  const page = await fixture(t, '<div id="dynamic">Content</div><div id="slot" data-ad-slot="1"></div>');
  await page.evaluate(() => {
    history.pushState({}, "", "/next");
    document.querySelector("#dynamic").setAttribute("data-ad-slot", "2");
    document.querySelector("#slot").innerHTML = "<input>";
    const ad = document.createElement("ins"); ad.className = "adsbygoogle"; ad.id = "new"; document.body.append(ad);
  });
  assert.equal(await display(page, "#dynamic"), "none");
  assert.equal(await display(page, "#new"), "none");
  assert.equal(await display(page, "#slot"), "block");
  await page.evaluate(() => {
    document.querySelector("#dynamic").removeAttribute("data-ad-slot");
    document.querySelector("#new").className = "article";
    document.querySelector("#slot").replaceChildren();
  });
  assert.equal(await display(page, "#dynamic"), "block");
  assert.notEqual(await display(page, "#new"), "none");
  assert.equal(await display(page, "#slot"), "none");
});

test("per-origin disable persists on reload and reset restores defaults", async t => {
  const page = await fixture(t, '<div id="slot" data-ad-slot="1"></div><div class="sponsor">Sponsor</div>');
  await command(page, "custom", ".sponsor");
  assert.equal(await display(page, ".sponsor"), "none");
  await command(page, "toggle");
  await page.reload();
  assert.equal(await display(page, "#slot"), "block");
  assert.equal(await display(page, ".sponsor"), "block");
  await page.goto("https://other.test/article");
  assert.equal(await display(page, "#slot"), "none");
  assert.equal(await display(page, ".sponsor"), "block");
  await page.goto("https://cleanup.test/article");
  assert.equal(await display(page, "#slot"), "block");
  await command(page, "reset");
  assert.equal(await display(page, "#slot"), "none");
  assert.equal(await display(page, ".sponsor"), "block");
});

test("custom selectors validate atomically, persist, clear and preserve protected content", async t => {
  const page = await fixture(t, '<div id="sponsor" class="sponsor" data-placement="rail"></div><main class="sponsor">Main</main>');
  await command(page, "custom", 'div[data-placement="rail"]\n.sponsor');
  assert.equal(await display(page, "#sponsor"), "none");
  assert.notEqual(await display(page, "main"), "none");
  await page.reload();
  assert.equal(await display(page, "#sponsor"), "none");
  const invalid = ["*", "body", "div > .sponsor", ".sponsor,body", "#sponsor {color:red}", ".sponsor:has(*)", ".x\\31", "." + "x".repeat(256), Array.from({length:21}, (_, i) => ".s" + i).join("\n")];
  for (const selector of invalid) {
    await command(page, "custom", selector);
    assert.equal(await display(page, "#sponsor"), "none");
  }
  assert.equal(await page.evaluate(() => window.alerts.length), invalid.length);
  await command(page, "custom", null);
  assert.equal(await display(page, "#sponsor"), "none");
  await command(page, "custom", "");
  assert.equal(await display(page, "#sponsor"), "block");
});

test("stylesheet recovers from removal and DOM churn settles without feedback writes", async t => {
  const page = await fixture(t, '<div id="slot" data-ad-slot="1"></div>');
  await page.evaluate(() => {
    document.querySelector("style[data-dns-ad-cleanup]").remove();
    const fragment = document.createDocumentFragment();
    for (let i = 0; i < 2000; i++) {
      const node = document.createElement("div"); node.dataset.adSlot = String(i); fragment.append(node);
    }
    document.body.append(fragment);
  });
  await page.waitForFunction(() => document.querySelectorAll("style[data-dns-ad-cleanup]").length === 1);
  assert.equal(await display(page, "#slot"), "none");
  const writes = await page.evaluate(async () => {
    let count = 0;
    const observer = new MutationObserver(records => { count += records.length; });
    observer.observe(document, { subtree: true, attributes: true, childList: true, characterData: true });
    await new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)));
    observer.disconnect();
    return count;
  });
  assert.equal(writes, 0);
  await command(page, "toggle");
  await page.evaluate(() => { document.body.append(document.createElement("div")); });
  assert.equal(await page.locator("style[data-dns-ad-cleanup]").count(), 0);
});

test("storage errors leave current page behavior unchanged with one clear error", async t => {
  const page = await fixture(t, '<div id="slot" data-ad-slot="1"></div>');
  await page.evaluate(() => { window.failSave = true; });
  await command(page, "toggle");
  assert.equal(await display(page, "#slot"), "none");
  assert.equal(await page.evaluate(() => window.alerts.length), 1);
  assert.match(await page.evaluate(() => window.alerts[0]), /Could not save/);
});
