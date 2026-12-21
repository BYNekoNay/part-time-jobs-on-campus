const puppeteer = require('puppeteer-core');
const PROD = process.env.BASE_URL || 'http://localhost:5173';
const OUT = 'D:/codegitee/part-time-jobs-on-campus/docs/论文/figures/png/';
const sleep = (ms) => new Promise(r => setTimeout(r, ms));

(async () => {
  const browser = await puppeteer.launch({
    executablePath: 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
    headless: 'new',
    args: ['--no-sandbox', '--disable-gpu']
  });
  const page = await browser.newPage();
  page.on('pageerror', e => console.log('[pageerror] ' + String(e).slice(0, 160)));

  async function nav(url, wait = 5000) {
    await page.goto(url, { waitUntil: 'domcontentloaded', timeout: 90000 }).catch(e => console.log('[goto] ' + String(e).slice(0, 100)));
    await sleep(wait);
  }
  async function loginAndInject(username) {
    const { ok, msg } = await page.evaluate(async (uname) => {
      const res = await fetch('/api/v1/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: uname, password: process.env.SMOKE_PASSWORD }) });
      const j = await res.json();
      if (j.code !== 0) return { ok: false, msg: j.message };
      localStorage.setItem('ws_access_token', j.data.accessToken);
      localStorage.setItem('ws_refresh_token', j.data.refreshToken);
      localStorage.setItem('ws_user', JSON.stringify({ userId: j.data.userId, userType: j.data.userType, nickname: j.data.nickname || '' }));
      return { ok: true };
    }, username);
    return ok;
  }
  async function snap(path, wait = 4000) {
    await nav(PROD + path, wait);
    await page.evaluate(() => window.scrollTo(0, 0));
    await sleep(300);
  }

  // ===== Web 端 =====
  await page.setViewport({ width: 1440, height: 900, deviceScaleFactor: 1.5 });
  await nav(PROD + '/login', 4000);
  await page.evaluate(() => localStorage.clear());
  await page.reload({ waitUntil: 'domcontentloaded', timeout: 60000 }).catch(()=>{});
  await sleep(4000);
  await page.screenshot({ path: OUT + 'screenshot_login.png', fullPage: false });
  console.log('OK screenshot_login.png');

  // 管理员
  await nav(PROD, 2000);
  const r1 = await loginAndInject('admin');
  if (!r1) { console.log('admin 登录失败'); process.exit(1); }
  await snap('/admin-stats', 6000);
  await page.screenshot({ path: OUT + 'screenshot_admin_stats.png' }); console.log('OK screenshot_admin_stats.png');
  await snap('/admin-salary-audit', 6000);
  await page.screenshot({ path: OUT + 'screenshot_admin_salary.png' }); console.log('OK screenshot_admin_salary.png');

  // 学生
  await nav(PROD, 2000);
  if (!await loginAndInject('stu01')) { console.log('stu01 登录失败'); process.exit(1); }
  await snap('/dashboard', 5000);
  await page.screenshot({ path: OUT + 'screenshot_student_dashboard.png' }); console.log('OK screenshot_student_dashboard.png');
  await snap('/jobs', 5000);
  await page.screenshot({ path: OUT + 'screenshot_jobs.png' }); console.log('OK screenshot_jobs.png');
  await snap('/my-applications', 5000);
  await page.screenshot({ path: OUT + 'screenshot_my_apply.png' }); console.log('OK screenshot_my_apply.png');
  await snap('/my-salary', 5000);
  await page.screenshot({ path: OUT + 'screenshot_stu_salary.png' }); console.log('OK screenshot_stu_salary.png');

  // 单位
  await nav(PROD, 2000);
  if (!await loginAndInject('lib01')) { console.log('lib01 登录失败'); process.exit(1); }
  await snap('/employer-dashboard', 5000);
  await page.screenshot({ path: OUT + 'screenshot_employer_dashboard.png' }); console.log('OK screenshot_employer_dashboard.png');
  await snap('/salary', 5000);
  await page.screenshot({ path: OUT + 'screenshot_salary.png' }); console.log('OK screenshot_salary.png');

  // ===== 移动端 H5 =====
  await page.setViewport({ width: 390, height: 844, deviceScaleFactor: 2 });
  const mBase = PROD + '/m/';
  async function mLogin(username) {
    await nav(mBase, 4000);
    await page.evaluate((uname) => {
      const ins = Array.from(document.querySelectorAll('.login-card input'));
      if (ins.length < 2) return;
      const setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
      const fill = (el, val) => { setter.call(el, val); el.dispatchEvent(new Event('input', { bubbles: true })); };
      fill(ins[0], uname); fill(ins[1], process.env.SMOKE_PASSWORD);
    }, username);
    await page.evaluate(() => { const b = Array.from(document.querySelectorAll('uni-button, button')).find(x => (x.textContent || '').includes('登')); if (b) b.click(); });
    await sleep(7000);
  }
  await mLogin('stu01');
  await page.screenshot({ path: OUT + 'screenshot_m_index.png' }); console.log('OK screenshot_m_index.png');
  await nav(mBase + '#/pages/jobs/list', 4500);
  await page.screenshot({ path: OUT + 'screenshot_m_jobs.png' }); console.log('OK screenshot_m_jobs.png');
  await mLogin('lib01');
  await nav(mBase + '#/pages/employer/index', 4500);
  await page.screenshot({ path: OUT + 'screenshot_m_employer.png' }); console.log('OK screenshot_m_employer.png');

  await browser.close();
  console.log('ALL SCREENSHOTS DONE');
})();