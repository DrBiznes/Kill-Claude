from vox import *
import sys
w=World(360,170,360,21);r=w.r
T=lambda n:b(n+'_terracotta')
rs=b('red_sand');rss=b('red_sandstone',top='red_sandstone_top',side='red_sandstone');ter=b('terracotta');tor=T('orange');tre=T('red');twh=T('white');tye=T('yellow');tbr=T('brown');tlg=T('light_gray')
spr=b('spruce_planks');dko=b('dark_oak_planks');sl=log('spruce');wht=b('white_concrete');lan=b('ochre_froglight_side',em=(.3,.16,.05),glow=1.8);win=b('ochre_froglight_side',key='win',em=(.10,.05,.02),glow=1.5)
iron=b('iron_block');blk=b('black_concrete');cac=b('cactus_side',top='cactus_top',side='cactus_side');dead=b('dead_bush',kind=1);gold=b('gold_block');cold=b('sea_lantern',em=(.2,.28,.4),glow=1.8);gray=b('gray_concrete');redc=b('red_concrete');bar=b('barrel_side',top='barrel_top',side='barrel_side');rail=b('rail',kind=1)
gx,gz=w.gx,w.gz;n1=w.noise(30);n2=w.noise(6)
h=24+n1*2.2+n2*.5
# the Rim: a wall of rock across the back, with the Long Hall cut into it
zf=216+13*np.sin(gx/31)+7*np.sin(gx/11+1)+n1*4
zf=np.minimum(zf,np.where(gx<46,120+gx*1.9+n1*4,999));zf=zf+np.clip(gx-262,0,999)*1.3
cxl=205+9*np.sin((gz-214)/42);hw=np.maximum(5,34-(gz-200)*.24)+n2*1.2
inhall=(np.abs(gx-cxl)<hw)&(gz>zf-6)
tier=np.round((n1*9+np.clip((gz-zf)*.5,0,22))/11)*11
finm=np.zeros(h.shape,bool)
rim=np.where(gz>zf,112+tier+n2*1.0,np.where(gz>zf-9,26+(gz-zf+9)*1.6,0))
h=np.maximum(h,rim);h=np.where(inhall,25+n2*.4,h)
# fins: thin walls of rock in rows
def fin(ax,az,bx,bz,t,Hh):
    px,pz=bx-ax,bz-az;L2=px*px+pz*pz;s_=np.clip(((gx-ax)*px+(gz-az)*pz)/L2,0,1)
    d=np.hypot(gx-ax-s_*px,gz-az-s_*pz)+n2*.7
    prof=Hh*(1-.55*np.abs(2*s_-1)**3)+n1*2
    return np.where(d<t/2,prof,np.where(d<t/2+5,26+(t/2+5-d)*1.2,0))
FINS=((84,150,150,146,6,74),(100,176,178,170,7,88),(70,196,128,190,6,66),(300,186,352,178,6,70),(150,192,186,196,5,58),(18,150,60,140,6,60))
for f_ in FINS:
    ff=fin(*f_);finm|=ff>h;h=np.maximum(h,ff)
# the Eye: one great arch over the railway
ex,ez=243,165;u=np.clip(np.abs(gx-ex)/37,0,1)
ee=np.where((np.abs(gz-ez)<3.6+n2*.4)&(u<1),24+64*np.sqrt(1-u**2.4),0);finm|=ee>h;h=np.maximum(h,ee)
# hoodoos
for x,z,R,Hh in((326,150,3,52),(338,160,2.5,64),(318,164,2.5,44),(346,140,3,58),(40,176,3,50),(52,186,2.5,62)):
    h=np.maximum(h,np.where(np.hypot(gx-x,gz-z)+n2*.5<R,Hh,0))
riv=(np.abs(gx-(205+(214-gz)*1.9+8*np.sin(gz/14)))<4)&(gz>120)&(gz<=214)
h=np.where(riv&(h<30),h-1.5,h)
bands=[tor,tye,ter,twh,tor,tye,tlg,ter,tor,tye]
fb=[tre,tor,tre,tre,tbr,tre,tor]
cap=[twh,tlg,twh,tye,twh]
def lay(y,dep):
    k=((y+np.round(n1*1.5).astype(int))//4)%len(bands)
    o=np.select([k==i for i in range(len(bands))],bands)
    kc=((y+np.round(n1*1.5).astype(int))//5)%len(cap)
    o=np.where(y>96+n1*3,np.select([kc==i for i in range(len(cap))],cap),o)
    kf=((y+np.round(n1*1.5).astype(int))//3)%len(fb)
    o=np.where(finm,np.select([kf==i for i in range(len(fb))],fb),o)
    o=np.where((dep<1)&(y<34),rs,np.where((dep<3)&(y<30),rss,o))
    return np.where(riv&(dep<1)&(y<30),twh,o)
w.land(h,lay);H=w.h
def top(x,z):return int(H[int(x),int(z)])
def carve(cx,cy,cz,rx,ry,rz):
    x0,x1=max(0,int(cx-rx)),min(w.X,int(cx+rx)+1);y0,y1=max(0,int(cy-ry)),min(w.Y,int(cy+ry)+1);z0,z1=max(0,int(cz-rz)),min(w.Z,int(cz+rz)+1)
    g=np.meshgrid(np.arange(x0,x1)+.5,np.arange(y0,y1)+.5,np.arange(z0,z1)+.5,indexing='ij')
    m=((g[0]-cx)/rx)**2+((g[1]-cy)/ry)**2+((g[2]-cz)/rz)**2<1
    V=w.v[x0:x1,y0:y1,z0:z1];V[m]=0
    hh=H[x0:x1,z0:z1];col=m.any(1);low=np.where(m,g[1],999).min(1)
    H[x0:x1,z0:z1]=np.where(col&(hh<cy+ry),np.minimum(hh,np.maximum(low.astype(int)-1,1)),hh)
# the Eye's opening, and windows in the fins
carve(243,26,165,24,46,9)
for c in((112,54,148,12,13,8),(126,58,174,16,18,8),(160,48,172,7,9,8),(96,44,193,9,10,8),(326,48,182,11,12,8)):carve(*c)
# the tunnel mouth in the Rim and the trestle across the Long Hall
carve(240,30,222,5,8,22)
tz_=268;cxt=205+20*math.sin((tz_-214)/42);ty_=66
for x in range(int(cxt-34),int(cxt+34)):
    if w.v[x,ty_,tz_]==0 or abs(x-cxt)<18:
        w.box(x,ty_,tz_-2,x,ty_,tz_+2,spr)
        if x%6==0:
            for s_ in(-2,2):w.box(x,26,tz_+s_,x,ty_-1,tz_+s_,sl)
carve(cxt-24,ty_+5,tz_,10,6,4);carve(cxt+24,ty_+5,tz_,10,6,4)
w.box(int(cxt-30),ty_,tz_-2,int(cxt+30),ty_,tz_+2,spr)
# the Hat: a balanced rock
x,z=222,70;y=top(x,z)
w.box(x-1,y+1,z-1,x+1,y+11,z+1,tre);w.box(x-1,y+5,z-1,x+1,y+7,z+1,tor);w.box(x-4,y+12,z-4,x+4,y+17,z+4,tor);w.box(x-3,y+18,z-3,x+3,y+19,z+3,ter);w.box(x-5,y+14,z-5,x+5,y+15,z+5,tbr)
# railway: straight with a trestle over the canyon, running away from camera
for z in range(20,330):
    x=236+int(10*math.sin(z/70));y=26
    if w.v[x,y+1,z]!=0 and w.v[x,y+3,z]!=0:continue
    w.box(x-2,y,z,x+2,y,z,spr);w.set(x-1,y+1,z,iron);w.set(x+1,y+1,z,iron)
    if top(x,z)<y-1:
        if z%6==0:
            for s in(-2,2):w.box(x+s,top(x+s,z)+1,z,x+s,y-1,z,sl)
            w.line((x-2,top(x-2,z)+1,z),(x+2,y-1,z),sl)
# train
tz=118;tx=236+int(10*math.sin(tz/70))
w.box(tx-2,28,tz,tx+2,32,tz+12,blk);w.box(tx-3,28,tz+13,tx+3,35,tz+18,redc);w.box(tx-1,33,tz+2,tx+1,37,tz+3,blk);w.box(tx-2,32,tz+14,tx+2,33,tz+17,win);w.set(tx,30,tz-1,lan)
for c in range(3):
    z0=tz+22+c*14;w.box(tx-2,28,z0,tx+2,33,z0+11,(spr,dko,tye)[c]);w.box(tx-3,34,z0,tx+3,34,z0+11,dko)
for k in range(1,9):w.box(tx-1+k//3,37+k,tz+2-k,tx+1+k//2,38+k,tz+3-k,b('white_wool'))
# town street: false fronts along x, facing the camera side
def shop(x,z,wd,hh,col,roof=dko):
    y=top(x,z)+1;w.box(x,y,z,x+wd,y+hh-3,z+9,spr);w.box(x-1,y,z-1,x+wd+1,y+hh,z-1,col);w.box(x-1,y+hh+1,z-1,x+wd+1,y+hh+1,z-1,roof)
    w.box(x+wd//2-1,y,z-1,x+wd//2,y+2,z-1,blk)
    for q in(2,wd-3):w.box(x+q,y+2,z-1,x+q+1,y+3,z-1,win)
    w.box(x-1,y+4,z-4,x+wd+1,y+4,z-2,roof)
    for q in(-1,wd+1):w.box(x+q,y,z-4,x+q,y+3,z-4,sl)
xs=70
for i,(wd,hh,col) in enumerate(((11,9,twh),(9,11,tre),(13,8,tye),(10,12,tlg),(12,9,tor),(9,10,twh))):
    shop(xs,96,wd,hh,col);xs+=wd+4
xs=76
for i,(wd,hh,col) in enumerate(((10,9,tye),(12,10,twh),(9,8,tre),(12,11,tor))):
    y=top(xs,58)+1;w.box(xs,y,54,xs+wd,y+hh-3,62,spr);w.box(xs-1,y,63,xs+wd+1,y+hh,63,col);w.box(xs-1,y+hh+1,63,xs+wd+1,y+hh+1,63,dko);xs+=wd+5
# clock tower at the end of the street
x,z=166,84;y=top(x,z)+1;w.box(x,y,z,x+7,y+26,z+7,spr);w.box(x-1,y+18,z-1,x+8,y+24,z+8,twh);w.box(x+2,y+19,z-1,x+5,y+22,z-1,gold)
for k in range(5):w.box(x-1+k,y+27+k,z-1+k,x+8-k,y+27+k,z+8-k,dko)
# water tower
x,z=58,124;y=top(x,z)+1
for s in((0,0),(6,0),(0,6),(6,6)):w.box(x+s[0],y,z+s[1],x+s[0],y+12,z+s[1],sl)
w.box(x-1,y+13,z-1,x+7,y+20,z+7,spr);w.box(x-1,y+16,z-1,x+7,y+16,z+7,iron);w.box(x,y+21,z,x+6,y+21,z+6,dko)

# the ranch: an oval track with a white fence, a barn
fen=b('white_concrete');pth=b('coarse_dirt');barn=b('red_concrete')
for a in np.linspace(0,2*math.pi,900):
    for R in np.arange(0,6,.5):
        x,z=300+math.cos(a)*(30+R),132+math.sin(a)*(17+R)
        if 0<x<359 and 0<z<359:w.set(x,top(x,z),z,pth)
for a in np.linspace(0,2*math.pi,240):
    for (rx,rz) in((29,16),(37,24)):
        x,z=300+math.cos(a)*rx,132+math.sin(a)*rz;w.set(x,top(x,z)+1,z,fen)
y=top(300,132)+1;w.box(292,y,127,308,y+7,137,barn);w.box(291,y+8,126,309,y+9,138,dko);w.box(299,y,126,301,y+4,126,dko)
# the station turntable
for a in np.linspace(0,2*math.pi,300):
    for R in np.arange(0,13,.6):
        x,z=206+math.cos(a)*R,118+math.sin(a)*R;w.set(x,top(x,z),z,spr if R<12 else iron)
y=top(206,118);w.box(194,y+1,117,218,y+1,117,iron);w.box(194,y+1,119,218,y+1,119,iron)
# cacti, bushes, barrels
for k in range(160):
    x,z=r.integers(6,354),r.integers(6,330);y=top(x,z)
    if y<36 and w.v[x,y,z]==rs and w.v[x,y+1,z]==0:
        if k%3==0:
            hh=r.integers(3,6);w.box(x,y+1,z,x,y+hh,z,cac)
            if hh>3:w.set(x+1,y+2,z,cac);w.set(x+1,y+3,z,cac)
        elif k%3==1:w.set(x,y+1,z,dead)
        elif 60<x<180 and 50<z<110:w.set(x,y+1,z,bar)
# speeder tracks marker poles with lamps along a route
for k in range(14):
    x=40+k*22;z=150+int(14*math.sin(k*.9));y=top(x,z)
    if y<34:w.box(x,y+1,z,x,y+4,z,sl);w.set(x,y+5,z,lan)
# grok: five gray identical houses in a row
for k in range(5):x=250+k*13;z=70;y=top(x,z)+1;w.box(x,y,z,x+8,y+7,z+8,gray);w.set(x+4,y+5,z-1,cold)
def sky(d,sun):
    s=grad(d,[(-1,(.5,.22,.1)),(0,(.95,.42,.16)),(.12,(.80,.36,.22)),(.4,(.30,.20,.34)),(1,(.10,.10,.26))])
    k=np.clip((d@sun-.9975)/.002,0,1);return s+k[...,None]*np.array([6,3.5,1.2])
pv='pv' in sys.argv
shoot(w,'frontier.jpg',(134,54,-22),(210,50,180),66,sky,(-.80,.27,-.30),(1.5,.72,.30),(.20,.17,.26),(.26,.14,.10),(.80,.40,.20),.0017,60,W=800 if pv else 1600,H=450 if pv else 900,ss=1 if pv else 4,expo=1.0)
