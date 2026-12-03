import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { after, before, test } from "node:test";
import { chromium } from "playwright";

const source = readFileSync(new URL("../dns-ad-cleanup.user.js", import.meta.url), "utf8");
let browser;
before(async () => { browser = await chromium.launch({ headless: true }); });
after(async () => { await browser?.close(); });

async function fixture(t) {
  const context = await browser.newContext();
  t.after(() => context.close());
  await context.route("**/*", route => route.fulfill({ contentType: "text/html",
    body: '<!doctype html><main>Article</main><div id="slot" data-ad-slot="1"></div><div class="sponsor"></div><iframe src="https://frame.test/"></iframe>' }));
  const page = await context.newPage();
  await page.goto("https://cleanup.test/article");
  const cdp = await context.newCDPSession(page);
  await cdp.send("Page.enable");
  const { frameTree } = await cdp.send("Page.getFrameTree");
  async function world(frameId) {
    return (await cdp.send("Page.createIsolatedWorld", { frameId, worldName: "morphe-cleanup-test" })).executionContextId;
  }
  const contextId = await world(frameTree.frame.id);
  async function inject(config = {}, target = contextId) {
    const result = await cdp.send("Runtime.evaluate", { contextId: target,
      expression: '((__morpheDnsConfig) => {\n' + source + '\n})(' + JSON.stringify({
        origin: "https://cleanup.test", private: false, state: { disabled: false, selectors: [] }, ...config,
      }) + ');', returnByValue: true });
    assert.equal(result.exceptionDetails, undefined, JSON.stringify(result.exceptionDetails));
  }
  return { page, inject, world, frameTree };
}

const display = (page, selector) => page.locator(selector).evaluate(el => getComputedStyle(el).display);

test("native isolated world needs no GM APIs and exposes no configuration to page scripts", async t => {
  const { page, inject } = await fixture(t);
  await page.evaluate(() => {
    window.__morpheDnsConfig = { private: true };
    window.__morpheDnsCleanupV1 = { dispose() { throw new Error("Page trap"); } };
  });
  await inject({ state: { disabled: false, selectors: [".sponsor"] } });
  assert.equal(await display(page, "#slot"), "none");
  assert.equal(await display(page, ".sponsor"), "none");
  assert.deepEqual(await page.evaluate(() => ({ config: window.__morpheDnsConfig,
    storage: Object.keys(localStorage), bridge: typeof window.CleanupBridge })),
  { config: { private: true }, storage: [], bridge: "undefined" });
});

test("native reinjection replaces rules and disconnects disposed observers", async t => {
  const { page, inject } = await fixture(t);
  await inject({ state: { disabled: false, selectors: [".sponsor"] } });
  await inject();
  assert.equal(await page.locator("style[data-dns-ad-cleanup]").count(), 1);
  assert.equal(await display(page, ".sponsor"), "block");
  await inject({ state: { disabled: true, selectors: [] } });
  await page.evaluate(() => document.body.append(document.createElement("div")));
  assert.equal(await page.locator("style[data-dns-ad-cleanup]").count(), 0);
  assert.equal(await display(page, "#slot"), "block");
  await inject();
  assert.equal(await display(page, "#slot"), "none");
});

test("native adapter rejects private and stale-origin configuration", async t => {
  const { page, inject } = await fixture(t);
  await inject({ private: true });
  await inject({ origin: "https://other.test" });
  await inject({ origin: "http://cleanup.test" });
  await inject({ origin: "https://cleanup.test:8443" });
  assert.equal(await page.locator("style[data-dns-ad-cleanup]").count(), 0);
  assert.equal(await display(page, "#slot"), "block");
  assert.deepEqual(await page.evaluate(() => Object.keys(localStorage)), []);
});

test("native adapter rejects iframe injection even with matching origin", async t => {
  const { page, inject, world, frameTree } = await fixture(t);
  const child = frameTree.childFrames[0].frame;
  await inject({ origin: "https://frame.test" }, await world(child.id));
  assert.equal(await page.frames().find(frame => frame.url() === "https://frame.test/")
    .locator("style[data-dns-ad-cleanup]").count(), 0);
});

test("invalid native selectors cannot override a saved opt-out or inject CSS", async t => {
  const { page, inject } = await fixture(t);
  await inject({ state: { disabled: true, selectors: ["body { display:none }"] } });
  assert.equal(await display(page, "#slot"), "block");
  await inject({ state: { disabled: false, selectors: [".sponsor", "body"] } });
  assert.equal(await display(page, "#slot"), "none");
  assert.equal(await display(page, ".sponsor"), "block");
  assert.notEqual(await display(page, "main"), "none");
});
