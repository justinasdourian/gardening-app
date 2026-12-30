const S = __STR__;
const T = '2027-05-08', DAY = 864e5, D = (s) => new Date(s + 'T00:00:00Z'), plus = (s, n) => new Date(+D(s) + n * DAY).toISOString().slice(0, 10);
const MON = 'Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec'.split(' '), LONG = 'January February March April May June July August September October November December'.split(' '), DOW = 'Sun Mon Tue Wed Thu Fri Sat'.split(' ');
const short = (s) => MON[D(s).getUTCMonth()] + ' ' + D(s).getUTCDate() + (s.slice(0, 4) === T.slice(0, 4) ? '' : ', ' + s.slice(0, 4)), dayDate = (s) => DOW[D(s).getUTCDay()] + ', ' + short(s), full = (s) => MON[D(s).getUTCMonth()] + ' ' + D(s).getUTCDate() + ', ' + s.slice(0, 4);
const every = (n) => n % 7 ? 'every ' + n + ' days' : n === 7 ? 'every week' : 'every ' + n / 7 + ' weeks';
const fill = (t, o) => t.replace(/\{(\w+)\}/g, (_, k) => o[k]);
// Timing below is what Claude Haiku 5.5 answered in the accuracy test (medium effort, first run).
const CROPS = {
  tomato: { crop: 'Tomato', variety: 'Sungold', date: T, sown: false, n: 2, ic: 'sungold', wash: '#F8DCC2', bed: 'Tomato bed', s: { harvest: 57, fert: 21, every: 21 } },
  radish: { crop: 'Radish', variety: 'No variety', date: T, sown: true, ic: 'radish', wash: '#EBC2CC', bed: 'Salad bed', s: { harvest: 25, thin: 14 } },
  garlic: { crop: 'Garlic', variety: 'No variety', date: '2026-10-10', sown: true, ic: 'garlic', wash: '#EDE3CF', bed: 'Root bed', fertOn: true, s: { harvest: 260, fert: 140, every: 30 } },
  carrot: { crop: 'Carrot', variety: 'Nantes', date: '2027-04-24', sown: true, ic: 'carrot', wash: '#F8DCC2', bed: 'Root bed · From your Seed swap packet', packet: 70, s: { harvest: 65, thin: 21, fert: 30, every: 21 } },
  cucumber: { crop: 'Cucumber', variety: 'No variety', date: '2027-05-22', planned: true, sown: true, ic: 'cucumber', wash: '#E7D7BF', bed: 'Fence row', s: { harvest: 55, thin: 14, fert: 21, every: 14 } },
  gnome: { crop: 'Garden gnome', variety: 'No variety', date: T, sown: false, n: 1, ic: '', wash: '#F4EAE6', bed: 'Tomato bed', s: {} },
};
const ZONES = []; for (let n = 1; n <= 13; n++) ['a', 'b'].forEach((h, i) => { const lo = -60 + (n - 1) * 10 + i * 5; ZONES.push([n + h, (lo + ' to ' + (lo + 5) + '°F').replace(/-/g, '−')]); });
const range = (z) => (ZONES.find((x) => x[0] === z) || [])[1];
const BIG = { 13: 25, 14: 26, 15: 27, 16: 28, 17: 29, 22: 35, 26: 36, 28: 37, 30: 38 };
const usual = { thin: 21, fert: 28, every: 14 };
const START = { // each board is one of these moments
  start: {}, first: { ask: 1 }, zip: { ask: 1, zip: '37206' }, badzip: { ask: 1, zip: '00999' }, before: { view: 'details' }, loading: { view: 'details', zone: '7b', st: 'loading', hold: 1 },
  done: { view: 'details', zone: '7b', st: 'done', toast: 1 }, added: { view: 'details', zone: '7b', st: 'done', fert: 1 }, edit: { view: 'details', zone: '7b', st: 'done', edit: 'harvest' }, changed: { view: 'details', zone: '7b', st: 'done', edit: 'harvest', days: 65 },
  offline: { view: 'details', zone: '7b', st: 'offline' }, down: { view: 'details', zone: '7b', st: 'down' }, limit: { view: 'details', zone: '7b', st: 'limit' }, unknown: { view: 'details', zone: '7b', st: 'crop' },
  pick: { ask: 1, pick: 1 }, settings: { view: 'settings', zone: '7b' }, off: { view: 'settings', zone: '7b', on: false }, setzone: { view: 'settings', zone: '7b', zoneSheet: 1 },
};
class Component extends DCLogic {
  constructor(p) { super(p); this.state = this.begin(p); }
  begin(p) { const b = START[p.start || 'start'] || {}; return { view: b.view || (b.ask ? 'details' : 'tray'), sheet: b.ask ? 'first' : b.zoneSheet ? 'zone' : null, pick: !!b.pick, zip: b.zip || (b.zone ? '37206' : ''), was: b.zone ? { zip: '37206', zone: b.zone } : null, zone: b.zone || (b.zip === '37206' ? '7b' : null), st: b.st || 'none', toast: !!b.toast, fert: !!b.fert, edit: b.edit || null, days: b.days || null, own: {}, on: b.on !== false }; }
  componentWillUnmount() { clearTimeout(this.t); }
  request() { clearTimeout(this.t); const c = this.props.connection || 'Working'; this.setState({ view: 'details', sheet: null, st: 'loading' });
    const end = { Offline: 'offline', 'Service down': 'down', 'Daily limit': 'limit' }[c] || 'done';
    this.t = setTimeout(() => { this.setState({ st: end, toast: end === 'done' }); this.t = setTimeout(() => this.setState({ toast: false }), 6000); }, c === 'Offline' ? 300 : c === 'Slow' ? 4500 : 1800); }
  renderVals() {
    const s = this.state, set = (o) => () => this.setState(o), big = +(this.props.text || 1) >= 2, H = +(this.props.tall || 844), P = CROPS[this.props.crop || 'tomato'], done = s.st === 'done', a = P.s, v = {};
    const w = P.sown ? 'sowing' : 'planting', fs = {}; Object.keys(BIG).forEach((n) => { fs['--f' + n] = (big ? BIG[n] : n) + 'px'; });
    v.root = { ...fs, position: 'relative', width: '390px', height: H + 'px', overflow: 'hidden', background: '#FFFFFF', color: '#2A1A22', fontFamily: 'Gabarito, system-ui, sans-serif' };
    v.sheetPos = 'top: ' + (H > 1000 ? 40 : 76) + 'px';
    const ft = 160; v.bedFrame = { position: 'absolute', left: '31px', top: (big ? 150 : 124) + 'px', width: '328px', height: '648px', borderRadius: '5px', background: '#8B5A2B', boxShadow: '0 3px 0 #6A4320' };
    v.bedTag = { position: 'absolute', left: '36px', top: big ? '112px' : '98px', fontSize: 'var(--f15)', fontWeight: 600 };
    v.spots = [['Tomato', 'Sungold', 'sungold', '#F8DCC2'], ['Tomato', 'Brandywine', 'brandywine', '#F3D9E3'], ['Basil', 'Genovese', 'basil', '#D3E6C6'], ['Pepper', '', 'pepper', '#DDEBC9'], ['Lettuce', '', 'lettuce', '#F6CFC4'], ['Tomato', 'Cherokee Purple', 'cherokee', '#DCCFE0'], ['', '', '', '#E7D7BF'], ['', '', '', '#E7D7BF']].map(([crop, variety, ic, wash], i) => ({ crop, variety, name: crop ? variety + ' ' + crop : 'Open ground', href: '#ic-' + (ic || 'none'), go: i ? undefined : set({ view: 'tray' }), s: { position: 'absolute', left: 35 + (i % 2) * ft + 'px', top: (big ? 154 : 128) + (i >> 1) * ft + 'px', width: ft + 'px', height: ft + 'px', boxSizing: 'border-box', background: wash, padding: '6px 8px', display: ic ? 'flex' : 'block', visibility: 'visible', flexDirection: 'column', textAlign: 'left', color: '#2A1A22', border: i ? '1px solid rgba(139,90,43,.18)' : '3px solid #2A1A22' } })).map((q) => ({ ...q, s: q.crop ? q.s : { ...q.s, opacity: 1, border: 0, fontSize: 0, color: 'transparent' } }));
    const chip = (t, k) => ({ t, s: { borderRadius: '999px', padding: '5px 12px', fontSize: 'var(--f14)', fontWeight: 600, whiteSpace: 'nowrap', ...{ grow: { background: '#EAF3D9', color: '#3D5A12' }, date: { background: '#FCE0E6', color: '#8A1F3C' }, count: { background: '#F4EAE6', color: '#2A1A22' }, plan: { border: '1.5px dashed #6B2D4A', color: '#6B2D4A' } }[k] } });
    const ago = Math.round((D(T) - D(P.date)) / DAY), rel = ago === 0 ? 'Today' : ago > 0 ? ago + ' days ago' : 'In ' + -ago + ' days';
    v.p = { crop: P.crop, variety: P.variety, traytitle: P.crop + ' · ' + P.variety, trayline: 'Planted today · 2 plants', where: P.bed, href: '#ic-' + (P.ic || 'letter'), end: P.planned ? 'Cancel plan' : 'Clear planting', iconbox: { flex: 'none', width: '72px', height: '72px', borderRadius: '16px', background: P.wash, display: 'flex', alignItems: 'center', justifyContent: 'center' },
      tags: P.planned ? [chip('Planned for ' + full(P.date), 'plan'), chip(rel, 'plan')] : [chip('Growing', 'grow'), chip((P.sown ? 'Sown ' : 'Planted ') + full(P.date), 'date'), chip(rel, 'date')].concat(P.n ? [chip(P.n + (P.n > 1 ? ' plants' : ' plant'), 'count')] : []) };
    // Rows. A repeat whose first day has passed counts on to its next round.
    const own = s.own, roll = (n, e) => { let d = plus(P.date, n); while (e && d < T) d = plus(d, e); return d; };
    const when = (k, n, e) => P.planned ? n + ' days after ' + w : k === 'harvest' ? 'Around ' + short(plus(P.date, n)) : dayDate(roll(n, e));
    const R = [], open = (k) => () => this.setState({ edit: k, days: null, toast: false }), N = {};
    if (P.planned) R.push({ title: 'Plant', when: dayDate(P.date), go: () => {}, o: 0 });
    N.harvest = own.harvest || P.packet || (done ? a.harvest : null); R.push({ title: 'Harvest', when: N.harvest ? when('harvest', N.harvest) : 'No date yet', go: open('harvest'), o: N.harvest || 999 });
    if (P.sown && !(done && !a.thin)) { N.thin = own.thin || (done ? a.thin : usual.thin); if (ago < N.thin + 8) R.push({ title: 'Thin', when: when('thin', N.thin), go: open('thin'), o: N.thin }); }
    if (P.fertOn || s.fert) { N.fert = own.fert || (done && a.fert ? a.fert : usual.fert); const e = done && a.fert ? a.every : usual.every; R.push({ title: 'Fertilize', when: when('fert', N.fert, e), go: open('fert'), o: Math.round((D(roll(N.fert, e)) - D(P.date)) / DAY) }); }
    v.rows = R.sort((x, y) => x.o - y.o);
    v.hasOffer = done && !!a.fert && !P.fertOn && !s.fert; v.offerText = done && a.fert ? when('fert', a.fert, a.every) + ', then ' + every(a.every) : '';
    v.addFert = set({ fert: true, toast: false });
    const E = { offline: S.err_offline, down: S.err_down, limit: S.err_limit, crop: fill(S.err_crop, { crop: P.crop }) }[s.st];
    v.hasErr = !!E; v.err = E || ''; v.isLoading = s.st === 'loading'; v.canAsk = s.on && ['none', 'offline', 'down'].includes(s.st);
    v.isTray = s.view === 'tray'; v.isDetails = s.view === 'details'; v.isSettings = s.view === 'settings';
    v.trayAsk = !done && s.on; v.trayNext = done; v.trayNextText = done ? (s.fert ? 'Next: Fertilize, ' + when('fert', a.fert, a.every) : 'Next: Harvest, ' + dayDate(plus(P.date, N.harvest))) : '';
    v.toast = s.toast; v.undo = set({ st: 'none', toast: false, own: {}, fert: false });
    v.toTray = set({ view: 'tray', toast: false }); v.toDetails = set({ view: 'details' }); v.toSettings = set({ view: 'settings' });
    v.ask = () => s.zone ? this.request() : this.setState({ view: 'details', sheet: 'first' });
    // Edit a reminder
    v.isEdit = !!s.edit; v.closeEdit = () => { const o = { ...own }; if (s.days && s.days !== N[s.edit]) o[s.edit] = s.days; this.setState({ edit: null, own: o, days: null }); };
    const k = s.edit || 'harvest', n = s.days || N[k] || 60, sug = a[k], due = plus(P.date, n), y = +due.slice(0, 4), m = +due.slice(5, 7) - 1, lead = new Date(Date.UTC(y, m, 1)).getUTCDay(), len = new Date(Date.UTC(y, m + 1, 0)).getUTCDate();
    const cell = { minHeight: big ? '44px' : '38px', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: big ? '22px' : '15px' };
    v.e = { title: { harvest: 'Harvest', thin: 'Thin', fert: 'Fertilize' }[k], sub: (P.variety === 'No variety' ? '' : P.variety + ' ') + P.crop + ' · ' + P.bed.split(' · ')[0], when: P.planned ? n + ' days after ' + w : (k === 'harvest' ? 'Around ' : '') + dayDate(due), source: P.packet && k === 'harvest' ? 'From your packet' : fill(S.source, { zone: s.zone }), same: done && n === sug, diff: done && n !== sug && !(P.packet && k === 'harvest'), back: set({ days: sug }), label: k === 'harvest' ? 'Days to maturity' : 'Days after ' + w, days: n, less: set({ days: Math.max(1, n - 1) }), more: set({ days: n + 1 }), month: LONG[m] + ' ' + y, isHarvest: k === 'harvest',
      cells: DOW.map((d) => ({ n: d, s: { ...cell, fontSize: big ? '18px' : '13px', color: '#5E4D56' } })).concat(Array.from({ length: lead }, () => ({ n: '', s: cell })), Array.from({ length: len }, (_, i) => { const iso = plus(due, i + 1 - +due.slice(8)), on = iso === due; return { n: i + 1, s: { ...cell, width: big ? '44px' : '38px', justifySelf: 'center', borderRadius: '999px', background: on ? '#6B2D4A' : 'transparent', color: on ? '#FFFFFF' : iso < T ? '#75656E' : '#2A1A22', boxSizing: 'border-box', border: iso === T && !on ? '2px solid #F6A623' : 0 } }; })) };
    // Zone
    const first = s.sheet === 'first', bad = s.zip.length === 5 && !s.zone, type = (ev) => { const z = ev.target.value.replace(/\D/g, '').slice(0, 5); this.setState({ zip: z, zone: z.length === 5 ? (z.startsWith('00') ? null : '7b') : null }); };
    v.isZone = first || s.sheet === 'zone'; v.closeZone = set({ sheet: null, ...(s.was || { zip: '', zone: null }) });
    v.z = { title: first ? S.zone_title : S.set_zone, body: S.zone_body, first, zip: s.zip, type, bad, hint: !bad && !s.zone, none: !s.zone, found: !!s.zone, name: fill(S.zone, { zone: s.zone }), low: fill(S.zone_low, { range: range(s.zone) }), btnText: first ? S.get : S.save, done: first ? () => { this.setState({ was: { zip: s.zip, zone: s.zone } }); this.request(); } : set({ sheet: null, was: { zip: s.zip, zone: s.zone } }),
      field: { display: 'block', width: '100%', boxSizing: 'border-box', border: bad ? '2px solid #D63A22' : '2px solid transparent', borderRadius: '14px', background: '#F4EAE6', padding: '13px 14px', fontFamily: 'inherit', fontSize: 'var(--f16)', color: '#2A1A22' },
      btn: { width: '100%', minHeight: '52px', border: 0, borderRadius: '999px', background: s.zone ? '#6B2D4A' : '#E4DADF', color: s.zone ? '#FFFFFF' : '#75656E', fontSize: 'var(--f17)', fontWeight: 600, whiteSpace: 'nowrap' } };
    v.isPick = s.pick; v.openPick = set({ pick: true }); v.closePick = set({ pick: false }); v.pickRef = (el) => { if (el && !el.dataset.s) { el.dataset.s = 1; const r = el.children[ZONES.findIndex((x) => x[0] === (s.zone || '7a'))]; if (r) el.scrollTop = r.offsetTop - el.offsetTop - r.offsetHeight * 2; } };
    v.zones = ZONES.map(([z, r]) => ({ z, r, on: z === s.zone, go: set({ zone: z, pick: false, zip: '' }), s: { width: '100%', minHeight: '52px', border: 0, background: z === s.zone ? '#FCE0E6' : '#FFFFFF', padding: '6px 24px', display: 'flex', alignItems: 'center', gap: '14px', textAlign: 'left', color: '#2A1A22' }, dot: { flex: 'none', width: '20px', height: '20px', boxSizing: 'border-box', borderRadius: '999px', border: z === s.zone ? '6px solid #6B2D4A' : '2px solid #5E4D56' } }));
    // Settings
    const tr = (on) => ({ flex: 'none', position: 'relative', width: '52px', height: '32px', boxSizing: 'border-box', borderRadius: '999px', background: on ? '#6B2D4A' : '#F4EAE6', border: on ? 0 : '2px solid #8A7880' }), kn = (on) => ({ position: 'absolute', top: on ? '4px' : '6px', left: on ? '24px' : '6px', width: on ? '24px' : '16px', height: on ? '24px' : '16px', borderRadius: '999px', background: on ? '#FFFFFF' : '#8A7880' });
    v.sOn = s.on; v.flip = set({ on: !s.on }); v.track = tr(s.on); v.knob = kn(s.on); v.trackOn = tr(true); v.knobOn = kn(true);
    v.zoneLine = s.zone ? fill(s.zip ? S.set_zone_zip : S.zone, { zone: s.zone, zip: s.zip }) : S.set_zone_none; v.openZone = set({ sheet: 'zone' }); v.scroller = () => {};
    return v;
  }
}
