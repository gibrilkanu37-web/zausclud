// node kit/look.mjs <index.html> <picture folder> [seconds] : opens the finished page like four strangers would, reports errors and saves pictures.
import { createRequire } from 'module'; import path from 'path'; import fs from 'fs'; import { pathToFileURL } from 'url';
let pw; try { pw = createRequire(import.meta.url)('playwright'); } catch { pw = createRequire('/')('playwright'); }
const file = pathToFileURL(path.resolve(process.argv[2])).href, out = path.resolve(process.argv[3] || 'looks'), secs = +process.argv[4] || 8; fs.mkdirSync(out, { recursive: true });
const b = await pw.chromium.launch(); let bad = 0;
for (const [name, width, height, touch, how] of [['small-phone', 360, 640, true, 'tap'], ['tall-phone', 390, 844, true, 'hold'], ['desktop', 1280, 720, false, 'drag'], ['page-frame', 540, 960, false, 'flash']]) {
  const c = await b.newContext({ viewport: { width, height }, hasTouch: touch, isMobile: touch, offline: true }), p = await c.newPage(), errs = [];
  p.on('pageerror', e => errs.push(e.message)); p.on('console', m => m.type() === 'error' && errs.push(m.text())); p.on('request', r => /^https?:/.test(r.url()) && errs.push('asks the internet for ' + r.url()));
  await p.goto(file); await p.waitForTimeout(900); await p.screenshot({ path: `${out}/${name}-1.png` });
  await p.evaluate(() => { let n = 0, w = 0, l = performance.now(); const f = t => { n++; w = Math.max(w, t - l); l = t; window.__f = [n, w]; requestAnimationFrame(f); }; requestAnimationFrame(f); }); const t0 = Date.now(), x = width / 2, y = height * .62;
  const cv = p.locator('canvas').first(), flash = () => cv.evaluate((e, q) => { for (const k of ['pointerdown', 'pointerup']) e.dispatchEvent(new PointerEvent(k, { bubbles: true, pointerId: 7, pointerType: 'touch', clientX: q.x, clientY: q.y, isPrimary: true })); }, { x, y });
  await p.mouse.click(x, y); await p.waitForTimeout(400); let shot = 2; const every = secs * 1000 / 3; if (how === 'hold') { await p.mouse.move(x, y); await p.mouse.down(); }
  while (Date.now() - t0 < secs * 1000) { const t = (Date.now() - t0) / 1000; if (how === 'tap') { await p.mouse.click(x + Math.sin(t * 3) * width * .3, y); await p.waitForTimeout(180); } else if (how === 'drag') { await p.mouse.move(x - 60, y); await p.mouse.down(); await p.mouse.move(x + Math.sin(t) * 160, y - 120, { steps: 6 }); await p.mouse.up(); await p.waitForTimeout(150); } else if (how === 'flash') { await flash(); await p.waitForTimeout(260); } else await p.waitForTimeout(150); if (Date.now() - t0 > (shot - 1) * every) await p.screenshot({ path: `${out}/${name}-${shot++}.png` }); }
  if (how === 'hold') await p.mouse.up(); const [n, w] = await p.evaluate(() => window.__f), over = await p.evaluate(() => document.documentElement.scrollWidth > innerWidth + 1 || document.documentElement.scrollHeight > innerHeight + 1);
  await p.setViewportSize({ width: height, height: width }); await p.waitForTimeout(300); await p.screenshot({ path: `${out}/${name}-turned.png` }); await p.reload(); await p.waitForTimeout(500);
  if (errs.length || over) bad++; console.log(name, how, Math.round(n / ((Date.now() - t0) / 1000)) + ' pictures a second, slowest ' + Math.round(w) + ' ms', over ? 'PAGE SCROLLS' : 'no scrolling', errs.length ? 'ERRORS: ' + [...new Set(errs)].join(' | ') : 'no errors'); await c.close(); }
await b.close(); process.exit(bad ? 1 : 0);
