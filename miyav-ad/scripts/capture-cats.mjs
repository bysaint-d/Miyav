import playwright from 'file:///C:/Users/ELMIR_/Desktop/save%20miyav/Miyav/node_modules/playwright/index.js';
import path from 'node:path';

const { chromium } = playwright;
const out = path.resolve('public/captures');
const browser = await chromium.launch({ channel: 'chrome' });
const page = await (
  await browser.newContext({
    viewport: { width: 390, height: 844 },
    deviceScaleFactor: 3,
    locale: 'az-AZ',
    colorScheme: 'light',
  })
).newPage();

async function hideDevLog() {
  const loc = page.locator('text=Unexpected text node');
  if (await loc.count()) {
    await loc.first().evaluate((el) => {
      let node = el;
      while (node.parentElement && node.parentElement !== document.body) node = node.parentElement;
      node.remove();
    });
  }
}

await page.goto('http://localhost:8082/adoption', { waitUntil: 'networkidle' });
await page.getByText('Pişik', { exact: true }).first().click();
await page.waitForTimeout(900);
await hideDevLog();
await page.screenshot({ path: path.join(out, 'cats-adoption.png') });

const ids = [];
page.on('response', async (res) => {
  if (!res.url().includes('adoption_listings')) return;
  const json = await res.json().catch(() => null);
  if (Array.isArray(json)) {
    for (const row of json) {
      if (row.species === 'cat') ids.push({ id: row.id, name: row.name });
    }
  }
});
await page.reload({ waitUntil: 'networkidle' });
await page.getByText('Pişik', { exact: true }).first().click();
await page.waitForTimeout(800);
console.log(JSON.stringify(ids.slice(0, 6)));
if (ids[1]) {
  await page.goto(`http://localhost:8082/adoption/${ids[1].id}`, { waitUntil: 'networkidle' });
  await page.waitForTimeout(800);
  await hideDevLog();
  await page.screenshot({ path: path.join(out, 'cats-profile.png') });
  console.log('opened', ids[1].name);
}
await browser.close();
