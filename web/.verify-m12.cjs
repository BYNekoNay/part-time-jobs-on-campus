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
  const txt = () => page.evaluate(() => (document.body.textContent || '').replace(/\s+/g, ''));

  // ===== 学生端：M1 岗位要求 + M2 工资页 =====
  console.log('--- 学生端 stu01 ---');
  let j = await inject('stu01');
  check('stu01 login inject', j.ok, j.msg || '');
  await page.goto(PROD + '/m/#/pages/jobs/detail?id=7', { waitUntil: 'networkidle2', timeout: 60000 });
  await sleep(3500);
  let t = await txt();
  console.log('  [detail body]', t.slice(0, 200));
  check('M1 岗位详情显示中文要求', t.includes('服从安排') && !t.includes('????'), '');
  await page.goto(PROD + '/m/#/pages/salary/list', { waitUntil: 'networkidle2', timeout: 60000 });
  await sleep(3500);
  const loadedChunks = await page.evaluate(() => performance.getEntriesByType('resource').map(e => e.name).filter(n => /salary|pages-/i.test(n)));
  console.log('  [loaded chunks]', JSON.stringify(loadedChunks.slice(0, 12)));
  t = await txt();
  console.log('  [salary body]', t.slice(0, 200));
  check('M2 学生工资页显示"无扣除"', t.includes('扣除明细：无扣除') && !t.includes('扣除明细：?'), '');
  console.log('--- 单位端 lib01 ---');
  j = await inject('lib01');
  check('lib01 login inject', j.ok, j.msg || '');
  await page.goto(PROD + '/m/#/pages/employer/salary', { waitUntil: 'networkidle2', timeout: 60000 });
  await sleep(3500);
  t = await txt();
  console.log('  [salary] 无扣除=', t.includes('无扣除'), '含"扣除明细：?"=', t.includes('扣除明细：?'), '扣除位置=', t.indexOf('扣除明细'));
  const sub = await page.evaluate(() => {
    const amt = document.querySelector('.sal-card .sal-amount');
    const s = amt ? amt.outerHTML : 'NO';
    return { subCount: document.querySelectorAll('.sal-amount-sub').length, amountLen: s.length, amountEnd: s.slice(Math.max(0, s.length - 320)) };
  });
  console.log('  salary-struct:', JSON.stringify(sub));
  check('M2 学生工资页显示"无扣除"', t.includes('扣除明细：无扣除') && !t.includes('扣除明细：?'), '');

  console.log('\n===== 汇总 =====');
  console.log(`通过 ${results.filter(Boolean).length} / ${results.length}`);
  if (errors.length) { console.log('--- 收集的错误 ---'); [...new Set(errors)].slice(0, 10).forEach(e => console.log(e)); }
  await browser.close();
  process.exit(results.every(Boolean) ? 0 : 1);
})().catch(e => { console.log('FATAL', String(e).slice(0, 300)); process.exit(1); });