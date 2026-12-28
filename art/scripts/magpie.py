"""The Magpie, boss of Finders Keepers (docs/layers/cache/README.md 7c).

    python3 art/scripts/magpie.py      needs Pillow

A tin bird with a key in its back. The gray cage round its lower half: box_1 its left side, box_2 its right side, box_3 the door with the lock.
gold_1 to gold_3 are what it has grabbed: code shows as many as it holds.
"""
from branch_kit import *

tones('coal','2F2E3A','4B4A59','1E1D26','3A3946','1E1D26')
tones('snow','F0EBDF','FFFDF6','C9C2B2','F7F3EA','C9C2B2')
tones('sheen','23848C','56BDB9','165A64','2F98A0','165A64')
tones('gilt','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('loot','F7C62E','FFF0A0','C98E14','FFD95C','C98E14')
ruby,jade=h('D8443A'),h('3FA98A')
EYES={'calm':["..................","..www........www..",".wwwww......wwwww.",".ww##w......w##ww.",".ww##w......w##ww.",".wwwww......wwwww.","..www........www..",".................."],
 'mad':["..................","..................",".ww............ww.",".wwww........wwww.",".ww##w......w##ww.",".ww##w......w##ww.","..www........www..",".................."],
 'wide':["..www........www..",".wwwww......wwwww.","wwwwwww....wwwwwww","www#www....www#www","wwwwwww....wwwwwww",".wwwww......wwwww.","..www........www..",".................."],
 'squint':["..................","..................","..................",".wwwww......wwwww.",".w###w......w###w.","..................","..................",".................."],
 'dizzy':[".wwwww......wwwww.","ww###ww....ww###ww","w#www#w....w#www#w","w#w#w#w....w#w#w#w","w#w##ww....ww##w#w","ww#wwww....wwww#ww",".wwwww......wwwww.",".................."],
 'glad':["..................","..................","..www........www..",".ww.ww......ww.ww.",".w...w......w...w.","..................","..................",".................."]}
MOODS={'face' if k=='calm' else f'face_{k}':v for k,v in EYES.items()}
def plume(rows,n=4,at=0,c='sheen'):
    """Feathers: dark seams across, and every so often one in another colour."""
    def f(im):
        W,H=im.size; long=W>=H
        grain('coal',5+at,nails=False)['north'](im)
        for i in range(W if long else H):
            k=(i+at)//n
            if k%rows==rows-1: im.paste(MAT[c][0],(i,0,i+1,H) if long else (0,i,W,i+1))
            if (i+at)%n==n-1: im.paste(MAT[c][2] if k%rows==rows-1 else MAT['coal'][2],(i,0,i+1,H) if long else (0,i,W,i+1))
    return {s:f for s in('up','down')}
def coin(im):
    W,H=im.size; m=MAT['loot']; im.paste(m[2],(0,0,W,H)); im.paste(m[0],(1,1,W-1,H-1)); im.paste(m[1],(2,2,W-2,3)); im.paste(ruby,(W//2-1,H//2-1,W//2+1,H//2+1))

def bird():
    P=PLATE; pl=lambda m,s=3: grain(m,s,nails=False); X=lambda s,a,w: a if s>0 else -a-w
    def side(n,s):
        c=[]
        for y,k in((7,4),(25.5,3.5)):   # floor ring and top ring
            c+=[Cube((X(s,16,3.5),y,-9),(3.5,k,18),'plate',P),Cube((X(s,10.5,7),y+.05,-14.5),(7,k-.1,6),'plate',P),Cube((X(s,10.5,7),y+.05,8.5),(7,k-.1,6),'plate',P),Cube((X(s,.1,11.5),y,14),(11.4,k,3.5),'plate',P)]
        for x,z in((16.7,-7.5),(16.7,-1),(16.7,5.5),(12.8,-13),(12.8,11),(7.5,14.8),(2,14.8)): c.append(Cube((X(s,x,2),10.5,z),(2,15.5,2),'steel'))
        c+=[Cube((X(s,8,3),6.5,-17.6),(3,23,4),'plate',P),Cube((X(s,18.6,1.6),24.8,-4),(1.6,5,8),'plate',{'east':lambda im:lamp(im,4,1),'west':lambda im:lamp(im,4,1)})]
        if s>0: c+=[Cube((1.5,13,17),(9,10,1),'plate',{**P,'south':order})]
        return Bone(n,'body',(16*s,18,4),c)
    def wing(n,s):
        return [Bone(f'wing_{n}','body',(12*s,36,1),[Cube((X(s,11,18),35,-7),(18,3,9),'snow',pl('snow')),Cube((X(s,12,17),34.6,1.5),(17,2.4,11),'coal',plume(4,4)),Cube((X(s,10,9),34.2,-8),(9,4.4,5),'coal',pl('coal')),Cube((X(s,26,4),34.4,-8.4),(4,4.2,6),'gilt')]),
          Bone(f'tip_{n}',f'wing_{n}',(28*s,36.5,-4),[Cube((X(s,28,15),34.9,-8),(15,2.8,8),'coal',pl('coal',6)),Cube((X(s,29,20),34.7,-1),(20,2,5),'coal',plume(3,5)),Cube((X(s,28.5,16),34.3,3.4),(16,2,5),'sheen',pl('sheen')),Cube((X(s,28,11),34.6,7.8),(11,2,5),'coal',plume(3,4)),Cube((X(s,42.5,8),35.2,-7),(8,2,5.5),'snow',pl('snow',8))])]
    def leg(n,s): return Bone(f'leg_{n}','body',(6*s,9,0),[Cube((X(s,4.5,3),1,-1.5),(3,8,3),'gilt'),*[Cube((X(s,a,2),0,z),(2,2,k),'gilt') for a,z,k in((2.2,-8,7),(5,-9,8),(7.8,-8,7))],Cube((X(s,2,8),.1,-2),(8,2.2,4),'gilt'),Cube((X(s,5,2),0,2),(2,2,4),'gilt')])
    return [Bone('root',None,Z),
     Bone('body','root',(0,20,0),tube(20,8,4,'coal',pl('coal'),low=True)+tube(22,11.8,15,'snow',pl('snow'),True)+tube(28,26.5,4,'coal',pl('coal',7),low=True)+tube(30,30,7,'coal',pl('coal',4),True,True)+tube(24,36.6,3,'coal',pl('coal',5),True)+[Cube((-6,29,12),(12,9,4),'sheen',pl('sheen',9)),*[Cube((x,y,-15.6),(3,2,1),'sheen') for x,y in((-6,33),(3,33),(-1.5,30.5))]]),
     leg('left',-1),leg('right',1),*wing('left',-1),*wing('right',1),
     Bone('tail','body',(0,33,13),[Cube((-6,31.6,11),(12,3,14),'coal',plume(3,4)),Cube((-4.5,31.9,24),(9,2,16),'sheen',pl('sheen',3)),Cube((-8,31.2,20),(4,2,16),'coal',plume(3,4)),Cube((4,31.2,20),(4,2,16),'coal',plume(3,4))]),
     Bone('tail_end','tail',(0,33,38),[Cube((-3.5,32.2,38),(7,2,20),'sheen',pl('sheen',4)),Cube((-6.5,31.6,34),(4,2,18),'coal',plume(3,4)),Cube((2.5,31.6,34),(4,2,18),'coal',plume(3,4)),Cube((-1.5,31.4,56),(3,2,6),'coal')]),
     Bone('key','body',(0,37.5,16),[Cube((-1,36.5,11),(2,2,7),'gilt'),Cube((-7,34.5,17),(6,6,2),'gilt'),Cube((1,34.5,17),(6,6,2),'gilt'),Cube((-1.5,36,16.8),(3,3,2.4),'gilt')]),
     Bone('head','body',(0,38.5,0),tube(20,38.5,11,'coal',pl('coal',8),True,True)+tube(16,49.3,2,'coal',pl('coal',6),True)+[Cube((-4,48.6,4),(8,2,9),'coal',plume(2,3)),Cube((-2,50.4,2),(4,2,13),'sheen',pl('sheen')),Cube((-5.5,44,8),(11,4,3),'sheen',pl('sheen',5))]),
     Bone('beak','head',(0,42.5,-9),[Cube((-4,41.5,-17),(8,4,8),'gilt'),Cube((-2.5,41.3,-24),(5,3,8),'gilt'),Cube((-1.5,40.6,-28),(3,3,5),'gilt')]),
     Bone('jaw','head',(0,41,-9),[Cube((-3.2,39.4,-16.4),(6.4,2.4,7),'gilt'),Cube((-1.8,39.5,-23.6),(4,2,8),'gilt')]),
     *faces('head',(0,45,-10),(-9,42.6,-10.4),MOODS),
     Bone('gold_1','body',(-11,11,-10),[Cube((-12.2,11,-12.6),(5,2,5),'loot'),Cube((-10.7,12.5,-11.1),(2,4,2),'loot'),Cube((-12.7,16,-13.1),(6,5,6),'loot'),Cube((-10.9,17.5,-13.7),(2.4,2.4,1),'loot',{f:lambda im:im.paste(jade,(0,0,*im.size)) for f in SIDES})]),
     Bone('gold_2','body',(11,11,-10),[Cube((5.6,11,-13),(7,4,7),'loot'),*[Cube((x,14.9,z),(2,3,2),'loot') for x,z in((5.6,-13),(10.6,-13),(5.6,-8),(10.6,-8))],Cube((8.1,12,-13.6),(2,2,1),'loot',{f:lambda im:im.paste(ruby,(0,0,*im.size)) for f in SIDES})]),
     Bone('gold_3','body',(0,11,-13),[Cube((-4.5,11,-14.2),(9,9,2.4),'loot',{'north':coin,'south':coin}),Cube((-1.5,20,-14),(3,2,2),'loot')]),
     side('box_1',-1),side('box_2',1),
     Bone('box_3','body',(8,18,-16),[Cube((-8,7.2,-18.4),(16,3,2.4),'plate',P),Cube((-8,25.6,-18.4),(16,3,2.4),'plate',P),*[Cube((x,10,-18),(2,15.8,1.8),'steel') for x in(-7.6,-3.6,1.6,5.6)],Cube((-4,14.5,-20),(8,7,3),'plate',{**P,'north':lambda im:lamp(im,4,1)}),Cube((-1,12.8,-19.7),(2,2,2),'gilt')])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def head(x=0,y=0,z=0): return {'head':((x,y,z),)}
def key(a): return {'key':((0,0,a),)}
def tail(x=0,y=0): return {'tail':((x,y,0),),'tail_end':((x*.35,y*.6,0),)}
def beak(a): return {'jaw':((-a,0,0),),'beak':((a*.35,0,0),)}
def wing(side,lift=0,tip=0,back=0,tback=0,twist=0):
    """lift and tip: up. back: the wing swept towards the tail. twist: its front edge up."""
    s=1 if side=='right' else -1
    return {f'wing_{side}':((twist,-back*s,lift*s),),f'tip_{side}':((0,-tback*s,tip*s),)}
def wings(*a,**k): return up(wing('left',*a,**k),wing('right',*a,**k))
def legs(l=0,r=None,z=0): r=l if r is None else r; return {'leg_left':((l,0,-z),),'leg_right':((r,0,z),)}
def cage(l=0,door=0): return {'box_1':((0,0,8*l),(-4*l,0,0)),'box_2':((0,0,-8*l),(4*l,0,0)),'box_3':((0,-door,0),)}
def jingle(a,k=1): return {'gold_1':((0,0,14*a),(0,k,0)),'gold_2':((0,0,-12*a),(0,1.4*k,0)),'gold_3':((0,0,10*a),(0,.8*k,0))}
FOLD=wings(-57,-8,8,74)
REST=up(legs(-28),tail(8))
def flap(k,dy=0,p=0):
    """k from 1, wings up, to -1, wings down."""
    return up(wings(8+34*k,10+(-22*k if k>0 else 26*k)),{'body':((-20+p,0,0),(0,-1.6*k+dy,0))},tail(-4+7*k),legs(-34+8*k),head(18-p-2*k))
def beat(t0,n,step=.5,p=0,extra=lambda i:{},down=.2):
    out=[]
    for i in range(n): out+=[(round(t0+i*step,2),up(flap(1,0,p),extra(i)),S),(round(t0+i*step+down,2),up(flap(-1,0,p),extra(i+down/step)),S)]
    return out+[(round(t0+n*step,2),up(flap(1,0,p),extra(n)),S)]
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    A('idle',2,'loop',beat(0,4,.5,0,lambda i:up(key(-90*i),head(18,(0,16,16,-16,0)[int(i+.45)%5] if i<4 else 0,(0,8,8,-8,0)[int(i+.45)%5] if i<4 else 0),jingle((-1)**int(i)*.4,0))))
    A('move',.8,'loop',beat(0,2,.4,-18,lambda i:key(-180*i)))
    # A tin egg in a cage. The key turns, it counts, and then it is all wings.
    egg=lambda k,a=0:up(FOLD,body((8,0,a),(0,0,0),(1+.04*k,1-.05*k,1+.04*k)),head(-38,0,0),legs(0),tail(14))
    A('spawn',2,'once',[(0,up(root(sc=(.01,)*3),egg(0))),(.25,up(root(sc=(1.08,.9,1.08)),egg(0)),Q),(.4,egg(0),S),(.65,up(egg(1,3),key(-180)),S),(.8,up(egg(0,0),key(-180))),(1.05,up(egg(1,-3),key(-360)),S),(1.2,up(egg(1.4),key(-360)),S),(1.35,up(flap(1),body((14,0,0),(0,9,0),(.95,1.08,.95)),head(-20),wings(58,20),beak(34),legs(-50),key(-540)),Q),(1.6,up(flap(-1),beak(20),key(-580)),S),(1.8,up(flap(.5),key(-650)),S),(2,up(flap(1),key(-720)),S)],[('face_squint',0),('face_wide',1.25),('face_mad',1.6)])
    # It has seen something shiny.
    hang=lambda k:up(body((22,0,3*k),(0,6,4)),wings(62+4*k,16,10),head(-46,0,-4*k),beak(8),legs(-64,-50),tail(38),jingle(k*.6,0))
    A('telegraph_dive',.9,'hold',[(0,flap(1)),(.15,up(flap(-1),head(10,14,12)),S),(.35,up(hang(0),head(-30,14,14)),OUT),*shaking(.45,.8,(hang(1),hang(-1))),(.9,hang(0))],[('face_wide',0),('face_mad',.45)])
    fall=lambda k:up(body((-58,0,4*k),(0,2,-4)),wings(26+3*k,-8,48,34),head(44),beak(30),legs(64,58),tail(-10),jingle(k,1))
    A('attack_dive',1.3,'once',[(0,hang(0)),(.1,fall(0),IN),*shaking(.15,1,(fall(1),fall(-1))),(1.1,up(body((26,0,0),(0,2,0)),wings(52,-30),head(-20),legs(-70),tail(40),beak(14)),Q),(1.3,flap(1),S)],[('face_mad',0),('face',1.15)])
    # Wraps itself up in its own wings, then lets go all round.
    wrap=lambda a:up(body((-4,a,0),(0,0,0),(1.03,.97,1.03)),wings(-34,-14,-46,-66),head(-18),legs(-10),tail(-24))
    A('telegraph_feathers',.8,'hold',[(0,flap(1)),(.35,wrap(0),OUT),*shaking(.4,.75,(up(wrap(7),head(-18,0,5)),up(wrap(-7),head(-18,0,-5)))),(.8,wrap(-30))],[('face',0),('face_squint',.2)])
    fling=lambda a:up(body((4,a,0),(0,2,0),(.96,1.06,.96)),wings(14,8,-6,-4,-22),head(-10),legs(-20,-20,16),tail(-6),beak(26))
    A('attack_feathers',.5,'once',[(0,wrap(-30)),(.1,fling(110),IN),(.3,fling(300)),(.5,up(flap(1),body((-20,360,0),(0,-1.6,0))),S)],[('face_wide',0),('face',.35)])
    # It turns its own cage out over your head.
    rat=lambda k:up(body((10,0,9*k),(0,3,0)),wings(-36,-22,-20,-34),head(-24,0,-12*k),legs(-60,-60),cage(.1*abs(k),4+4*k),jingle(k,1),tail(24,-10*k))
    A('telegraph_clatter',1,'hold',[(0,flap(1)),(.25,rat(0),S),*shaking(.3,.9,(rat(1),rat(-1))),(1,up(rat(0),body((-16,0,0),(0,4,0))),S)],[('face',0),('face_squint',.25)])
    tip=lambda k:up(body((62,0,0),(0,8+k,2)),wings(38-10*k,-14,18),head(-30),legs(-34,-20),cage(.2,118),{'gold_1':(Z,(0,3,-4)),'gold_2':(Z,(0,4,-3)),'gold_3':(Z,(0,2,-7))},tail(20),beak(28))
    A('attack_clatter',.7,'once',[(0,up(rat(0),body((-16,0,0),(0,4,0)))),(.1,tip(0),IN),(.2,tip(2),S),(.35,tip(-1),S),(.5,up(flap(-.6),cage(0,24)),S),(.7,flap(1),S)],[('face_mad',0),('face',.5)])
    fz=lambda s:up(body((16,0,2.5*s),(0,-1,0)),wings(50+10*s,-20,-6),head(-20,0,-3*s),legs(-60,-44),tail(34),jingle(s,.4))
    A('strain',1,'loop',shaking(0,1,(fz(1),fz(-1)),.1),[('face_squint',0)])
    y=lambda s:up(root((0,0,8*s)),body((8,0,8*s)),wing('left',30+40*s,-14),wing('right',30-40*s,-14),head(-10,0,-14*s),legs(-20-30*s,-20+30*s,10),tail(20,16*s),beak(22),jingle(s,1))
    A('yanked',.5,'loop',[(0,y(1)),(.25,y(-1),S),(.5,y(1),S)],[('face_wide',0)])
    # Too heavy: it sits in its own cage with the door wide open and can't let go of a thing.
    sit=lambda s,w=0:up(body((5,0,3*s),(0,-7,0)),wing('left',-26+w,4-w*.5,10,16),wing('right',-26+w,4-w*.5,10,16),head(4,0,-9*s),legs(82,82,16),tail(16,4*s),cage(.55+.1*abs(s),128+4*s),beak(10+3*s))
    A('stunned',2,'loop',[(0,sit(-1)),(.3,sit(-.4,12),S),(.4,sit(0,-1),IN),(.55,sit(.4,10),S),(.65,sit(.5,0),IN),(1,sit(1),S),(1.5,sit(0,2),S),(2,sit(-1),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,sit(-1)),*[(round(.05*n,2),up(sit((-1)**n*n/18,n*1.6*(n%2)),cage(.55+.035*n,128+(-1)**n*n))) for n in range(1,19)],(1,up(body((10,0,0),(0,4,0),(.92,1.12,.92)),wings(62,18),head(-26),legs(-20,-20,18),cage(2.4,150),beak(36),tail(-10)),Q),
        (1.05,up(body((10,0,0),(0,6,0),(.94,1.1,.94)),wings(56,14),head(-26),legs(-20,-20,14),cage(),beak(34),tail(-6))),(1.2,up(flap(-1),beak(14)),IN),(1.5,flap(1),S)],[('face_dizzy',0),('face_wide',.95),('face_mad',1.3)])
    # Lands on its own two feet, looks for the cage, finds none, and preens.
    stand=up(legs(0),tail(-8),wings(-76,-6,6,78),body())
    pre=lambda k:up(stand,wing('left',-30,-12,10,20),head(18-6*k,62,-16+5*k),body((-6,0,-3)),beak(8*k))
    A('freed',4,'once',[(0,flap(1)),(.2,up(flap(-1),legs(-10)),S),(.4,up(stand,body((-8,0,0),(0,-3,0),(1.05,.93,1.05))),IN),(.6,stand,S),(.9,up(stand,body((-12,0,0)),head(-38,18)),S),(1.2,up(stand,body((-12,0,0)),head(-38,-18)),S),(1.5,up(stand,head(4),wings(-60,-6,6,70)),S),(1.8,pre(0),S),(1.95,pre(1),S),(2.1,pre(0),S),(2.25,pre(1),S),(2.4,pre(0),S),
        (2.7,up(stand,body((12,0,0),(0,0,0),(.96,1.05,.96)),wings(52,14),head(-4),beak(34),tail(-20)),Q),(3,up(stand,body((12,0,0)),wings(44,10),head(-4),beak(28),tail(-20)),S),(3.4,up(stand,body((-44,0,0)),wing('left',-20,0,-20,-20),wing('right',10,10,40),head(-10),tail(-24)),S),(3.7,up(stand,body((-44,0,0)),wing('left',-20,0,-20,-20),wing('right',10,10,40),head(-10),tail(-24))),(4,stand,S)],[('face_wide',0),('face',.6),('face_glad',1.45)])
    hop=lambda s,y,o:up(stand,body((-4,0,5*s),(0,0,0),(1-.012*y,1+.018*y,1-.012*y)),root(Z,(0,y,0)),wings(-76+o,-6,6,78-o),head(0,0,-12*s),tail(-8-2*y),legs(-3*y),beak(o*.4))
    A('happy',2,'loop',[(0,hop(0,0,0)),(.25,hop(1,6,30),OUT),(.5,hop(1,0,0),IN),(.6,hop(1,-.0,4),S),(.85,hop(-1,6,30),OUT),(1.1,hop(-1,0,0),IN),(1.4,up(hop(0,0,0),head(-6,30,16),key(-180)),S),(1.7,up(hop(0,0,0),head(-6,-30,-16),key(-270)),S),(2,up(hop(0,0,0),key(-360)),S)],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=whole(bird()); deliver_big('magpie',b,plant(b,moves()),[6,4,1.75],(512,512))
