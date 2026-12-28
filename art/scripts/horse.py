"""The Frontier's horse (docs/layers/frontier/README.md 3), and the bones and gaits every horse there shares. 1.4 x 1.6, a vanilla horse's seat.

    python3 art/scripts/horse.py      needs Pillow

One model, four textures: horse.png is the red blanket, horse_teal.png, horse_gold.png and horse_plum.png the others.
Nothing on it glows, so its renderer takes no glow layer.
"""
from paper_kit import *
from boss_kit import UNLIT
UNLIT.add('horse')
tones('coat','8F5636','A9704B','6C3E26','9C6240','6C3E26')
tones('sock','EADFC8','F8F1E0','C9BA9C','F1E8D4','C9BA9C')
tones('mane','EAD9AE','F8EDCB','C2AA76','F1E3BD','C2AA76')
tones('hoof','4A3B33','62504680'[:6],'332822','55453C','332822')
tones('muzzle','C99A78','DDB493','A2765A','D3A685','A2765A')
tones('leather','6B3A22','8A5233','4A2614','7A4429','4A2614')
BLANKETS={'horse':('B93A2E','E8C15A'),'horse_teal':('23827C','F0E2C0'),'horse_gold':('DDA12F','8C2F2A'),'horse_plum':('6E4A8E','F0C9A0')}
cloth=['B93A2E','E8C15A']
EYES=('eyes','eyes_shut')
LEGS={'front_left':(-2.8,-7.5),'front_right':(2.8,-7.5),'back_left':(-2.8,7.5),'back_right':(2.8,7.5)}
sn,cs=(lambda t:math.sin(2*math.pi*t)),(lambda t:math.cos(2*math.pi*t))

def woven(im):   # stripes, a row of diamonds, and a fringe
    W,H=im.size; g,p=h(cloth[0]),h(cloth[1])
    for y in range(H):
        for x in range(W):
            c=shade(g,.94) if (x+y)%2 else g
            if y in(H-3,H-7): c=p
            if H>8 and y in(H-4,H-5,H-6): c=p if (abs(y-(H-5))+x)%4==0 else shade(g,.72)
            if y==H-1: c=p if x%2 else (0,0,0,0)
            im.putpixel((x,y),c)
def spread(im):   # from above: the stripes run across its back
    W,H=im.size; g,p=h(cloth[0]),h(cloth[1])
    for y in range(H):
        for x in range(W): im.putpixel((x,y),p if x in(1,W-2) else shade(g,.94) if (x+y)%2 else g)
def rolled(im):
    W,H=im.size; g,p=h(cloth[0]),h(cloth[1])
    for y in range(H):
        for x in range(W): im.putpixel((x,y),MAT['leather'][0] if x in(2,W-3) else p if x in(0,W-1) else g)
def snail(im):
    W,H=im.size; im.paste(h(cloth[0]),(0,0,W,H)); im.putpixel((1,1),h(cloth[1])); im.putpixel((W-1,H-1),shade(h(cloth[0]),.7))
def blaze(im):   # white down its nose
    W,H=im.size; im.paste(MAT['sock'][0],(W//2-1,0,W//2+1,H))
def bridle(x):   # a strap across the side of its head
    def f(im): im.paste(MAT['leather'][0],(x,0,x+1,im.size[1]))
    return f

def frame(look):
    """The bones of a horse. look: what each part is made of, as lists of boxes, by bone."""
    out=[Bone('root',None,Z),Bone('body','root',(0,16,0),look['body']),Bone('neck','body',(0,17,-9),look['neck']),Bone('head','neck',(0,27,-9),look['head']),
         Bone('ear_left','head',(-2,30,-8),look['ear'](-1)),Bone('ear_right','head',(2,30,-8),look['ear'](1)),
         Bone('eyes','head',(0,27,-11),look['eyes'](False)),Bone('eyes_shut','head',(0,27,-11),look['eyes'](True)),
         Bone('tail','body',(0,20,10),look['tail']),Bone('tail_tip','tail',(0,14,11),look['tail_tip'])]
    for n,(x,z) in LEGS.items():
        a,b,c=look['leg'](n,x,z)
        out+=[Bone(f'leg_{n}','body',(x,12,z),a),Bone(f'shin_{n}',f'leg_{n}',(x,6.5,z),b),Bone(f'hoof_{n}',f'shin_{n}',(x,2,z),c)]
    return out
def eyes(at=3.06,lid='coat'):
    def f(shut):
        rows=["...","...","###"] if shut else ["##o","###","###"]
        def side(flip): return lambda im:(im.paste((0,0,0,0),(0,0,*im.size)),grid(im,0,0,[r[::-1] if flip else r for r in rows],{'#':h('1E1712'),'o':h('FFFFFF')}))
        k=.04 if shut else 0
        return [Cube((at+k,25.5,-12.5),(0,3,3),lid,{'east':side(True)},['east']),Cube((-at-k,25.5,-12.5),(0,3,3),lid,{'west':side(False)},['west'])]
    return f
def saddle(cl=True):
    return [Cube((-5.5,12,-5),(11,10,11),'leather',{**same(woven),'up':spread}),Cube((-3.5,22,-3),(7,1,7),'leather'),Cube((-3.5,22,4),(7,3,1),'leather'),Cube((-1.5,22,-5),(3,2,2),'leather'),Cube((-1,24,-5),(2,1,2),'brass'),
            *[c for s in(-1,1) for c in(Cube((X(s,5.5,1),15,-2),(1,7,4),'leather'),Cube((X(s,5.7,1),12,-1.5),(1,3,3),'grey'))]]

def horse():
    def leg(n,x,z):
        low='sock' if n!='back_left' else 'coat'   # three white socks; the fourth was forgotten
        return [Cube((x-2,6,z-2),(4,7,4),'coat')],[Cube((x-1.5,2,z-1.5),(3,5,3),low)],[Cube((x-2,0,z-2),(4,2,4),'hoof')]
    return whole(frame(dict(
        body=[Cube((-5,11,-10),(10,10,20),'coat'),Cube((-4,12,-12),(8,8,2),'coat'),*saddle(),Cube((-5,22,5.5),(10,3,3),'leather',{**same(rolled),'east':snail,'west':snail})],
        neck=[Cube((-2.5,15,-12),(5,13,7),'coat'),Cube((-1,14,-5),(2,6,2),'mane'),Cube((-1,19,-5),(2,5,3),'mane'),Cube((-1,24,-5.5),(2,6,3),'mane')],
        head=[Cube((-3,24,-14),(6,6,8),'coat',{'up':blaze,'east':bridle(1),'west':bridle(6)}),Cube((-2.5,24,-19),(5,5,5),'muzzle',{'up':blaze,'east':bridle(3),'west':bridle(1),'north':lambda im:[im.putpixel(p,h('6A4634')) for p in((1,1),(3,1))]}),
              Cube((-1,29.5,-13),(2,2,5),'mane'),*[Cube((X(s,2.4,1),24.5,-16),(1,1,1),'brass') for s in(-1,1)]],
        ear=lambda s:[Cube((X(s,1,2),30,-8.5),(2,3,1),'coat',{'north':lambda im:im.putpixel((1,1),MAT['muzzle'][0])})],
        eyes=eyes(),leg=leg,tail=[Cube((-1.5,13,9.5),(3,8,3),'mane')],tail_tip=[Cube((-2,5,9),(4,9,4),'mane')])))

# ---- Gaits. t: how much of a step has gone by, 0 to 1 ---------------------------------------------------------------------

def neck(a=0,head=0,yaw=0): return {'neck':((-26+a,yaw,0),),'head':((12-a+head,yaw*.5,0),)}
def ears(l=0,r=None): return {'ear_left':((l,0,8),),'ear_right':((l if r is None else r,0,-8),)}
def tail(a=0,yaw=0): return {'tail':((-16-a,yaw,0),),'tail_tip':((8-a*.3,yaw*1.3,0),)}
def B(pitch=0,y=0,roll=0,z=0): return {'body':((pitch,0,roll),(0,y,z))}
def leg(n,a=0,fold=0,hoof=0): return {f'leg_{n}':((a+fold*(.45 if 'front' in n else .3),0,0),),f'shin_{n}':((-fold,0,0),),f'hoof_{n}':((hoof-fold*.3,0,0),)}
def stand(): return up(*[leg(n) for n in LEGS])
def stride(t,when,reach,fold): return up(*[leg(n,(6 if 'back' in n else 0)+reach*cs(t-p),fold*max(0,-sn(t-p)),-reach*.5*cs(t-p)) for n,p in when.items()])
WALK={'back_left':0,'front_left':.25,'back_right':.5,'front_right':.75}
RUN={'back_left':0,'back_right':.12,'front_right':.42,'front_left':.54}
def walk(t): return up(B(0,.3*cs(2*t),1.2*sn(t)),stride(t,WALK,22,42),neck(3*cs(2*t),2*cs(2*t)),ears(2*sn(t)),tail(4,9*sn(t)))
def run(t,far=1): return up(B(6*cs(t-.12),1.6+1.8*cs(t-.82)),stride(t,RUN,38+8*far,78),neck(-16*far-7*cs(t-.1),4*cs(t-.2)),ears(-14-22*far),tail(34+18*far+8*cs(t),4*sn(t)))
def settle(bones,out,names):
    """These stand: the lowest hoof is on the floor in every key."""
    for n in names:
        length,_,tr=out[n]; times=sorted({k[0] for v in tr.values() for ks in v.values() for k in ks})
        tr.setdefault('root',{})['position']=[(t,(0,round(-lowest(bones,tr,t),2),0)) for t in times]

def moves(bones):
    M=Moves(EYES); A=M.add; blink=lambda *ts:[('eyes',0)]+[s for t in ts for s in(('eyes_shut',t),('eyes',round(t+.15,2)))]
    def calm(t): return up(B(0,.25*sn(2*t)),stand(),neck(2*sn(2*t),2*sn(t),5*sn(t)),ears(),tail(0,12*sn(2*t)))
    ks=[(round(.2*i,2),calm(i/20),S) for i in range(21)]
    ks[4]=(.8,up(calm(.2),ears(0,-30)),S); ks[13]=(2.6,up(calm(.65),leg('back_right',4,34)),S); ks[14]=(2.8,up(calm(.7),leg('back_right',4,34)),S)
    A('idle',4,'loop',ks,blink(1.2,3.2))
    A('walk',1,'loop',[(round(.05*i,2),walk(i/20)) for i in range(21)],blink(.5))
    A('gallop',.5,'loop',[(round(.05*i,2),run(i/10,.2)) for i in range(11)])
    # As long as a carrot lasts: longer, lower, everything back.
    A('burst',.4,'loop',[(round(.05*i,2),run(i/8,1)) for i in range(9)])
    F=lambda a,f:up(leg('front_left',a,f),leg('front_right',a+8,f-10)); H=lambda a,f:up(leg('back_left',a,f),leg('back_right',a-6,f))
    A('jump',.9,'hold',[(0,run(0,.2)),(.1,up(B(8,-1),F(10,70),H(24,30),neck(6),ears(0),tail(20)),S),(.25,up(B(14,1),F(44,112),H(-34,4),neck(-18),ears(10),tail(6)),Q),(.5,up(B(2,2.5),F(52,120),H(-30,40),neck(-30,8),ears(12),tail(40)),S),(.7,up(B(-11,1.5),F(48,24),H(10,84),neck(4),ears(0),tail(46)),S),(.9,up(B(-6,0),F(26,0),H(30,60),neck(8),ears(-10),tail(30)),S)])
    # Head down in the grass, a mouthful, and a look round.
    down=lambda k=0,y=0:up(B(-3,-.4),leg('front_left',14,0),leg('front_right',-10,0),leg('back_left'),leg('back_right'),{'neck':((-124+k,y,0),),'head':((62-k,0,0),)},ears(-6),tail(0,0))
    A('graze',5,'loop',[(0,down()),(.3,down(3,4),S),(.6,down(-2,5),S),(.9,down(4,2),S),(1.2,down(-2,-3),S),(1.5,down(3,-5),S),(1.8,down(),S),(2.4,up(calm(0),ears(6)),S),(2.7,up(calm(0),neck(4,0,24),ears(6,-20)),S),(3.4,up(calm(0),neck(4,0,24),tail(4,30)),S),(3.7,up(calm(0),neck(2,0,-4),tail(0,-24)),S),(4.4,down(),S),(4.7,down(3,3),S),(5,down(),S)],blink(.6,3.0))
    A('swim',1,'loop',[(round(.05*i,2),up(B(9,.5*cs(2*i/20),1.5*sn(i/20)),stride(i/20,WALK,30,86),neck(16+3*cs(2*i/20),-6),ears(-10),tail(48,12*sn(i/20)))) for i in range(21)])
    settle(bones,M.out,('idle','walk','graze'))
    return plant(bones,M.out,leave=('idle','walk','graze','swim','jump'))
if __name__=='__main__':
    for name,c in reversed(BLANKETS.items()):
        cloth[:]=c; UNLIT.add(name); b=horse(); m=moves(b); deliver_big('horse',b,m,[2.5,2.5,1],(128,128)); (TEX/'horse_glowmask.png').unlink()
        if name!='horse': (TEX/'horse.png').rename(TEX/f'{name}.png')
