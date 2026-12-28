"""The Rough Draft, Claude's first try at a Guardian (docs/FINALE.md 1c and 6). A player sits in its belly.

    python3 art/scripts/rough_draft.py      needs Pillow

16 pixels to a block, 80 high. Scaffolding, oak and string, one arm longer than the other, a smile in charcoal. The seat's bone is
`seat`, its pivot is where the driver sits down: (0, 33, -2).
"""
from mecha_kit import *

tones('oak','B08D57','CDAD74','84673B','BD9B64','84673B')
tones('log','6B5130','86693F','47351E','8F7248','47351E')
tones('bamboo','D8B45C','EFD384','A3823A','E2C26F','A3823A')
tones('rope','E6DFCF','FAF6EC','B9AF99','EFE9DB','B9AF99')
CH=h('2B2622'); CHL=h('5A5048')
def lash(im):
    W,H=im.size; m=MAT['rope']
    for y in range(H):
        for x in range(W): im.putpixel((x,y),m[2] if (x+y)%3==0 else m[0])
def pole(im):   # bamboo of a scaffolding: joints, and a pale side
    W,H=im.size; m=MAT['bamboo']
    for y in range(H):
        for x in range(W):
            n=y if H>=W else x; im.putpixel((x,y),m[2] if n%9==4 else m[1] if n%9==5 else m[0])
def bark(im):
    b,l,d,_,_=MAT['log']; W,H=im.size
    for y in range(H):
        for x in range(W): im.putpixel((x,y),(d if noise(x,y//5,3)<30 else l if noise(x,y//4,9)>84 else b))
def rings_(im):
    W,H=im.size; m=MAT['oak']; c=((W-1)/2,(H-1)/2)
    for y in range(H):
        for x in range(W): q=max(abs(x-c[0]),abs(y-c[1])); im.putpixel((x,y),MAT['log'][0] if q>min(W,H)/2-1 else m[2] if int(q)%2 else m[1])
OAK=same(boards('oak',True,4,2)); POLE=same(pole); LOGV={**same(bark),'up':rings_,'down':rings_}
SMILE_=["............................","............................",".....###............###.....",".....###............###.....",".....###............###.....",".....###............###.....",".....###............###.....","............................","...#....................#...","...##..................##...","....##................##....",".....###............###.....","......#####......#####......","........############........","..........#######...........","............................"]
JOY=["............................","............................","....###..............###....","...#...#............#...#...","............................","............................","............................","...######################...","...#....................#...","....#..................#....","....##................##....",".....###............###.....","......#####......#####......","........############........","............................","............................"]
def charcoal(r):
    def f(im): im.paste(CLEAR,(0,0,*im.size)); [im.putpixel((x,y),CH if noise(x,y,2)>18 else CHL) for y,row in enumerate(r) for x,c in enumerate(row) if c=='#']
    return f
def draft():
    X=lambda s,a,w: a if s>0 else -a-w
    pair=lambda f:[c for s in(-1,1) for c in f(s)]
    note=lambda im:(im.paste(WHITE,(0,0,*im.size)),[im.paste(h('6A6D73'),(1,y,im.size[0]-1-(y%4),y+1)) for y in range(2,im.size[1]-1,2)],im.paste(MAT['skin' if 'skin' in MAT else 'paint'][0],(im.size[0]//2-1,0,im.size[0]//2+1,1)))
    # A frame of poles round an open belly, a deck for the feet, oak at the back.
    frame=[*pair(lambda s:[Cube((X(s,14,3),24,z),(3,30,3),'bamboo',POLE) for z in(-13,10)]),*[Cube((-19,y,z),(38,2,2),'bamboo',POLE) for y,z in((27,-14.5),(50,-14.5),(27,12.5),(50,12.5))],*pair(lambda s:[Cube((X(s,16.6,2),y,-16),(2,2,32),'bamboo',POLE) for y in(30,47)]),
        *pair(lambda s:[Cube((X(s,13.5,4),y,z),(4,3,4),'rope',same(lash)) for y,z in((27,-13.5),(49,-13.5),(27,9.5),(49,9.5))]),Cube((-14,24,-12),(28,3,24),'oak',OAK),Cube((-14,27,9),(28,22,2),'oak',{**OAK,'south':paper_on(boards('oak',True,4,2),11,6)}),
        # One side is boarded up already. The other: tomorrow.
        Cube((-16,27,-9),(2,11,18),'oak',OAK),Cube((-16,39,-9),(2,4,18),'oak',OAK),
        # Its pack: planks, a crafting table, a bucket.
        Cube((-11,30,14.5),(10,10,9),'spruce',{**same(boards('spruce',True,3)),'up':tiles('oak',5)}),Cube((1,29,14.5),(12,2,9),'oak',OAK),Cube((2,31,15),(10,2,8),'oak',OAK),Cube((3,33,14.5),(9,2,9),'oak',OAK)]
    top=[Cube((-17,54,-13),(34,3,26),'oak',OAK),*pair(lambda s:[Cube((X(s,17,8),51,-5),(8,8,10),'log',{**same(bark),'east':rings_,'west':rings_})])]
    head=[Cube((-14,58,-11),(28,16,20),'oak',OAK),Cube((-11,57,-8),(22,1,14),'dark'),Cube((-15,74,-12),(30,2,22),'spruce',same(boards('spruce',True,3))),Cube((-8,76,-6),(6,4,6),'log',LOGV),
        # One eye's lamp is up, for the other there is only the string.
        Cube((15,64,-4),(2,5,6),'spruce',same(boards('spruce',True,3))),Cube((-15,66,-3),(1,1,1),'rope',same(lash))]
    leg=lambda n,s,m:Bone(n,'root',(9*s,24,0),[Cube((X(s,6,6),10,-3),(6,14,6),m,LOGV if m=='log' else OAK),Cube((X(s,5,8),12,-4),(8,3,8),'rope',same(lash)),Cube((X(s,4,10),0,-9),(10,5,15),'oak',OAK),Cube((X(s,6.5,5),5,-2.5),(5,5,5),'bamboo',POLE)])
    # The right arm came out longer. He measured the left one twice after that.
    left=Bone('arm_left','body',(-21,55,0),[Cube((-25,36,-3),(6,18,6),'log',LOGV),Cube((-26,38,-4),(8,3,8),'rope',same(lash))]); left2=Bone('fore_left','arm_left',(-22,37,0),[Cube((-24.5,24,-2.5),(5,13,5),'bamboo',POLE),Cube((-27,14,-5),(10,10,10),'oak',{**OAK}),Cube((-28,16,-6),(12,2,12),'rope',same(lash))])
    right=Bone('arm_right','body',(21,55,0),[Cube((19,30,-3),(6,24,6),'oak',OAK),Cube((18,34,-4),(8,3,8),'rope',same(lash)),Cube((18,46,-4),(8,2,8),'rope',same(lash))]); right2=Bone('fore_right','arm_right',(22,31,0),[Cube((19.5,14,-2.5),(5,17,5),'bamboo',POLE),Cube((16,1,-6),(12,13,12),'log',{**same(bark),'down':rings_,'up':rings_}),Cube((15,4,-7),(14,2,14),'rope',same(lash))])
    face=lambda n,r,z:Bone(n,'head',(0,66,-11),[Cube((-14,58,z),(28,16,0),'oak',{'north':charcoal(r)},['north'])])
    return [Bone('root',None,Z),Bone('body','root',(0,24,0),frame+top),Bone('seat','body',(0,33,-2),[Cube((-7,27,-3),(14,4,11),'oak',OAK),Cube((-6,31,-2),(12,2,9),'cloth' if 'cloth' in MAT else 'paint',same(fill(MAT['paint'][0]))),Cube((-7,31,7),(14,12,2),'oak',OAK)]),
        Bone('lever_left','body',(-9,30,-8),[Cube((-10,27,-9),(2,9,2),'log',LOGV),Cube((-10.5,36,-9.5),(3,3,3),'paint')]),Bone('lever_right','body',(9,30,-8),[Cube((8,27,-9),(2,9,2),'log',LOGV),Cube((7.5,36,-9.5),(3,3,3),'paint')]),
        Bone('head','body',(0,57,0),head),face('face',SMILE_,-11.06),face('face_glad',JOY,-11.1),
        Bone('lantern','head',(16,64,-1),[Cube((14.5,57,-3.5),(5,6,5),'steel',{k:(lambda im:(im.paste(MAT['ink'][0],(0,0,*im.size)),im.paste(h('FFD27A'),(1,1,4,5)))) for k in SIDES4}),Cube((16.5,63,-1.5),(1,2,1),'dark')]),
        Bone('note','head',(1,72,5.2),[Cube((-3,62,5.3),(8,9,0),'cream',{'north':note,'south':note},['north','south'])]),
        Bone('flag','head',(8,76,2),[Cube((7,76,1),(2,14,2),'bamboo',POLE),Cube((9,83,1.5),(10,7,1),'paint',{f:(lambda im:im.paste(MAT['cream'][0],(3,2,7,5))) for f in('north','south')})]),
        left,left2,right,right2,leg('leg_left',-1,'log'),leg('leg_right',1,'oak')]

# ---- Animations: drive_* are the same names on everything one can drive ----------------------------------------------------

REST={'arm_left':((0,0,-5),),'arm_right':((0,0,5),),'flag':((0,0,-7),),'head':((0,0,-3),)}
def a2(l=0,r=0,fl=0,fr=0,ol=5,or_=5): return {'arm_left':((l,0,-ol),),'arm_right':((r,0,or_),),'fore_left':((fl,0,0),),'fore_right':((fr,0,0),)}
def lg(l=0,r=0,yl=0,yr=0): return {'leg_left':((l,0,0),(0,yl,0)),'leg_right':((r,0,0),(0,yr,0))}
def bd(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def hd(x=0,y=0,z=-3): return {'head':((x,y,z),)}
def bits(a=0,b=0,l=0): return {'flag':((a,0,-7+b),),'note':((-max(0,a)*.8,0,0),),'lantern':((a,0,b),),'lever_left':((l,0,0),),'lever_right':((-l,0,0),)}
def moves():
    M=Moves(('face','face_glad'),REST); A=M.add; E='easeInOutCubic'; B='easeOutBack'; G=[('face_glad',0)]
    breathe=lambda y,z:up(bd((0,0,z),(0,y,0)),a2(2*z,-2*z,8,8),hd(0,0,-3-z*2),bits(0,z*3))
    for n,t in(('idle',3),('drive_idle',2)): A(n,t,'loop',[(0,breathe(0,0)),(t/4,breathe(-.6,.8),S),(t/2,breathe(0,0),S),(t*3/4,breathe(-.6,-.8),S),(t,breathe(0,0),S)],G if n!='idle' else None)
    def stp(s): return up(bd((-4,0,3*s),(0,-1,0)),lg(26*s,-26*s),a2(-30*s,34*s,14,18),hd(4,0,-3-5*s),bits(-6,6*s,22*s))
    def lft(s): return up(bd((-4,0,0),(0,2,0)),lg(0,0,4 if s<0 else 0,4 if s>0 else 0),a2(0,0,20,26),hd(0,0,-3),bits(10,0,0))
    for n in('move','drive_walk'): A(n,1,'loop',[(0,stp(1)),(.25,lft(1),S),(.5,stp(-1),S),(.75,lft(-1),S),(1,stp(1),S)],G)
    st=breathe(0,0)
    # The long arm. It lands at 0.15 s.
    A('drive_punch',.5,'once',[(0,st),(.1,up(bd((6,-26,0),(0,0,2)),a2(20,-50,40,90,14,16),lg(10,-14),hd(0,18),bits(8,4,20)),Q),(.15,up(bd((-12,26,0),(0,-1,-6),(1,1,1.06)),a2(-40,92,20,0,20,-4),lg(22,-22),hd(4,-22),bits(-30,-8,-30)),IN),(.25,up(bd((-10,22,0),(0,-1,-5)),a2(-36,88,20,4,18,-2),lg(20,-20),hd(4,-18),bits(20,6,-24))),(.5,st,S)],G)
    A('drive_jump',1,'once',[(0,st),(.15,up(bd((-10,0,0),(0,-6,0),(1.08,.86,1.08)),a2(-40,-40,20,20,16,16),lg(0,0),hd(-6),bits(-14)),S),(.3,up(bd((4,0,0),(0,3,0),(.95,1.08,.95)),a2(150,150,10,10,20,20),lg(-20,14,3,3),hd(10),bits(34)),Q),(.65,up(bd((0,0,0),(0,3,0)),a2(120,120,20,20,40,40),lg(20,20,3,3),hd(-8),bits(-30))),(.75,up(bd((-14,0,0),(0,-7,0),(1.12,.8,1.12)),a2(40,40,30,30,30,30),lg(0,0),hd(10),bits(40)),IN),(1,st,S)],G)
    # Head down and both arms ahead. A loop for as long as the charge lasts, 0.4 s a step.
    ch=lambda s:up(bd((-24,0,4*s),(0,-2+(s==0)*3,-4)),lg(40*s,-40*s,(s==0)*3,(s==0)*3),a2(86,86,16+6*s,16-6*s,-2,-2),hd(14,0,-3+3*s),bits(-46,8*s,20*s))
    A('drive_charge',.4,'loop',[(0,ch(1)),(.1,ch(0),S),(.2,ch(-1),S),(.3,ch(0),S),(.4,ch(1),S)],G)
    heap=up({'root':(None,(0,0,0))},bd((-16,0,8),(0,-20,-2)),a2(30,-20,60,70,40,50),lg(80,86,-18,-18),hd(-26,0,14),bits(-50,30))
    A('spawn',1.6,'once',[(0,heap),(.3,up(heap,hd(-20,0,-10))),(.5,up(heap,hd(-20,0,18)),S),(1,up(bd((4,0,-4),(0,1,0),(.96,1.06,.96)),a2(-20,20,20,30,20,20),hd(-6),bits(20,10)),E),(1.2,up(bd((-4,0,3),(0,-1,0),(1.04,.95,1.04)),a2(10,-10,10,10),hd(6),bits(-16)),S),(1.6,st,S)],[('face',0),('face_glad',1)])
    # On the beach it is over: it sits down, and is a pile of wood again.
    A('collapse',1.6,'hold',[(0,st),(.2,up(bd((6,0,0),(0,2,0)),a2(40,40,30,30,30,30),hd(10),bits(10))),(.6,up(bd((-10,0,6),(0,-19,0),(1.06,.9,1.06)),a2(20,-30,60,60,50,50),lg(78,82,-17,-17),hd(-20,0,8),bits(-40,20)),IN),(.75,up(bd((-14,0,7),(0,-18,0)),a2(26,-24,60,66,44,54),lg(80,84,-18,-18),hd(-22,0,12),bits(-30,26)),Q),(1.6,heap,S)],[('face',0)])
    M.out['hurt']=HURT
    return M.out
if __name__=='__main__': deliver_big('rough_draft',draft(),moves(),[4,6,0],(256,256),(h('FFD27A'),))
