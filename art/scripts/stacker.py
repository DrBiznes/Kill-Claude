"""The Stacker, Pull Request's boss (docs/BOSSES.md 24 and 25): a small wide tin clerk who is a chest of three drawers, with long arms. 3 x 4.

    python3 art/scripts/stacker.py      needs Pillow

It faces north. A brass stub sticks out of each side of the chest: the game puts the orange handle on the end of one or two of them.
Bolted on: box_1 the stamp where the left hand was, box_2 the lamp over its head, box_3 the gray filing frame round its drawers.
"""
from boss_kit import *

tones('pot','C8643C','E0875C','944526','D47049','944526')
tones('potdark','9C4A2C','B8603F','6E321C','A8522F','6E321C')
tones('birch','E6D3A8','F6E9C9','BFA878','EEDFB9','BFA878')
tones('brass','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('yellow','F2C53D','FFE38A','BB8F1C','F8D35C','BB8F1C')

def card(n):
    """A drawer's front: a brass card holder with a card in it, and as many marks as it is the how manyth."""
    def f(im):
        grain('birch',5+n,nails=False)['north'](im); W,H=im.size; x=W//2-6
        im.paste(MAT['brass'][2],(x,1,x+12,6)); im.paste(WHITE,(x+1,2,x+11,5))
        for i in range(n): im.paste(h('6A6D73'),(x+2+3*i,3,x+4+3*i,4))
    return {'north':f}
def lines(im):   # a ruled index card
    W,H=im.size; im.paste(WHITE,(0,0,W,H)); im.paste(h('9A3A2E'),(0,1,W,2))
    for y in range(4,H,3): im.paste(h('9DB6CC'),(0,y,W,y+1))
STUB={'north':(0,-1),'south':(0,1),'east':(1,0),'west':(-1,0)}

def clerk():
    P=PLATE
    # The chest: open at the front, and the three drawers fill it.
    chest=[Cube((-19,8,-11),(3,34,24),'pot',grain('pot',2,False)),Cube((16,8,-11),(3,34,24),'pot',grain('pot',3,False)),
        Cube((-16,8,10),(32,34,3),'potdark',grain('potdark',4)),Cube((-19,42,-12),(38,3,26),'birch',grain('birch',6)),Cube((-19,5,-12),(38,3,26),'birch',grain('birch',7)),
        *[Cube((-16,y,-10),(32,1,20),'potdark') for y in (18,29)],
        Cube((-9,45,-7),(18,3,14),'potdark')]
    drawers=[]
    for n,y in ((1,31),(2,20),(3,9)):
        drawers.append(Bone(f'drawer_{n}','body',(0,y,0),[Cube((-15.5,y-.5,-12),(31,10,2),'birch',card(n)),Cube((-4,y+1,-14),(8,2,2),'brass'),
            Cube((-14,y,-10),(2,7,18),'birch'),Cube((12,y,-10),(2,7,18),'birch'),Cube((-12,y,6),(24,7,2),'birch'),Cube((-12,y,-10),(24,1,16),'birch'),
            Cube((-10,y+1,-7),(20,5,1),'cream',{'north':lines,'south':lines})]))
    stubs=[]
    for side,(dx,dz) in STUB.items():
        # From the wall of the chest out to where the handle hangs, 28 from the middle.
        a=13 if dz else 19
        o=(-2+dx*0,24,(a if dz>0 else -28)) if dz else ((a if dx>0 else -28),24,-2)
        k=(4,4,28-a) if dz else (28-a,4,4)
        stubs.append(Cube(o,k,'brass'))
    legs=[Bone(n,'body',(x,8,-8),[Cube((x-4,1,-22),(8,7,15),'potdark',grain('potdark',8)),Cube((x-5,0,-28),(10,11,6),'brass')]) for n,x in (('leg_left',-10),('leg_right',10))]
    head=Bone('head','body',(0,47,2),[Cube((-13,47,-10),(26,17,18),'birch',grain('birch',9)),
        *[Cube((x,64,z),(9,3,1),'cream',{'north':lines,'south':lines}) for x,z in ((-11,-6),(-2,-1),(6,4))],
        Cube((-12,64,-8),(24,1,14),'potdark'),Cube((-5,50,-11),(10,2,1),'brass')])
    pencil=Bone('pencil','head',(14,57,0),[Cube((13,55,-9),(3,3,17),'yellow'),Cube((13,55,-12),(3,3,3),'birch'),Cube((14,56,-14),(1,1,2),'steel'),Cube((13,55,8),(3,3,3),'pot')])
    def arm_(n,s):
        X=lambda a,w: a if s>0 else -a-w
        c=[Cube((X(19,6),30,-4),(6,9,8),'brass'),Cube((X(23,6),13,-3),(6,20,6),'pot',grain('pot',10,False)),Cube((X(22.5,7),11,-3.5),(7,3,7),'brass'),
           Cube((X(23.5,5),0,-2.5),(5,12,5),'potdark',grain('potdark',11,False))]
        if s>0: c+=[Cube((X(21,10),-6,-5),(10,7,10),'birch'),*[Cube((X(21+4*i,2),-11,-4),(2,6,3),'birch') for i in range(3)]]
        return Bone(n,'body',(22*s,36,0),c)
    def pad(im):
        W,H=im.size; im.paste(RED,(0,0,W,H))
        for x in range(2,W-2,4): im.paste(h('6E1F1D'),(x,H//2-1,x+2,H//2+1))
    stamp=Bone('box_1','arm_left',(-26,2,0),[Cube((-32,-2,-6),(12,5,12),'plate',P),Cube((-29,3,-3),(6,6,6),'steel'),Cube((-34,-8,-8),(16,6,16),'plate',{**P,'north':lambda im:lamp(im,8,2)}),Cube((-33,-11,-7),(14,3,14),'steel',{'down':pad,'north':pad,'south':pad,'east':pad,'west':pad})])
    lampbone=Bone('box_2','head',(0,64,6),[Cube((-2,62,7),(4,16,4),'steel'),Cube((-2,75,-9),(4,4,18),'steel'),Cube((-7,72,-18),(14,8,11),'plate',{**P,'north':lambda im:lamp(im,10,4),'down':lambda im:lamp(im,10,7)}),Cube((-5,80,-16),(10,2,7),'plate',P)])
    frame=[*[Cube((x,4,-15),(4,43,3),'plate',P) for x in (-20,16)],*[Cube((-16,y,-15),(32,3,2),'plate',P) for y in (5,43)],
        Cube((-16,28,-15.5),(32,3,2),'steel',{'north':lambda im:lamp(im,10,1)}),Cube((-6,16,-16),(12,9,2),'plate',{**P,'north':order})]
    return [Bone('root',None,Z),
        Bone('body','root',(0,8,0),chest+stubs),*drawers,*legs,head,
        *faces('head',(0,56,-10),(-9,51,-10.2),MOODS),pencil,
        arm_('arm_left',-1),arm_('arm_right',1),stamp,lampbone,
        Bone('box_3','body',(0,25,-14),frame)]

MOODS=ROSY
def sn(t): return math.sin(2*math.pi*t)

# ---- Animations ---------------------------------------------------------------------------------------------------------

def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def head(rot=Z,pos=Z): return {'head':(rot,pos,ON)}
def draw(a=0,b=0,c=0): return {'drawer_1':(Z,(0,0,-a)),'drawer_2':(Z,(0,0,-b)),'drawer_3':(Z,(0,0,-c))}
def legs(l=0,r=0): return {'leg_left':((l,0,0),),'leg_right':((r,0,0),)}
# It sits: the hands rest on the pile in front of it.
REST=up(body(),head(),draw(),legs(),arms(18,6))
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    def calm(t,look=0): return up(body((0,0,1.2*sn(t)),(0,.6*sn(2*t),0)),head((2*sn(2*t+.2),look*sn(t),3*sn(t+.3))),draw(max(0,5*sn(t)),max(0,5*sn(t+.33)),max(0,5*sn(t+.66))),legs(5*sn(2*t),-5*sn(2*t)),
        arm('left',34+10*sn(2*t),6,-12),arm('right',34-10*sn(2*t),6,-12))
    A('idle',3,'loop',[(round(.15*i,2),calm(i/20)) for i in range(21)],[('face',0),('face_glad',1.8),('face',2.4)])
    A('move',3,'loop',[(round(.15*i,2),calm(i/20,30)) for i in range(21)])
    A('spawn',2,'once',[(0,up(body((60,0,0),(0,-40,24)),arms(160,10),head((-30,0,0)))),(.7,up(body((30,0,0),(0,-10,14)),arms(120,16),legs(-30,-10)),S),(1.2,up(body((-10,0,0),(0,3,0)),arms(40,30),head((10,0,0)),draw(6,0,0)),Q),
        (1.5,up(body((4,0,0),(0,-2,0),(1.08,.92,1.08)),draw(0,6,0)),IN),(1.75,up(body(Z,Z,(.96,1.05,.96)),draw(0,0,6)),S),(2,{},S)],[('face_shout',0),('face',1.3)])
    high=up(body((12,0,-6),(0,2,3)),arm('left',175,20),arm('right',30,40),head((-10,0,0)))
    down=up(body((-16,0,4),(0,-3,-3)),arm('left',62,-6),arm('right',20,50),head((12,0,0)),draw(6,6,6))
    A('telegraph_hammer',.9,'hold',[(0,{}),(.45,high,OUT),(.7,up(high,body((14,0,-7),(0,3,3))),S),(.9,up(high,arm('left',190,14)))],[('face',0),('face_mad',.2)])
    A('attack_hammer',.5,'once',[(0,up(high,arm('left',190,14))),(.15,down,IN),(.28,up(down,body((-12,0,3),(0,-2,-2))),Q),(.5,{},S)],[('face_shout',0),('face_mad',.3)])
    dig=up(body((-12,0,0),(0,-1,0)),draw(9,0,0),arm('right',70,-8,-20),arm('left',40,30),head((16,0,0)))
    cocked=up(body((10,0,6),(0,1,2)),draw(9,0,0),arm('right',-35,30),arm('left',70,30),head((-6,-10,0)))
    A('telegraph_pucks',.9,'hold',[(0,{}),(.3,dig,OUT),(.5,up(dig,arm('right',90,-12,-20)),S),(.9,cocked,OUT)],[('face',0),('face_mad',.45)])
    A('attack_pucks',.5,'once',[(0,cocked),(.15,up(body((-10,0,-6)),arm('right',165,16),arm('left',20,30),draw(9,4,0)),IN),(.3,up(body((-12,0,-6)),arm('right',120,4),draw(3,4,0)),OUT),(.5,{},S)],[('face_shout',0),('face',.35)])
    full=up(body((10,0,0),(0,1,3),(1.12,1.08,1.12)),draw(-1,-1,-1),arms(-20,36),head((14,0,0),(0,-1,0)))
    A('telegraph_gust',1.1,'hold',[(0,{}),(.6,up(full,body((6,0,0),(0,0,1),(1.06,1.04,1.06))),OUT),(1.1,full,S)],[('face',0),('face_puff',.4)])
    blow=lambda s:up(body((-10,0,1.5*s),(0,0,-2),(.96,.98,.96)),draw(11,11+s,11),arms(-30,50+4*s),head((-10,0,3*s)))
    A('attack_gust',3.2,'once',[(0,full),(.15,blow(1),IN),*[(round(.35+.25*i,2),blow((-1)**i),S) for i in range(11)],(3.2,{},S)],[('face_shout',0),('face',3.0)])
    # It reaches for a drawer in the wall and slams its own to say what is coming.
    wind=up(body((8,0,0),(0,1,0)),arms(130,45),draw(12,12,12),head((-8,0,0)))
    A('telegraph_shut',1.4,'hold',[(0,{}),(.4,wind,OUT),*[(round(.55+.14*i,2),up(wind,body((8,0,3*(-1)**i),(0,1,0)),arms(132+6*(-1)**i,45))) for i in range(5)],(1.4,up(wind,arms(140,60)),OUT)],[('face',0),('face_mad',.25)])
    clap=up(body((-12,0,0),(0,-1,-2),(1.08,.94,1.08)),arms(88,-4,-22),draw(-1,-1,-1),head((8,0,0)))
    A('attack_shut',.6,'once',[(0,up(wind,arms(140,60))),(.12,clap,IN),(.3,up(clap,arms(88,4,-10)),Q),(.6,{},S)],[('face_shout',0),('face_glad',.3)])
    A('strain',1,'loop',shaking(0,1,(up(body((0,0,1.5)),arms(20,14)),up(body((0,0,-1.5)),arms(16,10))),.1),[('face_mad',0)])
    A('yanked',.5,'loop',[(0,up(body((14,0,8),(0,2,0)),arms(150,40),legs(-30,25),draw(10,0,6))),(.25,up(body((14,0,-8),(0,2,0)),arms(130,60),legs(25,-30),draw(0,10,0)),S),(.5,up(body((14,0,8),(0,2,0)),arms(150,40),legs(-30,25),draw(10,0,6)),S)],[('face_shout',0)])
    # On its back on the floor, legs in the air, drawers hanging open and flapping.
    flat=lambda s:up(body((62,0,3*s),(0,2,6)),head((-22+3*s,6*s,0)),draw(10+2*s,6-2*s,9),legs(-28+10*s,-28-10*s),arms(20,70+6*s))
    A('stunned',2,'loop',[(round(.25*i,2),flat((0,1,0,-1)[i%4]),*([S] if i else [])) for i in range(9)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,flat(0)),*[(round(.05*i,2),up(body((62-3*i,0,(-1)**i*(1+i/3)),(0,2,6)),draw((i%3)*5,((i+1)%3)*5,((i+2)%3)*5),arms(30+i*3,60),legs(-20,-20))) for i in range(1,17)],
        (1,up(body((0,0,0),(0,10,0),(.9,1.18,.9)),arms(160,30),draw(12,12,12),legs(20,20)),Q),(1.25,up(body(Z,Z,(1.15,.84,1.15)),arms(30,40),draw(6,6,6)),IN),(1.5,{},S)],[('face_dizzy',0),('face_shout',.9),('face_mad',1.3)])
    M.out['hurt']=HURT
    # It feels the floor with both hands, looks behind, and lies down flat.
    pat=lambda l,r:up(body((-18,0,0)),arm('left',l,10),arm('right',r,10),head((20,0,0)))
    A('freed',3,'once',[(0,{}),(.4,pat(40,40),S),(.6,pat(66,40),S),(.8,pat(40,66),S),(1,pat(66,40),S),(1.2,pat(40,66),S),(1.5,up(body((0,35,0)),head((0,50,0)),arms(30,20)),S),(1.9,up(body((0,-35,0)),head((0,-50,0)),arms(30,20)),S),
        (2.3,{},S),(3,up(body((74,0,0),(0,0,8)),head((-34,0,0)),arms(10,75),legs(-12,-12),draw(4,3,5)),IN)],[('face',0),('face_glad',1.9)])
    lie=lambda s:up(body((74,0,0),(0,0,8),(1+.02*s,1-.02*s,1+.02*s)),head((-34,0,4*s)),arms(10,75+3*s),legs(-12+4*s,-12-4*s),draw(4+2*s,3,5-2*s))
    A('happy',4,'loop',[(0,lie(0)),(1,lie(1),S),(2,lie(0),S),(3,lie(-1),S),(4,lie(0),S)],[('face_glad',0)])
    A('death',.6,'hold',[(0,{'root':(None,None,ON)}),(.1,{'root':(None,None,(1.08,)*3)},Q),(.6,{'root':(None,None,OFF)},IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': deliver('stacker',clerk(),moves(),[6,7,3],(512,512))
