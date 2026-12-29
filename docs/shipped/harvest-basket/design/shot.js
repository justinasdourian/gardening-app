// node shot.js <dir> <board> <button index|-1> t1,t2,...   contact sheet of moments after Save (page clock is real time)
const { chromium } = require('playwright'), http = require('http'), fs = require('fs'); const [,, O, out, ...jobs] = process.argv;
(async () => { const srv = http.createServer((q, r) => { try { r.setHeader('content-type', q.url.endsWith('js') ? 'text/javascript' : 'text/html'); r.end(fs.readFileSync(O + q.url)); } catch (e) { r.statusCode = 404; r.end(); process.env.V && console.log('404', q.url); } }).listen(8123);
 const br = await chromium.launch(); 
 for (const j of jobs) { const [b, i, ts] = j.split(':'); const p = await br.newPage({ viewport: { width: 390, height: 990 } }); p.on('pageerror', e => console.log(b, 'ERR', e.message)); p.on('console', m => m.type() === 'error' && !/404/.test(m.text()) && console.log(b, m.text().slice(0, 200)));
  await p.addInitScript(() => { let n = 0, q = [], id = 1; window.requestAnimationFrameReal = requestAnimationFrame; window.__t = null; const rn = performance.now.bind(performance); performance.now = () => window.__t ?? rn(); window.requestAnimationFrame = f => window.__t === null ? requestAnimationFrameReal(f) : (q.push([id, f]), id++); const c = cancelAnimationFrame; window.cancelAnimationFrame = i => { q = q.filter(x => x[0] !== i); c(i); }; window.__step = t => { window.__t = t; const k = q; q = []; k.forEach(x => x[1](t)); }; window.__hold = () => { window.__t = rn(); return window.__t; }; });
  await p.goto('http://localhost:8123/' + b + '.dc.html'); await p.waitForTimeout(900);
  if (+i < 0) { await p.screenshot({ path: `${out}/${b}-still.png` }); await p.close(); continue; }
  await p.locator('button', { has: p.locator('svg[viewBox="0 0 12 14"]') }).nth(+i).click(); await p.waitForTimeout(700); const t0 = await p.evaluate(() => __hold()); await p.waitForTimeout(500);
  let k = 0; for (const t of ts.split(',')) { await p.evaluate(t => { __step(t); document.getAnimations().forEach(a => { a.pause(); }); }, t0 + t * 1000); await p.evaluate(t => document.getAnimations().forEach(a => a.currentTime = t), t * 1000); await p.screenshot({ path: `${out}/${b}-${i}-${String(k++).padStart(2, '0')}.png` }); }
  await p.close(); }
 await br.close(); srv.close(); })();
