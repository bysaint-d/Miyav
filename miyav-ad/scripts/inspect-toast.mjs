import playwright from 'file:///C:/Users/ELMIR_/Desktop/save%20miyav/Miyav/node_modules/playwright/index.js';

const { chromium } = playwright;
const browser = await chromium.launch({ channel: 'chrome' });
const page = await (await browser.newContext({ viewport: { width: 390, height: 844 } })).newPage();
const hits = [];
page.on('response', async (res) => {
  const url = res.url();
  if (!url.includes('adoption_listings')) return;
  const json = await res.json().catch(() => null);
  hits.push({ url: url.slice(0, 180), sample: JSON.stringify(json)?.slice(0, 400) });
});
await page.goto('http://localhost:8082/adoption', { waitUntil: 'networkidle' });
await page.waitForTimeout(1500);
const count = await page.locator('text=Unexpected').count();
const frames = page.frames().map((f) => f.url());
console.log('locator', count, 'frames', frames);
console.log(JSON.stringify(hits, null, 2));
await browser.close();
