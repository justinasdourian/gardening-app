// Sample gardens. at = [left, top, width, height] in feet inside the bed. d = days in the ground.
const P = (crop, variety, ic, at, day, o) => ({ crop, variety, ic, at, day, ...o });
const HOME = { id: 'home', name: 'My garden', zone: '7b', beds: [
  { name: 'Tomato bed', x: 0, y: 0, w: 4, h: 8, p: [P('Tomato', 'Cherokee Purple', 'cherokee', [0, 0, 2, 2], 'May 9', { d: 72, k: 'Harvest', on: 21 }), P('Tomato', 'Brandywine', 'brandywine', [2, 0, 2, 2], 'May 9', { d: 72, k: 'Fertilize', on: 23, grp: 'f' }), P('Tomato', 'Black Krim', 'krim', [0, 2, 2, 2], 'May 9', { d: 72, k: 'Fertilize', on: 23, grp: 'f' }), P('Pepper', 'Shishito', 'shishito', [2, 2, 2, 2], 'May 16', { d: 65 }), P('Basil', 'Genovese', 'basil', [0, 4, 4, 1], 'May 16', { d: 65, sown: 1 }), P('Zucchini', 'Black Beauty', 'zucchini', [0, 5, 4, 3], 'May 16', { d: 65, sown: 1 })] },
  { name: 'Salad bed', x: 5.6, y: 0, w: 4, h: 4, p: [P('Kale', 'Lacinato', 'kale', [0, 1.5, 2, 2.5], 'Jun 10', { d: 40 })] },
  { name: 'Root bed', x: 5.6, y: 5.2, w: 4, h: 6, p: [P('Carrot', 'Nantes', 'carrot', [0, 0, 4, 2], 'Jun 12', { d: 38, sown: 1 })] },
  { name: 'Herb box', x: 0, y: 9.2, w: 4, h: 2, p: [P('Basil', 'Thai', 'thai', [0, 0, 2, 2], 'May 22', { d: 59 })] },
  { name: 'Fence row', x: 0, y: 12.4, w: 9.6, h: 2, p: [P('Bean', 'Provider', 'bean', [0, 0, 4, 2], 'May 20', { d: 61, sown: 1 }), P('Pea', 'Sugar Snap', 'pea', [5, 0, 4.6, 2], 'Aug 10', { planned: 1 })] }] };
const PLOT = { id: 'plot', name: 'Community plot', zone: '7b', beds: [
  { name: 'Bed 1', x: 0, y: 0, w: 4, h: 10, p: [P('Corn', 'Painted Mountain', 'corn', [0, 0, 4, 4], 'May 24', { d: 57, sown: 1, k: 'Fertilize', on: 23 }), P('Potato', 'Yukon Gold', 'potato', [0, 4, 4, 4], 'Apr 18', { d: 93, k: 'Harvest', on: 26 }), P('Garlic', 'Music', 'garlic', [0, 8, 4, 2], 'Oct 16', { planned: 1 })] },
  { name: 'Bed 2', x: 5.4, y: 0, w: 4, h: 6, p: [P('Squash', 'Waltham', 'squash', [0, 0, 4, 4], 'May 29', { d: 52 }), P('Carrot', 'Danvers', 'carrot', [0, 4, 4, 2], 'Jun 26', { d: 24, sown: 1, k: 'Thin', on: 20 })] }] };
const STRAY = { id: 'stray', phone: 1, name: 'My garden 2', zone: '7b', beds: [{ name: 'Bed 1', x: 0, y: 0, w: 4, h: 4, p: [P('Lettuce', 'Buttercrunch', 'lettuce', [0, 0, 4, 2], 'Jul 13', { d: 7, sown: 1, k: 'Thin', on: 27 }), P('Radish', '', 'radish', [0, 2, 2, 2], 'Jul 13', { d: 7, sown: 1 })] }] };
const EMPTY = { id: 'plot', name: 'Community plot', zone: '7b', beds: [] };
const LONG = { ...PLOT, name: 'Grandma’s garden by the creek' };
const LAST = [{ crop: 'Tomato', variety: 'Sungold', ic: 'sungold', place: 'Tomato bed', g: 'My garden', span: 'May 12 – Oct 4', len: 145, notes: 'Best tomato of the summer. Stake it sooner.' }, { crop: 'Bean', variety: 'Provider', ic: 'bean', place: 'Fence row', g: 'My garden', span: 'Jun 1 – Aug 24', len: 84 }];
const GONE = [{ crop: 'Lettuce', variety: 'Buttercrunch', ic: { href: '#ic-lettuce', box: { flex: 'none', width: '48px', height: '48px', borderRadius: '12px', background: '#DCEBC5', display: 'flex', alignItems: 'center', justifyContent: 'center' } }, on: false, gid: 'balc', garden: 'Balcony', bed: 'Bed 1', meta: ' · Apr 2 – Jul 1 · 90 days', notes: 'No notes yet' }];
const SEEDS = [['Basil', 'basil', [['Genovese', '2027', 'Some'], ['Thai', '2026', 'Low']]], ['Bean', 'bean', [['Provider', '2027', 'Full']]], ['Carrot', 'carrot', [['Danvers', '2027', 'Full'], ['Nantes', '2026', 'Some']]], ['Corn', 'corn', [['Painted Mountain', '2027', 'Low']]]];
const NEW = { id: 'home', name: 'My garden', zone: '7b', beds: [] }, SUN = 'Sunday at 6:10 PM';
const st = (acct, o) => ({ g: [HOME], view: 'settings', scr: 'account', acct, ...o });
const START = { // each board is one of these moments
  first: { g: [NEW], scr: 'offer' }, chooser: { g: [NEW], scr: 'offer', sheet: 'google' }, noconn: { g: [NEW], scr: 'offer', err: 1 }, welcome: { g: [NEW], scr: 'welcome' },
  offer: { g: [HOME], scr: 'offer', home: 1 }, created: { g: [HOME], acct: 'saved', msg: 1 }, fromset: { g: [HOME], view: 'settings', scr: 'offer', home: 1, from: 'settings' },
  restore: { g: [NEW], scr: 'restore' }, back: { g: [HOME, PLOT], acct: 'saved', msg: 2 }, fail: { g: [NEW], scr: 'fail' }, newer: { g: [NEW], scr: 'newer' },
  stopother: { g: [HOME], acct: 'other', sheet: 'stopped' }, stopagain: { g: [HOME], acct: 'again', when: SUN, sheet: 'stopped' }, stopold: { g: [HOME], acct: 'old', when: SUN, sheet: 'stopped' }, here: { g: [HOME], acct: 'saved', msg: 3 },
  checking: { g: [NEW], scr: 'offer', wait: 1 }, outnew: st('wait', { dlg: 'out', when: 'never' }),
  gone: { g: [HOME], sheet: 'gone' },
  stopoff: { g: [HOME], acct: 'wait', when: 'July 13', sheet: 'stopped' }, stopfail: { g: [HOME], acct: 'fail', when: 'July 13', sheet: 'stopped' },
  setout: { g: [HOME], view: 'settings' }, setin: { g: [HOME], view: 'settings', acct: 'saved' }, setstop: { g: [HOME], view: 'settings', acct: 'other' }, setno: { g: [HOME], view: 'settings', nogoogle: 1 },
  saved: st('saved'), saving: st('saving'), wait: st('wait', { when: SUN }), sfail: st('fail', { when: SUN }), old: st('old', { when: SUN }),
  out: st('saved', { dlg: 'out' }), outun: st('wait', { dlg: 'out', when: SUN }), del: st('saved', { dlg: 'del' }), delgoogle: st('saved', { sheet: 'google', why: 'del' }), deleting: st('saved', { dlg: 'deleting' }), deleted: { g: [HOME], view: 'settings', msg: 4 }, delfail: st('saved', { dlg: 'delfail' }), wrong: st('saved', { dlg: 'wrong' }),
};
