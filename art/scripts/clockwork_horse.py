"""Odds-On's horse (docs/layers/frontier/README.md 5b): a tin toy horse with the bones of the real one, and a gray rocket on its rump. 1.4 x 1.6.

    python3 art/scripts/clockwork_horse.py      needs Pillow
"""
import horse
from horse import *
from boss_kit import KEY
KEY['w']=h('FFFDF2')
tones('tin','E9E1CF','FBF6EA','BFB49C','F2ECDD','BFB49C')
tones('tinred','B8382E','D85C4C','8A241D','C64A3E','8A241D')
tones('steelbox','83898F','A3A9AF','5E646A','90969C','5E646A')
tones('fire','FF8A2A','FFD27A','FF6A1A','FFB04A','FF6A1A')
MOODS=('eyes','eyes_shut','lamp_off','lamp','lamp_hot')
def dapples(im):
    W,H=im.size; m=MAT['tinred'][0]
    for y in range(H):
        for x in range(W):
            if (x%7 in(1,2,3) and y%6 in(1,2,3) and (x//7+y//6)%2==0) and not(x%7!=2 and y%6!=2 and (x+y)%2): im.putpixel((x,y),m)
    for x in range(2,W,5): im.putpixel((x,H-1),MAT['tin'][2])
def scallops(im):
    W,H=im.size
    for x in range(W): im.putpixel((x,H-1),MAT['brass'][0]); (x%3!=1) and H>1 and im.putpixel((x,H-2),MAT['brass'][0])
def dial(im):   # odds: how it says it will go
    W,H=im.size; im.paste(h('F7F0DE'),(1,1,W-1,H-1)); im.putpixel((W//2,H//2),S1); im.putpixel((W//2+1,H//2-1),MAT['tinred'][0])
def rivets(im):
    W,H=im.size
    for x,y in((0,0),(W-1,0),(0,H-1),(W-1,H-1)): im.putpixel((x,y),MAT['steelbox'][2])
def clockwork():
    D={k:dapples for k in SIDES}
    def leg(n,x,z): return [Cube((x-2,6,z-2),(4,7,4),'tin',{k:scallops for k in SIDES})],[Cube((x-1.5,2,z-1.5),(3,5,3),'tin'),Cube((x-2,5.7,z-1),(4,2,2),'brass')],[Cube((x-2,0,z-2),(4,2,4),'tinred')]
    b=frame(dict(
        body=[Cube((-5,11,-10),(10,10,20),'tin',{**D,'up':dapples}),Cube((-4,12,-12),(8,8,2),'tin'),
              Cube((-5.5,12,-5),(11,10,10),'tinred',{k:scallops for k in SIDES}),Cube((-3.5,22,-3),(7,1,7),'leather'),Cube((-3.5,22,4),(7,2,1),'leather'),Cube((-1.5,22,-5),(3,2,2),'brass'),
              *[Cube((X(s,5.7,1),12,-1.5),(1,3,3),'brass') for s in(-1,1)],
              # A race number, and nobody else has one: always the first.
              Cube((-5.8,14.5,-4),(1,5,5),'tin',{'west':lambda im:grid(im,1,0,["..#..",".##..","..#..","..#..",".###."],{'#':S1})}),Cube((4.8,14.5,-4),(1,5,5),'tin',{'east':lambda im:grid(im,0,0,["..#..",".##..","..#..","..#..",".###."],{'#':S1})})],
        neck=[Cube((-2.5,15,-12),(5,13,7),'tin',{k:scallops for k in SIDES}),Cube((-1,15,-5),(2,15,2),'tinred'),*[Cube((-1,y,-3),(2,3,1),'tinred') for y in(16,20,24,28)]],
        head=[Cube((-3,24,-14),(6,6,8),'tin',{'east':bridle(1),'west':bridle(6)}),Cube((-2.5,24,-19),(5,5,5),'tin',{'east':bridle(3),'west':bridle(1),'north':lambda im:[im.putpixel(p,S1) for p in((1,1),(3,1))]}),
              Cube((-2,23,-18),(4,1,8),'brass'),Cube((-1,30,-13),(2,2,5),'tinred'),*[Cube((X(s,2.4,1),24.5,-16),(1,1,1),'brass') for s in(-1,1)]],
        ear=lambda s:[Cube((X(s,1,2),30,-8.5),(2,3,1),'tinred')],
        eyes=eyes(lid='tin'),leg=leg,tail=[Cube((-1.5,13,9.5),(3,8,3),'tinred')],tail_tip=[Cube((-2,7,9),(4,7,4),'tinred',{k:scallops for k in SIDES})]))
    b+=[Bone('key','body',(6,16.5,3),[Cube((5,16,2.5),(3,1,1),'brass'),Cube((7.5,14,.5),(1,5,2),'brass'),Cube((7.5,14,3.5),(1,5,2),'brass')]),
        # The gray part. It never was for this horse: two straps, and a dial with the odds.
        Bone('rocket','body',(0,21,8),[Cube((-5.6,12,6.5),(11,10,2),'steelbox',{k:rivets for k in SIDES}),Cube((-3,22,3.5),(6,6,11),'steelbox',{**{k:panel for k in SIDES},'south':fill('2B2D31')}),Cube((-3.5,21.6,5),(7,7,2),'grey'),Cube((-3.5,21.6,11),(7,7,2),'grey'),
            Cube((-2,23,2.6),(4,4,1),'steelbox',{'north':dial}),Cube((-1,28,6),(2,3,5),'grey'),Cube((-6,23.5,10),(3,1,4),'grey'),Cube((3,23.5,10),(3,1,4),'grey')]),
        *[Bone(n,'rocket',(0,29,9),[Cube((-1,31-.02*i,7),(2,2,2),m)]) for i,(n,m) in enumerate((('lamp_off','dark'),('lamp','white'),('lamp_hot','fire')))],
        Bone('flame','rocket',(0,25,14.5),[Cube((-2,23,14.5),(4,4,5),'fire'),Cube((-1,24,19),(2,2,5),'fire')])]
    return whole(b)

def cmoves(bones):
    M=Moves(MOODS); A=M.add
    lamp=lambda n,*more:[(n,0),*more]
    def mood(eye=('eyes',),lamps=(('lamp_off',0),)):   # eyes and lamp are two things at once
        return eye,lamps
    def add(name,length,loop,keys,eye=(('eyes',0),),lamps=(('lamp_off',0),)):
        A(name,length,loop,keys,[(f,t) for f,t in eye])
        tr=M.out[name][2]; keep={k:tr[k] for k in('eyes','eyes_shut')}; tr.update(M.mood(length,list(lamps))); tr.update(keep)
    key=lambda a:{'key':((round(a,1),0,0),)}; fl=lambda k:{'flame':(None,None,(k,k,k*1.2) if k else OFF)}
    R=lambda x=0,y=0,z=0,sc=ON:{'rocket':((x,0,0),(0,y,z),sc)}
    ck=lambda t,n:math.floor(t*n)/n   # goes by teeth, not smoothly
    def tick(ks,e=.03): return ks
    def calm(t): return up(B(),stand(),neck(3*(1 if ck(t,4)%.5<.25 else -1)),ears(),tail(0,8*(1 if ck(t,8)%.25<.125 else -1)),key(-360*t),fl(0),R())
    ks=[]
    for i in range(9):
        t=i*.25; ks.append((round(t,2),calm(i/8)))
        if i<8: ks.append((round(t+.2,2),calm(i/8)))
    add('idle',2,'loop',ks,(('eyes',0),('eyes_shut',1.2),('eyes',1.35)))
    # A rocking horse that got loose: both fore legs, then both hind legs, stiff.
    PAIRS={'front_left':.5,'front_right':.5,'back_left':0,'back_right':0}
    def rock(t,far=0): return up(B((9+3*far)*cs(t-.12),1.4+1.4*cs(2*(t-.12))),*[leg(n,(30+10*far)*cs(t-p),34*max(0,-sn(t-p)),-12*cs(t-p)) for n,p in PAIRS.items()],neck(-8-10*far-8*cs(t-.12)),ears(-14*far),tail(24+18*far+8*cs(t)),R(3*sn(2*t)))
    add('gallop',.5,'loop',[(round(.05*i,2),up(rock(i/10),key(-36*i),fl(0))) for i in range(11)])
    # The white lamp, and it sits back on its hocks while it runs. 1 s: that is all the warning there is.
    n=20
    add('rocket',1,'hold',[(round(.05*i,2),(lambda k,s:up(rock(i/10,-.3*k),key(-36*i-k*k*500),fl(.35*max(0,k-.5)*(1+s*.4)),R(-7*k+2*s*k,.5*k,-1.5*k,(1+.06*k*(s>0),)*3),neck(-8+16*k),ears(-30*k)))(min(1,i/14),(-1)**i)) for i in range(n+1)],
        lamps=[(('lamp' if j%2==0 else 'lamp_off'),round(.1*j,2)) for j in range(8)]+[('lamp',.8)])
    add('boost',.4,'loop',[(round(.05*i,2),up(rock(i/8,1),key(-90*i),fl(1.1+.25*(-1)**i),R(1.5*(-1)**i,.5,-1.5))) for i in range(9)],lamps=(('lamp',0),))
    # Made to fire on a bend: it glows, and the horse goes where the rocket wants.
    add('overheat',.5,'loop',[(round(.05*i,2),up(rock(i/10,.3),B(6*cs(i/10),2,10*sn(i/10)),key(-72*i),fl(.5+.4*(-1)**i),R(6*sn(i/5),.6+.6*(-1)**i,-1,(1.06+.05*(-1)**i,)*3),neck(6,-10,18*sn(i/10)),ears(30,-30))) for i in range(11)],lamps=(('lamp_hot',0),))
    add('jump',.9,'hold',[(0,up(rock(0),key(0),fl(0))),(.15,up(B(14),*[leg(n,50 if 'f' in n else -24,60 if 'f' in n else 0) for n in LEGS],neck(-10),ears(),tail(10),key(-90),fl(0),R()),Q),(.5,up(B(0,2),*[leg(n,52 if 'f' in n else -34,50) for n in LEGS],neck(-20),ears(),tail(40),key(-200),fl(0),R()),S),(.75,up(B(-12,1),*[leg(n,34 if 'f' in n else 10,0 if 'f' in n else 60) for n in LEGS],neck(4),ears(),tail(44),key(-300),fl(0),R(8,1)),S),(.9,up(B(-6),*[leg(n,20 if 'f' in n else 24,0 if 'f' in n else 40) for n in LEGS],neck(4),ears(),tail(30),key(-360),fl(0),R()),IN)])
    # After the third heat. The straps go, it hops off to the left, and the horse finds out that it is light.
    off=lambda t,p,r,sc=ON:{'rocket':(r,p,sc)}
    c=up(calm(0)); c.pop('rocket')
    add('rocket_off',1.6,'hold',[(0,up(c,off(0,Z,Z))),*[(round(.05*i,2),up(c,B(0,0,2*(-1)**i),off(0,(0,.4,0),(4*(-1)**i,0,4*(-1)**i)))) for i in range(1,9)],(.5,up(c,B(-6),neck(10),off(0,(4,9,3),(-20,0,-30)),tail(40)),OUT),(.75,up(c,B(4,1),neck(-6),off(0,(14,2,6),(-40,30,-90))),IN),(1,up(c,off(0,(20,-12,8),(-40,40,-170))),IN),(1.15,up(c,neck(0,0,-20),off(0,(21,-9,8),(-40,40,-185)))),(1.25,up(c,neck(0,0,-24),off(0,(22,-12,8),(-40,40,-180))),IN),(1.6,up(c,neck(0,0,-24),off(0,(22,-12,8),(-40,40,-180),OFF)),IN)],lamps=(('lamp_hot',0),('lamp_off',.9)))
    gone=off(0,Z,Z,OFF)
    def prance(t): return up(B(5*cs(t),2+2*cs(2*t)),*[leg(n,(26 if 'f' in n else 14)*cs(t-(0 if 'left' in n else .5))+10,60*max(0,-sn(t-(0 if 'left' in n else .5)))) for n in LEGS],neck(8+4*cs(2*t),-4,10*sn(t)),ears(6),tail(20,24*sn(t)),key(-360*t),fl(0),gone)
    add('happy',1,'loop',[(round(.05*i,2),prance(i/20)) for i in range(21)],(('eyes_shut',0),))
    return plant(bones,M.out,leave=('jump',),skip=('rocket','flame','lamp','lamp_hot','lamp_off'))
if __name__=='__main__':
    b=clockwork(); deliver_big('clockwork_horse',b,cmoves(b),[2.5,2.8,1],(128,128),(h('FFFDF2'),MAT['fire'][0],MAT['fire'][1],MAT['fire'][3]))
