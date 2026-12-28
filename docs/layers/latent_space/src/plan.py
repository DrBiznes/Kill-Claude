import math
from PIL import Image, ImageDraw, ImageFont
P=[('The Origin: arena, monument, the dial',0,0,34,96,'origin'),('Landing',0,120,14,88,'main'),('Shop',-58,70,16,92,'main'),('The Picnic: food',46,78,10,90,'main'),
('Combat shrine',84,30,16,100,'main'),('Small World (wide spot)',110,-40,30,104,'branch'),('Escape Velocity (tall spot)',-104,-36,24,98,'branch'),
('Door west: Slingshot',-112,44,12,80,'door'),('Door north: Zero-Shot',10,-112,12,112,'door'),('Door east (shut)',118,62,10,84,'shut'),('Door high (shut)',-40,-104,10,124,'shut'),
('Mountain shrine',52,-84,7,118,'main'),('Reroll shrine',-30,44,5,94,'main'),('Someday: the locals',30,50,7,94,'main'),('The cube',-22,96,8,86,'grok'),('The unlit world',0,-168,28,96,'dark')]
bad=0
for i,a in enumerate(P):
    for b in P[i+1:]:
        d=math.hypot(a[1]-b[1],a[2]-b[2])
        if d<a[3]+b[3]+4:print('OVERLAP',a[0],b[0],d);bad=1
print('overlaps' if bad else 'no overlaps, 4 blocks to spare everywhere')
S=4;W,H=1500,1740;ox,oy=W//2,H//2+60
im=Image.new('RGB',(W,H),(24,16,44));d=ImageDraw.Draw(im)
def F(n):
    for p in('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',):
        try:return ImageFont.truetype(p,n)
        except: pass
    return ImageFont.load_default()
f=F(19);fs=F(15);fb=F(30)
X=lambda x:ox+x*S;Y=lambda z:oy+z*S
col={'origin':(120,84,150),'main':(222,214,160),'branch':(240,170,90),'door':(180,140,220),'shut':(110,100,130),'grok':(130,130,134),'dark':(40,30,60)}
# arms
for n,x,z,r,fl,k in P:
    if k in('origin','dark','grok') or n.startswith(('Door east','Reroll','Someday')):continue
    a=math.atan2(z,x);d.line((X(math.cos(a)*34),Y(math.sin(a)*34),X(x-math.cos(a)*r),Y(z-math.sin(a)*r)),fill=(150,110,170),width=9)
d.line((X(84+14),Y(30+8),X(118-8),Y(62-6)),fill=(150,110,170),width=6)
for t in((-58,70,16),(46,78,10)):
    a=math.atan2(t[1]-120,t[0]);d.line((X(math.cos(a)*14),Y(120+math.sin(a)*14),X(t[0]-math.cos(a)*t[2]),Y(t[1]-math.sin(a)*t[2])),fill=(150,110,170),width=6)
# hoops: glider lines
for a,b_ in(((0,120),(84,30)),((84,30),(110,-40)),((110,-40),(10,-112)),((10,-112),(-104,-36)),((-104,-36),(-112,44)),((-112,44),(0,120))):
    n=int(math.hypot(b_[0]-a[0],b_[1]-a[1])/9)
    for i in range(1,n):
        t=i/n;x=a[0]+(b_[0]-a[0])*t;z=a[1]+(b_[1]-a[1])*t
        if i%3==0:d.ellipse((X(x)-7,Y(z)-7,X(x)+7,Y(z)+7),outline=(235,190,60),width=3)
        else:d.ellipse((X(x)-2,Y(z)-2,X(x)+2,Y(z)+2),fill=(235,190,60))
# chest moons
import random;random.seed(4)
for (x,z) in((-20,74),(22,100),(66,56),(96,-2),(70,-62),(34,-58),(-22,-62),(-66,-70),(-70,-8),(-78,30),(-88,84),(66,104)):
    d.ellipse((X(x)-12,Y(z)-12,X(x)+12,Y(z)+12),fill=(190,184,140));d.rectangle((X(x)-4,Y(z)-4,X(x)+4,Y(z)+4),fill=(150,96,40))
for n,x,z,r,fl,k in P:
    d.ellipse((X(x-r),Y(z-r),X(x+r),Y(z+r)),fill=col[k],outline=(235,190,60) if k!='dark' else (120,90,170),width=3)
    if k=='origin':
        d.ellipse((X(-26),Y(-26),X(26),Y(26)),fill=(40,30,56));
        for q in(3,6,9):d.ellipse((X(-q),Y(-q),X(q),Y(q)),outline=(235,190,60),width=2)
    t=n;tw=d.textlength(t,font=f);ty=Y(z+r)+4 if k!='origin' else Y(z)+48
    d.text((X(x)-tw/2,ty),t,font=f,fill=(245,240,230));t2=f'({x}, {z})  floor {fl}';tw=d.textlength(t2,font=fs);d.text((X(x)-tw/2,ty+22),t2,font=fs,fill=(190,180,205))
# the line of the alignment
for z in range(-140,-34,6):d.line((X(0),Y(z),X(0),Y(z+3)),fill=(170,200,255),width=3)
d.text((40,30),'Latent Space: the plan',font=fb,fill=(245,240,230))
d.text((40,72),'x is east, z is south. 4 pixels a block. You arrive in the south and look north.',font=f,fill=(190,180,205))
y=H-150
for k,t in(('main','main area'),('branch','branch on the map'),('door','branch behind a door'),('shut','door, shut for now'),('grok','Grok was here'),('dark','only by the Alignment')):
    d.ellipse((40,y,60,y+20),fill=col[k],outline=(235,190,60));d.text((70,y-1),t,font=f,fill=(245,240,230));y+=24 if k!='door' else 24
x0=420;d.line((x0,H-140,x0+50,H-140),fill=(150,110,170),width=9);d.text((x0+60,H-151),'an arm of the orrery: the way on foot',font=f,fill=(245,240,230))
d.ellipse((x0+18,H-116,x0+32,H-102),outline=(235,190,60),width=3);d.text((x0+60,H-120),'hoops: the way with wings',font=f,fill=(245,240,230))
d.ellipse((x0+13,H-88,x0+37,H-64),fill=(190,184,140));d.rectangle((x0+21,H-80,x0+29,H-72),fill=(150,96,40));d.text((x0+60,H-88),'a chest moon: twelve marked, a run uses about four',font=f,fill=(245,240,230))
d.line((x0,H-45,x0+50,H-45),fill=(170,200,255),width=3);d.text((x0+60,H-56),'where the planets line up',font=f,fill=(245,240,230))
im.save('out/plan.png')
