"""What the storybook's bosses share: its blocks' own pictures as surfaces, and boxes that share a picture."""
from branch_kit import *
from branch_kit import _at
from PIL import ImageDraw

BLOCKS=ASSETS/'textures/block'
_tiles={}
def tile(name):
    if name not in _tiles: im=Image.open(BLOCKS/f'{name}.png').convert('RGBA'); _tiles[name]=im.crop((0,0,16,16))
    return _tiles[name]
def block(name,dx=0,dy=0,k=1,edge=None):
    """The block's picture over the whole face, from that corner of it. edge: a line round it."""
    def f(im):
        t=tile(name); W,H=im.size
        for y in range(H):
            for x in range(W): im.putpixel((x,y),shade(t.getpixel(((x+dx)%16,(y+dy)%16)),k))
        if edge and W>2 and H>2: ImageDraw.Draw(im).rectangle((0,0,W-1,H-1),outline=h(edge))
    return f
def all_of(name,dx=0,dy=0,edge=None):
    """Lit from above like the rest: the underside darker."""
    return {**{f:block(name,dx,dy,1,edge) for f in SIDES},'up':block(name,dx,dy,1.04,edge),'down':block(name,dx,dy,.78,edge)}
tones('scarlet','B4342B','D65443','8E231F','C0402F','8E231F')
tones('trim','E3B13A','F8DE74','B97F1E','EFC552','B97F1E')
tones('page','EEE5CD','FBF5E4','CDBF9E','F6EFDB','CDBF9E')
tones('card','A9825A','C39A70','86633F','B68E66','86633F')
tones('canes','C4A25C','DEC282','987A3C','D2B26E','987A3C')
tones('tongue','D9605A','EE8279','B03F3E','E4706A','B03F3E')
tones('deep','4A1418','5E1D20','360C10','541A1C','360C10')
tones('steelplate','8C9096','A9AEB4','666B72','969BA2','666B72')
STEEL=all_of('steel_plate')
def ztube(w,z,d,mat,paint=None,ends=True,x=0,y=0):
    """`tube`, lying down: a round piece about the z axis."""
    F=('up','down','east','west')+(('north','south') if ends else ())
    out=[]
    for i,(a,b) in enumerate(PARTS):
        a,b=round(w*a),round(w*b); out.append(Cube((x-a/2,y-b/2,z+.03*i),(a,b,d),mat,paint or {},list(F)))
    return out
def twin(cubes,key):
    """Boxes with the same key and size get one place on the texture."""
    for i,c in enumerate(cubes): c.twin=(key,i,tuple(c.sz))
    return cubes
def deliver_shared(name,bones,moves,box,size,lit=(),still=True):
    """`deliver_big` for a model with pieces that repeat."""
    if still:   # sheets without thickness look after themselves
        solid=[Bone(b.n,b.p,b.piv,[c for c in b.c if all(c.sz)]) for b in bones]; unflicker([b for b in solid if b.c])
    class One: pass
    def packed(bs,s):
        seen={}; rest=[]
        for b in bs:
            for c in b.c:
                k=getattr(c,'twin',None)
                if k is None or k not in seen: rest.append(c)
                if k is not None: seen.setdefault(k,c)
        o=One(); o.c=rest; n=pack([o],s)
        for b in bs:
            for c in b.c:
                k=getattr(c,'twin',None)
                if k is not None: c.uv=seen[k].uv
        return n
    was=boss_kit.layout; boss_kit.layout=lambda b,s: print(name,'texture used',packed(b,s),'of',s[1],'cubes',sum(len(x.c) for x in b))
    try: boss_kit.deliver(name,bones,moves,box,size,lit)
    finally: boss_kit.layout=was
def X(s,a,w): return a if s>0 else -a-w
