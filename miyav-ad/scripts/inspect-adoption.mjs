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
  })
).newPage();
await page.goto('http://localhost:8082/adoption', { waitUntil: 'networkidle' });
await page.getByText('Lulu').first().waitFor();
await page.waitForTimeout(800);
const info = await page.evaluate(() => {
  const links = [...document.querySelectorAll('a')].map((a) => a.getAttribute('href')).slice(0, 20);
  const toast = [...document.querySelectorAll('div')].find((el) =>
    (el.innerText || '').startsWith('Unexpected text node'),
  );
  return { links, toast: toast ? toast.className : null, text: document.body.innerText.slice(0, 500) };
});
console.log(JSON.stringify(info, null, 2));
await page.evaluate(() => {
  const toast = [...document.querySelectorAll('div')].find((el) =>
    (el.innerText || '').includes('Unexpected text node'),
  );
  toast?.remove();
});
await page.screenshot({ path: path.join(out, 'adoption-clean.png') });
await browser.close();
