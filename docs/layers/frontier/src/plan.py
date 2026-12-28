import math
from PIL import Image, ImageDraw, ImageFont
P=[('Arrival: the stage stop',0,172,8,64,'main'),('The Station: arena, signals',0,0,34,66,'origin'),
('General store: shop',-18,122,7,64,'main'),('Cantina: food',18,130,6,64,'main'),('Few-Shot: the gallery',42,88,22,64,'branch'),('Door: Last Call',-24,86,10,64,'door'),
('Wanted board: reroll',-14,60,5,64,'main'),('The Lint Trap: locals',20,52,6,64,'main'),
('The Derby: the ranch',138,62,58,64,'branch'),('Combat shrine: the corral',-112,124,14,64,'main'),('Boot Hill: mountain shrine',-152,-22,7,96,'main'),
('Door: Short Fuse',-122,-112,10,70,'door'),('Water stop: board the train',92,-124,8,66,'st'),('Door (shut)',152,-152,10,72,'shut'),('Tall spot (kept free)',-62,-72,24,66,'shut'),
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
# canyon
pts=[(X(x),Y(-160+14*math.sin(x/40))) for x in range(-210,211,6)];d.line(pts,fill=(120,60,44),width=40)
# dry riverbed
pts=[(X(-210+i*4),Y(150-0.55*i*4+18*math.sin(i/9))) for i in range(0,70)];d.line(pts,fill=(226,170,120),width=14)
# buttes
for x,z,r in((-150,-22,34),(-122,-130,30),(160,-60,26),(-176,150,22),(60,-80,16),(182,170,20)):
    d.ellipse((X(x-r),Y(z-r),X(x+r),Y(z+r)),fill=(168,84,56),outline=(140,66,44),width=4);d.ellipse((X(x-r*.7),Y(z-r*.7),X(x+r*.7),Y(z+r*.7)),fill=(188,100,66))
# main street
d.line((X(0),Y(166),X(0),Y(34)),fill=(226,180,130),width=26)
# rail loop
def rr(R,cx=0,cz=-10,k=.82):
    o=[]
    for a in range(0,361,3):
        t=math.radians(a);c,s_=math.cos(t),math.sin(t)
        o.append((X(cx+R*abs(c)**k*(1 if c>0 else -1)),Y(cz+R*abs(s_)**k*(1 if s_>0 else -1))))
    return o
loop=rr(186);d.line(loop,fill=(60,50,50),width=9);d.line(loop,fill=(190,180,170),width=2)
d.line((X(0),Y(34),X(0),Y(60)),fill=(60,50,50),width=0)
d.line([(X(-186),Y(-10)),(X(-60),Y(-4)),(X(-34),Y(0))],fill=(60,50,50),width=6);d.line([(X(34),Y(0)),(X(80),Y(-6)),(X(186),Y(-10))],fill=(60,50,50),width=6)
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
for t,x,z in(('MAIN STREET',-98,150),('THE CANYON',-40,-200),('THE RANCH',150,112),('BADLANDS',-200,-70),('THE FLATS',70,168)):
    d.text((X(x),Y(z)),t,font=fr,fill=(70,30,20))
d.text((40,24),'The Frontier: the plan',font=fb,fill=(40,16,10));d.text((40,66),'x is east, z is south. 420 blocks across. You arrive in the south, by stagecoach, and look north up Main Street.',font=f,fill=(70,36,28))
y=H-170;x0=40
for k,t in(('main','main area'),('branch','branch on the map'),('door','branch behind a door'),('shut','kept for later'),('st','where the train slows: the door to The Heist is on it')):
    d.ellipse((x0,y,x0+20,y+20),fill=col[k],outline=(40,30,30));d.text((x0+30,y-1),t,font=f,fill=(30,16,12));y+=26
d.line((760,H-160,810,H-160),fill=(60,50,50),width=9);d.text((820,H-171),'the railway: the train goes round in four minutes and never stops',font=f,fill=(30,16,12))
d.line((760,H-130,810,H-130),fill=(226,170,120),width=14);d.text((820,H-141),'the dry riverbed: it floods with the second wool',font=f,fill=(30,16,12))
d.ellipse((770,H-112,800,H-88),fill=(188,100,66),outline=(140,66,44),width=3);d.text((820,H-111),'a butte',font=f,fill=(30,16,12))
im.save('out/plan_frontier.png')
