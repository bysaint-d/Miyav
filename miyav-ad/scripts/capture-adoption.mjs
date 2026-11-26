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

await page.goto('http://localhost:8082/adoption', { waitUntil: 'networkidle' });
await page.getByText('Lulu').first().waitFor({ timeout: 20000 });
await page.waitForTimeout(1200);
const close = page.getByRole('button', { name: /close|bağla|dismiss/i });
const x = page.locator('text=Unexpected text node').locator('xpath=..').locator('button');
if (await x.count()) await x.first().click().catch(() => {});
await page.waitForTimeout(400);
await page.screenshot({ path: path.join(out, 'adoption.png') });

await page.evaluate((y) => {
  const el = [...document.querySelectorAll('div')].find(
    (node) => node.scrollHeight > node.clientHeight + 40 && node.clientHeight > 200,
  );
  if (el) el.scrollTop = y;
}, 280);
await page.waitForTimeout(300);
await page.screenshot({ path: path.join(out, 'adoption-lulu.png') });

await page.getByText('Lulu').first().click();
await page.waitForTimeout(1500);
await page.screenshot({ path: path.join(out, 'adoption-detail.png') });
console.log(page.url());
await browser.close();
