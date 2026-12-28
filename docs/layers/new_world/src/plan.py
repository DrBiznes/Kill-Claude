import math
from PIL import Image, ImageDraw, ImageFont
P=[('Arrival',0,250,10,66,'main'),('The first night',14,214,6,66,'main'),('The Keep: arena, banners',0,0,34,86,'origin'),
('Shop',96,168,9,64,'main'),('Food',112,190,7,64,'main'),('The Settlers',78,150,6,64,'main'),('Reroll shrine',-40,120,5,66,'main'),
('Combat shrine',-130,190,14,68,'main'),('Mountain shrine',176,-156,7,160,'main'),
('Daylight Cycle (wide spot)',70,70,30,66,'branch'),('Height Limit (tall spot)',130,-110,24,120,'branch'),('Mob Farm',-200,130,24,66,'branch'),
('Door: Cave Update',-120,-10,10,28,'door'),('Door: Render Distance',262,20,10,64,'door'),('Door (shut)',-190,-190,10,64,'shut'),('Door (shut)',0,-240,10,70,'shut'),
('Station: Meadow',-30,220,6,66,'st'),('Station: Lakeside',150,180,6,64,'st'),('Station: the Nest',190,-120,6,150,'st'),('Station: Renovation',-160,-120,6,64,'st'),('Station: Rift bridge',-90,40,6,66,'st'),
('Camp',-60,60,10,66,'camp'),('Camp',40,-70,10,70,'camp'),('Camp',210,60,10,64,'camp'),('Camp',-220,-40,10,66,'camp'),('Camp',90,-220,10,72,'camp'),('Camp',-80,-200,10,64,'camp')]
bad=0
for i,a in enumerate(P):
    for b in P[i+1:]:
        d=math.hypot(a[1]-b[1],a[2]-b[2])
        if d<a[3]+b[3]+4:print('OVERLAP',a[0],b[0],round(d));bad=1
print('overlaps' if bad else 'no overlaps, 4 blocks to spare everywhere')
S=2.6;W,H=1700,1860;ox,oy=W//2,860
im=Image.new('RGB',(W,H),(214,226,240));d=ImageDraw.Draw(im)
F=lambda n:ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',n)
f=F(19);fs=F(15);fb=F(32);fr=F(26)
X=lambda x:ox+x*S;Y=lambda z:oy+z*S
# land
d.rectangle((X(-280),Y(-280),X(280),Y(280)),fill=(126,178,96),outline=(110,110,116),width=10)
# missing chunks along the edge
for (cx_,cz_) in((-280,-120),(-280,88),(-56,264),(120,264),(264,-200),(264,136),(-152,-280),(56,-280)):
    d.rectangle((X(cx_),Y(cz_),X(cx_+16),Y(cz_+16)),fill=(214,226,240))
# regions
d.polygon([(X(-280),Y(-280)),(X(-100),Y(-280)),(X(-100),Y(-100)),(X(-280),Y(-100))],fill=(150,150,156))
for gx in range(-280,-100,24):d.line((X(gx),Y(-280),X(gx),Y(-100)),fill=(120,120,128),width=2);d.line((X(-280),Y(gx),X(-100),Y(gx)),fill=(120,120,128),width=2)
d.ellipse((X(176-95),Y(-156-95),X(176+95),Y(-156+95)),fill=(92,132,96));d.ellipse((X(176-44),Y(-156-44),X(176+44),Y(-156+44)),fill=(238,242,246))
d.ellipse((X(160-46),Y(130-36),X(160+46),Y(130+36)),fill=(86,138,224))
pts=[(X(120+14*math.sin(z/30)),Y(z)) for z in range(-70,110,6)];d.line(pts,fill=(86,138,224),width=10)
pts=[(X(-120+16*math.sin(z/34)),Y(z)) for z in range(-84,64,4)];d.line(pts,fill=(70,62,58),width=26);d.line(pts,fill=(226,120,40),width=5)
d.ellipse((X(-150-80),Y(170-70),X(-150+80),Y(170+70)),fill=(170,204,128))
# road
d.line([(X(0),Y(240)),(X(6),Y(150)),(X(-4),Y(60)),(X(0),Y(34))],fill=(196,170,120),width=8)
d.line([(X(6),Y(150)),(X(78),Y(160))],fill=(196,170,120),width=6)
# dragon loop
L=[(-30,220),(150,180),(210,40),(190,-120),(60,-170),(-160,-120),(-150,-20),(-90,40),(-60,150)]
def cr(P_,n=24):
    o=[]
    for i in range(len(P_)):
        p0,p1,p2,p3=P_[i-1],P_[i],P_[(i+1)%len(P_)],P_[(i+2)%len(P_)]
        for k in range(n):
            t=k/n;o.append(tuple(.5*((2*p1[j])+(-p0[j]+p2[j])*t+(2*p0[j]-5*p1[j]+4*p2[j]-p3[j])*t*t+(-p0[j]+3*p1[j]-3*p2[j]+p3[j])*t**3) for j in(0,1)))
    return o
c=cr(L);d.line([(X(a),Y(b)) for a,b in c+[c[0]]],fill=(232,120,30),width=7)
for a,b in c[::6]:d.ellipse((X(a)-4,Y(b)-4,X(a)+4,Y(b)+4),fill=(200,60,40))
col={'origin':(150,150,150),'main':(250,240,200),'branch':(240,170,90),'door':(180,140,220),'shut':(120,112,140),'st':(232,120,30),'camp':(190,70,60)}
for n,x,z,r,fl,k in P:
    d.ellipse((X(x-r),Y(z-r),X(x+r),Y(z+r)),fill=col[k],outline=(40,40,40),width=2)
    if k=='camp':continue
    t=n;tw=d.textlength(t,font=f);ty=Y(z+r)+3 if k!='origin' else Y(z)-12
    for dx,dy in((-1,-1),(1,1),(-1,1),(1,-1)):d.text((X(x)-tw/2+dx,ty+dy),t,font=f,fill=(255,255,255))
    d.text((X(x)-tw/2,ty),t,font=f,fill=(20,20,30));t2=f'({x}, {z})  floor {fl}';tw=d.textlength(t2,font=fs);d.text((X(x)-tw/2,ty+22),t2,font=fs,fill=(60,60,80))
for t,x,z in(('SPAWN MEADOW',-110,258),('LAKESIDE',170,222),('BIRCHWOOD',-215,215),('THE RIFT',-178,-62),('THE PEAK',196,-232),('THE RENOVATION',-264,-262),('THE EDGE',226,-272)):
    d.text((X(x),Y(z)),t,font=fr,fill=(30,40,30))
d.text((40,24),'New World: the plan',font=fb,fill=(20,20,30));d.text((40,66),'x is east, z is south. 560 blocks across, about twice any other map. You arrive in the south and look north.',font=f,fill=(60,60,80))
y=H-190;x0=40
for k,t in(('main','main area'),('branch','branch on the map'),('door','branch behind a door'),('shut','door, shut for now'),('st',"a station of the dragon, and its loop"),('camp','a camp: six marked, a run uses three')):
    d.ellipse((x0,y,x0+20,y+20),fill=col[k],outline=(40,40,40));d.text((x0+30,y-1),t,font=f,fill=(20,20,30));y+=26
d.line((700,H-180,750,H-180),fill=(86,138,224),width=10);d.text((760,H-191),'the river: by boat from the Peak to the lake',font=f,fill=(20,20,30))
d.line((700,H-150,750,H-150),fill=(70,62,58),width=18);d.line((700,H-150,750,H-150),fill=(226,120,40),width=4);d.text((760,H-161),'the Rift: 40 deep, with rails',font=f,fill=(20,20,30))
d.rectangle((715,H-128,735,H-108),fill=(214,226,240),outline=(110,110,116));d.text((760,H-129),'a chunk that never loaded',font=f,fill=(20,20,30))
im.save('out/plan_new_world.png')
