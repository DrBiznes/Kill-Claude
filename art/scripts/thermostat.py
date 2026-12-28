"""The Thermostat, Cold Storage's first final boss (docs/BOSSES.md 40 and 41).

    python3 art/scripts/thermostat.py      needs Pillow

The bone `needle` is turned about Z by code, 0 is straight up. No animation here may name it.
"""
from mecha_kit import *

tones('enamel','EFE4CA','FBF5E4','C9BB9A','F5ECD6','C9BB9A')
tones('gilt','C8923C','E9BD6A','946524','D9A64E','946524')
tones('ski','D9BE85','EFDBAF','AE9159','E4CC98','AE9159')
tones('mitt','C8503A','E27A60','93372A','D66450','93372A')
tones('knit','C8503A','E27A60','93372A','D66450','93372A')
tones('needle','F2C230','FFE68A','B9861C','FAD35A','B9861C')
tones('keeper','C4632F','DA8149','8F3F18','D0743C','8F3F18')
tones('sand','E6CD96','F4E2B8','BFA268','EED9A6','BFA268')
tones('dark','4A2E20','5E3C2A','33201A','5E3C2A','33201A')
COOL,COOL_L,COOL_D=h('8FC7E8'),h('B9E0F4'),h('6CA6CB')
WARM,WARM_L,WARM_D=h('DC5A40'),h('EE8366'),h('B24430')
MID=48                                   # the needle's hub, and the middle of the dial
STEPS=[(math.cos(math.radians(a)),math.sin(math.radians(a))) for a in(12,25,37,45,53,65,78)]
def wheel(r,z,d,mat,paint=None):
    """A disc on its edge: only what one sees from the side. Its front and back are pictures of the same outline (see dial)."""
    return [Cube((-round(r*a),MID-round(r*b),z),(2*round(r*a),2*round(r*b),d),mat,paint,['east','west','up','down']) for a,b in STEPS]
def inside(r,x,y): return any(abs(x)<round(r*a) and abs(y)<round(r*b) for a,b in STEPS)
def dial(r,f):
    """A flat round picture. f(x, y) gives the colour; +x is its own right, which is on the left for whoever looks at it."""
    def g(im):
        im.paste(CLEAR,(0,0,*im.size))
        for i in range(2*r):
            for j in range(2*r):
                x,y=r-i-.5,r-j-.5
                if inside(r,x,y): im.putpixel((i,j),f(x,y))
    return g
FLAKE=["....#....","..#.#.#..","...###...",".#..#..#.","#########",".#..#..#.","...###...","..#.#.#..","....#...."]
SUN=["....#....",".#.....#.","...###...","..#####..","#.#####.#","..#####..","...###...",".#.....#.","....#...."]
def scale_(x,y):
    q=math.hypot(x,y); a=math.degrees(math.atan2(x,y)); cool=x>0
    b,l,d=(COOL,COOL_L,COOL_D) if cool else (WARM,WARM_L,WARM_D)
    if q>34.2: return MAT['enamel'][0]
    near=min((abs((a-k+180)%360-180)*math.pi/180*q,k) for k in range(-165,181,15))
    if abs(a)<150 and 27.5<q<33 and near[0]<(1.3 if near[1]%45==0 else .7) and (q>30 or near[1]%45==0): return MAT['enamel'][1]
    for m,cx in((FLAKE,16),(SUN,-16)):
        i,j=int(math.floor(cx+4.5-x)),int(math.floor(13+4.5-y))
        if 0<=i<9 and 0<=j<9 and m[j][i]=='#': return MAT['enamel'][1] if cx>0 else h('FFD66B')
    if abs(x)<1: return MAT['enamel'][2]
    if 26<q<27: return d
    return l if noise(int(x+50)//2,int(y+50)//2,5)<9 else b
def back_(x,y):
    q=math.hypot(x,y); return MAT['enamel'][2] if 30<q<31.4 or (int(x+60)%12==0 and q<30) else MAT['enamel'][0]
def brim(x,y): q=math.hypot(x,y); return MAT['gilt'][1] if q>36.6 else MAT['gilt'][0]
# ---- The face: eyes over the window, mouth under it, 36 by 40 with a hole for the window ----------------------------------
EYES={'dot':["........","..####..",".##w###.",".##w###.",".######.",".######.",".######.","..####..","........"],
 'mad':["##......","####....",".#####..",".##w###.",".######.",".######.",".######.","..####..","........"],
 'squint':["........","........","........","#######.",".#######","..#####.","........","........","........"],
 'up':["..####..",".##ww##.",".##ww##.",".######.",".######.","..####..","........","........","........"],
 'big':[".tttttt.","tttttttt","ttt##ttt","tt####tt","tt####tt","ttt##ttt","tttttttt",".tttttt.","........"],
 'dizzy':["........","#.....#.",".#...#..","..#.#...","...#....","..#.#...",".#...#..","#.....#.","........"],
 'glad':["........","........","..####..",".##..##.","##....##","#......#","........","........","........"]}
MOUTH={'smile':["#............#",".#..........#.","..##......##..","....######....","..............","..............",],
 'flat':["..............","..##########..","..............","..............","..............",".............."],
 'grit':["..............",".############.",".#t#tt#tt#tt#.",".#t#tt#tt#tt#.",".############.",".............."],
 'blow':["....######....","...########...","...##rrrr##...","...##rrrr##...","...########...","....######...."],
 'shout':[".############.",".#tttttttttt#.",".#rrrrrrrrrr#.","..#rrrrrrrr#..","...########...",".............."],
 'wave':["..............","..##...##.....",".#..#.#..#..#.","#....#....##..","..............",".............."],
 'glad':["##############","#tttttttttttt#",".#rrrrrrrrrr#.","..##rrrrrr##..","....######....",".............."]}
def visage(e,m,cheeks=False):
    c=[['.']*36 for _ in range(40)]
    for j,r in enumerate(EYES[e]):
        for i,ch in enumerate(r): c[j][1+i]=ch; c[j][34-i]=ch
    for j,r in enumerate(MOUTH[m]):
        for i,ch in enumerate(r): c[34+j][11+i]=ch
    if cheeks:
        for x in(0,31):
            for j in range(10,14):
                for i in range(5): c[j][x+i]='c'
    return [''.join(r) for r in c]
MOODS={'face':visage('dot','smile'),'face_mad':visage('mad','grit'),'face_shout':visage('mad','shout'),'face_puff':visage('squint','flat',True),'face_blow':visage('squint','blow'),
 'face_up':visage('up','wave'),'face_dizzy':visage('dizzy','wave'),'face_glad':visage('glad','glad')}
def forever(im):
    W,H=im.size; im.paste(WHITE,(0,0,W,H)); x=(W-27)//2
    for y in(0,H-1): [im.putpixel((i,y),MAT['plate'][2]) for i in range(W)]
    for ch in 'FOREVER':
        for j,b in enumerate({'F':(7,4,6,4,4),'O':(7,5,5,5,7),'R':(6,5,6,5,5),'E':(7,4,6,4,7),'V':(5,5,5,5,2)}[ch]):
            for i in range(3):
                if b>>(2-i)&1: im.putpixel((x+i,2+j),h('9A3A2E'))
        x+=4
def knitted(im):
    W,H=im.size
    for x in range(W):
        for y in range(H):
            stripe=(x//5)%2 if W>=H else (y//4)%2
            im.putpixel((x,y),(MAT['enamel'] if stripe else MAT['knit'])[2 if (x+y%2)%3==0 else 0])

def stat():
    P=PLATE; wood_=lambda s: same(boards('ski',False,4,s)); X=lambda s,a,w: a if s>0 else -a-w
    def room(im):
        W,H=im.size; im.paste(h('3B2519'),(0,0,W,H)); im.paste(h('5A3A26'),(0,H-4,W,H)); im.paste(h('6E4A2C'),(2,3,6,8)); im.paste(h('C9A15A'),(3,4,5,7))
    def pane(im):
        W,H=im.size; im.paste(CLEAR,(0,0,W,H))
        for i in range(4): im.putpixel((W-4-i,2+i),h('EAF3F4')); im.putpixel((W-4-i,5+i),h('EAF3F4'))
    eyes=lambda im: [im.paste(S1,(x,3,x+2,6)) for x in(1,5)]
    apron=lambda im: im.paste(MAT['sand'][2],(1,3,5,4))
    def limb(n,s):
        return Bone(n,'body',(38*s,52,0),[Cube((X(s,34.5,8),47,-4),(8,8,8),'enamel'),Cube((X(s,36,6),36,-3),(6,12,6),'enamel'),Cube((X(s,35.4,7),33,-3.6),(7,4,7),'knit',same(knitted)),
            Cube((X(s,34.5,9),23,-4.5),(9,11,9),'mitt',grain('mitt',3,nails=False)),Cube((X(s,32.5,3),28,-5),(3,5,3),'mitt',grain('mitt',4,nails=False))])
    def ski(n,s):
        x=14*s; tip=lambda y,z,k,d:Cube((x-4,y,z),(8,k,d),'ski',wood_(2))
        return Bone(n,'root',(x,8,0),[Cube((x-3,5,-3),(6,12,6),'enamel'),Cube((x-3.5,2,-5),(7,5,10),'mitt',grain('mitt',7,nails=False)),Cube((x-4,0,-30),(8,2,54),'ski',wood_(1)),tip(1,-34,2,5),tip(2.4,-37,2,4),tip(4.2,-39,3,3),
            Cube((x-1,1.6,-29),(2,1,22),'mitt'),Cube((x-3.5,1.6,20),(7,1,2),'mitt')])
    def clamp(n,s,p): x=14*s; return Bone(n,p,(x,4,0),[Cube((x-7,-.2,-9),(14,9,5),'plate',PANEL),Cube((x-7,-.2,5),(14,9,5),'plate',PANEL),Cube((x-7,-.2,-4.5),(3,7,10),'plate',P),Cube((x+4,-.2,-4.5),(3,7,10),'plate',P),*[Cube((x+q,-.4,z),(3,11,3),'steel') for q in(-8,5) for z in(-10,8)]])
    ring=lambda r,k:octagon(-r,MID-r,10.5,2*r,2*r,2,k,'gilt')
    return [Bone('root',None,Z),ski('ski_left',-1),ski('ski_right',1),
     Bone('body','root',(0,10,0),wheel(38,-8,16,'gilt')+wheel(36,-10,20,'enamel')+[
        Cube((-38,MID-38,-8.04),(76,76,0),'gilt',{'north':dial(38,brim),'south':dial(38,brim)},['north']),Cube((-38,MID-38,8.04),(76,76,0),'gilt',{'south':dial(38,brim)},['south']),
        Cube((-36,MID-36,-10.06),(72,72,0),'enamel',{'north':dial(36,scale_)},['north']),Cube((-36,MID-36,10.06),(72,72,0),'enamel',{'south':dial(36,back_)},['south']),
        Cube((-8,25,-10.6),(16,16,0),'dark',{'north':room},['north'])]+octagon(-11,22,-16.5,22,22,6,3,'gilt')),
     Bone('needle','body',(0,MID,-13),[Cube((-3,MID,-13.2),(6,16,2),'needle'),*[Cube((-w/2,y,-13.6),(w,4,3),'needle') for w,y in((14,MID+15),(10,MID+19),(6,MID+23),(4,MID+27),(2,MID+31))],
        Cube((-5,MID-3,-14.4),(10,6,5),'needle'),Cube((-3,MID-5,-14.2),(6,10,4),'needle'),Cube((-3,MID-3,-17),(6,6,3),'mitt'),Cube((-2,MID-2,-18),(4,4,2),'mitt')]),
     Bone('door','body',(-11,33,-16.5),octagon(-10,23,-18.5,20,20,2,2,'gilt')+[Cube((-8,25,-17.5),(16,16,0),'white',{'north':pane,'south':pane},['north','south'])]),
     Bone('keeper','body',(0,25,-13),[Cube((-3.5,27,-15.5),(7,9,4),'keeper',{'north':eyes}),Cube((-2.5,36,-14.5),(5,2,3),'keeper'),Cube((-4.5,28,-15),(9,5,3),'keeper'),Cube((-3,27,-16.1),(6,4,1),'sand',{'north':apron}),
        Cube((-3,25,-15.3),(3,2,3),'keeper'),Cube((0,25,-15.3),(3,2,3),'keeper')]),
     Bone('keeper_arm_left','keeper',(-4.4,32.5,-13.5),[Cube((-5.9,28,-14.5),(2,5,2),'keeper')]),Bone('keeper_arm_right','keeper',(4.4,32.5,-13.5),[Cube((3.9,28,-14.5),(2,5,2),'keeper')]),
     *faces('body',(0,34,-10),(-18,14,-10.15),MOODS),
     limb('arm_left',-1),limb('arm_right',1),
     Bone('coil','body',(0,MID,11),ring(19,3)+ring(12,2)+[Cube((-4,MID-4,10),(8,8,5),'gilt'),Cube((-1.5,MID+3,10.8),(3,7,2),'gilt'),Cube((9,MID-1.5,10.9),(8,3,2),'gilt'),Cube((-10,MID-2,14.5),(20,4,2),'mitt'),Cube((-12,MID-3.5,14.2),(6,7,3),'mitt'),Cube((6,MID-3.5,14.2),(6,7,3),'mitt')]),
     Bone('scarf','body',(0,12,0),[Cube((-21,8.5,-12.6),(42,6,25),'knit',same(knitted)),Cube((-16,6.8,-11),(32,3,22),'knit',same(knitted)),Cube((14,1.5,-14.2),(7,12,3),'knit',same(knitted)),Cube((13.4,9.6,-15.2),(9,6,4),'knit',same(knitted))]),
     clamp('box_1a',-1,'ski_left'),clamp('box_1b',1,'ski_right'),
     Bone('box_2','body',(0,33,-18),[Cube((x,22,-21.5),(2,22,2),'plate',P) for x in(-9,-4,1.5,7)]+[Cube((-12,41.5,-22.1),(24,3,3),'plate',P),Cube((-12,20.5,-22.1),(24,3,3),'plate',P),Cube((-3,28,-22.7),(7,9,1),'plate',{**P,'north':order}),
        *[Cube((x,y,-20.5),(3,4,11),'steel') for x in(-14,11) for y in(20,41)]]),
     Bone('box_3','body',(0,76,0),[Cube((-31,71,-19),(62,10,4),'plate',PANEL),Cube((-31,71,12),(62,10,4),'plate',PANEL),*[Cube((x,71,-15),(5,10,27),'plate',PANEL) for x in(-31,26)],Cube((-16,71.5,-20),(32,9,1),'plate',{**P,'north':forever}),
        Cube((-9,81,-19.4),(18,11,8),'plate',{**PANEL,'north':lambda im:lamp(im,10)}),Cube((-5,81,-12),(10,8,26),'plate',PANEL),*[Cube((x,69.5,z),(6,13,6),'steel') for x in(-32.5,26.5) for z in(-20.5,11)]])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

REST={'arm_left':((0,0,-8),),'arm_right':((0,0,8),)}
def skis(l=(Z,Z),r=(Z,Z)): return {'ski_left':l,'ski_right':r}
def both(rot=Z,pos=Z,sc=ON): return skis((rot,pos,sc),(rot,pos,sc))
def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def keeper(pos=Z,rot=Z,l=Z,r=Z): return {'keeper':(rot,pos),'keeper_arm_left':(l,),'keeper_arm_right':(r,)}
def scarf(z,x=0): return {'scarf':((x,0,z),)}
def ground(lean,bow=0,yaw=0,l=Z,r=Z):
    """The Keeper on the floor in front of it, whichever way the body leans."""
    a=math.radians(-lean); y,z=-10,-31; k=(y*math.cos(a)-z*math.sin(a)+10,y*math.sin(a)+z*math.cos(a))
    return keeper((0,round(k[0]-25,2),round(k[1]+13,2)),(-lean+bow,yaw,0),l,r)
WAVE=lambda a:(0,0,a)
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add; IO='easeInOutCubic'
    knock=lambda a:keeper(l=(80,0,0),r=(a,0,0))
    # It ticks: over, hold, back, hold.
    t=lambda s,k:up(body((2,0,3*s)),arms(4,10+3*s),scarf(-3*s),{'coil':((0,0,-20*s),)},knock(k))
    A('idle',2,'loop',[(0,t(-1,60)),(.1,t(1,80),Q),(.5,t(1,100)),(1,t(1,60)),(1.1,t(-1,80),Q),(1.5,t(-1,100)),(2,t(-1,60))])
    def skate(s,k=1,lean=-6): return up(body((lean,-4*s,6*s*k),(1.5*s*k,0,0)),skis(((0,0,0),(0,0,-11*s*k)),((0,0,0),(0,0,11*s*k))),arm('left',-26*s*k,16),arm('right',26*s*k,16),scarf(-5*s,-10))
    lift=lambda s,k=1,lean=-6: up(body((lean,0,0),(0,1.5,0)),skis(*[((8,0,0),(0,3,0)) if (s>0)==(i==0) else (Z,Z) for i in(0,1)]),arms(0,18),scarf(0,-14))
    A('move',1,'loop',[(0,skate(1)),(.25,lift(1),S),(.5,skate(-1),S),(.75,lift(-1),S),(1,skate(1),S)])
    # Up on its edge, round like a coin, and flat on its feet.
    coin=lambda yaw,y,z:up(root((0,yaw,z),(0,y,0)),both(sc=OFF),arms(0,-4),{'scarf':(None,None,OFF)})
    A('spawn',2,'once',[(0,coin(0,-96,0)),(.35,coin(360,-10,0),Q),(.75,coin(900,-8,9)),(1.15,coin(1260,-8,-12)),(1.4,coin(1440,-8,6),OUT),(1.45,coin(1440,-8,0)),(1.55,up(root((0,1440,0),(0,9,0)),body(Z,Z,(.95,1.06,.95)),both(sc=(1.1,1.1,1.1)),arms(0,60),{'scarf':(None,None,ON)}),Q),(1.7,up(root((0,1440,0)),body((-6,0,0),(0,-2,0),(1.08,.9,1.08)),arms(10,40)),IN),(2,up(root((0,1440,0)),body((2,0,0))),S)],[('face_dizzy',0),('face_mad',1.55)])
    back=up(body((15,0,0),(0,0,1),(1.06,1.02,1.12)),arms(-24,34)); blow=up(body((-17,0,0),(0,0,-3),(.98,.98,.94)),arms(-40,26),scarf(0,24))
    A('telegraph_front',1.3,'hold',[(0,body((2,0,0))),(.25,up(body((-5,0,0)),arms(14,12)),S),(1,back,OUT),(1.3,up(back,body((17,0,0),(0,0,1),(1.08,1.03,1.16))))],[('face',0),('face_puff',.3)])
    A('attack_front',.6,'once',[(0,up(back,body((17,0,0),(0,0,1),(1.08,1.03,1.16)))),(.1,blow,Q),(.2,up(blow,body((-16,0,1),(0,0,-3)))),(.3,up(blow,body((-17,0,-1),(0,0,-3)))),(.4,up(blow,body((-15,0,0),(0,0,-2)))),(.6,body((2,0,0)),S)],[('face_blow',0),('face',.5)])
    high=lambda s:up(body((9,0,1.6*s),(0,1,0)),arms(168,-14+3*s),scarf(2*s))
    A('telegraph_icicles',1.4,'hold',[(0,body((2,0,0))),(.35,high(0),OUT),*shaking(.4,1.3,(high(1),high(-1)),.1),(1.4,high(0))],[('face',0),('face_mad',.3)])
    down=up(body((-15,0,0),(0,-1,0),(1.05,.94,1.05)),arms(38,18),scarf(0,14))
    A('attack_icicles',.5,'once',[(0,high(0)),(.1,down,IN),(.25,up(down,body((-13,0,0))),S),(.5,body((2,0,0)),S)],[('face_shout',0),('face',.4)])
    glare=lambda s:up(body((-13,0,.9*s),(0,0,-2),(1.03,1.03,1.03)),arms(-30,40+2*s),scarf(s,10))
    A('telegraph_lamp',1.1,'hold',[(0,body((2,0,0))),(.7,up(body((16,0,0),(0,0,2)),arms(60,20,-20)),OUT),(.95,up(body((18,0,0),(0,0,2)),arms(64,20,-22))),(1.1,glare(1),IN)],[('face',0),('face_puff',.35)])
    A('attack_lamp',.5,'loop',shaking(0,.5,(glare(1),glare(-1)),.05)[:-1]+[(.5,glare(1))],[('face_shout',0)])
    tuck=lambda s=0,k=0:up(body((-24-k,0,s),(0,-4.5,3),(1.05,.88,1.05)),both((0,0,0)),arms(-62-2*k,6),scarf(s,40))
    A('telegraph_run',.8,'hold',[(0,body((2,0,0))),(.2,up(body((6,0,0),(0,1,0)),arms(40,20)),S),(.55,tuck(),OUT),(.8,tuck(0,2))],[('face',0),('face_mad',.2)])
    A('attack_run',.3,'loop',[(0,tuck(1.5,6)),(.1,tuck(-1.5,7)),(.2,tuck(1,6)),(.3,tuck(1.5,6))],[('face_shout',0)])
    # The needle creeps: it holds its own dial and looks up at it.
    hug=lambda z,x=6:up(body((x,0,z),(0,0,0)),arms(100,4,-16),scarf(-z),{'coil':((0,0,z*6),)})
    A('telegraph_turn',1,'loop',[(0,hug(-6)),(.25,hug(0,9),S),(.5,hug(6),S),(.75,hug(0,9),S),(1,hug(-6),S)],[('face_up',0)])
    slam=up(root(Z,(0,0,0)),body((-6,0,0),(0,-3,0),(1.16,.82,1.16)),arms(20,70),scarf(0,10))
    A('attack_turn',.6,'once',[(0,hug(-6)),(.1,up(root(Z,(0,13,0)),body((4,0,0),Z,(.94,1.1,.94)),both((-10,0,0)),arms(150,20)),Q),(.15,slam,IN),(.25,up(slam,body((-4,0,0),(0,-2,0),(1.1,.88,1.1)))),(.4,up(body((3,0,0),(0,1,0),(.98,1.04,.98)),arms(10,30)),Q),(.6,body((2,0,0)),S)],[('face_shout',0),('face',.45)])
    A('strain',1,'loop',shaking(0,1,(up(body((3,0,1.6)),arms(150,6)),up(body((3,0,-1.6)),arms(150,6))),.1),[('face_mad',0)])
    reel=lambda z,a:up(body((15,0,z),(0,0,2)),arms(a,40),scarf(-z),{'coil':((0,0,z*10),)},skis(((0,0,0),(0,max(0,z*.3),0)),((0,0,0),(0,max(0,-z*.3),0))),keeper((0,1,0),Z,(170,0,0),(170,0,0)))
    A('yanked',.5,'loop',[(0,reel(-9,130)),(.25,reel(9,150),S),(.5,reel(-9,130),S)],[('face_dizzy',0)])
    # On its back edge, skis in the air.
    lie=lambda z,k,w:up(root((68,0,z),(0,10,-22)),skis(((10*k,0,0),(-3,-3,-18)),((-10*k,0,0),(3,-3,-18))),arms(20,74),scarf(z,-8),keeper(Z,Z,Z,WAVE(w)))
    A('stunned',2,'loop',[(0,lie(-4,-1,130)),(.25,lie(-2,0,165),S),(.5,lie(0,1,130),S),(.75,lie(2,0,165),S),(1,lie(4,-1,130),S),(1.25,lie(2,0,165),S),(1.5,lie(0,1,130),S),(1.75,lie(-2,0,165),S),(2,lie(-4,-1,130),S)],[('face_dizzy',0)])
    q=lambda s,k:up(root((68,0,s*(2+5*k)),(0,10,-22)),skis(((10*s,0,0),(-3,-3,-18)),((-10*s,0,0),(3,-3,-18))),arms(20+60*k,74-20*k),body(Z,Z,(1+.04*k,1,1+.1*k)))
    A('break',1.5,'once',[(0,lie(-4,-1,130)),*[(round(.05*i,2),q((-1)**i,i/16)) for i in range(1,17)],(1.05,up(root((20,0,0),(0,16,-6)),body(Z,Z,(.94,1.08,.94)),arms(130,40)),Q),(1.2,up(root(),body((-10,0,0),(0,-2,0),(1.12,.86,1.12)),arms(20,60)),IN),(1.35,up(body((6,0,0),(0,1,0),(.98,1.03,.98)),arms(0,30)),S),(1.5,body((2,0,0)),S)],[('face_dizzy',0),('face_shout',.9),('face_mad',1.3)])
    M.out['hurt']=HURT
    # It opens the window itself, and bows while the Keeper climbs down.
    door=lambda a:{'door':((0,a,0),)}
    bow_=up(body((-12,0,0),(0,0,-1)),arm('left',62,14,-8),door(125)); K=keeper
    A('freed',5,'once',[(0,body((2,0,0))),(.3,up(body((-4,0,0),Z,(1.05,.95,1.05)),K(l=(80,0,0),r=(80,0,0))),S),(.6,up(body((-6,0,0)),arm('left',70,0,-34),K(l=(80,0,0),r=(80,0,0))),S),(1,up(body(),arm('left',60,30,10),door(125),K(l=(0,0,-40),r=(0,0,40))),S),(1.6,up(bow_,K((0,0,-3))),S),
        (2,up(bow_,K((0,3,-8),(-10,0,0),(0,0,-60),(0,0,60))),Q),(2.3,up(bow_,K((0,1,-12),Z,(0,0,-90),(0,0,90))),S),(2.75,up(bow_,ground(-12,l=(0,0,-140),r=(0,0,140))),IN),(2.85,up(bow_,ground(-12)),S),(3.4,up(bow_,arm('left',20,10),ground(-12,0,180)),S),
        *[(t,up(body((-14,0,0)),door(125),arm('left',150,20 if i%2 else -4),ground(-14,0,180,Z,WAVE(-150 if i%2 else -120))),S) for i,t in enumerate((3.7,3.9,4.1,4.3))],(4.6,up(body((-6,0,0)),door(125),ground(-6,0,180)),S),(4.85,up(body((2,0,0)),door(125),ground(2)),S),(5,up(body((2,0,0)),door(125),ground(2)))],[('face',0),('face_dizzy',.1),('face',.7),('face_glad',3.3)])
    none={'keeper':(None,None,OFF)}
    sway=lambda z:up(body((2,0,z)),arms(24+abs(z)*3,16),scarf(-z),{'coil':((0,0,z*8),)},door(125),none,skis(((0,0,0),(0,max(0,z*.25),0)),((0,0,0),(0,max(0,-z*.25),0))))
    A('happy',4,'loop',[(0,sway(0)),(1,sway(7),S),(2,sway(0),S),(3,sway(-7),S),(4,sway(0),S)],[('face_glad',0)])
    # With a player at the window (FINALE 3).
    seat=up(door(125),none)
    def D(n,t,loop,keys,face='face_glad'): A(n,t,loop,[(k[0],up(k[1],seat),*k[2:]) for k in keys],[(face,0)])
    ds=lambda z=0,q=1:up(body((2,0,z),Z,(q,2-q,q)),arms(4,10+z),scarf(-z))
    D('drive_idle',2,'loop',[(0,ds()),(.5,ds(1.5,1.01),S),(1,ds(),S),(1.5,ds(-1.5,1.01),S),(2,ds(),S)])
    D('drive_walk',1,'loop',[(0,skate(1)),(.25,lift(1),S),(.5,skate(-1),S),(.75,lift(-1),S),(1,skate(1),S)])
    D('drive_punch',.5,'once',[(0,ds()),(.1,up(body((8,-28,0),(0,0,2)),arm('right',30,26),arm('left',40,16)),Q),(.15,up(body((-12,26,0),(0,-1,-4),(1.03,.97,1.03)),arm('right',94,4,-14),arm('left',-34,26),scarf(8)),IN),(.25,up(body((-10,22,0),(0,-1,-3)),arm('right',90,4,-12),arm('left',-28,24)),),(.5,ds(),S)])
    D('drive_jump',1,'once',[(0,ds()),(.15,up(body((-8,0,0),(0,-3,0),(1.1,.84,1.1)),arms(-46,14)),S),(.3,up(body((6,0,0),(0,3,0),(.95,1.08,.95)),both((12,0,0),(0,2,0)),arms(130,30),scarf(0,-20)),Q),(.65,up(body((0,0,0),(0,3,0)),both((-8,0,0),(0,2,0)),arms(100,50),scarf(0,-10))),
        (.75,up(body((-8,0,0),(0,-3,0),(1.12,.82,1.12)),arms(40,50),scarf(0,12)),IN),(1,ds(),S)])
    dt=lambda s,k=6:up(tuck(s,k),arms(-66,6))
    D('drive_charge',.4,'loop',[(0,dt(1.5)),(.1,dt(-1.5,7)),(.2,dt(1.5)),(.3,dt(-1.5,7)),(.4,dt(1.5))],'face_mad')
    A('death',.6,'hold',[(0,root()),(.1,root(sc=(1.08,)*3),Q),(.6,root(sc=OFF),IN)],[('face_dizzy',0)])
    assert not any('needle' in t for _,_,t in M.out.values()); return M.out
if __name__=='__main__': deliver_big('thermostat',stat(),moves(),[8,8,3],(1024,512),(h('FFD66B'),))
