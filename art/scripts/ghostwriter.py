"""The Ghostwriter, The Fine Print's first final boss (docs/layers/fine_print/README.md §3).

    python3 art/scripts/ghostwriter.py      needs Pillow

An old hand press: the head beam is its brow, the heavy `plate` on its `screw` the upper jaw and the bed the lower one. Behind the little window in its case sits the Keeper. Its arms
are drawers of type. It never walks: it rolls sideways on `wheel_1` to `wheel_4`. Bolted on: box_1 the hopper on top, box_2 the shutter before the window, box_3 the lock on the screw.
`roller` is gone from attack_roller's 0.15 s to 0.55 s, while the real one runs across the court.
"""
from paper_kit import *

tones('oak','A9733F','C99459','7C5029','B8824B','7C5029')
tones('oak_d','7C5029','96653A','573618','87592F','573618')
tones('iron','34454A','4E646A','1F2C30','40545A','1F2C30')
tones('gilt','D3A13F','F3CE74','9A6F22','E0B354','9A6F22')
tones('leather','4A2F2A','6B463C','2F1C19','583831','2F1C19')
tones('ink','232A4A','3C4778','151A30','2D3660','151A30')
tones('type','6E6A63','9A958B','47443F','857F76','47443F')
tones('keeper','C4632F','DA8149','8F3F18','D0743C','8F3F18')
INK,LAMP,BLUSH=h('2A1712'),h('FFD98A'),h('E58E72')
P=PLATE; pl=lambda m,s=3: grain(m,s,nails=False)
def planks(m='oak',across=False,s=1): return same(boards(m,across,5,s))
def thread(im):
    W,H=im.size; b,l,d,*_=MAT['iron']
    for y in range(H):
        for x in range(W): im.putpixel((x,y),(l,b,d,d)[(y+x//3)%4])
def lined(m='iron'):
    """Iron with a thin gold line, as on every press of that age."""
    def f(im):
        pl(m)['north'](im); W,H=im.size
        if W>12 and H>7: ImageDraw.Draw(im).rectangle((2,2,W-3,H-3),outline=MAT['gilt'][0])
    return {k:f for k in ALL}
def moulding(im):
    W,H=im.size; b,l,d,*_=MAT['gilt']
    for y in range(H):
        for x in range(W): im.putpixel((x,y),l if y==0 else d if y==H-1 else (b if x%6<4 else d))
GOLD={k:moulding for k in ALL}
def letters(im):
    """Type in its compartments."""
    W,H=im.size; im.paste(MAT['oak_d'][2],(0,0,W,H))
    for y in range(1,H-2,4):
        for x in range(1,W-2,4):
            if noise(x,y,6)>14: im.paste(MAT['type'][noise(x,y,2)%2],(x,y,x+3,y+3)); im.putpixel((x+1,y+1),MAT['type'][2])
def front(im):
    W,H=im.size; pl('oak',6)['north'](im); d=ImageDraw.Draw(im); d.rectangle((1,1,W-2,H-2),outline=MAT['oak_d'][2]); im.paste(MAT['page'][0],(W//2-3,3,W//2+3,7)); im.paste(INK,(W//2-1,4,W//2+1,6))
def words(im):
    """The same two words, on everything."""
    W,H=im.size; im.paste(MAT['page'][0],(0,0,W,H)); d=ImageDraw.Draw(im); d.rectangle((0,0,W-1,H-1),outline=MAT['page'][2])
    grid(im,W//2-13,H//2-4,["#######..#...#..######....","...#.....#...#..#.........","...#.....#####..####......","...#.....#...#..#.........","...#.....#...#..######...."],{'#':INK})
    for y in(H//2+4,H//2+7): [im.putpixel((x,y),MAT['page'][2]) for x in range(6,W-6)]
def house(im):
    W,H=im.size; im.paste(MAT['page'][1],(0,0,W,H)); d=ImageDraw.Draw(im); d.rectangle((0,0,W-1,H-1),outline=MAT['page'][2]); x=W//2
    d.polygon([(x-10,H//2),(x,H//2-9),(x+10,H//2)],outline=h('B4342B'),fill=h('D65443')); d.rectangle((x-8,H//2,x+8,H//2+10),outline=INK); d.rectangle((x-2,H//2+3,x+2,H//2+7),fill=LAMP,outline=INK); d.line((3,H//2+10,W-4,H//2+10),fill=h('6E9A55'))
FW,FH=52,18
def visage(kind):
    """Two eyes on the beam, 52 by 18."""
    def f(im):
        im.paste(CLEAR,(0,0,FW,FH)); D=ImageDraw.Draw(im)
        for s,cx in((-1,12.5),(1,FW-13.5)):
            cy=8.5; ball=lambda r,c,x=0,y=0: D.ellipse((cx-r+x,cy-r+y,cx+r+x,cy+r+y),fill=c)
            if kind in('dot','mad','shout','up','big'):
                ball(8,INK); ball(7,MAT['page'][1]); x,y={'dot':(-s*1.5,0),'mad':(-s*2,1.5),'shout':(-s*1,0),'up':(0,-3),'big':(0,0)}[kind]; r=2 if kind=='big' else 4; ball(r,INK,x,y); D.rectangle((cx+x-2,cy+y-2,cx+x-1,cy+y-1),fill=MAT['page'][1])
                if kind in('mad','shout'): D.polygon([(cx-9,-1),(cx+9,-1),(cx+9,2 if s>0 else 8),(cx-9,8 if s>0 else 2)],fill=MAT['oak'][0]); D.line([(cx-8,8 if s>0 else 2),(cx+8,2 if s>0 else 8)],fill=INK,width=2)
            elif kind=='squint': D.line([(cx-6,cy),(cx+6,cy)],fill=INK,width=3); D.line([(cx-5,cy+4),(cx+5,cy+4)],fill=MAT['oak'][2])
            elif kind=='dizzy':
                ball(8,INK); ball(7,MAT['page'][1])
                for i in range(160): a=i/160*4*math.pi*s; r=6*i/160; im.putpixel((round(cx+r*math.cos(a)),round(cy+r*math.sin(a))),INK)
            elif kind=='glad': D.arc((cx-7,cy-4,cx+7,cy+10),195,345,fill=INK,width=3); D.ellipse((cx+s*7-3,cy+4,cx+s*7+3,cy+8),fill=BLUSH)
    return f
MOODS={'face':'dot','face_mad':'mad','face_shout':'shout','face_squint':'squint','face_up':'up','face_wide':'big','face_dizzy':'dizzy','face_glad':'glad'}
WHEELS={'wheel_1':(-25,-20),'wheel_2':(25,-20),'wheel_3':(-25,18),'wheel_4':(25,18)}
def press():
    def room(im):
        W,H=im.size; im.paste(h('3B2519'),(0,0,W,H)); im.paste(h('5A3A26'),(0,H-3,W,H)); im.paste(LAMP,(W-6,3,W-4,6))
    def pane(im):
        W,H=im.size; im.paste(CLEAR,(0,0,W,H))
        for i in range(4): im.putpixel((W-4-i,2+i),h('EAF3F4')); im.putpixel((W-4-i,5+i),h('EAF3F4'))
    k_eyes=lambda im: [im.paste(S1,(x,3,x+2,6)) for x in(1,5)]
    apron=lambda im: im.paste(MAT['page'][2],(1,3,5,4))
    def disc(n,x,z):
        spokes=lambda im:(im.paste(CLEAR,(0,0,*im.size)),ImageDraw.Draw(im).ellipse((0,0,17,17),fill=MAT['iron'][0],outline=MAT['iron'][2]),ImageDraw.Draw(im).ellipse((3,3,14,14),fill=MAT['oak_d'][2]),[ImageDraw.Draw(im).line(q,fill=MAT['oak'][1],width=2) for q in((3,3,14,14),(14,3,3,14),(8,2,8,15),(2,8,15,8))],ImageDraw.Draw(im).ellipse((6,6,11,11),fill=MAT['gilt'][0]))
        s=-1 if z<0 else 1
        return Bone(n,'root',(x,9,z),twin([Cube((x-9*a,9-9*b,z-2.5),(round(18*a),round(18*b),5),'iron',{},['east','west','up','down']) for a,b in((1,.44),(.89,.67),(.67,.89),(.44,1))]+[Cube((x-9,0,z-2.6),(18,18,0),'iron',{'north':spokes},['north']),Cube((x-9,0,z+2.6),(18,18,0),'iron',{'south':spokes},['south'])],'wheel'))
    def limb(n,s):
        x=37*s
        return [Bone(f'arm_{n}','body',(x,84,-10),[Cube((X(s,31,5),79,-14),(5,10,8),'iron'),Cube((x-5,79,-15),(10,10,10),'iron',lined()),Cube((x-4,66,-14),(8,14,8),'oak_d',pl('oak_d')),Cube((x-8,42.5,-19),(16,25,18),'oak',{**planks('oak',False,3)}),Cube((x-8.6,64,-19.6),(17,4,19),'gilt',GOLD),Cube((x-8.6,42,-19.6),(17,3,19),'iron',lined())]),
          Bone(f'drawer_{n}',f'arm_{n}',(x,54,-10),[Cube((x-6.6,30,-17),(13,35,14),'oak',{'north':letters,'south':letters,'east':letters,'west':letters}),Cube((x-7.4,27,-18),(15,4,16),'oak_d',{'down':front}),Cube((x-2,24,-12),(4,3,4),'gilt',GOLD)])]
    out=[Bone('root',None,Z),*[disc(n,x,z) for n,(x,z) in WHEELS.items()],
     Bone('body','root',(0,9,0),[
        *[Cube((X(s,18,14),7,-30),(14,9,58),'oak_d',planks('oak_d',True,2)) for s in(-1,1)],*[Cube((X(s,17,16),6,z),(16,11,4),'iron',lined()) for s in(-1,1) for z in(-31,25)],Cube((-19,9,-26),(38,6,8),'oak_d',pl('oak_d')),Cube((-19,9,14),(38,6,8),'oak_d',pl('oak_d')),
        # posts
        *[Cube((X(s,20,10),15,-18),(10,70,15),'oak',{**planks('oak',False,1+(s>0)),}) for s in(-1,1)],*[Cube((X(s,19,12),y,-19),(12,4,17),'gilt',GOLD) for s in(-1,1) for y in(18,78)],
        # the bed: the lower jaw
        Cube((-22,24,-30),(44,6,34),'iron',lined()),Cube((-19,15,-24),(38,9,22),'oak_d',planks('oak_d',False,4)),Cube((-17,29.4,-28),(34,1,28),'type',{'up':letters}),
        *[Cube((x-2,30,-30),(4,4,3),'type') for x in(-18,-9,0,9,18)],
        # the case with the window
        Cube((-20,24,5),(40,6,18),'oak',planks('oak',True,5)),Cube((-20,50,5),(40,14,18),'oak',planks('oak',True,6)),Cube((-20,30,5),(8,20,18),'oak',planks('oak',False,7)),Cube((12,30,5),(8,20,18),'oak',planks('oak',False,8)),Cube((-12,30,17),(24,20,6),'oak_d',{**pl('oak_d'),'north':room}),
        Cube((-22,62,4),(44,4,20),'gilt',GOLD),Cube((-14,66,8),(28,5,14),'page',{k:lambda im:(im.paste(MAT['page'][0],(0,0,*im.size)),[im.paste(MAT['page'][2],(0,y,im.size[0],y+1)) for y in range(1,im.size[1],2)]) for k in SIDES}),
        # the head
        Cube((-33,84,-26),(66,22,32),'oak',{**planks('oak',True,9)}),Cube((-35,104,-28),(70,5,36),'gilt',GOLD),Cube((-35,82,-28),(70,4,36),'oak_d',pl('oak_d')),Cube((-30,109,-24),(60,3,28),'oak_d',pl('oak_d')),Cube((-3,88,-28.4),(6,9,3),'gilt',GOLD)]),
     Bone('screw','body',(0,70,-11),[Cube((-6,60,-17),(12,26,12),'iron',{k:thread for k in SIDES}),Cube((-8,62,-19),(16,5,16),'gilt',GOLD),Cube((-5,109,-16),(10,8,10),'iron',{k:thread for k in SIDES}),Cube((-4,117,-15),(8,3,8),'gilt',GOLD)]),
     Bone('bar','screw',(0,72,-11),[Cube((-2,70,-38),(4,4,54),'oak',pl('oak')),Cube((-3,69,-41),(6,6,6),'leather'),Cube((-3,69,14),(6,6,6),'leather')]),
     Bone('plate','body',(0,60,-11),[Cube((-19,50,-27),(38,10,30),'iron',{**lined(),'down':letters}),Cube((-12,59,-21),(24,3,20),'iron',lined()),Cube((-20,49.4,-28),(40,3,32),'iron'),*[Cube((x-2,45,-28),(4,5,3),'type') for x in(-14,-5,5,14)]]),
     *[Bone(n,'body',(0,95,-27),[Cube((-FW/2,86.5,round(-26.1-.04*i,2)),(FW,FH,0),'oak',{'north':visage(k)},['north'])]) for i,(n,k) in enumerate(MOODS.items())],
     *[Bone(f'dauber_{n}','body',(27*s,110,-10),[Cube((27*s-2,110,-12),(4,10,4),'oak'),Cube((27*s-7,119,-17),(14,9,14),'leather',pl('leather')),Cube((27*s-5,126,-15),(10,4,10),'leather',pl('leather',5)),Cube((27*s-5,117,-15),(10,3,10),'leather')]) for n,s in(('left',-1),('right',1))],
     Bone('roller','body',(0,20,-36),[*[Cube((-20,20-6*b,-36-6*a),(40,round(12*b),round(12*a)),'ink',pl('ink',2)) for a,b in((1,.5),(.8,.8),(.5,1))],*[Cube((X(s,20,3),18.4,-38),(3,3,4),'gilt') for s in(-1,1)]]),
     *[Bone(f'hook_{n}','body',(22*s,24,-28),[Cube((X(s,21,2),18,-38),(2,8,12),'iron')]) for n,s in(('left',-1),('right',1))],
     Bone('tab','body',(28,18,-4),[Cube((30,17,-12),(12,2,16),'scarlet',all_of('book_cloth')),Cube((-10,17.5,-9),(41,1,6),'scarlet'),Cube((41,16,-13),(4,4,18),'trim',{k:moulding for k in ALL})]),
     Bone('sheet','body',(0,31,-14),[Cube((-15,30.6,-27),(30,0,26),'page',{'up':words},['up'])]),
     Bone('print','body',(0,31,-14),[Cube((-15,31,-27),(30,0,26),'page',{'up':house},['up']),Cube((-15,30.6,-27),(30,0,26),'page',{'down':lambda im: im.paste(MAT['page'][2],(0,0,*im.size))},['down'])]),
     Bone('door','body',(-13,40,4),[Cube((-14,48,2),(28,3,3),'gilt',GOLD),Cube((-14,29,2),(28,3,3),'gilt',GOLD),Cube((-14,32,2),(3,16,3),'gilt',GOLD),Cube((11,32,2),(3,16,3),'gilt',GOLD),Cube((-11,32,3.4),(22,16,0),'page',{'north':pane,'south':pane},['north','south'])]),
     Bone('keeper','body',(0,30,11),[Cube((-3.5,32,9),(7,9,4),'keeper',{'north':k_eyes}),Cube((-2.5,41,10),(5,2,3),'keeper'),Cube((-4.5,33,9.5),(9,5,3),'keeper'),Cube((-3,32,8.4),(6,4,1),'page',{'north':apron}),Cube((-3,30,9.2),(3,2,3),'keeper'),Cube((0,30,9.2),(3,2,3),'keeper')]),
     Bone('keeper_arm_left','keeper',(-4.4,37.5,11),[Cube((-5.9,33,10),(2,5,2),'keeper')]),Bone('keeper_arm_right','keeper',(4.4,37.5,11),[Cube((3.9,33,10),(2,5,2),'keeper')]),
     *limb('left',-1),*limb('right',1),
     # Everything it is told to print goes in at the top.
     Bone('box_1','body',(0,110,-10),[Cube((-15,110,-24),(30,6,28),'plate',P),Cube((-20,116,-30),(40,13,4),'plate',{**PANEL,'north':lambda im: lamp(im,14,6)}),Cube((-20,116,6),(40,13,4),'plate',PANEL),*[Cube((X(s,16,4),116,-26),(4,13,32),'plate',PANEL) for s in(-1,1)],*[Cube((X(s,26,4),100,-18),(4,14,16),'steel') for s in(-1,1)],*[Cube((X(s,14,14),112,-14),(14,3,8),'steel') for s in(-1,1)],Cube((-12,118,-22),(24,9,22),'page',{**{k:order for k in SIDES},'up':order})]),
     Bone('box_2','body',(0,40,1),[Cube((-17,28,-2),(34,5,3),'plate',P),Cube((-17,47,-2),(34,5,3),'plate',P),*[Cube((x,32,-1.6),(3,16,2),'plate',P) for x in(-16,-10,-4,2,8,13)],*[Cube((X(s,15,4),y,-3),(4,4,9),'steel') for s in(-1,1) for y in(28,47)]]),
     Bone('box_3','body',(0,74,-20),[Cube((-10,64,-24),(20,16,8),'plate',{**P,'north':lambda im:(lamp(im,8,4),im.paste(S1,(9,11,11,14)))}),*[Cube((X(s,6.4,4),72,-21),(4,8,22),'steel') for s in(-1,1)],Cube((-10,74,-1),(20,4,5),'steel')])]
    return out
# ---- Animations ---------------------------------------------------------------------------------------------------------
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def body(x=0,y=0,z=0,pos=Z,sc=ON): return {'body':((x,y,z),pos,sc)}
def plate(y=0,turn=None,tilt=(0,0)):
    """The plate that far up or down, and the screw turned as much as that takes."""
    t=-y*14 if turn is None else turn; return {'plate':((tilt[0],0,tilt[1]),(0,y,0)),'screw':((0,t,0),(0,min(0,y)*.5,0))}
def drawers(l=0,r=None): r=l if r is None else r; return {'drawer_left':(None,(0,-l,0)),'drawer_right':(None,(0,-r,0))}
def wheels(a): return {n:((0,0,a),) for n in WHEELS}
def daub(x=0,z=0): return {'dauber_left':((x,0,z),),'dauber_right':((x,0,-z),)}
def keeper(pos=Z,rot=Z,l=Z,r=Z): return {'keeper':(rot,pos),'keeper_arm_left':(l,),'keeper_arm_right':(r,)}
def door(a): return {'door':((0,a,0),)}
def tab(x): return {'tab':(None,(x,0,0))}
def sheet(which='sheet',pos=Z,rot=Z): return {n:((rot,pos,ON) if n==which else (None,None,OFF)) for n in('sheet','print')}
def rolls(a=0,pos=Z,on=True): return {'roller':((a,0,0),pos,ON if on else OFF)}
def off(a=0,b=0,c=0): return {'box_1':((a,0,b*.4),(0,abs(a)*.12,0)),'box_2':((b,0,0),(0,0,-abs(b)*.05)),'box_3':((c*.4,0,c),(0,0,-abs(c)*.06))}
REST=up(arms(6,8),plate(0,0),drawers(0),wheels(0),daub(),sheet(),rolls(),tab(0),off(),keeper(),door(0))
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add; pi=math.pi; sn=math.sin
    knock=lambda a,b:keeper(Z,Z,(a,0,0),(b,0,0))
    # The plate goes up and down as if it chewed.
    calm=lambda t,k=1:(lambda w:up(body(.8*sn(w)*k),plate(-2+2.6*sn(w)),arms(6+3*sn(w+.7),8+2*sn(w)),drawers(1+1.5*sn(w-1)),daub(3*sn(w),2*sn(w+1)),knock(70+20*sn(2*w),70-20*sn(2*w))))(2*pi*t)
    A('idle',2.4,'loop',[(round(.2*i,2),calm(i/12)) for i in range(13)],[('face',0),('face_squint',1.9),('face',2.05)])
    # On its rail, sideways: the wheels a whole turn, everything loose a little behind.
    roll=lambda t,k=1:(lambda w:up(body(0,0,2.4*sn(2*w)*k,(0,.8*abs(sn(4*w)),0)),wheels(-360*t),plate(-1+1.4*sn(4*w)),arms(10+4*sn(2*w),14+8*sn(2*w+1)),drawers(2+2*sn(4*w)),daub(0,8*sn(2*w+1)),{'roller':((90*sn(w),0,0),)}))(2*pi*t)
    A('move',1,'loop',[(round(.05*i,2),roll(i/20)) for i in range(21)],[('face',0)])
    asleep=up(body(-3),plate(-14),arms(0,2),daub(30,10))
    A('spawn',2,'once',[(0,up(asleep,root(sc=(.01,)*3))),(.2,up(asleep,root(Z,Z,(1.03,.96,1.03))),Q),(.3,asleep,S),(.6,asleep),(.75,up(asleep,plate(-11)),S),(.85,asleep,IN),(1.15,up(body(5),plate(12),arms(150,14),drawers(16),daub(-20,-10)),OUT),(1.35,up(body(5,0,1),plate(12),arms(154,12),drawers(17),daub(-16,-8))),(1.5,up(body(-6,0,0,(0,-1,0),(1.03,.95,1.03)),plate(-16),arms(20,34),drawers(4),daub(20,10)),IN),(1.65,up(body(-4),plate(-14),arms(16,26),drawers(2))),(2,calm(0),S)],[('face_squint',0),('face_wide',.75),('face_shout',1.1),('face_mad',1.5)])
    # One arm reads the case, the plate goes all the way up, and then it says it.
    high=lambda s=0:up(body(6,0,s),plate(14),arm('right',62,12,-18),arm('left',30,26),drawers(4,14),daub(-10,-6+3*s))
    A('telegraph_capital',1.2,'hold',[(0,calm(0)),(.15,up(body(-2),plate(-4),arms(16,14)),S),(.75,high(),S),*[(round(.85+.05*n,2),high((-1)**n)) for n in range(7)],(1.2,up(high(),plate(16)))],[('face',0),('face_up',.25),('face_mad',.8)])
    down=up(body(-8,0,0,(0,-1,-2),(1.04,.95,1.04)),plate(-17),arms(26,30),drawers(12),daub(24,12))
    A('attack_capital',.6,'once',[(0,up(high(),plate(16))),(.1,down,IN),(.2,up(down,body(-7,0,0,(0,0,-1),(1.01,.98,1.01)))),(.35,up(body(-2),plate(-10),arms(14,16),drawers(6)),S),(.6,calm(0),S)],[('face_shout',0),('face',.4)])
    grab=lambda s=0:up(body(-9,0,s),plate(4),arms(48,2,-20),drawers(12),rolls(40*s,(0,2+s,-2)),daub(10,4))
    A('telegraph_roller',1.1,'hold',[(0,calm(0)),(.35,grab(),S),*[(round(.45+.1*n,2),grab((-1)**n),S) for n in range(4)],(.9,up(body(8),plate(8),arms(26,8,-10),drawers(6),rolls(-60,(0,9,-2))),S),(1.1,up(body(10),plate(9),arms(22,8,-10),drawers(6),rolls(-80,(0,11,-2))))],[('face',0),('face_mad',.3)])
    A('attack_roller',.8,'once',[(0,up(body(10),plate(9),arms(22,8,-10),drawers(6),rolls(-80,(0,11,-2)))),(.1,up(body(-12,0,0,(0,0,-3)),plate(-4),arms(88,6,-8),drawers(16),rolls(200,(0,-.8,-26))),IN),(.15,up(body(-12,0,0,(0,0,-3)),plate(-4),arms(86,8,-8),drawers(16),rolls(260,(0,-3,-40),False))),(.35,up(body(-9,0,0,(0,0,-2)),plate(-2),arms(70,14),drawers(12),rolls(0,(0,-4,0),False)),S),(.55,up(body(-2),arms(30,12),drawers(6),rolls(0,(0,-6,0),False)),S),(.65,up(body(1),arms(20,10),drawers(3),rolls(0,(0,1,0))),OUT),(.8,calm(0),S)],[('face_shout',0),('face',.4)])
    # The ink balls, dipped and shaken.
    dab=lambda s=0:up(body(3,0,3*s),plate(3),arms(150+4*s,2),drawers(6+3*s),daub(14*s,-22+4*s))
    A('telegraph_stops',1,'hold',[(0,calm(0)),(.35,dab(),OUT),*[(round(.4+.1*n,2),dab((-1)**n),S) for n in range(6)],(1,dab(1.2),S)],[('face',0),('face_squint',.35),('face_mad',.75)])
    flick=[]
    for n in range(3): flick+=[(round(.05+.15*n,2),up(body(-6,(-1)**n*6),plate(-3),arm('left',60 if n%2 else 120,20),arm('right',120 if n%2 else 60,20),drawers(14 if n%2 else 6,6 if n%2 else 14),daub(40,16)),IN),(round(.15+.15*n,2),up(dab(),body(0)),S)]
    A('attack_stops',.8,'once',[(0,dab(1.2)),*flick,(.8,calm(0),S)],[('face_shout',0),('face',.55)])
    # It takes its own tab, and pulls, and it is a heavy page.
    reach=lambda k=0,s=0:up(body(-2,8,-8-3*k+s,(0,0,0)),plate(2+2*k),arm('right',10,16+20*k+2*s),arm('left',30+30*k,20+20*k),drawers(0,14),tab(2+14*k+s),daub(0,8*k+3*s))
    A('telegraph_page',2,'hold',[(0,calm(0)),(.4,reach(-.1),S),(.5,reach(0)),*[(round(.6+.1*n,2),reach((n+1)/14,(-1)**n)) for n in range(13)],(1.9,reach(1)),(2,reach(1.05))],[('face',0),('face_up',.2),('face_squint',.55),('face_mad',1.6)])
    A('attack_page',.8,'once',[(0,reach(1.05)),(.1,up(body(-4,-10,12),plate(-6),arm('right',60,96),arm('left',20,4),drawers(0,18),tab(26),daub(0,-20)),Q),(.3,up(body(-3,-8,9),plate(-4),arm('right',70,90),arm('left',20,6),drawers(0,14),tab(24)),S),(.5,up(body(0),arm('right',30,30),tab(3)),S),(.8,calm(0),S)],[('face_shout',0),('face',.5)])
    strain=lambda s:up(body(0,0,1.2*s),plate(-6+2*s,30*s),arms(108,6),drawers(1),off(2*s,2*s,6*s),daub(4*s,4*s))
    A('strain',1,'loop',[(round(.05*i,2),strain((-1)**i)) for i in range(21)],[('face_squint',0)])
    # Its own capital, on its own head.
    def open_(t,k=1): w=2*pi*t; return up(body(11+1.5*sn(w),0,5*sn(w),(0,0,2)),plate(16+1.5*sn(2*w),200+30*sn(w),(-12+3*sn(2*w),6*sn(w))),arms(-6+6*sn(w),18+6*sn(w+1)),drawers(17+2*sn(2*w)),daub(-30+6*sn(2*w),20*sn(w)),keeper(Z,Z,(0,0,-130-20*sn(4*w)),(0,0,130+20*sn(4*w))))
    A('yanked',.6,'hold',[(0,calm(0)),(.1,up(body(-14,0,0,(0,-3,0),(1.06,.88,1.06)),plate(-17),arms(40,50),drawers(18),daub(50,30)),IN),(.25,up(body(14,0,-4,(0,1,2)),plate(20,260,(-18,-6)),arms(60,60),drawers(20),daub(-40,-20)),OUT),(.6,open_(0),S)],[('face_wide',0),('face_dizzy',.3)])
    A('stunned',2,'loop',[(round(.1*i,2),open_(i/20)) for i in range(21)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,open_(0)),*[(round(.05*n,2),up(open_(n/20),off((-1)**n*n*.5,(-1)**n*n*.6,(-1)**n*n))) for n in range(1,18)],(1,up(body(8,0,0,(0,2,0),(.98,1.05,.98)),plate(14),arms(150,30),drawers(16),off(-60,-70,60),daub(-20)),Q),(1.15,up(body(-8,0,0,(0,-1,0),(1.04,.94,1.04)),plate(-17),arms(24,40),drawers(8),off()),IN),(1.3,up(body(2),plate(-12),arms(14,20),drawers(3)),S),(1.5,calm(0),S)],[('face_dizzy',0),('face_shout',.9),('face_mad',1.2)])
    M.out['hurt']=HURT
    none={'keeper':(None,None,OFF)}
    glee=lambda t:(lambda w:up(body(2*sn(2*w),0,5*sn(w),(0,1.5*abs(sn(w)),0)),plate(4+5*sn(2*w)),arms(120+20*sn(2*w),24+8*sn(w)),drawers(8+6*sn(2*w)),daub(0,16*sn(2*w)),wheels(20*sn(w)),sheet('print',Z),door(115),none))(2*pi*t)
    # One sheet, with nothing on it about any end.
    slow=lambda y,s=0:up(body(-2-y*.05,0,s),plate(y),arms(14,10),drawers(2),sheet('sheet'))
    hold=lambda k,w=0:up(body(-7,0,0),plate(4),arm('right',66,-11,-6),arm('left',66,-11,-6),drawers(12),sheet('print',(0,30*k+w,-30*k),(-62*k,0,0)),door(0))
    D=lambda a,s:up(s,door(a)); K=lambda z,y,rot=Z,l=Z,r=Z:keeper((0,y,z),rot,l,r)
    A('freed',5,'once',[(0,calm(0)),(.3,up(body(2),plate(2),arms(10,14)),S),(.6,slow(4),S),(1.2,slow(-16),S),(1.5,slow(-17,.6)),(1.55,up(slow(-17),sheet('print'))),(2,up(slow(8),sheet('print')),S),(2.2,up(slow(10),sheet('print',(0,2,-4))),S),(2.6,hold(1),S),(2.75,hold(1,2),S),(2.9,hold(1),S),
        (3.2,up(hold(1),door(115),K(0,0,Z,(0,0,-60),(0,0,60))),S),(3.45,up(hold(1),door(115),K(-10,3,Z,(0,0,-100),(0,0,100))),Q),(3.6,up(hold(1),door(115),K(-24,1)),S),(3.75,up(hold(1),door(115),K(-38,6,Z,(0,0,-120),(0,0,120))),Q),(4.05,up(hold(1),door(115),K(-58,-24,Z,(0,0,-150),(0,0,150))),IN),(4.15,up(hold(1),door(115),K(-58,-24)),S),(4.4,up(hold(1),door(115),K(-58,-24,(0,180,0))),S),(4.6,up(hold(1,2),door(115),K(-58,-24,(0,180,0),Z,(0,0,150))),S),(4.8,up(hold(1),door(115),K(-58,-24,(0,180,0),Z,(0,0,120))),S),(5,up(glee(0),K(-58,-24,(0,180,0))),S)],
        [('face',0),('face_squint',.7),('face_up',1.9),('face_glad',2.6)])
    A('happy',2.4,'loop',[(round(.1*i,2),glee(i/24)) for i in range(25)],[('face_glad',0)])
    # With a player at the window (FINALE 3).
    seat=up(door(115),none,sheet('print'))
    def W(n,t,loop,keys,face='face_glad'): A(n,t,loop,[(k[0],up(k[1],seat),*k[2:]) for k in keys],[(face,0)])
    W('drive_idle',2,'loop',[(round(.25*i,2),calm(i/8)) for i in range(9)])
    stomp=lambda t:(lambda w:up(body(-3+1.5*sn(4*w),3*sn(2*w),4*sn(2*w),(0,2*abs(sn(2*w)),0)),plate(2*sn(4*w)),wheels(0),arm('left',20+34*sn(2*w),12),arm('right',20-34*sn(2*w),12),drawers(6+4*sn(2*w),6-4*sn(2*w)),daub(6*sn(4*w),8*sn(2*w))))(2*pi*t)
    W('drive_walk',1,'loop',[(round(.05*i,2),stomp(i/20)) for i in range(21)])
    W('drive_punch',.5,'once',[(0,calm(0)),(.1,up(body(6,-26),arm('right',20,26),arm('left',40,14),drawers(6,0)),Q),(.15,up(body(-10,24,0,(0,0,-3)),plate(-8),arm('right',94,2,-12),arm('left',-24,20),drawers(2,24)),IN),(.25,up(body(-9,20,0,(0,0,-2)),plate(-6),arm('right',90,2,-10),arm('left',-20,18),drawers(2,20))),(.5,calm(0),S)],'face_mad')
    W('drive_jump',1,'once',[(0,calm(0)),(.15,up(body(-5,0,0,(0,-2,0),(1.06,.9,1.06)),plate(-14),arms(-30,14)),S),(.3,up(body(5,0,0,(0,2,0),(.97,1.05,.97)),plate(12),arms(140,24),drawers(14),daub(-20,-10)),Q),(.65,up(body(0,0,0,(0,2,0)),plate(14),arms(110,40),drawers(12),daub(-26,-14))),(.75,up(body(-6,0,0,(0,-2,0),(1.08,.88,1.08)),plate(-17),arms(36,46),drawers(4),daub(30,20)),IN),(1,calm(0),S)])
    # Its charge is the roller.
    run=lambda i:up(body(-14,0,1.2*(-1)**i,(0,0,-2)),plate(-6+(-1)**i),arms(56,2,-16),drawers(16),rolls(-90*i,(0,-3,-10)),wheels(0),daub(30+4*(-1)**i,6))
    W('drive_charge',.4,'loop',[(round(.05*i,2),run(i)) for i in range(9)],'face_mad')
    A('death',.6,'hold',[(0,root()),(.1,root(sc=(1.08,)*3),Q),(.6,root(sc=OFF),IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': b=whole(press()); deliver_shared('ghostwriter',b,plant(b,moves(),skip=(*WHEELS,'roller','keeper','keeper_arm_left','keeper_arm_right')),[4,6,3],(1024,512),lit=(LAMP,))
