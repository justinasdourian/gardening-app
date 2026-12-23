// Clicks through the prototype at 1x and 2x font. Usage: node flow.js <out> after `build.py <out> test`.
const { chromium } = require('playwright'), http = require('http'), fs = require('fs'), O = process.argv[2];
const S = JSON.parse(fs.readFileSync(__dirname + '/strings.json')), G = (k, a) => Object.keys(a || {}).reduce((s, x) => s.split('{' + x + '}').join(a[x]), S[k]);
const F = {
  'log in 3 taps, then undo': async (o) => { await o.t(/^Sungold Tomato/); await o.t(S.log); await o.t(S.save); await o.see(S.logged); await o.see(G('last', { when: 'today' })); await o.t('Undo'); await o.see(G('last', { when: '2 days ago' })); },
  'first harvest starts harvesting': async (o) => { await o.t(/^Cherokee/); await o.see('Next: Harvest'); await o.t(S.log); await o.t(/^When/); await o.t('Sun, Jul 19'); await o.t('OK'); await o.t(S.save); await o.see(G('since', { date: 'Jul 19' })); await o.no('Next: Harvest'); },
  'earlier day moves the start': async (o) => { await o.t(/^Sungold Tomato/); await o.t(S.log); await o.t(/^When/); await o.t('Fri, Jul 3'); await o.t('OK'); await o.t(S.save); await o.see(G('since', { date: 'Jul 3' })); },
  'description is kept': async (o) => { await o.t(/^Sungold Tomato/); await o.t(S.log); await o.p.getByRole('textbox').fill('Two pints.'); await o.t(S.save); await o.t('Details'); await o.see('Two pints.'); await o.see('Mon, Jul 20'); },
  'harvest and clear, undo': async (o) => { await o.t(/^Music Garlic/); await o.t(S.log); await o.sw(S.clearlabel); await o.t(S.saveclear); await o.see(G('cleared', { crop: 'Garlic' })); await o.t('Undo'); await o.see('Planted Oct 18, 2025'); },
  'cleared garlic in history': async (o) => { await o.t(/^Music Garlic/); await o.t(S.log); await o.sw(S.clearlabel); await o.t(S.saveclear); await o.t('History', true); await o.t(/^Garlic/); await o.see('Jul 20, 2026'); await o.see(S.heading); },
  'no clearing before a later harvest': async (o) => { await o.t(/^Sungold Tomato/); await o.t(S.log); await o.see(S.clearlabel); await o.t(/^When/); await o.t('Fri, Jul 17'); await o.t('OK'); await o.no(S.clearlabel); },
  'edit': async (o) => { await o.t(/^Sungold Tomato/); await o.t('Details'); await o.t(/^Sat, Jul 18/); await o.p.getByRole('textbox').fill('One bowl.'); await o.t(S.save); await o.see(S.updated); await o.see('One bowl.'); },
  'show all': async (o) => { await o.t(/^Sungold Tomato/); await o.t('Details'); await o.no('Ate the first three'); await o.t(G('all', { n: 6 })); await o.see('Ate the first three'); },
  'delete the only one': async (o) => { await o.t(/^Buttercrunch/); await o.t('Details'); await o.t(/^Fri, Jul 17/); await o.t(S.delete); await o.see(G('delonly', { name: 'Buttercrunch Lettuce' })); await o.t(S.delconfirm, true); await o.see(S.deleted); await o.no('Harvesting since Jul 17'); await o.t('Undo'); await o.see(G('since', { date: 'Jul 17' })); },
  'started by hand stays started': async (o) => { await o.t(/^Genovese/); await o.t(S.log); await o.t(S.save); await o.t('Details'); await o.t(/^Mon, Jul 20/); await o.t(S.delete); await o.see(G('delbody', { date: 'Mon, Jul 20' })); await o.t(S.delconfirm, true); await o.see(G('since', { date: 'Jun 20' })); },
  'start harvest without logging': async (o) => { await o.t('To do'); await o.t(/^Sat ?Jul 18/); await o.t('Start harvest'); await o.see('Harvest started.'); await o.t('Garden'); await o.t(/^Music Garlic/); await o.see(G('since', { date: 'Jul 20' })); await o.no('Last harvest'); },
  'planted: last time': async (o) => { await o.t(/^Provider/); await o.t('Planted'); await o.see(G('lasttime', { days: 55, length: '4 weeks' })); },
  'edit from history': async (o) => { await o.t('History', true); await o.t(/^Tomato ?Sungold ?Tomato bed · May 12/); await o.see('Jul 14 – Oct 4, 2025'); await o.t(/^Thu, Oct 2/); await o.no(S.clearlabel); await o.t(S.save); await o.see(S.updated); },
  'clear on its own': async (o) => { await o.t(/^Sungold Tomato/); await o.t('Clear'); await o.see(G('clearbodylog', { crop: 'tomato' })); await o.t('Clear', true); await o.see(G('cleared', { crop: 'Tomato' })); await o.t('Undo'); await o.see(G('since', { date: 'Jul 6' })); },
  'cancel the calendar': async (o) => { await o.t(/^Sungold Tomato/); await o.t(S.log); await o.t(/^When/); await o.t('Fri, Jul 3'); await o.t('Cancel'); await o.see('Jul 20, 2026'); await o.no('Select date'); },
  'missed undo, put back': async (o) => { await o.t(/^Music Garlic/); await o.t(S.log); await o.sw(S.clearlabel); await o.t(S.saveclear); await o.t('History', true); await o.t(/^Garlic/); await o.t(S.putback); await o.see(G('restored', { name: 'Music Garlic' })); await o.see('Still growing'); await o.no(S.putback); await o.t('Back to History'); await o.t('Garden'); await o.t(/^Music Garlic/); await o.see(G('last', { when: 'today' })); },
  'no put back on taken ground': async (o) => { await o.t('History', true); await o.t(/^Tomato ?Sungold ?Tomato bed · May 12/); await o.see('Came out'); await o.no(S.putback); },
  'zoom': async (o) => { await o.t('Tomato bed'); await o.t('Fit all beds'); await o.no('Fit all'); },
};
(async () => {
  const srv = http.createServer((q, r) => { try { const b = fs.readFileSync(O + q.url); r.setHeader('content-type', q.url.endsWith('js') ? 'text/javascript' : 'text/html'); r.end(b); } catch (e) { r.statusCode = 404; r.end(); } }).listen(8124), br = await chromium.launch();
  for (const T of ['T1', 'T2']) { let ok = 0; for (const n in F) {
    const p = await br.newPage({ viewport: { width: 390, height: 844 } }), errs = []; p.on('pageerror', (e) => errs.push(e.message)); await p.goto('http://localhost:8124/' + T + '.dc.html'); await p.getByText('My garden').waitFor();
    const has = async (x) => (await p.evaluate(() => { const c = document.body.cloneNode(true); c.querySelectorAll('script,style').forEach((s) => s.remove()); return c.textContent; })).replace(/\u00a0/g, ' ').includes(x);
    const o = { p, t: async (x, last) => { let l = p.getByRole('button', { name: x, exact: typeof x === 'string' }); if (last || await l.count() > 1) l = l.last(); await l.click({ timeout: 3000 }); await p.waitForTimeout(50); }, sw: async (x) => { await p.getByRole('switch', { name: x }).click({ timeout: 3000 }); await p.waitForTimeout(50); }, see: async (x) => { if (!await has(x)) throw Error('missing ' + x); }, no: async (x) => { if (await has(x)) throw Error('still shows ' + x); } };
    try { await F[n](o); if (errs.length) throw Error(errs[0]); ok++; } catch (e) { console.log(T, 'FAIL', n, e.message.split('\n').slice(0, 3).join(' ')); await p.screenshot({ path: O + '/fail-' + T + '-' + n.replace(/\W/g, '_') + '.png' }); } await p.close(); }
    console.log(T, ok + '/' + Object.keys(F).length); }
  await br.close(); srv.close();
})();
