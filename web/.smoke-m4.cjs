const puppeteer = require('puppeteer-core');
const BASE = 'http://127.0.0.1:5176/m/';
const SCREENS = 'D:/codegitee/part-time-jobs-on-campus/docs/design-preview/screens/';
const sleep = (ms) => new Promise(r => setTimeout(r, ms));

(async () => {
  const browser = await puppeteer.launch({
    executablePath: 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    headless: 'new',
    args: ['--no-sandbox', '--disable-gpu']
  });
  const page = await browser.newPage();
  await page.setViewport({ width: 390, height: 844, deviceScaleFactor: 2 });

  const errors = [];
  page.on('response', r => {
    const u = r.url();
    if (u.includes('/api/') && r.status() >= 400) {
      errors.push(`[api ${r.status()}] ${u.replace('http://127.0.0.1:8080', '')}`);
    }
  });
  page.on('pageerror', e => errors.push(`[pageerror] ${String(e).slice(0, 200)}`));
  page.on('console', m => {
    const t = m.text();
    if (t && (t.includes('error') || t.includes('Error'))) errors.push(`[console] ${t.slice(0, 200)}`);
  });

  async function login(username, password) {
    await page.goto(BASE, { waitUntil: 'networkidle2', timeout: 60000 });
    await sleep(2000);
    await page.evaluate((u, p) => {
      const ins = Array.from(document.querySelectorAll('.login-card input'));
      const setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
      const fill = (el, val) => { setter.call(el, val); el.dispatchEvent(new Event('input', { bubbles: true })); };
      fill(ins[0], u);
      fill(ins[1], p);
    }, username, password);
    await page.evaluate(() => {
      const b = Array.from(document.querySelectorAll('uni-button, button')).find(x => (x.textContent || '').includes('登'));
      if (b) b.click();
    });
    await sleep(5000);
    return page.url();
  }

  async function gotoHash(hash, wait = 3500) {
    await page.goto(`${BASE}#${hash}`, { waitUntil: 'networkidle2', timeout: 60000 });
    await sleep(wait);
    return page.evaluate(() => ({
      text: (document.body.innerText || '').slice(0, 500).replace(/\s+/g, ' '),
      hasErr: !!document.querySelector('.page-error')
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

  // ===== 学生端 =====
  const stuUrl = await login('stu01', '123456');
  results.push(await check('学生登录后跳转首页', () => page.url().includes('#/pages/index/index')));

  const home = await page.evaluate(() => ({
    hasBanner: !!document.querySelector('.banner'),
    quickCount: document.querySelectorAll('.quick-item').length,
    noticeCount: document.querySelectorAll('.notice-item').length,
    tabbar: !!document.querySelector('.tabbar')
  }));
  results.push(await check(`学生首页渲染(banner=${home.hasBanner}, 快捷=${home.quickCount}, 公告=${home.noticeCount}, tabbar=${home.tabbar})`, () => home.hasBanner && home.quickCount >= 8 && home.noticeCount >= 1 && home.tabbar));
  await page.screenshot({ path: SCREENS + 'm4-stu-home.png' });

  // 公告列表页
  const noticeList = await gotoHash('/pages/notice/list');
  results.push(await check('公告列表页渲染', () => noticeList.text.includes('通知公告') && !noticeList.hasErr));
  await page.screenshot({ path: SCREENS + 'm4-stu-notices.png' });

  // 消息中心
  const msgCenter = await gotoHash('/pages/message/index');
  const msgState = await page.evaluate(() => ({
    toolbar: !!document.querySelector('.toolbar-tip'),
    cards: document.querySelectorAll('.msg-card').length
  }));
  results.push(await check(`消息中心渲染(提示=${msgState.toolbar}, 卡片=${msgState.cards})`, () => msgState.toolbar && !msgState.cards === false));
  await page.screenshot({ path: SCREENS + 'm4-stu-messages.png' });

  const stuPages = [
    ['/pages/attendance/check', '考勤打卡'],
    ['/pages/leave/list', '请假'],
    ['/pages/workhours/query', '我的工时'],
    ['/pages/salary/list', '我的工资'],
    ['/pages/reputation/index', '信誉'],
    ['/pages/dispute/list', '劳动纠纷'],
    ['/pages/profile/index', '我的']
  ];
  for (const [hash, label] of stuPages) {
    const s = await gotoHash(hash);
    results.push(await check(`学生页 ${label} 渲染`, () => s.text.length > 20 && !s.hasErr));
  }

  // ===== 单位端 =====
  await page.evaluate(() => {
    const k = ['ws_access_token', 'ws_refresh_token', 'ws_user_info'];
    k.forEach(x => localStorage.removeItem(x));
  });
  const empUrl = await login('lib01', '123456');
  results.push(await check('单位登录后跳转工作台', () => page.url().includes('#/pages/employer/index')));

  const emp = await page.evaluate(() => ({
    hasBanner: !!document.querySelector('.banner'),
    stats: document.querySelectorAll('.stat-card').length,
    tabbar: !!document.querySelector('.tabbar')
  }));
  results.push(await check(`单位工作台渲染(banner=${emp.hasBanner}, 统计卡=${emp.stats}, tabbar=${emp.tabbar})`, () => emp.hasBanner && emp.stats >= 4 && emp.tabbar));
  await page.screenshot({ path: SCREENS + 'm4-emp-home.png' });

  const empPages = [
    ['/pages/employer/applications', '报名审核'],
    ['/pages/employer/workhours', '工时与请假'],
    ['/pages/employer/salary', '工资结算'],
    ['/pages/employer/profile', '单位我的']
  ];
  for (const [hash, label] of empPages) {
    const s = await gotoHash(hash);
    results.push(await check(`单位页 ${label} 渲染`, () => s.text.length > 20 && !s.hasErr));
  }

  console.log('\n===== 汇总 =====');
  console.log(`通过 ${results.filter(Boolean).length} / ${results.length}`);
  if (errors.length) {
    console.log('\n--- 收集到的错误 ---');
    [...new Set(errors)].slice(0, 20).forEach(e => console.log(e));
  }
  await browser.close();
  process.exit(results.every(Boolean) ? 0 : 1);
})();
