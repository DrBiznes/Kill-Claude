"""What the models of the finale share (docs/FINALE.md 6): the hub's walls and roofs as surfaces, and room for big textures.

Mecha Grok is drawn at twice the size of everything else: 8 pixels to a block. Whoever shows him scales his models by 2.
"""
from boss_kit import *
import boss_kit

tones('concrete','6F747A','858A91','50545A','7A7F86','50545A')
tones('copper','C0674B','DB8A6C','8F4632','CC7558','8F4632')
tones('verdigris','6FA08C','93BFAC','4C7565','7FAF9B','4C7565')
tones('birchwood','C4A668','DCC48C','977C46','CFB378','977C46')
tones('spruce','7A5A38','96724A','553C22','876541','553C22')
tones('beam','4A3320','624630','2F1F12','563C26','2F1F12')
tones('stone','7E807F','9A9C9A','5A5C5C','8A8C8A','5A5C5C')
tones('plaster','D8CDB4','EDE4D0','AFA285','E2D8C1','AFA285')
tones('marble','CFCFCC','E8E8E4','A3A3A2','DADAD6','A3A3A2')
GLASS,GLASS_L,DIM=h('8FB4C0'),h('C6DEE4'),h('3A4A54')
SIDES4=('north','south','east','west')
def same(f): return {k:f for k in ALL}
def shade(c,k): return tuple(max(0,min(255,round(v*k))) for v in c[:3])+(255,)
def boards(mat,across=False,wide=3,seed=1):
    """Planks of that width, each with a tone of its own. across: they lie over the picture's width."""
    b,l,d,_,_=MAT[mat]
    def f(im):
        W,H=im.size
        for y in range(H):
            for x in range(W):
                n,m=(y,x) if across else (x,y)
                row=n//wide; k=(1,.94,1.05,.98)[noise(row,seed,3)%4]*(1+(noise(m//5,n,seed)-48)/900); cut=(m+noise(row,seed,8)*3)%26==0
                im.putpixel((x,y),shade(d if n%wide==wide-1 or cut else b,k))
    return f
def tiles(mat,s=4,seed=1):
    """Cut copper: plates of that size with a light edge."""
    b,l,d,_,_=MAT[mat]
    def f(im):
        W,H=im.size
        for y in range(H):
            for x in range(W):
                k=1+(noise(x//s,y//s,seed)-48)/520; im.putpixel((x,y),shade(d if x%s==s-1 or y%s==s-1 else l if x%s==0 and y%s==0 else b,k))
    return f
def bricks(mat,w=6,k=3,seed=1):
    b,l,d,_,_=MAT[mat]
    def f(im):
        W,H=im.size
        for y in range(H):
            for x in range(W):
                r=y//k; q=x+(w//2 if r%2 else 0); im.putpixel((x,y),shade(d if y%k==k-1 or q%w==w-1 else b,1+(noise(q//w,r,seed)-48)/420))
    return f
def slab(im):
    """Grok's gray: poured, flat, with a seam and a stain here and there."""
    b,l,d,_,_=MAT['concrete']; W,H=im.size
    for y in range(H):
        for x in range(W): im.putpixel((x,y),shade(b,1+(noise(x//7,y//5,4)-48)/1100))
    for x in range(16,W-3,24): [im.putpixel((x,y),d) for y in range(H)]
    for y in range(16,H-3,24): [im.putpixel((x,y),d) for x in range(W)]
    if W>3 and H>3:
        for x in range(W): im.putpixel((x,0),l); im.putpixel((x,H-1),d)
def window(im,x,y,w=6,k=7,lit=False,frame='beam'):
    im.paste(MAT[frame][0],(x-1,y-1,x+w+1,y+k+1)); im.paste(COLD if lit else GLASS,(x,y,x+w,y+k))
    if not lit:
        for i in range(min(w,k)-1): im.putpixel((x+w-1-i,y+i),GLASS_L)
    im.paste(MAT[frame][2],(x+w//2,y,x+w//2+1,y+k)); im.paste(MAT[frame][2],(x,y+k//2,x+w,y+k//2+1))
def framed(wall,step=16,windows=True,lit=(),top=2,low=2,frame='beam',sill=5):
    """A wall in dark timber, a window in every other field. lit: which windows have a cold lamp behind them."""
    m=MAT[frame]
    def f(im):
        wall(im); W,H=im.size; n=max(1,round(W/step)); at=[round(i*(W-2)/n) for i in range(n+1)]
        im.paste(m[0],(0,0,W,top)); im.paste(m[2],(0,H-low,W,H))
        for x in at: im.paste(m[0],(x,0,x+2,H)); [im.putpixel((x,y),m[1]) for y in range(H)]
        for i,(a,b) in enumerate(zip(at,at[1:])):
            if windows and b-a>=9 and H>=13: w=min(8,b-a-5); window(im,(a+b+2-w)//2,sill,w,min(8,H-9),i in lit,frame)
    return f
def paper_on(f,x,y):
    """The same surface with a work order nailed to it."""
    def g(im): f(im); im.paste(WHITE,(x,y,x+7,y+9)); im.paste(h('9A3A2E'),(x+1,y+1,x+4,y+2)); [im.paste(h('6A6D73'),(x+1,y+k,x+6,y+k+1)) for k in(3,5)]; im.paste(h('9A3A2E'),(x+4,y+7,x+6,y+8))
    return g

def pack(bones,size):
    """Like layout, for hundreds of large boxes: a skyline, tallest first. Two free pixels between them."""
    W,H=size; sky=[0]*W
    for c in sorted((c for b in bones for c in b.c),key=lambda c:(-(c.sz[1]+c.sz[2]),-(c.sz[0]+c.sz[2]))):
        assert all(isinstance(v,int) for v in c.sz),(c.o,c.sz)
        w,k=2*(c.sz[0]+c.sz[2])+1,c.sz[1]+c.sz[2]+1; best=None; x=0
        while x<=W-w:
            y=max(sky[x:x+w])
            if best is None or y<best[0]: best=(y,x)
            x+=1 if y else w
        y,x=best; assert y+k<=H,('the texture is full',size)
        c.uv=(x,y); sky[x:x+w]=[y+k]*w
    return max(sky)
FACES={'west':(0,0),'east':(0,1),'down':(1,0),'up':(1,1),'north':(2,0),'south':(2,1)}
def unflicker(bones,step=.04,joint=()):
    """Two faces in one plane flicker in the game. The smaller box of each such pair grows by a hair until no two share a plane.
    `joint` names two bones that slide past each other at a joint: their sides may share none wherever they lie."""
    of={id(c):b.n for b in bones for c in b.c}
    cubes=sorted((c for b in bones for c in b.c),key=lambda c:-c.sz[0]*c.sz[1]*c.sz[2])
    lo=lambda c,k: c.o[k]-c.grow; hi=lambda c,k: c.o[k]+c.sz[k]+c.grow
    def shares(a,c):
        for f,(ax,end) in FACES.items():
            if any(x.faces is not None and f not in x.faces for x in(a,c)): continue
            if abs((hi(a,ax)-hi(c,ax)) if end else (lo(a,ax)-lo(c,ax)))>step*.6: continue
            if ax==0 and {of[id(a)],of[id(c)]}=={*joint}: return True
            if all(min(hi(a,k),hi(c,k))-max(lo(a,k),lo(c,k))>.1 for k in range(3) if k!=ax): return True
        return False
    for i,c in enumerate(cubes):
        for n in range(12):
            c.grow=round(n*step,2)
            if not any(shares(a,c) for a in cubes[:i]): break
        else: raise SystemExit(f'no room beside its neighbours: {c.o} {c.sz}')
    print('grown by a hair:',sum(c.grow>0 for c in cubes),'at most',max(c.grow for c in cubes))
def deliver_big(name,bones,moves,box,size,lit=(),joint=()):
    unflicker(bones,joint=joint); was=boss_kit.layout; boss_kit.layout=lambda b,s: print(name,'texture used',pack(b,s),'of',s[1],'cubes',sum(len(x.c) for x in b))
    try: boss_kit.deliver(name,bones,moves,box,size,lit)
    finally: boss_kit.layout=was
class Plain(Moves):
    """Animations of something without a face."""
    def __init__(s,rest=None): super().__init__((),rest)
    def add(s,name,length,loop,keys,mood=None,extra=None): super().add(name,length,loop,keys,mood or [('',0)],extra)
    def mood(s,length,spans): return super().mood(length,spans) if s.moods else {}
