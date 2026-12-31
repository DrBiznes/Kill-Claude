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
     Bone('whistle','body',(4,23,5.5),[B((3.5,23,5),(1,2,1),K),B((3,24.6,4.5),(2,1,2),C)]),
     *[Bone(f'steam_{i}','whistle',(4,25.4,5.5),[B((4-w/2,25,5.5-w/2),(w,w,w),smooth(PALE,False))]) for i,w in((1,3),(2,2),(3,2))],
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

W=('wheel_1','wheel_2')
MODELS={
 'ranch_engine':lambda:deliver('ranch_engine',engine,engine_moves(),[3,2.5,1],hands_off=W,rest={'eyes_shut':{'scale':OFF},'mouth_open':{'scale':OFF},**{f'steam_{i}':{'scale':OFF} for i in(1,2,3)}}),
 'ranch_cart':lambda:deliver('ranch_cart',cart,cart_moves(),[2.5,2.5,.75],hands_off=W),
 'ranch_car':lambda:deliver('ranch_car',car,car_moves(),[2.5,2,.75],PAINTS,hands_off=W),
}
if __name__=='__main__': main(MODELS)
