const puppeteer = require('puppeteer-core');
const BASE = 'http://127.0.0.1:5174';
const SCREENS = 'D:/codegitee/part-time-jobs-on-campus/docs/design-preview/screens/';
const sleep = (ms) => new Promise(r => setTimeout(r, ms));

(async () => {
  const browser = await puppeteer.launch({
    executablePath: 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    headless: 'new',
    args: ['--no-sandbox', '--disable-gpu']
  });
  const page = await browser.newPage();
  await page.setViewport({ width: 1440, height: 900, deviceScaleFactor: 1.5 });

  const errors = [];
  page.on('response', r => {
    const u = r.url();
    if (u.includes('/api/') && r.status() >= 400) errors.push(`[api ${r.status()}] ${u.replace('http://127.0.0.1:8080', '')}`);
  });
  page.on('pageerror', e => errors.push(`[pageerror] ${String(e).slice(0, 200)}`));

  async function loginAndInject(username) {
    await page.goto(BASE, { waitUntil: 'networkidle2', timeout: 60000 });
    const res = await page.evaluate(async (u) => {
      const r = await fetch('/api/v1/auth/login', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ username: u, password: '123456' })
      });
      const j = await r.json();
      if (j.code !== 0) return { ok: false, msg: j.message };
      localStorage.setItem('ws_access_token', j.data.accessToken);
      localStorage.setItem('ws_refresh_token', j.data.refreshToken);
      localStorage.setItem('ws_user', JSON.stringify({
        userId: j.data.userId, userType: j.data.userType, nickname: j.data.nickname || ''
      }));
      return { ok: true };
    }, username);
    return res;
  }

  async function visit(path, wait = 4000) {
    await page.goto(BASE + path, { waitUntil: 'networkidle2', timeout: 60000 });
    await sleep(wait);
    return page.evaluate(() => ({
      title: (document.title || '').slice(0, 80),
      text: (document.body.innerText || '').slice(0, 300).replace(/\s+/g, ' '),
      canvases: document.querySelectorAll('canvas').length,
      hasErr: !!document.querySelector('.el-page-error, .vite-error-overlay')
    }));
  }

  async function check(name, fn) {
    try {
      const ok = await fn();
      console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}`);
      return ok;
    } catch (e) {
      console.log(`FAIL  ${name}  (${String(e).slice(0, 120)})`);
      return false;
    }
  }

  const results = [];

  // ===== 管理员 =====
  let r = await loginAndInject('admin');
  results.push(await check('admin 登录注入', () => r.ok));

  let s = await visit('/admin-notices');
  results.push(await check('admin 公告管理页渲染', () => s.text.includes('公告') && !s.hasErr));
  await page.screenshot({ path: SCREENS + 'm4-admin-notices.png' });

  s = await visit('/admin-stats');
  results.push(await check(`admin 统计看板渲染(canvas=${s.canvases})`, () => s.canvases >= 2 && !s.hasErr));
  await page.screenshot({ path: SCREENS + 'm4-admin-stats.png' });

  // ===== 学生 =====
  await page.evaluate(() => ['ws_access_token', 'ws_refresh_token', 'ws_user'].forEach(k => localStorage.removeItem(k)));
  r = await loginAndInject('stu01');
  results.push(await check('stu01 登录注入', () => r.ok));

  s = await visit('/notices');
  results.push(await check('学生 通知公告页渲染', () => s.text.includes('通知公告') && !s.hasErr));
  await page.screenshot({ path: SCREENS + 'm4-stu-notices-web.png' });

  s = await visit('/messages');
  results.push(await check('学生 消息中心页渲染', () => s.text.includes('消息') && !s.hasErr));
  await page.screenshot({ path: SCREENS + 'm4-stu-messages-web.png' });

  // ===== 单位 =====
  await page.evaluate(() => ['ws_access_token', 'ws_refresh_token', 'ws_user'].forEach(k => localStorage.removeItem(k)));
  r = await loginAndInject('lib01');
  results.push(await check('lib01 登录注入', () => r.ok));

  s = await visit('/employer-stats');
  results.push(await check(`单位 统计看板渲染(canvas=${s.canvases})`, () => s.canvases >= 2 && !s.hasErr));
  await page.screenshot({ path: SCREENS + 'm4-emp-stats.png' });

  s = await visit('/notices');
  results.push(await check('单位 通知公告页渲染', () => s.text.includes('通知公告') && !s.hasErr));

  console.log('\n===== 汇总 =====');
  console.log(`通过 ${results.filter(Boolean).length} / ${results.length}`);
  if (errors.length) {
    console.log('\n--- 收集到的错误 ---');
    [...new Set(errors)].slice(0, 20).forEach(e => console.log(e));
  }
  await browser.close();
  process.exit(results.every(Boolean) ? 0 : 1);
})();
