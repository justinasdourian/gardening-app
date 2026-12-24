// The celebrations. Each builder returns the crops to draw and `at(t)`, where a crop is t seconds after Save:
// [center x, center y, scale, turn in degrees, opacity, squash].
const cl = (v) => Math.min(1, Math.max(0, v)), sg = (t, a, z) => cl((t - a) / (z - a)), mix = (a, b, p) => a + (b - a) * p;
const out3 = (p) => 1 - Math.pow(1 - p, 3), in2 = (p) => p * p, back = (p, s) => 1 + (s + 1) * Math.pow(p - 1, 3) + s * Math.pow(p - 1, 2);
const knock = (t, a, d) => t < a || t > a + d ? 0 : Math.pow(1 - (t - a) / d, 2);
const rnd = (seed) => { let s = seed; return () => { s = (s * 16807) % 2147483647; return s / 2147483647; }; };
const FX = {
  // Crops leap off the planting until they cover the screen, hold for a moment, then fall away.
  // About six in ten are the crop she logged. The rest are whatever else she has picked this year.
  fill(o) {
    const r = rnd(71), items = [], cols = 5, rows = 9, cells = [];
    for (let j = 0; j < rows; j++) for (let i = 0; i < cols; i++) cells.push([i, j]);
    cells.sort((a, b) => Math.hypot((b[0] - 2) * 92, (b[1] + .5) * 94 - o.y) - Math.hypot((a[0] - 2) * 92, (a[1] + .5) * 94 - o.y) + (r() - .5) * 260);
    const others = o.season.filter((c, i, l) => c !== o.crop && l.indexOf(c) === i); let k = 0;
    cells.forEach((c, i) => {
      const x = 11 + c[0] * 92 + (c[1] % 2 ? 20 : -20) + (r() - .5) * 18, y = 46 + c[1] * 95 + (r() - .5) * 26, size = 142 + r() * 34, rot = (r() - .5) * 60;
      const go = 1.15 * Math.pow(i / cells.length, .72), drop = 1.98 + r() * .22, dir = x > o.x ? 1 : -1, crop = others.length && i % 5 > 2 ? others[k++ % others.length] : o.crop;
      items.push({ crop: crop, size: size, at: (t) => {
        if (t < go) return [o.x, o.y, .1, 0, 0, 0];
        const p = sg(t, go, go + .5), e = out3(p), f = Math.max(0, t - drop);
        return [mix(o.x, x, e) + dir * f * 40, mix(o.y, y, e) - Math.sin(p * Math.PI) * 90 - f * 240 + 2900 * f * f, mix(.2, 1, out3(sg(t, go, go + .4))), rot + (1 - e) * dir * -200 + f * dir * 90, 1, knock(t, go + .5, .22) * .13];
      } });
    });
    return { items: items, end: 2.95, peak: 1.8 };
  },
  // One crop hops from the planting into a basket that pops up behind the message, then both drop out of sight.
  hop(o) {
    const bx = 195, by = o.edge - 40, go = .12, land = .68;
    const dip = (t) => (1 - back(sg(t, 0, .34), 1.5)) * 150 + in2(sg(t, 1.12, 1.4)) * 170, hit = (t) => knock(t, land, .34) * .16;
    return { end: 1.42, peak: .5, low: true, items: [
      { crop: 'handle', size: 120, at: (t) => [bx, by + dip(t), 1, 0, 1, hit(t)] },
      { crop: o.crop, size: 76, at: (t) => { const p = sg(t, go, land); return [mix(o.x, bx, p), mix(o.y, by - 32, p) - Math.sin(p * Math.PI) * Math.max(120, 190 - (by - o.y) * .2) + (t > land ? dip(t) : 0), mix(.45, 1, out3(sg(t, go, go + .25))), mix(-150, 14, p), 1, hit(t)]; } },
      { crop: 'front', size: 120, at: (t) => [bx, by + dip(t), 1, 0, 1, hit(t)] }] };
  },
  // Her basket for the year slides up with everything picked so far, and the new crop lands on top.
  season(o) {
    const bx = 195, by = 392, S = 288, before = o.season, items = [], land = .98, r = rnd(29);
    const slide = (t) => (1 - out3(sg(t, 0, .42))) * 640 + in2(sg(t, 2.4, 2.75)) * 760, hit = (t) => knock(t, land, .4) * .07;
    const spot = (i) => { const w = [5, 5, 4, 3, 2, 1]; let row = 0, n = i; while (n >= w[row] && row < 5) { n -= w[row]; row++; } const step = 46, mid = [2, 0, 1, 3, 4].filter((q) => q < w[row])[n] || 0; return [(mid - (w[row] - 1) / 2) * step + (row % 2 ? 9 : -9) * (row < 5 ? 1 : 0), -58 - row * 36]; };
    items.push({ crop: 'handle', size: S, at: (t) => [bx, by + slide(t), 1, 0, 1, hit(t)] });
    const all = before.map((c, i) => [c, i]).sort((a, b) => b[1] - a[1]);
    all.forEach((c) => { const q = spot(c[1]), rot = (r() - .5) * 70; items.push({ crop: c[0], size: 82, at: (t) => [bx + q[0], by + q[1] + slide(t) + hit(t) * 60, 1, rot, 1, 0] }); });
    const q = before.length ? spot(before.length) : [0, -46];
    items.push({ crop: o.crop, size: before.length ? 104 : 120, at: (t) => { const p = sg(t, .42, land), k = t >= land; return [mix(o.x, bx + q[0], out3(p)), mix(o.y, by + q[1] - 8, p) - Math.sin(p * Math.PI) * 90 + (k ? slide(t) : 0), mix(.35, 1, out3(sg(t, .42, .75))), mix(-220, 8, p), t < .42 ? 0 : 1, knock(t, land, .35) * .18]; } });
    items.push({ crop: 'front', size: S, at: (t) => [bx, by + slide(t), 1, 0, 1, hit(t)] });
    return { items: items, end: 2.77, peak: 1.6, scrim: true };
  },
  // The crop pops out of a card she closes herself.
  card(o) {
    const cx = 195, cy = o.big ? 232 : 300;
    const ring = [[-104, 34, 62, -24, .34], [104, 30, 62, 22, .4], [-74, -58, 54, -12, .46], [76, -62, 54, 16, .52]];
    const items = ring.map((q) => ({ crop: o.crop, size: q[2], at: (t) => { const p = sg(t, q[4], q[4] + .4), e = back(p, 1.6); return [cx + q[0] * e, cy + q[1] * e, Math.max(.01, e), q[3], p > 0 ? 1 : 0, 0]; } }));
    items.push({ crop: o.crop, size: 168, at: (t) => { const p = sg(t, .08, .5); return [mix(o.x, cx, out3(p)), mix(o.y, cy, out3(p)) - Math.sin(p * Math.PI) * 60, mix(.3, 1, back(p, 1.4)), mix(-160, 0, out3(p)), 1, knock(t, .5, .35) * .12]; } });
    return { items: items, end: .95, peak: .95, scrim: true, stay: true };
  }
};
// ---- Round 2: a basket that fills up over the year
const FULL = 10; // harvests to a basket
const WIDTHS = [5, 5, 4, 4, 3, 2, 1], SLOTS = (() => { const r = rnd(53), out = []; WIDTHS.forEach((w, row) => { const l = []; for (let i = 0; i < w; i++) l.push([(i - (w - 1) / 2) * .158 + (row % 2 ? .02 : -.02), -.19 - row * .118, (r() - .5) * 74]); l.sort((a, b) => Math.abs(a[0]) - Math.abs(b[0])); out.push(...l); }); return out; })();
// How many crops show after k harvests in this basket, and which crop each one is.
const shown = (k) => k ? Math.round(2 + k * 2.2) : 0;
const pile = (list) => { const out = []; list.forEach((c, i) => { while (out.length < shown(i + 1)) out.push(c); }); return out; };
FX.basket = (o) => {
  const S = 190, bx = 195, by = o.edge - .32 * S + 8, k = o.season.length % FULL, had = pile(o.season.slice(o.season.length - k)), tips = o.tip && k === FULL - 1, items = [], r = rnd(17 + k);
  const fresh = shown(k + 1) - had.length, n = 6, lands = (i) => .62 + i * .085, last = lands(n - 1), T = last + .5, out = tips ? 3.05 : 1.75;
  const slide = (t) => (1 - back(sg(t, 0, .36), 1.3)) * 330 + in2(sg(t, out, out + .3)) * 330;
  const hit = (t) => { let h = 0; for (let i = 0; i < n; i++) h = Math.max(h, knock(t, lands(i), .26)); return h * .075 + (tips ? knock(t, T + .02, .2) * .12 : 0); };
  // When it's full, the basket hops and turns over, then comes down empty.
  const hop = (t) => tips ? -Math.sin(sg(t, T + .1, T + .85) * Math.PI) * 120 : 0, turn = (t) => tips ? 360 * (1 - Math.pow(1 - sg(t, T + .1, T + .85), 2)) : 0;
  const body = (t) => [bx, by + slide(t) + hop(t), 1, turn(t), 1, hit(t)];
  const spill = (q, i, t) => {
    const u = t - T - .16 - (i % 5) * .025, dir = i % 2 ? 1 : -1, vx = dir * (70 + r0[i % r0.length] * 330), g = 2100, floor = o.edge - 22; let x = bx + q[0] * S + vx * u, y = by + q[1] * S, v = -(420 + r0[(i * 3 + 1) % r0.length] * 480), left = u;
    for (let b = 0; b < 5; b++) { const hitT = (-v + Math.sqrt(v * v + 2 * g * Math.max(0, floor - y))) / g; if (left < hitT || b === 4) { y = Math.min(floor, y + v * left + g * left * left / 2); break; } left -= hitT; y = floor; v = -(v + g * hitT) * .42; }
    return [x, y + in2(sg(t, out, out + .3)) * 330, 1, q[2] + vx * u * .9, 1, 0];
  };
  const r0 = Array.from({ length: 23 }, () => r()), C = S * .29;
  items.push({ crop: 'handle', size: S, at: body });
  const settle = (q, i, t) => tips && t > T + .16 + (i % 5) * .025 ? spill(q, i, t) : [bx + q[0] * S, by + q[1] * S + slide(t) + (tips && t > T ? hop(t) : 0) + hit(t) * 60, 1, q[2], 1, 0];
  had.map((c, i) => [c, i]).reverse().forEach((c) => items.push({ crop: c[0], size: C, at: (t) => settle(SLOTS[c[1]], c[1], t) }));
  for (let i = 0; i < n; i++) {
    const kept = i < fresh, q = kept ? SLOTS[Math.min(SLOTS.length - 1, had.length + i)] : [((i * 7) % 5 - 2) * .1, -.1, 20], go = lands(i) - .5, sx = o.x + (r() - .5) * 34;
    items.push({ crop: o.crop, size: C, at: (t) => { const p = sg(t, go, go + .5); if (t < go) return [sx, o.y, .1, 0, 0, 0]; if (p >= 1) return kept ? settle(q, had.length + i, t) : [bx, by + slide(t), .2, 0, 0, 0]; return [mix(sx, bx + q[0] * S, p), mix(o.y, by + q[1] * S, p) - Math.sin(p * Math.PI) * Math.max(110, 200 - (by - o.y) * .3), mix(.4, 1, out3(sg(t, go, go + .3))), mix(-260, q[2], p), 1, 0]; } });
  }
  items.push({ crop: 'front', size: S, at: body });
  return { items: items, end: out + .32, peak: tips ? T + .62 : last + .3, low: true };
};
// A handful of the crop pops up out of its own planting and falls back past the beds.
FX.pop = (o) => {
  const r = rnd(41), items = [], n = 11, g = 1500, height = o.height || 844;
  let end = 0;
  // Landing spots run across the whole screen, whichever corner the bed is in.
  const lane = [5, 0, 8, 3, 10, 1, 6, 9, 2, 7, 4];
  for (let i = 0; i < n; i++) {
    const go = i * .03, tx = 18 + lane[i] * 35.4, up = Math.max(60, Math.min(230, o.y - 70)) * (.7 + r() * .55), vy = -Math.sqrt(2 * g * up), fall = Math.sqrt(2 * (up + 200) / g) - vy / g, vx = (tx - o.x) / fall, size = 64 + r() * 26, spin = (r() - .5) * 420, tilt = (r() - .5) * 60;
    // Over once the last crop, turned any way, has passed the bottom of the screen.
    end = Math.max(end, go + (Math.sqrt(Math.max(0, vy * vy + 2 * g * (height + size * .71 - o.y))) - vy) / g);
    items.push({ crop: o.crop, size: size, at: (t) => { const u = t - go; if (u < 0) return [o.x, o.y, .1, 0, 0, 0]; return [o.x + vx * u, o.y + vy * u + g * u * u / 2, mix(.25, 1, back(sg(u, 0, .3), 1.8)), tilt + spin * u, 1, 0]; } });
  }
  return { items: items, end: end, peak: .8, low: true };
};
// The basket stays in the corner of the garden all year.
const HOME = (big) => ({ x: 284, y: big ? 72 : 60, S: 64 });
const homePile = (list, h) => { const l = list.slice(-18); return l.map((c, i) => ({ crop: c, size: h.S * .32, a: [h.x + SLOTS[i][0] * h.S, h.y + SLOTS[i][1] * h.S * .92, 1, SLOTS[i][2], 1, 0] })).reverse(); };
FX.home = (o) => {
  const h = HOME(o.big), n = 5, lands = (i) => .6 + i * .11, last = lands(n - 1), r = rnd(9), items = [];
  const grow = (t) => 1 + .34 * out3(sg(t, .25, .5)) * (1 - io3(sg(t, last + .3, last + .65))), hit = (t) => { let m = 0; for (let i = 0; i < n; i++) m = Math.max(m, knock(t, lands(i), .22)); return m * .12; };
  const near = (a, t) => [h.x + (a[0] - h.x) * grow(t), h.y + (grow(t) - 1) * 40 + (a[1] - h.y) * grow(t) + hit(t) * 12, a[2] * grow(t), a[3], 1, 0];
  const body = (t) => [h.x, h.y + (grow(t) - 1) * 40, grow(t), 0, 1, hit(t)];
  items.push({ crop: 'handle', size: h.S, at: body });
  homePile(o.season, h).forEach((m) => items.push({ crop: m.crop, size: m.size, at: (t) => near(m.a, t) }));
  const q = SLOTS[Math.min(o.season.length, 17)], C = 58;
  for (let i = 0; i < n; i++) { const kept = i === n - 1, tx = kept ? q[0] * h.S : 0, ty = kept ? q[1] * h.S * .92 : -.16 * h.S, go = lands(i) - .5, dx = (r() - .5) * 40;
    items.push({ crop: o.crop, size: C, at: (t) => { const p = sg(t, go, go + .5); if (t < go) return [o.x, o.y, .1, 0, 0, 0]; if (p >= 1) { if (!kept) return [h.x, h.y, .1, 0, 0, 0]; const a = near([h.x + tx, h.y + ty, h.S * .32 / C, q[2]], t); return a; } return [mix(o.x, h.x + tx, p) + Math.sin(p * Math.PI) * dx, mix(o.y, h.y + ty, p) + Math.sin(p * Math.PI) * 130, mix(.3, 1, out3(sg(p, 0, .5))) * mix(1, .5, in2(sg(p, .5, 1))), mix(-240, q[2], p), 1, 0]; } }); }
  items.push({ crop: 'front', size: h.S, at: body });
  return { items: items, end: last + .7, peak: .78, low: true };
};
const io3 = (p) => p < .5 ? 4 * p * p * p : 1 - Math.pow(-2 * p + 2, 3) / 2;
// The practice season the buttons step through: which planting each harvest comes from.
const SEQ = ['let', 'bas', 'let', 'zuc', 'sun', 'bas', 'zuc', 'sun', 'sun', 'zuc', 'pep', 'sun', 'let', 'sun', 'zuc', 'bas', 'sun', 'pep', 'sun', 'sun'];
const place = (a, s) => 'translate(' + (a[0] - s / 2).toFixed(1) + 'px,' + (a[1] - s / 2).toFixed(1) + 'px) rotate(' + a[3].toFixed(1) + 'deg) scale(' + (a[2] * (1 + a[5])).toFixed(3) + ',' + (a[2] * (1 - a[5])).toFixed(3) + ')';
