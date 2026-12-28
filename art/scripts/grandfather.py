"""The Grandfather, boss of The Clock Tower on The Terraces.

    python3 art/scripts/grandfather.py      needs Pillow

A longcase clock on four short feet. Its hands are its moustache. The gray shutter over the dial: box_1 the plate above the eyes, box_2 the one below, box_3 the frame.
The pendulum's rod slides out, so that it can sweep the room; its light and its reach are in `swing`.
"""
from branch_kit import *

tones('walnut','85502F','AD754A','5C351D','945C38','5C351D')
tones('panel','A8693D','CB8E5C','7A4726','B87849','7A4726')
tones('gilt','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('cream','F0E5CA','FCF6E4','C9BB9A','F5ECD6','C9BB9A')
tones('hollow','2A1710','3A221A','1A0D08','2A1710','1A0D08')
tones('steelhand','2B2730','4A4552','1B1820','37323E','1B1820')
LIT=h('FFF0C2'); K={'c':MAT['cream'][0],'l':MAT['cream'][1],'e':MAT['cream'][2],'g':MAT['gilt'][0],'G':MAT['gilt'][2],'#':h('2B1C16'),'w':h('FFFFFF'),'r':h('D9834F'),'t':h('6B4A3C')}
def dial():
    """The dial, 20 across, with twelve marks."""
    rows=[]
    for y in range(20):
        r=[]
        for x in range(20):
            d=math.hypot(x-9.5,y-9.5); r.append('.' if d>10.2 else 'G' if d>9.3 else 'g' if d>8.3 else 'l' if x+y<13 and d>5 else 'c')
        rows.append(r)
    for i in range(12):
        a=math.radians(30*i); x,y=round(9.5+7.4*math.sin(a)),round(9.5-7.4*math.cos(a)); rows[y][x]='t'
    for x in(4,5):
        for y in(10,11): rows[y][x]='r'; rows[y][19-x]='r'
    return [''.join(r) for r in rows]
def eyes(e):
    """Only the eyes: the dial stays behind them, so that nothing of it moves when the face changes."""
    return ['.'*20]*3+['....'+q+'....' for q in e]+['.'*20]*12
E={'face':[".ee......ee.","............","..##....##..","..##....##..","..##....##.."],
 'face_mad':["............","ee........ee",".tee....eet.","..##....##..","..##....##.."],
 'face_wide':[".ee......ee.",".####..####.",".#ww#..#ww#.",".#ww#..#ww#.",".####..####."],
 'face_squint':["............","..ee....ee..",".tttt..tttt.","............","............"],
 'face_dizzy':["............",".#..#..#..#.","..##....##..","..##....##..",".#..#..#..#."],
 'face_glad':[".ee......ee.","............","..##....##..",".#..#..#..#.","............"]}
MOODS={n:eyes(e) for n,e in E.items()}
pl=lambda m,s=3: grain(m,s,nails=False)
def X(s,a,w): return a if s>0 else -a-w
def glass(im):
    W,H=im.size; im.paste(CLEAR,(0,0,W,H)); g=(255,255,255,255)
    for i in range(5): im.putpixel((W-3-i,2+i),g)
    for i in range(3): im.putpixel((W-3-i,5+i),g)
def inlay(im):
    """A panel let into the wood, with a brass line round it."""
    pl('panel',4)['north'](im); W,H=im.size
    if W<6 or H<6: return
    for x in range(1,W-1): im.putpixel((x,1),MAT['gilt'][0]); im.putpixel((x,H-2),MAT['gilt'][2])
    for y in range(1,H-1): im.putpixel((1,y),MAT['gilt'][0]); im.putpixel((W-2,y),MAT['gilt'][2])
def clock():
    P=PLATE; w=lambda s=3: pl('walnut',s)
    def foot(n,s,z): return Bone(n,'root',(10*s,6,z),[Cube((X(s,8.07,5),3,z-2.5),(5,5,5),'walnut',w(6)),Cube((X(s,7.07,7),0,z-4.5),(7,4,8),'gilt',pl('gilt',5)),*[Cube((X(s,7.4+2.4*i,2),-.02,z-6),(2,2,2),'gilt') for i in range(3)]])
    def round_(n,x,y,z,r,d,mat):   # a disc facing front
        q=round(r*.45); m=round(r*.8); p=pl(mat,5)
        return [Cube((x-r,y-q,z),(2*r,2*q,d),mat,p),Cube((x-q,y-r,z+.05),(2*q,2*r,d),mat,p),Cube((x-m,y-m,z+.1),(2*m,2*m,d),mat,p)]
    return [Bone('root',None,Z),foot('foot_front_left',-1,-6),foot('foot_front_right',1,-6),foot('foot_back_left',-1,7),foot('foot_back_right',1,7),
     Bone('body','root',(0,6,0),[Cube((-14,6,-10),(28,3,20),'walnut',w(3)),Cube((-13,9,-9),(26,7,18),'walnut',{**w(4),'north':inlay,'east':inlay,'west':inlay}),Cube((-12,16,-8),(24,2,16),'gilt',pl('gilt',4)),
        # the belly: a case, open in front
        Cube((-10,18,1),(20,20,6),'walnut',w(5)),Cube((-7,18,0),(14,20,1),'hollow',pl('hollow')),*[Cube((X(s,7,3),18,-7),(3,20,8),'walnut',{**w(6),'north':pl('panel',7)['north']}) for s in(-1,1)],Cube((-7,18,-7),(14,1,7),'hollow'),Cube((-9.5,37.9,-6.5),(19,3,13),'hollow',pl('hollow',5)),*[Cube((X(s,9.2,2),18,-7.8),(2,20,2),'gilt') for s in(-1,1)]]),
     Bone('door','body',(-7,28,-7),[Cube((-7,18.4,-8),(14,2,1),'gilt'),Cube((-7,35.4,-8),(14,2,1),'gilt'),Cube((-7,20.4,-8),(2,15,1),'gilt'),Cube((5,20.4,-8),(2,15,1),'gilt'),Cube((-5,20.4,-7.5),(10,15,0),'cream',{'north':glass},['north']),Cube((5.4,27,-9),(1,3,1),'gilt')]),
     Bone('pendulum','body',(0,37,-4),[]),Bone('rod','pendulum',(0,37,-4),[Cube((-.5,26,-4.5),(1,11,1),'gilt')]),
     Bone('bob','pendulum',(0,26,-4),round_('bob',0,24,-5,4,2,'gilt')+[Cube((-1.5,22.5,-5.6),(3,3,1),'cream')]),
     Bone('hood','body',(0,38,0),[Cube((-13,38,-9),(26,2,18),'gilt',pl('gilt',3)),Cube((-12,40,-8),(24,22,16),'walnut',w(7)),*[Cube((X(s,11,3),40,-9.4),(3,22,3),'gilt',pl('gilt',6)) for s in(-1,1)],*[Cube((X(s,11.6,1),43,-5),(1,16,10),'panel',{'east':inlay,'west':inlay}) for s in(-1,1)],
        Cube((-14,62,-10),(28,3,20),'walnut',w(8)),Cube((-13,61,-9.6),(26,1,19),'gilt'),Cube((-9,65,-8),(18,3,15),'walnut',w(9)),Cube((-6,68,-7),(12,5,13),'walnut',w(10)),Cube((-4,73,-6),(8,2,11),'walnut',w(11)),*[Cube((X(s,11,3),65,-8.6),(3,3,3),'gilt') for s in(-1,1)],*[Cube((X(s,11.5,2),68,-8.1),(2,3,2),'gilt') for s in(-1,1)],Cube((-1,75,-2),(2,3,2),'gilt'),Cube((-4,67.6,-7.2),(8,6,1),'hollow',pl('hollow',4))]),
     Bone('hatch_left','hood',(-4,70,-7.4),[Cube((-4,67.7,-8.2),(4,6,1),'panel',{'north':inlay}),Cube((-1.4,70,-8.8),(1,1,1),'gilt')]),Bone('hatch_right','hood',(4,70,-7.4),[Cube((0,67.7,-8.2),(4,6,1),'panel',{'north':inlay}),Cube((.4,70,-8.8),(1,1,1),'gilt')]),
     Bone('dial','hood',(0,51,-9),[Cube((-10,41,-9.2),(20,20,0),'cream',{'north':lambda im:(im.paste(CLEAR,(0,0,*im.size)),grid(im,0,0,dial(),K))},['north'])]),
     # the middle of the dial with a light behind it, once he is free
     Bone('shine','hood',(0,51,-9),[Cube((-10,41,-9.25),(20,20,0),'cream',{'north':lambda im:(im.paste(CLEAR,(0,0,*im.size)),grid(im,0,0,[''.join('L' if q in 'cl' else '.' for q in l) for l in dial()],{'L':LIT}))},['north'])]),
     *[Bone(n,'hood',(0,51,-9),[Cube((-10,41,round(-9.3-.04*i,2)),(20,20,0),'cream',{'north':(lambda im,r=r:(im.paste(CLEAR,(0,0,*im.size)),grid(im,0,0,r,K)))},['north'])]) for i,(n,r) in enumerate(MOODS.items())],
     # the moustache: two hands, thick in the middle, curled at the ends
     *[Bone(f'hand_{n}','hood',(0,50.5,-10),[Cube((X(s,.2,5),49.6,-10.6),(5,2,1),'steelhand'),Cube((X(s,4.6,3),49.2,-10.5),(3,2,1),'steelhand'),Cube((X(s,7,2),49.8,-10.4),(2,2,1),'steelhand')]) for n,s in(('left',-1),('right',1))],
     Bone('nose','hood',(0,51,-10),[Cube((-1.5,50,-12),(3,3,3),'gilt',pl('gilt',9))]),
     Bone('box_3','hood',(0,51,-11),[*[Cube((X(s,10.4,4),40.5,-13),(4,21,5),'plate',P) for s in(-1,1)],Cube((-10.4,59.5,-12.6),(21,2,4),'steel'),Cube((-10.4,40.6,-12.6),(21,2,4),'steel'),*[Cube((X(s,11,3),y,-14),(3,3,2),'steel') for s in(-1,1) for y in(43,56)]]),
     Bone('box_1','hood',(0,60,-12),[Cube((-10,57.6,-13.2),(20,3,2),'plate',P),Cube((-10.2,56.8,-13.6),(20,1,3),'steel'),Cube((-4,58,-14),(8,2,1),'plate',{**P,'north':lambda im:lamp(im,4,1)})]),
     Bone('box_2','hood',(0,42,-12.5),[Cube((-10,41.6,-13.8),(20,10,2),'plate',PANEL),Cube((-10.2,51.2,-14.2),(20,1,3),'steel'),Cube((-9,44,-14.4),(18,1,1),'steel'),Cube((-9,47.4,-14.4),(18,1,1),'steel')])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

FEET=('foot_front_left','foot_front_right','foot_back_left','foot_back_right')
def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def hood(x=0,y=0,z=0,pos=Z,sc=ON): return {'hood':((x,y,z),pos,sc)}
def feet(a=Z,b=None,c=None,d=None):
    """Each: (how far it swings forward, how high it is lifted)."""
    q=[a,b or a,c or a,d or b or a]; return {n:((v[0],0,0),(0,v[1],0)) for n,v in zip(FEET,q)}
def door(a): return {'door':((0,-a,0),)}
def hatch(a): return {'hatch_left':((0,-a,0),),'hatch_right':((0,a,0),)}
def tash(l,r=None):
    """How far the ends turn up. Past 14 they would cover the eyes."""
    r=l if r is None else r; l,r=min(l,14),min(r,14); return {'hand_left':((0,0,-l),),'hand_right':((0,0,r),)}   # up
def swing(z=0,x=0,y=0,far=0,out=0):
    """The pendulum: z from side to side, x up in front, y round to its left, far how much longer, out how far in front of the case."""
    if not(far or out): z,x=max(-13,min(13,z)),max(-12,min(7,x))   # as long as it hangs in its case it has to fit in there
    return {'pendulum':((x,y,z),(0,0,-out)),'rod':(None,None,(1,round(1+far/11,3),1)),'bob':(None,(0,-far,0))}
def shut(a=0,b=0,j=0): return {'box_1':((a,0,j),(0,a*.05,0)),'box_2':((-b,0,-j),),'box_3':((0,0,j*.4),)}
REST={**tash(-10),'shine':(None,None,(.01,)*3)}
GLOW={'shine':(None,None,ON)}
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    # Tick, and tock.
    i=lambda s,k=0:up(body((0,0,1.6*s),Z,(1+.01*k,1-.01*k,1+.01*k)),swing(-15*s),hood(0,0,-1.2*s),tash(-10+2*k))
    A('idle',2,'loop',[(0,i(-1)),(.25,i(0,1),S),(.5,i(1),S),(.75,i(0,1),S),(1,i(-1),S),(1.25,i(0,1),S),(1.5,i(1),S),(1.75,i(0,1),S),(2,i(-1),S)])
    # Like a table that has made up its mind: opposite feet together.
    w=lambda s,u=0:up(body((0,5*s,4.5*s),(0,1.2*u,0)),feet((20*s,3*max(0,-u) if s else 2.5*u,),(-20*s,0),(-20*s,0),(20*s,2.5*u if not s else 0)),swing(-22*s,6),hood(3-3*u,0,-4*s),tash(-10-8*u))
    A('move',.8,'loop',[(0,w(1)),(.2,up(w(0,1),feet((0,3),(0,0),(0,0),(0,3))),S),(.4,w(-1),S),(.6,up(w(0,1),feet((0,0),(0,3),(0,3),(0,0))),S),(.8,w(1),S)])
    # Just a clock. Then it strikes.
    still=up(swing(0),tash(-100),shut(0,0))
    A('spawn',2,'once',[(0,up(root(sc=(.01,)*3),still)),(.25,up(root(sc=(1.06,.92,1.06)),still),Q),(.4,still,S),(.6,up(still,swing(14)),S),(.8,up(still,swing(-18),tash(-60)),S),(1,up(still,swing(22),tash(0)),S),(1.15,up(body((-4,0,0),(0,-1,0),(1.05,.93,1.05)),swing(0),tash(40)),S),(1.3,up(root(Z,(0,5,0)),body((6,0,0),Z,(.96,1.06,.96)),feet((-10,-2),(-10,-2),(10,-2),(10,-2)),hatch(120),swing(-30),tash(70)),Q),(1.5,up(body((0,0,0),(0,-1,0),(1.05,.94,1.05)),hatch(60),swing(10),tash(-20)),IN),(1.65,up(body((-5,0,0)),hood(-8),hatch(0),swing(20),tash(-26)),S),(2,i(-1),S)],[('face_squint',0),('face_wide',1.15),('face_mad',1.5)])
    # Up on the back feet, and down with the whole weight.
    rear=lambda s=0,a=24:up(root((a,0,s),(0,0,5)),body((4,0,s)),feet((30,1),(30,1),(-a,0),(-a,0)),hood(-14,0,0),swing(3*s,-20),tash(20+3*s))
    A('telegraph_chime',1,'hold',[(0,i(-1)),(.2,up(root((-4,0,0)),body((-6,0,0),(0,-2,0)),feet((0,0)),hood(-6),swing(0,10),tash(-24)),S),(.6,rear(),OUT),(.75,rear(2,26),S),(.9,rear(-2,26),S),(1,rear(0,27),S)],[('face',0),('face_mad',.2)])
    stamp=up(root(),body((-9,0,0),(0,-2.5,0),(1.08,.9,1.08)),feet((0,0)),hood(-12),swing(0,34),tash(-34),shut(6,4))
    A('attack_chime',.5,'once',[(0,rear(0,27)),(.1,stamp,IN),(.18,up(stamp,body((-2,0,2),(0,0,0),(.98,1.03,.98)),hood(5,0,3),swing(10,-8),tash(0)),Q),(.28,up(body((-3,0,-1.5),(0,-1,0),(1.02,.97,1.02)),hood(-3,0,-2),swing(-14,8),tash(-18)),S),(.5,i(-1),S)],[('face_wide',0),('face_mad',.2),('face',.4)])
    # The belly opens and out it comes.
    cock=lambda s=0:up(root((0,-16,0)),body((4,-10,-3+s)),feet((8,0),(-8,0),(8,0),(-8,0)),hood(0,22,2),door(125),swing(0,64,-74+2*s,18,6),tash(-26))
    A('telegraph_pendulum',.9,'hold',[(0,i(-1)),(.2,up(body((0,0,-2)),door(125),swing(0,0),hood(-6)),Q),(.35,up(body((4,0,0)),door(118),swing(0,30,0,3,6),hood(-8)),S),(.6,cock(),OUT),(.75,cock(1.5),S),(.9,cock(),S)],[('face',0),('face_mad',.25)])
    out=lambda y,l:up(root((0,y*.2,0)),body((-5,y*.12,-y*.05)),hood(-4,-y*.2,0),door(125),swing(0,76,y,l,6),tash(-30))
    A('attack_pendulum',.5,'once',[(0,cock()),(.05,out(-80,78),IN),(.2,out(80,78)),(.3,up(out(94,36),body((2,14,-6))),Q),(.4,up(body((0,4,0)),door(120),swing(0,30,20,4,6),hood(-4)),S),(.45,up(i(-1),door(90)),S),(.5,i(-1))],[('face_wide',0),('face_mad',.3)])
    # Hiccups, and then the doors fly open.
    hic=lambda k,s=0:up(body((3*k,0,s),(0,-1.4*k,0),(1+.06*k,1-.05*k,1+.06*k)),hood(4*k,0,-s,(0,0,0),(1+.05*k,1+.02*k,1+.05*k)),hatch(6*k),swing(6*s),tash(-10-14*k))
    A('telegraph_cuckoo',.7,'hold',[(0,i(-1)),(.2,hic(.6),Q),(.3,hic(.3),S),(.45,hic(1),Q),*shaking(.5,.65,(hic(1,1.5),hic(1,-1.5))),(.7,hic(1.1))],[('face',0),('face_squint',.15)])
    A('attack_cuckoo',.4,'once',[(0,hic(1.1)),(.05,up(body((-5,0,0),(0,.5,0),(.95,1.06,.95)),hood(-9,0,0),hatch(140),swing(0,16),tash(50)),Q),(.2,up(body((-2,0,0)),hood(-4),hatch(120),tash(24)),S),(.3,up(hood(-2),hatch(100)),S),(.4,i(-1),IN)],[('face_wide',0),('face',.3)])
    # Feet together, and over it.
    A('hop',.6,'once',[(0,i(-1)),(.05,up(body((-4,0,0),(0,-3,0),(1.06,.9,1.06)),feet((0,0)),swing(0),tash(-30)),IN),(.1,up(root(Z,(0,5,0)),body((3,0,0),Z,(.95,1.08,.95)),feet((0,0)),swing(0,-8),tash(-40)),Q),(.3,up(root((4,0,3),(0,20,0)),body((-4,0,0)),feet((24,4),(24,4),(-24,4),(-24,4)),hood(-6),swing(14,18),tash(46)),Q),(.5,up(root(Z,(0,1.5,0)),body((0,0,0)),feet((0,0)),swing(0,0),tash(30)),IN),(.55,up(body((-4,0,0),(0,-3,0),(1.07,.9,1.07)),feet((0,0)),hood(-5),swing(-6,8),tash(-30)),S),(.6,i(-1),S)],[('face_wide',0),('face',.5)])
    z=lambda s:up(body((-4,0,2.5*s)),hood(-4,0,2*s),swing(12*s),tash(-24+4*s),feet((-6,0),(-6,0),(-6,0),(-6,0)))
    A('strain',1,'loop',shaking(0,1,(z(1),z(-1)),.1),[('face_squint',0)])
    y=lambda s:up(root((0,0,10*s),(0,1,0)),body((4,0,6*s)),hood(0,0,-10*s),door(40+30*s),swing(-40*s),tash(-10,30) if s>0 else tash(30,-10),feet((14*s,1),(-14*s,1),(-14*s,1),(14*s,1)))
    A('yanked',.5,'loop',[(0,y(1)),(.25,y(-1),S),(.5,y(1),S)],[('face_wide',0)])
    # On its back like a beetle. The pendulum hangs out, over the edge of its own case.
    k_=lambda s,a:up(root((-90+180,0,4*s),(0,11,0)),body((0,0,-2*s)),hood(-3,3*s,-4*s),door(150+6*s),swing(80+5*s,-12,0,9,8),feet((26*a,0),(-26*a,0),(-22*a,0),(22*a,0)),hatch(70+20*s),tash(-40+14*s,-10+14*s),shut(14+3*s,8,3*s))
    A('stunned',2,'loop',[(0,k_(-1,0)),(.25,k_(-.5,1),S),(.5,k_(0,-1),S),(.75,k_(.5,1),S),(1,k_(1,0),S),(1.25,k_(.5,-1),S),(1.5,k_(0,1),S),(1.75,k_(-.5,-1),S),(2,k_(-1,0),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,k_(-1,0)),*[(round(.05*n,2),up(k_((-1)**n*n/16,(-1)**n*.8),shut(14+n,8+n*.6,(-1)**n*n/4),tash((-1)**n*2*n))) for n in range(1,19)],(1,up(root((62,0,0),(0,12,4)),body((-6,0,0),Z,(.95,1.07,.95)),hood(-10),shut(70,60),door(100),hatch(140),swing(0,60,0,4,6),feet((30,0),(30,0),(10,0),(10,0)),tash(60)),Q),
        (1.05,up(root((58,0,0),(0,12,4)),body((-6,0,0),Z,(.96,1.06,.96)),hood(-10),shut(0,0),door(95),hatch(130),swing(0,56,0,4,6),feet((30,0),(30,0),(10,0),(10,0)),tash(56))),(1.3,up(root((-5,0,0)),body((-4,0,0),(0,-2,0),(1.05,.94,1.05)),hood(-8),swing(0,20),tash(-30)),IN),(1.5,i(-1),S)],[('face_dizzy',0),('face_wide',.95),('face_mad',1.3)])
    # All the hours it has missed go by at once. Then it strikes, and it is on time.
    turn=lambda a,s=0:up(body((2,0,s)),hood(3),{'hand_left':((0,0,10-a),),'hand_right':((0,0,-10-a*1.5),)},swing(20*s))
    j=lambda s,k:up(root(Z,(0,1.5*k,0)),body((0,0,6*s)),hood(-3*k,0,-8*s),feet((0,max(0,2*s)),(0,max(0,-2*s)),(0,max(0,2*s)),(0,max(0,-2*s))),swing(-30*s),tash(16+14*k),GLOW)
    A('freed',4,'once',[(t,up(p,GLOW) if t>=2.4 else p,*e) for t,p,*e in [(0,i(-1)),(.3,up(body((-3,0,0)),hood(-8,-14,0),tash(-14)),S),(.6,up(body((-3,0,0)),hood(-8,14,0),tash(-14)),S),(.9,turn(0),S),(1.2,turn(240,1),IN),(1.5,turn(960,-1)),(1.8,turn(1800,1)),(2.1,turn(2160,-1),OUT),(2.25,up(turn(2160),body((-5,0,0),(0,-2,0),(1.06,.92,1.06)),swing(0)),S),(2.4,up(turn(2160),root(Z,(0,7,0)),body((4,0,0),Z,(.95,1.08,.95)),hatch(140),feet((-12,0),(-12,0),(12,0),(12,0)),hood(-6)),Q),(2.6,up(turn(2160),body((-3,0,0),(0,-1.5,0),(1.05,.94,1.05)),hatch(130)),IN),(2.8,up(turn(2160),root(Z,(0,5,0)),body((2,0,0),Z,(.97,1.05,.97)),hatch(140),hood(-6)),Q),(3,up(turn(2160),body((-3,0,0),(0,-1.5,0),(1.04,.95,1.04)),hatch(120)),IN),
        (3.3,up(turn(2160),body((-20,0,0)),hood(-14),hatch(20)),S),(3.6,up(turn(2160),body((-20,0,0)),hood(-14))),(4,up(j(0,0),{'hand_left':((0,0,-16-2160),),'hand_right':((0,0,16-3240),)}),S)]],[('face_wide',0),('face',.75),('face_dizzy',1.2),('face_glad',2.2)])
    A('happy',2,'loop',[(0,j(0,0)),(.25,j(.8,1),S),(.5,j(1,0),S),(.75,j(.7,1),S),(1,j(0,0),S),(1.25,j(-.8,1),S),(1.5,j(-1,0),S),(1.75,j(-.7,1),S),(2,j(0,0),S)],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=whole(clock()); deliver_big('grandfather',b,plant(b,moves(),skip=('pendulum','rod','bob')),[2.6,5,1.9],(512,512),lit=(LIT,))
