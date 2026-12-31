"""The sewing room's furniture, batch R4 of docs/ENEMIES.md 8: sewing machine, loom, dye pot, mirror. The clothes are in ranch_clothes.py.

    python3 art/scripts/ranch_sewing.py [--look] [name ...]      needs Pillow and numpy

Then ranch_blockbench.py opens them in Blockbench, checks them and exports geometry and animations.
Whoever looks at a thing stands before its front, at -Z, so their right hand is at -X.
"""
from ranch_kit import *

LACE=ramp('0D0C10 17161B 232229 3A3842 6B6877')     # black lacquer
WALN=ramp('2C1A10 47291A 6A4028 875838 AA7850')
GILT=GOLD
def burst(c): return rows("..c..","c.c.c",".ccc.","ccccc",".ccc.","c.c.c","..c..",key={'c':c})
def outline(c,n=0):
    def f(im): W,H=im.size; ImageDraw.Draw(im).rectangle((n,n,W-1-n,H-1-n),outline=c)
    return f
def pale_weave(diamonds=True):
    """Undyed: code tints it. A pattern in lighter and darker gray, so that something of it is left in any colour."""
    def p(im):
        W,H=im.size
        for x in range(W):
            for y in range(H):
                a=(x-W//2)%8; b=y%8; d=abs(a-4)+abs(b-4); c=PALE[4] if d==4 else PALE[1] if d==0 or (d==2 and diamonds) else PALE[3] if (x+y)%2 else PALE[2]
                if W>14 and x in(1,W-2): c=PALE[1]
                im.putpixel((x,y),c)
    return lambda sz:dict.fromkeys(FACES,p)

# ---- R4-1, the sewing machine -------------------------------------------------------------------------------------------------

def machine(_=None):
    I,L,K=iron(CAST,0,True),smooth(LACE),iron(BRASS)
    def scroll(im):    # gold leaves along the arm
        W,H=im.size; rows("g....g....g..","gg..ggg..gg..",".gggg.gggg.g.",key={'g':GILT[3]},x0=1,y0=0)(im) if W>8 else None
    lining=outline(GILT[2])
    def leg(x):        # a cast side: two posts, a cross, a foot
        return [B((x,0,-6),(1,1,12),I),B((x-.5,0,-7),(2,1,2),I),B((x-.5,0,5),(2,1,2),I),*turn([B((x,-1.2,-.5),(1,16,1),I)],(33,0,0),(x+.5,6.8,0)),*turn([B((x+.02,-1.2,-.5),(1,16,1),I)],(-33,0,0),(x+.5,6.8,0)),*octo('x',(x-.3,6.8,0),4,1,K),B((x,12,-6),(1,1,12),I)]
    def cloth_print(im):
        W,H=im.size; woven(LINEN)((1,1,1))['up'](im)
        for y in range(1,H,4): [im.putpixel((x,y),CLAY[2] if x%2 else CLAY[3]) for x in range(W)]
        for x in(0,W-1): [im.putpixel((x,y),LINEN[1]) for y in range(H)]
    C=lambda sz:dict.fromkeys(FACES,cloth_print)
    return [Bone('root',None,Z),
     Bone('table','root',Z,[*leg(-9.5),*leg(8.5),B((-9,1.4,4),(18,1,1),I),B((-9,11,5),(18,1,1),I),B((-11,13,-7),(22,2,14),timber(WALN,5)),
        *pair([B((5.5,10,-6.4),(5,3,11),timber(WALN),north=both(outline(WALN[0]),lambda im:(im.putpixel((2,1),GILT[3]))))]),B((-3.5,11.6,-6.6),(7,1,1),K),
        # Odds and ends: scissors, a cushion with pins, a tape.
        *turn([B((6,15,-5.6),(1,1,4),iron(TIN)),B((7.1,15.02,-5.6),(1,1,4),iron(TIN)),B((5.6,15,-2),(1,1,2),smooth(RED)),B((7.6,15,-2),(1,1,2),smooth(RED))],(0,24,0),(7,15,-3)),
        B((-10,15,3),(3,2,3),smooth(RED)),B((-9,17,4),(1,1,1),plain(TOPS)),B((-9.8,17,3.2),(1,1,1),plain(CREAM[4]),grow=-.2),B((-7.9,17,5),(1,1,1),plain(GILT[3]),grow=-.2)]),
     Bone('machine','root',(0,15,0),[B((-7,15,-2),(15,1,6),L,up=outline(GILT[2],1)),B((-7,16,-1),(4,5,4),L,north=leafy,south=leafy),B((-7.4,15.9,-1.4),(5,1,5),L,all4=lining),
        B((-7,20.6,-1),(14,3,4),L,north=scroll,south=scroll,up=outline(GILT[1],1)),B((4,18,-1),(4,5,4),L,north=burst_small),B((4,22.8,-.5),(3,1,3),L),B((3.98,17.6,-.7),(4,1,3),K),
        B((5.2,16,.4),(1,2,1),iron(TIN)),B((4.5,15.9,-.6),(3,1,3),iron(TIN),north=outline(TIN[1])),B((8,19.4,.3),(1,2,1),K,grow=.2),
        B((-4.5,23.6,.5),(1,2,1),iron(TIN)),B((-5,23.6,0),(2,1,2),timber(BIRCH)),B((1.8,23.4,.6),(1,1,1),K)]),
     Bone('spool','machine',(-4,23.6,1),[B((-5,24.2,0),(2,1,2),smooth(CLAY)),B((-4.98,24.9,.02),(2,1,2),timber(BIRCH),grow=-.1)]),
     Bone('wheel','machine',(-8,21.6,1),[*hoop('x',(-9,21.6,1),7,1,1,smooth(LACE)),*octo('x',(-9.1,21.6,1),3,1,K),*[B((-8.8,18.6,.5),(1,6,1),smooth(LACE)),B((-8.78,21.1,-2),(1,1,6),smooth(LACE))],B((-10.2,24,.5),(1,1,1),timber(BIRCH)),B((-8,21.1,.5),(1,1,1),K)]),
     Bone('needle','machine',(5.7,19,.9),[B((5.2,17,.4),(1,3,1),iron(TIN),grow=-.1),B((5.2,15.6,.4),(1,2,1),plain(TIN[4]),grow=-.32)]),
     Bone('treadle','root',(0,2.4,0),[B((-6,2,-4.5),(12,1,8),I,up=rows("b.b.b.b.b.b","...........","b.b.b.b.b.b","...........","b.b.b.b.b.b",key={'b':CAST[4]})),B((-8.8,2,-.5),(18,1,1),K)]),
     Bone('rod','treadle',(-7,2.4,3),[B((-7.5,2.4,2.6),(1,10,1),iron(TIN))]),
     Bone('cloth','root',(5.5,15.6,-7.4),[B((2,15.7,-7.4),(7,1,10),C,grow=-.3)]),
     Bone('cloth_end','cloth',(5.5,15.6,-7.4),[B((2,7,-7.9),(7,9,1),C,grow=-.28),B((2,6.2,-7.9),(7,1,1),smooth(CLAY,False),grow=-.25)])]
TOPS=h('5E9A3F')
def leafy(im): rows('....','.g..','.gg.','.g..','....',key={'g':GILT[3]})(im)
def burst_small(im): rows(".g.","ggg",".g.",key={'g':GILT[3]})(im)
def machine_moves():
    L=1.6; turns=lambda n,k:rot(*[(round(L*i/(4*n)*20)/20,(-360*i/4*k,0,0)) for i in range(4*n+1)])
    # The cloth is fed away from the one who sews: it grows at the back and the hanging end goes up with it.
    creep=lambda f:[(0,ON)]+[(round(.2*i+.1,2),f(i/6)) for i in range(1,7)]+[(1.4,f(1)),(1.6,ON,S)]
    return {'idle':(4,'loop',{'cloth_end':rot(*osc(4,(2.5,0,1.2),1),),'spool':rot(*osc(4,(0,6,0),1))}),
     'sew':(L,'loop',{'wheel':turns(2,1),'treadle':rot(*osc(L,(11,0,0),2,.25,(0,0,0))),'rod':rot(*osc(L,(-11,0,0),2,.25,(0,0,0))),
        'needle':pos(*[(round(.1*i,2),(0,-1.9 if i%2 else .3,0),S) for i in range(17)]),'cloth':sca(*creep(lambda k:(1,1,round(1+.3*k,3)))),'cloth_end':{**rot(*osc(L,(3,0,1.5),2)),**sca(*creep(lambda k:(1,round(1-.3*k,3),1)))},
        'spool':rot(*[(round(.4*i,2),(0,90*i,0)) for i in range(5)]),'machine':pos(*osc(L,(0,.06,0),4))})}

# ---- R4-2, the loom -------------------------------------------------------------------------------------------------------------

def loom(_=None):
    W_=timber(OAK); D=timber(SPRUCE); K=iron(BRASS); pw=pale_weave()
    def threads(first):   # every other thread, a little gray in the light
        r=''.join('.' if (x+first)%2 else 'w' if x%4<2 else 'v' for x in range(23)); return card(('north','south'),(-11.5,18,-.5 if first else .7),[r]*10,{'w':CREAM[3],'v':CREAM[2]})
    def carved(im): rows("..g..",".ggg.","ggggg",".ggg.","..g..",key={'g':OAK[4]})(im)
    def skein(x,y,z,c): return [B((x,y-5,z),(1,5,2),woven(c)),B((x-.02,y-3,z-.02),(1,1,2),smooth(CREAM,False),grow=.12)]
    ball=lambda x,y,z,c,a:turn([B((x-2,y+.5,z-1.5),(4,3,3),woven(c)),B((x-1.5,y,z-1.5),(3,4,3),woven(c)),B((x-1.5,y+.5,z-2),(3,3,4),woven(c))],(0,a,0),(x,y,z))
    teeth=''.join('k.' for _ in range(12))[:23]
    return [Bone('root',None,Z),
     Bone('frame','root',Z,[*pair([B((13,0,-1.5),(3,31,3),W_,north=carved),B((13,0,-8),(3,2,16),D),*turn([B((14,1,-6),(1,9,2),D)],(38,0,0),(14.5,2,-5)),*turn([B((14,1,4),(1,9,2),D)],(-38,0,0),(14.5,2,5)),B((12.8,31,-1.7),(3,1,3),K,grow=.1),*tube('x',(12.6,26,0),3,1,K)]),
        B((-14,28,-1),(28,3,2),W_,north=garland),*tube('x',(-13,26,0),4,26,D,'none'),B((-11.5,26,-2.2),(23,1,1),timber(BIRCH)),
        B((-14,3,-.5),(28,2,1),D),*tube('x',(-13.4,9.5,0),2,27,D,'none'),
        # The board one sits on, and wool under it.
        B((-13,6,-8),(26,1,5),W_),*pair([B((11,2,-7),(1,4,3),D)]),*ball(-6,0,-3.5,CLAY,20),*ball(-1.2,0,-5,TEAL,-30),*ball(3.6,0,-3.6,YELLOW,12),
        *skein(-13.2,24.5,-3.4,CLAY),*skein(-15.2,22.5,-3.4,YELLOW),*skein(14.2,24,-3.4,TEAL),*[B((x,y,-3),(1,1,2),K) for x,y in((-13.2,24.4),(-15.2,22.4),(14.2,23.9))]]),
     Bone('warp_1','root',(0,26,0),[threads(0)]),Bone('warp_2','root',(0,26,0),[threads(1)]),
     Bone('cloth','root',(0,9.5,0),[B((-11.5,10,-.4),(23,9,1),pw),*tube('x',(-12,9.5,0),4,24,pw)]),
     Bone('beater','root',(0,25,0),[B((-12.5,22,-1.6),(25,2,3),W_),B((-12.4,21.6,-1.8),(1,3,3),K,grow=.1),B((11.4,21.6,-1.8),(1,3,3),K,grow=.1),card(('north','south'),(-11.5,20,-1.3),[teeth]*2,{'k':BRASS[3]}),card(('north','south'),(-11.5,20,1.1),[teeth]*2,{'k':BRASS[2]})]),
     Bone('shuttle','root',(-9.5,19.6,-2),[B((-12,19,-3),(5,1,2),timber(WALN)),B((-13,19.05,-2.5),(1,1,1),K),B((-7,19.05,-2.5),(1,1,1),K),B((-10.5,19.4,-2.95),(2,1,2),smooth(CLAY,False),grow=-.1)])]
def garland(im):
    for x in range(3,im.size[0]-3,6): rows(".r.","ryr",".r.",key={'r':CLAY[3],'y':GILT[3]},x0=x,y0=0)(im)
def loom_moves():
    b=lambda t:[(t,Z),(round(t+.1,2),(0,1,0),S),(round(t+.2,2),(0,-1.4,0),IN),(round(t+.25,2),(0,-.9,0),Q),(round(t+.4,2),Z,S)]
    sw=lambda s:[(0,Z),(.5,Z),(.6,(0,0,1.2*s),S),(1.5,(0,0,1.2*s)),(1.6,Z,S),(2,Z)]
    return {'idle':(4,'loop',{'shuttle':rot(*osc(4,(0,0,.8))),'cloth':pos(*osc(4,(0,0,.12)))}),
     # Over by 0.45, the warps swap, the beater is down at 0.75. The same back, a second later.
     'weave':(2,'loop',{'shuttle':{'position':[(0,Z),(.45,(19,0,0),S),(1,(19,0,0)),(1.45,Z,S),(2,Z)],'rotation':[(0,Z),(.1,(0,0,-4)),(.35,(0,0,-4)),(.45,Z),(1,Z),(1.1,(0,0,4)),(1.35,(0,0,4)),(1.45,Z),(2,Z)]},
        'beater':pos((0,Z),*b(.55),*b(1.55)),'warp_1':pos(*sw(-1)),'warp_2':pos(*sw(1)),'cloth':{'position':[(0,Z),(.7,Z),(.8,(0,-.25,0),Q),(.95,Z,S),(1.7,Z),(1.8,(0,-.25,0),Q),(1.95,Z,S),(2,Z)]}})}

# ---- R4-3, the dye pot ------------------------------------------------------------------------------------------------------------

def dye_pot(_=None):
    C,K,I=iron(COPPER),iron(BRASS),iron(CAST,0,True); P=plain(PALE[3])
    def ember(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),h('7E2A1A') if hash_(x,y,9)%11==0 else h('5A2018') if hash_(x,y,4)%9==0 else COAL[1+hash_(x//2,y,1)%2])
    E=lambda sz:dict.fromkeys(FACES,ember)
    def surface(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),PALE[4] if hash_(x//3,y,6)%6==0 else PALE[2] if hash_(x//2,y,2)%5==0 else PALE[3])
    legs=[c for a in(0,120,240) for c in turn([B((-1,0,-8.8),(2,8,2),I),B((-1.5,0,-9.4),(3,1,3),I)],(0,a,0),(0,0,0))]
    drip=[c for a,k,w in((8,5,2),(40,3,1),(-28,7,1),(-52,4,2),(150,4,2)) for c in turn([B((-w/2,14.6-k,-9),(w,k,1),smooth(PALE,False),grow=.05),B((-w/2,14.3,-8.6),(w,1,2),P,grow=.08)],(0,a,0),(0,0,0))]
    return [Bone('root',None,Z),
     Bone('pot','root',Z,[*legs,*octo('y',(0,4,0),12,1,C),*hoop('y',(0,4.4,0),14,2,1,C),*hoop('y',(0,6,0),17,6,1,C),*hoop('y',(0,11.7,0),15,2,1,C),*hoop('y',(0,13.4,0),17,1,2,K),
        *pair([B((8,10,-2),(2,1,1),K),B((8,10,1),(2,1,1),K),B((9.3,8,-2),(1,3,1),K),B((9.3,8,1),(1,3,1),K),B((9.32,7.4,-2),(1,1,4),K)])]),
     Bone('coals','root',Z,[*turn([B((-5,0,-1.5),(10,2,3),timber(SPRUCE)),],(0,28,0),(0,0,0)),*turn([B((-5,.4,-1.5),(10,2,3),timber(SPRUCE))],(0,-40,0),(0,0,0)),B((-4,0,-4),(8,1,8),E),B((-2.5,.8,-3),(3,2,3),E),B((.6,.8,.4),(3,2,3),E),B((-3.4,.8,1.2),(2,1,2),E),B((1.2,.7,-3.6),(2,1,2),E)]),
     Bone('dye','root',(0,12.4,0),octo('y',(0,11.6,0),13,1,P,up=surface)),
     *[Bone(f'bubble_{i}','dye',(x,12.4,z),[B((x-w/2,12.3,z-w/2),(w,w-1 or 1,w),smooth(PALE,False))]) for i,x,z,w in((1,-3,-2,3),(2,2.5,2.4,2),(3,-1,3.4,2))],
     Bone('drips','root',(0,14.6,0),drip),
     Bone('paddle','root',(3,12.4,-1),turn([B((2.5,6,-1.5),(1,16,1),timber(BIRCH)),B((1.5,5,-1.52),(3,6,1),timber(BIRCH)),B((2,21.4,-2),(2,1,2),timber(BIRCH))],(6,0,-16),(3,12.4,-1)))]
def dye_moves():
    g=lambda t:round(round(t/.05)*.05,2)     # Blockbench keeps keys on twentieths of a second
    def bub(L,t,dt=.9): return {'scale':[(0,OFF),*([(t,OFF)] if t else []),(g(t+dt*.7),ON,S),(g(t+dt*.85),(1.3,.5,1.3),Q),(g(t+dt),OFF),*([(L,OFF)] if t+dt<L else [])],'position':[(0,Z),(L,Z)]}
    path=[(round(1.2*i/8/.05)*.05,2*math.pi*i/8) for i in range(9)]; P=lambda f:[(round(t,2),f(a)) for t,a in path]
    r=lambda *v:tuple(round(x,2) for x in v)
    def drop(x,z,k,t=.2): return {'position':[(0,Z),(t,Z),(round(t+.2,2),(x,k,z),Q),(round(t+.45,2),(x*2.2,-3,z*2.2),IN),(1,Z)],'scale':[(0,OFF),(round(t-.05,2),OFF),(t,ON),(round(t+.4,2),(.7,.9,.7)),(round(t+.45,2),OFF),(1,OFF)]}
    return {'idle':(3,'loop',{'bubble_1':bub(3,.3,1.4),'bubble_2':bub(3,1.7,1.1),'paddle':rot(*osc(3,(1,0,1)))}),
     'stir':(1.2,'loop',{'paddle':{'position':P(lambda a:r(3.4*math.cos(a)-3.4,0,3.4*math.sin(a))),'rotation':P(lambda a:r(9*math.sin(a),0,8-8*math.cos(a)))},'dye':rot(*[(round(.15*i,2),(0,-45*i,0)) for i in range(9)]),'bubble_1':bub(1.2,.1,.6),'bubble_2':bub(1.2,.5,.6),'pot':rot(*osc(1.2,(.5,0,.5)))}),
     # The plop at 0.15; the drips have run down by 0.8.
     'dip':(1,'once',{'dye':{'position':[(0,Z),(.1,Z),(.15,(0,-1.6,0),Q),(.3,(0,.7,0),S),(.45,(0,-.4,0),S),(.6,Z,S)],'scale':[(0,ON),(.15,(.94,1,.94),Q),(.3,ON,S),(1,ON)]},'bubble_1':drop(-3,-5,8,.15),'bubble_2':drop(4,-2,9),'bubble_3':drop(-1,4,7),
        'drips':{'scale':[(0,ON),(.2,ON),(.25,(1,.15,1)),(.8,(1,1.25,1),S),(1,ON,S)]},'pot':sca((0,ON),(.15,(1.05,.95,1.05),Q),(.3,(.98,1.03,.98),S),(.5,ON,S)),'paddle':{'rotation':[(0,Z),(.15,(0,0,-7),Q),(.4,(0,0,3),S),(.6,Z,S)]}})}

# ---- R4-4, the mirror ----------------------------------------------------------------------------------------------------------------

def mirror_(_=None):
    F=smooth(WALN,False); K=iron(BRASS); T=timber(WALN)
    def inside(x,y,w=14,k=26): return ((x+.5-w/2)/(w/2))**2+((y+.5-k/2)/(k/2))**2<=1.02
    def room(x,y):     # a soft pale picture of a room: a window with light, a beam, a shelf, the floor
        c=(226,226,214)
        if y<4: c=(206,200,184)
        if y==4: c=(190,178,156)
        if 8<=x<=12 and 7<=y<=13: c=(244,246,238) if x!=10 and y!=10 else (206,198,180)
        if 1<=x<=5 and y==11: c=(192,180,158)
        if x in(2,4) and y==10: c=(214,176,156)
        if x==3 and y in(9,10): c=(180,200,184)
        if y>=19: c=(204,190,166) if (x+y)%5 else (194,178,152)
        if y>=19 and 7<=x<=12 and y<=22: c=(224,212,186)
        d=(x-y*.35); k=8 if 1<d<2.6 else 0
        return tuple(min(255,v+k) for v in c)+(255,)
    def pane(im):
        im.paste(CLEAR,(0,0,*im.size))
        for x in range(14):
            for y in range(26):
                if inside(x,y): im.putpixel((x,y),room(x,y))
    glass=Cube((-7,7,-.6),(14,26,0),'ranch',{'north':pane},['north'])
    ring=[]
    for x,w,y,k in((0,4,32.4,2),(3.6,2,31.4,2),(5.2,2,28.4,3),(6.2,2,24.4,4)):   # half of the upper half, mirrored to all four quarters
        for up in(1,0): ring+=pair([B((x,y if up else 40-y-k,-1.5),(w,k,2),F)])
    ring+=pair([B((6.8,15.4,-1.5),(2,9,2),F)])
    carving=[B((-2.5,33.8,-2),(5,1,2),F),*[B((x,33.2,-2.1),(1,1,1),K) for x in(-3.4,2.4)],B((-1.5,33,-2.2),(3,2,1),K,north=rows("cyc",".c.",key={'c':GILT[3],'y':CLAY[2]})),*pair([B((6.1,27.6,-2),(1,1,1),K),B((6.1,11.4,-2),(1,1,1),K),B((3.6,31.2,-1.9),(1,1,1),K),B((3.6,7.8,-1.9),(1,1,1),K)]),B((-1.5,5,-2),(3,2,1),F)]
    back=[B((-6,12,.2),(12,16,1),timber(SPRUCE)),B((-4.5,8,.18),(9,24,1),timber(SPRUCE))]
    straw=bristle(STRAW)
    return [Bone('root',None,Z),
     Bone('stand','root',Z,[*pair([B((9,1,-1),(2,25,2),T),B((9,25.6,-1),(2,1,2),T,grow=.25),B((9,26.4,-1),(2,2,2),K),B((9,7,-1),(2,1,2),T,grow=.3),B((9,14,-1),(2,1,2),T,grow=.3),B((9,1,-3),(2,1,6),T),B((9,0,-4),(2,2,2),T,grow=.1),B((9,0,2),(2,2,2),T,grow=.1),B((8.2,19.4,-.5),(1,1,1),K,grow=.25)]),B((-9,3,-.5),(18,2,1),T,all4=lambda im:im.paste(WALN[4],(im.size[0]//2-1,0,im.size[0]//2+1,2)))]),
     Bone('glass','root',(0,20,0),[glass,*back,*ring,*carving]),
     Bone('glint','glass',(0,20,-.7),[card('north',(-2.5,15,-.7),["....w","....w","...ww","...w.","..ww.","..w..",".ww..",".w...","ww...","w...."],{'w':h('FFFFFF')})]),
     leaning(Bone('hat','root',(10,27.6,0),[B((6.4,26.6,-3.6),(7,1,7),straw),B((5.6,26.62,-2.4),(9,1,5),straw),B((7.6,26.64,-4.4),(5,1,9),straw),B((8,27.5,-2),(4,3,4),straw),B((7.9,27.5,-2.1),(4,1,4),smooth(CLAY,False),grow=.12),B((11.9,26.2,-.5),(1,2,1),smooth(CLAY,False)),B((7.4,28,-1.2),(1,1,1),plain(TOPS)),B((7.2,27.7,-.6),(1,1,1),smooth(CREAM))]),-20,0,-24)]
def mirror_moves():
    return {'idle':(6,'loop',{'glint':{'position':[(0,(-3.5,3,0)),(3.4,(-3.5,3,0)),(4.3,(3.5,-3,0),S),(4.4,(3.5,-3,0)),(4.5,(-3.5,3,0)),(6,(-3.5,3,0))],'scale':[(0,OFF),(3.4,OFF),(3.6,(1,.7,1),Q),(3.85,ON,S),(4.1,(1,.7,1),S),(4.3,OFF),(6,OFF)]},'hat':rot(*osc(6,(0,0,1.2),2))}),
     'tilt':(.8,'once',{'glint':{'position':[(0,(-3.5,3,0)),(.1,(-3.5,3,0)),(.5,(3.5,-3,0),S),(.8,(3.5,-3,0))],'scale':[(0,OFF),(.1,OFF),(.3,ON,Q),(.5,OFF),(.8,OFF)]},
        'glass':rot((0,Z),(.2,(-11,0,0),Q),(.4,(8,0,0),S),(.6,(-3,0,0),S),(.8,Z,S)),'hat':rot((0,Z),(.2,(0,0,-9),Q),(.4,(0,0,7),S),(.6,(0,0,-3),S),(.8,Z,S))})}

B3={f'bubble_{i}':{'scale':OFF} for i in(1,2,3)}
MODELS={
 'ranch_sewing_machine':lambda:deliver('ranch_sewing_machine',machine,machine_moves(),[2.5,2.5,.75]),
 'ranch_loom':lambda:deliver('ranch_loom',loom,loom_moves(),[3,3,1]),
 'ranch_dye_pot':lambda:deliver('ranch_dye_pot',dye_pot,dye_moves(),[2.5,2.5,.75],rest=B3),
 'ranch_mirror':lambda:deliver('ranch_mirror',mirror_,mirror_moves(),[2.5,3,1],rest={'glint':{'scale':OFF}}),
}
if __name__=='__main__': main(MODELS)
