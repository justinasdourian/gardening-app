#!/usr/bin/env python3
"""Builds the crop timing canvas: Main is the prototype, every other board is Main started at one moment.
Run: python3 build.py <out> <repo>"""
import json, os, re, sys, datetime
OUT, REPO = sys.argv[1] + '/project', sys.argv[2]; os.makedirs(OUT, exist_ok=True)
R = lambda f: open(f, encoding='utf-8').read()
STR = json.loads(R('strings.json')); fs = lambda n: f'font-size: var(--f{n})'
C = {'abs': 'position: absolute', 'scrim': 'position: absolute; inset: 0; width: 100%; border: 0; padding: 0; background: rgba(42,26,34,.45)',
 'sheet': 'position: absolute; left: 0; right: 0; bottom: 0; background: #FFFFFF; border-radius: 26px 26px 0 0; display: flex; flex-direction: column; overflow: hidden',
 'det': f'display: block; {fs(14)}; line-height: 1.4; color: #5E4D56', 't16': f'{fs(16)}; line-height: 1.35', 'b17': f'{fs(17)}; font-weight: 600', 'm17': f'{fs(17)}; font-weight: 500; line-height: 1.3',
 'crop': f'{fs(26)}; font-weight: 700; line-height: 1.15', 'var': f'{fs(17)}; font-weight: 500; line-height: 1.3; color: #5E4D56', 'lab': f'{fs(14)}; font-weight: 600; line-height: 1.4; padding-bottom: 6px',
 'ib': 'flex: none; width: 48px; height: 48px; border: 0; background: none; padding: 0; display: flex; align-items: center; justify-content: center',
 'txt': f'min-height: 48px; border: 0; background: none; padding: 0 10px; {fs(16)}; font-weight: 600; color: #6B2D4A; white-space: nowrap',
 'outl': f'min-height: 48px; border: 1.5px solid #6B2D4A; border-radius: 999px; background: #FFFFFF; padding: 0 20px; {fs(16)}; font-weight: 600; color: #6B2D4A; white-space: nowrap',
 'main': f'width: 100%; min-height: 52px; border: 0; border-radius: 999px; background: #6B2D4A; color: #FFFFFF; {fs(17)}; font-weight: 600; white-space: nowrap',
 'hrow': 'display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; column-gap: 12px',
 'line': 'width: 100%; min-height: 52px; border: 0; background: none; padding: 6px 0; display: flex; align-items: center; gap: 8px; text-align: left; color: #2A1A22',
 'srow': 'width: 100%; min-height: 68px; box-sizing: border-box; border: 0; border-bottom: 1px solid #F3DED5; background: none; padding: 8px 0; display: flex; align-items: center; gap: 16px; text-align: left; color: #2A1A22',
 'shead': f'{fs(22)}; line-height: 1.25; padding: 24px 0 8px', 'notice': f'display: flex; gap: 12px; align-items: flex-start; background: #FFF0CC; color: #4A3000; border-radius: 14px; padding: 12px 14px; {fs(15)}; line-height: 1.35'}
svg = lambda d, s=22, c='#2A1A22', cls='': f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none{cls}"><path d="{d}"></path></svg>'
cog = re.search(r"COG = '([^']+)'", R(REPO + '/docs/shipped/harvest-basket/design/build.py'))[1]
M = {'cog': svg(cog, 24, '#FFFFFF'), 'chev': svg('M9 6l6 6-6 6', 20, '#5E4D56'), 'back': svg('M15 5l-7 7 7 7'), 'fwd': svg('M9 5l7 7-7 7'), 'minus': svg('M6 12h12'), 'plus': svg('M6 12h12M12 6v12'),
 'info': svg('M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 8v5M12 16.500v.01', 22, '#B36B00'), 'spin': svg('M12 3a9 9 0 1 0 9 9', 20, '#6B2D4A', '; animation: spin 1s linear infinite'),
 'grab': '<div style="width: 32px; height: 4px; border-radius: 4px; background: #5E4D56; justify-self: center; margin-bottom: 4px"></div>'}
def expand(s):
    s = re.sub(r'\[\[SWON:([^\]]+)\]\]', r'<button role="switch" aria-checked="true" aria-label="\1" style="flex: none; position: relative; width: 52px; height: 32px; border: 0; border-radius: 999px; background: #6B2D4A"><span style="position: absolute; top: 4px; left: 24px; width: 24px; height: 24px; border-radius: 999px; background: #FFFFFF"></span></button>', s)
    s = re.sub(r'\[\[(\w+)\]\]', lambda m: M[m[1]], s); s = re.sub(r'@(\w+)@', lambda m: STR[m[1]], s)
    s = re.sub(r'c="(\w+)"((?: (?!style=)[\w-]+="[^"]*")*) style="', lambda m: f'{m[2].strip()} style="{C[m[1]]}; ', s)
    return re.sub(r'(?<= )c="(\w+)"', lambda m: f'style="{C[m[1]]}"', s)
ART = {x['name']: x for x in json.loads(R(REPO + '/shared/src/commonMain/composeResources/files/crop-drawings.json'))}
def sym(i, n):
    p = ''.join(f'<path d="{d}" fill="{c if k == "S" else "none"}" stroke="{"#2A1A22" if k == "S" else c}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"></path>' for k, c, w, d in ART[n]['layers'])
    return f'<symbol id="ic-{i}" viewBox="0 0 48 48">{p}</symbol>'
DEFS = ''.join(sym(*x) for x in [('sungold', 'Sungold tomato'), ('brandywine', 'Brandywine tomato'), ('cherokee', 'Cherokee Purple tomato'), ('basil', 'Basil'), ('pepper', 'Pepper'), ('lettuce', 'Red leaf lettuce'), ('radish', 'Radish'), ('garlic', 'Garlic'), ('carrot', 'Carrot')])
DEFS += '<symbol id="ic-cucumber" viewBox="0 0 48 48">' + ''.join(f'<path d="{d}" fill="none" stroke="#2A1A22" stroke-width="2" stroke-dasharray="3 3" stroke-linecap="round"></path>' for k, c, w, d in ART['Cucumber']['layers'] if k == 'S') + '</symbol>'
DEFS += '<symbol id="ic-letter" viewBox="0 0 48 48"><circle cx="24" cy="24" r="17" fill="#FFF7F3" stroke="#2A1A22" stroke-width="2"></circle><text x="24" y="31" text-anchor="middle" font-family="Gabarito" font-weight="700" font-size="20" fill="#2A1A22">G</text></symbol>'
HEAD = lambda t: f'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>{t}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
<link href="https://fonts.googleapis.com/css2?family=Gabarito:wght@400;500;600;700&amp;display=swap" rel="stylesheet">
<style>
body{{margin:0}}
button{{font-family:inherit;cursor:pointer}}
@keyframes spin{{to{{transform:rotate(360deg)}}}}
@media (prefers-reduced-motion:reduce){{*{{animation:none!important}}}}
</style>
</helmet>
'''
TAIL = '\n</script>\n</body>\n</html>\n'
props = {'connection': {'editor': 'enum', 'options': ['Working', 'Slow', 'Offline', 'Service down', 'Daily limit'], 'default': 'Working'}, 'crop': {'editor': 'enum', 'options': ['tomato', 'radish', 'garlic', 'carrot', 'cucumber'], 'default': 'tomato'}, 'start': {'editor': None}, 'text': {'editor': None}, 'tall': {'editor': None}, '$preview': {'width': 390, 'height': 844}}
main = HEAD('Suggest timing, clickable') + '<div style="{{root}}">\n<svg width="0" height="0" style="position: absolute" aria-hidden="true"><defs>' + DEFS + '</defs></svg>\n' + expand(R('template.html')) + "\n</div>\n</x-dc>\n<script type=\"text/x-dc\" data-dc-script data-props='" + json.dumps(props) + "'>\n" + R('engine.js').replace('__STR__', json.dumps(STR, ensure_ascii=False)) + TAIL
open(OUT + '/Main.dc.html', 'w', encoding='utf-8').write(main)
ROWS = [
 ('Asking for timing', [('Main', 'Start here: clickable', 'start', 'tomato'), ('FirstUse', 'The first time only', 'first', 'tomato'), ('ZoneFound', 'Zone found from the ZIP code', 'zip', 'tomato'), ('Loading', 'Waiting, usually under 2 seconds', 'loading', 'tomato'), ('Suggested', 'Suggestions in place', 'done', 'tomato'), ('EditHarvest', 'Opening a suggested date', 'edit', 'tomato'), ('Changed', 'After she changes it', 'changed', 'tomato')]),
 ('Different crops', [('Radish', 'Sown: harvest and thin', 'done', 'radish'), ('Garlic', 'Fertilize on in Settings', 'done', 'garlic'), ('Carrot', 'The packet’s harvest date stays', 'done', 'carrot'), ('Planned', 'Planned crop: days, not dates', 'done', 'cucumber')]),
 ('When there’s no answer', [('Offline', 'Offline', 'offline', 'tomato'), ('Down', 'Service down, or the monthly budget is used up', 'down', 'tomato'), ('Limit', 'Daily limit reached', 'limit', 'tomato'), ('Unknown', 'Crop not recognized', 'unknown', 'gnome'), ('BadZip', 'ZIP code not listed', 'badzip', 'tomato')]),
 ('Zone and Settings', [('PickZone', 'Picking a zone by hand', 'pick', 'tomato'), ('Settings', 'Settings', 'settings', 'tomato'), ('SettingsOff', 'Suggestions turned off', 'off', 'tomato'), ('YourZone', 'Changing the ZIP code later', 'setzone', 'tomato')]),
 ('Largest text size', [('BigTray', 'On the map', 'start', 'tomato'), ('BigFirst', 'The first time', 'first', 'tomato'), ('BigDone', 'Suggestions in place (full length)', 'done', 'tomato', 1040), ('BigOffline', 'Offline (full length)', 'offline', 'tomato', 1040), ('BigPick', 'Picking a zone', 'pick', 'tomato'), ('BigSettings', 'Settings (full length)', 'settings', 'tomato', 1180)]),
]
boards, order, notes, y = {}, [], {}, 0
for i, (name, row) in enumerate(ROWS):
    notes[f'row{i}'] = {'x': 0, 'y': y - 250, 'text': name, 'kind': 'title1', 'maxW': 1800}
    for j, b in enumerate(row):
        f, t, start, crop = b[:4]; big = f.startswith('Big'); h = b[4] if len(b) > 4 else 844
        boards[f + '.dc.html'] = {'x': j * 470, 'y': y, 'w': 390, 'h': h, 'title': t, 'is_interactive': True}; order.append(f + '.dc.html')
        if f == 'Main': continue
        open(f'{OUT}/{f}.dc.html', 'w', encoding='utf-8').write(HEAD(t) + f'<div style="width: 390px; height: {h}px; font-family: Gabarito, system-ui, sans-serif"><dc-import name="Main" start="{start}" crop="{crop}" text="{2 if big else 1}" tall="{h}" hint-size="390px,{h}px"></dc-import></div>\n</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{{"$preview":{{"width":390,"height":{h}}}}}\'>\nclass Component extends DCLogic {{ renderVals() {{ return {{}}; }} }}' + TAIL)
    y += 844 + 400
N = json.loads(R('notes.json')) if os.path.exists('notes.json') else {}
notes.update(N)
json.dump({'v': 3, 'createdOnFiles': {'v': 1, 'at': datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ')}, 'title': 'Crop timing suggestions', 'launch': {'view': 'canvas'}, 'pages': [], 'boards': boards, 'order': order, 'notes': notes, 'designSystems': []}, open(OUT + '/canvas.json', 'w'), ensure_ascii=False, indent=1)
print(len(main), len(boards))
