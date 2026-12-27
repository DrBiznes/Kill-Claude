"""The Skipper, The Toy Boat's boss (docs/BOSSES.md 28 and 29).

    python3 art/scripts/skipper.py      needs Pillow
"""
from boss_kit import *

tones('jacket','C65F33','E08855','943F1C','D26C3E','943F1C')
tones('wood','A9713F','C98F58','7C4E27','B57D49','7C4E27')
tones('birch','E6D3A8','F6E9C9','BFA878','EEDFB9','BFA878')
tones('brass','E2B040','FADB86','A97C20','EDC05A','A97C20')
tones('mitt','EFE3CE','FBF4E4','C9B997','F5ECDA','C9B997')

MOODS=ROSY
def skipper():
    P=PLATE
    def planks(im):
        W,H=im.size; grain('wood',5,nails=False)['north'](im)
        for x in range(0,W,6): [im.putpixel((x,y),MAT['wood'][2]) for y in range(H)]
    T={f:planks for f in SIDES}
    def front(im):   # an open collar
        W,H=im.size; grain('jacket',3,nails=False)['north'](im); m=W//2
        for y in range(H):
            k=max(0,4-y//2)
            if k: im.paste(MAT['cream'][0],(m-k,y,m+k,y+1)); im.putpixel((m-k-1,y),MAT['jacket'][2]); im.putpixel((m+k,y),MAT['jacket'][2])
    def top(w,y,k,paint=None): return tube(w,y,k,'jacket',paint,True)
    buttons=[Cube((x-1,y,z),(2,2,2),'brass') for x in(-5,5) for y,z in((17,-20.8),(22,-18.8),(27,-18.8),(32,-16.8))]
    def limb(n,s):
        X=lambda a,w: a if s>0 else -a-w
        return Bone(n,'body',(17*s,35,0),[Cube((X(15.5,7),26,-3.5),(7,11,7),'jacket',grain('jacket',2,nails=False)),Cube((X(15,8),24.5,-4),(8,2,8),'brass'),Cube((X(15.2,8),17.5,-4),(8,7,8),'mitt',grain('mitt',3,nails=False)),Cube((X(13.5,3),20,-4.6),(3,4,3),'mitt')])
    anchor=[Cube((-1.5,17,21.5),(3,19,3),'plate',P),Cube((-7,31,21.7),(14,3,3),'plate',P),Cube((-9,15,21.2),(18,4,4),'plate',P),*[Cube((x,16,20.9),(4,7,4),'plate',P) for x in(-12,8)],*[Cube((x,22,21.2),(3,2,3),'plate',P) for x in(-13,10)],
        Cube((-3,36,22),(6,2,2),'plate',P),Cube((-3,40,22),(6,2,2),'plate',P),Cube((-3,38,22),(2,2,2),'plate',P),Cube((1,38,22),(2,2,2),'plate',P)]
    return [Bone('root',None,Z),Bone('tilt','root',Z,[]),
     Bone('body','tilt',(0,12,0),tube(22,0,2,'wood',None,False,True)+tube(34,2,3,'wood',T,False,True)+tube(41,5,4,'wood',T,False,True)+tube(44,9,6,'wood',T,True,True)+top(40,15,5)+top(36,20,8)+top(32,28,7,{'north':front})+top(26,35,4)+tube(20,39,3,'cream',None,True)+buttons),
     Bone('head','body',(0,42,0),drum(32,43,12,'cream',lambda o,sz:grain('cream',4,nails=False))+[Cube((-9,40,-18.4),(18,4,4),'cane',grain('cane',3,nails=False)),Cube((-6,37.5,-18),(12,3,3),'cane',grain('cane',5,nails=False)),Cube((-3,35.8,-17.6),(6,2,2),'cane')]),
     *faces('head',(0,50,-16),(-9,43.6,-16.4),MOODS),
     Bone('cap','head',(0,55,0),tube(28,54.5,2,'jacket',None,False,True)+tube(31,56.5,3,'cream',None,True,True)+[Cube((-7,54,-18),(14,1,5),'wood',grain('wood',2,nails=False)),Cube((-2,55,-15.4),(4,3,2),'brass')]),
     limb('arm_left',-1),limb('arm_right',1),
     Bone('anchor','body',(0,28,18),anchor),
     Bone('box_1','head',(0,56,0),[Cube((-17,55.2,-17),(34,8,34),'plate',{**PANEL,'north':lambda im:lamp(im,12,3)}),*[Cube((x,54.4,z),(4,10,4),'steel') for x in(-18,14) for z in(-18,14)],Cube((-6,63.2,-6),(12,2,12),'steel')]),
     Bone('box_2','body',(0,28,14),[Cube((-10,15,18.3),(20,24,2),'plate',PANEL),Cube((3.5,23.5,20),(6,8,1),'plate',{**P,'south':order}),Cube((-13,33,-1),(26,3,20),'steel'),Cube((-2,33,20.2),(4,4,2),'steel'),*[Cube((x,37,-1),(3,3,20),'steel') for x in(-9,6)]]),
     Bone('box_3','body',(0,8,0),tube(48,8,6,'plate',P,True,True)+[Cube((x,7.4,-3.5),(2,7,7),'steel') for x in(-25,23)]+[Cube((-3.5,7.4,z),(7,7,2),'steel') for z in(-25,23)])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

EDGE=((22,0),(34,2),(41,5),(48,8),(48,14),(40,20),(36,28),(33,35),(40,55),(42,64))
def tilt(ax=0,az=0,dy=0,sc=ON):
    """Leans on what is round about it, and always on the floor: lifted by as much as its edge would go in."""
    a=math.radians(math.hypot(ax,az)); lift=max(0,-min(y*math.cos(a)-w*.54*math.sin(a) for w,y in EDGE)) if a else 0
    return {'tilt':((ax,0,az),(round(-math.radians(az)*8,2),round(lift+dy,2),round(math.radians(ax)*8,2)),sc)}
def head(rot=Z,pos=Z): return {'head':(rot,pos)}
def cap(rot=Z,pos=Z): return {'cap':(rot,pos)}
def moves():
    M=Moves(tuple(MOODS),{'arm_left':((0,0,-14),),'arm_right':((0,0,14),)}); A=M.add; E='easeInOutSine'
    A('idle',2,'loop',[(0,up(tilt(0,-4),head((0,0,3)),arms(0,14))),(.5,up(tilt(-2,0),head((0,0,0)),arms(4,18)),S),(1,up(tilt(0,4),head((0,0,-3)),arms(0,14)),S),(1.5,up(tilt(2,0),head((0,0,0)),arms(4,18)),S),(2,up(tilt(0,-4),head((0,0,3)),arms(0,14)),S)])
    r=lambda z,x=-12:up(tilt(x,z),head((8,0,-z*.7)),arm('left',-20-z,20),arm('right',-20+z,20))
    A('move',1,'loop',[(0,r(0)),(.25,r(9,-15),S),(.5,r(0),S),(.75,r(-9,-15),S),(1,r(0),S)])
    A('spawn',2,'once',[(0,up(tilt(0,82),arm('left',0,2),arm('right',0,30))),(.3,up(tilt(0,78),arm('left',0,2),arm('right',0,60)),S),(.4,up(tilt(0,82),arm('left',0,2),arm('right',0,30)),S),(.75,up(tilt(0,-38),head((0,0,14)),arm('left',0,80),arm('right',0,10)),S),(1.1,up(tilt(0,24),head((0,0,-10)),arm('left',0,10),arm('right',0,60)),S),(1.4,up(tilt(0,-13),head((0,0,6)),arms(0,30)),S),(1.7,up(tilt(0,6),head((0,0,-3)),arms(0,16)),S),(2,arms(0,14),S)],[('face_dizzy',0),('face_shout',.45),('face',1.35)])
    back=up(tilt(38,0),head((-22,0,0)),arms(60,30))
    A('telegraph_rock',.9,'hold',[(0,{}),(.2,up(tilt(-10,0),arms(-20,14)),S),(.7,back,OUT),(.9,up(back,tilt(41,0)))],[('face',0),('face_mad',.2)])
    down=up(tilt(-78,0),head((14,0,0)),arms(120,18)); over=up(tilt(78,0),head((-14,0,0)),arms(150,24))
    jolt=lambda p,x:up(p,tilt(x,0))
    rock=[(0,up(back,tilt(41,0))),(.1,down),(.2,jolt(down,-71),Q),(.3,down,S),(.5,up(tilt(-6,0),arms(90,30)),S),(.8,over,IN),(.9,jolt(over,71),Q),(1,over,S),(1.2,up(tilt(6,0),arms(90,30)),S)]
    # Behind it, or in front once more, and up again.
    A('attack_rock',1.7,'once',rock[:-1]+[(1.3,up(tilt(-16,0),arms(50,40)),S),(1.5,up(tilt(7,0),arms(10,20)),S),(1.7,{},S)],[('face_shout',0),('face',1.2)])
    A('attack_rock_thrice',2.4,'once',rock+[(1.5,down,IN),(1.6,jolt(down,-72),Q),(1.7,down,S),(2,up(tilt(16,0),arms(50,40)),S),(2.2,up(tilt(-7,0),arms(10,20)),S),(2.4,{},S)],[('face_shout',0),('face',1.9)])
    # Round and round over its head.
    def swing(deg,lift=1):
        a=math.radians(deg); return up({'anchor':((90,-deg,0),(round(15*math.sin(a),2),46*lift,round(-18-15*math.cos(a),2)))},arm('right',172,-6+6*math.sin(a)),arm('left',10,40),tilt(-5*math.cos(a),6*math.sin(a)),head((10,0,0)))
    A('telegraph_anchor',1.1,'hold',[(0,{}),(.25,up(arm('right',-50,-20),arm('left',0,30),tilt(6,0),head((0,-30,0))),S),(.35,up(swing(-90,.8)),Q)]+[(round(.35+.05*i,2),swing(-90+54*i)) for i in range(1,16)],[('face',0),('face_mad',.25)])
    end=swing(-90+54*15)
    A('attack_anchor',.5,'once',[(0,end),(.05,up(swing(720),tilt(-14,0))),(.15,up(tilt(-24,0),arm('right',84,0),arm('left',-30,30),head((14,0,0)),{'anchor':((150,0,0),(0,20,-110),ON)}),Q),(.2,up(tilt(-26,0),arm('right',74,0),arm('left',-34,30),head((14,0,0)),{'anchor':((160,0,0),(0,0,-130),OFF)})),(.5,up(tilt(-6,0),{'anchor':(None,None,OFF)}),S)],[('face_shout',0),('face',.45)])
    aim=up(tilt(12,-5),arm('right',168,-4),arm('left',10,34),head((-6,0,0)))
    A('telegraph_balls',1.2,'hold',[(0,{}),(.3,up(tilt(-4,0),arm('right',60,10),arm('left',0,20)),S),(.7,aim,OUT),(.95,up(aim,tilt(14,-5),head((-10,0,0))),S),(1.2,up(aim,tilt(15,-5),head((-11,0,0))))],[('face',0),('face_puff',.35)])
    A('attack_balls',.6,'once',[(0,up(aim,tilt(15,-5),head((-11,0,0)))),(.1,up(tilt(-20,4),arm('right',72,0),arm('left',-30,30),head((16,0,0)))),(.25,up(tilt(-14,3),arm('right',80,0),arm('left',-20,26),head((8,0,0))),Q),(.6,{},S)],[('face_shout',0),('face',.5)])
    wheel=lambda a,z:up(tilt(24,z),head((-14,0,-z)),{'arm_left':((a,0,-24),),'arm_right':((a+180,0,24),)})
    A('slide',.6,'loop',[(0,wheel(0,-3)),(.15,wheel(90,0)),(.3,wheel(180,3)),(.45,wheel(270,0)),(.6,wheel(360,-3))],[('face_shout',0)])
    A('strain',1,'loop',shaking(0,1,(up(tilt(0,2),arms(20,30)),up(tilt(0,-2),arms(20,30))),.1),[('face_mad',0)])
    A('yanked',.5,'loop',[(0,wheel(0,-8)),(.25,wheel(180,8)),(.5,wheel(360,-8))],[('face_dizzy',0)])
    lie=lambda z,a:up(tilt(60,z*.3),head((-6,0,z)),arms(8+a,58))
    A('stunned',2,'loop',[(0,lie(-14,0)),(.5,up(lie(0,6),head((6,0,0))),S),(1,lie(14,0),S),(1.5,up(lie(0,6),head((-14,0,0))),S),(2,lie(-14,0),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,lie(-14,0)),*[(round(.05*i,2),up(tilt(60,(-1)**i*(1+i/3)),head((-6,0,-14+14*i/16)),arms(8+i,58-i))) for i in range(1,17)],(.95,up(tilt(64,0,0,(1.12,.88,1.12)),head((20,0,0)),arms(60,10)),S),(1,up(tilt(56,0,0,(.94,1.12,.94)),arms(100,60)),Q),
        (1.2,up(tilt(-24,0),head((10,0,0)),arms(60,70)),S),(1.35,up(tilt(10,0),arms(20,30)),S),(1.5,{},S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.25),('face',1.45)])
    M.out['hurt']=HURT
    w=lambda z:up(tilt(0,z),head((0,0,-z*.5)),arms(0,14+abs(z)))
    hat=lambda k,y=0,z=0:up(arm('right',150,8-10*k,0,(0,4*k,0)),arm('left',0,8),head((-4,0,0)),cap((0,0,z),(3*k,y,0)))
    A('freed',3,'once',[(0,{}),(.2,w(-30),S),(.5,w(26),S),(.8,w(-20),S),(1.1,w(13),S),(1.4,w(-7),S),(1.65,w(3),S),(1.85,arms(0,6),S),(2.1,hat(0),S),(2.25,hat(1),S),(2.45,hat(1,7,-16),Q),(2.65,hat(1,7,-16)),(2.8,hat(1),S),(3,up(tilt(0,-7),head((0,0,5)),arms(0,16)),S)],[('face',0),('face_shout',.15),('face',.8),('face_glad',1.7)])
    A('happy',4,'loop',[(0,up(tilt(0,-7),head((0,0,5)),arms(0,16))),(1,up(tilt(-3,0),arms(6,22)),S),(2,up(tilt(0,7),head((0,0,-5)),arms(0,16)),S),(3,up(tilt(3,0),arms(6,22)),S),(4,up(tilt(0,-7),head((0,0,5)),arms(0,16)),S)],[('face_glad',0)])
    A('death',.6,'hold',[(0,{'root':(None,None,ON)}),(.1,{'root':(None,None,(1.08,)*3)},Q),(.6,{'root':(None,None,OFF)},IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': deliver('skipper',skipper(),moves(),[6,5,2],(512,512))
