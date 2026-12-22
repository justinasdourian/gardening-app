#!/usr/bin/env python3
"""Builds every board from one template and one engine, so a static screen is always a real state of the prototype."""
import json, os
DEFS=open('defs.html').read(); ENG=open('engine.js').read(); OUT='project'
F=lambda n:f'font-size: calc({n}px * var(--fs))'
INK='#2A1A22'; GR='#5E4D56'; PL='#6B2D4A'
def ic(e,sz=None): return f'<div style="{{{{{e}.box}}}}" aria-hidden="true"><sc-if value="{{{{{e}.draw}}}}" hint-placeholder-val="{{{{true}}}}"><svg viewBox="0 0 48 48" style="{{{{{e}.svg}}}}"><use href="{{{{{e}.href}}}}"></use></svg></sc-if><sc-if value="{{{{{e}.seal}}}}" hint-placeholder-val="{{{{false}}}}">{{{{{e}.letter}}}}</sc-if></div>'
def If(c,x,d='false'): return f'<sc-if value="{{{{{c}}}}}" hint-placeholder-val="{{{{{d}}}}}">{x}</sc-if>'
def For(l,a,x,n=2): return f'<sc-for list="{{{{{l}}}}}" as="{a}" hint-placeholder-count="{n}">{x}</sc-for>'
def svg(d,s=22,c=INK): return f'<svg width="{s}" height="{s}" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" style="flex: none"><path d="{d}"></path></svg>'
CHEV=svg('M9 5l7 7-7 7',18); COG="M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-2.8 1.17V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 7.300 19.700l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0-1.17-2.800H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.600 7.300l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 2.800-1.17V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 2.800 1.17l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0 1.170 2.800H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.510 1z"
def cog(c): return f'<button aria-label="Settings" onClick="{{{{toSettings}}}}" style="width: 48px; height: 48px; border: 0; background: none; padding: 0; display: flex; align-items: center; justify-content: center">{svg(COG,26,c)}</button>'
X='M6 6l12 12M18 6L6 18'; BACK='M15 5l-7 7 7 7'
CHECK='M5 12.5l4.5 4.5L19 7.5'; PENCIL='M4 20l1-4.5L16 4.500l3.500 3.500L8.500 19 4 20zM14 6.500l3.500 3.500'; FWD='M9 5l7 7-7 7'
def textbtn(t,go,color=PL,extra=''): return f'<button onClick="{{{{{go}}}}}" style="min-height: 48px; border: 0; background: none; padding: 0 12px; {F(16)}; font-weight: 600; color: {color}; white-space: nowrap; {extra}">{t}</button>'
def primary(t,go): return f'<button onClick="{{{{{go}}}}}" style="width: 100%; min-height: calc(52px * var(--fs)); border: 0; border-radius: 999px; background: {PL}; color: #FFFFFF; {F(17)}; font-weight: 600">{t}</button>'
def sw(e,go,label): return f'<button role="switch" aria-checked="{{{{{e}.on}}}}" aria-label="{label}" onClick="{{{{{go}}}}}" style="{{{{{e}.track}}}}"><span style="{{{{{e}.knob}}}}"></span></button>'
def swrow(t,e,go): return f'<div style="display: flex; align-items: center; justify-content: space-between; gap: 12px; min-height: 48px; {F(16)}"><span>{t}</span>{sw(e,go,t)}</div>'
def h(t,n=18): return f'<div role="heading" aria-level="2" style="{F(n)}; font-weight: 700">{t}</div>'
def seg(l): return f'<div style="display: flex; background: #F4EAE6; border-radius: 999px; padding: 4px">{For(l,"o",chr(60)+"button onClick="+chr(34)+"{{o.pick}}"+chr(34)+" aria-pressed="+chr(34)+"{{o.on}}"+chr(34)+" style="+chr(34)+"{{o.style}}"+chr(34)+">{{o.label}}</button>")}</div>'
def arrow(d,go,l): return f'<button aria-label="{l}" onClick="{{{{{go}}}}}" style="width: 48px; height: 48px; border: 0; background: none; display: flex; align-items: center; justify-content: center; padding: 0">{svg(d)}</button>'
def cal(e,marks=False):
    m=f'{If("c.has",For("c.marks","k",ic("k.icon"),0))}' if marks else ''
    mk=f'<span style="display: flex; align-items: center; justify-content: center">{m}</span><span style="font-size: 12px; line-height: 12px">{{{{c.more}}}}</span>' if marks else ''
    # Marks sit under the number, overlapping slightly so two fit.
    if marks: mk=f'<span style="display: flex; align-items: center; justify-content: center; gap: 1px; height: 18px">{m}{If("c.hasMore",f"""<span style="min-width: 18px; height: 18px; box-sizing: border-box; padding: 0 3px; border-radius: 999px; background: #F4EAE6; color: {INK}; font-size: 12px; line-height: 18px; font-weight: 600; text-align: center">{{{{c.more}}}}</span>""")}</span>'
    day=f'<div style="{{{{c.cell}}}}">{If("c.has",chr(60)+"button aria-label="+chr(34)+"{{c.label}}"+chr(34)+" disabled="+chr(34)+"{{c.off}}"+chr(34)+" onClick="+chr(34)+"{{c.pick}}"+chr(34)+" style="+chr(34)+"{{c.style}}"+chr(34)+"><span>{{c.n}}</span>"+mk+"</button>","true")}</div>'
    return f'''<div><div style="display: flex; align-items: center; justify-content: space-between">{arrow(BACK,e+".prev","Previous month")}<span style="{F(17)}; font-weight: 600">{{{{{e}.title}}}}</span>{arrow(FWD,e+".next","Next month")}</div>
<div style="display: grid; grid-template-columns: repeat(7, 1fr); text-align: center; font-size: calc(13px * var(--fsc)); color: {GR}; padding: 4px 0">{For(e+".heads","q","<span>{{q.h}}</span>",7)}</div>
<div style="display: grid; grid-template-columns: repeat(7, 1fr)">{For(e+".cells","c",day,35)}</div></div>'''
def rnd(sym,go,l): return f'<button aria-label="{l}" onClick="{{{{{go}}}}}" style="flex: none; width: 48px; height: 48px; border-radius: 999px; border: 1.5px solid {PL}; background: #FFFFFF; display: flex; align-items: center; justify-content: center; padding: 0">{svg("M6 12h12" if sym=="-" else "M6 12h12M12 6v12",20,PL)}</button>'
def stepper(label,val,less,more,typ,first='',unit=''):
    return f'''<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 4px 12px"><span style="{F(16)}">{label}</span><div style="display: flex; align-items: center; gap: 8px">{rnd("-",less,"Fewer days")}<input inputmode="numeric" aria-label="{label}" value="{{{{{val}}}}}" onChange="{{{{{typ}}}}}" style="width: calc(56px * var(--fs)); height: 48px; box-sizing: border-box; border: 1.5px solid #8A7880; border-radius: 12px; text-align: center; font-family: inherit; {F(18)}; font-weight: 600; color: {INK}; background: #FFFFFF">{rnd("+",more,"More days")}{f"""<span style="{F(16)}">{unit}</span>""" if unit else ""}</div></div>'''
def field(label,val,ch): return f'<label style="display: flex; flex-direction: column; gap: 4px; {F(14)}; color: {GR}">{label}<input value="{{{{{val}}}}}" onChange="{{{{{ch}}}}}" style="min-height: calc(48px * var(--fs)); box-sizing: border-box; border: 1.5px solid #8A7880; border-radius: 12px; padding: 0 14px; font-family: inherit; {F(17)}; color: {INK}"></label>'
def sheethead(t,sub,go='closeTop'): return f'<div style="display: flex; align-items: flex-start; justify-content: space-between; gap: 8px"><div style="padding-top: 8px"><div role="heading" aria-level="2" style="{F(22)}; font-weight: 700; line-height: 1.15">{t}</div><div style="{F(15)}; color: {GR}; margin-top: 4px">{sub}</div></div><button aria-label="Close" onClick="{{{{{go}}}}}" style="flex: none; width: 48px; height: 48px; margin-right: -12px; border: 0; background: none; display: flex; align-items: center; justify-content: center">{svg(X)}</button></div>'
GRAB='<div style="width: 36px; height: 4px; border-radius: 4px; background: #D9CBD1; align-self: center; flex: none"></div>'
def scrim(go,z): return f'<div onClick="{{{{{go}}}}}" style="position: absolute; inset: 0; z-index: {z}; background: rgba(42,26,34,.45)"></div>'

def act(d,l,go,main=False):
    c='#FFFFFF' if main else INK
    return f'<button onClick="{{{{{go}}}}}" style="flex: 1 1 0; min-width: min-content; min-height: calc(56px * var(--fsc)); border: 0; border-radius: 14px; background: {PL if main else "#FFFFFF"}; padding: 6px 8px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; white-space: nowrap; {F(14)}; font-weight: {600 if main else 400}; color: {c}">{svg(d,22,c)}{l}</button>'
SINGLE=If("r.single",f'''<div style="display: flex; flex-wrap: wrap; gap: 8px">{act(CHECK,"{{r.doLabel}}","r.done",True)}{act(PENCIL,"Edit","r.edit")}{act(X,"{{r.delLabel}}","r.del")}</div><button onClick="{{{{r.see}}}}" style="width: 100%; min-height: 48px; margin-top: 4px; border: 0; background: none; padding: 0 4px; display: flex; align-items: center; justify-content: space-between; text-align: left; {F(16)}; font-weight: 600; color: {PL}">See planting{CHEV}</button>''',"true")
GROUP=If("r.group",For("r.ticks","k",f'''<div style="display: flex; align-items: center; border-top: 1px solid #F4EAE6"><button role="checkbox" aria-checked="{{{{k.on}}}}" onClick="{{{{k.flip}}}}" style="flex: 1; min-width: 0; min-height: 56px; border: 0; background: none; padding: 6px 0; display: flex; align-items: center; gap: 14px; text-align: left; color: {INK}">{If("k.can",f'<span style="{{{{k.box}}}}">{If("k.mark",svg(CHECK,16,"#FFFFFF"),"true")}</span>',"true")}<span><span style="display: block; {F(16)}; font-weight: 600; line-height: 1.2">{{{{k.name}}}}</span><span style="display: block; {F(14)}; color: {GR}">{{{{k.bed}}}}</span></span></button><button aria-label="{{{{k.seeLabel}}}}" onClick="{{{{k.see}}}}" style="flex: none; width: 48px; height: 48px; margin-right: -12px; border: 0; background: none; padding: 0; display: flex; align-items: center; justify-content: center">{CHEV}</button></div>''',2)+If("r.canDone",f'<button onClick="{{{{r.doAll}}}}" style="{{{{r.allStyle}}}}">{{{{r.allLabel}}}}</button>',"true"))
ROW=f'''<div style="{{{{r.wrap}}}}"><button onClick="{{{{r.toggle}}}}" aria-expanded="{{{{r.expanded}}}}" style="{{{{r.head}}}}">{If("r.showDate",f"""<span style="{{{{r.when}}}}"><span style="display: block; {F(14)}; color: {GR}">{{{{r.dow}}}}</span><span style="display: block; {F(16)}; font-weight: 600; white-space: nowrap">{{{{r.date}}}}</span></span>""","true")}{If("r.showIcon",ic("r.icon"),"true")}<span style="flex: 1; min-width: 0"><span style="display: block; {F(17)}; font-weight: 600; line-height: 1.2">{{{{r.title}}}}</span><span style="display: block; {F(14)}; color: {GR}; line-height: 1.3; margin-top: 2px">{{{{r.sub}}}}</span></span></button>{If("r.open",SINGLE+GROUP)}</div>'''
def outl(t,go): return f'<button onClick="{{{{{go}}}}}" style="flex: none; min-height: 48px; border: 1.5px solid {PL}; border-radius: 999px; background: #FFFFFF; padding: 0 20px; {F(16)}; font-weight: 600; color: {PL}; white-space: nowrap">{t}</button>'
IFNEXT=If("sel.hasNext",f'<div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 8px; min-height: 48px; margin-top: 8px"><span style="{F(16)}; font-weight: 600">{{{{sel.next}}}}</span>{If("sel.canDo",outl("{{sel.doLabel}}","sel.done"),"true")}</div>',"true")
IFASK=If("sel.ask",f'<div style="margin-top: 12px"><div style="{F(17)}; font-weight: 600">{{{{sel.question}}}}</div><div style="display: flex; flex-wrap: wrap; gap: 8px; margin-top: 10px">{outl("Yes","sel.yes")}{outl("Another day","sel.other")}</div></div>')
GARDEN=f'''<div style="position: absolute; inset: 0; background: #F7F3E9"><div style="position: absolute; left: 0; right: 0; top: 0; height: 72px; padding: 0 8px 0 20px; display: flex; align-items: center; justify-content: space-between; background: #D63A22; color: #FFFFFF; z-index: 3"><span style="font-size: min(40px, calc(32px * var(--fs))); font-weight: 700">My garden</span>{cog('#FFFFFF')}</div>
{For("beds","b",'<div style="{{b.frame}}"></div><div style="{{b.soil}}"></div><div style="{{b.tag}}">{{b.name}}</div>',5)}
{For("spots","q",f'<button aria-label="{{{{q.aria}}}}" onClick="{{{{q.pick}}}}" style="{{{{q.style}}}}"><span style="font-weight: 600">{{{{q.crop}}}}</span><span style="max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: {GR}">{{{{q.variety}}}}</span>{If("q.hasIcon",ic("q.icon"),"true")}</button>',6)}
{If("hasBar",f'<button onClick="{{{{bar.go}}}}" style="{{{{barStyle}}}}">{ic("bar.icon")}<span style="flex: 1; min-width: 0"><span style="display: block; {F(14)}; color: {GR}">{{{{bar.top}}}}</span><span style="display: block; {F(16)}; font-weight: 600; line-height: 1.25">{{{{bar.main}}}}</span></span>{CHEV}</button>',"true")}
{If("hasSel",f'<div style="position: absolute; left: 0; right: 0; bottom: 0; z-index: 10; background: #FFFFFF; border-radius: 26px 26px 0 0; box-shadow: 0 -2px 16px rgba(42,26,34,.16); padding: 16px 24px 20px"><div style="{F(20)}; font-weight: 700">{{{{sel.crop}}}} <span style="font-weight: 400; color: {GR}">{{{{sel.variety}}}}</span></div><div style="{F(15)}; color: {GR}; margin-top: 4px">{{{{sel.line}}}}</div>{IFNEXT}{IFASK}<div style="display: flex; flex-wrap: wrap; gap: 4px; margin: 8px 0 0 -12px">{textbtn("Details","sel.details")}{textbtn("{{sel.end}}","sel.endGo","#D63A22")}{textbtn("Close","sel.close")}</div></div>')}</div>'''

SEASON=f'''<div style="{{{{page}}}}"><div style="padding: 16px 8px 0 20px; display: flex; align-items: center; justify-content: space-between"><span role="heading" aria-level="1" style="font-size: min(40px, calc(28px * var(--fs))); font-weight: 700">To do</span>{cog(INK)}</div>
<div style="padding: 12px 20px 24px">{seg("views")}
{If("isList",For("groups","g",f'<div style="margin-top: 24px"><div style="display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; margin-bottom: 4px"><span role="heading" aria-level="2" style="{F(18)}; font-weight: 700">{{{{g.title}}}}</span>{If("g.isEarlier",textbtn("Clear reminders","g.clear",PL,"margin-right: -12px"))}</div>{For("g.rows","r",ROW,2)}</div>',4)+For("noDate","n",f'<button onClick="{{{{n.go}}}}" style="width: 100%; min-height: 56px; margin-top: 16px; border: 0; background: none; padding: 0; display: flex; align-items: center; justify-content: space-between; gap: 8px; text-align: left; {F(15)}; color: {GR}">{{{{n.text}}}}{CHEV}</button>',0)+If("hasNone",f'<div style="padding: 40px 0; {F(17)}; line-height: 1.4">Reminders to plant, thin and harvest will appear here after you add a planting.<div style="margin-top: 20px">{primary("Go to garden","toGarden")}</div></div>'),"true")}
{If("isCal",f'<div style="margin: 12px -8px 0">{cal("month",True)}</div><div style="margin-top: 20px"><div role="heading" aria-level="2" style="{F(18)}; font-weight: 700">{{{{dayTitle}}}}</div>{For("onDay","r",ROW,1)}{If("dayEmpty",f"""<div style="padding: 12px 0; {F(16)}; color: {GR}">No reminders this day.</div>""")}</div>')}
</div></div>'''

TABS=If("hasTabs",f'<div style="{{{{tabBar}}}}">{For("tabs","t",chr(60)+"button onClick="+chr(34)+"{{t.go}}"+chr(34)+" style="+chr(34)+"{{t.style}}"+chr(34)+"><span style="+chr(34)+"{{t.pill}}"+chr(34)+"><svg width="+chr(34)+"24"+chr(34)+" height="+chr(34)+"24"+chr(34)+" viewBox="+chr(34)+"0 0 24 24"+chr(34)+" fill="+chr(34)+"none"+chr(34)+" stroke="+chr(34)+INK+chr(34)+" stroke-width="+chr(34)+"1.8"+chr(34)+" stroke-linecap="+chr(34)+"round"+chr(34)+" stroke-linejoin="+chr(34)+"round"+chr(34)+"><path d="+chr(34)+"{{t.d}}"+chr(34)+"></path></svg></span>{{t.label}}</button>",4)}</div>',"true")

def full(title,back,body): return f'<div style="position: absolute; inset: 0; z-index: 8; overflow-y: auto; background: #FFFFFF"><div style="display: flex; align-items: center; gap: 4px; padding: 12px 20px 0 8px"><button aria-label="Back" onClick="{{{{{back}}}}}" style="width: 48px; height: 48px; border: 0; background: none; display: flex; align-items: center; justify-content: center">{svg(BACK)}</button><span role="heading" aria-level="1" style="font-size: min(40px, calc(24px * var(--fs))); font-weight: 700">{title}</span></div><div style="padding: 12px 24px 32px; display: flex; flex-direction: column; gap: 4px">{body}</div></div>'
def link(t,sub,go): return f'<button onClick="{{{{{go}}}}}" style="width: 100%; min-height: 64px; border: 0; border-bottom: 1px solid #F4EAE6; background: none; padding: 10px 0; display: flex; align-items: center; justify-content: space-between; gap: 12px; text-align: left; color: {INK}"><span><span style="display: block; {F(17)}; font-weight: 600">{t}</span><span style="display: block; {F(15)}; color: {GR}; line-height: 1.3; margin-top: 2px">{sub}</span></span>{CHEV}</button>'
SETT=full('Settings','leave',link('Reminders','{{st.sub}}','toRem')+link('About Heirloom','Version 1.2.0','none'))
def onerow(t,sub,go,s,flip,tint): return f'<div style="display: flex; align-items: center; border-bottom: 1px solid #F4EAE6"><button onClick="{{{{{go}}}}}" style="flex: 1; min-width: 0; min-height: 68px; border: 0; background: none; padding: 10px 12px 10px 0; text-align: left; color: {INK}"><span style="display: block; {F(17)}; font-weight: 600">{t}</span><span style="{{{{{tint}}}}}">{sub}</span></button><span style="flex: none; align-self: stretch; margin: 14px 0; border-left: 1px solid #D9CBD1; padding-left: 14px; display: flex; align-items: center">{sw(s,flip,t)}</span></div>'
REMS=full('Reminders','toSettings',f'''{onerow("Notifications","{{st.time}}","st.pickTime","st.sw","st.flip","st.timeTint")}
<div style="margin-top: 24px">{h("Usual reminders",20)}</div>{For("st.usual","t",onerow("{{t.title}}","{{t.line}}","t.go","t.sw","t.flip","t.tint"),4)}
{If("st.changed",'<div style="margin-left: -12px">'+textbtn("Reset to app defaults","st.reset")+'</div>',"false")}
{If("st.hasMine",f'<div style="margin-top: 24px">{h("Your reminders",20)}</div>{For("st.mine","t",link("{{t.title}}","{{t.line}}","t.go"),2)}',"true")}''')
TIME=f'''<div style="position: absolute; inset: 0; z-index: 50; background: rgba(42,26,34,.45); display: flex; align-items: center; justify-content: center; padding: 24px"><div role="dialog" aria-label="Notification time" style="width: 100%; background: #FFFFFF; border-radius: 26px; padding: 24px 20px 12px"><div style="{F(20)}; font-weight: 700">Notification time</div><div style="display: flex; align-items: center; justify-content: center; gap: 12px; margin: 20px 0">{rnd("-","t.less","Earlier")}<span aria-live="polite" style="min-width: calc(80px * var(--fs)); text-align: center; {F(28)}; font-weight: 700">{{{{t.h}}}}</span>{rnd("+","t.more","Later")}</div>{seg("t.half")}<div style="display: flex; justify-content: flex-end; margin-top: 12px">{textbtn("Cancel","t.keep")}{textbtn("Save","t.save")}</div></div></div>'''

PLANT=f'''{scrim("close2",19)}<div style="{{{{sheetA}}}}">{GRAB}<div style="display: flex; gap: 14px; align-items: center">{ic("p.icon")}<div style="flex: 1"><div role="heading" aria-level="2" style="{F(24)}; font-weight: 700; line-height: 1.1">{{{{p.crop}}}}</div><div style="{F(17)}; color: {GR}">{{{{p.variety}}}}</div></div></div>
<div style="display: flex; flex-wrap: wrap; gap: 8px; {F(15)}; font-weight: 600"><span style="background: #DDEBC9; border-radius: 999px; padding: 6px 12px; white-space: nowrap">{{{{p.state}}}}</span>{If("p.isIn",'<span style="background: #F4EAE6; border-radius: 999px; padding: 6px 12px; white-space: nowrap">{{p.when}}</span>',"true")}{If("p.hasCount",'<span style="background: #F4EAE6; border-radius: 999px; padding: 6px 12px; white-space: nowrap">{{p.count}}</span>')}</div>
<div style="{F(15)}; color: {GR}">{{{{p.where}}}}</div>{If("p.hasUp",f'<div style="{F(16)}">{{{{p.up}}}}</div>')}
<div><div style="display: flex; align-items: center; justify-content: space-between">{h("Reminders",20)}{textbtn("Add","p.add",PL,"margin-right: -12px")}</div>
{If("p.hasLast",f'<div style="background: #FFF7F3; border-radius: 18px; padding: 12px 16px 4px; margin: 4px 0 8px">{For("p.last","l",f"""<div style="{F(16)}; line-height: 1.35">{{{{l.text}}}}</div><div style="margin-left: -12px">{textbtn("{{l.label}}","l.use")}</div>""",2)}</div>')}
{For("p.rows","r",f'<button onClick="{{{{r.go}}}}" style="width: 100%; min-height: 56px; border: 0; border-bottom: 1px solid #F4EAE6; background: none; padding: 6px 0; display: flex; align-items: center; gap: 8px; text-align: left; color: {INK}"><span style="flex: 1; display: flex; flex-wrap: wrap; justify-content: space-between; gap: 0 12px"><span style="{F(17)}; font-weight: 600">{{{{r.title}}}}</span><span style="{{{{r.whenStyle}}}}">{{{{r.when}}}}</span></span>{CHEV}</button>',3)}
{swrow("Notify me about this planting","p.sw","p.notify")}</div>
<div>{h("Notes",20)}<div style="margin-top: 8px; min-height: 56px; border: 1.5px solid #8A7880; border-radius: 12px"></div></div>{textbtn("{{p.end}}","p.endGo","#D63A22","align-self: flex-start; margin-left: -12px")}</div>'''

def linerow(t,val,go,extra=''): return f'<button onClick="{{{{{go}}}}}" {extra} style="width: 100%; min-height: 48px; border: 0; background: none; padding: 0; display: flex; align-items: center; gap: 8px; text-align: left; color: {INK}"><span style="flex: 1; display: flex; flex-wrap: wrap; justify-content: space-between; gap: 0 12px; {F(16)}"><span>{t}</span><span style="font-weight: 600; color: {PL}">{val}</span></span>{CHEV}</button>'
EDIT=f'''{scrim("closeTop",29)}<div style="{{{{sheetC}}}}">{GRAB}{sheethead("{{e.title}}","{{e.sub}}")}
{If("e.naming",field("Reminder","e.name","e.rename"))}{If("e.hasModes",seg("e.modes"))}
<div><div style="{F(20)}; font-weight: 600" aria-live="polite">{{{{e.date}}}}</div>{If("e.hasNote",f'<div style="{F(15)}; color: {GR}; margin-top: 2px">{{{{e.note}}}}</div>')}{If("e.hasBack",f'<div style="margin-left: -12px">{textbtn("{{e.back}}","e.useBase")}</div>')}{If("e.hasTook",f'<div style="{F(15)}; line-height: 1.35; margin-top: 8px">{{{{e.took}}}}</div><div style="margin-left: -12px">{textbtn("{{e.useLabel}}","e.useTook")}</div>')}</div>
{If("e.hasChips",f'<div style="display: flex; flex-wrap: wrap; gap: 8px">{For("e.chips","c",chr(60)+"button onClick="+chr(34)+"{{c.pick}}"+chr(34)+" style="+chr(34)+"{{c.style}}"+chr(34)+">{{c.label}}</button>",3)}</div>')}
{If("e.counted",stepper("{{e.daysLabel}}","e.days","e.less","e.more","e.type"))}
{If("e.hasCal",cal("e.cal"),"true")}
<div>{If("e.isHarvest",swrow("Remind me","e.rsw","e.rflip"))}{If("e.canRepeat",linerow("Repeat","{{e.repText}}","e.unfold",'aria-expanded="{{e.openRep}}"')+If("e.openRep",f'<div style="background: #FFF7F3; border-radius: 18px; margin: 4px -12px 8px; padding: 8px 12px 16px; display: flex; flex-direction: column; gap: 12px">{swrow("Repeat this reminder","e.sw","e.flip")}{If("e.rep",stepper("Repeat every","e.every","e.eless","e.emore","e.etype",unit="days")+f"""<div style="{F(15)}; color: {GR}">Until</div>"""+seg("e.until")+If("e.hasUntil",f"""<div style="{F(17)}; font-weight: 600">{{{{e.untilDate}}}}</div>"""+cal("e.ucal")))}</div>'))}{If("e.hasLast",linerow("Last done","{{e.last}}","e.lastGo"))}
{If("e.hasMore",f'<div style="display: flex; flex-wrap: wrap; justify-content: space-between; margin: 0 -12px">{If("e.canDone",textbtn("{{e.doLabel}}","e.done"),"true")}{If("e.hasSkip",textbtn("Skip this one","e.skip"))}{If("e.canDel",textbtn("{{e.delLabel}}","e.del",INK),"true")}</div>',"true")}</div>
<div style="position: sticky; bottom: 0; background: #FFFFFF; margin: 0 -24px; padding: 12px 24px 24px; border-top: 1px solid #F4EAE6"><button onClick="{{{{e.save}}}}" style="{{{{e.saveStyle}}}}">{{{{e.saveLabel}}}}</button></div></div>'''

WHEN=f'''{scrim("closeTop",29)}<div style="{{{{sheetB}}}}">{GRAB}{sheethead("{{w.title}}","{{w.sub}}")}
<div>{For("w.opts","o",f'<button onClick="{{{{o.pick}}}}" style="width: 100%; min-height: calc(56px * var(--fsc)); margin-bottom: 8px; border: 1.5px solid {PL}; border-radius: 18px; background: #FFFFFF; padding: 8px 18px; text-align: left; color: {INK}"><span style="display: block; {F(17)}; font-weight: 600">{{{{o.label}}}}</span>{If("o.hasSub",f"""<span style="display: block; {F(14)}; color: {GR}">{{{{o.sub}}}}</span>""")}</button>',3)}</div>
{If("w.hasCal",cal("w.cal"))}{If("w.was",f'<div style="margin: 0 -12px">{textbtn("Mark not done","w.not")}</div>')}</div>'''

pick=lambda l,a:For(l,a,f'<button onClick="{{{{{a}.go}}}}" style="width: 100%; min-height: 56px; border: 0; border-bottom: 1px solid #F4EAE6; background: none; padding: 6px 0; display: flex; align-items: center; justify-content: space-between; text-align: left; {F(17)}; font-weight: 600; color: {INK}">{{{{{a}.title}}}}{CHEV}</button>')
ADD=f'''{scrim("closeTop",29)}<div style="{{{{sheetB}}}}">{GRAB}{sheethead("Add a reminder","{{a.sub}}")}{If("a.hasMore",f'<div>{pick("a.more","m")}</div>')}{If("a.hasMine",f'<div><div style="{F(15)}; color: {GR}">Your reminders</div>{pick("a.mine","m")}</div>')}{primary("New reminder","a.blank")}</div>'''
USUAL=f'''{scrim("closeTop",29)}<div style="{{{{sheetB}}}}">{GRAB}{sheethead("{{u.title}}","{{u.sub}}")}{If("u.cust",field("Reminder","u.name","u.rename"))}{If("u.show",stepper("{{u.label}}","u.days","u.less","u.more","u.type")+If("u.canRepeat",swrow("Repeat","u.rsw","u.rflip"))+If("u.rep",stepper("Repeat every","u.every","u.eless","u.emore","u.etype",unit="days")),"true")}<div>{primary("Save","u.save")}{If("u.cust",f'<div style="margin: 8px -12px 0">{textbtn("Delete","u.drop","#D63A22")}</div>')}</div></div>'''
DLG=f'''<div style="position: absolute; inset: 0; z-index: 50; background: rgba(42,26,34,.45); display: flex; align-items: center; justify-content: center; padding: 24px"><div role="alertdialog" aria-label="{{{{d.title}}}}" style="width: 100%; background: #FFFFFF; border-radius: 26px; padding: 24px 16px 12px 24px"><div style="{F(20)}; font-weight: 700; padding-right: 8px">{{{{d.title}}}}</div><div style="{F(16)}; line-height: 1.4; color: {GR}; margin: 10px 8px 12px 0">{{{{d.body}}}}</div><div style="{{{{d.stack}}}}">{For("d.acts","b",chr(60)+"button onClick="+chr(34)+"{{b.go}}"+chr(34)+" style="+chr(34)+"{{b.style}}"+chr(34)+">{{b.label}}</button>")}</div></div></div>'''
TOAST=f'<div role="status" style="{{{{toastStyle}}}}"><span style="padding: 8px 0">{{{{toast.text}}}}</span><button onClick="{{{{undo}}}}" style="min-height: 48px; border: 0; background: none; padding: 0 10px; {F(15)}; font-weight: 700; color: #F6C9D3">Undo</button></div>'
NITEM=f"""<div style="border-top: 0 solid #F4EAE6; padding: 8px 0 0"><div style="display: flex; gap: 12px; align-items: center">{ic("n.icon")}<span><span style="display: block; {F(16)}; font-weight: 600; line-height: 1.25">{{{{n.title}}}}</span><span style="display: block; {F(15)}; color: {GR}">{{{{n.body}}}}</span></span></div>{If("n.fresh",'<div style="display: flex; flex-wrap: wrap; margin-left: 40px">'+textbtn("{{n.doLabel}}","n.done")+textbtn("Remind me later","n.later")+'</div>',"true")}{If("n.dn",'<div style="margin-left: 40px">'+textbtn("Undo","n.done")+'</div>')}</div>"""
NOTIF=f'''<div style="position: absolute; inset: 0; background: #E9E1E4; padding: 24px 16px; box-sizing: border-box; overflow-y: auto; display: flex; flex-direction: column; gap: 14px">{For("notes","g",f"""<div><div style="{F(13)}; color: {GR}; padding: 0 0 4px 8px">{{{{g.when}}}}</div><div style="background: #FFFFFF; border-radius: 22px; padding: 6px 16px">{If("g.hasHead",f'<div style="{F(14)}; font-weight: 700; padding-top: 8px">{{{{g.head}}}}</div>')}{For("g.items","n",NITEM,1)}</div></div>""",4)}</div>'''
BODY='\n'.join([If('garden',GARDEN,'true'),If('season',SEASON),TABS,If('settings',SETT),If('remSettings',REMS),If('notifs',NOTIF),If('isPlanting',PLANT),If('isEdit',EDIT),If('isWhen',WHEN),If('isAdd',ADD),If('isUsual',USUAL),If('hasDlg',DLG),If('isTime',TIME),If('hasToast',TOAST)])
TPL='''<!doctype html>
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
</style>
</helmet>
<div style="{{root}}">
<svg width="0" height="0" style="position: absolute" aria-hidden="true"><defs>__DEFS__</defs></svg>
__BODY__
</div>
</x-dc>
<script type="text/x-dc" data-dc-script>
__ENG__
</script>
</body>
</html>
'''
S=['go','todo']; P=lambda x:['planting',x]; ST=['go','remSettings']
B=[ # file, title, steps, w, h, scale, row, live, extra
('Main','Try it: the working prototype. Tap anything',[],390,844,1,0,1,{}),
('Notifications','1. Notifications. Same action, same day arrives as a bundle',[['go','notifs']],390,844,1,0,1,{}),
('Later','1b. Remind me later: the planting opens with its calendar',[['nLater','r3']],390,844,1,0,0,{}),
('Map','2. Garden: next reminder',[],390,844,1,0,0,{}),
('MapSelected','2b. Planting selected: finish the next reminder at the bed',[['sel','tom']],390,844,1,0,0,{}),
('PlantAsk','2c. Planned day has passed: the app asks when she taps it',[['today','2026-07-15'],['sel','bean']],390,844,1,0,0,{}),
('MapFar','2d. Next reminder months away',[['far']],390,844,1,0,0,{}),
('ComingUp','3. To do list: every line starts closed',[S],390,1400,1,1,0,{}),
('RowOpen','3b. Tap a line for its actions',[S],390,844,1,1,0,{'openRow':'r3'}),
('GroupOpen','3c. Same action, same day: mark them done together',[S],390,960,1,1,0,{'openRow':'gFertilize20645'}),
('MonthAway','3d. Nothing marked for a month: today first, Earlier stays short',[['today','2026-08-08'],S],390,844,1,1,0,{}),
('SeasonCalendar','3e. To do calendar',[S,['view','calendar']],390,960,1,1,0,{}),
('BusyDay','3f. 30 reminders on one day',[S,['busy'],['view','calendar']],390,960,1,1,0,{}),
('Empty','3g. Before the first planting',[['empty'],S],390,844,1,1,0,{}),
('When','4. Done, after its day: one tap on the day finishes it',[S,['done','r1']],390,844,1,2,0,{}),
('DoneToast','4b. Done, on time: next one is set',[S,['done',['r5','r17']]],390,844,1,2,0,{}),
('Delete','5. Delete asks first',[S,['ask','delete','r3']],390,844,1,2,0,{'openRow':'r3'}),
('DeleteHarvest','5b. Deleting Harvest keeps the date',[S,['ask','delete','r2']],390,844,1,2,0,{'openRow':'r2'}),
('JustPlanted','6. Just planted: what happened last time',[['today','2026-07-13'],S,['done','r8']],390,960,1,3,0,{}),
('Tomato','6b. Growing: dates only',[P('tom')],390,844,1,3,0,{}),
('Bean','6c. Still planned: timing, not dates',[P('bean')],390,844,1,3,0,{}),
('Harvesting','6d. Harvesting',[['today','2026-08-08'],['done','r7'],P('tom')],390,844,1,3,0,{}),
('Lettuce','6e. Just sown: when it may come up',[P('let')],390,844,1,3,0,{}),
('FeedSheet','7. Edit a repeating reminder: Save stays in reach',[P('tom'),['edit','r5']],390,844,1,4,0,{}),
('RepeatOpen','7b. Repeat opened',[P('tom'),['edit','r5'],['set',{'openRep':True}]],390,1120,1,4,0,{}),
('ThinSheet','7c. Edit Thin: last time is offered, never applied',[P('car'),['edit','r3']],390,844,1,4,0,{}),
('PlannedSheet','7d. Edit timing before it is planted',[P('bean'),['edit','r9']],390,844,1,4,0,{}),
('HarvestSheet','7e. No harvest date yet',[P('pep'),['edit','r18']],390,844,1,4,0,{}),
('AddSheet','8. Add a reminder',[P('car'),['add','car']],390,844,1,4,0,{}),
('NewSheet','8b. New reminder',[P('tom'),['add','tom'],['draft','tom',{'type':'Custom'}]],390,960,1,4,0,{}),
('AppSettings','9. Settings',[['go','settings']],390,844,1,5,0,{}),
('Settings','9b. Reminder settings',[ST],390,844,1,5,0,{'usualChanged':1}),
('ThinOff','9c. Switching one off says what it did',[ST,['type','Thin']],390,844,1,5,0,{}),
('UsualThin','9d. Edit usual timing',[ST,['usual','Thin']],390,844,1,5,0,{}),
('Time','9e. Notification time',[ST,['time']],390,844,1,5,0,{}),
('Reset','9f. Reset asks first',[ST,['ask','reset']],390,844,1,5,0,{'usualChanged':1}),
('ComingUp2x','3 at 2x font',[S],390,2960,2,6,0,{}),
('GroupOpen2x','3c at 2x font',[S],390,1500,2,6,0,{'openRow':'gFertilize20645'}),
('MapSelected2x','2b at 2x font',[['sel','tom']],390,844,2,6,0,{}),
('Map2x','2 at 2x font',[],390,844,2,6,0,{}),
('MonthAway2x','3d at 2x font',[['today','2026-08-08'],S],390,1700,2,6,0,{'openRow':'r2'}),
('When2x','4 at 2x font',[S,['done','r1']],390,844,2,6,0,{}),
('JustPlanted2x','6 at 2x font',[['today','2026-07-13'],S,['done','r8']],390,1500,2,6,0,{}),
('FeedSheet2x','7 at 2x font: Save stays on screen',[P('tom'),['edit','r5']],390,844,2,6,0,{}),
('Settings2x','9b at 2x font',[ST],390,1440,2,6,0,{'usualChanged':1}),
('SeasonCalendar2x','3e at 2x font',[S,['view','calendar']],390,1300,2,6,0,{}),
]
if __name__=='__main__':
    import sys
    if 'test' in sys.argv: B=[('T1','t',[],390,844,1,0,1,{}),('T2','t',[],390,844,2,0,1,{})]; OUT='test'
    boards={};order=[];y=0;rowy={}
    for r in range(7):
        rowy[r]=y; y+=max(b[4] for b in B if b[5+1]==r)+160 if any(b[6]==r for b in B) else 0
    xs={}
    for f,t,go,w,hh,fs,row,live,ex in B:
        cfg={'live':bool(live),'fs':fs,'w':w,'h':hh,'go':go}; cfg.update(ex)
        s=TPL.replace('__TITLE__',t).replace('__BODY__',BODY).replace('__DEFS__',DEFS).replace('__ENG__',ENG.replace('__CFG__',json.dumps(cfg)))
        fn=f+'.dc.html'; open(f'{OUT}/{fn}','w').write(s)
        boards[fn]={'x':xs.get(row,0),'y':rowy[row],'w':w,'h':hh,'title':t}
        if live: boards[fn]['is_interactive']=True
        xs[row]=xs.get(row,0)+w+90; order.append(fn)
    if OUT=='project':
        boards['Permission.dc.html']={'x':xs[5],'y':rowy[5],'w':390,'h':844,'title':'10. Asked once, after the first planting with reminders'}; order.append('Permission.dc.html')
    notes=json.load(open('notes.json')) if os.path.exists('notes.json') else {}
    json.dump({'v':3,'createdOnFiles':{'v':1,'at':'2026-12-21T19:40:00Z'},'title':'Harvest dates and reminders design','launch':{'view':'canvas'},'pages':[],'boards':boards,'order':order,'notes':notes,'designSystems':[]},open(f'{OUT}/canvas.json','w'),indent=1)
