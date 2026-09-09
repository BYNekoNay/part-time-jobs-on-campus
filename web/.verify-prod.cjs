const puppeteer = require('puppeteer-core');
const PROD = 'http://101.35.239.218';
const SCREENS = 'D:/codegitee/part-time-jobs-on-campus/docs/design-preview/screens/';
const sleep = (ms) => new Promise(r => setTimeout(r, ms));

(async () => {
  const browser = await puppeteer.launch({
    executablePath: 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    headless: 'new',
    args: ['--no-sandbox', '--disable-gpu']
  });
  const page = await browser.newPage();
  const errors = [];
  page.on('response', r => { if (r.url().includes('/api/') && r.status() >= 400) errors.push(`[api ${r.status()}] ${r.url()}`); });
  page.on('pageerror', e => errors.push(`[pageerror] ${String(e).slice(0, 200)}`));

  async function check(name, fn) {
    try { const ok = await fn(); console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}`); return ok; }
    catch (e) { console.log(`FAIL  ${name}  (${String(e).slice(0, 120)})`); return false; }
  }
  const results = [];

  // ===== Web 端（管理端） =====
  await page.setViewport({ width: 1440, height: 900, deviceScaleFactor: 1.5 });
  await page.goto(PROD, { waitUntil: 'networkidle2', timeout: 60000 });
  await sleep(2000);
  let r = await page.evaluate(async () => {
    const res = await fetch('/api/v1/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: 'admin', password: '123456' }) });
    const j = await res.json();
    if (j.code !== 0) return { ok: false, msg: j.message };
    localStorage.setItem('ws_access_token', j.data.accessToken);
    localStorage.setItem('ws_refresh_token', j.data.refreshToken);
    localStorage.setItem('ws_user', JSON.stringify({ userId: j.data.userId, userType: j.data.userType, nickname: j.data.nickname || '' }));
    return { ok: true };
  });
  results.push(await check('prod web admin 登录注入', () => r.ok));
  await page.goto(PROD + '/admin-notices', { waitUntil: 'networkidle2', timeout: 60000 });
  await sleep(4000);
  const an = await page.evaluate(() => ({ text: (document.body.innerText || '').slice(0, 200).replace(/\s+/g, ' '), hasErr: !!document.querySelector('.el-page-error') }));
  results.push(await check('prod web 公告管理页', () => an.text.includes('公告') && !an.hasErr));
  await page.screenshot({ path: SCREENS + 'prod-admin-notices.png' });
  await page.goto(PROD + '/admin-stats', { waitUntil: 'networkidle2', timeout: 60000 });
  await sleep(4000);
  const stats = await page.evaluate(() => ({ canvases: document.querySelectorAll('canvas').length }));
  results.push(await check(`prod web 统计看板图表(canvas=${stats.canvases})`, () => stats.canvases >= 2));
  await page.screenshot({ path: SCREENS + 'prod-admin-stats.png' });

  // ===== 移动端 H5 =====
  await page.setViewport({ width: 390, height: 844, deviceScaleFactor: 2 });
  await page.goto(PROD + '/m/', { waitUntil: 'networkidle2', timeout: 60000 });
  await sleep(2000);
  await page.evaluate(() => {
    const ins = Array.from(document.querySelectorAll('.login-card input'));
    const setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
    const fill = (el, val) => { setter.call(el, val); el.dispatchEvent(new Event('input', { bubbles: true })); };
    fill(ins[0], 'stu01'); fill(ins[1], '123456');
  });
  await page.evaluate(() => {
    const b = Array.from(document.querySelectorAll('uni-button, button')).find(x => (x.textContent || '').includes('登'));
    if (b) b.click();
  });
  await sleep(6000);
  results.push(await check('prod 移动端学生登录跳转首页', () => page.url().includes('#/pages/index/index')));
  const mh = await page.evaluate(() => ({
    banner: !!document.querySelector('.banner'),
    notices: document.querySelectorAll('.notice-item').length,
    tabbar: !!document.querySelector('.tabbar')
  }));
  results.push(await check(`prod 移动端首页(banner=${mh.banner}, 公告=${mh.notices}, tabbar=${mh.tabbar})`, () => mh.banner && mh.notices >= 1 && mh.tabbar));
  await page.screenshot({ path: SCREENS + 'prod-m-stu-home.png' });
  await page.goto(PROD + '/m/#/pages/message/index', { waitUntil: 'networkidle2', timeout: 60000 });
  await sleep(3500);
  const mm = await page.evaluate(() => ({ cards: document.querySelectorAll('.msg-card').length, toolbar: !!document.querySelector('.toolbar-tip') }));
  results.push(await check(`prod 移动端消息中心(卡片=${mm.cards})`, () => mm.toolbar));
  await page.screenshot({ path: SCREENS + 'prod-m-stu-messages.png' });
  await page.goto(PROD + '/m/#/pages/notice/list', { waitUntil: 'networkidle2', timeout: 60000 });
  await sleep(3500);
  const mn = await page.evaluate(() => ({ cards: document.querySelectorAll('.notice-card').length }));
  results.push(await check(`prod 移动端公告列表(卡片=${mn.cards})`, () => mn.cards >= 1));
  await page.screenshot({ path: SCREENS + 'prod-m-stu-notices.png' });

  console.log('\n===== 汇总 =====');
  console.log(`通过 ${results.filter(Boolean).length} / ${results.length}`);
  if (errors.length) { console.log('\n--- 收集到的错误 ---'); [...new Set(errors)].slice(0, 15).forEach(e => console.log(e)); }
  await browser.close();
  process.exit(results.every(Boolean) ? 0 : 1);
})();
