import { mkdir } from 'node:fs/promises';
import path from 'node:path';
import playwright from 'file:///C:/Users/ELMIR_/Desktop/save%20miyav/Miyav/node_modules/playwright/index.js';

const { chromium } = playwright;

const out = path.resolve('public/captures');
const base = 'http://localhost:8082';

async function ready(page) {
  await page.waitForFunction(
    () => (document.body?.innerText || '').includes('miyav') || (document.body?.innerText || '').length > 40,
    null,
    { timeout: 30000 },
  );
  await page.waitForTimeout(600);
}

async function shot(page, name) {
  await page.screenshot({ path: path.join(out, `${name}.png`) });
}

async function scrollTo(page, top) {
  await page.evaluate((y) => {
    const el = [...document.querySelectorAll('div')].find(
      (node) => node.scrollHeight > node.clientHeight + 40 && node.clientHeight > 200,
    );
    if (el) el.scrollTop = y;
  }, top);
  await page.waitForTimeout(250);
}

const browser = await chromium.launch({ channel: 'chrome' });
const context = await browser.newContext({
  viewport: { width: 390, height: 844 },
  deviceScaleFactor: 3,
  locale: 'az-AZ',
  geolocation: { latitude: 40.409264, longitude: 49.867092 },
  permissions: ['geolocation'],
  colorScheme: 'light',
});
const page = await context.newPage();
await mkdir(out, { recursive: true });

await page.goto(base + '/', { waitUntil: 'networkidle' });
await ready(page);
await shot(page, 'home');
await scrollTo(page, 430);
await shot(page, 'home-services');
await scrollTo(page, 980);
await shot(page, 'home-nearby');

const routes = [
  ['/search', 'search'],
  ['/search?kind=walking', 'search-walking'],
  ['/map', 'map'],
  ['/adoption', 'adoption'],
  ['/bookings', 'bookings'],
  ['/profile', 'profile'],
  ['/pets', 'pets'],
  ['/settings', 'settings'],
  ['/auth', 'auth'],
];

for (const [route, name] of routes) {
  await page.goto(base + route, { waitUntil: 'networkidle' });
  await ready(page);
  await shot(page, name);
}

await page.goto(base + '/search', { waitUntil: 'networkidle' });
await ready(page);
const mapButton = page.getByText('Xəritə', { exact: true });
if (await mapButton.count()) {
  await mapButton.first().click();
  await page.waitForTimeout(800);
  await shot(page, 'search-map');
}

await browser.close();
console.log('captures written to', out);
