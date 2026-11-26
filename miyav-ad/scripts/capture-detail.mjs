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

async function scroll(y) {
  await page.evaluate((top) => {
    const el = [...document.querySelectorAll('div')].find(
      (node) => node.scrollHeight > node.clientHeight + 40 && node.clientHeight > 200,
    );
    if (el) el.scrollTop = top;
  }, y);
}

await page.goto('http://localhost:8082/adoption', { waitUntil: 'networkidle' });
await page.getByText('Lulu').first().waitFor();
await page.waitForTimeout(500);
await hideDevLog();
await page.screenshot({ path: path.join(out, 'adoption.png') });
await scroll(640);
await page.waitForTimeout(250);
await hideDevLog();
await page.screenshot({ path: path.join(out, 'adoption-list.png') });

await page.goto('http://localhost:8082/adoption/9395f06d-b6df-4f2f-932d-396fa837d8ea', {
  waitUntil: 'networkidle',
});
await page.waitForTimeout(1200);
await hideDevLog();
await page.screenshot({ path: path.join(out, 'adoption-detail.png') });
await scroll(520);
await page.waitForTimeout(250);
await hideDevLog();
await page.screenshot({ path: path.join(out, 'adoption-detail-more.png') });
console.log('detail', page.url(), (await page.locator('body').innerText()).slice(0, 240));
await browser.close();
