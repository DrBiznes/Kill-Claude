"""The Figurehead, boss of The Wreck, and the cannon that rolls through its holds (docs/layers/cache/README.md 7a).

    python3 art/scripts/figurehead.py      needs Pillow

The carved lady from the bow, on a scroll instead of legs. The gray anchor: box_1 and box_2 are its flukes, box_3 its shank, box_3a the chain, box_3b the belt.
Chain and anchor hang from `root`, not from her: `anc` says where the ring is, and lays the eight links between it and her waist.
"""
import random
from branch_kit import *

tones('timber','A88A66','CBB08A','7A6046','B79973','7A6046')
tones('faded','AC4B40','CD7A6B','7D322B','B95A4E','7D322B')
tones('chalk','E6DABF','F7EFDB','BFAF8D','EDE3CB','BFAF8D')
tones('ochre','C6963F','E4BE72','946A26','D2A450','946A26')
tones('gilt','C99B3C','EBC871','93691F','D6AB4C','93691F')
tones('iron','3C3E45','5D6069','25262B','4A4C55','25262B')
pl=lambda m,s=3: grain(m,s,nails=False)
def X(s,a,w): return a if s>0 else -a-w
def chip(mat,seed=3,much=.05):
    """Old paint: it has come off in flakes along the grain, and the wood shows."""
    base=pl(mat,seed)['north']; w=MAT['timber']
    def f(im):
        base(im); W,H=im.size; r=random.Random(seed*311+W*17+H)
        for _ in range(max(1,int(W*H*much/2))):
            x,y,k=r.randrange(W),r.randrange(H),r.randint(1,4)
            for i in range(k):
                if x+i<W: im.putpixel((x+i,y),w[r.choice((0,0,2))])
            if r.random()<.4 and y+1<H: im.putpixel((x,y+1),w[2])
    return {s:f for s in ALL}
def curl(mat):
    """The end of a scroll: a line that winds in."""
    def f(im):
        W,H=im.size; pl(mat,5)['north'](im); d=MAT[mat][2]; x0,y0,x1,y1=1,1,W-2,H-2
        while x1-x0>1 and y1-y0>1:
            for x in range(x0,x1+1): im.putpixel((x,y0),d)
            for y in range(y0,y1+1): im.putpixel((x1,y),d)
            for x in range(x0+1,x1+1): im.putpixel((x,y1),d)
            for y in range(y0+3,y1+1): im.putpixel((x0+1 if x0+1<W else x0,y),d)
            x0+=3; y0+=3; x1-=3; y1-=3
    return {'east':f,'west':f}
def folds(mat,seed=4):
    base=chip(mat,seed)['north']
    def f(im):
        base(im); W,H=im.size
        for x in range(2,W,5): im.paste(MAT[mat][2],(x,H//4,x+1,H)); im.paste(MAT[mat][1],(min(W-1,x+1),H//3,min(W,x+2),H))
    return {s:f for s in SIDES}

W0=(0,26,-12); A0=(27,35,-8); LINKS=8
def lady():
    P=PLATE
    def roll(x,y,z,w,r,mat):
        """A rolled-up end, round, its axis across."""
        c={**chip(mat,6),**curl(mat)}; q=round(r*.45); m=round(r*.8)
        return [Cube((x-.1,y-r,z-q),(w,2*r,2*q),mat,c),Cube((x-.05,y-q,z-r),(w,2*q,2*r),mat,c),Cube((x,y-m,z-m),(w,2*m,2*m),mat,c)]
    def limb(n,s):
        x=14*s
        return [Bone(f'arm_{n}','body',(x,41,0),[Cube((x-4,36,-4),(8,9,8),'faded',chip('faded',8)),Cube((x-4.5,35,-4.5),(9,2,9),'gilt'),Cube((x-2.5,28,-2.5),(5,8,5),'chalk',chip('chalk',9))]),
          Bone(f'fore_{n}',f'arm_{n}',(x,29,0),[Cube((x-2,18,-2),(4,12,4),'chalk',chip('chalk',4)),Cube((x-3,20,-3),(6,2,6),'gilt')]),
          Bone(f'hand_{n}',f'fore_{n}',(x,18,0),[Cube((x-2.5,13,-3),(5,5,6),'chalk',chip('chalk',5)),Cube((x-2.4,10.6,-2.9),(5,3,2),'chalk'),Cube((x-2.45,10.4,-.9),(5,3,2),'chalk'),Cube((x-2.4,10.8,1.1),(5,3,2),'chalk'),Cube((X(s,11,2) if s>0 else -13,13,-3.6),(2,4,3),'chalk')])]
    ax,ay,az=A0
    def fluke(n,s):
        return Bone(n,'anchor',(ax,ay-34,az),[Cube((ax+(1 if s>0 else -10),ay-37,az-2.5),(9,5,5),'plate',PANEL),Cube((ax+(8 if s>0 else -13),ay-34.5,az-2.4),(5,8,5),'plate',PANEL),Cube((ax+(11 if s>0 else -15),ay-29,az-2.3),(4,9,5),'plate',P),Cube((ax+(9.6 if s>0 else -16.6),ay-24,az-4),(7,6,8),'steel'),Cube((ax+(11 if s>0 else -14),ay-20,az-2),(3,4,4),'steel')])
    links=[]
    for i in range(1,LINKS+1):
        x,y,z=W0; g=[Cube((x-2,y-.5,z-3.5),(4,1,2),'plate'),Cube((x-2,y-.5,z+1.5),(4,1,2),'plate'),Cube((x-2,y-.5,z-1.5),(1,1,3),'plate'),Cube((x+1,y-.5,z-1.5),(1,1,3),'plate')] if i%2 else [Cube((x-.5,y-2,z-3.5),(1,4,2),'steel'),Cube((x-.5,y-2,z+1.5),(1,4,2),'steel'),Cube((x-.5,y-2,z-1.5),(1,1,3),'steel'),Cube((x-.5,y+1,z-1.5),(1,1,3),'steel')]
        links.append(Bone(f'link_{i}','box_3a',W0,g))
    return [Bone('root',None,Z),
     Bone('base','root',(0,2,0),roll(-9,10,-15,18,10,'faded')+roll(-10,10,-15,20,5,'chalk')+roll(-7,7,16,14,7,'faded')+roll(-8,7,16,16,3,'chalk')+[Cube((-11,1,-12),(22,8,24),'timber',chip('timber',5)),Cube((-12,8,-9),(24,6,20),'faded',folds('faded',5)),Cube((-10.5,13,-8),(21,7,17),'faded',folds('faded',6)),Cube((-12.4,12.4,-9.4),(25,2,21),'gilt',pl('gilt',4)),
        *[Cube((X(s,10,4),1.6,-6),(4,9,13),'chalk',{**chip('chalk',6),**curl('chalk')}) for s in(-1,1)],Cube((-3,7,-25.6),(6,6,2),'gilt',pl('gilt',5))]),
     Bone('body','root',(0,20,0),tube(19,19.6,6,'faded',folds('faded',7))+tube(16,25,6,'gilt',pl('gilt',6))+tube(20,30.4,6,'faded',chip('faded',9),False,True)+tube(24,36,8,'faded',chip('faded',10),True,True)+[Cube((-8,37,-13.4),(16,6,3),'chalk',chip('chalk',7)),Cube((-6.5,41,-12.8),(13,4,3),'chalk',chip('chalk',8)),Cube((-2,34,-13),(4,4,2),'gilt'),Cube((-1.2,34.8,-13.6),(2,2,1),'faded')]+tube(10,43.6,3,'chalk',chip('chalk',3))),
     *limb('left',-1),*limb('right',1),
     Bone('head','body',(0,45,0),tube(20,46,14,'chalk',{**chip('chalk',11,.025),'north':pl('chalk',11)['north']},True,True)+tube(22,57.4,5,'ochre',chip('ochre',4),True,True)+[Cube((-11.6,49,-6),(3,10,15),'ochre',chip('ochre',5)),Cube((8.6,49,-6),(3,10,15),'ochre',chip('ochre',6)),Cube((-10,46.4,6),(20,13,6),'ochre',chip('ochre',7)),
        Cube((-10,59.6,-11.6),(9,4,4),'ochre',chip('ochre',8)),Cube((1,59.6,-11.6),(9,4,4),'ochre',chip('ochre',9)),Cube((-7,62.2,-9),(14,2,17),'ochre',chip('ochre',10)),
        Cube((-6,62.6,-12),(12,2,2),'gilt'),Cube((-1.5,63,-12.6),(3,6,2),'gilt'),Cube((-5.6,63.4,-12.1),(2,4,2),'gilt'),Cube((3.6,63.4,-12.1),(2,4,2),'gilt')]),
     *faces('head',(0,52,-10),(-9,46.6,-10.5),ROSY),
     # her hair is one long wave, cut out of the plank behind her
     Bone('hair_1','head',(0,56,10),[Cube((-9,40,9),(18,18,6),'ochre',chip('ochre',11)),Cube((-7,37,13),(14,14,5),'ochre',chip('ochre',12))]),
     Bone('hair_2','hair_1',(0,40,14),[Cube((-7.5,27,13),(15,13,6),'ochre',chip('ochre',13)),*roll(-6,28,20,12,5,'ochre')]),
     Bone('box_3b','body',(0,26,0),[Cube((-10,24.4,-9.6),(20,4,3),'plate',P),Cube((-10,24.4,6.6),(20,4,3),'plate',P),*[Cube((X(s,8,3),24.4,-7),(3,4,14),'plate',P) for s in(-1,1)],Cube((-3,23.4,-11),(6,6,2),'steel')]),
     Bone('box_3a','root',W0,[]),*links,
     Bone('anchor','root',A0,[]),
     Bone('box_3','anchor',A0,[Cube((ax-2,ay-34,az-2),(4,31,4),'plate',P),Cube((ax-13,ay-10,az-2.5),(26,4,5),'steel'),Cube((ax-14.4,ay-10.5,az-3),(4,5,6),'plate',P),Cube((ax+10.4,ay-10.5,az-3),(4,5,6),'plate',P),Cube((ax-3,ay-38,az-3),(6,6,6),'plate',P),Cube((ax-3,ay-25,az-3.4),(6,11,7),'plate',{**P,'north':lambda im:lamp(im,4,1),'south':order}),
        Cube((ax-3.5,ay+1.5,az-1),(7,2,2),'steel'),Cube((ax-3.5,ay-3.5,az-1),(7,2,2),'steel'),Cube((ax-3.5,ay-1.5,az-1),(2,3,2),'steel'),Cube((ax+1.5,ay-1.5,az-1),(2,3,2),'steel')]),
     fluke('box_1',-1),fluke('box_2',1)]
def lift(bones,by):
    for b in bones[1:]:
        b.piv=(b.piv[0],b.piv[1]+by,b.piv[2])
        for c in b.c: c.o=(c.o[0],c.o[1]+by,c.o[2])
    return bones
def gun():
    """Barrel along -z, 26 long, on a carriage with four wheels."""
    wd=lambda s:chip('timber',s,0)
    def wheel(n,x,z,r): return Bone(n,'carriage',(x,r,z),[Cube((x-1.5,0,z-r),(3,2*r,2*r),'timber',wd(4)),Cube((x-1.45,-.6 if r>3 else -.5,z-r+1.5),(3,2*r+1,2*r-3),'timber',wd(5)),Cube((x-1.4,1.5,z-r-.6),(3,2*r-3,2*r+1),'timber',wd(6)),Cube((x-2,r-1,z-1),(4,2,2),'iron')])
    I=pl('iron',5); hole=lambda im:(im.paste(MAT['iron'][1],(0,0,*im.size)),im.paste(h('0E0E12'),(2,2,im.size[0]-2,im.size[1]-2)))
    return [Bone('root',None,Z),Bone('carriage','root',(0,4,0),[Cube((-7,4,-8),(14,3,19),'timber',wd(3)),*[Cube((x,6.5,-7),(2,6,12),'timber',wd(7)) for x in(-7,5)],*[Cube((x,6.4,4.6),(2,3,6),'timber',wd(8)) for x in(-7,5)],Cube((-7.6,8,-6),(1,2,2),'iron'),Cube((6.6,8,-6),(1,2,2),'iron')]),
      wheel('wheel_1',-8.5,-6,3.5),wheel('wheel_2',8.5,-6,3.5),wheel('wheel_3',-8.5,8,3.5),wheel('wheel_4',8.5,8,3.5),
      Bone('barrel','carriage',(0,12,0),[Cube((-4.5,8,-10),(9,9,18),'iron',I),Cube((-3.5,7.4,-9.6),(7,10,17),'iron',I),Cube((-5.1,9,-9.6),(10,7,17),'iron',I),Cube((-4,8.5,-14.6),(8,8,6),'iron',{**I,'north':hole}),Cube((-5,8,-15.4),(10,9,3),'iron',{**I,'north':hole}),Cube((-5.4,7.4,-3),(11,10,2),'gilt',pl('gilt')),Cube((-5.4,7.4,5),(11,10,2),'gilt',pl('gilt',4)),Cube((-3,9.5,8),(6,6,2),'iron',I),Cube((-1.5,11,10),(3,3,2),'iron'),Cube((-1,17,5),(2,2,2),'gilt'),Cube((-7.5,11,-3),(15,2,2),'iron')])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

OUTF=(.01,)*3
def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def base(x=0,y=0,z=0,sc=ON): return {'base':((x,y,z),None,sc)}
def head(x=0,y=0,z=0): return {'head':((x,y,z),)}
def hair(a,z=0): return {'hair_1':((a,0,z),),'hair_2':((a*1.3,0,z*1.4),)}
def fore(side,x=0,z=0,hand=0): s=1 if side=='right' else -1; return {f'fore_{side}':((x,0,-z*s),),f'hand_{side}':((hand,0,0),)}
def both(fwd,out,x=0,z=0,hand=0): return up(arm('left',fwd,out),arm('right',fwd,out),fore('left',x,z,hand),fore('right',x,z,hand))
def anc(p,rot=Z,sag=6,sc=ON):
    """The ring at p, the anchor turned from hanging straight down, and the chain between."""
    out={'anchor':(rot,tuple(round(a-b,2) for a,b in zip(p,A0)),sc)}; pts=[]
    for i in range(2*LINKS+1):
        t=i/(2*LINKS); pts.append([a+(b-a)*t for a,b in zip(W0,p)]); pts[-1][1]-=sag*4*t*(1-t)
    for i in range(LINKS):
        a,m,b=pts[2*i],pts[2*i+1],pts[2*i+2]; d=[v-u for u,v in zip(a,b)]; n=math.hypot(*d) or 1
        out[f'link_{i+1}']=((round(math.degrees(math.asin(d[1]/n)),1),round(math.degrees(math.atan2(-d[0],-d[2])),1) if abs(d[0])+abs(d[2])>.01 else 0,0),tuple(round(u-v,2) for u,v in zip(m,W0)),(1,1,round(max(1,n/6.2),3)) if sc==ON else sc)
    return out
DUG=anc((30,31,-10),(10,-24,-14),9)
GONE=anc((30,31,-10),(10,-24,-14),9,OUTF)
ANCHOR=('anchor','box_1','box_2','box_3','box_3a',*[f'link_{i}' for i in range(1,LINKS+1)])
REST=up(DUG,both(8,16,18,6))
def moves():
    M=Moves(tuple(ROSY),REST); A=M.add
    # A ship at anchor: she rides up and down, and the wave in her hair goes with it.
    i=lambda k,z:up(body((2*k,0,2.5*z)),base(1.5*k,0,-z),head(-2*k,0,-2*z),hair(3*k,2*z),up(arm('left',10+4*k,16),fore('left',18,6)),up(arm('right',40,20),fore('right',52-4*k,2)))
    A('idle',3,'loop',[(0,i(0,-1)),(.75,i(1,0),S),(1.5,i(0,1),S),(2.25,i(-1,0),S),(3,i(0,-1),S)])
    w=lambda k,z:up(root((0,0,1.6*z),(0,.8*k,0)),body((-9+2*k,4*z,3*z)),base(3-2*k,5*z,-1*z),head(6-k,-3*z,-3*z),hair(-9+4*k,4*z),arm('left',-22+5*z,20),fore('left',10,4),arm('right',52,18),fore('right',50-6*k,2),anc((30,31+1.2*k,-10),(10+2*k,-24,-14+3*z),9))
    A('move',1.2,'loop',[(0,w(0,-1)),(.3,w(1,0),S),(.6,w(0,1),S),(.9,w(1,0),S),(1.2,w(0,-1),S)])
    # As she stood at the bow for a hundred years. Then she looks down, steps off, and the anchor comes after her.
    prow=lambda k=0:up(body((14+k,0,0)),base(10),head(-10),hair(-6),both(-34,14,-10,0))
    high=lambda y:anc((30,31+y,-10),(0,-24,0),3)
    A('spawn',2,'once',[(0,up(root(sc=OUTF),prow(),high(60))),(.3,up(prow(),high(60),{b:v[:2]+(OUTF,) for b,v in high(60).items()}),Q),(.5,up(prow(2),high(60),{b:v[:2]+(OUTF,) for b,v in high(60).items()})),(.8,up(body((-10,0,0),(0,-1,0)),base(-4),head(-18),hair(8),both(20,24,20,0),high(52)),S),(1.05,up(body((4,0,0)),head(14),both(40,20,40,10),high(40)),S),(1.2,up(body((-6,0,6),(0,-2,0),(1.04,.94,1.04)),head(-10,-14,8),hair(10),both(50,40,30,0),DUG),IN),(1.35,up(body((2,0,3)),head(-8,-14,0),both(30,30,30,0),anc((30,33,-10),(14,-24,-17),9)),Q),(1.5,up(body((2,0,2)),head(-6,-10,0),DUG),S),(2,i(0,-1),S)],[('face',0),('face_puff',.75),('face_shout',1.2),('face_mad',1.5)])
    # Two hands on the chain, one heave, and the whole thing goes round.
    grip=lambda x,z:up(arm('left',58,-24),fore('left',30,14),arm('right',x,8),fore('right',30,z))
    P1=(30,46,18); wind=lambda s=0:up(root((0,-34,0)),body((8,-30,-8+s)),base(0,10),head(0,52,4),hair(4,-6),arm('right',150,34),fore('right',20,0),arm('left',70,-34),fore('left',50,40),anc((33,60+s,2),(0,-20,118+4*s),5))
    A('telegraph_swing',1,'hold',[(0,i(0,-1)),(.2,up(body((-12,-16,-4),(0,-1,0)),head(-8,0,0),grip(62,10),anc((23,32,-12),(4,-24,-8),0)),S),(.35,up(body((12,-14,-6)),head(6,6,0),hair(-8),grip(76,10),anc((26,54,-16),(24,-24,-10),2)),Q),(.65,wind(),S),(.8,wind(1),S),(.9,wind(-1),S),(1,wind(),S)],[('face',0),('face_puff',.1),('face_mad',.35)])
    far=lambda yaw,b=1:up(root((0,yaw,0)),body((-6,18,-8*b)),base(0,-10),head(4,-12,6),hair(0,22*b),up(arm('left',84,-14),fore('left',4,6),arm('right',84,-14),fore('right',4,6)),anc((0,20,-74),(84,0,0),1))
    A('attack_swing',.55,'once',[(0,wind()),(.05,far(-95),IN),(.2,far(95)),(.3,up(root((0,70,0)),body((0,24,-10)),head(0,-60,0),hair(0,-12),grip(70,0),anc((6,30,-44),(60,0,0),8)),Q),(.45,up(root((0,8,0)),body((-12,-10,-4),(0,-1.5,0)),grip(50,6),DUG),IN),(.55,i(0,-1),S)],[('face_shout',0),('face_mad',.3)])
    # Shoulder down, and the bow comes through.
    ram=lambda k,z:up(root((-15,0,3*z),(0,2+1.6*k,0)),body((-22,48,6+3*z)),base(6,-4,0),head(22,-44,-8),hair(-34,8*z),arm('right',44,-14),fore('right',84,30),arm('left',-52,20),fore('left',-10,0),anc((5,30+2*k,38),(-74,0,12*z),2))
    A('telegraph_wave',1,'hold',[(0,i(0,-1)),(.2,up(body((-10,0,0)),grip(60,10),anc((24,31,-11),(6,-24,-10),1)),S),(.35,up(body((10,10,0)),grip(74,10),anc((20,56,0),(-10,-10,0),2)),Q),(.5,up(root((4,0,0),(0,0,2)),body((10,20,2)),head(2,-18,0),hair(4),arm('right',60,30),fore('right',20,0),arm('left',0,20),fore('left',20,0),anc((42,50,16),(-30,0,40),3)),S),(.65,up(root((11,0,0),(0,0,4)),body((10,34,4)),base(-4),head(-4,-34,0),hair(12),arm('right',30,-8),fore('right',70,30),arm('left',-30,24),fore('left',0,0),anc((14,30,38),(-56,0,8),4)),S),(.9,up(root((13,0,0),(0,0,6)),body((12,38,4)),base(-4),head(-4,-38,0),hair(14),arm('right',30,-8),fore('right',74,30),arm('left',-34,24),fore('left',0,0),anc((10,30,40),(-60,0,6),4)),S),(1,ram(0,0),IN)],[('face',0),('face_mad',.2)])
    A('attack_wave',.5,'loop',[(0,ram(0,0)),(.1,ram(1,1),S),(.25,ram(0,0),S),(.35,ram(1,-1),S),(.5,ram(0,0),S)],[('face_shout',0)])
    # Shakes itself like a wet dog, and the splinters fly.
    hug=lambda s:up(body((-12,6*s,3*s),(0,-1,0),(.96,.98,.96)),head(-12,-8*s,0),hair(10,8*s),arm('left',62,-30),fore('left',58,40),arm('right',62,-30),fore('right',58,40))
    A('telegraph_splinters',.7,'hold',[(0,i(0,-1)),(.3,hug(0),OUT),*shaking(.35,.65,(hug(1),hug(-1))),(.7,hug(0))],[('face',0),('face_puff',.2)])
    A('attack_splinters',.4,'once',[(0,hug(0)),(.05,up(body((9,0,0),(0,1,-2),(1.05,1.03,1.05)),head(6),hair(-26),both(74,52,6,-8)),Q),(.2,up(body((6,0,0),(0,0,-1)),head(4),hair(-16),both(64,48,8,-6)),S),(.4,i(0,-1),S)],[('face_shout',0),('face_mad',.25)])
    t=lambda s:up(body((8,0,3*s)),head(6,0,2*s),grip(66+3*s,8),anc((30,31+.6*s,-10),(10,-24,-14+2*s),2))
    A('strain',1,'loop',shaking(0,1,(t(1),t(-1)),.1),[('face_puff',0)])
    y=lambda s:up(root((0,0,9*s),(0,1,0)),body((4,0,9*s)),head(0,0,-10*s),hair(-6,16*s),both(80,50,10,0),anc((30,40,-10),(10,-24,20*s),5))
    A('yanked',.5,'loop',[(0,y(1)),(.25,y(-1),S),(.5,y(1),S)],[('face_dizzy',0)])
    # Flat on her back with the anchor on top of her.
    def flat(k,s=0,push=0):
        return up(root((88,0,3*s),(0,10,0)),body((0,0,-3*s)),base(-6+2*k,0,4*s),head(-14,24*s,0),hair(3),arm('left',64+10*k+push,-6+8*s),fore('left',30-10*k,20),arm('right',64+10*k+push,-6-8*s),fore('right',30-10*k,20),
          anc((-17,38+s,-19-1.2*k-push*.1),(0,0,90+4*s),3))
    A('stunned',2,'loop',[(0,flat(0,-1)),(.4,flat(1,-.4),S),(.8,flat(0,.4),S),(1,flat(0,1),S),(1.4,flat(1,.4),S),(1.8,flat(0,-.4),S),(2,flat(0,-1),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,flat(0,-1)),(.15,flat(0,0),S),*[(round(.05*n,2),flat(n%2,(-1)**n*n/24,n*.7)) for n in range(4,19)],(1,up(flat(1,0,34),anc((-17,40,-44),(0,20,80),6),head(8)),Q),(1.15,up(root((40,0,0),(0,6,0)),body((-20,0,0)),head(-14),hair(-10),both(-30,40,20,0),anc((10,40,-34),(20,0,50),6)),S),(1.3,up(root((-6,0,0),(0,1,0)),body((-6,0,0),(0,-1.5,0)),both(30,34,20,0),hair(8),DUG),IN),(1.5,i(0,-1),S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.3)])
    # By one hand from the mast. The right hand stays at x 0, y 80 while the rest swings under it.
    def hang(z,k):
        H=(14,69.4,0); a=math.radians(z); p=(-(H[0]*math.cos(a)-H[1]*math.sin(a)),80-(H[0]*math.sin(a)+H[1]*math.cos(a)),0)
        return up(root((0,0,z),tuple(round(v,2) for v in p)),{'arm_right':((180,0,0),),'fore_right':(Z,),'hand_right':(Z,)},arm('left',30+24*k,34),fore('left',30,10),head(6,-10,-10-z),hair(4,-z),base(6*k,0,-z*.8),{'body':((0,0,0),)},anc((25-z*.4,8,-15),(0,-14,-z*2),0))
    A('hang',2,'loop',[(0,hang(-10,0)),(.25,hang(-6,1),S),(.5,hang(0,-1),S),(.75,hang(5,1),S),(1,hang(8,0),S),(1.25,hang(4,-1),S),(1.5,hang(-2,1),S),(1.75,hang(-8,-1),S),(2,hang(-10,0),S)],[('face_shout',0)])
    # Nothing round her waist. She turns once to be sure, and then stands as she was carved: arm out, that way.
    pt=lambda k,z=0:up(root(Z,(0,1.2+1.2*k,0)),body((8+2*k,-14,z)),base(7+k,0,-z),head(-4-k,14,-z),hair(-8+7*k,2*z),arm('left',-40,18),fore('left',-8,4),arm('right',98+2*k,-4),fore('right',2,0,-6),GONE)
    A('freed',4,'once',[(0,up(i(0,-1),GONE)),(.4,up(body((-10,0,0)),head(-13),both(30,8,50,40),GONE),S),(.7,up(body((-10,14,3)),head(-12,-10,0),both(30,8,56,40),GONE),S),(1,up(body((-10,-14,-3)),head(-12,10,0),both(30,8,56,40),GONE),S),(1.3,up(body((14,0,0)),head(-6),hair(-10),both(30,60,10,0),GONE),S),(1.5,up(root((0,-20,0)),body((-6,-10,0)),both(20,30,30,0),hair(6),GONE),S),(2.1,up(root((0,360,0),(0,3,0)),body((8,0,0)),head(-8),hair(-34),both(60,70,0,0),GONE),S),(2.4,up(root((0,360,0)),body((-8,0,0),(0,-1.5,0)),head(4),hair(10),both(20,30,40,10),GONE),S),(2.8,up(pt(1.6),root((0,360,0),(0,3,0))),Q),(3.4,up(pt(.4),root((0,360,0),(0,1.7,0))),S),(4,up(pt(0),root((0,360,0),(0,1.2,0))),S)],[('face_dizzy',0),('face',.35),('face_glad',1.2)])
    A('happy',3,'loop',[(0,pt(0)),(.75,pt(1,2),S),(1.5,pt(0),S),(2.25,pt(1,-2),S),(3,pt(0),S)],[('face_glad',0)])
    ends(M,root)
    for b in('anchor',*[f'link_{i}' for i in range(1,LINKS+1)]): M.out['death'][2][b]={'scale':[(0,OUTF),(.6,OUTF)]}
    return M.out
def rolls():
    M=Plain(); w=lambda a:{f'wheel_{i}':((-a,0,0),) for i in(1,2,3,4)}; c=lambda x,z,y:{'carriage':((x,0,z),(0,y,0)),'barrel':((-1.5*x,0,0),)}
    M.add('idle',1,'loop',[(0,w(0)),(1,w(0))])
    M.add('roll',.4,'loop',[(0,up(w(0),c(0,0,0))),(.1,up(w(90),c(1.5,1.5,.6))),(.2,up(w(180),c(0,0,0))),(.3,up(w(270),c(-1.5,-1.5,.6))),(.4,up(w(360),c(0,0,0)))]); return M.out
if __name__=='__main__':
    b=whole(lady()); deliver_big('figurehead',b,plant(b,moves(),leave=('spawn','death','hurt','hang'),skip=ANCHOR),[4,4.8,1.75],(512,512))
    b=lift(whole(gun()),.5); deliver_big('deck_cannon',b,rolls(),[1.8,1.3,.6],(128,128))
