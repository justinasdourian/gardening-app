# Tries the duplicate seed rules in the tech spec on made-up pairs (T: packet, packet, 1 if a duplicate).
# Prints each wrong answer, then the pairs and the wrong count. Run: python3 seed-match-prototype.py <repo>
import json,re,sys,unicodedata
D=json.load(open(sys.argv[1]+'/shared/src/commonMain/composeResources/files/crop-drawings.json'))
def sing(w):
    if len(w)>3 and w.endswith('ies') and not w.endswith('ookies'): return w[:-3]+'y'
    if w.endswith(('toes','shes','ches','xes')): return w[:-2]
    if len(w)>3 and w.endswith('s') and w[-2] not in 'su': return w[:-1]
    return w
def norm(s):
    s=unicodedata.normalize('NFD',s); s=re.sub("[\u0300-\u036f'’.®™]",'',s).lower()
    return [sing(w) for w in re.sub('[^a-z0-9]+',' ',s).split()]
ph={}
for a in D:
    for m in a['matches']:
        k=' '.join(norm(m)); ph.setdefault(k,[]).append(a)
lab={id(a):' '.join(norm(a['name'])) for a in D}
def known(n):
    p=ph.get(n)
    if not p: return None
    for a in p:
        if lab[id(a)]==n: return a['family']
    f={a['family'] for a in p}
    return p[0]['family'] if len(f)==1 or p[0]['isPlain'] else None
ALIAS={'coriander':'cilantro'}
def family(w):
    w=[ALIAS.get(x,x) for x in w]
    for i in range(len(w)):
        f=known(' '.join(w[i:]))
        if f: return f
    for e in range(len(w)-1,0,-1):
        f=known(' '.join(w[:e]))
        if f: return f
TYPE=set('green bush pole snap shelling dry sweet hot common organic heirloom seed mix f1 hybrid garden early large giant'.split())
def ed(a,b):
    t=[[i+j if i*j==0 else 0 for j in range(len(b)+1)] for i in range(len(a)+1)]
    for i in range(1,len(a)+1):
        for j in range(1,len(b)+1):
            t[i][j]=min(t[i-1][j]+1,t[i][j-1]+1,t[i-1][j-1]+(a[i-1]!=b[j-1]))
            if i>1 and j>1 and a[i-1]==b[j-2] and a[i-2]==b[j-1]: t[i][j]=min(t[i][j],t[i-2][j-2]+1)
    return t[-1][-1]
def eq(a,b): return a==b or (len(a)>=5 and a[0]==b[0] and ed(a,b)<=(2 if min(len(a),len(b))>=8 else 1))
def sub(a,b): return all(any(eq(x,y) for y in b) for x in a)
GEN=set('organic heirloom seed mix f1 hybrid bush pole garden'.split())
def dup(p,q):
    (c1,v1),(c2,v2)=p,q
    al=lambda ws:[ALIAS.get(x,x) for x in ws]
    n1,n2=al(norm(c1)),al(norm(c2)); f1,f2=family(n1),family(n2)
    if f1 and f2:
        if f1!=f2: return False
        P=[set(norm(a['name'])) for a in D if a['family']==f1 and a['isPlain']]
        noun=(set.intersection(*P) if P else set()) or (set(n1)&set(n2))
    else:
        if not(sub(n1,n2) or sub(n2,n1)): return False
        noun=set(n1)&set(n2)
    x1,x2=al(norm(v1)),al(norm(v2))
    if not x1 and not x2: return sub(n1,n2) or sub(n2,n1) or n1==n2
    if not(x1 and x2): x1,x2=n1+x1,n2+x2
    x1=[w for w in x1 if w not in noun]; x2=[w for w in x2 if w not in noun]
    k1=[w for w in x1 if w not in GEN] or x1; k2=[w for w in x2 if w not in GEN] or x2
    if not k1 and not k2: return True
    if not k1 or not k2: return False
    return sub(k1,k2) or sub(k2,k1) or eq(''.join(k1),''.join(k2))
T=[(('Green Bean',''),('Bean',''),1),(('Bean','Provider'),('Bean','Blue Lake'),0),(('Snap pea',''),('Pea',''),1),(('Sage',''),('Salvia',''),0),(('Tomato','Early Girl'),('Tomato','Better Boy'),0),(('Basil','Thai'),('Basil','Genovese'),0),(('Carrot','Danvers 126'),('Carrots','Danvers Half Long'),1),(('Tomatos','Roma'),('Tomato','Roma VF'),1),(('Lettuce','Little Gem'),('Romaine Lettuce','Little Gem'),1),(('Carrots','Nantes Half Long'),('Carrot','Nantes'),1),(('Green Beans','Provider'),('Bean','Provider'),1),(('Basil','Sweet Genovese'),('Basil','Genovese'),1),
(('Bean','Blue Lake Bush'),('Green bean','Blue Lake'),1),(('Tomato','Cherokee Purple'),('Tomatoes','Purple Cherokee'),1),(('Tomato','Cherokee Purple'),('Tomato','Cherokee Green'),0),
(('Cherry tomato','Sungold'),('Tomato','Sun Gold'),1),(('Tomato','Sungold'),('Tomato','Brandywine'),0),(('Eggplant','Black Beauty'),('Zucchini','Black Beauty'),0),
(('Pea','Sugar Snap'),('Snap Pea','Sugar Snap'),1),(('Sweet pea','Old Spice'),('Pea','Old Spice'),0),(('Cilantro',''),('Coriander',''),1),(('Pepper','Jalapeno'),('Jalapeño',''),1),
(('Pepper','Jalapeno'),('Pepper','Habanero'),0),(('Kale','Lacinato'),('Kale','Red Russian'),0),(('Onion','Red'),('Onion','Yellow'),0),
(('Radish','Cherry Belle'),('Radish','Cherry Bell'),1),(('Lettuce','Buttercrunch'),('Lettuce','Butter Crunch'),1),(('Lettuce',''),('Lettuce','Buttercrunch'),0),(('Dill',''),('Dill',''),1),
(('Squash','Zucchini'),('Zucchini',''),1),(('Swiss Chard','Bright Lights'),('Chard','Bright Lights'),1),(('Beet','Detroit Dark Red'),('Beets','Detroit'),1),(('Bush bean',''),('Pole bean',''),0),
(('Pumpkin','Sugar Pie'),('Pumpkin','Jack Be Little'),0),(('Garlic',''),('Garlic chives',''),0),(('Corn','Golden Bantam'),('Sweet corn','Golden Bantam'),1),(('Cucumber','Marketmore 76'),('Cucumber','Marketmore'),1),(('Lettuce','Red Romaine'),('Lettuce','Red Oakleaf'),0)]
bad=0
for a,b,w in T:
    r=dup(a,b)
    if r!=bool(w): bad+=1; print('MISS' if w else 'FALSE',a,b,family(norm(a[0])),family(norm(b[0])))
print(len(T),bad)
