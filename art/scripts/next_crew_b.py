"""The enemies of batch B: Crawler, Daemon, Speculator, Race Condition (docs/ENEMIES.md 8), made like next_crew.py.

    python3 art/scripts/next_crew_b.py      needs Pillow
"""
from next_crew import *

# ---- Crawler: a desk lamp on a knot of cable, 0.9 x 0.5. The same from above and below, because it walks on ceilings. -------

def crawler():
    calm=["......","......","..ii..","..ii..","......","......"]; mad=["......",".oooo.",".owwo.",".owwo.",".oooo.","......"]
    def coil(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                if (x+y)%3==0: im.putpixel((x,y),S3)
    C={f:coil for f in('up','down','east','west','south')}
    B=[Bone('root',None,Z),
     Bone('body','root',(0,4,1),[Cube((-3,2,-1),(6,4,6),'dark',C),Cube((-4,3,0),(8,2,5),'slate',C),Cube((-2,2.5,5),(4,3,2),'oat2'),Cube((-1,3,7),(2,2,1),'brass')]),
     Bone('head','body',(0,4,-1),[Cube((-1,3,-3),(2,2,2),'brass'),Cube((-2,2,-5),(4,4,2),'ivory'),Cube((-3,1,-7),(6,6,2),'ivory')]),
     face('face','head',(0,4,-7),(-3,1,-7.06),calm,{'i':IV}),face('face_mad','head',(0,4,-7),(-3,1,-7.12),mad,{'o':OR,'w':h('FFF1DC')})]
    for i,(s,z) in enumerate([(-1,-1),(-1,2),(-1,5),(1,-1),(1,2),(1,5)],1):
        m='ivory' if i==2 else 'slate'   # the leg from the wrong box
        x=lambda a,w: a if s>0 else -a-w
        B.append(Bone(f'leg_{i}','body',(3*s,4,z),[Cube((x(3,3),3.5,z-.5),(3,1,1),m),Cube((x(6,1),0,z-.5),(1,6,1),m)]))
    return B
def crawler_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    side=lambda i: -1 if i<4 else 1
    def walk(l):
        out={}
        for i in range(1,7):
            p=1 if i in(1,3,5) else -1; s=side(i)
            out[f'leg_{i}']={'rotation':[(0,(0,20*p*s,0)),(l/4,(0,0,(16*s if p<0 else 0))),(l/2,(0,-20*p*s,0)),(round(l*3/4,2),(0,0,(16*s if p>0 else 0))),(l,(0,20*p*s,0))]}
        return out
    spread=lambda k: {f'leg_{i}':(0,(12 if i%3==1 else -12 if i%3==0 else 0)*-side(i)*k,-6*side(i)*k) for i in range(1,7)}
    hold_on=lambda l: {n:{'rotation':[(0,Z),(.25,v,OUT),(l,v)]} for n,v in spread(1).items()}
    return {
     'idle':(2,'loop',{**tr(head=[(0,Z),(.4,(0,22,0),S),(.9,(0,22,0)),(1.3,(0,-22,0),S),(1.7,(0,-22,0)),(2,Z,S)],leg_3=[(0,Z),(1.4,Z),(1.5,(0,0,-18)),(1.6,Z),(1.7,(0,0,-18)),(1.8,Z),(2,Z)]),**F(2)}),
     'move':(.4,'loop',{**walk(.4),**tr(body=wag(.4,(0,0,-3),(0,0,3)),head=wag(.4,(0,4,0),(0,-4,0))),**F(.4)}),
     'telegraph_web':(.6,'hold',{**hold_on(.6),**tr(head=([(0,Z),(.3,(38,0,0),OUT),(.6,(46,0,0))],[(0,Z),(.3,(0,0,1),OUT),(.6,(0,0,1.5))]),body=(None,[(0,Z),(.3,(0,0,1)),(.6,(0,0,1.5))])),**F(.6,.1)}),
     'attack_web':(.4,'once',{**{n:{'rotation':[(0,v),(.2,v),(.4,Z,S)]} for n,v in spread(1).items()},**tr(head=([(0,(46,0,0)),(.1,(-18,0,0),IN),(.2,(-10,0,0)),(.4,Z,S)],[(0,(0,0,1.5)),(.1,(0,0,-1.5),IN),(.4,Z,S)]),body=(None,[(0,(0,0,1.5)),(.1,(0,0,-1),IN),(.4,Z,S)])),**F(.4,0,.3)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**SPAWN(),**tr(head=[(0,(40,0,0)),(.4,(40,0,0)),(.6,Z,B1),(.8,Z)]),**F(.8)}),
     # On its back, legs folded, like any other spider.
     'death':(.6,'hold',{**{f'leg_{i}':{'rotation':[(0,Z),(.35,(0,0,58*side(i)),IN),(.6,(0,0,58*side(i)))]} for i in range(1,7)},**tr(root=(None,None,GONE),body=([(0,Z),(.3,(0,0,180),Q),(.6,(0,0,180))],[(0,Z),(.15,(0,6,0),Q),(.3,(0,1,0),IN),(.6,(0,1,0))]),head=[(0,Z),(.35,(-30,0,0)),(.6,(-30,0,0))]),**F(.6)})}

# ---- Daemon: sulky, hooded, hugging its core, 0.8 x 1.3 -------------------------------------------------------------------

def daemon():
    calm=["........",".ii..ii.","..i..i..","........","...ii..."]; mad=["w......w",".ww..ww.",".ww..ww.","........","..wwww.."]
    def hood(im):
        W,H=im.size; im.paste(S1,(1,2,W-1,H-1))
    def hem(im):
        for x in range(im.size[0]): im.putpixel((x,im.size[1]-1),OAT2 if x%3 else GOD)
    P={f:hem for f in('north','south','east','west')}
    def plug(n,x,z,l,m,q): return Bone(n,'body',(x,5,z),[Cube((x-.5,5-l,z-.5),(1,l,1),m),Cube((x-1,3-l,z-1),(2,2,2),q),Cube((x-1,2-l,z-.5),(1,1,1),'oat2'),*([] if n=='plug_2' else [Cube((x,2-l,z-.5),(1,1,1),'oat2')])])
    return [Bone('root',None,Z),
     Bone('body','root',(0,9,0),[Cube((-4,5,-3),(8,6,6),'slate',P)]),
     Bone('hood','body',(0,11,0),[Cube((-5,11,-4),(10,8,9),'ivory',{'north':hood}),Cube((-3,19,-2),(6,1,7),'ivory'),Cube((-2,17,5),(4,3,2),'oat')]),
     face('face','hood',(0,14,-4),(-4,12,-4.06),calm,{'i':IV}),face('face_mad','hood',(0,14,-4),(-4,12,-4.12),mad,{'w':WH}),
     Bone('core','body',(0,8,-5),[Cube((-2,6,-7),(4,4,4),'white'),Cube((-2.5,7.5,-7.5),(5,1,5),'dark')]),
     Bone('arms','body',(0,10,-1)),
     Bone('arm_left','arms',(-5,10,-1),[Cube((-6,7,-6),(2,3,6),'slate'),Cube((-4,6.5,-6.5),(2,3,2),'oat')]),Bone('arm_right','arms',(5,10,-1),[Cube((4,7,-6),(2,3,6),'slate'),Cube((2,6.5,-6.5),(2,3,2),'oat')]),
     # Three plugs. The middle one has a single pin and the wrong colour.
     plug('plug_1',-3,0,3,'dark','brass'),plug('plug_2',0,2,2,'oat','ivory'),plug('plug_3',3,0,3,'dark','brass')]
def daemon_anims():
    # Held up beside the hood, not inside it.
    high=lambda s:(100,0,-20*s); at=lambda s:(1.2*s,2,-1); LONG=(1,1,1.5)
    def lift(keys): return {n:{'rotation':[(t,high(s) if u else Z,*e) for t,u,*e in keys],'scale':[(t,LONG if u else ON,*e) for t,u,*e in keys],'position':[(t,at(s) if u else Z,*e) for t,u,*e in keys]} for n,s in(('arm_left',-1),('arm_right',1))}
    F=lambda l,*s: show('face','face_mad',l,s); P=('plug_1','plug_2','plug_3')
    def trail(l,a,x=0): return {n:{'rotation':[(0,(x+a*[1,-1,1][i],0,0)),(l/2,(x-a*[1,-1,1][i],0,0),S),(l,(x+a*[1,-1,1][i],0,0),S)]} for i,n in enumerate(P)}
    bob=lambda l,y: [(0,(0,1,0)),(l/2,(0,1+y,0),S),(l,(0,1,0),S)]
    pulse=lambda l,k: (None,None,[(0,ON),(l/4,(k,)*3,S),(l/2,ON,S),(l*3/4,(k,)*3,S),(l,ON,S)])
    out={'plug_1':(-20,0,-75),'plug_2':(-95,0,0),'plug_3':(-20,0,75)}
    return {
     'idle':(2,'loop',{**trail(2,6),**tr(body=(None,bob(2,1.2)),hood=[(0,Z),(1,(-5,0,0),S),(2,Z,S)],core=pulse(2,1.06)),**F(2)}),
     # The same, hugging tight and shining, while its cable is on a friend.
     'linked':(2,'loop',{**trail(2,14,-30),**tr(body=(hold((-8,0,0),0,2),bob(2,.8)),hood=wag(2,(4,0,-3),(4,0,3)),core=(None,[(0,(0,1,0)),(2,(0,1,0))],[(.25*i,(1.3,)*3 if i%2 else (1.12,)*3,S) for i in range(9)])),**F(2,0)}),
     'move':(.8,'loop',{**trail(.8,10,-32),**tr(body=(hold((-12,0,0),0,.8),bob(.8,.8)),hood=hold((8,0,0),0,.8),core=pulse(.8,1.05)),**F(.8)}),
     'telegraph_link':(.6,'hold',{**{n:{'rotation':[(0,Z),(.4,tuple(-.08*q for q in v),OUT),(.6,tuple(-.1*q for q in v))]} for n,v in out.items()},
        **tr(body=([(0,Z),(.35,(8,0,0),OUT),(.6,(10,0,0))],[(0,(0,1,0)),(.35,(0,2.5,0),OUT),(.6,(0,3,0))]),
          core=(None,[(0,Z),(.35,(0,13.5,2),OUT),(.6,(0,14.5,2))],[(0,ON),(.35,(1.15,)*3),(.6,(1.35,)*3)]),hood=[(0,Z),(.35,(14,0,0),OUT),(.6,(16,0,0))]),**lift([(0,0),(.35,1,OUT),(.6,1)]),**F(.6,.1)}),
     'attack_link':(.5,'once',{**{n:{'rotation':[(0,tuple(-.1*q for q in v)),(.1,v,Q),(.3,v),(.5,Z,S)],'scale':[(0,ON),(.1,(1,1.8,1),Q),(.3,(1,1.5,1)),(.5,ON,S)]} for n,v in out.items()},
        **tr(body=([(0,(10,0,0)),(.1,(-12,0,0),Q),(.5,Z,S)],[(0,(0,3,0)),(.1,(0,2,0)),(.5,(0,1,0),S)]),
          core=(None,[(0,(0,14.5,2)),(.1,(0,13,-3),Q),(.25,(0,13,-3)),(.5,Z,S)],[(0,(1.35,)*3),(.1,(1.5,)*3),(.5,ON,S)]),hood=[(0,(16,0,0)),(.1,(-6,0,0),Q),(.5,Z,S)]),**lift([(0,1),(.25,1),(.5,0,S)]),**F(.5,0,.4)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**tr(root=(None,[(0,(0,-4,0)),(.5,(0,1,0),OUT),(.8,Z,S)],[(0,(.1,.1,.1)),(.4,(1.08,)*3,OUT),(.55,ON),(.8,ON)]),core=(None,None,[(0,OFF),(.45,OFF),(.6,(1.4,)*3,Q),(.8,ON)]),hood=[(0,(-24,0,0)),(.5,(-24,0,0)),(.7,Z,B1),(.8,Z)]),**F(.8)}),
     # The light goes out first.
     'death':(.6,'hold',{**tr(root=(None,None,GONE),core=(None,[(0,Z),(.2,(0,0,-2),Q),(.45,(0,-5,-4),IN),(.6,(0,-5,-4))],[(0,ON),(.1,(1.4,)*3),(.35,(.4,)*3),(.6,(.4,)*3)]),arms=[(0,Z),(.2,(40,0,0),Q),(.6,(-10,0,0))],body=([(0,Z),(.45,(-20,0,0),S),(.6,(-20,0,0))],[(0,(0,1,0)),(.45,Z,IN),(.6,Z)]),hood=[(0,Z),(.4,(-28,0,0)),(.6,(-28,0,0))]),**F(.6)})}

# ---- Speculator: a typewriter on bird's legs, 0.9 x 1.5 -------------------------------------------------------------------

def speculator():
    calm=["........",".ii..ii.",".ii..ii.","........"]; mad=["oo....oo",".oo..oo.",".oo..oo.","........"]
    def keys(im):   # rows of keys, and every one is the same
        W,H=im.size; im.paste(S1,(0,0,W,H))
        for y in range(0,H,2):
            for x in range(y//2%2,W-1,2): im.putpixel((x,y),IV)
    def muzzle(im): W,H=im.size; im.paste(OR,(1,1,W-1,H-1))
    def typed(im):
        for y,w in((1,5),(2,6),(4,3)): [im.putpixel((1+x,y),S3) for x in range(w) if x!=2]
    def leg(n,x): return Bone(n,'root',(x,9,1),[Cube((x-1,5,1),(2,5,2),'slate'),Cube((x-.5,1,2),(1,5,1),'dark'),Cube((x-2,0,-2),(4,1,5),'clay')])
    return [Bone('root',None,Z),leg('leg_left',-3.5),leg('leg_right',3.5),
     Bone('body','root',(0,9,1),[Cube((-7,9,-3),(14,8,8),'ivory'),Cube((-6,9,-8),(12,2,5),'slate',{'up':keys}),Cube((-7,17,2),(14,1,2),'oat')]),
     face('face','body',(0,14,-3),(-4,12,-3.06),calm,{'i':IV}),face('face_mad','body',(0,14,-3),(-4,12,-3.12),mad,{'o':OR}),
     Bone('carriage','body',(0,18,0),[Cube((-7,17,-2),(14,3,3),'dark'),Cube((-8,18,-1),(1,2,2),'brass'),Cube((7,18,-1),(1,2,2),'brass'),Cube((-4,18,1),(8,6,1),'ivory',{'south':typed})]),
     Bone('barrel','carriage',(0,21,0),[Cube((-1.5,20,-6),(3,3,7),'slate',{'north':muzzle}),Cube((-2,19.5,-7),(4,4,2),'brass',{'north':lambda im:(im.paste(S1,(0,0,4,4)),im.paste(OR,(1,1,3,3)))})])]
def speculator_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    step=lambda s,l: ([(0,(26*s,0,0)),(l/2,(-26*s,0,0)),(l,(26*s,0,0))],[(0,(0,.8,0)),(l/4,(0,2.2 if s<0 else 0,0)),(l/2,(0,.8,0)),(l*3/4,(0,2.2 if s>0 else 0,0)),(l,(0,.8,0))])
    ring=lambda t: [(t,Z),(t+.05,(0,0,5)),(t+.1,(0,0,-5)),(t+.15,(0,0,3)),(t+.2,Z)]
    rd=lambda ks: [(round(t,2),*r) for t,*r in ks]
    def guess(s):   # s: 1 is its own right
        tel=(.7,'hold',{**tr(carriage=(rd([(0,Z)]+ring(.4)+[(.7,Z)]),[(0,Z),(.1,(-1*s,0,0)),(.4,(5*s,0,0),'easeOutQuad'),(.7,(5*s,0,0))]),barrel=[(0,Z),(.2,(12,0,0),Q),(.45,(0,-10*s,0),S),(.7,(0,-10*s,0))],
          body=([(0,Z),(.4,(4,0,-5*s),OUT),(.7,(4,0,-5*s))],[(0,Z),(.4,(0,-1,0)),(.7,(0,-1,0))])),**F(.7,.1)})
        kick=lambda a,b,e: [(0,a),(.05,b,Q),(.2,a),(.25,b,Q),(.4,a),(.45,b,Q),(.6,e,S)]
        att=(.6,'once',{**tr(carriage=(None,[(0,(5*s,0,0)),(.45,(5*s,0,0)),(.6,Z,S)]),barrel=(kick((0,-10*s,0),(14,-10*s,0),Z),kick(Z,(0,0,3),Z)),body=(kick((4,0,-5*s),(9,0,-5*s),Z),[(0,(0,-1,0)),(.45,(0,-1,0)),(.6,Z,S)])),**F(.6,0,.5)})
        return tel,att
    (tr_,ar),(tl,al)=guess(1),guess(-1)
    return {
     'idle':(2,'loop',{**tr(body=(None,wag(2,(0,-.7,0))),carriage=(None,[(0,(-3,0,0))]+[(round(.2*i,2),(-3+i,0,0)) for i in range(1,7)]+[(1.5,(3,0,0)),(1.7,(-3,0,0),Q),(2,(-3,0,0))]),leg_left=(None,hold(Z,0,2))),**F(2)}),
     'move':(.6,'loop',{**tr(leg_left=step(1,.6),leg_right=step(-1,.6),body=([(0,(-4,0,3)),(.3,(-4,0,-3),S),(.6,(-4,0,3),S)],[(0,Z),(.15,(0,1.2,0),S),(.3,Z,S),(.45,(0,1.2,0),S),(.6,Z,S)]),carriage=(None,wag(.6,(-1,0,0),(1,0,0)))),**F(.6)}),
     'telegraph_guess':tr_,'attack_guess':ar,'telegraph_guess_left':tl,'attack_guess_left':al,
     'hurt':HURT,
     'spawn':(.8,'once',{**SPAWN(),**tr(carriage=(None,[(0,(-6,0,0)),(.4,(-6,0,0)),(.6,(2,0,0),Q),(.8,Z,S)]),barrel=[(0,(60,0,0)),(.45,(60,0,0)),(.65,Z,B1),(.8,Z)]),**F(.8)}),
     'death':(.6,'hold',{**tr(root=(None,None,GONE),leg_left=[(0,Z),(.3,(-60,0,-20),IN),(.6,(-60,0,-20))],leg_right=[(0,Z),(.3,(60,0,20),IN),(.6,(60,0,20))],body=([(0,Z),(.3,(0,0,14),IN),(.6,(0,0,14))],[(0,Z),(.3,(0,-6,0),IN),(.6,(0,-6,0))]),carriage=([(0,Z),(.6,(0,0,-30),Q)],[(0,Z),(.3,(9,2,0),Q),(.6,(14,-4,0),IN)])),**F(.6)})}

# ---- Race Condition: half a runner, 0.6 x 1.7. Code mirrors it for the other half. ----------------------------------------

def race_condition():
    calm=["....",".ii.",".ii.","...."]; mad=["..oo",".oo.",".oo.","...."]
    def cut(im):   # the cut side: layers, like a sliced cable
        W,H=im.size
        for x in range(W):
            for y in range(H):
                e=min(x,y,W-1-x,H-1-y); im.putpixel((x,y),IV if e==0 else S1 if e==1 else CL if e==2 else h('F0A283'))
    CUT={'west':cut}
    def snap(im):   # a cutter's blade, to break off bit by bit, with a hot edge
        W,H=im.size
        for y in range(2,H,3):
            for x in range(W-1): im.putpixel((x,y),h('6A675F'))
        for y in range(H): im.putpixel((0 if im.edge=='l' else W-1,y),OR)
    def east(im): im.edge='r'; snap(im)
    def west(im): im.edge='l'; snap(im)
    def hot(im): im.paste(OR,(0,0,*im.size))
    return [Bone('root',None,Z),
     Bone('legs','root',(-1,11,0)),
     Bone('leg_front','legs',(-2,11,0),[Cube((-3,1,-1),(2,10,2),'slate'),Cube((-3,0,-3),(2,1,4),'dark')]),Bone('leg_back','legs',(0,11,0),[Cube((-.9,1,-1),(2,10,2),'dark'),Cube((-.9,0,-3),(2,1,4),'slate')]),
     Bone('body','root',(-1,11,0),[Cube((-3,11,-2),(4,8,5),'ivory',CUT),Cube((1,16,-1.5),(2,3,4),'slate')]),
     Bone('head','body',(-1,19,0),[Cube((-3,20,-3),(5,7,7),'ivory',CUT),Cube((-3,19,-1),(3,1,3),'dark')]),
     face('face','head',(-1,23,-3),(-3,21,-3.06),calm,{'i':IV}),face('face_mad','head',(-1,23,-3),(-3,21,-3.12),mad,{'o':OR}),
     Bone('scarf','body',(-1,19,2),[Cube((-3.5,18,-3),(6,2,7),'clay'),Cube((-1,18,4),(2,2,5),'clay')]),Bone('scarf_end','scarf',(0,19,9),[Cube((-1,18.5,9),(2,1,5),'clay')]),
     Bone('arm','body',(3,18,0),[Cube((2,11,-1),(2,7,2),'slate')]),
     Bone('blade','arm',(3,11,0),[Cube((1.5,9,-1.5),(3,2,3),'brass'),Cube((2.5,-3,-2),(1,12,4),'grey',{'east':east,'west':west,'north':hot})])]
def race_condition_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    def run(l,k):
        a=lambda s:[(0,(46*s*k,0,0)),(l/2,(-46*s*k,0,0)),(l,(46*s*k,0,0))]
        lift=lambda s:[(0,(0,1.5,0)),(l/4,(0,3 if s<0 else 0,0)),(l/2,(0,1.5,0)),(l*3/4,(0,3 if s>0 else 0,0)),(l,(0,1.5,0))]
        return tr(leg_front=(a(1),lift(1)),leg_back=(a(-1),lift(-1)))
    fl=lambda l,x,n=4: {'scarf':{'rotation':hold((0,0,0),0,l)},'scarf_end':{'rotation':[(round(l*i/n,2),(x,18*(1 if i%2 else -1)*(0 if i in(0,n) else 1),0),S) for i in range(n+1)]}}
    up=(190,0,-24)
    return {
     'idle':(2,'loop',{**fl(2,-30),**tr(body=(None,wag(2,(0,-.6,0))),head=[(0,Z),(.8,Z),(.85,(0,-24,0)),(1.4,(0,-24,0)),(1.45,Z),(2,Z)],arm=wag(2,(-14,0,8),(-10,0,10)),blade=hold((-46,0,0),0,2)),**F(2)}),
     'move':(.4,'loop',{**run(.4,1),**fl(.4,8,2),**tr(body=([(0,(-24,0,0)),(.4,(-24,0,0))],[(0,(0,-1,0)),(.1,(0,.8,0),S),(.2,(0,-1,0),S),(.3,(0,.8,0),S),(.4,(0,-1,0),S)]),head=hold((16,0,0),0,.4),arm=wag(.4,(-52,0,12),(-40,0,12)),blade=hold((-30,0,0),0,.4)),**F(.4)}),
     # It is there with the blade up, and does not move.
     'telegraph_slash':(.7,'hold',{**tr(arm=[(0,(150,0,-24)),(.1,up,OUT),(.7,up)],blade=[(0,(-40,0,0)),(.1,(-24,0,0)),(.7,(-24,0,0))],body=([(0,Z),(.1,(6,-26,0),OUT),(.7,(6,-26,0))],None),head=[(0,Z),(.1,(-4,26,0),OUT),(.7,(-4,26,0))],
          leg_front=([(0,Z),(.1,(20,0,0)),(.7,(20,0,0))],[(0,Z),(.1,(0,.7,0)),(.7,(0,.7,0))]),leg_back=([(0,Z),(.1,(-20,0,0)),(.7,(-20,0,0))],[(0,Z),(.1,(0,.7,0)),(.7,(0,.7,0))]),scarf_end=[(0,(-30,0,0)),(.7,(-34,0,0))]),**F(.7,.05)}),
     'attack_slash':(.5,'once',{**tr(arm=[(0,up),(.05,(110,0,50)),(.15,(80,70,0),Q),(.3,(76,80,0)),(.5,(-14,0,8),S)],blade=[(0,(-24,0,0)),(.05,(-10,0,0)),(.15,Z),(.25,Z),(.35,(-115,0,0),S),(.5,(-46,0,0),S)],body=([(0,(6,-26,0)),(.15,(-12,48,0),Q),(.3,(-12,54,0)),(.5,Z,S)],[(0,Z),(.15,(0,-1.5,-2),Q),(.3,(0,-1.5,-2)),(.5,Z,S)]),
          head=[(0,(-4,26,0)),(.15,(6,-40,0),Q),(.3,(6,-44,0)),(.5,Z,S)],leg_front=([(0,(20,0,0)),(.15,(32,0,0)),(.3,(32,0,0)),(.5,Z,S)],[(0,(0,.7,0)),(.15,(0,1.2,0)),(.3,(0,1.2,0)),(.5,Z)]),leg_back=([(0,(-20,0,0)),(.15,(-32,0,0)),(.3,(-32,0,0)),(.5,Z,S)],[(0,(0,.7,0)),(.15,(0,1.2,0)),(.3,(0,1.2,0)),(.5,Z)]),
          scarf_end=[(0,(-34,0,0)),(.15,(0,50,0),Q),(.5,(-30,0,0),S)]),**F(.5,0,.4)}),
     # At rest the blade would reach into the floor, so this one keys it as well.
     'hurt':(.25,'once',{**HURT[2],**tr(arm=hold((-14,0,8),0,.25),blade=hold((-46,0,0),0,.25))}),
     # Pulled out of nothing sideways, as if from between two others.
     'spawn':(.8,'once',{**tr(root=(None,[(0,(-4,0,0)),(.35,Z,OUT),(.8,Z)],[(0,(.02,1,1)),(.35,(1.15,1,1),OUT),(.5,ON),(.8,ON)]),arm=hold((-14,0,8),0,.8),blade=hold((-46,0,0),0,.8),scarf_end=[(0,(0,0,0)),(.4,(20,0,0)),(.8,(-30,0,0),S)]),**F(.8)}),
     'death':(.6,'hold',{**tr(root=(None,None,[(0,ON),(.35,ON),(.6,(0,1,1),IN)]),body=([(0,Z),(.35,(26,0,8),OUT),(.6,(26,0,8))],None),head=[(0,Z),(.35,(30,0,0)),(.6,(30,0,0))],arm=[(0,(-14,0,8)),(.35,(60,0,70),Q),(.6,(60,0,70))],blade=[(0,(-46,0,0)),(.6,(40,0,0))],leg_front=[(0,Z),(.35,(-24,0,0)),(.6,(-24,0,0))]),**F(.6)})}

MODELS={'crawler':(crawler,crawler_anims,[2.5,2,.5],(64,64)),'daemon':(daemon,daemon_anims,[3,3,.75],(64,64)),'speculator':(speculator,speculator_anims,[3,3.5,1],(128,64)),'race_condition':(race_condition,race_condition_anims,[4,3.5,1],(64,64))}
if __name__=='__main__': main(MODELS)
