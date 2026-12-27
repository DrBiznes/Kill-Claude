"""Brain Freeze, High Noon's boss (docs/BOSSES.md 36 and 37). The block of ice round it is drawn by code.

    python3 art/scripts/brain_freeze.py      needs Pillow
"""
from boss_kit import *

tones('top','D9713F','F09F70','B0542A','E2814F','B0542A')
tones('milk','F2E8D5','FDF8EC','D3C4A6','F7EEDC','D3C4A6')
tones('sage','8FB08A','B2CDAC','6C8E69','9DBD98','6C8E69')
tones('birch','E0C795','F3E2BA','BCA06C','EAD5A6','BCA06C')
tones('mitt','D9713F','EE9A6B','A44E27','E2814F','A44E27')

SHIVER=["..................","..................","....##......##....","....##......##....","....##......##....","....##......##....","..................",".cc............cc.",".cc..##..##..#.cc.","....#..##..##.....","..................",".................."]
OOH=["...#..........#...","....##......##....","....##......##....","....##......##....","....##......##....","..................",".......####.......",".cc...#rrrr#...cc.",".cc...#rrrr#...cc.","......#rrrr#......",".......####.......",".................."]
MOODS={**ROSY,'face':SHIVER,'face_blow':OOH}

BANDS=((38,'top'),(20,'milk'),(-99,'sage'))
def lolly(o,sz):
    """Three bands with a wave between them, whichever box a pixel is on. Smooth, with one light edge: it is ice."""
    def f(side):
        def g(im):
            W,H=im.size
            for x in range(W):
                out=abs(o[0]+x+.5) if side in('north','south') else 17
                for y in range(H):
                    high=o[1]+sz[1]-y-.5 if side not in('up','down') else o[1]+sz[1] if side=='up' else o[1]
                    at=high+1.9*math.cos(out*.62); m=MAT[next(n for k,n in BANDS if at>k)]
                    c=m[0]
                    if any(0<at-k<=1 for k,_ in BANDS): c=m[2]
                    elif noise(x//2,(y+int(o[1]))//3,5)<9: c=m[3]
                    if side in('north','south') and 12<=out<13 and high>18: c=m[2]
                    if side in('north','south') and 13<=out<14 and high>18: c=m[1]
                    if x==0 and side in('north','south','east','west'): c=m[1]
                    im.putpixel((x,y),c)
        return g
    return {s:f(s) for s in ALL}
def bitten(im):
    W,H=im.size; im.paste(MAT['milk'][1],(0,0,W,H))
    for x in range(W):
        for y in range(H):
            if noise(x//2,y//2,9)<12: im.putpixel((x,y),MAT['milk'][0])

def freeze():
    P=PLATE
    def ice(o,sz,cut=()): return Cube(o,sz,'milk',{**lolly(o,sz),**{k:bitten for k in cut}})
    body=[ice((-15,11,-6),(30,3,12)),ice((-17,14,-7),(34,20,14)),ice((-17,34,-7),(31,3,14),('up','east','west')),ice((-17,37,-7),(28,4,14),('east','west','up')),ice((-16,41,-6.9),(29,4,13),('east','west')),ice((-13,45,-6.8),(26,4,13)),ice((-8,49,-6.7),(16,3,13))]
    # One side of the bite only; the other end of those boxes keeps its colour.
    for c in body[2:5]: c.paint['west']=lolly(c.o,c.sz)['west']
    def limb(n,s):
        X=lambda a,w: a if s>0 else -a-w
        return Bone(n,'body',(17*s,31,0),[Cube((X(16,5),21,-2.5),(5,12,5),'milk',grain('milk',2,nails=False)),Cube((X(15,7),15,-3.5),(7,7,7),'mitt',grain('mitt',3,nails=False)),Cube((X(13.5,3),17,-4),(3,4,3),'mitt')])
    rim=[Cube((9.5,14,-9),(18,2,14),'birch',grain('birch',2,nails=False)),Cube((9.5,16,-9),(18,2,1),'birch'),Cube((9.5,16,4),(18,2,1),'birch'),Cube((9.5,16,-8),(1,2,12),'birch'),Cube((26.5,16,-8),(1,2,12),'birch')]
    small=[c for x,m in((13,'top'),(18,'sage'),(23,'top')) for c in(Cube((x-1.5,19,-3.5),(4,7,3),m),Cube((x,16,-2.5),(1,3,1),'birch'))]
    drop=lambda x,y,z,k:[Cube((x,y-k,z),(2,k,2),'sage'),Cube((x+.5,y-k-1,z+.5),(1,1,1),'sage')]
    unit=[Cube((-19,46,-10),(38,11,20),'plate',PANEL),*[Cube((x,57,-9),(2,4,18),'steel') for x in range(-17,17,5)],*[Cube((x,48,-8),(2,7,16),'steel') for x in(-21,19)],*[Cube((x,44.5,-10.5),(4,13,21),'steel') for x in(-19.5,15.5)],
        *octagon(-13,45.5,-12,12,12,2,2,'steel'),Cube((-11,47.5,-10.2),(8,8,0),'ink',{'north':fill('17181C')},['north']),Cube((3,48,-11),(12,7,1),'plate',{'north':lambda im:lamp(im,8,3)})]
    return [Bone('root',None,Z),
     Bone('stick','root',Z,[Cube((-4,0,-2.5),(8,14,5),'birch',grain('birch',4,nails=False))]),
     Bone('body','root',(0,14,0),body),
     *faces('body',(0,29,-7),(-9,22.4,-7.4),MOODS),
     limb('arm_left',-1),limb('arm_right',1),
     Bone('tray','arm_right',(18.5,16,0),rim),Bone('treats','tray',(18.5,16,-2),small),
     Bone('drips','body',(0,14,0),drop(-13,11,-7,3)+drop(-6,11,-6.5,5)+drop(3,11,-7,2)+drop(10,11,-6.5,4)+drop(-9,11,4,4)+drop(6,11,4,3)+drop(-17.6,17,-2,4)+drop(16,18,1,5)),
     Bone('box_1','body',(0,30,7),[Cube((-10,16,7),(20,20,3),'plate',PANEL),Cube((-4,21,10),(8,11,1),'plate',{**P,'south':order}),Cube((-18,16.4,-8),(36,3,1),'steel'),*[Cube((x,16.4,-7),(1,3,14),'steel') for x in(-18,17)],Cube((-18,16.4,7),(36,3,1),'steel')]),
     Bone('box_2','stick',(0,6,0),[Cube((-7,4,-5),(14,5,10),'plate',P),Cube((-9,5,-2),(2,3,4),'steel'),Cube((7,5,-2),(2,3,4),'steel')]),
     Bone('box_3','body',(0,50,0),unit),
     Bone('fan','box_3',(-7,51.5,-11),[Cube((-11,50.5,-11.2),(8,2,1),'plate'),Cube((-8,47.5,-11.1),(2,8,1),'plate'),Cube((-8,50.5,-11.8),(2,2,1),'steel')])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

def stand(ax=0,az=0,dy=0,bend=(0,0),sc=ON,yaw=0):
    """On its stick: leans about its foot, the body stays on the top end. bend: what the body leans more than the stick."""
    a,b=math.radians(ax),math.radians(az); k=14
    return {'stick':((ax,0,az),(0,dy,0)),'body':((ax+bend[0],yaw,az+bend[1]),(round(-k*math.cos(a)*math.sin(b),2),round(k*math.cos(a)*math.cos(b)-k+dy,2),round(k*math.sin(a),2)),sc)}
def left(f=0,out=8,yaw=0): return arm('left',f,out,yaw)
def tray(f=58,out=4,yaw=0,tip=0,sc=ON): return up(arm('right',f,out,yaw),{'tray':((-f+tip,0,0),None,sc)})
def fan(length,*keys): return {'fan':{'rotation':[(t,(0,0,a),*e) for t,a,*e in keys] if keys else [(0,Z),(length,(0,0,360*round(length*2)))]}}
SHOW={'treats':(None,None,ON)}; WET={'drips':(None,None,ON)}
def moves():
    M=Moves(tuple(MOODS),{'arm_left':((0,0,-8),),'arm_right':((58,0,4),),'tray':((-58,0,0),),'treats':(None,None,OFF),'drips':(None,None,OFF)}); A=M.add
    A('idle',2,'loop',[(0,stand())]+[(round(t,2),stand(0,z,0,(0,-z))) for t,z in((.9,0),(.95,1.5),(1,-1.5),(1.05,1.5),(1.1,-1.5),(1.15,1.5),(1.2,-1.5),(1.25,0))]+[(1.6,up(stand(2),left(4,12)),S),(2,stand(),S)],None,fan(2))
    A('move',.8,'loop',[(0,stand(-4,0,0,(-3,0),(1.05,.93,1.05))),(.15,up(stand(-6,3,9),left(-14,24),tray(66)),Q),(.3,up(stand(-2,2,4),left(-6,18),tray(50)),IN),(.4,stand(-4,0,0,(-3,0),(1.05,.93,1.05)),IN),(.55,up(stand(-6,-3,9),left(-14,24),tray(66)),Q),(.7,up(stand(-2,-2,4),left(-6,18),tray(50)),IN),(.8,stand(-4,0,0,(-3,0),(1.05,.93,1.05)),IN)],None,fan(.8,(0,0),(.8,720)))
    A('spawn',2,'once',[(0,up(stand(0,0,130),left(0,90),tray(150))),(.35,up(stand(0,0,0,(0,0),(.94,1.08,.94)),left(0,90),tray(150)),IN),(.45,up(stand(0,0,0,(0,0),(1.14,.82,1.14)),left(0,10),tray(30)),Q),(.7,up(stand(4,14,0,(0,4)),left(0,40),tray(80)),S),(1,up(stand(-3,-11,0,(0,-3)),left(0,50),tray(40)),S),(1.3,up(stand(2,7),left(0,24),tray(66)),S),(1.55,stand(0,-3),S),(1.75,stand(0,1),S),(2,stand(),S)],[('face_shout',0),('face_dizzy',.45),('face',1.45)],fan(2,(0,0),(.5,0),(2,1080)))
    full=up(stand(12,0,0,(6,0),(1.08,1.04,1.1)),left(-20,30),tray(40,10))
    A('telegraph_breath',1.1,'hold',[(0,{}),(.3,up(stand(-5),left(0,6)),S),(.8,full,OUT),(1.1,up(full,stand(14,0,0,(7,0),(1.1,1.04,1.13))))],[('face',0),('face_puff',.35)],fan(1.1,(0,0),(1.1,1080)))
    blow=up(stand(-16,0,0,(-10,0),(.96,1,.94)),left(-50,20),tray(20,16))
    A('attack_breath',.7,'once',[(0,up(full,stand(14,0,0,(7,0),(1.1,1.04,1.13)))),(.1,blow),(.2,up(blow,stand(-16,2,0,(-9,0),(.96,1,.94)))),(.3,up(blow,stand(-16,-2,0,(-10,0),(.96,1,.94)))),(.4,blow),(.7,{},S)],[('face_blow',0),('face',.6)],fan(.7,(0,0),(.7,1080)))
    high=up(stand(6,0,13,(4,0),(.96,1.05,.96)),left(120,30),tray(116,-26))
    A('telegraph_spikes',1.2,'hold',[(0,{}),(.2,up(stand(0,0,0,(-6,0),(1.08,.9,1.08)),left(-10,14)),S),(.7,high,OUT),(.95,up(high,stand(6,2,14,(4,0),(.96,1.05,.96))),S),(1.2,up(high,stand(8,0,15,(5,0),(.95,1.06,.95))),S)],[('face',0),('face_mad',.3)],fan(1.2,(0,0),(1.2,1080)))
    bent=up(stand(-10,0,0,(-16,0),(1.06,.93,1.06)),left(-40,20),tray(24,14))
    A('attack_spikes',1.5,'once',[(0,up(high,stand(8,0,15,(5,0),(.95,1.06,.95)))),(.05,up(bent,stand(-12,0,0,(-20,0),(1.12,.84,1.12)))),(.2,bent,Q)]+[(round(.4+.2*i,2),up(bent,stand(-10,(-1)**i*1.5,0,(-16,0),(1.06,.93,1.06)))) for i in range(4)]+[(1.2,bent,S),(1.5,{},S)],[('face_shout',0),('face_mad',.4),('face',1.3)],fan(1.5,(0,0),(1.5,1440)))
    point=up(stand(4,0,0,(3,0)),left(-10,20),tray(92,4,34,-20))
    A('telegraph_frost',1.5,'hold',[(0,{}),(.35,up(stand(0,6),tray(30,40)),S),(.7,point,OUT),(1.2,up(point,tray(92,4,34,-34)),S),(1.5,up(stand(9,0,0,(4,0)),left(-10,20),tray(124,-6,44,-50)),S)],[('face',0),('face_mad',.4)],fan(1.5,(0,0),(1.5,1440)))
    A('attack_frost',.6,'once',[(0,up(stand(9,0,0,(4,0)),left(-10,20),tray(124,-6,44,-50))),(.1,up(stand(-12,0,0,(-6,0)),left(-40,30),tray(70,0,-6,60))),(.25,up(stand(-9,0,0,(-5,0)),left(-30,24),tray(64,0,0,40)),S),(.6,{},S)],[('face_blow',0),('face',.5)],fan(.6,(0,0),(.6,720)))
    gone=up({'tray':((0,0,0),None,OFF)}); spread=lambda k,z=0:up(stand(5*k,z,0,(4*k,0),(1+.05*k,1+.05*k,1+.05*k)),left(0,60+34*k),arm('right',0,60+34*k),gone)
    A('telegraph_snap',3.2,'hold',[(0,{}),(.3,up(tray(0,30,0,0,OFF),left(0,30)),S),(.9,spread(.3),OUT)]+[(round(.9+.1*i,2),spread(.3+.7*i/23,(-1)**i*(.2+i*.09))) for i in range(1,23)]+[(3.2,spread(1))],[('face',0),('face_mad',.4),('face_puff',1.8)],fan(3.2,(0,0),(1,540),(2,2160),(3.2,5760)))
    clap=up(stand(-10,0,0,(-6,0),(.96,1.02,.96)),arm('left',84,0,-46),arm('right',84,0,-46),gone)
    A('attack_snap',1,'once',[(0,spread(1)),(.1,clap),(.2,up(clap,stand(-8,0,0,(-5,0),(1.04,.97,1.04)))),(.6,up(clap,stand(-6,0,0,(-3,0))),S),(.8,up(left(20,20),arm('right',40,20),gone),S),(.85,up(left(16,18),tray(44,16,0,0,(.5,.5,.5)))),(1,{},S)],[('face_shout',0),('face',.7)],fan(1,(0,0),(1,1080)))
    A('strain',1,'loop',shaking(0,1,(up(stand(0,2),left(20,30)),up(stand(0,-2),left(20,30))),.1),[('face_mad',0)],fan(1))
    flail=lambda s:up(stand(0,9*s,2),left(160,20+20*s),tray(140,20-20*s))
    A('yanked',.5,'loop',[(0,flail(1)),(.25,flail(-1),S),(.5,flail(1),S)],[('face_dizzy',0)],fan(.5))
    soft=lambda z,x,k=0:up(stand(-3,z*.45,0,(x,z*.75),(1.13+k,.84-k,1.13+k)),left(10,20+z*.3),tray(16,6,0,16),{'fan':(None,)})
    fall=lambda t:{'drips':(Z,(0,round(-6*t,2),0),(1,round(.3+.9*t,2),1))}
    M_=[(0,up(soft(13,-10),fall(0))),(.5,up(soft(15,-13,.02),fall(.6)),S),(.9,up(soft(14,-15,.03),fall(1.2)),S),(1,up(soft(13,-14,.02),fall(0))),(1.5,up(soft(11,-11),fall(.6)),S),(1.9,up(soft(12.5,-10),fall(1.2)),S),(2,up(soft(13,-10),fall(0)))]
    A('stunned',2,'loop',M_,[('face_dizzy',0)])
    A('break',1.5,'once',[(0,up(soft(13,-10),fall(0)))]+[(round(.05*i,2),up(soft(13-13*i/16+(-1)**i*i/4,-10+10*i/16),fall(i/16))) for i in range(1,17)]+[(.95,up(stand(0,0,0,(0,0),(1.2,.74,1.2)),left(30,10),tray(30)),S),(1,up(stand(0,0,4,(0,0),(.9,1.2,.9)),left(0,90),tray(110,30)),Q),(1.15,up(stand(0,0,12,(0,0),(.96,1.08,.96)),left(0,100),tray(120,30)),Q),(1.3,up(stand(0,0,0,(0,0),(1.1,.88,1.1)),left(0,16),tray(40)),IN),(1.5,{},S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.3),('face',1.45)])
    M.out['hurt']=HURT
    brr=lambda s:up(stand(0,3*s,0,(0,3*s),ON,14*s),left(30,30+10*s),tray(50,20-10*s))
    offer=lambda z=0,y=0:up(stand(-4,z,y,(-2,z*.6)),left(0,14+z),tray(70,14,30),SHOW)
    A('freed',3,'once',[(0,{}),(.3,stand(0,0,0,(-6,0),(1.06,.94,1.06)),S)]+[(round(.35+.05*i,2),brr((-1)**i)) for i in range(13)]+[(1.15,{},S),(1.4,up(stand(0,0,0,(0,0),(1.06,.92,1.06)),tray(30)),S),(1.6,up(stand(0,0,9),left(0,60),tray(90,10,30),SHOW),Q),(1.8,up(stand(0,0,0,(0,0),(1.08,.9,1.08)),left(0,20),tray(66,8,20),SHOW),IN),(2.2,offer(),S),(2.5,offer(0,3),S),(2.65,offer(),IN),(3,offer(),S)],[('face',0),('face_dizzy',.3),('face_glad',1.1)])
    A('happy',4,'loop',[(0,offer()),(1,offer(6),S),(2,offer(),S),(3,offer(-6),S),(4,offer(),S)],[('face_glad',0)])
    A('death',.6,'hold',[(0,{'root':(None,None,ON)}),(.1,{'root':(None,None,(1.08,)*3)},Q),(.6,{'root':(None,None,OFF)},IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': deliver('brain_freeze',freeze(),moves(),[6,5,2],(256,256))
