const puppeteer = require('puppeteer-core');
(async () => {
  const browser = await puppeteer.launch({
    executablePath: 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    headless: 'new',
    args: ['--no-sandbox', '--disable-gpu']
  });
  const page = await browser.newPage();
  await page.setViewport({ width: 390, height: 844, deviceScaleFactor: 2 });
  page.on('response', r => { if (r.url().includes('/api/')) console.log('[api]', r.status(), r.url().replace('http://127.0.0.1:5176', '')); });
  page.on('pageerror', e => console.log('[pageerror]', String(e).slice(0, 300)));
  await page.goto('http://127.0.0.1:5176/m/', { waitUntil: 'networkidle2', timeout: 60000 });
  await new Promise(r => setTimeout(r, 2500));
  await page.evaluate(() => {
    const ins = Array.from(document.querySelectorAll('.login-card input'));
    const setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
    const fill = (el, val) => { setter.call(el, val); el.dispatchEvent(new Event('input', { bubbles: true })); };
    fill(ins[0], 'stu01');
    fill(ins[1], '123456');
  });
  const vals = await page.evaluate(() => Array.from(document.querySelectorAll('.login-card input')).map(i => i.value));
  console.log('[input values]', JSON.stringify(vals));
  await page.evaluate(() => {
    const btns = Array.from(document.querySelectorAll('uni-button, button'));
    const b = btns.find(x => (x.textContent || '').includes('登'));
    if (b) b.click();
  });
  await new Promise(r => setTimeout(r, 6000));
  console.log('[final url]', page.url());
  const hasBanner = await page.$$eval('.banner', els => els.length);
  const hasTabBar = await page.$$eval('.tabbar', els => els.length);
  console.log('banner:', hasBanner, 'tabbar:', hasTabBar);
  await page.screenshot({ path: 'docs/design-preview/screens/mob-02-student-home.png' });
  await browser.close();
})();
