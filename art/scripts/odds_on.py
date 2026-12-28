"""Odds-On, the ranch's starter (docs/layers/frontier/README.md 5b): a tin jockey with a stopwatch for a chest and a starting pistol.

    python3 art/scripts/odds_on.py      needs Pillow

He is drawn in the saddle. His origin is where he sits, so his legs hang below it: y 0 is the top of the saddle.
"""
from clockwork_horse import *
tones('skin','E8B892','F5CFAF','BE8E68','EFC3A0','BE8E68')
tones('silk','2C5F9A','4F84BE','1D4473','3A70AC','1D4473')
tones('boot','33271F','4C3C31','1F1712','3E3027','1F1712')
MOODS=('face','face_sly','face_shout','face_wide','face_sad','face_glad')
ROWS={'face':["........","........",".##..##.",".##..##.","c......c","..###...","........"],
 'face_sly':["........","##....##",".##..##.",".#w..w#.","c......c","..#...#.","...###.."],
 'face_shout':["#......#",".##..##.",".#w..w#.","........","c.####.c","..#rr#..","..####.."],
 'face_wide':[".WW..WW.",".W#..#W.",".W#..#W.",".WW..WW.","........","..####..","..#rr#.."],
 'face_sad':["........","..#..#..",".#....#.",".##..##.","c.a..a.c","..####..",".#....#."],
 'face_glad':["........",".##..##.","#..##..#","........","c......c",".#rrrr#.","..####.."]}
KEY.update(W=h('FBF6EA'),a=h('8FC3DE'))
def quarters(im):   # silks: diamonds of cream on blue
    W,H=im.size
    for y in range(H):
        for x in range(W):
            if (abs(x%6-3)+abs(y%6-3))<2: im.putpixel((x,y),MAT['tin'][0])
def cap(im):
    W,H=im.size
    for y in range(H):
        for x in range(W):
            if (x*4//max(W,1))%2: im.putpixel((x,y),MAT['tin'][0])
def watch(im):   # the time it takes everybody else
    W,H=im.size; im.paste(h('F7F0DE'),(0,0,W,H))
    for p in((0,0),(W-1,0),(0,H-1),(W-1,H-1)): im.putpixel(p,MAT['brass'][0])
    for p in((2,2),(2,1),(3,2)): im.putpixel(p,S1)
    im.putpixel((2,3),MAT['silk'][0])
def rider():
    S4={k:quarters for k in SIDES}
    out=[Bone('root',None,Z),Bone('hips','root',(0,1,0),[Cube((-3,0,-2),(6,3,4),'tin')]),
     Bone('torso','hips',(0,2,0),[Cube((-3.5,3,-2),(7,8,4),'silk',S4),Cube((-2.5,5,-3),(5,5,1),'brass',{'north':watch}),Cube((-.5,10,-3),(1,1,1),'brass'),Cube((-2,11,-1.5),(4,1,3),'tin')]),
     Bone('head','torso',(0,12,0),[Cube((-4,12,-4),(8,7,8),'skin'),Cube((-4.5,14,-1),(9,2,2),'brass')]),
     Bone('cap','head',(0,18.5,0),[Cube((-4.5,18,-4.5),(9,3,9),'silk',{**{k:cap for k in SIDES},'up':cap}),Cube((-3,18,-8),(6,1,4),'silk'),Cube((-1,21,-1),(2,1,2),'brass')]),
     *faces('head',(0,15.5,-4),(-4,12,-4.06),ROWS)]
    for s,n in((-1,'left'),(1,'right')):
        x=5*s
        out+=[Bone(f'arm_{n}','torso',(x,10,0),[Cube((x-1.5,5.5,-1.5),(3,6,3),'silk')]),Bone(f'fore_{n}',f'arm_{n}',(x,6,0),[Cube((x-1,1.5,-1),(2,4,2),'tin'),Cube((x-1.5,-.5,-1.5),(3,2,3),'skin')]),
              Bone(f'leg_{n}','root',(3*s,1.5,0),[Cube((3*s-1.5,-5,-1.5),(3,7,3),'tin')]),Bone(f'shin_{n}',f'leg_{n}',(3*s,-4.5,0),[Cube((3*s-1.5,-10,-1.5),(3,6,3),'boot'),Cube((3*s-1.5,-10,-3.5),(3,2,2),'boot')])]
    out+=[Bone('pistol','fore_right',(5,.5,0),[Cube((4.5,-4.5,-1),(1,5,2),'brass'),Cube((4.4,-1,.5),(1,2,2),'leather')]),
          Bone('bang','pistol',(5,-5,0),[Cube((4,-7,-1),(2,2,2),'fire'),Cube((2,-6.5,-.5),(6,1,1),'white'),Cube((4.5,-9,-.5),(1,6,1),'white'),Cube((4.5,-6.5,-3),(1,1,6),'white')]),
          Bone('bale','torso',(0,6,-6),[Cube((-4,4,-9),(8,4,5),'trim',{'north':lambda im:im.paste(MAT['leather'][0],(1,0,2,4)),'up':lambda im:im.paste(MAT['leather'][0],(1,0,2,5))})])]
    return whole(out)

def rmoves():
    M=Moves(MOODS); A=M.add
    def T(x=0,y=0,z=0,pos=Z): return {'torso':((x,y,z),pos)}
    def H(x=0,y=0,z=0): return {'head':((x,y,z),)}
    def seat(y=0,x=0,z=0): return {'hips':((x,0,0),(0,y,z))}
    def legs(k=0): # k: how far he stands up in the stirrups
        return {n:v for s,m in((-1,'left'),(1,'right')) for n,v in((f'leg_{m}',((52-20*k,0,(40-4*k)*s),(0,k*2,0))),(f'shin_{m}',((-58+14*k,0,-32*s),)))}
    def fore(l,r=None): return {'fore_left':((l,0,0),),'fore_right':((l if r is None else r,0,0),)}
    rein=lambda k=0:up(arms(34+k,-4),fore(34))
    hide=up({'bang':(None,None,OFF)},{'bale':(None,None,OFF)}); cap_=lambda y=0,z=0:{'cap':((0,0,z),(0,y,0))}
    # He sits up and looks at his own stopwatch.
    def calm(t): return up(seat(),legs(),T(-2+1.5*sn(2*t)),H(-4+2*sn(2*t),14*sn(t)),rein(3*sn(2*t)),cap_(),hide)
    A('idle',2,'loop',[(round(.1*i,2),calm(i/20)) for i in range(21)],[('face',0),('face_sly',1.2)])
    def crouch(t,k=1,look=0): return up(seat(2*k+1.2*k*sn(t),0,-1),legs(k*(.8+.2*sn(t))),T(-38*k-4*sn(t)),H(34*k+3*sn(t),look),up(arms(66*k+16*sn(t),4),fore(20)),cap_(.6*max(0,sn(t))),hide)
    A('gallop',.5,'loop',[(round(.05*i,2),crouch(i/10)) for i in range(11)])
    # Looks back over his shoulder at you, and grins. Then flat down, both hands on his cap.
    def back(k): return up(seat(1.4),legs(.5),T(-20,-34*k,4*k),H(16,-96*k,0),arm('left',60,4),arm('right',46,34*k),fore(26,20),cap_(),hide)
    duck=up(seat(1,0,-2),legs(.4),T(-58),H(48),arms(120,-14),fore(52),cap_(),hide)
    A('rocket',1,'hold',[(0,crouch(0)),(.2,back(1),OUT),(.35,up(back(1),cap_(1.5,6))),(.5,back(1)),(.65,back(1)),(.85,duck,IN),(1,up(duck,T(-60)))],[('face',0),('face_sly',.15),('face_shout',.75)])
    fly=lambda i:up(duck,seat(1.4+.5*(-1)**i,0,-1),T(-56+2*(-1)**i),cap_(1.2+.8*(-1)**i,4*(-1)**i))
    A('boost',.4,'loop',[(round(.05*i,2),fly(i)) for i in range(9)],[('face_shout',0)])
    # A bale out of nowhere, over his head, and behind him.
    bale=lambda p,r=Z:{'bale':(r,p,ON)}
    A('telegraph_bale',1,'hold',[(0,crouch(0)),(.2,up(crouch(0),T(-46),arms(20,0),fore(10),bale((0,-5,-5))),S),(.35,up(seat(1.4),legs(.6),T(-14),H(10),arms(95,6),fore(10),cap_(),{'bang':(None,None,OFF)},bale((0,7,-9),(30,0,0))),Q),(.55,up(seat(2),legs(.8),T(6),H(4),arms(168,7),fore(10),cap_(),{'bang':(None,None,OFF)},bale((0,18,4),(60,0,0))),OUT),(.75,up(seat(2),legs(.8),T(8),H(6,-40),arms(170,7),fore(10),cap_(),{'bang':(None,None,OFF)},bale((0,18.5,4.5),(64,0,0)))),(1,up(seat(2),legs(.8),T(10),H(8,-70),arms(174,7),fore(14),cap_(),{'bang':(None,None,OFF)},bale((0,19,5.5),(70,0,0))),S)],[('face',0),('face_sly',.4)])
    M.out['telegraph_bale'][2]['bale']['scale']=[(0,OFF),(.15,OFF),(.2,ON,Q),(1,ON)]
    A('attack_bale',.4,'once',[(0,up(seat(2),legs(.8),T(10),H(8,-70),arms(174,7),fore(14),cap_(),{'bang':(None,None,OFF)},bale((0,19,5.5),(70,0,0)))),(.1,up(seat(2),legs(.9),T(24),H(10,-70),arms(205,6),fore(0),cap_(1),{'bang':(None,None,OFF)},{'bale':((120,0,0),(0,19,18),OFF)}),IN),(.4,crouch(0),S)],[('face_shout',0),('face',.3)])
    def reel(t): return up(seat(1,0,0),legs(.3),T(-10+14*cs(2*t),0,24*sn(t)),H(8,0,-20*sn(t)),up(arm('left',70+40*sn(t),30),arm('right',70-40*sn(t),30)),fore(30),cap_(1.5+1.5*cs(2*t),14*sn(t)),hide)
    A('overheat',.5,'loop',[(round(.05*i,2),reel(i/10)) for i in range(11)],[('face_wide',0)])
    # The start of a heat: up goes the pistol, and at 0.8 s it goes off.
    aim=lambda k=0,b=0:up(seat(),legs(),T(2+k),H(12,-10),arm('left',34,-4),arm('right',172+k,6),fore(34,4),cap_(),{'bale':(None,None,OFF)},{'bang':((0,0,40*b),None,(b,)*3 if b else OFF)})
    A('start',1.4,'once',[(0,calm(0)),(.35,aim(),OUT),(.75,aim(-3)),(.8,aim(-14,1.5),Q),(.95,aim(4,.9)),(1,aim(0)),(1.4,calm(0),S)],[('face',0),('face_shout',.75),('face',1.1)])
    def low(t): return up(seat(-.5),legs(),T(-24+2*sn(t)),H(-22+2*sn(t),4*sn(t)),arms(10,2),fore(12),cap_(-.3,-5),hide)
    A('beaten',2,'loop',[(round(.2*i,2),low(i/10),S) for i in range(11)],[('face_sad',0)])
    # The rocket is off. He looks at his pistol, remembers what it is for, and fires it into the air, twice.
    look=lambda k=0:up(seat(),legs(),T(-6),H(-22,-22+k),arm('left',34,-4),arm('right',62,-14),fore(34,60),cap_(),hide)
    def joy(t): return up(seat(1+1.4*abs(sn(t))),legs(.5+.3*abs(sn(t))),T(4+3*cs(2*t),8*sn(t)),H(8,-8*sn(t),6*sn(t)),arm('left',164,18+14*sn(2*t)),arm('right',168,8+6*sn(2*t)),fore(12,4),cap_(.8+.8*cs(2*t),6*sn(t)),hide)
    A('freed',4,'once',[(0,low(0)),(.5,up(low(0),H(-10,30)),S),(1,look(),S),(1.2,look(6),S),(1.4,look(-4),S),(1.8,look()),(2.15,aim(),OUT),(2.45,aim(-3)),(2.5,aim(-14,1.7),Q),(2.65,aim(5,1)),(2.7,aim()),(2.95,aim(-3)),(3,aim(-14,1.7),Q),(3.15,aim(5,1)),(3.2,aim()),(3.5,joy(.25),Q),(3.75,joy(.5),S),(4,joy(0),S)],[('face_sad',0),('face_wide',1),('face_glad',2.1)])
    A('happy',1.6,'loop',[(round(.1*i,2),joy(i/16)) for i in range(17)],[('face_glad',0)])
    M.out['hurt']=HURT
    return M.out
if __name__=='__main__':
    deliver_big('odds_on',rider(),rmoves(),[2,2.5,1],(128,128),(h('FFFDF2'),MAT['fire'][0],MAT['fire'][1]))
