"""The Skater, The Snow Globe's boss (docs/layers/cold_storage/README.md 4a).

    python3 art/scripts/skater.py      needs Pillow

A music-box dancer. The gray block round its right foot comes off in three pieces: box_1 in front, box_2 behind, box_3 in the middle.
"""
from branch_kit import *

tones('velvet','C8503A','E27A60','93372A','D66450','93372A')
tones('gauze','F3EEE4','FFFFFF','CDD6DA','FBF8F1','CDD6DA')
tones('frost','BBDCEC','E4F3FA','8FB9D0','CFE8F4','8FB9D0')
tones('gilt','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('hair','5E3826','85553A','402417','6E4430','402417')
TOP=52                                   # what it stands on when it is on its head

def frill(im):   # pleats, and a hem that goes in and out
    W,H=im.size
    for x in range(W):
        for y in range(H):
            if x%4==3: im.putpixel((x,y),MAT['gauze'][2])
        if x%4 in(0,3): im.putpixel((x,H-1),CLEAR)
def pleats(name):
    b,l,d,_,_=MAT[name]
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),d if x%4==3 else l if x%4==0 else b)
            if x%4==3: im.putpixel((x,H-1),CLEAR)
    return f
def rays(name):
    b,l,d,_,_=MAT[name]
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                a=math.degrees(math.atan2(y-H/2+.5,x-W/2+.5))%30; im.putpixel((x,y),d if a<5 else l if a<12 else b)
    return f
def skirt(w,y,k,mat): return tube(w,y,k,mat,{**{s:pleats(mat) for s in SIDES},'up':rays(mat),'down':rays(mat)},True,True)

def dancer():
    P=PLATE; plain=lambda m,s=3: grain(m,s,nails=False)
    laces=lambda im: [im.putpixel((x,y),WHITE) for y in range(1,im.size[1]-1,2) for x in(im.size[0]//2-1,im.size[0]//2)]
    def boot(x): return [Cube((x-3,3,-3),(6,7,7),'velvet',{**plain('velvet'),'north':laces}),Cube((x-2.5,3,-7),(5,4,5),'velvet',plain('velvet',5)),Cube((x-3.4,9.4,-3.4),(7,2,8),'gauze'),Cube((x-2,10,-2),(4,9,4),'cream',plain('cream'))]
    def limb(n,s):
        x=8.5*s; return Bone(n,'body',(x,29,0),[Cube((x-2.5,26,-2.5),(5,5,5),'velvet',plain('velvet',4)),Cube((x-3,25,-3),(6,1,6),'gilt'),Cube((x-1.5,17,-1.5),(3,8,3),'cream',plain('cream',6)),Cube((x-2,13.5,-2),(4,4,4),'gauze')])
    def slab_(im):   # poured, with bolts in the corners
        slab(im); W,H=im.size
        if W>9 and H>9: [im.paste(MAT['steel'][0],(x,y,x+2,y+2)) for x in(1,W-3) for y in(1,H-3)]
    B=same(slab_)
    def shine(im): lamp(im,6,2)
    return [Bone('root',None,Z),
     Bone('leg_left','root',(-5,19,0),boot(-5)+[Cube((-5.5,0,-8),(1,3,15),'gilt'),Cube((-5.5,1.5,-10),(1,3,2),'gilt'),Cube((-7,2,-6),(4,1,10),'gilt')]),
     Bone('leg_right','root',(7,19,0),boot(7)),
     Bone('box_1','leg_right',(7,6,-6),[Cube((0,0,-9),(14,13,6),'concrete',{**B,'north':slab_}),Cube((2.5,4,-9.8),(9,5,1),'plate',{**P,'north':shine})]),
     Bone('box_2','leg_right',(7,6,6),[Cube((0,0,3),(14,13,6),'concrete',B),Cube((3,2,8.8),(8,9,1),'plate',{**P,'south':order})]),
     Bone('box_3','leg_right',(7,6,0),[Cube((.5,0,-3),(13,12,6),'concrete',B),*[Cube((x,-.3,-1.5),(2,14,3),'steel') for x in(-1,13)],Cube((-1,12.4,-1.5),(16,2,3),'steel'),Cube((3,11.6,-4),(8,3,8),'plate',P)]),
     Bone('body','root',(0,18,0),tube(13,21,9,'velvet',plain('velvet'),True)+[Cube((-1,23+3*i,-7.2),(2,2,1),'gilt') for i in range(2)]+[Cube((-4,28.6,-6.9),(8,2,2),'gauze'),Cube((-2.5,29,-2.5),(5,3,5),'cream')]),
     Bone('skirt','body',(0,20,0),skirt(20,22,2,'velvet')+skirt(28,20,2,'gauze')+skirt(34,18.4,2,'frost')+skirt(26,16.6,2,'gauze')),
     Bone('key','body',(0,26,6),[Cube((-1,25,5.5),(2,2,6),'gilt'),Cube((-6,23.5,11),(5,5,2),'gilt'),Cube((1,23.5,11),(5,5,2),'gilt'),Cube((-1.5,24.5,10.8),(3,3,2),'gilt')]),
     limb('arm_left',-1),limb('arm_right',1),
     Bone('head','body',(0,31,0),tube(22,31,14,'cream',None,True,True)+tube(24,41.4,5,'hair',plain('hair'),True,True)+[Cube((-10,32,6),(20,10,6),'hair',plain('hair',5)),Cube((-12.4,35,-3),(3,7,10),'hair',plain('hair',6)),Cube((9.4,35,-3),(3,7,10),'hair',plain('hair',7)),
        Cube((-7,44,-13),(14,2,2),'gilt'),Cube((-5,46,-12.8),(2,2,1),'gilt'),Cube((3,46,-12.8),(2,2,1),'gilt'),Cube((-1.5,45,-13.4),(3,4,2),'frost')]),
     Bone('bun','head',(0,46,2),tube(10,46.4,5,'hair',plain('hair',9),True)+[Cube((-3,51,-1),(6,1,6),'hair'),Cube((-6,46,-4),(12,1,12),'velvet')]),
     *faces('head',(0,37,-11),(-9,31.6,-11.4),ROSY)]

# ---- Animations ---------------------------------------------------------------------------------------------------------

def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def head(x=0,y=0,z=0): return {'head':((x,y,z),)}
def legs(l=Z,r=Z): return {'leg_left':(l,),'leg_right':(r,)}
def key(a): return {'key':((0,0,a),)}
def flare(k,x=0): return {'skirt':((x,0,0),None,(k,1,k))}
def crouch(k,fwd=78,out=0):
    """Down on the skate, the block held out ahead like a flywheel."""
    d=-6.6*k; return {'body':((-8*k,0,0),(0,d,0)),'leg_left':(Z,(0,d,0),(1,1-.347*k,1)),'leg_right':((fwd*k,0,out*k),(0,d,0)),'skirt':((34*k*fwd/78,0,0),(0,1.5*k,0),(1.04,1,1.04))}
def over(yaw,z=0,y=0):
    """On its head."""
    a=math.radians(z); return root((180,yaw,z),(round(-TOP*math.sin(a),2),round(TOP*math.cos(a)+y,2),0))
FIFTH=lambda o=44: arms(172,o)          # both arms round over the head
REST={'arm_left':((14,0,-34),),'arm_right':((14,0,34),)}

def moves():
    M=Moves(tuple(ROSY),REST); A=M.add
    # A music box running slowly: it turns a little in jerks, and the key with it.
    i=lambda y,k,z:up(body((0,y,z)),key(k),head(0,-y/2,-z*1.6),arms(14,34+z*1.5))
    A('idle',2,'loop',[(0,i(-6,0,-2)),(.4,i(-6,-45,-2),S),(.5,i(0,-90,0),Q),(.9,i(0,-135,0),S),(1,i(6,-180,2),Q),(1.4,i(6,-225,2),S),(1.5,i(0,-270,0),Q),(1.9,i(0,-315,0),S),(2,i(-6,-360,-2),Q)])
    # Pushes off with the skate, then pulls the block after it.
    glide=lambda k:up(root((-7,0,-5)),body((-6,0,3)),legs((-6,0,0),(-20,0,4)),head(8,0,4),arm('left',58,24),arm('right',-34,46),flare(1.03,6),key(k))
    drag=lambda k:up(root((2,0,4)),body((3,0,-3)),legs((-24,0,-6),(9,0,0)),head(-2,0,-4),arm('left',-24,50),arm('right',48,30),flare(.98,-5),key(k))
    A('move',1.6,'loop',[(0,glide(0)),(.7,up(glide(-160),root((-9,0,-7))),S),(1,drag(-225),S),(1.2,up(drag(-270),legs((-34,0,-8),(12,0,0))),S),(1.6,glide(-360),S)])
    # Rises out of the ice like the figure of a music box when the lid opens.
    A('spawn',2,'once',[(0,up(root((0,0,0),(0,-58,0)),FIFTH(60))),(1.2,up(root((0,720,0),(0,2,0)),FIFTH(),flare(1.1)),OUT),(1.4,up(root((0,900,0),Z),FIFTH(60),flare(1.05)),S),(1.7,up(root((0,1080,0)),arms(60,60),body((-14,0,0)),head(-10)),S),(2,up(root((0,1080,0)),key(-90)),S)],[('face_glad',0),('face',1.2),('face_mad',1.75)])
    draw=lambda s:up(root((-10,0,10*s)),body((-12,14*s,0)),legs((-12,0,0),(-16,0,4)),head(10,0,-8*s),arm('left',80,30+10*s),arm('right',80,30-10*s),flare(1,-12))
    A('telegraph_eight',1,'hold',[(0,{}),(.3,up(crouch(.5,20),arms(-20,50),head(6)),S),(.6,draw(1),Q),(.85,draw(-1),S),(1,up(draw(0),root((-14,0,0)),arms(-40,34)),IN)],[('face',0),('face_mad',.25)])
    # Low and long, first over one edge, then over the other.
    edge=lambda s,k:up(root((-12,0,20*s)),body((-10,0,-8*s)),legs((-10,0,-4*s),(-44,0,6)),head(16,0,-10*s),arm('left',-30-20*s,46),arm('right',-30+20*s,46),flare(1.06,-26),key(k))
    A('attack_eight',1.8,'once',[(0,up(draw(0),root((-14,0,0)),arms(-40,34))),(.15,edge(1,-60),Q),(.45,edge(1,-200)),(.65,edge(-1,-260),S),(.95,edge(-1,-400)),(1.1,edge(1,-460),S),(1.4,edge(1,-560)),(1.55,up(root((9,0,0)),body((6,0,0)),legs((14,0,0),(14,0,0)),arms(40,60),key(-640)),S),(1.8,key(-720),S)],[('face_mad',0),('face_shout',.15),('face',1.55)])
    wind=up(root((6,38,-8)),body((4,26,0)),legs((0,0,4),(-30,0,12)),head(0,-40,0),arm('left',30,70),arm('right',-50,40),flare(1,-18))
    stop=up(root((16,-62,0)),body((-6,-20,0)),legs((14,0,-6),(34,0,10)),head(-14,70,0),arm('left',20,80),arm('right',20,80),flare(1.1,16))
    A('telegraph_spray',.7,'hold',[(0,{}),(.45,wind,OUT),(.7,up(wind,root((8,46,-10))),S)],[('face',0),('face_mad',.2)])
    A('attack_spray',.6,'once',[(0,up(wind,root((8,46,-10)))),(.1,stop,IN),(.2,up(stop,root((13,-58,0)))),(.35,up(stop,root((14,-60,0)))),(.6,{},S)],[('face_shout',0),('face',.45)])
    # Lower and faster, the block going round ahead of it.
    turn=lambda k,yaw,o:up(crouch(k),root((0,yaw,0)),arms(78,o),head(6),{'skirt':((34*k,0,0),(0,1.5*k,0),(1+.08*k,1,1+.08*k))},key(-yaw))
    A('telegraph_jump',1.5,'hold',[(0,{}),(.25,turn(.5,60,40),S),(.6,turn(.8,360,30)),(1,turn(1,1000,10)),(1.4,turn(1.1,1980,-14)),(1.5,turn(1.15,2160,-20))],[('face',0),('face_puff',.3)])
    air=lambda yaw,x=0:up(root((x,yaw,0)),body((4,0,0)),legs((-8,0,-3),(-16,0,2)),head(-12),FIFTH(),flare(1.16,0),key(-yaw))
    slam=up(root((0,1440,0)),{'body':((-20,0,0),(0,-5,0)),'leg_left':(Z,(0,-5,0),(1,.737,1)),'leg_right':(Z,)},arms(-30,60),head(-12),flare(1.14,0))
    A('attack_jump',1.8,'once',[(0,turn(1.15,0,-20)),(.1,up(air(120),root((0,120,0),Z,(.94,1.12,.94))),Q),(.65,air(840)),(1.15,air(1320),),(1.25,up(air(1420),legs((-20,0,-6),(4,0,0)),arms(120,40),flare(1.2))),(1.3,slam,IN),(1.45,up(slam,flare(1.05)),S),(1.8,root((0,1440,0)),S)],[('face_glad',0),('face_shout',1.05),('face',1.6)])
    # The false one of round three: no crouch, no music, legs together.
    A('attack_hop',.5,'once',[(0,turn(1.15,0,-20)),(.1,up(root((0,40,0)),body((6,0,0)),legs((10,0,0),(10,0,0)),arms(60,50),head(-6)),Q),(.4,up(root((0,320,0)),legs((-8,0,0),(4,0,0)),arms(30,60)),),(.5,up(root((0,360,0)),crouch(.6)),S)],[('face',0)])
    A('strain',1,'loop',shaking(0,1,(up(body((4,0,3)),legs(Z,(-8,0,0)),arms(40,50)),up(body((4,0,-3)),legs(Z,(8,0,0)),arms(40,54))),.1),[('face_mad',0)])
    w=lambda s:up(root((0,0,10*s)),body((6,0,8*s)),legs((0,0,-16*s),Z),head(0,0,10*s),arm('left',90+50*s,40),arm('right',90-50*s,40))
    A('yanked',.5,'loop',[(0,w(1)),(.25,w(-1),S),(.5,w(1),S)],[('face_dizzy',0)])
    # On its head, still turning, the block waving about up there.
    top=lambda yaw,z,k,y=-2:up(over(yaw,z,y),legs((8*k,0,-34),(-14*k,0,16+6*k)),arms(100,66+8*k),head(0,0,-z*.7),{'skirt':((0,0,z*.5),(0,0,0),(1,1,1)),'bun':(None,None,(1.25,.6,1.25))},key(yaw))
    A('stunned',2,'loop',[(0,top(0,5,1)),(.5,top(90,-4,-1),S),(1,top(180,5,1),S),(1.5,top(270,-4,-1),S),(2,top(360,5,1),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,top(0,5,1)),*[(round(.05*n,2),up(top(0,5*(-1)**n*(1-n/40),(-1)**n*(1+n/14)),flare(1+n*.008))) for n in range(1,20)],(1,up(over(0,0,4),legs((0,0,-60),(0,0,60)),arms(100,90),flare(1.2)),Q),
        (1.2,up(root((90,0,0),(0,34,0)),legs((40,0,0),(40,0,0)),arms(90,20),flare(1)),Q),(1.35,up(root(),crouch(.7,20),arms(-20,60)),IN),(1.5,{},S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.3)])
    # It looks at its foot, tries it, and goes: three turns on both, and a bow.
    A('freed',4,'once',[(0,{}),(.3,up(body((-16,-8,0)),head(-18,-12,0),legs(Z,(24,0,0)),arms(20,40)),S),(.55,up(body((-16,-8,0)),head(-18,-12,8),legs(Z,(30,0,10)),arms(20,44)),S),(.8,up(body((-16,-8,0)),head(-18,-12,-8),legs(Z,(30,0,-10)),arms(20,44)),S),(1.1,up(body((4,0,0)),head(-8),arms(40,70)),S),
        (1.4,up(root((0,-40,0)),crouch(.45,30),arms(60,60)),S),(1.7,up(root((0,180,0),(0,3,0)),legs(Z,(60,0,20)),arms(120,40),flare(1.15)),Q),(2.6,up(root((0,1260,0),(0,4,0)),legs(Z,(8,0,0)),FIFTH(),flare(1.22),key(-720)),),(2.9,up(root((0,1440,0)),arms(60,70),flare(1.06),key(-810)),OUT),
        (3.2,up(root((0,1440,0)),body((-42,0,0)),head(-14),arm('left',60,60),arm('right',30,-30),legs((0,0,0),(-26,0,0)),key(-900)),S),(3.6,up(root((0,1440,0)),body((-42,0,0)),head(-14),arm('left',60,60),arm('right',30,-30),legs((0,0,0),(-26,0,0)),key(-900))),(4,up(root((0,1440,0)),key(-990)),S)],[('face',0),('face_dizzy',.05),('face',.6),('face_glad',1.05)])
    A('happy',4,'loop',[(0,up(root((0,0,0)),arms(30,56))),(1,up(root((0,20,0),(0,1,0)),legs(Z,(-30,0,10)),arm('left',160,44),arm('right',30,70),head(0,0,8),key(-90)),S),(1.4,up(root((0,-20,0)),crouch(.3,30),arms(60,60),key(-120)),S),(2.4,up(root((0,740,0),(0,3,0)),legs(Z,(10,0,0)),FIFTH(),flare(1.18),key(-240)),S),(2.8,up(root((0,720,0)),arms(60,70),flare(1.04),key(-270)),S),(3.4,up(root((0,700,0)),legs(Z,(-24,0,-6)),arm('right',160,44),arm('left',30,70),head(0,0,-8),key(-330)),S),(4,up(root((0,720,0)),arms(30,56),key(-360)),S)],[('face_glad',0)])
    ends(M,root)
    return M.out
if __name__=='__main__': b=dancer(); deliver_big('skater',b,plant(b,moves()),[4,4.5,1.75],(512,256))
