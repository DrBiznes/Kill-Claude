"""The Egg Timer, The Hourglass's boss (docs/BOSSES.md 26 and 27).

    python3 art/scripts/egg_timer.py      needs Pillow
"""
from boss_kit import *

tones('shell','D9713F','EE9A6B','A44E27','E2814F','A44E27')
tones('band','B65A30','D9713F','8A3F1E','C2653A','8A3F1E')
tones('birch','E6D3A8','F6E9C9','BFA878','EEDFB9','BFA878')
tones('brass','D9A63A','F6D47C','A0741C','E6B84E','A0741C')

CALM=["......................","......................","....###........###....","....###........###....","....###........###....","....###........###....","......................","................#.....","......##.......##.....","......##########......","......................","......................"]
MAD=["......................","...##............##...","....###........###....","....####......####....","....###........###....","....###........###....","......................",".......########.......","......#tttttttt#......","......#tttttttt#......",".......########.......","......................"]
SHOUT=["......................","...##............##...","....###........###....","....####......####....","....###........###....","......##########......",".....#tttttttttt#.....",".....#rrrrrrrrrr#.....",".....#rrrrrrrrrr#.....",".....#tttttttttt#.....","......##########......","......................"]
DOWN=["......................","....#####....#####....","...#wwwww#..#wwwww#...","...#wwwww#..#wwwww#...","...#w###w#..#w###w#...","...#w###w#..#w###w#...","....#####....#####....","......................","........######........","........#rrrr#........","........######........","......................"]
SMILE=["......................","......................","....###........###....","....###........###....","....###........###....","......................","...##............##...","....##..........##....",".....############.....",".......########.......","......................","......................"]
wide=lambda rows:[f'..{r}..' for r in rows]
MOODS={'face':CALM,'face_mad':MAD,'face_shout':SHOUT,'face_down':DOWN,'face_dizzy':wide(DIZZY),'face_glad':SMILE}

def timer():
    P=PLATE
    def wedges(im):   # a minute, a minute: so that one sees it turn
        W,H=im.size; grain('shell',4,nails=False)['north'](im)
        for x in range(3,W-2,9): im.paste(MAT['birch'][0],(x,max(0,H-4),x+2,H)); im.putpixel((x,H-1),MAT['birch'][2])
    W={f:wedges for f in SIDES}
    def digits(im):   # bars, like a clock's, that are no number
        P['north'](im); w,k=im.size; im.paste(h('17181C'),(2,2,w-2,k-2))
        for x,bars in ((4,'ladg'),(9,'rgl'),(15,'adr'),(20,'lgu')):
            for b in bars:
                im.paste(COLD,{'a':(x,2,x+3,3),'g':(x,4,x+3,5),'d':(x,k-3,x+3,k-2),'l':(x,2,x+1,k-2),'r':(x+2,2,x+3,5),'u':(x+2,4,x+3,k-2)}[b])
        im.paste(COLD,(13,3,14,4)); im.paste(COLD,(13,6,14,7))
    notch=[]
    for i in range(12):
        x,z=rim(42,30*i); notch.append(Cube((round(x-1.5,2),31.7,round(z-1.5,2)),(3,3,3),'birch'))
    px,pz=rim(38,40)
    def bell(n,s):
        X=lambda a,w: a if s>0 else -a-w
        return Bone(n,'dial',(13*s,43,0),[Cube((X(11.5,3),41,-1.5),(3,5,3),'birch'),Cube((X(8.5,9),45.5,-4.5),(9,4,9),'brass'),Cube((X(9.5,7),49.5,-3.5),(7,2,7),'brass'),Cube((X(12,2),51.5,-1),(2,2,2),'brass')])
    def clamp(n,s):
        X=lambda a,w: a if s>0 else -a-w
        return Bone(n,f'bell_{"right" if s>0 else "left"}',(13*s,47,0),[Cube((X(7.5,11),46.5,-5.5),(11,3,11),'plate',P),Cube((X(11,4),44,-6),(4,9,12),'plate',P),Cube((X(12,2),46.7,-7),(2,2,14),'steel')])
    feet=[Bone(n,'root',(x,5,0),[Cube((x-2.5,3,-2.5),(5,5,5),'brass'),Cube((x-5,0,-10),(10,4,14),'shell',grain('shell',7))]) for n,x in(('foot_left',-9),('foot_right',9))]
    strap=[Cube((x,40,-9),(2,3,18),'steel') for x in(-19.5,17.5)]+[Cube((-9,40,17.5),(18,3,2),'steel')]+[Cube((x,40.02,z),(5,3,5),'steel') for x in(-17.5,12.5) for z in(-13.5,8.5)]+[Cube((x,40.04,12.5),(6,3,6),'steel') for x in(-14,8)]+[Cube((x,40.04,-20),(5,3,7),'steel') for x in(-14,9)]
    belt=[c for c in tube(47,17,5,'plate',P,True,True)]+[Cube((-5,16,-25),(10,7,3),'steel',{'north':lambda im:im.paste(MAT['plate'][1],(2,2,8,5))}),*[Cube((x,16.2,-4),(2,7,8),'steel') for x in(-24.4,22.4)],Cube((-4.5,13,23),(9,11,1),'plate',{**P,'south':order})]
    return [Bone('root',None,Z),*feet,
     Bone('body','root',(0,8,0),tube(32,6,4,'cream',low=True)+tube(38,10,5,'cream',low=True)+tube(42,15,18,'cream',top=True,low=True)+notch),
     *faces('body',(0,28,-21),(-11,21.6,-21.4),MOODS),
     Bone('dial','body',(0,33,0),tube(38,33,6,'shell',W,True)+tube(33,39,3,'shell',W,True)+tube(25,42,2,'shell',None,True)+[Cube((round(px-2,2),33.6,round(pz-1.5,2)),(4,5,4),'brass'),Cube((round(px*.86-1.5,2),39,round(pz*.86-1.5,2)),(3,3,3),'brass')]),
     Bone('knob','dial',(0,44,0),[Cube((-3,43.5,-3),(6,3,6),'brass'),Cube((-1.5,46,-1.5),(3,3,3),'brass'),Cube((-7,48,-1.5),(5,6,3),'brass'),Cube((2,48,-1.5),(5,6,3),'brass'),Cube((-2,49,-1),(4,3,2),'brass')]),
     bell('bell_left',-1),bell('bell_right',1),clamp('box_1a',-1),clamp('box_1b',1),
     Bone('box_2','body',(0,37,-20),[Cube((-13,34.2,-27),(26,10,6),'plate',{**P,'north':digits}),Cube((-4,44.2,-26.5),(8,3,4),'plate',{**P,'north':lambda im:lamp(im,4,1)}),*strap]),
     Bone('box_3','body',(0,20,0),belt)]

# ---- Animations ---------------------------------------------------------------------------------------------------------

def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def dial(yaw=0,y=0): return {'dial':((0,yaw,0),(0,y,0))}
def knob(yaw=0,y=0): return {'knob':((0,yaw,0),(0,y,0))}
def bells(a): return {'bell_left':((0,0,a),),'bell_right':((0,0,a),)}
def feet(l=(Z,Z),r=(Z,Z)): return {'foot_left':l,'foot_right':r}
def moves():
    M=Moves(tuple(MOODS)); A=M.add
    # Once round in six seconds, a notch every half one.
    tick=[(0,up(dial(0),body()))]
    for i in range(12):
        t=.5*i; s=1 if i%2 else -1
        tick+=[(round(t+.4,2),up(dial(-30*i),body((0,0,-s))),S),(round(t+.45,2),up(dial(-30*i-36),body((0,0,s),(0,.4,0),(1.01,.99,1.01)),bells(6*s))),(round(t+.5,2),up(dial(-30*i-30),body((0,0,s) if i<11 else Z)))]
    A('idle',6,'loop',tick)
    A('move',.8,'loop',[(0,up(body((-2,0,0),(0,0,0),(1.02,.98,1.02)),feet(((14,0,0),(0,1.5,-3)),((-14,0,0),(0,2,3))))),(.2,up(body((-2,-6,-9),(-1.5,2,0)),feet((Z,Z),((8,0,0),(0,5,0))),dial(8),bells(-10)),S),(.4,up(body((-2,0,0),(0,0,0),(1.02,.98,1.02)),feet(((-14,0,0),(0,2,3)),((14,0,0),(0,1.5,-3)))),S),
        (.6,up(body((-2,6,9),(1.5,2,0)),feet(((8,0,0),(0,5,0)),(Z,Z)),dial(-8),bells(10)),S),(.8,up(body((-2,0,0),(0,0,0),(1.02,.98,1.02)),feet(((14,0,0),(0,1.5,-3)),((-14,0,0),(0,2,3)))),S)])
    A('spawn',2,'once',[(0,up({'root':(None,None,(.01,.01,.01))},dial(360))),(.2,up({'root':(None,None,(1.15,.8,1.15))},dial(360)),Q),(.35,up({'root':(None,None,(.95,1.08,.95))},dial(360)),S),(.5,up(dial(360),body(Z,Z,(1.04,.96,1.04)),knob(0,2)),S),
        *[(round(.5+.15*i,2),up(dial(360-60*i),body((0,0,3 if i%2 else -3)),knob(-90*i,2)),S) for i in range(1,7)],(1.5,up(dial(0),body(Z,(0,1,0),(.97,1.05,.97)),knob(-540,0)),Q),
        *[(round(1.55+.05*i,2),up(dial(0),body((0,0,(-1)**i*2),(0,1,0)),knob(-540),bells(24*(-1)**i))) for i in range(7)],(2,up(dial(0),knob(-540)),S)],[('face',0),('face_mad',.5),('face_shout',1.5),('face',1.95)])
    # The hand: wound the wrong way, then let go.
    go=lambda y,z:up(body((-3,0,z),(0,-.5,0),(1.03,.97,1.03)),dial(y),knob(40,1.5),bells(-24))
    back=up(body((10,0,0),(0,0,1)),dial(150),knob(40,1.5))
    A('telegraph_hand',1.1,'hold',[(0,{}),(.2,up(body((3,0,2)),dial(40)),Q),(.35,up(body((3,0,2)),dial(40))),(.5,up(body((7,0,-2)),dial(95),knob(20,1)),Q),(.65,up(body((7,0,-2)),dial(95),knob(20,1))),(.85,back,Q),(1,up(back,body((12,0,0),(0,0,1))),S),(1.1,go(150,0),IN)],[('face',0),('face_mad',.2)])
    A('attack_hand',1,'loop',[(0,go(150,0)),(.25,go(60,3)),(.5,go(-30,0)),(.75,go(-120,-3)),(1,go(-210,0))],[('face_shout',0)])
    toes=up(body((0,0,0),(0,5,0),(.95,1.06,.95)),feet(((-32,0,0),(0,4.4,0)),((-32,0,0),(0,4.4,0))),bells(8))
    A('telegraph_tick',1.1,'hold',[(0,{}),(.2,body(Z,Z,(1.06,.92,1.06)),S),(.7,toes,OUT),(.9,up(toes,body((0,0,2),(0,5,0),(.95,1.06,.95)))),(1.1,toes)],[('face',0),('face_mad',.3)])
    flat=up(body((-3,0,0),(0,-.5,0),(1.12,.86,1.12)),dial(-30),bells(-26))
    A('attack_tick',.9,'loop',[(0,toes),(.05,flat),(.15,up(flat,body((-2,0,0),(0,0,0),(1.03,.97,1.03)))),(.35,up(body(),dial(-30)),S),(.75,toes,S),(.9,toes)],[('face_shout',0),('face_mad',.35),('face_shout',.9)])
    squat=lambda k:body(Z,(0,-1.2*k,0),(1+.18*k,1-.28*k,1+.18*k))
    A('telegraph_hop',1.2,'hold',[(0,{}),(.2,squat(.4),OUT),(.35,squat(.25),S),(.55,squat(.7),OUT),(.7,squat(.55),S),(.95,squat(1),OUT),(1.2,squat(1.08))],[('face',0),('face_mad',.2)])
    A('attack_hop',.7,'once',[(0,squat(1.08)),(.1,up(body((-6,0,0),(0,4,0),(.86,1.24,.86)),feet(((-40,0,0),(0,2,1)),((-40,0,0),(0,2,1))),knob(0,2)),Q),(.4,up(body((0,0,0),(0,5,0),(.98,1.04,.98)),feet(((20,0,0),(-3,4,-2)),((20,0,0),(3,4,-2))),knob(90,3)),S),
        (.6,up(body((0,0,0),(0,3,0),(.94,1.1,.94)),feet((Z,(-2,1,0)),(Z,(2,1,0))),knob(90,1)),S),(.7,up(squat(1),bells(-22),knob(90)),IN)],[('face_shout',0)])
    A('telegraph_buzz',.8,'hold',[(0,{})]+[(round(.05+.05*i,2),up(bells((4+i)*(-1)**i),body((0,0,.1*i*(-1)**i),(0,0,0),(1+.004*i,1-.004*i,1+.004*i)))) for i in range(16)],[('face',0),('face_mad',.15)])
    b0=M.out['telegraph_buzz'][2]
    last=up(bells(-19),body((0,0,-1.5),Z,(1.06,.94,1.06)))
    A('attack_buzz',.6,'once',[(0,last),(.05,up(bells(10),body(Z,(0,1,0),(.96,1.06,.96))))]+[(round(.1+.05*i,2),up(bells(32*(-1)**i),body((0,7*(-1)**i,5*(-1)**(i//2)),(0,1,0),(1.03,1.03,1.03)),knob(12*(-1)**i,1))) for i in range(9)]+[(.6,{},S)],[('face_shout',0),('face',.55)])
    A('strain',1,'loop',shaking(0,1,(up(body((0,0,1.5)),bells(12)),up(body((0,0,-1.5)),bells(-12))),.1),[('face_mad',0)])
    kick=lambda s:up(body((-5,0,8*s),(0,1.5,0)),feet(((35*s,0,-22),(-4,3,0)),((-35*s,0,22),(4,3,0))),dial(14*s),bells(-16*s))
    A('yanked',.5,'loop',[(0,kick(1)),(.25,kick(-1),S),(.5,kick(1),S)],[('face_down',0)])
    # It hangs on its belt, and wriggles.
    stuck=lambda yaw,z,s=1:up(body((3,yaw,z),(0,1.5,0),(1+.02*s,1-.02*s,1+.02*s)),dial(-yaw*2),bells(-z))
    A('stunned',2,'loop',[(0,stuck(0,8)),(.25,stuck(7,6,-1),S),(.5,stuck(0,8),S),(.75,stuck(-7,6,-1),S),(1,stuck(0,8),S),(1.25,stuck(7,10,-1),S),(1.5,stuck(0,8),S),(1.75,stuck(-7,10,-1),S),(2,stuck(0,8),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,stuck(0,8)),*[(round(.05*i,2),up(body((3-3*i/16,0,8-8*i/16+(-1)**i*(1+i/4)),(0,1.5,0),(1+.006*i,1-.004*i,1+.006*i)),bells((-1)**i*2*i),dial((-1)**i*i/2))) for i in range(1,17)],(.95,up(body(Z,Z,(1.2,.76,1.2)),bells(-10)),S),(1,up(body(Z,(0,5,0),(.88,1.22,.88)),knob(0,4)),Q),
        (1.15,up(body((0,0,-4),(0,14,0),(.96,1.08,.96)),feet(((20,0,0),(0,11,0)),((20,0,0),(0,11,0))),dial(-90),knob(-90,3)),Q),(1.35,up(body(Z,Z,(1.12,.88,1.12)),dial(-180),bells(-20),knob(-180)),IN),(1.5,up(dial(-180),knob(-180)),S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.3),('face',1.45)])
    for b in('dial','knob'): M.out['break'][2][b]['rotation']=[(t,(x,2*y if t>1 else y,z),*e) for t,(x,y,z),*e in M.out['break'][2][b]['rotation']]
    M.out['hurt']=HURT
    # Down to nought, one clean ding, and a hop.
    run=[(0,{}),(.3,up(dial(-330),body(Z,Z,(1.05,.95,1.05))),S)]
    for i in range(11): run+=[(round(.4+.13*i,2),up(dial(-330+30*i),body((0,0,1.5*(-1)**i)))),(round(.46+.13*i,2),up(dial(-300+30*i),body((0,0,-1.5*(-1)**i),(0,.4,0)),bells(5*(-1)**i)))]
    A('freed',3,'once',[(round(round(t/.05)*.05,2),*r) for t,*r in run]+[(1.95,up(dial(0),body(Z,Z,(1.05,.94,1.05)))),(2,up(dial(0),body(Z,(0,1,0),(.95,1.08,.95)),{'bell_left':((0,0,34),),'bell_right':((0,0,-34),)},knob(0,3)),Q),(2.15,up(body(),{'bell_left':((0,0,-8),),'bell_right':((0,0,8),)}),S),(2.3,body(Z,(0,-1,0),(1.12,.84,1.12)),S),
        (2.5,up(body((0,0,5),(0,12,0),(.95,1.1,.95)),feet(((20,0,-14),(-1,10,0)),((20,0,14),(1,10,0))),knob(180,2)),Q),(2.7,up(body(Z,Z,(1.12,.86,1.12)),knob(360)),IN),(2.85,up(body(Z,Z,(.98,1.03,.98)),knob(360)),S),(3,knob(360),S)],[('face',0),('face_glad',1.95)])
    sway=lambda z,d:up(body((0,0,z),(z*.15,0,0)),dial(d),bells(-z))
    A('happy',4,'loop',[(0,sway(0,0)),(.9,sway(5,0),S),(1,sway(5,-30),Q),(1.9,sway(0,-30),S),(2,sway(0,0),Q),(2.9,sway(-5,0),S),(3,sway(-5,30),Q),(3.9,sway(0,30),S),(4,sway(0,0),Q)],[('face_glad',0)])
    A('death',.6,'hold',[(0,{'root':(None,None,ON)}),(.1,{'root':(None,None,(1.08,)*3)},Q),(.6,{'root':(None,None,OFF)},IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': deliver('egg_timer',timer(),moves(),[5,5,2],(512,512))
