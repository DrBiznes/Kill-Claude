"""Props the pets play and work with at home, batch L of docs/ENEMIES.md 8: ball, drum, banner, cup, referee's tie and whistle, guitar, crate,
roof patch, fishing rod.

    python3 art/scripts/ranch_life.py [--look | --pet] [name ...]      needs Pillow and numpy

--pet draws build/room-review/ranch-models/<name>_pet.png: the prop on a pet, about where it would hold it.
Then ranch_blockbench.py opens them in Blockbench, checks them and exports geometry and animations.
A pet that holds one stands behind it, at +Z, looking the same way.
"""
from ranch_kit import *

WARM=ramp('6A1C1C 932A28 BC3E36 D6614F EE9C82'); LEAF=ramp('2F5A22 447A2F 5E9A3F 7DB957 A6D67F'); CARROT=ramp('A84A12 CC611A EB7C27 F79A4A FFBE80'); CORK=ramp('6E1B1B 9A2A26 C53E33 DE6A55 F2A48E')
STILL=(1,'loop',{}); ROOT_={'root':{'position':Z}}      # Blockbench exports an animation without a key without its list of bones

# ---- L1, the ball ----------------------------------------------------------------------------------------------------------------

def ball(_=None):
    """Boxes about one middle, all of odd sizes, so that their pixels lie on one grid. Painted by where a pixel is on the ball."""
    M=np.array([0,5.75,0]); n0=np.array([-.62,.42,-.66]); n0/=np.linalg.norm(n0); up=np.array([.35,1,.1]); u0=np.cross(up,n0); u0/=np.linalg.norm(u0); v0=np.cross(n0,u0)
    def colour(p):
        if np.dot(p,n0)>0:
            a,b=np.dot(p,u0),np.dot(p,v0)
            if max(abs(a),abs(b))<2.6: return (CREAM[4] if round(a+b)%2 else TEAL[1]) if max(abs(a),abs(b))>1.75 else TEAL[2]
        near=min(range(3),key=lambda i:abs(p[i]))
        if abs(p[near])<.5: along=sum(int(math.floor(q+.5)) for i,q in enumerate(p) if i!=near); return LEATHER[1] if along%2 else LEATHER[2]
        clay=(p[0]>0)^(p[1]>0)^(p[2]>0); k=hash_(int(p[0]*2)+20,int(p[1]*2)+20,int(p[2]*2)+20)%9
        return tone(CLAY if clay else CREAM,2+(k==0)-(k==1))
    def box(s):
        o=[M[i]-s[i]/2 for i in range(3)]; P=[[o[i]+s[i]*(b>>i&1) for i in range(3)] for b in range(8)]; paint={}
        for f in FACES:
            a,b,d=(np.array(P[q])-M for q in QUAD[f])
            def draw(im,a=a,b=b,d=d):
                W,H=im.size
                for i in range(W):
                    for j in range(H): im.putpixel((i,j),colour(a+(b-a)*(i+.5)/W+(d-a)*(j+.5)/H))
            paint[f]=draw
        c=Cube(tuple(o),tuple(s),'ranch',paint); c.grow=.25; return c
    sizes={q for s in((11,3,3),(9,7,3),(9,5,5),(7,7,5)) for q in((s[0],s[1],s[2]),(s[0],s[2],s[1]),(s[1],s[0],s[2]),(s[1],s[2],s[0]),(s[2],s[0],s[1]),(s[2],s[1],s[0]))}
    return [Bone('root',None,Z),Bone('ball','root',(0,5.75,0),[box(s) for s in sorted(sizes)])]

# ---- L6, the drum ----------------------------------------------------------------------------------------------------------------

def drum(_=None):
    R=smooth(WARM,False); K=iron(BRASS); C=smooth(CREAM,False)
    def rope(flip):      # up on one side, down on the next
        def f(im):
            W,H=im.size
            for y in range(H): x=round(y*(W-1)/(H-1)); im.putpixel((W-1-x if flip else x,y),CREAM[4] if y%2 else CREAM[2])
        return f
    def skin(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),LINEN[4] if abs(x-W/2+.5)<1 and abs(y-H/2+.5)<1.6 else LINEN[3] if hash_(x,y,3)%6 else LINEN[2])
    stick=lambda x:[B((x-.5,8.3,-1.6),(1,1,8),timber(BIRCH),grow=-.2),B((x-.5,8.3,-2.4),(1,1,1),smooth(CREAM,False),grow=.12),B((x-.5,8.3,5),(1,1,1),R,grow=-.1)]
    out=[Bone('root',None,Z),
     Bone('drum','root',Z,[*hoop('y',(0,1,0),9,6,1,R,skip=(1,3,5,7),south=rope(False)),*hoop('y',(0,1,0),9,6,1,R,skip=(0,2,4,6),south=rope(True)),*hoop('y',(0,0,0),10,1,1,C),*hoop('y',(0,1,0),9.6,1,1,K,grow=-.2),*hoop('y',(0,7,0),10,1,1,C),*hoop('y',(0,6,0),9.6,1,1,K,grow=-.2),*octo('y',(0,6.7,0),8,1,lambda sz:{**C(sz),'up':skin}),*octo('y',(0,.2,0),8,1,C)]),
     # The strap goes from its sides back round whoever carries it.
     Bone('strap','drum',(0,7,0),[*pair([B((4.6,6.4,-.5),(1,1,2),K),*turn([B((4.7,6.4,.6),(1,1,5),smooth(LEATHER,False),grow=-.08)],(-24,0,0),(5,6.9,.6))])])]
    for s,x,a in(('left',-2.3,-14),('right',2.3,14)): out.append(leaning(Bone(f'stick_{s}','root',(x,8.8,6.2),stick(x)),6,a,0))
    return out
def drum_moves():
    # Left at 0.1 and 0.5, right at 0.3 and 0.7.
    left=rot((0,(18,0,0)),(.1,(-6,0,0),IN),(.2,(14,0,0),Q),(.4,(26,0,0),S),(.5,(-6,0,0),IN),(.6,(14,0,0),Q),(.8,(18,0,0),S))
    right=rot((0,(24,0,0)),(.2,(26,0,0),S),(.3,(-6,0,0),IN),(.4,(14,0,0),Q),(.6,(26,0,0),S),(.7,(-6,0,0),IN),(.8,(24,0,0),Q))
    thump=[(0,ON)]+[q for t in(.1,.3,.5,.7) for q in((t,ON),(round(t+.05,2),(1.03,.95,1.03)))]+[(.8,ON)]
    return {'idle':STILL,'beat':(.8,'loop',{'stick_left':left,'stick_right':right,'drum':sca(*thump),'strap':rot(*osc(.8,(3,0,0),2))})}

# ---- L7, the banner -----------------------------------------------------------------------------------------------------------------

BW,BH=23,12
def cloth_picture():
    im=Image.new('RGBA',(BW,BH),LINEN[3]); px=im.putpixel
    for x in range(BW):
        for y in range(BH):
            px((x,y),tone(LINEN,3+((x+y)%4==0)-(hash_(x,3)%5==0)))
            if y in(0,BH-1) or x in(0,BW-1): px((x,y),WARM[2])
            elif y in(1,BH-2) and x%2==0: px((x,y),YELLOW[2])
    cx,cy=11,5.6      # by hand: no two rays alike
    for k,(a,r) in enumerate(((4,5.2),(33,4.3),(62,4.8),(95,4.1),(121,4.9),(152,4.2),(178,5.4),(209,4.3),(236,4.6),(268,4.2),(301,4.9),(334,4.2))):
        for q in np.arange(1,r+.01,.25): x,y=round(cx+q*1.25*math.cos(math.radians(a))),round(cy-q*math.sin(math.radians(a))); 0<y<BH-1 and px((x,y),CLAY[3] if k%3==0 else CLAY[2])
    for x in range(BW):
        for y in range(BH):
            if math.hypot((x-cx)/1.1,y-cy)<2.3: px((x,y),CLAY[3] if x+y<cx+cy-1 else CLAY[2])
    px((16,9),CLAY[2]); px((17,9),CLAY[3])      # a drop beside it
    return im
def banner(_=None):
    pic=cloth_picture(); W=timber(OAK)
    def strip(x0,w):
        front=lambda im:im.paste(pic.crop((BW-x0-w,0,BW-x0,BH)),(0,0)); back=lambda im:im.paste(pic.crop((x0,0,x0+w,BH)),(0,0)); e=fill(WARM[2])
        return Cube((x0-11.5,8.6,-.5),(w,BH,1),'ranch',{'north':front,'south':back,'east':fill(LINEN[3]),'west':fill(LINEN[3]),'up':e,'down':e})
    def flags(xs):
        out=[]
        for i,x in xs:
            c=(CLAY,TEAL,YELLOW,WARM,GREEN)[i%5]; out+=turn([card(('north','south'),(x-1.5,5.7,0),["ccc","ldc",".d."],{'c':c[2],'l':c[3],'d':c[1]})],(0,0,(9,-6,4,-11,7,-3)[i]),(x,8.7,0))
        return out
    s1,s2,s3=strip(0,8),strip(8,7),strip(15,8)
    def pole(s): return [B((12.1*s-.5,0,-.5),(1,21,1),W,grow=.1),B((12.1*s-1,21,-1),(2,1,2),iron(BRASS),grow=-.1),B((12.1*s-.5,21.8,-.5),(1,1,1),iron(BRASS)),B((12.1*s-.5,3,-.5),(1,3,1),woven(WARM),grow=.25),B((12.1*s-.5,19.4,-.5),(1,1,1),woven(LINEN),grow=.3),B((12.1*s-.5,9,-.5),(1,1,1),woven(LINEN),grow=.3)]
    return [Bone('root',None,Z),Bone('pole_left','root',(-12.1,0,0),pole(-1)),Bone('pole_right','root',(12.1,0,0),pole(1)),
     Bone('cloth_1','root',(-11.8,14,0),[s1,*flags([(0,-9.6),(1,-5.6)])]),Bone('cloth_2','root',(0,14,0),[s2,*flags([(2,-1.7),(3,1.9)])]),Bone('cloth_3','root',(11.8,14,0),[s3,*flags([(4,5.7),(5,9.6)])])]
def banner_moves():
    L=1.6; c1,c2,c3=[],[],[]
    for i in range(17):         # the middle strip stays between the edges of the two others
        t=round(i*.1,2); w=2*math.pi*t/L; a=13*math.sin(w); b=13*math.sin(w+1.3); z1=-8.3*math.sin(math.radians(a)); z3=-8.3*math.sin(math.radians(b))
        c1.append((t,(0,round(a,2),0))); c3.append((t,(0,round(-b,2),0))); c2.append((t,(0,0,round((z1+z3)/2,2)),(0,round(math.degrees(math.asin(max(-.7,min(.7,(z1-z3)/7)))),2),0)))
    return {'idle':STILL,'wave':(L,'loop',{'cloth_1':rot(*c1),'cloth_3':rot(*c3),'cloth_2':{'position':[(t,p) for t,p,_ in c2],'rotation':[(t,r) for t,_,r in c2]}})}

# ---- L4, the winner's cup ------------------------------------------------------------------------------------------------------------

def cup(_=None):
    def daub(im):       # gold paint, a brush's streaks, and tin where it has come off
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),TIN[2] if hash_(x,y,31)%17==0 else tone(GOLD,2+(hash_(x,y//2,4)%4==0)-(hash_(x,y//2,8)%5==0)))
        if H>3:
            for x in range(W): im.putpixel((x,H-1),GOLD[1])
    D=lambda sz:dict.fromkeys(FACES,daub); T=iron(TIN); star=smooth(WARM,False)
    ear=[B((2.3,5.6,-.5),(1,1,1),D),B((3.1,3,-.5),(1,3,1),D),B((3.1,5.4,-.5),(1,1,1),D,grow=-.03),B((2.3,2.3,-.5),(1,1,1),D)]
    c=(.7,4.3,-2.75)      # not quite in the middle, not quite straight
    return [Bone('root',None,Z),
     Bone('cup','root',(0,4,0),[*hoop('y',(0,1,0),5,6,1,D),*hoop('y',(0,6.7,0),5.2,1,1,T,grow=-.05),*octo('y',(0,1.2,0),4,1,T),*octo('y',(0,.1,0),5.4,1,D,wide=2),*ear,*turn(mirror([B((2.3,5.3,-.5),(1,1,1),D),B((3.1,2.7,-.5),(1,3,1),D),B((3.1,5.1,-.5),(1,1,1),D,grow=-.03),B((2.3,2,-.5),(1,1,1),D)]),(0,0,-6),(-2.6,4,0)),
        *turn([B((c[0]-.5,c[1]-.2,c[2]),(1,2,1),star,grow=-.08),B((c[0]-1.5,c[1]-.3,c[2]+.02),(3,1,1),star,grow=-.04)],(0,0,10),c),
        *[q for a in(-24,44) for q in turn([B((c[0]-.5,c[1]-1.8,c[2]+.04),(1,2,1),star,grow=-.1)],(0,0,a),c)]])]

# ---- L5, the referee's tie and whistle: y 0 z 0 is the pet's front, three pixels up --------------------------------------------------------

def referee(_=None):
    K=iron(BRASS); t,w=smooth(TEAL,False),smooth(CREAM,False); s=smooth(CLOTH,False)
    wing=[B((.5,-1,-1),(1,2,1),t,grow=-.04),B((1.42,-1,-1),(1,2,1),w,grow=-.04),B((2.3,-1.5,-1.02),(1,3,1),t,grow=.02)]
    return [Bone('root',None,Z),
     Bone('tie','root',Z,[B((-.5,-.5,-1.2),(1,1,1),s,grow=.3)]),Bone('tie_right','tie',(.5,0,-.5),wing),Bone('tie_left','tie',(-.5,0,-.5),mirror(wing)),
     Bone('string','tie',(0,-.6,-.6),[*turn([B((-.5,-3.2,-.9),(1,3,1),plain(CLOTH[3]),grow=-.36)],(0,0,14),(0,-.6,-.6)),*turn([B((-.5,-3.2,-.9),(1,3,1),plain(CLOTH[3]),grow=-.36)],(0,0,-14),(0,-.6,-.6))]),
     Bone('whistle','tie',(0,-3,-1),[*tube('x',(-.5,-3.9,-1),2,1,K,grow=.1),B((-.5,-3.5,-3),(1,1,2),K,grow=.02),B((-.5,-3,-1.4),(1,1,1),plain(INK),grow=-.22),B((-.5,-3.3,-.1),(1,1,1),iron(TIN),grow=-.2)])]
CLOTH=WARM
def referee_moves():
    up=(0,5.4,-1.4); shake=[(round(.25+.05*i,2),(0,5.4+(.25 if i%2 else -.1),-1.4)) for i in range(7)]
    # Up at the mouth at 0.2, blown until 0.6.
    return {'idle':STILL,'blow':(.8,'once',{'whistle':{'position':[(0,Z),(.2,up,Q),*shake,(.6,up),(.8,Z,S)],'rotation':[(0,Z),(.2,(0,180,0),Q),(.6,(0,180,0)),(.8,(0,0,0),S)]},
        'string':sca((0,ON),(.1,(1,.4,1)),(.2,(1,.15,1)),(.6,(1,.15,1)),(.8,ON,S)),
        'tie_left':rot((0,Z),(.2,(0,0,-14),Q),*[(round(.25+.05*i,2),(0,0,-14+(6 if i%2 else -6))) for i in range(7)],(.8,Z,S)),'tie_right':rot((0,Z),(.2,(0,0,14),Q),*[(round(.25+.05*i,2),(0,0,14+(-6 if i%2 else 6))) for i in range(7)],(.8,Z,S))})}

# ---- L8, the little guitar: strings up, its neck to the front -----------------------------------------------------------------------------

def guitar(_=None):
    def lid(im):        # a cigar box: a red band, a gold line, a hole
        W,H=im.size; wood(OAK,99,True,2,False)(im); 
        for x in range(W): im.putpixel((x,0),WARM[2]); im.putpixel((x,H-1),WARM[2]); im.putpixel((x,H-2),GOLD[3])
        for x in range(1,4): im.putpixel((x,2),INK)
        for y in(1,3): im.putpixel((2,y),INK)
    def side(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),WARM[2] if y==0 else GOLD[2] if x%3==1 else OAK[2])
    N=timber(WALNUT)
    def frets(im):
        W,H=im.size
        for y in range(1,H,2):
            for x in range(W): im.putpixel((x,y),BRASS[3])
    peg=lambda x,z:B((x,1.3,z),(1,1,1),smooth(CREAM,False),grow=-.22)
    return [Bone('root',None,Z),
     Bone('guitar','root',(0,1,3),[B((-2.5,0,.4),(5,2,6),timber(OAK),up=lid,all4=side),B((-1,1.1,-4.6),(2,1,6),N,up=frets),B((-1.5,.95,-6.4),(3,1,2),N),*[peg(x,z) for x in(-2.2,1.2) for z in(-6.3,)],peg(1.2,-5.1),B((-1.5,1.9,4.6),(3,1,1),timber(WALNUT),grow=-.2),
        *pair([B((1.75,-.05,5.65),(1,1,1),iron(BRASS),grow=-.1),B((1.75,-.05,.15),(1,1,1),iron(BRASS),grow=-.1)])]),
     Bone('strings','guitar',(0,2.4,0),[B((x-.5,1.95,-5.5),(1,1,11),plain(LINEN[4] if x else GOLD[4]),grow=-.43) for x in(-.7,0,.7)])]
def guitar_moves():
    return {'idle':STILL,'strum':(.4,'loop',{'guitar':rot((0,Z),(.1,(0,0,-5),Q),(.2,Z,S),(.3,(0,0,3),S),(.4,Z,S)),'strings':pos((0,Z),(.05,(.15,0,0)),(.1,(-.15,0,0)),(.15,(.1,0,0)),(.2,Z),(.25,(-.15,0,0)),(.3,(.15,0,0)),(.35,(-.1,0,0)),(.4,Z))})}

# ---- L3, the apple crate ---------------------------------------------------------------------------------------------------------------------

def crate(_=None):
    T=timber(PINE); P=timber(OAK); leaf_=smooth(LEAF,False)
    apple=lambda x,y,z,c=WARM:[B((x-1.5,y,z-1.5),(3,3,3),smooth(c)),B((x-.5,y+2.7,z-.5),(1,1,1),plain(LEATHER[0]),grow=-.22),B((x-.1,y+2.8,z-.3),(1,1,1),leaf_,grow=-.25)]
    def carrot(x,y,z,a): return turn([B((x-3,y,z-1),(5,2,2),smooth(CARROT),grow=-.05),B((x-4,y+.5,z-.5),(1,1,1),smooth(CARROT,False)),B((x+1.8,y+.5,z-.5),(2,1,1),leaf_),B((x+1.8,y+1,z-1),(2,1,1),leaf_,grow=-.12),B((x+1.8,y+.2,z+.1),(3,1,1),leaf_,grow=-.15)],(0,a,0),(x,y,z))
    slats=[B((-5.5,y,-4+o),(11,2,1),T) for y,o in((.6,0),(3.4,.05))]+[B((-5.5,y,3-o),(11,2,1),T) for y,o in((.6,0),(3.4,.05))]+pair([B((4.45,y,-3.5),(1,2,7),T,grow=-.03) for y in(.62,3.42)])
    posts=[B((x,0,z),(1,6,1),P,grow=.02) for x in(-4.6,3.6) for z in(-3.1,2.1)]
    return [Bone('root',None,Z),
     Bone('crate','root',Z,[B((-5,.1,-3.5),(10,1,7),T),*slats,*posts,B((-1.5,3.3,-4.2),(3,2,1),smooth(CREAM,False),north=lambda im:im.putpixel((1,0),WARM[2]))]),
     Bone('load_1','crate',(0,1,0),[*apple(-3,3,-1.5),*apple(.2,3.3,-1.7),*apple(3,2.8,-1.4),*apple(-2.9,2.7,1.6),*apple(.1,3,1.5),*apple(3,3.2,1.6),*apple(-1.4,5.2,.1),*apple(1.7,5,-.2,LEAF),B((-4,1,-3),(8,2,6),plain(WARM[0]))]),
     Bone('load_2','crate',(0,1,0),[*carrot(.3,2.6,-1.7,0),*carrot(-.4,2.7,.4,180),*carrot(.5,2.6,1.9,6),*carrot(-.2,4.3,-.8,14),*carrot(.4,4.4,1,168),*carrot(0,5.7,.2,-24),B((-4,1,-3),(8,2,6),plain(CARROT[0]))]),
     # Empty: straw, and a core.
     Bone('load_3','crate',(0,1,0),[B((-4,1,-3),(8,1,6),bristle(STRAW)),*turn([B((1,1.8,-.5),(3,1,1),bristle(STRAW),grow=-.1)],(0,35,8),(2,2,0)),B((-2.5,2,-.5),(1,2,1),smooth(CREAM,False),grow=-.1),B((-2.5,3.6,-.5),(1,1,1),smooth(WARM,False),grow=.12),B((-2.5,1.8,-.5),(1,1,1),smooth(WARM,False),grow=.12)])]

# ---- L9, the patch for the barn roof: lies flat, the outside up ------------------------------------------------------------------------------------

def roof_patch(_=None):
    def nail(x,y,z,a,bent=True): return turn([B((x-.5,y-.4,z-.5),(1,2,1),iron(IRON),grow=-.22),*([B((x-.5,y+.9,z-.5),(2,1,1),iron(IRON),grow=-.21)] if bent else [B((x-1,y+1,z-1),(2,1,2),iron(IRON),grow=-.2)])],(0,a,0),(x,y,z))
    def split(im):      # a crack from one end, a knot
        W,H=im.size
        for x in range(9): im.putpixel((x if W>H else 2,2 if W>H else x),SPRUCE[0]);
        rows(".d.","ded",".d.",key={'d':SPRUCE[1],'e':SPRUCE[0]},x0=int(W*.62) if W>H else 1,y0=1 if W>H else int(H*.62))(im)
    def board(w,y,d,c,seed,a,**k): return turn([B((-w/2,y,-d/2),(w,1,d),plank(c,seed),**k)],(0,a,0),(0,y,0))
    def nails(at,y,a): r=math.radians(a); return [q for i,(u,v,t,b) in enumerate(at) for q in nail(u*math.cos(r)+v*math.sin(r),y,-u*math.sin(r)+v*math.cos(r),t,b)]
    def sign(im):       # painted, framed, and nothing on it
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),CREAM[2+(hash_(x//3,y,2)%4==0)-(hash_(x,y,6)%23==0)])
        ImageDraw.Draw(im).rectangle((1,1,W-2,H-2),outline=GREEN[2])
        for x,y in((1,1),(W-2,1),(1,H-2),(W-2,H-2)): im.putpixel((x,y),CREAM[2])
    return [Bone('root',None,Z),
     Bone('board_1','root',Z,[*board(38,0,6,SPRUCE,3,43,up=split),*nails(((-16.5,1.4,20,True),(-15,-1.6,200,False),(16,.8,110,True),(16.8,-1.8,0,True)),1,43)]),
     Bone('board_2','root',(0,1,0),[*board(37,1.02,5,PINE,7,-46),*nails(((-16,.9,60,False),(-15.6,-1.4,310,True),(15.4,1.2,160,True)),2,-46)]),
     Bone('board_3','root',(0,2,0),[*board(17,2.04,9,OAK,1,7,up=sign),*nails(((-7.2,3.1,40,True),(7.2,3.2,250,True),(-7,-3.1,130,False),(7.1,-3,300,True)),3,7)])]
def patch_moves():
    def lands(t,tilt,h_=12):    # out of the air, a bounce, still
        k=[(0,(0,h_,0))]+([(round(t-.1,2),(0,h_,0))] if t>.1 else [])+[(t,Z,IN)]; r=[(0,tilt)]+([(round(t-.1,2),tilt)] if t>.1 else [])+[(t,Z,IN)]; s=[(0,ON if t<=.1 else OFF)]
        if t>.1: s+=[(round(t-.15,2),OFF),(round(t-.1,2),ON)]
        return {'position':k+[(round(t+.05,2),(0,.7,0),Q),(round(t+.1,2),Z,IN)],'rotation':r,'scale':s+[(.6,ON)]}
    return {'idle':STILL,'nailed':(.6,'once',{'board_1':lands(.1,(8,-14,5)),'board_2':lands(.3,(-9,16,-4)),'board_3':lands(.5,(10,-30,8))})}

# ---- L2, the fishing rod: upright, whoever holds it is behind it ---------------------------------------------------------------------------------------

def rod_(_=None):
    W=timber(SPRUCE); thread=plain(LINEN[4])
    return [Bone('root',None,Z),
     Bone('rod','root',(0,4,0),[B((-.5,1,-.5),(1,6,1),smooth(CORK,False),grow=.22),B((-1,0,-1),(2,1,2),smooth(CORK,False),grow=-.1),B((-.5,6.9,-.5),(1,6,1),W,grow=.06),B((-.5,9.4,-1.1),(1,1,1),W,grow=-.18),B((-.5,7.2,-.5),(1,1,1),iron(BRASS),grow=.2),B((-.5,7,.4),(1,1,2),iron(IRON),grow=-.15)]),
     Bone('reel','rod',(0,7.5,2.6),[B((-1,6.5,1.6),(2,2,2),woven(TEAL),grow=-.05),*pair([B((.6,6,1.1),(1,3,3),timber(BIRCH),grow=-.24)]),B((1.1,7.6,2.1),(1,1,1),iron(BRASS),grow=-.15)]),
     Bone('bend','rod',(0,12.8,0),[B((-.42,12.8,-.5),(1,5,1),W,grow=-.06),B((-.4,14.6,-1.05),(1,1,1),smooth(LEAF,False),grow=-.12),B((-.45,12.9,0),(1,5,1),thread,grow=-.44)]),
     Bone('bend_2','bend',(0,17.6,0),[B((-.6,17.5,-.45),(1,5,1),W,grow=-.18),B((-.5,17.3,-.5),(1,1,1),woven(WARM),grow=.05),B((-.5,17.4,.3),(1,1,1),iron(TIN),grow=-.28),B((-.5,17.8,0),(1,4,1),thread,grow=-.44)]),
     Bone('tip','bend_2',(0,22.2,-.2),[B((-.6,21.7,-.7),(1,1,1),iron(BRASS),grow=-.08)]),
     Bone('thread','rod',(0,8,2),turn([B((-.5,8,1.4),(1,5,1),thread,grow=-.44)],(-17,0,0),(0,8,1.9)))]
def rod_moves():
    jerk=[(0,(-6,0,0)),(.1,(-30,0,3),Q),(.2,(-12,0,0),S),(.3,(-38,0,-3),Q),(.4,(-20,0,0),S),(.5,(-26,0,2),Q),(.6,(-6,0,0),S)]
    part=lambda k:rot(*[(t,(round(x*k,2),0,round(z*k,2)),*e) for t,(x,_,z),*e in jerk])
    return {'idle':(2,'loop',{'bend':rot(*osc(2,(1.2,0,.5))),'bend_2':rot(*osc(2,(1.6,0,.8),1,-.1))}),'bite':(.6,'loop',{'bend':part(.5),'bend_2':part(.8),'rod':rot(*[(t,(round(x*.12,2),0,z),*e) for t,(x,_,z),*e in jerk]),'reel':rot((0,Z),(.1,(40,0,0),Q),(.2,(20,0,0)),(.3,(75,0,0),Q),(.4,(50,0,0)),(.5,(30,0,0)),(.6,Z))})}

# ---- On a pet ----------------------------------------------------------------------------------------------------------------------------------------------

# Where: position, turn, and what the arms do.
HELD={'ranch_ball':((0,0,-10),Z,0),'ranch_rod':((6,1,-6),(-40,0,0),-70),'ranch_crate':((0,10.6,.5),Z,170),'ranch_cup':((0,11,0),Z,170),'ranch_referee':((0,3,-3),Z,0),'ranch_drum':((0,2,-8.6),Z,-50),
 'ranch_banner':((12.1,2,-5),Z,-60),'ranch_guitar':((0,3.2,-5.4),(0,-76,38),-50),'ranch_roof_patch':((0,0,-20),Z,0)}
def on_pet(name,bones,table):
    import subagents as sub
    pet,ptex=sub.pet('clay'); gone=[b.n for b in pet if b.n.startswith('gear_') or b.n=='hurt']; pet=without(pet,gone); at,r,arms=HELD[name]
    size=pack(bones,((64,64),(128,64),(128,128),(256,128))); tex=Image.new('RGBA',(sub.SIZE[0]+size[0],256)); tex.paste(ptex,(0,0)); tex.paste(painted(bones,size),(sub.SIZE[0],0))
    for b in bones:
        for c in b.c: c.uv=(c.uv[0]+sub.SIZE[0],c.uv[1])
    moved={id(c) for b in bones for c in b.c}; assert len(moved)==sum(len(b.c) for b in bones)
    for b in bones:
        if b.p is None: b.n,b.p='prop','hold'
        elif b.p=='root': b.p='prop'
    hold=leaning(Bone('hold',None,Z),*r); out=[]; every_=[*pet,hold,*bones]; ps=[q for _,P in posed(every_,{'hold':{'position':[(0,at)]}},0) for q in P]; frame=[min(q[i] for q in ps) for i in range(3)],[max(q[i] for q in ps) for i in range(3)]
    for n,(L,_,tr) in table.items():
        more={'hold':{'position':[(0,at)]},**{f'arm_{s}':{'rotation':[(0,(arms,0,0))]} for s in('left','right')}}
        for t,y,p in(((0,30,18),(0,0,6),(0,-50,20),(0,150,18)) if n=='idle' else [(L*f,30,18) for f in(.13,.38,.63,.88)]): out.append(shot(every_,tex,{**{k:v for k,v in tr.items()},**more},t,y,p,340,frame))
    im=Image.new('RGB',(1360,340*((len(out)+3)//4)))
    for i,q in enumerate(out): im.paste(q,(i%4*340,i//4*340))
    im.save(LOOKS/f'{name}_pet.png')

LOADS=('load_1','load_2','load_3')
def make(name,build,table,box,**k):
    def go():
        deliver(name,build,table,box,**k)
        if '--pet' in sys.argv: b=build(); on_pet(name,without(b,LOADS[1:]) if name=='ranch_crate' else b,table)
    return go
MODELS={
 'ranch_ball':make('ranch_ball',ball,{'idle':STILL},[1.5,1.25,.4],hands_off=('ball',),rest=ROOT_),
 'ranch_drum':make('ranch_drum',drum,drum_moves(),[1.5,1.25,.4]),
 'ranch_banner':make('ranch_banner',banner,banner_moves(),[2.5,2,.75],hands_off=('pole_left','pole_right')),
 'ranch_cup':make('ranch_cup',cup,{'idle':STILL},[1,1,.25],rest=ROOT_),
 'ranch_referee':make('ranch_referee',referee,referee_moves(),[1,1,0]),
 'ranch_guitar':make('ranch_guitar',guitar,guitar_moves(),[1.5,1,.1]),
 'ranch_crate':make('ranch_crate',crate,{'idle':STILL},[1.5,1.25,.3],hands_off=LOADS,rest=ROOT_,looks={n:[k for k in LOADS if k!=n] for n in LOADS}),
 'ranch_roof_patch':make('ranch_roof_patch',roof_patch,patch_moves(),[3,2,.5]),
 'ranch_rod':make('ranch_rod',rod_,rod_moves(),[2,2.5,.75]),
}
if __name__=='__main__': main(MODELS)
