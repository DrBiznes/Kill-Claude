"""The King of the Castle, The Sandbox's final boss (docs/BOSSES.md 30 and 31).

    python3 art/scripts/castle_king.py      needs Pillow
"""
from boss_kit import *

tones('faded','C67B58','DDA07E','97563B','D39070','97563B')
tones('sand','E6CD96','F4E2B8','BFA268','EED9A6','BFA268')
tones('paper','E3A93A','F7D27A','B47A1F','EDBC55','B47A1F')
tones('mitt','D9713F','EE9A6B','A44E27','E2814F','A44E27')
tones('keeper','C4632F','DA8149','8F3F18','D0743C','8F3F18')
tones('dark','4A2E20','5E3C2A','33201A','5E3C2A','33201A')

SMUG=["..................","..####............","......#....#####..","...###......###...","...#w#......#w#...","...###......###...","...###......###...","..................",".............#....","......#######.....","..................",".................."]
MAD=["..................","..##..........##..","....##......##....","...####....####...","...#w#......#w#...","...###......###...","..................","......######......",".....#tttttt#.....",".....########.....","..................",".................."]
SHOUT=["..................","..##..........##..","....##......##....","...####....####...","...#w#......#w#...","..................",".....########.....","....#tttttttt#....","....#rrrrrrrr#....","....#rrrrrrrr#....",".....########.....",".................."]
MOODS={'face':SMUG,'face_mad':MAD,'face_shout':SHOUT,'face_dizzy':DIZZY,'face_glad':GLAD}

def king():
    def sandy(o,sz):   # sand still sticks to it, more of it further down
        def f(im):
            grain('faded',5,nails=False)['north'](im); W,H=im.size
            for x in range(W):
                for y in range(H):
                    high=o[1]+sz[1]-y
                    if noise(x//2,y//2+int(o[1]),11)<34-high: im.putpixel((x,y),MAT['sand'][0 if (x+y)%3 else 2])
        return {k:f for k in ALL}
    birch=grain('cane',4); P=PLATE
    merlons=[Cube((x,6,z),(6,5,3),'faded',sandy((x,6,z),(6,5,3))) for z in(-23.9,20.9) for x in(-15,-3,9)]+[Cube((x,6,z),(3,5,6),'faded',sandy((x,6,z),(3,5,6))) for x in(-23.9,20.9) for z in(-15,-3,9)]
    def room(im):   # what is behind the Keeper: a small dim room with a lamp
        W,H=im.size; im.paste(h('3B2519'),(0,0,W,H)); im.paste(h('5A3A26'),(0,H-5,W,H)); im.paste(h('6E4A2C'),(2,3,6,8)); im.paste(h('C9A15A'),(3,4,5,7))
        for x in range(0,W,4): im.putpixel((x,H-5),h('3B2519'))
    def pane(im):
        W,H=im.size; im.paste(CLEAR,(0,0,W,H))
        for i in range(4): im.putpixel((W-4-i,2+i),h('EAF3F4')); im.putpixel((W-4-i,5+i),h('EAF3F4'))
    eyes=lambda im: [im.paste(S1,(x,3,x+2,6)) for x in(1,5)]
    apron=lambda im: im.paste(MAT['sand'][2],(1,3,5,4))
    feet=[Bone(n,'root',(x,10,0),[Cube((x-3,5,-3),(6,8,6),'cane',CANE),Cube((x-6.5,0,-12),(13,5,17),'mitt',grain('paint',7))]) for n,x in(('foot_left',-10.5),('foot_right',10.5))]
    def limb(n,s):
        X=lambda a,w: a if s>0 else -a-w
        return Bone(n,'body',(24*s,44,0),[Cube((X(20.5,7),39,-3.5),(7,8,7),'faded',grain('faded',2,nails=False)),Cube((X(21.5,5),27,-2.5),(5,12,5),'sand',grain('sand',6,nails=False)),
            Cube((X(20,8),19,-4),(8,8,8),'mitt',grain('paint',3,nails=False)),Cube((X(18.5,3),22,-4.5),(3,5,3),'mitt',grain('paint',3,nails=False))])
    def flag(n,s):
        x=24*s
        return Bone(n,f'arm_{"right" if s>0 else "left"}',(x,23,-5),[Cube((x-1,4,-6),(2,44,2),'cane',CANE),Cube((x+1 if s>0 else x-15,36,-5.5),(14,10,1),'paint' if s>0 else 'sky',{f:(lambda im:[im.paste(MAT['cream'][0],(3,4,11,6))]) for f in('north','south')})])
    points=lambda tall:[c for i in range(5) for c in (Cube((-20.9+9*i,66,-20.9),(6,4,2),'paper'),Cube((-18.9+9*i,70,-20.9),(2,tall,2),'paper'),Cube((-20.9+9*i,66,18.9),(6,4,2),'paper'),Cube((-18.9+9*i,70,18.9),(2,tall,2),'paper'))]+[
        c for i in range(3) for x in(-20.9,18.9) for c in (Cube((x,66,-11.9+9*i),(2,4,6),'paper'),Cube((x,70,-9.9+9*i),(2,tall,2),'paper'))]
    def gems(im):
        W,H=im.size
        for i,x in enumerate(range(4,W-3,9)): im.paste(MAT['paint'][0] if i%2 else MAT['sky'][0],(x,3,x+3,6))
        for x in range(W): im.putpixel((x,H-2),MAT['paper'][2])
    G={f:gems for f in('north','south','east','west')}
    return [Bone('root',None,Z),*feet,
     Bone('body','root',(0,10,0),drum(48,10,6,'sand',lambda o,sz:grain('sand',2,nails=False))+drum(46,16,11,'faded',sandy)+drum(44,27,11,'faded',sandy)+drum(42,38,10,'faded',sandy)+drum(40,48,8,'faded',sandy)+drum(36,56,3,'sand',lambda o,sz:grain('sand',2,nails=False))+merlons+
        # The plate its face is on, and the window the Keeper sits behind.
        [Cube((-12,42,-22.4),(24,12,4),'sand',{'north':lambda im:im.paste(MAT['sand'][3],(1,1,23,11))}),Cube((-10,41,-22.3),(20,14,4),'sand')]+
        [Cube((-9,16,-23.06),(18,18,0),'dark',{'north':room},['north'])]+octagon(-12,13,-29,24,24,6,3,'cane',birch)),
     Bone('door','body',(-12,25,-29),octagon(-11,14,-31,22,22,2,2,'cane',birch)+[Cube((-9,16,-30),(18,18,0),'white',{'north':pane,'south':pane},['north','south'])]),
     Bone('keeper','body',(0,17,-25.5),[Cube((-3.5,19,-28),(7,9,4),'keeper',{'north':eyes}),Cube((-2.5,28,-27),(5,2,3),'keeper'),Cube((-4.5,20,-27.5),(9,5,3),'keeper'),Cube((-3,19,-28.6),(6,4,1),'sand',{'north':apron}),
        Cube((-3,17,-27.8),(3,2,3),'keeper'),Cube((0,17,-27.8),(3,2,3),'keeper')]),
     Bone('keeper_arm_left','keeper',(-4.4,24.5,-26),[Cube((-5.9,20,-27),(2,5,2),'keeper')]),Bone('keeper_arm_right','keeper',(4.4,24.5,-26),[Cube((3.9,20,-27),(2,5,2),'keeper')]),
     # Its bucket's handle, hanging in front like a chain of office.
     Bone('handle','body',(0,52,0),[Cube((-7,37.5,-27),(14,2,2),'cane',CANE),*[Cube((x,38.6+2.4*i,-26.5+i*.6),(6,2,2),'cane',CANE) for i,xs in enumerate(((-12,6),(-17,11),(-22,16))) for x in xs],*[Cube((x,45,-23),(2,5,26),'cane',CANE) for x in(-23.5,21.5)]]),
     *faces('body',(0,48,-22),(-9,42,-22.5),MOODS),
     limb('arm_left',-1),limb('arm_right',1),
     Bone('spade','arm_right',(24,23,-5),[Cube((22.5,13,-6.5),(3,36,3),'cane',CANE),Cube((19,48.5,-7),(10,3,4),'mitt',grain('paint',1,nails=False)),Cube((17.5,1,-6),(13,12,2),'cane',grain('cane',8)),Cube((19.5,-1,-6),(9,2,2),'cane',grain('cane',8)),Cube((21.5,12,-6.8),(5,4,4),'mitt')]),
     flag('flag_left',-1),flag('flag_right',1),
     Bone('crown','body',(0,58,0),[Cube((-21,57,-21),(42,9,2),'paper',G),Cube((-21,57,19),(42,9,2),'paper',G),Cube((-21,57,-19),(2,9,38),'paper',G),Cube((19,57,-19),(2,9,38),'paper',G)]+points(4)),
     Bone('box_1','body',(0,48,0),[c for s in(-1,1) for X in[lambda a,w,s=s: a if s>0 else -a-w] for c in(Cube((X(18,13),47.1,-9),(13,4,18),'plate',PANEL),Cube((X(29,3),38,-8),(3,9,16),'plate',PANEL),Cube((X(20,9),51.1,-6),(9,2,12),'plate',P),Cube((X(24,3),53.1,-1.5),(3,2,3),'steel'))]),
     Bone('box_2','body',(0,25,-31),[Cube((x,14,-34),(2,22,2),'plate',P) for x in(-9,-4,1.5,7)]+[Cube((-12,34.5,-34.6),(24,3,3),'plate',P),Cube((-12,12.5,-34.6),(24,3,3),'plate',P),Cube((-3,20,-35.2),(7,9,1),'plate',{**P,'north':order}),
        *[Cube((x,y,-33),(3,4,12),'steel') for x in(-14.5,11.5) for y in(12,34)]]),
     Bone('box_3','crown',(0,62,0),[Cube((-24,58.5,-24),(48,7,4),'plate',{**PANEL,'north':lambda im:lamp(im,12)}),Cube((-24,58.5,20),(48,7,4),'plate',PANEL),*[Cube((x,58.5,-20),(4,7,40),'plate',PANEL) for x in(-24,20)],
        *[Cube((-7,65.5,z),(14,12,2),'plate',PANEL) for z in(-23,21)],*[Cube((x,65.5,-7),(2,12,14),'plate',PANEL) for x in(-23,21)],*[Cube((x,57.5,z),(5,9,5),'steel') for x in(-25,20) for z in(-25,20)]])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

BIG=(1.12,1.12,1.12)
REST={'arm_left':((0,0,-5),),'arm_right':((14,0,4),),'spade':((-14,0,-4),),'crown':((0,0,-4),(1,0,0)),'flag_left':(None,None,OFF),'flag_right':(None,None,OFF)}
def feet(l=(Z,Z),r=(Z,Z)): return {'foot_left':l,'foot_right':r}
def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def crown(rot=(0,0,-4),pos=(1,0,0),sc=ON): return {'crown':(rot,pos,sc)}
def spade(rot=(-14,0,-4),sc=ON,out=0): return {'spade':(rot,(0,-out,0),sc)}
def flags(l=Z,r=Z): return {'flag_left':(l,None,ON),'flag_right':(r,None,ON),'spade':(None,None,OFF)}
def keeper(pos=Z,rot=Z,l=Z,r=Z): return {'keeper':(rot,pos),'keeper_arm_left':(l,),'keeper_arm_right':(r,)}
def ground(lean,back=0,yaw=0,bow=0,l=Z,r=Z):
    """The Keeper on the floor in front of it, whichever way the body it belongs to leans."""
    a=math.radians(-lean); y,z=-10,-40.5-back; k=(y*math.cos(a)-z*math.sin(a)+10,y*math.sin(a)+z*math.cos(a))
    return keeper((0,round(k[0]-17,2),round(k[1]+25.5,2)),(-lean+bow,yaw,0),l,r)
WAVE=lambda a:(0,0,a)
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add; E='easeInOutCubic'
    knock=lambda a:keeper(l=(80,0,0),r=(a,0,0))
    A('idle',2,'loop',[(0,up(body((3,0,0)),knock(60))),(.5,up(body((4,3,0),Z,(1.01,.99,1.01)),{'handle':((-4,0,0),)},knock(100)),S),(1,up(body((3,0,0)),crown((0,0,-6)),knock(60)),S),(1.5,up(body((4,-3,0),Z,(1.01,.99,1.01)),{'handle':((4,0,0),)},knock(100)),S),(2,up(body((3,0,0)),knock(60)),S)])
    step=lambda s,l:up(feet(*[((14*s*k,0,0),(0,3.2 if up_ else 1.2 if s*k else 0,0)) for k,up_ in((1,l==1),(-1,l==2))]))
    A('move',1,'loop',[(0,up(body((0,0,0),(0,0,0),(1.02,.98,1.02)),step(1,0),arm('left',-16,6))),(.25,up(body((0,-3,-7),(0,2,0)),step(0,1),{'handle':((-10,0,6),)},crown((0,0,2)),arm('left',0,8)),S),(.5,up(body(Z,Z,(1.02,.98,1.02)),step(-1,0),arm('left',16,6)),S),
        (.75,up(body((0,3,7),(0,2,0)),step(0,2),{'handle':((10,0,-6),)},crown((0,0,-10)),arm('left',0,8)),S),(1,up(body((0,0,0),(0,0,0),(1.02,.98,1.02)),step(1,0),arm('left',-16,6)),S)])
    # Up out of the heap, a shake, and the crown put straight.
    deep={'root':(None,(0,-84,0))}; low=lambda y:{'root':(None,(0,y,0))}
    lift=up(arm('left',165,-6),spade())
    A('spawn',2,'once',[(0,up(deep,crown((14,0,-16),(3,0,0)))),(.2,up(low(-60),crown((14,0,-16),(3,0,0))),Q),(.35,up(low(-56),crown((12,0,-18),(3,0,0)))),(.75,up(low(6),body(Z,Z,(.94,1.08,.94)),crown((-8,0,-20),(4,2,0)),arms(20,30)),Q),(.9,up(low(0),body(Z,Z,(1.1,.88,1.1)),crown((6,0,-16),(4,0,0))),IN),
        (1.05,up(body((0,14,0)),crown((0,0,-18),(4,0,0)),arms(0,24)),S),(1.15,up(body((0,-14,0)),crown((0,0,-14),(4,0,0)),arms(0,24)),S),(1.25,up(body((0,8,0)),crown((0,0,-18),(4,0,0))),S),(1.5,up(body((4,0,0)),crown((0,0,-16),(4,0,0)),lift),S),(1.65,up(body((4,0,0)),crown((0,0,2),(0,1,0)),lift),S),(1.8,up(body((3,0,0)),crown(),lift),S),(2,body((3,0,0)),S)],[('face_mad',0),('face_shout',.75),('face',1.35)])
    # Both hands on the spade, as high as it goes. Then one pat for each bucket.
    high=up(body((13,0,0),(0,1,1),(.98,1.03,.98)),arms(158,-9),spade((8,0,0)),crown((8,0,-4)))
    hit=up(body((-20,0,0),(0,3,-3),(1.04,.95,1.04)),arms(58,-4,0,(0,-6,-3)),spade(Z,ON,11),crown((-10,0,-4),(1,1,0)))
    A('telegraph_bucket',1.5,'hold',[(0,body((3,0,0))),(.4,up(body((-6,0,0),(0,-1,0)),arms(40,0,-10),spade((-6,0,0))),S),(.9,high,OUT),(1.5,up(high,body((15,0,0),(0,1,1),(.97,1.04,.97))))],[('face',0),('face_mad',.4)])
    top=up(high,body((15,0,0),(0,1,1),(.97,1.04,.97)))
    A('attack_bucket',.4,'loop',[(0,top),(.05,hit),(.15,up(hit,body((-18,0,0),(0,3,-3)))),(.4,top,S)],[('face_shout',0)])
    # The moat, drawn before it comes.
    sweep=lambda yaw:up(body((-8,yaw,0)),arm('right',52,8,18),spade((-18,0,0)),arm('left',-10,40))
    A('telegraph_moat',1.4,'hold',[(0,body((3,0,0))),(.25,sweep(-50),S),(1.05,sweep(65),E),(1.4,up(body((8,0,8),(0,1,0)),feet(r=((40,0,0),(0,7,-2))),arms(30,50),spade((-30,0,0))),OUT)],[('face',0),('face_mad',.3)])
    A('attack_moat',.5,'once',[(0,up(body((8,0,8),(0,1,0)),feet(r=((40,0,0),(0,7,-2))),arms(30,50),spade((-30,0,0)))),(.1,up(body((-8,0,0),(0,-1,0),(1.1,.86,1.1)),arms(-10,20),spade((10,0,0)),crown((0,0,-4),(1,-1,0))),IN),(.2,up(body((-4,0,0),Z,(.97,1.04,.97)),crown((4,0,-8),(1,4,0))),Q),(.35,up(body((0,0,0)),crown()),IN),(.5,body((3,0,0)),S)],[('face_shout',0),('face',.4)])
    # A finger at the floor, chin up. Then the crown goes.
    low_=up(body((14,0,0)),arm('left',42,4,-8),crown((6,0,-4)),spade())
    take=up(body((14,0,0),Z,(1.02,.98,1.02)),arm('left',42,4,-8),arm('right',152,-12),spade(sc=OFF),crown((6,0,-4),(1,2,0)))
    A('telegraph_bow',1.3,'hold',[(0,body((3,0,0))),(.3,low_,OUT),(.45,up(low_,arm('left',58,4,-8)),S),(.6,low_,S),(.75,up(low_,arm('left',58,4,-8)),S),(.8,up(low_,spade(sc=OFF))),(1.1,take,S),(1.3,up(take,body((17,-14,0))))],[('face',0),('face_mad',.35)])
    A('attack_bow',.5,'once',[(0,up(take,body((17,-14,0)))),(.1,up(body((-16,18,0),(0,-1,-2)),arm('left',-30,20),arm('right',70,0,-6),spade(sc=OFF),crown((-20,120,0),(0,6,-40),ON)),Q),(.3,up(body((-8,10,0)),arm('left',-10,14),arm('right',40,10),spade(sc=OFF),crown((-20,200,0),(0,6,-60),OFF)),S),(.5,up(body((3,0,0)),crown(sc=OFF)),S)],[('face_shout',0),('face',.4)])
    M.out['attack_bow'][2]['spade']['scale']=[(0,OFF),(.3,OFF),(.4,ON),(.5,ON)]
    # Mine, mine, mine.
    hold_=up(body((10,0,0)),arms(118,12),flags((-118,0,0),(-118,0,0)))
    A('telegraph_flags',1,'hold',[(0,body((3,0,0))),(.15,up(body((-6,0,0)),arms(-30,10),flags((30,0,0),(30,0,0))),S),(.55,hold_,OUT),(.7,up(hold_,body((10,0,6))),S),(.85,up(hold_,body((10,0,-6))),S),(1,hold_,S)],[('face',0),('face_shout',.4)])
    A('attack_flags',.8,'loop',[(0,hold_),(.05,up(body((-14,8,0),(0,-2,-2),(1.04,.94,1.04)),arm('right',48,0),arm('left',130,20),flags((-130,0,0),(-34,0,0)),crown((-8,0,-4),(1,1,0)))),(.2,up(body((-12,8,0),(0,-1,-2)),arm('right',48,0),arm('left',130,20),flags((-130,0,0),(-36,0,0)))),(.6,hold_,S),(.8,hold_)],[('face_shout',0)])
    # It stamps like a child, crouches, and goes.
    stamp=lambda s,y:up(body((4,0,5*s),(0,1,0)),feet(**{'l' if s>0 else 'r':((20,0,0),(0,y,-1))}),arms(20,24),spade((-20,0,0)))
    crouch=up(body((-14,0,0),(0,-1.5,0),(1.16,.76,1.16)),feet((Z,Z),(Z,Z)),arms(-46,14),spade((-30,0,0)),crown((-4,0,-4),(1,0,0)))
    A('telegraph_leap',1.3,'hold',[(0,body((3,0,0))),(.15,stamp(1,7),S),(.25,stamp(1,0),IN),(.4,stamp(-1,7),S),(.5,stamp(-1,0),IN),(.65,stamp(1,7),S),(.75,stamp(1,0),IN),(1.1,crouch,OUT),(1.3,up(crouch,body((-15,0,0),(0,-1.6,0),(1.18,.73,1.18))))],[('face',0),('face_mad',.1)])
    fly=up(body((-12,0,0),(0,4,0),(.9,1.16,.9)),feet(((-40,0,0),(0,3,0)),((-40,0,0),(0,3,0))),arms(150,26),spade((0,0,0)),crown((0,0,-4),(1,3,0)))
    A('attack_leap',.8,'once',[(0,up(crouch,body((-15,0,0),(0,-1.6,0),(1.18,.73,1.18)))),(.1,fly,Q),(.45,up(fly,body((-38,0,0),(0,4,0),(1,1.04,1)),feet(((-60,0,0),(0,3,0)),((-60,0,0),(0,3,0)))),S),(.7,up(body((-60,0,0),(0,4,0),(1.08,.96,1.08)),feet(((-50,0,0),(0,3,0)),((-50,0,0),(0,3,0))),arms(120,60),spade((0,0,0)),crown((14,0,-4),(1,6,0))),S),(.8,up(body((-20,0,0),(0,3,0),(1.14,.84,1.14)),arms(80,60),spade((0,0,0)),crown((0,0,-4),(1,2,0))),IN)],[('face_shout',0)])
    A('strain',1,'loop',shaking(0,1,(up(body((0,0,1.5)),arms(150,6)),up(body((0,0,-1.5)),arms(150,6))),.1),[('face_mad',0)])
    sink=lambda z,a:up(body((4,0,z)),arms(a,18),spade((0,0,0)),crown((0,0,-z),(1,3,0)),keeper((0,1,0),Z,(170,0,0),(170,0,0)))
    A('yanked',.5,'loop',[(0,sink(-5,160)),(.25,sink(5,172),S),(.5,sink(-5,160),S)],[('face_dizzy',0)])
    # In sand to the belly, the crown over its eyes. The Keeper waves.
    over=lambda x,z:crown((-9+x,0,z),(0,-13,-3),(1.14,1,1.14))
    stuck=lambda z,a,w:up(low(-13),body((2,0,z)),arms(12,34),spade((-70,0,20)),over(0,z*.6),{'handle':((-6,0,-z),)},keeper((0,0,0),Z,Z,WAVE(w)))
    A('stunned',2,'loop',[(0,stuck(-5,0,130)),(.25,stuck(-3,0,165),S),(.5,stuck(0,0,130),S),(.75,stuck(3,0,165),S),(1,stuck(5,0,130),S),(1.25,stuck(3,0,165),S),(1.5,stuck(0,0,130),S),(1.75,stuck(-3,0,165),S),(2,stuck(-5,0,130),S)],[('face_dizzy',0)])
    q=lambda s,k:up(low(-13),body((2,0,s*(3+5*k)),Z,(1+.05*k,1-.04*k,1+.05*k)),arms(12+40*k,34),spade((-70,0,20)),over(0,-s*5))
    A('break',1.5,'once',[(0,stuck(-5,0,130)),*[(round(.05*i,2),q((-1)**i,i/16)) for i in range(1,17)],(.95,up(low(-14),body((-10,0,0),Z,(1.14,.82,1.14)),arms(60,-6),spade((-60,0,0)),over(-4,0)),S),(1,up(low(-8),body((10,0,0),Z,(.9,1.16,.9)),arms(100,60),spade((-60,0,0)),crown((0,0,10),(0,8,0),ON)),Q),
        (1.2,up(low(5),body((4,0,0)),arms(60,60),spade((-40,0,0)),crown((0,0,-14),(1,10,0),ON)),Q),(1.35,up(body((-4,0,0),Z,(1.1,.9,1.1)),crown((0,0,-8),(1,0,0))),IN),(1.5,body((3,0,0)),S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.3)])
    M.out['hurt']=HURT
    # It opens the window itself, and holds out a hand while the Keeper climbs down.
    door=lambda a:{'door':((0,a,0),)}
    bow_=up(body((-12,0,0),(0,0,-1)),arm('left',58,6,-4),door(125)); K=keeper
    A('freed',5,'once',[(0,body((3,0,0))),(.3,up(body((-4,0,0),Z,(1.05,.95,1.05)),K(l=(80,0,0),r=(80,0,0))),S),(.6,up(body((-6,0,0)),arm('left',60,0,-30),K(l=(80,0,0),r=(80,0,0))),S),(1,up(body((0,0,0)),arm('left',56,24,20),door(125),K(l=(0,0,-40),r=(0,0,40))),S),(1.6,up(bow_,K((0,0,-3))),S),
        (2,up(bow_,K((0,3,-8),(-10,0,0),(0,0,-60),(0,0,60))),Q),(2.3,up(bow_,K((0,1,-12),Z,(0,0,-90),(0,0,90))),S),(2.75,up(bow_,ground(-12,l=(0,0,-140),r=(0,0,140))),IN),(2.85,up(bow_,ground(-12)),S),(3.4,up(bow_,arm('left',20,10),ground(-12,0,180)),S),
        *[(t,up(body((-14,0,0)),door(125),arm('left',150,20 if i%2 else -4),ground(-14,0,180,0,WAVE(-150 if i%2 else -120))),S) for i,t in enumerate((3.7,3.9,4.1,4.3))],(4.6,up(body((-6,0,0)),door(125),ground(-6,0,180)),S),(4.85,up(body((3,0,0)),door(125),ground(3)),S),(5,up(body((3,0,0)),door(125),ground(3)))],[('face',0),('face_dizzy',.1),('face',.7),('face_glad',3.3)])
    # Without a crown it is only a bucket, and glad of it.
    held=lambda z,y:up(body((0,0,z),(0,y,0)),arms(78,0,-8),spade(sc=OFF),crown((6,0,z),(0,-36+y,-40),(.8,.8,.8)),door(125),{'keeper':(None,None,OFF)})
    on=up(body((3,0,0)),door(125),{'keeper':(None,None,OFF)})
    A('happy',4,'loop',[(0,held(0,0)),(1,held(6,1),S),(2,held(0,0),S),(3,held(-6,1),S),(4,held(0,0),S)],[('face_glad',0)])
    # With a player at the window instead of the Keeper (FINALE 3): the same five names on everything one can drive.
    seat={'door':((0,125,0),),'keeper':(None,None,OFF)}
    def D(n,t,loop,keys): A(n,t,loop,[(k[0],up(k[1],seat),*k[2:]) for k in keys],[('face_glad',0)] if n!='drive_charge' else [('face_mad',0)])
    ds=lambda z=0,q=1:up(body((3,0,z),Z,(q,2-q,q)),arm('left',2*z,2))
    D('drive_idle',2,'loop',[(0,ds()),(.5,ds(1.5,1.01),S),(1,ds(),S),(1.5,ds(-1.5,1.01),S),(2,ds(),S)])
    dw=lambda s,l:up(body((0,-3*s*(l>0),-7*s*(l>0)),(0,2*(l>0),0),(1,1,1) if l else (1.02,.98,1.02)),step(s,l),arm('left',-16*s*(l==0),6),{'handle':((-10*s*(l>0),0,6*s*(l>0)),)},crown((0,0,-4+6*s*(l>0))))
    D('drive_walk',1,'loop',[(0,dw(1,0)),(.25,dw(1,1),S),(.5,dw(-1,0),S),(.75,dw(-1,2),S),(1,dw(1,0),S)])
    D('drive_punch',.5,'once',[(0,ds()),(.1,up(body((10,-26,0),(0,0,2)),arm('right',120,10),arm('left',20,10),spade((-30,0,0)),crown((0,0,-10),(2,1,0))),Q),(.15,up(body((-16,22,0),(0,-1,-5),(1.03,.96,1.03)),arm('right',62,-4),arm('left',-30,20),spade((-70,0,0)),crown((-8,0,2),(1,1,-1))),IN),(.25,up(body((-14,18,0),(0,-1,-4)),arm('right',58,-4),arm('left',-26,18),spade((-66,0,0)),crown())),(.5,ds(),S)])
    D('drive_jump',1,'once',[(0,ds()),(.15,up(body((-10,0,0),(0,-1.5,0),(1.14,.78,1.14)),arms(-46,14)),S),(.3,up(body((4,0,0),(0,4,0),(.92,1.14,.92)),feet(((-30,0,0),(0,3,0)),((-30,0,0),(0,3,0))),arms(140,26),spade((0,0,0)),crown((0,0,-4),(1,3,0))),Q),(.65,up(body((0,0,0),(0,4,0)),feet(((20,0,0),(0,3,0)),((20,0,0),(0,3,0))),arms(110,44),spade((0,0,0)),crown((0,0,-8),(1,6,0)))),
        (.75,up(body((-10,0,0),(0,-1,0),(1.18,.74,1.18)),arms(40,40),crown((6,0,-4),(1,-1,0))),IN),(1,ds(),S)])
    dc=lambda s,l:up(body((-20,0,5*s*(l>0)),(0,2*(l>0),-3)),step(1.6*s,l),arms(84,8),spade((-80,0,0)),crown((-6,0,-4+6*s*(l>0)),(1,1,-1)))
    D('drive_charge',.4,'loop',[(0,dc(1,0)),(.1,dc(1,1),S),(.2,dc(-1,0),S),(.3,dc(-1,2),S),(.4,dc(1,0),S)])
    A('death',.6,'hold',[(0,{'root':(None,None,ON)}),(.1,{'root':(None,None,(1.08,)*3)},Q),(.6,{'root':(None,None,OFF)},IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': deliver('castle_king',king(),moves(),[7,8,3],(512,512))
