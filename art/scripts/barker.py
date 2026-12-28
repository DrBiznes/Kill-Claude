"""The Barker of Few-Shot (docs/layers/frontier/README.md 5a): a tin showman on a rail, with a gray cabinet on his back. 2.8 x 4.2.

    python3 art/scripts/barker.py      needs Pillow

Four of his parts shoot: hat, megaphone, left hand, right hand. A target stands up on the part for the 1.0 s of its warning.
"""
from odds_on import *
from boss_kit import KEY
tones('blazer','F0E6D0','FBF6EA','C6B898','F5EDDC','C6B898')
tones('straw','E6C579','F5DDA0','B8923F','EDD08C','B8923F')
tones('glove','F4F1EA','FFFFFF','C9C4B8','FFFFFF','C9C4B8')
tones('teal','2E7F79','4BA39C','1D5954','3A918A','1D5954')
MOODS=('face','face_shout','face_wide','face_dizzy','face_sad','face_glad')
KEY.update(t=h('FBF6EA'),r=h('B8382E'))
ROWS={'face':["..............",".###......###.","...##....##...","..###....###..","..###....###..","..............","cc##########cc","cc#tt#tt#tt#cc","..#tt#tt#tt#..","...########..."],
 'face_shout':[".##........##.","...##....##...","..###....###..","..###....###..","..............","...########...","cc#tttttttt#cc","cc#rrrrrrrr#cc","..#rrrrrrrr#..","...########..."],
 'face_wide':["..####..####..",".#tttt##tttt#.",".#t##t##t##t#.",".#t##t##t##t#.","..####..####..","..............","....######....","....#rrrr#....","....######....",".............."],
 'face_dizzy':["..............",".#..#....#..#.","..##......##..","..##......##..",".#..#....#..#.","..............","cc..........cc","cc.#.##.##.#cc","....#..#..#...",".............."],
 'face_sad':["..............","...##....##...",".##........##.","...##....##...","..a##....##a..","..a........a..","..a..####..a..","....#....#....","...#......#...",".............."],
 'face_glad':["..............","..##......##..",".#..#....#..#.","..............","..............","cc##########cc","cc#tttttttt#cc","...#rrrrrr#...","....######....",".............."]}
def bulbs(im):   # a row of lamps round the edge
    W,H=im.size
    for x in range(1,W,3): im.putpixel((x,0),WH if x%2 else MAT['brass'][1]); im.putpixel((x,H-1),MAT['brass'][1] if x%2 else WH)
def striped(im):
    W,H=im.size
    for x in range(W):
        if x%4 in(1,2):
            for y in range(H): im.putpixel((x,y),shade(MAT['tinred'][0],1 if y<H-1 else .8))
def rings(im):
    W,H=im.size
    for x in range(W):
        for y in range(H):
            d=max(abs(x-W/2+.5),abs(y-H/2+.5)) if False else math.hypot(x-W/2+.5,y-H/2+.5)
            im.putpixel((x,y),(0,0,0,0) if d>W/2+.1 else WH if d<1.2 else MAT['tinred'][0] if d<2.4 else MAT['glove'][0] if d<3.6 else MAT['tinred'][0])
def wins(im):   # behind the doors: how the game was rigged
    W,H=im.size; im.paste(h('1D2023'),(0,0,W,H)); ImageDraw.Draw(im).ellipse((1,H//2-8,W-2,H//2+7),fill=MAT['tinred'][0]); ImageDraw.Draw(im).ellipse((4,H//2-5,W-5,H//2+4),fill=MAT['glove'][0]); ImageDraw.Draw(im).ellipse((7,H//2-2,W-8,H//2+1),fill=WH)
def grille(im):
    rivets(im); W,H=im.size
    for y in range(4,H-3,3): im.paste(MAT['steelbox'][2],(3,y,W-3,y+1))
def disc(n,parent,at,s=1):   # stands on its lower edge. s: -1 where the part is upside down when it aims
    x,y,z=at; f,g=('north','south') if s>0 else ('south','north'); return Bone(f'target_{n}',parent,(x,y,z),[Cube((x-4.5,y+1,z),(9,9,0),'glove',{f:rings},[f]),Cube((x-4.5,y+1,z+.2*s),(9,9,0),'steelbox',{g:lambda im:[im.putpixel((i,j),(0,0,0,0)) for i in range(9) for j in range(9) if math.hypot(i-4,j-4)>4.6]},[g]),Cube((x-.5,y,z-.3),(1,2,1),'steelbox')])
WHEELS=('wheel_1','wheel_2','wheel_3','wheel_4')
def barker():
    str_={k:striped for k in SIDES}
    b=[Bone('root',None,Z),Bone('cart','root',(0,6,0),[Cube((-13,5,-7),(26,7,14),'tinred',{k:bulbs for k in SIDES}),Cube((-14,12,-8),(28,1,16),'brass'),Cube((-6,13,-5),(12,2,10),'teal')])]
    for n,(x,z) in zip(WHEELS,((-8,-8.5),(8,-8.5),(-8,6.5),(8,6.5))): b.append(Bone(n,'cart',(x,4,z+1),ztube(8,z,2,'brass',{k:(lambda im:(im.paste(S2,(im.size[0]//2-1,0,im.size[0]//2+1,im.size[1])),im.paste(S2,(0,im.size[1]//2-1,im.size[0],im.size[1]//2+1)))) for k in('north','south')},x=x,y=4)))
    b+=[Bone('post','cart',(0,14,0),[Cube((-2.5,14,-2.5),(5,6,5),'steelbox',{k:(lambda im:[im.paste(MAT['steelbox'][2],(0,y,im.size[0],y+1)) for y in range(1,im.size[1],2)]) for k in SIDES})]),
        Bone('body','root',(0,20,0),[Cube((-9,19,-5),(18,17,10),'blazer',str_),Cube((-10,16,-6),(20,5,12),'blazer',str_),Cube((-4,19,-5.6),(8,17,1),'glove',{'north':lambda im:[im.putpixel((4,y),S1) for y in(6,10,14)]}),
             Cube((-6,19,-5.8),(2,17,1),'teal'),Cube((4,19,-5.8),(2,17,1),'teal'),Cube((-5,33,-7),(4,3,2),'tinred'),Cube((1,33,-7),(4,3,2),'tinred'),Cube((-1,33.5,-7.2),(2,2,2),'tinred'),Cube((-6,36,-5),(12,1,10),'glove'),Cube((-7,19,5),(14,16,3),'grey')]),
        Bone('head','body',(0,37,0),[Cube((-8,37,-7),(16,13,14),'skin'),Cube((X(1,8,1),42,-2),(1,4,4),'skin'),Cube((X(-1,8,1),42,-2),(1,4,4),'skin'),Cube((-1,42,-8),(2,2,1),'tinred')]),
        *faces('head',(0,43,-7),(-7,38.5,-7.06),ROWS),
        Bone('hat','head',(0,49.5,0),[Cube((-11,49,-10),(22,2,20),'straw'),Cube((-7,51,-7),(14,6,14),'straw',{k:(lambda im:im.paste(MAT['teal'][0],(0,2,im.size[0],5))) for k in SIDES})]),
        Bone('hat_lid','hat',(0,57,7),[Cube((-7,57,-7),(14,1,14),'straw')]),disc('hat','hat',(0,57.5,-7))]
    for s,n in((-1,'left'),(1,'right')):
        x=12*s
        b+=[Bone(f'arm_{n}','body',(x,34,0),[Cube((x-3,22,-3),(6,14,6),'blazer',str_)]),Bone(f'fore_{n}',f'arm_{n}',(x,23,0),[Cube((x-2.5,14,-2.5),(5,9,5),'blazer',str_),Cube((x-3,13,-3),(6,2,6),'glove')]),
            Bone(f'hand_{n}',f'fore_{n}',(x,13,0),[Cube((x-3.5,5,-2),(7,8,4),'glove',{'south':lambda im:im.paste(S1,(2,2,5,5))}),Cube((x-3.5,1,-2),(3,4,4),'glove'),Cube((x+.5,1,-2),(3,4,4),'glove'),Cube((x-5.5 if s>0 else x+3.5,8,-1.5),(2,4,3),'glove')])]
        b.append(disc(f'{n}_hand',f'hand_{n}',(x,2,2.4),-1))
    # The copied mistake: a third arm, only to hold the megaphone.
    b+=[Bone('megaphone','body',(-9,37,0),[Cube((-14,36,-1.5),(7,3,3),'teal'),Cube((-17,36,-1.5),(3,8,3),'teal'),Cube((-18,43,-4),(5,3,6),'glove'),*[c for i,(w,z,d,m) in enumerate(((4,-3,4,'brass'),(7,-8,5,'tinred'),(9,-12,4,'tinred'),(12,-14,2,'brass'))) for c in ztube(w,z,d,m,{'north':fill('2A2420')} if i==3 else None,x=-15.5,y=47)]]),disc('megaphone','megaphone',(-15.5,52,-12)),
        Bone('cabinet','body',(0,36,8),[Cube((-9.5,17,8),(19,25,9),'steelbox',{**{k:panel for k in SIDES},'south':wins}),Cube((-10.5,41,7),(21,2,11),'grey'),Cube((-10,15,8),(20,2,10),'grey'),Cube((-7,34,-5.9),(1,1,14),'grey'),Cube((6,34,-5.9),(1,1,14),'grey'),Cube((-2,43,11),(4,3,4),'dark',{k:(lambda im:im.paste(COLD,(1,0,3,2))) for k in SIDES})]),
        Bone('door_left','cabinet',(-9.5,30,17),[Cube((-9.5,17,17),(10,24,1),'steelbox',{'south':grille})]),Bone('door_right','cabinet',(9.5,30,17),[Cube((.5,17,17),(9,24,1),'steelbox',{'south':grille})])]
    return whole(b)

PARTS_=('hat','megaphone','left_hand','right_hand')
def bmoves(bones):
    M=Moves(MOODS); A=M.add
    B_=lambda x=0,y=0,z=0,pos=Z,sc=ON:{'body':((x,y,z),pos,sc)}; H=lambda x=0,y=0,z=0:{'head':((x,y,z),)}
    hat=lambda x=0,y=0,l=0,z=0:{'hat':((x,0,z),(0,y,0)),'hat_lid':((l,0,0),)}; mega=lambda y=0,x=0,p=Z:{'megaphone':((x,y,0),p)}
    doors=lambda a=0:{'door_left':((0,-a,0),),'door_right':((0,a,0),)}
    wh=lambda a:{n:((0,0,a),) for n in WHEELS}
    def T(**k): return {f'target_{p}':((88*(1-k.get(p,0)),0,0),None,(1,)*3 if k.get(p,0)>0 else OFF) for p in PARTS_}
    hand=lambda l=0,r=0:{'hand_left':((l,0,0),),'hand_right':((r,0,0),)}; fore=lambda l,r=None,o=0:{'fore_left':((l,0,o),),'fore_right':((l if r is None else r,0,-o),)}
    rest=up(hat(),mega(),doors(),wh(0),T(),hand(),{'cabinet':(Z,Z,ON),'cart':(Z,),'post':(Z,)})
    def calm(t): return up(rest,B_(2*sn(2*t),0,3*sn(t),(0,.6*sn(2*t),0)),H(0,10*sn(t),-4*sn(t)),arm('left',14+8*sn(t),12),arm('right',14-8*sn(t),12),fore(50+10*sn(2*t),50-10*sn(2*t)),hat(2*sn(2*t)),mega(3*sn(t)))
    A('idle',2,'loop',[(round(.1*i,2),calm(i/20)) for i in range(21)])
    # Along his rail, sideways. He tips after the cart.
    A('move',1,'loop',[(round(.05*i,2),up(calm(i/20),wh(-360*i/20),B_(0,0,8+2*sn(2*i/20),(0,.6*abs(sn(2*i/20)),0)),H(0,0,-6))) for i in range(21)])
    # What each part does while its target stands on it, and as the cork goes.
    def aim(p,k=1,j=0,kick=0):
        base=up(rest,B_(-4*k),arms(14,12),fore(50))
        if p=='hat': q=up(base,B_(8*k,0,0),H(14*k-20*kick,0,0),hat(-2+j-6*kick,1.5*k,70*k+50*kick),arms(26*k,50),fore(50))
        elif p=='megaphone': q=up(base,B_(-6*k+12*kick,0,0),H(4*k,-10*k,0),{'megaphone':((3*j,-8*k,0),(11*k,-6*k,-8*k-3*kick),(1+.02*j+.14*kick,)*3)},arms(30,40),fore(60))
        else:
            s=p.split('_')[0]; o='left' if s=='right' else 'right'; sg=1 if s=='right' else -1
            q=up(base,B_(-2+10*kick,14*sg*k,0),H(0,-12*sg*k,0),arm(s,88*k+j+22*kick,8),arm(o,20,24),{f'fore_{s}':((4+10*kick,0,0),),f'fore_{o}':((70,0,0),)},{f'hand_{s}':((86*k+j,0,0),),f'hand_{o}':((0,0,0),)})
        return up(q,T(**{p:1}))
    for p in PARTS_:
        ks=[(0,up(calm(0)))]; first=up(aim(p,1),T(**{p:0}))
        ks+=[(.2,up(first,{f'target_{p}':((88,0,0),None,(.05,)*3)}),OUT),(.3,up(aim(p,1.05),T(**{p:1.12})),Q),(.4,aim(p,1),S)]
        ks+=[(round(.4+.05*i,2),aim(p,1,1.2*(-1)**i*(i/12))) for i in range(1,12)]+[(1,aim(p,1))]
        A(f'telegraph_{p}',1,'hold',ks,[('face',0),('face_shout',.6 if p!='megaphone' else .3)])
        A(f'attack_{p}',.5,'once',[(0,aim(p)),(.05,aim(p,.95,0,1),Q),(.2,up(aim(p,.9,0,.1),T(**{p:.4})),S),(.3,up(aim(p,.6),T(**{p:0}))),(.5,calm(0),S)],[('face_shout',0),('face',.3)])
        # Hit in time: the target claps down, and the cork stays in.
        A(f'hit_{p}',.5,'once',[(0,aim(p)),(.05,up(aim(p,1),{f'target_{p}':((30,0,0),None,ON)},B_(12,0,6)),Q),(.12,up(aim(p,.8),T(**{p:0}),{f'target_{p}':((88,0,0),None,ON)},B_(14,0,8),H(10,0,-14)),IN),(.25,up(aim(p,.6),T(),B_(-6,0,-4),H(-6,0,6)),S),(.5,calm(0),S)],[('face_wide',0),('face',.4)])
    # Every fourth hit: the cabinet jams, swings him round, and its doors fly open.
    def turned(a,d,j=0): return up(rest,B_(0,a,2*j,(0,0,0)),H(0,-min(a,70) if a<=180 else 0,0),arms(30,40),fore(60),doors(d+4*j),hat(0,1*abs(j)))
    ks=[(0,calm(0)),(.15,up(turned(-14,0),H(0,10,0)),S),(.4,turned(188,0),OUT),(.45,turned(180,0),S),(.55,turned(180,128),Q),(.65,turned(180,112),S)]+[(round(.75+.1*i,2),turned(180,114,(-1)**i*.7)) for i in range(18)]+[(2.55,turned(180,114),S),(2.65,turned(180,0),IN),(2.7,turned(180,4)),(2.95,turned(352,0),S),(3,up(calm(0),B_(0,360,0)),S)]
    A('cabinet_open',3,'once',ks,[('face',0),('face_wide',.15)])
    # The mark is reached. The cabinet works itself loose and goes over backwards.
    cab=lambda r,p,s=ON:{'cabinet':(r,p,s)}
    A('break',2,'once',[(0,calm(0))]+[(round(.05*i,2),up(rest,B_(3*(-1)**i,0,3*(-1)**(i//2)),H(-6*(-1)**i),arms(60,40+10*(-1)**i),fore(40),hat(0,1),cab((4*(-1)**i,0,3*(-1)**(i//2)),(0,0,.5)))) for i in range(1,15)]+[(.8,up(rest,B_(-30),H(-10),arms(110,30),fore(30),hat(10,3),cab((30,0,0),(0,2,6))),OUT),(1.05,up(rest,B_(-14),H(-4),arms(80,30),fore(40),hat(),cab((110,0,20),(0,-12,26))),IN),(1.15,up(rest,B_(-4),H(),arms(40,30),fore(40),hat(),cab((90,0,8),(0,-21,30))),IN),(1.5,up(rest,B_(),H(0,-30),arms(20,20),fore(40),hat(),cab((90,0,8),(0,-21,30)))),(1.7,up(rest,B_(),H(0,-30),arms(20,20),fore(40),hat(),cab((90,0,8),(0,-21,30),OFF)),IN),(2,up(calm(0),cab(Z,Z,OFF)),S)],[('face_dizzy',0),('face_wide',.8),('face',1.7)])
    off_=cab(Z,Z,OFF)
    # He counts what everybody scored on his fingers, finds that it is a lot, and throws his hat.
    def joy(t): return up(rest,off_,B_(3*cs(2*t),0,7*sn(t),(0,1.2*abs(sn(t)),0)),H(4,0,-8*sn(t)),arm('left',24,34+10*sn(2*t)),arm('right',156,30-14*sn(2*t)),fore(70,14),hat(0,1.5*abs(sn(t)),0,6*sn(t)),mega(6*sn(t),0))
    count=lambda k:up(rest,off_,B_(-8),H(-14,8*k),arm('left',62,-22),arm('right',62+8*k,-22),fore(34,34+10*k),hand(0,-20*k))
    A('freed',4,'once',[(0,up(calm(0),off_)),(.4,count(0),S),(.6,count(1),S),(.8,count(0),S),(1,count(1),S),(1.2,count(0),S),(1.4,count(1),S),(1.7,up(rest,off_,B_(8),H(10),arms(30,50),fore(60),hat(0,2)),OUT),(2.1,up(rest,off_,B_(8),H(10),arms(30,50),fore(60),hat())),(2.3,up(rest,off_,B_(-10,0,0,(0,-1.5,0)),H(-8),arms(70,10),fore(90),hat()),S),(2.6,up(rest,off_,B_(8,0,0,(0,2,0)),H(16),arm('left',30,40),arm('right',170,16),fore(70,6),hat(0,22,0,180)),OUT),(2.8,up(rest,off_,B_(6,0,0,(0,1,0)),H(18),arm('left',30,40),arm('right',166,20),fore(70,8),hat(0,24,0,280))),(3.1,up(rest,off_,B_(),H(4),arm('left',26,36),arm('right',150,28),fore(70,14),hat(0,0,0,360)),IN),(3.2,up(rest,off_,B_(-3,0,0,(0,-1,0)),H(-4),arm('left',26,36),arm('right',150,28),fore(70,14),hat(0,-.6,0,360)),Q),(3.6,up(joy(0),hat(0,0,0,360)),S),(4,up(joy(0),hat(0,0,0,360)))],[('face_sad',0),('face',.4),('face_wide',1.6),('face_glad',2.4)])
    A('happy',2,'loop',[(round(.1*i,2),joy(i/20)) for i in range(21)],[('face_glad',0)])
    # Up out of the counter like a jack in a box.
    low=up(rest,{'body':(Z,(0,-13.5,0),(.55,.25,.55)),'post':(None,None,(1,.2,1))},arms(0,2),fore(0),H())
    A('spawn',1.6,'once',[(0,up(low,{'root':(None,None,(.9,.05,.9))})),(.3,up(low,{'root':(None,None,ON)}),OUT),(.6,low),(.8,up(rest,B_(-4,0,0,(0,6,0),(.94,1.14,.94)),H(8),arm('left',30,30),arm('right',150,24),fore(60,10),hat(0,7)),OUT),(1,up(rest,B_(5,0,0,(0,-1.5,0),(1.05,.92,1.05)),H(-6),arm('left',30,40),arm('right',120,40),fore(60,30),hat(0,-.5)),IN),(1.2,up(rest,B_(-2,0,0,(0,.6,0)),H(2),arms(90,40),fore(50),hat()),S),(1.6,calm(0),S)],[('face_dizzy',0),('face_shout',.7),('face',1.2)])
    ends(M,lambda sc=ON,**k:up(calm(0),{'root':(None,None,sc)}))
    return plant(bones,M.out,skip=('cabinet','door_left','door_right'))
if __name__=='__main__':
    b=barker(); deliver_big('barker',b,bmoves(b),[4,5,2],(256,256),(h('FFFDF2'),))
