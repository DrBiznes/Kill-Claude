"""The seven chests (docs/CHESTS.md 6). Block entities, made like hub_models.py.

    python3 art/scripts/chest_models.py      needs Pillow

Same bones in all of them: root, body, lid (or petals, or doors), light, items, note. Every animation says where every
moving bone is, so any of them can follow any other. What is lit is white, so that code can tint the bone `light`.
"""
import json, math, uuid
from next_crew import *
from crew_models import GOM
from hub_models import BLOCK, WARML, lines

MAT['birch']=(h('EADBB6'),h('F8EFD6'),h('C4AF82'),h('F3E7C8'),h('B49E72'))
MAT['trunk']=(h('5E3F28'),h('7C5738'),h('402917'),h('6E4C31'),h('402917'))
MAT['teal']=(h('2F8F8A'),h('5DBBB2'),h('1F6562'),h('45A8A0'),h('1F6562'))
MAT['felt']=(h('A8322F'),h('C24A42'),h('7E2222'),h('B63C37'),h('7E2222'))
MAT['cabinet']=(h('F4F5F0'),h('FFFFFA'),h('C6CCC4'),h('FAFBF6'),h('C6CCC4'))
MAT['crate']=(h('C39A62'),h('DDB982'),h('94703F'),h('D2AB72'),h('94703F'))
MAT['rope']=(h('D9C48F'),h('EBDDB3'),h('AF975F'),h('EBDDB3'),h('AF975F'))
MAT['stone']=(h('CFC6B8'),h('E6E0D6'),h('9F9584'),h('DAD2C5'),h('9F9584'))
MAT['iron']=(h('6A675F'),h('8C897F'),h('45433E'),h('7B786F'),h('45433E'))
MAT['wool']=(h('F1EDE2'),h('FBF8F0'),h('D3CBB9'),h('F6F2E8'),h('D3CBB9'))
MAT['seam']=(WARML,)*5
GR,GRL=h('4FA046'),h('7CC46A')
SIDES=('north','south','east','west')
LIT={WH,WHL,WARML}

def fill(c): return lambda im: im.paste(h(c),(0,0,*im.size))
def both(*fs):
    def f(im): [g(im) for g in fs]
    return f
def tub(o,sz,mat,inside,wall=1,down=False,**paint):
    """A box without its top, or without its bottom if `down`. Inside faces get one flat colour."""
    (x,y,z),(w,k,d)=o,sz; t=wall; inn=fill(inside); y0=y if down else y+t
    side=lambda *fs: {**{f:paint[f] for f in fs if f in paint}}
    return [Cube((x,y+k-t if down else y,z),(w,t,d),mat,{**{f:paint[f] for f in ('up','down') if f in paint},('down' if down else 'up'):inn}),
        Cube((x,y0,z),(w,k-t,t),mat,{**side('north'),'south':inn}),Cube((x,y0,z+d-t),(w,k-t,t),mat,{**side('south'),'north':inn}),
        Cube((x,y0,z+t),(t,k-t,d-2*t),mat,{**side('west'),'east':inn}),Cube((x+w-t,y0,z+t),(t,k-t,d-2*t),mat,{**side('east'),'west':inn})]
def sheet_of_light(x,y,z,w,d): return [Cube((x,y,z),(w,0,d),'white',None,['up'])]
def paper(im):   # the director's note: code shows it when there is one
    W,H=im.size; im.paste(h('F5DF8E'),(0,0,W,H)); im.paste(CL,(0,0,W,1))
    for y in range(2,H,2): im.putpixel((1,y),S3); im.putpixel((2,y),S3)
def note(parent,at,face_):
    sz=(4,0,5) if face_=='up' else (4,5,0)
    return Bone('note',parent,at,[Cube(at,sz,'ivory',{face_:paper},[face_])])
def ends(colour,n=2):
    """Another stuff at both ends of a face: the corners of a box."""
    def f(im):
        W,H=im.size; m=MAT[colour]
        for x in (*range(n),*range(W-n,W)):
            for y in range(H): im.putpixel((x,y),m[1] if y==0 else m[2] if y==H-1 else m[0])
    return f
def bands(colour,*xs):
    def f(im):
        W,H=im.size; m=MAT[colour]
        for x in xs:
            for i in(0,1):
                for y in range(H): im.putpixel((x+i,y),m[1] if i==0 else m[0])
    return f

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

# ---- The six small ones ------------------------------------------------------------------------------------------------

def small():
    c=ends('clay'); e=ends('clay',1); B={f:c for f in('north','south')}|{f:e for f in('east','west')}
    return [Bone('root',None,Z),
     Bone('body','root',Z,tub((-5.5,0,-3.5),(11,6,8),'birch','8A744C',**B)),
     Bone('light','body',(0,4.5,.5),sheet_of_light(-4.5,4.5,-2.5,9,6)),Bone('items','body',(0,6,.5)),
     Bone('lid','root',(0,6,4.5),tub((-5.5,6,-3.5),(11,3,8),'birch','A08A5E',down=True,**B,up=both(lines('CDB98C',3,True),ends('clay',2)))+
        [Cube((-1.5,4.5,-4.5),(3,3,1),'clay',{'north':lambda im:im.putpixel((1,1),IV)})]),
     note('lid',(-2,9.06,-2.5),'up')]
def small_anims():
    r=Rig(shut={'lid':Z,**LIGHT_OFF},ajar={'lid':(9,0,0),**LIGHT_ON},open={'lid':(105,0,0),**LIGHT_ON},empty={'lid':(48,0,0),**LIGHT_OFF})
    return {'idle':r.anim(3,'loop','shut','shut'),
     'near':r.anim(.4,'hold','shut','ajar',{**tr(lid=[(0,Z),(.15,(13,0,0),Q),(.25,(6,0,0),S),(.4,(9,0,0),S)]),**light(.4)}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**tr(lid=[(0,(9,0,0)),(.05,Z),(.1,(6,0,0)),(.15,Z),(.2,(4,0,0)),(.25,Z),(.4,(9,0,0),S)])}),
     'open':r.anim(.6,'once','ajar','open',tr(lid=[(0,(9,0,0)),(.05,Z,Q),(.2,(122,0,0),Q),(.35,(98,0,0),S),(.5,(107,0,0),S),(.6,(105,0,0))],root=(None,[(0,Z),(.05,Z),(.15,(0,2,0),Q),(.3,Z,IN),(.6,Z)],[(0,ON),(.05,(1.08,.85,1.08)),(.15,(.94,1.1,.94)),(.3,(1.06,.92,1.06)),(.45,ON,S),(.6,ON)]))),
     'opened':r.anim(2,'loop','open','open',tr(lid=wag(2,(105,0,0),(102,0,0)))),
     'empty':r.anim(.5,'hold','open','empty',{**tr(lid=[(0,(105,0,0)),(.3,(42,0,0),IN),(.4,(52,0,0),S),(.5,(48,0,0),S)]),'light':{'scale':[(0,ON),(.2,OFF),(.5,OFF)]}})},.2

def large():
    s=bands('teal',3,11); b=lines('4A301D',4,True,3); F=both(b,s)
    latch=lambda n,x: Bone(n,'lid',(x+1,10,-5.5),[Cube((x,7,-6.5),(2,3,1),'gold')])
    return [Bone('root',None,Z),
     Bone('body','root',Z,tub((-8,0,-5.5),(16,8,12),'trunk','2B1B10',north=F,south=F,east=b,west=b)),
     Bone('light','body',(0,6.5,.5),sheet_of_light(-7,6.5,-4.5,14,10)),Bone('items','body',(0,8,.5)),
     Bone('lid','root',(0,8,6.5),tub((-8,8,-5.5),(16,4,12),'trunk','3A2517',down=True,north=s,south=s,up=s)+[Cube((-7,12,-4.5),(14,1,10),'trunk',{f:bands('teal',2,10) for f in('up','north','south')})]),
     latch('latch_left',-6),latch('latch_right',4),note('lid',(-2,13.06,-2.5),'up')]
def large_anims():
    up=(112,0,0)
    r=Rig(shut={'lid':Z,'latch_left':Z,'latch_right':Z,**LIGHT_OFF},ajar={'lid':(4,0,0),**LIGHT_ON},open={'lid':(100,0,0),'latch_left':up,'latch_right':up,**LIGHT_ON},empty={'lid':(42,0,0),'latch_left':(20,0,0),'latch_right':(20,0,0),**LIGHT_OFF})
    return {'idle':r.anim(3,'loop','shut','shut'),
     'near':r.anim(.4,'hold','shut','ajar',{**tr(lid=[(0,Z),(.2,(6,0,0),Q),(.4,(4,0,0),S)]),**light(.4)}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**tr(lid=[(0,(4,0,0)),(.05,Z),(.15,(3,0,0)),(.2,Z),(.4,(4,0,0),S)],latch_left=[(0,Z),(.1,(25,0,0)),(.2,Z),(.4,Z)],latch_right=[(0,Z),(.05,Z),(.15,(25,0,0)),(.25,Z),(.4,Z)])}),
     'open':r.anim(.6,'once','ajar','open',tr(latch_left=[(0,Z),(.1,(130,0,0),Q),(.2,up,S),(.6,up)],latch_right=[(0,Z),(.1,Z),(.2,(130,0,0),Q),(.3,up,S),(.6,up)],
        lid=[(0,(4,0,0)),(.15,Z),(.2,Z),(.45,(104,0,0),'easeInOutCubic'),(.6,(100,0,0),S)],root=(None,None,[(0,ON),(.2,(1.03,.95,1.03)),(.45,ON,S),(.5,(1.03,.96,1.03)),(.6,ON)]))),
     'opened':r.anim(2,'loop','open','open',tr(lid=wag(2,(100,0,0),(98,0,0)))),
     'empty':r.anim(.5,'hold','open','empty',{**tr(lid=[(0,(100,0,0)),(.35,(38,0,0),IN),(.5,(42,0,0),S)]),'light':{'scale':[(0,ON),(.2,OFF),(.5,OFF)]}})},.4

# A quarter of the top each, hinged along one edge, so that they open like a pinwheel: front, right, back, left.
HINGE={'petal_1':(-1,0),'petal_2':(0,-1),'petal_3':(1,0),'petal_4':(0,1)}
def tilt(n,deg): x,z=HINGE[n]; return (x*deg,0,z*deg)
CORNERS={'petal_1':(1,-1),'petal_2':(1,1),'petal_3':(-1,1),'petal_4':(-1,-1)}
def golden():
    red=fill('8E2A2A')
    def pane(im):   # a panel sunk into every side
        W,H=im.size; im.paste(GOM,(2,2,W-2,H-3)); im.paste(GO,(3,3,W-2,H-3))
        im.paste(CL,(W//2-1,4,W//2+1,6))
    def petal(n,sx,sz):
        def box(w,k,o,y):
            x=0+o if sx>0 else -w-o; z=0+o if sz>0 else -w-o
            return Cube((x,y,z),(w,k,w),'gold',{'down':red,('west' if sx>0 else 'east'):red,('north' if sz>0 else 'south'):red})
        return Bone(n,'body',(7*sx,12,7*sz),[box(7,4,0,12),box(5,3,0,16),box(2,1,0,19)])
    rim=lambda n,o,sz,f: Bone(n,'body',tuple(o[i]+sz[i]/2 for i in range(3)),[Cube(o,sz,'seam',None,[f])])
    return [Bone('root',None,Z),
     Bone('feet','root',Z,[Cube((x,0,z),(3,3,3),'brass') for x in(-7,4) for z in(-7,4)]),
     Bone('body','root',(0,3,0),tub((-7,3,-7),(14,9,14),'gold','5E2020',**{f:pane for f in SIDES})),
     Bone('light','body',(0,10.5,0),sheet_of_light(-6,10.5,-6,12,12)),Bone('items','body',(0,12,0)),
     *[petal(n,*c) for n,c in CORNERS.items()],
     # The seam, one bone a side.
     rim('seam_1',(-7,11,-7.06),(14,1,0),'north'),rim('seam_2',(7.06,11,-7),(0,1,14),'east'),rim('seam_3',(-7,11,7.06),(14,1,0),'south'),rim('seam_4',(-7.06,11,-7),(0,1,14),'west'),
     note('body',(-2,5,-7.06),'north')]
OUTW=125
def golden_anims():
    P=lambda d:{n:tilt(n,d) for n in HINGE}
    seam=lambda s:{f'seam_{i}':(None,None,s) for i in(1,2,3,4)}
    r=Rig(shut={'body':(None,Z),**P(0),**seam((1,.4,1)),**LIGHT_OFF},ajar={'body':(None,(0,1,0)),**P(5),**seam(ON),**LIGHT_ON},open={'body':(None,(0,3,0)),**P(OUTW),**seam(ON),**LIGHT_ON},empty={'body':(None,Z),**P(55),**seam(OFF),**LIGHT_OFF})
    fall=lambda *k: {n:{'rotation':[(t,tilt(n,d),*e) for t,d,*e in k]} for n in HINGE}
    run={}
    for i in(1,2,3,4):
        t=round(.1+.1*(i-1),2); run[f'seam_{i}']={'scale':[(0,OFF),(t,OFF),(round(t+.05,2),(1,1.8,1),Q),(.6,ON,S),(1,ON)]}
    return {'idle':r.anim(3,'loop','shut','shut',{f'seam_{i}':{'scale':wag(3,(1,.4,1),ON)} for i in(1,2,3,4)}),
     'near':r.anim(.4,'hold','shut','ajar',light(.4)),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**fall((0,5),(.05,0),(.15,3),(.2,0),(.4,5,S))}),
     'open':r.anim(1,'once','ajar','open',{**run,**fall((0,5),(.1,0),(.55,0),(.8,OUTW+7,'easeInOutCubic'),(1,OUTW,S)),**tr(body=([(0,Z),(1,Z)],[(0,(0,1,0)),(.1,(0,1,0)),(.45,(0,4,0),Q),(.55,(0,4,0)),(.8,(0,2.5,0),S),(1,(0,3,0),S)]))}),
     'opened':r.anim(2,'loop','open','open',{**fall((0,OUTW),(1,OUTW-4,S),(2,OUTW,S)),**tr(body=(None,wag(2,(0,3,0),(0,3.6,0))))}),
     'empty':r.anim(.5,'hold','open','empty',{**{n:{'rotation':[(0,tilt(n,OUTW)),(.35,tilt(n,50),IN),(.5,tilt(n,55),S)]} for n in HINGE},'light':{'scale':[(0,ON),(.2,OFF),(.5,OFF)]},**{f'seam_{i}':{'scale':[(0,ON),(.2,OFF),(.5,OFF)]} for i in(1,2,3,4)}})},.75

def weapon():
    def top(im):   # what is in it, in ivory
        W,H=im.size; im.paste(CL,(2,0,3,H)); im.paste(CL,(W-3,0,W-2,H)); y=H//2
        im.paste(IV,(4,y-1,10,y+1)); im.putpixel((3,y-1),IV); im.paste(IV,(10,y-3,11,y+3)); im.paste(OAT2,(11,y-1,13,y+1))
    def clasp(im): W,H=im.size; im.paste(GO,(W//2-1,0,W//2+1,1))
    s=bands('clay',2) ; e=clasp
    stripe=lambda im:[im.paste(CL,(x,0,x+1,im.size[1])) for x in(2,im.size[0]-3)]
    return [Bone('root',None,Z),
     Bone('body','root',Z,tub((-8,0,-5),(16,4,10),'slate','8E2A2A',north=stripe,south=stripe,east=e,west=e)),
     Bone('light','body',(0,2.5,0),sheet_of_light(-7,2.5,-4,14,8)),Bone('items','body',(0,7,0)),
     Bone('rack','body',(0,1,0),[Cube((-6,1,-1),(12,1,2),'wood')]+[Cube((x,2,z),(1,2,1),'wood') for x in(-6,5) for z in(-2,1)]+[Cube((x,1,z),(1,1,1),'wood') for x in(-6,5) for z in(-2,1)]),
     # Hinged at the front: it falls open towards you.
     Bone('lid','root',(0,4,-5),tub((-8,4,-5),(16,3,10),'slate','A8322F',down=True,north=stripe,south=stripe,east=e,west=e,up=top)),
     note('lid',(-2,7.06,-2.5),'up')]
def weapon_anims():
    o=(-185,0,0); up=(0,3,0)
    r=Rig(shut={'lid':Z,'rack':(None,Z),**LIGHT_OFF},ajar={'lid':(-7,0,0),**LIGHT_ON},open={'lid':o,'rack':(None,up),**LIGHT_ON},empty={'lid':(-160,0,0),'rack':(None,Z),**LIGHT_OFF})
    return {'idle':r.anim(3,'loop','shut','shut'),
     'near':r.anim(.4,'hold','shut','ajar',{**tr(lid=[(0,Z),(.2,(-10,0,0),Q),(.4,(-7,0,0),S)]),**light(.4)}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**tr(lid=[(0,(-7,0,0)),(.05,Z),(.1,(-5,0,0)),(.15,Z),(.4,(-7,0,0),S)])}),
     'open':r.anim(.6,'once','ajar','open',tr(lid=[(0,(-7,0,0)),(.05,Z),(.15,(-90,0,0),IN),(.3,o,IN),(.35,(-174,0,0),Q),(.45,o,IN),(.6,o)],rack=(None,[(0,Z),(.2,Z),(.4,(0,3.8,0),Q),(.6,up,S)]))),
     'opened':r.anim(2,'loop','open','open',tr(rack=(None,wag(2,up,(0,3.4,0))))),
     'empty':r.anim(.5,'hold','open','empty',{**tr(lid=[(0,o),(.4,(-155,0,0),S),(.5,(-160,0,0),S)],rack=(None,[(0,up),(.2,Z,IN),(.5,Z)])),'light':{'scale':[(0,ON),(.2,OFF),(.5,OFF)]}})},.3

HEART=["..gg..gg..",".gllgggggg","glgggggggg","gggggggggg",".gggggggg.","..gggggg..","...gggg...","....gg...."]
def medical():
    inside='B9CDBB'
    def door(first):
        def f(im):
            big=Image.new('RGBA',(12,14)); grid(big,1,3,HEART,{'g':GR,'l':GRL}); part=big.crop((first,0,first+6,14)); im.paste(part,(0,0),part)
        return f
    inn={'east':fill(inside)}; ino={'west':fill(inside)}
    return [Bone('root',None,Z),
     Bone('body','root',Z,[Cube((-5,0,-2),(10,1,6),'cabinet'),Cube((-6,1,-2),(12,1,6),'cabinet',{'up':fill(inside)}),Cube((-6,14,-2),(12,1,6),'cabinet',{'down':fill(inside)}),Cube((-5,15,-2),(10,1,6),'cabinet'),
        Cube((-6,2,-2),(1,12,6),'cabinet',inn),Cube((5,2,-2),(1,12,6),'cabinet',ino),Cube((-5,2,3),(10,12,1),'cabinet',{'north':fill(inside)}),Cube((-5,8,0),(10,1,3),'cabinet')]),
     Bone('light','body',(0,8,2.9),[Cube((-5,2,2.9),(10,12,0),'white',None,['north'])]),
     Bone('tray','body',(0,2,0),[Cube((-5,2.05,-2),(10,1,5),'teal'),Cube((-5,3.05,-2),(10,1,1),'teal')]),Bone('items','tray',(0,4,0)),
     Bone('door_left','root',(-6,8,-3),[Cube((-6,1,-3),(6,14,1),'cabinet',{'north':door(6),'south':fill('D8E2D6')}),Cube((-2,6,-4),(1,3,1),'teal')]),
     Bone('door_right','root',(6,8,-3),[Cube((0,1,-3),(6,14,1),'cabinet',{'north':door(0),'south':fill('D8E2D6')}),Cube((1,6,-4),(1,3,1),'teal')]),
     note('door_right',(1.5,9.5,-3.06),'north')]
def medical_anims():
    D=lambda a:{'door_left':(0,a,0),'door_right':(0,-a,0)}
    out=(0,0,-5)
    r=Rig(shut={**D(0),'tray':(None,Z),**LIGHT_OFF},ajar={**D(8),**LIGHT_ON},open={**D(112),'tray':(None,out),**LIGHT_ON},empty={**D(50),'tray':(None,Z),**LIGHT_OFF})
    dd=lambda *k: {'door_left':{'rotation':[(t,(0,a,0),*e) for t,a,*e in k]},'door_right':{'rotation':[(t,(0,-a,0),*e) for t,a,*e in k]}}
    return {'idle':r.anim(3,'loop','shut','shut'),
     'near':r.anim(.4,'hold','shut','ajar',{**dd((0,0),(.2,11,Q),(.4,8,S)),**light(.4)}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**dd((0,8),(.05,0),(.1,6),(.15,0),(.4,8,S))}),
     'open':r.anim(.6,'once','ajar','open',{**dd((0,8),(.05,4),(.25,120,Q),(.4,109,S),(.6,112,S)),**tr(tray=(None,[(0,Z),(.2,Z),(.4,(0,0,-5.6),Q),(.6,out,S)]))}),
     'opened':r.anim(2,'loop','open','open',dd((0,112),(1,109,S),(2,112,S))),
     'empty':r.anim(.5,'hold','open','empty',{**dd((0,112),(.2,112),(.45,46,S),(.5,50)),**tr(tray=(None,[(0,out),(.2,Z,IN),(.5,Z)])),'light':{'scale':[(0,ON),(.2,OFF),(.5,OFF)]}})},.35

def supply():
    slat=lines('A98250',5,False,4)
    def label(im): W,H=im.size; im.paste(KR,(0,0,W,H)); im.paste(STR,(W//2-1,0,W//2+1,H))
    sides=[]
    for y in(2,5):
        sides+=[Cube((-4.5,y,-6),(9,2,1),'crate',{'north':slat}),Cube((-4.5,y,5),(9,2,1),'crate',{'south':slat}),Cube((-6,y,-4.5),(1,2,9),'crate'),Cube((5,y,-4.5),(1,2,9),'crate')]
    return [Bone('root',None,Z),
     Bone('body','root',Z,[Cube((-6.5,0,-6.5),(13,1,13),'crate')]+[Cube((x,1,z),(2,7,2),'crate') for x in(-6.5,4.5) for z in(-6.5,4.5)]+sides),
     # What shows between the slats; gone once it is empty.
     Bone('stuff','body',(0,1,0),[Cube((-4,1,-4),(8,4,8),'kraft',{f:label for f in('north','south','up')})]),
     Bone('light','body',(0,6,0),sheet_of_light(-5,6,-5,10,10)),Bone('items','body',(0,8,0)),
     Bone('lid','root',(-6.5,8,0),[Cube((-6.5,8,z),(13,1,4),'crate',{'up':lines('A98250',6,False,5)}) for z in(-6.5,-2,2.5)]+[Cube((x,9,-6.5),(2,1,13),'crate') for x in(-5.5,3.5)]+
        [Cube((-2.5,9,-1),(5,1,1),'rope'),Cube((-3.5,9,-1),(1,1,2),'rope'),Cube((2.5,9,-1),(1,1,2),'rope')]),
     note('lid',(-2,9.06,-6.5),'up')]
def supply_anims():
    aside=((0,0,15),(-8,-2,0))
    r=Rig(shut={'lid':(Z,Z),'stuff':(None,None,ON),**LIGHT_OFF},ajar={'lid':(Z,(-1,0,0)),'stuff':(None,None,ON),**LIGHT_ON},open={'lid':aside,'stuff':(None,None,ON),**LIGHT_ON},empty={'lid':((0,0,15),(-8,-2,0)),'stuff':(None,None,OFF),**LIGHT_OFF})
    return {'idle':r.anim(3,'loop','shut','shut'),
     'near':r.anim(.4,'hold','shut','ajar',light(.4)),
     'refuse':r.anim(.4,'once','ajar','ajar',RATTLE),
     'open':r.anim(.6,'once','ajar','open',tr(lid=([(0,Z),(.15,Z),(.25,(0,0,19),Q),(.4,(0,0,12),S),(.6,aside[0],S)],[(0,(-1,0,0)),(.15,(-7,0,0),Q),(.25,(-8,-2.4,0),Q),(.4,(-8,-1.6,0),S),(.6,aside[1],S)]))),
     'opened':r.anim(2,'loop','open','open'),
     'empty':r.anim(.5,'hold','open','empty',{'light':{'scale':[(0,ON),(.2,OFF),(.5,OFF)]},**tr(stuff=(None,None,[(0,ON),(.2,OFF,IN),(.5,OFF)]))})},.2

# ---- The big chest, 44 x 34 x 30 -----------------------------------------------------------------------------------------

def big():
    def blocks(im):   # courses of stone, each joint half a stone on
        W,H=im.size; j=h('B3A997')
        for y in range(5,H-1,6): [im.putpixel((x,y),j) for x in range(1,W-1)]
        for r,y in enumerate(range(0,H,6)):
            for x in range(8 if r%2 else 3,W-1,10): [im.putpixel((x,k),j) for k in range(max(y,1),min(y+5,H-1))]
    def tiles(im):    # a terracotta band with squares in it, as on the monument
        W,H=im.size
        if H<4: return
        for x in range(3,W-4,6): im.paste(OAT,(x,1,x+2,H-1))
    def woolly(im):
        W,H=im.size
        for x in range(1,W-1):
            for y in range(1,H-1):
                if (x*5+y*3)%7==0: im.putpixel((x,y),h('D9D2C2'))
    def keyhole(im): woolly(im); im.paste(S2,(2,1,6,4)); im.paste(S2,(3,4,5,7))
    def links(im):
        W,H=im.size
        for y in range(H):
            m=MAT['iron']; k=y%4
            im.putpixel((0,y),m[1] if k!=3 else (0,0,0,0)); im.putpixel((W-1,y),m[2] if k!=3 else (0,0,0,0))
            if W>2: im.putpixel((1,y),m[0] if k in(0,2) else (0,0,0,0) if k==1 else m[1])
    none=lambda im: im.paste((0,0,0,0),(0,0,*im.size))
    C={'north':links,'south':links,'east':none,'west':none}
    chain=lambda n,x: Bone(n,'root',(x+1.5,0,-13),[Cube((x,2,-13),(3,23,1),'iron',C)])
    B={f:blocks for f in SIDES}
    return [Bone('root',None,Z),
     Bone('body','root',Z,[Cube((-22,0,-11),(44,4,26),'clay',{f:tiles for f in SIDES})]+tub((-20,4,-9),(40,16,22),'stone','4B3A30',2,**B)+
        [Cube((x,3.9,z),(4,16,4),'clay') for x in(-21,17) for z in(-10,10)]),
     Bone('light','body',(0,17,2),sheet_of_light(-18,17,-7,36,18)),Bone('items','body',(0,20,2)),
     Bone('lid','root',(0,20,15),[Cube((-22,20,-11),(44,5,26),'stone',{**B,'down':fill('4B3A30')}),Cube((-18,25,-7),(36,5,18),'clay',{f:tiles for f in SIDES}),Cube((-12,30,-3),(24,4,10),'stone',B)]),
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
     'open':r.anim(2.5,'once','ajar','open',{**tr(lock=([(0,Z),(.1,(0,0,-8),S),(.45,(0,0,90),'easeInOutCubic'),(.6,(0,0,90)),(.9,(0,-90,90),IN),(2.5,(0,-90,90))],[(0,Z),(.45,Z),(.6,(0,0,-3),Q),(.9,(0,-15,-9),IN),(1,(0,-14,-9),Q),(1.1,(0,-15,-9),IN),(2.5,(0,-15,-9))]),
          chain_left=drop(.8),chain_right=drop(.95),lid=([(0,Z),(1.85,Z),*[(round(1.85+.05*i,2),lean(a,z)[0]) for i,(a,z) in enumerate(TIP,1)],(2.5,back[0])],[(0,Z),(1.15,Z),(1.85,(0,0,11),S),*[(round(1.85+.05*i,2),lean(a,z)[1]) for i,(a,z) in enumerate(TIP,1)],(2.5,back[1])]),
          root=([(0,Z),(.9,Z),(.95,(0,0,.6)),(1.05,Z),(2.5,Z)],None)),'light':{'scale':[(0,OFF),(1.1,OFF),(1.15,ON),(2.5,ON)]}}),
     'opened':r.anim(2,'loop','open','open'),
     'empty':r.anim(.5,'hold','open','empty',{'light':{'scale':[(0,ON),(.3,OFF),(.5,OFF)]},'lid':{c:[(round(.05*i,2),lean(24-1.6*i,13-.5*i)[j]) for i in range(11)] for j,c in enumerate(CH[:2])}})},1.9

MODELS={'chest_small':(small,small_anims,[2,2,.5],(64,64)),'chest_large':(large,large_anims,[2.5,2.5,.75],(128,128)),'chest_golden':(golden,golden_anims,[3,2.5,.75],(128,128)),
 'chest_weapon':(weapon,weapon_anims,[2.5,1.5,.5],(128,64)),'chest_medical':(medical,medical_anims,[2.5,2,.75],(64,128)),'chest_supply':(supply,supply_anims,[3,2,.75],(128,64)),'chest_big':(big,big_anims,[6,5,1.5],(256,256))}
def main():
    for name,(build,anims,box,size) in MODELS.items():
        bones=build(); layout(bones,size); tex,_=paint(bones,size); glow=Image.new('RGBA',size)
        for x in range(size[0]):
            for y in range(size[1]):
                if tex.getpixel((x,y)) in LIT: glow.putpixel((x,y),tex.getpixel((x,y)))
        tex.save(BLOCK/f'{name}.png'); glow.save(BLOCK/f'{name}_glowmask.png')
        table,reveal=anims(); model=bbmodel(name,bones,table,box,(tex,glow),size); model['geckolib_model_type']='Block'
        # The moment items may rise: a custom instruction keyframe in `open`.
        a=next(a for a in model['animations'] if a['name']=='open')
        a['animators']['effects']={'name':'Effects','type':'effect','keyframes':[{'channel':'timeline','data_points':[{'script':'reveal'}],'uuid':str(uuid.uuid5(uuid.NAMESPACE_URL,f'killclaude/{name}/reveal')),'time':reveal,'color':-1,'interpolation':'linear'}]}
        (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(model),newline='\n')
if __name__=='__main__': main()
