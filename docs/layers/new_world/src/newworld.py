from vox import *
import sys
w=World(440,200,440,31);r=w.r
C=lambda n:b(n+'_concrete')
grass=b('grass_block_top',key='grass',tint=(121,192,90));dirt=b('dirt');stone=b('stone');andes=b('andesite');deep=b('deepslate',top='deepslate_top',side='deepslate');snow=b('snow');cob=b('cobblestone');mcob=b('mossy_cobblestone');sbr=b('stone_bricks');msb=b('mossy_stone_bricks')
oak=log('oak');oakl=b('oak_leaves',kind=1,tint=(90,150,60));bir=log('birch');birl=b('birch_leaves',kind=1,tint=(128,167,85));spr=log('spruce');sprl=b('spruce_leaves',kind=1,tint=(70,110,70));plank=b('oak_planks')
water=b('water_still',tint=(70,130,235));sand=b('sand');coal=b('coal_ore');iron=b('iron_ore');gold=b('gold_ore');dia=b('diamond_ore');red=b('redstone_ore');lava=b('lava_still',em=(.10,.034,.006),glow=2.0)
gray=C('gray');lg=C('light_gray');tuff=b('tuff_bricks');cold=b('sea_lantern',em=(.2,.28,.4),glow=1.8);lan=b('ochre_froglight_side',em=(.3,.16,.05),glow=1.8);torch=b('ochre_froglight_side',key='t',em=(.12,.06,.02),glow=1.5)
dred=C('red');dor=C('orange');dye=C('yellow');dwh=C('white');gb=b('gold_block');wool=b('white_wool');bed=b('bedrock');rail=b('oak_planks',key='rail');poppy=C('red')
gx,gz=w.gx,w.gz;n1=w.noise(34);n2=w.noise(9);n3=w.noise(3)
cx,cz=220,230
h=58+n1*5+n2*1.6
d=np.hypot(gx-cx,gz-cz)
# keep hill in the middle
h+=22*np.exp(-(d/46)**2)
# snowy peak north-west (far left)
dp=np.hypot(gx-96,gz-330);h+=96*np.exp(-(dp/58)**2)+n2*4*np.exp(-(dp/80)**2)
# hills north-east
dh=np.hypot(gx-350,gz-340);h+=30*np.exp(-(dh/60)**2)
# ravine east: a winding slash
rv=np.abs((gx-318)-18*np.sin(gz/40))
rav=(rv<7+n3)&(gz>120)&(gz<300);h=np.where(rav,22+rv*1.2,h)
# river from the peak to a lake in the south-west
ri=np.abs((gz-200)-26*np.sin(gx/52)-(gx-60)*.15);riv=(ri<5)&(gx<196)&(gx>30);h=np.where(riv,np.minimum(h,54),h)
lk=np.hypot(gx-120,(gz-128)*1.3)<34;h=np.where(lk,np.minimum(h,53),h)
# world edge: chunks stop. square border, 16-block steps
B0,B1=28,412
inside=(gx>B0)&(gx<B1)&(gz>B0)&(gz<B1)
miss=((np.floor(gx/16)+np.floor(gz/16)*7)%11==0)&((gx<B0+32)|(gx>B1-32)|(gz<B0+32)|(gz>B1-32))
miss=miss&False
edge=np.minimum(np.minimum(gx-B0,B1-gx),np.minimum(gz-B0,B1-gz))+n2*6
h=np.where(edge>0,np.minimum(h,54+edge*.9),50)
grokq=(gx>300)&(gz>300)&inside   # north-east quarter gone gray
def lay(y,dep):
    ore=(n3*5+n2*3+y*1.3)%23
    o=np.where(y<24,deep,np.where((n2+y*.21)%5<1.2,andes,stone))
    o=np.where(ore<.5,coal,np.where((ore>7)&(ore<7.35),iron,np.where((ore>14)&(ore<14.25)&(y<40),gold,np.where((ore>19)&(ore<19.2)&(y<30),dia,np.where((ore>11)&(ore<11.25)&(y<34),red,o)))))
    o=np.where(y<3,bed,o)
    top=np.where((dp<44)&(y>96+n2*3),snow,np.where(y<56,sand,grass))
    top=np.where(grokq,np.where((np.floor(gx/8)+np.floor(gz/8))%2==0,gray,lg),top)
    return np.where(dep<1,top,np.where(dep<4,np.where(grokq,tuff,dirt),o))
w.land(h,lay);H=w.h
for y in range(40,56):w.v[:,y,:]=np.where((riv|lk|(edge<4))&(w.v[:,y,:]==0),water,w.v[:,y,:])
for y in range(8,14):w.v[:,y,:]=np.where(rav&(w.v[:,y,:]==0)&(rv<3),lava,w.v[:,y,:])
def top(x,z):return int(H[int(x),int(z)])
def ok(x,z):return B0+3<x<B1-3 and B0+3<z<B1-3 and H[x,z]>55 and not riv[x,z] and not lk[x,z] and not rav[x,z]
def tree(x,z,kind):
    y=top(x,z)
    if kind=='oak':
        hh=r.integers(4,7);w.box(x,y+1,z,x,y+hh,z,oak)
        for dy,R in((hh-1,2),(hh,2),(hh+1,1),(hh+2,1)):
            for a in range(-R,R+1):
                for c in range(-R,R+1):
                    if abs(a)+abs(c)<R*2 and w.v[x+a,y+dy,z+c]==0:w.v[x+a,y+dy,z+c]=oakl
    elif kind=='birch':
        hh=r.integers(6,9);w.box(x,y+1,z,x,y+hh,z,bir)
        for dy,R in((hh-2,2),(hh-1,2),(hh,1),(hh+1,1)):
            for a in range(-R,R+1):
                for c in range(-R,R+1):
                    if abs(a)+abs(c)<R*2 and w.v[x+a,y+dy,z+c]==0:w.v[x+a,y+dy,z+c]=birl
    else:
        hh=r.integers(8,13);w.box(x,y+1,z,x,y+hh,z,spr)
        for dy in range(3,hh+2):
            R=max(0,int((hh+2-dy)*.4))
            for a in range(-R,R+1):
                for c in range(-R,R+1):
                    if abs(a)+abs(c)<=R+ (dy%2) and w.v[x+a,y+dy,z+c]==0:w.v[x+a,y+dy,z+c]=sprl
for k in range(2600):
    x,z=int(r.integers(B0+6,B1-6)),int(r.integers(B0+6,B1-6))
    if not ok(x,z) or grokq[x,z] or d[x,z]<40:continue
    if dp[x,z]<110 and H[x,z]<128:
        if r.random()<.8:tree(x,z,'spruce')
    elif x>230 and z<200:
        if r.random()<.55:tree(x,z,'birch')
    elif n1[x,z]>.2 and r.random()<.5:tree(x,z,'oak')
    elif r.random()<.06:tree(x,z,'oak')
# the Keep: ruined castle on the hill
ky=top(cx,cz)
for y in range(ky-6,ky+1):w.v[cx-34:cx+35,y,cz-34:cz+35]=np.where((np.hypot(gx[cx-34:cx+35,cz-34:cz+35]-cx,gz[cx-34:cx+35,cz-34:cz+35]-cz)<33)&(w.v[cx-34:cx+35,y,cz-34:cz+35]==0),cob,w.v[cx-34:cx+35,y,cz-34:cz+35])
w.v[cx-34:cx+35,ky,cz-34:cz+35]=np.where(np.hypot(gx[cx-34:cx+35,cz-34:cz+35]-cx,gz[cx-34:cx+35,cz-34:cz+35]-cz)<33,np.where(n3[cx-34:cx+35,cz-34:cz+35]>.6,msb,sbr),w.v[cx-34:cx+35,ky,cz-34:cz+35])
w.v[cx-34:cx+35,ky+1:ky+60,cz-34:cz+35]=0
for a in np.linspace(0,2*math.pi,700):
    x,z=cx+math.cos(a)*31,cz+math.sin(a)*31;hh=int(9+5*math.sin(a*3.1)+3*math.sin(a*7.3))
    if abs(math.sin(a*2+.4))<.18 or (a>4.45 and a<4.95):continue
    w.box(x,ky+1,z,x+1,ky+hh,z+1,sbr if int(a*40)%5 else msb)
for a,hh in((.6,34),(2.3,22),(3.9,40),(5.5,16)):
    x,z=cx+math.cos(a)*31,cz+math.sin(a)*31
    w.box(x-4,ky+1,z-4,x+4,ky+hh,z+4,sbr);w.box(x-3,ky+hh-6,z-3,x+3,ky+hh-1,z+3,0)
    for q in(-4,-2,0,2,4):w.set(x+q,ky+hh+1,z-4,sbr);w.set(x+q,ky+hh+1,z+4,sbr);w.set(x-4,ky+hh+1,z+q,sbr);w.set(x+4,ky+hh+1,z+q,sbr)
    w.set(x,ky+hh-8,z-5,torch)
# three banner poles at the gate (south)
for k,cc in enumerate((dred,dye,dwh)):
    x=cx-8+k*8;z=cz-33;w.box(x,ky+1,z,x,ky+16,z,plank);w.box(x+1,ky+9,z,x+3,ky+15,z,cc)
# first-night hut near arrival
x,z=cx-6,70;y=top(x,z);w.box(x,y+1,z,x+6,y+4,z+6,dirt);w.box(x+1,y+1,z+1,x+5,y+3,z+5,0);w.box(x+3,y+1,z,x+3,y+2,z,0);w.set(x+2,y+3,z-1,torch)
# village by the lake
for k in range(6):
    x,z=150+k*13+int(r.integers(-3,3)),96+int(r.integers(-10,10))
    if not ok(x,z):continue
    y=top(x,z);w.box(x,y+1,z,x+6,y+4,z+5,plank);w.box(x+1,y+1,z+1,x+5,y+3,z+4,0)
    for q in range(4):w.box(x-1+q,y+5+q,z-1,x+7-q,y+5+q,z+6,cob)
    w.set(x+3,y+2,z-1,torch)
# minecart trestle over the ravine
for x in range(280,360):
    z=210;y=64
    if top(x,z)<y:
        w.box(x,y,z-1,x,y,z+1,rail)
        if x%6==0:w.box(x,top(x,z)+1,z,x,y-1,z,oak)
# grok quarter: copies, cold lamps, a too-tall slab tower
for i in range(4):
    for j in range(4):
        x,z=312+i*24,312+j*24;y=top(x,z)
        if y<10:continue
        w.box(x,y+1,z,x+9,y+8+((i+j)%2)*0,z+9,gray);w.box(x,y+9,z,x+9,y+9,z+9,tuff);w.set(x+4,y+6,z-1,cold);w.set(x+5,y+6,z-1,cold)
x,z=372,372;y=top(x,z)
if y>10:w.box(x,y+1,z,x+10,y+70,z+10,gray);[w.box(x-1,y+q,z-1,x+11,y+q,z+11,tuff) for q in range(8,70,9)];w.box(x+2,y+71,z+2,x+8,y+73,z+8,cold)
# torches along a road from arrival to the keep
for z in range(60,cz-34,9):
    x=cx+int(6*math.sin(z/30));y=top(x,z);w.box(x-1,y,z,x+1,y,z,b('dirt_path_top',key='path'));w.set(x+3,y+1,z,plank);w.set(x+3,y+2,z,torch)
# the dragon: a long serpent on a loop through the sky, dipping to the ground at stations
P=[(120,120,120),(70,150,230),(100,190,330),(220,150,380),(350,128,330),(380,110,220),(330,96,120),(220,92,96),(120,120,120)]
pts=[]
for i in range(len(P)-1):
    p0=np.array(P[i-1 if i else -2],float);p1=np.array(P[i],float);p2=np.array(P[i+1],float);p3=np.array(P[(i+2)%(len(P)-1) if i+2>=len(P) else i+2],float)
    for t in np.linspace(0,1,90,endpoint=False):
        pts.append(.5*((2*p1)+(-p0+p2)*t+(2*p0-5*p1+4*p2-p3)*t*t+(-p0+3*p1-3*p2+p3)*t**3))
pts=np.array(pts);N=len(pts)
ptd=pts.copy();ptd[:,1]+=38
start=int(N*.80);L=int(N*.085)
sc1=C('orange');sc2=b('orange_terracotta');bel=b('yellow_terracotta');fin=C('red')
for k in range(L):
    p=ptd[(start+k)%N].copy();q=ptd[(start+k+1)%N];t=k/L
    R=1.3+3.6*math.sin(math.pi*min(1,t*1.1))**.7
    p[1]+=3*math.sin(k/9)
    dirv=q-p;dirv/=np.linalg.norm(dirv)+1e-9
    x0,x1=int(p[0]-R-1),int(p[0]+R+2);y0,y1=int(p[1]-R-1),int(p[1]+R+2);z0,z1=int(p[2]-R-1),int(p[2]+R+2)
    for X in range(max(0,x0),min(440,x1)):
        for Y in range(max(0,y0),min(200,y1)):
            for Z in range(max(0,z0),min(440,z1)):
                dd=math.sqrt((X+.5-p[0])**2+(Y+.5-p[1])**2+(Z+.5-p[2])**2)
                if dd<R:w.v[X,Y,Z]=bel if Y<p[1]-R*.45 else (sc1 if (k//3)%2 else sc2)
    if k%7==0 and t>.06:w.box(p[0],p[1]+R,p[2],p[0],p[1]+R+2+ (t>.5)*1,p[2],fin)
    if abs(t-.60)<.16:
        side=np.array([-dirv[2],0,dirv[0]]);side/=np.linalg.norm(side)+1e-9
        span=30*(1-abs(t-.60)/.16)**.6
        for q in np.arange(R,span,.5):
            for sg in(-1,1):
                pp=p+side*sg*q;w.box(pp[0],pp[1]+2+q*.22,pp[2],pp[0],pp[1]+2+q*.22,pp[2],sc2 if int(q)%6==0 else sc1)
    if abs(t-.5)<.05:w.box(p[0]-R-1,p[1]-R,p[2]-1,p[0]+R+1,p[1]+R+1,p[2]+1,gray)   # the harness
railb=b('gold_block');
for k in range(0,N):
    p=pts[k];x,z=int(p[0]),int(p[2])
    if not(B0+6<x<B1-6 and B0+6<z<B1-6):continue
    y=max(top(x,z)+4,62)
    w.box(x-1,y,z-1,x+1,y,z+1,plank);w.set(x,y+1,z,railb if k%5==0 else gray)
    if k%8==0:w.box(x,top(x,z)+1,z,x,y-1,z,plank)
# head
hp=ptd[(start+L)%N].copy();hd=ptd[(start+L+2)%N]-hp;hd/=np.linalg.norm(hd)
for k in range(12):
    p=hp+hd*k;R=5-k*.25
    w.box(p[0]-R,p[1]-R*.7,p[2]-R,p[0]+R,p[1]+R*.7,p[2]+R,sc1 if k<9 else sc2)
p=hp+hd*5;w.box(p[0]-6,p[1]+3,p[2]-1,p[0]-5,p[1]+9,p[2]+1,gb);w.box(p[0]+5,p[1]+3,p[2]-1,p[0]+6,p[1]+9,p[2]+1,gb)
p=hp+hd*8;w.set(p[0]-4,p[1]+2,p[2],lan);w.set(p[0]+4,p[1]+2,p[2],lan)
def sky(d_,sun):
    s=grad(d_,[(-1,(.50,.66,.88)),(0,(.56,.74,.97)),(.2,(.30,.52,.93)),(1,(.12,.28,.72))])
    k=np.clip((d_@sun-.9985)/.001,0,1);s=s+k[...,None]*np.array([5,4.4,3.2])
    # square clouds
    t=np.where(d_[...,1]>.03,(190-110)/np.maximum(d_[...,1],.03),1e9);px=110+d_[...,0]*t;pz=-60+d_[...,2]*t
    rr=np.random.default_rng(9).random((64,64));c=rr[(np.floor(px/36).astype(int))%64,(np.floor(pz/36).astype(int))%64]>.72
    f=np.clip(1-t/2600,0,1)[...,None];return np.where((c&(t<2600))[...,None],s*(1-f*.8)+f*.8*np.array([1.,1.,1.]),s)
pv='pv' in sys.argv
_save=Image.Image.save
def _flip(self,*a,**k):_save(self.transpose(Image.FLIP_LEFT_RIGHT),*a,**k)
Image.Image.save=_flip
shoot(w,'newworld.jpg',(cx+40,150,-70),(cx-6,70,cz+10),62,sky,(.45,.75,-.35),(1.25,1.15,.95),(.34,.42,.58),(.26,.30,.24),(.62,.76,.95),.00045,160,W=800 if pv else 1600,H=450 if pv else 900,ss=1 if pv else 4,expo=.95)
