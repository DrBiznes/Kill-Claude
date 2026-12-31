"""The Stub, of the branches that lend a tool (docs/ENEMIES.md 4 and 8, S1): a toy peg with a face, hammered into the floor,
and a big ring on its head to pull it out by. Made like sandbox_crew.py. It is not to be taken for the Digger: a ring, not a grip.

    python3 art/scripts/stub.py      needs Pillow
"""
from sandbox_crew import *

DEEP=(0,-14,0)     # all of it under the floor but the ring and its eye
SIDE=((0,0,90),(11,5,0))   # lying on its side, its middle where it stood

def band(im):
    """A turned toy: a red band and a cream one near the top, grain below."""
    W,H=im.size
    for x in range(W):
        for y in range(H):
            if y in(1,2): im.putpixel((x,y),MAT['fred'][0])
            elif y==3: im.putpixel((x,y),MAT['fcream'][0])
            elif (x*5+y//3)%7==0: im.putpixel((x,y),MAT['bleached'][2])
def dented(im):
    """The top, where the hammer has been."""
    W,H=im.size
    for x in range(W):
        for y in range(H):
            d=max(abs(x-(W-1)/2),abs(y-(H-1)/2))
            if 2<d<3 or (x*3+y*7)%19==0: im.putpixel((x,y),MAT['bleached'][2])
def glint(im):
    W,H=im.size
    for x,y in((0,0),(1,0),(0,1)):
        if x<W and y<H: im.putpixel((x,y),ORL)

def stub():
    calm=["......",".#..#.",".#..#.","......","..##.."]; mad=["o....o",".o..o.","......",".####.",".#..#."]
    P={f:band for f in SIDES}; G={'north':glint,'up':glint}
    return [Bone('root',None,Z),
     # What it pushes up while it is in the floor.
     Bone('bump','root',Z,[Cube((-7,0,-7),(14,1,14),'bleached'),Cube((-5,1,-5),(10,1,10),'bleached',{'up':dented})]),
     Bone('body','root',Z),
     Bone('peg','body',Z,[Cube((-4,0,-4),(8,12,8),'bleached',P),Cube((-5,12,-5),(10,2,10),'wood',{'up':dented}),
        Cube((-4,0,-5),(8,1,1),'bleached'),Cube((-1,14,-1),(2,2,2),'brass')]),
     mark('face','peg',(0,6,-4),(-3,3,-4.06),calm,'bleached'),mark('face_mad','peg',(0,6,-4),(-3,3,-4.12),mad,'bleached'),
     Bone('ring','body',(0,19,0),[Cube((-3,15,-1),(6,2,2),'gold'),Cube((-3,21,-1),(6,2,2),'gold',G),Cube((-5,16,-1),(2,6,2),'gold',G),Cube((3,16,-1),(2,6,2),'gold')])]

def stub_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    bump=lambda *k: {'bump':{'scale':list(k)}}
    away=lambda l: bump((0,OFF),(l,OFF))
    swing=lambda l,a: [(0,(a,0,0)),(l/2,(-a,0,0),S),(l,(a,0,0),S)]
    spin=lambda l,turns: [(round(l*i/(4*turns),3),(0,90*i,0)) for i in range(4*turns+1)]
    rot,pos=SIDE
    return {
     'idle':(2,'loop',{**away(2),**tr(body=wag(2,(0,0,-2),(0,0,2)),ring=swing(2,8)),**F(2)}),
     # Under the floor: a bump, and the ring that sticks out of it.
     'move':(.8,'loop',{**bump((0,ON),(.4,(1.12,.8,1.12),S),(.8,ON,S)),
        **tr(body=([(0,(0,-20,0)),(.4,(0,20,0),S),(.8,(0,-20,0),S)],[(0,DEEP),(.4,(0,-13,0),S),(.8,DEEP,S)]),ring=swing(.8,10)),**F(.8)}),
     'telegraph_rise':(.8,'hold',{**bump((0,ON),(.3,(1.2,1,1.2),S),(.8,(1.4,1.8,1.4),S)),
        **tr(body=([(0,(0,-20,0)),(.2,(0,40,0),S),(.4,(0,-60,0),S),(.55,(0,60,0),S),(.65,(0,-40,0),S),(.8,Z,S)],[(0,DEEP),(.6,(0,-13,0),S),(.8,(0,-16,0),S)]),ring=swing(.8,14)),**F(.8,.1)}),
     # It screws up out of the floor and drops back onto it.
     'attack_rise':(.6,'once',{**bump((0,(1.4,1.8,1.4)),(.1,(1.7,1.2,1.7),Q),(.3,(1.9,.1,1.9),Q),(.35,OFF),(.6,OFF)),
        **tr(body=([(0,Z),(.1,(0,120,0)),(.2,(0,240,0)),(.35,(0,360,0),OUT),(.6,(0,360,0))],[(0,(0,-16,0)),(.1,(0,6,0),Q),(.2,(0,9,0),Q),(.35,Z,IN),(.6,Z)],
            [(0,ON),(.1,(.85,1.2,.85)),(.35,(1.12,.88,1.12)),(.5,ON,S),(.6,ON)])),**F(.6,0,.45)}),
     # Out by the ring: it comes up stretched, ring first, turns over and lands on its side.
     'pulled':(.4,'once',{**bump((0,(1.6,1.6,1.6)),(.15,(1.9,.6,1.9),Q),(.25,OFF),(.4,OFF)),
        **tr(body=([(0,Z),(.15,(0,0,-8),Q),(.4,rot,IN)],[(0,DEEP),(.15,(0,8,0),Q),(.4,pos,IN)],[(0,(.8,1.3,.8)),(.15,(.85,1.2,.85)),(.4,ON)]),
             ring=([(0,Z),(.4,(0,180,0))],None,[(0,(1.25,1.25,1.25)),(.4,ON)])),**F(.4,0)}),
     # On its side, rocking, and the ring spins.
     'stunned':(1.2,'loop',{**away(1.2),**tr(body=([(0,rot),(.3,(0,8,90),S),(.9,(0,-8,90),S),(1.2,rot,S)],hold(pos,0,1.2)),ring=spin(1.2,2)),**F(1.2,0)}),
     # Upright again, and it screws itself back in.
     'dig':(.5,'once',{**bump((0,OFF),(.1,(1.2,1,1.2),Q),(.3,(1.6,1.4,1.6)),(.5,ON,S)),
        **tr(body=([(0,Z),(.1,(0,-30,0)),(.2,(0,90,0)),(.3,(0,270,0)),(.4,(0,480,0)),(.5,(0,700,0))],[(0,Z),(.1,(0,2,0),Q),(.5,DEEP,IN)])),**F(.5)}),
     'hurt':(.25,'once',tr(root=(None,None,[(0,ON),(.05,(1.14,.86,1.14)),(.25,ON,B1)]))),
     'spawn':(.8,'once',{**bump((0,OFF),(.15,(1.2,1,1.2),Q),(.4,(1.4,.6,1.4)),(.6,OFF),(.8,OFF)),
        **tr(body=([(0,Z),(.15,Z),(.55,(0,360,0),OUT),(.8,(0,360,0))],[(0,(0,-24,0)),(.15,(0,-24,0)),(.4,(0,4,0),Q),(.55,Z,IN),(.8,Z)],
            [(0,ON),(.4,(.92,1.1,.92)),(.55,(1.12,.88,1.12)),(.7,ON,S),(.8,ON)])),**F(.8)}),
     'death':(.6,'hold',{**away(.6),**tr(root=(None,None,GONE),body=([(0,Z),(.35,rot,IN),(.6,rot)],[(0,Z),(.35,pos,IN),(.6,pos)]),ring=[(0,Z),(.35,(0,200,0)),(.6,(0,300,0))]),**F(.6)})}

MODELS={'stub':(stub,stub_anims,[2,2.5,.75],(128,64))}
if __name__=='__main__': main(MODELS)
