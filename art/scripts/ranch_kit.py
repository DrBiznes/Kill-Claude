"""What the ranch's models are built from (docs/RANCH.md, the batches R, R3 and R4 of docs/ENEMIES.md 8): materials, round things, moves, files,
and pictures of a model without Blockbench. Nothing by itself: ranch_play.py, ranch_kitchen.py, ranch_sewing.py and ranch_clothes.py use it.

A box is B(corner, size, paint). `paint` is a material: it gets the box and gives each side its picture, so boards run along the box. A named
side can have a drawing of its own on top. Boxes may be turned (rot, piv). Blockbench's signs and space, as in crew_models.py: pixels,
front -Z, +x leans back, the model's own left is -X.
"""
import json, math, sys
import numpy as np
from PIL import Image, ImageDraw
from crew_models import MAT, ROOT, TEX, ON, OFF, Bone, Cube, bbmodel, h, places
from next_crew import S, OUT, IN, Q, Z
from subagents import ASSETS, animations, geo
from chest_kit import FACES, SIDES, both, fill, hash_, metal, pack, ramp, tone, wood
from chest_kit import CLAY, GOLD, IRON, IVORY, OAK, PINE, RED, STEEL, STONE, TEAL, WALNUT
from branch_kit import _app, _at, _mul, _turn

CLEAR=(0,0,0,0)
BACK='easeOutBack'
# ---- Colours: deep, dark, base, light, brightest ---------------------------------------------------------------------------
SPRUCE=ramp('3A2614 5A3D21 7C5933 976F43 B58C5B'); BIRCH=ramp('8F7748 B39A66 D3BC87 E6D5A8 F6ECCB')
GREEN=ramp('17382D 21503F 2F6B54 45876C 74AE92'); CREAM=ramp('A3906C CDBB95 EADDBF F6EDD6 FFFBEF'); BRASS=ramp('5F3B12 8E6120 C08F35 E2B658 FBE39A')
TIN=ramp('5B6468 7F8A8F A6B1B4 C7D0D1 EDF2F1'); COPPER=ramp('5C2A1B 8A4529 BC6A43 DB8F63 F4BD93'); VERDI=ramp('2B5A4E 3F7C6C 5D9F8B 83BFA9 B4DECB')
CAST=ramp('16181B 25282C 383C41 4F545A 787E84'); BRICK=ramp('6A3324 8F4A34 B2634A C97D61 E0A489'); MORTAR=h('C9B79C')
LINEN=ramp('9C8E74 C2B596 DDD2B7 EDE5D0 FBF7EA'); PALE=ramp('8E8E8E B0B0B0 D0D0D0 E6E6E6 FFFFFF'); STRAW=ramp('8A6A24 B48E37 D9B451 EDCF77 FBEBAE')
NAVY=ramp('10182C 1A2542 263459 364873 5B6F9E'); YELLOW=ramp('A8740F D79B1C F6C234 FFDB66 FFF0AE'); COAL=ramp('120F10 1E1A1B 2D2829 433C3B 5F5654')
LEATHER=ramp('3E2113 5C3420 80492D A0633F C48A60'); WILLOW=ramp('5E4320 85622F AD8545 CBA764 E6CB92'); SKY=ramp('6A8CA6 90B0C4 B7D0DC D6E6EC F4FBFC')
INK=h('2A1D18')

# ---- Materials: size -> {side: painter} ------------------------------------------------------------------------------------
_made={}
def _once(key,make):
    """The same call gives the same painter, so that equal boxes share one place on the texture."""
    if key not in _made: _made[key]=make()
    return _made[key]
LONG={'up':(0,2),'down':(0,2),'north':(0,1),'south':(0,1),'east':(2,1),'west':(2,1)}   # which axes a side shows, across and down
def ends(c):
    """Sawn wood: rings."""
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                r=max(abs(x-(W-1)/2),abs(y-(H-1)/2)); im.putpixel((x,y),c[1] if r>=max(W,H)/2-.6 else c[3] if int(r)%2 else c[2])
    return f
def lit(c,p):
    """A light edge on top and a dark one below, over whatever p paints in c's tones."""
    def f(im):
        p(im); W,H=im.size
        if H>2:
            for x in range(W):
                for y,d in((0,1),(H-1,-1)):
                    q=im.getpixel((x,y))
                    if q in c: im.putpixel((x,y),tone(c,c.index(q)+d))
    return f
def timber(c,step=4,seed=0,sawn=True):
    """Boards along the longest side of the box, its ends sawn."""
    def of(sz):
        m=max(range(3),key=lambda i:sz[i]); out={}
        for f,(a,b) in LONG.items():
            if m not in(a,b) and sawn and max(sz)>min(sz): out[f]=_once(('end',c),lambda:ends(c))
            else: u=m==b; out[f]=_once(('wood',c,step,seed,u),lambda:lit(c,wood(c,step,u,seed,False)))
        return out
    return of
def plank(c,seed=0): return timber(c,99,seed)      # one board, however wide
def iron(c,rivets=0,dull=False):
    q=_once(('metal',c,rivets,dull),lambda:metal(c,rivets,dull)); return lambda sz:dict.fromkeys(FACES,q)
def smooth(c,gleam=True):
    """Painted wood, enamel, rubber: calm, a light upper edge, a dark lower one, a small gleam."""
    def p(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                i=2
                if min(W,H)>1:
                    if y==0: i=3
                    if y==H-1 or (x==W-1 and W>3 and y): i=1
                    if gleam and H>4 and W>4 and (x,y) in((1,1),(2,1),(1,2)): i=4
                    elif H>6 and W>6 and 0<y<H-1 and hash_(x//3,y//2,W)%19==0: i=3 if y<H/2 else 1
                im.putpixel((x,y),c[i])
    q=_once(('smooth',c,gleam),lambda:p); return lambda sz:dict.fromkeys(FACES,q)
def woven(c):
    """Cloth: a fine weave, hems, a few folds that hang."""
    def p(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                i=2+((x+y)%4==0)-(hash_(x,3)%5==0 and y%3!=0)
                if H>3 and y==H-1: i=1
                if H>3 and y==0: i=3
                im.putpixel((x,y),tone(c,i))
    q=_once(('woven',c),lambda:p); return lambda sz:dict.fromkeys(FACES,q)
def bricks(c,mortar=MORTAR):
    def p(im):
        W,H=im.size
        for y in range(H):
            row,k=divmod(y,4)
            for x in range(W):
                n,j=divmod(x+(4 if row%2 else 0),8); i=2+(hash_(n,row,5)%3-1)*(hash_(n,row)%2)
                im.putpixel((x,y),mortar if k==3 or j==7 else tone(c,i+(k==0)-(k==2 and j>4)))
    q=_once(('brick',c,mortar),lambda:p); return lambda sz:dict.fromkeys(FACES,q)
def bristle(c,down=True):
    """Straw: stalks."""
    def p(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                a,b=(x,y) if down else (y,x); im.putpixel((x,y),tone(c,1+hash_(a,(b+hash_(a,9)%4)//4)%3+(hash_(a,b)%13==0)))
    q=_once(('straw',c,down),lambda:p); return lambda sz:dict.fromkeys(FACES,q)
def basketry(c):
    """Willow over and under."""
    def p(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                over=(x//3+y//2)%2; k=x%3; i=(3 if y%2==0 else 2) if over else (1 if k==1 else 0 if y%2 else 1)
                im.putpixel((x,y),tone(c,i-(over and k==2)))
    q=_once(('basket',c),lambda:p); return lambda sz:dict.fromkeys(FACES,q)
def plain(colour):
    c=h(colour) if isinstance(colour,str) else colour; q=_once(('plain',c),lambda:fill(c)); return lambda sz:dict.fromkeys(FACES,q)

MAT['ranch']=(PINE[2],PINE[3],PINE[1],PINE[3],PINE[1])
def B(o,sz,paint,faces=None,rot=None,piv=None,grow=0,**over):
    """over: north=painter and so on, painted over the material; all4= for the four sides."""
    sz=tuple(int(v) for v in sz); base=dict(paint(sz)); four=over.pop('all4',None)
    if four: over={**{f:four for f in SIDES},**over}
    for f,p in over.items(): base[f]=_once(('both',id(base[f]),id(p)),lambda:both(base[f],p))
    c=Cube(tuple(o),sz,'ranch',base,faces); c.grow=grow
    if rot: c.rot,c.cpiv=tuple(rot),tuple(piv or (a+b/2 for a,b in zip(o,sz)))
    return c
def rows(*r,key,x0=None,y0=None):
    """A drawing in letters over a side, in the middle unless told. '-' makes a hole."""
    def f(im):
        W,H=im.size; x=(W-len(r[0]))//2 if x0 is None else x0; y=(H-len(r))//2 if y0 is None else y0
        for j,line in enumerate(r):
            for i,ch in enumerate(line):
                if 0<=x+i<W and 0<=y+j<H and (ch in key or ch=='-'): im.putpixel((x+i,y+j),CLEAR if ch=='-' else key[ch])
    return f
def card(face,o,r,key):
    """A flat drawing without thickness; what is not in the key is a hole. face: the side one sees it from, or both."""
    fs=[face] if isinstance(face,str) else list(face); w,k=len(r[0]),len(r); a=fs[0]
    sz=(w,k,0) if a in('north','south') else (0,k,w) if a in('east','west') else (w,0,k)
    def draw(flip):
        def f(im):
            im.paste(CLEAR,(0,0,*im.size))
            for j,line in enumerate(r):
                for i,ch in enumerate(line[::-1] if flip else line):
                    if ch in key: im.putpixel((i,j),key[ch])
        return f
    c=Cube(tuple(o),sz,'ranch',{f:draw(i>0) for i,f in enumerate(fs)},fs); return c
def turn(cubes,rot,piv):
    """These boxes, turned together. For boxes that aren't turned yet."""
    for c in cubes: assert not getattr(c,"rot",None); c.rot,c.cpiv=tuple(rot),tuple(piv)
    return cubes
def leaning(bone,*r):
    """A bone that rests turned. Its animations go on top of that."""
    bone.rot=tuple(r); return bone
def mirror(cubes):
    """The same on the other side (x to -x)."""
    out=[]; swap={'east':'west','west':'east'}
    for c in cubes:
        d=Cube((-c.o[0]-c.sz[0],*c.o[1:]),c.sz,c.mat,{swap.get(f,f):q for f,q in c.paint.items()},c.faces and [swap.get(f,f) for f in c.faces]); d.grow=c.grow
        if getattr(c,'rot',None): d.rot=(c.rot[0],-c.rot[1],-c.rot[2]); d.cpiv=(-c.cpiv[0],*c.cpiv[1:])
        out.append(d)
    return out
def pair(cubes): return cubes+mirror(cubes)

# ---- Round things ------------------------------------------------------------------------------------------------------------
PARTS=((1,.40),(.92,.70),(.70,.92),(.40,1))
AX={'x':0,'y':1,'z':2}
def tube(axis,at,D,length,paint,caps='both',parts=PARTS,**over):
    """A round bar in steps along an axis. `at` is the middle of its first end."""
    a=AX[axis]; u,v=[i for i in range(3) if i!=a]; out=[]; seen=set()
    lo={'x':'west','y':'down','z':'north'}[axis]; hi={'x':'east','y':'up','z':'south'}[axis]
    faces=[f for f in FACES if f not in(lo,hi)]+([lo] if caps in('both','low') else [])+([hi] if caps in('both','high') else [])
    def even(k):
        r=max(1,round(D*k)); return r if (r-D)%2==0 else max(r-1,1)
    for i,(p,q) in enumerate(parts):
        s=[0,0,0]; o=[0,0,0]; s[a]=length; s[u]=even(p); s[v]=even(q)
        if tuple(s) in seen: continue
        seen.add(tuple(s)); o[a]=at[a]+.02*i; o[u]=at[u]-s[u]/2; o[v]=at[v]-s[v]/2
        out.append(B(tuple(round(k,3) for k in o),s,paint,faces,**over))
    return out
def octo(axis,at,D,t,paint,n=4,wide=None,start=0,**over):
    """A true round disc: n bars through its middle, each turned on. `at` is the middle of its first end."""
    a=AX[axis]; u,v=[i for i in range(3) if i!=a]; w=wide or max(1,math.ceil(D*math.tan(math.pi/2/n)-.05)); out=[]
    for i in range(n):
        s=[0,0,0]; o=[0,0,0]; s[a]=t; s[u]=w; s[v]=D; o[a]=round(at[a]+.02*i,3); o[u]=at[u]-w/2; o[v]=at[v]-D/2; r=[0,0,0]; r[a]=start+180/n*i
        out.append(B(tuple(o),s,paint,None,tuple(r),tuple(at),**over))
    return out
def hoop(axis,at,D,t,k,paint,n=8,start=0,skip=(),**over):
    """A ring of n plates standing round a middle: k thick outwards, t along the axis."""
    a=AX[axis]; u,v=[i for i in range(3) if i!=a]; w=math.ceil(D*math.tan(math.pi/n)-.05); out=[]
    for i in range(n):
        if i in skip: continue
        s=[0,0,0]; o=[0,0,0]; s[a]=t; s[u]=w; s[v]=k; o[a]=round(at[a]+(.02 if i%2 else 0),3); o[u]=at[u]-w/2; o[v]=at[v]+D/2-k; r=[0,0,0]; r[a]=start+360/n*i
        out.append(B(tuple(o),s,paint,None,tuple(r),tuple(at),**over))
    return out

# ---- Moves: {bone: {channel: [(time, value[, ease])]}} -----------------------------------------------------------------------
CHAN=('rotation','position','scale'); REST={'rotation':Z,'position':Z,'scale':ON}
def rot(*k): return {'rotation':list(k)}
def pos(*k): return {'position':list(k)}
def sca(*k): return {'scale':list(k)}
def osc(length,amp,cycles=1,phase=0,base=(0,0,0)):
    """A sine, on the twentieths of a second. phase in turns."""
    n=max(8,8*cycles); ts=sorted({round(round(length*i/n*20)/20,2) for i in range(n+1)})
    return [(t,tuple(round(b+a*math.sin(2*math.pi*(cycles*t/length+phase)),3) for a,b in zip(amp,base))) for t in ts]
def ring_out(t0,t1,amp,swings,base=(0,0,0),rest=None):
    """Trembles out: swings to and fro, each smaller."""
    out=[]; n=swings*2
    for i in range(1,n+1):
        k=(1-i/n)**1.4*(1 if i%2 else -1); out.append((round(round((t0+(t1-t0)*i/n)*20)/20,2),tuple(round(b+a*k,3) for a,b in zip(amp,base)),S))
    return out
def show(length,*spans):
    """Scale 1 from a to b, else 0, with no frame between."""
    on=lambda t:any(a<=t<b for a,b in spans); ts=sorted({0,length}|{x for a,b in spans for x in(a,b) if 0<x<length}); out=[]
    for t in ts:
        if t>.05 and t<length and on(t)!=on(t-.01): out.append((round(t-.05,2),ON if on(t-.01) else OFF))
        out.append((t,ON if on(t) or (t==length and on(t-.01)) else OFF))
    return out
def blink(length,*ts):
    """Two bones, eyes and eyes_shut."""
    spans=[(t,t+.15) for t in ts]; cuts=[0]+[x for s in spans for x in s]+[length]; return {'eyes_shut':{'scale':show(length,*spans)},'eyes':{'scale':show(length,*zip(cuts[::2],cuts[1::2]))}}
def finish(table,hands_off=(),rest=None):
    """Every channel that one animation moves is keyed in all of them, or something is left over from the one before. rest: {bone: {channel: value}}."""
    used={}; rest=rest or {}
    for _,_,tr in table.values():
        for b,ch in tr.items(): used.setdefault(b,set()).update(c for c,k in ch.items() if k)
    for b,ch in rest.items(): used.setdefault(b,set()).update(ch)
    for b in used: assert b not in hands_off,b
    out={}
    for n,(length,loop,tr) in table.items():
        t2={}
        for b,chs in used.items():
            t2[b]={}
            for c in CHAN:
                if c not in chs: continue
                r=rest.get(b,{}).get(c,REST[c]); k=[(t,tuple(v),*e) for t,v,*e in (tr.get(b,{}).get(c) or [(0,r),(length,r)])]
                assert k[0][0]==0 and k[-1][0]<=length+1e-6,(n,b,c,k)
                if k[-1][0]<length: k.append((length,k[-1][1]))
                assert all(p[0]<q[0] for p,q in zip(k,k[1:])),(n,b,c,k)
                if loop=='loop': assert max(min(abs(p-q)%360,360-abs(p-q)%360) if c=='rotation' else abs(p-q) for p,q in zip(k[0][1],k[-1][1]))<.02,(n,b,c,'does not close',k[0],k[-1])
                t2[b][c]=k
        out[n]=(length,loop,t2)
    return out

# ---- Files -------------------------------------------------------------------------------------------------------------------
GLOW=set()
def glow(c):
    """This colour glows, wherever it is painted."""
    c=h(c) if isinstance(c,str) else c; GLOW.add(c); return c
def painted(bones,size):
    tex=Image.new('RGBA',size)
    for b in bones:
        for c in b.c:
            for f,(x,y,w,k) in places(c).items():
                if w and k and not (c.faces and f not in c.faces): im=Image.new('RGBA',(w,k)); c.paint[f](im); tex.paste(im,(x,y))
    return tex
def mask(tex):
    g=Image.new('RGBA',tex.size); a,b=tex.load(),g.load()
    for x in range(tex.size[0]):
        for y in range(tex.size[1]):
            if a[x,y] in GLOW: b[x,y]=a[x,y]
    return g
def turned(model,bones):
    for g,b in zip(model['groups'],bones):
        if getattr(b,'rot',None): g['rotation']=list(b.rot)
    for e,c in zip(model['elements'],(c for b in bones for c in b.c)):
        if getattr(c,'rot',None): e['rotation'],e['origin']=list(c.rot),list(c.cpiv)
    return model
def geometry(name,bones,box,size):
    g=geo(name,bones,box,size); n=lambda v:int(v) if float(v).is_integer() else round(v,4)
    for o,b in zip(g['minecraft:geometry'][0]['bones'],bones):
        for q,c in zip(o.get('cubes',[]),b.c):
            if getattr(c,'rot',None): q['pivot']=[n(-c.cpiv[0] or 0),n(c.cpiv[1]),n(c.cpiv[2])]; q['rotation']=[n(-c.rot[0] or 0),n(-c.rot[1] or 0),n(c.rot[2])]
    return g
def bounds(bones):
    P=[p for b in bones for c in b.c for p in corners(c)]; return [min(p[i] for p in P) for i in range(3)],[max(p[i] for p in P) for i in range(3)]
def deliver(name,build,table,box,paints=None,glows=False,hands_off=(),rest=None,looks=None):
    """looks: for a model of which code shows one part at a time, {name: the bones hidden in that picture}. build(paint) -> bones. paints: {file ending: paint}, the first is the plain name. Writes .bbmodel, geometry, animations and textures.
    What Blockbench exports afterwards (ranch_blockbench.py) goes over the geometry and the animations."""
    paints=paints or {'':None}; table=finish(table,hands_off,rest); first=None; size=None
    for end,p in paints.items():
        bones=build(p); s=pack(bones,((32,32),(64,32),(64,64),(128,64),(128,128),(256,128),(256,256),(512,256),(512,512)))
        assert size in(None,s); size=s; tex=painted(bones,size); tex.save(TEX/f'{name}{end}.png',optimize=True)
        if glows: g=mask(tex); assert g.getbbox(),f'{name}: nothing glows'; g.save(TEX/f'{name}{end}_glowmask.png',optimize=True)
        if first is None: first=(bones,tex,(tex,g) if glows else (tex,))
    bones,tex,pics=first
    names=[b.n for b in bones]; assert len(set(names))==len(names),names
    for _,_,tr in table.values(): assert not set(tr)-set(names),set(tr)-set(names)
    (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(turned(bbmodel(name,bones,table,box,pics,size),bones)),newline='\n')
    (ASSETS/f'geo/entity/{name}.geo.json').write_text(json.dumps(geometry(name,bones,box,size),indent='\t')+'\n',newline='\n')
    (ASSETS/f'animations/entity/{name}.animation.json').write_text(json.dumps(animations(table),indent='\t')+'\n',newline='\n')
    lo,hi=bounds(bones); print(f"{name}: {size[0]}x{size[1]}, {sum(len(b.c) for b in bones)} boxes, {' x '.join(f'{(b-a)/16:.2f}' for a,b in zip(lo,hi))} blocks, from {[round(v,1) for v in lo]} to {[round(v,1) for v in hi]}")
    LOOKS.mkdir(parents=True,exist_ok=True); (LOOKS/f'{name}.json').write_text(json.dumps(looks or {}))
    if '--look' in sys.argv: look(name,bones,tex,table,looks)
def main(models):
    """python3 <script> [--look] [name ...]"""
    only=[a for a in sys.argv[1:] if not a.startswith('--')]
    for name,make in models.items():
        if not only or name in only: make()

# ---- Pictures without Blockbench ---------------------------------------------------------------------------------------------
def corners(c):
    g=c.grow; lo=[a-g for a in c.o]; hi=[a+b+g for a,b in zip(c.o,c.sz)]; out=[]; R=_turn(c.rot) if getattr(c,'rot',None) else None
    for n in range(8):
        p=[hi[i] if n>>i&1 else lo[i] for i in range(3)]
        if R: q=_app(R,[p[i]-c.cpiv[i] for i in range(3)]); p=[q[i]+c.cpiv[i] for i in range(3)]
        out.append(p)
    return out
# Three corners of each side's picture as bits (x 1, y 2, z 4): upper left, upper right, lower left.
QUAD={'north':(3,2,1),'south':(6,7,4),'east':(7,3,5),'west':(2,6,0),'up':(7,6,3),'down':(5,4,1)}
def posed(bones,tracks,t):
    done={}; out=[]
    for b in bones:
        A,o=done.get(b.p,([[1,0,0],[0,1,0],[0,0,1]],[0,0,0])); r,p,s=(_at(tracks,b.n,c,t,REST[c]) for c in CHAN)
        r=[a+q for a,q in zip(r,getattr(b,'rot',None) or Z)]; M=_mul(A,_turn(r)); M=[[M[i][j]*s[j] for j in range(3)] for i in range(3)]
        q=_app(A,[b.piv[i]+p[i] for i in range(3)]); k=_app(M,b.piv); off=[o[i]+q[i]-k[i] for i in range(3)]; done[b.n]=(M,off)
        for c in b.c: out.append((c,[[v+w for v,w in zip(_app(M,x),off)] for x in corners(c)]))
    return out
def shot(bones,tex,tracks=None,t=0,yaw=30,pitch=20,size=300,frame=None):
    """yaw 0 looks at its front, 90 at its own left side (-x)."""
    T=np.asarray(tex).astype(float); parts=posed(bones,tracks or {},t); y,p=math.radians(yaw),math.radians(pitch)
    fwd=np.array([math.sin(y)*math.cos(p),-math.sin(p),math.cos(y)*math.cos(p)]); right=np.array([-math.cos(y),0,math.sin(y)]); upv=np.cross(right,fwd)
    lo,hi=frame or bounds(bones); mid=(np.array(lo)+np.array(hi))/2; k=size/2/max(np.linalg.norm(np.array(hi)-np.array(lo))/2*.92,1)
    img=np.zeros((size,size,3))+np.array([96,108,96]); depth=np.full((size,size),1e9); light=np.array([.35,.85,-.4]); light/=np.linalg.norm(light)
    def quad(P,u0,v0,w,hh,flat=None,two=False):
        P=[np.array(q,float) for q in P]; n=-np.cross(P[1]-P[0],P[2]-P[0]); L=np.linalg.norm(n)
        if L<1e-6: return
        n=n/L
        if np.dot(n,fwd)>0:
            if not two: return
            n=-n
        s=[np.array([size/2+np.dot(q-mid,right)*k,size/2-np.dot(q-mid,upv)*k,np.dot(q-mid,fwd)]) for q in P]; a,b=s[1]-s[0],s[2]-s[0]; det=a[0]*b[1]-a[1]*b[0]
        if abs(det)<1e-6: return
        c4=[s[0],s[1],s[2],s[1]+b]; X=[c[0] for c in c4]; Y=[c[1] for c in c4]; x0,x1,y0,y1=int(max(0,min(X))),int(min(size-1,max(X)))+1,int(max(0,min(Y))),int(min(size-1,max(Y)))+1
        if x0>=x1 or y0>=y1: return
        gx,gy=np.meshgrid(np.arange(x0,x1)+.5-s[0][0],np.arange(y0,y1)+.5-s[0][1]); uu=(gx*b[1]-gy*b[0])/det; vv=(gy*a[0]-gx*a[1])/det
        ok=(uu>=0)&(uu<1)&(vv>=0)&(vv<1); d=s[0][2]+uu*a[2]+vv*b[2]; D=depth[y0:y1,x0:x1]; ok&=d<D
        if flat is None:
            tx=np.clip((u0+uu*w).astype(int),0,T.shape[1]-1); ty=np.clip((v0+vv*hh).astype(int),0,T.shape[0]-1); col=T[ty,tx]; ok&=col[...,3]>25; col=col[...,:3]
        else: col=np.broadcast_to(np.array(flat,float),(*uu.shape,3))
        sh=.62+.38*max(0,np.dot(n,light))+.06*abs(n[2]); img[y0:y1,x0:x1][ok]=np.clip(col[ok]*sh,0,255); D[ok]=d[ok]
    for i in range(-3,3):
        for j in range(-3,3): quad([(i*16+16,-.05,j*16+16),(i*16,-.05,j*16+16),(i*16+16,-.05,j*16)],0,0,1,1,(120,146,92) if (i+j)%2 else (112,138,86),True)
    for c,P in parts:
        for f,(u,v,w,hh) in places(c).items():
            if w and hh and not (c.faces and f not in c.faces): a,b,d=QUAD[f]; quad([P[a],P[b],P[d]],u,v,w,hh)
    return Image.fromarray(img.astype('uint8'))
LOOKS=ROOT/'build/room-review/ranch-models'
def without(bones,hidden):
    gone=set(hidden); out=[]
    for b in bones:
        if b.n in gone or b.p in gone: gone.add(b.n)
        else: out.append(b)
    return out
def look(name,bones,tex,table,looks=None):
    """A sheet: six sides at rest, each of its looks, then each animation at five moments."""
    every=bones; looks=looks or {}; bones=without(every,next(iter(looks.values()),())); s=380; small=250; W=max(s*3,small*5); more=(len(looks)+4)//5*(small+14)
    sheet=Image.new('RGB',(W,s*2+more+len(table)*(small+14)),(40,40,40)); d=ImageDraw.Draw(sheet)
    tr0=(table.get('idle') or next(iter(table.values())))[2]
    for i,(y,p) in enumerate([(30,15),(-35,30),(90,8),(180,12),(0,5),(215,35)]): sheet.paste(shot(bones,tex,tr0,0,y,p,s),(i%3*s,i//3*s))
    for j,(n,(L,loop,tr)) in enumerate(table.items()):
        y=s*2+more+j*(small+14)
        for i in range(5):
            t=L*(i+.5)/5 if loop=='loop' else L*[.06,.2,.4,.65,.95][i]; sheet.paste(shot(bones,tex,tr,t,30,15,small),(i*small,y+14)); d.text((i*small+4,y+1),f'{n} {t:.2f}',fill=(255,255,255))
    for i,(n,gone) in enumerate(looks.items()):
        x,y=i%5*small,s*2+i//5*(small+14); one=without(every,gone); sheet.paste(shot(one,tex,tr0,0,30,30,small,bounds([b for b in one if b.c])),(x,y+14)); d.text((x+4,y+1),n,fill=(255,255,255))
    sheet.save(LOOKS/f'{name}_sheet.png')
