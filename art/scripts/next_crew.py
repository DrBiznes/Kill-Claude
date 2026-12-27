"""The enemies of batch A except the Scraper: Legacy, Linter, Uploader (docs/ENEMIES.md 8), in the look of docs/m1/models.md.

    python3 art/scripts/next_crew.py      needs Pillow

Writes art/models/<name>.bbmodel and the textures with their glowmasks. Open the .bbmodel files in Blockbench,
run geckolib_validate_model and export geometry and animations from there; edit this script, not its output.
Same space and signs as crew_models.py: +x leans back or swings an arm forward.
"""
import json
from PIL import Image
from crew_models import ROOT, TEX, ON, OFF, S1, S2, S3, IV, OAT, OAT2, OR, ORL, GO, GOD, CL, CLD, MAT, Bone, Cube, bbmodel, face_img, grid, h, hold, places, show

BL,BLL=h('2E9BFF'),h('A9D6FF')
WH,WHL=h('FFFDF2'),h('FFFFFF')   # the white light of what neither shoots nor makes waves
KR,KRL,KRD,STR=h('C79A5E'),h('DDB883'),h('9A7040'),h('F4EBDA')
MAT['kraft']=(KR,KRL,KRD,KRL,KRD)
MAT['red']=(h('C8402F'),h('E56A55'),h('932B20'),h('E56A55'),h('932B20'))
MAT['wood']=(h('E2BE8C'),h('F0D6AE'),h('BF9762'),h('F0D6AE'),h('BF9762'))
MAT['blue']=(BL,BLL,BL,BL,BL)
MAT['white']=(WH,WHL,WH,WH,WH)
S='easeInOutSine'; OUT,IN,Q='easeOutCubic','easeInQuad','easeOutQuad'; B1='easeOutBack'
Z=(0,0,0)

def plane(rows,key,ground=S1):
    """A flat picture that faces the front."""
    key={'.':ground,**key}
    return {'north':lambda im:grid(im,0,0,rows,key)}
def face(name,parent,pivot,at,rows,key): return Bone(name,parent,pivot,[Cube(at,(len(rows[0]),len(rows),0),'dark',plane(rows,key),['north'])])
def tr(**bones):
    """bone=(rotation keys, position keys, scale keys); None or missing for what rests."""
    out={}
    for b,v in bones.items():
        v=v if isinstance(v,tuple) else (v,)
        out[b]={c:k for c,k in zip(('rotation','position','scale'),v) if k}
    return out
def wag(length,a,b=None):
    """Rest or a, over to b and back."""
    a,b=(Z,a) if b is None else (a,b)
    return [(0,a),(length/2,b,S),(length,a,S)]
HURT=(.25,'once',tr(root=([(0,Z),(.05,(6,0,5)),(.15,(-2,0,-3)),(.25,Z)],[(0,Z),(.05,(0,0,1.5)),(.25,Z)],[(0,ON),(.05,(1.1,.88,1.1)),(.25,ON,B1)])))
SPAWN=lambda drop=6: tr(root=(None,[(0,(0,drop,0)),(.3,Z,IN),(.8,Z)],[(0,(.2,.2,.2)),(.3,(.9,1.12,.9),Q),(.4,(1.18,.78,1.18)),(.6,ON,B1),(.8,ON)]))
GONE=[(0,ON),(.35,ON),(.6,OFF,IN)]

# ---- Legacy: a machine nobody dares to switch off, 2.4 x 3.6 ----------------------------------------------------------

def legacy():
    calm=["......",".i..i.",".i..i.","......"]; mad=["o....o","oo..oo",".o..o.","......"]
    def cabinet(im):
        W,H=im.size
        for y in range(4,H-3,3): [im.putpixel((x,y),OAT2) for x in range(3,W-3)]
    def note(im):   # the warning, faded: lines, and a triangle that means it
        W,H=im.size; im.paste(h('F2D98B'),(0,0,W,H))
        for x in range(W): im.putpixel((x,H-1),h('D3B45E'))
        grid(im,1,1,["...##...","..#..#..",".#.##.#.","########"],{'#':h('8A5A1C')})
        for y,w in((6,7),(8,5)): [im.putpixel((1+x,y),h('B8965A')) for x in range(w) if x!=3]
        im.putpixel((W-1,0),OAT); im.putpixel((W-1,H-1),OAT)
    def lamps(im):
        W,H=im.size
        for i,c in enumerate((S2,GO,S2,S2,CLD)): im.paste(c,(4+i*2,3,5+i*2,5))
        for y in range(8,H-2,2): [im.putpixel((x,y),OAT2) for x in range(4,14)]
    def knuckles(im):
        W,H=im.size
        for x in range(1,W-1):
            if x%4: im.putpixel((x,H-4),S3); im.putpixel((x,H-5),S3)
    def pads(im): W,H=im.size; im.paste(BL,(3,3,W-3,H-3)); im.paste(BLL,(5,5,W-5,H-5))
    def seam(im): W,H=im.size; [im.putpixel((x,H//2),S1) for x in range(W)]
    F={'north':knuckles,'down':pads}
    def light_knuckles(im):
        W,H=im.size
        for x in range(1,W-1):
            if x%4: im.putpixel((x,H-4),OAT2); im.putpixel((x,H-5),OAT2)
    FL={'north':light_knuckles,'down':pads}
    cable=lambda x,n,z=8: [Cube((x,26-n,z),(1,n,1),'dark'),Cube((x-.5,24-n,z-.5),(2,2,2),'brass')]
    return [Bone('root',None,Z),
     Bone('leg_left','root',(-7,8,0),[Cube((-12,0,-8),(10,4,15),'slate'),Cube((-10,4,-4),(6,6,8),'dark')]),Bone('leg_right','root',(7,8,0),[Cube((2,0,-8),(10,4,15),'slate'),Cube((4,4,-4),(6,6,8),'dark')]),
     Bone('body','root',(0,9,0),[Cube((-11,9,-7),(22,16,14),'oat',{'north':cabinet,'south':cabinet}),Cube((-12,24,-8),(24,3,16),'slate'),Cube((-17,27,-9),(34,15,18),'ivory',{'north':lamps,'east':seam,'west':seam}),
        Cube((-14,30,-9.06),(10,11,0),'oat',{'north':note},['north']),Cube((8,42,2),(5,11,5),'grey'),Cube((7,53,1),(7,3,7),'slate')]),
     Bone('cables','body',(0,26,8),cable(-8,14)+cable(-3,19)+cable(1,10)+cable(6,16)),
     Bone('head','body',(0,42,-4),[Cube((-4,42,-8),(8,7,8),'slate'),Cube((-1,49,-5),(2,2,2),'brass')]),
     face('face','head',(0,45,-8),(-3,43.5,-8.06),calm,{'i':IV}),face('face_mad','head',(0,45,-8),(-3,43.5,-8.12),mad,{'o':OR}),
     # Right arm: shoulder on top, cuff at the fist. Left arm: put on upside down, in the wrong colour.
     Bone('arm_right','body',(20,38,0),[Cube((17,33,-5),(8,10,10),'slate'),Cube((18,20,-3),(6,13,6),'dark'),Cube((17,20,-4),(8,3,8),'brass')]),Bone('fist_right','arm_right',(21,20,0),[Cube((15,7,-7),(13,13,14),'slate',F)]),
     Bone('arm_left','body',(-20,38,0),[Cube((-25,40,-4),(8,3,8),'brass'),Cube((-24,27,-3),(6,13,6),'oat'),Cube((-25,19,-5),(8,10,10),'ivory')]),Bone('fist_left','arm_left',(-21,20,0),[Cube((-28,6,-7),(13,13,14),'ivory',FL)])]
def legacy_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    step=lambda s: ([(0,(12*s,0,0)),(.25,(0,0,0)),(.5,(-12*s,0,0)),(.75,(0,0,0)),(1,(12*s,0,0))],[(0,(0,1.2,0)),(.25,(0,3.5 if s<0 else 0,0)),(.5,(0,1.2,0)),(.75,(0,3.5 if s>0 else 0,0)),(1,(0,1.2,0))])
    up=(168,0,14); hit=(38,0,6); r=lambda v:(v[0],-v[1],-v[2])
    def arms(keys): return tr(arm_left=[(t,v,*e) for t,v,*e in keys],arm_right=[(t,r(v),*e) for t,v,*e in keys])
    return {
     'idle':(2,'loop',{**tr(body=(wag(2,(0,0,-.8),(0,0,.8)),wag(2,(0,-.6,0))),head=[(0,Z),(.5,(0,18,0),S),(1.5,(0,-18,0),S),(2,Z,S)],cables=wag(2,(4,0,-3),(2,0,3)),arm_left=wag(2,(3,0,-2)),arm_right=wag(2,(-3,0,2))),**F(2)}),
     'move':(1,'loop',{**tr(leg_left=step(1),leg_right=step(-1),body=([(0,(-3,0,0)),(.25,(-3,0,-4),S),(.75,(-3,0,4),S),(1,(-3,0,0),S)],[(0,Z),(.25,(0,1.5,0),S),(.5,Z,S),(.75,(0,1.5,0),S),(1,Z,S)]),
          arm_left=wag(1,(-16,0,-3),(16,0,-3)),arm_right=wag(1,(16,0,3),(-16,0,3)),cables=[(0,(6,0,0)),(.25,(6,0,7),S),(.75,(6,0,-7),S),(1,(6,0,0),S)],head=[(0,Z),(.25,(0,0,4),S),(.75,(0,0,-4),S),(1,Z,S)]),**F(1)}),
     'telegraph_slam':(1.2,'hold',{**arms([(0,Z),(.2,(-14,0,-4),S),(.8,up,'easeInOutCubic'),(1.2,(176,0,14))]),
        **tr(body=([(0,Z),(.2,(-4,0,0),S),(.8,(10,0,0),'easeInOutCubic'),(1.2,(12,0,0))],[(0,Z),(.2,(0,-1,0),S),(1.2,(0,0,2),S)]),head=[(0,Z),(.8,(-8,0,0),S),(1.2,(-8,0,0))],cables=[(0,Z),(.8,(-10,0,0),S),(1.2,(-10,0,0))]),**F(1.2,.2)}),
     # Down at 0.15 s. The fists stay in the floor until 1.65 s and only then come free.
     'attack_slam':(2,'once',{**arms([(0,(176,0,14)),(.15,hit,IN),(1.65,hit),(2,Z,S)]),
        **tr(body=([(0,(12,0,0)),(.15,(-30,0,0),IN),(.6,(-28,0,0),Q),(.8,(-26,0,1.5),S),(1,(-29,0,-1.5),S),(1.2,(-25,0,2),S),(1.4,(-29,0,-2),S),(1.65,(-24,0,0),S),(1.75,(6,0,0),Q),(2,Z,S)],[(0,(0,0,2)),(.15,(0,-2,1),IN),(1.65,(0,-2,1)),(2,Z,S)]),
          head=[(0,(-8,0,0)),(.15,(18,0,0),IN),(.6,(14,0,0)),(1.65,(14,0,0)),(2,Z,S)],cables=[(0,(-10,0,0)),(.15,(26,0,0),Q),(.4,(-6,0,0),S),(.7,(4,0,0),S),(2,Z,S)]),**F(2,0,1.7)}),
     'hurt':(.25,'once',tr(root=([(0,Z),(.05,(2.5,0,1.5)),(.15,(-1,0,-1)),(.25,Z)],None,[(0,ON),(.05,(1.03,.96,1.03)),(.25,ON)]))),
     'spawn':(.8,'once',{**tr(root=(None,None,[(0,(.6,.05,.6)),(.4,(.95,1.06,.95),OUT),(.55,(1.04,.95,1.04)),(.7,ON),(.8,ON)]),cables=[(0,Z),(.45,(12,0,0)),(.65,(-6,0,0),S),(.8,Z,S)]),**arms([(0,(0,0,20)),(.4,(0,0,-22),S),(.8,Z,S)]),**F(.8)}),
     'death':(.6,'hold',{**arms([(0,Z),(.3,(60,0,-30),Q),(.6,(20,0,-10),IN)]),**tr(root=(None,None,[(0,ON),(.45,ON),(.6,OFF,IN)]),body=([(0,Z),(.15,(6,0,3)),(.45,(-34,0,-6),IN),(.6,(-34,0,-6))],[(0,Z),(.45,(0,-5,0),IN),(.6,(0,-5,0))]),head=[(0,Z),(.45,(-40,0,20),IN),(.6,(-40,0,20))]),**F(.6)})}

# ---- Linter: a fusspot behind a shield, 1.0 x 1.8 ---------------------------------------------------------------------

def linter():
    calm=["......",".i..i.",".i..i.","......"]; mad=["b....b","bb..bb",".b..b.","......"]
    def front(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                if x in(1,W-2) or y in(1,H-2): im.putpixel((x,y),OAT)
        im.paste(S1,(2,5,W-2,7))
        for y,w in((12,6),(14,4),(16,7),(18,3)): [im.putpixel((2+x,y),OAT2) for x in range(w)]
        [im.putpixel((x,17),h('C8402F')) for x in range(2,9)]
    def ring(im): grid(im,0,0,[".ggg.","g...g","g...g","g...g",".ggg."],{'g':GO}); clear(im)
    def clear(im):
        for x in range(im.size[0]):
            for y in range(im.size[1]):
                if im.getpixel((x,y))!=GO: im.putpixel((x,y),(0,0,0,0))
    def lead(im): W,H=im.size; im.paste(S1,(0,H-1,W,H)); 
    return [Bone('root',None,Z),
     Bone('leg_left','root',(-2,8,1),[Cube((-3,0,0),(2,8,2),'slate'),Cube((-3.5,0,-1.95),(3,1,4),'dark')]),Bone('leg_right','root',(2,8,1),[Cube((1,0,0),(2,8,2),'slate'),Cube((.5,0,-1.95),(3,1,4),'dark')]),
     Bone('body','root',(0,8,1),[Cube((-3,8,-1),(6,12,4),'slate'),Cube((-4,18,-2),(8,3,6),'oat'),Cube((-1,21,0),(2,2,2),'dark'),Cube((-1,18,-2.5),(2,1,1),'red')]),
     Bone('head','body',(0,23,1),[Cube((-4,23,-2),(8,6,6),'ivory')]),
     face('face','head',(0,26,-2),(-3,24,-2.06),calm,{'i':IV}),face('face_mad','head',(0,26,-2),(-3,24,-2.12),mad,{'b':BL}),
     # The one mistake: the shield wears the spectacles.
     Bone('shield','body',(-3,13,-3),[Cube((-6,1,-8),(12,22,2),'ivory',{'north':front}),Cube((-5,14.5,-8.6),(5,5,0),'ivory',{'north':ring},['north']),Cube((0,14.5,-8.6),(5,5,0),'ivory',{'north':ring},['north']),
        Cube((-1,16.5,-8.65),(2,1,0),'brass',None,['north']),Cube((-1,11,-6),(2,4,1),'dark'),Cube((-4,12,-5),(5,2,2),'slate'),Cube((-5,12,-3),(2,2,4),'slate')]),
     Bone('arm','body',(5,19,1),[Cube((4,12,0),(2,8,2),'oat2')]),
     Bone('pencil','arm',(7,13,1),[Cube((6,5,0),(2,17,2),'red'),Cube((6,22,0),(2,1,2),'brass'),Cube((6,23,0),(2,2,2),'clay'),Cube((6,3,0),(2,2,2),'wood'),Cube((6.5,1,.5),(1,2,1),'blue')])]
def linter_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    step=lambda s: ([(0,(24*s,0,0)),(.4,(-24*s,0,0)),(.8,(24*s,0,0))],[(0,(0,.7,0)),(.2,(0,0 if s>0 else 1.5,0)),(.4,(0,.7,0)),(.6,(0,1.5 if s>0 else 0,0)),(.8,(0,.7,0))])
    up,stab=(150,0,-6),(24,0,0)
    return {
     'idle':(2,'loop',{**tr(body=(None,wag(2,(0,-.4,0))),head=[(0,Z),(.3,(-6,14,0),S),(.9,(-6,14,0)),(1.2,(-6,-14,0),S),(1.7,(-6,-14,0)),(2,Z,S)],shield=(None,wag(2,(0,.3,0))),arm=wag(2,(4,0,2)),pencil=[(0,Z),(1.3,Z),(1.4,(0,0,-10)),(1.5,Z),(1.6,(0,0,-10)),(1.7,Z),(2,Z)]),**F(2)}),
     'move':(.8,'loop',{**tr(leg_left=step(1),leg_right=step(-1),body=([(0,(-4,0,0)),(.2,(-4,0,-2.5),S),(.6,(-4,0,2.5),S),(.8,(-4,0,0),S)],None),head=hold((2,0,0),0,.8),shield=([(0,(4,0,0)),(.2,(4,0,2.5),S),(.6,(4,0,-2.5),S),(.8,(4,0,0),S)],[(0,Z),(.2,(0,.8,0),S),(.4,Z,S),(.6,(0,.8,0),S),(.8,Z,S)]),arm=wag(.8,(-8,0,3),(10,0,3))),**F(.8)}),
     # Pencil up behind the shield, on its toes. The shield never opens.
     'telegraph_wave':(.8,'hold',{**tr(arm=[(0,Z),(.45,up,B1),(.8,(158,0,-6))],pencil=[(0,Z),(.45,(-150,0,0),OUT),(.8,(-158,0,0))],body=([(0,Z),(.45,(6,0,0),OUT),(.8,(8,0,0))],[(0,Z),(.45,(0,1.5,0),OUT),(.8,(0,1.5,0))]),
          shield=([(0,Z),(.45,(-6,0,0),OUT),(.8,(-8,0,0))],None),leg_left=(None,[(0,Z),(.45,(0,.6,0)),(.8,(0,.6,0))]),leg_right=(None,[(0,Z),(.45,(0,.6,0)),(.8,(0,.6,0))])),**F(.8,.1)}),
     'attack_wave':(.6,'once',{**tr(arm=[(0,(158,0,-6)),(.1,stab,IN),(.35,stab),(.6,Z,S)],pencil=([(0,(-158,0,0)),(.1,(-14,0,0),IN),(.35,(-14,0,0)),(.6,Z,S)],None),body=([(0,(8,0,0)),(.1,(-10,0,0),IN),(.35,(-8,0,0)),(.6,Z,S)],[(0,(0,1.5,0)),(.1,(0,-1.2,0),IN),(.35,(0,-1.2,0)),(.6,Z,S)]),
          shield=([(0,(-8,0,0)),(.1,(10,0,0),IN),(.35,(8,0,0)),(.6,Z,S)],[(0,Z),(.1,(0,1.2,0)),(.35,(0,1.2,0)),(.6,Z,S)]),leg_left=(None,[(0,(0,.6,0)),(.1,Z),(.6,Z)]),leg_right=(None,[(0,(0,.6,0)),(.1,Z),(.6,Z)])),**F(.6,0,.45)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**SPAWN(),**tr(shield=(None,[(0,(0,14,0)),(.4,(0,14,0)),(.55,Z,IN),(.65,(0,1,0)),(.8,Z)]),arm=[(0,Z),(.45,(40,0,0)),(.8,Z,S)]),**F(.8)}),
     # The shield falls flat on its face, and it looks down at it before it goes.
     'death':(.6,'hold',{**tr(root=(None,None,[(0,ON),(.42,ON),(.6,OFF,IN)]),shield=([(0,Z),(.35,(-80,0,0),IN),(.6,(-80,0,0))],[(0,Z),(.35,(0,-6,-8),IN),(.6,(0,-6,-8))]),body=([(0,Z),(.35,(12,0,0),S),(.6,(12,0,0))],None),head=[(0,Z),(.3,(-34,0,0),S),(.6,(-34,0,0))],arm=[(0,Z),(.3,(20,0,40),Q),(.6,(20,0,40))]),**F(.6)})}

# ---- Uploader: a pillar box that walks, 0.9 x 1.4 ---------------------------------------------------------------------

def uploader():
    calm=["........",".ii..ii.",".ii..ii.","...ii...","........"]; mad=["oo....oo",".oo..oo.","........","..oooo..","........"]
    def string(im):
        W,H=im.size
        for x in range(W): im.putpixel((x,H//2),STR)
        for y in range(H): im.putpixel((W//2,y),STR)
    P={f:string for f in('up','north','south','east','west')}
    def label(im):   # the one mistake: address and stamp stand on their heads
        im.paste(STR,(2,8,10,12)); im.paste(CL,(2,10,4,12))
        for y,x0,x1 in((11,6,10),(9,5,10)): [im.putpixel((x,y),S3) for x in range(x0,x1)]
    def mouth(im):
        W,H=im.size; im.paste(S1,(1,1,W-1,H-1)); im.paste(OR,(3,3,W-3,H-3)); im.paste(ORL,(5,5,W-5,H-5))
    def under(im): W,H=im.size; im.paste(S1,(1,1,W-1,H-1))
    return [Bone('root',None,Z),
     Bone('body','root',(0,6,0),[Cube((-6,5,-5),(12,12,10),'ivory',{'north':label}),Cube((-5,4,-4),(10,1,8),'slate'),Cube((-7,16,-6),(14,2,12),'clay',{'up':mouth}),
        Cube((5,7,-1),(4,4,4),'kraft',P),Cube((-3,8,4),(5,5,3),'kraft',P)]),
     Bone('lid','body',(0,18,6),[Cube((-7,18,-6),(14,2,12),'clay',{'down':under}),Cube((-5,20,-4),(10,2,8),'ivory')]),
     Bone('parcel','body',(0,14,0),[Cube((-3,11,-3),(6,6,6),'kraft',P)]),
     face('face','body',(0,13,-5),(-4,11,-5.06),calm,{'i':IV}),face('face_mad','body',(0,13,-5),(-4,11,-5.12),mad,{'o':OR}),
     *[Bone(f'legs_{i}','root',(x+1,5,z+1),[Cube((x,0,z),(2,5,2),m),Cube((x-.5,0,z-1.5),(3,1,3),m)]) for i,x,z,m in((1,-1,-4,'slate'),(2,-5,2,'ivory'),(3,3,2,'slate'))]]
def uploader_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    hop=lambda d: ([(round(.6*i/6,2),(22*[0,1,0,-1,-.5,0,0][(i+d)%6],0,0)) for i in range(6)]+[(.6,(22*[0,1,0,-1,-.5,0,0][d%6],0,0))],[(round(.6*i/6,2),(0,[1.5,1,0,0,0,.5][(i+d)%6],0)) for i in range(6)]+[(.6,(0,[1.5,1,0,0,0,.5][d%6],0))])
    legs=lambda r,p: {f'legs_{i}':{'rotation':r(i),'position':p(i)} for i in(1,2,3)}
    out={1:(1,0),2:(-.5,-1),3:(-.5,1)}
    squat=lambda i,k: (-24*out[i][0]*-1*k,0,18*out[i][1]*k)
    return {
     'idle':(2,'loop',{**tr(body=(wag(2,(0,0,-1),(0,0,1)),wag(2,(0,-.5,0))),lid=[(0,Z),(1.2,Z),(1.3,(14,0,0),Q),(1.4,Z,IN),(1.5,(6,0,0)),(1.6,Z),(2,Z)]),**F(2)}),
     'move':(.6,'loop',{**tr(legs_1=hop(0),legs_2=hop(2),legs_3=hop(4),body=([(0,(-3,0,-3)),(.3,(-3,0,3),S),(.6,(-3,0,-3),S)],[(0,Z),(.15,(0,1,0),S),(.3,Z,S),(.45,(0,1,0),S),(.6,Z,S)]),lid=[(0,Z),(.15,(7,0,0)),(.3,Z),(.45,(7,0,0)),(.6,Z)]),**F(.6)}),
     'telegraph_lob':(.8,'hold',{**tr(body=([(0,Z),(.4,(4,0,0),OUT),(.8,(6,0,0))],[(0,Z),(.4,(0,-2.5,0),OUT),(.8,(0,-3,0))],[(0,ON),(.4,(1.06,.92,1.06),OUT),(.8,(1.08,.88,1.08))]),
          lid=[(0,Z),(.15,Z),(.45,(98,0,0),B1),(.8,(104,0,0))],parcel=(None,[(0,Z),(.45,(0,2.4,0),OUT),(.8,(0,1.4,0))])),
          **legs(lambda i:[(0,Z),(.4,squat(i,1),OUT),(.8,squat(i,1.15))],lambda i:[(0,Z),(.8,Z)]),**F(.8,.15)}),
     'attack_lob':(.5,'once',{**tr(body=([(0,(6,0,0)),(.1,(-6,0,0),Q),(.5,Z,S)],[(0,(0,-3,0)),(.1,(0,4,0),Q),(.25,Z,IN),(.35,(0,-.8,0)),(.5,Z)],[(0,(1.08,.88,1.08)),(.1,(.92,1.14,.92),Q),(.25,(1.05,.94,1.05)),(.5,ON)]),
          # The parcel leaves at 0.1 s: there the real one takes over.
          parcel=(None,[(0,(0,1.4,0)),(.1,(0,12,0),Q),(.15,(0,12,0)),(.2,Z),(.5,Z)],[(0,ON),(.1,ON),(.15,OFF),(.35,OFF),(.5,ON)]),lid=[(0,(104,0,0)),(.1,(118,0,0)),(.3,(100,0,0)),(.45,(-3,0,0),IN),(.5,Z)]),
          **legs(lambda i:[(0,squat(i,1.15)),(.1,Z,Q),(.5,Z)],lambda i:[(0,Z),(.1,(0,2,0),Q),(.25,Z,IN),(.5,Z)]),**F(.5,0,.4)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**SPAWN(),**tr(lid=[(0,Z),(.35,Z),(.45,(50,0,0)),(.65,Z,IN),(.8,Z)]),**F(.8)}),
     'death':(.6,'hold',{**tr(root=(None,None,GONE),body=([(0,Z),(.35,(-84,0,10),IN),(.6,(-84,0,10))],[(0,Z),(.35,(0,1,0)),(.6,(0,1,0))]),lid=[(0,Z),(.35,(120,0,0)),(.6,(120,0,0))],parcel=(None,[(0,Z),(.3,Z),(.6,(0,10,0),Q)])),
          **legs(lambda i:[(0,Z),(.3,(squat(i,2)[0],0,squat(i,2)[2]),Q),(.6,squat(i,2))],lambda i:[(0,Z),(.6,Z)]),**F(.6)})}

# ---- Files ----------------------------------------------------------------------------------------------------------

def layout(bones,size):
    """Box UV places with a pixel between them. Boxes with the same size, stuff and paint share one."""
    WW,HH=size; used=[[False]*WW for _ in range(HH)]; seen={}
    for c in sorted((c for b in bones for c in b.c),key=lambda c:-(c.sz[1]+c.sz[2])):
        k=(tuple(c.sz),c.mat,tuple(sorted((f,id(p)) for f,p in c.paint.items())),tuple(c.faces or ()))
        if k in seen: c.uv=seen[k]; continue
        w,hh,d=c.sz; W,H=min(2*(w+d)+1,WW),hh+d+1
        c.uv=seen[k]=next((x,y) for y in range(HH-H+1) for x in range(WW-W+1) if not any(used[y+j][x+i] for j in range(H) for i in range(W)))
        for j in range(H):
            for i in range(W): used[c.uv[1]+j][c.uv[0]+i]=True
def paint(bones,size):
    tex,glow=Image.new('RGBA',size),Image.new('RGBA',size)
    for b in bones:
        lit={OR,ORL,BL,BLL,WH,WHL}|({IV} if b.n.startswith('face') else set())
        for c in b.c:
            for f,(x,y,w,k) in places(c).items():
                if not w or not k or (c.faces and f not in c.faces): continue
                im=face_img(c,f); tex.paste(im,(x,y))
                for i in range(w):
                    for j in range(k):
                        if im.getpixel((i,j)) in lit: glow.putpixel((x+i,y+j),im.getpixel((i,j)))
    return tex,glow
MODELS={'legacy':(legacy,legacy_anims,[7,6,2],(128,256)),'linter':(linter,linter_anims,[3,3,1],(64,64)),'uploader':(uploader,uploader_anims,[3,3,.75],(128,64))}
def main(models=MODELS):
    for name,(build,anims,box,size) in models.items():
        bones=build(); layout(bones,size); tex=paint(bones,size)
        tex[0].save(TEX/f'{name}.png'); tex[1].save(TEX/f'{name}_glowmask.png')
        (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(bbmodel(name,bones,anims(),box,tex,size)),newline='\n')
if __name__=='__main__': main()
