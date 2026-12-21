/**
 * 按文件名生成 PNG（只转指定 SVG，避免全量重跑）
 * 用法：node svg2png_selected.cjs fig_4_1_function_tree.svg fig_4_1_function_tree_student.svg ...
 */
const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');

const CANDIDATES = [
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe',
  'C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe'
];
const EDGE = CANDIDATES.find(p => fs.existsSync(p));
const SRC = path.resolve(__dirname, '..', 'figures');
const OUT = path.join(SRC, 'png');
if (!fs.existsSync(OUT)) fs.mkdirSync(OUT, { recursive: true });

const files = process.argv.slice(2);
if (!EDGE) { console.error('未找到 Edge/Chrome 可执行文件'); process.exit(1); }

(async () => {
  const browser = await puppeteer.launch({
    executablePath: EDGE,
    headless: 'new',
    args: ['--no-sandbox', '--disable-gpu', '--allow-file-access-from-files']
  });
  for (const f of files) {
    const svgRaw = fs.readFileSync(path.join(SRC, f), 'utf-8');
    const vb = svgRaw.match(/viewBox="([\d.\s-]+)"/);
    const p = vb[1].trim().split(/\s+/).map(Number);
    const vbW = p[2] - p[0], vbH = p[3] - p[1];
    const page = await browser.newPage();
    const fileUrl = 'file:///' + path.join(SRC, f).replace(/\\/g, '/');
    await page.setViewport({ width: Math.ceil(vbW), height: Math.ceil(vbH), deviceScaleFactor: 2 });
    await page.goto(fileUrl, { waitUntil: 'load', timeout: 60000 });
    await new Promise(r => setTimeout(r, 600));
    await page.screenshot({ path: path.join(OUT, f.replace('.svg', '.png')) });
    console.log(`OK ${f} -> ${vbW}x${vbH} @2x`);
    await page.close();
  }
  await browser.close();
  console.log('ALL DONE');
})();
