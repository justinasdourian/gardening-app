#!/usr/bin/env python3
"""Builds every board from one template, engine and strings file, so a still board is always a real state of the
prototype. Run from this folder: `python3 build.py <out>` (boards and canvas.json) or `python3 build.py <out> test`."""
import json, os, re, sys
OUT = sys.argv[1]; TEST = 'test' in sys.argv
R = lambda f: open(f, encoding='utf-8').read()
STR = json.loads(R('strings.json')); ENG = R('engine.js'); DEFS = R('defs.html'); TPL = R('template.html')
fs = lambda n: f'font-size: calc({n}px * var(--fs))'
# Shorthand styles, written inline in the output so the canvas's own editing panel can change them.
C = {
 'abs': 'position: absolute', 'scrim': 'position: absolute; inset: 0; background: rgba(42,26,34,.45)',
 'det': f'display: block; {fs(14)}; line-height: 1.4; color: #5E4D56', 't16': f'{fs(16)}; line-height: 1.35', 'b16': f'{fs(16)}; font-weight: 600',
 'h17': f'{fs(17)}; font-weight: 600', 'crop': f'{fs(26)}; font-weight: 700; line-height: 1.15', 'var': f'{fs(17)}; font-weight: 500; line-height: 1.3; color: #5E4D56',
 'lab': f'{fs(14)}; font-weight: 600; line-height: 1.4; padding-bottom: 8px', 'ib': 'flex: none; width: 48px; height: 48px; border: 0; background: none; padding: 0; display: flex; align-items: center; justify-content: center',
 'txt': f'min-height: 48px; border: 0; background: none; padding: 0 10px; {fs(16)}; font-weight: 600; color: #6B2D4A; white-space: nowrap',
 'outl': f'min-height: 48px; border: 1.5px solid #6B2D4A; border-radius: 999px; background: #FFFFFF; padding: 0 20px; {fs(16)}; font-weight: 600; color: #6B2D4A; white-space: nowrap',
 'main': f'width: 100%; min-height: calc(52px * var(--fsc)); border: 0; border-radius: 999px; background: #6B2D4A; color: #FFFFFF; {fs(17)}; font-weight: 600; white-space: nowrap',
 'hrow': 'display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; column-gap: 12px',
 'line': 'width: 100%; min-height: 52px; border: 0; background: none; padding: 6px 0; display: flex; align-items: center; gap: 8px; text-align: left; color: #2A1A22',
 'act': f'flex: 1; min-height: 56px; border: 0; border-radius: 14px; background: #FFFFFF; color: #2A1A22; padding: 6px 8px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; {fs(14)}',
}
from PIL import ImageFont
FONT = os.environ.get('GABARITO', os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../../../app/src/main/res/font'))
def widths():
    med, reg = (ImageFont.truetype(f'{FONT}/gabarito_{n}.ttf', 1000) for n in ('medium', 'regular')); out = {}
    for c, v in re.findall(r"crop: '([^']+)', variety: '([^']+)'", ENG):
        a, b = med.getlength(c) / 1000, reg.getlength(v) / 1000
        out[c] = round(a, 3); out[c + ' ' + v] = round(a + b + reg.getlength(' ') / 1000, 3)
    return out
svg = lambda d, s=22, c='#2A1A22': f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><path d="{d}"></path></svg>'
COG = 'M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-2.8 1.17V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 7.3 19.7l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0-1.17-2.8H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 7.3l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 2.8-1.17V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 2.8 1.17l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0 1.17 2.8H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z'
M = {
 'cog': svg(COG, 24, '#FFFFFF'), 'cogink': svg(COG, 24), 'chev': svg('M9 6l6 6-6 6', 20, '#5E4D56'), 'back': svg('M15 5l-7 7 7 7'), 'fwd': svg('M9 5l7 7-7 7'), 'x': svg('M6 6l12 12M18 6L6 18'),
 'checkw': svg('M5 12.5l4.5 4.5L19 7.5', 22, '#FFFFFF'), 'pencil': svg('M4 20l1-4.5L16 4.5l3.5 3.5L8.5 19 4 20z'), 'search': svg('M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14zM16 16l4.500 4.500', 22, '#5E4D56'), 'fit': svg('M4 9V4h5M15 4h5v5M20 15v5h-5M9 20H4v-5'),
 'grab': '<div style="width: 32px; height: 4px; border-radius: 4px; background: #5E4D56; justify-self: center; margin-bottom: 4px"></div>',
 'ART': '<sc-for list="{{q.plants}}" as="z" hint-placeholder-count="1"><span style="{{z.circle}}"></span><sc-if value="{{z.has}}" hint-placeholder-val="{{true}}"><svg viewBox="0 0 48 48" style="{{z.svg}}" aria-hidden="true"><use href="{{z.href}}"></use></svg></sc-if></sc-for><sc-if value="{{q.hasLabel}}" hint-placeholder-val="{{true}}"><span style="{{q.strip}}"></span><sc-for list="{{q.lines}}" as="l" hint-placeholder-count="1"><span style="{{l.style}}"><span style="font-weight: 500">{{l.crop}}</span><span style="color: #5E4D56">{{l.variety}}</span></span></sc-for></sc-if><sc-if value="{{q.dash}}" hint-placeholder-val="{{false}}"><span style="{{q.dashStyle}}"></span></sc-if><sc-if value="{{q.hasBasket}}" hint-placeholder-val="{{false}}"><svg viewBox="0 0 24 24" style="{{q.basket}}" aria-hidden="true"><use href="#basket"></use></svg></sc-if><sc-if value="{{q.hasDot}}" hint-placeholder-val="{{false}}"><span style="{{q.dotStyle}}"></span></sc-if>',
 'TOAST': f'<div role="status" style="background: #2A1A22; color: #FFFFFF; border-radius: 16px; padding: 4px 8px 4px 16px; min-height: 48px; box-sizing: border-box; display: flex; align-items: center; justify-content: space-between; gap: 8px; {fs(15)}; line-height: 1.3"><span style="padding: 8px 0">{{{{toast.text}}}}</span><sc-if value="{{{{toast.undo}}}}" hint-placeholder-val="{{{{true}}}}"><button onClick="{{{{toast.go}}}}" style="min-height: 48px; border: 0; background: none; padding: 0 10px; {fs(15)}; font-weight: 700; color: #F6C9D3">Undo</button></sc-if></div>',
 'LROW': '<button onClick="{{r.go}}" c="line" style="border-top: 1px solid #F4EAE6; padding: 10px 0"><span style="flex: 1; min-width: 0"><span c="t16" style="display: block">{{r.date}}</span><sc-if value="{{r.hasText}}" hint-placeholder-val="{{true}}"><span c="det">{{r.text}}</span></sc-if></span>[[chev]]</button>',
 'HROW': '<button onClick="{{r.go}}" style="width: 100%; border: 0; background: none; padding: 12px 0; display: flex; gap: 16px; text-align: left; color: #2A1A22">[[ICON:r.icon]]<span style="flex: 1; min-width: 0"><span style="display: flex; flex-wrap: @wrap@; align-items: baseline; gap: 0 8px"><span c="h17" style="font-weight: 700">{{r.crop}}</span><span c="det" style="flex: 1; font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">{{r.variety}}</span><sc-if value="{{r.tag}}" hint-placeholder-val="{{true}}"><span style="@tagw@"><span style="display: inline-flex; align-items: center; align-self: center; gap: 5px; border-radius: 999px; padding: 4px 12px; background: #EAF3D9; color: #3D5A12; font-size: calc(14px * var(--fs)); font-weight: 600; white-space: nowrap"><sc-if value="{{r.picking}}" hint-placeholder-val="{{false}}"><svg width="16" height="16" aria-hidden="true" style="flex: none"><use href="#basket"></use></svg></sc-if>{{r.tagText}}</span></span></sc-if></span><span c="det">{{r.meta}}</span><span style="{{r.nc}}">{{r.notes}}</span></span></button>',
}
def expand(s, big):
    s = re.sub(r'\[\[ICON:([\w.]+)\]\]', lambda m: f'<div style="{{{{{m[1]}.box}}}}" aria-hidden="true"><svg viewBox="0 0 48 48" style="{{{{{m[1]}.svg}}}}"><use href="{{{{{m[1]}.href}}}}"></use></svg></div>', s)
    s = re.sub(r'\[\[(\w+)\]\]', lambda m: M[m[1]], s)
    if '[[' in s: return expand(s, big)
    extra = {'fact': 'display: flex; ' + ('flex-direction: column' if big else ''), 'factl': 'flex: none; width: 128px; ' + fs(16) + '; line-height: 1.35; color: #5E4D56' + ('; width: auto' if big else ''), 'tagw': 'flex: 0 0 100%; padding: 4px 0' if big else 'flex: none', 'wrap': 'wrap' if big else 'nowrap'}
    s = re.sub(r'@(\w+)@', lambda m: extra.get(m[1]) or STR[m[1]], s)
    s = re.sub(r'c="(\w+)" style="', lambda m: f'style="{C[m[1]]}; ', s)
    return re.sub(r'c="(\w+)"', lambda m: f'style="{C[m[1]]}"', s)
PAGE = '''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>__TITLE__</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link href="https://fonts.googleapis.com/css2?family=Gabarito:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
<style>
body{margin:0}
button{font-family:inherit;cursor:pointer}
textarea::placeholder{color:#75656E;opacity:1}
</style>
</helmet>
<div style="{{root}}">
<svg width="0" height="0" style="position: absolute" aria-hidden="true"><defs>__DEFS__</defs></svg>
__BODY__
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{"$preview":{"width":__W__,"height":__H__}}'>
__ENG__
</script>
</body>
</html>
'''
sel = lambda p: ['sel', p]
B = [ # file, title, steps, w, h, font scale, row
('Main', 'Try it: the working prototype. Tap any planting', [], 390, 844, 1, 0),
('Map', '1. Garden: a basket marks what she’s harvesting', [], 390, 844, 1, 1),
('MapZoom', '1b. Zoomed to one bed', [['zoom', 'tom']], 390, 844, 1, 1),
('Marks', '1c. The marker, with the options I turned down', [['go', 'marks']], 980, 844, 1, 1),
('Tray', '2. Harvesting: Log harvest is the main button', [sel('sun')], 390, 844, 1, 2),
('TrayReady', '2b. Growing, near its harvest date', [sel('gar')], 390, 844, 1, 2),
('TrayGrowing', '2c. Growing, weeks from harvest: a quiet Log harvest', [sel('car')], 390, 844, 1, 2),
('Log', '3. Log harvest: Save is the only tap she needs', [sel('sun'), ['log', 'sun']], 390, 844, 1, 2),
('PickDay', '3b. Tap the date to change it', [sel('sun'), ['log', 'sun'], ['set', {'text': 'Enough for a jar of sauce'}], ['pick', 20647]], 390, 844, 1, 2),
('LogDay', '3c. A day last week, with a description', [sel('sun'), ['log', 'sun'], ['set', {'d': 20647, 'text': 'Enough for a jar of sauce'}]], 390, 844, 1, 2),
('Logged', '3d. Saved: back at the bed, with Undo', [sel('sun'), ['log', 'sun'], ['save']], 390, 844, 1, 2),
('First', '3e. A first harvest starts harvesting by itself', [sel('che'), ['log', 'che'], ['save']], 390, 844, 1, 2),
('LogClear', '4. The last of it: harvest and clear in one step', [sel('gar'), ['log', 'gar'], ['set', {'clear': True, 'text': '24 heads, 2 small'}]], 390, 844, 1, 3),
('Cleared', '4b. Saved and cleared', [sel('gar'), ['log', 'gar'], ['set', {'clear': True}], ['save']], 390, 844, 1, 3),
('Missed', '4c. Missed Undo: Undo clear in History', [sel('gar'), ['log', 'gar'], ['set', {'clear': True, 'text': '24 heads, 2 small'}], ['save'], ['go', 'history'], ['hist', 'gar']], 390, 844, 1, 3),
('Restored', '4d. Back in the garden, harvests and notes kept', [sel('gar'), ['log', 'gar'], ['set', {'clear': True, 'text': '24 heads, 2 small'}], ['save'], ['go', 'history'], ['hist', 'gar'], ['restore', 'gar']], 390, 844, 1, 3),
('Clear', '4e. Clear on its own: Undo is new', [sel('sun'), ['clear', 'sun']], 390, 844, 1, 3),
('Details', '5. Details: her latest 3 harvests', [['details', 'sun']], 390, 960, 1, 4),
('DetailsNone', '5b. Started, nothing logged: no gap to fill', [['details', 'bas']], 390, 960, 1, 4),
('Edit', '5c. Tap a harvest to edit or delete it', [['details', 'sun'], ['edit', 'sun', 5]], 390, 960, 1, 4),
('DeleteOnly', '5d. Deleting the only harvest', [['details', 'let'], ['edit', 'let', 0], ['askDelete']], 390, 960, 1, 4),
('JustPlanted', '5e. Next season: last time’s start and length', [['plant', 'bea'], ['hush']], 390, 960, 1, 4),
('History', '6. History list: Harvesting replaces Growing', [['go', 'history']], 390, 1240, 1, 5),
('Entry', '6b. A finished planting', [['go', 'history'], ['hist', 's25']], 390, 1240, 1, 5),
('EntryNow', '6c. Still harvesting', [['go', 'history'], ['hist', 'zuc']], 390, 1240, 1, 5),
('Todo', '7. To do: Start harvest stays, for gardeners who never log', [['go', 'todo'], ['row', 'gar']], 390, 1240, 1, 5),
('Map2x', '1 at 2x font', [], 390, 844, 2, 6),
('Tray2x', '2 at 2x font', [sel('sun')], 390, 844, 2, 6),
('Log2x', '3 at 2x font: Save stays on screen', [sel('sun'), ['log', 'sun']], 390, 844, 2, 6),
('PickDay2x', '3b at 2x font', [sel('sun'), ['log', 'sun'], ['pick', 20647]], 390, 844, 2, 6),
('LogClear2x', '4 at 2x font', [sel('gar'), ['log', 'gar'], ['set', {'clear': True}]], 390, 844, 2, 6),
('Missed2x', '4c at 2x font', [sel('gar'), ['log', 'gar'], ['set', {'clear': True, 'text': '24 heads, 2 small'}], ['save'], ['go', 'history'], ['hist', 'gar']], 390, 844, 2, 6),
('DeleteOnly2x', '5d at 2x font', [['details', 'let'], ['edit', 'let', 0], ['askDelete']], 390, 844, 2, 6),
('Details2x', '5 at 2x font', [['details', 'sun']], 390, 1700, 2, 7),
('Entry2x', '6b at 2x font', [['go', 'history'], ['hist', 's25']], 390, 1700, 2, 7),
('History2x', '6 at 2x font', [['go', 'history']], 390, 1700, 2, 7),
]
if TEST: B = [('T1', 't', [], 390, 844, 1, 0), ('T2', 't', [], 390, 844, 2, 0)]
os.makedirs(OUT, exist_ok=True)
boards = {}; order = []; y = 0
for r in sorted({b[6] for b in B}):
    x = 0
    for f, title, go, w, h, scale, row in [b for b in B if b[6] == r]:
        live = TEST or f == 'Main'
        cfg = json.dumps({'live': live, 'fs': scale, 'w': w, 'h': h, 'go': go}, ensure_ascii=False)
        s = PAGE.replace('__TITLE__', title).replace('__W__', str(w)).replace('__H__', str(h)).replace('__BODY__', expand(TPL, scale > 1)).replace('__DEFS__', DEFS)
        s = s.replace('__ENG__', ENG.replace('__CFG__', cfg).replace('__TW__', json.dumps(widths())).replace('__STR__', json.dumps(STR, ensure_ascii=False)))
        open(f'{OUT}/{f}.dc.html', 'w', encoding='utf-8').write(s)
        boards[f + '.dc.html'] = {'x': x, 'y': y, 'w': w, 'h': h, 'title': title, **({'is_interactive': True} if live else {})}
        order.append(f + '.dc.html'); x += w + 90
    y += max(b[4] for b in B if b[6] == r) + 160
if not TEST:
    json.dump({'v': 3, 'createdOnFiles': {'v': 1, 'at': '2026-12-22T23:20:00Z'}, 'title': 'Harvest logging design', 'launch': {'view': 'canvas'}, 'pages': [], 'boards': boards, 'order': order, 'notes': json.loads(R('notes.json')) if os.path.exists('notes.json') else {}, 'designSystems': []}, open(f'{OUT}/canvas.json', 'w'), indent=1, ensure_ascii=False)
