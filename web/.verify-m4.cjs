const puppeteer = require('puppeteer-core');
const PROD = 'http://101.35.239.218';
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
  page.on('pageerror', e => errors.push('[pageerror] ' + String(e).slice(0, 200)));
  page.on('console', m => { if (m.type() === 'error') errors.push('[console] ' + m.text().slice(0, 260)); });
  const results = [];
  const check = (name, ok, extra = '') => { console.log(`${ok ? 'PASS' : 'FAIL'}  ${name}${extra ? '  (' + extra + ')' : ''}`); results.push(ok); };

  async function inject(username) {
    await page.goto(PROD + '/m/', { waitUntil: 'domcontentloaded', timeout: 60000 });
    await sleep(1500);
    return await page.evaluate(async (u) => {
      const res = await fetch('/api/v1/auth/login', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: u, password: '123456' }) });
      const b = await res.json();
      if (b.code !== 0) return { ok: false, msg: b.message };
      // 与 uni.setStorageSync 一致：写入 uni-h5 包装格式 {"type":...,"data":...}
      localStorage.setItem('ws_access_token', JSON.stringify({ type: 'string', data: b.data.accessToken }));
      localStorage.setItem('ws_refresh_token', JSON.stringify({ type: 'string', data: b.data.refreshToken }));
      localStorage.setItem('ws_user_info', JSON.stringify({ type: 'object', data: { userId: b.data.userId, userType: b.data.userType, nickname: b.data.nickname || '' } }));
      return { ok: true };
    }, username);
  }

  const hash = () => page.evaluate(() => location.hash || '');
  const bodyText = () => page.evaluate(() => (document.body.textContent || '').replace(/\s+/g, ''));

  async function visit(path) {
    await page.goto(PROD + '/m/#' + path, { waitUntil: 'domcontentloaded', timeout: 60000 });
    await sleep(800);
    const t1 = await bodyText();
    const h1 = await hash();
    await sleep(2500);
    const t2 = await bodyText();
    const h2 = await hash();
    return { t1, h1, t2, h2 };
  }

  // ===== 1. 学生 stu01 越权访问单位端 5 页 =====
  console.log('--- 学生 stu01 越权访问单位端页面 ---');
  let j = await inject('stu01');
  check('stu01 login inject', j.ok, j.msg || '');

  const employerPages = [
    ['/pages/employer/index', '经营概览'],
    ['/pages/employer/applications', '报名审核'],
    ['/pages/employer/workhours', '请假审核'],
    ['/pages/employer/salary', '工资结算'],
    ['/pages/employer/profile', '单位档案']
  ];
  for (const [path, marker] of employerPages) {
    const r = await visit(path);
    const redirected = !r.h2.includes('/pages/employer/');
    const uiHidden = !r.t2.includes(marker);
    const toast = r.t1.includes('当前账号无权访问该页面');
    check(`stu01 访问 ${path} 被拦截`, redirected && uiHidden, `hash=${r.h2} toast=${toast}`);
  }
  check('stu01 拦截后落在学生首页', (await hash()).includes('/pages/index/index'));

  // ===== 2. 学生正常访问学生端页面（无回归） =====
  console.log('--- 学生 stu01 正常访问学生端 ---');
  const stu = await visit('/pages/salary/list');
  check('stu01 访问 我的工资 正常', stu.h2.includes('/pages/salary/list') && stu.t2.includes('我的工资'), `hash=${stu.h2}`);
  const stuMsg = await visit('/pages/message/index');
  check('stu01 访问 消息中心（共享页）正常', stuMsg.h2.includes('/pages/message/index') && stuMsg.t2.includes('消息中心'), `hash=${stuMsg.h2}`);

  // ===== 3. 单位 lib01 正常访问单位端（无回归） =====
  console.log('--- 单位 lib01 正常访问单位端 ---');
  j = await inject('lib01');
  check('lib01 login inject', j.ok, j.msg || '');
  const emp1 = await visit('/pages/employer/index');
  check('lib01 访问 工作台 正常', emp1.h2.includes('/pages/employer/index') && emp1.t2.includes('经营概览'), `hash=${emp1.h2}`);
  const emp4 = await visit('/pages/employer/salary');
  check('lib01 访问 工资结算 正常', emp4.h2.includes('/pages/employer/salary') && emp4.t2.includes('新建结算单'), `hash=${emp4.h2}`);
  const emp2 = await visit('/pages/employer/applications');
  check('lib01 访问 报名审核 正常', emp2.h2.includes('/pages/employer/applications') && emp2.t2.includes('报名审核'), `hash=${emp2.h2}`);

  // ===== 4. 单位 lib01 访问学生端页面应被拦截 =====
  console.log('--- 单位 lib01 越权访问学生端 ---');
  const inv = await visit('/pages/salary/list');
  const redirected2 = !inv.h2.includes('/pages/salary/list');
  check('lib01 访问学生工资页被拦截', redirected2 && inv.h2.includes('/pages/employer/index'), `hash=${inv.h2}`);

  if (errors.length) {
    console.log('--- 页面错误 ---');
    errors.slice(0, 10).forEach(e => console.log('  ' + e));
  }
  console.log(`===== 汇总 =====\n通过 ${results.filter(Boolean).length} / ${results.length}`);
  await browser.close();
  process.exit(results.every(Boolean) ? 0 : 1);
})();
