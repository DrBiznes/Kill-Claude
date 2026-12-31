"""The ranch's kitchen and garden, batch R3 of docs/ENEMIES.md 8: stove, pot, dishes, rod stand, fish, harvest basket.

    python3 art/scripts/ranch_kitchen.py [--look] [name ...]      needs Pillow and numpy

Then ranch_blockbench.py opens them in Blockbench, checks them and exports geometry and animations.
"""
from ranch_kit import *

FLAME=[glow(c) for c in('C8441C','F0772B','FFB347','FFE08A','FFF6CF')]
BROTH=ramp('8A4A1C B0662A CF8638 E3A450 F5C77C'); SHINE=glow('F8CE86')
CRUST=ramp('7A4A1E A36A2C C98B3E E0AC5C F3D08C'); CRUMB=ramp('C9A56C DDBE88 EDD6A8 F7E7C4 FFF6DE'); SPONGE=ramp('7E451C 9E5C27 BC7634 D29149 E8B06C')
ICING=ramp('CFC0A4 E2D6BE F5EEDD FCF8EC FFFFFF'); CARROT=ramp('A84A12 CC611A EB7C27 F79A4A FFBE80'); TOPS=ramp('2F5A22 447A2F 5E9A3F 7DB957 A6D67F')
APPLE=ramp('8A1A1C AE2726 CE3A33 E25C4E F4917F'); FLESH=ramp('CDBB82 E2D49E F3EAC2 FBF6DC FFFFFF'); FISH=ramp('5E7078 8397A0 AABBC2 CBD8DC F0F6F7')
AMBER=ramp('9A5A0C C47C14 E8A126 F9C24E FFE29A'); CLOTHRED=ramp('6E1D1D 942A28 B73C36 CF5E54 E8968A')

def dots(*pts):
    """Single pixels: (x, y, colour)."""
    def f(im):
        for x,y,c in pts:
            if x<im.size[0] and y<im.size[1]: im.putpixel((x,y),c)
    return f
def rings(c,lo=1):
    """A hob from above: rings."""
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                d=math.hypot(x-(W-1)/2,y-(H-1)/2)
                if d<W/2+.1: im.putpixel((x,y),c[0] if int(d+.5)%2==lo else c[2])
    return f

# ---- R3-2, the stove ---------------------------------------------------------------------------------------------------------
# All three share the hobs, the door, the fire and the bell, so these are in the same place on each: the top is 20 px up.

def stove(_=None):
    I,K,C,W=iron(CAST,0,True),iron(BRASS),iron(COPPER),smooth(CREAM)
    TILE=_tiles; dark=plain(COAL[0])
    def front(x,mat,y0=0,y1=18,z=-8,d=16,**o):
        """A body with an opening of 12 by 7 for the door, 5 px up."""
        out=pair([B((6,y0,z),(x-6,y1-y0,d),mat,**o)]) if x>6 else []
        return out+[B((-6,12,z),(12,y1-12,d),mat),B((-6,max(y0,1),z),(12,5-max(y0,1),d),mat),B((-6,5,2),(12,7,1),dark)]
    pan=[*tube('z',(-11,29.2,-4),6,1,C,'both'),B((-11.5,32,-3.9),(1,5,1),iron(CAST,0,True))]
    clock=["..ccccc..",".cwwwwwc.","cwwwkwwwc","cwwwkwwwc","cwwwkkwwc","cwwwwwwwc","cwwwwwwwc",".cwwwwwc.","..ccccc.."]
    foot=lambda x,z:[B((x-1,0,z-1),(3,1,3),I),B((x-.5,1,z-.5),(2,3,2),I)]
    out=[Bone('root',None,Z),
     # 1: small and black, on four feet.
     Bone('level_1','root',Z,[*[B((x,3.6,-8),(4,15,14),iron(CAST,4,True)) for x in(-10,6)],B((-6,12,-8),(12,7,14),iron(CAST,0,True)),B((-6,3.6,-8),(12,1,14),I),B((-6,4.5,2),(12,8,1),dark),
        *[c for x in(-9,7) for z in(-7,3.5) for c in foot(x,z)],B((-11,18.4,-9),(22,1,16),I),B((-10.5,19,-8.5),(21,1,15),iron(CAST,0,True),up=lambda im:(sub(im,2,4,8,rings(STEEL)),sub(im,11,4,8,rings(STEEL)))),
        B((-10.4,3.2,-8.5),(21,1,1),K),*tube('y',(0,19.8,3.5),5,1,K,'high'),*tube('y',(0,20.4,3.5),4,5,I,'none'),*tube('z',(0,26,1.6),4,6,I,'both'),*tube('z',(0,26,6),5,1,K,'both'),
        *pair([B((9.6,13,-5),(1,1,8),K),B((9.4,13,-4),(1,1,1),I),B((9.4,13,1),(1,1,1),I)]),
        B((-10.2,19.8,2),(4,3,3),iron(TIN),south=None or fill(TIN[1])),B((-9.2,22.4,3),(2,1,1),iron(CAST,0,True))]),
     # 2: clay brick, copper rails, a hole for the logs.
     Bone('level_2','root',Z,[*pair([B((6,1,-8),(1,17,16),bricks(BRICK)),B((7,12,-8),(9,6,16),bricks(BRICK)),B((7,1,-8),(9,2,16),bricks(BRICK)),B((14,3,-8),(2,9,16),bricks(BRICK)),B((7,3,0),(7,9,1),dark)]),
        B((-6,12,-8),(12,6,16),bricks(BRICK)),B((-6,1,-8),(12,4,16),bricks(BRICK)),B((-6,5,2),(12,7,1),dark),B((-16,0,-7.6),(32,1,15),smooth(STONE)),
        *[c for x,y in((8,3),(11,3),(9.5,5.6)) for c in tube('z',(x+1.4,y+1.5,-7),3,7,timber(OAK),'both')],
        *[B((-13.6+i*2.4,3,-6.5),(2,k,4),woven(c)) for i,(k,c) in enumerate(((5,LINEN),(4,CLOTHRED),(6,TEAL)))],
        B((-16.4,17.6,-9),(33,2,17),I),B((-16,19,-8.6),(32,1,16),iron(CAST,4,True),up=lambda im:(sub(im,3,4,8,rings(STEEL)),sub(im,21,4,8,rings(STEEL)))),
        B((-15,18.2,-11),(30,1,1),C),*pair([B((13.4,18.1,-10.4),(1,1,2),K)]),B((-14,12.6,-11.3),(5,7,1),woven(LINEN),all4=lambda im:im.paste(CLOTHRED[2],(0,im.size[1]-2,im.size[0],im.size[1]-1))),
        B((-16,20,5),(32,5,3),bricks(BRICK)),B((-16.4,25,4.6),(33,1,4),timber(SPRUCE)),B((-13,23,4.2),(26,1,1),C),*[B((x,22.6,4),(1,2,1),K) for x in(-13,12)],
        *[c for i,(x,m) in enumerate(((-13,CLAY),(-9,CREAM),(9,VERDI))) for c in(B((x,25.8,5),(3,3,3),smooth(m)),B((x+.5,28.6,5.5),(2,1,2),timber(OAK)))]]),
     # 3: cream enamel, copper hood, a clock.
     Bone('level_3','root',Z,[*pair([B((6,2,-8),(10,16,16),W,north=lambda im:(ImageDraw.Draw(im).rectangle((1,2,8,13),outline=COPPER[2]),im.putpixel((2,7),BRASS[3]),im.putpixel((2,8),BRASS[3])))]),
        B((-6,12,-8),(12,6,16),W),B((-6,2,-8),(12,3,16),W),B((-6,5,2),(12,7,1),dark),B((-15.5,0,-7),(31,2,14),iron(CAST,0,True)),
        B((-16.4,17.6,-9),(33,2,17),C),B((-16,19,-8.6),(32,1,16),I,up=lambda im:(sub(im,3,4,8,rings(STEEL)),sub(im,21,4,8,rings(STEEL)))),
        B((-15,18.2,-11),(30,1,1),K),*pair([B((13.4,18.1,-10.4),(1,1,2),C)]),
        B((-16,20,7),(32,13,1),TILE()),B((-16.2,20,6.2),(33,1,1),K),
        # The hood, narrower as it goes up.
        B((-16.4,31.4,-7),(33,1,15),K),B((-16,32,-6.6),(32,3,15),C),B((-13,34.8,-4),(26,2,12),C),B((-10,36.6,-2),(20,3,10),C),B((-10.4,39.4,-2.4),(21,1,11),K),B((-7,40.2,0),(14,1,8),C),
        card('north',(-4.5,33.2,-6.72),clock,{'c':BRASS[2],'w':CREAM[4],'k':INK}),
        *pan,B((-13,31,-4.2),(26,1,1),I),B((8.5,25,-4.1),(1,6,1),timber(OAK)),B((7.5,23.4,-4.6),(3,2,2),iron(TIN)),B((11.5,27,-4.1),(1,4,1),K),B((11,24,-4.1),(2,3,1),iron(TIN))]),
     Bone('fire','root',(0,5,-4),[card('north',(-5,5,-5+i*2.4),r,dict(zip('abcde',FLAME))) for i,r in enumerate((
        ["..........","...b......","..bb...b..",".bcb..bbb.",".bccb.bcb.","bcdcbbcdcb","bcddcccddb"],[".....b....","..b.bb....","..bbcb..b.",".bccdcbbb.","bbcddccccb","bcdeedddcb","ddeeeeeedd"]))]+[B((-5,4.8,-5.4),(10,1,6),plain(COAL[1]),up=lambda im:[im.putpixel((x,y),FLAME[(x*3+y)%3]) for x in range(10) for y in range(6) if hash_(x,y,3)%3==0])]),
     Bone('door','root',(0,5,-8.4),[B((-6,5,-9),(12,7,1),iron(CAST,0,True),north=both(rows("............",".b........b.",".b--------b.",".bb------bb.","...bb--bb...","....bbbb....","............",key={'b':BRASS[2]})),south=rows("............","............","..--------..","...------...",".....--.....","............","............",key={})),
        B((-2.5,10.6,-9.8),(5,1,1),K),B((-6.4,5,-9.2),(1,1,1),K),B((5.4,5,-9.2),(1,1,1),K)]),
     Bone('hobs','root',(0,15.4,-8.4),pair([*octo('z',(4.6,15.4,-8.7),5,1,iron(COPPER)),*octo('z',(4.6,15.4,-9),3,1,plain(COAL[1])),B((3.4,15.8,-9.1),(1,1,1),plain(CREAM[4]))])),
     Bone('bell','root',(12.6,20,1),[]),
     *[Bone(f'puff_{i}','root',(x,12,-9),[B((x-w/2,12-w/2,-9-w/2),(w,w,w),smooth(PALE,False))]) for i,x,w in((1,-4,3),(2,4,3),(3,0,4))]]
    # The bell that says it is done hangs on the front, where all three have room for it.
    b=next(b for b in out if b.n=='bell'); b.piv=(8.6,18.4,-9.4)
    b.c=[B((8.1,17.6,-9.9),(1,1,1),I),*tube('y',(8.6,15.6,-9.4),2,2,K,'high'),B((7.1,14.8,-10.9),(3,1,3),K),B((8.1,14.2,-9.9),(1,1,1),iron(CAST,0,True))]
    return out
def sub(im,x,y,k,p):
    part=im.crop((x,y,x+k,y+k)); p(part); im.paste(part,(x,y))
def _tiles():
    def p(im):
        for x in range(im.size[0]):
            for y in range(im.size[1]):
                a,b=x//4,y//4; im.putpixel((x,y),CREAM[1] if x%4==3 or y%4==3 else VERDI[3] if (a+b)%2 else CREAM[3])
    return lambda sz:dict.fromkeys(FACES,p)
def stove_moves():
    breath=lambda L,n,k=1:{'scale':[(t,(1+.05*k*math.sin(2*math.pi*n*t/L+1)-.05*k*math.sin(1),1+.16*k*math.sin(2*math.pi*n*t/L),1)) for t in(round(L*i/(8*n)*20)/20 for i in range(8*n+1))]}
    puffs=(.4,1.0,1.6); door=[(0,Z)]; hob=[(0,ON)]; t=.05
    for p in puffs:   # rattles harder and harder, then lets go
        n=0
        while round(t,2)<p: door.append((round(t,2),(-(1.5+n*.45) if n%2 else 0,0,0))); t+=.05; n+=1
        door+=[(p,(-26,0,0),Q),(round(p+.1,2),(4*0,0,0),IN)]; t=p+.15
        hob+=[(p,(1,1,1)),(round(p+.05,2),(1.12,.3,1),Q),(round(p+.25,2),ON,S)]
    bell=[(0,Z),(2.2,Z),(2.25,(0,0,34),Q),(2.3,(0,0,-28),S),(2.35,(0,0,16),S),(2.4,Z,S)]
    f={}
    for i,(p,x) in enumerate(zip(puffs,(-3,3,0)),1): f[f'puff_{i}']={'position':[(0,Z),(p,Z),(round(p+.5,2),(x,8,-6),Q),(2.4,(x,8,-6))],'scale':[(0,OFF),(p,OFF),(round(p+.05,2),(.5,.5,.5)),(round(p+.2,2),(1.4,1.4,1.4),Q),(round(p+.5,2),OFF,S),(2.4,OFF)]}
    lvl=[(0,ON),(.1,(1.01,.99,1.01),S),(.2,ON,S)]
    for p in puffs: lvl+=[(round(p-.05,2),(.985,1.03,.985),S),(round(p+.05,2),(1.03,.96,1.03),Q),(round(p+.25,2),ON,S)]
    return {'idle':(2,'loop',{'fire':breath(2,2)}),
     'cook':(2.4,'once',{'fire':breath(2.4,6,2),'door':rot(*door,(2.4,Z)),'hobs':sca(*hob,(2.4,ON)),'bell':rot(*bell),'root':sca(*lvl,(2.4,ON)),**f})}

# ---- R3-3, the pot -----------------------------------------------------------------------------------------------------------

def pot(_=None):
    C,K=iron(COPPER),iron(BRASS)
    def surface(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),SHINE if hash_(x,y,2)%7==0 else BROTH[3] if hash_(x//2,y,5)%3==0 else BROTH[2])
        for x,y,c in((1,1,CARROT[2]),(2,1,CARROT[3]),(W-2,H-2,TOPS[3]),(W//2,1,TOPS[2])):
            if 0<=x<W and 0<=y<H: im.putpixel((x,y),c)
    return [Bone('root',None,Z),
     Bone('body','root',Z,[*octo('y',(0,.3,0),10,1,C),*octo('y',(0,0,0),7,1,iron(CAST,0,True)),*hoop('y',(0,1,0),12,6,1,C),*hoop('y',(0,6.9,0),11,2,1,C),*hoop('y',(0,8.4,0),13,1,2,K),
        *pair([B((6,5.6,-1.5),(2,1,1),K),B((6,5.6,.5),(2,1,1),K),B((7.4,5.6,-1.5),(1,1,3),K)])]),
     Bone('broth','body',(0,7,0),[c for c in octo('y',(0,6.2,0),10,1,plain(BROTH[2]),up=surface)]),
     leaning(Bone('lid','body',(-1.2,9.4,.8),[*octo('y',(-1.2,9.3,.8),9,1,smooth(COPPER,False)),*octo('y',(-1.2,10.1,.8),6,1,smooth(COPPER)),B((-1.7,11,.3),(1,1,1),timber(SPRUCE)),B((-2.2,11.6,-.2),(2,1,2),timber(SPRUCE))]),0,0,7),
     Bone('spoon','body',(3.6,7,-2.6),turn([B((3.1,4,-3.1),(1,13,1),timber(BIRCH)),B((2.6,16.4,-3.6),(2,2,2),timber(BIRCH)),B((2.1,3,-3.6),(3,3,2),timber(BIRCH))],(-8,0,-17),(3.6,7,-2.6))),
     *[Bone(f'bubble_{i}','body',(x,7,z),[B((x-w/2,6.6,z-w/2),(w,w,w),plain(BROTH[4]))]) for i,x,z,w in((1,3.6,2,1),(2,-1,-4.2,2))]]
def pot_moves():
    def pop(L,*ts): return {'position':[(0,Z)]+[k for a in ts for k in((a,Z),(round(a+.3,2),(0,1.6,0),Q),(round(a+.35,2),Z))]+[(L,Z)],'scale':[(0,OFF)]+[k for a in ts for k in((a,OFF),(round(a+.25,2),ON,Q),(round(a+.3,2),(1.4,.4,1.4)),(round(a+.35,2),OFF))]+[(L,OFF)]}
    n=16; turn_=[(round(2*i/n/.05)*.05,(2.6*math.cos(math.pi*2*i/8)-3.4,0,2.6*math.sin(math.pi*2*i/8)+2.6)) for i in range(n+1)]
    seen=[]; [seen.append((round(t,2),tuple(round(q,3) for q in v))) for t,v in turn_ if not seen or round(t,2)>seen[-1][0]]
    lean=[(t,(round((v[2]-2.6)*2.5,2),0,round(12-(v[0]+3.4)*2.5,2))) for t,v in seen]
    return {'idle':(3,'loop',{'lid':{'rotation':[(0,Z),(1.2,Z),(1.3,(0,0,13),Q),(1.4,(0,0,2),S),(1.5,(0,0,9),S),(1.65,Z,S),(3,Z)],'position':[(0,Z),(1.2,Z),(1.3,(0,1.4,0),Q),(1.4,(0,.2,0),S),(1.5,(0,.7,0),S),(1.65,Z,S),(3,Z)]},'bubble_1':pop(3,.3,2.2),'bubble_2':pop(3,.95),'spoon':rot(*osc(3,(0,0,1.5)))}),
     # The spoon goes round once a second in the gap between lid and rim; the lid stands open on the back rim.
     'stir':(2,'loop',{'spoon':{'position':seen,'rotation':lean},'lid':{'rotation':osc(2,(2,0,1),2,0,(64,0,0)),'position':[(0,(1.2,4.4,3.4)),(2,(1.2,4.4,3.4))]},'bubble_1':pop(2,.2,1.2),'bubble_2':pop(2,.7,1.6),'body':rot(*osc(2,(.5,0,.5),2))}),
     'done':(.6,'once',{'lid':{'rotation':[(0,Z),(.1,(0,0,20),Q),(.3,(0,0,190),S),(.45,(0,0,360),IN),(.5,(0,0,366),Q),(.6,(0,0,360),S)],'position':[(0,Z),(.05,Z),(.3,(-1,10,0),Q),(.45,Z,IN),(.5,(0,.7,0),Q),(.6,Z,IN)]},'body':sca((0,ON),(.05,(1.06,.9,1.06),Q),(.15,(.95,1.08,.95),Q),(.3,ON,S),(.45,(1.05,.94,1.05),Q),(.6,ON,S)),'bubble_1':{'position':[(0,Z),(.1,Z),(.35,(2,8,2),Q),(.6,(3,4,3),IN)],'scale':[(0,OFF),(.1,ON),(.4,ON),(.6,OFF)]},'bubble_2':{'position':[(0,Z),(.1,Z),(.35,(-3,7,-3),Q),(.6,(-5,3,-4),IN)],'scale':[(0,OFF),(.1,ON),(.4,ON),(.6,OFF)]}})}

# ---- R3-1, the dishes --------------------------------------------------------------------------------------------------------

_top=fill(ICING[3])
def dishes(_=None):
    CR,CB=smooth(CRUST,False),plain(CRUMB[3])
    def crumb(im):
        W,H=im.size; im.paste(CRUST[1],(0,0,W,H)); im.paste(CRUMB[3],(1,1,W-1,H-1)); [im.putpixel((x,y),CRUMB[1]) for x in range(1,W-1) for y in range(1,H-1) if hash_(x,y,8)%5==0]
    def scored(im):
        W,H=im.size
        for i in range(1,H,3): [im.putpixel((x,min(H-1,i+(x//3)%2)),CRUMB[2]) for x in range(1,W-1)]
    def inside(im):    # a cut cake: sponge, cream, sponge, icing
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),ICING[3] if y==0 or y==H//2 else CARROT[3] if hash_(x,y,4)%9==0 else SPONGE[3] if hash_(x,y)%3 else SPONGE[2])
    def pixel_face(im): rows("#...#","#...#",".....",".###.",key={'#':TIN[0]})(im)
    def iced(im):      # it runs down a little
        W,H=im.size; im.paste(ICING[2],(0,0,W,H))
        for x in range(W): im.putpixel((x,0),ICING[3]); [im.putpixel((x,y),ICING[1]) for y in range(H-1,H) if H>2]
    I=lambda sz:{**dict.fromkeys(SIDES,iced),'up':_top,'down':_top}; cr=smooth(CARROT,False)
    def carrot(x,y,z,r): return turn([B((x-.5,y,z-1.5),(1,1,3),cr),B((x-.5,y,z+1.5),(1,1,1),smooth(TOPS,False))],(0,r,0),(x,y,z))
    cut=[".ccccccc.","cwwwwwwwc","cwwwwwwwc","ccccccccc"]; key={'c':CRUST[1],'w':CRUMB[3]}
    loaf=[B((-5,1.3,-2),(7,4,4),CR),B((-4,1.33,-3),(6,4,6),CR),B((-3,1.36,-4),(5,4,8),CR),B((-1.6,1.4,-4.5),(3,4,9),CR),B((-3.6,5,-2),(5,1,4),CR,up=scored),B((-2.6,5.02,-3),(4,1,6),CR,up=scored),card('east',(2.03,1.4,-4.5),cut,key),
        *turn([B((3.2,1.3,-3.5),(1,5,7),CR,east=crumb,west=crumb),B((3.2,1.5,-4.5),(1,3,9),CR,east=crumb,west=crumb,grow=-.04)],(0,8,-62),(3.6,1.6,0))]
    M=smooth(CRUST,False)     # a half-moon: the fold behind, the crimped edge round the front
    turnover=[*[B((-w/2,1.3,z),(w,1,d),M) for w,z,d in((11,1,2),(11,-1,2),(9,-2,1),(7,-3,1),(3,-4,1))],*[B((-w/2,2.2,z),(w,1,d),M) for w,z,d in((9,.4,2),(7,-.6,1),(5,-1.6,1))],B((-3,3.1,.2),(6,1,2),M,up=rows("l..l..","..l..l",key={'l':CRUST[0]})),B((-2,3.1,-.8),(4,1,1),M),
        *[B((x-.5,1.5,z),(1,1,1),plain(CRUST[4]),grow=.08) for x,z in((-5,-1),(5,-1),(-4,-2),(4,-2),(-2.6,-3),(2.6,-3),(-.9,-4),(.9,-4),(-5,1),(5,1))],B((2.8,1.4,-4.4),(2,1,1),plain(FLESH[3]),up=dots((0,0,APPLE[2]))),B((4.6,1.2,-3.2),(1,1,1),plain(APPLE[2]))]
    stew=[*octo('y',(0,1.2,0),6,1,smooth(CLAY)),*hoop('y',(0,1.9,0),9,3,1,smooth(CLAY)),*hoop('y',(0,4.6,0),10,1,1,smooth(CREAM,False)),*octo('y',(0,3.4,0),8,1,plain(BROTH[2]),up=dots((1,1,BROTH[4]),(2,4,BROTH[4]))),
        B((-3,4,-2),(2,1,2),cr),B((-1.4,4,1.4),(2,1,1),cr),B((-2.4,3.9,.4),(1,1,1),plain(TOPS[3])),B((.4,4.1,-3),(1,1,1),plain(TOPS[3])),B((-.6,3.9,-1.4),(2,1,2),plain(CRUMB[3])),
        *turn([B((1,3,-.4),(2,3,1),smooth(FISH,False)),B((.4,5.6,-.4),(3,1,1),smooth(FISH,False)),B((-.4,6.2,-.4),(2,2,1),smooth(FISH,False)),B((2.6,6.2,-.4),(2,2,1),smooth(FISH,False))],(0,-24,-14),(2,3.4,0))]
    def wedge(x0,z0,w,d,**o): return B((x0,1.4,z0),(w,4,d),I,**o)
    cake=[wedge(-4,-4,4,4,east=inside),wedge(-4,0,8,4,north=inside),wedge(-5,-2.5,1,2),wedge(-5,-.5,1,3),wedge(-2.5,-5,2,1,east=inside),wedge(-2.5,4,5,1),wedge(4,.02,1,2,north=inside),
        *carrot(-2.4,5.4,-2,20),*carrot(-2.6,5.4,2.6,130),*carrot(2,5.4,2.6,-110),B((1.6,1.3,-2.8),(1,1,1),plain(SPONGE[3])),B((2.8,1.3,-1.6),(1,1,1),plain(SPONGE[2]))]
    feast=[B((-6.4,1.2,-4.5),(13,1,9),timber(OAK,3)),B((-1,1.1,4.4),(2,1,2),timber(OAK)),
        B((-5.6,2.1,.2),(4,3,4),CR,up=scored),B((-5,5,.8),(3,1,3),CR),                      # a loaf
        B((-.8,2.1,1.4),(4,1,2),CR),B((-.3,2.9,1.5),(3,1,1),CR),B((-.3,2.1,3.2),(3,1,1),CR),     # a turnover
        B((-5.4,2.1,-3.4),(5,2,2),smooth(FISH,False),north=dots((4,0,INK))),B((-6.4,2.1,-3.9),(1,2,3),smooth(FISH,False)),B((-3.8,4,-2.9),(2,1,1),plain(TOPS[3])),   # a fish
        *carrot(1.3,2.1,-2.6,12),*carrot(2.8,2.1,-2.2,-8),
        B((4,2.1,-3.4),(2,2,2),smooth(APPLE)),B((4.6,4,-2.9),(1,1,1),plain(SPRUCE[1])),       # an apple
        B((3.2,2.1,.6),(3,3,3),smooth(CREAM),up=dots((1,1,BROTH[2]))),B((6,2.9,1.6),(1,1,1),smooth(CREAM,False))]
    def slice_(i): return turn([B((-.5,1.1,-3),(1,1,5),smooth(FLESH,False)),B((-.5,1.9,-3.3),(1,1,5),smooth(APPLE,False))],(0,(i-2)*27,0),(0,1.1,2.4))
    slices=[c for i in range(5) for c in slice_(i)]+[B((-.5,2.1,1.6),(1,1,1),plain(TOPS[3]))]
    bites=turn([B((-5.6,2.1,-.5),(12,1,1),timber(BIRCH)),*[B((x,1.2,-1.5),(3,3,3),smooth(m,False),up=lambda im:im.putpixel((1,1),CRUST[0])) for x,m in((-4.4,CRUST),(-1,FISH),(2.4,CRUST))]],(0,28,0),(0,1,0))
    cup=[*hoop('y',(0,1,0),5,4,1,smooth(VERDI)),*octo('y',(0,1,0),4,1,plain(COAL[1])),
        *[c for x,z,a,b,k in((-1,-1,-9,10,6),(1,-1,-10,-8,7),(0,1,8,2,6),(-1.2,.8,6,13,5),(1.2,.6,4,-14,6)) for c in turn([B((x-.5,1.6,z-.5),(1,k,1),cr)],(a,0,b),(x,2,z))]]
    jar=[*tube('y',(0,1,0),6,5,smooth(AMBER),'high'),*tube('y',(0,1.2,0),6,1,plain(AMBER[4]),'none',grow=.06),*tube('y',(0,5.6,0),7,1,woven(CLOTHRED),'both'),
        *turn([B((-.5,6,-.5),(1,3,1),timber(BIRCH)),],(0,0,18),(0,6,0)),*[B((x,1,z),(1,1,1),plain(CRUMB[2])) for x,z in((-4,-1),(3.2,-2.4),(-2,3.4),(3.4,2))],B((-1.5,2.4,-3.2),(3,2,1),smooth(CREAM,False),north=rows("o.o",".o.",key={'o':CRUST[1]}))]
    food={'loaf':loaf,'turnover':turnover,'stew':stew,'cake':cake,'feast':feast,'apple_slices':slices,'fish_bites':bites,'carrot_sticks':cup,'honey_oats':jar}
    wisp=[".ww.","..ww","..ww",".ww.","ww..",".ww."]
    return [Bone('root',None,Z),Bone('dish','root',Z),
     Bone('plate','dish',Z,[*octo('y',(0,0,0),9,1,smooth(CLAY,False)),*hoop('y',(0,.6,0),12,1,2,smooth(CREAM,False))]),
     Bone('tin','dish',Z,[*octo('y',(0,0,0),8,1,iron(TIN,0,True)),*hoop('y',(0,.4,0),10,1,1,iron(TIN,0,True)),card('up',(-2.5,1.08,-3.6),["#...#","#...#",".....",".###."],{'#':TIN[0]}),B((-3.5,.2,-5.7),(7,3,1),smooth(TIN,False),north=rows('.#...#.','.#...#.','..###..',key={'#':COAL[2]}))]),
     Bone('food','dish',(0,1.2,0)),*[Bone(n,'food',(0,1.2,0),c) for n,c in food.items()],
     Bone('steam','dish',(0,6,0)),*[Bone(f'steam_{i}','steam',(x,6,z),[card(('north','south'),(x-2,6,z),wisp,{'w':h('F4F1EA')})]) for i,x,z in((1,-2.2,0),(2,2,1),(3,0,-1.6))]]
def dishes_moves():
    def wisp(i,L=2):   # up out of the dish, thin at both ends, one after the other
        a=(i-1)*.6; k=[(0,(0,0,0)),(a,(0,0,0)),(round(a+.7,2),(0,3,0)),(L,(0,3,0))] if a else [(0,(0,0,0)),(.7,(0,3,0)),(L,(0,3,0))]
        s=[(0,OFF)]+([(a,OFF)] if a else [])+[(round(a+.25,2),(.7,.8,.7),S),(round(a+.5,2),(.6,.7,.6)),(round(a+.7,2),OFF,S),(L,OFF)]
        k[-1]=(L,(0,0,0)); return {'position':k,'scale':s}
    gone={f'steam_{i}':{'scale':[(0,OFF),(.6,OFF)]} for i in(1,2,3)}
    bite=lambda a,b:[(a,b[0]),(round(a+.05,2),b[1],Q)]
    return {'idle':(2,'loop',{f'steam_{i}':wisp(i) for i in(1,2,3)}),
     'serve':(.6,'once',{**gone,'dish':{'position':[(0,(0,4,0)),(.25,Z,IN),(.3,(0,.5,0),Q),(.35,Z,IN),(.6,Z)],'rotation':[(0,Z),(.25,Z),(.3,(2.5,0,2),Q),(.35,(-2,0,-1.5),S),(.4,(1.3,0,1),S),(.45,(-.8,0,-.6),S),(.5,(.4,0,.3),S),(.6,Z,S)]},'food':{'scale':[(0,ON),(.25,(.97,1.05,.97)),(.3,(1.07,.86,1.07),Q),(.4,(.98,1.05,.98),S),(.6,ON,S)],'position':[(0,Z),(.25,Z),(.35,(0,.7,0),Q),(.45,Z,IN),(.6,Z)]}}),
     # Bites at 0.1, 0.35 and 0.6. Hide the food after it, or it is back.
     'eaten':(.8,'hold',{**{k:{'scale':[(0,OFF),(.8,OFF)]} for k in gone},'food':{'scale':[(0,ON),(.1,(1.05,1.05,1.05),S),(.15,(.78,.78,.78),Q),(.3,(.78,.78,.78)),(.35,(.84,.84,.84)),(.4,(.5,.5,.5),Q),(.55,(.5,.5,.5)),(.6,(.56,.56,.56)),(.65,(.2,.2,.2),Q),(.7,OFF),(.8,OFF)],'rotation':[(0,Z),(.1,(0,0,3)),(.15,(0,0,-8),Q),(.3,Z,S),(.4,(0,0,8),Q),(.55,Z,S),(.65,(0,0,-8),Q),(.8,Z)]},'dish':{'position':[(0,Z),(.15,(0,-.0,0)),(.8,Z)],'rotation':[(0,Z),(.15,(1.5,0,0),Q),(.25,Z,S),(.4,(-1.5,0,0),Q),(.5,Z,S),(.65,(1.5,0,0),Q),(.8,Z,S)]}})}

# ---- R3-4, the rod stand: whoever fishes stands behind it, the rod leans out over the water in front ------------------------------

WORM=ramp('8C4A44 B0665C D28A7C E8AC9C F8D0C2')
def dock_rod(_=None):
    T_,I,L=timber(SPRUCE),iron(CAST),26     # L: degrees it leans
    def pebbles(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),tone(STONE,1+hash_(x//2,y//2,3)%3+(x%2==0 and y%2==0)))
    def speck(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),BIRCH[1] if hash_(x,y,7)%5==0 else BIRCH[2])
    G=lambda sz:dict.fromkeys(FACES,pebbles); cork=lambda sz:dict.fromkeys(FACES,speck); V=smooth(CLOTHRED,False); M=smooth(WORM,False)
    by,bz=5,1; at=lambda y:(0,by+y,bz)
    return [Bone('root',None,Z),
     Bone('stand','root',Z,[*octo('y',(0,.2,0),10,1,T_),*hoop('y',(0,0,0),11,6,1,T_),*hoop('y',(0,.8,0),11,1,1,I,grow=.15),*hoop('y',(0,4.2,0),11,1,1,I,grow=.15),*octo('y',(0,3.9,0),9,1,G),
        B((-1.5,4.3,-2.8),(3,2,1),timber(OAK)),B((2,4.6,1),(2,1,2),G),B((-3.6,4.5,-1.6),(2,1,2),G),
        # The tin of bait, and one who is leaving it.
        *tube('y',(7.8,0,-2),4,3,iron(TIN)),B((6.8,2.6,-3),(2,1,2),plain(LEATHER[0]),grow=.2),B((7,3.2,-1.6),(1,1,1),M),
        *turn([B((8.6,3.2,-2.4),(1,1,1),M),B((9.2,2.4,-2.4),(1,1,1),M,grow=-.05),B((9.3,1.5,-2.4),(1,1,1),M,grow=-.1)],(0,20,0),(7.8,3,-2)),
        *turn([B((6.2,0,1.4),(4,1,4),iron(TIN),up=rows(".cc.","cyyc","cyyc",".cc.",key={'c':CLAY[2],'y':GOLD[3]}))],(0,30,0),(8.2,0,3.4))]),
     leaning(Bone('rod_1','root',at(0),[B((-1,by-3,bz-1),(2,8,2),cork,grow=-.2),B((-1,by+4.6,bz-1),(2,1,2),iron(BRASS),grow=-.1),B((-.5,by+5,bz-.5),(1,3,1),V)]),-L,0,0),
     Bone('reel','rod_1',(0,by+2.4,bz+2.4),[*[c for x in(-1.5,.5) for c in octo('x',(x,by+2.4,bz+2.4),3,1,iron(BRASS))],B((-1,by+1.4,bz+1.4),(2,2,2),woven(LINEN),grow=-.1),B((1.4,by+1.9,bz+1.9),(1,1,2),iron(IRON),grow=-.2),B((1.9,by+1.9,bz+3),(2,1,1),timber(BIRCH),grow=-.1)]),
     Bone('rod_2','rod_1',at(8),[B((-.5,by+8,bz-.5),(1,6,1),V,grow=-.12),B((-.5,by+8,bz-.5),(1,1,1),iron(BRASS),grow=.1),B((-.5,by+11,bz-1.2),(1,1,1),iron(TIN),grow=-.2)]),
     Bone('rod_3','rod_2',at(14),[B((-.5,by+13.7,bz-.5),(1,7,1),V,grow=-.24),B((-.5,by+14,bz-.5),(1,1,1),iron(BRASS),grow=-.02),B((-.5,by+19.8,bz-.7),(1,1,1),iron(TIN),grow=-.15)]),
     leaning(Bone('line','rod_3',at(20.4),[B((-.5,by+20.4-24,bz-.5),(1,24,1),plain('F4F1E6'),grow=-.4)]),L,0,0),
     Bone('float','line',(0,by-3.5,bz),[B((-1,by-4.5,bz-1),(2,1,2),smooth(CREAM,False)),B((-1,by-3.5,bz-1),(2,1,2),V),B((-.5,by-2.7,bz-.5),(1,1,1),V,grow=-.15)])]
def dock_moves():
    def bend(*ks):     # (time, degrees, ease): the three parts share a bend, the line hangs straight all the same
        out={}
        for b,k in(('rod_1',-.25),('rod_2',-.35),('rod_3',-.4),('line',1)): out[b]={'rotation':[(t,(round(v*k,2),0,0),*e) for t,v,*e in ks]}
        return out
    sway=lambda L,a:bend(*[(t,v[0]) for t,v in osc(L,(a,0,0))])
    def with_line(d,*k): d['line']['scale']=list(k); return d
    return {'idle':(2,'loop',with_line(sway(2,2),(0,OFF),(2,OFF))),
     # Back, over, and the line is out at 0.3.
     'cast':(.5,'hold',{**with_line(bend((0,0),(.15,-62,S),(.3,42,IN),(.4,-14,S),(.5,0,S)),(0,OFF),(.2,OFF),(.25,(1,.25,1)),(.3,ON,Q),(.5,ON)),'reel':rot((0,Z),(.2,Z),(.3,(-540,0,0)),(.5,(-720,0,0),Q))}),
     'wait':(1,'loop',{**with_line(sway(1,3),(0,ON),(1,ON)),'float':pos(*osc(1,(0,.5,0)))}),
     # Right down at 0.1. It stays down, jerking, while the animation holds.
     'bite':(.4,'hold',{**with_line(bend((0,0),(.1,105,Q),(.2,80,S),(.3,108,S),(.4,96,S)),(0,ON),(.4,ON)),'float':pos((0,Z),(.1,(0,-3,0),Q),(.2,(0,-1.4,0),S),(.3,(0,-3.2,0),S),(.4,(0,-2.6,0),S))}),
     # The fish leaves the water at 0.2.
     'pull':(.6,'once',{**with_line(bend((0,96),(.1,112,S),(.2,-50,Q),(.35,18,S),(.45,-8,S),(.6,0,S)),(0,ON),(.1,ON),(.2,(1,.45,1),Q),(.35,(1,.1,1)),(.4,OFF),(.6,OFF)),'float':pos((0,(0,-2.6,0)),(.1,(0,-3,0)),(.2,Z,Q),(.6,Z)),'reel':rot((0,Z),(.4,(720,0,0),Q),(.6,(720,0,0)))})}

# ---- R3-5, the fish -----------------------------------------------------------------------------------------------------------

def fish(_=None):
    def scales(im):    # clay back, silver sides, pale belly
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),(CLAY[2] if (x+y)%3 else CLAY[1]) if y==0 else CLAY[3] if y==1 and x%2 else FISH[4] if y==H-1 else FISH[3] if (x+y)%2 else FISH[2])
    def back(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),CLAY[1] if y%3==1 and 0<x<W-1 else CLAY[2])
    side={'all4':scales,'up':back,'down':lambda im:im.paste(FISH[4],(0,0,*im.size))}; F=smooth(FISH,False); K={'c':CLAY[2],'l':CLAY[3],'d':CLAY[1]}
    big=rows("www","wii","wii",key={'w':h('FFFFFF'),'i':INK})
    fin=lambda n,x:Bone(n,'body',(x,1.6,-1),[card(('west','east') if x<0 else ('east','west'),(x,-1,-1),["cl.","dcl",".dc"],K)])
    return [Bone('root',None,Z),
     Bone('body','root',(0,2.5,0),[B((-2,0,-3),(4,5,5),F,**side),B((-1.5,.5,-4.4),(3,4,2),F,**side),B((-1.5,.6,1.4),(3,4,2),F,**side),
        B((-1,.9,-5),(2,1,1),smooth(CLAY,False)),B((-1,1.8,-4.8),(2,1,1),F),                                    # a lip that sulks
        B((-2.9,2,-4),(1,3,3),plain('FFFFFF'),west=big,north=lambda im:im.paste(INK,(0,1,1,3))),B((1.2,2.8,-3.8),(1,1,1),plain(INK)),
        card(('west','east'),(0,5,-2),[".clc.","clclc"],K)]),
     Bone('tail','body',(0,2.5,3.2),[B((-1,1.5,3),(2,2,1),F),card(('west','east'),(0,0,3.8),["..l","ccl","cc.","ccl","..l"],K)]),
     leaning(fin('fin_left',-2.1),0,0,-35),leaning(fin('fin_right',2.1),0,0,35)]
def fish_moves():
    f=lambda L,a,n:{'fin_left':rot(*osc(L,(0,0,-a),n,.1)),'fin_right':rot(*osc(L,(0,0,a),n,.1))}
    return {'swim':(1,'loop',{'body':rot(*osc(1,(0,8,0))),'tail':rot(*osc(1,(0,28,0),1,-.2)),**f(1,14,1)}),
     'flap':(.4,'loop',{'body':rot(*osc(.4,(0,20,10))),'tail':rot(*osc(.4,(0,48,0),1,-.2)),**f(.4,35,1)})}

# ---- R3-6, the harvest basket ------------------------------------------------------------------------------------------------------

def basket(_=None):
    W=basketry(WILLOW); R=smooth(WILLOW,False)
    def check(im):
        w,k=im.size
        for x in range(w):
            for y in range(k): a,b=x//2%2,y//2%2; im.putpixel((x,y),CLOTHRED[2] if a and b else CLOTHRED[4] if a or b else CREAM[3])
    K=lambda sz:dict.fromkeys(FACES,check); leaf=smooth(TOPS,False); ear=smooth(STRAW,False)
    stalk=lambda x,z,a,b:turn([B((x-.5,3,z-.5),(1,6,1),ear,grow=-.2),B((x-1,8.4,z-1),(2,4,2),bristle(STRAW),grow=-.15),B((x-.5,12,z-.5),(1,1,1),ear)],(a,0,b),(x,3,z))
    carrot=lambda x,z,a,b:turn([B((x-1,3.4,z-1),(2,5,2),smooth(CARROT)),B((x-.5,8.4,z-.5),(1,2,1),leaf),B((x-1.2,8.6,z-.3),(1,2,1),leaf,grow=-.1),B((x+.2,8.6,z-.7),(1,3,1),leaf,grow=-.1)],(a,0,b),(x,3.4,z))
    apple=lambda x,y,z,c:[B((x-1.5,y,z-1.5),(3,3,3),smooth(c),up=rows('...','.d.','...',key={'d':c[0]})),B((x-.5,y+2.8,z-.5),(1,1,1),plain(LEATHER[1]),grow=-.2),B((x-.1,y+2.9,z-.4),(1,1,1),leaf,grow=-.25)]
    def flower(x,z,y,c,a,b): return turn([B((x-.5,3,z-.5),(1,int(y)-3,1),leaf,grow=-.25),B((x-1.5,y,z-.5),(3,1,1),smooth(c,False)),B((x-.5,y+.02,z-1.5),(1,1,3),smooth(c,False)),B((x-.5,y+.2,z-.5),(1,1,1),plain(GOLD[3]),grow=.08)],(a,0,b),(x,3,z))
    return [Bone('root',None,Z),
     Bone('basket','root',Z,[*octo('y',(0,0,0),10,1,W),*hoop('y',(0,.4,0),12,3,1,W),*hoop('y',(0,3,0),13,4,1,W),*hoop('y',(0,6.4,0),14,1,2,R),*octo('y',(0,3.4,0),11,1,K),*pair([B((6.4,7,-2),(1,2,1),R),B((6.4,7,1),(1,2,1),R),B((6.42,8.6,-2),(1,1,4),R)]),
        # A corner of the cloth hangs out in front.
        B((-2,6.6,-7.2),(4,1,2),K,grow=.1),B((-2,4,-7.3),(4,3,1),K,grow=.05),B((-1,3,-7.28),(2,1,1),K,grow=.05)]),
     Bone('wheat','basket',(-3,3,2),[*stalk(-3.4,2.6,6,14),*stalk(-1.6,3.4,10,4),*stalk(-3,1,-2,20)]),
     Bone('carrots','basket',(3,3,2.4),[*carrot(.8,2.8,14,-2),*carrot(3.2,.9,2,-18),*carrot(2.8,2.9,14,-14)]),
     Bone('apples','basket',(0,3,-3),[*apple(-2,6.1,-2.9,APPLE),*apple(1.6,5.8,-3.2,APPLE),*apple(.2,7.4,-.4,AMBER)]),
     Bone('fish','basket',(3.6,3,-1),turn([B((3,3.6,-2),(1,6,3),smooth(FISH),grow=.3),B((3,9.6,-1.5),(1,1,2),smooth(FISH,False)),B((3,10.5,-2.5),(1,2,1),smooth(CLAY,False)),B((3,10.5,-.5),(1,2,1),smooth(CLAY,False)),B((3,10.3,-1.5),(1,1,2),smooth(CLAY,False),grow=-.05)],(0,20,-22),(3.5,4,-.5))),
     Bone('flowers','basket',(-4,3,-1.4)),
     Bone('blooms','flowers',(-4,3,-1.4),[*flower(-4,-1.6,9.4,CREAM,-8,16),*flower(-3.4,-.2,11,CLAY,2,10),*flower(-4.4,-.4,8.4,SKY,0,26)])]
def basket_moves():
    return {'idle':(2,'loop',{'blooms':rot(*osc(2,(1.5,0,2.5)))}),
     'gain':(.3,'once',{'basket':{'scale':[(0,ON),(.05,(1.06,.88,1.06),Q),(.15,(.96,1.08,.96),S),(.25,(1.05,.93,1.05),IN),(.3,ON,S)],'position':[(0,Z),(.05,Z),(.15,(0,3,0),Q),(.25,Z,IN),(.3,Z)],'rotation':[(0,Z),(.15,(0,0,4),S),(.25,Z,S),(.3,Z)]}})}

STOCK=('wheat','carrots','apples','fish','flowers')
FOOD=('loaf','turnover','stew','cake','feast','apple_slices','fish_bites','carrot_sticks','honey_oats')
MODELS={
 'ranch_stove':lambda:deliver('ranch_stove',stove,stove_moves(),[3,3.5,1.25],glows=True,hands_off=('level_1','level_2','level_3'),rest={f'puff_{i}':{'scale':OFF} for i in(1,2,3)},looks={f'level_{n}':[f'level_{i}' for i in(1,2,3) if i!=n] for n in(2,1,3)}),
 'ranch_pot':lambda:deliver('ranch_pot',pot,pot_moves(),[2,2,.5],glows=True,rest={f'bubble_{i}':{'scale':OFF} for i in(1,2)}),
 'ranch_dishes':lambda:deliver('ranch_dishes',dishes,dishes_moves(),[1.5,1.5,.25],hands_off=('plate','tin','steam',*FOOD),looks={f:[*(g for g in FOOD if g!=f),'plate' if i>4 else 'tin',*(['steam'] if i else [])] for i,f in enumerate(FOOD)}),
 'dock_rod':lambda:deliver('dock_rod',dock_rod,dock_moves(),[4,4,.5],rest={'line':{'scale':OFF}}),
 'ranch_fish':lambda:deliver('ranch_fish',fish,fish_moves(),[1.5,1,.15]),
 'harvest_basket':lambda:deliver('harvest_basket',basket,basket_moves(),[2,1.75,.5],hands_off=STOCK,looks={'full':[],'apples':[k for k in STOCK if k!='apples'],'empty':list(STOCK)}),
}
if __name__=='__main__': main(MODELS)
