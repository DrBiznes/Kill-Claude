"""The Collector, The Cache's first final boss (docs/BOSSES.md 42 and 43). Its long arms are collector_arm.py.

    python3 art/scripts/collector.py      needs Pillow

It stands sunk in the floor by 30 px for most of the fight: face and window are above that, and in its attack the short arms reach over it.
"""
from thermostat import EYES, MOUTH
from collector_arm import *

tones('keeper','C4632F','DA8149','8F3F18','D0743C','8F3F18')
tones('sand','E6CD96','F4E2B8','BFA268','EED9A6','BFA268')
tones('dark','4A2E20','5E3C2A','33201A','5E3C2A','33201A')
tones('skirt','C97B5B','DE9A7C','A25C40','D48A6B','A25C40')
def visage(e,m):
    c=[['.']*28 for _ in range(40)]
    for j,r in enumerate(EYES[e]):
        for i,ch in enumerate(r): c[j][2+i]=ch; c[j][25-i]=ch
    for j,r in enumerate(MOUTH[m]):
        for i,ch in enumerate(r): c[34+j][7+i]=ch
    return [''.join(r) for r in c]
MOODS={'face':visage('dot','smile'),'face_mad':visage('mad','grit'),'face_shout':visage('mad','shout'),'face_wide':visage('big','wave'),'face_dizzy':visage('dizzy','wave'),'face_sad':visage('up','flat'),'face_glad':visage('glad','glad')}
# leg: where it starts, which way it points. 1 to 4 before, from its own left to its right, 5 to 8 behind.
LEGS=[(x,z*k,dx,dz*k) for k in(1,-1) for x,z,dx,dz in((-20,-12,-.86,-.5),(-8,-19,-.26,-.97),(8,-19,.26,-.97),(20,-12,.86,-.5))]
def helmet():
    P=PLATE; soft=lambda seed: grain('skirt',seed,nails=False)
    def room(im):
        W,H=im.size; im.paste(h('3B2519'),(0,0,W,H)); im.paste(h('5A3A26'),(0,H-4,W,H)); im.paste(h('6E4A2C'),(2,3,6,8)); im.paste(h('C9A15A'),(3,4,5,7))
    def pane(im):
        W,H=im.size; im.paste(CLEAR,(0,0,W,H))
        for i in range(4): im.putpixel((W-4-i,2+i),h('EAF3F4')); im.putpixel((W-4-i,5+i),h('EAF3F4'))
    eyes=lambda im: [im.paste(S1,(x,3,x+2,6)) for x in(1,5)]
    apron=lambda im: im.paste(MAT['sand'][2],(1,3,5,4))
    def rivets(im):
        W,H=im.size
        for x in range(2,W-1,6): im.putpixel((x,H//2),MAT['gilt'][1]); im.putpixel((x,min(H-1,H//2+1)),MAT['gilt'][2])
    RV={f:rivets for f in SIDES4}
    legs=[]
    for i,(x,z,dx,dz) in enumerate(LEGS):
        n=i+1; b=lambda t,y,w,k,m='old':Cube((x+dx*t-w/2,y,z+dz*t-w/2),(w,k,w),m,worn(seed=n*7+int(t)) if m=='old' else {f:cup for f in ALL})
        legs+=[Bone(f'leg_{n}','body',(x,11,z),[b(0,2.5,11,11),b(7,.8,10,8),b(8,0,6,2,'sucker')]),
            Bone(f'leg_{n}_tip',f'leg_{n}',(x+dx*11,3,z+dz*11),[b(14,.8,8,7),b(18,4,6,6),b(17,9,5,4),b(15,0,5,2,'sucker'),b(19.4,5,4,4,'sucker'),b(13.6,10.5,4,4)])]
    def ball(y,k,w,seed,**a): return tube(w,y,k,'old',worn(seed=seed,much=.4),**a)
    return [Bone('root',None,Z),
     Bone('body','root',(0,10,0),tube(44,8,6,'skirt',soft(1),low=True)+tube(50,13,8,'skirt',soft(2),top=True,low=True)+tube(46,20,6,'skirt',soft(3),top=True)+tube(38,25,6,'skirt',soft(4))+
        # A string of small finds: a spoon, a key, a button.
        tube(48,24,1,'rope')+[Cube((-14,17,-25.4),(2,7,1),'steel2'),Cube((-15,13,-25.6),(4,5,1),'steel2'),Cube((-1,20,-25.8),(4,4,1),'gilt',{'north':lambda im:im.paste(S1,(1,1,3,3))}),Cube((0,13,-25.7),(2,7,1),'gilt'),Cube((2,13,-25.7),(2,1,1),'gilt'),Cube((2,15,-25.7),(1,1,1),'gilt'),
         Cube((10,18,-25.4),(5,5,1),'sky',{'north':lambda im:[im.putpixel(p,S1) for p in((1,1),(3,1),(1,3),(3,3))]})]),
     *legs,
     Bone('head','body',(0,31,0),tube(46,29,3,'gilt',RV,top=True,low=True)+ball(32,6,44,11)+ball(37,8,50,12,top=True,low=True)+ball(45,14,53,13,top=True,low=True)+ball(59,8,50,14,top=True)+ball(67,5,42,15,top=True)+ball(72,4,30,16,top=True)+tube(14,76,2,'gilt',top=True)+[Cube((-2,78,-2),(4,3,4),'gilt')]+
        # Its brow, its chin, and the round windows at its sides.
        [Cube((-15,60,-28.4),(30,10,12),'old',worn(seed=31)),Cube((-10,29.5,-28.4),(20,7,8),'old',worn(seed=32)),*[Cube((x,y,-28.8),(2,2,1),'gilt') for x in(-14.4,12.4) for y in(60.6,67.4)]]+
        [c for s in(-1,1) for X in[lambda a,w,s=s:a if s>0 else -a-w] for c in(Cube((X(25,4),45,-7),(4,14,14),'gilt'),Cube((X(25,3),43,-5),(3,18,10),'gilt'),Cube((X(25,3),47,-9),(3,10,18),'gilt'),Cube((X(27.4,2),47,-5),(2,10,10),'dark',{f:(lambda im:im.paste(h('7FB2C4'),(1,1,im.size[0]-1,im.size[1]-1))) for f in('east','west')}))]+
        [Cube((-8,40,-27.1),(16,16,0),'dark',{'north':room},['north'])]+octagon(-11,37,-33,22,22,7,3,'gilt')),
     Bone('door','head',(-11,48,-33),octagon(-10,38,-35,20,20,2,2,'gilt')+[Cube((-8,40,-34),(16,16,0),'white',{'north':pane,'south':pane},['north','south'])]),
     Bone('keeper','head',(0,40,-29.5),[Cube((-3.5,42,-32),(7,9,4),'keeper',{'north':eyes}),Cube((-2.5,51,-31),(5,2,3),'keeper'),Cube((-4.5,43,-31.5),(9,5,3),'keeper'),Cube((-3,42,-32.6),(6,4,1),'sand',{'north':apron}),
        Cube((-3,40,-31.8),(3,2,3),'keeper'),Cube((0,40,-31.8),(3,2,3),'keeper')]),
     Bone('keeper_arm_left','keeper',(-4.4,47.5,-30),[Cube((-5.9,43,-31),(2,5,2),'keeper')]),Bone('keeper_arm_right','keeper',(4.4,47.5,-30),[Cube((3.9,43,-31),(2,5,2),'keeper')]),
     *faces('head',(0,50,-28),(-14,30,-28.5),MOODS),
     Bone('box_1','body',(0,26,0),[Cube((-29,21,-30),(58,8,5),'plate',PANEL),Cube((-29,21,25),(58,8,5),'plate',PANEL),*[Cube((x,21,-25),(5,8,50),'plate',PANEL) for x in(-29,24)],*[Cube((x,19.5,z),(7,11,7),'steel') for x in(-31,24) for z in(-32,25)],Cube((-6,19.5,-31.5),(12,11,3),'plate',{**P,'north':order})]),
     Bone('box_2','head',(0,48,-34),[Cube((x,37,-38),(2,22,2),'plate',P) for x in(-9,-4,1.5,7)]+[Cube((-12,56.5,-38.6),(24,3,3),'plate',P),Cube((-12,35.5,-38.6),(24,3,3),'plate',P),Cube((-3,43,-39.2),(7,9,1),'plate',{**P,'north':order}),
        *[Cube((x,y,-37),(3,4,11),'steel') for x in(-14,11) for y in(35,56)]]),
     Bone('box_3','head',(0,76,0),[Cube((-15,75,-15),(30,15,30),'plate',{**PANEL,'north':bolted}),Cube((-17,73,-17),(34,4,34),'plate',PANEL),Cube((-12,79,-16),(12,9,2),'plate',{**P,'north':lambda im:lamp(im,8)}),
        Cube((3,79,-16),(9,9,2),'plate',{**P,'north':lambda im:[im.paste(S1,(4,1,5,8)),im.putpixel((2,2),h('9A3A2E'))]}),Cube((-4,90,-4),(8,3,8),'steel'),*[Cube((x,62,-4),(4,15,8),'steel') for x in(-27,23)],*[Cube((x,73,-4),(12,4,8),'steel') for x in(-27,15)]])]
tones('rope','E6DFCF','FAF6EC','B9AF99','EFE9DB','B9AF99')
tones('steel2','9BA4AC','C5CDD3','6E777F','AEB7BE','6E777F')

# ---- Animations ---------------------------------------------------------------------------------------------------------

def leg(n,up_=0,tip=None,yaw=0,pos=Z,sc=1):
    """up_: lifts it, 90 is straight up. tip: the same for its end alone."""
    _,_,dx,dz=LEGS[n-1]; r=lambda a:(round(-dz*a,2),0,round(dx*a,2)); a=r(up_)
    return {f'leg_{n}':((a[0],yaw,a[2]),pos,(sc,)*3),f'leg_{n}_tip':(r(up_*.4 if tip is None else tip),)}
def legs(up_=0,tip=None,pos=Z,sc=1,which=range(1,9)): return up(*[leg(n,up_,tip,0,pos,sc) for n in which])
def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def head(rot=Z,pos=Z,sc=ON): return {'head':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def keeper(pos=Z,rot=Z,l=Z,r=Z): return {'keeper':(rot,pos),'keeper_arm_left':(l,),'keeper_arm_right':(r,)}
def ground(lean,bow=0,yaw=0,l=Z,r=Z):
    """The Keeper on the floor in front of it, whichever way the body leans. The head must sit straight."""
    a=math.radians(-lean); y,z=-10,-46; k=(y*math.cos(a)-z*math.sin(a)+10,y*math.sin(a)+z*math.cos(a))
    return keeper((0,round(k[0]-40,2),round(k[1]+29.5,2)),(-lean+bow,yaw,0),l,r)
WAVE=lambda a:(0,0,a)
def rolled(turn):
    """The whole of it turned about its own middle like a wheel, as high as it must be to stay above the floor."""
    a=math.radians(turn); mid=32; half=max(38*abs(math.cos(a)),(35 if math.sin(a)>0 else 28)*abs(math.sin(a)),33)
    return body((-turn,0,0),(0,round(half+2-10-mid*math.cos(a),2),round(mid*math.sin(a),2)))
def moves():
    M=Moves(tuple(MOODS)); A=M.add
    knock=lambda a:keeper(l=(80,0,0),r=(a,0,0))
    w=lambda t,i:round(5+5*math.sin(2*math.pi*(t+i*.27)),2)
    def rest(t,yaw,y): return up(body((0,0,0),(0,y,0),(1-y*.012,1+y*.012,1-y*.012)),head((0,yaw,yaw*.25)),*[leg(n,w(t,n)) for n in range(1,9)],knock(60+40*(round(t*4)%2)))
    A('idle',2,'loop',[(0,rest(0,0,0)),(.5,rest(.25,9,1.5),S),(1,rest(.5,0,0),S),(1.5,rest(.75,-9,1.5),S),(2,rest(1,0,0),S)])
    # Two sets of four take turns, as anything with eight legs does.
    SET=(1,3,6,8)
    def tread(s,l,k=1):
        """s: which set is ahead. l: which set is off the floor, 0 none."""
        out=[]
        for n in range(1,9):
            mine=1 if n in SET else -1; fwd=mine*s; side=-1 if n in(1,2,5,6) else 1
            lifted=(l==1)==(mine==1) and l
            out.append(leg(n,24*k if lifted else 2,30*k if lifted else 4,0,(0,3*k if lifted else 0,0 if l else -4*fwd*k)))
        return up(*out)
    def wad(s,l,k=1,lean=0): return up(body((lean,0,(-6 if l==1 else 6)*k if l else 0),(0,2 if l else 0,0),(1,1,1) if l else (1.02,.98,1.02)),head((0,0,(3 if l==1 else -3)*k if l else 0)),tread(s,l,k))
    A('move',1,'loop',[(0,wad(1,0)),(.25,wad(1,2),S),(.5,wad(-1,0),S),(.75,wad(-1,1),S),(1,wad(1,0),S)])
    screw=lambda yaw,y,q=1:up(root((0,yaw,0),(0,y,0)),body(Z,Z,(q,2-q,q)),legs(74,60))
    A('spawn',2,'once',[(0,screw(0,-66)),(1.3,screw(1260,4),OUT),(1.45,screw(1440,0,1.08),S),(1.6,up(root((0,1440,0)),body(Z,(0,2,0),(.97,1.05,.97)),head((0,14,0)),legs(20)),Q),(1.8,up(root((0,1440,0)),head((0,-10,0)),legs(8)),S),(2,up(root((0,1440,0)),rest(0,0,0)),S)],[('face_dizzy',0),('face_mad',1.6)])
    # Mine! The short arms come up over the floor's edge, drag it in, and slap down.
    def claws(out,sc,y,back=0): return up(*[leg(n,out+(8 if n in(1,4,5,8) else -12),-34,{2:42,3:-42,6:-42,7:42}.get(n,0),(LEGS[n-1][2]*9,y,LEGS[n-1][3]*9),sc) for n in range(1,9)])
    pull=lambda k:up(body((5,0,0),(0,3,0),(1.03,1.04,1.03)),head((8,0,0)),claws(66+22*k,1.5,17))
    A('telegraph_mine',1.5,'hold',[(0,rest(0,0,0)),(.35,pull(0),OUT),(.6,pull(1),S),(.8,pull(0),S),(1.05,pull(1),S),(1.25,pull(0),S),(1.5,up(pull(.3),body((8,0,0),(0,5,0),(.97,1.08,.97))))],[('face',0),('face_mad',.2)])
    slap=up(body((-6,0,0),(0,-3,0),(1.14,.84,1.14)),head((-6,0,0)),claws(12,1.5,20))
    A('attack_mine',.6,'once',[(0,up(pull(.3),body((8,0,0),(0,5,0),(.97,1.08,.97)))),(.1,slap,IN),(.25,up(slap,body((-4,0,0),(0,-2,0),(1.08,.9,1.08)))),(.6,rest(0,0,0),S)],[('face_shout',0),('face',.45)])
    # It heaves itself up to see what is wrong.
    A('yanked',.7,'hold',[(0,rest(0,0,0)),(.15,up(body(Z,(0,-3,0),(1.14,.84,1.14)),legs(40,20)),S),(.45,up(body(Z,(0,5,0),(.93,1.12,.93)),head((10,0,0)),legs(-22,-16,(0,6,0))),Q),(.7,up(body((2,0,0),(0,0,0)),head((6,0,0)),legs(4)),S)],[('face_wide',0)])
    def palms(t):
        a=lambda n,p:leg(n,30+8*math.sin(2*math.pi*(t+p)),34,(1 if n==2 else -1)*(34+round(12*math.sin(2*math.pi*(t+p)),2)),(-9 if n==2 else 9,6,-9),1.35)
        return up(legs(3,which=(1,4,5,6,7,8)),a(2,0),a(3,.5))
    def slump(t):
        s=math.sin(2*math.pi*t); return up(body((-9,0,round(2*s,2)),(0,-1,0),(1.04,.95,1.04)),head((-9,round(16*s,2),round(5*s,2))),palms(t),keeper(l=(0,0,-130),r=(0,0,130 if int(t*8+.01)%2 else 165)))
    A('stunned',2,'loop',[(round(i*.25,2),slump(i/8),*([S] if i else [])) for i in range(9)],[('face_sad',0)])
    A('strain',1,'loop',shaking(0,1,(up(body((0,0,1.6),Z,(1.03,1,1.03)),legs(30,40)),up(body((0,0,-1.6),Z,(1.03,1,1.03)),legs(36,44))),.1),[('face_mad',0)])
    q=lambda s,k:up(body((-6*(1-k),0,s*(1+4*k)),(0,-1,0),(1+.06*k,1-.04*k,1+.06*k)),head((-6*(1-k),0,-s*3*k)),legs(10+40*k,20+30*k),keeper())
    A('break',1.5,'once',[(0,slump(0)),*[(round(.05*i,2),q((-1)**i,i/16)) for i in range(1,17)],(.95,up(body(Z,(0,-3,0),(1.16,.8,1.16)),legs(70,50)),S),(1.05,up(body(Z,(0,9,0),(.9,1.16,.9)),head((8,0,0)),legs(-30,-20)),Q),(1.2,up(body(Z,(0,-2,0),(1.12,.88,1.12)),legs(10)),IN),(1.5,rest(0,0,0),S)],[('face_sad',0),('face_dizzy',.05),('face_shout',.95),('face_mad',1.3)])
    M.out['hurt']=HURT
    # It opens its own window and hands the Keeper down.
    door=lambda a:{'door':((0,a,0),)}; K=keeper
    lend=lambda a=30:leg(2,a,-10,10,(-4,6,-4),1.3)
    bow_=up(body((-9,0,0),(0,0,-1)),head(),legs(3),lend(),door(125))
    A('freed',5,'once',[(0,rest(0,0,0)),(.3,up(body(Z,Z,(1.05,.95,1.05)),legs(5),K(l=(80,0,0),r=(80,0,0))),S),(.6,up(body((-4,0,0)),legs(4),leg(1,80,-40,-40,(0,14,-8),1.5),K(l=(80,0,0),r=(80,0,0))),S),(1,up(body(),legs(4),leg(1,60,-20,20,(-4,14,-8),1.5),door(125),K(l=(0,0,-40),r=(0,0,40))),S),(1.6,up(bow_,K((0,0,-3))),S),
        (2,up(bow_,K((0,3,-8),(-10,0,0),(0,0,-60),(0,0,60))),Q),(2.25,up(bow_,K((0,-6,-14),Z,(0,0,-90),(0,0,90))),S),(2.75,up(bow_,ground(-9,l=(0,0,-140),r=(0,0,140))),IN),(2.85,up(bow_,ground(-9)),S),(3.4,up(bow_,legs(4),ground(-9,0,180)),S),
        *[(t,up(body((-9,0,0)),legs(4),leg(1,84 if i%2 else 60,-10,0,(-4,16,-4),1.5),leg(4,60 if i%2 else 84,-10,0,(4,16,-4),1.5),door(125),ground(-9,0,180,Z,WAVE(-150 if i%2 else -120))),S) for i,t in enumerate((3.7,3.9,4.1,4.3))],(4.6,up(body((-4,0,0)),legs(4),door(125),ground(-4,0,180)),S),(4.85,up(body(),legs(4),door(125),ground(0)),S),(5,up(body(),legs(4),door(125),ground(0)))],[('face',0),('face_dizzy',.1),('face',.7),('face_glad',3.3)])
    none={'keeper':(None,None,OFF)}
    def glad(t):
        s=math.sin(2*math.pi*t); return up(body((0,0,round(6*s,2)),(0,round(1.5*abs(s),2),0)),head((0,0,round(4*s,2))),*[leg(n,round(22+20*math.sin(2*math.pi*(t+n/4)),2)) for n in range(1,9)],door(125),none)
    A('happy',4,'loop',[(round(i*.5,2),glad(i/8),*([S] if i else [])) for i in range(9)],[('face_glad',0)])
    # With a player at the window (FINALE 3).
    seat=up(door(125),none)
    def D(n,t,loop,keys,face='face_glad'): A(n,t,loop,[(k[0],up(k[1],seat),*k[2:]) for k in keys],[(face,0)])
    ds=lambda t=0:up(body((0,0,round(1.5*math.sin(2*math.pi*t),2)),Z,(1,1,1)),*[leg(n,w(t,n)) for n in range(1,9)])
    D('drive_idle',2,'loop',[(round(i*.5,2),ds(i/4),*([S] if i else [])) for i in range(5)])
    D('drive_walk',1,'loop',[(0,wad(1,0)),(.25,wad(1,2),S),(.5,wad(-1,0),S),(.75,wad(-1,1),S),(1,wad(1,0),S)])
    D('drive_punch',.5,'once',[(0,ds()),(.1,up(body((6,-28,0),(0,0,2)),legs(4),leg(4,40,60,-20,(2,14,4),1.3)),Q),(.15,up(body((-10,30,0),(0,-1,-5),(1.03,.96,1.03)),legs(4),leg(4,14,-8,46,(-2,16,-14),2.1)),IN),(.25,up(body((-8,26,0),(0,-1,-4)),legs(4),leg(4,12,-6,42,(-2,15,-12),2))),(.5,ds(),S)])
    D('drive_jump',1,'once',[(0,ds()),(.15,up(body(Z,(0,-4,0),(1.14,.78,1.14)),legs(34,30)),S),(.3,up(body((4,0,0),(0,4,0),(.93,1.12,.93)),legs(-30,-24)),Q),(.65,up(body(Z,(0,4,0)),legs(26,30))),(.75,up(body(Z,(0,-4,0),(1.18,.74,1.18)),legs(26,10)),IN),(1,ds(),S)])
    D('drive_charge',.4,'loop',[(round(i*.05,2),up(rolled(45*i),legs(78,66))) for i in range(9)],'face_shout')
    M.out['drive_charge'][2]['door']['rotation']=[(0,Z),(.4,Z)]
    A('death',.6,'hold',[(0,root()),(.1,root(sc=(1.08,)*3),Q),(.6,root(sc=OFF),IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': deliver_big('collector',helmet(),moves(),[7,8,3],(1024,512))
