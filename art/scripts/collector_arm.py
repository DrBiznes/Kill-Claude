"""One of The Collector's eight arms, and the four things it won't give back (docs/BOSSES.md 42 and 43).

    python3 art/scripts/collector_arm.py      needs Pillow

Code shows one `hold_` in the hand, or the same one's `drop_` on the floor, 20 px in front of the arm.
The fingers move in `let_go` and `reach` alone, so code can open them while everything else plays.
"""
from mecha_kit import *

tones('old','B9693F','DB9365','87472A','C87B50','87472A')
tones('sucker','EFE0C2','FBF3DF','C8B48E','F5E9D0','C8B48E')
tones('iron','4F565E','737C86','343A41','5D656E','343A41')
tones('gilt','D9A23C','F6D07A','A3731F','E8B850','A3731F')
tones('idol','F2BE35','FFE68A','B9801C','FAD25C','B9801C')
tones('hose','A8432F','C96249','7C2E20','B85440','7C2E20')
GREEN=MAT['verdigris']
def worn(mat='old',seed=1,much=1.0):
    """Copper: hammered, green where water stands: in the creases, low down and in the corners."""
    b,l,d,_,_=MAT[mat]
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                e=min(x,W-1-x)==0 or y==H-1; n=noise(x//2,y//2,seed); c=b
                if noise(x//3,y//2,seed+4)<10: c=d
                if noise(x//2,y//2,seed+9)>88: c=l
                if y==0: c=l
                if n<(30 if e else 5 if y>H*.6 else 0)*much: c=GREEN[0] if noise(x,y,seed)>40 else GREEN[2]
                im.putpixel((x,y),c)
    return same(f)
def cup(im):
    W,H=im.size; m=MAT['sucker']; im.paste(m[0],(0,0,W,H)); im.paste(m[2],(1,1,W-1,H-1))
    if W>4: im.paste(h('A8926A'),(2,2,W-2,H-2))
    for q in((0,0),(W-1,0),(0,H-1),(W-1,H-1)): im.putpixel(q,m[2])
def sucker(x,y,z,w): return Cube((x-w/2,y,z-1),(w,w,1),'sucker',{'north':cup})
def length(y,k,w,seed):
    """A piece of an arm, rounder than a box, with a collar and two suckers in front."""
    s=4 if w>9 else 3
    return [Cube((-w/2,y,-(w-s)/2),(w,k,w-s),'old',worn(seed=seed)),Cube((-(w-s)/2,y,-w/2),(w-s,k,w),'old',worn(seed=seed+1)),Cube((-(w-1)/2,y,-(w-1)/2),(w-1,2,w-1),'old',worn(seed=seed+2,much=2.2)),
        sucker(0,y+k/2,-w/2,5 if w>10 else 4)]

SHINE=lambda im:[im.paste(MAT['gilt'][1],(2,1,3,im.size[1]-1))]
# Each thing is drawn standing, the end that is held at y = 0. put() lays it into the hand or on the floor.
def anchor_():
    c=[((-2,0,-2),(4,33,4),'iron',None),((-3.5,-6,-1),(7,2,2),'gilt',None),((-3.5,-4,-1),(2,4,2),'gilt',None),((1.5,-4,-1),(2,4,2),'gilt',None),((-9,4,-1.5),(18,3,3),'log',None),((-10,3.5,-2),(2,4,4),'gilt',None),((8,3.5,-2),(2,4,4),'gilt',None),
       ((-9,30,-2),(18,4,4),'iron',None)]
    for s in(-1,1):
        X=lambda a,w,s=s: a if s>0 else -a-w
        c+=[((X(8,5),26,-2),(5,6,4),'iron',None),((X(11,4),20,-2),(4,8,4),'iron',None),((X(9,8),19,-3),(8,3,6),'iron',None),((X(11.5,3),15,-1.5),(3,4,3),'iron',None)]
    return c
def mouth(im):
    W,H=im.size
    if H>4: im.paste(h('5E4212'),(2,2,W-2,H-2)); im.paste(h('3E2B0C'),(4,4,W-4,H-4))
def bell_(): return [((-1.5,-5,-1.5),(3,8,3),'log',None),((-2.5,2,-2.5),(5,2,5),'gilt',None),((-4,4,-4),(8,3,8),'gilt',SHINE),((-6,7,-6),(12,6,12),'gilt',SHINE),((-7,13,-7),(14,3,14),'gilt',SHINE),((-8.5,16,-8.5),(17,2,17),'gilt',mouth),((-2,17,-2),(4,3,4),'iron',None)]
def hose_(): return [((-2,-7,-2),(4,9,4),'hose',None),((-3,1,-3),(6,3,6),'gilt',None),((-4,4,-4),(8,5,8),'gilt',SHINE),((-3,9,-3),(6,6,6),'gilt',SHINE),((-2.5,15,-2.5),(5,4,5),'gilt',SHINE),((-3.5,18,-3.5),(7,2,7),'gilt',None),((3.5,5,-1),(4,2,2),'mitt',None),((5.5,3,-1.5),(2,6,3),'mitt',None)]
def smirk(im): [im.paste(DARK,(x,2,x+2,4)) for x in(2,8)]; im.paste(DARK,(4,6,8,7)); im.putpixel((3,5),DARK); im.putpixel((8,5),DARK)
def idol_(): return [((-5,0,-5),(10,2,10),'idol',None),((-3.5,2,-3.5),(7,2,7),'idol',None),((-6,4,-5),(12,9,10),'idol',smirk),((-4,13,-4),(8,2,8),'idol',None),((-2.5,15,-2.5),(5,3,5),'mitt',None)]+[((x,1.5,z),(3,4,3),'idol',None) for x in(-7,4) for z in(-6.5,3.5)]
tones('log','7A5A38','9A7850','553C22','8A6844','553C22')
tones('mitt','C8503A','E27A60','93372A','D66450','93372A')
def cubes(parts,at=Z):
    """Standing in the hand."""
    out=[]
    for i,(o,s,m,p) in enumerate(parts):
        pt={'north':p} if p is smirk else {'up':p} if p is mouth else {f:p for f in SIDES4} if p else worn('iron',i,.0) if m=='iron' else {}
        out.append(Cube(tuple(a+b for a,b in zip(o,at)),s,m,pt))
    return out
def lying(parts,at=Z,lift=0):
    """On its back, pointing ahead: up becomes north, north becomes up."""
    out=[]
    for i,(o,s,m,p) in enumerate(parts):
        pt={'up':p} if p is smirk else {'north':p} if p is mouth else {'up':p} if p else worn('iron',i,.0) if m=='iron' else {}
        out.append(Cube((o[0]+at[0],-(o[2]+s[2])+at[1]+lift,-(o[1]+s[1])+at[2]),(s[0],s[2],s[1]),m,pt))
    return out
SEG=11; WIDE=(14,13,12,11,10,9); TOP=SEG*6
def arm_():
    # The collar at the floor stays level when the arm falls over.
    bones=[Bone('root',None,Z),Bone('foot','root',Z,[Cube((-8.5,-3,-8.5),(17,4,17),'old',worn(seed=40,much=3))])]
    for i,w in enumerate(WIDE):
        bones.append(Bone(f'seg_{i+1}',f'seg_{i}' if i else 'root',(0,SEG*i,0),length(SEG*i,SEG,w,i*3)))
    y=TOP
    bones.append(Bone('hand','seg_6',(0,y,0),[Cube((-5,y,-5),(10,3,10),'gilt'),Cube((-6,y+2,-5),(12,5,10),'old',worn(seed=22)),Cube((-5,y+2,-6),(10,5,12),'old',worn(seed=23)),sucker(0,y+2.5,-6,4)]))
    def finger(n,piv,o,inner):
        x,z=o; c=[Cube((x-2,y+6,z-2),(4,8,4),'old',worn(seed=n)),Cube((x-2+inner[0]*1.5,y+13,z-2+inner[1]*1.5),(4,4,4),'old',worn(seed=n+5))]
        return Bone(f'finger_{n}','hand',piv,c)
    bones+=[finger(1,(0,y+6,-5.5),(0,-5.5),(0,1)),finger(2,(-5.5,y+6,2.5),(-5.5,2.5),(1,-.4)),finger(3,(5.5,y+6,2.5),(5.5,2.5),(-1,-.4))]
    THINGS={'anchor':(anchor_,(0,y+13,0)),'bell':(bell_,(0,y+13,0)),'hose':(hose_,(0,y+13,0)),'idol':(idol_,(0,y+8,0))}
    for n,(f,at) in THINGS.items(): bones.append(Bone(f'hold_{n}','hand',(0,y+8,0),cubes(f(),at)))
    lay={'anchor':((0,0,-6),3),'bell':((0,0,-13),8.5),'hose':((0,0,-13),3.5),'idol':((0,0,-11),6.5)}
    for n,(f,_) in THINGS.items():
        at,lift=lay[n]; extra=[]
        if n=='hose': extra=[Cube((-14,0,-15),(3,4,12),'hose'),Cube((-14,0,-3.5),(14,4,3),'hose'),Cube((-3,0,-7),(4,4,5),'hose'),Cube((-12,0,-17),(8,4,3),'hose')]
        bones.append(Bone(f'drop_{n}','root',(0,0,-20),lying(f(),at,lift)+extra))
    return bones

# ---- Animations ---------------------------------------------------------------------------------------------------------

LONG=2.36                                # stretched flat the anchor's end is 13 blocks away
def bend(xs,hand=0,z=(0,)*6,hz=0,yaw=0):
    """Six bends from the floor up. Less than 0 is forward."""
    p={f'seg_{i+1}':((x,yaw if i==0 else 0,s),) for i,(x,s) in enumerate(zip(xs,z))}; p['hand']=((hand,0,hz),); return p
def at(p,b,pos=None,sc=None): r=p.get(b,((0,0,0),)); return up(p,{b:(r[0],pos,sc)},{'foot':(None,(0,min(0,pos[1]),0))} if b=='seg_1' and pos else {})
def swell(p,i,k):
    """A bulge that wanders up the hose of an arm. What is above it stays as it was."""
    names=[f'seg_{n}' for n in range(1,7)]+['hand']; q=dict(p)
    for n,s in((names[i],k),(names[i+1],1/k)): q[n]=(q[n][0],None,(round(s,3),1,round(s,3)))
    return q
def fingers(a,b=None,c=None):
    b=a if b is None else b; c=a if c is None else c; return {'finger_1':((-a,0,0),),'finger_2':((b*.4,0,b),),'finger_3':((c*.4,0,-c),)}
CALM=(7,5,0,-9,-15,-19)
def moves():
    M=Plain(); A=M.add
    # Every piece a little later than the one below it.
    def sway(t,k=1,base=CALM,hand=-16):
        w=lambda i,a:a*math.sin(2*math.pi*(t-i*.09)); r=lambda v:round(v,2)
        return bend([r(b+w(i,1.8)*k) for i,b in enumerate(base)],r(hand+w(7,5)*k),[r(w(i,3.4)*k) for i in range(6)],r(w(7,6)*k))
    S0=sway(0)
    A('idle',3,'loop',[(round(i*.25,2),sway(i/12),*([S] if i else [])) for i in range(13)])
    deep=lambda p,y:at(p,'seg_1',(0,y,0)); limp=(0,0,-4,-8,-10,-12)
    A('rise',.8,'hold',[(0,deep(bend((0,)*6),-126)),(.35,deep(bend((0,4,6,6,4,2),6),6),Q),(.5,deep(bend((2,2,-4,-14,-22,-26),-24),-3),S),(.65,deep(bend((8,6,2,-6,-10,-14),-10),0),S),(.8,S0,S)])
    A('sink',.6,'hold',[(0,S0),(.15,deep(bend((4,4,0,-6,-10,-14),-10),7),S),(.6,deep(bend((0,)*6),-126),IN)])
    back=bend((9,13,15,16,16,14),16); far=bend((11,15,17,18,18,15),20)
    flat=up(bend((-90,0,0,0,0,0)),{'seg_1':((-90,0,0),(0,6,0),(1,LONG,1)),'hand':(None,None,(1,round(1/LONG,4),1))})
    A('telegraph_anchor',1.2,'hold',[(0,S0),(.25,bend((-6,-6,-8,-10,-12,-12),-10),S),(.8,back,OUT),(1.2,far)])
    mid=up(bend((-40,2,4,6,8,8),10),{'seg_1':((-40,0,0),(0,3,0),(1,1.7,1)),'hand':((10,0,0),None,(1,round(1/1.7,4),1))})
    A('attack_anchor',.4,'hold',[(0,far),(.1,mid,IN),(.15,flat),(.2,up(flat,{'seg_1':((-86,0,0),(0,6,0),(1,LONG,1))}),Q),(.3,flat,IN),(.4,flat)])
    high=lambda s:up(bend((4,3,1,-1,-3,-4),0,(0,1.5*s,2*s,1.5*s,s,s),4*s),{'seg_1':((4,0,0),None,(1,1.18,1)),'hand':((0,0,4*s),None,(1,round(1/1.18,4),1))})
    A('telegraph_bell',1.1,'hold',[(0,S0),(.3,bend((-4,-8,-12,-14,-16,-18),-20),S),(.75,high(0),OUT),(.85,high(1)),(.95,high(-1)),(1.05,high(1)),(1.1,high(0))])
    ring=lambda a,z:bend((-3,-5,-9,-14,-18,-20),a,(0,z,z,z,z,z),z*2)
    A('attack_bell',.6,'once',[(0,high(0)),(.1,ring(-62,0),IN),(.2,ring(14,3),S),(.3,ring(-50,-3),S),(.4,ring(8,2),S),(.6,S0,S)])
    aim=bend((14,12,-6,-30,-38,-26),-16); braced=bend((18,14,-8,-32,-40,-26),-16)
    A('telegraph_hose',1,'hold',[(0,S0),(.35,aim,OUT),(.5,swell(aim,1,1.25)),(.6,swell(aim,2,1.3)),(.7,swell(aim,3,1.35)),(.8,swell(aim,4,1.4)),(1,swell(braced,5,1.45),S)])
    jet=lambda s,i,k=1.25:swell(bend((18+s,14,-8,-32-s,-40,-26),-16+2*s,(0,s,-s,2*s,-2*s,s),3*s),i,k)
    A('attack_hose',.4,'loop',[(0,jet(1,1)),(.1,jet(-1,2)),(.2,jet(1,3)),(.3,jet(-1,4)),(.4,jet(1,1))])
    hug=lambda s:bend((10,6,-18,-46,-52,-42),-36,(0,s,2*s,2*s,s,s),2*s)
    shake=lambda s:bend((3,2,1,0,-2,-3),0,(1*s,3*s,5*s,6*s,7*s,8*s),14*s)
    A('telegraph_idol',1.3,'hold',[(0,S0),(.5,hug(0),OUT),*[(round(.6+.1*i,2),hug((-1)**i)) for i in range(5)],(1.1,hug(0)),(1.3,shake(0),IN)])
    A('attack_idol',.5,'loop',[(0,shake(0)),(.1,shake(1),S),(.2,shake(-1),S),(.35,shake(1),S),(.45,shake(-.6),S),(.5,shake(0))])
    top={b:v for b,v in S0.items() if b in('seg_3','seg_4','seg_5','seg_6','hand')}
    A('hurt',.25,'once',[(0,top),(.05,{'seg_3':((14,0,5),),'seg_4':((12,0,6),),'seg_5':((8,0,6),),'seg_6':((4,0,5),),'hand':((10,0,8),)},Q),(.25,top,S)])
    A('let_go',.8,'hold',[(0,up(S0,fingers(0))),(.1,up(bend((9,8,8,6,4,2),14),fingers(74)),Q),(.25,up(bend((4,0,-6,-12,-16,-18),-8),fingers(60)),S),(.45,up(at(bend((-6,-16,-32,-42,-42,-36),-30),'seg_1',(0,-14,0)),fingers(34)),S),(.8,up(at(bend((-4,-8,-14,-18,-18,-16),-14),'seg_1',(0,-126,0)),fingers(30)),IN)])
    grope=lambda x,z,yaw,a,b,c:up(at(bend((0,)*6,x,hz=z),'seg_1',(0,-62,0)),{'seg_6':((-8,yaw,0),)},fingers(a,b,c))
    A('reach',1,'loop',[(0,grope(-24,-16,-20,58,40,64)),(.15,grope(-34,-10,-14,34,56,60)),(.3,grope(-30,4,0,56,30,62),S),(.5,grope(-24,16,20,60,58,34),S),(.65,grope(-34,10,14,34,60,54)),(.8,grope(-30,-4,0,58,56,36),S),(1,grope(-24,-16,-20,58,40,64),S)])
    A('death',.6,'hold',[(0,{'root':(None,None,ON)}),(.1,{'root':(None,None,(1.08,)*3)},Q),(.6,{'root':(None,None,OFF)},IN)])
    return M.out
if __name__=='__main__': deliver_big('collector_arm',arm_(),moves(),[27,16,4],(256,256))
