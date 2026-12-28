"""Tall Tale, boss of The Magic Lantern in The Fine Print (docs/layers/fine_print/MAGIC_LANTERN.md §4): the shadow of a wolf puppet.

    python3 art/scripts/tall_tale.py      needs Pillow

Flat: every part is one picture without thickness, each a hair before the next (none in the same plane, or they flicker), seen from its sides, and drawn at twice its size (TallTaleRenderer halves it and turns it to the screen).
All shapes are written as polygons in the model's own (z, y), so front is to the left. Light comes through where a puppet maker cuts: the eye, the ribs, the seams.
The gray clamp, "brightness 100%": box_1 on the head, box_2 with the dial on the back, box_3 at the hem. The renderer also draws tall_tale_paw.png and tall_tale_jaws.png, which come
down where it hits.
"""
from paper_kit import *

INK=h('17121C'); FUR=h('2A2230'); LIGHT=h('FCF2D0'); GRAY=h('5C626B'); GRAY_L=h('7D848E'); GRAY_D=h('40454D')
tones('shadow','17121C','17121C','17121C','17121C','17121C')
N=4                              # drawn that much larger, then cut to pixels
def picture(z0,y0,w,k,shapes):
    """shapes: (colour, [(z, y), ...]) from the back forward; a colour of None cuts a hole. A pair (z, y, r) is a dot."""
    im=Image.new('RGBA',(w,k),CLEAR)
    for c,pts in shapes:
        m=Image.new('L',(w*N,k*N)); D=ImageDraw.Draw(m); q=lambda p:((p[0]-z0)*N,(y0+k-p[1])*N)
        if len(pts)==1: (a,b),r=q(pts[0]),pts[0][2]*N; D.ellipse((a-r,b-r,a+r,b+r),fill=255)
        elif len(pts)==2: D.line([q(p) for p in pts],fill=255,width=N)
        else: D.polygon([q(p) for p in pts],fill=255)
        m=m.resize((w,k),Image.BOX)
        for y in range(k):
            for x in range(w):
                if m.getpixel((x,y))>=128: im.putpixel((x,y),c or CLEAR)
    return im
def flat(shapes,x=0,pad=1):
    pts=[(p[0]-(p[2] if len(p)>2 else 0),p[1]-(p[2] if len(p)>2 else 0)) for _,s in shapes for p in s]+[(p[0]+(p[2] if len(p)>2 else 0),p[1]+(p[2] if len(p)>2 else 0)) for _,s in shapes for p in s]
    z0,y0=(math.floor(min(p[i] for p in pts)) for i in(0,1)); w,k=(math.ceil(max(p[i] for p in pts))-o for i,o in((0,z0),(1,y0)))
    im=picture(z0,y0,w,k,shapes); flip=im.transpose(Image.FLIP_LEFT_RIGHT)
    # The east side is seen from +x: there the front is on the right.
    f={'west':lambda t:t.paste(im,(0,0)),'east':lambda t:t.paste(flip,(0,0))}
    return [Cube((s*x,y0,z0),(0,k,w),'shadow',f,['east'] if s>0 else ['west']) for s in(-1,1)] if x else [Cube((0,y0,z0),(0,k,w),'shadow',f,['east','west'])]
def fringe(a,b,n,deep,side=1):
    """Tufts from a to b, sticking out to that side."""
    out=[]; dx,dy=b[0]-a[0],b[1]-a[1]; l=math.hypot(dx,dy); nx,ny=-dy/l*side,dx/l*side
    for i in range(n): out+=[(a[0]+dx*i/n,a[1]+dy*i/n),(a[0]+dx*(i+.8)/n+nx*deep,a[1]+dy*(i+.8)/n+ny*deep)]
    return out+[b]
# front is -z
TORSO=[(-8,44),*fringe((-9,41),(-13,22),4,3,-1),(-12,12),*fringe((-13,4),(19,4),6,5,-1),*fringe((18,10),(14,34),4,3,-1),(9,44)]
SKULL=[(9,46),*fringe((11,50),(4,61),2,4,-1),(-1,64),(-9,63),(-15,57),(-31,53),(-34,51),(-33,47),(-29,46.5),(-27,43.5),(-25,46.5),(-21,46.5),(-19.5,44),(-18,46.5),(-14,46.5),(-12.5,44),(-11,46.5),(-6,45),*fringe((-2,40),(9,42),2,4,-1)]
JAW=[(0,47),(-4,45),(-16,43.5),(-17,46),(-18.5,43.5),(-22,43.5),(-23,46.5),(-25,43.5),(-27,42),(-25,40),(-10,37),(1,39)]
EYES={'face':[[(-15,56),(-10,60),(-3,59),(-5,55),(-10,54)]],'face_mad':[[(-16,53.5),(-3,61),(-4,55),(-9,53)]],'face_wide':[[(-9,57,5)]],'face_squint':[[(-15,58),(-4,57.4),(-4,55.6),(-14,55)]],
 'face_dizzy':[[(-15,62),(-12.5,62),(-3,52),(-5.5,52)],[(-5.5,62),(-3,62),(-12.5,52),(-15,52)]],'face_glad':[[(-16,54),(-9,61),(-2,54),(-4.5,54),(-9,57.6),(-13.5,54)]]}
PUPIL={'face':[(-10,57,1.3)],'face_wide':[(-11,57,1.8)],'face_mad':[(-9,55.5,1.2)]}
def limb(z,y0,y1,w0,w1): return [(z-w0,y0),(z+w0,y0),(z+w1,y1),(z-w1,y1)]
def paw(z,y): return [(INK,[(z,y-3,5)]),(INK,[(z-5,y-3),(z-9,y-9),(z-6,y-14),(z-5,y-9),(z-2,y-8)]),(INK,[(z-2,y-6),(z-2.5,y-15),(z+.5,y-11),(z+1.5,y-6)]),(INK,[(z+1,y-5),(z+4,y-14),(z+5.5,y-9),(z+5,y-3)]),(LIGHT,[(z,y-3,1.2)])]
def hand(shapes): return [(INK if c else LIGHT,s) for c,s in shapes]
def wolf():
    out=[Bone('root',None,Z),
     Bone('body','root',(0,4,2),flat([(INK,TORSO),(LIGHT,[(-7,33),(3,35.2),(4,34),(-6,31.6)]),(LIGHT,[(-7,28),(4,30.2),(5,29),(-6,26.6)]),(LIGHT,[(-7,23),(4,25),(5,23.8),(-6,21.6)]),*[(LIGHT,[(z,7),(z+2.4,8)]) for z in range(-9,16,5)]],.2)),
     *[b for i,(z,y) in enumerate(((15,16),(25,19),(35,24)),1) for b in [Bone(f'tail_{i}',f'tail_{i-1}' if i>1 else 'body',(0,y,z),flat([(INK,[[(13,20),(26,25),(27,14),(12,11)],[(23,25),(36,31),(38,18),(24,13)],[(33,31),(42,37),(50,41),(47,31),(42,22),(35,18)]][i-1]),*([(LIGHT,[(41,31),(45,34)])] if i==3 else [])],.06*(i-1)))]],
     Bone('head','body',(0,44,0),flat([(INK,SKULL),(LIGHT,[(-32,51.4,1)])],.4)),Bone('jaw','head',(0,44,-2),flat([(INK,JAW)],.3)),
     Bone('ear_front','head',(0,62,-5),flat([(INK,[(-10,61),(-7,77),(0,62)]),(LIGHT,[(-7,65),(-6.5,71),(-4,64)])],.3)),Bone('ear_back','head',(0,61,3),flat([(INK,[(-2,61),(5,75),(8,57)]),(LIGHT,[(2,63),(4.6,69),(5,61)])],.24)),
     *[Bone(n,'head',(0,56,-9),flat([(LIGHT,s) for s in e]+([(INK,PUPIL[n])] if n in PUPIL else []),.5)) for n,e in EYES.items()]]
    for n,z,x in(('far',-4,0),('near',3,.6)):
        out+=[Bone(f'arm_{n}','body',(0,39,z),flat([(INK,limb(z,42,24,5,3.4)),(INK,fringe((z+4,38),(z+3,26),2,2.5,-1)),*([(LIGHT,[(z,39,1.4)])] if n=='near' else [])],x)),
              Bone(f'fore_{n}',f'arm_{n}',(0,25,z),flat([(INK,limb(z,27,11,3.4,2.4)),(LIGHT,[(z,25,1.1)])],x+.06)),Bone(f'paw_{n}',f'fore_{n}',(0,12,z),flat(paw(z,12),x+.12)),
              Bone(f'rod_{n}',f'paw_{n}',(0,9,z),flat([(INK,[(z-.8,9),(z+.8,9),(z+.8,-90),(z-.8,-90)])],x+.03))]
    # What it does with its paws in the end: the hare, the bird and the dog, as one does them on a bedroom wall.
    H=lambda n,s: out.append(Bone(n,'root',(0,30,-26),flat(s,.8)))
    H('hand_hare',[(INK,[(-26,24,8)]),(INK,[(-33,27,5.4)]),(INK,[(-28,30),(-31,50),(-27,51),(-23,31)]),(INK,[(-24,30),(-20,49),(-16,48),(-18,28)]),(INK,limb(-22,18,-2,6,5)),(LIGHT,[(-33,28,1.4)])])
    H('hand_bird',[(INK,[(-26,26,5)]),(INK,[(-30,30,3.6)]),(INK,[(-32,31),(-38,29),(-32,28)]),(INK,[(-26,29),(-14,46),(-10,42),(-12,38),(-8,37),(-11,33),(-8,31),(-20,23)]),(INK,[(-28,28),(-42,43),(-45,38),(-42,35),(-45,33),(-40,30),(-41,28),(-30,23)]),(INK,limb(-24,22,-2,4,5)),(LIGHT,[(-30.6,31,1.1)])])
    H('hand_dog',[(INK,[(-18,36),(-34,34),(-42,29),(-41,26),(-28,26),(-40,22),(-38,19),(-26,18),(-16,20)]),(INK,[(-20,34),(-22,45),(-15,36)]),(INK,limb(-20,24,-2,6,5)),(LIGHT,[(-30,31,1.4)]),(LIGHT,[(-40,24.5),(-28,24.5)])])
    # The clamp. Gray, or nobody could tell it from the wolf.
    out+=[Bone('box_1','head',(0,64,-2),flat([(GRAY,[(-22,69),(7,69),(7,65),(-22,65)]),(GRAY,[(-22,67),(-18,67),(-18,43),(-22,43)]),(GRAY,[(3,67),(7,67),(7,45),(3,45)]),(GRAY_L,[(-22,69),(7,69),(7,68),(-22,68)]),(GRAY_D,[(-9,77),(-6,77),(-6,69),(-9,69)]),(GRAY_D,[(-13,80),(-2,80),(-2,77),(-13,77)])],.9)),
      Bone('box_2','body',(0,30,12),flat([(GRAY,[(8,46),(28,46),(28,28),(8,28)]),(GRAY_L,[(8,46),(28,46),(28,45),(8,45)]),(GRAY_D,[(9,29),(27,29),(27,28),(9,28)]),(COLD,[(18,37,6)]),(GRAY_D,[(18,37),(22,41)]),(GRAY,[(4,34),(9,34),(9,31),(4,31)]),(GRAY_D,[(28,40),(33,40),(33,36),(28,36)])],1.0)),
      Bone('box_3','body',(0,8,2),flat([(GRAY,[(-15,13),(22,13),(22,6),(-15,6)]),(GRAY_L,[(-15,13),(22,13),(22,12),(-15,12)]),(GRAY_D,[(-12,9.5,1.4)]),(GRAY_D,[(3,9.5,1.4)]),(GRAY_D,[(18,9.5,1.4)]),(GRAY_D,[(22,15),(26,15),(26,4),(22,4)])],1.1))]
    return out
# ---- Animations: everything turns about x only -----------------------------------------------------------------------------
HANDS=('hand_hare','hand_bird','hand_dog')
def arm(n,a,b,c,lean=0):
    """Angles against straight down, + is forward and up: upper arm, forearm, paw. The rod always comes from below, leaning a little."""
    return {f'arm_{n}':((a,0,0),),f'fore_{n}':((b-a,0,0),),f'paw_{n}':((c-b,0,0),),f'rod_{n}':((lean-c,0,0),)}
# body and head: + is forward and down. tail: + is up.
def body(a=0,y=0,z=0,sc=ON): return {'body':((-a,0,0),(0,y,z),sc)}
def head(a=0,z=0,y=0): return {'head':((-a,0,0),(0,y,z))}
def jaw(a): return {'jaw':((-a,0,0),)}
def ears(a=0,b=None): return {'ear_front':((a,0,0),),'ear_back':((a if b is None else b,0,0),)}
def tail(a=0,b=0,c=0): return {'tail_1':((-a,0,0),),'tail_2':((-b,0,0),),'tail_3':((-c,0,0),)}
def show(n=None,k=1,a=0): return {q:((a if q==n else 0,0,0),(0,6,-26),((k,)*3 if q==n and k>.01 else OFF)) for q in HANDS}
def off(a=0,b=0,c=0): return {'box_1':((a,0,0),(0,a*.12,0)),'box_2':((-b,0,0),(0,0,b*.1)),'box_3':((c,0,0),)}
REST=up(show(),off(),jaw(3),arm('far',58,96,60,6),arm('near',38,86,40,-5))
def moves():
    M=Moves(tuple(EYES),REST); A=M.add; pi=math.pi; s_=math.sin
    def calm(t): w=2*pi*t; return up(body(1.5*s_(w),.8*s_(w)),head(-2*s_(w+.6)),jaw(4+2*s_(w)),arm('far',58+4*s_(w),96+6*s_(w+.8),60+10*s_(w+1.4),6),arm('near',38-4*s_(w+1),86-6*s_(w+1.8),40-10*s_(w+2.4),-5),tail(4*s_(w),6*s_(w-.8),8*s_(w-1.6)),ears(2*s_(w)))
    A('idle',2.4,'loop',[(round(.2*i,2),calm(i/12)) for i in range(13)],[('face',0),('face_squint',1.8),('face',1.95)])
    # On tiptoe, as in every story.
    def creep(t): w=2*pi*t; return up(body(12+4*s_(2*w),3*abs(s_(w)),-3+2*s_(2*w)),head(-8-4*s_(2*w+1),-1),jaw(6),arm('far',86+26*s_(w),118+22*s_(w-.6),70+24*s_(w-1.2),10),arm('near',86-26*s_(w),118-22*s_(w-.6),70-24*s_(w-1.2),-4),tail(-14+8*s_(2*w),10*s_(2*w-.8),12*s_(2*w-1.6)),ears(-14+6*s_(2*w)))
    A('move',1,'loop',[(round(.05*i,2),creep(i/20)) for i in range(21)],[('face_mad',0)])
    under=up(body(0,-90),head(20),ears(-40))
    A('spawn',2,'once',[(0,under),(.3,up(body(4,-62),head(14),ears(-50,-10)),OUT),(.5,up(body(4,-62),head(14),ears(-10,-50))),(.65,up(body(4,-62),head(14),ears(-40,-20))),(.9,up(body(-4,-64),head(6),ears(-30)),S),(1.15,up(body(-10,8),head(-20),jaw(34),ears(0),arm('far',150,170,150),arm('near',140,165,140)),OUT),*[(round(1.2+.05*n,2),up(body(-10+(-1)**n*1.5,4),head(-22+(-1)**n*3),jaw(38),arm('far',150+(-1)**n*5,170,150),arm('near',140-(-1)**n*5,165,140))) for n in range(8)],(2,calm(0),S)],[('face_wide',0),('face_mad',1)])
    # The paw that comes down is another, far bigger one. This one shows it how.
    lift=lambda s=0:up(body(-12,0,4),head(-10,0),jaw(10),arm('near',172+s,196+2*s,150+3*s,-8),arm('far',30,70,30),tail(10,6,6),ears(16))
    A('telegraph_paw',1,'hold',[(0,calm(0)),(.35,lift(),OUT),*[(round(.45+.1*n,2),lift((-1)**n*3),S) for n in range(5)],(1,lift(4),S)],[('face_mad',0)])
    A('attack_paw',.6,'once',[(0,lift(4)),(.1,up(body(22,-3,-6),head(-12),jaw(26),arm('near',52,40,8,-14),arm('far',20,50,20),tail(-20,-8,-8),ears(-20)),IN),(.25,up(body(20,-3,-6),head(-10),jaw(18),arm('near',50,36,4,-14),arm('far',20,50,20),tail(-12,-14,-14),ears(-10)),S),(.6,calm(0),S)],[('face_mad',0)])
    howl=lambda s=0:up(body(-16,1),head(-58+s),jaw(16+s),arm('far',64,110,80,8),arm('near',44,96,60,-6),tail(26,10+s,10),ears(46+s))
    A('telegraph_howl',1,'hold',[(0,calm(0)),(.25,up(body(14,-2),head(22),jaw(0),ears(-10),tail(-8)),S),(.7,howl(-6),S),(1,howl(0),S)],[('face',0),('face_squint',.3)])
    def ring(n): return [(round(.6*n+.05,2),up(howl(6),jaw(40),body(-22,3,2)),OUT),(round(.6*n+.35,2),howl(2),S)]
    A('attack_howl',2.2,'once',[(0,howl(0)),*ring(0),*ring(1),*ring(2),(1.8,howl(0),S),(2.2,calm(0),S)],[('face_squint',0),('face',1.95)])
    coil=lambda s=0:up(body(-14,-2,8),head(-4+s,2),jaw(34+s),arm('far',30,60,20,6),arm('near',14,50,10,-4),tail(16,8,8),ears(30))
    A('telegraph_bite',.9,'hold',[(0,calm(0)),(.35,coil(),OUT),*[(round(.4+.05*n,2),coil((-1)**n*2)) for n in range(10)],(.9,coil(0))],[('face_mad',0)])
    A('attack_bite',.6,'once',[(0,coil(0)),(.1,up(body(26,-4,-8),head(-26,-2),jaw(0),arm('far',50,60,40),arm('near',30,50,20),tail(-24,-8,-8),ears(30)),IN),(.2,up(body(24,-4,-7),head(-20,-2),jaw(3),tail(-14,-12,-14),ears(20))),(.6,calm(0),S)],[('face_mad',0),('face_squint',.1),('face_mad',.25)])
    # A puppy. Small is what the light does; this is what it does about it.
    pup=lambda t:(lambda w:up(body(6+3*s_(2*w),-3+1.5*abs(s_(2*w))),head(10+10*s_(w),0,-3),jaw(12+6*s_(4*w)),arm('far',76+10*s_(2*w),130,60+20*s_(4*w),8),arm('near',66-10*s_(2*w),124,50-20*s_(4*w),-6),tail(-30+14*s_(4*w),-10+14*s_(4*w-1),-6+14*s_(4*w-2)),ears(64+8*s_(2*w),50-8*s_(2*w))))(2*pi*t)
    A('yanked',.5,'hold',[(0,calm(0)),(.1,up(body(-24,12),head(-20),jaw(36),arm('far',160,180,170),arm('near',140,170,150),ears(-10),tail(30,20,20)),OUT),(.5,pup(0),S)],[('face_wide',0)])
    A('stunned',2,'loop',[(round(.05*i,2),pup(i/40)) for i in range(41)],[('face_wide',0),('face_squint',.8),('face_wide',.95)])
    strain=lambda s:up(body(6+s,0,-3),head(10),jaw(2),off(5+4*s,4-3*s,3*s),arm('far',150,150,130),arm('near',130,140,120))
    A('strain',1,'loop',[(round(.05*i,2),strain((-1)**i)) for i in range(21)],[('face_squint',0)])
    A('break',1.5,'once',[(0,pup(0)),*[(round(.05*n,2),up(pup(n/40),off(n*2*(n%2),n*1.5*(n%2),n*(n%2)))) for n in range(1,18)],(.95,up(body(-16,8),head(-24),jaw(40),off(80,60,30),arm('far',150,175,160),arm('near',140,170,150),ears(20)),Q),(1.15,up(body(-12,4),head(-20),jaw(36),off(0,0,0),arm('far',146,170,150),arm('near',136,165,145))),(1.5,calm(0),S)],[('face_wide',0),('face_mad',.95)])
    # The hare, the bird, the dog. And a bow.
    hold=lambda s=0:up(body(-6,0,8),head(-2+s,2),jaw(6),arm('far',26,66,24,4),arm('near',8,44,4,-4),ears(4),tail(8*s_(s),6,6))
    flap=lambda n,k,a=0,s=0:up(hold(s),show(n,k,a))
    A('freed',5,'once',[(0,calm(0)),(.3,hold(),S),(.4,flap('hand_hare',.02)),(.55,flap('hand_hare',1.12),Q),(.65,flap('hand_hare',1),S),(.85,flap('hand_hare',1,10,4),S),(1.05,flap('hand_hare',1,-10,-4),S),(1.25,flap('hand_hare',1,8,4),S),(1.4,flap('hand_hare',1),S),(1.5,flap('hand_hare',.02),IN),(1.55,flap('hand_bird',.02)),(1.7,flap('hand_bird',1.12),Q),*[(round(1.85+.15*n,2),flap('hand_bird',1+.08*(-1)**n,8*(-1)**n,5*(-1)**n),S) for n in range(5)],(2.6,flap('hand_bird',.02),IN),
        (2.65,flap('hand_dog',.02)),(2.8,flap('hand_dog',1.12),Q),*[(round(2.95+.15*n,2),flap('hand_dog',1,7*(-1)**n,4*(-1)**n),S) for n in range(5)],(3.7,flap('hand_dog',.02),IN),
        (4,up(body(-8,2),head(-14),jaw(20),arm('far',130,150,140),arm('near',-40,-60,-80),ears(6)),S),(4.4,up(body(44,-6,2),head(16),jaw(4),arm('far',60,40,30),arm('near',-50,-80,-90),ears(-30),tail(-30,-10,-10)),S),(4.7,up(body(44,-6,2),head(18),jaw(4),arm('far',60,40,30),arm('near',-50,-80,-90),ears(-34),tail(-24,-4,-4))),(5,calm(0),S)],[('face',0),('face_glad',.3)])
    wag=lambda t:(lambda w:up(body(3*s_(w),2*abs(s_(w))),head(-6+6*s_(w)),jaw(16+4*s_(2*w)),arm('far',90+14*s_(w),130+16*s_(w),90+30*s_(w)),arm('near',70-14*s_(w),120-16*s_(w),80-30*s_(w)),tail(24+18*s_(2*w),10+16*s_(2*w-1),8+16*s_(2*w-2)),ears(6*s_(2*w))))(2*pi*t)
    A('happy',1.6,'loop',[(round(.05*i,2),wag(i/32)) for i in range(33)],[('face_glad',0)])
    ends(M,lambda rot=Z,pos=Z,sc=ON: {'root':(rot,pos,sc)}); return M.out
# ---- The two that come down ------------------------------------------------------------------------------------------------
def big():
    """At eight pixels to a block: a paw 14 wide, and jaws as long as half the stage and a ledge."""
    A=[(INK,[(40,200),(76,200),(80,70),(92,44),(88,24),(24,24),(20,44),(36,70)]),(INK,fringe((40,190),(36,80),6,9)),(INK,fringe((80,80),(76,190),6,9))]
    for x in(8,32,58,84): A+=[(INK,[(x+10,26,13)]),(INK,[(x,24),(x+20,24),(x+6,0)])]
    A+=[(LIGHT,[(x+10,27,3)]) for x in(8,32,58,84)]+[(LIGHT,[(46,90+i*22),(70,96+i*22),(70,92+i*22),(46,86+i*22)]) for i in range(4)]
    picture(0,0,112,200,A).save(TEX/'tall_tale_paw.png')
    up_=[(0,64),(60,62),(110,58),(150,46),(172,40),(176,32),(170,22),(0,22)]; lo=[(0,0),(140,2),(164,8),(166,16),(0,16)]
    U=[(INK,up_),*[(INK,[(x,24),(x+14,24),(x+(9 if x>140 else 7),(4 if x in(150,) else 12))]) for x in range(6,160,16)],(LIGHT,[(160,36,3)]),*[(LIGHT,[(20+i*26,46),(40+i*26,43)]) for i in range(4)]]
    L=[(INK,lo),*[(INK,[(x,14),(x+12,14),(x+6,26)]) for x in range(14,156,16)]]
    im=Image.new('RGBA',(176,128),CLEAR); im.paste(picture(0,0,176,64,U),(0,0)); im.paste(picture(0,0,176,64,L),(0,64)); im.save(TEX/'tall_tale_jaws.png')
if __name__=='__main__': big(); deliver_shared('tall_tale',whole(wolf()),moves(),[1.3,1.8,1.4],(512,256),lit=(LIGHT,),still=False)
