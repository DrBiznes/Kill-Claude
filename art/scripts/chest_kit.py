"""What the chests and the shrines are built from (docs/CHESTS.md 5): one joiner's workshop, so that everything you open or use in a run belongs together.

Boards that lie one pixel deep in a proud metal frame, a lid that rounds in steps, straps with rivets, and a plate with the star that lights up.
Painters take the picture of one face. Same space and signs as crew_models.py.
"""
import json, uuid
from PIL import Image
from crew_models import ROOT, MAT, Bone, Cube, bbmodel, face_img, h, places
from hub_models import BLOCK
from subagents import ASSETS, animations, geo

SIDES=('north','south','east','west')
FACES=(*SIDES,'up','down')
CLEAR=(0,0,0,0)
def ramp(s): return tuple(h(c) for c in s.split())
# Deep, dark, base, light, brightest. Dark ones lean to red or blue and light ones to yellow, or they look like plastic.
PINE=ramp('5B3E22 8C6639 B98C52 D0A768 E4C488'); OAK=ramp('55301A 84502A AF733B C98F50 E0B075'); WALNUT=ramp('24150E 3B2417 573823 6D4A2F 86603F')
IRON=ramp('43474C 666B70 8D9398 B3B9BB DBE0DF'); STEEL=ramp('1B1E24 30343C 4A4F59 6E7580 A2A9B4'); IVORY=ramp('6E7470 9AA19B C7CBC3 E6E8E0 FFFFFF')
CLAY=ramp('6A2D20 984731 C2674A DF8B67 F4B596'); TEAL=ramp('113D40 1C6063 2E8C87 52B5A8 92E0CE'); GOLD=ramp('87480F BD7718 ECAA2C FFD458 FFF1AE')
STONE=ramp('6F665A 958B7D B9AFA0 D0C7B9 E6DFD3'); NIGHT=ramp('11152E 1C2348 2A3566 3D4C86 6378B4'); LACQUER=ramp('3A0E12 5E181C 8C2627 AE3B34 D2604E')
RED=ramp('4E1216 741C1E 9C2B2A B94238 D9694F')

def hash_(*k):
    n=0x9E37
    for v in k: n=((n^(v&0xFFFF))*0x5BD1+0x1B3)&0xFFFFFF; n^=n>>9
    return n
def slope(c,seed=0):
    """The boards of a lid, on its steps: no gaps and no shadow, or a narrow step looks like a hole. Lit along the edge that faces up."""
    def f(im):
        W,H=im.size
        for y in range(H):
            for x in range(W):
                s=hash_((x+hash_(y,seed)%5)//5,y,seed,W)%9; i=3 if y==0 or s in(0,1) else 1 if s==2 else 2
                if H>5 and y%5==4: i=1 if s%2 else 0
                if W>12 and H>2 and x==3+hash_(y//5,seed,W)%(W-6): i=1
                im.putpixel((x,y),tone(c,i))
    return f
def tone(c,i): return c[max(0,min(4,i))]
def wood(c,step=4,upright=False,seed=0,shade=True):
    """Boards with a lit edge and a dark gap, each a little darker or lighter than the next, with grain that runs along them."""
    def f(im):
        W,H=im.size; L,D=(H,W) if upright else (W,H)
        for d in range(D):
            row,k=divmod(d,step); own=(hash_(row,seed,7)%3-1)*(hash_(row,seed)%2)
            joint=3+hash_(row,seed,3)%max(L-6,1) if L>12 and (row+seed)%2 else -1
            for a in range(L):
                streak=hash_((a+hash_(row,k,seed)%5)//(4+hash_(row,k)%3),row,k,seed)%9
                i=2+(streak in(0,1))-(streak in(2,3)) if k else 3-(streak==2)
                if own and k and streak in(4,5): i+=own
                if k==step-1: i=0 if streak%2 else 1
                if a==joint: i=0
                elif joint>=0 and abs(a-joint)==2 and k==1: i=0      # nails
                im.putpixel((d,a) if upright else (a,d),tone(c,i))
        if shade:   # in the shadow of the frame
            for x in range(W):
                for y in(0,H-1):
                    p=im.getpixel((x,y)); im.putpixel((x,y),tone(c,c.index(p)-1) if p in c else p)
            for y in range(H):
                for x in(0,W-1):
                    p=im.getpixel((x,y)); im.putpixel((x,y),tone(c,c.index(p)-1) if p in c else p)
    return f
def metal(c,rivets=0,dull=False):
    """A bar or plate: lit from the top left, dark at the bottom right, with a slanting gleam. `rivets` every so many pixels, and at both ends."""
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                g=(x+y*2+hash_(W,H)%7)%23
                i=2+(g in(4,5) and not dull)
                if min(W,H)>1:
                    if y==0 or x==0: i=3
                    if y==H-1 or x==W-1: i=1
                    if (x,y)==(0,0): i=4
                    if (x,y)==(W-1,H-1): i=0
                elif (x+y)%7==0: i=3
                im.putpixel((x,y),c[i])
        if rivets and min(W,H)>=2:
            L=max(W,H); m=(min(W,H)-1)//2
            for a in {1,L-2,*range(1,L-1,rivets)}:
                if 0<a<L-1:
                    p=(a,m) if W>=H else (m,a); im.putpixel(p,c[4])
                    q=(p[0],p[1]+1)
                    if q[1]<H: im.putpixel(q,c[0])
    return f
def edge(c):
    """The end of a lid: boards under a hoop of metal."""
    def f(im):
        W,H=im.size
        for x in range(W): im.putpixel((x,0),c[3])
        for y in range(1 if H>1 else 0,H):
            for a in(0,1): im.putpixel((a,y),c[3-a]); im.putpixel((W-1-a,y),c[1+a])
    return f
def fill(c): return lambda im: im.paste(h(c) if isinstance(c,str) else c,(0,0,*im.size))
def hollow(c):
    """What you see into: the same boards, in the dark."""
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),c[0] if y%5==4 or hash_((x+y//5*3)//5,y,3)%4==0 or min(x,W-1-x)<1 else c[1])
    return f
def cloth(c):
    """Padded lining with buttons."""
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                a,b=(x+y)%6,(x-y)%6; im.putpixel((x,y),c[3] if a==0 and b==0 else c[0] if a==0 or b==0 else c[2] if (x*3+y*5)%7 else c[1])
    return f
def both(*fs):
    def f(im): [g(im) for g in fs]
    return f
def art(rows,key,x0=None,y0=None):
    """A drawing in letters, in the middle unless told."""
    def f(im):
        W,H=im.size; x=(W-len(rows[0]))//2 if x0 is None else x0; y=(H-len(rows))//2 if y0 is None else y0
        for j,r in enumerate(rows):
            for i,ch in enumerate(r):
                if ch in key and 0<=x+i<W and 0<=y+j<H: im.putpixel((x+i,y+j),key[ch])
    return f
def all_(p,faces=FACES): return {f:p for f in faces}

STAR5=['#.#.#','.###.','##o##','.###.','#.#.#']
STAR7=['#..#..#','.#.#.#.','..###..','###o###','..###..','.#.#.#.','#..#..#']
STAR9=['#...#...#','.#..#..#.','..#.#.#..','...###...','####o####','...###...','..#.#.#..','.#..#..#.','#...#...#']
# The colour each star shines in: the light itself, its heart. Everything in LIT glows.
WHITE=h('FFFFFE')
GLOWS={'cream':h('FFEFB4'),'red':h('FF5A52'),'green':h('7CF09A'),'teal':h('6FF3DC'),'white':h('FFFBE8'),'plain':h('F1E9D6'),'blue':h('9CCBFF')}
LIT={WHITE,*(c for n,c in GLOWS.items() if n!='plain')}
def star(rows,glow): return art(rows,{'#':GLOWS[glow],'o':WHITE})
SOCKET=h('17130F')
def plate(c,rows,glow):
    """The lock: metal round a dark socket, and the star in it."""
    def f(im):
        metal(c)(im); W,H=im.size; im.paste(SOCKET,(1,1,W-1,H-1)); star(rows,glow)(im)
    return f

for n,c in {'pine':PINE,'oakw':OAK,'walnut':WALNUT,'iron2':IRON,'steel2':STEEL,'ivory2':IVORY,'clay2':CLAY,'teal2':TEAL,'gold2':GOLD,'stone2':STONE,'night':NIGHT,'lacquer':LACQUER,'red2':RED}.items(): MAT[n]=(c[2],c[3],c[1],c[3],c[1])
NAME={id(c):n for n,c in {'pine':PINE,'oakw':OAK,'walnut':WALNUT,'iron2':IRON,'steel2':STEEL,'ivory2':IVORY,'clay2':CLAY,'teal2':TEAL,'gold2':GOLD,'stone2':STONE,'night':NIGHT,'lacquer':LACQUER,'red2':RED}.items()}
_seen={}
def M(c,rivets=0,faces=FACES):
    """All faces in this metal. The same call gives the same painters, so that equal boxes share their place on the texture."""
    return _seen.setdefault((id(c),rivets,faces),all_(metal(c,rivets),faces))
def bar(o,sz,c,rivets=0,**more):
    cube=Cube(o,sz,NAME[id(c)],{**M(c,rivets),**more}); return cube

# ---- The parts of a chest --------------------------------------------------------------------------------------------

class Look:
    """Boards, frame, lining. `straps` are where bands of metal run over the front and the lid."""
    def __init__(s,wood_,frame,inside,straps=(),strap=3,post=3,step=4,trim=None,panel=None):
        s.wood,s.frame,s.inside,s.straps,s.strap,s.post,s.step,s.trim=wood_,frame,inside,straps,strap,post,step,trim or frame; s.panel=panel or wood(wood_,step); s.end=both(slope(wood_,1),edge(frame)); s.slope=slope(wood_)
def ring(x0,y,z0,w,k,d,c,t=2,rivets=0):
    """Four bars round a rectangle."""
    return [bar((x0,y,z0),(w,k,t),c,rivets),bar((x0,y,z0+d-t),(w,k,t),c,rivets),bar((x0,y,z0+t),(t,k,d-2*t),c,rivets),bar((x0+w-t,y,z0+t),(t,k,d-2*t),c,rivets)]
def lining(c):
    """A hair inside the bars round it, or the two flicker."""
    c.grow=-.05; return c
def trunk(o,sz,L,caps=True):
    """The lower half: open at the top, hollow, boards one pixel deep between the bars."""
    (x,y,z),(w,k,d)=o,sz; p=L.post; inn=all_(L.inside,(*SIDES,'down')); m=NAME[id(L.wood)]
    out=[Cube((x+1,y,z+1),(w-2,k-1,d-2),m,all_(L.panel),[*SIDES]),lining(Cube((x+2,y+1,z+2),(w-4,k-3,d-4),m,inn,[*SIDES,'down']))]
    out+=ring(x,y+k-2,z,w,2,d,L.frame)+ring(x,y,z,w,2,d,L.frame)
    out+=[bar((a,y+2,b),(p,k-4,p),L.frame) for a in(x,x+w-p) for b in(z,z+d-p)]
    out+=[bar((s,y+2,z),(L.strap,k-4,1),L.trim,4) for s in L.straps]+[bar((s,y+2,z+d-1),(L.strap,k-4,1),L.trim,4) for s in L.straps]
    if caps:
        for a in(x,x+w-4):
            for b in(z,z+d-4): c=bar((a,y,b),(4,3,4),L.trim); c.grow=.35; out.append(c)
    return out
def handles(x,y,z,w,c):
    """A grip on both ends, in the depth of the boards."""
    return [q for a in(x,x+w-1) for q in(bar((a,y,z-3),(1,1,6),c),bar((a,y+1,z-3),(1,1,1),c),bar((a,y+1,z+2),(1,1,1),c))]
def barrel(o,sz,L,tiers):
    """The lid: a bar all round, then steps that get narrower. tiers: (height, how far in from front and back) for the metal; the boards lie one pixel deeper."""
    (x,y,z),(w,k,d)=o,sz; p=L.post; m=NAME[id(L.wood)]
    out=ring(x,y,z,w,2,d,L.frame)+[lining(Cube((x+2,y,z+2),(w-4,2,d-4),m,all_(L.inside,(*SIDES,'up')),[*SIDES,'up']))]
    at=y+2
    for i,(t,n) in enumerate(tiers):
        up=1 if i else 0
        if t-1+up: out.append(Cube((x+1,at-up,z+n+1),(w-2,t-1+up,d-2*n-2),m,all_(L.slope),[*SIDES,'up']))
        for a,b,c in [(x,p,L.frame),(x+w-p,p,L.frame),*[(s,L.strap,L.trim) for s in L.straps]]:
            q=bar((a,at,z+n),(b,t,d-2*n),c,0,**({'west' if a==x else 'east':L.end} if c is L.frame and b==p and a in(x,x+w-p) else {})); q.faces=[*SIDES,'up']; out.append(q)
        at+=t
    assert at==y+k,(at,y+k)
    return out
def star_plate(x,y,z,w,k,c,rows,glow): return Cube((x,y,z),(w,k,1),NAME[id(c)],{**M(c),'north':plate(c,rows,glow)})

# ---- Files ------------------------------------------------------------------------------------------------------------

def pack(bones,sizes=((64,64),(128,64),(128,128),(256,128),(256,256),(512,256),(512,512))):
    """Box UV places on the smallest texture that takes them. Equal boxes share one."""
    first={}
    for b in bones:
        for c in b.c: first.setdefault((tuple(c.sz),c.mat,tuple(sorted((f,id(p)) for f,p in c.paint.items())),tuple(c.faces or ())),[]).append(c)
    todo=sorted(first.values(),key=lambda q:-(q[0].sz[1]+q[0].sz[2]))
    for W,H in sizes:
        used=[0]*H; ok=True      # a bit mask for each row
        for q in todo:
            w,k,d=q[0].sz; bw,bh=2*(w+d)+1,k+d+1; mask=(1<<min(bw,W))-1; spot=None
            if bw>W+1 or bh>H+1: ok=False; break
            for y in range(H-min(bh,H)+1):
                rows=used[y:y+bh]; busy=0
                for r in rows: busy|=r
                for x in range(W-min(bw,W)+1):
                    if not busy>>x&mask: spot=(x,y); break
                if spot: break
            if not spot: ok=False; break
            for j in range(spot[1],min(spot[1]+bh,H)): used[j]|=mask<<spot[0]
            for c in q: c.uv=spot
        if ok: return W,H
    raise ValueError('too much for one texture')
def deliver(name,bones,table,box,reveal=None):
    """.bbmodel, geometry, animations, texture and glow mask of a block."""
    size=pack(bones); tex,glow=Image.new('RGBA',size),Image.new('RGBA',size)
    for b in bones:
        for c in b.c:
            assert all(float(v).is_integer() for v in c.sz),(name,b.n,c.sz)
            for f,(x,y,w,k) in places(c).items():
                if w and k and not (c.faces and f not in c.faces): tex.paste(face_img(c,f),(x,y))
    T,G=tex.load(),glow.load()
    for x in range(size[0]):
        for y in range(size[1]):
            if T[x,y] in LIT: G[x,y]=T[x,y]
    tex.save(BLOCK/f'{name}.png'); glow.save(BLOCK/f'{name}_glowmask.png')
    model=bbmodel(name,bones,table,box,(tex,glow),size); model['geckolib_model_type']='Block'; moves=animations(table)
    if reveal:   # the moment items may rise: a custom instruction key in `open`
        a=next(a for a in model['animations'] if a['name']=='open')
        a['animators']['effects']={'name':'Effects','type':'effect','keyframes':[{'channel':'timeline','data_points':[{'script':'reveal'}],'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,f'killclaude/{name}/reveal')),'time':reveal,'color':-1,'interpolation':'linear'}]}
        moves['animations']['open']['timeline']={str(reveal):'reveal;'}
    (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(model),newline='\n')
    (ASSETS/f'geo/block/{name}.geo.json').write_text(json.dumps(geo(name,bones,box,size),indent='\t')+'\n',newline='\n')
    (ASSETS/f'animations/block/{name}.animation.json').write_text(json.dumps(moves,indent='\t')+'\n',newline='\n')
    print(name,size,sum(len(b.c) for b in bones),'boxes')
