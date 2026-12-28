"""Mecha Grok's arm, which players run up (docs/FINALE.md 4 and 6).

    python3 art/scripts/mecha_grok_arm.py      needs Pillow

8 pixels to a block. The origin is the shoulder, ON the line of the upper side: whatever the arm does as a whole, that line passes through
the origin. Straight it is 215 px, 26.9 blocks. Resting it falls 1 in 2, so it ends 24 blocks away and 12 lower. Nothing stands above the
line except the lock and the clamp at the shoulder.
"""
from mecha_kit import *

LONG,ELBOW,WRIST=215,-106,-168
REST_=-math.degrees(math.atan(.5))
def line(c,every=16):
    """An honest road: a pale strip down both edges, and a mark every two blocks."""
    def g(im):
        c(im); W,H=im.size; p=h('E9E4D6')
        for x in(1,W-2): [im.putpixel((x,y),p) for y in range(H) if y%4!=3]
        for y in range(6,H-3,every): im.paste(p,(W//2-3,y+2,W//2+3,y+3)); im.paste(p,(W//2-2,y+1,W//2+2,y+2)); im.paste(p,(W//2-1,y,W//2+1,y+1))
    return g
def deck(z0,z1,mat,paint,under=None): return Cube((-16,-3,z1),(32,3,z0-z1),mat,{**same(paint),'up':line(paint),**({'down':under} if under else {})})
def arm_():
    X=lambda s,a,w: a if s>0 else -a-w
    girder=lambda y,z0,z1,w=16,k=12: Cube((-w//2,y-k,z1),(w,k,z0-z1),'steel',same(truss))
    def truss(im):
        W,H=im.size; m=MAT['steel']; im.paste(m[0],(0,0,W,H))
        for x in range(W):
            for y in range(H):
                if (x+y)%12 in(0,1) or (x-y)%12 in(0,1): im.putpixel((x,y),m[1])
                if y in(0,H-1) or x in(0,W-1): im.putpixel((x,y),m[2])
    stonewall=framed(bricks('stone',8,4),19,True,(1,),sill=5); oak=framed(boards('birchwood',True,3),15,True,(2,),sill=5)
    def door(im):
        im.paste(MAT['beam'][0],(0,0,*im.size)); W,H=im.size; im.paste(MAT['paint'][0],(1,1,W-1,H)); im.paste(MAT['paint'][2],(W//2,1,W//2+1,H)); im.paste(MAT['gold'][1],(W-3,H//2,W-2,H//2+1))
    upper=[deck(6,-52,'spruce',boards('spruce',False,4,2)),deck(-52,ELBOW+2,'copper',tiles('copper',4,3)),girder(-3,2,-100),
        *[Cube((X(s,11,4),-21,-98),(4,18,92),'stone',{**same(bricks('stone',8,4)),'east':stonewall,'west':stonewall}) for s in(-1,1)],
        # A chimney, sideways, and what hangs on under it.
        Cube((-6,-27,-78),(12,12,34),'stone',same(bricks('stone',6,3,6))),Cube((-7,-28,-84),(14,14,6),'copper',same(tiles('copper',4))),Cube((-4,-25,-85),(8,8,1),'dark'),
        Cube((-9,-24,-36),(18,9,22),'plate',PANEL),
        # A door nobody can reach.
        *[Cube((X(s,15,1),-19,-30),(1,14,9),'paint',{'east':door,'west':door}) for s in(-1,1)],
        *[Cube((X(s,15,2),-8,-92),(2,3,56),'copper',same(tiles('verdigris',4))) for s in(-1,1)]]
    elbow=[c for s in(-1,1) for c in(Cube((X(s,15,4),-23,ELBOW-10),(4,20,20),'steel',PLATE),Cube((X(s,15.2,4),-20,ELBOW-13),(4,14,26),'steel',PLATE),Cube((X(s,19,2),-17,ELBOW-5),(2,9,10),'plate',PLATE))]+[Cube((-11,-22,ELBOW-8),(22,18,16),'steel',PLATE)]
    fore=[deck(-105,-150,'birchwood',boards('birchwood',False,4,5)),deck(-150,WRIST,'concrete',slab),girder(-3,-112,-166,14,10),
        *[Cube((X(s,10,5),-25,-162),(5,22,50),'birchwood',{**same(boards('birchwood',True,3)),'east':oak,'west':oak}) for s in(-1,1)],
        Cube((-10,-27,-158),(20,5,42),'copper',same(tiles('copper',4,7))),Cube((-5,-31,-150),(10,4,26),'copper',same(tiles('copper',4,9))),
        # Gray poured over the front half of it, and the lamp.
        *[Cube((X(s,14.5,2),-26,-164),(2,23,19),'concrete',{**same(slab),'east' if s>0 else 'west':paper_on(slab,6,6)}) for s in(-1,1)],
        *[Cube((X(s,16,2),-13,-141),(2,7,9),'plate',{**PLATE,'east' if s>0 else 'west':lambda im:lamp(im,5,5)}) for s in(-1,1)]]
    # Six fingers. Nobody counted.
    F=[(-16+i*5.6) for i in range(6)]
    knuckle=lambda im:(slab(im),im.paste(MAT['concrete'][2],(0,im.size[1]-2,im.size[0],im.size[1])))
    hand=[Cube((-16,-9,-196),(32,9,29),'concrete',{**same(slab),'up':line(slab)}),Cube((-13,-13,-190),(26,4,20),'steel',PLATE)]
    fingers=[Cube((x,-7,-206),(4,7,11),'concrete',same(knuckle)) for x in F]; tips=[Cube((x,-6,-LONG),(4,6,10),'concrete',same(slab)) for x in F]
    lock=[Cube((-7,0,-6),(14,11,6),'plate',{**PANEL,'north':lambda im:(bolted(im),im.paste(S1,(6,3,8,8)),im.paste(COLD,(6,3,8,5)))}),*[Cube((x,11,-4.5),(3,6,3),'steel') for x in(-6,3)],Cube((-6,17,-4.5),(12,3,3),'steel')]
    jaw=lambda s:[Cube((X(s,12,5),-6,-4),(5,24,14),'plate',{**PANEL}),Cube((X(s,7,6),14,-2),(6,5,10),'steel',PLATE),Cube((X(s,16.5,3),-10,0),(3,16,6),'steel',PLATE)]
    return [Bone('root',None,Z),Bone('arm','root',Z,upper+elbow+[Cube((-14,-24,-10),(28,21,22),'steel',PLATE),Cube((-10,-22,12),(20,17,6),'steel',PLATE)]),
        Bone('clamp_left','arm',(-14,-4,3),jaw(-1)),Bone('clamp_right','arm',(14,-4,3),jaw(1)),Bone('lock','arm',(0,0,-3),lock),
        Bone('fore','arm',(0,-12,ELBOW),fore),Bone('hand','fore',(0,-5,WRIST),hand),Bone('fingers','hand',(0,-4,-195.5),fingers),Bone('tips','fingers',(0,-3,-205.5),tips)]

# Blockbench's signs: + lifts what points ahead.
def pose(a=0,f=0,w=0,g=0,t=None,roll=0,yaw=0): return {'arm':((a,yaw,roll),),'fore':((f,0,0),),'hand':((w,0,0),),'fingers':((g,0,0),),'tips':((g if t is None else t,0,0),)}
IDLE_=pose(-38,112,14,-26); DOWN=pose(round(REST_,3))
def moves():
    M=Plain(); A=M.add; E='easeInOutCubic'
    A('idle',3,'loop',[(0,IDLE_),(.75,pose(-36.5,110,18,-34),S),(1.5,pose(-35,109,14,-24),S),(2.25,pose(-36.5,111,10,-18),S),(3,IDLE_,S)])
    high=pose(56,18,10,8,4)
    A('raise',2,'hold',[(0,IDLE_),(.5,pose(-30,118,30,-70),S),(1.3,high,E),(1.5,pose(58,14,12,10,5),S),*[(round(1.6+.1*i,2),pose(59+(i%2),13,12,12,6,roll=(-1)**i*.8)) for i in range(4)],(2,pose(60,12,12,12,6))])
    A('slam',.3,'hold',[(0,pose(60,12,12,12,6)),(.05,pose(52,20,16,14,8)),(.2,pose(-22,6,6,10,6),IN),(.25,pose(REST_,0,0,0)),(.3,DOWN)])
    # The road doesn't move while somebody runs on it.
    A('rest',2,'loop',[(0,DOWN),(2,DOWN)])
    A('shake',.8,'once',[(0,DOWN),*[(round(.1*i,2),pose(REST_+(.8 if i%2 else 0),0,0,0,roll=(-1)**i*(4-.4*i))) for i in range(1,7)],(.7,pose(REST_,0,0,0,roll=1)),(.8,DOWN)])
    A('lift',1,'once',[(0,DOWN),(.15,pose(REST_+1,-2,-4,-10),S),(.6,pose(-20,70,-30,-50),E),(1,IDLE_,S)])
    # A fist, for somebody who stands still.
    up_=pose(34,44,20,-88,-84)
    A('telegraph_fist',1,'hold',[(0,IDLE_),(.3,pose(-34,118,10,-80,-80),S),(.75,up_,E),(1,pose(37,46,22,-90,-86))])
    A('attack_fist',.6,'once',[(0,pose(37,46,22,-90,-86)),(.1,pose(-43,38,4,-90,-86),IN),(.15,pose(-41,37,4,-90,-86)),(.3,pose(-42,38,4,-88,-84)),(.6,IDLE_,S)])
    # Reaches for whoever is down there: the other hand's work while somebody climbs.
    A('hurt',.25,'once',[(0,{'arm':(Z,Z,ON)}),(.05,{'arm':(None,(0,-1.5,2),(1.02,.98,1.02))}),(.25,{'arm':(None,Z,ON)},S)])
    del M.out['hurt'][2]['arm']['position']
    M.out['hurt']=(.25,'once',{'root':{'position':[(0,Z),(.05,(0,-1.5,2)),(.15,(0,1,-1)),(.25,Z)]}})
    # What holds the house gives way. Only these three bones, so that it can play while the arm rests.
    jaws=lambda a,k: {'clamp_left':((0,0,a),),'clamp_right':((0,0,-a),),'lock':(None,(0,8*(1-k),-20*(1-k)),(k,k,k))}
    A('clamp_open',.6,'hold',[(0,jaws(0,1)),(.1,jaws(-6,1.15)),(.25,jaws(30,.6),Q),(.4,jaws(64,.01),Q),(.5,jaws(56,.01)),(.6,jaws(58,.01))])
    limp=pose(-52,-30,-20,-20)
    A('collapse',1.5,'hold',[(0,IDLE_),(.15,pose(-30,100,20,20),S),(.7,limp,IN),(.8,pose(-49,-28,-16,-14),Q),(.95,limp,IN),(1.5,up(limp,{'root':(None,(0,-90,0))}),'easeInQuad')])
    return M.out
if __name__=='__main__': deliver_big('mecha_grok_arm',arm_(),moves(),[32,32,0],(1024,512),joint=('arm','fore'))
