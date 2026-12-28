"""The seven chests, third set (docs/CHESTS.md 5): one box in seven sizes, metals and linings, built from chest_kit.py.

    python3 art/scripts/chest_models.py      needs Pillow

Writes art/models/chest_*.bbmodel, geometry, animations and textures. It exports what Blockbench would (see subagents.py), so it runs without it.
Same bones in all of them: root, body, lid (medical: two doors), light, lock, items, note. Every animation says where every
moving bone is, so any of them can follow any other. `open` begins where `strain` ends.
"""
import math
from next_crew import *
from chest_kit import *

CREAM,LIQ,LIQL,LIQD=h('F5DF8E'),h('3FBF62'),h('8CF0A0'),h('2FA052')
MAT['liquid']=(LIQ,LIQ,LIQD,LIQL,LIQD); MAT['glass']=(h('D5EDF0'),)*5; LIT|={LIQ,LIQL,LIQD,WH,WHL}
def sheet_of_light(x,y,z,w,d): return [Cube((x,y,z),(w,0,d),'white',None,['up'])]
def paper(im):   # the director's note: code shows it when there is one
    W,H=im.size; im.paste(CREAM,(0,0,W,H)); im.paste(CL,(0,0,W,1))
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
    L=Look(OAK,CLAY,hollow(OAK))
    return [Bone('root',None,Z),
     Bone('body','root',Z,trunk((-10,0,-7.5),(20,11,16),L)+handles(-10,5,.5,20,CLAY)),
     Bone('light','body',(0,8.5,.5),sheet_of_light(-8,8.5,-5.5,16,12)),Bone('items','body',(0,10,.5)),
     Bone('lid','root',(0,11,8.5),barrel((-10,11,-7.5),(20,6,16),L,((2,0),(2,3)))),
     Bone('lock','root',(0,11,-8),[star_plate(-3.5,7,-8.5,7,7,CLAY,STAR5,'cream')]),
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
    """The same box stood on end, with a tank for its middle. The frame comes apart in two halves, the glass slides down, and what bubbled in it is a puddle in which the things lie."""
    L=Look(WALNUT,IVORY,hollow(WALNUT))
    def pane(im):
        W,H=im.size; im.paste(CLEAR,(0,0,W,H)); g=h('D5EDF0')
        for x in range(W): im.putpixel((x,0),g); im.putpixel((x,H-1),g)
        for y in range(H): im.putpixel((0,y),g); im.putpixel((W-1,y),g)
        for i in range(3): im.putpixel((2+i,4-i),h('F4FCFD')); im.putpixel((W-5+i,H-3-i),h('F4FCFD'))
        im.putpixel((2,6),h('F4FCFD')); im.putpixel((3,5),h('F4FCFD'))
    def bubbles(im):
        W,H=im.size
        for y in range(H):
            for x in range(W):
                if y<2: im.putpixel((x,y),LIQL)
                elif hash_(x//2,y//3,5)%7==0: im.putpixel((x,y),LIQD)
        for x,y in((2,4),(8,6),(5,11),(3,15),(9,14)):
            if y+1<H and x+1<W: im.paste(LIQL,(x,y,x+2,y+1)); im.putpixel((x,y+1),LIQL)
    def half(n,s):
        x=lambda w: 0 if s>0 else -w
        cap=[bar((x(9),22,-7),(9,2,14),IVORY),Cube((-8 if s<0 else 1,24,-6),(7,1,12),'walnut',all_(L.slope),[*SIDES,'up']),bar((7 if s>0 else -9,24,-7),(2,2,14),IVORY),bar((x(2),24,-7),(2,2,14),IVORY)]
        return Bone(n,'root',(9*s,3,0),cap+[bar((7 if s>0 else -9,3,z),(2,19,2),IVORY) for z in(-7,5)])
    bub=lambda i,x,z: Bone(f'bubble_{i}','body',(x,13,z),[Cube((x-1,12.5,z-1),(2,2,2),'liquid')])
    foot=[Cube((-8,1,-6),(16,1,12),'walnut',all_(L.panel),[*SIDES,'up','down'])]+ring(-9,0,-7,18,3,14,IVORY)
    for a in(-9,5):
        for b in(-7,3): c=bar((a,0,b),(4,2,4),IVORY); c.grow=.35; foot.append(c)
    return [Bone('root',None,Z),Bone('body','root',Z,foot),
     Bone('liquid','body',(0,2.05,0),[Cube((-6,2.05,-4),(12,19,8),'liquid',all_(bubbles,SIDES))]),bub(1,-3,-1),bub(2,3,1),bub(3,1,-2),
     # Green, or the white heart would be lost before it.
     Bone('light','body',(0,12,4.4),[Cube((-6,4,4.4),(12,17,0),'white',{'north':fill(LIQD)},['north'])]),Bone('items','body',(0,8,0)),
     Bone('glass','root',(0,3,0),[Cube((-7,3,-5),(14,19,10),'glass',{**all_(pane,SIDES),'up':fill(CLEAR),'down':fill(CLEAR)})]),
     # In steps like the hearts of the health bar, in a rim of the frame's metal, and it is the lock.
     Bone('lock','glass',(0,13,-5),[Cube((-6.5,7.5,-6),(13,11,1),'ivory2',{**all_(fill(CLEAR)),'north':heart,'south':heart})]),
     half('door_left',-1),half('door_right',1),
     note('door_right',(2.5,16.5,-7.06),'north')]
def heart(im):
    im.paste(CLEAR,(0,0,*im.size))
    art(['..mmm...mmm..','.mddmm.mmddm.','md####m####dm','md#########dm','md##o######dm','md#########dm','.md#######dm.','..md#####dm..','...md###dm...','....md#dm....','.....mdm.....'],{'m':IVORY[3],'d':SOCKET,'#':WHL,'o':WHL})(im)
    for x in range(im.size[0]):
        for y in range(im.size[1]):
            if im.getpixel((x,y))==IVORY[3] and (y>5 or x>9): im.putpixel((x,y),IVORY[1])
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
    L=Look(WALNUT,TEAL,hollow(WALNUT),(-9,6),step=5)
    c=(0,14,-11.5)
    return [Bone('root',None,Z),
     Bone('body','root',Z,trunk((-14,0,-10),(28,16,22),L)+handles(-14,7,1,28,TEAL)),
     Bone('light','body',(0,13.5,1),sheet_of_light(-12,13.5,-8,24,18)),Bone('items','body',(0,14,1)),
     Bone('lid','root',(0,16,12),barrel((-14,16,-10),(28,8,22),L,((2,0),(2,2),(2,5)))),
     # The two bolts of the frame, held by the lock.
     Bone('bar_left','root',(-8,16,-10.5),[bar((-13,14.5,-11),(9,3,1),TEAL,6)]),Bone('bar_right','root',(8,16,-10.5),[bar((4,14.5,-11),(9,3,1),TEAL,6)]),
     Bone('lock','root',c,[star_plate(-4.5,9.5,-11.05,9,9,GOLD,['.......'],'teal')]),
     Bone('ring','lock',c,[Cube((-3.5,10.5,-11.6),(7,7,0),'dark',{'north':both(fill(CLEAR),star(STAR7,'teal'))},['north'])]),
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
    L=Look(WALNUT,STEEL,cloth(RED),(-10,7),trim=STEEL); L.step=4
    SW=['s.........s','hs.......sh','dhs.....shd','.dhs...shd.','..dhs.shd..','...dhshd...','....dhd....','...shdhs...','g.shd.dhs.g','.ghd...dhg.','.bgg...ggb.','bb.gg.gg.bb']
    swords=both(fill(CLEAR),art(SW,{'s':STEEL[4],'h':IRON[3],'d':IRON[1],'g':GOLD[2],'b':WALNUT[4]}))
    lk=lambda n,x: Bone(n,'lock',(x+2,11,-8),[bar((x,6,-9),(5,5,1),GOLD,0,north=plate(GOLD,['o'],'red'))])
    return [Bone('root',None,Z),
     Bone('body','root',Z,trunk((-15,0,-8),(30,9,17),L)+handles(-15,3.5,.5,30,STEEL)),
     Bone('light','body',(0,6.5,.5),sheet_of_light(-13,6.5,-6,26,13)),Bone('items','body',(0,10,.5)),
     Bone('rack','body',(0,2,.5),[Cube((-11,2.1,-2),(2,6,5),'walnut'),Cube((9,2.1,-2),(2,6,5),'walnut'),Cube((-9,4,0),(18,2,1),'walnut'),*[Cube((x,8.1,z),(2,2,1),'gold2') for x in(-11,9) for z in(-2,2)]]),
     Bone('lid','root',(0,9,9),barrel((-15,9,-8),(30,5,17),L,((2,0),(1,3)))+[Cube((-5.5,14.1,-5.5),(11,0,12),'steel2',{'up':swords},['up'])]),
     # A shield between the two locks, with the star.
     Bone('lock','lid',(0,11,-8),[star_plate(-3.5,6,-8.6,7,7,STEEL,STAR5,'red')]),lk('lock_left',-11),lk('lock_right',6),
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
    """The one that makes a scene: four clasps, and a sun of gilded rays that unfolds behind what comes up."""
    L=Look(LACQUER,GOLD,cloth(RED),(-8,5),step=4); y=19
    A=lambda n,x: Bone(n,'body',(x+1.5,y,-11),[bar((x,y-4,-11.6),(3,7,1),GOLD,3)])
    def ray(i):   # blades that taper, long and short; each a hair behind the last, or they flicker where they cross
        z=7+.04*i; steps=((5,6),(3,6),(1,5)) if i%2 else ((3,6),(1,4)); y0=22; out=[]
        for w,k in steps: out.append(bar((-w/2,y0,z),(w,k,1),GOLD)); y0+=k
        return Bone(f'ray_{i}','halo',(0,16,8),out)
    def disc(im):   # half a sun, the star on it
        metal(GOLD)(im); star(STAR5,'white')(im)
    sun=[bar((-w/2,16+y0,6.4),(w,k,2),GOLD) for w,y0,k in((17,0,3),(15,3,3),(11,6,2),(7,8,1))]+[Cube((-3.5,17,5.9),(7,7,1),'gold2',{**M(GOLD),'north':plate(GOLD,STAR5,'white')})]
    return [Bone('root',None,Z),
     Bone('body','root',(0,4,.5),[Cube((-11,5,-10),(22,1,21),'gold2',{},['up','down'])]+ring(-12,4,-11,24,3,23,GOLD,2,5)+trunk((-11,7,-10),(22,12,21),L)+handles(-11,11,.5,22,GOLD)),
     Bone('feet','body',Z,[bar((x,0,z),(5,4,5),GOLD) for x in(-12,7) for z in(-11,7)]),
     Bone('light','body',(0,16.5,.5),sheet_of_light(-9,16.5,-8,18,17)),Bone('items','body',(0,18,.5)),
     Bone('lid','body',(0,y,11),barrel((-12,y,-11),(24,9,23),L,((2,0),(2,2),(3,5)))),
     Bone('halo','body',(0,16,8)),Bone('sun','halo',(0,16,8),sun),*[ray(i) for i in range(1,10)],
     A('clasp_1',-11.5),A('clasp_2',8.5),
     Bone('lock','body',(0,y,-11.5),[star_plate(-5.5,y-5.5,-11.9,11,11,GOLD,['.'],'white')]),
     Bone('star','lock',(0,y,-12),[Cube((-4.5,y-4.5,-12.1),(9,9,0),'dark',{'north':both(fill(CLEAR),star(STAR9,'white'))},['north'])]),
     note('body',(5.5,8,-10.06),'north')]
def golden_anims():
    a=(3,0,0); o=(104,0,0); n=range(1,10); at={i:(0,0,(i-5)*-13.5) for i in n}; UP=(1,1,1); NO=(1,0,1)
    shutR={**{f'ray_{i}':(Z,None,OFF) for i in n},'sun':(None,Z,OFF)}; openR={**{f'ray_{i}':(at[i],None,UP) for i in n},'sun':(None,Z,ON)}
    C=lambda s:{'clasp_1':(Z,Z,s),'clasp_2':(Z,Z,s)}
    base=dict(body=(Z,Z),halo=Z)
    r=Rig(shut={**base,**shutR,**C(ON),'lid':Z,'lock':(Z,Z,ON),'star':(Z,None,ON),**LIGHT_OFF},ajar={**base,**shutR,**C(ON),'lid':a,'lock':(Z,Z,ON),'star':(Z,None,ON),**LIGHT_ON},
        open={**base,**openR,**C(OFF),'lid':o,'lock':(Z,Z,OFF),'star':(Z,None,OFF),**LIGHT_ON},empty={**base,**shutR,**C(OFF),'lid':(34,0,0),'lock':(Z,Z,OFF),'star':(Z,None,OFF),**LIGHT_OFF})
    def pop(t,s):   # a clasp springs off to its side and is gone
        e=round(t+.25,2); return ([(0,Z),(t,Z),(e,(40,0,70*s)),(1,(40,0,70*s))],[(0,Z),(t,Z),(round(t+.1,2),(-6*s,4,-5),Q),(e,(-10*s,-6,-7),IN),(1,(-10*s,-6,-7))],[(0,ON),(round(t+.15,2),ON),(e,OFF),(1,OFF)])
    def unfold(i):
        t=round(.55+.05*(abs(i-5)//2),2); far=tuple(1.12*v for v in at[i])
        return ([(0,Z),(.55,Z),(.75,far,OUT),(.9,at[i],S),(1,at[i])],None,[(0,OFF),(.5,OFF),(.55,(1,.1,1)),(.75,(1,1.25,1),OUT),(.9,UP,S),(1,UP)])
    turn=lambda length,end,far: [(0,Z),(length,(0,0,far),S),(end,(0,0,far))]
    return {'idle':r.anim(3,'loop','shut','shut',{'star':{'scale':wag(3,ON,(1.12,1.12,1))}}),
     'near':r.anim(.4,'hold','shut','ajar',{**light(.4),**tr(lid=[(0,Z),(.2,(5,0,0),Q),(.4,a,S)],star=(None,None,[(0,ON),(.2,(1.25,1.25,1),Q),(.4,ON,S)]))}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLE,**tr(lid=[(0,a),(.05,Z),(.15,(3,0,0)),(.2,Z),(.4,a,S)],star=([(0,Z),(.1,(0,0,-25)),(.2,(0,0,20)),(.3,(0,0,-8)),(.4,Z,S)],None,[(0,ON),(.1,(.7,.7,1)),(.4,ON)]))}),
     'strain':r.anim(.4,'once','ajar','ajar',tr(lid=knock(a,(9,0,0)),star=(None,None,[(0,ON),(.1,(1.15,1.15,1)),(.2,ON),(.3,(1.3,1.3,1)),(.4,ON)]),clasp_1=tremble(5),clasp_2=tremble(-5))),
     # The star winds up, one clasp goes, then the other, it holds its breath, and everything comes at once.
     'open':r.anim(1,'once','ajar','open',{**tr(
        star=([(0,Z),(.45,(0,0,-540),'easeInCubic'),(1,(0,0,-540))],None,[(0,ON),(.3,(1.2,1.2,1)),(.45,(1.5,1.5,1),IN),(.5,OFF),(1,OFF)]),
        lock=(None,[(0,Z),(.45,Z),(.6,(0,-3,-6),Q),(1,(0,-3,-6))],[(0,ON),(.45,ON),(.6,OFF,IN),(1,OFF)]),
        clasp_1=pop(.15,1),clasp_2=pop(.3,-1),
        lid=[(0,a),(.1,Z),(.45,Z),(.6,(122,0,0),IN),(.7,(95,0,0),S),(.8,(108,0,0),S),(.9,o,S),(1,o)],
        body=([(0,Z),(.15,Z),(.2,(0,0,-4)),(.3,Z,S),(.35,(0,0,4)),(.45,Z,S),(1,Z)],[(0,Z),(.45,Z),(.6,(0,5,0),Q),(.75,Z,IN),(1,Z)]),
        sun=(None,[(0,(0,-6,0)),(.5,(0,-6,0)),(.7,Z,OUT),(1,Z)],[(0,OFF),(.5,OFF),(.55,ON),(1,ON)]),
        root=(None,None,[(0,ON),(.4,(1.07,.86,1.07),S),(.45,(1.09,.84,1.09)),(.55,(.94,1.1,.94),Q),(.7,ON),(.75,(1.06,.92,1.06)),(.9,ON,S),(1,ON)])),
        **{k:v for i in n for k,v in tr(**{f'ray_{i}':unfold(i)}).items()}}),
     'opened':r.anim(2,'loop','open','open',{**tr(halo=[(0,Z),(.5,(0,0,2),S),(1.5,(0,0,-2),S),(2,Z,S)]),**{f'ray_{i}':{'rotation':hold(at[i],0,2),'scale':wag(2,UP,(1,1.1 if i%2 else .92,1))} for i in n}}),
     'empty':r.anim(.5,'hold','open','empty',{**tr(lid=[(0,o),(.35,(28,0,0),IN),(.5,(34,0,0),S)]),**{f'ray_{i}':{'rotation':[(0,at[i]),(.3,Z,IN),(.5,Z)],'scale':[(0,UP),(.25,(1,.2,1),IN),(.3,OFF),(.5,OFF)]} for i in n},'sun':{'position':[(0,Z),(.3,(0,-6,0),IN),(.5,Z)],'scale':[(0,ON),(.3,ON),(.35,OFF),(.5,OFF)]},**going()})},.75

def supply():
    """The plain one: the same box without a lid that rounds, and with paint for a star."""
    def slats(im):
        wood(PINE,3,seed=2)(im); W,H=im.size
        for y in range(2,H,3):
            for x in range(1,W-1): im.putpixel((x,y),h('2E1D0E'))
    L=Look(PINE,IRON,hollow(PINE),panel=slats); top=both(wood(PINE,3,seed=4),star(STAR7,'plain'))
    def label(im): W,H=im.size; im.paste(KR,(0,0,W,H)); im.paste(STR,(W//2-1,0,W//2+1,H)); im.paste(STR,(0,H//2,W,H//2+1))
    L.post=2
    return [Bone('root',None,Z),
     Bone('body','root',Z,trunk((-8,0,-7),(16,8,15),L,False)),
     # Parcels; gone once it is empty.
     Bone('stuff','body',(0,2,0),[Cube((-5,1.1,-4),(6,4,6),'kraft',{f:label for f in('north','south','up')}),Cube((2,1.1,-2),(3,3,6),'kraft')]),
     Bone('light','body',(0,5.5,.5),sheet_of_light(-6,5.5,-5,12,11)),Bone('items','body',(0,7,.5)),
     Bone('lid','root',(-8,8,.5),ring(-8,8,-7,16,3,15,IRON)+[Cube((-7,8.5,-6),(14,3,13),'pine',{**all_(slats),'up':top,'down':wood(PINE,3)})]),
     Bone('lock','lid',(0,10,-7),[star_plate(-2.5,6,-8,5,5,IRON,['o'],'plain')]),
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
    """The same box in stone and clay, the monument's stuff, held shut by two chains and a wool."""
    def courses(im):   # blocks of stone, each joint half a stone on
        W,H=im.size
        for x in range(W):
            for y in range(H):
                r,k=divmod(y,6); a=(x+(5 if r%2 else 0))%10; g=hash_(x//2,y,r)%9; b=hash_((x+(5 if r%2 else 0))//10,r,W)%3-1
                im.putpixel((x,y),STONE[0] if k==5 or a==9 else STONE[4] if k==0 and g<5 else STONE[3] if k==0 or a==0 else tone(STONE,2+(g==0)-(g in(1,2))+(b if g in(3,4,5) else 0)))
    def squares(im):   # a band with the monument's squares
        metal(CLAY)(im); W,H=im.size
        for x in range(3,W-4,6):
            if H>3: im.paste(OAT,(x,1,x+2,H-1)); im.putpixel((x+1,H-2),OAT2)
    L=Look(STONE,CLAY,hollow(STONE),(-16,11),strap=5,post=4,trim=GOLD,panel=courses); B=Look(STONE,CLAY,hollow(WALNUT),(),post=4,trim=GOLD,panel=courses)
    L.slope=both(slope(STONE),lambda im:[im.putpixel((x,y),STONE[1]) for x in range(6,im.size[0],9) for y in range(1,im.size[1])]); L.end=both(slope(STONE),edge(CLAY))
    def woolly(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),h(('F1EDE2','FBF8F0','DDD6C6')[hash_(x//2,y//2,3)%3 if (x+y)%2 else 0]))
        for x in range(W): im.putpixel((x,H-1),h('CFC7B6'))
    def links(im):
        W,H=im.size
        for y in range(H):
            k=y%4
            im.putpixel((0,y),STEEL[4] if k!=3 else CLEAR); im.putpixel((W-1,y),STEEL[2] if k!=3 else CLEAR)
            if W>2: im.putpixel((1,y),STEEL[3] if k in(0,2) else CLEAR if k==1 else STEEL[4])
    none=fill(CLEAR); C={'north':links,'south':links,'east':none,'west':none}
    chain=lambda n,x: Bone(n,'root',(x+1.5,0,-13),[Cube((x,2,-13),(3,23,1),'steel2',C)])
    plinth=ring(-22,0,-11,44,4,26,CLAY,3)
    for q in plinth: q.paint={**q.paint,**all_(squares,SIDES)}
    return [Bone('root',None,Z),
     Bone('body','root',Z,plinth+[Cube((-20,2,-9),(40,1,22),'stone2',{},['up'])]+trunk((-20,4,-9),(40,16,22),B)),
     Bone('light','body',(0,17,2),sheet_of_light(-17,17,-6,34,16)),Bone('items','body',(0,20,2)),
     Bone('lid','root',(0,20,15),barrel((-22,20,-11),(44,14,26),L,((4,0),(4,3),(4,7)))),
     chain('chain_left',-15),chain('chain_right',12),
     Bone('lock','root',(0,17,-13),[Cube((-5,12,-15),(10,10,4),'ivory',{**all_(woolly),'north':both(woolly,lambda im:im.paste(SOCKET,(1,1,9,9)),star(STAR7,'cream'))})]),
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

MODELS={'chest_small':(small,small_anims,[3,2.5,1]),'chest_large':(large,large_anims,[4,4,1.5]),'chest_golden':(golden,golden_anims,[5,4,1.5]),
 'chest_weapon':(weapon,weapon_anims,[3,2.5,1]),'chest_medical':(medical,medical_anims,[4,2.5,1]),'chest_supply':(supply,supply_anims,[3,2,.75]),'chest_big':(big,big_anims,[6,5,1.5])}
def main():
    for name,(build,anims,box_) in MODELS.items():
        table,reveal=anims(); deliver(name,build(),table,box_,reveal)
if __name__=='__main__': main()
