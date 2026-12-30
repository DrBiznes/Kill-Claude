"""The Mail Hook, The Heist's boss (docs/layers/frontier/README.md 5e): the arm on the mail van that used to snatch bags from posts. 3 x 4.6, and it reaches 5 blocks.

    python3 art/scripts/mail_hook.py      needs Pillow

`turn` is the turntable under its mast: every pose here points ahead (-z) or out over its own left side. `held` is an empty bone where whatever it caught hangs, `sack` the mail sack.
Bolted on: box_1 the claw (`finger_1` to `finger_3`), box_2 its motor on the shoulder, box_3 the cable along the boom.
"""
from express import *
tones('canvas','F3EAD2','FFFBEC','CFC2A0','FBF4E0','BFB28E')   # the mail sack's own cloth (mail_sack.py)
tones('navy','2F4668','4C688F','1E2F49','3C567C','1E2F49')
FONT={'M':['#...#','##.##','#.#.#','#...#','#...#'],'A':['.#.','#.#','###','#.#','#.#'],'I':['#','#','#','#','#'],'L':['#..','#..','#..','#..','###']}
PY,PZ=60,24; L1,L2=46,38   # shoulder, and how long its two bones are
def envelope(im):
    pl('crimson')['north'](im); W,H=im.size; a,b=W//2-8,H//2-5; D=ImageDraw.Draw(im); D.rectangle((a,b,a+15,b+10),fill=PALE,outline=MAT['gilt'][0]); D.line((a+1,b+1,a+7,b+6),fill=MAT['gilt'][2]); D.line((a+14,b+1,a+8,b+6),fill=MAT['gilt'][2])
def sackface(im):
    grain('canvas',3,nails=False)['north'](im); W,H=im.size
    if W>=15 and H>=7:
        x=(W-15)//2; y=(H-5)//2
        for ch in 'MAIL':
            for j,r in enumerate(FONT[ch]):
                for i,c in enumerate(r):
                    if c=='#': im.putpixel((x+i,y+j),h('D8402F'))
            x+=len(FONT[ch][0])+1
def letters(im):
    W,H=im.size; im.paste(MAT['coal'][2],(0,0,W,H))
    for i in range(W*H//22): x,y=noise(i,3,1)*W//97,noise(4,i,2)*H//97; im.paste((PALE,h('E9D9B4'),h('D9E4EA'))[i%3],(x,y,x+6,y+4)); im.putpixel((min(W-1,x+4),min(H-1,y+1)),MAT['crimson'][0])
def hook():
    c='crimson'; L=lined(c); s2=(-1,1); jy=PY; jz=PZ
    out=[Bone('root',None,Z),
     Bone('body','root',(0,4,0),[Cube((-25,0,-15),(50,4,48),'smoke',pl('smoke')),Cube((-22,4,-13),(44,40,24),c,{**L,'east':envelope,'west':envelope,'up':letters}),Cube((-24,3.6,-14.6),(48,4,27),'gilt',pl('gilt')),Cube((-23,41,-14),(46,4,26),'gilt',{**pl('gilt'),'up':letters})]),
     # The lid of the box: round, on hinges at the back.
     Bone('lid','body',(0,45,12),[Cube((-23,45,-14),(46,4,26),c,L),Cube((-22,49,-11),(44,3,20),c,pl(c)),Cube((-20,52,-7),(40,2,12),c,pl(c)),Cube((-7,45.4,-15.4),(14,3,2),'gilt',pl('gilt'))]),
     Bone('mail','body',(0,44,0),[Cube((x,40+i%3,z),(9,8,1),'page') for i,(x,z) in enumerate(((-17,-8),(-6,-4),(5,-9),(9,3),(-13,4)))]),
     *[Bone(n,'body',(0,25,-13),[Cube((-FW/2,5.4,round(-13.3-.05*i,2)),(FW,FH,0),c,{'north':visage(k)},['north'])]) for i,(n,k) in enumerate(MOODS.items())],
     # The flag at its side goes up when it means it.
     Bone('flag','body',(-24,20,-4),[Cube((-25.6,18,-6),(3,4,4),'gilt'),Cube((-25,20,-5),(2,22,2),'gilt'),Cube((-25,34,-15),(1,8,10),'navy',{k:(lambda im:(pl('navy')['north'](im),im.paste(PALE,(3,3,7,5)))) for k in ALL})]),
     Bone('turn','body',(0,4,jz),[*vtube(14,4,4,'gilt',jz),Cube((-3.5,8,jz-3.5),(7,44,7),'smoke',pl('smoke')),*vtube(12,48,4,'gilt',jz),*[Cube((X(s,3.5,3),50,jz-5),(3,15,10),'smoke',pl('smoke')) for s in s2]]),
     Bone('arm','turn',(0,jy,jz),[Cube((-3.4,jy-4,jz-L1),(7,8,L1+4),'navy',{**grain('navy',4)}),Cube((-5,jy-5.5,jz-5),(10,11,11),'gilt',pl('gilt')),Cube((-6,jy-7,jz+6),(12,14,8),'smoke',pl('smoke')),*[Cube((X(s,3.2,2),jy-5,jz-L1-5),(2,10,14),'gilt',pl('gilt')) for s in s2]]),
     Bone('fore','arm',(0,jy,jz-L1),[Cube((-2.6,jy-3,jz-L1-L2),(5,6,L2+3),'navy',{**grain('navy',4)}),*[Cube((X(s,2.4,1),jy-4,jz-L1-L2-3),(1,8,9),'gilt',pl('gilt')) for s in s2]])]
    wy,wz=jy,jz-L1-L2
    out+=[Bone('wrist','fore',(0,wy,wz),[Cube((-2,wy-4,wz-2),(4,6,4),'gilt',pl('gilt')),
      # What it always had: one brass hook, and very polite about it.
      Cube((-1.5,wy-13,wz-1.5),(3,10,3),'gilt',pl('gilt')),Cube((-1.5,wy-15,wz-6),(3,3,7),'gilt',pl('gilt')),Cube((-1.5,wy-13,wz-7),(3,5,2),'gilt',pl('gilt'))]),
     Bone('held','wrist',(0,wy-20,wz),[]),
     Bone('sack','wrist',(0,wy-15,wz),[Cube((-2,wy-21,wz-2),(4,7,4),'canvas'),Cube((-3,wy-22,wz-3),(6,2,6),'coal'),Cube((-7,wy-38,wz-6),(14,17,12),'canvas',{k:sackface for k in ALL}),Cube((-8.5,wy-36,wz-7.5),(17,11,15),'canvas',{k:sackface for k in ALL})]),
     Bone('box_1','wrist',(0,wy-6,wz),[Cube((-7,wy-10,wz-7),(14,7,14),'plate',{**PANEL,**{k:(lambda im:lamp(im,8,3)) for k in SIDES}}),Cube((-4.5,wy-3.4,wz-4.5),(9,3,9),'steel',STEEL)])]
    for i,(x,z,tx,tz) in enumerate(((0,-6,0,-1),(-6,3,-1,.5),(6,3,1,.5)),1):
        ax=abs(tx)>0; q=lambda k,w=4:(tx*k-w/2+x,wz+tz*k*0+z-w/2)
        a,b=q(3); a2,b2=q(7); a3,b3=q(5.4,3)
        if not ax: a,b,a2,b2,a3,b3=-2,wz-11,-2,wz-15,-1.5,wz-13
        out.append(Bone(f'finger_{i}','box_1',(x,wy-9,wz+z),[Cube((a,wy-13,b),(4,5,4),'steel',STEEL),Cube((a2-.5,wy-28,b2-.5),(5,17,5),'steel',STEEL),Cube((a3-.5,wy-35,b3-.5),(4,8,4),'plate',{k:fill(COLD) for k in ALL})]))   # long fingers with lit tips: seen from across the car
    out+=[Bone('box_2','arm',(0,jy+6,jz),[Cube((-8,jy+5,jz-8),(16,11,18),'plate',{**PANEL,'north':lambda im:lamp(im,6,4),'south':lambda im:lamp(im,6,4)}),*[Cube((X(s,5,4),jy-6,jz-4),(4,12,9),'steel',STEEL) for s in s2]]),
     Bone('box_3','arm',(0,jy+5,jz-20),[Cube((-1.5,jy+4,jz-L1+4),(3,3,36),'coal'),*[Cube((-5,jy-5.4,z),(10,11,4),'steel',STEEL) for z in(jz-L1+12,jz-L1+28)]])]
    return out
def turn(a=0): return {'turn':((0,a,0),)}
def reach(a,b,sway=0,tip=0):
    """a: how far the boom points up, b: the second bone too, from level. The claw always hangs straight down, tip apart."""
    return {'arm':((a,0,0),),'fore':((b-a,0,0),),'wrist':((-b+tip,0,sway),)}
def claw(o=0): return {'finger_1':((o,0,0),),'finger_2':((0,0,-o),),'finger_3':((0,0,o),)}
def flag(u=0): return {'flag':((-90+90*u,0,0),)}
def lid(a=0,m=0): return {'lid':((a,0,0),),'mail':(Z,(0,m-6,0))}
def sack(on=False,s=1): return {'sack':(Z,Z,(s,)*3 if on else OFF)}
def off(a=0,b=0,c=0): return {'box_1':((a,0,a*.4),(0,-abs(a)*.1,0)),'box_2':((0,0,b),(0,abs(b)*.1,0)),'box_3':((c*.2,0,c),(0,abs(c)*.08,0))}
OUT_=90   # over its own left side
REST=up(body(),turn(),reach(48,-28),claw(),flag(),lid(),sack(),off())
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    def calm(t): return up(body(.7*sn(t),0,.6*sn(t+.25),(0,.4*sn(2*t),0)),turn(16*sn(t)),reach(48+2*sn(2*t),-28+3*sn(2*t+.1),5*sn(t+.2)),claw(6+5*sn(2*t)),lid(1+sn(2*t)))
    A('idle',2.4,'loop',[(round(.1*i,2),calm(i/24)) for i in range(25)],[('face',0),('face_squint',1.7),('face',1.85)])
    # Up goes the flag, and up goes the claw, wide open. It is over whoever is nearest: turn the model, not the arm.
    aim=lambda k=1,s=0:up(body(6*k,0,.5*s),reach(48+22*k,-28+52*k,3*s,8*k),claw(6+34*k+4*s),flag(k),lid(4*k))
    A('telegraph_grab',1,'hold',[(0,calm(0)),(.25,aim(.8),OUT),*[(round(.35+.1*n,2),aim(.9+.02*n,(-1)**n),S) for n in range(6)],(1,aim(1.05))],[('face',0),('face_mad',.2)])
    low=up(body(-5,0,0,(0,-1,-2)),reach(-4,-26),flag(1))
    A('attack_grab',.4,'once',[(0,aim(1.05)),(.1,up(low,claw(34)),IN),(.15,up(low,claw(-6)),Q),(.25,up(low,claw(-4))),(.4,up(calm(0),claw(-4),flag(.6)),S)],[('face_shout',0),('face_mad',.2)])
    # It missed: the claw is empty and it looks into it.
    # It has you: out over the side. `hold` goes on for as long as code wants, then `throw` puts you back.
    side=lambda t,k=1:up(body(1.5*sn(t),0,7+1.5*sn(t)),turn(OUT_),reach(24+3*sn(t),2+4*sn(t+.1),9*sn(t+.2)),claw(-4),flag(1),lid(2+2*sn(2*t)))
    A('carry',.6,'once',[(0,up(low,claw(-4))),(.2,up(body(5),turn(14),reach(56,20),claw(-4),flag(1)),OUT),(.6,side(0),S)],[('face_mad',0),('face_glad',.4)])
    A('hold',1.6,'loop',[(round(.1*i,2),side(i/16)) for i in range(17)],[('face_glad',0)])
    A('throw',.7,'once',[(0,side(0)),(.2,up(body(3,0,9),turn(OUT_+16),reach(34,14,-14),claw(-4),flag(1)),S),(.4,up(body(-3),turn(0),reach(20,-6,20),claw(40),flag(.4)),IN),(.7,calm(0),S)],[('face_mad',0),('face',.45)])
    full=lambda:sack(True)
    # A sack from a post, and it can only hold one thing.
    def daze(t): return up(body(-2+1.5*sn(t),0,5+2.5*sn(t)),turn(78+5*sn(t)),reach(6+3*sn(t),-8+3*sn(t+.1),12*sn(t+.2)),claw(17),flag(.4+.1*sn(2*t)),lid(44+4*sn(2*t),8+1.5*sn(2*t)),full())
    A('yanked',.7,'hold',[(0,up(low,claw(-4),sack(True,.6))),(.1,up(low,body(3,0,0),reach(20,0),claw(17),full()),OUT),(.3,up(body(7),turn(30),reach(62,40,-20),claw(17),flag(1),lid(20),full()),OUT),(.5,up(body(-5,0,8,(0,-1.5,0),(1.05,.93,1.05)),turn(78),reach(0,-16,16),claw(17),flag(.2),lid(48,12),full()),IN),(.7,daze(0),S)],[('face_glad',0),('face_wide',.2),('face_dizzy',.5)])
    A('stunned',2,'loop',[(round(.1*i,2),daze(i/20)) for i in range(21)],[('face_dizzy',0)])
    A('recover',.8,'once',[(0,daze(0)),(.25,up(body(4),turn(80),reach(50,40,-20),claw(17),lid(36),full()),S),(.4,up(body(-3,0,5),turn(OUT_+20),reach(30,20,40),claw(40),lid(-2),sack(True,.8)),IN),(.5,up(body(-2,0,3),turn(OUT_+10),reach(30,10,-10),claw(20),lid(0),sack())),(.8,calm(0),S)],[('face_squint',0),('face_mad',.35),('face',.7)])
    strain=lambda s:up(body(2,0,1.4*s),turn(3*s),reach(48,-20,4*s),claw(20+8*s),off(4*s,2*s,5*s),flag(.5+.1*s),lid(3+3*s))
    A('strain',1,'loop',[(round(.05*i,2),strain((-1)**i)) for i in range(21)],[('face_squint',0)])
    A('break',1.5,'once',[(0,daze(0)),*[(round(.05*n,2),up(daze(n/40),off((-1)**n*n*.9,(-1)**n*n*.7,(-1)**n*n*1.4))) for n in range(1,17)],(.95,up(body(5,0,0,(0,4,0),(.96,1.06,.96)),turn(20),reach(70,60),claw(50),off(80,70,110),lid(46,14),flag(1)),OUT),(1.1,up(body(-3,0,0,Z,(1.04,.94,1.04)),turn(0),reach(40,-30),lid(-2),flag(0),off()),IN),(1.25,up(body(2),reach(50,-26,6),lid(8)),S),(1.5,calm(0),S)],[('face_dizzy',0),('face_wide',.85),('face_mad',1.2)])
    # The old hook is still there. It takes a sack off nobody, and hands it over.
    def wave(t): return up(body(2*cs(2*t),0,5*sn(t),(0,1.6*abs(sn(t)),0)),turn(20*sn(t)),reach(64+6*sn(2*t),40+16*sn(2*t+.2),16*sn(2*t)),flag(.5+.5*sn(2*t)),lid(14+14*sn(2*t),2))
    give=lambda k=0,s=1:up(body(-4-k,0,0),turn(0),reach(8-k,-14-k,4*k),flag(1),lid(6),sack(True,s))
    A('freed',4.4,'once',[(0,calm(0)),(.4,up(body(3),turn(0),reach(56,-34,16)),S),(.6,up(body(3),reach(56,-34,-16)),S),(.8,up(body(3),reach(56,-34,12)),S),(1,up(body(3),reach(56,-34)),S),(1.4,up(body(-3,0,6),turn(OUT_),reach(20,-20)),S),(1.45,up(body(-3,0,6),turn(OUT_),reach(20,-20),sack(True,.5))),(1.55,up(body(-3,0,6),turn(OUT_),reach(20,-20),sack(True))),(2,up(body(3),turn(30),reach(50,10,-14),sack(True)),S),(2.4,give(),S),(2.6,give(3),S),(2.8,give(),S),(3.2,give(1)),(3.3,give(0,.01),IN),(3.35,up(give(),sack())),(3.7,wave(0),S),(4.4,wave(0))],[('face',0),('face_squint',.35),('face_wide',.9),('face_glad',1.6)])
    M.out['freed'][2]['turn']['rotation'][-1]=(4.4,Z)
    A('happy',2,'loop',[(round(.05*i,2),wave(i/40)) for i in range(41)],[('face_glad',0)])
    R=lambda s=ON,y=0:{'root':(Z,(0,y,0),s)}
    fold=up(turn(180),reach(24,-74),claw(-6),lid(0))
    A('spawn',1.6,'once',[(0,up(fold,R((.01,)*3))),(.25,up(fold,body(0,0,0,Z,(.95,1.08,.95)),R()),OUT),(.4,up(fold,body(0,0,0,Z,(1.04,.95,1.04)),R()),S),(.7,up(turn(180),reach(74,60),claw(20),flag(.6),lid(8),R()),OUT),(1.05,up(turn(10),reach(60,10,-20),claw(40),flag(1),R()),S),(1.2,up(turn(-6),reach(50,-30,10),claw(-6),flag(1),R()),IN),(1.6,up(calm(0),R()),S)],[('face_squint',0),('face_wide',.45),('face_mad',1.0),('face',1.5)])
    M.out['hurt']=HURT
    A('death',.6,'hold',[(0,root()),(.1,root(sc=(1.08,)*3),Q),(.6,root(sc=OFF),IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': b=whole(hook()); deliver_shared('mail_hook',b,plant(b,moves(),skip=('box_1','box_2','box_3','sack','finger_1','finger_2','finger_3')),[10,7,5],(512,256))
