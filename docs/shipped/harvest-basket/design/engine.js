const CFG = __CFG__;
const T = __STR__;
const t = (k, a) => Object.keys(a || {}).reduce((s, x) => s.split('{' + x + '}').join(a[x]), T[k]);
const pl = (k, n) => t(n === 1 ? k + '_one' : k + '_other', { n: n });
const TW = __TW__; // label widths per em, measured from the app's font
const D = (s) => Math.round(Date.parse(s + 'T00:00:00Z') / 864e5);
const J = (n) => new Date(n * 864e5);
const WD = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
const MS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
const ML = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
const TODAY = D('2026-07-20'), YR = 2026;
const yr = (n) => J(n).getUTCFullYear(), ym = (n) => yr(n) * 12 + J(n).getUTCMonth(), wd = (n) => WD[J(n).getUTCDay()];
const md = (n) => MS[J(n).getUTCMonth()] + '\u00a0' + J(n).getUTCDate();
const short = (n) => md(n) + (yr(n) !== YR ? ', ' + yr(n) : '');
const long = (n) => md(n) + ', ' + yr(n);
const full = (n) => wd(n) + ', ' + short(n);
const rel = (n) => n === TODAY ? 'Today' : n === TODAY - 1 ? 'Yesterday' : TODAY - n + ' days ago';
const WASH = { Tomato: '#F6CFC4', Carrot: '#F8DCC2', Lettuce: '#DDEBC9', Bean: '#D2DDB5', Basil: '#D3E6C6', Zucchini: '#C3D4C0', Pepper: '#F8E3B0', Garlic: '#EDE3CF', Kale: '#C3D4C0', Pea: '#D8E8C2' };
const pale = (h) => '#' + [1, 3, 5].map((i) => Math.round(255 - (255 - parseInt(h.substr(i, 2), 16)) * .55).toString(16).padStart(2, '0')).join('').toUpperCase();
const BEDS = {
  tom: { name: 'Tomato bed', x: 0, y: 0, w: 4, h: 8 }, sal: { name: 'Salad bed', x: 5.6, y: 0, w: 4, h: 4 }, root: { name: 'Root bed', x: 5.6, y: 5.4, w: 4, h: 6 },
  herb: { name: 'Herb box', x: 0, y: 9.4, w: 4, h: 2 }, fence: { name: 'Fence row', x: 0, y: 12.8, w: 9.6, h: 2 }
};
// at = [left, top, width, height] in feet. log = her harvests. by = she tapped Start harvest herself.
const H = (d, text) => ({ d: D(d), text: text || '' });
const PLANTS = {
  sun: { crop: 'Tomato', variety: 'Sungold', bed: 'tom', at: [0, 0, 2, 2], date: D('2026-05-09'), count: 1, packet: 'Baker Creek', start: D('2026-07-06'), next: ['Fertilize', D('2026-07-22')],
    log: [H('2026-07-06', 'Ate the first three in the garden'), H('2026-07-08'), H('2026-07-10', 'Two handfuls'), H('2026-07-11'), H('2026-07-12'), H('2026-07-13'), H('2026-07-15', 'Enough for two salads'), H('2026-07-17'), H('2026-07-18', 'A big bowl. A few split after the rain.')] },
  che: { crop: 'Tomato', variety: 'Cherokee Purple', bed: 'tom', at: [2, 0, 2, 2], date: D('2026-05-20'), count: 1, packet: 'Baker Creek', next: ['Harvest', D('2026-07-22')], took: [63, 0] },
  pep: { crop: 'Pepper', variety: 'Shishito', bed: 'tom', at: [0, 2, 4, 2], date: D('2026-05-20'), count: 3, start: D('2026-07-19'), log: [H('2026-07-19', 'The first four')] },
  bas: { crop: 'Basil', variety: 'Genovese', bed: 'tom', at: [0, 4, 4, 1], date: D('2026-05-20'), count: 5, start: D('2026-06-20'), log: [H('2026-06-20'), H('2026-06-28'), H('2026-07-05')] },
  zuc: { crop: 'Zucchini', variety: 'Black Beauty', bed: 'tom', at: [0, 5, 4, 3], date: D('2026-05-16'), sown: true, start: D('2026-07-02'), log: [H('2026-07-02', 'The first two, small'), H('2026-07-07'), H('2026-07-09'), H('2026-07-14'), H('2026-07-19', '3 medium and 1 the size of a baseball bat')] },
  let: { crop: 'Lettuce', variety: 'Buttercrunch', bed: 'sal', at: [0, 0, 4, 1.5], date: D('2026-06-02'), sown: true, packet: 'Botanical Interests', start: D('2026-07-17'), log: [H('2026-07-17', 'Outer leaves for dinner')] },
  kal: { crop: 'Kale', variety: 'Lacinato', bed: 'sal', at: [0, 1.5, 2, 2.5], date: D('2026-06-10'), count: 2, next: ['Harvest', D('2026-08-12')] },
  car: { crop: 'Carrot', variety: 'Nantes', bed: 'root', at: [0, 0, 4, 2], date: D('2026-06-12'), sown: true, packet: 'Botanical Interests', next: ['Harvest', D('2026-08-21')] },
  gar: { crop: 'Garlic', variety: 'Music', bed: 'root', at: [0, 2, 4, 2], date: D('2025-10-18'), count: 24, next: ['Harvest', D('2026-07-18')] },
  tha: { crop: 'Basil', variety: 'Thai', bed: 'herb', at: [0, 0, 2, 2], date: D('2026-06-20'), count: 3 },
  bea: { crop: 'Bean', variety: 'Provider', bed: 'fence', at: [0, 0, 4, 2], date: TODAY, sown: true, packet: 'Fedco', next: ['Harvest', D('2026-09-08')], took: [55, 4], planned: true },
  pea: { crop: 'Pea', variety: 'Sugar Snap', bed: 'fence', at: [5, 0, 4.6, 2], date: D('2026-08-10'), sown: true, planned: true, next: ['Plant', D('2026-08-10')] },
  s25: { crop: 'Tomato', variety: 'Sungold', bed: 'tom', at: [0, 0, 2, 2], date: D('2025-05-12'), out: D('2025-10-04'), count: 1, packet: 'Sungold · 2025', start: D('2025-07-14'), notes: 'Best tomato of the summer. Stake it sooner.',
    log: [H('2025-07-14', 'First two'), H('2025-07-22', 'A handful'), H('2025-08-03', 'A full bowl. Roasted half.'), H('2025-08-16', 'Two bowls. Gave one away.'), H('2025-08-30'), H('2025-09-13', 'Not as many now, still sweet'), H('2025-10-02', 'Last of them, some still green')] },
  b25: { crop: 'Bean', variety: 'Provider', bed: 'fence', date: D('2025-06-01'), out: D('2025-08-24'), sown: true, start: D('2025-07-26'), log: [H('2025-07-26', 'A colander full'), H('2025-08-10')] },
  c25: { crop: 'Carrot', variety: 'Danvers', bed: 'root', date: D('2025-04-18'), out: D('2025-07-20'), sown: true, notes: '' }
};
const copy = (o) => JSON.parse(JSON.stringify(o));
const BASKET = 14;

__FX__

if (CFG.rule === 'cycle') SEQ.push(...SEQ, ...SEQ); // three practice seasons in a row
const pops = () => 1 + Math.floor(Math.random() * 10) + Math.floor(Math.random() * 11); // pops between baskets: 1 to 20, usually 5 to 15
class Component extends DCLogic {
  constructor(props) {
    super(props);
    const p = this.fresh();
    this.state = { screen: 'garden', zoom: null, sel: null, sheet: null, details: null, all: false, dlg: null, toast: null, hist: null, row: null, p: p };
    // The board rests on a still from the middle of its celebration until something is tapped.
    this.held = !!(CFG.go || []).length;
    (CFG.go || []).forEach((g) => { Object.assign(this.state, this.act(g[0], g[1], g[2])); if (this.state.sel) { const v = {}; this.map(v); } });
  }
  fresh() {
    const p = copy(PLANTS); p.bea.next = ['Plant', TODAY];
    if (CFG.step) { Object.values(p).forEach((x) => { if (!x.out) { x.log = []; x.start = x.by = 0; } }); const k = (this.at || CFG.step) - 1; SEQ.slice(0, k).forEach((id, i) => { const d = TODAY - Math.round((k - i) * 1.6); p[id].log.push({ d: d, text: '' }); if (!p[id].start) p[id].start = d; }); if (!p[SEQ[k]].start) p[SEQ[k]].next = ['Harvest', TODAY + 2]; }
    return p;
  }
  season(p) { return Object.values(p).reduce((l, x) => l.concat((x.log || []).filter((h) => yr(h.d) === YR).map((h) => [h.d, x.crop])), []).sort((a, b) => a[0] - b[0]).map((x) => x[1]); }
  // Which celebration plays, if any. Edits never play one.
  celebrate(s, f, first) {
    let kind = CFG.rule === 'cycle' ? 'cycle' : CFG.rule === 'mix' ? (first ? 'fill' : 'hop') : CFG.rule === 'card' ? (first ? 'card' : '') : CFG.rule;
    if (!kind) return null;
    const p = s.p[f.pid], all = CFG.alone && first ? [] : this.season(s.p), ph = kind === 'cycle' ? this.phase(all.length + 1) : null, season = ph && ph.kind === 'basket' ? all.slice(all.length - ph.n + 1) : all;
    if (ph) kind = ph.kind;
    const o = this.spot && s.sel === f.pid ? this.spot : [195, 560], big = (CFG.fs || 1) > 1;
    const o2 = { crop: p.crop, x: o[0], y: o[1], season: season, tip: CFG.tip, big: big, height: CFG.h, edge: CFG.h - 8 - (p.next && p.next[1] && p.next[0] !== 'Harvest' ? (big ? 480 : 258) : big ? 372 : 202) - 56 }, made = FX[kind](o2);
    return Object.assign(made, { clip: kind === 'basket' || kind === 'hop' ? o2.edge + 28 : 0, kind: kind, id: (this.runs = (this.runs || 0) + 1), pid: f.pid, n: season.length + 1, days: f.d - p.date });
  }
  // Which of the two plays for harvest number n: ten into the basket, then a number of pops drawn once per basket, then a new basket.
  phase(n) {
    this.rolls = this.rolls || [];
    for (let round = 0, left = n; ; round++) {
      if (left <= 10) return { kind: 'basket', n: left };
      left -= 10;
      if (this.rolls[round] === undefined) this.rolls[round] = pops();
      if (left <= this.rolls[round]) return { kind: 'pop', n: left };
      left -= this.rolls[round];
    }
  }
  // Starts a harvest from the buttons under the phone, just as if she had tapped Save.
  play(pid, clear) {
    if (typeof pid === 'number') { if (pid) this.rolls = []; this.at = pid || (this.at || CFG.step) % SEQ.length + 1; pid = SEQ[this.at - 1]; }
    this.stop();
    this.setState({ screen: 'garden', zoom: null, sel: pid, sheet: null, details: null, dlg: null, toast: null, hist: null, fx: null, p: this.fresh() }, () => { this.wait = setTimeout(() => {
      this.setState({ sheet: { k: 'log', pid: pid, d: TODAY, text: '', clear: !!clear, pick: null } }); this.wait = setTimeout(() => this.setState(this.act('save')), 650); }, 350); });
  }
  stop() { clearTimeout(this.wait); cancelAnimationFrame(this.raf); }
  componentDidUpdate() { const x = this.state.fx; if (x && !this.held && x.id !== this.ran) { this.ran = x.id; this.run(x); } }
  componentWillUnmount() { this.stop(); }
  run(x) {
    if (matchMedia('(prefers-reduced-motion: reduce)').matches) { if (x.stay) this.draw(x, x.end); else this.setState({ fx: null }); return; }
    cancelAnimationFrame(this.raf); const t0 = performance.now();
    const step = (now) => {
      if (!this.state.fx || this.state.fx.id !== x.id || !this.box) return;
      const t = Math.max(0, now - t0) / 1000; this.draw(x, Math.min(t, x.end));
      if (t < x.end) this.raf = requestAnimationFrame(step); else if (!x.stay) this.setState({ fx: null });
    };
    this.raf = requestAnimationFrame(step);
  }
  draw(x, t) { x.items.forEach((m, i) => { const e = this.box.children[i], a = m.at(t); if (e) { e.style.transform = place(a, m.size); e.style.opacity = a[4]; } }); }
  name(p) { return p.variety + ' ' + p.crop; }
  bed(p) { return BEDS[p.bed].name; }
  // Every tap is one entry here, so the still boards are real states of the prototype.
  act(k, a, b) {
    const s = this.state, snap = { p: copy(s.p), sel: s.sel, details: s.details, hist: s.hist };
    const toast = (text, undo) => ({ text: text, snap: undo === false ? null : snap });
    if (k === 'go') return { screen: a, sel: null, sheet: null, details: null, hist: null, toast: null, row: null };
    if (k === 'sel') return { sel: a, toast: null };
    if (k === 'zoom') return { zoom: a, sel: null };
    if (k === 'details') return { details: a, sel: null, all: false, toast: null };
    if (k === 'closeDetails') return { details: null, toast: null };
    if (k === 'all') return { all: true };
    if (k === 'hist') return { hist: a, toast: null };
    if (k === 'row') return { row: s.row === a ? null : a };
    if (k === 'log') return { sheet: { k: 'log', pid: a, d: TODAY, text: '', clear: false, pick: null }, toast: null };
    if (k === 'edit') { const h = s.p[a].log[b]; return { sheet: { k: 'log', edit: true, pid: a, i: b, d: h.d, text: h.text, clear: false, pick: null }, toast: null }; }
    if (k === 'set') return { sheet: Object.assign({}, s.sheet, a) };
    if (k === 'pick') return { sheet: Object.assign({}, s.sheet, { pick: { d: a || s.sheet.d, m: ym(a || s.sheet.d) } }) };
    if (k === 'pickOk') return { sheet: Object.assign({}, s.sheet, { d: s.sheet.pick.d, pick: null }) };
    if (k === 'closeSheet') return { sheet: null, dlg: null };
    if (k === 'save') {
      const f = s.sheet, ps = copy(s.p), p = ps[f.pid], h = { d: f.d, text: f.text.trim() };
      p.log = p.log || [];
      if (f.edit) p.log[f.i] = h; else p.log.push(h);
      p.log.sort((x, y) => x.d - y.d);
      const first = !f.edit && p.log.length === 1, fx = f.edit ? null : this.celebrate(s, f, first);
      this.restart(p);
      if (p.next && p.next[0] === 'Harvest') p.was = p.next, p.next = null;
      if (f.clear) { p.out = f.d; return { fx: fx, p: ps, sheet: null, sel: null, details: null, toast: toast(t('cleared', { crop: p.crop })) }; }
      return { fx: fx, p: ps, sheet: null, toast: toast(t(f.edit ? 'updated' : 'logged')) };
    }
    if (k === 'askDelete') return { dlg: true };
    if (k === 'keep') return { dlg: null };
    if (k === 'delete') {
      const f = s.sheet, ps = copy(s.p), p = ps[f.pid];
      p.log.splice(f.i, 1); this.restart(p);
      if (!p.start && p.was) p.next = p.was;
      return { p: ps, sheet: null, dlg: null, toast: toast(t('deleted')) };
    }
    if (k === 'start') { const ps = copy(s.p), p = ps[a]; p.start = p.by = TODAY; p.next = null; return { p: ps, row: null, toast: toast('Harvest started.') }; }
    if (k === 'plant') { const ps = copy(s.p), p = ps[a]; p.planned = false; p.date = TODAY; p.next = a === 'bea' ? copy(PLANTS.bea.next) : null; return { p: ps, row: null, sel: null, details: a, fresh: a, toast: toast(this.name(p) + ' planted.') }; }
    if (k === 'done') { const ps = copy(s.p), p = ps[a]; p.next = [p.next[0], TODAY + 14]; return { p: ps, row: null, toast: toast('Fertilize marked done.') }; }
    if (k === 'clear') return { sheet: { k: 'clear', pid: a }, toast: null };
    if (k === 'doClear') { const ps = copy(s.p), p = ps[s.sheet.pid]; p.out = TODAY; return { p: ps, sheet: null, sel: null, details: null, toast: toast(t('cleared', { crop: p.crop })) }; }
    if (k === 'restore') { const ps = copy(s.p), p = ps[a]; p.out = 0; return { p: ps, toast: toast(t('restored', { name: this.name(p) })) }; }
    if (k === 'fxEnd') return { fx: null };
    if (k === 'undo') return Object.assign({ toast: null, fx: null }, s.toast.snap);
    if (k === 'hush') return { toast: null };
    return {};
  }
  // The harvest starts on her first logged day, or on the day she started it herself if that's earlier.
  restart(p) { const d = (p.log || []).map((h) => h.d).concat(p.by ? [p.by] : []); p.start = d.length ? Math.min.apply(null, d) : 0; }
  f(k, a, b) { return CFG.live ? (e) => { if (e && e.stopPropagation) e.stopPropagation(); this.held = false; this.stop(); this.setState(this.act(k, a, b)); } : undefined; }
  near(p) { return !p.planned && !p.out && (!!p.start || !!(p.next && p.next[0] === 'Harvest' && p.next[1] && p.next[1] <= TODAY + 7)); }
  // A cleared planting can go back while nothing else grows on its ground.
  open(p) { return !!p.out && !!p.at && !Object.values(this.state.p).some((o) => !o.out && o.bed === p.bed && o.at[0] < p.at[0] + p.at[2] && p.at[0] < o.at[0] + o.at[2] && o.at[1] < p.at[1] + p.at[3] && p.at[1] < o.at[1] + o.at[3]); }
  icon(p, size, r) {
    const plan = p.planned;
    return { href: '#ic-' + p.crop, box: 'flex: none; width: ' + size + 'px; height: ' + size + 'px; border-radius: ' + (r || 10) + 'px; box-sizing: border-box; display: flex; align-items: center; justify-content: center; background: ' + (plan ? '#E7D7BF' : WASH[p.crop]), svg: 'width: ' + Math.round(size * .66) + 'px; height: ' + Math.round(size * .66) + 'px' + (plan ? '; opacity: .4' : '') };
  }
  // Ported from the app's PlantingArt, LabelFit, PlantLayout and PlantIconSize.
  art(p, x, y, w, h, o) {
    o = o || {};
    const fs = CFG.fs || 1, W = w - 2, HH = h - 2, line = Math.round(12 * fs * 1.33), cw = (s) => TW[s] * 12 * fs + 1, room = W - 8, wash = WASH[p.crop];
    const picking = !!p.start && !p.planned && !p.out, mark = picking ? (o.mark || 'basket') : '', bs = Math.max(BASKET, Math.min(22, Math.round(o.ft * .3)));
    const base = p.planned ? '#E7D7BF' : p.sown ? wash : pale(wash), need = mark === 'basket' ? bs - 1 : 0;
    let lines = [];
    if (HH >= line + 8 && cw(p.crop) <= room) {
      if (cw(p.crop + ' ' + p.variety) + need <= room) lines = [[p.crop, p.variety]];
      else if (HH >= 2 * line + 14) lines = [[p.crop, ''], ['', p.variety]];
      else lines = [[p.crop, room - need - cw(p.crop) >= 12 * fs * 2.6 ? p.variety : '']]; // under three letters, no variety
    }
    // The basket sits at the end of the label's first line. The crop's name is never cut for it, so without room it takes the lower right corner.
    const inLine = lines.length && cw(p.crop) + need <= room, top = lines.length ? lines.length * line + 8 : 0, bh = HH - top, bw = W, short_ = Math.min(bw, bh), plants = [];
    const add = (cx, cy, circle, icon, dot) => plants.push({ circle: 'position: absolute; border-radius: 999px; left: ' + (cx - circle / 2) + 'px; top: ' + (top + cy - circle / 2) + 'px; width: ' + circle + 'px; height: ' + circle + 'px; background: ' + (dot ? '#2A1A22; opacity: .6' : p.planned || !circle ? 'transparent' : p.sown ? pale(wash) : wash), has: icon > 0, href: '#ic-' + p.crop, svg: 'position: absolute; left: ' + (cx - icon / 2) + 'px; top: ' + (top + cy - icon / 2) + 'px; width: ' + icon + 'px; height: ' + icon + 'px' + (p.planned ? '; opacity: .4' : '') });
    if (p.sown) { let ic = Math.min(.6 * short_, 48); if (ic < 16) ic = lines.length ? 0 : Math.min(14, short_); if (ic) add(bw / 2, bh / 2, Math.min(ic * 1.3, short_), ic); }
    else {
      const n = p.count || 1; let cols = 1, best = Math.min(bw, bh / n);
      for (let c = 2; c <= n; c++) { const side = Math.min(bw / c, bh / Math.ceil(n / c)); if (side > best) { cols = c; best = side; } }
      const rows = Math.ceil(n / cols), cx = bw / cols, cy = bh / rows, cell = Math.min(cx, cy), pts = [];
      for (let i = 0; i < n; i++) { const r = Math.floor(i / cols), inR = r === rows - 1 ? n - r * cols : cols; pts.push([(cols - inR) * cx / 2 + (i % cols + .5) * cx, (r + .5) * cy]); }
      if (cell < 18 && n > 1) { let m = 0; pts.forEach((q, i) => { if (Math.hypot(q[0] - bw / 2, q[1] - bh / 2) < Math.hypot(pts[m][0] - bw / 2, pts[m][1] - bh / 2)) m = i; }); pts.forEach((q, i) => { if (i !== m) add(q[0], q[1], Math.max(2, cell * .6), 0, true); }); const ic = Math.max(14, Math.min(40, .62 * short_)); add(pts[m][0], pts[m][1], 0, ic); }
      else { let ic = Math.min(.62 * cell, 72); if (ic < 14) ic = lines.length ? 0 : Math.min(14, short_); pts.forEach((q) => add(q[0], q[1], cell * .92, ic)); }
    }
    const dots = p.sown && !p.planned ? 'background-image: ' + [[23, 19, 5, 4], [23, 19, 15, 13], [31, 27, 9, 20], [31, 27, 24, 7], [17, 29, 11, 25]].map((q) => 'radial-gradient(circle at ' + q[2] + 'px ' + q[3] + 'px, rgba(42,26,34,.3) .9px, transparent 1.3px)').join(', ') + '; background-size: 23px 19px, 23px 19px, 31px 27px, 31px 27px, 17px 29px; ' : '';
    return { box: 'position: absolute; left: ' + (x + 1) + 'px; top: ' + (y + 1) + 'px; width: ' + W + 'px; height: ' + HH + 'px; border: 0; padding: 0; box-sizing: border-box; border-radius: 3px; overflow: hidden; text-align: left; color: #2A1A22; background-color: ' + base + '; ' + dots + (mark === 'outline' ? 'box-shadow: inset 0 0 0 2.5px #5E8F2A; ' : ''),
      plants: plants, hasLabel: lines.length > 0, strip: 'position: absolute; left: ' + (mark === 'outline' ? 2.5 : 0) + 'px; right: ' + (mark === 'outline' ? 2.5 : 0) + 'px; top: ' + (mark === 'outline' ? 2.5 : 0) + 'px; height: ' + (top - (mark === 'outline' ? 2.5 : 0)) + 'px; background: ' + base,
      lines: lines.map((l, i) => ({ crop: l[0], variety: l[1] ? (l[0] ? ' ' : '') + l[1] : '', style: 'position: absolute; left: 4px; top: ' + (4 + i * line) + 'px; max-width: ' + (room - (i === 0 && inLine ? need : 0)) + 'px; height: ' + line + 'px; line-height: ' + line + 'px; font-size: ' + 12 * fs + 'px; white-space: pre; overflow: hidden; text-overflow: ellipsis' })),
      dash: p.planned, dashStyle: 'position: absolute; inset: 1.5px; border: 1.5px dashed #2A1A22; border-radius: 3px',
      hasBasket: mark === 'basket', basket: 'position: absolute; width: ' + bs + 'px; height: ' + bs + 'px; ' + (inLine ? 'right: 2px; top: ' + (4 + (line - bs) / 2) + 'px' : (lines.length ? 'right: 3px; bottom: 3px' : 'right: 2px; top: 2px')),
      hasDot: mark === 'dot', dotStyle: 'position: absolute; right: 5px; top: 7px; width: 9px; height: 9px; box-sizing: border-box; border-radius: 9px; background: #F6A623; border: 1.5px solid #2A1A22' };
  }
  map(v) {
    const s = this.state, big = (CFG.fs || 1) > 1, z = s.zoom ? BEDS[s.zoom] : null, ft = z ? Math.min(350 / z.w, 85) : (big ? 31 : 33), sel = s.sel && s.p[s.sel];
    let ox = z ? 195 - (z.x + z.w / 2) * ft : (390 - 9.6 * ft) / 2, oy = z ? (big ? 150 : 122) - z.y * ft : big ? 144 : 114;
    if (sel) { const b = BEDS[sel.bed], hh = CFG.h - (big ? 520 : 320), mid = (72 + hh) / 2; oy = mid - (b.y + sel.at[1] + sel.at[3] / 2) * ft; if (oy > 114) oy = 114; if (sel.bed === 'fence' || sel.bed === 'root' || sel.bed === 'herb') oy = Math.min(oy, mid - (b.y + sel.at[1] + sel.at[3] / 2) * ft); }
    v.beds = Object.keys(BEDS).map((k) => { const b = BEDS[k], x = ox + b.x * ft, y = oy + b.y * ft; return { name: b.name, zoom: this.f('zoom', k), frame: 'position: absolute; left: ' + (x - 4) + 'px; top: ' + (y - 4) + 'px; width: ' + (b.w * ft + 8) + 'px; height: ' + (b.h * ft + 8) + 'px; border-radius: 5px; background: #8B5A2B; box-shadow: 0 3px 0 #6A4320', soil: 'position: absolute; left: ' + x + 'px; top: ' + y + 'px; width: ' + b.w * ft + 'px; height: ' + b.h * ft + 'px; background: #E7D7BF; border-radius: 2px', tag: 'position: absolute; left: ' + (x - 2) + 'px; top: ' + (y - (big ? 40 : 28)) + 'px; height: ' + (big ? 36 : 24) + 'px; border: 0; background: none; padding: 0; display: flex; align-items: center; gap: 5px; font-size: ' + (big ? 26 : 14) + 'px; font-weight: 600; color: #2A1A22; white-space: nowrap; max-width: ' + (b.w * ft + 10) + 'px; overflow: hidden' }; });
    v.spots = Object.keys(s.p).filter((k) => !s.p[k].out).map((k) => { const p = s.p[k], b = BEDS[p.bed]; return Object.assign(this.art(p, ox + (b.x + p.at[0]) * ft, oy + (b.y + p.at[1]) * ft, p.at[2] * ft, p.at[3] * ft, { ft: ft }), { aria: this.name(p) + ', ' + this.bed(p) + (p.planned ? ', planned' : p.start ? ', ' + T.a11y : ''), pick: this.f('sel', k) }); });
    v.ring = { on: !!sel, hs: [] };
    if (sel) { const b = BEDS[sel.bed], x = ox + (b.x + sel.at[0]) * ft, y = oy + (b.y + sel.at[1]) * ft, w = sel.at[2] * ft, h = sel.at[3] * ft, pill = (cx, cy, pw, ph) => ({ s: 'position: absolute; left: ' + (cx - pw / 2) + 'px; top: ' + (cy - ph / 2) + 'px; width: ' + pw + 'px; height: ' + ph + 'px; box-sizing: border-box; border-radius: 9px; background: #FFFFFF; border: 2px solid #2A1A22' }); v.ring = { on: true, s: 'position: absolute; pointer-events: none; left: ' + (x - 1) + 'px; top: ' + (y - 1) + 'px; width: ' + (w + 2) + 'px; height: ' + (h + 2) + 'px; box-sizing: border-box; border: 3px solid #2A1A22; border-radius: 4px', hs: [pill(x + w / 2, y, 22, 9), pill(x + w / 2, y + h, 22, 9), pill(x, y + h / 2, 9, 22), pill(x + w, y + h / 2, 9, 22)] }; }
    if (sel) { const b = BEDS[sel.bed]; this.spot = [ox + (b.x + sel.at[0] + sel.at[2] / 2) * ft, oy + (b.y + sel.at[1] + sel.at[3] / 2) * ft]; }
    v.zoomed = !!z && !sel; v.fit = this.f('zoom', null);
  }
  cal(m, sel, min, max, pick, nav) {
    const y = Math.floor(m / 12), mo = m % 12, first = D(y + '-' + String(mo + 1).padStart(2, '0') + '-01'), n = new Date(Date.UTC(y, mo + 1, 0)).getUTCDate(), lead = J(first).getUTCDay(), cells = [];
    for (let i = 0; i < Math.ceil((lead + n) / 7) * 7; i++) { const d = first + i - lead, inM = i >= lead && i < lead + n, on = d === sel, off = d < min || d > max; cells.push({ has: inM, n: inM ? J(d).getUTCDate() : '', off: off, label: full(d), pick: off ? undefined : pick(d), s: 'width: 44px; height: 44px; border: 0; border-radius: 999px; padding: 0; font-size: calc(16px * var(--fsc)); font-weight: ' + (on ? 700 : 400) + '; background: ' + (on ? '#6B2D4A' : 'none') + '; color: ' + (on ? '#FFFFFF' : off ? '#9A8B93' : '#2A1A22') + (d === TODAY && !on ? '; box-shadow: inset 0 0 0 2px #F6A623' : '') }); }
    return { title: ML[mo] + ' ' + y, cells: cells, heads: (CFG.fs > 1 ? ['Su', 'Mo', 'Tu', 'We', 'Th', 'Fr', 'Sa'] : WD).map((h) => ({ h: h })), prev: nav(-1), next: nav(1) };
  }
  rows(pid, limit) { const p = this.state.p[pid], l = (p.log || []).map((h, i) => ({ date: full(h.d), text: h.text, hasText: !!h.text, go: this.f('edit', pid, i) })).reverse(); return limit ? l.slice(0, limit) : l; }
  span(p) { const e = p.out || TODAY, n = e - p.start; return { dates: p.start === e ? long(e) : yr(p.start) === yr(e) ? md(p.start) + ' – ' + long(e) : long(p.start) + ' – ' + long(e), length: n < 1 ? '' : n < 14 ? pl('days', n) : pl('weeks', Math.round(n / 7)) }; }
  renderVals() {
    const s = this.state, fs = CFG.fs || 1, big = fs > 1, v = {}, tabH = big ? 104 : 80;
    v.root = 'width: ' + CFG.w + 'px; height: ' + CFG.h + 'px; position: relative; overflow: hidden; background: #FFFFFF; font-family: Gabarito, system-ui, sans-serif; color: #2A1A22; --fs: ' + fs + '; --fsc: ' + Math.min(fs, 1.6);
    v.isGarden = s.screen === 'garden'; v.isHist = s.screen === 'history' && !s.hist; v.isTodo = s.screen === 'todo'; v.isMarks = s.screen === 'marks'; v.hasTabs = !v.isMarks && !s.hist && !s.sel;
    v.beds = []; v.spots = []; v.ring = { hs: [] }; if (v.isGarden) this.map(v);
    const live = Object.keys(s.p).filter((k) => !s.p[k].out);
    v.summary = '5 beds · ' + live.filter((k) => !s.p[k].planned).length + ' planted · ' + live.filter((k) => s.p[k].planned).length + ' planned';
    v.tabs = [['seeds', 'Seeds'], ['garden', 'Garden'], ['todo', 'To do'], ['history', 'History']].map((x) => ({ label: x[1], href: '#tab-' + x[0], go: x[0] === 'seeds' ? undefined : this.f('go', x[0]), pill: 'display: flex; align-items: center; justify-content: center; width: 56px; height: 32px; border-radius: 999px; background: ' + (s.screen === x[0] ? '#FCE0E6' : 'transparent'), lab: 'font-size: ' + (big ? 20 : 12) + 'px; font-weight: ' + (s.screen === x[0] ? 700 : 500) }));
    v.tabBar = 'position: absolute; left: 0; right: 0; bottom: 0; height: ' + tabH + 'px; background: #FFFFFF; border-top: 1px solid #F4EAE6; display: flex; z-index: 5';
    v.barStyle = 'position: absolute; left: 12px; right: 12px; bottom: ' + (tabH + 10) + 'px; display: flex; align-items: center; gap: 12px; padding: 10px 14px; border: 0; border-radius: 18px; background: #FFFFFF; box-shadow: 0 2px 12px rgba(42,26,34,.16); text-align: left; color: #2A1A22; z-index: 4';
    v.fitStyle = 'position: absolute; right: 12px; bottom: ' + (tabH + (big ? 130 : 86)) + 'px; width: 48px; height: 48px; border: 0; border-radius: 14px; background: #FFFFFF; box-shadow: 0 1px 6px rgba(42,26,34,.2); display: flex; align-items: center; justify-content: center; z-index: 4';
    v.toTodo = this.f('go', 'todo'); v.barIcon = this.icon(PLANTS.bea, 40); v.hasBar = v.isGarden && !s.sel;
    v.page = 'position: absolute; inset: 0 0 ' + tabH + 'px 0; overflow-y: auto; background: #FFFFFF';
    // Tray
    const q = s.sel ? s.p[s.sel] : null; v.hasTray = !!q; v.tr = {};
    if (q) {
      const near = this.near(q), n = q.next, last = q.log && q.log.length ? q.log[q.log.length - 1].d : 0, isH = n && n[0] === 'Harvest', soon = n && n[1] && n[1] <= TODAY + 7, act = n && soon && !isH;
      v.tr = { crop: q.crop + ' · ' + q.variety, picking: !!q.start, line: q.planned ? (q.sown ? 'Planned to sow ' : 'Planned for ') + short(q.date) : q.start ? t('since', { date: short(q.start) }) : (q.sown ? 'Sown ' : 'Planted ') + short(q.date) + ' · ' + rel(q.date).toLowerCase(), hasLast: !!last, dot: !big, last: last ? t('last', { when: rel(last).toLowerCase() }) : '', size: q.at[2] + ' × ' + q.at[3] + ' ft',
        hasNext: !!(n && n[1]), next: n ? 'Next: ' + n[0] + ', ' + full(n[1]) : '', canDo: !!act, doLabel: n && n[0] === 'Plant' ? 'Planted' : 'Done', doIt: this.f(n && n[0] === 'Plant' ? 'plant' : 'done', s.sel),
        main: near, quiet: !near && !q.planned, log: this.f('log', s.sel), details: this.f('details', s.sel), end: q.planned ? 'Cancel plan' : 'Clear', endGo: q.planned ? undefined : this.f('clear', s.sel), close: this.f('sel', null) };
    }
    // Details
    const p = s.details ? s.p[s.details] : null; v.hasDetails = !!p; v.closeDetails = this.f('closeDetails'); v.p = { tags: [], rows: [], rem: [] };
    if (p) {
      const id = s.details, tag = (text, bg, c, basket) => ({ text: text, basket: !!basket, s: 'display: inline-flex; align-items: center; gap: 6px; border-radius: 999px; padding: 4px 12px; font-size: calc(14px * var(--fs)); line-height: 1.4; font-weight: 600; white-space: nowrap; background: ' + bg + '; color: ' + c }), n = (p.log || []).length, few = n > 3 && !s.all;
      v.p = { crop: p.crop, variety: p.variety, icon: this.icon(p, 64, 14), tags: [p.start ? tag(t('since', { date: short(p.start) }), '#EAF3D9', '#3D5A12', true) : tag('Growing', '#EAF3D9', '#3D5A12'), tag((p.sown ? 'Sown ' : 'Planted ') + long(p.date), '#FCE0E6', '#8A1F3C'), tag(rel(p.date), '#FCE0E6', '#8A1F3C')].concat(p.count ? [tag(pl('plants', p.count), '#F4EAE6', '#2A1A22')] : []),
        where: this.bed(p) + (p.packet ? ' · From your ' + p.packet + ' packet' : ''), hasLog: this.near(p), log: this.f('log', id), rows: this.rows(id, few ? 3 : 0), more: few, moreLabel: t('all', { n: n }), showAll: this.f('all'),
        hasLast: s.fresh === id && !!p.took, last: p.took ? t('lasttime', { days: p.took[0], length: pl('weeks', p.took[1]) }) : '', rem: p.next ? [{ title: p.next[0], when: !p.next[1] ? 'No date yet' : p.next[0] === 'Harvest' ? 'Around ' + short(p.next[1]) : full(p.next[1]) }] : [], clear: this.f('clear', id) };
    }
    // Log and edit
    const f = s.sheet; v.isLog = !!f && f.k === 'log'; v.isClear = !!f && f.k === 'clear'; v.closeSheet = this.f('closeSheet'); v.e = { sw: {} }; v.isPick = false; v.k = { cells: [], heads: [] }; v.c = { icon: {} };
    if (v.isLog) {
      const x = s.p[f.pid], set = (o) => CFG.live ? () => this.setState(this.act('set', typeof o === 'function' ? o() : o)) : undefined, latest = Math.max.apply(null, [0].concat((x.log || []).map((h) => h.d)));
      const canClear = !f.edit && !x.out && f.d >= latest, end = canClear && f.clear;
      v.e = { title: t(f.edit ? 'edittitle' : 'title'), sub: this.name(x) + ' · ' + this.bed(x), day: long(f.d), hint: rel(f.d), openPick: this.f('pick'),
        text: f.text, type: CFG.live ? (ev) => this.setState(this.act('set', { text: ev.target.value })) : undefined, canClear: canClear, flip: set({ clear: !f.clear }), on: end, track: 'flex: none; position: relative; width: 52px; height: 32px; border: 0; border-radius: 999px; padding: 0; background: ' + (end ? '#6B2D4A' : '#8A7880'), knob: 'position: absolute; top: 4px; ' + (end ? 'right' : 'left') + ': 4px; width: 24px; height: 24px; border-radius: 999px; background: #FFFFFF',
        note: t('clearnote', { crop: x.crop.toLowerCase() }), save: this.f('save'), saveLabel: t(end ? 'saveclear' : 'save'), saveStyle: 'width: 100%; min-height: calc(52px * var(--fsc)); border: 0; border-radius: 999px; font-size: calc(17px * var(--fs)); font-weight: 600; color: #FFFFFF; background: ' + (end ? '#D63A22' : '#6B2D4A'), edit: !!f.edit, ask: this.f('askDelete'),
        // The switch's note must be in view once it's on.
        view: (el) => { if (el && end) el.scrollTop = el.scrollHeight; } };
    }
    if (v.isLog && f.pick) { const x = s.p[f.pid], q = f.pick, put = (o) => CFG.live ? () => this.setState(this.act('set', { pick: Object.assign({}, q, o) })) : undefined; v.isPick = true; v.k = Object.assign(this.cal(q.m, q.d, x.date, x.out || TODAY, (d) => put({ d: d }), (n) => put({ m: q.m + n })), { day: long(q.d), ok: this.f('pickOk'), no: this.f('set', { pick: null }) }); }
    v.hasDlg = !!s.dlg; v.d = {};
    if (s.dlg) { const x = s.p[f.pid], only = x.log.length === 1 && !x.by && !x.out; v.d = { title: t('deltitle'), body: only ? t('delonly', { name: this.name(x) }) : t('delbody', { date: full(f.d) }), keep: this.f('keep'), del: this.f('delete') }; }
    if (v.isClear) { const x = s.p[f.pid]; v.c = { icon: this.icon(x, 40), body: t((x.log || []).length ? 'clearbodylog' : 'clearbody', { crop: x.crop.toLowerCase() }), date: long(TODAY), hint: 'Today · ' + (TODAY - x.date) + ' days in the ground', go: this.f('doClear') }; }
    // To do
    v.todo = [['Today', ['bea']], ['Earlier', ['gar']], ['This week', ['sun']], ['August', ['che', 'kal', 'car']]].map((g) => ({ title: g[0], rows: g[1].filter((k) => s.p[k].next && !s.p[k].out && (k !== 'bea' || s.p[k].planned)).map((k) => { const x = s.p[k], n = x.next, open = s.row === k; return { dow: wd(n[1]), date: md(n[1]), title: n[0], sub: (n[0] === 'Harvest' ? 'May be ready · ' : '') + this.name(x) + ' · ' + this.bed(x), icon: this.icon(x, 38), toggle: this.f('row', k), open: open, wrap: open ? 'background: #FFF7F3; border-radius: 18px; margin: 4px -12px; padding: 0 12px 12px' : 'border-bottom: 1px solid #F4EAE6', act: n[0] === 'Harvest' ? 'Start harvest' : n[0] === 'Plant' ? 'Planted' : 'Done', go: this.f(n[0] === 'Harvest' ? 'start' : n[0] === 'Plant' ? 'plant' : 'done', k) }; }) })).filter((g) => g.rows.length);
    // History
    const hk = Object.keys(s.p).filter((k) => !s.p[k].planned).sort((a, b) => s.p[b].date - s.p[a].date), hrow = (k) => { const x = s.p[k], n = (x.out || TODAY) - x.date; return { crop: x.crop, variety: x.variety, icon: this.icon(x, 38), meta: this.bed(x) + ' · ' + (x.out ? md(x.date) + ' – ' + (yr(x.out) !== yr(x.date) ? long(x.out) : md(x.out)) : 'Since ' + md(x.date)) + ' · ' + n + ' days', notes: x.notes || 'No notes yet', nc: 'font-size: calc(14px * var(--fs)); line-height: 1.4; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; color: ' + (x.notes ? '#2A1A22' : '#5E4D56'), tag: !x.out, picking: !!x.start, tagText: x.start ? t('harvesting') : 'Growing', go: this.f('hist', k) }; };
    v.now = hk.filter((k) => yr(s.p[k].date) === YR).map(hrow); v.then = hk.filter((k) => yr(s.p[k].date) < YR).map(hrow);
    const e = s.hist ? s.p[s.hist] : null; v.hasEntry = !!e; v.back = this.f('hist', null); v.h = { facts: [], rows: [], icon: {} };
    if (e) {
      const sp = e.start ? this.span(e) : null, fact = (l, x, u) => ({ l: l, x: x, u: u || '', has: !!u });
      v.h = { crop: e.crop, variety: e.variety, icon: this.icon(e, 72, 16), facts: [fact('Bed', this.bed(e))].concat(e.count ? [fact('Plants', pl('plants', e.count))] : [], [fact(e.sown ? 'Sown' : 'Planted', long(e.date))], sp ? [e.out ? fact(t('harvested'), sp.dates, sp.length) : fact(t('harvesting'), 'Since ' + long(e.start), sp.length)] : [], [fact('Came out', e.out ? long(e.out) : 'Still growing'), fact(e.out ? 'Grew for' : 'Growing for', (e.out || TODAY) - e.date + ' days')]), canPut: this.open(e), put: this.f('restore', s.hist), notes: e.notes || T.notes_hint, nc: 'font-size: calc(' + (e.notes ? 16 : 14) + 'px * var(--fs)); line-height: 1.45; color: ' + (e.notes ? '#2A1A22' : '#5E4D56'), nl: e.notes ? 'Edit notes' : 'Add notes', hasRows: !!(e.log && e.log.length), rows: this.rows(s.hist) };
    }
    // Marks compared
    v.marks = []; v.mk = v.isMarks;
    if (v.isMarks) v.marks = [['basket', 'A. Basket', 'Recommended. Says harvest without a key. Sits at the end of the label line, so it stays clear of the plants wherever a label fits.'], ['outline', 'B. Green outline', 'Easy to see zoomed out, but she has to learn what it means, and it competes with the black outline of a selected planting.'], ['dot', 'C. Gold dot', 'Quiet, but reads as a notification waiting for her, or as one more plant.']].map((m) => { const g = (k, w, h, ft) => { const x = this.art(PLANTS[k], -1, -1, w * ft, h * ft, { ft: ft, mark: m[0] }); return Object.assign(x, { wrap: 'position: relative; flex: none; overflow: hidden; width: ' + (w * ft - 2) + 'px; height: ' + (h * ft - 2) + 'px' }); }; return { name: m[1], why: m[2], small: [g('sun', 2, 2, 33), g('che', 2, 2, 33), g('let', 4, 1.5, 33)], tiny: [g('sun', 1, 1, 33), g('bas', 1, 2, 33), g('let', 1, 1, 33)], large: [g('sun', 2, 2, 85)] }; });
    const o = s.toast; v.hasToast = !!o; v.toast = { text: o ? o.text : '', undo: !!(o && o.snap), go: this.f('undo') };
    v.toastWrap = 'position: absolute; left: 12px; right: 12px; z-index: 60; bottom: ' + (s.details || s.hist ? 16 : v.hasTabs ? tabH + 10 : 16) + 'px'; v.toastTray = v.hasToast && v.hasTray; v.toastBase = v.hasToast && !v.hasTray;
    // Celebration layer: crops, then the message above them so Undo always works. A tap anywhere skips it.
    const x = s.fx; v.hasFx = !!x; v.fx = { items: [] }; v.isCard = false; v.isCount = false; v.cd = {};
    v.trayRef = (el) => { if (el && el.lastElementChild) this.trayH = el.lastElementChild.offsetHeight; };
    if (x) {
      const held = this.held, px = s.p[x.pid], up = !x.low;
      v.fx = { skip: x.stay ? undefined : this.f('fxEnd'), ref: (el) => { this.box = el; }, layer: 'position: absolute; left: 0; right: 0; top: 0; height: ' + (x.clip || CFG.h) + 'px; overflow: hidden; z-index: ' + (up ? 55 : 9) + (x.scrim ? '; background: rgba(42,26,34,.45)' : ''),
        items: x.items.map((m) => { const a = m.at(held ? x.peak : 0); return { cut: '#cut-' + m.crop, ic: '#ic-' + m.crop, s: 'position: absolute; left: 0; top: 0; overflow: visible; width: ' + m.size + 'px; height: ' + m.size + 'px; transform-origin: 50% 50%; pointer-events: none; will-change: transform; transform: ' + place(a, m.size) + '; opacity: ' + a[4] }; }) };
      v.isCard = x.kind === 'card'; v.isCount = x.kind === 'season';
      v.count = pl('season', x.n);
      v.countStyle = 'position: absolute; z-index: 56; left: 131px; width: 128px; top: 382px; height: 84px; display: flex; align-items: center; justify-content: center; pointer-events: none; text-align: center; font-size: calc(19px * min(var(--fs), 1.35)); font-weight: 600; line-height: 1.15; color: #2A1A22; ' + (held ? '' : 'animation: hfade 2.77s both');
      v.cd = { title: t('card_title', { v: px.variety }), days: pl(px.sown ? 'card_sown' : 'card_days', x.days), last: px.took ? pl('card_last', px.took[0]) : '', hasLast: !!px.took, close: this.f('fxEnd'), top: 'height: ' + (big ? 210 : 240) + 'px; background: ' + WASH[px.crop], box: 'position: absolute; left: 24px; right: 24px; top: ' + (big ? 120 : 180) + 'px; border-radius: 26px; overflow: hidden; background: #FFFFFF; z-index: 54; ' + (held ? '' : 'animation: hrise .32s cubic-bezier(.2,.8,.3,1) both') };
      if (up && v.hasTray) { v.toastTray = false; v.toastBase = v.hasToast && !x.stay; v.toastWrap = 'position: absolute; left: 8px; right: 8px; z-index: 60; bottom: ' + (big && x.scrim ? 16 : 16 + (this.trayH || (big ? 372 : 214))) + 'px'; }
    }
    v.counter = CFG.rule === 'cycle' ? ((n) => { const q = this.phase(n); return 'Harvest ' + n + ': ' + (q.kind === 'pop' ? 'pop ' + q.n : 'basket ' + q.n + ' of 10'); })(this.at || CFG.step) : CFG.step ? 'Harvest ' + (this.at || CFG.step) + ' of ' + SEQ.length : ''; v.hasCounter = !!CFG.step;
    v.isHome = CFG.rule === 'home' && v.isGarden && !x; v.home = [];
    if (v.isHome) { const h = HOME(big), put = (crop, size, a) => ({ cut: '#cut-' + crop, ic: '#ic-' + crop, s: 'position: absolute; left: 0; top: 0; overflow: visible; width: ' + size + 'px; height: ' + size + 'px; transform: ' + place(a, size) }), b = [h.x, h.y, 1, 0, 1, 0]; v.home = [put('handle', h.S, b)].concat(homePile(this.season(s.p), h).map((m) => put(m.crop, m.size, m.a)), [put('front', h.S, b)]); }
    v.strip = (CFG.buttons || []).map((b) => ({ label: b[0], go: CFG.live ? () => { this.held = false; this.play(b[1], b[2]); } : undefined }));
    const sh = (z) => 'position: absolute; left: 0; right: 0; bottom: 0; z-index: ' + z + '; max-height: ' + (CFG.h - 40) + 'px; box-sizing: border-box; background: #FFFFFF; border-radius: 26px 26px 0 0; display: flex; flex-direction: column';
    v.sheetA = sh(20); v.sheetB = sh(30);
    return v;
  }
}
