// 本地验证 M4 修复：静态服务 dist + /api 代理到生产 + Puppeteer 全量角色隔离测试
const http = require('http');
const fs = require('fs');
const path = require('path');
const puppeteer = require('puppeteer-core');

const ROOT = path.resolve('d:/codegitee/part-time-jobs-on-campus/mobile/dist/build/h5');
const PROD = 'http://101.35.239.218';
const PORT = 8899;
const BASE = `http://localhost:${PORT}`;
const MIME = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css', '.json': 'application/json', '.png': 'image/png', '.jpg': 'image/jpeg', '.svg': 'image/svg+xml', '.ico': 'image/x-icon', '.woff': 'font/woff', '.woff2': 'font/woff2', '.ttf': 'font/ttf' };
const sleep = (ms) => new Promise(r => setTimeout(r, ms));

const server = http.createServer((req, res) => {
  const url = req.url;
  if (url.startsWith('/api/')) {
    const p = new URL(PROD + url);
    const preq = http.request({
      hostname: p.hostname, port: p.port || 80, path: p.pathname + p.search,
      method: req.method, headers: Object.assign({}, req.headers, { host: p.hostname })
    }, (pres) => { res.writeHead(pres.statusCode, pres.headers); pres.pipe(res); });
    preq.on('error', (e) => { res.writeHead(502); res.end('proxy error ' + e.message); });
    req.pipe(preq);
    return;
  }
  let p = url.split('?')[0];
  if (p === '/m/' || p === '/m') p = '/m/index.html';
  const file = path.normalize(path.join(ROOT, p.replace(/^\/m\//, '')));
  if (!file.startsWith(ROOT + path.sep) && file !== ROOT) { res.writeHead(403); res.end(); return; }
  fs.readFile(file, (err, data) => {
    if (err) { res.writeHead(404); res.end('not found'); return; }
    res.writeHead(200, { 'Content-Type': MIME[path.extname(file)] || 'application/octet-stream' });
    res.end(data);
  });
});

(async () => {
  await new Promise(r => server.listen(PORT, r));
  console.log(`local server: ${BASE}/m/`);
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
    await page.goto(BASE + '/m/', { waitUntil: 'domcontentloaded', timeout: 60000 });
    await sleep(1200);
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
    await page.goto(BASE + '/m/#' + path, { waitUntil: 'domcontentloaded', timeout: 60000 });
    await sleep(1000);
    const t1 = await bodyText();
    const h1 = await hash();
    await sleep(2500);
    const t2 = await bodyText();
    const h2 = await hash();
    return { t1, h1, t2, h2 };
  }

  const employerPages = [
    ['/pages/employer/index', '经营概览'],
    ['/pages/employer/applications', '报名审核'],
    ['/pages/employer/workhours', '请假审核'],
    ['/pages/employer/salary', '工资结算'],
    ['/pages/employer/profile', '单位档案']
  ];
  const studentPages = [
    ['/pages/index/index', '勤工助学'],
    ['/pages/jobs/list', '岗位'],
    ['/pages/applications/list', '我的申请'],
    ['/pages/employments/list', '我的勤工'],
    ['/pages/attendance/check', '打卡'],
    ['/pages/leave/list', '请假'],
    ['/pages/workhours/query', '工时'],
    ['/pages/salary/list', '我的工资'],
    ['/pages/profile/index', '个人中心']
  ];

  // ===== 1. 学生 stu01 越权访问单位端 5 页 =====
  console.log('--- 1. 学生 stu01 越权访问单位端页面 ---');
  let j = await inject('stu01');
  check('stu01 login inject', j.ok, j.msg || '');

  for (const [path, marker] of employerPages) {
    const r = await visit(path);
    const redirected = !r.h2.includes('/pages/employer/');
    const uiHidden = !r.t2.includes(marker);
    check(`stu01 访问 ${path} 被拦截`, redirected && uiHidden, `hash=${r.h2}`);
  }
  check('stu01 拦截后落在学生首页', (await hash()).includes('/pages/index/index'));

  // ===== 2. 学生 stu01 正常访问学生端页面（无回归） =====
  console.log('--- 2. 学生 stu01 正常访问学生端 ---');
  for (const [path, marker] of studentPages) {
    const r = await visit(path);
    const ok = r.h2.includes(path) && !r.h2.includes('/pages/employer/');
    check(`stu01 访问 ${path} 正常`, ok, `hash=${r.h2} 含标记=${r.t2.includes(marker)}`);
  }
  const stuMsg = await visit('/pages/message/index');
  check('stu01 访问 消息中心（共享页）正常', stuMsg.h2.includes('/pages/message/index') && stuMsg.t2.includes('消息中心'), `hash=${stuMsg.h2}`);

  // ===== 3. 单位 lib01 正常访问单位端（无回归） =====
  console.log('--- 3. 单位 lib01 正常访问单位端 ---');
  j = await inject('lib01');
  check('lib01 login inject', j.ok, j.msg || '');
  for (const [path, marker] of employerPages) {
    const r = await visit(path);
    const ok = r.h2.includes(path) && !r.h2.includes('/pages/index/index');
    check(`lib01 访问 ${path} 正常`, ok, `hash=${r.h2} 含标记=${r.t2.includes(marker)}`);
  }

  // ===== 4. 单位 lib01 越权访问学生端应被拦截 =====
  console.log('--- 4. 单位 lib01 越权访问学生端 ---');
  for (const [path] of [['/pages/salary/list', ''], ['/pages/applications/list', ''], ['/pages/index/index', '']]) {
    const r = await visit(path);
    const ok = !r.h2.includes(path) && r.h2.includes('/pages/employer/index');
    check(`lib01 访问 ${path} 被拦截`, ok, `hash=${r.h2}`);
  }

  if (errors.length) {
    console.log('--- 页面错误 ---');
    errors.slice(0, 10).forEach(e => console.log('  ' + e));
  }
  console.log(`===== 汇总 =====\n通过 ${results.filter(Boolean).length} / ${results.length}`);
  await browser.close();
  server.close();
  process.exit(results.every(Boolean) ? 0 : 1);
})();
