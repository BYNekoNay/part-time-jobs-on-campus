const puppeteer = require('puppeteer-core');
const fs = require('fs');
const path = require('path');

const EDGE = 'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe';
const SRC = 'D:\\codegitee\\part-time-jobs-on-campus\\docs\\论文\\figures';
const OUT = 'D:\\codegitee\\part-time-jobs-on-campus\\docs\\论文\\figures\\png';
if (!fs.existsSync(OUT)) fs.mkdirSync(OUT, { recursive: true });

const svgFiles = fs.readdirSync(SRC).filter(f => f.endsWith('.svg'));

(async () => {
  const browser = await puppeteer.launch({
    executablePath: EDGE,
    headless: 'new',
    args: ['--no-sandbox', '--disable-gpu', '--allow-file-access-from-files']
  });
  for (const f of svgFiles) {
    const page = await browser.newPage();
    const fileUrl = 'file:///' + path.join(SRC, f).replace(/\\/g, '/');
    const svgRaw = fs.readFileSync(path.join(SRC, f), 'utf-8');
    const vb = svgRaw.match(/viewBox="([\d.\s-]+)"/);
    const parts = vb[1].trim().split(/\s+/).map(Number);
    const vbW = parts[2] - parts[0];
    const vbH = parts[3] - parts[1];
    const scale = 2;
    await page.setViewport({ width: Math.ceil(vbW), height: Math.ceil(vbH), deviceScaleFactor: scale });
    await page.goto(fileUrl, { waitUntil: 'load', timeout: 60000 });
    await new Promise(r => setTimeout(r, 800));
    const outName = f.replace('.svg', '.png');
    await page.screenshot({ path: path.join(OUT, outName) });
    console.log(`OK ${f} -> ${vbW}x${vbH} @2x`);
    await page.close();
  }
  await browser.close();
  console.log('ALL DONE');
})();
