"""The mystery box with its two machines, the combat shrine and the mountain shrine (docs/CHESTS.md 5a), out of the chests' workshop.

    python3 art/scripts/shrine_models.py      needs Pillow

Writes art/models/<name>.bbmodel, geometry, animations and textures, as chest_models.py does. All are at least two blocks wide or stand
together as one thing that is five. Times that code has to know: the blows of `strike` (every 0.4 s, four of them), the
reels of `pull` (stop at 2.7 s of 3.9), the hit of `ring` (0.55 s), the breakthrough of `raise` (0.9 s).
"""
from next_crew import *
from chest_kit import *

ROCK=ramp('34383C 4C5154 6A6F6F 8A8D87 B0B0A5'); SNOW=ramp('9FB6C6 BFD2DC E2ECEF F4F9F8 FFFFFF'); MOSS=ramp('2C3E22 43592D 5E7A3A 7E9B4B A6BE68'); BRONZE=ramp('4A2612 7A4219 B06A27 D8963D F6CB73')
for n,c in {'rock':ROCK,'snow':SNOW,'moss2':MOSS,'bronze':BRONZE}.items(): MAT[n]=(c[2],c[3],c[1],c[3],c[1]); NAME[id(c)]=n
FLAME,EMBER=h('FFD27A'),h('FF6A4A'); LIT|={FLAME,EMBER}
MAT['flame2']=(EMBER,FLAME,EMBER,FLAME,EMBER); MAT['bulb']=(GLOWS['cream'],WHITE,GLOWS['cream'],WHITE,GLOWS['cream'])
MAT['cloud']=(h('F2F6F7'),h('FFFFFE') if False else h('FFFFFD'),h('D3DDE3'),h('FFFFFD'),h('C3D0D8'))
ASK=['.###.','##.##','...##','..##.','..#..','.....','..#..']
BIGASK=['..####..','.######.','##....##','......##','.....##.','....##..','...##...','...##...','........','...##...','...##...']
def night(seed):
    """Boards in midnight blue, painted with stars."""
    def f(im):
        wood(NIGHT,5,seed=seed)(im); W,H=im.size
        for x in range(1,W-1):
            for y in range(1,H-1):
                n=hash_(x,y,seed,11)%47
                if n==0: im.putpixel((x,y),IVORY[3])
                if n==1: im.putpixel((x,y),GOLD[2])
    return f
def sign(rows,glow,c=GOLD): return plate(c,rows,glow)
def LOOK(**k): return Look(NIGHT,IVORY,hollow(NIGHT),trim=GOLD,panel=night(3),**k)

# ---- The mystery box, 36 x 26 x 24 ------------------------------------------------------------------------------------

def box_():
    L=LOOK(straps=(-7,4),step=5,post=4); L.inside=cloth(LACQUER); L.slope=both(slope(NIGHT),lambda im:[im.putpixel((x,y),IVORY[3]) for x in range(im.size[0]) for y in range(1,im.size[1]) if hash_(x,y,5)%31==0]); L.end=both(slope(NIGHT,1),edge(IVORY))
    ask=lambda n,x: Bone(n,'body',(x+4.5,9,-12),[Cube((x,3.5,-12),(9,11,1),'gold2',{**M(GOLD),'north':sign(BIGASK_,'blue')})])
    BIGASK_=['.#####.','##...##','.....##','...###.','..##...','.......','..##...']
    bulbs=lambda n,k: Bone(n,'body',(0,16.5,-11),[Cube((-17+4*i,1.5,-12.3),(2,2,1),'bulb') for i in range(k,9,2)])
    return [Bone('root',None,Z),
     Bone('body','root',Z,trunk((-18,0,-11),(36,17,22),L)+handles(-18,8,0,36,GOLD)),
     Bone('light','body',(0,14,0),[Cube((-15,14,-8),(30,0,16),'white',None,['up'])]),
     ask('ask_1',-17),ask('ask_2',8),bulbs('bulbs_1',0),bulbs('bulbs_2',1),
     Bone('lid','root',(0,17,11),barrel((-18,17,-11),(36,9,22),L,((2,0),(2,2),(3,5)))),
     Bone('lock','lid',(0,17,-11.5),[star_plate(-4.5,12.5,-12,9,9,GOLD,STAR7,'cream')])]
def box_anims():
    o=(98,0,0); a=(0,0,0)
    r=Rig(shut={'lid':Z,'ask_1':(None,None,ON),'ask_2':(None,None,ON),'bulbs_1':(None,None,ON),'bulbs_2':(None,None,ON),**LIGHT_OFF},open={'lid':o,'ask_1':(None,None,ON),'ask_2':(None,None,ON),'bulbs_1':(None,None,ON),'bulbs_2':(None,None,ON),**LIGHT_ON})
    def chase(length,beat):
        n=round(length/beat); A=[];B=[]
        for i in range(n):
            t=round(i*beat,2); e=round(t+beat-.05,2)
            for out,on in((A,i%2==0),(B,i%2==1)): out+= [(t,ON if on else (1,1,.1)),(e,ON if on else (1,1,.1))]
        return {'bulbs_1':{'scale':A+[(length,ON)]},'bulbs_2':{'scale':B+[(length,(1,1,.1))]}}
    beat=lambda t0,L: {'scale':[(0,ON),(t0,ON),(round(t0+.15,2),(1.14,1.14,1),Q),(round(t0+.4,2),ON,S),(L,ON)]}
    return {'idle':r.anim(4,'loop','shut','shut',{**chase(4,.5),'ask_1':beat(.5,4),'ask_2':beat(1.5,4),'lid':{'rotation':[(0,Z),(2.6,Z),(2.7,(5,0,0),Q),(2.8,Z,IN),(2.85,(3,0,0),Q),(2.95,Z,IN),(4,Z)]},'light':{'scale':[(0,OFF),(2.6,OFF),(2.65,ON),(2.95,ON),(3,OFF),(4,OFF)]}}),
     'open':r.anim(.5,'hold','shut','open',{'light':{'scale':[(0,ON),(.5,ON)]},**tr(lid=[(0,Z),(.1,(-2,0,0)),(.3,(114,0,0),IN),(.4,(92,0,0),S),(.5,o,S)],root=(None,[(0,Z),(.1,Z),(.25,(0,3,0),Q),(.4,Z,IN),(.5,Z)],[(0,ON),(.1,(1.06,.88,1.06)),(.25,(.96,1.08,.96)),(.4,(1.05,.93,1.05)),(.5,ON)]))}),
     'opened':r.anim(1,'loop','open','open',{**chase(1,.1),'lid':{'rotation':wag(1,o,(94,0,0))},'ask_1':beat(0.05,1),'ask_2':beat(.55,1),'root':{'rotation':[(0,Z),(.25,(0,0,.8),S),(.75,(0,0,-.8),S),(1,Z,S)]}}),
     'close':r.anim(.4,'hold','open','shut',{**tr(lid=[(0,o),(.25,Z,IN),(.3,(9,0,0),Q),(.4,Z,IN)],root=(None,None,[(0,ON),(.25,ON),(.3,(1.05,.9,1.05)),(.4,ON,S)])),'light':{'scale':[(0,ON),(.25,OFF),(.4,OFF)]}})}

# ---- The hammer: brings your weapon up to date, 24 x 40 x 24 ------------------------------------------------------------

ARROW=['...#...','..###..','.#####.','#######','..###..','..###..','..###..']
def hammer():
    L=LOOK(step=5); top=both(wood(NIGHT,5),rim_(GOLD))
    stand=trunk((-11,0,-12),(22,11,22),L)+[Cube((-9.5,9.5,-10.5),(19,1,19),'night',{'up':top},['up'])]
    steel=lambda o,sz: bar(o,sz,STEEL)
    return [Bone('root',None,Z),
     Bone('body','root',Z,stand+[Cube((-5.5,1,-13),(11,9,1),'gold2',{**M(GOLD),'north':sign(ARROW,'cream')})]),
     Bone('anvil','body',(0,10.5,-3),[steel((-5,10.5,-7),(10,2,8)),steel((-3,12.5,-6),(6,2,6)),steel((-7,14.5,-7),(15,4,8)),steel((8,15.5,-5),(3,2,4)),steel((-9,15.5,-6),(2,3,6))]),
     Bone('post','body',Z,[bar((-2,10,5.8),(4,24,4),GOLD,4),bar((-3,31,5),(6,6,6),IVORY),Cube((-1.5,32.5,4.4),(3,3,1),'gold2',{'north':star(['o'],'cream')})]),
     Bone('arm','body',(0,34,8),[bar((-1,33,-9),(2,2,14),GOLD),bar((-1.5,32,11),(3,4,4),STEEL)]),
     Bone('head','arm',(0,34,-7),[bar((-4,27,-10),(8,9,6),STEEL,0,north=sign(STAR5,'cream',STEEL)),bar((-4.5,25,-10.5),(9,2,7),IRON),bar((-4.5,33.5,-10.5),(9,2,7),GOLD)]),
     Bone('spark','body',(0,19,-3),[Cube((x,18.6,z),(1,2,1),'bulb') for x,z in((-6,-8),(5,-7),(-7,0),(6,-1),(0,-9))])]
def rim_(c):
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                if min(x,y,W-1-x,H-1-y)<1: im.putpixel((x,y),c[2])
    return f
def hammer_anims():
    up=(18,0,0); hit=(-29,0,0); hi=(38,0,0)   # the head stays level
    level=lambda ks: [(t,tuple(-v for v in a),*e) for t,a,*e in ks]
    r=Rig(shut={'arm':up,'head':(-18,0,0),'spark':(None,None,OFF)})
    blow=[(0,up),(.2,hi,S)]; sp=[(0,OFF)]; an=[(0,ON)]
    for t in(.4,.8,1.2,1.6):
        blow+=[(t,hit,IN)]+([(round(t+.05,2),(-16,0,0),Q),(round(t+.2,2),hi,S)] if t<1.6 else [])
        sp+=[(round(t-.05,2),OFF),(t,(1,1,1)),(round(t+.1,2),(1.5,2.2,1.5),Q),(round(t+.15,2),OFF)]; an+=[(round(t-.05,2),ON),(t,(1.06,.88,1.06)),(round(t+.1,2),ON,S)]
    blow+=[(1.75,(-22,0,0)),(2,up,S)]; sp.append((2,OFF)); an.append((2,ON))
    return {'idle':r.anim(3,'loop','shut','shut',{'arm':{'rotation':wag(3,up,(21,0,0))},'head':{'rotation':level(wag(3,up,(21,0,0)))}}),'strike':r.anim(2,'once','shut','shut',{'arm':{'rotation':blow},'head':{'rotation':level(blow)},'spark':{'scale':sp},'anvil':{'scale':an}})}

# ---- The reels: another weapon for yours, 24 x 38 x 20 --------------------------------------------------------------------

ICONS=[(['.....#','....#.','...#..','#.#...','.#....','#.#...'],STEEL[1]),(['......','######','######','##.#..','###...','##....'],RED[2]),(['..#...','..#...','#####.','.###..','.###..','#...#.'],GOLD[1]),(['.####.','##..##','...##.','..##..','......','..##..'],TEAL[1])]
def frame(c):
    def f(im):
        W,H=im.size; m=im.copy(); metal(c)(im); im.paste(m.crop((2,1,W-2,H-1)),(2,1))
    return f
def reels():
    L=LOOK(step=5)
    def icon(i): return both(fill(IVORY[3]),art(ICONS[i%4][0],{'#':ICONS[i%4][1]}))
    def reel(n,x,k): return Bone(n,'body',(x+3,20,-3),[Cube((x,16,-7),(6,8,8),'ivory2',{'north':icon(k),'up':icon(k+1),'south':icon(k+2),'down':icon(k+3),'east':fill(GOLD[1]),'west':fill(GOLD[1])})])
    m=both(night(6),rim_(GOLD)); n=lambda o,sz: Cube(o,sz,'night',all_(m))
    return [Bone('root',None,Z),
     Bone('body','root',Z,trunk((-11,0,-10),(22,13,19),L)+[n((-10,12.5,0),(20,16,7)),n((-10,12.5,-8.5),(20,1,9))]
        +[Cube((x,13,-9),(2,15,17),'ivory2',{**M(IVORY),**all_(both(night(8),frame(IVORY)),('east','west'))}) for x in(-11,9)]+[bar((-9,26,-9),(18,2,9),IVORY),bar((-9,13.4,-9.2),(18,2,3),IVORY)]
        +[bar((x,15.4,-9.7),(1,11,1),GOLD) for x in(-3.5,2.5)]+[Cube((-5.5,1.5,-11),(11,9,1),'gold2',{**M(GOLD),'north':sign(ASK,'blue')})]),
     reel('reel_1',3,0),reel('reel_2',-3,1),reel('reel_3',-9,2),
     Bone('crown','body',(0,28,-2),[bar((-12,28,-10),(24,2,19),GOLD,4),Cube((-10,30,-8),(20,3,15),'night',all_(night(9))),Cube((-8,33,-6),(16,2,11),'night',all_(slope(NIGHT))),Cube((-4.5,28.5,-11),(9,9,2),'gold2',{**M(GOLD),'north':sign(STAR7,'cream')})]),
     Bone('lever','body',(-12,16,-1),[bar((-13,14,-3),(2,4,4),GOLD),bar((-12.4,18,-2),(1,11,1),IRON),Cube((-13.4,28,-3),(3,3,3),'red2',{f:metal(RED) for f in FACES})])]
def reels_anims():
    r=Rig(shut={'lever':Z,'crown':(None,None,ON),**{f'reel_{i}':Z for i in(1,2,3)}})
    def spin(stop,turns): d=-360*turns; return [(0,Z),(.25,Z),(.45,(-120,0,0),IN),(round(stop-.5,2),(d+110,0,0)),(round(stop-.1,2),(d-14,0,0),Q),(stop,(d,0,0),S),(4,(d,0,0))]
    flash=[(0,ON),(2.7,ON)]+[(round(2.7+.1*i,2),(1.12,1.12,1.06) if i%2 else ON) for i in range(1,12)]+[(4,ON)]
    return {'idle':r.anim(4,'loop','shut','shut',{'lever':{'rotation':[(0,Z),(2,Z),(2.1,(-7,0,0),Q),(2.3,Z,S),(4,Z)]}}),
     'pull':r.anim(4,'once','shut','shut',{'lever':{'rotation':[(0,Z),(.25,(-95,0,0),IN),(.35,(-88,0,0)),(.7,(12,0,0),S),(.85,Z,S),(4,Z)]},'reel_1':{'rotation':spin(2.1,5)},'reel_2':{'rotation':spin(2.4,6)},'reel_3':{'rotation':spin(2.7,7)},'crown':{'scale':flash}})}

# ---- The combat shrine: a gong between two posts, 48 x 50 x 28 -------------------------------------------------------------

def courses(c,step=5,run=9):
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                r,k=divmod(y,step); a=(x+(run//2 if r%2 else 0)); g=hash_(x//2,y,r)%9; b=hash_(a//run,r,W)%3-1
                im.putpixel((x,y),c[0] if (k==step-1 and H>step) or a%run==run-1 else c[4] if y==0 and g<5 else c[3] if k==0 or a%run==0 else tone(c,2+(g==0)-(g in(1,2))+(b if g in(3,4,5) else 0)))
    return f
def thin(c): c.grow=-.1; return c   # narrower than the arm it hangs in
def gong():
    R=11.6
    def disc(y0,x0):   # the picture of the whole disc, cut into bars
        def f(im):
            W,H=im.size
            for i in range(W):
                for j in range(H):
                    x,y=i-W/2+.5,y0+H-j-.5; d=(x*x+y*y)**.5; a=-x-y*-1; up=(y-x)/R
                    if d>9.4: k=3 if up>.2 else 1 if up<-.5 else 2; im.putpixel((i,j),GOLD[k]); continue
                    k=2+(up>.55)-(up<-.6); k-=int(d)%4==3; k+=hash_(i,int(y)+20)%9==0
                    im.putpixel((i,j),tone(BRONZE,k))
        return f
    slabs=[(12,8,3),(18,5,3),(22,-5,10),(18,-8,3),(12,-11,3)]; G=24
    g=[Cube((-w/2,G+y,-1),(w,k,2),'bronze',{**M(GOLD),'north':disc(y,0),'south':disc(y,0)}) for w,y,k in slabs]
    crossed=['r.......r','rr.....rr','.rr...rr.','..rr.rr..','...rrr...','...rrr...','..rr.rr..','g.r...r.g','.gg...gg.']
    boss=Cube((-5.5,G-5.5,-2),(11,11,1),'gold2',{**M(GOLD),'north':both(plate(GOLD,['.'],'red'),art(crossed,{'r':GLOWS['red'],'g':GLOWS['cream']}))})
    band=lambda x: [bar((x,7,-3),(6,2,6),GOLD),bar((x,20,-3),(6,2,6),GOLD),bar((x,34,-3),(6,2,6),GOLD)]
    red=lambda o,sz: Cube(o,sz,'lacquer',all_(wood(LACQUER,4,upright=sz[1]>sz[0])))
    stone=courses(STONE)
    def bowl(n,x,z): return Bone(n,'root',(x,9,z),[bar((x-1,4,z-1),(2,3,2),STEEL),bar((x-3,7,z-3),(6,2,6),STEEL),*ring(x-4,9,z-4,8,2,8,GOLD)])
    def lick(im):   # bright below, torn above
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),EMBER if y<H*(.1+.13*(hash_(x,W,H)%4)) else FLAME)
    fl=lambda x,y,z,w,k: Cube((x-w/2,y,z-w/2),(w,k,w),'flame2',{**all_(lick,SIDES),'up':fill(EMBER)})
    def fire(n,x,z): return Bone(n,'root',(x,9,z),[fl(x,9,z,3,6),fl(x-1.7,9,z+1.3,2,4),fl(x+1.8,9,z-1,2,3),fl(x+1.2,9,z+1.8,1,5),fl(x-1.5,9,z-1.6,1,3),fl(x+.3,14.5,z-.2,1,2)])
    return [Bone('root',None,Z),
     Bone('body','root',Z,[Cube((-23,.8,-13),(46,2,26),'stone2',all_(stone))]+ring(-24,0,-14,48,3,28,CLAY,3)+[Cube((-19,2.8,-8),(38,3,16),'stone2',all_(stone))]
        +[red((x,6,-2),(4,33,4)) for x in(-20,16)]+[q for x in(-21,15) for q in band(x)]+[bar((x,6,-3.5),(7,1,7),GOLD) for x in(-21.5,14.5)]),
     Bone('roof','body',(0,39,0),[bar((-1,40,2.4),(2,2,8),GOLD),red((-21,39,-2),(42,3,4)),red((-24,42,-3.5),(48,3,7)),bar((-20,45,-2.5),(40,1,5),GOLD),*[bar((x,43,-4),(4,4,8),GOLD) for x in(-26,22)],*[bar((x,47,-2),(3,3,4),GOLD) for x in(-27,24)],Cube((-4.5,38,-4.5),(9,9,1),'gold2',{**M(GOLD),'north':plate(GOLD,STAR7,'red')})]),
     Bone('gong','body',(0,40,0),g+[boss]+[Cube((x,34.5,-.5),(1,5,1),'steel2') for x in(-5.8,4.8)]),
     Bone('mallet','body',(0,40,9),[thin(bar((-1,23,8),(2,17,2),GOLD)),bar((-3,20,5),(6,6,7),RED),bar((-3.5,21,6),(7,4,2),GOLD)]),
     bowl('bowl_1',-19,-10),bowl('bowl_2',19,-10),fire('fire_1',-19,-10),fire('fire_2',19,-10)]
def gong_anims():
    B={'gong':Z,'mallet':Z,'roof':(None,None,ON)}
    r=Rig(shut={**B,'fire_1':(Z,None,ON),'fire_2':(Z,None,ON)},out={**B,'fire_1':(Z,None,OFF),'fire_2':(Z,None,OFF)})
    fl=lambda L,k,ph: [(0,(k,k,k))]+[(round(i*.2,2),(k*(1+.08*((i+ph)%3-1)),k*(1+.18*(((i*2+ph)%5)/2-1)),k*(1+.08*((i+ph+1)%3-1)))) for i in range(1,round(L/.2))]+[(L,(k,k,k))]
    T=.55; sw=[(0,Z),(T,Z)]; t=T; amp=38
    for i in range(7):
        t=round(t+(.15 if i==0 else .25),2); sw.append((t,(amp*(1 if i%2==0 else -1),0,0),Q if i==0 else S)); amp*=.68
    sw+=[(2.6,Z,S),(3,Z)]
    fire=lambda ph: [(0,ON),(.5,(.7,.6,.7)),(.6,(1.5,3,1.5),Q),(.8,(1.3,2.2,1.3)),(1,(1.5,2.7,1.5)),(1.2,(1.25,2.1,1.25)),(1.4,(1.4,2.5,1.4)),(1.6,(1.2,2,1.2)),(1.8,(1.35,2.3,1.35)),(2.1,(1.1,1.7,1.1)),(2.4,(1,1.3,1)),(2.8,(.6,.4,.6),S),(2.85,OFF),(3,OFF)]
    return {'idle':r.anim(4,'loop','shut','shut',{'gong':{'rotation':[(0,Z),(1,(1.5,0,0),S),(3,(-1.5,0,0),S),(4,Z,S)]},'fire_1':{'scale':fl(4,1,0)},'fire_2':{'scale':fl(4,1,2)}}),
     'ring':r.anim(3,'once','shut','out',{'mallet':{'rotation':[(0,Z),(.35,(-62,0,0),Q),(.4,(-62,0,0)),(T,(13,0,0),IN),(.9,(-34,0,0),Q),(1.3,(-4,0,0),S),(1.7,(-12,0,0),S),(2.1,Z,S),(3,Z)]},'gong':{'rotation':sw},'fire_1':{'scale':fire(0)},'fire_2':{'scale':fire(1)},
        'roof':{'scale':[(0,ON),(T,ON),(.6,(1.03,.9,1.03)),(.75,ON,S),(3,ON)]},'root':{'position':[(0,Z),(T,Z),(.6,(0,0,-1)),(.65,(0,0,1)),(.75,(0,0,-.6)),(.9,Z),(3,Z)]}}),
     'used':r.anim(4,'loop','out','out')}

# ---- The mountain shrine: a mountain on a table, 46 x 40 x 40, and 58 high once it has grown ---------------------------------

def rock(seed,snowy=False,mossy=False):
    def f(im):
        W,H=im.size
        for x in range(W):
            line=2+hash_(x//2,seed,W)%3
            for y in range(H):
                g=hash_((x+y//2)//3,(y+x//4)//2,seed)%8; i=2+(g in(0,1))-(g in(2,3))-(g==4)*2+(y==0)
                im.putpixel((x,y),tone(ROCK,i))
                if snowy and y<line: im.putpixel((x,y),SNOW[1] if y==line-1 else SNOW[3] if x%5 else SNOW[2])
                if mossy and y<line-1: im.putpixel((x,y),MOSS[1] if y==line-2 else MOSS[3 if hash_(x,y)%3==0 else 2])
    return f
def top_(c,seed):
    def f(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),tone(c,2+(hash_(x//2,y//2,seed)%3==0)-(hash_(x,y,seed)%11==0)))
    return f
def mountain():
    def R_(o,sz,seed,snow=False,moss=False):
        s=rock(seed,snow,moss); t=top_(SNOW if snow else MOSS if moss else ROCK,seed)
        return Cube(o,sz,'rock',{**all_(s,SIDES),'up':t},[*SIDES,'up'])
    def tree(x,y,z): return [Cube((x-.5,y,z-.5),(1,2,1),'walnut'),Cube((x-1.5,y+2,z-1.5),(3,2,3),'moss2'),Cube((x-1,y+4,z-1),(2,2,2),'moss2'),Cube((x-.5,y+6,z-.5),(1,1,1),'snow')]
    puff=lambda x,y,z: [Cube((x-4,y,z-2),(8,3,4),'cloud'),Cube((x-2,y+2,z-1.5),(4,3,3),'cloud'),Cube((x+2.5,y+.8,z-1.5),(3,2,3),'cloud')]
    base=[Cube((-21,1,-17),(42,4,34),'moss2',{'up':top_(MOSS,4)},['up'])]+ring(-23,0,-19,46,6,38,CLAY,2,5)
    for q in base[1:]: q.paint={**q.paint,**all_(both(metal(CLAY),lambda im:[im.paste(OAT,(x,2,x+2,4)) for x in range(4,im.size[0]-4,6)]),SIDES)}
    B=[R_((-17,5,-13),(32,7,28),1,moss=True),R_((-13,12,-9),(25,7,22),2),R_((-10,19,-6),(17,8,16),3),R_((-14,12,3),(8,11,9),4,True),R_((6,12,-7),(9,12,11),5,True),R_((-7,27,-4),(11,7,11),6,True),R_((-5,34,-2),(6,4,6),8,True),R_((-18,5,-15),(9,4,8),7,moss=True),R_((9,5,-15),(8,5,9),9,moss=True)]
    steps=[Cube((-3+i*.6,5.04+i,-17+i*.5),(4,1,2),'stone2') for i in range(7)]+[Cube((1.2,12.09,-12),(4,1,3),'stone2')]
    flag=[Cube((-2.5,38,.5),(1,7,1),'walnut'),Cube((-1.5,41,.9),(5,3,0),'red2',None,['north','south'])]
    return [Bone('root',None,Z),Bone('body','root',Z,base+B+steps+tree(-14,9,-11)+tree(-10,9,-13)+tree(12,10,-12)+tree(17,5,-15)+tree(-19,5,8)+[star_plate(-4.5,-.5,-20,9,9,GOLD,STAR7,'blue')]),
     Bone('flag','body',(-2,38,1),flag),
     Bone('peak','body',(-1,20,2),[R_((-6.4,20,-3.4),(10,20,10),11),R_((-5.4,40,-2.4),(8,7,8),12,True),R_((-4.1,47,-1.1),(5,5,5),13,True)]),
     Bone('star','peak',(-1,59,2),[Cube((-1.5,54.5,1.5),(1,9,1),'beam'),Cube((-5.5,58.5,1.5),(4,1,1),'beam'),Cube((-.5,58.5,1.5),(4,1,1),'beam'),Cube((-2.5,57.5,.5),(3,3,3),'beam')]),
     Bone('clouds','root',(0,30,1)),Bone('cloud_1','clouds',(0,30,-16),puff(0,29,-16)),Bone('cloud_2','clouds',(-15,24,9),puff(-15,23,9)),Bone('cloud_3','clouds',(16,26,9),puff(16,25,9))]
MAT['beam']=(GLOWS['blue'],WHITE,GLOWS['blue'],WHITE,GLOWS['blue'])
def mountain_anims():
    low=(0,-17.3,0)
    r=Rig(shut={'peak':(None,low),'star':(Z,None,OFF),'flag':(Z,Z,ON),'clouds':(Z,Z)},up={'peak':(None,Z),'star':(Z,None,ON),'flag':(Z,Z,OFF),'clouds':(Z,Z)})
    bob={f'cloud_{i}':{'position':wag(8,Z,(0,1.5*(-1)**i,0))} for i in(1,2,3)}
    still={f'cloud_{i}':{'position':hold(Z,0,2.5)} for i in(1,2,3)}
    turn=lambda L: {'clouds':{'rotation':[(L*i/4,(0,90*i,0)) for i in range(5)]}}
    shake=[(0,Z)]+[(round(.05*i,2),((.6 if i%2 else -.6)*min(1,i/8),0,(.5 if i%4<2 else -.5)*min(1,i/8))) for i in range(1,24)]+[(1.2,Z),(2.5,Z)]
    return {'idle':r.anim(24,'loop','shut','shut',{**turn(24),'flag':{'rotation':[(0,Z)]+[(i,(0,18 if i%2 else -8,0),S) for i in range(1,24)]+[(24,Z,S)]},**{k:{'position':[(t+8*j,p,*e) for j in range(3) for t,p,*e in v['position'][(1 if j else 0):]]} for k,v in bob.items()}}),
     # It rumbles, the flag flies off, and the real summit comes through the old one.
     'raise':r.anim(2.5,'once','shut','up',{**still,'root':{'position':shake},'peak':{'position':[(0,low),(.5,(0,-16.3,0)),(.85,(0,-14.5,0)),(1.15,(0,2.5,0),Q),(1.3,Z,S),(2.5,Z)]},
        'flag':{'position':[(0,Z),(.85,Z),(1.2,(8,16,-8),Q),(1.5,(14,4,-14),IN),(2.5,(14,4,-14))],'rotation':[(0,Z),(.85,Z),(1.5,(200,120,60)),(2.5,(200,120,60))],'scale':[(0,ON),(1.4,ON),(1.5,OFF),(2.5,OFF)]},
        'star':{'scale':[(0,OFF),(1.3,OFF),(1.5,(1.8,1.8,1.8),Q),(1.75,ON,S),(2.5,ON)],'rotation':[(0,Z),(1.3,Z),(2.5,(0,360,0),OUT)]},'clouds':{'rotation':[(0,Z),(.8,Z),(2.5,(0,360,0),OUT)],'position':[(0,Z),(.85,Z),(1.2,(0,-7,0),Q),(2.5,Z,S)]}}),
     'used':r.anim(24,'loop','up','up',{**turn(24),'star':{'rotation':[(6*i,(0,360*i,0)) for i in range(5)],'scale':[(0,ON)]+[(2*i,(1.2,1.2,1.2) if i%2 else ON,S) for i in range(1,13)]}})}

from chest_models import Rig, LIGHT_ON, LIGHT_OFF
MODELS={'shrine_box':(box_,box_anims,[4,4,1.5]),'shrine_hammer':(hammer,hammer_anims,[3,4,1.5]),'shrine_reels':(reels,reels_anims,[3,3,1.25]),'shrine_combat':(gong,gong_anims,[5,5,2]),'shrine_mountain':(mountain,mountain_anims,[5,5,2])}
# The block of each model, and what flies off when somebody lands on it.
BLOCKS={'reroll_shrine':'dark_oak_planks','shrine_update':'dark_oak_planks','shrine_gamble':'dark_oak_planks','combat_shrine':'dark_oak_planks','mountain_shrine':'stone','shrine_part':'dark_oak_planks'}
def main():
    for name,(build,anims,box) in MODELS.items(): deliver(name,build(),anims(),box)
    for block,bits in BLOCKS.items():
        (ASSETS/f'blockstates/{block}.json').write_text(json.dumps({'variants':{'':{'model':f'killclaude:block/{block}'}}})+'\n')
        (ASSETS/f'models/block/{block}.json').write_text(json.dumps({'textures':{'particle':f'minecraft:block/{bits}'}})+'\n')
if __name__=='__main__': main()
