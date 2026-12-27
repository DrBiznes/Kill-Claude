"""The Party Popper, a boss of the Firework Shed (docs/BOSSES.md 17 and 19), made like catherine_wheel.py.

    python3 art/scripts/party_popper.py      needs Pillow

Writes art/models/party_popper.bbmodel and the textures. Blockbench exports geometry and animations from it.
"""
import json, math
from next_crew import *
from catherine_wheel import ALL, BLUSH, CANE, COLD, DARK, GRAIN, PLATE, WHITE, bolted, noise

CREAM=MAT['cream']; ORANGE,LIME=MAT['paint'],MAT['lime']
tint=lambda p,q,k: tuple(round(p[i]+(q[i]-p[i])*k) for i in range(3))+(255,)
AMBER,AMBERL=h('FFB52E'),h('FFE08A')
MAT['amber']=(AMBER,AMBERL,AMBER,AMBERL,AMBER)
MAT['blush']=(BLUSH,h('FFC0A8'),h('D97A5C'),h('FFB49A'),h('D97A5C'))
MAT['mitt']=ORANGE

# ---- The tube: cardboard, wound with orange and lime ---------------------------------------------------------------------

def wound(o,sz):
    """Stripes that climb round the tube, the same whichever box they fall on."""
    (x0,y0,z0),(w,k,d)=o,sz
    def side(f):
        def paint_(im):
            W,H=im.size
            for c in range(W):
                for r in range(H):
                    u={'north':x0+w-1-c,'south':-(x0+c)+3,'east':-(z0+d-1-c)+9,'west':z0+c+6}[f]; y=y0+k-1-r
                    s=int(math.floor(u+y*.75))%15
                    m=ORANGE if s<4 else LIME if 8<=s<11 else CREAM
                    base=m[0]
                    if noise(c//3,r,3)<14: base=tint(base,m[2],.25)
                    if r==0: base=tint(base,m[1],.6)
                    if r==H-1: base=tint(base,m[2],.55)
                    im.putpixel((c,r),base)
        return paint_
    return {f:side(f) for f in('north','south','east','west')}
def drum(w,y,k,mat='cream',paint=None):
    """One step of a round tube: three boxes, each a hair lower than the last, so that no two tops lie level."""
    out=[]
    for i,(a,b) in enumerate(((w,w-12),(w-12,w),(w-6,w-6))):
        o,sz=(-a/2,y-.03*i,-b/2),(a,k,b); out.append(Cube(o,sz,mat,(paint or wound)(o,sz)))
    return out
def face(name,rows):
    key={'#':DARK,'w':WHITE,'t':WHITE,'r':h('A8322F')}
    def f(im):
        im.paste((0,0,0,0),(0,0,*im.size)); grid(im,0,0,rows,key)
    z={'face':-14.56,'face_push':-14.6,'face_dizzy':-14.64,'face_glad':-14.68}[name]
    return Bone(name,'body',(0,31,-14),[Cube((-9,25.5,z),(18,12,0),'cream',{'north':f},['north'])])
HOLD=["..................","...###......###...","...#w#......#w#...","...###......###...","...###......###...","..................","..................",".......#..#.......","......#.##.#......","..................","..................",".................."]
PUSH=["..................","..##..........##..","....##......##....","......##..##......","....##......##....","..##..........##..","..................","......######......","......#t##t#......","......######......","..................",".................."]
DIZZY=["..................","..####......####..",".#....#....#....#.",".#.##.#....#.##.#.",".#.#..#....#..#.#.",".#..##......##..#.","..................",".......####.......","......#rrrr#......","......#rrrr#......",".......####.......",".................."]
GLAD=["..................","..................","...##........##...","..#..#......#..#..",".#....#....#....#.","..................","....#........#....","....##########....","....#rrrrrrrr#....",".....#rrrrrr#.....","......######......",".................."]
BITS=(('paint',-6,3),('lime',5,-4),('sky',0,6),('fyellow',7,4),('blush',-7,-5),('paint',3,1),('lime',-2,-7),('sky',-4,0),('fyellow',-4,5),('paint',5,7),('lime',1,-3),('blush',-8,1))
MAT['fyellow']=(h('F2C94C'),h('FFE48A'),h('C9971F'),h('F7D871'),h('C9971F'))

def popper():
    def order(im):
        im.paste(WHITE,(0,0,*im.size)); im.paste(h('9A3A2E'),(1,1,4,2)); im.paste(h('9A3A2E'),(4,7,6,8))
        for y in(3,5): im.paste(h('6A6D73'),(1,y,6,y+1))
    def lamp(im): bolted(im); W,H=im.size; im.paste(MAT['steel'][2],(W//2-5,0,W//2+5,H)); im.paste(COLD,(W//2-4,1,W//2+4,H-1))
    def lid(im):
        bolted(im); W,H=im.size
        if H>12: [im.putpixel((x,H//2),MAT['plate'][2]) for x in range(1,W-1)]
    L={k:lid for k in ALL}
    inside=lambda im: im.paste(h('4A3527'),(0,0,*im.size))
    gold=lambda o,sz: GRAIN['paint']
    legs=[Bone(n,'root',(x,10,0),[Cube((x-2.5,2,-2.5),(5,9,5),'cane',CANE),Cube((x-3.5,0,-6),(7,3,9),'paint',GRAIN['paint'])]) for n,x in(('leg_left',-5),('leg_right',5))]
    def arm(n,s):
        X=lambda a,w: a if s>0 else -a-w
        return Bone(n,'body',(14*s,35,0),[Cube((X(12.5,3),25,-1.5),(3,11,3),'cane',CANE),Cube((X(12,4),24,-2.5),(4,2,5),'cream',GRAIN['cream']),
            Cube((X(11.6,5),18,-3),(5,6,6),'mitt'),Cube((X(11.1,2),20,-5),(2,3,2),'mitt')])
    def clamp(n,s):
        X=lambda a,w: a if s>0 else -a-w
        return Bone(n,'body',(16*s,44,0),[Cube((X(15.5,3),43,-3),(3,15,6),'plate',PLATE),Cube((X(10,6),55.6,-2.5),(6,3,5),'plate',PLATE),Cube((X(12,4),43.5,-2.5),(4,3,5),'plate',PLATE),
            Cube((X(12,2),58,-1),(2,3,2),'steel'),Cube((X(10.5,5),60.5,-.5),(5,1,1),'steel')])
    curl=lambda n,x,z,m,k: [Cube((x,46,z),(2,k,1),m,{f:(lambda im:[im.putpixel((a,b),MAT['cream'][1]) for a in range(im.size[0]) for b in range(im.size[1]) if (b//2)%2]) for f in('north','south','east','west')} if n%2 else None)]
    ribbons=[c for i,(x,z,m,k) in enumerate(((-9,-5,'paint',10),(-5,4,'lime',9),(-1,-8,'sky',10),(2,2,'fyellow',10),(6,-4,'paint',9),(7,5,'lime',10),(-8,1,'fyellow',9),(1,7,'sky',9))) for c in curl(i,x,z,m,k)]
    return [Bone('root',None,Z),*legs,
        Bone('body','root',(0,10,0),drum(18,8,6)+drum(20,14,9)+drum(22,23,9)+drum(24,32,8)+drum(26,40,8)+drum(28,48,3,'paint',gold)+
            # What the lid keeps shut.
            [Cube((-12,51.02,-7),(24,0,14),'cream',{'up':inside},['up']),Cube((-7,51.04,-12),(14,0,24),'cream',{'up':inside},['up']),Cube((-10,51.06,-10),(20,0,20),'cream',{'up':inside},['up']),
            # The label with the face on it.
            Cube((-10,26,-14.5),(20,11,4),'cream',{'north':lambda im:im.paste(CREAM[3],(0,0,*im.size))}),Cube((-8,24,-14.45),(16,15,4),'cream',{'north':lambda im:im.paste(CREAM[3],(0,0,*im.size))})]),
        Bone('cheeks','body',(0,29,-14.5),[Cube((x,27,-15.5),(4,4,2),'blush') for x in(-10.1,6.1)]),
        face('face',HOLD),face('face_push',PUSH),face('face_dizzy',DIZZY),face('face_glad',GLAD),
        Bone('streamers','body',(0,50,0),ribbons),
        *[Bone(f'bit_{i}','body',(x,44,z),[Cube((x-1.5,42.5,z-.5),(3,3,1),m)]) for i,(m,x,z) in enumerate(BITS,1)],
        arm('arm_left',-1),arm('arm_right',1),
        Bone('string','body',(0,26,11),[Cube((-1.5,24.5,9.5),(3,3,3),'steel'),Cube((-.5,12,11.5),(1,13,1),'rope_')]),
        Bone('bead','string',(0,12,12),[Cube((-2,8,10),(4,4,4),'amber'),Cube((-1.5,7,10.5),(3,6,3),'amber')]),
        clamp('box_1a',-1),clamp('box_1b',1),
        Bone('box_2','body',(0,51,0),[Cube((-15,51.5,-15),(30,4,30),'plate',L),Cube((-11,55.5,-11),(22,2,22),'plate',L),Cube((-5,57.5,-1.5),(2,2,3),'steel'),Cube((3,57.5,-1.5),(2,2,3),'steel'),Cube((-5,59.4,-1.5),(10,1,3),'steel')]),
        Bone('box_3','body',(0,40,0),[Cube((-11,37.5,-16.6),(22,5,3),'plate',{**PLATE,'north':lamp}),*[Cube((x,38,-12),(2,4,24),'plate',PLATE) for x in(-14.2,12.2)],Cube((-11,38,12.2),(22,4,2),'plate',PLATE),
            *[Cube((x,37.8,z),(4,4,4),'steel') for x in(-14.6,10.6) for z in(-15,11)],Cube((-14.26,30.5,-2),(0,9,7),'cream',{'west':order},['west'])])]
MAT['rope_']=(h('EFE3CE'),h('FFFFFF'),h('C9B997'),h('FBF4E4'),h('C9B997'))

# ---- Animations ---------------------------------------------------------------------------------------------------------

FACES=('face','face_push','face_dizzy','face_glad')
def mask(length,*spans):
    out={}
    for f in FACES:
        ks=[]; now=None
        for i,(n,t) in enumerate(spans):
            v=ON if n==f else OFF
            if i and v!=now: ks.append((round(t-.05,2),now))
            if v!=now: ks.append((t,v))
            now=v
        if ks[-1][0]<length: ks.append((length,now))
        out[f]={'scale':ks}
    return out
def both(rot,pos=None):
    """Arms or legs alike: keys for the right one, the left mirrored."""
    m=lambda v:(v[0],-v[1],-v[2])
    out=[{'rotation':[(t,m(v),*e) for t,v,*e in rot]},{'rotation':list(rot)}]
    if pos: out[0]['position']=[(t,(-v[0],v[1],v[2]),*e) for t,v,*e in pos]; out[1]['position']=list(pos)
    return out
def arms(*k): l,r=both(k); return {'arm_left':l,'arm_right':r}
def clamps(*k):   # (time, degrees outward)
    return {'box_1a':{'rotation':[(t,(0,0,a),*e) for t,a,*e in k]},'box_1b':{'rotation':[(t,(0,0,-a),*e) for t,a,*e in k]}}
def lid(rot,pos): return {'box_2':{'rotation':list(rot),'position':list(pos)}}
def puff(*k): return {'cheeks':{'scale':[(t,(1+.35*(s-1) if s>1 else s,s,s),*e) for t,s,*e in k]}}
def tail(*k): return {'string':{'rotation':[(t,(x,0,z),*e) for t,x,z,*e in k]}}
def grip(*k):
    """The right hand holds the string at a point behind the tube: keys (time, point, ease) for the arm and the string."""
    off=(0,-3,6); arm={c:[] for c in CH}; line={'rotation':[],'scale':[]}
    def aim(a,b):   # turns what hangs straight down from a so that it points at b
        d=[q-p for p,q in zip(a,b)]; n=math.sqrt(sum(q*q for q in d)); d=[q/n for q in d]
        return (round(math.degrees(math.asin(-d[2])),2),0,round(math.degrees(math.atan2(d[0],-d[1])),2)),n
    for t,at,*e in k:
        rot,n=aim((14,35+off[1],off[2]),at); arm['rotation'].append((t,(rot[0],0,-rot[2]),*e)); arm['position'].append((t,off,*e)); arm['scale'].append((t,(1,round(n/14,3),1),*e))
        rot,n=aim((0,26,11),at); line['rotation'].append((t,rot,*e)); line['scale'].append((t,(1,round(.6+n/25,3),1),*e))
    return arm,line
CH=('rotation','position','scale')
PULL=(6,24.4,22)
SIT_B=(0,-7.5,0); LIE=(90,0,-9); LEG=(0,-7.5,0)      # sitting on the floor, legs straight out in front
AJAR=((24,0,0),(0,4,8))                              # the lid pushed up and back
def popper_anims():
    SW=lambda *k:{'root':{'scale':list(k)}}
    legs_out=lambda *t: dict(zip(('leg_left','leg_right'),both(hold(LIE,*t),hold(LEG,*t))))
    step=lambda s:{'rotation':[(0,(16*s,0,0)),(.25,(0,0,0),S),(.5,(-16*s,0,0),S),(.75,(0,0,0),S),(1,(16*s,0,0),S)],'position':[(0,(0,.4,0)),(.25,(0,3 if s<0 else 0,0),S),(.5,(0,.4,0),S),(.75,(0,3 if s>0 else 0,0),S),(1,(0,.4,0),S)]}
    shake=lambda a,b,n,amp:[(round(a+.05*i,2),(-1)**i*amp(i/n)) for i in range(1,n)]
    crouch=lambda *k: {n:{'position':[(t,(0,-10*(1-s),0),*e) for t,s,*e in k],'scale':[(t,(1+.25*(1-s),s,1+.25*(1-s)),*e) for t,s,*e in k]} for n in('leg_left','leg_right')}
    tense=[(round(.3+.05*i,2),(0,0,(-1)**i*(.5+.1*i))) for i in range(1,12)]
    # Reaches round, takes hold, and pulls twice.
    PULLS=grip((.25,(3,25,16),S),(.35,(4,25,18),S),(.6,(3.5,25,17.3)),(.75,(5,24.6,20),OUT),(1,PULL,OUT),(1.1,PULL))
    first=((0,0,-6),Z,ON),((0,0,-4),None,ON)
    for part,(rot,pos,sc) in zip(PULLS,first):
        for c,v in(('rotation',rot),('position',pos),('scale',sc)):
            if v is not None: part[c].insert(0,(0,v))
    out={
     # It breathes, and holds it. Once every time round, it nearly doesn't.
     'idle':(3,'loop',{**tr(body=([(0,Z),(1.5,(1.5,0,0),S),(1.9,(-2,0,0),S),(1.95,(-2,0,2)),(2,(-2,0,-2)),(2.05,(-2,0,2)),(2.1,(-2,0,-1)),(2.3,Z,S),(3,Z)],None,[(0,ON),(.75,(1.02,.985,1.02),S),(1.5,ON,S),(1.9,(1.07,.97,1.07),S),(2.1,(1.08,.96,1.08)),(2.3,(.98,1.02,.98),S),(2.6,ON,S),(3,ON)])),
        **lid([(0,Z),(1.85,Z),(1.9,(3,0,3)),(1.95,(-3,0,-3)),(2,(3,0,-3)),(2.05,(-2,0,3)),(2.15,Z,S),(3,Z)],[(0,Z),(1.85,Z),(1.9,(0,1.2,0),Q),(1.95,(0,.3,0)),(2,(0,1.4,0)),(2.05,(0,.3,0)),(2.15,Z,S),(3,Z)]),**clamps((0,0),(1.85,0),(1.9,4),(2,1),(2.05,4),(2.15,0,S),(3,0)),
        **arms((0,(0,0,-6)),(1.5,(4,0,-10),S),(1.9,(8,0,-20),S),(2.1,(8,0,-20)),(2.4,(0,0,-6),S),(3,(0,0,-6))),**puff((0,1),(1.5,1.05,S),(1.9,1.45,S),(2.1,1.45),(2.25,.9,Q),(2.5,1,S),(3,1)),**tail((0,0,-4),(1.5,0,4,S),(3,0,-4,S)),
        **mask(3,('face',0),('face_push',1.85),('face',2.2))}),
     'move':(1,'loop',{'leg_left':step(1),'leg_right':step(-1),**tr(body=([(0,(3,0,0)),(.25,(3,-4,-8),S),(.5,(3,0,0),S),(.75,(3,4,8),S),(1,(3,0,0),S)],[(0,(0,-.3,0)),(.25,(0,2,0),S),(.5,(0,-.3,0),S),(.75,(0,2,0),S),(1,(0,-.3,0),S)],[(0,(1.03,.97,1.03)),(.25,ON,S),(.5,(1.03,.97,1.03),S),(.75,ON,S),(1,(1.03,.97,1.03),S)])),
        **lid([(0,Z),(.25,(0,0,-2),S),(.5,Z,S),(.75,(0,0,2),S),(1,Z,S)],[(0,Z),(.05,(0,.8,0)),(.15,Z,S),(.5,Z),(.55,(0,.8,0)),(.65,Z,S),(1,Z)]),
        'arm_left':{'rotation':[(0,(-22,0,8)),(.5,(22,0,8),S),(1,(-22,0,8),S)]},'arm_right':{'rotation':[(0,(22,0,-8)),(.5,(-22,0,-8),S),(1,(22,0,-8),S)]},**puff((0,1.1),(.25,1,S),(.5,1.1,S),(.75,1,S),(1,1.1,S)),
        **tail((0,-6,0),(.25,-10,14,S),(.5,-6,0,S),(.75,-10,-14,S),(1,-6,0,S)),**clamps((0,0),(1,0)),**mask(1,('face',0))}),
     'spawn':(2,'once',{**SW((0,(.05,)*3),(.35,(1.05,)*3,Q),(.5,ON,S),(2,ON)),**tr(body=([(0,Z),(1,Z),(1.15,(4,0,0),S),(1.5,(-5,0,0),S),(1.7,Z,S),(2,Z)],[(0,Z),(.45,Z),(.7,(0,10,0),Q),(.95,Z,IN),(2,Z)],[(0,ON),(.45,(1.1,.86,1.1),S),(.65,(.92,1.12,.92),Q),(.95,(1.16,.8,1.16),IN),(1.15,(.98,1.03,.98),S),(1.35,ON,S),(1.5,(1.06,.94,1.06),IN),(1.7,ON,S),(2,ON)])),
        **{n:{'position':[(0,Z),(.45,Z),(.7,(0,10,0),Q),(.95,Z,IN),(2,Z)],'rotation':[(0,Z),(.45,Z),(.7,(25,0,0),Q),(.95,Z,IN),(2,Z)]} for n in('leg_left','leg_right')},
        # The lid flies up, and both hands press it down again.
        **lid([(0,Z),(.95,Z),(1.15,(14,0,6),Q),(1.35,(10,0,-4),S),(1.5,Z,IN),(2,Z)],[(0,Z),(.95,Z),(1.15,(0,7,2),Q),(1.35,(0,6,1),S),(1.5,Z,IN),(2,Z)]),**clamps((0,0),(.95,0),(1.1,22,Q),(1.35,22),(1.5,0,IN),(2,0)),
        **arms((0,Z),(.45,(-10,0,-10),S),(.7,(30,0,-60),Q),(.95,(0,0,-15),IN),(1.1,(60,0,-30),S),(1.35,(165,0,-8),S),(1.5,(152,0,-4),IN),(1.65,(152,0,-4)),(2,(0,0,-6),S)),**puff((0,1),(1.35,1),(1.5,1.5,Q),(1.8,1,S),(2,1)),**tail((0,0,-4),(.7,30,0,Q),(.95,-20,0,S),(1.3,8,0,S),(2,0,-4,S)),
        **mask(2,('face',0),('face_push',.95),('face',1.7))}),
     # One foot up as high as it goes. It wobbles there.
     'telegraph_stomp':(.7,'hold',{'leg_right':{'rotation':[(0,Z),(.35,(66,0,-6),OUT),(.7,(74,0,-6))],'position':[(0,Z),(.35,(1,5,-3),OUT),(.7,(1,6.5,-3))]},'leg_left':{'rotation':hold(Z,0,.7)},
        **tr(body=([(0,Z),(.35,(12,0,11),OUT),(.45,(12,0,8),S),(.55,(13,0,12),S),(.7,(14,0,10),S)],[(0,Z),(.35,(-3,1,1),OUT),(.7,(-3,1.5,1))],[(0,ON),(.35,(.98,1.03,.98),S),(.7,(.97,1.04,.97))])),
        'arm_left':{'rotation':[(0,(0,0,6)),(.35,(0,0,75),OUT),(.55,(0,0,62),S),(.7,(0,0,78),S)]},'arm_right':{'rotation':[(0,(0,0,-6)),(.35,(20,0,-70),OUT),(.55,(20,0,-84),S),(.7,(20,0,-72),S)]},
        **lid(hold(Z,0,.7),hold(Z,0,.7)),**clamps((0,0),(.7,0)),**puff((0,1),(.35,1.3,S),(.7,1.4)),**tail((0,0,-4),(.35,-14,-12,S),(.7,-16,-10)),**mask(.7,('face',0),('face_push',.15))}),
     'attack_stomp':(.5,'once',{'leg_right':{'rotation':[(0,(74,0,-6)),(.15,(8,0,0),IN),(.35,(4,0,0)),(.5,Z,S)],'position':[(0,(1,6.5,-3)),(.15,(0,0,-3),IN),(.35,(0,0,-2)),(.5,Z,S)]},'leg_left':{'rotation':hold(Z,0,.5)},
        **tr(body=([(0,(14,0,10)),(.15,(-13,0,-6),IN),(.25,(-9,0,-3),S),(.5,Z,S)],[(0,(-3,1.5,1)),(.15,(1,-1.5,-2),IN),(.5,Z,S)],[(0,(.97,1.04,.97)),(.15,(1.1,.86,1.1),IN),(.3,(.98,1.03,.98),S),(.5,ON,S)])),
        'arm_left':{'rotation':[(0,(0,0,78)),(.15,(-30,0,18),IN),(.5,(0,0,6),S)]},'arm_right':{'rotation':[(0,(20,0,-72)),(.15,(-30,0,-18),IN),(.5,(0,0,-6),S)]},
        **lid([(0,Z),(.15,Z),(.2,(-5,0,3),Q),(.35,Z,IN),(.5,Z)],[(0,Z),(.15,Z),(.2,(0,2.5,0),Q),(.35,Z,IN),(.5,Z)]),**clamps((0,0),(.15,0),(.2,8,Q),(.35,0,IN),(.5,0)),**puff((0,1.4),(.15,.8,IN),(.5,1,S)),**tail((0,-16,-10),(.15,24,0,IN),(.5,0,-4,S)),**mask(.5,('face_push',0),('face',.35))}),
     # Down on its heels, short and wide, arms wrapped round itself, trembling.
     'telegraph_ring':(.9,'hold',{**crouch((0,1),(.4,.5,OUT),(.9,.42)),**tr(body=([(0,Z),(.3,(-3,0,0),S),*tense,(.9,(-3,0,0))],[(0,Z),(.4,(0,-5,0),OUT),(.9,(0,-5.8,0))],[(0,ON),(.4,(1.16,.76,1.16),OUT),(.9,(1.22,.7,1.22))])),
        **arms((0,(0,0,-6)),(.4,(48,0,14),OUT),(.9,(56,0,20))),**lid([(0,Z),(.4,Z),*[(round(.4+.1*i,2),(0,0,(-1)**i*1.5)) for i in range(1,5)],(.9,Z)],[(0,Z),(.4,Z),(.9,(0,1.2,0))]),**clamps((0,0),(.4,0),(.9,5)),
        **puff((0,1),(.4,1.4,S),(.9,1.75)),**tail((0,0,-4),(.4,-30,0,OUT),(.9,-36,0)),**mask(.9,('face',0),('face_push',.2))}),
     'attack_ring':(.6,'once',{'leg_left':{'position':[(0,(0,-5.8,0)),(.15,(0,7,0),Q),(.3,(0,8,0),S),(.45,Z,IN),(.6,Z)],'scale':[(0,(1.145,.42,1.145)),(.15,ON,Q),(.6,ON)]},'leg_right':{'position':[(0,(0,-5.8,0)),(.15,(0,7,0),Q),(.3,(0,8,0),S),(.45,Z,IN),(.6,Z)],'scale':[(0,(1.145,.42,1.145)),(.15,ON,Q),(.6,ON)]},
        **tr(body=([(0,(-3,0,0)),(.15,(4,0,0),Q),(.45,(-4,0,0),S),(.6,Z,S)],[(0,(0,-5.8,0)),(.15,(0,8,0),Q),(.3,(0,9,0),S),(.45,Z,IN),(.6,Z)],[(0,(1.22,.7,1.22)),(.15,(.88,1.2,.88),Q),(.3,(.96,1.06,.96),S),(.45,(1.12,.88,1.12),IN),(.6,ON,S)])),
        **arms((0,(56,0,20)),(.15,(10,0,-105),Q),(.3,(0,0,-90),S),(.6,(0,0,-6),S)),**lid([(0,Z),(.15,(6,0,-5),Q),(.35,(-3,0,3),S),(.45,Z,IN),(.6,Z)],[(0,(0,1.2,0)),(.15,(0,5,0),Q),(.3,(0,6,0),S),(.45,Z,IN),(.6,Z)]),**clamps((0,5),(.15,20,Q),(.3,20),(.45,0,IN),(.6,0)),
        **puff((0,1.75),(.15,.8,Q),(.6,1,S)),**tail((0,-36,0),(.15,20,0,Q),(.35,50,0,S),(.6,0,-4,S)),**mask(.6,('face_push',0),('face',.45))}),
     # Leans back and winds itself up by its own string. It swells from the bottom.
     'telegraph_mortar':(1.1,'hold',{**{n:{'rotation':hold(Z,0,1.1)} for n in('leg_left','leg_right')},**tr(body=([(0,Z),(.35,(8,0,0),OUT),(.6,(7,0,0)),(.75,(15,0,0),OUT),(.85,(14,0,0)),(1,(20,0,0),OUT),(1.1,(20,0,0))],None,[(0,ON),(.35,(1.05,.97,1.05),S),(.6,(1.03,.98,1.03),S),(.75,(1.1,.94,1.1),S),(1,(1.16,.9,1.16),S),(1.1,(1.17,.9,1.17))])),
        'arm_right':PULLS[0],'arm_left':{'rotation':[(0,(0,0,6)),(.35,(35,0,30),S),(1,(60,0,42),S),(1.1,(60,0,42))]},
        'string':PULLS[1],
        **lid([(0,Z),(.75,Z),(.8,(2,0,2)),(.85,(-2,0,-2)),(.9,(2,0,-2)),(.95,(-2,0,2)),(1,(2,0,2)),(1.05,(-2,0,-2)),(1.1,Z)],[(0,Z),(.75,Z),(1.1,(0,1.5,0))]),**clamps((0,0),(.75,0),(1.1,6)),**puff((0,1),(.35,1.25,S),(.6,1.2),(.75,1.5,S),(1,1.8,S),(1.1,1.8)),**mask(1.1,('face',0),('face_push',.3))}),
     # Lets go: the lid flies up on its hinge at 0.15 s and claps shut again.
     'attack_mortar':(.6,'once',{**{n:{'rotation':hold(Z,0,.6)} for n in('leg_left','leg_right')},**tr(body=([(0,(20,0,0)),(.15,(-5,0,0),Q),(.25,(-8,0,0),S),(.45,(3,0,0),S),(.6,Z,S)],None,[(0,(1.17,.9,1.17)),(.1,(.92,1.16,.92),Q),(.15,(1.12,.84,1.12)),(.3,(.97,1.05,.97),S),(.45,(1.05,.95,1.05),S),(.6,ON,S)])),
        'arm_right':{'rotation':[(0,PULLS[0]['rotation'][-1][1]),(.15,(40,0,-50),Q),(.6,(0,0,-6),S)],'position':[(0,PULLS[0]['position'][-1][1]),(.15,Z,Q),(.6,Z)],'scale':[(0,PULLS[0]['scale'][-1][1]),(.15,ON,Q),(.6,ON)]},'arm_left':{'rotation':[(0,(60,0,42)),(.15,(30,0,70),Q),(.6,(0,0,6),S)]},
        'string':{'rotation':[(0,PULLS[1]['rotation'][-1][1]),(.15,(35,0,0),Q),(.35,(-14,0,-4),S),(.6,(0,0,-4),S)],'scale':[(0,PULLS[1]['scale'][-1][1]),(.1,ON,Q),(.6,ON)]},
        **lid([(0,Z),(.1,Z),(.15,(48,0,0),Q),(.3,(56,0,0),S),(.45,Z,IN),(.6,Z)],[(0,(0,1.5,0)),(.1,(0,1.5,0)),(.15,(0,12,13),Q),(.3,(0,12,14),S),(.45,Z,IN),(.6,Z)]),**clamps((0,6),(.1,6),(.15,34,Q),(.3,34),(.45,0,IN),(.6,0)),
        'streamers':{'scale':[(0,ON),(.1,ON),(.2,(1.15,1.7,1.15),Q),(.35,(1.05,1.3,1.05),S),(.45,ON,IN),(.6,ON)]},**puff((0,1.8),(.1,.7,Q),(.6,1,S)),**mask(.6,('face_push',0),('face',.45))}),
     'strain':(1,'loop',{**tr(body=([(0,Z),*[(round(.1*i,2),(0,0,(-1)**i*1.2)) for i in range(1,10)],(1,Z)],None,wag(1,(1.05,.96,1.05),(1.1,.93,1.1)))),**puff((0,1.4),(.5,1.6,S),(1,1.4,S)),**arms((0,(150,0,-6)),(1,(150,0,-6))),**mask(1,('face_push',0))}),
     'yanked':(.5,'loop',{**tr(body=wag(.5,(-18,0,-6),(-18,0,6))),**arms((0,(60,0,-50)),(.25,(80,0,-60),S),(.5,(60,0,-50),S)),**mask(.5,('face_dizzy',0))}),
     # Sat down hard. The lid hangs off the back, the top end goes round and round.
     'stunned':(2,'loop',{**legs_out(0,2),**tr(body=([(0,(8,0,-6)),(.5,(11,0,0),S),(1,(8,0,6),S),(1.5,(5,0,0),S),(2,(8,0,-6),S)],hold(SIT_B,0,2),[(0,ON),(.5,(1.03,.97,1.03),S),(1,ON,S),(1.5,(1.03,.97,1.03),S),(2,ON,S)])),
        **lid([(0,AJAR[0]),(.5,(26,0,3),S),(1,AJAR[0],S),(1.5,(26,0,-3),S),(2,AJAR[0],S)],hold(AJAR[1],0,2)),**clamps((0,24),(1,21,S),(2,24,S)),'streamers':{'scale':wag(2,(1,1.15,1),(1,1.3,1))},
        **arms((0,(10,0,-16)),(1,(14,0,-20),S),(2,(10,0,-16),S)),**puff((0,.85),(1,.95,S),(2,.85,S)),**tail((0,-72,-8),(1,-72,8,S),(2,-72,-8,S)),**mask(2,('face_dizzy',0))}),
     'break':(1.5,'once',{**tr(body=([(0,(8,0,-6)),*[(t,(8,0,v)) for t,v in shake(0,.8,16,lambda q:2+6*q)],(.8,(4,0,0)),(.95,(-6,0,0),S),(1,(6,0,0),Q),(1.3,(-3,0,0),S),(1.5,Z,S)],[(0,SIT_B),(.8,SIT_B),(.95,(0,-6,0),S),(1.1,(0,9,0),Q),(1.3,Z,IN),(1.5,Z)],[(0,ON),(.8,(1.1,.92,1.1),S),(.95,(1.2,.8,1.2),S),(1,(.84,1.22,.84),Q),(1.15,(.97,1.05,.97),S),(1.3,(1.12,.88,1.12),IN),(1.5,ON,S)])),
        **dict(zip(('leg_left','leg_right'),both([(0,LIE),(.95,LIE),(1.1,(30,0,0),Q),(1.3,Z,IN),(1.5,Z)],[(0,LEG),(.95,LEG),(1.1,(0,9,0),Q),(1.3,Z,IN),(1.5,Z)]))),
        **lid([(0,AJAR[0]),(.8,(12,0,0),S),(.95,Z,S),(1,(20,0,-8),Q),(1.15,(8,0,4),S),(1.3,Z,IN),(1.5,Z)],[(0,AJAR[1]),(.8,(0,3,3),S),(.95,Z,S),(1,(0,10,2),Q),(1.15,(0,9,1),S),(1.3,Z,IN),(1.5,Z)]),**clamps((0,24),(.8,14,S),(.95,0,S),(1,40,Q),(1.15,36),(1.3,0,IN),(1.5,0)),
        'streamers':{'scale':[(0,(1,1.15,1)),(.95,ON,S),(1.05,(1.2,2,1.2),Q),(1.3,ON,IN),(1.5,ON)]},**arms((0,(10,0,-16)),(.8,(50,0,10),S),(.95,(56,0,16),S),(1.05,(20,0,-120),Q),(1.3,(0,0,-30),S),(1.5,(0,0,-6),S)),**puff((0,.85),(.8,1.7,S),(.95,1.9),(1,.7,Q),(1.5,1,S)),
        **tail((0,-72,-8),(.95,-72,0,S),(1.1,40,0,Q),(1.3,-10,0,S),(1.5,0,-4,S)),**mask(1.5,('face_dizzy',0),('face_push',.8),('face',1.2))}),
     'hurt':HURT,
    }
    THIN=(.94,1,.94)
    bits={}
    for i,(m,x,z) in enumerate(BITS,1):
        a=2*math.pi*i*5/len(BITS); far=11+5*(i%3); up=20+5*(i%4); t0=.6; end=round(1.9+.1*(i%4),2)
        dx,dz=round(math.cos(a)*far,1),round(math.sin(a)*far,1)
        bits[f'bit_{i}']={'position':[(0,Z),(t0,Z),(t0+.3,(dx*.5,up,dz*.5),OUT),(end,(dx,-36,dz),S),(3,(dx,-36,dz))],'rotation':[(0,Z),(t0,Z),(end,(360,180+45*i,360*(-1)**i)),(3,(360,180+45*i,360*(-1)**i))],
            'scale':[(0,ON),(end,ON),(min(end+.3,2.9),OFF),(3,OFF)]}
    out|={
     # Years of it, all at once. Then a long breath out, and it is a size smaller.
     'freed':(3,'once',{**bits,**tr(body=([(0,Z),(.45,(-4,0,0),S),(.6,(5,0,0),Q),(1,(3,0,0),S),(1.6,(-9,0,0),S),(2.1,(-9,0,0)),(2.4,(4,0,0),S),(2.6,Z,S),(3,Z)],[(0,Z),(.45,Z),(.7,(0,5,0),Q),(.9,Z,IN),(3,Z)],[(0,ON),(.45,(1.2,.82,1.2),S),(.6,(.86,1.22,.86),Q),(.9,(1.08,.92,1.08),IN),(1.1,ON,S),(1.6,(.98,.93,.98),S),(2.1,(.93,.92,.93),S),(2.4,(.92,1.05,.92),S),(2.6,THIN,S),(3,THIN)])),
        **{n:{'position':[(0,Z),(.45,Z),(.7,(0,5,0),Q),(.9,Z,IN),(3,Z)]} for n in('leg_left','leg_right')},**arms((0,(0,0,-6)),(.45,(50,0,14),S),(.65,(20,0,-135),Q),(1.1,(10,0,-120),S),(1.7,(-4,0,-4),S),(2.1,(-4,0,-4)),(2.4,(30,0,-110),S),(3,(0,0,-8),S)),
        'streamers':{'scale':[(0,ON),(.45,(1,.8,1),S),(.65,(1.5,3,1.5),Q),(1.2,(1.3,1.9,1.3),S),(1.6,(1.25,1.5,1.25),S),(2.4,(1.25,1.9,1.25),S),(3,(1.2,1.6,1.2),S)]},**puff((0,1),(.45,2,S),(.6,.7,Q),(1.2,1,S),(1.4,1.3,S),(2.1,.8,S),(2.4,1.1,S),(3,1.05)),
        **tail((0,0,-4),(.6,40,0,Q),(1,-15,0,S),(1.4,5,0,S),(3,0,-4,S)),**mask(3,('face_push',0),('face_glad',.65),('face',1.3),('face_glad',2.2))}),
     'happy':(4,'loop',{**{f'bit_{i}':{'scale':hold(OFF,0,4)} for i in range(1,len(BITS)+1)},**tr(body=([(0,Z),(1,(0,0,7),S),(2,Z,S),(3,(0,0,-7),S),(4,Z,S)],[(0,Z),(1,(0,.6,0),S),(2,Z,S),(3,(0,.6,0),S),(4,Z,S)],[(0,THIN),(1,(.92,1.03,.92),S),(2,THIN,S),(3,(.92,1.03,.92),S),(4,THIN,S)])),
        # Four claps, then a wait, twice over.
        **arms((0,(0,0,-8)),(.4,(80,0,-12),S),*[(round(.5+.15*i,2),(76,47 if i%2 else 4,0),S) for i in range(8)],(1.9,(0,0,-8),S),(2.4,(80,0,-12),S),*[(round(2.5+.15*i,2),(76,47 if i%2 else 4,0),S) for i in range(8)],(3.9,(0,0,-8),S),(4,(0,0,-8))),
        'streamers':{'rotation':[(0,Z),(1,(0,8,-6),S),(3,(0,-8,6),S),(4,Z,S)],'scale':wag(4,(1.2,1.6,1.2),(1.25,1.8,1.25))},**puff((0,1.05),(2,1.12,S),(4,1.05,S)),**tail((0,0,-4),(1,0,-14,S),(3,0,10,S),(4,0,-4,S)),**mask(4,('face_glad',0))}),
     'death':(.6,'hold',{**SW((0,ON),(.1,(1.08,)*3,Q),(.6,OFF,IN)),**mask(.6,('face_dizzy',0))}),
    }
    # It claps in front of its face, not in it.
    for n in('arm_left','arm_right'): out['happy'][2][n]['position']=[(t,v) for a in(0,2) for t,v in((a,Z),(a+.4,(0,-5,-7)),(a+1.6,(0,-5,-7)),(a+1.9,Z))]+[(4,Z)]
    # Written so that the right arm goes outward with a negative z. That holds for a raised arm; a hanging one turns the other way.
    for keys in out.values():
        for n in('arm_left','arm_right'):
            if n in keys[2]: keys[2][n]['rotation']=[(t,(v[0],v[1],-v[2] if abs(v[0])<100 else v[2]),*e) for t,v,*e in keys[2][n]['rotation']]
    return out

def build():
    bones,size,name=popper(),(256,256),'party_popper'
    layout(bones,size); tex,_=paint(bones,size); glow=Image.new('RGBA',size)
    for x in range(size[0]):
        for y in range(size[1]):
            if tex.getpixel((x,y)) in(COLD,AMBER,AMBERL): glow.putpixel((x,y),tex.getpixel((x,y)))
    tex.save(TEX/f'{name}.png'); glow.save(TEX/f'{name}_glowmask.png')
    model=bbmodel(name,bones,popper_anims(),[5,6,2],(tex,glow),size)
    (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(model),newline='\n')
if __name__=='__main__': build()
