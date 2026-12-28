"""What the bosses from The Sandbox on share: surfaces, faces, and animations written as poses. Used by castle_king.py and those after it.

A pose is {bone: (rotation, position, scale)}, None or left out for "as at rest". An animation is a row of poses; every bone that moves in
one of them is keyed in all of them, so nothing is left over from the animation before. Blockbench's signs: +x leans back.
"""
import json
from catherine_wheel import *
from party_popper import DIZZY, GLAD, PUSH, both as mirrored_pair, drum
from subagents import ASSETS, animations, geo

tones('steel','3A3C42','585B63','232529','464950','232529')   # subagents.py has a lighter one of that name
FACES_=('north','south','east','west','up','down')
CLEAR=(0,0,0,0)
def fill(c): return lambda im: im.paste(h(c) if isinstance(c,str) else c,(0,0,*im.size))
def wood(name,seed=3,**k): return lambda o,sz: grain(name,seed+int(o[1])%7,**k)
def order(im):
    """The work order: paper, two red marks, lines nobody can read."""
    W,H=im.size; im.paste(WHITE,(0,0,W,H)); im.paste(h('9A3A2E'),(1,1,4,2)); im.paste(h('9A3A2E'),(W-3,H-2,W-1,H-1))
    for y in range(3,H-2,2): im.paste(h('6A6D73'),(1,y,W-1,y+1))
def lamp(im,wide=8,high=None):
    bolted(im); W,H=im.size; k=high or H-2; y=(H-k)//2
    im.paste(MAT['steel'][2],(W//2-wide//2-1,max(0,y-1),W//2+wide//2+1,min(H,y+k+1))); im.paste(COLD,(W//2-wide//2,y,W//2+wide//2,y+k))
def panel(im):   # a large plate: bolts, and a seam across
    bolted(im); W,H=im.size
    if H>12: [im.putpixel((x,H//2),MAT['plate'][2]) for x in range(1,W-1)]
PANEL={k:panel for k in ALL}
RED=h('A8322F'); KEY={'#':DARK,'w':WHITE,'t':WHITE,'r':RED,'c':h('D9713F')}
def faces(parent,pivot,at,rows):
    """One flat picture for each mood, a hair apart. The first one is the one at rest."""
    out=[]
    for i,(name,r) in enumerate(rows.items()):
        def f(im,r=r): im.paste(CLEAR,(0,0,*im.size)); grid(im,0,0,r,KEY)
        out.append(Bone(name,parent,pivot,[Cube((at[0],at[1],round(at[2]-.04*i,2)),(len(r[0]),len(r),0),'cream',{'north':f},['north'])]))
    return out
# Faces with cheeks, 18 by 12.
GRIN=["..................","..................","....##......##....","....##......##....","....##......##....","....##......##....","..................",".cc............cc.",".cc..........#.cc.","....#.......##....","....#########.....",".................."]
MAD=["...#..........#...","....##......##....","....###....###....","....##......##....","....##......##....","....##......##....","..................",".cc..########..cc.",".cc.#tttttttt#.cc.","....#tttttttt#....",".....########.....",".................."]
SHOUT=["...#..........#...","....##......##....","....###....###....","....##......##....","....##......##....","......######......",".....#tttttt#.....",".cc.#rrrrrrrr#.cc.",".cc.#rrrrrrrr#.cc.","....#rrrrrrrr#....",".....########.....",".................."]
PUFF=["..................","...##........##...",".....##....##.....","..................","....##......##....","....##......##....",".cccc........cccc.","ccccccc....ccccccc","ccccccc.##.ccccccc","ccccccc.##.ccccccc",".ccccc......ccccc.",".................."]
SMILE=["..................","..................","....##......##....","....##......##....","....##......##....","....##......##....","..................",".cc#..........#cc.",".cc.#........#.cc.",".....########.....","..................",".................."]
ROSY={'face':GRIN,'face_mad':MAD,'face_shout':SHOUT,'face_puff':PUFF,'face_dizzy':DIZZY,'face_glad':SMILE}
def octagon(x,y,z,w,k,d,t,mat,paint=None):
    """A round frame, seen from the front: eight boxes about the hole. w and k are the outside, t the thickness."""
    P=paint or {}
    return [Cube((x+2*t,y+k-t,z),(w-4*t,t,d),mat,P),Cube((x+2*t,y,z),(w-4*t,t,d),mat,P),Cube((x,y+2*t,z),(t,k-4*t,d),mat,P),Cube((x+w-t,y+2*t,z),(t,k-4*t,d),mat,P)]+[
        Cube((x+(t if a else w-2*t),y+(t if b else k-2*t),z+.02),(t,t,d),mat,P) for a in(0,1) for b in(0,1)]
SIDES=('north','south','east','west')
PARTS=((1,.40),(.92,.70),(.70,.92),(.40,1))
def tube(w,y,k,mat,paint=None,top=False,low=False):
    """A round layer: four boxes, rounder than the kit's drum. No lids unless one can see them."""
    out=[]
    for i,(a,b) in enumerate(PARTS):
        a,b=round(w*a),round(w*b); out.append(Cube((-a/2,y-.03*i,-b/2),(a,k,b),mat,{**grain(mat,2+i,nails=False),**(paint or {})},[*SIDES,*(['up'] if top else []),*(['down'] if low else [])]))
    return out
def rim(w,deg):
    """Where the edge of such a layer is in that direction."""
    a=math.radians(deg); s,c=abs(math.sin(a)),abs(math.cos(a)); r=max(min(w*x/2/max(s,1e-6),w*z/2/max(c,1e-6)) for x,z in PARTS)
    return r*math.sin(a),-r*math.cos(a)

# ---- Poses --------------------------------------------------------------------------------------------------------------

ZERO=(Z,Z,ON); CHAN=('rotation','position','scale')
class Moves:
    def __init__(s,moods,rest=None): s.moods,s.rest,s.out=moods,rest or {},{}
    def full(s,pose,b):
        r=s.rest.get(b,()); v=pose.get(b,())
        if v and not isinstance(v[0],(tuple,type(None))): v=(v,)
        g=lambda i: v[i] if i<len(v) and v[i] is not None else r[i] if i<len(r) and r[i] is not None else ZERO[i]
        return [g(i) for i in range(3)]
    def add(s,name,length,loop,keys,mood=None,extra=None):
        """keys: (time, pose[, ease]). mood: (face, from when), one after the other. extra: tracks that have their own times."""
        bones=[b for b in dict.fromkeys([*s.rest,*(b for _,p,*_ in keys for b in p)]) if b not in(extra or {})]; tracks={}
        for b in bones:
            rows=[(t,s.full(p,b),e) for t,p,*e in keys]
            for i,c in enumerate(CHAN):
                if all(v[i]==ZERO[i] for _,v,_ in rows): continue
                ks=[(t,v[i],*e) for t,v,e in rows]
                if ks[-1][0]<length: ks.append((length,ks[-1][1]))
                if all(k[1]==ks[0][1] for k in ks): ks=[(0,ks[0][1]),(length,ks[0][1])]
                tracks.setdefault(b,{})[c]=ks
        tracks.update(s.mood(length,mood or [(s.moods[0],0)])); tracks.update(extra or {})
        s.out[name]=(length,loop,tracks)
    def mood(s,length,spans):
        out={}
        for f in s.moods:
            ks=[]; now=None
            for i,(n,t) in enumerate(spans):
                v=ON if n==f else OFF
                if i and v!=now: ks.append((round(t-.05,2),now))
                if v!=now: ks.append((t,v))
                now=v
            if ks[-1][0]<length: ks.append((length,now))
            out[f]={'scale':ks}
        return out
def up(*poses):
    """Several parts of a pose as one."""
    out={}
    for p in poses: out|=p
    return out
def arm(side,fwd=0,out=0,yaw=0,pos=None):
    """fwd: 0 hangs, 90 points ahead, 180 straight up. out: away from the body, wherever it points. yaw: turns what points ahead outward."""
    s=1 if side=='right' else -1
    return {f'arm_{side}':((fwd,-yaw*s,(out if abs(fwd)<100 else -out)*s),pos and (pos[0]*s,pos[1],pos[2]))}
def arms(fwd=0,out=0,yaw=0,pos=None): return up(arm('left',fwd,out,yaw,pos),arm('right',fwd,out,yaw,pos))
def shaking(t0,t1,poses,step=.05):
    """Fills the time from t0 to t1 with the two poses in turn."""
    n=round((t1-t0)/step); return [(round(t0+i*step,2),poses[i%2]) for i in range(n+1)]

UNLIT={'keeper','collector_arm','suitcase','deck_cannon'}   # drawn without a glow layer
def deliver(name,bones,moves,box,size,lit=()):
    layout(bones,size); tex,_=paint(bones,size); glow=Image.new('RGBA',size); lit={COLD,*lit}
    for x in range(size[0]):
        for y in range(size[1]):
            if tex.getpixel((x,y)) in lit: glow.putpixel((x,y),tex.getpixel((x,y)))
    if not glow.getbbox() and name not in UNLIT: raise SystemExit(f'{name}: nothing in it glows, and the game stops at an empty glow mask. Give it a lamp, or add it to UNLIT if its renderer draws no glow.')
    tex.save(TEX/f'{name}.png'); glow.save(TEX/f'{name}_glowmask.png')
    (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(bbmodel(name,bones,moves,box,(tex,glow),size)),newline='\n')
    # What Blockbench would export (see subagents.py), so that code can go on before it has.
    (ASSETS/f'geo/entity/{name}.geo.json').write_text(json.dumps(geo(name,bones,box,size),indent='\t')+'\n',newline='\n')
    (ASSETS/f'animations/entity/{name}.animation.json').write_text(json.dumps(animations(moves),indent='\t')+'\n',newline='\n')
