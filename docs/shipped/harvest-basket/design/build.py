import re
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
FONT = os.environ.get('GABARITO', '/home/user/gardening-app/app/src/main/res/font')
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
    extra = {'fact': 'display: flex; ' + ('flex-direction: column' if big else ''), 'cardtop': '210px' if big else '240px', 'factl': 'flex: none; width: 128px; ' + fs(16) + '; line-height: 1.35; color: #5E4D56' + ('; width: auto' if big else ''), 'tagw': 'flex: 0 0 100%; padding: 4px 0' if big else 'flex: none', 'wrap': 'wrap' if big else 'nowrap'}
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
@keyframes hrise{from{transform:translateY(60px);opacity:0}}
@keyframes hfade{0%,38%{opacity:0;transform:translateY(12px)}46%,82%{opacity:1;transform:none}87%,100%{opacity:0;transform:none}}
@media (prefers-reduced-motion:reduce){*{animation:none!important}}
</style>
</helmet>
<div style="width: __W__px; height: __H__px; box-sizing: border-box; background: #EDE8EA; font-family: Gabarito, system-ui, sans-serif">
<div style="{{root}}">
<svg width="0" height="0" style="position: absolute" aria-hidden="true"><defs>__DEFS__</defs></svg>
__BODY__
</div>
<div style="padding: 14px 16px; display: flex; flex-wrap: wrap; gap: 8px; justify-content: center"><sc-if value="{{hasCounter}}" hint-placeholder-val="{{false}}"><div style="flex: 0 0 100%; text-align: center; font-size: 16px; font-weight: 600; color: #2A1A22">{{counter}}</div></sc-if><sc-for list="{{strip}}" as="b" hint-placeholder-count="2"><button onClick="{{b.go}}" style="min-height: 48px; border: 2px solid #2A1A22; border-radius: 12px; background: #FFFFFF; color: #2A1A22; padding: 0 14px; display: flex; align-items: center; gap: 8px; font-size: 16px; font-weight: 600; white-space: nowrap"><svg width="12" height="14" viewBox="0 0 12 14" aria-hidden="true"><path d="M1 1l10 6-10 6z" fill="#2A1A22"></path></svg>{{b.label}}</button></sc-for></div>
</div>
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{"$preview":{"width":__W__,"height":__H__}}'>
__ENG__
</script>
</body>
</html>
'''

first = [['sel', 'che'], ['log', 'che'], ['save']]; later = [['sel', 'sun'], ['log', 'sun'], ['save']]
F, L, G = ['First harvest', 'che'], ['20th of the year', 'sun'], ['Harvest and clear', 'gar', True]
B = [ # file, title, rule, steps, buttons, alone, x
 ('Main', 'My round 1 pick: fill the screen on the first, basket after that', 'mix', first, [F, L, G], 0),
 ('Fill', '1. Fill the screen, every time', 'fill', later, [F, L], 0),
 ('Hop', '2. Into the basket, every time', 'hop', first, [F, L], 0),
 ('Season', '3. Her basket for the year', 'season', later, [['First of the year', 'che'], L], 1),
 ('Card', '4. A card for the first harvest', 'card', first, [F, L], 0),
]
N = [['First', 1], ['Next harvest', 0]]
R2 = [ # file, title, rule, tips when full, harvest the still rests on, buttons
 ('Fills', '5. My pick: a handful fills the basket, and a full basket tips over', 'basket', 1, 8, N + [['10th', 10]]),
 ('Pop', '6. A handful pops out of the bed', 'pop', 0, 8, N + [['20th', 20]]),
 ('Corner', '7. A basket that stays in the garden', 'home', 0, 14, N + [['20th', 20]]),
 ('Cycle', '8. The basket, then pops, then a new basket', 'cycle', 1, 11, N + [['10th', 10]]),
]
SEQ = re.search(r"const SEQ = \[(.*?)\]", R('fx.js'))[1].replace("'", '').split(', ')
ALL = [dict(f=f, title=t, rule=r, tip=tip, step=k, buttons=bt, alone=0, H=956, page='r2', go=[['sel', SEQ[k - 1]], ['log', SEQ[k - 1]], ['save']]) for f, t, r, tip, k, bt in R2]
ALL += [dict(f=f, title=t, rule=r, tip=0, step=0, buttons=bt, alone=al, H=988 if len(bt) > 2 else 924, page='r1', go=g) for f, t, r, g, bt, al in B]
if TEST:
    for b in ALL: b['f'] += '2x'
os.makedirs(OUT, exist_ok=True); boards = {}; xs = {'r1': 0, 'r2': 0}
for b in ALL:
    f, H = b['f'], b['H']
    cfg = json.dumps({'live': True, 'fs': 2 if TEST else 1, 'w': 390, 'h': 844, 'go': b['go'], 'rule': b['rule'], 'buttons': b['buttons'], 'alone': bool(b['alone']), 'step': b['step'], 'tip': bool(b['tip'])}, ensure_ascii=False)
    s = PAGE.replace('__TITLE__', b['title']).replace('__BODY__', expand(TPL, TEST)).replace('__W__', '390').replace('__H__', str(H)).replace('__DEFS__', DEFS)
    s = s.replace('__ENG__', ENG.replace('__FX__', R('fx.js')).replace('__CFG__', cfg).replace('__TW__', json.dumps(widths())).replace('__STR__', json.dumps(STR, ensure_ascii=False)))
    open(f'{OUT}/{f}.dc.html', 'w', encoding='utf-8').write(s)
    boards[f + '.dc.html'] = {'x': xs[b['page']], 'y': 0, 'w': 390, 'h': H, 'title': b['title'], 'page': b['page'], 'is_interactive': True}; xs[b['page']] += 390 + (170 if f == 'Main' else 90)
# ---- Page "Crops": try a name, the basket with subtypes, and every drawing by group (sources in ../../crops)
import sys as _s; _s.path.insert(0, '/home/user/crops')
import groups as GR
from subtypes import E, INK
CREAM = '#FFF7F3'
def esc(t): return t.replace('&', '&amp;').replace("'", '&#39;')
def art(x, size, small=False):
    out = ''.join(f'<path d="{p}"{"" if k != "S" else f" fill=\"{c}\""} stroke="{INK if k in "SD" else c}" stroke-width="{n1(w)}"></path>' for k, c, w, p in x['layers'] if not (small and k in 'DH'))
    return f'<svg viewBox="0 0 48 48" width="{size}" height="{size}" fill="none" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">{out}</svg>'
n1 = lambda v: f'{v:g}'
def symbols(x, sid):
    a = c = ''
    for k, col, w, p in x['layers']:
        a += f'<path d="{p}" fill="{col if k == "S" else "none"}" stroke="{INK if k in "SD" else col}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"></path>'
        c += f'<path d="{p}" fill="{CREAM if k == "S" else "none"}" stroke="{CREAM}" stroke-width="{w + 5}" stroke-linecap="round" stroke-linejoin="round"></path>'
    return f'<symbol id="ic-{sid}" viewBox="0 0 48 48" overflow="visible">{a}</symbol><symbol id="cut-{sid}" viewBox="0 0 48 48" overflow="visible">{c}</symbol>'
def page(title, body, script, h, w=390, extra=''):
    return '<!doctype html>\n<html lang="en">\n<head>\n<meta charset="utf-8">\n<title>' + title + '</title>\n<script src="./support.js"></script>\n' + extra + '</head>\n<body>\n<x-dc>\n<helmet>\n<link href="https://fonts.googleapis.com/css2?family=Gabarito:wght@400;500;600;700&amp;display=swap" rel="stylesheet">\n<style>\nbody{margin:0}\ninput:focus-visible,button:focus-visible{outline:3px solid #6B2D4A;outline-offset:2px}\n</style>\n</helmet>\n' + body + '\n</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{"$preview":{"width":' + str(w) + ',"height":' + str(h) + '}}\'>\n' + script + '\n</script>\n</body>\n</html>\n'
W2 = '\u2060'  # keeps two plantings of one crop apart inside the prototype; it doesn't show
SWAP = [('Lettuce', 'Buttercrunch', 'Lettuce', 'Buttercrunch', 'Butterhead lettuce'), ('Basil', 'Genovese', 'Radish', 'Easter Egg', 'Easter Egg radishes'), ('Zucchini', 'Black Beauty', 'Eggplant', 'Rosa Bianca', 'Striped eggplant'), ('Tomato', 'Sungold', 'Tomato', 'Sungold', 'Sungold tomato'), ('Pepper', 'Shishito', 'Pepper', 'Jalapeño', 'Jalapeño'), ('Tomato', 'Cherokee Purple', 'Tomato' + W2, 'Cherokee Purple', 'Cherokee Purple tomato'), ('Kale', 'Lacinato', 'Kale', 'Lacinato', 'Lacinato kale'), ('Carrot', 'Nantes', 'Carrot', 'Purple Haze', 'Purple carrot'), ('Basil', 'Thai', 'Basil', 'Thai', 'Thai basil'), ('Garlic', 'Music', 'Beet', 'Chioggia', 'Chioggia beet'), ('Bean', 'Provider', 'Sunflower', 'Velvet Queen', 'Red sunflower'), ('Pea', 'Sugar Snap', 'Pumpkin', 'Jarrahdale', 'Blue pumpkin')]
if not TEST:
    base, by = ENG, {x['label']: x for x in E}
    for a, v, c, w, lab in SWAP:
        assert f"crop: '{a}', variety: '{v}'" in ENG, a
        ENG = ENG.replace(f"crop: '{a}', variety: '{v}'", f"crop: '{c}', variety: '{w}'")
    m = re.search(r'const WASH = \{(.*?)\}', ENG, re.S)
    ENG = ENG[:m.start()] + 'const WASH = {' + m[1].rstrip().rstrip(',') + ', ' + ', '.join(f"'{c}': '{by[l]['wash']}'" for _, _, c, w, l in SWAP) + '}' + ENG[m.end():]
    for a, z in (('Tomato bed', 'Bed 1'), ('Salad bed', 'Bed 2'), ('Root bed', 'Bed 3')): ENG = ENG.replace(f"name: '{a}'", f"name: '{z}'")
    cfg = json.dumps({'live': True, 'fs': 1, 'w': 390, 'h': 844, 'go': [['sel', 'sun'], ['log', 'sun'], ['save']], 'rule': 'basket', 'buttons': N + [['10th', 10]], 'alone': False, 'step': 9, 'tip': True}, ensure_ascii=False)
    s = PAGE.replace('__TITLE__', 'The basket, with subtypes').replace('__BODY__', expand(TPL, False)).replace('__W__', '390').replace('__H__', '956').replace('__DEFS__', ''.join(symbols(by[l], c) for _, _, c, w, l in SWAP) + DEFS)
    s = s.replace('__ENG__', ENG.replace('__FX__', R('fx.js')).replace('__CFG__', cfg).replace('__TW__', json.dumps(widths())).replace('__STR__', json.dumps(STR, ensure_ascii=False)))
    open(f'{OUT}/NewBasket.dc.html', 'w', encoding='utf-8').write(s); ENG = base
    # Try a name
    F = 'width: 100%; box-sizing: border-box; height: 56px; padding: 0 16px; border: 1.5px solid #8A7780; border-radius: 14px; background: #FFFFFF; font: 500 18px Gabarito, system-ui, sans-serif; color: #2A1A22'
    body = f'''<div style="width: 390px; height: 956px; box-sizing: border-box; padding: 24px 20px; background: #FFFFFF; color: #2A1A22; font-family: Gabarito, system-ui, sans-serif; display: flex; flex-direction: column; gap: 14px">
<h1 style="margin: 0; font-size: 28px; line-height: 1.2; font-weight: 700">Try a crop and variety</h1>
<label style="display: flex; flex-direction: column; gap: 6px; font-size: 15px; font-weight: 500">Crop<input value="{{{{crop}}}}" onChange="{{{{setCrop}}}}" autocomplete="off" style="{F}"></label>
<label style="display: flex; flex-direction: column; gap: 6px; font-size: 15px; font-weight: 500">Variety<input value="{{{{variety}}}}" onChange="{{{{setVariety}}}}" autocomplete="off" style="{F}"></label>
<div aria-live="polite" style="{{{{card}}}}"><sc-if value="{{{{found}}}}" hint-placeholder-val="{{{{true}}}}"><img alt="" src="{{{{src}}}}" width="184" height="184"></sc-if><sc-if value="{{{{letter}}}}" hint-placeholder-val="{{{{false}}}}"><div style="width: 132px; height: 132px; border-radius: 999px; border: 5px solid #2A1A22; background: #FFFFFF; display: flex; align-items: center; justify-content: center; font-size: 72px; font-weight: 700">{{{{first}}}}</div></sc-if></div>
<div style="display: flex; align-items: center; justify-content: center; gap: 10px; height: 36px; font-size: 18px; font-weight: 600"><sc-if value="{{{{found}}}}" hint-placeholder-val="{{{{true}}}}"><div style="{{{{chip}}}}"><img alt="" src="{{{{tiny}}}}" width="26" height="26"></div></sc-if><span>{{{{label}}}}</span></div>
<div style="display: flex; flex-wrap: wrap; gap: 8px"><sc-for list="{{{{picks}}}}" as="k" hint-placeholder-count="10"><button onClick="{{{{k.go}}}}" style="height: 48px; padding: 0 14px; border: 1.5px solid #6B2D4A; border-radius: 999px; background: #FFFFFF; color: #6B2D4A; font: 600 15px Gabarito, system-ui, sans-serif; cursor: pointer">{{{{k.name}}}}</button></sc-for></div>
</div>'''
    js = open('/home/user/crops/match.js').read().split('if (typeof module')[0]
    data = json.dumps([[x['fam'], x['label'], int(x['base']), x['phrases'], x['wash'], [[k, c, w, p] for k, c, w, p in x['layers']]] for x in E], ensure_ascii=False, separators=(',', ':'))
    script = js + 'const ART = ' + data + """.map((a) => ({ fam: a[0], label: a[1], base: a[2], phrases: a[3], wash: a[4], layers: a[5] }));
const IX = cropIndex(ART), PICKS = [['Tomato', 'Sungold'], ['Tomato', 'Cherokee Purple'], ['Pepper', 'Habanero'], ['Pepper', 'Pepperoncini'], ['Beet', 'Chioggia'], ['Kale', 'Lacinato'], ['Bean', "Dragon's Tongue"], ['Corn', 'Glass Gem'], ['Ginger', ''], ['Hops', ''], ['Fig', '']];
function pic(a, small) { return 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 48 48" width="184" height="184" fill="none" stroke-linecap="round" stroke-linejoin="round">' + a.layers.filter((l) => !small || (l[0] !== 'D' && l[0] !== 'H')).map((l) => '<path d="' + l[3] + '" fill="' + (l[0] === 'S' ? l[1] : 'none') + '" stroke="' + (l[0] === 'S' || l[0] === 'D' ? '#2A1A22' : l[1]) + '" stroke-width="' + l[2] + '"/>').join('') + '</svg>'); }
class Component extends DCLogic {
  constructor(props) { super(props); this.state = { crop: 'Tomato', variety: 'Sungold' }; }
  renderVals() {
    const s = this.state, i = s.crop.trim() ? cropMatch(IX, s.crop, s.variety) : null, a = i === null ? null : ART[i], wash = a ? a.wash : '#F4EAE6';
    return { crop: s.crop, variety: s.variety, setCrop: (e) => this.setState({ crop: e.target.value }), setVariety: (e) => this.setState({ variety: e.target.value }),
      card: 'height: 240px; border-radius: 24px; display: flex; align-items: center; justify-content: center; background: ' + wash, chip: 'width: 36px; height: 36px; border-radius: 9px; display: flex; align-items: center; justify-content: center; background: ' + wash,
      found: !!a, letter: !a && !!s.crop.trim(), first: (s.crop.trim()[0] || '').toUpperCase(), src: a ? pic(a) : '', tiny: a ? pic(a, true) : '', label: a ? a.label : s.crop.trim() ? 'No drawing yet, so it shows its letter' : 'Type a crop',
      picks: PICKS.map((p) => ({ name: p[1] || p[0], go: () => this.setState({ crop: p[0], variety: p[1] }) })) };
  }
}"""
    open(f'{OUT}/TryName.dc.html', 'w', encoding='utf-8').write(page('Try a crop and variety', body, script, 956))
    boards['TryName.dc.html'] = {'x': 0, 'y': 0, 'w': 390, 'h': 956, 'title': 'Try a crop and variety', 'page': 'crops', 'is_interactive': True}
    boards['NewBasket.dc.html'] = {'x': 470, 'y': 0, 'w': 390, 'h': 956, 'title': 'The basket, with subtypes', 'page': 'crops', 'is_interactive': True}
    x, y, row = 0, 1100, 0
    for gi, (g, xs) in enumerate(GR.GROUPS):
        f = f'Set{gi + 1:02d}'; h = 84 + -(-len(xs) // 6) * 144 + 12
        tiles = ''.join(f'<div style="display: flex; flex-direction: column; align-items: center; gap: 6px"><div style="width: 96px; height: 88px; border-radius: 16px; background: {k["wash"]}; display: flex; align-items: center; justify-content: center">{art(k, 74)}</div><div style="display: flex; align-items: center; justify-content: center; gap: 4px; height: 34px; width: 104px"><span style="font-size: 13px; line-height: 1.15; font-weight: 500; text-align: center">{esc(k["label"])}</span></div></div>' for k in xs)
        html = f'<div style="width: 700px; height: {h}px; box-sizing: border-box; padding: 24px 20px 12px; background: #FFFFFF; color: #2A1A22; font-family: Gabarito, system-ui, sans-serif"><h1 style="margin: 0 0 20px; font-size: 28px; line-height: 1.2; font-weight: 700">{g}</h1><div style="display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 16px 6px">{tiles}</div></div>'
        open(f'{OUT}/{f}.dc.html', 'w', encoding='utf-8').write(page(g, html, 'class Component extends DCLogic {\nrenderVals() { return {}; }\n}', h, 700))
        if gi and gi % 4 == 0: x, y, row = 0, y + row + 140, 0
        boards[f + '.dc.html'] = {'x': x, 'y': y, 'w': 700, 'h': h, 'title': f'{g} ({len(xs)})', 'page': 'crops'}; x += 780; row = max(row, h)
# ---- Settings, with the Animations switch
def settings(f):
    px = lambda v: f'{v * f:g}px'; h = 844
    row = lambda t, l, end, tag='div', at='': f'<{tag}{at} style="width: 100%; box-sizing: border-box; min-height: 64px; padding: 8px 0; display: flex; align-items: center; gap: 12px; border: 0; border-bottom: 1px solid #F3DED5; background: transparent; text-align: left; font-family: inherit; color: #2A1A22"><span style="flex: 1; min-width: 0"><span style="display: block; font-size: {px(17)}; font-weight: 500; line-height: 1.4">{t}</span><span style="display: block; font-size: {px(14)}; line-height: 1.4; color: #5E4D56">{l}</span></span>{end}</{tag}>'
    chev = '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2A1A22" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 5l7 7-7 7"></path></svg>'
    sw = '<span style="{{track}}"><span style="{{thumb}}"></span></span>'
    body = f'<div style="width: 390px; height: {h}px; box-sizing: border-box; background: #FFFFFF; color: #2A1A22; font-family: Gabarito, system-ui, sans-serif"><div style="display: flex; align-items: center; padding: 12px 16px 0 8px"><span style="width: 48px; height: 48px; display: flex; align-items: center; justify-content: center"><svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="#2A1A22" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M15 5l-7 7 7 7"></path></svg></span><h1 style="margin: 0; font-size: {px(28)}; line-height: 1.2; font-weight: 700">Settings</h1></div><div style="padding: 12px 24px">' + row('Reminders', 'Notifications on', chev) + f'<h2 style="margin: 0; padding: 24px 0 8px; font-size: {px(17)}; line-height: 1.4; font-weight: 700">Animations</h2>' + row('Harvest basket', 'A short animation after you log a harvest.', sw, 'button', ' role="switch" aria-checked="{{on}}" onClick="{{flip}}"') + '<div style="height: 24px"></div>' + row('About Heirloom', 'Version 1.4.0', '') + '</div></div>'
    js = """class Component extends DCLogic {
  constructor(props) { super(props); this.state = { on: true }; }
  renderVals() {
    const on = this.state.on;
    return { on: on, flip: () => this.setState({ on: !on }),
      track: 'flex: none; width: 52px; height: 32px; box-sizing: border-box; border-radius: 999px; border: 2px solid ' + (on ? '#6B2D4A' : '#8A7780') + '; background: ' + (on ? '#6B2D4A' : '#F4EAE6') + '; display: flex; align-items: center; padding: 0 ' + (on ? 2 : 6) + 'px; justify-content: ' + (on ? 'flex-end' : 'flex-start'),
      thumb: 'width: ' + (on ? 24 : 16) + 'px; height: ' + (on ? 24 : 16) + 'px; border-radius: 999px; background: ' + (on ? '#FFFFFF' : '#8A7780') };
  }
}"""
    return page('Settings', body, js, h)
if not TEST:
    for i, (k, f, t) in enumerate((('Settings', 1, 'Settings: turning it off'), ('Settings2x', 2, 'Settings at the largest font'))):
        open(f'{OUT}/{k}.dc.html', 'w', encoding='utf-8').write(settings(f)); boards[k + '.dc.html'] = {'x': 1920 + 480 * i, 'y': 0, 'w': 390, 'h': 844, 'title': t, 'page': 'r2', 'is_interactive': True}
if not TEST:
    json.dump({'v': 3, 'createdOnFiles': {'v': 1, 'at': '2026-12-24T04:30:00Z'}, 'title': 'Harvest celebration ideas', 'launch': {'view': 'canvas', 'page': 'r2'}, 'pages': [{'id': 'r2', 'name': 'Round 2'}, {'id': 'crops', 'name': 'New crops'}, {'id': 'r1', 'name': 'Round 1'}], 'boards': boards, 'order': list(boards), 'notes': json.loads(R('notes.json')), 'designSystems': []}, open(f'{OUT}/canvas.json', 'w'), indent=1, ensure_ascii=False)

# Keep Justin's nudge of the crops note, and the layout the canvas itself saves
if not TEST:
    q = f'{OUT}/canvas.json'; c = json.load(open(q, encoding='utf-8')); c['notes']['crops']['x'] = -570
    c.update(attachments={}, designSystems=[], noteOrder=['how', 'ask', 'main', 'fill', 'hop', 'season', 'card', 'heard', 'ask2', 'n5', 'n6', 'n7', 'n8', 'crops']); v = c.pop('v')
    s = json.dumps(c, ensure_ascii=False, indent=2, sort_keys=True); open(q, 'w', encoding='utf-8').write('{\n  "v": 3,' + s[1:] + '\n')
