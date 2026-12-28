from vox import *
import sys
w=World(360,170,360,21);r=w.r
T=lambda n:b(n+'_terracotta')
rs=b('red_sand');rss=b('red_sandstone',top='red_sandstone_top',side='red_sandstone');ter=b('terracotta');tor=T('orange');tre=T('red');twh=T('white');tye=T('yellow');tbr=T('brown');tlg=T('light_gray')
spr=b('spruce_planks');dko=b('dark_oak_planks');sl=log('spruce');wht=b('white_concrete');lan=b('ochre_froglight_side',em=(.3,.16,.05),glow=1.8);win=b('ochre_froglight_side',key='win',em=(.10,.05,.02),glow=1.5)
iron=b('iron_block');blk=b('black_concrete');cac=b('cactus_side',top='cactus_top',side='cactus_side');dead=b('dead_bush',kind=1);gold=b('gold_block');cold=b('sea_lantern',em=(.2,.28,.4),glow=1.8);gray=b('gray_concrete');redc=b('red_concrete');bar=b('barrel_side',top='barrel_top',side='barrel_side');rail=b('rail',kind=1)
gx,gz=w.gx,w.gz;n1=w.noise(30);n2=w.noise(6)
h=24+n1*2.2+n2*.5
# canyon across the middle distance
can=np.exp(-((gz-205+18*np.sin(gx/55))/16)**2);h-=can*16
# buttes
def butte(x,z,R,H,sq=1.):
    d=np.hypot((gx-x)/sq,gz-z)+n1*5+n2*2
    return np.where(d<R,H+n2*.6,np.where(d<R+7,H-10-(d-R)*1.2,np.where(d<R+22,26+(R+22-d)*.9,0)))
for x,z,R,H,sq in((70,285,34,112,1.3),(150,318,20,128,1.),(250,300,30,100,1.6),(322,246,22,84,1.),(28,206,20,76,1.),(196,270,10,118,1.),(118,250,9,92,1.)):
    h=np.maximum(h,butte(x,z,R,H,sq))
bands=[tor,ter,tre,tor,twh,tbr,ter,tye,tre,tor,tlg,ter]
def lay(y,dep):
    k=((y+np.round(n1*1.5).astype(int))//4)%len(bands)
    o=np.select([k==i for i in range(len(bands))],bands)
    return np.where((dep<1)&(y<34),rs,np.where((dep<3)&(y<30),rss,o))
w.land(h,lay);H=w.h
def top(x,z):return int(H[int(x),int(z)])
# railway: straight with a trestle over the canyon, running away from camera
for z in range(20,330):
    x=236+int(10*math.sin(z/70));y=30
    if top(x,z)>y+2:continue
    w.box(x-2,y,z,x+2,y,z,spr);w.set(x-1,y+1,z,iron);w.set(x+1,y+1,z,iron)
    if top(x,z)<y-1:
        if z%6==0:
            for s in(-2,2):w.box(x+s,top(x+s,z)+1,z,x+s,y-1,z,sl)
            w.line((x-2,top(x-2,z)+1,z),(x+2,y-1,z),sl)
# train
tz=118;tx=236+int(10*math.sin(tz/70))
w.box(tx-2,32,tz,tx+2,36,tz+12,blk);w.box(tx-3,32,tz+13,tx+3,39,tz+18,redc);w.box(tx-1,37,tz+2,tx+1,41,tz+3,blk);w.box(tx-2,36,tz+14,tx+2,37,tz+17,win);w.set(tx,34,tz-1,lan)
for c in range(3):
    z0=tz+22+c*14;w.box(tx-2,32,z0,tx+2,37,z0+11,(spr,dko,tye)[c]);w.box(tx-3,38,z0,tx+3,38,z0+11,dko)
for k in range(1,9):w.box(tx-1+k//3,41+k,tz+2-k,tx+1+k//2,42+k,tz+3-k,b('white_wool'))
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
shoot(w,'frontier.jpg',(120,62,-36),(190,44,170),66,sky,(.35,.22,.9),(1.5,.72,.30),(.20,.17,.26),(.26,.14,.10),(.80,.40,.20),.0022,60,W=800 if pv else 1600,H=450 if pv else 900,ss=1 if pv else 4,expo=1.0)
