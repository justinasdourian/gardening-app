#!/usr/bin/env python3
"""Builds the shared gardens canvas (template, engine and strings.json are the approved account source; share.* and the START moments in data.js are new): Main is the prototype, every other board is Main started at one moment.
Run: python3 build.py <out> <repo>"""
import json, os, re, sys, datetime
OUT, REPO = sys.argv[1] + '/project', sys.argv[2]; os.makedirs(OUT, exist_ok=True)
R = lambda f: open(f, encoding='utf-8').read()
from build_patch import template, engine
STR = {**json.loads(R('strings.json')), **json.loads(R('share-strings.json'))}; fs = lambda n: f'font-size: var(--f{n})'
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
 'goog': f'min-height: 52px; border: 1px solid #747775; border-radius: 999px; background: #FFFFFF; padding: 0 20px 0 16px; display: flex; align-items: center; justify-content: center; gap: 12px; font-family: "Google Sans", Roboto, sans-serif; {fs(16)}; font-weight: 500; color: #1F1F1F; white-space: nowrap'.replace('"', '&quot;'),
 'shead': f'{fs(22)}; line-height: 1.25; padding: 24px 0 8px'}
svg = lambda d, s=22, c='currentColor': f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><path d="{d}"></path></svg>'
cog = re.search(r"COG = '([^']+)'", R(REPO + '/docs/shipped/harvest-basket/design/build.py'))[1]
M = {'cog': svg(cog, 24, '#FFFFFF'), 'cogink': svg(cog, 24, '#2A1A22'), 'chev': svg('M9 6l6 6-6 6', 20, '#5E4D56'), 'down': svg('M6 9l6 6 6-6', 24, '#FFFFFF'), 'downink': svg('M6 9l6 6 6-6', 20, '#2A1A22'), 'back': svg('M15 5l-7 7 7 7'), 'check': svg('M5 12.500l4.500 4.500L19 7.500', 24, '#6B2D4A'), 'pencil': svg('M4 20l1-4.500L16 4.500l3.500 3.500L8.500 19 4 20z', 22, '#6B2D4A'),
 'rotate': svg('M20 12a8 8 0 1 1-2.500-5.800M20 4v4h-4'), 'move': svg('M4 5h7v14H4zM15 8l4 4-4 4M19 12h-8'), 'bin': svg('M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13'), 'search': svg('M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14zM16 16l4.500 4.500', 22, '#5E4D56'),
 'grab': '<div style="width: 32px; height: 4px; border-radius: 4px; background: #5E4D56; justify-self: center; margin-bottom: 4px"></div>'}
BR = REPO + '/docs/brand/heirloom/'
def art(f, w, h): s = R(BR + f); return re.sub(r'<svg[^>]*viewBox="([^"]+)"[^>]*>', lambda m: f'<svg width="{w}" height="{h}" viewBox="{m[1]}" aria-hidden="true" style="flex: none">', s).strip()
G = lambda n: f'<svg width="{n}" height="{n}" viewBox="0 0 48 48" aria-hidden="true" style="flex: none"><path fill="#EA4335" d="M24 9.500c3.540 0 6.710 1.220 9.210 3.600l6.850-6.850C35.900 2.380 30.470 0 24 0 14.620 0 6.510 5.380 2.560 13.220l7.980 6.190C12.430 13.720 17.740 9.500 24 9.500z"></path><path fill="#4285F4" d="M46.980 24.550c0-1.570-.150-3.090-.380-4.550H24v9.020h12.940c-.580 2.960-2.260 5.480-4.780 7.180l7.730 6c4.510-4.180 7.090-10.360 7.090-17.650z"></path><path fill="#FBBC05" d="M10.530 28.590c-.480-1.450-.760-2.990-.760-4.590s.270-3.140.760-4.590l-7.980-6.190C.920 16.460 0 20.120 0 24c0 3.880.920 7.540 2.560 10.780l7.970-6.190z"></path><path fill="#34A853" d="M24 48c6.480 0 11.930-2.130 15.890-5.810l-7.730-6c-2.150 1.450-4.920 2.300-8.160 2.300-6.260 0-11.570-4.220-13.470-9.910l-7.980 6.190C6.510 42.620 14.620 48 24 48z"></path></svg>'
M.update(mark=art('mark.svg', 88, 81), markbig=art('mark.svg', 120, 110), word=art('wordmark.svg', 153, 84), wordbig=art('wordmark.svg', 240, 132), g=G(20), gbig=G(28), cloud='<svg width="84" height="62" viewBox="0 0 84 62" aria-hidden="true"><path d="M22 57C11 57 3 50 3 40.500 3 31.500 10 25 18.500 24.500 21 12.500 30.500 4 42.500 4 54 4 63 11.500 65.500 22 74.500 22.500 81 29.500 81 39 81 49.500 73.500 57 63 57Z" fill="#FFFFFF" stroke="#2A1A22" stroke-width="3" stroke-linejoin="round"></path><path d="M29 36l9 9 17-18" fill="none" stroke="#5E8F2A" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"></path></svg>', spin=svg('M12 3a9 9 0 1 0 9 9', 22, '#6B2D4A'), ok=svg('M5 12.500l4.500 4.500L19 7.500', 20, '#5E8F2A'), warn=svg('M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7.500v5.500M12 16.500v.010', 20, '#B26B00'))
PPL = 'M9 11.500a3.500 3.500 0 1 0 0-7 3.500 3.500 0 0 0 0 7zM2.500 19.500c0-3.500 3-5.500 6.500-5.500s6.500 2 6.500 5.500M16 5a3.300 3.300 0 0 1 0 6.200M18 14.500c2.200.700 3.500 2.500 3.500 5'
M.update(ppl=svg(PPL, 18), pplw=svg(PPL, 18, '#FFFFFF'), tickw=svg('M5 12.500l4.500 4.500L19 7.500', 18, '#FFFFFF'), alert=svg('M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM12 7.500v5.500M12 16.500v.010', 22, '#B26B00'), tick=svg('M5 12.500l4.500 4.500L19 7.500', 22), pen=svg('M4 20l1-4.500L16 4.500l3.500 3.500L8.500 19 4 20z', 22), ex=svg('M6 6l12 12M18 6L6 18', 22))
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
<link href="https://fonts.googleapis.com/css2?family=Gabarito:wght@400;500;600;700&amp;family=Google+Sans:wght@500&amp;display=swap" rel="stylesheet">
<style>
body{{margin:0}}
button{{font-family:inherit;cursor:pointer}}
input::placeholder{{color:#75656E}}
</style>
</helmet>
'''
TAIL = '\n</script>\n</body>\n</html>\n'
props = {'start': {'editor': None}, 'text': {'editor': None}, 'tall': {'editor': None}, '$preview': {'width': 390, 'height': 844}}
main = HEAD('Shared gardens, clickable') + '<div style="{{root}}">\n<svg width="0" height="0" style="position: absolute" aria-hidden="true"><defs>' + DEFS + '</defs></svg>\n' + expand(template(R('template.html'), R('share.html'))) + "\n</div>\n</x-dc>\n<script type=\"text/x-dc\" data-dc-script data-props='" + json.dumps(props) + "'>\n" + engine(R('engine.js'), R('share.js')).replace('__STR__', json.dumps(STR, ensure_ascii=False)).replace('__DATA__', R('data.js')).replace('__WASH__', json.dumps(WASH)) + TAIL
open(OUT + '/Main.dc.html', 'w', encoding='utf-8').write(main)
ROWS = [
 ('Starting a household', [('Main', 'Start here: Settings, then Household', 'sset'), ('Intro', 'Before she starts', 'intro'), ('IntroNew', 'If she has no account', 'intro0'), ('Setup', 'Her name and what to share', 'setup'), ('Timing', 'Timing suggestions, now its own page', 'tm'), ('Anim', 'Animations, now its own page', 'an'), ('Alone', 'Started, nobody invited yet', 'alone'), ('Send', 'Inviting: the phone’s own share menu', 'send'), ('Sent', 'Waiting for Sam', 'sent'), ('SamJoined', 'Sam joined', 'joinedmsg')]),
 ('Joining', [('WebJoin', 'The link, without Heirloom', 'join'), ('WebIos', 'The link on an iPhone', 'ios'), ('SignIn', 'The link, signed out', 'signin'), ('Join', 'What Sam sees before joining', 'join'), ('JoinPeek', 'Tapping the garden', 'jpeek'), ('JoinSetup', 'His own garden, beside the household’s', 'jsetup'), ('JoinTwo', 'If the household shares two', 'jtwo'), ('JoinDel', 'Deleting his copy', 'jmydel'), ('JoinDeleted', 'Marked for deletion', 'jdel'), ('JoinSeeds', 'Then his seeds', 'jseeds'), ('JoinNew', 'With no garden or seeds: one screen', 'joinfresh'), ('Ask', 'Joined, then one question', 'ask'), ('Landed', 'The shared garden', 'landed'), ('JoinErr', 'No connection', 'joinerr')]),
 ('Links that don’t work', [('BadExp', 'Expired', 'exp'), ('BadUsed', 'Already used', 'used'), ('BadCan', 'Canceled', 'can'), ('BadFull', 'Household is full', 'full'), ('BadIn', 'Already in another household', 'already')]),
 ('Managing the household', [('Page', 'Robin’s page: the owner', 'page'), ('EdPage', 'Sam’s page: an editor', 'edpage'), ('Person', 'Tapping a person', 'person'), ('MkOwner', 'Handing over', 'mkowner'), ('RmPerson', 'Removing someone', 'rmperson'), ('InvSheet', 'Tapping an invitation', 'invsheet'), ('Share', 'Sharing another garden', 'share'), ('EdShare', 'Sam shares a garden', 'edshare'), ('Stop', 'Robin stops sharing', 'stop'), ('RmHist', 'Later: removing a duplicate', 'rmhist'), ('RmHist2', 'With its history', 'rmhist2'), ('FullPage', 'Ten people', 'fullpage', 1100)]),
 ('Notifications', [('Rem', 'Robin’s choices', 'srem', 960), ('RemSam', 'Sam’s choices, same garden', 'sremone', 960), ('Mute', 'One planting turned off', 'smute'), ('Notify', 'On the phone', 'notify')]),
 ('Who did what', [('Details', 'A planting in a shared garden', 'details'), ('DetailsOwn', 'In a garden only she has: no names', 'detown'), ('Map', 'The map', 'map'), ('Pick', 'Your gardens', 'spick'), ('Seeds', 'Seeds', 'sseeds'), ('Todo', 'To do', 'stodo')]),
 ('Offline, or signed out', [('OffMap', 'The map', 'offmap'), ('OffDet', 'A planting', 'offdet'), ('OffTodo', 'To do', 'offtodo'), ('OffSeeds', 'Seeds', 'offseeds'), ('OutMap', 'Signed out', 'outmap'), ('Saving', 'Saving', 'fsave'), ('SaveErr', 'The connection dropped', 'ferr'), ('TodoBusy', 'Marking a reminder done', 'tbusy')]),
 ('When someone else got there first', [('CfGround', 'Sam planted there', 'cground'), ('CfCleared', 'Sam cleared the planting', 'ccleared'), ('CfDone', 'Sam did the reminder', 'cdone'), ('CfNotes', 'Both added notes', 'cnotes')]),
 ('Leaving, and what it changes', [('Leave', 'Sam leaves', 'leave'), ('Next', 'Robin leaves: the next owner first', 'next'), ('LeaveOwn', 'Then she confirms', 'leaveown'), ('End', 'Nobody else in it', 'end'), ('Removed', 'Someone who was removed, once', 'removed'), ('NewOwner', 'The new owner, once', 'newowner'), ('MoveOut', 'Moving a bed out', 'moveout'), ('RmGarden', 'Removing a shared garden', 'rmgarden'), ('SignOut', 'Signing out', 'sout'), ('DelAcct', 'Deleting an account', 'sdel'), ('WebDel', 'The delete-account web page', 'del')]),
 ('Largest text size', [('BigSet', 'Settings', 'sset'), ('BigIntro', 'Before she starts', 'intro'), ('BigSetup', 'What to share', 'setup'), ('BigJoin', 'Before joining', 'join'), ('BigJoinSetup', 'Joining', 'jsetup'), ('BigPage', 'Household', 'page'), ('BigRem', 'Reminders', 'srem'), ('BigDetails', 'A planting', 'details'), ('BigOffMap', 'Offline', 'offmap'), ('BigTodo', 'To do', 'stodo'), ('BigGround', 'Sam planted there', 'cground'), ('BigSeeds', 'His seeds', 'jseeds'), ('BigRmHist', 'Removing a duplicate', 'rmhist2'), ('BigRemove', 'Removing someone', 'rmperson'), ('BigFull', 'Household is full', 'full')]),
]
def web(k, big):
    P = lambda t, s='': f'<p style="margin: 0; font-size: 18px; line-height: 1.55; {s}">{t}</p>'
    if k == 'notify':
        n = lambda t, d, b='', g='Heirloom · My garden · 10:02 AM': f'<div style="background: #FFFFFF; border-radius: 24px; padding: 14px 16px {6 if b else 14}px"><div style="font-size: 13px; color: #5E4D56">{g}</div><div style="font-size: 16px; font-weight: 600; margin-top: 6px">{t}</div><div style="font-size: 15px; color: #5E4D56; margin-top: 2px">{d}</div>' + (f'<div style="display: flex; gap: 24px; margin-top: 4px; font-size: 15px; font-weight: 600; color: #6B2D4A">{"".join(f"<span style={chr(34)}padding: 12px 0{chr(34)}>{x}</span>" for x in b)}</div>' if b else '') + '</div>'
        cap = lambda t: f'<div style="font-size: 17px; font-weight: 600; padding: 0 4px 10px">{t}</div>'
        carrot = 'Nantes Carrot in Root bed'
        return expand(f'<div style="width: 390px; height: 844px; box-sizing: border-box; padding: 40px 14px; background: #F4EAE6; color: #2A1A22; font-family: Gabarito, system-ui, sans-serif; display: flex; flex-direction: column; gap: 36px"><div>{cap("@nf_due@")}{n(carrot, "May be ready to thin.", ["Done", "Remind me later"])}</div><div>{cap("@nf_fail@")}{n("@nf_fail_t@", carrot + ". @nf_fail_d@", ["@again@"])}</div><div>{cap("@nf_dup@")}{n(carrot, STR["cf_done"].replace("{who}", "Sam"))}</div></div>')
    btn = f'<button c="main" style="padding: 0 24px">@w_go@</button>'; num = lambda i, t: f'<div style="display: flex; gap: 14px; align-items: baseline"><span style="font-size: 22px; font-weight: 700; color: #D63A22">{i}</span>{P(t)}</div>'
    f = lambda t: t.replace('{support}', '<a href="#" style="color: #6B2D4A">support@heirloomgarden.app</a>')
    h, body = {'join': (STR['w_title'], P(STR['w_body']) + '<div style="display: grid; gap: 10px">' + num(1, STR['w_1']) + num(2, STR['w_2']) + '</div>' + btn + P(STR['w_have'], 'font-size: 16px; color: #5E4D56')), 'ios': (STR['w_ios_t'], P(STR['w_ios'])), 'del': (STR['web_title'], P(STR['web_body']) + P(STR['w_del']) + '<button c="goog" style="align-self: flex-start; font-size: 16px; padding: 0 24px 0 20px">[[g]]<span>@stop_again_go@</span></button>' + P(STR['web_app']) + P(f(STR['web_help'])) + P(STR['web_keep'], 'font-size: 16px; color: #5E4D56'))}[k]
    return expand(f'<div style="--f17: 18px; width: 390px; height: 844px; box-sizing: border-box; overflow: hidden; background: #FFFFFF; color: #2A1A22; font-family: Gabarito, system-ui, sans-serif; display: flex; flex-direction: column"><div style="display: flex; align-items: center; padding: 16px 20px 0">{art("mark.svg", 48, 44)}{art("wordmark.svg", 113, 62)}</div><div style="flex: 1; padding: 20px 20px; display: flex; flex-direction: column; gap: {14 if k == "del" else 20}px"><h1 style="margin: 0; font-size: {32 if k == "del" else 38}px; line-height: 1.08; font-weight: 700">{h}</h1>{body}</div><div aria-hidden="true" style="background: #E7D7BF; border-top: 6px solid #8B5A2B; height: 22px"></div></div>')
boards, order, notes, y = {}, [], {}, 0
for i, (name, row) in enumerate(ROWS):
    notes[f'row{i}'] = {'x': 0, 'y': y - 250, 'text': name, 'kind': 'title1', 'maxW': 1800}
    for j, b in enumerate(row):
        f, t, start = b[:3]; big = f.startswith('Big'); h = b[3] if len(b) > 3 else 844
        boards[f + '.dc.html'] = {'x': j * 470, 'y': y, 'w': 390, 'h': h, 'title': t, **({} if (f.startswith('Web') or f == 'Notify') else {'is_interactive': True})}; order.append(f + '.dc.html')
        if f == 'Main': continue
        if (f.startswith('Web') or f == 'Notify'): open(f'{OUT}/{f}.dc.html', 'w', encoding='utf-8').write(HEAD(t) + web(start, big) + '</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{"$preview":{"width":390,"height":844}}\'>\nclass Component extends DCLogic { renderVals() { return {}; } }' + TAIL); continue
        open(f'{OUT}/{f}.dc.html', 'w', encoding='utf-8').write(HEAD(t) + f'<div style="width: 390px; height: {h}px; font-family: Gabarito, system-ui, sans-serif"><dc-import name="Main" start="{start}" text="{2 if big else 1}" tall="{h}" hint-size="390px,{h}px"></dc-import></div>\n</x-dc>\n<script type="text/x-dc" data-dc-script data-props=\'{{"$preview":{{"width":390,"height":{h}}}}}\'>\nclass Component extends DCLogic {{ renderVals() {{ return {{}}; }} }}' + TAIL)
    y += max([b[3] if len(b) > 3 else 844 for b in row]) + 400
for k, v in json.loads(R('notes-src.json')).items(): notes[k] = {'x': v[3] if len(v) > 3 else -640, 'y': notes[f'row{v[0]}']['y'] + 250, 'text': v[2], 'w': 560, 'size': 'm', 'fill': v[1]}
json.dump({'v': 3, 'createdOnFiles': {'v': 1, 'at': datetime.datetime.now(datetime.timezone.utc).strftime('%Y-%m-%dT%H:%M:%SZ')}, 'title': 'Shared gardens', 'launch': {'view': 'canvas'}, 'pages': [], 'boards': boards, 'order': order, 'notes': notes, 'designSystems': []}, open(OUT + '/canvas.json', 'w'), ensure_ascii=False, indent=1)
print(len(main), len(boards))
