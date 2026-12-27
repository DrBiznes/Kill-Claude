"""The Sandbox's own three: Kite, Digger, Bucket (docs/ENEMIES.md 8, batch D), made like next_crew.py.
Bleached wood, tin and faded paint instead of the crew's casing, and faces painted on instead of screens.

    python3 art/scripts/sandbox_crew.py      needs Pillow
"""
import math
from next_crew import *

MAT['tin']=(h('AEB5B2'),h('D3D8D4'),h('7F8885'),h('C2C8C4'),h('7F8885'))
MAT['bleached']=(h('D3C3A3'),h('EADFC6'),h('A8977A'),h('DFD1B4'),h('A8977A'))
MAT['fred']=(h('C46A58'),h('DE9382'),h('94493B'),h('CF7A68'),h('94493B'))
MAT['fblue']=(h('6F9BB0'),h('9CC0CF'),h('4E7486'),h('7FABBF'),h('5B8396'))
MAT['fyellow']=(h('DDB768'),h('EFD699'),h('AD8840'),h('E6C47C'),h('AD8840'))
MAT['fcream']=(h('EDE3CC'),h('F8F2E2'),h('C4B797'),h('F2EAD6'),h('CFC3A6'))
MAT['sand']=(h('E3C27C'),h('F0D79C'),h('C39F5A'),h('EACB88'),h('B08C4A'))
MAT['wet']=(h('B08C52'),h('C9A56A'),h('83663A'),h('BB975C'),h('83663A'))
MAT['crab']=(h('D9694A'),h('F0957A'),h('A04630'),h('E27A5B'),h('A04630'))
INK=h('2B2723')
def painted(rows,on): return {'north':lambda im:grid(im,0,0,rows,{'.':MAT[on][0],'#':INK,'o':OR,'w':ORL})}
def mark(name,parent,pivot,at,rows,on): return Bone(name,parent,pivot,[Cube(at,(len(rows[0]),len(rows),0),on,painted(rows,on),['north'])])
def worn(im):   # paint gone at the edges
    W,H=im.size
    for x in range(W):
        for y in range(H):
            if (x*7+y*11)%23==0: im.putpixel((x,y),MAT['tin'][0])
SIDES=('north','south','east','west')

# ---- Kite: a diamond with a tail of bows, 1.2 x 0.5 ---------------------------------------------------------------------

ROWS=(2,5,8,9,8,6,4,2)   # half its width, every 2 px from the front
def kite():
    calm=[".....",".#.#.",".#.#."]; mad=["o...o",".o.o.",".o.o."]
    def patch(im):   # one piece comes from another kite
        for x in range(im.size[0]):
            for y in range(im.size[1]):
                if (x//2+y//2)%2: im.putpixel((x,y),MAT['fred'][0])
    def wing(n,s):
        c=[]
        for i,w in enumerate(ROWS):
            front=i<4; m=('fred' if front else 'fcream') if s<0 else ('fcream' if front else 'fblue')
            c.append(Cube((-w if s<0 else 0,4,-9+2*i),(w,1,2),m,{'up':patch,'down':patch} if m=='fcream' and s>0 else None))
        return Bone(n,'sail',(0,4,0),c+[Cube((-9 if s<0 else 0,3.05,-2.5),(9,1,1),'bleached')])
    bow=lambda z,m: [Cube((-3,3,z),(2,2,3),m),Cube((1,3,z),(2,2,3),m),Cube((-1,3.5,z+.5),(2,1,2),'bleached')]
    tail=lambda i,m: Bone(f'tail_{i}','sail' if i==1 else f'tail_{i-1}',(0,4,7+5*(i-1)),[Cube((-.5,3.5,7+5*(i-1)),(1,1,2),'bleached'),*bow(9+5*(i-1),m)])
    return [Bone('root',None,Z),Bone('body','root',(0,4,0)),
     Bone('sail','body',(0,4,0),[Cube((-.5,2.9,-8),(1,1,15),'bleached')]),wing('wing_left',-1),wing('wing_right',1),
     Bone('head','body',(0,4,-8),[Cube((-2.5,1.5,-12),(5,4,4),'tin'),Cube((-1,5.5,-11),(2,1,2),'brass')]),
     mark('face','head',(0,3.5,-12),(-2.5,2,-12.06),calm,'tin'),mark('face_mad','head',(0,3.5,-12),(-2.5,2,-12.12),mad,'tin'),
     *[tail(i,m) for i,m in((1,'fblue'),(2,'fyellow'),(3,'fred'),(4,'fcream'))]]
def kite_anims():
    F=lambda l,*s: show('face','face_mad',l,s)

    def wings(*k): return {'wing_left':{'rotation':[(t,(0,0,-a),*e) for t,a,*e in k]},'wing_right':{'rotation':[(t,(0,0,a),*e) for t,a,*e in k]}}
    def wave(l,side,up,n=1,base=0):   # runs down the tail

        out={}
        for i in(1,2,3,4):
            out[f'tail_{i}']={'rotation':[(round(l*j/8,2),(base+up*math.sin(2*math.pi*(n*j/8-i/5)),side*math.sin(2*math.pi*(n*j/8-i/5+.2)),0)) for j in range(9)]}
            out[f'tail_{i}']['rotation']=[(t,tuple(round(q,2) for q in v)) for t,v in out[f'tail_{i}']['rotation']]
        return out
    first=lambda d,k:{n:v['rotation'][k][1] for n,v in d.items()}
    fly=wave(2,14,8,1,-3); fast=wave(.4,5,5); a0=first(fast,0)
    into=(-74,0,0); sunk=(0,5,0); f0=first(fly,0)
    return {
     'idle':(2,'loop',{**fly,**wings((0,8),(1,14,S),(2,8,S)),**tr(body=([(0,(12,0,-3)),(1,(12,0,3),S),(2,(12,0,-3),S)],wag(2,(0,-.8,0),(0,.8,0)))),**F(2)}),
     'move':(1,'loop',{**wave(1,16,6),**wings((0,10),(.5,18,S),(1,10,S)),**tr(body=([(0,(4,0,-10)),(.5,(4,0,-6),S),(1,(4,0,-10),S)],wag(1,(0,0,0),(0,.8,0)))),**F(1)}),
     # Pulls up, looks along its line, folds: a dart.
     'telegraph_dive':(.8,'hold',{**{n:{'rotation':[(0,f0[n]),(.4,(6,0,0),S),(.8,a0[n],S)]} for n in f0},**wings((0,8),(.3,30,OUT),(.55,34),(.75,72,IN),(.8,72)),**tr(body=([(0,(12,0,-3)),(.3,(38,0,0),OUT),(.55,(34,0,0)),(.8,(-8,0,0),S)],[(0,(0,-.8,0)),(.3,(0,1.5,3),OUT),(.8,(0,0,4),S)]),head=[(0,Z),(.3,(-30,0,0),OUT),(.55,(-34,0,0)),(.8,Z,S)]),**F(.8,.2)}),
     'attack_dive':(.4,'loop',{**fast,**wings((0,72),(.2,76,S),(.4,72,S)),**tr(body=([(0,(-8,0,0)),(.1,(-8,0,4)),(.3,(-8,0,-4)),(.4,(-8,0,0))],hold((0,0,4),0,.4))),**F(.4,0)}),
     # Nose in the sand. It pulls, twice, and rests.
     'stuck':(2,'loop',{**wave(2,26,12,2),**wings((0,30),(.2,52,Q),(.4,30,S),(.6,52,Q),(.8,30,S),(2,30)),**tr(body=([(0,into),(.2,(-68,0,8),Q),(.4,into,S),(.6,(-68,0,-8),Q),(.8,into,S),(2,into)],[(0,sunk),(.2,(0,6,0),Q),(.4,sunk,S),(.6,(0,6,0),Q),(.8,sunk,S),(2,sunk)])),**F(2)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**SPAWN(),**wings((0,72),(.35,72),(.5,-4,Q),(.8,8,S)),**F(.8)}),
     'death':(.6,'hold',{**tr(root=(None,None,GONE),body=([(0,Z),(.35,(-40,0,70),IN),(.6,(-40,0,70))],[(0,Z),(.35,(0,-1,0),IN),(.6,(0,-1,0))])),**wings((0,8),(.35,95,IN),(.6,95)),**F(.6)})}

# ---- Digger: a toy spade with a face, 0.8 x 1.4 -------------------------------------------------------------------------

def digger():
    calm=["........",".##..##.",".##..##.","........","..####.."]; mad=["oo....oo",".oo..oo.","........","..####..",".#....#."]
    P={f:worn for f in SIDES}
    return [Bone('root',None,Z),
     # The sand it pushes up. Only while it digs.
     Bone('bump','root',Z,[Cube((-6,0,-6),(12,1,12),'sand'),Cube((-5,1,-5),(10,1,10),'sand'),Cube((-3,2,-3),(6,1,6),'sand')]),
     Bone('body','root',Z),
     Bone('blade','body',(0,12,0),[Cube((-2.5,0,-1),(5,2,2),'tin'),Cube((-4.5,2,-1),(9,2,2),'fred',P),Cube((-6,4,-1),(12,8,2),'fred',P),Cube((-2,11.05,-1.5),(4,3,3),'tin')]),
     mark('face','blade',(0,8,-1),(-4,5.5,-1.06),calm,'fred'),mark('face_mad','blade',(0,8,-1),(-4,5.5,-1.12),mad,'fred'),
     # The grip is a D, and it was put on with the bolt of something else.
     Bone('handle','body',(0,14,0),[Cube((-1,14,-1),(2,3,2),'bleached'),Cube((-4,17,-1),(8,2,2),'fblue'),Cube((-4,19,-1),(2,2,2),'fblue'),Cube((2,19,-1),(2,2,2),'fblue'),Cube((-4,21,-1),(8,2,2),'fblue'),Cube((-1,17.5,-1.6),(1,1,1),'brass')])]
def digger_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    deep=(0,-15.5,0); NO=(None,None,OFF)
    bump=lambda *k: {'bump':{'scale':list(k)}}
    away=lambda l: bump((0,OFF),(l,OFF))
    return {
     'idle':(2,'loop',{**away(2),**tr(body=wag(2,(0,0,-3),(0,0,3)),handle=[(0,Z),(1.3,Z),(1.45,(0,0,9),Q),(1.6,(0,0,-6),S),(1.75,Z,S),(2,Z)]),**F(2)}),
     # Under the sand: a bump, and the grip that sticks out of it.
     'move':(.8,'loop',{**bump((0,ON),(.4,(1.12,.8,1.12),S),(.8,ON,S)),**tr(body=([(0,(-14,0,0)),(.2,(-14,0,8),S),(.6,(-14,0,-8),S),(.8,(-14,0,0),S)],[(0,deep),(.4,(0,-14.5,0),S),(.8,deep,S)])),**F(.8)}),
     'telegraph_rise':(.8,'hold',{**bump((0,ON),(.3,(1.2,1,1.2),S),(.8,(1.4,1.7,1.4),S)),**tr(body=([(0,(-14,0,0)),(.15,(0,55,0),S),(.35,(0,-60,0),S),(.5,(0,60,0),S),(.6,(0,-50,0),S),(.7,(0,40,0),S),(.8,Z,S)],[(0,deep),(.6,(0,-14.5,0),S),(.8,(0,-17.5,0),S)])),**F(.8,.1)}),
     'attack_rise':(.6,'once',{**bump((0,(1.4,1.7,1.4)),(.1,(1.7,1.2,1.7),Q),(.3,(1.9,.1,1.9),Q),(.35,OFF),(.6,OFF)),
        **tr(body=([(0,Z),(.1,(10,0,0),Q),(.25,(-8,0,0),S),(.4,(0,0,5),S),(.5,(0,0,-3),S),(.6,(0,0,-3))],[(0,(0,-17.5,0)),(.1,(0,7,0),Q),(.2,(0,9,0),Q),(.35,Z,IN),(.6,Z)],[(0,ON),(.1,(.85,1.2,.85)),(.35,(1.12,.88,1.12)),(.5,ON,S),(.6,ON)])),**F(.6,0,.45)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**bump((0,OFF),(.15,(1.2,1,1.2),Q),(.4,(1.4,.6,1.4)),(.6,OFF),(.8,OFF)),**tr(body=([(0,Z),(.8,Z)],[(0,(0,-24,0)),(.15,(0,-24,0)),(.4,(0,4,0),Q),(.55,Z,IN),(.8,Z)],[(0,ON),(.4,(.92,1.1,.92)),(.55,(1.12,.88,1.12)),(.7,ON,S),(.8,ON)])),**F(.8)}),
     'death':(.6,'hold',{**away(.6),**tr(root=(None,None,GONE),body=([(0,Z),(.35,(84,0,0),IN),(.6,(84,0,0))],[(0,Z),(.35,(0,1.2,0),IN),(.6,(0,1.2,0))])),**F(.6)})}

# ---- Bucket: a crab that found a house, 1.1 x 1.0 -----------------------------------------------------------------------

LEGS={1:(-1,-3),2:(-1,0),3:(-1,3),4:(1,-3),5:(1,0),6:(1,3)}
def bucket():
    def stars(im):   # a wave of cream round it, half rubbed off
        worn(im); W=im.size[0]
        for x in range(W):
            if x%9!=4: im.putpixel((x,2+(x//2)%2),MAT['fcream'][0])
    def hollow(im):   # what you see when it is up: a dark inside, a lighter bottom far in
        W,H=im.size; im.paste(h('2F4A57'),(1,1,W-1,H-1)); im.paste(h('3E6172'),(3,3,W-3,H-3))
    P={f:worn for f in SIDES}; Q2={f:stars for f in SIDES}
    def leg(i):
        s,z=LEGS[i]; x=4 if s>0 else -8
        return Bone(f'leg_{i}','crab',(4*s,4,z),[Cube((x,3.5,z-.5),(4,1,1),'crab'),Cube((7.5 if s>0 else -8.5,0,z-.5),(1,4,1),'crab')])
    def claw(n,s,m): return Bone(n,'crab',(5*s,4,-4),[Cube((5*s-1,3,-7),(2,2,4),m),Cube((5*s-2,2,-10),(4,2,3),m),Cube((5*s-2,4.5,-10),(4,2,3),m)])
    eye=lambda n,z,m: Bone(n,'eyes',(0,4,-5),[Cube((x,3,z),(2,2,0),m,{'north':(lambda im:im.putpixel((1,1),INK)) if n=='face' else None} if n=='face' else None,['north']) for x in(-3,1)])
    return [Bone('root',None,Z),
     Bone('body','root',Z),
     Bone('crab','body',(0,2,0),[Cube((-5,2,-4),(10,4,9),'crab'),Cube((-4,6,-3),(8,1,7),'crab',{'up':lambda im:[im.putpixel(p,h('F0957A')) for p in((2,2),(5,2),(3,4),(4,4))]})]),
     *[leg(i) for i in LEGS],
     claw('claw_left',-1,'crab'),claw('claw_right',1,'crab'),
     Bone('ball','claw_right',(5,8,-9),[Cube((2.5,6.5,-11),(5,4,4),'wet'),Cube((3,6,-10.5),(4,5,3),'wet')]),
     Bone('eyes','crab',(0,4,-4),[Cube((-3,2.5,-5),(2,3,2),'crab'),Cube((1,2.5,-5),(2,3,2),'crab')]),eye('face',-5.06,'ivory'),eye('face_mad',-5.12,'orange'),
     Bone('bucket','body',(0,6,8),[Cube((-8,6,-8),(16,2,16),'tin',{**P,'down':hollow}),Cube((-7,8,-7),(14,6,14),'fblue',Q2),Cube((-6,14,-6),(12,2,12),'fblue',P),
        # Its handle hangs down on one side.
        Cube((-8,7.05,-1),(1,2,2),'brass'),Cube((7,7.05,-1),(1,2,2),'brass'),Cube((-7.5,8.5,7),(15,1,1),'tin'),Cube((-8.5,8.5,0),(1,1,8),'tin'),Cube((7.5,8.5,0),(1,1,8),'tin')])]
def bucket_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    none=lambda l: {'ball':{'scale':hold(OFF,0,l)}}
    def walk(l):
        out={}
        for i,(s,z) in LEGS.items():
            p=1 if i in(1,3,5) else -1
            out[f'leg_{i}']={'rotation':[(0,(0,16*p,0)),(l/4,(0,0,(14 if p>0 else 0)*s),S),(l/2,(0,-16*p,0),S),(3*l/4,(0,0,(14 if p<0 else 0)*s),S),(l,(0,16*p,0),S)]}
        return out
    up=((58,0,0),(0,3,1)); back=(118,0,-12)
    return {
     'idle':(2,'loop',{**none(2),**tr(bucket=([(0,Z),(1.4,Z),(1.5,(3,0,0),Q),(1.6,Z,IN),(2,Z)],wag(2,(0,-.4,0))),eyes=(None,[(0,Z),(.6,(-1,0,0),S),(1,(-1,0,0)),(1.3,(1,0,0),S),(1.8,(1,0,0)),(2,Z,S)]),claw_left=wag(2,(0,-6,0)),claw_right=wag(2,(0,6,0))),**F(2)}),
     'move':(.6,'loop',{**none(.6),**walk(.6),**tr(bucket=([(0,(0,0,-3)),(.3,(0,0,3),S),(.6,(0,0,-3),S)],[(0,Z),(.15,(0,.8,0),S),(.3,Z,S),(.45,(0,.8,0),S),(.6,Z,S)]),crab=(None,[(0,Z),(.15,(0,.4,0),S),(.3,Z,S),(.45,(0,.4,0),S),(.6,Z,S)]),claw_left=wag(.6,(6,0,0),(-4,0,0)),claw_right=wag(.6,(-4,0,0),(6,0,0))),**F(.6)}),
     # The bucket goes up like a lid. Now it can be hurt.
     'telegraph_throw':(.8,'hold',{'ball':{'scale':[(0,OFF),(.25,OFF),(.4,(1.15,)*3,Q),(.5,ON,S),(.8,ON)]},**tr(bucket=([(0,Z),(.3,(64,0,0),OUT),(.45,up[0],S),(.8,up[0])],[(0,Z),(.3,up[1],OUT),(.8,up[1])]),eyes=(None,[(0,Z),(.35,(0,3,0),Q),(.8,(0,3,0))]),
        claw_right=[(0,Z),(.25,(-14,0,0),S),(.65,(110,0,-12),'easeInOutCubic'),(.8,back)],claw_left=[(0,Z),(.65,(-6,-14,0),S),(.8,(-6,-14,0))],crab=[(0,Z),(.65,(9,0,0),S),(.8,(10,0,0))]),**F(.8,.3)}),
     'attack_throw':(.5,'once',{'ball':{'scale':[(0,ON),(.1,ON),(.15,OFF),(.5,OFF)]},**tr(bucket=([(0,up[0]),(.15,up[0]),(.35,Z,IN),(.4,(7,0,0),Q),(.5,Z,IN)],[(0,up[1]),(.15,up[1]),(.35,Z,IN),(.5,Z)]),eyes=(None,[(0,(0,3,0)),(.15,(0,3,0)),(.3,Z,IN),(.5,Z)]),
        claw_right=[(0,back),(.1,(14,0,0),Q),(.2,(-8,0,0),Q),(.5,Z,S)],claw_left=[(0,(-6,-14,0)),(.1,(8,0,0),Q),(.5,Z,S)],crab=[(0,(10,0,0)),(.1,(-8,0,0),Q),(.3,Z,S),(.5,Z)]),**F(.5,0,.3)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**none(.8),**SPAWN(),**tr(bucket=(None,[(0,Z),(.3,Z),(.45,(0,5,0),Q),(.6,Z,IN),(.8,Z)])),**F(.8)}),
     'death':(.6,'hold',{**none(.6),**tr(root=(None,None,GONE),crab=(None,[(0,Z),(.35,(0,-1.5,0),IN),(.6,(0,-1.5,0))]),bucket=([(0,Z),(.35,(0,0,14),IN),(.6,(0,0,14))],[(0,Z),(.35,(0,-4,0),IN),(.6,(0,-4,0))])),**{f'leg_{i}':{'rotation':[(0,Z),(.35,(0,0,30*s),IN),(.6,(0,0,30*s))]} for i,(s,z) in LEGS.items()},**F(.6)})}

MODELS={'kite':(kite,kite_anims,[3,2,.5],(128,64)),'digger':(digger,digger_anims,[2.5,3,1],(64,64)),'bucket':(bucket,bucket_anims,[2.5,2.5,.75],(128,64))}
if __name__=='__main__': main(MODELS)
