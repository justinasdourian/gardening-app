#!/usr/bin/env python3
"""Builds the several-gardens canvas: Main is the prototype, every other board is Main started at one moment.
Run: python3 build.py <out> <repo>"""
import json, os, re, sys, datetime
OUT, REPO = sys.argv[1] + '/project', sys.argv[2]; os.makedirs(OUT, exist_ok=True)
R = lambda f: open(f, encoding='utf-8').read()
STR = json.loads(R('strings.json')); fs = lambda n: f'font-size: var(--f{n})'
C = {'abs': 'position: absolute', 'scrim': 'position: absolute; inset: 0; width: 100%; border: 0; padding: 0; background: rgba(42,26,34,.45)',
 'sheet': 'position: absolute; left: 0; right: 0; bottom: 0; background: #FFFFFF; border-radius: 26px 26px 0 0; display: flex; flex-direction: column; overflow: hidden',
 'title': f'{fs(30)}; font-weight: 700; line-height: 1.2', 'det': f'display: block; {fs(14)}; line-height: 1.4; color: #5E4D56', 't16': f'{fs(16)}; line-height: 1.35', 'b17': f'{fs(17)}; font-weight: 600; line-height: 1.3', 'm17': f'{fs(17)}; font-weight: 500; line-height: 1.3',
 'crop': f'{fs(26)}; font-weight: 700; line-height: 1.15', 'lab': f'{fs(14)}; font-weight: 600; line-height: 1.4; padding-bottom: 6px',
 'ib': 'flex: none; width: 48px; height: 48px; border: 0; background: none; padding: 0; display: flex; align-items: center; justify-content: center',
 'txt': f'min-height: 48px; border: 0; background: none; padding: 0 10px; {fs(16)}; font-weight: 600; color: #6B2D4A; white-space: nowrap',
 'outl': f'min-height: 48px; border: 1.5px solid #6B2D4A; border-radius: 999px; background: #FFFFFF; padding: 0 20px; {fs(16)}; font-weight: 600; color: #6B2D4A; white-space: nowrap',
 'main': f'width: 100%; min-height: 52px; border: 0; border-radius: 999px; background: #6B2D4A; color: #FFFFFF; {fs(17)}; font-weight: 600; white-space: nowrap',
 'act': f'min-width: 80px; min-height: 52px; border: 0; background: none; padding: 6px 8px; display: flex; flex-direction: column; align-items: center; gap: 2px; {fs(13)}; font-weight: 600; color: #6B2D4A; white-space: nowrap',
 'plan': 'flex: none; position: relative; width: 56px; height: 56px; border-radius: 12px; background: #FFF7F3; border: 1px solid #F3DED5; box-sizing: border-box; overflow: hidden',
 'find': f'margin: 12px 0 8px; min-height: 48px; border-radius: 999px; background: #F4EAE6; display: flex; align-items: center; gap: 12px; padding: 0 18px; {fs(16)}; color: #5E4D56',
 'srow': 'width: 100%; min-height: 68px; box-sizing: border-box; border: 0; border-bottom: 1px solid #F3DED5; background: none; padding: 8px 0; display: flex; align-items: center; gap: 16px; text-align: left; color: #2A1A22',
 'shead': f'{fs(22)}; line-height: 1.25; padding: 24px 0 8px'}
svg = lambda d, s=22, c='currentColor': f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><path d="{d}"></path></svg>'
cog = re.search(r"COG = '([^']+)'", R(REPO + '/docs/shipped/harvest-basket/design/build.py'))[1]
M = {'cog': svg(cog, 24, '#FFFFFF'), 'cogink': svg(cog, 24, '#2A1A22'), 'chev': svg('M9 6l6 6-6 6', 20, '#5E4D56'), 'down': svg('M6 9l6 6 6-6', 24, '#FFFFFF'), 'downink': svg('M6 9l6 6 6-6', 20, '#2A1A22'), 'back': svg('M15 5l-7 7 7 7'), 'check': svg('M5 12.500l4.500 4.500L19 7.500', 24, '#6B2D4A'), 'pencil': svg('M4 20l1-4.500L16 4.500l3.500 3.500L8.500 19 4 20z', 22, '#6B2D4A'),
 'rotate': svg('M20 12a8 8 0 1 1-2.500-5.800M20 4v4h-4'), 'move': svg('M4 5h7v14H4zM15 8l4 4-4 4M19 12h-8'), 'bin': svg('M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13'), 'search': svg('M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14zM16 16l4.500 4.500', 22, '#5E4D56'),
 'grab': '<div style="width: 32px; height: 4px; border-radius: 4px; background: #5E4D56; justify-self: center; margin-bottom: 4px"></div>'}
def expand(s):
    s = re.sub(r'\[\[SWON:([^\]]+)\]\]', r'<button role="switch" aria-checked="true" aria-label="\1" style="flex: none; position: relative; width: 52px; height: 32px; border: 0; border-radius: 999px; background: #6B2D4A"><span style="position: absolute; top: 4px; left: 24px; width: 24px; height: 24px; border-radius: 999px; background: #FFFFFF"></span></button>', s)
    s = re.sub(r'\[\[(\w+)\]\]', lambda m: M[m[1]], s); s = re.sub(r'@(\w+)@', lambda m: STR[m[1]], s)
    s = re.sub(r'(?<= )c="(\w+)"((?: (?!style=)[\w-]+="[^"]*")*) style="', lambda m: f'{m[2].strip()} style="{C[m[1]]}; ', s)
    return re.sub(r'(?<= )c="(\w+)"', lambda m: f'style="{C[m[1]]}"', s)
ART = {x['name']: x for x in json.loads(R(REPO + '/shared/src/commonMain/composeResources/files/crop-drawings.json'))}
ICONS = {'cherokee': 'Cherokee Purple tomato', 'brandywine': 'Brandywine tomato', 'krim': 'Tomato', 'sungold': 'Sungold tomato', 'shishito': 'Shishito', 'basil': 'Basil', 'thai': 'Thai basil', 'zucchini': 'Zucchini', 'kale': 'Lacinato kale', 'carrot': 'Carrot', 'bean': 'Bean', 'pea': 'Snap pea', 'corn': 'Rainbow corn', 'potato': 'Yellow potato', 'garlic': 'Garlic', 'squash': 'Squash', 'lettuce': 'Butterhead lettuce', 'radish': 'Radish'}
def sym(i, n):
    p = ''.join(f'<path d="{d}" fill="{c if k == "S" else "none"}" stroke="{"#2A1A22" if k == "S" else c}" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"></path>' for k, c, w, d in ART[n]['layers'])
    return f'<symbol id="ic-{i}" viewBox="0 0 48 48">{p}</symbol>'
def plan(i, n): return f'<symbol id="ic-{i}-plan" viewBox="0 0 48 48">' + ''.join(f'<path d="{d}" fill="none" stroke="#2A1A22" stroke-width="2" stroke-dasharray="3 3" stroke-linecap="round"></path>' for k, c, w, d in ART[n]['layers'] if k == 'S') + '</symbol>'
OLD = R(REPO + '/docs/shipped/harvest-logging/design/defs.html')
DEFS = ''.join(sym(*x) for x in ICONS.items()) + plan('pea', 'Snap pea') + plan('garlic', 'Garlic') + ''.join(re.search(rf'<symbol id="{i}".*?</symbol>', OLD, re.S)[0] for i in ('tab-seeds', 'tab-garden', 'tab-todo', 'tab-history', 'calyx'))
WASH = {i: ART[n]['wash'] for i, n in ICONS.items()}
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
input::placeholder{{color:#75656E}}
</style>
</helmet>
'''
TAIL = '\n</script>\n</body>\n</html>\n'
props = {'start': {'editor': None}, 'text': {'editor': None}, 'tall': {'editor': None}, '$preview': {'width': 390, 'height': 844}}
main = HEAD('Several gardens, clickable') + '<div style="{{root}}">\n<svg width="0" height="0" style="position: absolute" aria-hidden="true"><defs>' + DEFS + '</defs></svg>\n' + expand(R('template.html')) + "\n</div>\n</x-dc>\n<script type=\"text/x-dc\" data-dc-script data-props='" + json.dumps(props) + "'>\n" + R('engine.js').replace('__STR__', json.dumps(STR, ensure_ascii=False)).replace('__DATA__', R('data.js')).replace('__WASH__', json.dumps(WASH)) + TAIL
open(OUT + '/Main.dc.html', 'w', encoding='utf-8').write(main)
ROWS = [
 ('One garden: almost nothing changes', [('Main', 'Start here: clickable', 'one'), ('OneSettings', 'Settings: one new row', 'settings'), ('OneSheet', 'Tapping Gardens', 'pickone')]),
 ('Adding and switching', [('Add', 'Add a garden', 'add'), ('Empty', 'The new garden, ready for its first bed', 'empty'), ('Two', 'Two gardens: the name opens the list', 'two'), ('Pick', 'Switching', 'pick'), ('Plot', 'After switching', 'plot'), ('Taken', 'A name that’s taken', 'taken')]),
 ('The other tabs, with two gardens', [('Todo', 'To do: every garden, each named', 'todo'), ('TodoPick', 'Choosing one garden', 'todopick'), ('TodoPlot', 'To do for one garden', 'todoplot'), ('TodoNone', 'A garden with nothing to do', 'todonone'), ('History', 'History: every garden', 'history'), ('HistPick', 'History also lists gardens she removed', 'histpick'), ('HistPlot', 'History for one garden', 'histplot'), ('Seeds', 'Seeds: one list, unchanged', 'seeds'), ('Notify', 'Notifications name the garden', None), ('TwoSettings', 'Settings: the ZIP code moves to each garden', 'settingstwo')]),
 ('Signing in on a phone that already has a garden', [('Signed', 'Both gardens are kept', 'signed'), ('SignedMany', 'Several gardens on both sides', 'signedmany'), ('Stray', 'The phone’s garden: tap Garden to move the bed', 'stray'), ('Move', 'Moving a bed to another garden', 'move'), ('Moved', 'It lands on open ground, ready to drag', 'moved'), ('Other', 'The phone’s gardens are in another account', 'other'), ('Lost', 'Rare: the same garden changed on two phones', 'lost')]),
 ('Renaming and removing', [('Edit', 'Edit garden', 'edit'), ('Remove', 'Removing a garden with crops', 'remove'), ('RemovePast', 'Nothing growing, but it has history', 'removepast'), ('RemoveNew', 'Removing one where nothing was planted', 'removenew'), ('Full', 'An 11th garden', 'full')]),
 ('Largest text size', [('BigTwo', 'On the map', 'two'), ('BigLong', 'The longest name', 'long'), ('BigPick', 'Switching', 'pick'), ('BigAdd', 'Add a garden', 'taken'), ('BigTodo', 'To do (full length)', 'todo', 1300), ('BigFilter', 'To do for one garden', 'todolong'), ('BigFilterPick', 'Choosing one garden', 'histpick'), ('BigSigned', 'After signing in', 'signed'), ('BigStray', 'Editing a bed', 'stray'), ('BigRemove', 'Removing a garden', 'remove'), ('BigLost', 'Changed on two phones', 'lost')]),
]
boards, order, notes, y = {}, [], {}, 0
for i, (name, row) in enumerate(ROWS):
    notes[f'row{i}'] = {'x': 0, 'y': y - 250, 'text': name, 'kind': 'title1', 'maxW': 1800}
    for j, b in enumerate(row):
        f, t, start = b[:3]; big = f.startswith('Big'); h = b[3] if len(b) > 3 else 844
        boards[f + '.dc.html'] = {'x': j * 470, 'y': y, 'w': 390, 'h': h, 'title': t, **({'is_interactive': True} if start else {})}; order.append(f + '.dc.html')
        if f == 'Main': continue
        if f == 'Notify': open(f'{OUT}/{f}.dc.html', 'w', encoding='utf-8').write(HEAD(t) + R('notify.html').replace('[[tomato]]', re.sub(r'<symbol[^>]*>|</symbol>', '', sym('t', 'Tomato'))) + '</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{"$preview":{"width":390,"height":844}}\'>\nclass Component extends DCLogic { renderVals() { return {}; } }' + TAIL); continue
        open(f'{OUT}/{f}.dc.html', 'w', encoding='utf-8').write(HEAD(t) + f'<div style="width: 390px; height: {h}px; font-family: Gabarito, system-ui, sans-serif"><dc-import name="Main" start="{start}" text="{2 if big else 1}" tall="{h}" hint-size="390px,{h}px"></dc-import></div>\n</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{{"$preview":{{"width":390,"height":{h}}}}}\'>\nclass Component extends DCLogic {{ renderVals() {{ return {{}}; }} }}' + TAIL)
    y += 844 + 400
if os.path.exists('notes.json'): notes.update(json.loads(R('notes.json')))
json.dump({'v': 3, 'createdOnFiles': {'v': 1, 'at': datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ')}, 'title': 'Several gardens', 'launch': {'view': 'canvas'}, 'pages': [], 'boards': boards, 'order': order, 'notes': notes, 'designSystems': []}, open(OUT + '/canvas.json', 'w'), ensure_ascii=False, indent=1)
print(len(main), len(boards))
