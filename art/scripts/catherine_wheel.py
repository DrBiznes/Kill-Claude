"""The Catherine Wheel, a boss of the Firework Shed (docs/BOSSES.md 18 and 20), made like next_crew.py.

    python3 art/scripts/catherine_wheel.py      needs Pillow

Writes art/models/catherine_wheel.bbmodel and the textures. Blockbench exports geometry and animations from it.
Blockbench's signs: it rolls towards -Z, so forward is a negative turn about X. What rolls ends on a whole turn at 0,
so that nothing spins back when the next animation takes over.
"""
import json, math
from next_crew import *

MID=(0,24,0)
def tones(name,*c): MAT[name]=tuple(h(x) for x in c)
tones('paint','D9713F','EE9A6B','A44E27','E2814F','A44E27')
tones('ink','40434C','5E626D','282A31','4C505A','282A31')
tones('cane','D9B95B','EDD88C','A8883A','E3C970','A8883A')
tones('strap','8A5A34','AC7A4E','5F3B1F','9A6940','5F3B1F')
tones('cream','EFE3CE','FBF4E4','C9B997','F5ECDA','C9B997')
tones('lime','93BE45','B9DA74','6B9130','A3CB57','6B9130')
tones('sky','5E9CC4','93C1DC','3F7698','72ABCF','3F7698')
tones('plate','73767B','9094A0','4C4F55','7E8187','4C4F55')
tones('steel','3A3C42','585B63','232529','464950','232529')
tones('flame','FF9A3C','FFD27A','FF7A22','FFC46B','FF7A22')
PAPER,EDGE,DARK,WHITE,BLUSH,COLD=h('FFE3A6'),h('D9713F'),h('33241C'),h('FFFDF2'),h('F29A7C'),h('EAF6FF')
FLAME={h('FF9A3C'),h('FFD27A'),h('FF7A22'),h('FFC46B'),h('FFF3C4')}
ALL=('north','south','east','west','up','down')

# ---- Surfaces -----------------------------------------------------------------------------------------------------------

def noise(x,y,s): return ((x*73856093)^(y*19349663)^(s*83492791))%97
def grain(name,seed,along=True,nails=True):
    """Boards: long streaks of a lighter and a darker tone, and a nail near each end."""
    b,l,d,_,_=MAT[name]; mid=lambda p,q,k:tuple(round(p[i]+(q[i]-p[i])*k) for i in range(3))+(255,)
    def f(im):
        W,H=im.size
        for y in range(1,H-1):
            for x in range(1,W-1):
                n=noise((x if along else y)//4,y if along else x,seed)
                if n<22: im.putpixel((x,y),mid(b,d,.35))
                elif n>76: im.putpixel((x,y),mid(b,l,.45))
        if nails and W>7 and H>2:
            for x in(2,W-3): im.putpixel((x,H//2),d)
    return {k:f for k in ALL}
def knots(im):   # bamboo: a joint every few pixels along its length
    W,H=im.size; m=MAT['cane']
    if H>=W:
        for y in range(3,H-1,6): [im.putpixel((x,y),m[2]) for x in range(W)]; [im.putpixel((x,y+1),m[1]) for x in range(W)]
    else:
        for x in range(3,W-1,6): [im.putpixel((x,y),m[2]) for y in range(H)]; [im.putpixel((x+1,y),m[1]) for y in range(H)]
CANE={k:knots for k in ALL}
def bolted(im):
    W,H=im.size
    if W>4 and H>3:
        for x in(1,W-2):
            for y in(1,H-2): im.putpixel((x,y),h('C3C6CC'))
    for x in range(2,W-2):
        for y in range(1,H-1):
            if noise(x,y,5)<9: im.putpixel((x,y),h('676A70'))
PLATE={k:bolted for k in ALL}

# ---- Boxes round the rim ------------------------------------------------------------------------------------------------

def at(c,turn):
    """The box as if it stood at the top of the wheel, turned round the axle."""
    c.turn=turn; return c
def point(y,z,turn):
    a=math.radians(turn); y-=24
    return (0,round(24+y*math.cos(a)-z*math.sin(a),3),round(y*math.sin(a)+z*math.cos(a),3))
ROCKETS={'1a':0,'1b':180,'2a':90,'2b':270}
def rocket(n,turn):
    """A pair, one on either side, on a gray cradle. Nose forward, fire behind."""
    def label(im): bolted(im); W,H=im.size; im.paste(h('9A3A2E'),(W//2-1,0,W//2+1,H))
    P={k:label for k in('up','down','east','west')}|{k:bolted for k in('north','south')}
    out=[]
    for s in(-1,1):
        X=lambda a,w: a if s>0 else -a-w
        out+=[Cube((X(4,4),39,-7),(4,5,12),'plate',P),Cube((X(4.5,3),40,-9),(3,3,2),'steel'),Cube((X(5,2),40.5,-10),(2,2,1),'plate'),
              Cube((X(4.5,3),40,5),(3,3,1),'steel'),Cube((X(3.9,1),39.1,-2),(1,6,3),'steel')]
    out.append(Cube((-4,42.1,-1),(8,1,2),'steel'))
    return Bone(f'box_{n}','wheel',MID,[at(c,turn) for c in out])
def flame(n,turn):
    hot=lambda im: im.paste(h('FFF3C4'),(1,1,im.size[0]-1,im.size[1]-1)) if min(im.size)>2 else None
    c=[]
    for s in(-1,1):
        x=4.6 if s>0 else -7.4
        c+=[Cube((x-.1,40,6),(3,3,2),'flame',{k:hot for k in ALL}),Cube((x+.4,40.5,8),(2,2,2),'flame')]
    return Bone(f'flame_{n}',f'box_{n}',point(41.5,6,turn),[at(q,turn) for q in c])

# ---- The face: a paper lantern, the same on both sides ------------------------------------------------------------------

def disc(rows,key,top=4):
    def f(im):
        N=16
        for x in range(N):
            for y in range(N):
                d=abs(x-7.5)+abs(y-7.5)
                im.putpixel((x,y),(0,0,0,0) if d>11.5 else EDGE if d>10 or x in(0,N-1) or y in(0,N-1) else PAPER)
        grid(im,2,top,rows,key)
    return f
KEY={'#':DARK,'w':WHITE,'r':BLUSH}
SCARED=[".####..####.","#wwww##wwww#","#wwww##wwww#","#wwww##wwww#",".####..####.","............","..########..","..#w#ww#w#..","..########.."]
DIZZY =["####....####","#..#....#..#","#.##....##.#","#..........#",".###....###.","............","...##..##...","..#..##..#..","............"]
GLAD  =["............",".##......##.","#..#....#..#","............","rr........rr","..#......#..","..##....##..","...######...","............"]
def face_on_both(name,rows,x,parent='hub'):
    p=disc(rows,KEY)
    return Bone(name,parent,MID,[Cube((x,16,-8),(0,16,16),'cream',{'east':p},['east']),Cube((-x,16,-8),(0,16,16),'cream',{'west':p},['west'])])

def wheel():
    rim=[]
    for k in range(8):
        n='ink' if k%2 else 'paint'
        rim.append(at(Cube((-4,44,-5.5),(8,4,11),n,GRAIN[n]),45*k))
        rim.append(at(Cube((-4.5,43,-4),(9,5,8),'strap',GRAIN['strap']),45*k+22.5))
        # An inner ring of bamboo, one stick a side.
        for x in(-3.4,1.4): rim.append(at(Cube((x+.1*(k%2),39.5,-7),(2,2,14),'cane',CANE),45*k))
        # Paper sails between the spokes, all from one sheet but one.
        m='sky' if k==5 else ('lime','cream','paint','cream')[k%4]
        rim.append(at(Cube((-.5,33,-3),(1,7,6),m,{'east':FOLD[m],'west':FOLD[m]}),45*k+22.5))
    spokes=[at(Cube((-1.5,24,-1.5),(3,20,3),'cane',CANE),90*k) for k in range(4)]+[at(Cube((-1,24,-1),(2,20,2),'cane',CANE),90*k+45) for k in range(4)]
    hoop=lambda im: [im.putpixel((x,y),MAT['paint'][2]) for x in(2,im.size[0]-3) for y in range(im.size[1])]
    H=GRAIN['cream']; band={k:(lambda im,k=k:(H[k](im),hoop(im))[0]) for k in('up','down','north','south')}
    def lamp(im): bolted(im); W,k=im.size; im.paste(MAT['steel'][2],(W//2-4,0,W//2+4,k)); im.paste(COLD,(W//2-3,1,W//2+3,k-1))
    def order(im):
        im.paste(WHITE,(0,0,*im.size)); im.paste(h('9A3A2E'),(1,1,3,2)); im.paste(h('9A3A2E'),(3,6,5,7))
        for y in(3,5): im.paste(h('6A6D73'),(1,y,5,y+1))
    clamp=[]
    for s in(-1,1):
        X=lambda a,w: a if s>0 else -a-w
        side='east' if s>0 else 'west'
        clamp+=[Cube((X(3,5),31.5,-7.5),(5,4,15),'plate',{**PLATE,side:lamp}),Cube((X(3,5),12.5,-7.5),(5,4,15),'plate',PLATE),
                *[Cube((X(4,3),15.5,z),(3,17,2),'steel') for z in(-11,9)],*[Cube((X(3.5,4),y,z),(4,3,4),'plate',PLATE) for y in(15,30) for z in(-12,8)]]
    clamp.append(Cube((8.06,8.5,-3),(0,8,6),'cream',{'east':order},['east']))
    eyes=Bone('pupils','face',(0,25.5,0),[Cube((x,24.5,z-1),(0,2,2),'dark',{f:lambda im: im.paste(DARK,(0,0,*im.size))},[f]) for x,f in((6.2,'east'),(-6.2,'west')) for z in(-3,3)])
    return [Bone('root',None,Z),Bone('tilt','root',Z),Bone('wheel','tilt',MID,rim+spokes),
        *[b for n,t in ROCKETS.items() for b in(rocket(n,t),flame(n,t))],
        Bone('hub','tilt',MID,[Cube((-6,18,-9),(12,12,18),'cream',band),Cube((-5.5,16,-7),(11,16,14),'cream',band),Cube((-5,15,-5),(10,18,10),'cream',band)]),
        face_on_both('face',SCARED,6.1),eyes,face_on_both('face_dizzy',DIZZY,6.15),face_on_both('face_glad',GLAD,6.25),
        Bone('box_3','hub',MID,clamp)]
GRAIN={n:grain(n,i,nails=n!='cream') for i,n in enumerate(('paint','ink','strap','cream'))}
def fold(n):
    def f(im):
        W,H=im.size
        for x in range(0,W,2): [im.putpixel((x,y),MAT[n][1]) for y in range(H)]
        for x in range(W): im.putpixel((x,H-1),MAT[n][2])
    return f
FOLD={n:fold(n) for n in('lime','cream','paint','sky')}

# ---- Animations ---------------------------------------------------------------------------------------------------------

def lean(*k):
    """tilt keys (time, x, z, ease): on its edge it is lifted, so that the edge stands on the floor."""
    rot=[(t,(x,0,z),*e) for t,x,z,*e in k]; pos=[(t,(0,round(4.3*abs(math.sin(math.radians(z))),2),0),*e) for t,x,z,*e in k]
    return {'rotation':rot,'position':pos}
def roll(*k): return {'wheel':{'rotation':[(t,(a,0,0),*e) for t,a,*e in k]}}
def look(*k): return {'pupils':{'position':[(t,(0,y,z),*e) for t,y,z,*e in k]}}
def mask(length,*spans):
    """Which face, from when: ('face',0),('face_glad',2)."""
    out={}
    for f in('face','face_dizzy','face_glad'):
        ks=[]; now=None
        for i,(n,t) in enumerate(spans):
            v=ON if n==f else OFF
            if i and v!=now: ks.append((round(t-.05,2),now))
            if v!=now: ks.append((t,v))
            now=v
        ks.append((length,now)) if ks[-1][0]<length else None
        out[f]={'scale':ks}
    return out
def fire(*k):
    """How far the flames reach, along the way each rocket points."""
    out={}
    for i,(n,turn) in enumerate(ROCKETS.items()):
        def v(s): w=round(min(1.25,.55+.45*s) if s else 0,2); return (w,s,w) if turn%180 else (w,w,s)
        out[f'flame_{n}']={'scale':[(t,v(s),*e) for t,s,*e in k]}
    return out
def flicker(length,low,high,step=.1):
    n=round(length/step); return fire(*[(round(i*step,2),high if i%2 else low) for i in range(n)],(length,low))
def wheel_anims():
    m=mask; SCALE=lambda *k:{'root':{'scale':list(k)}}
    sway=lambda l,*k:{'hub':{'rotation':[(t,(x,0,0),*e) for t,x,*e in k]}}
    shake=[]
    for i in range(17):
        t=round(.05*i,2); shake.append((t,0,28+(0 if i==0 else (-1)**i*(1.5+.35*i))))
    return {
     'idle':(3,'loop',{'tilt':lean((0,0,0),(.75,0,3,S),(2.25,0,-3,S),(3,0,0,S)),**roll((0,0),(.75,-9,S),(2.25,9,S),(3,0,S)),**sway(3,(0,0),(1,4,S),(2.4,-4,S),(3,0,S)),
        **look((0,0,0),(.6,0,0),(.7,0,-1),(1.3,0,-1),(1.4,0,1),(2.2,.5,1),(2.3,0,0),(3,0,0)),**flicker(3,.45,.7),**m(3,('face',0))}),
     # One turn, leaning into the bend, bumping over its own joints.
     'move':(1.2,'loop',{'tilt':{'rotation':[(0,(0,0,5)),(.3,(0,0,7.5),S),(.6,(0,0,5),S),(.9,(0,0,3),S),(1.2,(0,0,5),S)],'position':[(round(.15*i,2),(0,.4 if i%2==0 else 1.3,0),S) for i in range(9)]},
        **roll((0,0),(1.2,-360)),**sway(1.2,(0,-6),(.3,-2,S),(.6,-7,S),(.9,-3,S),(1.2,-6,S)),**look((0,0,-1),(.4,0,-1),(.5,-1,-1),(.7,-1,-1),(.8,0,-1),(1.2,0,-1)),**flicker(1.2,.9,1.3),**m(1.2,('face',0))}),
     'spawn':(2,'once',{**SCALE((0,(.05,)*3),(.5,(1.12,)*3,OUT),(.65,(.95,)*3,S),(.8,ON,S),(2,ON)),**roll((0,1440),(1.5,0,OUT),(2,0)),
        'tilt':lean((0,0,0),(.6,0,16,S),(.9,0,-13,S),(1.2,0,9,S),(1.45,0,-6,S),(1.7,0,3,S),(2,0,0,S)),'hub':{'rotation':[(0,Z),(.6,(-25,0,0),S),(1.2,(12,0,0),S),(1.6,(-5,0,0),S),(2,Z,S)]},
        **look((0,0,0),(1.5,0,0),(1.6,0,-1),(1.8,0,-1),(2,0,0)),**fire((0,0),(.3,2.4,Q),(1.2,1.2,S),(1.4,.6),(1.6,.9),(2,.45)),**m(2,('face_dizzy',0),('face',1.3))}),
     # Leans away while the fuse end flares, then throws itself in: sparks at 0.1 s.
     'telegraph_sparks':(.6,'hold',{'tilt':lean((0,0,5),(.3,0,-13,OUT),(.6,0,-15)),**roll((0,360),(.6,180)),**sway(.6,(0,-6),(.3,6,S),(.6,8)),**look((0,0,-1),(.1,1,0),(.6,1,0)),
        **fire((0,.9),(.1,1.6),(.2,1.1),(.3,1.9),(.4,1.4),(.5,2.2),(.6,1.8)),**m(.6,('face',0))}),
     'attack_sparks':(.5,'once',{'tilt':lean((0,0,-15),(.1,0,17,Q),(.2,0,13,S),(.5,0,5,S)),**roll((0,180),(.1,140),(.5,0)),**sway(.5,(0,8),(.1,-14,Q),(.5,-6,S)),**look((0,1,0),(.1,-1,0),(.4,-1,0),(.5,0,-1)),
        **fire((0,1.8),(.1,3,Q),(.2,2),(.3,2.2),(.5,.9,S)),**SCALE((0,ON),(.1,(1.06,.94,1.06),Q),(.25,(.98,1.03,.98),S),(.5,ON,S)),**m(.5,('face',0))}),
     # Locks, slides on with its nose down, tips back, and winds up for the other way.
     'telegraph_turn':(.8,'hold',{'tilt':lean((0,0,5),(.15,-13,-4,OUT),(.3,-15,-9,S),(.45,9,-3,S),(.6,6,5,S),(.8,8,8,S)),**roll((0,450),(.15,362,Q),(.35,356),(.6,378,S),(.65,374),(.7,384),(.75,380),(.8,390)),
        **sway(.8,(0,-6),(.15,-26,OUT),(.3,-20,S),(.45,16,S),(.8,10,S)),**look((0,0,-1),(.15,0,-1),(.35,0,-1),(.45,0,1),(.8,0,1)),**fire((0,.9),(.1,0),(.3,0),(.4,.5),(.5,.3),(.6,1.2),(.7,.8),(.8,1.8)),
        **SCALE((0,ON),(.15,(1.05,.93,1.05),Q),(.35,ON,S),(.8,(1.02,.97,1.02),S)),**m(.8,('face',0))}),
     'attack_turn':(.4,'once',{'tilt':lean((0,8,8),(.1,-9,3,Q),(.4,0,5,S)),**roll((0,390),(.4,0,Q)),**sway(.4,(0,10),(.1,18,Q),(.4,-6,S)),**look((0,0,1),(.1,0,-1),(.4,0,-1)),**fire((0,1.8),(.1,2.8,Q),(.4,.9,S)),
        **SCALE((0,(1.02,.97,1.02)),(.1,(.96,1.05,.96),Q),(.4,ON,S)),**m(.4,('face',0))}),
     # On the spot, faster and faster, down on its springs; at the very end it tips forward.
     'telegraph_dash':(1.2,'hold',{'tilt':lean((0,0,0),(.2,5,0,S),*[(round(.2+.1*i,2),5+.4*i,(-1)**i*(.6+.22*i)) for i in range(1,9)],(1.1,8,1.5),(1.2,-8,0,IN)),**roll((0,1080),(1.2,0,IN)),
        **sway(1.2,(0,0),(.4,-8,S),(1.05,-14,S),(1.2,6,IN)),**look((0,0,0),(.2,0,-1),(1.2,0,-1)),**fire((0,.45),(.2,.8),(.3,.6),(.4,1.1),(.5,.8),(.6,1.5),(.7,1.1),(.8,1.9),(.9,1.5),(1,2.4),(1.1,1.9),(1.2,2.8)),
        **SCALE((0,ON),(.8,(1.04,.93,1.04),S),(1.1,(1.06,.9,1.06),S),(1.2,(.97,1.03,1.04),IN)),**m(1.2,('face',0))}),
     'attack_dash':(.4,'loop',{'tilt':lean((0,-8,0),(.1,-8,2),(.2,-8,0),(.3,-8,-2),(.4,-8,0)),**roll((0,0),(.4,-360)),**sway(.4,(0,6),(.2,2,S),(.4,6,S)),**look((0,0,-1),(.4,0,-1)),
        **fire((0,2.8),(.1,2.2),(.2,3),(.3,2.4),(.4,2.8)),**SCALE((0,(.97,1.03,1.04)),(.4,(.97,1.03,1.04))),**m(.4,('face',0))}),
     'strain':(1,'loop',{'tilt':lean((0,0,20),(.25,0,25,S),(.5,0,22,S),(.75,0,26,S),(1,0,20,S)),**roll((0,0),(.5,-12,S),(1,0,S)),**look((0,1,0),(1,1,0)),**flicker(1,.6,1.4),**m(1,('face',0))}),
     'yanked':(.5,'loop',{'tilt':lean((0,0,-20),(.25,0,20,S),(.5,0,-20,S)),**roll((0,0),(.25,-15,S),(.5,0,S)),**flicker(.5,.3,.8,.1),**m(.5,('face_dizzy',0))}),
     # Over on its edge, like a coin that can't decide to fall. The fire coughs.
     'stunned':(2,'loop',{'tilt':lean((0,0,28),(.4,2,24,S),(.9,0,31,S),(1.4,-2,25,S),(2,0,28,S)),**roll((0,0),(.6,-14,S),(1.3,8,S),(2,0,S)),
        'hub':{'rotation':[(0,(-6,0,0)),(.5,(10,0,0),S),(1.1,(-12,0,0),S),(1.6,(8,0,0),S),(2,(-6,0,0),S)]},**fire((0,0),(.5,0),(.55,.9),(.65,.2),(.7,.7),(.8,0),(1.5,0),(1.55,.7),(1.7,0),(2,0)),**m(2,('face_dizzy',0))}),
     # Shakes harder and harder, bursts at 1.0 s, whirls and stands.
     'break':(1.5,'once',{'tilt':lean(*shake,(.9,0,34,S),(1,0,-12,Q),(1.2,0,7,S),(1.35,0,-3,S),(1.5,0,0,S)),**roll((0,720),(.8,712),(.9,735,S),(1.5,0,OUT)),'hub':{'rotation':[(0,(-6,0,0)),*[(round(.1*i,1),((-1)**i*(4+i),0,0)) for i in range(1,9)],(1,(-30,0,0),Q),(1.25,(12,0,0),S),(1.5,Z,S)]},
        **fire((0,0),(.2,.4),(.3,.1),(.4,.9),(.5,.4),(.6,1.5),(.7,.8),(.8,2.2),(.95,2.8),(1,3.2),(1.2,1.4,S),(1.5,.45,S)),**SCALE((0,ON),(.8,(1.03,.97,1.03)),(.95,(.9,.9,.9),S),(1,(1.18,1.18,1.18),Q),(1.2,(.97,.97,.97),S),(1.5,ON,S)),**m(1.5,('face_dizzy',0),('face',1))}),
     'hurt':HURT,
     # It stands up. Nothing pushes. One slow turn because it wants to, a look to both sides, and then it understands.
     'freed':(3,'once',{'tilt':{'rotation':[(0,Z),(.35,(0,0,18),S),(.8,(0,0,-8),S),(1,(0,0,4),S),(1.15,Z,S),(2.35,Z),(2.6,(0,0,10),S),(2.85,(0,0,-6),S),(3,Z,S)],
          'position':[(0,Z),(.35,(0,1.3,0),S),(.8,(0,.6,0),S),(1.15,Z,S),(2.1,Z),(2.25,(0,7,0),Q),(2.4,Z,IN),(2.55,(0,3,0),Q),(2.7,Z,IN),(3,Z)]},**roll((0,360),(1.1,360),(2.1,0,'easeInOutCubic'),(3,0)),
        'hub':{'rotation':[(0,Z),(.35,(-6,0,0),S),(.8,(8,0,0),S),(1.1,Z,S),(3,Z)]},**look((0,0,0),(1.1,0,0),(1.2,0,1),(1.5,0,1),(1.6,0,-1),(1.9,0,-1),(2,0,0),(3,0,0)),**fire((0,0),(3,0)),
        **SCALE((0,ON),(2,ON),(2.1,(1.06,.92,1.06),Q),(2.25,(.96,1.06,.96),Q),(2.4,(1.08,.92,1.08),S),(2.6,ON,S),(3,ON)),**m(3,('face',0),('face_dizzy',.35),('face',.9),('face_glad',2.1))}),
     'happy':(4,'loop',{'tilt':{'rotation':[(0,Z),(1,(0,0,8),S),(2,Z,S),(3,(0,0,-8),S),(4,Z,S)],'position':[(0,Z),(1,(0,.6,0),S),(1.8,Z,S),(1.95,(0,4,0),Q),(2.1,Z,IN),(3,(0,.6,0),S),(4,Z,S)]},
        **roll((0,0),(1,-35,S),(2,0,S),(3,35,S),(4,0,S)),'hub':{'rotation':[(0,Z),(1,(9,0,0),S),(3,(-9,0,0),S),(4,Z,S)]},**fire((0,0),(4,0)),**m(4,('face_glad',0))}),
     'death':(.6,'hold',{**SCALE((0,ON),(.1,(1.08,)*3,Q),(.6,OFF,IN)),**roll((0,360),(.6,0)),**fire((0,.5),(.6,0)),**m(.6,('face_dizzy',0))}),
    }

def build():
    bones,size,name=wheel(),(256,128),'catherine_wheel'
    layout(bones,size); tex,_=paint(bones,size); glow=Image.new('RGBA',size)
    lit=FLAME|{COLD}
    for b in bones:
        for c in b.c:
            for f,(x,y,w,k) in places(c).items():
                if c.faces and f not in c.faces: continue
                for i in range(w):
                    for j in range(k):
                        p=tex.getpixel((x+i,y+j))
                        if p in lit or b.n.startswith('face') and p in(PAPER,WHITE): glow.putpixel((x+i,y+j),p)
    tex.save(TEX/f'{name}.png'); glow.save(TEX/f'{name}_glowmask.png')
    model=bbmodel(name,bones,wheel_anims(),[6,5,1.5],(tex,glow),size)
    for e,c in zip(model['elements'],(c for b in bones for c in b.c)):
        if getattr(c,'turn',0): e['rotation']=[c.turn,0,0]; e['origin']=list(MID)
    (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(model),newline='\n')
if __name__=='__main__': build()
