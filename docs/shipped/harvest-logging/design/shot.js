// Renders boards to <out>/shots and reports text that is clipped or off the screen. Usage: node shot.js <out> [board...]
const { chromium } = require('playwright'), http = require('http'), fs = require('fs'), O = process.argv[2], want = process.argv.slice(3);
(async () => {
  const srv = http.createServer((q, r) => { try { const b = fs.readFileSync(O + q.url); r.setHeader('content-type', q.url.endsWith('js') ? 'text/javascript' : 'text/html'); r.end(b); } catch (e) { r.statusCode = 404; r.end(); } }).listen(8123);
  const c = JSON.parse(fs.readFileSync(O + '/canvas.json')).boards, br = await chromium.launch(); fs.mkdirSync(O + '/shots', { recursive: true });
  const q = Object.keys(c).filter((f) => !want.length || want.includes(f.split('.')[0]));
  await Promise.all([1, 2, 3].map(async () => { while (q.length) {
    const f = q.shift(), n = f.split('.')[0], p = await br.newPage({ viewport: { width: c[f].w, height: c[f].h } });
    p.on('pageerror', (e) => console.log(n, 'ERR', e.message));
    await p.goto('http://localhost:8123/' + f); await p.waitForTimeout(500); await p.screenshot({ path: O + '/shots/' + n + '.png' });
    console.log(n, (await p.evaluate(() => { const o = []; document.querySelectorAll('button,span,div').forEach((e) => { const r = e.getBoundingClientRect(), s = getComputedStyle(e); if (!r.width || !e.textContent.trim()) return; if (s.overflowY === 'auto' && e.scrollHeight > e.clientHeight + 2) o.push('scroll ' + e.scrollHeight + '/' + e.clientHeight); if (r.right > innerWidth + 1 || r.left < -1) o.push('off: ' + e.textContent.trim().slice(0, 40)); if (e.tagName === 'BUTTON' && e.scrollWidth > e.clientWidth + 1) o.push('clip: ' + e.textContent.trim().slice(0, 30)); }); return [...new Set(o)].slice(0, 6); })).join(' | '));
    await p.close(); } }));
  await br.close(); srv.close();
})();
