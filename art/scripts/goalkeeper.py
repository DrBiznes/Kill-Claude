"""The Goalkeeper, The Rink's boss (docs/layers/cold_storage/README.md 4c).

    python3 art/scripts/goalkeeper.py      needs Pillow

All pads. It holds a piece of gray wall as its stick: box_1 on its left, box_2 on its right, box_3 in the middle. The mask comes down before every attack.
"""
from branch_kit import *

tones('jersey','C8503A','E27A60','93372A','D66450','93372A')
tones('pad','EFE6D2','FBF6E9','C4B89C','F6EFDF','C4B89C')
tones('navy','34506B','4D6E8E','22374B','40607C','22374B')
tones('gilt','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('mitt','8A5A34','AC7A4E','5F3B1F','9A6940','5F3B1F')

def quilt(im):   # a leg pad: rolls across, two red stripes, stitches down the sides
    b,l,d,_,_=MAT['pad']; W,H=im.size
    for y in range(H):
        for x in range(W): im.putpixel((x,y),d if y%5==4 else l if y%5==0 else b)
    for x in(1,W-2): [im.putpixel((x,y),MAT['jersey'][0]) for y in range(H) if y%5!=4]
def stripes(im):
    grain('jersey',5,nails=False)['north'](im); W,H=im.size
    if H>9: im.paste(MAT['pad'][0],(0,H-7,W,H-4)); im.paste(MAT['navy'][0],(0,H-6,W,H-5))
def bars(im):
    W,H=im.size; im.paste(CLEAR,(0,0,W,H)); b,l,d,_,_=MAT['gilt']
    for x in range(W):
        for y in range(H):
            if x in(0,W-1) or y in(0,H-1): im.putpixel((x,y),b)
            elif x%7==3: im.putpixel((x,y),l)
            elif y%6==3: im.putpixel((x,y),d)

def keeper_():
    P=PLATE; plain=lambda m,s=3: grain(m,s,nails=False); X=lambda s,a,w: a if s>0 else -a-w
    def leg(n,s):
        return Bone(n,'root',(9.5*s,17,0),[Cube((X(s,2,15),3,-12),(15,17,5),'pad',{**same(plain('pad')['north']),'north':quilt}),Cube((X(s,3.5,12),4,-8),(12,14,12),'navy',plain('navy',4)),Cube((X(s,5,9),2.4,-10),(9,3,16),'mitt',plain('mitt',5)),
            Cube((X(s,8.5,2),0,-14),(2,3,21),'gilt'),Cube((X(s,8.5,2),2,-16),(2,3,3),'gilt'),Cube((X(s,3,13),8,-12.6),(13,2,1),'mitt')])
    def panel_(seed):
        def f(im):
            slab(im); W,H=im.size
            if W>12 and H>12:
                for x in(2,W-4):
                    for y in(2,H-4): im.paste(MAT['steel'][0],(x,y,x+2,y+2)); im.putpixel((x,y),MAT['plate'][1])
                im.paste(MAT['concrete'][2],(5,H//2,W-5,H//2+1))
        return f
    def wall(n,x,extra=()): return Bone(n,'wall',(x+10,11,-20),[Cube((x,1,-22),(20,21,5),'concrete',same(panel_(x))),Cube((x-.2,21.4,-22.6),(20,3,6),'steel'),*[Cube((x+q,1.4,-23),(3,20,1),'plate',P) for q in(1,16)],*extra])
    catch=[Cube((-27.5,13,-6),(11,11,8),'mitt',plain('mitt',7)),Cube((-29,8,-7),(9,8,5),'mitt',plain('mitt',8)),Cube((-20.5,9,-7),(4,8,5),'mitt',plain('mitt',9)),Cube((-27.5,10,-8),(6,5,1),'gilt')]
    block=[Cube((17,14,-5),(9,9,8),'mitt',plain('mitt',7)),Cube((15.5,8,-8.5),(12,17,3),'pad',{**same(plain('pad')['north']),'north':quilt})]
    def limb(n,s,hand): return Bone(n,'body',(20*s,31,0),[Cube((X(s,15.5,12),25,-7),(12,10,14),'pad',plain('pad',6)),Cube((X(s,17,9),20,-5),(9,8,10),'jersey',plain('jersey',6)),*hand])
    return [Bone('root',None,Z),leg('leg_left',-1),leg('leg_right',1),
     Bone('body','root',(0,16,0),tube(34,13,5,'navy',plain('navy'),low=True)+tube(40,17,15,'jersey',{s:stripes for s in SIDES},True,True)+[Cube((-10,30.6,-14),(20,3,5),'pad',plain('pad',2))]),
     limb('arm_left',-1,catch),limb('arm_right',1,block),
     Bone('head','body',(0,32,0),tube(24,32,14,'cream',None,True,True)+tube(26,42.4,5,'jersey',plain('jersey',8),True,True)+[Cube((-10,47,-10),(20,2,20),'jersey',plain('jersey',9)),Cube((-3,48.6,-3),(6,4,6),'pad'),Cube((-13.2,36,-2),(2,8,5),'mitt'),Cube((11.2,36,-2),(2,8,5),'mitt')]),
     *faces('head',(0,38,-12),(-9,32.4,-12.4),ROSY),
     Bone('mask','head',(0,43.5,-12),[Cube((-11,31.6,-15),(22,14,0),'gilt',{'north':bars,'south':bars},['north','south']),*[Cube((x,31.6,-15),(0,14,4),'gilt',{'east':bars,'west':bars},['east','west']) for x in(-11,11)],Cube((-11,43.6,-15.4),(22,2,4),'gilt')]),
     Bone('wall','root',(0,12,-18),[Cube((-9,15,-16.8),(4,5,3),'steel'),Cube((5,15,-16.8),(4,5,3),'steel')]),
     wall('box_1',-31),wall('box_2',11),wall('box_3',-10,[Cube((-5,8,-23.6),(10,6,1),'plate',{**P,'north':lambda im:lamp(im,6,2)}),Cube((-4,5,-17.2),(8,9,1),'plate',{**P,'south':order})])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def head(x=0,y=0,z=0): return {'head':((x,y,z),)}
def legs(l=(Z,Z),r=(Z,Z)): return {'leg_left':l,'leg_right':r}
def wall_(rot=Z,pos=Z): return {'wall':(rot,pos)}
def mask(a): return {'mask':((a,0,0),)}
OPEN=100; REST={'arm_left':((34,0,-4),),'arm_right':((34,0,4),),'mask':((OPEN,0,0),)}
def squat(k): return {**body((-4*k,0,0),(0,-3*k,0),(1+.05*k,1-.08*k,1+.05*k)),**legs(((0,0,-14*k),(-2*k,0,0)),((0,0,14*k),(2*k,0,0)))}

def moves():
    M=Moves(tuple(ROSY),REST); A=M.add
    # From one skate to the other, the wall with it.
    i=lambda s,k:up(root(Z,(1.2*s,0,0)),body((0,0,2.5*s),(0,-k,0),(1+.012*k,1-.02*k,1+.012*k)),head(0,0,-2*s),wall_((0,0,-1.5*s),(0,.3*k,0)),mask(OPEN+2*k))
    A('idle',2,'loop',[(0,i(-1,0)),(.5,i(0,1),S),(1,i(1,0),S),(1.5,i(0,1),S),(2,i(-1,0),S)])
    # Short steps to the side, always square to the shot.
    a=lambda s:up(squat(.6),legs(((0,0,-16*s-6),(-2,1.5+1.5*s,0)),((0,0,-16*s+6),(2,1.5-1.5*s,0))),head(0,0,3*s),wall_((0,0,3*s),(-1.5*s,.8,0)),mask(OPEN+6*s))
    A('move',.6,'loop',[(0,a(1)),(.3,a(-1),S),(.6,a(1),S)])
    # Slides in on its knees out of the net, and taps the ice twice.
    knees=up(body((8,0,0),(0,-9,0)),{'leg_left':((70,0,-20),(0,-9,0)),'leg_right':((70,0,20),(0,-9,0))})
    tap=lambda y,x=0:wall_((x,0,0),(0,y,0))
    A('spawn',2,'once',[(0,up(root((0,180,0),(0,0,40),(.6,.6,.6)),knees,tap(2,-10))),(.5,up(root((0,180,0),(0,0,6)),knees,tap(2,-10)),Q),(.8,up(root((0,380,0)),squat(1),tap(1)),S),(1,up(root((0,360,0)),squat(.6),tap(9,8)),S),(1.1,up(root((0,360,0)),squat(1),tap(0)),IN),(1.35,up(root((0,360,0)),squat(.6),tap(9,8)),S),(1.45,up(root((0,360,0)),squat(1),tap(0)),IN),(2,root((0,360,0)),S)],[('face',0),('face_shout',1.05),('face_mad',1.5)])
    full=lambda s:up(root((0,s,0)),squat(.8))
    # The wall far back to its right, then once across.
    back=up(squat(.8),body((-4,-44,-4),(0,-2.4,0)),head(4,38,0),arms(44,0),wall_((0,-36,-8),(17,5,-4)),mask(0))
    thru=up(squat(1),body((-8,40,4),(0,-3,0)),head(4,-30,0),arms(50,0),wall_((0,40,6),(-16,2,-5)),mask(0))
    A('telegraph_clearance',.8,'hold',[(0,{}),(.15,up(squat(.4),mask(0)),Q),(.55,back,OUT),(.8,up(back,wall_((0,-40,-9),(19,6,-3))),S)],[('face',0),('face_mad',.15)])
    A('attack_clearance',.6,'once',[(0,up(back,wall_((0,-40,-9),(19,6,-3)))),(.05,up(squat(1),body((-8,0,0),(0,-3,0)),arms(56,0),wall_((-12,0,0),(0,0,-8)),mask(0))),(.1,thru,Q),(.3,up(thru,body((-7,44,5),(0,-3,0))),S),(.6,{},S)],[('face_shout',0),('face_mad',.4)])
    # Up over its head with it, and flat on the ice in front.
    high=lambda s:up(body((10,0,1.5*s),(0,2,0),(.97,1.05,.97)),head(-6),arms(158,-4),wall_((24,0,2*s),(0,35,9)),mask(0))
    flat=up(squat(1.3),body((-24,0,0),(0,-5,0)),head(14),arms(56,-6),wall_((-80,0,0),(0,-6,-9)),mask(0))
    A('telegraph_slam',1,'hold',[(0,{}),(.2,up(squat(1),mask(0),wall_(Z,(0,2,0))),S),(.65,high(0),OUT),*shaking(.7,.95,(high(1),high(-1))),(1,high(0))],[('face',0),('face_mad',.2)])
    A('attack_slam',.7,'once',[(0,high(0)),(.1,flat,IN),(.2,up(flat,wall_((-76,0,0),(0,-5,-9)))),(.4,flat,S),(.7,{},S)],[('face_shout',0),('face_mad',.5)])
    # The mitt behind its back, three pucks in it.
    load=up(squat(.6),body((6,34,0),(0,-2,0)),head(-2,-30,0),arm('left',-50,40),arm('right',40,8),wall_((0,14,10),(9,2,-7)),mask(0))
    let=up(squat(.8),body((-12,-30,0),(0,-3,0)),head(4,26,0),arm('left',96,14,20),arm('right',20,30),wall_((0,-10,14),(12,2,-8)),mask(0))
    A('telegraph_penalty',.8,'hold',[(0,{}),(.5,load,OUT),(.8,up(load,arm('left',-62,44),body((8,38,0),(0,-2,0))),S)],[('face',0),('face_mad',.2)])
    A('attack_penalty',.6,'once',[(0,up(load,arm('left',-62,44),body((8,38,0),(0,-2,0)))),(.1,let,IN),(.25,up(let,arm('left',84,20,30)),S),(.6,{},S)],[('face_shout',0),('face_mad',.4)])
    A('strain',1,'loop',shaking(0,1,(up(squat(1),wall_((0,0,3),(0,1.6,0))),up(squat(1.1),wall_((0,0,-3),(0,1.6,0)))),.1),[('face_mad',0)])
    y=lambda s:up(root((8,0,9*s)),body((0,0,6*s)),legs(((30*s,0,-12),Z),((-30*s,0,12),Z)),arm('left',90+40*s,40),arm('right',90-40*s,40),wall_((10,0,-14*s),(0,8,-3)),mask(60))
    A('yanked',.5,'loop',[(0,y(1)),(.25,y(-1),S),(.5,y(1),S)],[('face_dizzy',0)])
    # On its back in its own net, under its own wall, and as round as it is it can't get up.
    lie=lambda z,k:up(root((84,0,z),(0,18.2,0)),legs(((24*k-10,0,-16),Z),((-24*k-10,0,16),Z)),arm('left',70+16*k,54),arm('right',70-16*k,54),head(-14,0,-z),wall_((-6,0,z*.8),(0,-3,1.5+k*.8)),mask(46+8*k))
    A('stunned',2,'loop',[(0,lie(-7,0)),(.25,lie(-4,1),S),(.5,lie(0,0),S),(.75,lie(4,-1),S),(1,lie(7,0),S),(1.25,lie(4,1),S),(1.5,lie(0,0),S),(1.75,lie(-4,-1),S),(2,lie(-7,0),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,lie(-7,0)),*[(round(.05*n,2),up(lie(-7*(1-n/20)+(-1)**n*n/7,(-1)**n*n/14),wall_((-6-n/2,0,0),(0,-3,2+n/3)))) for n in range(1,19)],(1,up(lie(0,0),wall_((-14,0,0),(0,0,-12)),arms(100,40)),Q),(1.2,up(root((30,0,0),(0,8,0)),arms(80,40),wall_((-10,0,0),(0,6,-4)),mask(40)),Q),(1.35,up(squat(1.4),mask(0)),IN),(1.5,{},S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.3)])
    # Mask up, a big breath, and it holds the door open for you.
    hold_=up(body((-4,-22,0)),head(0,24,6),arm('left',88,64),arm('right',14,16),mask(OPEN))
    w=lambda s,a:up(root(Z,(1.5*s,0,0)),body((0,0,4*s)),head(0,0,-5*s),arm('left',150,24+a),arm('right',24,8))
    A('freed',3,'once',[(0,{}),(.3,up(body(Z,Z,(.96,1.05,.96)),mask(OPEN+14)),Q),(.7,up(body((4,0,0),(0,0,0),(1.08,1.02,1.08)),head(-10),arms(10,30),mask(OPEN)),S),(1.1,up(body((-6,0,0),Z,(.98,.98,.98)),head(8),arms(24,10)),S),(1.5,hold_,Q),(1.8,up(hold_,body((-18,-22,0)),head(-8,24,6)),S),(2.4,up(hold_,body((-18,-22,0)),head(-8,24,6))),(3,w(0,0),S)],[('face',0),('face_puff',.55),('face_glad',1)])
    A('happy',4,'loop',[(0,w(0,0))]+[(round(.25*n,2),w((0,.7,1,.7,0,-.7,-1,-.7)[n%8],18 if n%2 else 0),S) for n in range(1,17)],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=keeper_(); deliver_big('goalkeeper',b,plant(b,moves()),[5,4,1.75],(512,512))
