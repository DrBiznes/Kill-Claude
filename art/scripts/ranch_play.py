"""The ranch's play things, batch R of docs/ENEMIES.md 8: engine, car, cart, springboard, mats, ring lamp, bell, straw head, bathing ring.

    python3 art/scripts/ranch_play.py [--look] [name ...]      needs Pillow and numpy; --look also draws build/room-review/ranch-models

Then ranch_blockbench.py opens them in Blockbench, checks them and exports geometry and animations.
"""
from ranch_kit import *

def disc(D,ch='c',edge=None):
    """Rows of a round picture."""
    out=[]; m=(D-1)/2
    for y in range(D):
        r=''
        for x in range(D):
            d=math.hypot(x-m,y-m); r+='.' if d>D/2+.1 else (edge if edge and d>D/2-1 else ch)
        out.append(r)
    return out
def pin(line,c=BRASS):
    """A painted line round a panel, one pixel in."""
    def f(im):
        W,H=im.size
        if W>5 and H>4: ImageDraw.Draw(im).rectangle((line,line,W-1-line,H-1-line),outline=c[3])
    return _keep(('pin',line,c),f)
_kept={}
def _keep(k,f): return _kept.setdefault(k,f)
SUN={'c':CLAY[2],'l':CLAY[3],'d':CLAY[1]}
BURST=["..c..","c.c.c",".ccc.","ccccc",".ccc.","c.c.c","..c.."]

# ---- Wheels ------------------------------------------------------------------------------------------------------------------

def wheel(n,z,x0,spokes,t=2):
    """0.5 across, code turns it about x. An axle and two wheels with four spokes, a white mark on the rim so that one sees it turn."""
    one=hoop('x',(x0,4,z),8,t,2,smooth(CAST,False))+[B((x0+.5,3,z-2.5),(1,2,5),smooth(spokes)),B((x0+.5,1.5,z-1),(1,5,2),smooth(spokes)),B((x0+t-.5,3,z-1),(1,2,2),iron(BRASS))]
    return Bone(n,'root',(0,4,z),[B((-x0-.5,3.5,z-.5),(round(2*x0+1),1,1),iron(IRON,0,True))]+pair(one))

# ---- R1, the engine ----------------------------------------------------------------------------------------------------------

def engine(_=None):
    G,C,K=smooth(GREEN),iron(COPPER),iron(BRASS)
    face={'c':CREAM[2],'l':CREAM[3],'e':CREAM[1],'#':INK,'o':h('E79A7B')}
    plate=[list(r) for r in disc(10,'c','e')]
    for x,y in((1,6),(8,6),(2,6),(7,6)): plate[y][x]='o'
    plate=[''.join(r) for r in plate]
    def window(im):    # a round window, brass
        W,H=im.size; k=rows(".bbb.","bggGb","bgggb","bgggb",".bbb.",key={'b':BRASS[3],'g':h('35505A'),'G':h('8FB4BC')}); k(im)
    rim=lambda im:[im.putpixel((x,y),BRASS[3]) for x in range(im.size[0]) for y in(0,)]
    def number(im): rows(*BURST,key={'c':CREAM[3]})(im)
    out=[Bone('root',None,Z),
     Bone('body','root',(0,6,0),[
        B((-4,3,-11),(8,4,14),iron(CAST,4,True)),                                          # frame
        B((-7.5,8,-11.5),(15,1,15),timber(SPRUCE,3)),*[B((-7.6 if s<0 else 6.6,7.6,-11.6),(1,1,15),smooth(RED)) for s in(-1,1)],   # running board
        B((-8,4.5,-12.4),(16,4,1),smooth(RED),north=rows("y..............y","................","................","y..............y",key={'y':BRASS[3]})),
        *pair([*tube('z',(5.5,6.5,-13.2),3,1,K,'low'),B((5,6,-12.6),(1,1,1),iron(IRON))]),
        B((-1,5,-13),(2,2,1),iron(IRON)),
        B((-3,8.5,-10),(6,2,4),iron(CAST,0,True)),                                         # saddle
        *tube('z',(0,14,-11),10,15,G,'low'),
        *tube('z',(0,14,-11.6),12,1,K),card('north',(-5,9,-11.7),plate,face),
        *[c for z in(-6.5,-1.5) for c in tube('z',(0,14,z),10,1,K,'none',grow=.25)],
        *pair([B((4.5,9,-6),(3,6,10),G,all4=pin(1),up=pin(0)),B((5.5,15,-1),(1,1,2),K)]),        # water tanks and their caps
        *tube('y',(0,18.5,1),4,3,K,'high'),*tube('y',(0,21.3,1),2,1,K,'high'),               # dome
        *pair([B((5.2,9,-11.4),(2,3,2),K,north=rows("..","ww","ww",key={'w':CREAM[4]})),B((5.7,12,-10.9),(1,1,1),iron(COPPER))]),
        # The cab: open behind, a round window on each side of the boiler, a roof in three steps.
        B((-7,4.4,4),(14,2,9),timber(SPRUCE,3)),B((-7,6.4,3.6),(14,16,1),C,north=lambda im:(window_at(im,1,3,window),window_at(im,8,3,window)),south=lambda im:(window_at(im,1,3,window),window_at(im,8,3,window))),
        *pair([B((6.5,6.4,4.6),(1,7,8),C,east=number,up=rim),B((6.6,13.4,4.6),(1,1,8),K),B((6.6,14,11.4),(1,8,1),K)]),
        B((-8,22,3),(16,1,11),G),B((-6.5,22.8,3),(13,1,11),G),B((-4,23.6,3),(8,1,11),G),B((-8,21.7,13.2),(16,1,1),K),
        *pair([B((3.2,2,12.2),(1,3,1),iron(IRON))]),B((-4.5,1.5,11.6),(9,1,2),timber(SPRUCE)),B((-.5,4.6,12.6),(1,1,2),iron(IRON)),B((-.5,4.9,13.4),(1,1,1),K)]),
     Bone('eyes','body',(0,15,-11.8),[card('north',(-3,14,-11.76),[".#..#.",".#..#.","......"],face)]),
     Bone('eyes_shut','body',(0,15,-11.8),[card('north',(-3,14,-11.76),["......","##..##","......"],face)]),
     Bone('mouth','body',(0,12,-11.8),[card('north',(-2,11,-11.76),["####"],face)]),
     Bone('mouth_open','body',(0,12,-11.8),[card('north',(-1,10,-11.78),["##","##"],face)]),
     Bone('funnel','body',(0,18.5,-7.5),[*tube('y',(0,18.4,-7.5),6,1,iron(CAST,0,True),'high'),*tube('y',(0,19.4,-7.5),4,5,iron(CAST,0,True),'low'),*tube('y',(0,23.6,-7.5),6,2,C),card('up',(-2,25.7,-9.5),disc(4,'k'),{'k':COAL[0]})]),
     Bone('bell_post','body',(0,19,-3.8),[*pair([B((1.8,18.6,-4.3),(1,5,1),K)]),B((-2.8,23.2,-4.3),(6,1,1),K)]),
     Bone('bell','bell_post',(0,23.3,-3.8),[B((-.5,22.2,-4.3),(1,1,1),K),B((-1,20.7,-4.8),(2,2,2),K),*tube('y',(0,19.9,-3.8),4,1,K),B((-.5,19.2,-4.3),(1,1,1),iron(CAST,0,True))]),
     Bone('whistle','body',(4,25,5.5),[B((3.5,23,5),(1,4,1),K),B((3,26.6,4.5),(2,1,2),C)]),
     *[Bone(f'steam_{i}','whistle',(4,27.4,5.5),[B((4-w/2,27,5.5-w/2),(w,w,w),smooth(PALE,False))]) for i,w in((1,3),(2,2),(3,2))],
     Bone('seat','body',(0,6.4,5.6)),
     wheel('wheel_1',-8.2,4.5,RED),wheel('wheel_2',-.1,4.5,RED),
     Bone('rods','root',(0,2,-4),pair([B((6.7,1.5,-9.2),(1,1,10),iron(TIN)),B((6.9,1,-9.2),(1,2,2),K),B((6.9,1,-1.1),(1,2,2),K)]))]
    return out
def window_at(im,x,y,p):
    sub=im.crop((x,y,x+5,y+5)); p(sub); im.paste(sub,(x,y))
def crank(length,laps=1):   # with the wheels: one turn of 0.5 across is 1.57 blocks
    n=8*laps; return [(round(length*i/n,2),(0,round(2-2*math.cos(2*math.pi*laps*i/n),3),round(2*math.sin(2*math.pi*laps*i/n),3))) for i in range(n+1)]
def engine_moves():
    puffed=lambda L,ts,k:sca((0,ON),*[x for t in ts for x in((round(t+.05,2),(1-.5*k,1+k,1-.5*k),Q),(round(t+.3,2),(1+.3*k,1-.4*k,1+.3*k),S))],(L,ON,S))
    calm={'mouth_open':{'scale':[(0,OFF),(2,OFF)]}}
    return {'idle':(2,'loop',{**blink(2,1.35),**calm,'body':{'position':osc(2,(0,.25,0),2),'scale':[(0,ON),(.1,(1.02,.985,1.01),Q),(.5,ON,S),(1,ON),(1.1,(1.02,.985,1.01),Q),(1.5,ON,S),(2,ON)]},'funnel':puffed(2,(0,1),.16),'bell':rot(*osc(2,(0,0,3)))}),
     'move':(.8,'loop',{**blink(.8),'mouth_open':{'scale':[(0,OFF),(.8,OFF)]},'rods':pos(*crank(.8)),'body':{'rotation':osc(.8,(.5,0,1.1)),'position':osc(.8,(0,.3,0),2)},'funnel':puffed(.8,(0,.4),.12),'bell':rot(*osc(.8,(0,0,16),1,.25))}),
     'whistle':(.6,'once',{'eyes':{'scale':show(.6,(0,.05),(.5,.6))},'eyes_shut':{'scale':show(.6,(.05,.5))},'mouth':{'scale':show(.6,(0,.05),(.5,.6))},'mouth_open':{'scale':[(0,OFF),(.05,ON),(.45,(1.3,1.5,1)),(.5,OFF),(.6,OFF)]},
        'body':{'rotation':[(0,Z),(.1,(5,0,0),Q),(.45,(4,0,0)),(.6,Z,S)],'position':[(0,Z),(.1,(0,.4,0),Q),(.45,(0,.4,0)),(.6,Z,S)]},'bell':rot((0,Z),(.1,(0,0,24),Q),(.25,(0,0,-20),S),(.4,(0,0,12),S),(.6,Z,S)),
        'whistle':sca((0,ON),(.1,(1.25,1.35,1.25),Q),(.45,(1.2,1.25,1.2)),(.6,ON,S)),
        **{f'steam_{i}':{'position':[(0,Z),(a,Z),(round(a+.3,2),(x,9,z),Q),(.6,(x*1.2,10,z))],'scale':[(0,OFF),(a,(.3,.3,.3)),(round(a+.15,2),(1.4,1.4,1.4),Q),(round(a+.3,2),OFF,S),(.6,OFF)]} for i,a,x,z in((1,.05,-1.5,1),(2,.15,2.5,2),(3,.25,-.5,4))}})}

# ---- R2, the car -------------------------------------------------------------------------------------------------------------

PAINTS={'':(RED,CREAM),'_cream':(CREAM,CLAY),'_teal':(TEAL,CREAM)}
def low_tub(paint,trim):
    """What car and cart have in common, over wheels that are 0.5 high: narrow between them, wide above."""
    return [B((-4,2.6,-10),(8,2,20),timber(SPRUCE,4)),B((-5.4,4.4,-10),(11,1,20),timber(OAK,3)),*pair([B((4.4,4.4,-10),(1,4,20),paint),B((5,8,-10.5),(3,1,21),trim)])]
def coupling():
    return [c for s in(-1,1) for c in(B((-1,4,-12.2 if s<0 else 10.2),(2,1,2),iron(IRON)),B((-1.5,3.6,-12.6 if s<0 else 11.6),(3,2,1),iron(BRASS)))]
def car(p):
    main,trim=p; M,T=smooth(main),smooth(trim)
    def panel(im):     # a row of little flowers
        n=im.size[0]//6
        for i in range(n): rows("c.c",".y.","c.c",key={'c':trim[3],'y':GOLD[3]},x0=(im.size[0]-6*n+3)//2+6*i,y0=0)(im)
    def bench(z):      # the seat's top is 0.4 up, its back behind it
        return [B((-5,5,z-3),(10,1,6),timber(OAK,3)),B((-4.8,5.5,z-2.8),(9,1,5),woven(trim)),*pair([B((3.4,5.4,z+2.9),(1,6,1),timber(SPRUCE))]),B((-5,8.4,z+3),(10,3,1),timber(OAK,2)),B((-4,8.9,z+2.6),(8,2,1),woven(trim))]
    end=lambda z:[B((-5.3,4.4,z*.98),(11,5,1),M),B((-7.4,8.9,z),(15,3,1),M,north=panel,south=panel),B((-5,11.8,z),(10,1,1),M),B((-3,12.6,z),(6,1,1),T)]
    return [Bone('root',None,Z),
     Bone('body','root',(0,4,0),[*low_tub(M,T),*coupling(),*end(-10.4),*end(9.4),*bench(-6.08),*bench(6.08),
        *pair([B((6.5,8.9,-9.4),(1,3,19),M,east=panel,west=pin(0,BRASS)),
          # The rail: along both sides on posts, and round the corners.
          B((6.5,13.4,-10.4),(1,1,21),iron(BRASS)),*[B((6.5,11.8,z),(1,2,1),iron(BRASS)) for z in(-10.4,-4.5,3.5,9.4)],B((3,13.4,-10.4),(4,1,1),iron(BRASS)),B((3,13.4,9.4),(4,1,1),iron(BRASS))])]),
     Bone('lantern','body',(4.5,11,10.9),[B((4,10.4,10.4),(1,1,1),iron(IRON)),B((3.5,9.5,10.5),(2,1,2),iron(BRASS)),B((3.5,7.5,10.5),(2,2,2),plain(GOLD[4])),B((3.5,7,10.5),(2,1,2),iron(BRASS))]),
     Bone('seat_1','body',(0,6.4,-6.08)),Bone('seat_2','body',(0,6.4,6.08)),wheel('wheel_1',-6,5.6,trim),wheel('wheel_2',6,5.6,trim)]
def rattle(L,roll=1.3): return {'rotation':osc(L,(.7,0,roll)),'position':osc(L,(0,.3,0),2)}
def car_moves():
    return {'idle':(2,'loop',{'lantern':rot(*osc(2,(5,0,2))),'body':{'rotation':osc(2,(0,0,.4)),'position':osc(2,(0,.12,0),1,.25,(0,-.12,0))}}),
     'move':(.8,'loop',{'lantern':rot(*osc(.8,(16,0,7),1,.2)),'body':rattle(.8)})}

# ---- R3, the cart ------------------------------------------------------------------------------------------------------------

def cart(_=None):
    I=iron(STEEL,5); D=iron(STEEL,0,True)
    flag=["cccccccc","ccclcccc","clclclcc","cclllccc","clllllcc","cclllccc","clclclcc","ccclcccc"]
    def cushion(z,c,tilt):
        a=[B((-4.5,4.4,z-3),(9,2,6),woven(c)),B((-4,5,z+2.1),(8,9,1),woven(c),north=rows("b",key={'b':BRASS[4]})),B((-.5,6,z-.5),(1,1,1),iron(BRASS))]
        return turn(a[1:2],(tilt,0,0),(0,14,z+3))+a[:1]+[B((x,4,z+q),(1,1,1),smooth(CREAM)) for x in(-5,4) for q in(-3.3,2.3)]
    def patch(im): rows("wwwwww","wwwwww","wwwwww",key={'w':PINE[2]})(im); rows("n....n","......","n....n",key={'n':PINE[0]})(im)
    return [Bone('root',None,Z),
     Bone('body','root',(0,4,0),[*low_tub(D,iron(STEEL,4)),*coupling(),*cushion(-6.08,CLAY,6),*cushion(6.08,TEAL,6),
        *pair([B((6,8.9,-10),(1,3,20),I),B((6.4,11.8,-10.6),(2,1,21),timber(PINE))]),B((6.6,9.2,-6),(1,2,6),timber(PINE),east=patch),
        *[c for z in(-10.4,9.4) for c in(B((-5.3,4.4,z*.98),(11,5,1),I),B((-7,8.9,z),(14,3,1),I),B((-7.4,11.8,z-.4 if z<0 else z-.6),(15,1,2),timber(PINE)))],
        *pair([B((5.6,8.6,-10.8),(2,3,2),iron(BRASS)),B((5.6,8.6,8.8),(2,3,2),iron(BRASS))]),
        # The pump's stand, across the middle.
        B((-1.5,4.8,-1.5),(3,2,3),iron(CAST,2)),*pair([B((1,6.5,-.5),(1,8,1),iron(CAST,0,True))]),
        B((5.8,10,8.4),(1,5,1),iron(BRASS))]),
     Bone('lever','body',(0,14,0),[B((-1,13.5,-3.5),(2,1,7),timber(OAK)),B((-1.6,13.4,-.6),(3,1,1),iron(BRASS)),B((-3.5,13.4,-4.3),(7,1,1),timber(SPRUCE)),B((-3.5,13.4,3.3),(7,1,1),timber(SPRUCE)),*pair([B((3.2,13.35,3.25),(1,1,1),smooth(RED),grow=.12),B((3.2,13.35,-4.35),(1,1,1),smooth(RED),grow=.12)])]),
     Bone('pump','body',(0,7,2.5),[B((-.5,6.4,2),(1,7,1),iron(TIN))]),
     Bone('flag','body',(6.3,15,8.9),[B((5.8,14,8.4),(1,13,1),timber(BIRCH)),B((5.55,26.6,8.15),(1,1,1),iron(BRASS),grow=.25)]),
     Bone('flag_cloth','flag',(6.3,22,9.4),[card(('west','east'),(6.3,18.5,9.4),[r[:4] for r in flag],{'c':CLAY[2],'l':CREAM[3]})]),
     Bone('flag_tip','flag_cloth',(6.3,22,13.4),[card(('west','east'),(6.3,18.5,13.4),[r[4:-1]+'.' if i in(0,7) else r[4:] for i,r in enumerate(flag)],{'c':CLAY[2],'l':CREAM[3]})]),
     Bone('seat_1','body',(0,6.4,-6.08)),Bone('seat_2','body',(0,6.4,6.08)),wheel('wheel_1',-6,5.6,BRASS),wheel('wheel_2',6,5.6,BRASS)]
def cart_moves():
    L=.8; pump=lambda a,p=0:[(t,(v[0],0,0)) for t,v in osc(L,(a,0,0),1,p)]
    return {'idle':(2,'loop',{'body':{'position':osc(2,(0,.12,0),1,.25,(0,-.12,0))},'lever':rot(*osc(2,(2,0,0))),'flag_cloth':rot(*osc(2,(0,10,0),1)),'flag_tip':rot(*osc(2,(0,16,0),1,-.2)),'flag':rot(*osc(2,(1,0,1)))}),
     # The handles go up and down 3 pixels; a side goes down at 0.2 (behind) and 0.6 (in front).
     'move':(L,'loop',{'body':rattle(L,1.6),'lever':rot(*pump(26)),'pump':pos(*[(t,(0,round(v[1],3),0)) for t,v in osc(L,(0,1.2,0),1,.5)]),
        'flag':rot(*osc(L,(3,0,2),2,0,(6,0,0))),'flag_cloth':rot(*osc(L,(0,16,0),2)),'flag_tip':rot(*osc(L,(0,30,0),2,-.2))})}

# ---- R4, the springboard: the free end is in front, the fixed end behind -----------------------------------------------------------------

def springboard(_=None):
    P=timber(BIRCH,8); K=iron(BRASS); T=iron(TIN,0,True)
    def edge(im):      # red ends, so that one sees where it stops
        W,H=im.size; im.paste(RED[2],(0,0,2,H)); im.paste(RED[2],(W-2,0,W,H)); im.paste(RED[3],(0,0,1,H)); im.paste(RED[3],(W-2,0,W-1,H))
    def mat(im):
        W,H=im.size; woven(LINEN)((1,1,1))['up'](im); ImageDraw.Draw(im).rectangle((0,0,W-1,H-1),outline=LINEN[1]); rows(*BURST,key={'c':CLAY[2]})(im)
    def coil(x): return [c for i,y in enumerate((1.2,2.3,3.3)) for c in turn([B((x-2,y,11),(4,1,1),T),B((x-2,y,14),(4,1,1),T),B((x-2,y,12),(1,1,2),T),B((x+1,y,12),(1,1,2),T)],(4 if i%2 else -4,0,0),(x,y,13))]
    return [Bone('root',None,Z),
     Bone('base','root',Z,[*pair([B((5,0,1),(3,1,23),timber(SPRUCE)),B((6,1,5),(2,4,3),timber(SPRUCE),east=rows("b",key={'b':BRASS[3]}))]),B((-8,0,20.5),(16,4,3),timber(SPRUCE)),B((-5,0,11),(10,1,4),timber(SPRUCE)),*tube('x',(-6.5,2.9,6.5),3,13,K,'none'),*tube('x',(-8.4,2.9,6.5),2,17,iron(CAST),'both')]),
     Bone('springs','root',(0,1,13),[*coil(-4),*coil(4)]),
     Bone('board','root',(0,5.4,22),[B((-7,4.4,6),(14,2,18),P,up=edge),B((-8,6.2,20.6),(16,1,2),iron(CAST,3)),*pair([B((4.5,6.9,21.1),(1,1,1),K)])]),
     Bone('board_2','board',(0,5.4,6),[B((-7,4.38,-8),(14,2,14),P,up=edge)]),
     Bone('board_3','board_2',(0,5.4,-8),[B((-7,4.36,-24),(14,2,16),P,up=edge),B((-5,5.6,-23),(10,1,12),woven(LINEN),up=mat),B((-7.02,4.2,-24.2),(14,2,1),smooth(RED))])]
def springboard_moves():
    def bend(k): return (-1.2*k,0,0),(-6*k,0,0),(-8*k,0,0)
    row=[(0,0,None),(.1,1,Q),(.25,-.75,S),(.35,.42,S),(.45,-.24,S),(.55,.12,S),(.65,-.04,S),(.7,0,S)]
    k=lambda i:[(t,bend(v)[i],*([e] if e else [])) for t,v,e in row]
    return {'idle':(1,'loop',{}),'spring':(.7,'once',{'board':rot(*k(0)),'board_2':rot(*k(1)),'board_3':rot(*k(2)),'springs':sca(*[(t,(1+.12*v,1-.16*v,1+.12*v),*([e] if e else [])) for t,v,e in row])})}

# ---- R5, the mats ---------------------------------------------------------------------------------------------------------------------

def burst_at(x,z,R):
    """Claude's burst, seen from above: twelve rays of uneven length."""
    r=math.hypot(x,z); n=12; a=(math.degrees(math.atan2(x,-z))+360)%360; i=round(a/30)%n; off=math.radians((a-i*30+180)%360-180); far=R*(1,.72,.92,.66,1,.75,.88,.68,.96,.62,.9,.74)[i]
    return r<R*.2 or (r<far and abs(math.sin(off))*r<max(1,R*.115*(1-.45*r/far)) and math.cos(off)>0)
def mat(wx,wz,k):
    """Cloth in k rings that lie in each other, each a bone that carries those inside it."""
    F=iron(STEEL,0,True); X,Zz=wx*8,wz*8; R=min(X,Zz)-7; edge=4
    def top(o,sz):
        def f(im):
            W,H=im.size
            for i in range(W):
                for j in range(H):
                    x,z=o[0]+W-1-i+.5,o[2]+H-1-j+.5; dx,dz=X-edge-abs(x),Zz-edge-abs(z); d=min(dx,dz)
                    c=NAVY[2] if hash_(int(x+99)//2,int(z+99)//3,7)%6 else NAVY[3]
                    if d<1: c=NAVY[1]
                    elif 2<=d<3: c=CREAM[2] if (int(x+z+200)//3)%4 else NAVY[2]      # a seam
                    elif burst_at(x,z,R): c=CLAY[3] if burst_at(x,z-1,R) and not burst_at(x-1,z,R) else CLAY[2]
                    im.putpixel((i,j),c)
        return f
    def strip(o,sz): return B(o,sz,smooth(NAVY,False),['up','north','south','east','west'],up=top(o,sz))
    out=[Bone('root',None,Z),Bone('frame','root',Z,[*[B((-X,2.8,z),(2*X,2,2),F) for z in(-Zz,Zz-2)],*[B((x,2.8,-Zz+2),(2,2,2*Zz-4),F) for x in(-X,X-2)],
        *[B((x,0,z),(3,3,3),timber(SPRUCE)) for x in(-X,X-3) for z in(-Zz,Zz-3)]]),
      Bone('springs','root',Z,[*[B((x+1,3.6,z),(1,1,3),iron(TIN)) for x in range(-X+edge,X-edge,4) for z in(-Zz+1.5,Zz-4.5)],*[B((x,3.6,z+1),(3,1,1),iron(TIN)) for z in range(-Zz+edge,Zz-edge,4) for x in(-X+1.5,X-4.5)]]),
      Bone('mat','root',(0,4.8,0))]
    a,b=X-edge,Zz-edge; w=min(a,b)//k; prev='mat'
    for i in range(k):
        x,z=a-i*w,b-i*w; n=f'mat_{i+1}'; o=(-x,1.8,-z)
        if i==k-1: c=[strip(o,(2*x,3,2*z))]
        else: c=[strip(o,(2*x,3,w)),strip((-x,1.8,z-w),(2*x,3,w)),strip((-x,1.8,-z+w),(w,3,2*z-2*w)),strip((x-w,1.8,-z+w),(w,3,2*z-2*w))]
        out.append(Bone(n,prev,(0,4.8,0),c)); prev=n
    return out
def mat_moves(k):
    share=[1.6-1.2*i/(k-1) for i in range(k)]; share=[v/sum(share) for v in share]
    row=[(0,0),(.1,-9.6,Q),(.25,3.2,S),(.35,-1.6,S),(.45,.8,S),(.55,-.2,S),(.6,0,S)]
    return {'idle':(1,'loop',{}),'bounce':(.6,'once',{f'mat_{i+1}':pos(*[(t,(0,round(v*share[i],3),0),*e) for t,v,*e in row]) for i in range(k)})}

# ---- R6, the ring lamp: it hangs, its hook is 0.9 up ------------------------------------------------------------------------------------

def ring_lamp(_=None):
    T,K,I=iron(TIN,4),iron(BRASS),iron(CAST,0,True); c0,c1,c2=glow('FFF6D2'),glow('FFE59A'),glow('FFFFF2')
    glass=[''.join('w' if math.hypot(x-2.5,y-2.5)<1.6 else 'l' if (x+y)%3 else 'm' for x in range(6)) for y in range(6)]; glass=['.'+glass[0][1:5]+'.',*glass[1:5],'.'+glass[5][1:5]+'.']
    blade=lambda o,sz,face:B(o,sz,iron(CAST,0,True),**{face:lambda im:im.paste(BRASS[2],(0,0,*im.size))})
    return [Bone('root',None,Z),
     Bone('hook','root',(0,14.4,0),[B((-1.5,13.4,-.5),(3,1,1),I),B((-1.5,12.4,-.5),(1,1,1),I),B((.5,11.4,-.5),(1,2,1),I),B((-1,10.8,-1),(2,1,2),K)]),
     Bone('yoke','hook',(0,11,0),[B((-6,10,-1),(12,1,2),I),*pair([B((5,4,-1),(1,6,2),I),B((5.8,4.6,-.5),(1,1,1),K,grow=.3)])]),
     Bone('head','yoke',(0,5.2,0)),
     Bone('can','head',(0,5.2,0),[*tube('z',(0,5.2,-4),8,7,T,'high'),*tube('z',(0,5.2,-4.6),9,1,K,'both'),*tube('z',(0,5.2,3),6,2,iron(TIN,0,True),'high'),*[B((x,9,-1+z),(1,1,1),I) for x in(-2,1) for z in(0,2,4)],
        card('north',(-4,1.2,-4.7),['.'+'b'*6+'.',*['b'*8]*6,'.'+'b'*6+'.'],{'b':BRASS[1]}),B((-.5,4.7,4.6),(1,1,2),timber(SPRUCE)),B((-1,8.8,-3),(2,1,1),smooth(RED))]),
     Bone('light','can',(0,5.2,-4.7),[card('north',(-3,2.2,-4.76),glass,{'w':c2,'l':c0,'m':c1})]),
     leaning(Bone('shutter_up','can',(0,9.4,-4.6),[blade((-3.5,9,-8.6),(7,1,4),'down')]),30,0,0),leaning(Bone('shutter_down','can',(0,1,-4.6),[blade((-3.5,.4,-8.6),(7,1,4),'up')]),-22,0,0),
     leaning(Bone('shutter_left','can',(-4.2,5.2,-4.6),[blade((-4.8,2.2,-8.6),(1,6,4),'east')]),0,26,0),leaning(Bone('shutter_right','can',(4.2,5.2,-4.6),[blade((3.8,2.2,-8.6),(1,6,4),'west')]),0,-26,0)]
def ring_lamp_moves():
    snap=lambda x,y:rot((0,Z),(.05,(x,y,0),Q),(.2,(-.2*x,-.2*y,0),S),(.4,Z,S))
    return {'idle':(1,'loop',{}),
     'sweep':(4,'loop',{'yoke':rot(*osc(4,(0,38,0),1)),'can':rot(*osc(4,(9,0,0),2,.25,(-12,0,0))),'hook':rot(*osc(4,(0,0,2.5),1,.25))}),
     'flash':(.4,'once',{'light':sca((0,ON),(.05,(1.35,1.35,1),Q),(.15,(.6,.6,1),S),(.2,(1.25,1.25,1),Q),(.4,ON,S)),'can':{'rotation':[(0,Z),(.05,(7,0,0),Q),(.2,(-2,0,0),S),(.4,Z,S)],'position':[(0,Z),(.05,(0,0,.8),Q),(.4,Z,S)]},'shutter_up':snap(26,0),'shutter_down':snap(-26,0),'shutter_left':snap(0,24),'shutter_right':snap(0,-24)})}

# ---- R7, the bell --------------------------------------------------------------------------------------------------------------------------

def ring_bell(_=None):
    K=iron(BRASS); W=smooth(RED); x=-1.6
    star=rows(".c.","ccc",".c.",key={'c':GOLD[3]})
    return [Bone('root',None,Z),
     Bone('post','root',Z,[B((-1,0,-3),(6,1,6),timber(SPRUCE)),B((-.2,.9,-2),(5,1,4),timber(SPRUCE)),B((1,1.6,-1),(2,12,2),timber(OAK)),B((.7,3,-1.3),(3,2,3),W,north=lambda im:im.putpixel((1,0),GOLD[3])),B((.7,9,-1.3),(3,1,3),W),
        B((-4,12.4,-1),(8,1,2),timber(OAK)),B((-4.6,12.2,-1.2),(1,1,2),W,grow=.15),B((.5,13.4,-1.5),(3,1,3),K),*turn([B((-1.4,9.4,-.5),(1,4,1),timber(OAK))],(0,0,-45),(1,10,0))]),
     Bone('bell','root',(x,12.4,0),[B((x-.5,11,-.5),(1,2,1),iron(CAST,0,True)),*tube('y',(x,10,0),3,1,K,'high'),*tube('y',(x,7,0),5,3,K,'high'),*tube('y',(x,5.9,0),6,1,iron(BRASS),'both')]),
     Bone('clapper','bell',(x,9,0),[B((x-.5,5,-.5),(1,2,1),iron(CAST,0,True))]),
     Bone('rope','clapper',(x,5,0),[B((x-.5,2,-.5),(1,3,1),woven(LINEN)),B((x-1,1.2,-1),(2,1,2),W),B((x-.5,.3,-.5),(1,1,1),woven(LINEN),grow=.2)])]
def ring_bell_moves():
    return {'idle':(1,'loop',{}),
     # The clapper meets the bell at 0.05 and at 0.35.
     'ring':(.8,'once',{'bell':rot((0,Z),(.05,(0,0,8),Q),(.2,(0,0,-26),S),(.35,(0,0,20),S),(.5,(0,0,-12),S),(.65,(0,0,6),S),(.8,Z,S)),'clapper':rot((0,Z),(.05,(0,0,-22),IN),(.2,(0,0,14),S),(.35,(0,0,-30),IN),(.5,(0,0,14),S),(.65,(0,0,-7),S),(.8,Z,S)),
        'rope':{'position':[(0,Z),(.05,(0,-1.2,0),Q),(.2,(0,.4,0),S),(.35,(0,-.8,0),Q),(.8,Z,S)],'rotation':[(0,Z),(.05,(0,0,14)),(.2,(0,0,-20),S),(.35,(0,0,24),S),(.5,(0,0,-14),S),(.65,(0,0,7),S),(.8,Z,S)]}})}

# ---- R8, the straw head ------------------------------------------------------------------------------------------------------

CLOTHRED=ramp('6E1D1D 942A28 B73C36 CF5E54 E8968A'); CARROT=ramp('A84A12 CC611A EB7C27 F79A4A FFBE80')
def straw_head(_=None):
    S_,T=bristle(STRAW),woven(LINEN); K={'#':LEATHER[1],'c':CLAY[3],'d':CLAY[1],'o':h('E79A7B')}
    def button(c): return lambda im:rows("lc","cc",key={'l':c[4],'c':c[0]})(im)
    def brim(c,y,a,b): return [B((-a/2,y,-b/2-.2),(a,1,b),c),B((-b/2,y+.02,-a/2-.2),(b,1,a),c)]
    arm=turn([B((3,3.9,-1),(2,4,2),woven(CLAY)),B((3,3.4,-1),(2,1,2),S_,grow=.12),B((3,1.6,-1),(2,2,2),smooth(TEAL,False),grow=.25),B((2.3,2.4,-1.7),(1,1,1),smooth(TEAL,False),grow=.1)],(0,0,12),(3,7.6,0))
    return [Bone('root',None,Z),
     Bone('stick','root',Z,[B((-1,0,-1),(2,5,2),timber(SPRUCE)),*turn([B((-2.5,0,-1),(5,1,2),timber(SPRUCE)),B((-1,.02,-2.5),(2,1,5),timber(SPRUCE))],(0,45,0),Z)]),
     Bone('body','root',(0,3,0),[B((-2.5,1.8,-1.5),(5,2,3),S_),B((-3,3.4,-2),(6,5,4),T,north=rows("......","......",".cc...",".cd...","......",key=K)),B((-3,3.3,-2),(6,1,4),smooth(LEATHER,False),grow=.2),B((-3,7.6,-2),(6,1,4),woven(CLOTHRED),grow=.3),
        *turn([B((-.4,5.4,-2.8),(2,3,1),woven(CLOTHRED),grow=-.1)],(0,0,14),(.6,8,-2.3))]),
     Bone('arms','body',(0,7.4,0),pair(arm)),
     Bone('head','body',(0,8.4,0),[B((-2.5,7.9,-2.2),(5,1,4),S_,grow=.2),B((-3,8.6,-2.7),(6,5,5),T,north=rows("......","......","o....o","#....#",".####.",key=K)),
        B((-2.4,10.6,-3.1),(2,2,1),plain(NAVY[1]),grow=.05,north=button(NAVY)),B((.7,10.5,-3.1),(2,2,1),plain(LEATHER[0]),grow=-.2,north=button(LEATHER)),
        B((-1,13.4,-1.2),(2,1,2),S_),*turn([B((-.5,13.4,-1),(1,2,1),S_,grow=-.1)],(0,0,24),(0,13.4,0)),*pair([B((2.6,9,-1.6),(1,3,2),S_,grow=-.1)])]),
     Bone('hat_1','head',(0,12.8,0),[*brim(S_,12.6,9,6),B((-2.5,13.4,-2.7),(5,2,5),S_),B((-2.5,13.3,-2.7),(5,1,5),smooth(CLAY,False),grow=.12),*turn([B((2,13.4,-3.2),(1,3,1),smooth(TEAL,False),grow=-.15)],(0,0,-22),(2.5,13.4,-2.7))]),
     Bone('hat_2','head',(0,12.8,0),[*brim(smooth(COAL,False),12.6,8,6),B((-3,13.3,-2.2),(6,2,4),smooth(COAL)),B((-2,13.3,-3.2),(4,2,6),smooth(COAL)),B((-2,15,-2.2),(4,1,4),smooth(COAL)),B((-3,13.35,-2.2),(6,1,4),smooth(CLAY,False),grow=.12),B((-2,13.33,-3.2),(4,1,6),smooth(CLAY,False),grow=.12)]),
     Bone('hat_3','head',(0,12.8,0),[B((-3,12.6,-2.7),(6,2,5),woven(NAVY),grow=.35),B((-2.5,12.6,-5),(5,1,2),smooth(NAVY)),B((-.5,14.8,-.7),(1,1,1),smooth(GOLD,False))])]
def straw_head_moves():
    up=[(0,Z),(.15,(150,0,0),Q)]+[(t,(150+(10 if i%2 else -10),0,6 if i%2 else -6),S) for i,t in enumerate((.3,.45,.6,.75))]+[(1,Z,S)]
    return {'idle':(3,'loop',{'body':rot(*osc(3,(0,0,1.5))),'arms':rot(*osc(3,(5,0,0),1,.2,(5,0,0))),'head':rot(*osc(3,(0,7,2),1,.1))}),
     'cheer':(1,'loop',{'body':{'position':[(0,Z),(.1,(0,-.8,0),S),(.25,(0,2.2,0),Q),(.4,(0,-.6,0),IN),(.5,Z,S),(.6,(0,-.8,0),S),(.75,(0,2.2,0),Q),(.9,(0,-.6,0),IN),(1,Z,S)],'rotation':[(0,Z),(.25,(0,0,5),S),(.75,(0,0,-5),S),(1,Z,S)]},'arms':rot(*up),'head':rot((0,Z),(.25,(10,0,-6),S),(.5,Z,S),(.75,(10,0,6),S),(1,Z,S))}),
     # Leans out and shakes both mittens.
     'boo':(1,'loop',{'body':rot(*osc(1,(5,0,0),1,0,(-13,0,0))),'arms':rot(*osc(1,(22,0,0),4,0,(98,0,0))),'head':rot(*osc(1,(0,16,0),2,0,(8,0,0)))})}

# ---- R9, the bathing ring ----------------------------------------------------------------------------------------------------

RING={'':YELLOW,'_teal':TEAL}
def bathing_ring(c=None):
    c=c or YELLOW; R,W,O=smooth(c),smooth(CREAM),smooth(CARROT if c is YELLOW else YELLOW); odd,even=(1,3,5,7),(0,2,4,6)
    def eye(im): rows("ii","iw",key={'i':INK,'w':h('FFFFFF')})(im)
    return [Bone('root',None,Z),
     Bone('ring','root',(0,2,0),[*hoop('y',(0,1,0),17,4,4,R,skip=odd,start=22.5),*hoop('y',(0,1,0),17,4,4,W,skip=even,start=22.5),*hoop('y',(0,0,0),15.8,6,3,R,skip=odd,start=22.5),*hoop('y',(0,0,0),15.8,6,3,W,skip=even,start=22.5),
        *turn([B((-1.5,4.6,7),(3,2,2),R),B((-1,6,7.8),(2,1,2),R)],(18,0,0),(0,5,8)),B((5.4,5.6,4.6),(1,1,1),smooth(CREAM,False))]),
     Bone('head','ring',(0,4.6,-6.6),[B((-2,4.4,-8.3),(4,3,4),R),B((-3,6.6,-9.4),(6,4,5),R),B((-2.5,6.2,-8.9),(5,5,4),R),B((-1.5,7,-11.4),(3,1,2),O),B((-1,7.9,-11),(2,1,2),O),
        *pair([B((2.3,8.2,-9),(1,2,2),plain('FFFFFF'),east=eye,north=lambda im:im.paste(INK,(0,0,*im.size)))]),
        *turn([B((-.5,10.6,-7.4),(1,2,1),R)],(-24,0,0),(0,10.8,-7)),*turn([B((-.5,10.6,-6.4),(1,2,1),R,grow=-.1)],(28,0,0),(0,10.8,-6))])]
def bathing_moves():
    a=lambda t:2*math.pi*t/3; ts=[round(.25*i,2) for i in range(13)]
    return {'idle':(3,'loop',{'ring':{'rotation':[(t,(round(3*math.sin(a(t)),2),0,round(3*math.cos(a(t)),2))) for t in ts],'position':osc(3,(0,.35,0),2)},'head':rot(*osc(3,(3,5,0),1,.3))}),
     'squeak':(.3,'once',{'ring':{'scale':[(0,ON),(.05,(1.07,.76,1.07),Q),(.15,(.96,1.1,.96),S),(.3,ON,S)]},'head':{'scale':[(0,ON),(.05,(1.12,.82,1.12),Q),(.15,(.92,1.16,.92),S),(.3,ON,S)],'rotation':[(0,Z),(.05,(-10,0,0),Q),(.15,(14,0,0),S),(.3,Z,S)]}})}

W=('wheel_1','wheel_2'); HATS=('hat_1','hat_2','hat_3')
MODELS={
 'ranch_engine':lambda:deliver('ranch_engine',engine,engine_moves(),[3,2.5,1],hands_off=W,rest={'eyes_shut':{'scale':OFF},'mouth_open':{'scale':OFF},**{f'steam_{i}':{'scale':OFF} for i in(1,2,3)}}),
 'ranch_cart':lambda:deliver('ranch_cart',cart,cart_moves(),[2.5,2.5,.75],hands_off=W),
 'ranch_car':lambda:deliver('ranch_car',car,car_moves(),[2.5,2,.75],PAINTS,hands_off=W),
 'ranch_springboard':lambda:deliver('ranch_springboard',springboard,springboard_moves(),[4,2,.5]),
 **{f'ranch_mat_{a}x{b}':(lambda a=a,b=b,k=k:deliver(f'ranch_mat_{a}x{b}',lambda _:mat(a,b,k),mat_moves(k),[a+1,2.5,.25],hands_off=('mat',))) for a,b,k in((4,3,5),(2,3,4),(5,5,8))},
 'ranch_ring_lamp':lambda:deliver('ranch_ring_lamp',ring_lamp,ring_lamp_moves(),[2.5,2,.5],glows=True,hands_off=('head',)),
 'ranch_ring_bell':lambda:deliver('ranch_ring_bell',ring_bell,ring_bell_moves(),[2,2,.5]),
 'ranch_straw_head':lambda:deliver('ranch_straw_head',straw_head,straw_head_moves(),[2,2,.5],hands_off=HATS,looks={n:[k for k in HATS if k!=n] for n in(*HATS,'none')}),
 'ranch_bathing_ring':lambda:deliver('ranch_bathing_ring',bathing_ring,bathing_moves(),[2,1.5,.25],RING),
}
if __name__=='__main__': main(MODELS)
