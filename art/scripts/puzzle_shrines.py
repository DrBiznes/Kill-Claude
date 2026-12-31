"""The shrines of a run as puzzle blocks (docs/CHESTS.md 5a, 5b): mystery box, hammer, reels, dice, gong, and the Copy Press.
The mountain is puzzle_models.py's.

    python3 art/scripts/puzzle_shrines.py      needs Pillow

Midnight blocks with ivory caps, held by Claude's wax star. Shut is dark seams, light in the seams is work being done.
Times that code has to know: the blows of `strike` on the hammer (every 0.4 s, four of them), the reels of `pull` (the last stops
at 2.7 s of 4), the hit of `ring` (0.55 s). The weapon lies on the anvil 19 px up and 4 px to the front, the item of the press
floats 19 px up and 2 px to the front.
Left is +x, which is on your left as you stand before it.
"""
from puzzle_models import *
from puzzle_models import block, seal, cube, panel, PANEL, NONE_, WHOLE
from shrine_models import ASK, BIGASK, ARROW, ICONS, frame, rim_, sign, BRONZE, thin

for n in ('cream','teal','red'): MAT['beam_'+n]=(GLOWS[n],)*5
MAT['ember']=(GLOWS['red'],)*5
DARK=all_(fill(NIGHT[0]))
def lit(o,sz,glow='blue'): return cube(o,sz,'beam' if glow=='blue' else 'beam_'+glow)
def void(o,sz): return cube(o,sz,'void',DARK)
def night_(o,sz,**paint): return cube(o,sz,'night',{**PANEL,**paint})
def glyph(rows,glow,x0=None,y0=None): return both(panel(),art(rows,{'#':GLOWS[glow],'o':WHITE},x0,y0))
def four(w,h_,d,y,cz=0,cap=3,low=True):
    """Four blocks in a square round (0, cz), half a pixel off the middle, as (sx, sz, cubes)."""
    return [(sx,sz,block((.5 if sx>0 else -w-.5, y, cz+(.5 if sz>0 else -d-.5)),(w,h_,d),(sx,-1 if low else 1,sz),cap=cap)) for sx in(-1,1) for sz in(-1,1)]
SEALS=(('seal_left',1),('seal_right',-1))
def seals(at,scale=WHOLE): return {'lock':(None,None,WHOLE),**{n:(Z,(s*at[0],at[1],at[2]),scale) for n,s in SEALS}}
def beat(L,*ts):
    """The seal swells for a moment at these times, or it would look painted on. Whole, because halves that grow by themselves overlap and flicker."""
    keys=[(0,WHOLE)]
    for t in ts: keys+=[(t,WHOLE),(round(t+.15,2),(1.12,1.12,1),Q),(round(t+.4,2),WHOLE,S)]
    return {'lock':{'scale':keys+[(L,WHOLE)]}}
def flash(L,*spans):
    """Light that is on from a to b, for each span."""
    k=[(0,NONE_)]
    for a,b in spans: k+=[(a,NONE_),(round(a+.05,2),WHOLE)]+([(round(b-.1,2),WHOLE)] if b-a>.2 else [])+[(b,NONE_)]
    return {'scale':k+([(L,NONE_)] if k[-1][0]<L else [])}

# ---- The mystery box, 36 x 37 x 23: a wide stack with a question mark that floats on it -----------------------------------

FRONT_ASK=['.#####.','##...##','.....##','...###.','..##...','.......','..##...']
def box_():
    bones=[Bone('root',None,Z),Bone('body','root',Z,[]),Bone('lid','root',(0,15.5,10.5),[])]
    for n,s in(('half_left',1),('half_right',-1)): bones.append(Bone(n,'body',Z,[]))
    for n,s in(('lid_left',1),('lid_right',-1)): bones.append(Bone(n,'lid',(s*9,15.5,0),[]))
    by={b.n:b for b in bones}
    for sx,sz,c in four(17,15,10,0,cap=4): by['half_left' if sx>0 else 'half_right'].c+=c
    for sx,sz,c in four(17,8,10,15.5,cap=3,low=False): by['lid_left' if sx>0 else 'lid_right'].c+=c
    core=(0,.5,0)
    bones+=[Bone('dark','body',core,[void((-16,1,-9.5),(32,21,19))]),Bone('light','body',core,[lit((-16.5,.5,-10),(33,22,20))])]
    for i,s in((1,-1),(2,1)):
        half='half_left' if s>0 else 'half_right'; x=8 if s>0 else -17
        bones.append(Bone(f'ask_{i}',half,(x+4.5,6.4,-11),[cube((x,.9,-11.6),(9,11,1),'gold2',{**M(GOLD),'north':sign(FRONT_ASK,'blue')})]))
    # Six bulbs in two turns, over the plates.
    for i in(0,1): bones.append(Bone(f'bulbs_{i+1}','body',(0,13.4,-11),[cube((x,12.4,-11.4),(2,2,1),'bulb') for x in((-17,-9.5,11.7) if i==0 else (-13.3,8,15.4))]))
    side=both(panel(),art(BIGASK,{'#':GLOWS['cream']}))
    caps=[cube((x,y,z),(2,2,2),'gold2',M(GOLD),grow=.25) for x in(-6.5,4.5) for y in(24,35) for z in(-6.5,4.5)]
    bones.append(Bone('ask','root',(0,30.5,0),[cube((-6.5,24,-6.5),(13,13,13),'night',{**PANEL,**all_(side,SIDES)}),*caps]))
    bones+=seal('body',0,15.2,-10.9)
    return bones
def box_anims():
    up=(98,0,0); SUNK=(.96,.677,.96); DIM=(1,1,.1)
    on={k:(None,None,WHOLE) for k in('ask_1','ask_2','bulbs_1','bulbs_2')}
    def pose(open_):
        s=1 if open_ else 0
        return {**on,'lid':up if open_ else Z,'half_left':(None,(s*.8,0,0)),'half_right':(None,(-s*.8,0,0)),'lid_left':(Z,(s*1.5,0,0)),'lid_right':(Z,(-s*1.5,0,0)),
            'ask':((0,45,0),(0,14 if open_ else 0,0),NONE_ if open_ else WHOLE),'light':(None,None,SUNK if open_ else NONE_),'dark':(None,None,SUNK if open_ else WHOLE),
            **seals((9,-9,-4) if open_ else Z,NONE_ if open_ else WHOLE)}
    r=Rig(shut=pose(False),open=pose(True))
    def chase(L,step):
        A,B=[],[]
        for i in range(round(L/step)):
            t=round(i*step,2); e=round(t+step-.05,2)
            for out,lit_ in((A,i%2==0),(B,i%2==1)): out+=[(t,WHOLE if lit_ else DIM),(e,WHOLE if lit_ else DIM)]
        return {'bulbs_1':{'scale':A+[(L,WHOLE)]},'bulbs_2':{'scale':B+[(L,DIM)]}}
    pulse=lambda t0,L: {'scale':[(0,WHOLE),(t0,WHOLE),(round(t0+.15,2),(1.14,1.14,1),Q),(round(t0+.4,2),WHOLE,S),(L,WHOLE)]}
    halves=lambda s: {'position':[(0,Z),(.05,(s*.8,0,-.8),Q),(.25,(s*7,2,-5),Q),(.45,(s*9,-9,-4),IN),(.5,(s*9,-9,-4))],'rotation':[(0,Z),(.45,(0,0,s*140),Q),(.5,(0,0,s*140))],
        'scale':[(0,WHOLE),(.35,WHOLE),(.45,NONE_),(.5,NONE_)]}
    # Something in it wants out: the upper blocks hop, and light shows for a moment.
    idle={**chase(4,.5),'ask_1':pulse(.5,4),'ask_2':pulse(1.5,4),'lid':{'rotation':[(0,Z),(2.6,Z),(2.7,(4,0,0),Q),(2.8,Z,IN),(2.85,(2.5,0,0),Q),(2.95,Z,IN),(4,Z)]},'light':flash(4,(2.6,3)),
        'ask':{'rotation':[(0,(0,45,0)),(4,(0,405,0))],'position':[(0,(0,1,0)),(1,(0,2,0),S),(2,(0,1,0),S),(2.6,(0,1,0)),(2.75,(0,3.5,0),Q),(3,(0,1,0),IN),(4,(0,1,0))]},**beat(4,.9)}
    return {'idle':r.anim(4,'loop','shut','shut',idle),
     'open':r.anim(.5,'hold','shut','open',{'lid':{'rotation':[(0,Z),(.1,(-2,0,0)),(.3,(114,0,0),IN),(.4,(92,0,0),S),(.5,up,S)]},'seal_left':halves(1),'seal_right':halves(-1),
        'light':{'scale':[(0,WHOLE),(.1,WHOLE),(.2,SUNK,Q),(.5,SUNK)]},'dark':{'scale':[(0,WHOLE),(.1,WHOLE),(.2,SUNK,Q),(.5,SUNK)]},
        'ask':{'position':[(0,(0,1,0)),(.1,(0,-.4,0)),(.3,(0,14,0),Q),(.5,(0,14,0))],'rotation':[(0,(0,45,0)),(.5,(0,405,0))],'scale':[(0,WHOLE),(.15,WHOLE),(.3,NONE_,IN),(.5,NONE_)]},
        'root':{'position':[(0,Z),(.1,Z),(.25,(0,2,0),Q),(.4,Z,IN),(.5,Z)]}}),
     'opened':r.anim(1,'loop','open','open',{**chase(1,.1),'lid':{'rotation':wag(1,up,(94,0,0))},'ask_1':pulse(.05,1),'ask_2':pulse(.55,1)}),
     'close':r.anim(.4,'hold','open','shut',{'lid':{'rotation':[(0,up),(.25,Z,IN),(.3,(7,0,0),Q),(.4,Z,IN)]},'light':{'scale':[(0,SUNK),(.2,SUNK),(.25,WHOLE),(.35,WHOLE),(.4,NONE_)]},'dark':{'scale':[(0,SUNK),(.2,SUNK),(.25,WHOLE),(.4,WHOLE)]},
        # A new seal goes on.
        **{n:{'position':hold(Z,0,.4),'rotation':hold(Z,0,.4),'scale':[(0,NONE_),(.2,NONE_),(.25,WHOLE),(.4,WHOLE)]} for n,_ in SEALS},'lock':{'scale':[(0,WHOLE),(.25,(1.4,1.4,1)),(.4,WHOLE,Q)]},
        'ask':{'position':[(0,(0,14,0)),(.4,(0,1,0),IN)],'scale':[(0,NONE_),(.2,NONE_),(.4,WHOLE,Q)]}})}

# ---- The hammer, 24 x 41 x 22: seen from the side, over an anvil --------------------------------------------------------

def hammer():
    bones=[Bone('root',None,Z),Bone('body','root',Z,[void((-10.5,1,-10.5),(21,9,19))]),Bone('light','body',(0,5.5,-1),[lit((-11,.5,-11),(22,10,20),'cream')])]
    for i,(sx,sz,c) in enumerate(four(11,11,10,0,-1)): bones.append(Bone(f'block_{i+1}','body',(sx*6,0,sz*5.5-1),c))
    iron=lambda o,sz: bar(o,sz,IRON)
    bones+=[Bone('anvil','body',(0,11,-4),[iron((-5,10.5,-8),(10,2,8)),iron((-3,12.5,-7),(6,2,6)),iron((-8,14.5,-9),(15,4,10)),iron((-11,15.5,-6),(3,2,4))]),
     Bone('post','body',Z,[night_((8,11,-7),(4,8,6)),night_((8,19.3,-7),(4,9,6)),bar((7.5,28.3,-7.5),(5,2,7),IVORY),bar((7.5,11,-7.5),(5,1,7),IVORY),bar((8.5,24.5,-7.8),(3,3,1),GOLD),bar((8.5,24.5,-1.2),(3,3,1),GOLD)]),
     Bone('arm','body',(10,26,-4),[bar((3,25,-5),(6,2,2),GOLD)]),
     # A block with an arrow up on it, between two bands.
     Bone('head','arm',(0,26,-4),[night_((-4.5,22.6,-9),(9,9,10),north=glyph(ARROW,'cream'),south=glyph(ARROW,'cream')),bar((-5,20,-9.5),(10,3,11),IVORY),bar((-5,31,-9.5),(10,2,11),IVORY)]),
     Bone('spark','body',(0,19,-4),[cube((x,18.6,z),(1,2,1),'bulb') for x,z in((-8,-8),(5,-9),(-7,0),(6,0),(0,-10))])]
    return bones+seal('body',0,6.4,-11.9)
def hammer_anims():
    up,hi=(0,0,-38),(0,0,-50); n4=[f'block_{i}' for i in range(1,5)]; side=[(-1,-1),(-1,1),(1,-1),(1,1)]
    r=Rig(shut={'arm':up,'spark':(None,None,NONE_),'light':(None,None,NONE_),'anvil':(None,None,WHOLE),'head':(None,None,WHOLE),**{n:(None,Z) for n in n4},**seals(Z)})
    blows=(.4,.8,1.2,1.6)
    arm=[(0,up),(.2,hi,S)]; spark=[(0,NONE_)]; anvil=[(0,WHOLE)]; head=[(0,WHOLE)]
    for t in blows:
        arm+=[(t,Z,IN)]+([(round(t+.05,2),(0,0,-14),Q),(round(t+.2,2),hi,S)] if t<1.6 else [])
        spark+=[(round(t-.05,2),NONE_),(t,WHOLE),(round(t+.1,2),(1.5,2.2,1.5),Q),(round(t+.15,2),NONE_)]
        for out,big in((anvil,(1.06,.9,1.06)),(head,(1.08,.9,1.08))): out+=[(round(t-.05,2),WHOLE),(t,big),(round(t+.1,2),WHOLE,S)]
    arm+=[(1.75,(0,0,-6)),(2,up,S)]
    for k,v in((spark,NONE_),(anvil,WHOLE),(head,WHOLE)): k.append((2,v))
    def knock_(sx,sz,far):
        """Every blow drives the blocks apart a little further, and the last one sets them."""
        k=[(0,Z)]; at=0
        for i,t in enumerate(blows):
            k+=[(round(t-.05,2),(sx*at,0,sz*at)),(t,(sx*(at+far),0,sz*(at+far)),Q)]; at=.25*(i+1) if i<3 else 0
            k.append((round(t+.15,2),(sx*at,0,sz*at),S))
        return {'position':k+[(2,Z)]}
    wax=lambda s: {'position':[(t,(p[0] if s>0 else -p[0],0,0),*e) for t,p,*e in knock_(1,0,.8)['position']]}
    return {'idle':r.anim(3,'loop','shut','shut',{'arm':{'rotation':wag(3,up,(0,0,-41))},**beat(3,1.4)}),
     'strike':r.anim(2,'once','shut','shut',{'arm':{'rotation':arm},'spark':{'scale':spark},'anvil':{'scale':anvil},'head':{'scale':head},'light':flash(2,(.4,1.9)),
        **{n:knock_(sx,sz,.9) for n,(sx,sz) in zip(n4,side)},**{n:wax(s) for n,s in SEALS}})}

# ---- The reels, 26 x 40 x 20: three pictures behind bars, a lever, the seal for a sign -------------------------------------

def reels():
    icon=lambda i: both(fill(IVORY[3]),art(ICONS[i%4][0],{'#':ICONS[i%4][1]}))
    def reel(n,x,k): return Bone(n,'body',(x+3,20,-3),[cube((x,16,-7),(6,8,8),'ivory2',{'north':icon(k),'up':icon(k+1),'south':icon(k+2),'down':icon(k+3),'east':fill(GOLD[1]),'west':fill(GOLD[1])})])
    body=[c for *_,q in four(11,12,9,0) for c in q]+[void((-11,1,-9),(22,10,18)),night_((-9,13,0),(18,15,9)),bar((-11,12,-9),(22,1,18),GOLD)]
    for x in(-12,9): body+=[night_((x,13,-8.5),(3,7,17)),night_((x,20.5,-8.5),(3,8,17)),bar((x,13,-9.5),(3,15,1),IVORY)]
    body+=[bar((-9,26,-9),(18,2,9),IVORY),bar((-9,13,-9.2),(18,2,3),IVORY)]+[bar((x,15,-9.4),(1,11,1),GOLD) for x in(-3.5,2.5)]
    body.append(cube((-5.5,1,-10.4),(11,9,1),'gold2',{**M(GOLD),'north':sign(ASK,'blue')}))
    crown=[Bone('crown','body',(0,28.5,-1),[void((-11.5,29,-8.5),(23,6,15))]),Bone('light','crown',(0,32.5,-1),[lit((-12,29,-9),(24,7,16))])]
    for n,s in(('crown_left',1),('crown_right',-1)): crown.append(Bone(n,'crown',(s*6.5,32.5,-1),block((.5 if s>0 else -12.5,28.5,-9.5),(12,8,17),(s,1,-1))))
    return [Bone('root',None,Z),Bone('body','root',Z,body),reel('reel_1',3,0),reel('reel_2',-3,1),reel('reel_3',-9,2),*crown,
     Bone('lever','body',(-12.5,16,-1),[bar((-13.6,14,-3),(2,4,4),GOLD),bar((-13.2,18,-1.5),(1,11,1),IRON),cube((-14.2,28,-2.5),(3,3,3),'red2',all_(metal(RED)))])]+seal('crown',0,32.8,-9.9)
def reels_anims():
    r=Rig(shut={'lever':Z,'crown':(None,None,WHOLE),'light':(None,None,NONE_),'crown_left':(None,Z),'crown_right':(None,Z),**{f'reel_{i}':Z for i in(1,2,3)},**seals(Z)})
    def spin(stop,turns): d=-360*turns; return {'rotation':[(0,Z),(.25,Z),(.45,(-120,0,0),IN),(round(stop-.5,2),(d+110,0,0)),(round(stop-.1,2),(d-14,0,0),Q),(stop,(d,0,0),S),(4,(d,0,0))]}
    # When the last one stops the crown springs apart and is lit from inside, then it shuts again.
    apart=lambda s,far: {'position':[(0,Z),(2.65,Z),(2.8,(s*far,0,0),Q)]+[(round(2.8+.1*i,2),(s*(far-(.5 if i%2 else 0)),0,0)) for i in range(1,8)]+[(3.7,Z,IN),(4,Z)]}
    blink=[(0,NONE_),(2.65,NONE_),(2.7,WHOLE),(3.65,WHOLE),(3.7,NONE_),(4,NONE_)]
    return {'idle':r.anim(4,'loop','shut','shut',{'lever':{'rotation':[(0,Z),(2,Z),(2.1,(-7,0,0),Q),(2.3,Z,S),(4,Z)]},**beat(4,.8)}),
     'pull':r.anim(4,'once','shut','shut',{'lever':{'rotation':[(0,Z),(.25,(-95,0,0),IN),(.35,(-88,0,0)),(.7,(12,0,0),S),(.85,Z,S),(4,Z)]},'reel_1':spin(2.1,5),'reel_2':spin(2.4,6),'reel_3':spin(2.7,7),
        'light':{'scale':blink},'crown_left':apart(1,1.4),'crown_right':apart(-1,1.4),'seal_left':apart(1,1.4),'seal_right':apart(-1,1.4),
        'crown':{'scale':[(0,WHOLE),(2.7,WHOLE),(2.8,(1.05,1.1,1.05),Q),(3,WHOLE,S),(4,WHOLE)]}})}

# ---- The Shrine of Chance, 29 x 37 x 21: a big die on its corner over a gaming table ----------------------------------------

PIPS={1:[(1,1)],2:[(0,0),(2,2)],3:[(0,0),(1,1),(2,2)],4:[(0,0),(2,0),(0,2),(2,2)],5:[(0,0),(2,0),(1,1),(0,2),(2,2)],6:[(0,0),(2,0),(0,1),(2,1),(0,2),(2,2)]}
def pips(n,c,ink,size,at):
    """One side of a die: `size` pixels for each eye, its rows and columns starting at `at`."""
    def f(im):
        metal(c,dull=True)(im)
        for x,y in PIPS[n]: im.paste(ink,(at[x],at[y],at[x]+size,at[y]+size))
    return f
def die(o,w,mat,c,ink,size,at): return cube(o,(w,w,w),mat,{f:pips(n,c,ink,size,at) for f,n in(('north',5),('south',2),('up',1),('down',6),('east',3),('west',4))})
def chance():
    felt=both(cloth(TEAL),rim_(GOLD))
    bones=[Bone('root',None,Z),Bone('body','root',Z,[void((-13.5,1,-9.5),(27,7,19)),*ring(-14,9,-10,28,2,20,GOLD),cube((-12,9,-8),(24,1,16),'teal2',{'up':felt},['up'])]),
        Bone('light','body',(0,4.5,0),[lit((-14,.5,-10),(28,8,20),'teal')])]
    for i,(sx,sz,c) in enumerate(four(14,9,10,0)): bones.append(Bone(f'block_{i+1}','body',(sx*7,0,sz*5),c))
    # `die` moves and turns, `die_tilt` stands it on its corner.
    bones+=[Bone('die','body',(0,24,0)),Bone('die_tilt','die',(0,24,0),[die((-6.5,17.5,-6.5),13,'ivory2',IVORY,NIGHT[1],3,(1,5,9))]),
        Bone('small_1','body',(8,12.5,-4),[die((5.5,10,-6.5),5,'red2',RED,IVORY[4],1,(1,2,3))]),
        Bone('small_2','body',(-8.5,12.5,3),[die((-11,10,.5),5,'night',NIGHT,GOLD[3],1,(1,2,3))])]
    return bones+seal('body',0,5.4,-10.9)
def chance_anims():
    TILT=(45,0,35.26); s1,s2=(0,25,0),(0,-35,0); n4=[f'block_{i}' for i in range(1,5)]; side=[(-1,-1),(-1,1),(1,-1),(1,1)]
    r=Rig(shut={'die':(Z,Z),'die_tilt':TILT,'small_1':(s1,Z),'small_2':(s2,Z),'light':(None,None,NONE_),**{n:(None,Z) for n in n4},**seals(Z)})
    away=lambda sx,sz: {'position':[(0,Z),(.1,(sx*1.1,0,sz*.9),Q),(.9,(sx*1.1,0,sz*.9)),(1.05,Z,IN),(1.6,Z)]}
    def hop(rest,h1,turn,late): t=late; return {'position':[(0,Z),(t,Z),(round(t+.25,2),(0,h1,0),Q),(round(t+.5,2),Z,IN),(round(t+.6,2),(0,1.5,0),Q),(round(t+.7,2),Z,IN),(1.6,Z)],
        'rotation':[(0,rest),(t,rest),(round(t+.5,2),tuple(a+b for a,b in zip(rest,turn))),(1.6,tuple(a+b for a,b in zip(rest,turn)))]}
    return {'idle':r.anim(8,'loop','shut','shut',{'die':{'rotation':[(0,Z),(8,(0,360,0))],'position':[(2*i,(0,1 if i%2 else 0,0),S) if i else (0,Z) for i in range(5)]},**beat(8,1.5,5.5)}),
     # Tossed up, turning over and over, one bounce on the felt, and up on its corner again.
     'pull':r.anim(1.6,'once','shut','shut',{'die':{'position':[(0,Z),(.1,(0,-1.5,0),Q),(.4,(0,11,0),Q),(.75,(0,-3,0),IN),(.95,(0,4,0),Q),(1.15,(0,-1,0),IN),(1.35,(0,1,0),Q),(1.6,Z,S)],'rotation':[(0,Z),(.1,Z),(1.35,(0,720,0),Q),(1.6,(0,720,0))]},
        'die_tilt':{'rotation':[(0,TILT),(.1,TILT),(.75,(765,0,395.26)),(1.15,(1125,0,395.26),Q),(1.6,(1125,0,395.26))]},
        'small_1':hop(s1,6,(360,0,0),.15),'small_2':hop(s2,7,(0,0,-360),.25),'light':flash(1.6,(.05,1.05)),**{n:away(sx,sz) for n,(sx,sz) in zip(n4,side)},
        'seal_left':away(1,0),'seal_right':away(-1,0)})}

# ---- The combat shrine, 52 x 50 x 28: a gong with the seal on it, between two posts of blocks -------------------------------

LIFT=1.2; SWORDS=['r.......r','rr.....rr','.rr...rr.','..rr.rr..','...rrr...','...rrr...','..rr.rr..','g.r...r.g','.gg...gg.']
def gong():
    R,G=11.6,24
    def disc(y0):   # the picture of the whole disc, cut into bars
        def f(im):
            W,H=im.size
            for i in range(W):
                for j in range(H):
                    x,y=i-W/2+.5,y0+H-j-.5; d=(x*x+y*y)**.5; up=(y-x)/R
                    if d>9.4: im.putpixel((i,j),GOLD[3 if up>.2 else 1 if up<-.5 else 2]); continue
                    k=2+(up>.55)-(up<-.6); k-=int(d)%4==3; k+=hash_(i,int(y)+20)%9==0
                    im.putpixel((i,j),tone(BRONZE,k))
        return f
    g=[]
    for w,y,k in[(12,8,3),(18,5,3),(22,-5,10),(18,-8,3),(12,-11,3)]:
        p=disc(y); g.append(cube((-w/2,G+y,-1),(w,k,2),'bronze',{**M(GOLD),'north':p,'south':p}))
    swords=both(plate(GOLD,['.'],'red'),art(SWORDS,{'r':GLOWS['red'],'g':GLOWS['cream']}))
    g+=[cube((-5.5,G-5.5,-1.8),(11,11,1),'gold2',{**M(GOLD),'north':swords}),*[cube((x,34.5,-.5),(1,5,1),'steel2') for x in(-5.8,4.8)]]
    body=[c for *_,q in four(23,6,13,0,cap=4) for c in q]+[void((-22.5,1,-12.5),(45,4,25))]
    bones=[Bone('root',None,Z),Bone('body','root',Z,body),
        Bone('glow','body',Z,[lit((x,6,-2),(4,36,4),'red') for x in(-20,16)])]
    for i in range(3):   # both posts at once, one row of blocks for each bone
        c=[]
        for s in(-1,1): c+=block((15 if s>0 else -21,6+11*i,-3),(6,11,6),(s,-1 if i==0 else 1,-1),cap=2)
        bones.append(Bone(f'post_{i+1}','body',(0,6+11*i,0),c))
    red=lambda o,sz: cube(o,sz,'lacquer',all_(wood(LACQUER,4)))
    roof=block((.5,39,-4),(24,6,8),(1,-1,-1))+block((-24.5,39,-4),(24,6,8),(-1,-1,-1))+[void((-23,40,-3),(46,4,6)),bar((-1,40,4),(2,2,6),GOLD),red((-25,45,-5),(50,2,10)),
        *[red((x,47,-5),(5,2,10)) for x in(-26,21)],bar((-20,47,-1),(40,1,2),GOLD),cube((-5.5,37.5,-5.6),(11,11,2),'gold2',{**M(GOLD),'north':swords})]
    bones+=[Bone('roof','body',(0,39,0),roof),Bone('gong','body',(0,40,0),g),
        Bone('mallet','body',(0,40,9),[thin(bar((-1,23,8),(2,17,2),GOLD)),bar((-3,20,5),(6,6,7),RED),bar((-3.5,21,6),(7,4,2),GOLD)])]
    def lick(im):   # bright below, torn above
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),GLOWS['red'] if y<H*(.1+.13*(hash_(x,W,H)%4)) else GLOWS['cream'])
    fl=lambda x,y,z,w,k: cube((x-w/2,y,z-w/2),(w,k,w),'ember',all_(lick,SIDES))
    for i,x in((1,-19),(2,19)):
        z=-9.5
        bones.append(Bone(f'bowl_{i}','root',(x,9,z),[bar((x-3,6,z-3),(6,3,6),STEEL),*ring(x-4,9,z-4,8,2,8,GOLD)]))
        bones.append(Bone(f'fire_{i}','root',(x,9,z),[fl(x,9,z,3,6),fl(x-1.7,9,z+1.3,2,4),fl(x+1.8,9,z-1,2,3),fl(x+1.2,9,z+1.8,1,5),fl(x-1.5,9,z-1.6,1,3)]))
    return bones+seal('gong',0,G,-1.4)
def gong_anims():
    T=.55; rows={'post_2':LIFT,'post_3':2*LIFT,'roof':3*LIFT}
    def pose(done):
        k=1 if done else 0
        return {'gong':(Z,(0,3*LIFT*k,0)),'mallet':(Z,(0,3*LIFT*k,0)),**{n:(None,(0,v*k,0)) for n,v in rows.items()},'fire_1':(None,None,NONE_ if done else WHOLE),'fire_2':(None,None,NONE_ if done else WHOLE),
            **seals((10,-12,-6) if done else Z,NONE_ if done else WHOLE)}
    r=Rig(shut=pose(False),out=pose(True))
    flicker=lambda L,ph: [(0,WHOLE)]+[(round(i*.2,2),((1+.08*((i+ph)%3-1)),(1+.18*(((i*2+ph)%5)/2-1)),(1+.08*((i+ph+1)%3-1)))) for i in range(1,round(L/.2))]+[(L,WHOLE)]
    sw=[(0,Z),(T,Z)]; t=T; amp=38
    for i in range(7): t=round(t+(.15 if i==0 else .25),2); sw.append((t,(amp*(1 if i%2==0 else -1),0,0),Q if i==0 else S)); amp*=.68
    sw+=[(2.6,Z,S),(3,Z)]
    # The blow knocks the posts apart: they jump, and come to rest with a gap between the blocks.
    jump=lambda v: {'position':[(0,Z),(T,Z),(.7,(0,v*2.2,0),Q),(.9,(0,v*.7,0),IN),(1.05,(0,v*1.2,0),Q),(1.2,(0,v,0),S),(3,(0,v,0))]}
    fire=[(0,WHOLE),(.5,(.7,.6,.7)),(.6,(1.5,3,1.5),Q),(.8,(1.3,2.2,1.3)),(1,(1.5,2.7,1.5)),(1.2,(1.25,2.1,1.25)),(1.4,(1.4,2.5,1.4)),(1.6,(1.2,2,1.2)),(1.8,(1.35,2.3,1.35)),(2.1,(1.1,1.7,1.1)),(2.4,(1,1.3,1)),(2.8,(.6,.4,.6),S),(2.85,NONE_),(3,NONE_)]
    halves=lambda s: {'position':[(0,Z),(T,Z),(.6,(s*.8,0,-1.5),Q),(.8,(s*8,3,-7),Q),(1.1,(s*10,-12,-6),IN),(3,(s*10,-12,-6))],'rotation':[(0,Z),(T,Z),(1.1,(0,0,s*160),Q),(3,(0,0,s*160))],'scale':[(0,WHOLE),(1,WHOLE),(1.15,NONE_),(3,NONE_)]}
    return {'idle':r.anim(4,'loop','shut','shut',{'gong':{'rotation':[(0,Z),(1,(1.5,0,0),S),(3,(-1.5,0,0),S),(4,Z,S)]},'fire_1':{'scale':flicker(4,0)},'fire_2':{'scale':flicker(4,2)},**beat(4,1.2,1.7)}),
     'ring':r.anim(3,'once','shut','out',{'mallet':{'rotation':[(0,Z),(.35,(-62,0,0),Q),(.4,(-62,0,0)),(T,(13,0,0),IN),(.9,(-34,0,0),Q),(1.3,(-4,0,0),S),(1.7,(-12,0,0),S),(2.1,Z,S),(3,Z)],**jump(3*LIFT)},'gong':{'rotation':sw,**jump(3*LIFT)},
        **{n:jump(v) for n,v in rows.items()},'fire_1':{'scale':fire},'fire_2':{'scale':fire},'seal_left':halves(1),'seal_right':halves(-1),
        'root':{'position':[(0,Z),(T,Z),(.6,(0,0,-1)),(.65,(0,0,1)),(.75,(0,0,-.6)),(.9,Z),(3,Z)]}}),
     'used':r.anim(4,'loop','out','out')}

# ---- The Copy Press, 32 x 41 x 22: a screw press with the seal for its stamp -------------------------------------------------

COPY=['######...','#....#...','#..######','#..#....#','#..#....#','####....#','...#....#','...######']   # two sheets, one behind the other
def press():
    bed=lambda im:[im.putpixel((x,y),GLOWS['teal'] if min(x,y,im.size[0]-1-x,im.size[1]-1-y)==1 else NIGHT[1]) for x in range(im.size[0]) for y in range(im.size[1])]
    body=[void((-15,1,-10),(30,10,20)),bar((-10,11.5,-10),(20,1,15),IVORY),cube((-6,11.7,-8),(12,1,12),'night',{'up':bed}),
        night_((-10,12,5),(20,17,2)),cube((-6.5,1.2,-11.4),(13,10,1),'gold2',{**M(GOLD),'north':sign(COPY,'teal')})]
    bones=[Bone('root',None,Z),Bone('body','root',Z,body),Bone('light','body',(0,6,0),[lit((-15,.5,-10),(30,11,20),'teal'),*[lit((x,12,-6),(3,18,12),'teal') for x in(-15,12)]])]
    for n,s in(('half_left',1),('half_right',-1)):
        c=[q for sx,_,k in four(15,12,10,0) if sx==s for q in k]
        for y,k in((12.5,8),(21,8)): c.append(night_((10.5 if s>0 else -15.5,y,-7),(5,k,14)))
        c.append(bar((10.5 if s>0 else -11.5,12.5,-7.6),(1,17,1),IVORY))
        bones.append(Bone(n,'body',Z,c))
    for n,s in(('head_left',1),('head_right',-1)): bones.append(Bone(n,'body',(s*8,29.5,0),block((.5 if s>0 else -15.5,29.5,-8),(15,9,16),(s,1,-1))))
    star_=lambda im: art(STAR9,{'#':h('FFF0E0'),'o':h('FFF0E0')})(im)
    # What comes down: a block in front of the head, the ivory foot with the star under it, and the screw that follows it out of the head.
    bones+=[Bone('ram','body',(0,28,-3),[night_((-7,28,-9.5),(14,10,13)),cube((-7.5,26,-10),(15,2,14),'ivory2',{**M(IVORY),'down':both(fill(WAX[2]),star_)})]),
        Bone('screw','body',(0,30,-3),[bar((-1.5,23,-4.5),(3,7,3),GOLD)]),
        Bone('wheel','body',(0,42,-3),[bar((-1.5,38,-4.5),(3,2,3),GOLD),bar((-8,40,-4),(16,1,2),GOLD),bar((-1,40,-10),(2,1,14),GOLD),*[cube((x,39.5,-4.5),(2,2,3),'red2',all_(metal(RED))) for x in(-9.5,7.5)]])]
    return bones+seal('ram',0,33.3,-9.9)
def press_anims():
    r=Rig(shut={'ram':(None,Z),'wheel':Z,'screw':(None,None,(1,0,1)),'light':(None,None,NONE_),'half_left':(None,Z),'half_right':(None,Z),'head_left':(None,Z),'head_right':(None,Z),**seals(Z)})
    out=lambda s,far: {'position':[(0,Z),(.1,Z),(.15,(s*far,0,0),Q),(.45,(s*far*.6,0,0),S),(.7,Z,IN),(1,Z)]}
    return {'idle':r.anim(4,'loop','shut','shut',{'ram':{'position':wag(4,Z,(0,-.6,0))},**beat(4,1)}),
     # Down on it at 0.15 s, held, and up again.
     'strike':r.anim(1,'once','shut','shut',{'ram':{'position':[(0,Z),(.05,(0,1,0),Q),(.15,(0,-12.6,0),IN),(.2,(0,-11.8,0)),(.25,(0,-12.6,0)),(.45,(0,-12.6,0)),(.85,(0,.5,0),S),(1,Z,S)]},
        'screw':{'scale':[(0,(1,0,1)),(.05,(1,0,1)),(.15,WHOLE,IN),(.45,WHOLE),(.85,(1,0,1),S),(1,(1,0,1))]},
        'wheel':{'rotation':[(0,Z),(.15,(0,-360,0),IN),(.45,(0,-360,0)),(.9,(0,0,0),S),(1,Z)]},'light':flash(1,(.1,.7)),'half_left':out(1,.8),'half_right':out(-1,.8),'head_left':out(1,1.2),'head_right':out(-1,1.2),
        'root':{'position':[(0,Z),(.1,Z),(.15,(0,-.5,0)),(.2,(0,.6,0),Q),(.3,Z,IN),(1,Z)]},
        'lock':{'scale':[(0,WHOLE),(.1,WHOLE),(.15,(1.2,1.2,1),Q),(.4,WHOLE,S),(1,WHOLE)]}})}

MODELS={'shrine_box':(box_,box_anims,[4,4,1.5]),'shrine_hammer':(hammer,hammer_anims,[3,4,1.5]),'shrine_reels':(reels,reels_anims,[3,4,1.5]),
    'shrine_chance':(chance,chance_anims,[3,4,1.5]),'shrine_combat':(gong,gong_anims,[5,5,2]),'shrine_press':(press,press_anims,[4,4,1.5])}
def main():
    for name,(build,anims,box) in MODELS.items(): deliver(name,build(),anims(),box)
    # The press was a block model before. Now it needs only what flies off when somebody lands on it.
    (ASSETS/'blockstates/trade_in.json').write_text(json.dumps({'variants':{'':{'model':'killclaude:block/trade_in'}}})+'\n')
    (ASSETS/'models/block/trade_in.json').write_text(json.dumps({'textures':{'particle':'minecraft:block/blue_concrete'}})+'\n')
if __name__=='__main__': main()
