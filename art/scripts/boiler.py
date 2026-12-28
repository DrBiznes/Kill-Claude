"""The Boiler, Thaw's boss (docs/layers/cold_storage/README.md 4d).

    python3 art/scripts/boiler.py      needs Pillow

A stove on four short legs with its own fire door for a mouth. The gray cooling jacket: box_1 its left half, box_2 its right half, box_3 the lid on its chimney.
The ice round its feet (ice_*) shows only in `stunned` and `break`.
"""
from branch_kit import *

tones('enamel','4F8272','78AB98','335A4D','5F9484','335A4D')
tones('gilt','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('iron','3B3532','5C534E','25201E','49413D','25201E')
tones('copper','C46A48','E89572','94472C','D47C5A','94472C')
tones('tile','EFE4CA','FBF5E4','C9BB9A','F5ECD6','C9BB9A')
tones('ice','BBDCEC','E4F3FA','8FB9D0','CFE8F4','8FB9D0')
EMB=[h('FF9A3C'),h('FFD27A'),h('FF7A22'),h('E2501E')]
EYES={'calm':["......................","......................","....###........###....","....#w#........#w#....","....###........###....","....###........###....","....###........###....","......................",".cc................cc.",".cc................cc."],
 'mad':["..##..............##..","...###..........###...","....###........###....","....#w##......##w#....","....###........###....","....###........###....","....###........###....","......................",".cc................cc.",".cc................cc."],
 'squint':["......................","......................","..##..............##..","....##..........##....","......##......##......","....##..........##....","..##..............##..","......................",".cc................cc.",".cc................cc."],
 'wide':["....###........###....","...#www#......#www#...","...#www#......#www#...","...#w#w#......#w#w#...","...#www#......#www#...","...#www#......#www#...","....###........###....","......................",".cc................cc.",".cc................cc."],
 'dizzy':["......................","...#...#......#...#...","....#.#........#.#....",".....#..........#.....","....#.#........#.#....","...#...#......#...#...","......................","......................",".cc................cc.",".cc................cc."],
 'glad':["......................","......................","....###........###....","...##.##......##.##...","..##...##....##...##..","......................","......................","......................","ccc................ccc","ccc................ccc"]}
MOODS={'face':EYES['calm'],'face_mad':EYES['mad'],'face_puff':EYES['squint'],'face_wide':EYES['wide'],'face_dizzy':EYES['dizzy'],'face_glad':EYES['glad']}
def fire(im):
    W,H=im.size
    for x in range(W):
        k=(3,5,4,7,5,8,6,7,4,6,3,5)[x%12]*H//9
        for y in range(H): d=H-1-y; im.putpixel((x,y),EMB[1] if d<k*.35 else EMB[0] if d<k*.65 else EMB[2] if d<k else EMB[3] if d<k+1 else MAT['iron'][2])
def grate(im):
    """The fire door: iron, a brass frame, and four slits like teeth with the fire behind them."""
    W,H=im.size; im.paste(MAT['iron'][0],(0,0,W,H)); g=MAT['gilt']
    for x in range(W): im.putpixel((x,0),g[1]); im.putpixel((x,H-1),g[2])
    for y in range(H): im.putpixel((0,y),g[0]); im.putpixel((W-1,y),g[0])
    for x in range(2,W-2,3): im.paste(EMB[0],(x,2,x+2,H-2)); im.paste(EMB[1],(x,H-4,x+2,H-2))
def tiled(im):   # enamel with a row of cream tiles
    grain('enamel',3,nails=False)['north'](im); W,H=im.size; y=H-5
    if H<12: return
    for x in range(0,W): im.paste(MAT['tile'][2 if x%5==4 else 0],(x,y,x+1,y+3))
    for x in range(2,W,5): im.putpixel((x,y+1),MAT['copper'][0])

def at(cubes,x,z):
    for c in cubes: c.o=(c.o[0]+x,c.o[1],c.o[2]+z)
    return cubes

def stove():
    P=PLATE; plain=lambda m,s=3: grain(m,s,nails=False); X=lambda s,a,w: a if s>0 else -a-w
    def leg(n,s,z): return Bone(n,'root',(12*s,9,z),[Cube((X(s,9,6),4,z-3),(6,7,6),'iron',plain('iron')),Cube((X(s,8,8),1,z-4),(8,4,8),'gilt'),Cube((X(s,7.5,9),0,z-(5.5 if z<0 else 3.5)),(9,2,9),'gilt')])
    def ice(n,s,z): return Bone(n,'root',(12*s,0,z),[Cube((X(s,5.5,13),0,z-6.5),(13,6,13),'ice',plain('ice')),Cube((X(s,8,9),5,z-4),(9,4,8),'ice',plain('ice',5)),Cube((X(s,17,5),0,z-2),(5,4,5),'ice',plain('ice',7))])
    def shell(n,s,back):
        return Bone(n,'body',(22*s,20,0),[Cube((X(s,20.5,4),9,-13),(4,22,26),'plate',PANEL),Cube((X(s,12.5,9),9,-20.5),(9,22,8),'plate',PANEL),Cube((X(s,.2,20),9,12.5),(20,22,9),'plate',PANEL),
            *[Cube((X(s,12,13),y,-21.2),(13,3,34),'steel') for y in(11,26)],*[Cube((X(s,14,3),y-.5,-22.4),(3,4,2),'plate',P) for y in(11,26)],Cube((X(s,23.6,3),16,-5),(3,8,10),'steel',{'east':lambda im:lamp(im,6,2),'west':lambda im:lamp(im,6,2)}),*back])
    return [Bone('root',None,Z),leg('leg_front_left',-1,-9),leg('leg_front_right',1,-9),leg('leg_back_left',-1,10),leg('leg_back_right',1,10),ice('ice_1',-1,-9),ice('ice_2',1,-9),ice('ice_3',-1,10),ice('ice_4',1,10),
     Bone('body','root',(0,8,0),tube(34,8,4,'iron',plain('iron'),low=True)+tube(42,11,19,'enamel',{s:tiled for s in SIDES},True,True)+tube(36,29.6,3,'enamel',plain('enamel',5),True)+tube(40,32,2,'gilt',plain('gilt'),True,True)+[
        Cube((-9,10.5,-21.6),(18,12,2),'gilt',plain('gilt',4)),Cube((-7,12,-21.8),(14,9,1),'iron',{'north':fire}),Cube((-1,20.5,-23),(2,2,2),'gilt')]),
     Bone('door','body',(0,12,-22),[Cube((-7.5,11.6,-23),(15,10,1),'iron',{'north':grate,'south':plain('iron')['north']}),Cube((-1,20.8,-24),(2,2,2),'gilt'),Cube((-6,11,-23.4),(3,2,2),'gilt'),Cube((3,11,-23.4),(3,2,2),'gilt')]),
     *faces('body',(0,27,-21),(-11,22.2,-21.35),MOODS),
     Bone('cheek_left','body',(-10,17,-20),[Cube((-15,13.5,-22.5),(6,7,5),'copper',plain('copper'))]),Bone('cheek_right','body',(10,17,-20),[Cube((9,13.5,-22.5),(6,7,5),'copper',plain('copper',4))]),
     Bone('chimney','body',(7,34,5),at(tube(10,33.5,10,'iron',plain('iron',6))+tube(12,34,2,'gilt',None,True)+tube(12,42,3,'gilt',None,True,True),7,5)),
     Bone('kettle','body',(-9,34,-2),at(tube(12,34,7,'copper',plain('copper',7),True),-9,-2)+[Cube((-12,41,-5),(6,2,6),'copper'),Cube((-10,43,-3),(2,2,2),'iron'),Cube((-18,37,-3.5),(4,2,3),'copper'),Cube((-20,38,-3.5),(3,4,3),'copper'),Cube((-3.6,36,-3),(3,2,2),'iron'),Cube((-1.6,36,-3),(2,6,2),'iron'),Cube((-4.6,41,-3),(4,2,2),'iron')]),
     shell('box_1',-1,[]),shell('box_2',1,[Cube((3,14,20.8),(9,12,1),'plate',{**P,'south':order})]),
     Bone('box_3','chimney',(7,44,5),[Cube((-1,42.5,-3),(16,8,16),'plate',PANEL),*[Cube((x,50.2,-2),(2,2,14),'steel') for x in(0,3.6,7.2,10.8)],Cube((0,41,-2),(14,2,14),'steel'),Cube((3,44,-3.8),(8,5,1),'plate',{**P,'north':lambda im:lamp(im,4,1)})])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

FEET=('leg_front_left','leg_front_right','leg_back_left','leg_back_right'); ICE=('ice_1','ice_2','ice_3','ice_4')
def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def feet(a,b,c,d): return dict(zip(FEET,(a,b,c,d)))
def door(a): return {'door':((a,0,0),)}
def cheeks(k): v=(None,None,(k,k,k)); return {'cheek_left':v,'cheek_right':v}
def pots(y=0,z=0,c=1,cz=0): return {'kettle':((0,0,z),(0,y,0)),'chimney':((0,0,cz),None,(2-c,c,2-c))}
def iced(k): return {n:(None,None,(k,)*3) for n in ICE}
REST=iced(0)
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    # It breathes, and the kettle's lid with it.
    b=lambda k,z=0:up(body((0,0,z),Z,(1+.03*k,1-.02*k,1+.03*k)),pots(.3*k,2*z,1-.03*k),cheeks(1+.06*k),door(-2-3*k))
    A('idle',2,'loop',[(0,b(0)),(.5,b(1),S),(.9,b(0),S),(1.1,up(b(.4),pots(1.6,-4,.94)),Q),(1.2,up(b(.3),pots(0,3)),IN),(1.5,b(1),S),(2,b(0),S)])
    st=lambda s,u:up(body((0,3*s,7*s),(-1*s,1.5*u,0)),pots(1.5*u,-6*s,1,-5*s),feet(((22*s,0,0),(0,max(0,-3*s)*(1-u),0)),((-22*s,0,0),(0,max(0,3*s)*(1-u),0)),((-22*s,0,0),(0,max(0,3*s)*(1-u),0)),((22*s,0,0),(0,max(0,-3*s)*(1-u),0))),door(-3))
    A('move',.8,'loop',[(0,st(1,0)),(.2,up(st(0,1)),S),(.4,st(-1,0),S),(.6,st(0,1),S),(.8,st(1,0),S)])
    # Cold and dark, a cough, and it lights.
    cold=up(body((-6,0,0),(0,-3,0),(1.03,.92,1.03)),door(0))
    A('spawn',2,'once',[(0,up(root(sc=(.01,)*3),cold)),(.25,up(root(sc=(1.1,.86,1.1)),cold),Q),(.4,cold,S),(.7,cold),(.8,up(body((10,0,0),Z,(1.04,1.03,1.04)),cheeks(1.3)),S),(.9,up(body((-14,0,0),(0,-1,0)),door(-70),pots(4,10)),IN),(1.05,up(cold,pots(0,-4)),S),(1.3,up(body((12,0,0),Z,(1.08,1.05,1.08)),cheeks(1.55)),S),(1.45,up(body((-14,0,0),(0,0,0),(.95,1.06,.95)),door(-95),pots(7,-14,1.2)),Q),(1.7,up(body((2,0,0)),door(-20),pots(0,4)),S),(2,{},S)],[('face_dizzy',0),('face_puff',.7),('face_wide',1.45),('face_mad',1.7)])
    # Coals: swallows deep, then up and out over the heads.
    gulp=lambda k,z=0:up(body((-4+16*k,0,z),(0,-2+1*k,0),(1+.1*k,1-.04*k,1+.1*k)),cheeks(1+.5*k),pots(0,3*z,1-.08*k),door(0))
    A('telegraph_embers',1,'hold',[(0,{}),(.3,gulp(.2),S),(.45,gulp(.6),Q),(.6,gulp(.4),S),(.75,gulp(.9),Q),*shaking(.8,.95,(gulp(1,2),gulp(1,-2))),(1,gulp(1.05))],[('face',0),('face_puff',.25)])
    spit=up(body((20,0,0),(0,2,0),(.92,1.12,.92)),door(-118),pots(8,-10,1.25,6),cheeks(.8),feet(((14,0,0),(0,2,0)),((14,0,0),(0,2,0)),Z,Z))
    A('attack_embers',.7,'once',[(0,gulp(1.05)),(.1,spit,Q),(.2,up(spit,body((16,0,0),(0,0,0),(.95,1.07,.95)),pots(4,8,1.1,-4)),S),(.3,spit,S),(.45,up(body((-5,0,0),(0,-1,0),(1.05,.95,1.05)),door(-60),pots(0,-4)),S),(.7,{},S)],[('face_wide',0),('face',.5)])
    hiss=lambda s:up(body((-12,0,1.4*s),(0,-1,-4),(.97,1,1.02)),door(-104+4*s),cheeks(.75),pots(2+s,5*s,1.06,3*s))
    A('telegraph_steam',.8,'hold',[(0,{}),(.55,up(gulp(1.1),body((14,0,0),(0,-1,3),(1.12,.97,1.1)),cheeks(1.75)),OUT),*shaking(.6,.75,(up(gulp(1.1,1.5),cheeks(1.85)),up(gulp(1.1,-1.5),cheeks(1.8)))),(.8,up(gulp(1.15),cheeks(1.9)))],[('face',0),('face_puff',.1)])
    A('attack_steam',.6,'once',[(0,up(gulp(1.15),cheeks(1.9))),(.05,hiss(0),IN),*shaking(.1,.4,(hiss(1),hiss(-1))),(.6,{},S)],[('face_mad',0),('face',.45)])
    # Up on its hind legs like a horse.
    rear=lambda z=0:up(root((34,0,z),(0,3,10)),body((4,0,0)),feet(((40,0,8),Z),((40,0,-8),Z),((-34,0,0),Z),((-34,0,0),Z)),pots(0,z*2,1,-3),door(-12))
    A('telegraph_stomp',1,'hold',[(0,{}),(.25,body((-6,0,0),(0,-3,0),(1.06,.9,1.06)),S),(.65,rear(0),OUT),(.8,rear(2),S),(.9,rear(-2),S),(1,rear(0),S)],[('face',0),('face_mad',.2)])
    flat=up(body((-6,0,0),(0,-4,0),(1.16,.82,1.16)),pots(9,14,1.12,-6),door(-40),feet((Z,(-3,0,-2)),(Z,(3,0,-2)),(Z,(-2,0,2)),(Z,(2,0,2))),cheeks(1.2))
    A('attack_stomp',.7,'once',[(0,rear(0)),(.1,flat,IN),(.25,up(flat,body((-2,0,0),(0,-1,0),(1.06,.94,1.06)),pots(2,-8)),S),(.35,up(flat,body((-3,0,0),(0,-2,0),(1.08,.92,1.08)),pots(0,3)),S),(.7,{},S)],[('face_mad',0),('face',.55)])
    A('strain',1,'loop',shaking(0,1,(up(body((6,0,2)),cheeks(1.4)),up(body((6,0,-2)),cheeks(1.45))),.1),[('face_puff',0)])
    y=lambda s:up(root((0,0,9*s)),body((8,0,5*s)),feet(((0,0,-20*s),Z),((0,0,-20*s),Z),((0,0,14*s),Z),((0,0,14*s),Z)),pots(2,-14*s),door(-50))
    A('yanked',.5,'loop',[(0,y(1)),(.25,y(-1),S),(.5,y(1),S)],[('face_wide',0)])
    # Frozen to the floor by all four feet, and the jacket pushed off by its own steam.
    ajar=lambda k:{'box_1':((0,0,7*k),(-5*k,1*k,0)),'box_2':((0,0,-7*k),(5*k,1*k,0)),'box_3':((0,0,-10*k),(1*k,4*k,0))}
    fz=lambda s,k:up(iced(1),body((-3,4*s,5*s),(0,-1.5,0),(1+.05*k,1-.04*k,1+.05*k)),pots(1+k,-8*s,1,-4*s),ajar(.8+.35*k),door(-88-10*k),cheeks(1+.2*k))
    A('stunned',2,'loop',[(0,fz(-1,0)),(.25,fz(-.6,1),S),(.5,fz(0,0),S),(.75,fz(.6,1),S),(1,fz(1,0),S),(1.25,fz(.6,1),S),(1.5,fz(0,0),S),(1.75,fz(-.6,1),S),(2,fz(-1,0),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,fz(-1,0)),*[(round(.05*n,2),up(fz(-1+n/18,n%2),body((-3,(-1)**n*n/6,(-1)**n*n/4),(0,-1.5,0),(1+.012*n,1-.005*n,1+.012*n)),cheeks(1+.04*n))) for n in range(1,19)],(1,up(iced(1.15),body((8,0,0),(0,2,0),(.9,1.16,.9)),pots(10,20,1.3),door(-120),ajar(2.2)),Q),
        (1.05,up(iced(0),body((8,0,0),(0,4,0),(.92,1.12,.92)),pots(9,0,1.2),door(-120),ajar(0))),(1.2,up(root(Z,(0,6,0)),pots(3,-10),door(-60)),S),(1.35,up(body((-5,0,0),(0,-3,0),(1.12,.88,1.12)),pots(0,6),door(-20)),IN),(1.5,{},S)],[('face_dizzy',0),('face_wide',.95),('face_mad',1.3)])
    # A cough, two, and up comes the wool. Then it glows.
    A('freed',4,'once',[(0,{}),(.4,up(gulp(.5),cheeks(1.3)),S),(.55,up(body((-12,0,0)),door(-60),pots(3,8)),IN),(.8,gulp(.3),S),(1.1,up(gulp(.9,3),cheeks(1.5)),S),(1.3,up(gulp(1.1,-3),cheeks(1.8)),S),(1.5,up(gulp(1.2),cheeks(2)),S),(1.6,up(body((-18,0,0),(0,0,-3),(.94,1.05,.94)),door(-118),pots(8,-16,1.25)),Q),(1.9,up(body((-10,0,0)),door(-80),pots(0,6)),S),(2.3,up(body((4,0,0),Z,(1.03,.98,1.03)),door(-10)),S),
        (2.7,up(body((4,-14,6),(0,0,0),(1.05,.97,1.05)),pots(1,-6),door(-14)),S),(3.1,up(body((4,14,-6),(0,0,0),(1.05,.97,1.05)),pots(1,6),door(-14)),S),(3.5,up(body((0,0,0),(0,0,0),(1.04,.97,1.04)),pots(1,0,.95)),S),(4,{},S)],[('face',0),('face_puff',.2),('face_wide',1.6),('face_glad',2.1)])
    sw=lambda s,k:up(body((0,0,6*s),(0,0,0),(1+.03*k,1-.02*k,1+.03*k)),pots(3*k,-10*s,1+.12*k,-6*s),door(-20-8*k),cheeks(1.15),feet((Z,(0,max(0,s*2.5),0)),(Z,(0,max(0,-s*2.5),0)),(Z,(0,max(0,s*2.5),0)),(Z,(0,max(0,-s*2.5),0))))
    A('happy',2,'loop',[(0,sw(0,0)),(.25,sw(.7,1),S),(.5,sw(1,0),S),(.75,sw(.7,1),S),(1,sw(0,0),S),(1.25,sw(-.7,1),S),(1.5,sw(-1,0),S),(1.75,sw(-.7,1),S),(2,sw(0,0),S)],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=stove(); deliver_big('boiler',b,plant(b,moves(),skip=ICE),[5,4,1.75],(512,512),EMB)
