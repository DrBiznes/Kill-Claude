import math
from PIL import Image, ImageDraw, ImageFont
P=[('Arrival: the stage stop',0,172,8,64,'main'),('The Station: arena, signals',0,0,34,66,'origin'),
('General store: shop',-18,122,7,64,'main'),('Cantina: food',18,130,6,64,'main'),('Few-Shot: the gallery',42,88,22,64,'branch'),('Door: Last Call',-24,86,10,64,'door'),
('Wanted board: reroll',-14,60,5,64,'main'),('The Lint Trap: locals',20,52,6,64,'main'),
('The Derby: the ranch',138,62,58,64,'branch'),('Combat shrine: the corral',-112,124,14,64,'main'),('Boot Hill: mountain shrine',-152,-22,7,96,'main'),
('Door: Short Fuse',-122,-112,10,70,'door'),('Door: The Heist, the baggage car',-96,-4,6,66,'door'),('Door (shut), end of the Squeeze',52,-198,10,66,'shut'),('Tall spot (kept free)',-62,-72,24,66,'shut'),
('The gang\'s camp',-72,40,8,64,'main')]
bad=0
for i,a in enumerate(P):
    for b in P[i+1:]:
        d=math.hypot(a[1]-b[1],a[2]-b[2])
        if d<a[3]+b[3]+4:print('OVERLAP',a[0],b[0],round(d));bad=1
print('overlaps' if bad else 'no overlaps, 4 blocks to spare everywhere')
S=3.4;W,H=1700,1800;ox,oy=W//2,800
im=Image.new('RGB',(W,H),(196,104,62));d=ImageDraw.Draw(im)
F=lambda n:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',n)
f=F(19);fs=F(15);fb=F(32);fr=F(24)
X=lambda x:ox+x*S;Y=lambda z:oy+z*S
d.rectangle((X(-210),Y(-210),X(210),Y(210)),fill=(212,128,78))
import random
random.seed(4)
RIM=(150,78,56);RIMT=(232,214,188)
def face(x):return -118+10*math.sin(x/31)+5*math.sin(x/11+1)
rim=[(X(-210),Y(-210))]+[(X(x),Y(face(x))) for x in range(-210,211,4)]+[(X(210),Y(-210))]
d.polygon(rim,fill=RIM);rim2=[(X(-210),Y(-210))]+[(X(x),Y(face(x)-14)) for x in range(-210,211,4)]+[(X(210),Y(-210))];d.polygon(rim2,fill=RIMT)
# the Long Hall and the Squeeze
FL=(212,128,78)
def hc(z):return 14-0.55*(z+118)+9*math.sin((z+118)/30)
for z in range(-212,-104,2):
    hw=max(2.5,30+(z+112)*.42) if z>-176 else 2.5
    d.ellipse((X(hc(z)-hw),Y(z)-4,X(hc(z)+hw),Y(z)+4),fill=FL)
# riverbed out of the hall
rv=[(hc(-176),-176),(hc(-140),-140),(22,-112),(52,-50),(66,10),(71,60),(72,100),(60,150),(40,212)]
d.line([(X(x),Y(z)) for x,z in rv],fill=(232,190,150),width=16,joint='curve')
# railway: tunnel in the Rim, trestle over the hall, out of the west face, through the Eye, to the station
tr=[(210,-146),(hc(-146)+40,-146),(hc(-146)-40,-146),(-150,-146),(-176,-128),(-182,-70),(-170,-20),(-140,-4),(-34,0)]
for i in range(len(tr)-1):
    p,q=tr[i],tr[i+1];ins=(p[1]<-124 and q[1]<-124) and not (i==1)
    if ins:
        n=int(math.hypot(q[0]-p[0],q[1]-p[1])/8)+1
        for k in range(0,n,2):
            a_=(p[0]+(q[0]-p[0])*k/n,p[1]+(q[1]-p[1])*k/n);b_=(p[0]+(q[0]-p[0])*(k+1)/n,p[1]+(q[1]-p[1])*(k+1)/n)
            d.line((X(a_[0]),Y(a_[1]),X(b_[0]),Y(b_[1])),fill=(90,60,50),width=5)
    else:d.line((X(p[0]),Y(p[1]),X(q[0]),Y(q[1])),fill=(60,50,50),width=8)
# the standing train
for k in range(12):
    x1=-40-k*11.5;c=(40,36,36) if k==0 else ((150,60,50),(120,84,56),(190,150,70))[k%3]
    d.rectangle((X(x1-10),Y(-2-(x1+40)*0.03)-7,X(x1),Y(-2-(x1+40)*0.03)+7),fill=c,outline=(30,20,20))
# fins and arches
FIN=(170,70,50)
def finp(ax,az,bx,bz,wd=7,gap=None):
    d.line((X(ax),Y(az),X(bx),Y(bz)),fill=FIN,width=int(wd*S))
    if gap:
        g0,g1=gap;d.line((X(ax+(bx-ax)*g0),Y(az+(bz-az)*g0),X(ax+(bx-ax)*g1),Y(az+(bz-az)*g1)),fill=(236,160,110),width=int(wd*S)-6)
finp(-112,-44,-112,34,7,(.25,.75))            # the Eye
finp(-166,-60,-146,8,8)                        # Boot Hill's fin
finp(-190,60,-140,84,6,(.4,.6));finp(-186,100,-132,108,6,(.3,.5));finp(-92,20,-56,24,6,(.25,.75));finp(-90,60,-58,57,6,(.3,.7))
for a_ in((86,140,130,150,(.3,.6)),(100,166,160,172,(.5,.75)),(140,142,196,150,(.2,.45)),(120,190,180,194,(.4,.6)),(-60,168,-110,176,(.4,.6))):finp(*a_[:4],6,a_[4])
for x,z in((176,-70),(190,-52),(168,-44),(196,-84),(-196,150),(-184,170)):d.ellipse((X(x-4),Y(z-4),X(x+4),Y(z+4)),fill=FIN)
d.ellipse((X(106),Y(124),X(116),Y(134)),fill=FIN,outline=(250,236,196),width=3)   # the Hat
# the Landing: a fin into the hall
finp(hc(-150)-34,-150,hc(-150)-8,-158,5)
# main street
d.line((X(0),Y(166),X(0),Y(34)),fill=(226,180,130),width=26)
# ranch track
d.ellipse((X(138-52),Y(62-34),X(138+52),Y(62+34)),outline=(246,236,210),width=12);d.ellipse((X(138-52),Y(62-34),X(138+52),Y(62+34)),outline=(120,80,50),width=2)
col={'origin':(120,112,110),'main':(250,236,196),'branch':(240,190,80),'door':(180,140,220),'shut':(130,110,120),'st':(90,160,200)}
for n,x,z,r,fl,k in P:
    if n.startswith('The Derby'):d.ellipse((X(x-r),Y(z-r),X(x+r),Y(z+r)),outline=col[k],width=5)
    else:d.ellipse((X(x-r),Y(z-r),X(x+r),Y(z+r)),fill=col[k],outline=(40,30,30),width=2)
    t=n;tw=d.textlength(t,font=f);ty=Y(z+r)+3 if k!='origin' else Y(z)-12
    if n.startswith('The Derby'):ty=Y(z)-12
    side={'General store: shop':-1,'Door: Last Call':-1,'Wanted board: reroll':-1,'Cantina: food':1,'The Lint Trap: locals':1}.get(n,0)
    tx=X(x)-tw/2
    if side==-1:tx=X(x-r)-tw-6;ty=Y(z)-12
    if side==1:tx=X(x+r)+6;ty=Y(z)-12
    for dx,dy in((-1,-1),(1,1),(-1,1),(1,-1)):d.text((tx+dx,ty+dy),t,font=f,fill=(255,250,240))
    d.text((tx,ty),t,font=f,fill=(30,16,12))
    t2=f'({x}, {z})  floor {fl}';d.text((tx,ty+22),t2,font=fs,fill=(70,36,28))
for t,x,z in(('THE RIM',130,-180),('THE LONG HALL',34,-128),('THE SQUEEZE',76,-176),('THE EYE',-106,-58),('THE WINDOWS',150,196),('THE HAT',120,120),('THE LANDING',-64,-170),('THE SPIRES',150,-36)):
    d.text((X(x),Y(z)),t,font=fr,fill=(70,30,20))
d.text((40,24),'The Frontier: the plan',font=fb,fill=(40,16,10));d.text((40,66),'x is east, z is south. 420 blocks across. You arrive in the south, by stagecoach, and look north up Main Street.',font=f,fill=(70,36,28))
y=H-170;x0=40
for k,t in(('main','main area'),('branch','branch on the map'),('door','branch behind a door'),('shut','kept for later')):
    d.ellipse((x0,y,x0+20,y+20),fill=col[k],outline=(40,30,30));d.text((x0+30,y-1),t,font=f,fill=(30,16,12));y+=26
d.line((760,H-160,810,H-160),fill=(60,50,50),width=9);d.text((820,H-171),'the railway: the train stands on it and never moves. Dashed where it is inside the Rim',font=f,fill=(30,16,12))
d.line((760,H-130,810,H-130),fill=(226,170,120),width=14);d.text((820,H-141),'the dry riverbed: a flash flood comes down it with the second wool',font=f,fill=(30,16,12))
d.line((760,H-100,810,H-100),fill=FIN,width=20);d.line((776,H-100,794,H-100),fill=(236,160,110),width=14);d.text((820,H-111),'a fin of rock, with an arch through it',font=f,fill=(30,16,12))
im.save('out/plan_frontier.png')
