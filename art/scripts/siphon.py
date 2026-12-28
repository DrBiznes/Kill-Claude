"""The Siphon, boss of The Pump House (docs/layers/cache/README.md, its section).

    python3 art/scripts/siphon.py      needs Pillow

A happy round pump with a hose for a nose. The gray drain box round its middle: box_1 its left half, box_2 its right half, box_3 the grate in front.
hose_1 to hose_4 and bell bend the hose; skin_1 to skin_4 only swell. The barrel shows in `stunned` and `break`.
"""
from branch_kit import *

tones('azure','4680B8','7DB2E0','2F5B8A','5A93C9','2F5B8A')
tones('gilt','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('rubber','6B4A3C','93695A','482F26','7C584A','482F26')
tones('cherry','CF4A3C','F08370','97301F','DE5F50','97301F')
tones('cream','EFE4CA','FBF5E4','C9BB9A','F5ECD6','C9BB9A')
tones('oak','A9713F','CC9760','7A4C26','B98250','7A4C26')
def face(eyes,low): return [('.'*((24-len(r))//2)+r).ljust(24,'.') for r in eyes+low]
E={'calm':["..................","..###........###..","..##w........w##..","..###........###..","..###........###.."],
   'mad':["##..............##",".###..........###.","..####......####..","..##w........w##..","..###........###.."],
   'wide':[".####........####.",".#ww#........#ww#.",".#w##........##w#.",".#ww#........#ww#.",".####........####."],
   'puff':["..................",".##............##.","...##........##...",".##............##.",".................."],
   'dizzy':[".#...#......#...#.","..#.#........#.#..","...#..........#...","..#.#........#.#..",".#...#......#...#."],
   'glad':["..................","...##........##...","..#..#......#..#..",".#....#....#....#.",".................."]}
SMILE=["........................",".ccc................ccc.",".ccc................ccc.",".ccc#..............#ccc.","....##............##....",".....###........###....."]
SAD=["........................",".ccc................ccc.",".ccc................ccc.",".ccc.###........###.ccc.","....##............##....","....#..............#...."]
BIG=["........................","cccc................cccc","ccccc..............ccccc","ccccc..............ccccc","ccccc..............ccccc",".cccc..............cccc."]
MOODS={'face':face(E['calm'],SMILE),'face_mad':face(E['mad'],SAD),'face_wide':face(E['wide'],SAD),'face_puff':face(E['puff'],BIG),'face_dizzy':face(E['dizzy'],SAD),'face_glad':face(E['glad'],SMILE)}
def dial(im):
    W,H=im.size; im.paste(MAT['cream'][1],(0,0,W,H)); d=h('6B4A3C')
    for x,y in((1,H//2),(2,2),(W//2,1),(W-3,2),(W-2,H//2)): im.putpixel((x,y),d)
    im.paste(MAT['cherry'][0],(W-3,H//2+1,W-1,H//2+2))
def grating(im):
    W,H=im.size; im.paste(MAT['plate'][0],(0,0,W,H)); k=h('17181C')
    for y in range(2,H-1,3): im.paste(k,(2,y,W-2,y+2)); im.paste(MAT['plate'][2],(2,y+1,W-2,y+2))
    for x in(0,W-1): im.paste(MAT['plate'][1],(x,0,x+1,H))
def staves(im):
    W,H=im.size; grain('oak',5,nails=False)['north'](im)
    for x in range(3,W,4): im.paste(MAT['oak'][2],(x,0,x+1,H))
def hollow(im):
    W,H=im.size; im.paste(MAT['gilt'][0],(0,0,W,H)); im.paste(MAT['gilt'][2],(1,1,W-1,H-1)); im.paste(h('2A1712'),(2,2,W-2,H-2)); im.paste(h('120A08'),(4,4,W-4,H-4))

HY=30; SEG=[(-18,-25),(-24.5,-32),(-31.5,-38),(-37.5,-44)]
def pump():
    P=PLATE; pl=lambda m,s=3: grain(m,s,nails=False); X=lambda s,a,w: a if s>0 else -a-w; band={s:pl('gilt',6)['north'] for s in SIDES}
    def leg(n,s): return Bone(f'leg_{n}','root',(9*s,8,0),[Cube((X(s,6,6),3,-3),(6,7,6),'azure',pl('azure',4)),Cube((X(s,4.5,9),0,-7),(9,4,12),'gilt',pl('gilt',7)),Cube((X(s,5.5,7),3,-5),(7,1,8),'gilt')])
    def valve(n,s): return Bone(f'valve_{n}','body',(20*s,34,0),[Cube((X(s,18,5),32.5,-1.5),(5,3,3),'gilt'),Cube((X(s,21.5,2),28,-1),(2,12,2),'cherry'),Cube((X(s,21.55,2),33,-6),(2,2,12),'cherry'),*[Cube((X(s,21.3,2),y,-4),(2,2,8),'cherry') for y in(27,39)],*[Cube((X(s,21.35,2),30,z),(2,8,2),'cherry') for z in(-7,5)],Cube((X(s,23,2),32.8,-1.2),(2,2,2),'gilt')])
    def half(n,s):
        c=[Cube((X(s,18.6,4),10,-13),(4,16,26),'plate',PANEL),Cube((X(s,11,9),10.1,-19),(9,16,7),'plate',PANEL),Cube((X(s,11,9),10.1,12),(9,16,7),'plate',PANEL),Cube((X(s,.1,12),10,17.4),(12,16,4),'plate',PANEL),
           Cube((X(s,18,6),24.6,-13.5),(6,2,27),'steel'),Cube((X(s,18,6),9.4,-13.5),(6,2,27),'steel'),Cube((X(s,12,8),25,-20),(8,2,7),'steel'),Cube((X(s,12,8),9,-20),(8,2,7),'steel'),Cube((X(s,22,2),14,-5),(2,8,10),'steel',{'east':lambda im:lamp(im,6,2),'west':lambda im:lamp(im,6,2)}),
           *[Cube((X(s,9,4),y,-22),(4,4,4),'steel') for y in(11,21)]]
        if s>0: c.append(Cube((2,13,21),(8,10,1),'plate',{**P,'south':order}))
        return Bone(n,'body',(20*s,18,8),c)
    hose=[]
    for i,(a,b) in enumerate(SEG):
        w=12-i; n=f'hose_{i+1}'; hose.append(Bone(n,f'hose_{i}' if i else 'body',(0,HY,a),[]))
        hose.append(Bone(f'skin_{i+1}',n,(0,HY,(a+b)/2),[Cube((-w/2,HY-w/2,b+1.5),(w,w,a-b-2),'rubber',pl('rubber',3+i)),Cube((-w/2+1,HY-w/2-1,b+2),(w-2,w+2,a-b-3),'rubber',pl('rubber',8+i)),Cube((-w/2-1,HY-w/2+1,b+2.1),(w+2,w-2,a-b-3),'rubber',pl('rubber',12+i)),Cube((-w/2-.6,HY-w/2-.6,b),(w+1,w+1,2),'gilt',pl('gilt',i+4))]))
    return [Bone('root',None,Z),leg('left',-1),leg('right',1),
     Bone('body','root',(0,8,0),tube(28,8,4,'azure',pl('azure',4),low=True)+tube(36,11.8,17,'azure',pl('azure',5),True,True)+tube(39,28.4,3,'gilt',band,True,True)+tube(37,31.2,11,'azure',pl('azure',6),True,True)+tube(30,42,4,'azure',pl('azure',7),True)+tube(22,45.8,2,'gilt',pl('gilt'),True)+[Cube((-7,HY-7,-19.6),(14,14,3),'gilt',pl('gilt',8)),Cube((-8,HY-5,-19.4),(16,10,3),'gilt',pl('gilt',9))]),
     *faces('body',(0,38,-18),(-12,31.6,-19),MOODS),
     *hose,
     Bone('bell','hose_4',(0,HY,-43.5),[Cube((-6,HY-6,-47),(12,12,4),'gilt',pl('gilt',10)),Cube((-7.5,HY-7.5,-50),(15,15,4),'gilt',{**pl('gilt',11),'north':hollow}),Cube((-8.5,HY-5,-49.6),(17,10,3),'gilt'),Cube((-5,HY-8.5,-49.6),(10,17,3),'gilt')]),
     Bone('barrel','bell',(0,HY,-50),[Cube((-6,HY-6,-61),(12,12,16),'oak',{**pl('oak'),'east':staves,'west':staves}),Cube((-7,HY-5,-59),(14,10,13),'oak',pl('oak',6)),Cube((-5,HY-7,-59),(10,14,13),'oak',pl('oak',7)),*[Cube((-7.4,HY-5.4,z),(15,11,2),'steel') for z in(-57,-52)],*[Cube((-5.4,HY-7.4,z),(11,15,2),'steel') for z in(-57,-52)]]),
     valve('left',-1),valve('right',1),
     Bone('stand','body',(0,47,2),[Cube((-3,46,-1),(6,4,6),'gilt',pl('gilt',12)),Cube((-1.5,49,.5),(3,8,3),'azure')]),
     Bone('handle','stand',(0,56,2),[Cube((-2,54.5,.5),(4,3,3),'gilt'),Cube((-1.1,55,-7),(2,2,29),'cherry',pl('cherry')),Cube((-5,54.5,20),(10,3,3),'oak'),Cube((-1.5,46.5,-7),(1,9,1),'gilt'),Cube((-2.5,54.3,-8),(5,3,3),'gilt')]),
     Bone('dial','body',(-9,46,-7),[Cube((-10,44,-8),(2,5,2),'gilt'),Cube((-14,48,-9.4),(10,10,3),'gilt',pl('gilt',13)),Cube((-15,50,-9),(12,6,2),'gilt'),Cube((-12,47,-9),(6,12,2),'gilt'),Cube((-13,49,-9.9),(8,8,1),'cream',{'north':dial})]),
     Bone('needle','dial',(-9,52,-10),[Cube((-9.5,51.5,-10.3),(1,5,.6),'cherry')]),
     half('box_1',-1),half('box_2',1),
     Bone('box_3','body',(0,25,-21),[Cube((-9,10,-22),(18,15,3),'plate',{**P,'north':grating}),Cube((-10,24,-22.6),(20,2,4),'steel'),Cube((-10,9.4,-22.6),(20,2,4),'steel'),Cube((-3.5,20.5,-23),(7,3,1),'plate',{**P,'north':lambda im:lamp(im,3,1)})])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def hose(a,b,c,d,e,y=0,z=0):
    """How much each part bends up from the one before; y to its own left, shared out."""
    return {n:((v,y/5,z/5),) for n,v in zip(('hose_1','hose_2','hose_3','hose_4','bell'),(a,b,c,d,e))}
def swell(*k): return {f'skin_{i+1}':(None,None,(v,v,1)) for i,v in enumerate(k)}
def lever(a): return {'handle':((a,0,0),)}
def gauge(a): return {'needle':((0,0,-a),)}
def valves(a): return {'valve_left':((a,0,0),),'valve_right':((-a,0,0),)}
def legs(l=Z,r=None): return {'leg_left':(l,) if not isinstance(l[0],tuple) else l,'leg_right':(r or l,) if not isinstance((r or l)[0],tuple) else (r or l)}
def drain(k=0,door=0): return {'box_1':((0,-9*k,6*k),(-4*k,0,0)),'box_2':((0,9*k,-6*k),(4*k,0,0)),'box_3':((door,0,0),(0,1.2*k,-1*k))}
def cork(k): return {'barrel':(Z,Z,(k,)*3)}
HANG=(-34,-34,0,34,30); FWD=(-6,-4,2,4,4); UP=(34,26,14,-10,-20)
REST=up(hose(*HANG),gauge(-50),cork(0),lever(0))
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    # One stroke of the handle, one gulp down the hose.
    i=lambda k,y,l,*s:up(body((0,0,1.5*y),Z,(1+.025*k,1-.02*k,1+.025*k)),hose(*[v+4*k for v in HANG],y=14*y),lever(l),gauge(-50+14*k),valves(20*y),swell(*(s or (1,)*4)))
    A('idle',2,'loop',[(0,i(0,-1,-16)),(.3,i(1,-.4,20,1,1,1,1.2),S),(.5,i(.6,0,12,1,1.05,1.22,1),S),(.7,i(.3,.4,0,1.05,1.22,1,1),S),(.9,i(0,.8,-10,1.2,1,1,1),S),(1,i(0,1,-16),S),(1.3,i(1,.4,20,1,1,1,1.2),S),(1.5,i(.6,0,12,1,1.05,1.22,1),S),(1.7,i(.3,-.4,0,1.05,1.22,1,1),S),(1.9,i(0,-.8,-10,1.2,1,1,1),S),(2,i(0,-1,-16),S)])
    w=lambda s,u:up(body((0,4*s,8*s),(-1.5*s,2*u,0)),legs(((20*s,0,0),(0,max(0,-3*s),0)),((-20*s,0,0),(0,max(0,3*s),0))),hose(*HANG,y=-40*s),lever(18-34*u),valves(40*s))
    A('move',.9,'loop',[(0,w(1,0)),(.25,up(w(0,1),legs(((0,0,0),(0,3,0)),Z)),S),(.45,w(-1,0),S),(.7,up(w(0,1),legs(Z,((0,0,0),(0,3,0)))),S),(.9,w(1,0),S)])
    # Dry. The handle goes three times by itself, and it takes the water.
    dry=lambda l:up(body((-10,0,0),(0,-2,0),(1.04,.88,1.04)),hose(-50,-36,-6,6,6),lever(l),gauge(-120))
    A('spawn',2,'once',[(0,up(root(sc=(.01,)*3),dry(-14))),(.25,up(root(sc=(1.1,.88,1.1)),dry(-14)),Q),(.4,dry(-14),S),(.6,dry(26),S),(.75,dry(-18),S),(.9,up(dry(28),gauge(-90)),S),(1.05,up(dry(-20),gauge(-90),swell(1.25,1,1,1)),S),(1.2,up(dry(30),gauge(-40),swell(1,1.3,1.1,1)),S),(1.35,up(body((12,0,0),(0,0,0),(1.05,1.06,1.05)),hose(40,30,20,10,0),swell(1,1,1.3,1.35),lever(-20),gauge(60),valves(180)),Q),(1.6,up(body((-6,0,0)),hose(*FWD),swell(1,1,1,1),lever(10),gauge(20),valves(270)),S),(2,up(i(0,-1,-16),valves(340)),S)],[('face_puff',0),('face_wide',1.2),('face_mad',1.55)])
    # All the air out, down to a prune.
    flat=lambda s=0:up(body((-14,0,2*s),(0,-1,2),(.86,.9,.86)),hose(-40,-20,6,16,10,y=6*s),lever(34),gauge(-125),valves(-120),swell(.8,.8,.8,.85))
    A('telegraph_inhale',1.2,'hold',[(0,i(0,-1,-16)),(.3,up(body((8,0,0),(0,0,0),(1.05,1.02,1.05)),hose(-10,-10,0,10,10),lever(-20),gauge(0)),S),(.55,up(flat(),body((-10,0,0),(0,0,1),(.94,.96,.94)),lever(10),gauge(-70)),S),(.8,flat(),S),*shaking(.85,1.1,(flat(1),flat(-1))),(1.2,up(flat(),hose(-10,-6,4,8,6)),S)],[('face',0),('face_puff',.35)])
    def suck(n):
        k=n/11; b=n%2; g=[1.02+.25*(j==(3-n)%4) for j in range(4)]
        return up(body((6+4*b,0,2*(-1)**n),(0,0,-1),(.92+.2*k+.02*b,.95+.08*k,.92+.2*k+.02*b)),hose(4,1,0,0,2,y=10*math.sin(n*1.1)),lever(-22 if b else 26),gauge(-110+190*k),valves(60*n),swell(*g))
    A('attack_inhale',2.4,'once',[(0,up(flat(),hose(-10,-6,4,8,6))),(.1,suck(0),Q),*[(round(.1+.18*n,2),suck(n),S) for n in range(1,12)],(2.2,up(body((-10,0,0),(0,0,0),(.97,1,.97)),hose(-6,0,6,10,10),lever(10),gauge(0),valves(690),swell(1,1.1,1.25,1.3)),Q),(2.4,up(i(0,-1,-16),valves(700)),S)],[('face_wide',0),('face_puff',.2),('face_glad',2.1)])
    # Like an elephant: up, held, and then a line across the room.
    rear=lambda s=0:up(body((16,30,1.5*s),(0,0,3),(1.05,1.02,1.05)),hose(*UP,y=20+4*s),lever(-24),gauge(90),valves(-200),swell(1.15,1.2,1.25,1.3))
    A('telegraph_jet',.9,'hold',[(0,i(0,-1,-16)),(.4,rear(),OUT),*shaking(.45,.8,(rear(1),rear(-1))),(.9,up(rear(),body((20,32,0),(0,0,4),(1.07,1.02,1.07))),S)],[('face',0),('face_puff',.15)])
    def jet(t,b):
        y=30-75*t/1.05; return up(body((-7+2*b,y*.7,0),(0,0,-1),(.97,1.01,.97)),hose(*[v+3*b for v in(-14,-2,0,0,0)],y=y*.6),lever(28 if b else -20),gauge(90-110*t),valves(-200+400*t),swell(*[1+.16*((j+b)%2) for j in range(4)]))
    A('attack_jet',1.3,'once',[(0,up(rear(),body((20,32,0),(0,0,4),(1.07,1.02,1.07)))),(.05,jet(0,0),IN),*[(round(.05+.1*n,2),jet(.1*n,n%2)) for n in range(1,11)],(1.3,up(i(0,-1,-16),valves(160)),S)],[('face_mad',0),('face',1.1)])
    press=lambda s:up(body((-6,0,2.5*s),(0,-1,0),(1.12,.88,1.12)),hose(-20,14,30,30,20,y=8*s),lever(30),gauge(60+20*s),valves(30*s),swell(1.1,1.25,1.3,1.35))
    A('telegraph_puddles',1,'hold',[(0,i(0,-1,-16)),(.2,up(press(0),lever(-22)),S),(.35,press(0),IN),(.5,up(press(0),lever(-22)),S),(.65,press(0),IN),*shaking(.7,.9,(press(1),press(-1))),(1,press(0))],[('face',0),('face_puff',.15)])
    spit=lambda s:up(body((8,0,3*s),(0,1,0),(.95,1.09,.95)),hose(30,20,14,10,8,y=34*s),lever(-22),gauge(-20),valves(180),swell(1,1,1.1,1.2))
    A('attack_puddles',.6,'once',[(0,press(0)),(.05,spit(1),Q),(.15,spit(.3),S),(.25,spit(-.4),S),(.35,spit(-1),S),(.6,up(i(0,-1,-16),valves(160)),S)],[('face_wide',0),('face',.45)])
    z=lambda s:up(body((6,0,3*s),Z,(1.05,.97,1.05)),hose(-20,-10,10,20,20,y=20*s),lever(20*s),gauge(80+15*s),valves(20*s))
    A('strain',1,'loop',shaking(0,1,(z(1),z(-1)),.1),[('face_puff',0)])
    y=lambda s:up(root((0,0,9*s)),body((6,0,9*s)),hose(-10,0,6,8,8,y=70*s),lever(24*s),legs((0,0,-14*s),(0,0,-14*s)),gauge(90*s),valves(60*s))
    A('yanked',.5,'loop',[(0,y(1)),(.25,y(-1),S),(.5,y(1),S)],[('face_wide',0)])
    # A barrel up its nose. It can't breathe out.
    full=lambda s,k:up(cork(1),body((8,3*s,4*s),(0,0,0),(1.2+.05*k,1.04+.02*k,1.2+.05*k)),hose(-22,-8,6,8,2,y=18*s),swell(1.15,1.2+.2*k,1.25-.1*k,1.2),lever(-26+6*k),gauge(118+10*s*(1 if k else -1)),valves(14*s),drain(1.1+.25*k,-70-8*k),legs((0,0,-10),(0,0,10)))
    A('stunned',2,'loop',[(0,full(-1,0)),(.25,full(-.6,1),S),(.5,full(0,0),S),(.75,full(.6,1),S),(1,full(1,0),S),(1.25,full(.6,1),S),(1.5,full(0,0),S),(1.75,full(-.6,1),S),(2,full(-1,0),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,full(-1,0)),*[(round(.05*n,2),up(full((-1)**n*n/14,n%2),body((8-n/2,0,(-1)**n*n/4),(0,0,0),(1.2+.008*n,1.04+.004*n,1.2+.008*n)),gauge(118+(-1)**n*n))) for n in range(1,19)],(1,up(cork(1),body((9,0,0),(0,0,3),(.92,1.12,.92)),hose(16,14,10,6,0),swell(1.1,1.2,1.4,1.5),drain(3,-140),lever(30),gauge(-60),valves(200)),Q),
        (1.05,up(cork(0),body((9,0,0),(0,0,3),(.92,1.12,.92)),hose(20,16,12,8,0),swell(1,1.1,1.2,1.3),drain(0),lever(30),gauge(-90),valves(260))),(1.25,up(body((-8,0,0),(0,0,0),(1.05,.95,1.05)),hose(-44,-30,-10,20,20,y=-30),lever(-10),gauge(-30),valves(330)),S),(1.5,up(i(0,-1,-16),valves(340)),S)],[('face_dizzy',0),('face_wide',.95),('face_mad',1.3)])
    j=lambda s,k:up(body((4,8*s,6*s),(0,0,0),(1+.03*k,1-.03*k,1+.03*k)),hose(20,24,20,14,10,y=44*s),lever(24 if k else -18),gauge(-50+30*k),valves(30*s),legs(((0,0,0),(0,max(0,2.5*s),0)),((0,0,0),(0,max(0,-2.5*s),0))),swell(1,1+.15*k,1.15-.15*k,1+.15*k))
    # Looks down at its own round belly, breathes in as far as it likes, and lets it rain.
    A('freed',4,'once',[(0,i(0,-1,-16)),(.4,up(body((-12,0,0)),hose(-46,-36,-40,-20,0),lever(0)),S),(.7,up(body((-12,0,4)),hose(-46,-36,-44,-24,0,y=30),lever(0)),S),(1,up(body((-12,0,-4)),hose(-46,-36,-44,-24,0,y=-30),lever(0)),S),(1.4,up(body((4,0,0)),hose(*FWD),lever(-20),gauge(-20)),S),(2,up(body((14,0,0),(0,0,2),(1.14,1.06,1.14)),hose(10,6,4,4,4),swell(1.2,1.2,1.2,1.2),lever(28),gauge(100),valves(240)),S),(2.15,up(body((16,0,0),(0,0,2),(1.15,1.06,1.15)),hose(40,34,20,4,-6),swell(1.2,1.2,1.2,1.2),lever(28),gauge(110),valves(260)),S),
        (2.3,up(body((10,0,0),(0,0,0),(.95,1.1,.95)),hose(46,36,18,0,-10),swell(1,1.1,1.3,1.4),lever(-20),gauge(0),valves(500)),Q),(2.7,up(body((10,14,4),(0,0,0),(.98,1.05,.98)),hose(46,36,18,0,-10,y=30),swell(1.2,1,1.2,1),lever(24),gauge(-10),valves(700)),S),(3.1,up(body((10,-14,-4),(0,0,0),(.98,1.05,.98)),hose(46,36,18,0,-10,y=-30),swell(1,1.2,1,1.2),lever(-20),gauge(-30),valves(900)),S),(3.5,up(body((-4,0,0),Z,(1.04,.97,1.04)),hose(-20,-20,6,30,30),lever(10),gauge(-40),valves(1060)),S),(4,up(j(0,0),valves(1080)),S)],[('face',0),('face_wide',.35),('face',1.05),('face_puff',1.7),('face_glad',2.25)])
    A('happy',2,'loop',[(0,j(0,0)),(.25,j(.8,1),S),(.5,j(1,0),S),(.75,j(.8,1),S),(1,j(0,0),S),(1.25,j(-.8,1),S),(1.5,j(-1,0),S),(1.75,j(-.8,1),S),(2,j(0,0),S)],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=whole(pump()); deliver_big('siphon',b,plant(b,moves(),skip=('barrel',)),[5,4.5,1.75],(512,512))
