from vox import *
import vox
_save=Image.Image.save
def _flip(self,*a,**k):_save(self.transpose(Image.FLIP_LEFT_RIGHT),*a,**k)
Image.Image.save=_flip
import sys
ALIGN='align' in sys.argv
w=World(380,230,400,7);r=w.r
C=lambda n:b(n+'_concrete')
es=b('end_stone');esb=b('end_stone_bricks');pur=b('purpur_block');pp=b('purpur_pillar',top='purpur_pillar_top',side='purpur_pillar');obs=b('obsidian');cry=b('crying_obsidian',em=(.03,.0,.06),glow=.5)
gold=b('gold_block');lamp=b('ochre_froglight_side',em=(.55,.30,.09),glow=3.0);lan=b('ochre_froglight_side',key='lan',em=(.22,.12,.04),glow=1.8)
cold=b('sea_lantern',em=(.2,.28,.4),glow=1.8);gray=C('gray');lg=C('light_gray');tuff=b('tuff_bricks')
cho=b('chorus_plant');chf=b('chorus_flower');oak=log('oak');lea=b('oak_leaves',kind=1,tint=(110,170,70));birch=b('birch_planks');scaf=b('scaffolding_side',top='scaffolding_top',side='scaffolding_side',kind=1)
wht=C('white');red=C('red');wool=b('white_wool');glass=b('purple_stained_glass',kind=2);blk=b('black_concrete');dark=b('deepslate_tiles');mag=b('magenta_glazed_terracotta')
dim=b('pearlescent_froglight_side',em=(.06,.03,.09),glow=.6)
X,Y,Z=w.v.shape
gx,gy,gz=np.meshgrid(np.arange(X)+.5,np.arange(Y)+.5,np.arange(Z)+.5,indexing='ij')
n3=gaussian_filter(r.standard_normal((X,Y,Z)).astype(np.float32),3);n3/=n3.std()
def ball(c,R,top=es,body=es,flat=None,dark_=False):
    """sphere; flat: cut the top at c.y+flat and fill a floor"""
    x0,x1=max(0,int(c[0]-R-2)),min(X,int(c[0]+R+3));y0,y1=max(0,int(c[1]-R-2)),min(Y,int(c[1]+R+3));z0,z1=max(0,int(c[2]-R-2)),min(Z,int(c[2]+R+3))
    s=np.s_[x0:x1,y0:y1,z0:z1];d=np.sqrt((gx[s]-c[0])**2+(gy[s]-c[1])**2+(gz[s]-c[2])**2)+n3[s]*.9
    m=d<R
    if flat is not None:m&=gy[s]<c[1]+flat+1
    band=(np.floor((gy[s]-c[1])/4+n3[s]*.6)%3==0)
    idb=np.where(band,esb,body) if not dark_ else np.where(band,dark,obs)
    idb=np.where((d>R-1.6)&(n3[s]>1.9),cry if dark_ else pur,idb)
    w.v[s]=np.where(m,idb,w.v[s])
    if flat is not None:
        f=m&(gy[s]>=c[1]+flat)
        w.v[s]=np.where(f,top,w.v[s])
def ring(c,R,th,idn,ax=(0,1,0),wd=1.2):
    ax=np.array(ax,float);ax/=np.linalg.norm(ax)
    x0,x1=max(0,int(c[0]-R-3)),min(X,int(c[0]+R+4));y0,y1=max(0,int(c[1]-R-3)),min(Y,int(c[1]+R+4));z0,z1=max(0,int(c[2]-R-3)),min(Z,int(c[2]+R+4))
    s=np.s_[x0:x1,y0:y1,z0:z1];p=np.stack([gx[s]-c[0],gy[s]-c[1],gz[s]-c[2]],-1);h=p@ax;q=np.sqrt(np.maximum((p**2).sum(-1)-h*h,0))
    m=(np.abs(h)<wd)&(np.abs(q-R)<th);w.v[s]=np.where(m,idn,w.v[s])
def arm(a,bb,idn=pp):
    a=np.array(a,float);bb=np.array(bb,float);n=int(np.linalg.norm(bb-a)*1.6)
    for i,t in enumerate(np.linspace(0,1,n)):
        p=a+(bb-a)*t;w.box(p[0]-2,p[1]-1,p[2]-2,p[0]+2,p[1],p[2]+2,idn)
        if i%14==0:w.box(p[0]-3,p[1]-1,p[2]-3,p[0]+3,p[1],p[2]+3,gold)
        if i%28==0:
            for s in(-3,3):w.box(p[0]+s,p[1]+1,p[2],p[0]+s,p[1]+3,p[2],pp);w.set(p[0]+s,p[1]+4,p[2],lan)
def chorus(x,y,z,h=7):
    for k in range(h):w.set(x,y+k,z,cho)
    for dx,dz in((1,0),(-1,0),(0,1)):
        hh=r.integers(2,h-1);w.set(x+dx,y+hh,z+dz,cho);w.set(x+2*dx,y+hh,z+2*dz,cho);w.set(x+2*dx,y+hh+1,z+2*dz,cho);w.set(x+2*dx,y+hh+2,z+2*dz,chf)
    w.set(x,y+h,z,chf)
cx,cz=190,205;oy=96
# the Origin: arena planet, dark floor
ORI=(cx,oy-34,cz);ball(ORI,40,top=pur,flat=33)
for a in np.linspace(0,2*math.pi,400):
    for R,i in((27,obs),(26,obs),(34,gold)):
        w.set(cx+math.cos(a)*R,oy,cz+math.sin(a)*R,i)
d2=np.hypot(gx[:,0,:]-cx,gz[:,0,:]-cz)
w.v[:,oy,:]=np.where(d2<26,np.where((np.floor(d2/4)%2==0),obs,blk),w.v[:,oy,:])
# dial in the middle: three low rings and a post
for R,i in((3,gold),(6,pur),(9,gold)):
    for a in np.linspace(0,2*math.pi,200):w.set(cx+math.cos(a)*R,oy+1,cz+math.sin(a)*R,i)
w.box(cx-1,oy+1,cz-1,cx+1,oy+6,cz+1,pp);w.box(cx-2,oy+7,cz-2,cx+2,oy+7,cz+2,gold)
# the lamp above, with its rings
LY=oy+78
x0,x1,y0,y1,z0,z1=cx-16,cx+16,LY-16,LY+16,cz-16,cz+16;s=np.s_[x0:x1,y0:y1,z0:z1];dd=np.sqrt((gx[s]-cx)**2+(gy[s]-LY)**2+(gz[s]-cz)**2)
w.v[s]=np.where(dd<11,lamp,w.v[s])
ring((cx,LY,cz),17,1.3,gold,(.3,1,.1));ring((cx,LY,cz),22,1.2,pp,(-.5,1,.4));ring((cx,LY,cz),28,1.2,gold,(.1,.4,1))
for y in range(oy+8,LY-11):
    if y%2:w.box(cx,y,cz,cx,y,cz,pp)
if ALIGN:
    w.v[s]=np.where(dd<11,obs,w.v[s]);ring((cx,LY,cz),12.5,1.0,lan,(0,.25,1),.8)
# planets: (dx,dz,floorY,R,what)
P=[('land',0,120,88,14),('shop',-58,70,92,16),('food',46,78,90,10),('fight',84,30,100,16),('small',110,-40,104,26),('tower',-104,-36,98,22),
   ('dw',-112,44,80,12),('dn',10,-112,112,12),('de',118,62,84,10),('dh',-40,-104,124,10),('mtn',52,-84,118,7),('loc',30,50,94,7),('grok',-22,96,86,8)]
pos={}
ROW=['loc','food','shop','fight','mtn','small']
for n,dx,dz,fy,R in P:
    if ALIGN and n in('tower','dw','dh'):pos[n]=(-999,0,-999,1);continue
    if ALIGN and n in ROW:
        k=ROW.index(n);R=min(R,9);fy=96+(k%2)*3;dx=0;dz=-(52+k*17)
    c=(cx+dx,fy-R*.55,cz+dz)
    # screen: south (arrival) is small z? camera sits south: we map world south to low z index
    pos[n]=(c[0],fy,c[2],R)
    if n=='grok':
        w.box(c[0]-7,fy-13,c[2]-7,c[0]+7,fy,c[2]+7,gray);w.box(c[0]-7,fy-6,c[2]-7,c[0]+7,fy-6,c[2]+7,tuff)
        for q in(-5,0,5):w.set(c[0]+q,fy-2,c[2]-8,cold);w.set(c[0]-8,fy-2,c[2]+q,cold)
        continue
    ball(c,R,top=es,flat=R*.55)
    if not ALIGN and n!='land' or (ALIGN and n not in ROW and n!='land'):
        e=np.array([cx,oy,cz],float);t=np.array([c[0],fy,c[2]],float);u=(t-e);L=np.linalg.norm(u[[0,2]]);u2=u/np.linalg.norm(u)
        arm(e+u2*(34/L*np.linalg.norm(u)),t-u2*((R-3)/L*np.linalg.norm(u)))
if not ALIGN:arm((cx,88,cz+120-11),(cx,oy,cz+34))
def T(n):return int(pos[n][0]),int(pos[n][1]),int(pos[n][2])
# landing: portal frame
x,y,z=T('land');w.box(x-3,y+1,z+6,x+3,y+8,z+6,obs);w.box(x-2,y+2,z+6,x+2,y+7,z+6,glass);chorus(x-8,y+1,z-2,6);chorus(x+9,y+1,z+1,8)
# shop: a stall with an orange awning
x,y,z=T('shop');w.box(x-6,y+1,z-4,x+6,y+5,z+4,birch);w.box(x-5,y+2,z+4,x+5,y+4,z+4,0);w.box(x-7,y+6,z-5,x+7,y+6,z+6,b('orange_wool'));w.box(x-7,y+7,z-3,x+7,y+7,z+3,wool);w.set(x-7,y+5,z+6,lan);w.set(x+7,y+5,z+6,lan);chorus(x+10,y+1,z-6,9)
# food: one big tree and a blanket
x,y,z=T('food');w.box(x,y+1,z,x+1,y+9,z+1,oak)
s=np.s_[x-8:x+10,y+7:y+19,z-8:z+10];dd=np.sqrt((gx[s]-x-1)**2+((gy[s]-y-12)*1.3)**2+(gz[s]-z-1)**2)+n3[s];w.v[s]=np.where((dd<7)&(w.v[s]==0),lea,w.v[s])
w.box(x-6,y,z-7,x-2,y,z-3,red);w.box(x-5,y,z-6,x-3,y,z-4,wht)
# fight shrine: a ring of pillars
x,y,z=T('fight')
for a in np.linspace(0,2*math.pi,9)[:-1]:
    px,pz=x+math.cos(a)*10,z+math.sin(a)*10;w.box(px,y+1,pz,px+1,y+7,pz+1,pp);w.set(px,y+8,pz,lan)
w.box(x-5,y,z-5,x+5,y,z+5,obs)
# small world: lighthouse (lamplighter)
x,y,z=T('small')
for k in range(26):
    R=4-k*.07
    for a in np.linspace(0,2*math.pi,60):
        w.set(x+math.cos(a)*R,y+1+k,z+math.sin(a)*R,wht if (k//4)%2 else red)
w.box(x-3,y+27,z-3,x+3,y+27,z+3,pp);w.box(x-2,y+28,z-2,x+2,y+30,z+2,lamp);w.box(x-3,y+31,z-3,x+3,y+31,z+3,gold)
chorus(x-14,y+1,z+4,7);chorus(x+12,y+1,z-9,10)
ring((x,y-14,z),38,1.2,gold,(.15,1,.1))
# tower: a stack of moonlets going up
x,y,z=T('tower')
for k,(R,dy,dxx) in enumerate(() if ALIGN else ((7,16,4),(6,30,-5),(5,43,3),(4,54,-2),(3,63,0))):
    ball((x+dxx,y+dy,z),R,flat=R*.5,top=pur)
    w.set(x+dxx,y+dy+R*.5+1,z,lan)
# doors: flat purpur door slabs with a lit frame
for n in(('dn','de') if ALIGN else ('dw','dn','de','dh')):
    x,y,z=T(n);w.box(x-4,y+1,z-1,x+4,y+9,z,pp);w.box(x-2,y+1,z-2,x+2,y+6,z-2,obs if n in('de','dh') else dim);w.box(x-4,y+10,z-1,x+4,y+10,z,gold)
# mountain shrine: small, a gold spike
x,y,z=T('mtn');w.box(x,y+1,z,x,y+8,z,gold);w.set(x,y+9,z,lan)
# locals' shop: unfinished house, scaffolding (Claude's site)
x,y,z=T('loc');w.box(x-3,y+1,z-3,x+3,y+4,z+3,birch);w.box(x-2,y+1,z-2,x+2,y+4,z+2,0);w.box(x-4,y+1,z-4,x-4,y+7,z-4,scaf);w.box(x+4,y+1,z-4,x+4,y+7,z-4,scaf);w.box(x-4,y+7,z-4,x+4,y+7,z-4,scaf);w.set(x,y+3,z-4,lan)
# glider hoops
for (hx,hy,hz,ax) in((cx+40,112,cz+70,(1,0,.6)),(cx-70,104,cz+10,(1,.2,-.3)),(cx+66,122,cz-34,(.4,.1,1)),(cx-30,126,cz-60,(.3,.2,1)),(cx+22,104,cz+92,(.2,.1,1))):
    if not ALIGN:ring((hx,hy,hz),5,.9,gold,ax,.8)
# drifting unfinished ideas: tiny moons, each with one thing
for k in range(26):
    px,py,pz=r.uniform(20,360),r.uniform(40,200),r.uniform(20,380);R=r.uniform(2.5,5)
    if all(math.hypot(px-p[0],pz-p[2])>p[3]+10 for p in pos.values()) and math.hypot(px-cx,pz-cz)>50:
        ball((px,py,pz),R)
        if k%3==0:chorus(int(px),int(py+R),int(pz),5)
        elif k%3==1:w.box(px,py+R,pz,px,py+R+3,pz,pp);w.set(px,py+R+4,pz,lan)
# the unlit world, far north, dark
UC=(cx,96-20,cz-172);ball(UC,30,dark_=True,flat=18,top=obs)
for a in np.linspace(0,2*math.pi,5)[:-1]:
    px,pz=UC[0]+math.cos(a+.6)*16,UC[2]+math.sin(a+.6)*16;w.box(px,UC[1]+19,pz,px+1,UC[1]+27,pz+1,dark);w.set(px,UC[1]+28,pz,cry if not ALIGN else cold)
w.box(UC[0]-2,UC[1]+19,UC[2]-2,UC[0]+2,UC[1]+25,UC[2]+2,cry)
if ALIGN:
    for z in range(int(UC[2])+24,cz-30):
        if w.v[cx,96,z]==0 and w.v[cx,97,z]==0:w.box(cx-1,96,z,cx+1,96,z,cold if z%3 else wht)
# flip z so that camera in the south looks north with x to the right: world z index grows to the south already (cz-dz used), camera at high z
def sky(d,sun):
    s=grad(d,[(-1,(.012,.008,.03)),(-.2,(.03,.015,.07)),(.05,(.075,.03,.12)),(.4,(.035,.02,.085)),(1,(.012,.01,.035))])
    rr=np.random.default_rng(5);q=rr.random(d.shape[:2]);s=s+((q>.9992))[...,None]*np.array([.5,.4,.6])
    # home: a tiny warm dot low in the north
    hd=np.array([0.02,-.105,-1.]);hd/=np.linalg.norm(hd);k=np.clip((d@hd-.99990)/.00010,0,1);s=s+k[...,None]*np.array([2.2,1.2,.4])
    k2=np.clip((d@hd-.9990)/.001,0,1)**2;s=s+k2[...,None]*np.array([.10,.05,.02])
    return s
pv='pv' in sys.argv
if ALIGN:
    shoot(w,'align.jpg',(cx-185,140,cz-10),(cx,96,cz-88),62,sky,(.25,.7,.65),(.16,.16,.26),(.07,.06,.12),(.05,.04,.09),(.03,.015,.07),.0008,200,W=800 if pv else 1600,H=450 if pv else 900,ss=1 if pv else 4,expo=1.5)
else:
    shoot(w,'latent.jpg',(cx+26,150,cz+205),(cx,98,cz-20),66,sky,(.3,.75,.6),(.95,.80,.62),(.16,.12,.24),(.10,.07,.16),(.03,.015,.07),.0006,200,W=800 if pv else 1600,H=450 if pv else 900,ss=1 if pv else 4,expo=1.25)
