"""The seven chests, second set (docs/CHESTS.md 5a): one family, built like Minecraft's own chest.

    python3 art/scripts/chest_models.py      needs Pillow

Writes art/models/chest_*.bbmodel, geometry, animations and textures. It exports what Blockbench would (see subagents.py), so it runs without it.
Same bones in all of them: root, body, lid (golden: two petals; medical: two doors), light, lock, items, note. Every animation says where every
moving bone is, so any of them can follow any other. `open` begins where `strain` ends.
"""
import json, math, uuid
from next_crew import *
from hub_models import BLOCK, WARML
from subagents import ASSETS, animations, geo

SIDES=('north','south','east','west')
FACES=(*SIDES,'up','down')
CLEAR=(0,0,0,0)
# What a face is made of: base, light, dark, joint.
def m(*c): return tuple(h(x) for x in c)
BIRCH=m('DCC894','E9D9AC','CDB67F','AF9862'); DARKOAK=m('55381D','634324','472E17','332010'); CRATE=m('C39A62','D2AB72','B0874F','94703F')
GOLD=m('F2B632','FFDC62','DE9A24','C67F1C'); STONE=m('CFC6B8','DAD2C5','C1B7A7','A39985'); CLAYS=m('C4694A','D17A5A','B45C3F','96492F')
# Frames: one pixel round every face. Base, lit edge, shaded edge.
TERRA=m('9A4A33','B65F44','7C3826'); TEAL=m('2F8F8A','4FB3AA','1F6562'); IRON=m('8E9294','B4B8B9','6A6E71'); DARKIRON=m('4A4B4E','66686B','333437')
AMBER=m('A9671A','FFE48A','85490F'); SPRUCE=m('5C4023','75532F','452E18'); BRASS=m('D9A441','F5CE74','9C6B22'); SLAB=m('8F8573','B3A997','766C5B')
def stuff(name,c): MAT[name]=(c[0],c[1],c[2],c[1],c[2])
for n,c in {'terra':TERRA,'teal':TEAL,'iron':IRON,'darkiron':DARKIRON,'amber':AMBER,'spruce':SPRUCE,'slab':SLAB,'wool':m('F1EDE2','FBF8F0','D3CBB9'),'copper':m('C46F4C','E89B74','8F4A30'),
    'brass':BRASS,'glass':m('D5EDF0','FFFFFF','A9CDD3')}.items(): stuff(n,c)
GEMD=h('F7D98A')
LIQ,LIQL,LIQD=h('3FBF62'),h('8CF0A0'),h('2FA052')
MAT['liquid']=(LIQ,LIQ,LIQD,LIQL,LIQD); MAT['gem']=(WH,WHL,WARML,WHL,WARML); MAT['gem_shade']=(WARML,WHL,GEMD,WHL,GEMD); MAT['heart']=(WHL,)*5
LIT={WH,WHL,WARML,GEMD,LIQ,LIQL,LIQD}

def fill(c): return lambda im: im.paste(h(c) if isinstance(c,str) else c,(0,0,*im.size))
def both(*fs):
    def f(im): [g(im) for g in fs]
    return f
def grain(x,y,row): return (x*7+row*13+(x//5)*3+y*5)%17
def planks(c,step=5,upright=False):
    """Boards with a joint between them and a few long streaks, like Minecraft's."""
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                a,b=(y,x) if upright else (x,y); row,k=b//step,b%step
                g=((a+row*7)//4*5+k*3+row)%9
                im.putpixel((x,y),c[3] if k==step-1 or (a+row*9)%23==11 else c[1] if g in(0,4) else c[2] if g==2 else c[0])
    return f
def ingots(c):
    """The gold block: light from the top left."""
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),c[1] if (x+y)%11 in(3,4) else c[2] if x+y>.78*(W+H) else c[0])
    return f
def rim(frame,n=1):
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                if min(x,y,W-1-x,H-1-y)<n: im.putpixel((x,y),frame[2] if y==H-1 or (x,y) in((0,0),(W-1,0)) else frame[1] if y==0 else frame[0])
    return f
def hole(t):
    """The top of a box that is open: only the edge of its walls."""
    return lambda im: im.paste(CLEAR,(t,t,im.size[0]-t,im.size[1]-t))
def box(o,sz,mat,paint,inside,t=2,down=False,**more):
    """A box that is open at the top, or below if `down`: one cube with a hole in it and one for what you see through it, so every face is one picture with one frame."""
    (x,y,z),(w,k,d)=o,sz; inn=fill(inside); open_,shut=('down','up') if down else ('up','down')
    return [Cube(o,sz,mat,{**{f:paint for f in (*SIDES,shut)},**more,open_:hole(t)}),
        Cube((x+t,y if down else y+t,z+t),(w-2*t,k-t,d-2*t),mat,{f:inn for f in (*SIDES,shut)},[*SIDES,shut])]
def sheet_of_light(x,y,z,w,d): return [Cube((x,y,z),(w,0,d),'white',None,['up'])]
def paper(im):   # the director's note: code shows it when there is one
    W,H=im.size; im.paste(h('F5DF8E'),(0,0,W,H)); im.paste(CL,(0,0,W,1))
    for y in range(2,H,2): im.putpixel((1,y),S3); im.putpixel((2,y),S3)
def note(parent,at,face_):
    sz=(4,0,5) if face_=='up' else (4,5,0)
    return Bone('note',parent,at,[Cube(at,sz,'ivory',{face_:paper},[face_])])

# ---- Animation: poses between which everything moves -----------------------------------------------------------------

LIGHT_ON,LIGHT_OFF={'light':(None,None,ON)},{'light':(None,None,OFF)}
REST=(Z,Z,ON)
CH=('rotation','position','scale')
def full(pose,rig):
    out={}
    for b,used in rig.items():
        v=pose.get(b,()); v=v if v and isinstance(v[0],(tuple,type(None))) else (v or None,)
        out[b]={c:(v[i] if i<len(v) and v[i] is not None else REST[i]) for i,c in enumerate(CH) if c in used}
    return out
class Rig:
    """Shut, ajar, open and emptied: a pose is {bone: rotation} or {bone: (rotation, position, scale)}."""
    def __init__(s,**p):
        s.p={k:v for k,v in p.items()}; s.rig={'root':set()}
        for v in p.values():
            for b,w in v.items():
                w=w if isinstance(w[0],(tuple,type(None))) else (w,)
                s.rig.setdefault(b,set()).update(c for c,q in zip(CH,w) if q is not None)
    def anim(s,length,loop,a,b,keys=None,ease=S):
        """From pose a to pose b; `keys` has its own say for the bones it names, as tr() does."""
        A,B=full(s.p[a],s.rig),full(s.p[b],s.rig); out={}
        for n in A:
            for c in A[n]: out.setdefault(n,{})[c]=hold(A[n][c],0,length) if A[n][c]==B[n][c] else [(0,A[n][c]),(length,B[n][c],ease)]
        for n,ch in (keys or {}).items(): out.setdefault(n,{}).update(ch)
        return (length,loop,{n:c for n,c in out.items() if c})
RATTLE=tr(root=([(0,Z),(.05,(0,0,2.5)),(.1,(0,0,-2.5)),(.15,(0,0,2)),(.2,(0,0,-2)),(.25,(0,0,1)),(.4,Z,S)],None))
def light(t): return {'light':{'scale':[(0,ON),(t,ON)]}}

# What every chest does before it opens: the locks tremble harder and harder, the lid knocks from below.
def tremble(deg,axis=2,at=0,n=8,length=.4):
    v=lambda d: tuple(at+d if i==axis else 0 for i in range(3))
    return [(0,v(0))]+[(round(length*i/n,2),v(deg*i/n*(1 if i%2 else -1))) for i in range(1,n)]+[(length,v(0))]
def knock(shut,far,n=8,length=.4):
    """Between shut and a little more open each time."""
    return [(0,shut)]+[(round(length*i/n,2),tuple(a+(b-a)*i/n if i%2 else a for a,b in zip(shut,far))) for i in range(1,n)]+[(length,shut)]
def going(t=.2): return {'light':{'scale':[(0,ON),(t,OFF),(.5,OFF)]}}

# ---- The six small ones ------------------------------------------------------------------------------------------------

def small():
    p=both(planks(BIRCH,5),rim(TERRA))
    def slot(im): im.putpixel((1,2),S1); im.putpixel((1,3),S1)
    return [Bone('root',None,Z),
     Bone('body','root',Z,box((-10,0,-7.5),(20,11,16),'terra',p,'5E4B2C')),
     Bone('light','body',(0,9.5,.5),sheet_of_light(-8,9.5,-5.5,16,12)),Bone('items','body',(0,10,.5)),
     Bone('lid','root',(0,11,8.5),box((-10,11,-7.5),(20,6,16),'terra',p,'7A6440',down=True)),
     Bone('lock','root',(0,11,-8),[Cube((-1.5,8.5,-8.5),(3,5,1),'copper',{'north':slot}),Cube((-2.5,9.5,-8.5),(1,3,1),'copper'),Cube((1.5,9.5,-8.5),(1,3,1),'copper')]),
     note('lid',(-2,17.06,-2.5),'up')]
def small_anims():
    a=(6,0,0); o=(105,0,0); down=((90,0,0),(0,-10.5,-5))   # the lock on the ground, face up
    r=Rig(shut={'lid':Z,'lock':(Z,Z),**LIGHT_OFF},ajar={'lid':a,'lock':(Z,Z),**LIGHT_ON},open={'lid':o,'lock':down,**LIGHT_ON},empty={'lid':(48,0,0),'lock':down,**LIGHT_OFF})
    return {'idle':r.anim(3,'loop','shut','shut'),
     'near':r.anim(.4,'hold','shut','ajar',{**tr(lid=[(0,Z),(.15,(9,0,0),Q),(.25,(4,0,0),S),(.4,a,S)]),**light(.4)}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**tr(lid=[(0,a),(.05,Z),(.1,(4,0,0)),(.15,Z),(.2,(3,0,0)),(.25,Z),(.4,a,S)],lock=(tremble(14),None))}),
     'strain':r.anim(.4,'once','ajar','ajar',tr(lid=knock(a,(15,0,0)),lock=(tremble(24),None))),
     'open':r.anim(.6,'once','ajar','open',tr(lock=([(0,Z),(.15,(35,0,10),Q),(.3,(90,0,0),IN),(.35,(78,0,0),Q),(.4,(90,0,0),IN),(.6,down[0])],[(0,Z),(.05,(0,1,-2),Q),(.3,down[1],IN),(.35,(0,-9.5,-5),Q),(.4,down[1],IN),(.6,down[1])]),
        lid=[(0,a),(.05,Z,Q),(.2,(128,0,0),Q),(.35,(96,0,0),S),(.5,(108,0,0),S),(.6,o,S)],root=(None,[(0,Z),(.05,Z),(.15,(0,2,0),Q),(.3,Z,IN),(.6,Z)],[(0,ON),(.05,(1.06,.88,1.06)),(.15,(.95,1.08,.95)),(.3,(1.05,.94,1.05)),(.45,ON,S),(.6,ON)]))),
     'opened':r.anim(2,'loop','open','open',tr(lid=wag(2,o,(102,0,0)))),
     'empty':r.anim(.5,'hold','open','empty',{**tr(lid=[(0,o),(.3,(42,0,0),IN),(.4,(52,0,0),S),(.5,(48,0,0),S)]),**going()})},.2

def medical():
    """A tank in an iron frame. The frame comes apart in two halves, the glass slides down, and what bubbled in it is a puddle in which the things lie."""
    def grid_(im):   # iron, with a groove
        W,H=im.size; im.paste(h('C9CCCB'),(0,0,W,H))
        if H>3: [im.putpixel((x,H//2),h('A3A7A8')) for x in range(3,W-3)]
    p=both(grid_,rim(IRON)); post=both(fill('B4B8B9'),lambda im:[im.putpixel((im.size[0]-1,y),h('6A6E71')) for y in range(im.size[1])])
    def pane(im):
        W,H=im.size; im.paste(CLEAR,(0,0,W,H)); g,l=h('D5EDF0'),WHITE
        for x in range(W): im.putpixel((x,0),g); im.putpixel((x,H-1),g)
        for y in range(H): im.putpixel((0,y),g); im.putpixel((W-1,y),g)
        for i in range(2): im.putpixel((2+i,3-i),l)
        for i in range(3): im.putpixel((W-5+i,H-3-i),l)
    WHITE=h('F4FCFD')
    def bubbles(im):
        W,H=im.size
        for x,y in((2,3),(8,6),(5,11),(3,15),(9,14)):
            if y+1<H and x+1<W: im.paste(LIQL,(x,y,x+2,y+1)); im.putpixel((x,y+1),LIQL)
    half=lambda n,s: Bone(n,'root',(9*s,3,0),[Cube((0 if s>0 else -9,22,-7),(9,4,14),'iron',{f:p for f in FACES}),*[Cube((7 if s>0 else -9,3,z),(2,19,2),'iron',{f:post for f in SIDES}) for z in(-7,5)]])
    bub=lambda i,x,z: Bone(f'bubble_{i}','body',(x,13,z),[Cube((x-1,12.5,z-1),(2,2,2),'liquid')])
    return [Bone('root',None,Z),
     Bone('body','root',Z,[Cube((-9,0,-7),(18,3,14),'iron',{f:p for f in FACES})]),
     Bone('liquid','body',(0,3.1,0),[Cube((-6,3.1,-4),(12,18,8),'liquid',{f:bubbles for f in SIDES})]),bub(1,-3,-1),bub(2,3,1),bub(3,1,-2),
     # Green, or the white heart would be lost before it.
     Bone('light','body',(0,12,4.4),[Cube((-6,4,4.4),(12,17,0),'white',{'north':fill(LIQD)},['north'])]),Bone('items','body',(0,8,0)),
     Bone('glass','root',(0,3,0),[Cube((-7,3,-5),(14,19,10),'glass',{**{f:pane for f in SIDES},'up':fill(CLEAR),'down':fill(CLEAR)})]),
     # Ten by eight, in steps like the hearts of the health bar, and it is the lock.
     Bone('lock','glass',(0,13,-5),[Cube((x,y,-6),(w,k,1),'heart') for x,y,w,k in((-4,17,2,1),(2,17,2,1),(-5,15,4,2),(1,15,4,2),(-5,13,10,2),(-4,12,8,1),(-3,11,6,1),(-2,10,4,1),(-1,9,2,1))]),
     half('door_left',-1),half('door_right',1),
     note('door_right',(2.5,20.5,-7.06),'north')]
def medical_anims():
    D=lambda a:{'door_left':(0,0,a),'door_right':(0,0,-a)}
    lev=lambda k:(1,k,1); wide=(1,.03,1)
    dd=lambda *k: {'door_left':{'rotation':[(t,(0,0,a),*e) for t,a,*e in k]},'door_right':{'rotation':[(t,(0,0,-a),*e) for t,a,*e in k]}}
    NO={f'bubble_{i}':(None,Z,OFF) for i in(1,2,3)}
    r=Rig(shut={**D(0),'liquid':(None,None,lev(.5)),'glass':(None,None,ON),'lock':(None,None,ON),**NO,**LIGHT_OFF},ajar={**D(2),'liquid':(None,None,lev(.5)),'glass':(None,None,ON),'lock':(None,None,ON),**NO,**LIGHT_ON},
        full={**D(2),'liquid':(None,None,ON),'glass':(None,None,ON),'lock':(None,None,ON),**NO,**LIGHT_ON},open={**D(24),'liquid':(None,None,lev(.16)),'glass':(None,None,OFF),'lock':(None,None,OFF),**NO,**LIGHT_OFF},
        empty={**D(9),'liquid':(None,None,OFF),'glass':(None,None,OFF),'lock':(None,None,OFF),**NO,**LIGHT_OFF})
    def bub(length,*when):
        """Bubbles come out of the green, rise a little and burst."""
        out={}
        for i,t in enumerate(when,1):
            a,b,c=round(t+.4,2),round(t+.6,2),round(t+.65,2); out[f'bubble_{i}']={'position':[(0,(0,-2,0)),(t,(0,-2,0)),(b,(0,4,0),S),(c,(0,4,0)),(round(c+.05,2),(0,-2,0)),(length,(0,-2,0))],'scale':[(0,OFF),(t,OFF),(a,ON,S),(b,(1.3,1.3,1.3)),(c,OFF),(length,OFF)]}
        return out
    beat={'lock':{'scale':[(0,ON),(.15,(1.08,1.08,1),S),(.3,ON,S),(.45,(1.05,1.05,1),S),(.6,ON,S),(1.5,ON),(1.65,(1.08,1.08,1),S),(1.8,ON,S),(1.95,(1.05,1.05,1),S),(2.1,ON,S),(3,ON)]}}
    return {'idle':r.anim(3,'loop','shut','shut',{**bub(3,.3,1.2,2.1),**beat,'liquid':{'scale':wag(3,lev(.5),lev(.52))}}),
     'near':r.anim(.4,'hold','shut','ajar',{**light(.4),'lock':{'scale':[(0,ON),(.15,(1.15,1.15,1),S),(.4,ON,S)]}}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**dd((0,2),(.05,0),(.1,2),(.15,0),(.4,2,S)),'liquid':{'scale':[(0,lev(.5)),(.1,lev(.56)),(.2,lev(.46)),(.3,lev(.53)),(.4,lev(.5),S)]}}),
     'strain':r.anim(.4,'once','ajar','full',{**dd((0,2),(.05,0),(.1,3),(.15,1),(.2,3.5),(.25,1),(.3,4),(.35,1),(.4,2)),'liquid':{'scale':[(0,lev(.5)),(.35,ON,IN),(.4,ON)]},'lock':{'scale':[(0,ON),(.1,(1.12,1.12,1)),(.2,ON),(.25,(1.18,1.18,1)),(.3,ON),(.35,(1.25,1.25,1)),(.4,ON)]}}),
     'open':r.anim(.6,'once','full','open',{**dd((0,2),(.05,0),(.2,31,Q),(.35,21,S),(.5,25,S),(.6,24,S)),'lock':{'scale':[(0,ON),(.1,(1.4,1.4,1),Q),(.2,OFF,IN),(.6,OFF)]},'glass':{'scale':[(0,ON),(.1,ON),(.3,wide,IN),(.35,OFF),(.6,OFF)]},
        'liquid':{'scale':[(0,ON),(.1,ON),(.35,(1.04,.08,1.1),IN),(.45,lev(.22),Q),(.6,lev(.16),S)]},'light':{'scale':[(0,ON),(.05,ON),(.1,OFF),(.6,OFF)]}}),
     'opened':r.anim(2,'loop','open','open',{**dd((0,24),(1,23,S),(2,24,S)),'liquid':{'scale':wag(2,lev(.16),lev(.2))}}),
     'empty':r.anim(.5,'hold','open','empty',{**dd((0,24),(.35,7,S),(.5,9,S)),'liquid':{'scale':[(0,lev(.16)),(.25,(1,.02,1)),(.3,OFF),(.5,OFF)]}})},.35

def large():
    p=both(planks(DARKOAK,5),rim(TEAL)); plate=both(fill('24262A'),rim(BRASS))
    def slot(im): im.paste(S1,(1,1,5,3))
    c=(0,14,-11.5)
    return [Bone('root',None,Z),
     Bone('body','root',Z,box((-14,0,-10),(28,16,22),'teal',p,'24170C')),
     Bone('light','body',(0,14,1),sheet_of_light(-12,14,-8,24,18)),Bone('items','body',(0,14,1)),
     Bone('lid','root',(0,16,12),box((-14,16,-10),(28,8,22),'teal',p,'2F1F11',down=True)),
     # The two bolts of the frame, held by the lock.
     Bone('bar_left','root',(-8,16,-10.5),[Cube((-13,14.5,-11),(9,3,1),'teal')]),Bone('bar_right','root',(8,16,-10.5),[Cube((4,14.5,-11),(9,3,1),'teal')]),
     Bone('lock','root',c,[Cube((-4,10,-11.05),(8,8,1),'brass',{'north':plate})]),
     Bone('ring','lock',c,[Cube((-3,12,-12),(6,4,1),'brass',{'north':slot}),Cube((-2,11,-12),(4,1,1),'brass'),Cube((-2,16,-12),(4,1,1),'brass')]),
     note('lid',(-2,24.06,-3),'up')]
def large_anims():
    a=(3,0,0); o=(103,0,0); q=(0,0,90)
    B=lambda x:{'bar_left':(None,(-x,0,0)),'bar_right':(None,(x,0,0))}
    bb=lambda *k:{'bar_left':{'position':[(t,(-x,0,0),*e) for t,x,*e in k]},'bar_right':{'position':[(t,(x,0,0),*e) for t,x,*e in k]}}
    r=Rig(shut={'lid':Z,'lock':Z,'ring':Z,**B(0),**LIGHT_OFF},ajar={'lid':a,'lock':Z,'ring':Z,**B(0),**LIGHT_ON},open={'lid':o,'lock':Z,'ring':q,**B(5),**LIGHT_ON},empty={'lid':(40,0,0),'lock':Z,'ring':q,**B(5),**LIGHT_OFF})
    return {'idle':r.anim(3,'loop','shut','shut'),
     'near':r.anim(.4,'hold','shut','ajar',{**tr(lid=[(0,Z),(.2,(4,0,0),Q),(.4,a,S)],ring=[(0,Z),(.2,(0,0,20),Q),(.4,Z,S)]),**light(.4)}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**tr(lid=[(0,a),(.05,Z),(.15,(2,0,0)),(.2,Z),(.4,a,S)],ring=[(0,Z),(.1,(0,0,25)),(.2,(0,0,-10)),(.3,(0,0,12)),(.4,Z,S)])}),
     'strain':r.anim(.4,'once','ajar','ajar',{**tr(lid=knock(a,(8,0,0)),lock=tremble(6),ring=tremble(22)),**bb((0,0),(.1,.5),(.15,0),(.2,.7),(.25,0),(.3,1),(.35,0),(.4,0))}),
     'open':r.anim(.6,'once','ajar','open',{**tr(ring=[(0,Z),(.15,(0,0,100),Q),(.2,q),(.6,q)],lid=[(0,a),(.1,Z),(.2,Z),(.35,(12,0,0),S),(.5,(109,0,0),IN),(.55,(100,0,0),S),(.6,o)],root=(None,None,[(0,ON),(.25,(1.03,.95,1.03)),(.4,(.98,1.04,.98),S),(.5,(1.03,.96,1.03)),(.6,ON)])),
        **bb((0,0),(.1,0),(.2,5.8,Q),(.25,5),(.6,5))}),
     'opened':r.anim(2,'loop','open','open',tr(lid=wag(2,o,(101,0,0)))),
     'empty':r.anim(.5,'hold','open','empty',{**tr(lid=[(0,o),(.35,(36,0,0),IN),(.5,(40,0,0),S)]),**going()})},.4

def weapon():
    def bands(im):
        W,H=im.size
        for x0 in(4,W-10):
            for x in range(6):
                for y in range(H): im.putpixel((x0+x,y),DARKIRON[1] if x==0 else DARKIRON[2] if x==5 else DARKIRON[0])
            for y in(1,H-2): im.putpixel((x0+2,y),IRON[1]); im.putpixel((x0+3,y),IRON[1])
    def swords(im):  # two of them, crossed, with nothing round them
        W,H=im.size; put=lambda x,y,c: [im.putpixel((q,y),c) for q in(W//2+x,W//2-1-x)]
        for i in range(10):
            x,y=7-i,2+i
            put(x,y,IRON[1]); put(x-1,y,IRON[0]); put(x-2,y,IRON[2])
        for x,y in((-6,9),(-5,10),(-4,11),(-3,12),(-2,13)): put(x+1,y,BRASS[0])
        for x,y in((-4,12),(-5,13),(-6,14)): put(x,y,BRASS[2]); put(x-1,y,BRASS[2])
    w=planks(DARKOAK,4); p=both(w,bands,rim(DARKIRON)); e=both(w,rim(DARKIRON)); ends_={'east':e,'west':e}
    lk=lambda n,x: Bone(n,'lock',(x+2,11,-8),[Cube((x,6,-9),(4,5,1),'brass',{'north':lambda im:im.paste(S1,(1,2,3,3))})])
    return [Bone('root',None,Z),
     Bone('body','root',Z,box((-15,0,-8),(30,9,17),'darkiron',p,'8E2A2A',**ends_)),
     Bone('light','body',(0,7.5,.5),sheet_of_light(-13,7.5,-6,26,13)),Bone('items','body',(0,10,.5)),
     Bone('rack','body',(0,2,.5),[Cube((-11,2.1,-2),(2,6,5),'spruce'),Cube((9,2.1,-2),(2,6,5),'spruce'),Cube((-9,4,0),(18,2,1),'spruce'),*[Cube((x,8.1,z),(2,2,1),'spruce') for x in(-11,9) for z in(-2,2)]]),
     Bone('lid','root',(0,9,9),box((-15,9,-8),(30,5,17),'darkiron',p,'A8322F',down=True,**ends_,up=both(w,rim(DARKIRON),swords))),
     Bone('lock','lid',(0,11,-8)),lk('lock_left',-10),lk('lock_right',6),
     note('lid',(8,14.06,-3),'up')]
def weapon_anims():
    a=(4,0,0); o=(100,0,0); up=(0,6,0); f=(120,0,0)
    r=Rig(shut={'lid':Z,'lock':Z,'lock_left':Z,'lock_right':Z,'rack':(None,Z),**LIGHT_OFF},ajar={'lid':a,'lock':Z,'lock_left':Z,'lock_right':Z,**LIGHT_ON},open={'lid':o,'lock':Z,'lock_left':f,'lock_right':f,'rack':(None,up),**LIGHT_ON},
        empty={'lid':(38,0,0),'lock':Z,'lock_left':(25,0,0),'lock_right':(25,0,0),'rack':(None,Z),**LIGHT_OFF})
    return {'idle':r.anim(3,'loop','shut','shut'),
     'near':r.anim(.4,'hold','shut','ajar',{**tr(lid=[(0,Z),(.2,(6,0,0),Q),(.4,a,S)]),**light(.4)}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**tr(lid=[(0,a),(.05,Z),(.1,(3,0,0)),(.15,Z),(.4,a,S)],lock_left=[(0,Z),(.1,(20,0,0)),(.2,Z),(.4,Z)],lock_right=[(0,Z),(.05,Z),(.15,(20,0,0)),(.25,Z),(.4,Z)])}),
     'strain':r.anim(.4,'once','ajar','ajar',tr(lid=knock(a,(10,0,0)),lock_left=knock(Z,(30,0,0)),lock_right=[(0,Z),(.05,Z),(.1,(10,0,0)),(.15,Z),(.2,(18,0,0)),(.25,Z),(.3,(26,0,0)),(.35,Z),(.4,Z)])),
     'open':r.anim(.6,'once','ajar','open',tr(lock_left=[(0,Z),(.05,(140,0,0),Q),(.15,f,S),(.6,f)],lock_right=[(0,Z),(.1,Z),(.15,(140,0,0),Q),(.25,f,S),(.6,f)],lid=[(0,a),(.05,Z),(.15,Z),(.3,(112,0,0),IN),(.35,(94,0,0),Q),(.45,o,S),(.6,o)],
        rack=(None,[(0,Z),(.25,Z),(.45,(0,7,0),Q),(.6,up,S)]),root=(None,None,[(0,ON),(.15,(1.02,.94,1.02)),(.3,(1.03,.94,1.03)),(.4,ON,S),(.6,ON)]))),
     'opened':r.anim(2,'loop','open','open',tr(rack=(None,wag(2,up,(0,6.5,0))))),
     'empty':r.anim(.5,'hold','open','empty',{**tr(lid=[(0,o),(.4,(34,0,0),IN),(.5,(38,0,0),S)],lock_left=[(0,f),(.4,(20,0,0),IN),(.5,(25,0,0))],lock_right=[(0,f),(.4,(20,0,0),IN),(.5,(25,0,0))],rack=(None,[(0,up),(.2,Z,IN),(.5,Z)])),**going()})},.3

def golden():
    """Lifts off its feet, turns once, and the two halves of its lid fly up and stay beside it like wings."""
    p=both(ingots(GOLD),rim(AMBER)); red=fill('8E2A2A')
    def side(im):   # a second frame inside the first
        p(im); W,H=im.size
        for x in range(3,W-3): im.putpixel((x,3),GOLD[3]); im.putpixel((x,H-4),GOLD[1])
        for y in range(3,H-3): im.putpixel((3,y),GOLD[3]); im.putpixel((W-4,y),GOLD[1])
    A={f:p for f in FACES}
    def half(n,s):
        x=lambda w: 0 if s>0 else -w
        inner='west' if s>0 else 'east'
        return Bone(n,'body',(6*s,20,.5),[Cube((x(12),19,-11),(12,6,23),'amber',{**A,'down':red,inner:red}),Cube((x(10),25,-9),(10,3,19),'amber',{**A,inner:red})])
    return [Bone('root',None,Z),
     Bone('feet','root',Z,[Cube((x,0,z),(5,4,5),'amber',{f:both(fill(GOLD[2]),rim(AMBER)) for f in SIDES}) for x in(-12,7) for z in(-11,7)]),
     Bone('body','root',(0,4,.5),[Cube((-12,4,-11),(24,3,23),'amber',A)]+box((-11,7,-10),(22,12,21),'amber',side,'5E2020')),
     Bone('light','body',(0,17,.5),sheet_of_light(-9,17,-8,18,17)),Bone('items','body',(0,18,.5)),
     half('petal_1',-1),half('petal_2',1),
     Bone('lock','body',(0,19,-11.5),[Cube((x-.5,19-k/2,-12),(1,k,1),'gem' if x>-1 else 'gem_shade') for x,k in((-4,1),(-3,3),(-2,5),(-1,7),(0,9),(1,7),(2,5),(3,3),(4,1))]),
     note('body',(5.5,9,-10.06),'north')]
def golden_anims():
    def P(a,x=0,y=0): return {'petal_1':((0,0,a),(-x,y,0)),'petal_2':((0,0,-a),(x,y,0))}
    def fly(*k):
        out={'petal_1':{'rotation':[],'position':[]},'petal_2':{'rotation':[],'position':[]}}
        for t,(a,x,y),*e in k:
            for n,s in(('petal_1',1),('petal_2',-1)): out[n]['rotation'].append((t,(0,0,a*s),*e)); out[n]['position'].append((t,(-x*s,y,0),*e))
        return out
    shut_,aj,wing,rest=(0,0,0),(2,.4,.3),(38,9,3),(10,2.5,.6)
    W=lambda v:P(*v); big=(1.25,1.25,1.25)
    r=Rig(shut={'body':(Z,Z),**W(shut_),'lock':(None,None,ON),**LIGHT_OFF},ajar={'body':(Z,(0,1,0)),**W(aj),'lock':(None,None,ON),**LIGHT_ON},open={'body':(Z,Z),**W(wing),'lock':(None,None,OFF),**LIGHT_ON},empty={'body':(Z,Z),**W(rest),'lock':(None,None,OFF),**LIGHT_OFF})
    return {'idle':r.anim(3,'loop','shut','shut',{'lock':{'scale':wag(3,ON,(1.15,1.15,1.15))}}),
     'near':r.anim(.4,'hold','shut','ajar',light(.4)),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**fly((0,aj),(.05,shut_),(.15,aj),(.2,shut_),(.4,aj,S)),'lock':{'scale':[(0,ON),(.1,(.5,.5,.5)),(.2,ON),(.3,(.6,.6,.6)),(.4,ON)]}}),
     'strain':r.anim(.4,'once','ajar','ajar',{**fly((0,aj),(.05,shut_),(.1,(3,.5,.5)),(.15,shut_),(.2,(4,.7,.7)),(.25,shut_),(.3,(6,1,1)),(.35,shut_),(.4,aj)),'lock':{'scale':[(0,ON),(.1,big),(.2,ON),(.3,(1.5,1.5,1.5)),(.4,ON)]}}),
     # It starts a whole turn back, so that it ends where every other animation begins.
     'open':r.anim(1,'once','ajar','open',{**fly((0,aj),(.1,shut_),(.55,shut_),(.7,(50,12,6),Q),(.85,(34,8,2),S),(1,wing,S)),'lock':{'scale':[(0,ON),(.1,(1.6,1.6,1.6),Q),(.5,big),(.6,OFF,IN),(1,OFF)]},
        **tr(body=([(0,(0,-360,0)),(.1,(0,-360,0)),(.6,Z,'easeInOutCubic'),(1,Z)],[(0,(0,1,0)),(.1,Z),(.35,(0,8,0),Q),(.6,(0,8,0)),(.8,Z,IN),(1,Z)]),root=(None,None,[(0,ON),(.1,(1.06,.9,1.06)),(.2,ON),(.8,ON),(.85,(1.06,.92,1.06)),(1,ON,S)]))}),
     'opened':r.anim(2,'loop','open','open',fly((0,wing),(1,(34,9,4.2),S),(2,wing,S))),
     'empty':r.anim(.5,'hold','open','empty',{**fly((0,wing),(.35,(7,2,.4),IN),(.5,rest,S)),**going()})},.75

def supply():
    def boards(im):   # of two pixels each, with dark between them, and the joints of a crate
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),h('3E2B16') if y%3==0 else CRATE[1] if y%3==1 else CRATE[2] if (x*3+y)%8==0 else CRATE[0])
    b=both(boards,rim(SPRUCE)); w=planks(CRATE,4); p=top=both(w,rim(SPRUCE))
    def label(im): W,H=im.size; im.paste(KR,(0,0,W,H)); im.paste(STR,(W//2-1,0,W//2+1,H)); im.paste(STR,(0,H//2,W,H//2+1))
    return [Bone('root',None,Z),
     Bone('body','root',Z,box((-8,0,-7),(16,8,15),'spruce',b,'4A3218')),
     # Parcels; gone once it is empty.
     Bone('stuff','body',(0,2,0),[Cube((-5,2.1,-4),(6,4,6),'kraft',{f:label for f in('north','south','up')}),Cube((2,2.1,-2),(3,3,6),'kraft')]),
     Bone('light','body',(0,6.5,.5),sheet_of_light(-6,6.5,-5,12,11)),Bone('items','body',(0,7,.5)),
     Bone('lid','root',(-8,8,.5),[Cube((-8,8,-7),(16,4,15),'spruce',{**{f:p for f in SIDES},'up':top,'down':top})]),
     Bone('lock','lid',(0,10,-7),[Cube((-1.5,6,-8),(3,4,1),'iron')]),
     note('lid',(-2,12.06,-3),'up')]
def supply_anims():
    aside=((0,0,15),(-9,-2.4,0)); F=(None,None,ON); up=(60,0,0)
    r=Rig(shut={'lid':(Z,Z),'lock':Z,'stuff':F,**LIGHT_OFF},ajar={'lid':(Z,(-1,0,0)),'lock':Z,'stuff':F,**LIGHT_ON},open={'lid':aside,'lock':up,'stuff':F,**LIGHT_ON},empty={'lid':aside,'lock':up,'stuff':(None,None,OFF),**LIGHT_OFF})
    return {'idle':r.anim(3,'loop','shut','shut'),
     'near':r.anim(.4,'hold','shut','ajar',light(.4)),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**tr(lock=knock(Z,(25,0,0)))}),
     'strain':r.anim(.4,'once','ajar','ajar',tr(lock=tremble(18),lid=(None,[(0,(-1,0,0)),(.1,(-.4,0,0)),(.2,(-1.6,0,0)),(.3,(-.2,0,0)),(.4,(-1,0,0))]))),
     'open':r.anim(.3,'once','ajar','open',tr(lock=[(0,Z),(.05,(80,0,0),Q),(.3,up,S)],lid=([(0,Z),(.1,Z),(.2,(0,0,19),Q),(.3,aside[0],S)],[(0,(-1,0,0)),(.1,(-8,0,0),Q),(.2,(-9,-3,0),Q),(.3,aside[1],S)]))),
     'opened':r.anim(2,'loop','open','open'),
     'empty':r.anim(.5,'hold','open','empty',{**going(),**tr(stuff=(None,None,[(0,ON),(.2,OFF,IN),(.5,OFF)]))})},.2

# ---- The big chest, 44 x 34 x 30 -----------------------------------------------------------------------------------------

def big():
    """The shape of the first set; only its pictures are new."""
    def courses(im):   # blocks of stone, each joint half a stone on
        W,H=im.size
        for x in range(W):
            for y in range(H):
                r=y//6; g=(x//3*5+y*3+r)%11
                im.putpixel((x,y),STONE[3] if y%6==5 or (x+(5 if r%2 else 0))%10==9 else STONE[1] if g in(0,5) else STONE[2] if g==3 else STONE[0])
    def squares(im):   # terracotta with the monument's squares
        W,H=im.size; planks(CLAYS,6)(im)
        for x in range(3,W-4,6):
            if H>3: im.paste(OAT,(x,1,x+2,H-1))
    blocks=both(courses,rim(SLAB)); tiles=both(squares,rim(TERRA)); plain=both(planks(CLAYS,5),rim(TERRA))
    def woolly(im):
        W,H=im.size
        for x in range(1,W-1):
            for y in range(1,H-1):
                if (x*5+y*3)%7==0: im.putpixel((x,y),h('D9D2C2'))
    def keyhole(im): woolly(im); im.paste(S2,(2,1,6,4)); im.paste(S2,(3,4,5,7))
    def links(im):
        W,H=im.size
        for y in range(H):
            m=MAT['darkiron']; k=y%4
            im.putpixel((0,y),m[1] if k!=3 else (0,0,0,0)); im.putpixel((W-1,y),m[2] if k!=3 else (0,0,0,0))
            if W>2: im.putpixel((1,y),m[0] if k in(0,2) else (0,0,0,0) if k==1 else m[1])
    none=lambda im: im.paste((0,0,0,0),(0,0,*im.size))
    C={'north':links,'south':links,'east':none,'west':none}
    chain=lambda n,x: Bone(n,'root',(x+1.5,0,-13),[Cube((x,2,-13),(3,23,1),'darkiron',C)])
    B={f:blocks for f in SIDES}
    return [Bone('root',None,Z),
     Bone('body','root',Z,[Cube((-22,0,-11),(44,4,26),'terra',{f:tiles for f in SIDES})]+box((-20,4,-9),(40,16,22),'slab',blocks,'4B3A30')+
        [Cube((x,3.9,z),(4,16,4),'terra',{f:plain for f in SIDES}) for x in(-21,17) for z in(-10,10)]),
     Bone('light','body',(0,17,2),sheet_of_light(-18,17,-7,36,18)),Bone('items','body',(0,20,2)),
     Bone('lid','root',(0,20,15),[Cube((-22,20,-11),(44,5,26),'slab',{**B,'up':blocks,'down':fill('4B3A30')}),Cube((-18,25,-7),(36,5,18),'terra',{'up':plain,**{f:tiles for f in SIDES}}),Cube((-12,30,-3),(24,4,10),'slab',{**B,'up':blocks})]),
     chain('chain_left',-15),chain('chain_right',12),
     Bone('lock','root',(0,17,-13),[Cube((-4,13,-15),(8,8,4),'wool',{'north':keyhole,**{f:woolly for f in('up','east','west','south','down')}})]),
     note('lid',(-2,34.06,-1),'up')]
def big_anims():
    # The lock lies on the ground in front, the chains are two heaps, the lid leans on the back edge.
    down=((0,-90,90),(0,-15,-9)); heap=(None,None,(1.6,.12,1.6)); lean=lambda a,z:((a,0,0),(0,round(-(z+1)*math.tan(math.radians(a)),2),z)); back=lean(24,13)
    L={'lock':(Z,Z),'chain_left':(None,None,ON),'chain_right':(None,None,ON)}; G={'lock':down,'chain_left':heap,'chain_right':heap}
    r=Rig(shut={**L,'lid':(Z,Z),**LIGHT_OFF},ajar={**L,'lid':(Z,Z),**LIGHT_OFF},open={**G,'lid':back,**LIGHT_ON},empty={**G,'lid':lean(8,8),**LIGHT_OFF})
    TIP=((3,11.4),(8,12),(16,12.6),(24,13),(21,13),(24,13))   # over the edge, down, one bounce
    drop=lambda t: (None,None,[(0,ON),(t,ON),(round(t+.25,2),(1.6,.12,1.6),IN),(2.5,(1.6,.12,1.6))])
    return {'idle':r.anim(3,'loop','shut','shut',tr(lock=[(0,Z),(1.5,Z),(1.6,(0,0,3),S),(1.7,(0,0,-3),S),(1.8,Z,S),(3,Z)])),
     'near':r.anim(.4,'hold','shut','ajar',tr(lock=([(0,Z),(.1,(0,0,8),S),(.25,(0,0,-6),S),(.4,Z,S)],hold(Z,0,.4)))),
     'refuse':r.anim(.4,'once','ajar','ajar',tr(lock=([(0,Z),(.05,(0,0,10)),(.15,(0,0,-10)),(.25,(0,0,7)),(.4,Z,S)],hold(Z,0,.4)))),
     'strain':r.anim(.4,'once','ajar','ajar',tr(lock=(tremble(14),hold(Z,0,.4)))),
     'open':r.anim(2.5,'once','ajar','open',{**tr(lock=([(0,Z),(.1,(0,0,-8),S),(.45,(0,0,90),'easeInOutCubic'),(.6,(0,0,90)),(.9,(0,-90,90),IN),(2.5,(0,-90,90))],[(0,Z),(.45,Z),(.6,(0,0,-3),Q),(.9,(0,-15,-9),IN),(1,(0,-14,-9),Q),(1.1,(0,-15,-9),IN),(2.5,(0,-15,-9))]),
          chain_left=drop(.8),chain_right=drop(.95),lid=([(0,Z),(1.85,Z),*[(round(1.85+.05*i,2),lean(a,z)[0]) for i,(a,z) in enumerate(TIP,1)],(2.5,back[0])],[(0,Z),(1.15,Z),(1.85,(0,0,11),S),*[(round(1.85+.05*i,2),lean(a,z)[1]) for i,(a,z) in enumerate(TIP,1)],(2.5,back[1])]),
          root=([(0,Z),(.9,Z),(.95,(0,0,.6)),(1.05,Z),(2.5,Z)],None)),'light':{'scale':[(0,OFF),(1.1,OFF),(1.15,ON),(2.5,ON)]}}),
     'opened':r.anim(2,'loop','open','open'),
     'empty':r.anim(.5,'hold','open','empty',{'light':{'scale':[(0,ON),(.3,OFF),(.5,OFF)]},'lid':{c:[(round(.05*i,2),lean(24-1.6*i,13-.5*i)[j]) for i in range(11)] for j,c in enumerate(CH[:2])}})},1.9

MODELS={'chest_small':(small,small_anims,[3,2.5,1],(64,128)),'chest_large':(large,large_anims,[4,4,1.5],(128,256)),'chest_golden':(golden,golden_anims,[5,3.5,1.25],(128,256)),
 'chest_weapon':(weapon,weapon_anims,[3,2.5,1],(128,128)),'chest_medical':(medical,medical_anims,[4,2.5,1],(128,64)),'chest_supply':(supply,supply_anims,[3,2,.75],(64,128)),'chest_big':(big,big_anims,[6,5,1.5],(256,256))}
def main():
    for name,(build,anims,box_,size) in MODELS.items():
        bones=build(); layout(bones,size); tex,_=paint(bones,size); glow=Image.new('RGBA',size)
        for x in range(size[0]):
            for y in range(size[1]):
                if tex.getpixel((x,y)) in LIT: glow.putpixel((x,y),tex.getpixel((x,y)))
        tex.save(BLOCK/f'{name}.png'); glow.save(BLOCK/f'{name}_glowmask.png')
        table,reveal=anims(); model=bbmodel(name,bones,table,box_,(tex,glow),size); model['geckolib_model_type']='Block'
        # The moment items may rise: a custom instruction keyframe in `open`.
        a=next(a for a in model['animations'] if a['name']=='open')
        a['animators']['effects']={'name':'Effects','type':'effect','keyframes':[{'channel':'timeline','data_points':[{'script':'reveal'}],'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,f'killclaude/{name}/reveal')),'time':reveal,'color':-1,'interpolation':'linear'}]}
        (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(model),newline='\n')
        moves=animations(table); moves['animations']['open']['timeline']={str(reveal):'reveal;'}
        (ASSETS/f'geo/block/{name}.geo.json').write_text(json.dumps(geo(name,bones,box_,size),indent='\t')+'\n',newline='\n')
        (ASSETS/f'animations/block/{name}.animation.json').write_text(json.dumps(moves,indent='\t')+'\n',newline='\n')
if __name__=='__main__': main()
