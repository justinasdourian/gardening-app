const CFG = __CFG__;
const D = (s) => Math.round(Date.parse(s + 'T00:00:00Z') / 864e5);
const J = (n) => new Date(n * 864e5);
const WD = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
const MS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const ML = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
const TODAY = D('2026-07-06');
const wd = (n) => WD[J(n).getUTCDay()];
const md = (n) => MS[J(n).getUTCMonth()] + ' ' + J(n).getUTCDate() + (J(n).getUTCFullYear() !== 2026 ? ', ' + J(n).getUTCFullYear() : '');
const full = (n) => wd(n) + ', ' + md(n);
const ym = (n) => J(n).getUTCFullYear() * 12 + J(n).getUTCMonth();
const WASH = { Tomato: '#F6CFC4', Carrot: '#F8DCC2', Lettuce: '#DDEBC9', Bean: '#D2DDB5', Basil: '#D3E6C6', Zucchini: '#C3D4C0', Pepper: '#F8E3B0' };
const PLANTINGS = {
  rad: { crop: 'Radish', variety: 'Cherry Belle', many: 'radishes', bed: 'Bed 4', date: D('2026-06-11'), sown: true, packet: 'From your Burpee packet', notify: true },
  car: { crop: 'Carrot', variety: 'Nantes', many: 'carrots', bed: 'Bed 2', date: D('2026-06-12'), sown: true, packet: 'From your Botanical Interests packet', notify: true },
  let: { crop: 'Lettuce', variety: 'Buttercrunch', many: 'lettuce', bed: 'Bed 2', date: D('2026-07-03'), sown: true, packet: 'From your Botanical Interests packet', notify: true, up: 'May come up around Jul 8–10' },
  tom: { crop: 'Tomato', variety: 'Cherokee Purple', many: 'tomatoes', bed: 'Bed 1', date: D('2026-05-20'), count: '4 plants', packet: 'From your Baker Creek packet', notify: true },
  pep: { crop: 'Pepper', variety: 'Shishito', many: 'peppers', bed: 'Bed 1', date: D('2026-05-20'), count: '3 plants', notify: true },
  bean: { crop: 'Bean', variety: 'Provider', many: 'beans', bed: 'Bed 3', date: D('2026-07-13'), sown: true, planned: true, notify: true },
  gar: { crop: 'Garlic', variety: 'Music', many: 'garlic', bed: 'Bed 5', date: D('2026-10-15'), planned: true, count: '12 plants', notify: true }
};
Object.keys(PLANTINGS).forEach((k) => { PLANTINGS[k].bed = PLANTINGS[k].bed.replace(' ', '\u00a0'); });
const R = (id, pid, type, due, k) => Object.assign({ id: id, pid: pid, type: type, title: type, due: due, every: 0, until: 0, src: 'usual', last: 0, took: 0 }, k || {});
const REMINDERS = [
  R('r1', 'rad', 'Thin', D('2026-07-02')),
  R('r2', 'rad', 'Harvest', D('2026-07-09'), { src: 'packet' }),
  R('r3', 'car', 'Thin', D('2026-07-10'), { src: 'packet', took: 26 }),
  R('r4', 'car', 'Harvest', D('2026-08-21'), { src: 'packet' }),
  R('r5', 'tom', 'Fertilize', D('2026-07-11'), { every: 14, last: D('2026-06-27'), own: true }),
  R('r17', 'pep', 'Fertilize', D('2026-07-11'), { every: 14, last: D('2026-06-27'), own: true }),
  R('r6', 'tom', 'Custom', D('2026-07-11'), { title: 'Check for hornworms', every: 7, last: D('2026-07-04'), src: 'you' }),
  R('r7', 'tom', 'Harvest', D('2026-08-08'), { src: 'packet' }),
  R('r18', 'pep', 'Harvest', 0, { src: '' }),
  R('r8', 'bean', 'Plant', D('2026-07-13'), { src: 'plan' }),
  R('r9', 'bean', 'Thin', D('2026-08-03'), { took: 26 }),
  R('r10', 'bean', 'Fertilize', D('2026-08-10'), { every: 14 }),
  R('r11', 'bean', 'Harvest', 0, { src: '', took: 58 }),
  R('r12', 'let', 'Thin', D('2026-07-17')),
  R('r13', 'let', 'Fertilize', D('2026-07-31'), { every: 14 }),
  R('r19', 'car', 'Fertilize', D('2026-07-10'), { every: 14 }),
  R('r14', 'let', 'Harvest', D('2026-08-27'), { src: 'packet' }),
  R('r15', 'gar', 'Plant', D('2026-10-15'), { src: 'plan' }),
  R('r16', 'gar', 'Harvest', D('2027-06-28'), { src: 'you' })
];
REMINDERS.forEach((r) => { r.base = r.due ? r.due - PLANTINGS[r.pid].date : 0; });
const BUSY = [["Tomato", "Sungold", "tomatoes"], ["Tomato", "Brandywine", "tomatoes"], ["Tomato", "San Marzano", "tomatoes"], ["Tomato", "Green Zebra", "tomatoes"], ["Tomato", "Black Krim", "tomatoes"], ["Tomato", "Early Girl", "tomatoes"], ["Tomato", "Juliet", "tomatoes"], ["Pepper", "Jimmy Nardello", "peppers"], ["Pepper", "Shishito", "peppers"], ["Pepper", "Poblano", "peppers"], ["Pepper", "Carmen", "peppers"], ["Pepper", "Lunchbox", "peppers"], ["Pepper", "Jalapeño", "peppers"], ["Zucchini", "Costata Romanesco", "zucchini"], ["Zucchini", "Black Beauty", "zucchini"], ["Zucchini", "Raven", "zucchini"], ["Basil", "Genovese", "basil"], ["Basil", "Thai", "basil"], ["Basil", "Lemon", "basil"], ["Carrot", "Danvers", "carrots"], ["Carrot", "Bolero", "carrots"], ["Carrot", "Purple Haze", "carrots"], ["Carrot", "Little Finger", "carrots"], ["Lettuce", "Salad Bowl", "lettuce"], ["Lettuce", "Red Sails", "lettuce"], ["Lettuce", "Little Gem", "lettuce"], ["Lettuce", "Oakleaf", "lettuce"], ["Lettuce", "Marvel", "lettuce"]];
// Fertilize starts off, because many crops don't need it.
const APP = { Plant: { on: true, days: 0 }, Harvest: { on: true, days: 0 }, Thin: { on: true, days: 21, every: 0 }, Fertilize: { on: false, days: 28, every: 14 } };
const MINE = [{ title: 'Check for hornworms', days: 42, every: 7 }, { title: 'Pinch suckers', days: 21, every: 7 }];
const SRC = { packet: 'From your packet', usual: 'Your usual timing' };
const BACK = { packet: 'Use packet timing', usual: 'Use usual timing' };
const TOOK = { Thin: 'thinned these', Fertilize: 'first fertilized these', Harvest: 'started harvesting these' };
const DO = { Plant: 'Planted', Harvest: 'Start harvest' };
const doLabel = (t) => DO[t] || 'Done';
const copy = (o) => JSON.parse(JSON.stringify(o));
const every = (n) => n === 7 ? 'Every week' : n % 7 === 0 ? 'Every ' + n / 7 + ' weeks' : n === 1 ? 'Every day' : 'Every ' + n + ' days';
const days = (n) => n + (n === 1 ? ' day' : ' days');
const count = (n, w) => n + ' ' + w + (n === 1 ? '' : 's');
const tookLine = (r) => 'Last time, you ' + TOOK[r.type] + ' after ' + days(r.took) + '.';

class Component extends DCLogic {
  constructor(props) {
    super(props);
    this.state = { screen: 'garden', from: 'garden', view: 'list', rem: copy(REMINDERS), pl: copy(PLANTINGS), open: CFG.openRow || null, off: {}, sel: null, sheet: null, sheet2: null, dlg: null, toast: null, calM: ym(TODAY), day: D('2026-07-11'), today: TODAY, usual: copy(APP), mine: copy(MINE), notif: true, time: 8, nDone: {}, n: 100 };
    if (CFG.usualChanged) this.state.usual.Thin.days = 18;
    (CFG.go || []).forEach((g) => { const u = this.act(g[0], g[1], g[2]); if (u) Object.assign(this.state, u); });
  }
  r(id) { return this.state.rem.find((x) => x.id === id); }
  name(p) { return p.variety + ' ' + p.many; }
  after(p) { return p.sown ? ' after sowing' : ' after planting'; }
  // Plant and custom reminders can't be switched off for the whole garden. One she adds to a planting herself stays on.
  on(r) { return r.type === 'Plant' || r.type === 'Custom' || !!r.own || this.state.usual[r.type].on; }
  // What To do lists. A planned crop only has Plant. Thin leaves after 7 days. Plant and Harvest wait for an answer.
  shown(r) {
    const s = this.state, p = s.pl[r.pid];
    if (!r.due || r.done || r.hid || r.mute || !this.on(r) || (p.planned && r.type !== 'Plant')) return false;
    return r.type === 'Plant' || r.type === 'Harvest' || r.due >= s.today - 7;
  }
  // An unmarked repeat gives way to its next round.
  roll(rem, today) { rem.forEach((r) => { while (r.every && r.due && !r.done && r.due + r.every <= today && (!r.until || r.due + r.every <= r.until)) r.due += r.every; }); return rem; }
  shift(rem, p, pid, by, except) { p.date += by; rem.forEach((q) => { if (q.pid === pid && q.due && !q.fixed && !q.done && q.id !== except) q.due += by; else if (q.id === except) q.due = p.date; }); }
  top(f) { const s = this.state; return s.sheet && s.sheet.k === 'planting' ? { sheet2: f, toast: null } : { sheet: f, toast: null }; }
  back() { const s = this.state; return s.sheet && s.sheet.k === 'planting' ? { sheet2: null } : { sheet: null, sheet2: null }; }
  // Every interaction is one entry here, so the static boards and the prototype can't drift apart.
  act(k, a, b) {
    const s = this.state;
    const snap = { rem: copy(s.rem), pl: copy(s.pl), mine: copy(s.mine), usual: copy(s.usual), sheet: s.sheet && s.sheet.k === 'planting' ? s.sheet : null, sheet2: null };
    const toast = (text) => ({ text: text, snap: snap });
    if (k === 'today') { const t = D(a); return { today: t, calM: ym(t), day: t, rem: this.roll(copy(s.rem), t) }; }
    if (k === 'busy') {
      // A full garden: 27 more plantings that land on the same Saturday.
      const pl = copy(s.pl), rem = copy(s.rem);
      BUSY.slice(1).forEach((x, i) => { const id = 'b' + i, fert = i < 18; pl[id] = { crop: x[0], variety: x[1], many: x[2], bed: 'Bed\u00a0' + (i % 5 + 1), date: D('2026-05-30'), notify: true }; rem.push(R('z' + String(i).padStart(2, '0'), id, fert ? 'Fertilize' : 'Thin', D('2026-07-11'), { own: true, every: fert ? 14 : 0, last: fert ? D('2026-06-27') : 0, base: 42 })); });
      return { pl: pl, rem: rem };
    }
    if (k === 'far') { const pl = copy(s.pl); pl.gar.planned = false; return { pl: pl, today: D('2026-11-20'), rem: s.rem.filter((x) => x.id === 'r16') }; }
    if (k === 'empty') return { rem: [], pl: {} };
    if (k === 'go') return { screen: a, from: a === 'settings' && (s.screen === 'garden' || s.screen === 'todo') ? s.screen : s.from, sel: null, sheet: null, sheet2: null, toast: null };
    if (k === 'view') return { view: a };
    if (k === 'row') return { open: s.open === a ? null : a, off: {} };
    if (k === 'tick') return { off: Object.assign({}, s.off, { [a]: !s.off[a] }) };
    if (k === 'sel') return { sel: a };
    if (k === 'planting') return { sheet: { k: 'planting', pid: a }, sel: null, toast: null };
    if (k === 'close2') return s.sheet2 ? { sheet2: null } : { sheet: null };
    if (k === 'month') return { calM: s.calM + a };
    if (k === 'day') return { day: a, open: null, off: {} };
    if (k === 'notify') { const pl = copy(s.pl); pl[a].notify = !pl[a].notify; return { pl: pl }; }
    if (k === 'clear') {
      // Clearing marks nothing done. Repeats go to their next round, the rest leave To do and stay on the planting.
      const ids = s.rem.filter((r) => this.shown(r) && r.due < s.today).map((r) => r.id), rem = copy(s.rem);
      rem.forEach((r) => { if (ids.indexOf(r.id) >= 0) { if (r.every) r.due += r.every; else r.hid = true; } });
      return { rem: rem, open: null, toast: toast('Earlier reminders cleared.') };
    }
    if (k === 'edit') {
      const r = this.r(a), p = s.pl[r.pid], rel = !!p.planned && r.type !== 'Plant';
      return this.top({ k: 'edit', rid: a, pid: r.pid, type: r.type, title: r.title, rel: rel, inPlanting: !!(s.sheet && s.sheet.k === 'planting'), due: r.due, days: r.due ? r.due - p.date : 0, every: r.every || 14, rep: !!r.every, until: r.until ? 'date' : 'out', untilDate: r.until || D('2026-09-30'), m: ym(r.due || Math.max(s.today, p.date)), um: ym(r.until || D('2026-09-30')), mode: r.fixed ? 'date' : 'after', remind: !r.mute, openRep: false });
    }
    if (k === 'add') return this.top({ k: 'add', pid: a });
    if (k === 'draft') {
      const p = s.pl[a], rel = !!p.planned, due = rel ? p.date + (b.days || 7) : Math.max(p.date + (b.days || 0), s.today + (b.days ? 1 : 7));
      return { sheet2: { k: 'edit', isNew: true, custom: b.type === 'Custom', blank: !b.title, pid: a, type: b.type, title: b.title || '', rel: rel, inPlanting: true, due: due, days: due - p.date, every: b.every || 14, rep: !!b.every, until: 'out', untilDate: D('2026-09-30'), m: ym(due), um: ym(D('2026-09-30')), mode: 'after', remind: true, openRep: false } };
    }
    if (k === 'set') { const key = s.sheet2 ? 'sheet2' : 'sheet'; return { [key]: Object.assign({}, s[key], a) }; }
    if (k === 'save') {
      const f = s.sheet2 || s.sheet, rem = copy(s.rem), pl = copy(s.pl), p = pl[f.pid];
      const rest = { due: f.due, every: f.rep ? f.every : 0, until: f.rep && f.until === 'date' ? f.untilDate : 0, fixed: f.mode === 'date', mute: !f.remind, hid: false };
      const when = f.rel ? days(f.days) + this.after(p) : full(f.due);
      if (f.isNew) {
        const id = 'n' + s.n, title = f.title.trim();
        rem.push(Object.assign(R(id, f.pid, f.type, f.due, { title: title, src: 'you' }), rest, { base: f.days, own: true }));
        const mine = f.type === 'Custom' && f.blank ? s.mine.concat([{ title: title, days: f.days, every: rest.every }]) : s.mine;
        return { rem: rem, mine: mine, n: s.n + 1, sheet2: null, sheet: { k: 'planting', pid: f.pid }, toast: toast(title + ' added for ' + when + '.') };
      }
      const r = rem.find((x) => x.id === f.rid), was = r.due;
      Object.assign(r, rest, this.on(r) ? {} : { own: true });
      if (r.type === 'Plant') this.shift(rem, p, r.pid, f.due - was, r.id);
      const text = f.due === was ? r.title + ' updated.' : r.type === 'Plant' ? this.name(p) + ' moved to ' + full(f.due) + '.' : r.title + ' moved to ' + when + '.';
      return Object.assign({ rem: rem, pl: pl, open: null, toast: toast(text) }, this.back());
    }
    if (k === 'use') { const rem = copy(s.rem), r = rem.find((x) => x.id === a); r.due = s.pl[r.pid].date + r.took; r.base = r.took; r.src = 'you'; r.used = true; return { rem: rem, toast: toast(r.title + ' moved to ' + full(r.due) + '.') }; }
    if (k === 'done') {
      // a is a list of reminders. On or before the day, one tap finishes it. After the day, ask which day.
      const ids = [].concat(a), first = this.r(ids[0]);
      if (!b && first.due < s.today) return this.top({ k: 'when', ids: ids, m: ym(s.today), cal: false });
      const on = b || s.today, rem = copy(s.rem), pl = copy(s.pl);
      let text = '', open = null;
      ids.forEach((id) => {
        const x = rem.find((q) => q.id === id), p = pl[x.pid];
        if (x.type === 'Plant') { this.shift(rem, p, x.pid, on - p.date, x.id); p.planned = false; x.done = on; text = this.name(p) + ' planted.'; if (rem.some((q) => q.pid === x.pid && q.took && (q.type !== 'Fertilize' || s.usual.Fertilize.on))) { p.fresh = true; open = x.pid; } }
        else if (x.type === 'Harvest') { p.harvesting = on; x.done = on; text = 'Harvest started.'; }
        else if (x.every && (!x.until || on + x.every <= x.until)) { x.last = on; x.due = on + x.every; while (x.due < s.today) x.due += x.every; text = x.title + ' marked done. Next is ' + full(x.due) + '.'; }
        else { x.done = on; text = x.title + ' marked done.'; }
      });
      if (ids.length > 1) text = first.type === 'Plant' ? ids.length + ' crops planted.' : first.type === 'Harvest' ? ids.length + ' harvests started.' : first.type === 'Custom' ? first.title + ' marked done for ' + ids.length + ' plantings.' : ids.length + ' plantings ' + (first.type === 'Thin' ? 'thinned.' : 'fertilized.');
      const go = open && ids.length === 1 ? { sheet: { k: 'planting', pid: open }, sheet2: null, sel: null } : this.back();
      return Object.assign({ rem: rem, pl: pl, open: null, off: {}, toast: toast(text) }, go);
    }
    if (k === 'lastDone') return this.top({ k: 'when', ids: [a], last: true, m: ym(this.r(a).last), cal: true });
    if (k === 'setLast') { const rem = copy(s.rem), x = rem.find((q) => q.id === a); x.last = b; x.due = b + x.every; while (x.due < s.today) x.due += x.every; return Object.assign({ rem: rem, toast: toast(x.title + ' moved to ' + full(x.due) + '.') }, this.back()); }
    if (k === 'notDone') { const rem = copy(s.rem), x = rem.find((q) => q.id === a); x.done = 0; return { rem: rem, sheet2: null, toast: toast(x.title + ' marked not done.') }; }
    if (k === 'fixDone') return this.top({ k: 'when', ids: [a], was: true, m: ym(this.r(a).done), cal: true });
    if (k === 'setDone') { const rem = copy(s.rem), x = rem.find((q) => q.id === a); x.done = b; return { rem: rem, sheet2: null, toast: toast(x.title + ' updated.') }; }
    if (k === 'ask') return { dlg: { k: a, rid: b } };
    if (k === 'keep') return { dlg: null };
    if (k === 'skip') { const rem = copy(s.rem), x = rem.find((q) => q.id === a), was = x.due; x.due += x.every; return Object.assign({ rem: rem, open: null, toast: toast(x.title + ' skipped for ' + full(was) + '. Next is ' + full(x.due) + '.') }, this.back()); }
    if (k === 'delete') {
      const x = this.r(a), rem = x.type === 'Harvest' ? copy(s.rem) : s.rem.filter((q) => q.id !== a);
      if (x.type === 'Harvest') rem.find((q) => q.id === a).mute = true;
      return Object.assign({ rem: rem, dlg: null, open: null, toast: toast(x.title + ' deleted.') }, this.back());
    }
    if (k === 'cancelPlan') { const pid = this.r(a).pid, pl = copy(s.pl), nm = this.name(pl[pid]); delete pl[pid]; return { rem: s.rem.filter((q) => q.pid !== pid), pl: pl, dlg: null, sheet: null, sheet2: null, sel: null, open: null, toast: toast('Plan for ' + nm + ' canceled.') }; }
    if (k === 'undo') return Object.assign({ toast: null }, s.toast ? s.toast.snap : {});
    if (k === 'type') {
      const on = !s.usual[a].on, usual = Object.assign({}, s.usual, { [a]: Object.assign({}, s.usual[a], { on: on }) });
      if (a === 'Plant') return { usual: usual };
      const rem = copy(s.rem), n = () => this.state.rem.filter((r) => r.type === a && this.shown(r)).length, was = n();
      rem.forEach((r) => { if (r.type === a) { if (!on) r.own = false; else while (r.every && r.due && r.due < s.today) r.due += r.every; } });
      const keep = { rem: s.rem, usual: s.usual }; Object.assign(this.state, { rem: rem, usual: usual }); const now = n(); Object.assign(this.state, keep);
      return { usual: usual, rem: rem, toast: toast(a + ' reminders are ' + (on ? 'on. ' + count(now - was, 'reminder') + ' added.' : 'off. ' + count(was - now, 'reminder') + ' hidden.')) };
    }
    if (k === 'time') return { dlg: { k: 'time', h: s.time % 12 || 12, pm: s.time > 11 } };
    if (k === 'setTime') return { dlg: Object.assign({}, s.dlg, a) };
    if (k === 'saveTime') return { time: s.dlg.h % 12 + (s.dlg.pm ? 12 : 0), dlg: null };
    if (k === 'notif') return { notif: !s.notif };
    if (k === 'usual') { const u = s.usual[a]; return { sheet: { k: 'usual', type: a, days: u.days, every: u.every || 14, rep: !!u.every } }; }
    if (k === 'mineEdit') { const u = s.mine[a]; return { sheet: { k: 'usual', type: 'Custom', idx: a, title: u.title, was: u.title, days: u.days, every: u.every || 14, rep: !!u.every } }; }
    if (k === 'saveUsual') {
      const f = s.sheet;
      if (f.type === 'Custom') { const mine = copy(s.mine), rem = copy(s.rem); mine[f.idx] = { title: f.title.trim() || f.was, days: f.days, every: f.rep ? f.every : 0 }; rem.forEach((r) => { if (r.type === 'Custom' && r.title === f.was) r.title = mine[f.idx].title; }); return { mine: mine, rem: rem, sheet: null }; }
      return { usual: Object.assign({}, s.usual, { [f.type]: { on: s.usual[f.type].on, days: f.days, every: f.rep ? f.every : 0 } }), sheet: null };
    }
    if (k === 'dropMine') return { mine: s.mine.filter((x, i) => i !== a), sheet: null, dlg: null, toast: toast(s.mine[a].title + ' deleted.') };
    if (k === 'reset') return { usual: copy(APP), dlg: null };
    if (k === 'nDone') return { nDone: Object.assign({}, s.nDone, { [a]: !s.nDone[a] }) };
    if (k === 'nLater') { const r = this.r(a); Object.assign(this.state, { today: r.due, screen: 'garden', sheet: { k: 'planting', pid: r.pid } }); return Object.assign({ screen: 'garden', today: r.due, sheet: { k: 'planting', pid: r.pid } }, this.act('edit', a)); }
    return null;
  }
  f(k, a, b) { return CFG.live ? (e) => { if (e && e.stopPropagation) e.stopPropagation(); this.setState(Object.assign({ toast: null }, this.act(k, a, b))); } : undefined; }
  sw(on) { return { on: on, track: 'flex: none; position: relative; width: 52px; height: 32px; border: 0; border-radius: 999px; padding: 0; background: ' + (on ? '#6B2D4A' : '#8A7880'), knob: 'position: absolute; top: 4px; ' + (on ? 'right: 4px' : 'left: 4px') + '; width: 24px; height: 24px; border-radius: 999px; background: #FFFFFF' }; }
  seg(list, cur, key) { return list.map((x) => ({ label: x[1], on: x[0] === cur, pick: key(x[0]), style: 'flex: 1; min-height: 44px; border: 0; border-radius: 999px; padding: 0 8px; white-space: nowrap; font-size: calc(16px * var(--fs)); color: #2A1A22; ' + (x[0] === cur ? 'background: #FFFFFF; box-shadow: 0 1px 3px rgba(42,26,34,.18); font-weight: 700' : 'background: transparent; font-weight: 400') })); }
  icon(p, size) {
    const seal = !WASH[p.crop], plan = p.planned && !seal;
    return { seal: seal, draw: !seal, letter: p.crop[0], href: '#ic-' + p.crop, box: 'flex: none; width: ' + size + 'px; height: ' + size + 'px; border-radius: 999px; box-sizing: border-box; display: flex; align-items: center; justify-content: center; font-weight: 700; font-size: ' + Math.round(size * .45) + 'px; background: ' + (p.planned ? '#FFFFFF; border: 1.5px dashed #5E4D56' : WASH[p.crop] || '#F4EAE6'), svg: 'width: ' + Math.round(size * .72) + 'px; height: ' + Math.round(size * .72) + 'px' + (plan ? '; opacity: .45' : '') };
  }
  cal(m, sel, opt) {
    const y = Math.floor(m / 12), mo = m % 12, first = D(y + '-' + String(mo + 1).padStart(2, '0') + '-01'), n = new Date(Date.UTC(y, mo + 1, 0)).getUTCDate(), lead = J(first).getUTCDay();
    const cells = [], tint = (i) => i % 7 === 0 || i % 7 === 6 ? '#FFF7F3' : 'transparent';
    const total = Math.ceil((lead + n) / 7) * 7;
    for (let i = 0; i < total; i++) {
      const d = first + i - lead, inM = i >= lead && i < lead + n, on = d === sel, off = !inM || (opt.min && d < opt.min) || (opt.max && d > opt.max);
      const ic = inM && opt.marks ? (opt.marks[d] || []) : [];
      cells.push({ n: inM ? J(d).getUTCDate() : '', off: off, has: inM, label: inM ? full(d) + (ic.length ? ', ' + ic.length + (ic.length === 1 ? ' reminder' : ' reminders') : '') : '', pick: off ? undefined : opt.pick(d), cell: 'background: ' + tint(i) + '; display: flex; justify-content: center; padding: 2px 0', marks: ic.slice(0, 1).map((x) => ({ icon: Object.assign({}, x.icon, { box: x.icon.box + (x.later ? '; opacity: .5' : '') }) })), more: ic.length > 1 ? '+' + (ic.length - 1) : '', hasMore: ic.length > 1,
        style: 'width: ' + (opt.marks ? '46px; height: calc(30px * var(--fs) + 24px); border-radius: 14px; padding: 4px 0 0; justify-content: flex-start; flex-direction: column; gap: 2px' : '44px; height: 44px; border-radius: 999px; padding: 0; justify-content: center') + '; border: 0; display: flex; align-items: center; font-size: calc(16px * var(--fsc)); color: ' + (on ? '#FFFFFF' : off ? '#9A8B93' : '#2A1A22') + '; background: ' + (on ? '#6B2D4A' : 'none') + '; font-weight: ' + (on ? 700 : 400) + (d === this.state.today && !on && inM ? '; box-shadow: inset 0 0 0 2px #F6A623' : '') });
    }
    return { title: ML[mo] + ' ' + y, cells: cells, heads: (CFG.fs > 1 ? ['Su', 'Mo', 'Tu', 'We', 'Th', 'Fr', 'Sa'] : WD).map((h) => ({ h: h })), prev: opt.nav(-1), next: opt.nav(1) };
  }
  row(r, later, inDay) {
    const s = this.state, p = s.pl[r.pid], open = s.open === r.id && !later, big = CFG.fs > 1;
    return { single: true, group: false, id: r.id, showDate: !inDay, dow: wd(r.due), date: md(r.due).replace(/, 20\d\d/, ''), title: r.title, sub: (r.type === 'Harvest' ? 'May be ready · ' : '') + this.name(p) + ' · ' + p.bed + (later ? ' · Repeats ' + every(r.every).toLowerCase() : ''), icon: this.icon(p, 40), showIcon: !big, open: open, expanded: open,
      wrap: open ? 'background: #FFF7F3; border-radius: 18px; margin: 4px -12px; padding: 0 12px 12px' : 'border-bottom: 1px solid #F4EAE6',
      head: 'width: 100%; border: 0; background: none; padding: 12px 0; min-height: 72px; text-align: left; color: #2A1A22; display: flex; gap: ' + (big ? '4px; flex-direction: column; align-items: flex-start' : '12px; align-items: center'),
      when: big ? 'display: flex; gap: 8px; align-items: baseline' : 'flex: none; width: 48px',
      toggle: this.f(later ? 'planting' : 'row', later ? r.pid : r.id), doLabel: doLabel(r.type), done: this.f('done', r.id), edit: this.f('edit', r.id), del: this.f('ask', r.type === 'Plant' ? 'cancel' : 'delete', r.id), see: this.f('planting', r.pid), delLabel: r.type === 'Plant' ? 'Cancel plan' : 'Delete', ticks: [] };
  }
  // The same action on the same day is one line from 2 plantings up.
  lines(list, inDay) {
    const s = this.state, out = [], seen = {};
    list.forEach((e) => {
      const key = e.r.title + e.r.due;
      if (seen[key]) return;
      seen[key] = 1;
      const same = list.filter((x) => x.r.title + x.r.due === key);
      if (same.length < 2) { out.push(this.row(e.r, e.later, inDay)); return; }
      const id = 'g' + key, r = e.r, n = same.length, base = this.row(Object.assign({}, r, { id: id }), false, inDay), on = same.filter((x) => !s.off[x.r.id]).map((x) => x.r.id), names = same.map((x) => this.name(s.pl[x.r.pid])), m = on.length;
      out.push(Object.assign(base, { single: false, group: true, canDone: !e.later, title: r.type === 'Custom' ? r.title + ' · ' + n + ' plantings' : r.title + ' ' + n + (r.type === 'Plant' ? ' crops' : ' plantings'), sub: (r.type === 'Harvest' ? 'May be ready · ' : '') + (n === 2 ? names.join(' and ') : names[0] + ' and ' + (n - 1) + ' more') + (e.later ? ' · Repeats ' + every(r.every).toLowerCase() : ''), toggle: this.f('row', id),
        ticks: same.map((x) => { const t = !s.off[x.r.id]; return { name: this.name(s.pl[x.r.pid]), bed: s.pl[x.r.pid].bed, on: t, can: !e.later, flip: e.later ? this.f('planting', x.r.pid) : this.f('tick', x.r.id), see: this.f('planting', x.r.pid), seeLabel: 'See ' + this.name(s.pl[x.r.pid]), mark: t, box: 'flex: none; width: 24px; height: 24px; box-sizing: border-box; border-radius: 7px; display: flex; align-items: center; justify-content: center; ' + (t ? 'background: #6B2D4A' : 'border: 2px solid #5E4D56; background: #FFFFFF') }; }),
        doAll: m ? this.f('done', on) : undefined, allLabel: r.type === 'Plant' ? 'Mark ' + m + ' planted' : r.type === 'Harvest' ? 'Start ' + count(m, 'harvest') : 'Mark ' + m + ' done', allStyle: 'width: 100%; min-height: calc(52px * var(--fs)); margin-top: 12px; border: 0; border-radius: 999px; font-size: calc(17px * var(--fs)); font-weight: 600; ' + (m ? 'background: #6B2D4A; color: #FFFFFF' : 'background: #F4EAE6; color: #5E4D56') }));
    });
    return out;
  }
  renderVals() {
    const s = this.state, live = s.rem.filter((r) => this.shown(r)).sort((a, b) => a.due - b.due || (a.id < b.id ? -1 : 1));
    const t = s.today, wkEnd = t + 6 - J(t).getUTCDay(), yr = J(t).getUTCFullYear();
    const label = (r) => r.due < t ? 'Earlier' : r.due === t ? 'Today' : r.due <= wkEnd ? 'This week' : r.due <= wkEnd + 7 ? 'Next week' : ym(r.due) === ym(t) ? 'Later in ' + ML[ym(t) % 12] : J(r.due).getUTCFullYear() > yr ? String(J(r.due).getUTCFullYear()) : ML[J(r.due).getUTCMonth()];
    const groups = [];
    live.filter((r) => r.due === t).concat(live.filter((r) => r.due !== t)).forEach((r) => { const g = label(r); let x = groups.find((q) => q.title === g); if (!x) { x = { title: g, list: [], isEarlier: g === 'Earlier', clear: this.f('clear') }; groups.push(x); } x.list.push({ r: r }); });
    groups.forEach((g) => { g.rows = this.lines(g.list); });
    const marks = {}, onDay = [];
    live.forEach((r) => { for (let d = r.due, i = 0; i < 60 && ym(d) <= s.calM; d += r.every || 1e6, i++) { if (r.until && d > r.until) break; (marks[d] = marks[d] || []).push({ icon: this.icon(s.pl[r.pid], 18), later: i > 0 }); if (d === s.day) onDay.push({ r: Object.assign({}, r, { due: d }), later: i > 0 }); } });
    Object.keys(marks).forEach((d) => marks[d].sort((a, b) => a.later - b.later));
    const next = live.find((r) => r.due >= t), week = live.filter((r) => r.due >= t && r.due <= wkEnd).length;
    const same = next ? live.filter((r) => r.due === next.due && r.title === next.title).length : 0;
    const bar = next ? { icon: this.icon(s.pl[next.pid], 40), top: next.due <= wkEnd ? week + ' this week' : 'Next', main: (next.due === t ? 'Today' : next.due <= wkEnd ? wd(next.due) : md(next.due)) + ' · ' + (next.type === 'Harvest' ? this.name(s.pl[next.pid]) + ' may be ready' : same > 1 && next.type !== 'Custom' ? next.title + ' ' + same + ' plantings' : next.type === 'Custom' ? next.title : next.title + ' ' + this.name(s.pl[next.pid])), go: this.f('go', 'todo') } : null;
    const noDate = s.rem.filter((r) => r.type === 'Harvest' && !r.due && !r.done && !r.mute && this.on(r) && !s.pl[r.pid].planned);
    const v = { garden: s.screen === 'garden', season: s.screen === 'todo', settings: s.screen === 'settings', remSettings: s.screen === 'remSettings', notifs: s.screen === 'notifs', isList: s.view === 'list', isCal: s.view === 'calendar', groups: groups, hasNone: !live.length && !noDate.length, hasSome: !!(live.length || noDate.length), noDate: noDate.map((r) => ({ text: 'Add a harvest date for ' + this.name(s.pl[r.pid]), go: this.f('edit', r.id) })), onDay: this.lines(onDay, true), dayTitle: full(s.day), dayEmpty: !onDay.length,
      hasBar: !!bar && !s.sel, bar: bar || { icon: this.icon(PLANTINGS.car, 40) }, views: this.seg([['list', 'List'], ['calendar', 'Calendar']], s.view, (k) => this.f('view', k)), toSettings: this.f('go', 'settings'), toRem: this.f('go', 'remSettings'), toGarden: this.f('go', 'garden'), leave: this.f('go', s.from), hasTabs: s.screen === 'garden' || s.screen === 'todo',
      month: this.cal(s.calM, s.day, { marks: marks, pick: (d) => this.f('day', d), nav: (n) => this.f('month', n) }) };
    v.tabs = [['seeds', 'Seeds', 'M5 7l1.75-2 1.75 2 1.75-2 1.75 2 1.75-2 1.75 2 1.75-2 1.75 2V20a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1zM9 14.5c0-2 1.5-3.5 3-4 1.5.5 3 2 3 4s-1.5 3-3 3-3-1-3-3z'], ['garden', 'Garden', 'M12 21V11M12 11c0-4 3-6 7-6 0 4-3 6-7 6zM12 14c0-3-2.5-5-6-5 0 3 2.5 5 6 5zM5 21h14'], ['todo', 'To do', 'M5 6h14v14H5zM5 10h14M9 3.5V7M15 3.5V7M9 15l2 2 4-4'], ['history', 'History', 'M7.5 5h11v16h-11a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM5.5 19a2 2 0 0 1 2-2h11M10 14c0-3 1.75-4.75 4.75-4.75 0 3-1.75 4.75-4.75 4.75zM10 14l2.25-2.25']].map((t) => ({ label: t[1], d: t[2], go: t[0] === 'garden' || t[0] === 'todo' ? this.f('go', t[0]) : undefined, pill: 'width: 56px; height: 28px; border-radius: 999px; display: flex; align-items: center; justify-content: center; background: ' + (t[0] === s.screen ? '#FCE0E6' : 'none'), style: 'flex: 1; min-width: 0; border: 0; background: none; padding: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 4px; white-space: nowrap; color: #2A1A22; font-size: calc(12px * var(--fs)); font-weight: ' + (t[0] === s.screen ? 700 : 400) }));
    // Garden map, drawn simply. The real map is in the planting areas design.
    const px = (n) => n + 'px';
    const bedsD = [['Bed 1', 24, 108, 104, 208], ['Bed 2', 152, 108, 104, 208], ['Bed 3', 280, 108, 78, 156], ['Bed 4', 24, 372, 156, 52], ['Bed 5', 228, 372, 78, 104]];
    const spots = [['tom', 24, 108, 104, 118], ['pep', 24, 226, 104, 90], ['car', 152, 108, 104, 78], ['let', 152, 186, 104, 60], ['bean', 280, 108, 78, 78], ['rad', 24, 372, 104, 52], ['gar', 228, 372, 78, 104]];
    v.beds = bedsD.map((b) => ({ name: b[0], frame: 'position: absolute; background: #8B5A2B; border-radius: 4px; box-shadow: inset 0 -3px 0 #6A4320; left: ' + px(b[1] - 5) + '; top: ' + px(b[2] - 5) + '; width: ' + px(b[3] + 10) + '; height: ' + px(b[4] + 10), soil: 'position: absolute; background: #E7D7BF; left: ' + px(b[1]) + '; top: ' + px(b[2]) + '; width: ' + px(b[3]) + '; height: ' + px(b[4]), tag: 'position: absolute; font-size: 14px; font-weight: 600; white-space: nowrap; left: ' + px(b[1] - 4) + '; top: ' + px(b[2] - 28) }));
    v.spots = spots.filter((q) => s.pl[q[0]]).map((q) => { const p = s.pl[q[0]]; return { crop: p.crop, variety: q[4] > 55 ? p.variety : '', aria: this.name(p) + ', ' + p.bed, pick: this.f('sel', q[0]), icon: this.icon(p, 34), hasIcon: q[4] > 70, style: 'position: absolute; box-sizing: border-box; padding: 4px 6px; text-align: left; overflow: hidden; color: #2A1A22; font-size: 13px; line-height: 16px; display: flex; flex-direction: column; align-items: flex-start; left: ' + px(q[1]) + '; top: ' + px(q[2]) + '; width: ' + px(q[3]) + '; height: ' + px(q[4]) + '; background: ' + (p.planned ? '#E7D7BF; border: 1.5px dashed #5E4D56' : (WASH[p.crop] || '#EBC2CC') + '; border: ' + (s.sel === q[0] ? '3px solid #2A1A22' : '1px solid rgba(42,26,34,.12)')) }; });
    v.hasSel = !!s.sel && !!s.pl[s.sel]; v.sel = {};
    if (v.hasSel) {
      const p = s.pl[s.sel], nx = live.find((r) => r.pid === s.sel), plant = s.rem.find((r) => r.pid === s.sel && r.type === 'Plant'), ask = !!p.planned && p.date < t && !!plant;
      v.sel = { crop: p.crop, variety: p.variety, line: p.bed + ' · ' + (p.planned ? 'Planned for ' + full(p.date) : p.harvesting ? 'Harvesting since ' + md(p.harvesting) : (p.sown ? 'Sown ' : 'Planted ') + md(p.date)), hasNext: !!nx && !ask, next: nx ? 'Next: ' + nx.title + ', ' + full(nx.due).replace(/ /g, '\u00a0') : '', canDo: !!nx && !ask && nx.due <= t + 7, doLabel: nx ? doLabel(nx.type) : '', done: nx ? this.f('done', nx.id) : undefined,
        ask: ask, question: 'Did you plant it on ' + full(p.date) + '?', yes: ask ? this.f('done', plant.id, p.date) : undefined, other: ask ? (CFG.live ? () => this.setState({ sheet: { k: 'when', ids: [plant.id], m: ym(t), cal: true }, toast: null }) : undefined) : undefined, details: this.f('planting', s.sel), end: p.planned ? 'Cancel plan' : 'Clear', close: this.f('sel', null), endGo: p.planned && plant ? this.f('ask', 'cancel', plant.id) : undefined };
    }
    // Planting tray: one date per reminder. A planned crop shows timing, because its dates aren't known yet.
    const ps = s.sheet && s.sheet.k === 'planting' ? s.pl[s.sheet.pid] : null; v.isPlanting = !!ps; v.p = {};
    if (ps) {
      const pid = s.sheet.pid, mine = s.rem.filter((r) => r.pid === pid && (this.on(r) || r.type === 'Harvest') && !(r.done && (r.type === 'Plant' || r.type === 'Harvest'))), plant = s.rem.find((r) => r.pid === pid && r.type === 'Plant');
      const rows = mine.filter((r) => !r.done).sort((a, b) => (a.due || 1e9) - (b.due || 1e9)).concat(mine.filter((r) => r.done));
      const last = ps.fresh ? mine.filter((r) => r.took && !r.used && !r.done) : [];
      v.p = { crop: ps.crop, variety: ps.variety, icon: this.icon(ps, 60), state: ps.planned ? 'Planned' : ps.harvesting ? 'Harvesting since ' + md(ps.harvesting) : 'Growing', isIn: !ps.planned, when: (ps.sown ? 'Sown ' : 'Planted ') + md(ps.date), hasCount: !!ps.count, count: ps.count, where: ps.bed + (ps.packet ? ' · ' + ps.packet : ''), hasUp: !!ps.up, up: ps.up, sw: this.sw(ps.notify), notify: this.f('notify', pid), add: this.f('add', pid), end: ps.planned ? 'Cancel plan' : 'Clear planting', endGo: ps.planned && plant ? this.f('ask', 'cancel', plant.id) : undefined, hasLast: last.length > 0, last: last.map((r) => ({ text: tookLine(r), use: this.f('use', r.id), label: 'Use ' + days(r.took) })),
        rows: rows.map((r) => ({ title: r.title, when: r.done ? 'Done ' + full(r.done) : !r.due ? 'No date yet' : ps.planned && r.type !== 'Plant' ? days(r.due - ps.date) + this.after(ps) : r.type === 'Harvest' ? 'Around ' + md(r.due) : full(r.due), whenStyle: 'font-size: calc(16px * var(--fs)); color: ' + (r.done || !r.due || (ps.planned && r.type !== 'Plant') ? '#5E4D56' : '#2A1A22'), go: this.f(r.done ? 'fixDone' : 'edit', r.id) })) };
    }
    const f = s.sheet2 || (s.sheet && s.sheet.k !== 'planting' ? s.sheet : null);
    const set = (o) => CFG.live ? () => this.setState(() => this.act('set', o)) : undefined;
    const num = (key, lo, extra) => CFG.live ? (e) => { const n = Math.max(lo, Math.min(999, parseInt(e.target.value, 10) || lo)); this.setState(this.act('set', Object.assign({ [key]: n }, extra ? extra(n) : {}))); } : undefined;
    v.isEdit = !!f && f.k === 'edit'; v.isWhen = !!f && f.k === 'when'; v.isAdd = !!f && f.k === 'add'; v.isUsual = !!f && f.k === 'usual'; v.close2 = v.closeTop = this.f('close2'); v.e = { cal: { cells: [], heads: [] }, ucal: { cells: [], heads: [] }, chips: [], until: [], modes: [], sw: this.sw(true), rsw: this.sw(true) }; v.w = { opts: [], cal: { cells: [], heads: [] } }; v.a = { mine: [], more: [] }; v.u = { rsw: this.sw(true) };
    if (v.isEdit) {
      const p = s.pl[f.pid], r = f.rid ? this.r(f.rid) : null, late = !f.rel && r && r.due && r.due <= t, sat = t + ((6 - J(t).getUTCDay() + 7) % 7 || 7);
      const counted = f.type !== 'Plant' && f.mode === 'after' && (f.rel || (!(r && r.last) && !late));
      const at = (d) => ({ due: d, days: d - p.date, m: ym(d) });
      const min = f.rel ? p.date + 1 : f.type === 'Plant' || !counted ? t : Math.max(t, p.date + 1);
      const chips = late ? [['Tomorrow', t + 1], [sat === t + 1 ? 'Next Saturday' : 'Saturday', sat === t + 1 ? sat + 7 : sat], ['Next week', t + 7]].filter((c, i, l) => l.findIndex((q) => q[1] === c[1]) === i) : [];
      const base = r && counted && SRC[r.src] && r.base, took = r && counted && r.took && f.days !== r.took;
      const ready = !!f.due && !(f.isNew && !f.title.trim()) && !(late && f.due === r.due && f.rep === !!r.every && (!f.rep || f.every === r.every) && f.remind === !r.mute);
      const note = base && f.days === r.base ? SRC[r.src] : '';
      v.e = { title: f.isNew && f.custom ? 'New reminder' : f.title, sub: this.name(p) + ' · ' + p.bed, naming: !!(f.isNew && f.custom), name: f.title, rename: CFG.live ? (e) => this.setState(this.act('set', { title: e.target.value })) : undefined,
        modes: this.seg([['after', 'After planting'], ['date', 'Date']], f.mode, (k) => set({ mode: k })), hasModes: !!(f.isNew && f.custom && !f.rel),
        date: !f.due ? 'No date yet' : f.rel ? days(f.days) + this.after(p) : (f.type === 'Harvest' ? 'Around ' : '') + full(f.due), hasChips: chips.length > 0, chips: chips.map((c) => ({ label: c[0], pick: set(at(c[1])), style: 'min-height: 48px; border-radius: 999px; padding: 0 10px; white-space: nowrap; font-size: calc(16px * var(--fs)); color: #2A1A22; border: ' + (f.due === c[1] ? '2px solid #6B2D4A; background: #F1E4EA; font-weight: 600' : '1.5px solid #6B2D4A; background: #FFFFFF; font-weight: 400') })),
        counted: counted, daysLabel: f.type === 'Harvest' ? 'Days to maturity' : 'Days' + this.after(p), days: f.due ? String(f.days) : '', less: set(at(Math.max(min, (f.due || p.date + 60) - 1))), more: set(at((f.due || p.date + 59) + 1)), type: num('days', 1, (n) => at(Math.max(min, p.date + n))),
        note: note, hasNote: !!note, hasBack: !!(base && f.days !== r.base), back: base ? BACK[r.src] : '', useBase: base ? set(at(p.date + r.base)) : undefined,
        hasTook: !!took, took: took ? tookLine(r) : '', useLabel: took ? 'Use ' + days(r.took) : '', useTook: took ? set(at(Math.max(min, p.date + r.took))) : undefined,
        hasLast: !!(r && r.last), last: r && r.last ? full(r.last) : '', lastGo: r && r.last ? this.f('lastDone', r.id) : undefined,
        hasCal: !f.rel, cal: this.cal(f.m, f.due, { min: min, pick: (d) => set(at(d)), nav: (n) => set({ m: f.m + n }) }),
        isHarvest: f.type === 'Harvest', rsw: this.sw(f.remind), rflip: set({ remind: !f.remind }),
        canRepeat: f.type !== 'Plant' && f.type !== 'Harvest', repText: f.rep ? every(f.every) : 'Never', openRep: f.openRep, unfold: set({ openRep: !f.openRep }), rep: f.rep && f.openRep, sw: this.sw(f.rep), flip: set({ rep: !f.rep }), every: String(f.every), eless: set({ every: Math.max(1, f.every - 1) }), emore: set({ every: f.every + 1 }), etype: num('every', 1),
        until: this.seg([['out', 'It comes out'], ['date', 'Date']], f.until, (k) => set({ until: k })), hasUntil: f.rep && f.openRep && f.until === 'date', untilDate: full(f.untilDate), ucal: this.cal(f.um, f.untilDate, { min: (f.due || t) + 1, pick: (d) => set({ untilDate: d }), nav: (n) => set({ um: f.um + n }) }),
        saveLabel: f.isNew ? 'Add reminder' : 'Save', save: ready ? this.f('save') : undefined, saveStyle: 'width: 100%; min-height: calc(52px * var(--fs)); border: 0; border-radius: 999px; font-size: calc(17px * var(--fs)); font-weight: 600; ' + (ready ? 'background: #6B2D4A; color: #FFFFFF' : 'background: #F4EAE6; color: #5E4D56'),
        hasSkip: !!(r && r.every && !f.rel), skip: r ? this.f('skip', r.id) : undefined, canDone: !!(r && r.due && !f.rel && f.inPlanting), doLabel: r ? (r.type === 'Plant' ? 'Mark planted' : r.type === 'Harvest' ? 'Start harvest' : 'Mark done') : '', done: r ? this.f('done', r.id) : undefined, canDel: !!r && f.inPlanting && f.type !== 'Harvest', del: r ? this.f('ask', r.type === 'Plant' ? 'cancel' : 'delete', r.id) : undefined, delLabel: f.type === 'Plant' ? 'Cancel plan' : 'Delete' };
      v.e.hasMore = v.e.hasSkip || v.e.canDone || v.e.canDel;
    }
    if (v.isWhen) {
      // A tap on a day finishes it. There's no extra button.
      const r = this.r(f.ids[0]), p = s.pl[r.pid], fin = (d) => f.last ? this.f('setLast', r.id, d) : f.was ? this.f('setDone', r.id, d) : this.f('done', f.ids, d), only = f.last || f.was;
      v.w = { title: r.type === 'Plant' ? 'When did you plant ' + (f.ids.length > 1 ? 'them' : 'it') + '?' : r.type === 'Harvest' ? 'When did you start harvesting?' : f.last ? 'When was this last done?' : 'When was this done?', sub: f.ids.length > 1 ? r.title + ' · ' + f.ids.length + ' plantings' : r.title + ' · ' + this.name(p) + ' · ' + p.bed,
        opts: only || f.cal ? [] : [{ label: full(r.due), sub: r.type === 'Plant' ? 'The planned day' : 'The day of the reminder', hasSub: true, pick: fin(r.due) }, { label: full(t), sub: 'Today', hasSub: true, pick: fin(t) }, { label: 'Another day', sub: '', hasSub: false, pick: set({ cal: true }) }],
        cal: this.cal(f.m, f.last ? r.last : f.was ? r.done : 0, { max: t, min: r.type === 'Plant' ? 0 : p.date, pick: fin, nav: (n) => set({ m: f.m + n }) }), hasCal: f.cal, was: !!f.was, not: this.f('notDone', r.id) };
    }
    if (v.isAdd) {
      const p = s.pl[f.pid], at = s.rem.filter((r) => r.pid === f.pid && !r.done), has = at.filter((r) => this.on(r)).map((r) => r.title), hid = (n) => at.find((r) => r.title === n);
      const pick = (type, title, d, ev) => hid(title) ? this.f('edit', hid(title).id) : this.f('draft', f.pid, { type: type, title: title, days: d, every: ev });
      v.a = { sub: this.name(p) + ' · ' + p.bed, blank: this.f('draft', f.pid, { type: 'Custom' }), mine: s.mine.filter((m) => has.indexOf(m.title) < 0).map((m) => ({ title: m.title, go: pick('Custom', m.title, m.days, m.every) })), more: ['Thin', 'Fertilize'].filter((n) => has.indexOf(n) < 0).map((n) => ({ title: n, go: pick(n, n, s.usual[n].days, s.usual[n].every) })) };
      v.a.hasMine = v.a.mine.length > 0; v.a.hasMore = v.a.more.length > 0;
    }
    if (v.isUsual) {
      const before = f.type === 'Plant' || f.type === 'Harvest', cust = f.type === 'Custom';
      v.u = { title: cust ? 'Your reminder' : f.type, sub: cust ? 'New timing applies when you add it to a planting.' : f.type === 'Plant' ? 'New timing applies to new plantings.' : 'New timing applies to new plantings. If the packet lists timing, that’s used instead.', cust: cust, name: f.title, rename: CFG.live ? (e) => this.setState(this.act('set', { title: e.target.value })) : undefined, show: true, label: before ? (f.type === 'Plant' ? 'Days before planting' : 'Days before harvest') : f.type === 'Thin' ? 'Days after sowing' : 'Days after planting', days: String(f.days), less: set({ days: Math.max(before ? 0 : 1, f.days - 1) }), more: set({ days: f.days + 1 }), type: num('days', before ? 0 : 1), canRepeat: !before, rsw: this.sw(f.rep), rflip: set({ rep: !f.rep }), rep: f.rep && !before, every: String(f.every), eless: set({ every: Math.max(1, f.every - 1) }), emore: set({ every: f.every + 1 }), etype: num('every', 1), save: this.f('saveUsual'), drop: this.f('ask', 'dropMine', f.idx) };
    }
    // Settings
    const u = s.usual, own = (n) => s.rem.filter((r) => r.type === n && r.own && !r.done).length;
    const line = (n) => n === 'Plant' ? (!u[n].on ? 'You won’t be notified. Planting reminders stay in To do.' : u[n].days ? days(u[n].days) + ' before planting' : 'On the planned day') : !u[n].on ? (own(n) ? 'On for ' + count(own(n), 'planting') : 'Off for all plantings') : n === 'Harvest' ? (u[n].days ? days(u[n].days) + ' before harvest' : 'On the day it may be ready') : days(u[n].days) + ' after ' + (n === 'Thin' ? 'sowing' : 'planting') + (u[n].every ? ', then ' + every(u[n].every).toLowerCase() : '');
    const clock = (s.time % 12 || 12) + ':00 ' + (s.time > 11 ? 'PM' : 'AM'), tint = (on) => 'display: block; margin-top: 2px; line-height: 1.3; font-size: calc(15px * var(--fs)); ' + (on ? 'font-weight: 600; color: #6B2D4A' : 'color: #5E4D56');
    v.st = { sw: this.sw(s.notif), flip: this.f('notif'), time: s.notif ? clock : 'Off. Reminders stay in To do.', timeTint: tint(s.notif), pickTime: s.notif ? this.f('time') : undefined, sub: s.notif ? 'Notifications at ' + clock : 'Notifications off', usual: ['Plant', 'Harvest', 'Thin', 'Fertilize'].map((n) => ({ title: n, line: line(n), tint: tint(u[n].on), go: this.f('usual', n), sw: this.sw(u[n].on), flip: this.f('type', n) })), mine: s.mine.map((m, i) => ({ title: m.title, line: days(m.days) + ' after planting' + (m.every ? ', then ' + every(m.every).toLowerCase() : ''), go: this.f('mineEdit', i) })), hasMine: s.mine.length > 0, changed: JSON.stringify(u) !== JSON.stringify(APP), reset: this.f('ask', 'reset') };
    // Dialogs
    v.isTime = !!s.dlg && s.dlg.k === 'time'; v.hasDlg = !!s.dlg && !v.isTime; v.d = { acts: [] }; v.t = { half: [] };
    if (v.isTime) { const g = s.dlg, st = (o) => this.f('setTime', o); v.t = { h: g.h + ':00', less: st({ h: g.h === 1 ? 12 : g.h - 1 }), more: st({ h: g.h === 12 ? 1 : g.h + 1 }), half: this.seg([['am', 'AM'], ['pm', 'PM']], g.pm ? 'pm' : 'am', (k) => st({ pm: k === 'pm' })), keep: this.f('keep'), save: this.f('saveTime') }; }
    if (v.hasDlg) {
      const k = s.dlg.k, r = k === 'cancel' || k === 'delete' ? this.r(s.dlg.rid) : null, p = r ? s.pl[r.pid] : null, btn = (lab, go, red) => ({ label: lab, go: go, style: 'min-height: 48px; border: 0; background: none; padding: 0 12px; text-align: right; font-size: calc(16px * var(--fs)); font-weight: 600; color: ' + (red ? '#D63A22' : '#6B2D4A') });
      if (k === 'reset') v.d = { title: 'Reset usual reminders?', body: 'Plant, Harvest, Thin and Fertilize will go back to the app’s timing, and Fertilize will be off. Plantings you already have keep their dates. You can’t undo this.', acts: [btn('Keep mine', this.f('keep')), btn('Reset', this.f('reset'), true)] };
      else if (k === 'dropMine') v.d = { title: 'Delete ' + s.mine[s.dlg.rid].title + '?', body: 'It will be removed from your list. Plantings that already use it will keep it.', acts: [btn('Keep reminder', this.f('keep')), btn('Delete', this.f('dropMine', s.dlg.rid), true)] };
      else if (k === 'cancel') { const n = s.rem.filter((q) => q.pid === r.pid && this.on(q)).length; v.d = { title: 'Cancel this plan?', body: 'The plan for ' + this.name(p) + ' in ' + p.bed + ' will be canceled, along with ' + count(n, 'reminder') + '.', acts: [btn('Keep plan', this.f('keep')), btn('Cancel plan', this.f('cancelPlan', r.id), true)] }; }
      else v.d = { title: 'Delete this reminder?', body: r.type === 'Harvest' ? 'You won’t be reminded to harvest ' + this.name(p) + '. The harvest date stays on the planting.' : r.title + (r.every ? ' and its repeats' : '') + ' will be deleted for ' + this.name(p) + ' in ' + p.bed + '. You can add it again later.', acts: [btn('Keep reminder', this.f('keep')), btn('Delete', this.f('delete', r.id), true)] };
    }
    v.d.stack = 'display: flex; gap: 4px; justify-content: flex-end; ' + (CFG.fs > 1 ? 'flex-direction: column; align-items: flex-end' : 'flex-wrap: wrap');
    v.hasToast = !!s.toast; v.toast = s.toast || {}; v.undo = this.f('undo'); v.toastStyle = 'position: absolute; z-index: 60; left: 12px; right: 12px; bottom: ' + (s.sheet ? 16 : v.hasTabs ? CFG.fs > 1 ? 116 : 92 : 16) + 'px; background: #2A1A22; color: #FFFFFF; border-radius: 16px; padding: 4px 8px 4px 16px; display: flex; align-items: center; justify-content: space-between; gap: 8px; font-size: calc(15px * var(--fs)); line-height: 1.3';
    // Notifications. The same action on the same day arrives as one bundle, with one notification for each planting inside.
    const N = [['', ['r3', 'May be ready to thin.', 'Marked done.']], ['Fertilize 2 plantings', ['r5', 'May need fertilizing.', 'Marked done. Next is Sat, Jul 25.'], ['r17', 'May need fertilizing.', 'Marked done. Next is Sat, Jul 25.']], ['', ['r8', 'Planned for today.', 'Planted.']], ['', ['r7', 'May be ready to harvest.', 'Harvest started.']]];
    v.notes = N.map((g) => ({ when: full(REMINDERS.find((x) => x.id === g[1][0]).due) + ', 8:00 AM', head: g[0], hasHead: !!g[0], items: g.slice(1).map((n) => { const r = REMINDERS.find((x) => x.id === n[0]), p = PLANTINGS[r.pid], dn = !!s.nDone[n[0]]; return { title: this.name(p) + ' in ' + p.bed, body: dn ? n[2] : n[1], icon: this.icon(Object.assign({}, p, { planned: false }), 40), fresh: !dn, dn: dn, doLabel: r.type === 'Plant' ? 'Mark planted' : r.type === 'Harvest' ? 'Start harvest' : 'Mark done', done: this.f('nDone', n[0]), later: this.f('nLater', n[0]) }; }) }));
    v.root = 'width: ' + CFG.w + 'px; height: ' + CFG.h + 'px; position: relative; overflow: hidden; background: #FFFFFF; font-family: Gabarito, system-ui, sans-serif; color: #2A1A22; --fs: ' + (CFG.fs || 1) + '; --fsc: ' + Math.min(CFG.fs || 1, 1.6);
    const tabH = CFG.fs > 1 ? 104 : 80;
    v.tabBar = 'position: absolute; left: 0; right: 0; bottom: 0; height: ' + tabH + 'px; background: #FFFFFF; border-top: 1px solid #F4EAE6; display: flex; z-index: 5';
    v.barStyle = 'position: absolute; left: 12px; right: 12px; bottom: ' + (tabH + 12) + 'px; display: flex; align-items: center; gap: 12px; padding: 12px 16px; border: 0; border-radius: 18px; background: #FFFFFF; box-shadow: 0 2px 12px rgba(42,26,34,.16); text-align: left; color: #2A1A22; z-index: 4';
    v.page = 'position: absolute; left: 0; right: 0; top: 0; bottom: ' + tabH + 'px; overflow-y: auto; background: #FFFFFF';
    const sh = (z) => 'position: absolute; left: 0; right: 0; bottom: 0; z-index: ' + z + '; max-height: ' + (CFG.h - 40) + 'px; overflow-y: auto; box-sizing: border-box; background: #FFFFFF; border-radius: 26px 26px 0 0; padding: 12px 24px 24px; display: flex; flex-direction: column; gap: 16px';
    v.sheetA = sh(20); v.sheetB = sh(30); v.sheetC = sh(30).replace('padding: 12px 24px 24px', 'padding: 12px 24px 0');
    return v;
  }
}
