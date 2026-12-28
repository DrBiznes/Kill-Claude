"""The Express, The Frontier's first final boss (docs/layers/frontier/README.md §4): the locomotive that never left. Hitbox 4.6 x 6.2, 11 blocks long.

    python3 art/scripts/express.py      needs Pillow

Its face is the round front of its boiler, `jaw` is the cowcatcher, and the two buffers are its fists (`arm_left`, `arm_right`: they slide out on their pistons).
`firebox` is the door at the back of the cab, which hangs open while it is stunned. The Keeper sits in the cab, behind the shutters.
Bolted on: box_1 the plough, box_2 the shutters over the cab, box_3 the lock on its whistle.
"""
from paper_kit import *
tones('boiler','2F5F63','4B8488','1F4245','38706F','1F4245')
tones('smoke','353B40','525A61','22272B','40474D','22272B')
tones('crimson','A5342E','C9564A','73211D','B53F37','73211D')
tones('maroon','7A2A2C','9C4342','541A1D','8A3334','541A1D')
tones('gilt','D3A13F','F3CE74','9A6F22','E0B354','9A6F22')
tones('fire','FF8A2A','FFD27A','FF6A1A','FFB04A','FF6A1A')
tones('coal','2A2725','45403C','1A1817','35312E','1A1817')
tones('keeper','C4632F','DA8149','8F3F18','D0743C','8F3F18')
INK,LAMP,BLUSH,PALE=h('201512'),h('FFE3A0'),h('E58E72'),h('FBF4E2')
P=PLATE; pl=lambda m,s=3: grain(m,s,nails=False)
def lined(m):
    def f(im):
        pl(m)['north'](im); W,H=im.size
        if W>12 and H>7: ImageDraw.Draw(im).rectangle((2,2,W-3,H-3),outline=MAT['gilt'][0])
    return {k:f for k in ALL}
def banded(m,every=22):   # brass bands round the boiler: the sides show them upright, top and bottom across
    def side(im):
        pl(m)['north'](im); W,H=im.size
        for x in range(4,W,every): im.paste(MAT['gilt'][0],(x,0,x+2,H)); im.paste(MAT['gilt'][2],(x+2,0,x+3,H))
    def top(im):
        pl(m)['up'](im); W,H=im.size
        for y in range(4,H,every): im.paste(MAT['gilt'][1],(0,y,W,y+2))
    return {'east':side,'west':lambda im:(side(im),im.paste(im.transpose(Image.FLIP_LEFT_RIGHT),(0,0))),'up':top,'down':top}
def slats(im):
    W,H=im.size
    for x in range(W):
        for y in range(H): im.putpixel((x,y),MAT['coal'][2] if x%5==4 and y>1 else MAT['crimson'][1 if y<2 else 0 if x%5!=3 else 2])
def boardsof(m): return same(boards(m,False,5,3))
def shift(cubes,x=0,z=0):
    for c in cubes: c.o=(c.o[0]+x,c.o[1],c.o[2]+z)
    return cubes
def vtube(w,y,k,mat,z,x=0,paint=None): return shift(tube(w,y,k,mat,{**pl(mat),**(paint or {})},True,True),x,z)
def xwheel(d,x,y,z,t=5):
    """A spoked wheel about the x axis; the spokes show outside."""
    N=d; s=1 if x>0 else -1
    def spokes(im):
        im.paste(CLEAR,(0,0,N,N)); D=ImageDraw.Draw(im); D.ellipse((0,0,N-1,N-1),fill=MAT['crimson'][0],outline=MAT['smoke'][1],width=max(2,N//12)); r=N/2-.5
        if N>20:
            for i in range(8):
                a=(i+.5)*math.pi/4; q=[(r+N*.40*math.cos(a+e),r+N*.40*math.sin(a+e)) for e in(-.2,.2)]; D.polygon([(r+N*.17*math.cos(a),r+N*.17*math.sin(a)),*q],fill=MAT['coal'][2])
            D.ellipse((r-N*.13,r-N*.13+N*.22,r+N*.13,r+N*.13+N*.22),fill=MAT['smoke'][1])
        else: D.ellipse((4,4,N-5,N-5),fill=MAT['maroon'][0])
        D.ellipse((r-N*.12,r-N*.12,r+N*.12,r+N*.12),fill=MAT['gilt'][0])
    out=[Cube((x-t/2+.02*i,y-round(d*b)/2,z-round(d*a)/2),(t,round(d*b),round(d*a)),'smoke',pl('smoke'),['up','down','north','south']) for i,(a,b) in enumerate(((1,.40),(.92,.70),(.70,.92),(.40,1)))]
    f='east' if s>0 else 'west'; g='west' if s>0 else 'east'
    return out+[Cube((x+s*(t/2+.1),y-d/2,z-d/2),(0,d,d),'smoke',{f:spokes},[f]),Cube((x-s*(t/2+.1),y-d/2,z-d/2),(0,d,d),'smoke',{g:spokes},[g])]
FW,FH=42,36
def visage(kind):
    def f(im):
        im.paste(CLEAR,(0,0,FW,FH)); D=ImageDraw.Draw(im); line=lambda q,w=2,c=PALE:D.line(q,fill=c,width=w)
        for s,cx in((-1,10.5),(1,FW-11.5)):
            cy=11.5; ball=lambda r,c,x=0,y=0: D.ellipse((cx-r+x,cy-r+y,cx+r+x,cy+r+y),fill=c)
            if kind in('dot','mad','shout','big','up'):
                ball(9,INK); ball(8,PALE); x,y={'dot':(-s*1.5,0),'mad':(-s*2,1),'shout':(-s,0),'big':(0,0),'up':(0,-3)}[kind]; ball(2 if kind=='big' else 4,INK,x,y); D.rectangle((cx+x-2,cy+y-2,cx+x-1,cy+y-1),fill=PALE)
                if kind in('mad','shout'): D.polygon([(cx-10,-1),(cx+10,-1),(cx+10,3 if s>0 else 9),(cx-10,9 if s>0 else 3)],fill=MAT['smoke'][0]); line([(cx-9,9 if s>0 else 3),(cx+9,3 if s>0 else 9)],2,MAT['gilt'][0])
            elif kind=='squint': line([(cx-7,cy),(cx+7,cy)],3); line([(cx-5,cy+5),(cx+5,cy+5)],1,MAT['smoke'][1])
            elif kind=='dizzy':
                ball(9,INK); ball(8,PALE)
                for i in range(200): a=i/200*4*math.pi*s; r=7*i/200; im.putpixel((round(cx+r*math.cos(a)),round(cy+r*math.sin(a))),INK)
            elif kind=='glad': D.arc((cx-8,cy-5,cx+8,cy+11),195,345,fill=PALE,width=3); D.ellipse((cx+s*6-3,cy+8,cx+s*6+3,cy+12),fill=BLUSH)
        m=FW//2
        if kind in('dot','up'): line([(m-7,30),(m+7,30)])
        elif kind=='mad': line([(m-9,33),(m-5,29),(m+5,29),(m+9,33)])
        elif kind=='shout': D.ellipse((m-9,22,m+9,35),fill=MAT['fire'][0],outline=PALE,width=2)
        elif kind=='big': D.ellipse((m-4,26,m+4,34),outline=PALE,width=2)
        elif kind=='squint': line([(m-6,31),(m,28),(m+6,31)])
        elif kind=='dizzy': [line([(m-9+6*i,30+(i%2)*3),(m-3+6*i,33-(i%2)*3)]) for i in range(3)]
        elif kind=='glad': D.chord((m-10,18,m+10,34),10,170,fill=MAT['crimson'][1],outline=PALE,width=2)
    return f
MOODS={'face':'dot','face_mad':'mad','face_shout':'shout','face_squint':'squint','face_up':'up','face_wide':'big','face_dizzy':'dizzy','face_glad':'glad'}
DRIVERS={'driver_1':-2,'driver_2':36}; LEADERS={'leader_1':-46,'leader_2':-26}
def engine():
    k_eyes=lambda im: [im.paste(S1,(x,3,x+2,6)) for x in(1,5)]
    def number(im): lined('crimson')['north'](im); W,H=im.size; grid(im,W//2-2,H//2-4,["####","#..#","#..#","#..#","#..#","#..#","####"],{'#':MAT['gilt'][1]})
    def glow(im): W,H=im.size; im.paste(MAT['fire'][0],(0,0,W,H)); ImageDraw.Draw(im).ellipse((3,4,W-4,H-1),fill=MAT['fire'][1])
    def lens(im): W,H=im.size; im.paste(MAT['gilt'][0],(0,0,W,H)); ImageDraw.Draw(im).ellipse((2,2,W-3,H-3),fill=LAMP,outline=MAT['gilt'][2])
    def bars(im):
        P['north'](im); W,H=im.size
        for y in range(4,H-3,5): im.paste(S1,(3,y,W-3,y+2))
    out=[Bone('root',None,Z)]
    for n,z in LEADERS.items(): out.append(Bone(n,'root',(0,8,z),[c for s in(-1,1) for c in xwheel(16,20*s,8,z,4)]+[Cube((-18,7,z-1),(36,2,2),'smoke')]))
    for n,z in DRIVERS.items(): out.append(Bone(n,'root',(0,17,z),[c for s in(-1,1) for c in xwheel(34,22*s,17,z,5)]+[Cube((-20,15,z-2),(40,4,4),'smoke')]))
    out.append(Bone('rods','root',(0,9.5,17),[Cube((X(s,25.5,2),8,-6),(2,3,46),'gilt') for s in(-1,1)]))
    ring=[]
    B=[ # frame, running boards, cylinders
        Cube((-15,20,-58),(30,8,110),'smoke',pl('smoke')),*[Cube((X(s,15,16),30,-34),(16,3,48),'gilt',{**pl('maroon'),'up':pl('maroon')['up']}) for s in(-1,1)],
        *[c for s in(-1,1) for c in ztube(16,-56,24,'boiler',banded('boiler',18),x=26*s,y=26)],Cube((-32,20,-66),(64,13,6),'crimson',lined('crimson')),
        # boiler, smokebox and its front
        *ztube(42,-46,64,'boiler',banded('boiler'),ends=False,y=54),*ztube(48,-62,18,'smoke',{**{k:pl('smoke')[k] for k in('east','west','up','down')}},y=54),*ztube(50,-60,3,'gilt',pl('gilt'),y=54),
        Cube((-1.5,36,-63),(3,2,1),'gilt'),
        # lamp
        Cube((-6,77,-60),(12,3,12),'smoke'),Cube((-9,80,-64),(18,17,14),'crimson',{**lined('crimson'),'north':lens}),Cube((-10.5,97,-65.5),(21,3,17),'gilt',pl('gilt')),Cube((-3,100,-60),(6,3,6),'smoke'),
        # sand box, and the bell's stand
        *vtube(20,74,10,'gilt',-6),*vtube(14,83,4,'gilt',-6),*[Cube((X(s,7,2),74,-24),(2,14,3),'gilt') for s in(-1,1)],Cube((-9,87,-24),(18,2,3),'gilt'),
        # the cab
        Cube((-32,28,14),(64,4,46),'maroon',pl('maroon')),*[Cube((X(s,29,3),32,15),(3,26,42),'crimson',{**lined('crimson'),('east' if s>0 else 'west'):number}) for s in(-1,1)],
        *[Cube((X(s,29,3),58,z),(3,36,w),'crimson',pl('crimson')) for s in(-1,1) for z,w in((15,7),(50,7))],*[Cube((X(s,28.6,4),56,14),(4,3,44),'gilt') for s in(-1,1)],
        Cube((-29,32,15),(58,28,3),'crimson',pl('crimson')),*[Cube((X(s,22,7),60,15),(7,34,3),'crimson',pl('crimson')) for s in(-1,1)],Cube((-29,84,15),(58,10,3),'crimson',pl('crimson')),
        Cube((-37,94,9),(74,5,54),'maroon',lined('maroon')),Cube((-30,99,12),(60,4,48),'maroon',pl('maroon')),
        # the back of the boiler, with the fire in it
        Cube((-19,34,18),(38,44,12),'smoke',{**pl('smoke'),'south':lambda im:(pl('smoke')['south'](im),glow_at(im,glow))}),Cube((-26,32,50),(12,10,7),'coal',pl('coal')),Cube((14,32,50),(12,12,7),'coal',pl('coal')),
    ]
    def glow_at(im,g): q=Image.new('RGBA',(22,20)); g(q); im.paste(q,(8,18))
    out.append(Bone('body','root',(0,24,10),B))
    out+=[Bone('stack','body',(0,76,-38),[*vtube(14,74,14,'smoke',-38),*vtube(22,88,5,'smoke',-38),*vtube(30,93,8,'smoke',-38),*vtube(24,101,5,'smoke',-38),*vtube(27,106,3,'gilt',-38),Cube((-7,108.4,-45),(14,1,14),'coal')]),
     Bone('dome','body',(0,76,6),[*vtube(18,74,8,'gilt',7),*vtube(12,82,3,'gilt',7)]),Bone('whistle','dome',(0,85,7),[Cube((-2,85,5),(4,9,4),'gilt'),Cube((-3,94,4),(6,3,6),'gilt'),Cube((-1,97,6),(2,2,2),'gilt')]),
     Bone('bell','body',(0,87,-22.5),[*vtube(8,81,5,'gilt',-22.5),*vtube(11,78,3,'gilt',-22.5),Cube((-1,76,-23.5),(2,2,2),'smoke')]),
     *[Bone(n,'body',(0,54,-62),[Cube((-FW/2,36,round(-62.5-.05*i,2)),(FW,FH,0),'smoke',{'north':visage(k)},['north'])]) for i,(n,k) in enumerate(MOODS.items())],
     Bone('jaw','body',(0,20,-62),[Cube((-29,6,-70),(58,14,5),'crimson',{'north':slats}),Cube((-23,5,-76),(46,13,6),'crimson',{'north':slats}),Cube((-15,4,-81),(30,11,5),'crimson',{'north':slats}),Cube((-6,4,-85),(12,8,4),'crimson',{'north':slats})]),
     *[Bone(f'arm_{n}','body',(24*s,27,-56),[*ztube(6,-70,34,'gilt',pl('gilt'),x=24*s,y=27),*ztube(17,-76,6,'smoke',pl('smoke'),x=24*s,y=27),*ztube(13,-77.4,2,'gilt',pl('gilt'),x=24*s,y=27)]) for n,s in(('left',-1),('right',1))],
     Bone('firebox','body',(-13,42,30),[Cube((-13,38,30),(26,24,3),'smoke',{**pl('smoke'),'south':lambda im:(pl('smoke')['south'](im),ImageDraw.Draw(im).rectangle((2,2,im.size[0]-3,im.size[1]-3),outline=MAT['gilt'][0]))}),Cube((8,48,33),(3,4,2),'gilt')]),
     Bone('keeper','body',(0,58,42),[Cube((-3.5,60,39),(7,9,4),'keeper',{'north':k_eyes}),Cube((-2.5,69,40),(5,2,3),'keeper'),Cube((-4,69,38),(8,3,6),'boiler'),Cube((-4.5,61,39.5),(9,5,3),'keeper'),Cube((-3,58,39.2),(3,2,3),'keeper'),Cube((0,58,39.2),(3,2,3),'keeper'),Cube((-6,32,37),(12,26,8),'coal',pl('coal'))]),
     Bone('keeper_arm_left','keeper',(-4.4,65.5,41),[Cube((-5.9,61,40),(2,5,2),'keeper')]),Bone('keeper_arm_right','keeper',(4.4,65.5,41),[Cube((3.9,61,40),(2,5,2),'keeper')]),
     # Somebody wanted it to clear the way.
     Bone('box_1','body',(0,18,-64),[Cube((-35,2,-78),(70,20,6),'plate',PANEL),Cube((-27,2,-86),(54,22,8),'plate',P),Cube((-17,2,-93),(34,24,7),'plate',{**PANEL,'north':lambda im:lamp(im,12,6)}),Cube((-6,2,-98),(12,14,5),'steel',STEEL),*[Cube((X(s,12,5),14,-74),(5,5,16),'steel',STEEL) for s in(-1,1)]]),
     Bone('box_2','body',(0,76,36),[*[Cube((X(s,31.6,3),57,20),(3,38,31),'plate',{**P,'east':bars,'west':bars}) for s in(-1,1)],Cube((-39,96,24),(78,5,8),'steel',STEEL),Cube((-39,96,40),(78,5,8),'steel',STEEL),Cube((-12,101,28),(24,9,16),'plate',{**PANEL,'north':lambda im:lamp(im,10,4),'south':lambda im:lamp(im,10,4)})]),
     Bone('box_3','dome',(0,86,7),[Cube((-9,83,-2),(18,13,18),'plate',{**PANEL,'north':lambda im:lamp(im,8,4)}),Cube((-11,96,-4),(22,3,22),'steel',STEEL),*[Cube((X(s,9,3),74,3),(3,12,8),'steel',STEEL) for s in(-1,1)]])]
    return out
# ---- Animations ---------------------------------------------------------------------------------------------------------
sn,cs=(lambda t:math.sin(2*math.pi*t)),(lambda t:math.cos(2*math.pi*t))
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def body(x=0,y=0,z=0,pos=Z,sc=ON): return {'body':((x,y,z),pos,sc)}
def turned(t):
    """The drivers that many times round, the small ones twice as often, and the rod with them."""
    return {**{n:((round(-360*t,1),0,0),) for n in DRIVERS},**{n:((round(-720*t,1),0,0),) for n in LEADERS},'rods':(Z,(0,round(7.5-7.5*cs(t),2),round(-7.5*sn(t),2)))}
def fists(l=0,r=None): r=l if r is None else r; return {'arm_left':(None,(0,0,-l)),'arm_right':(None,(0,0,-r))}
def jaw(a): return {'jaw':((-a,0,0),)}
def stack(k=0,x=0,z=0): return {'stack':((x,0,z),None,(1-k*.5,1+k,1-k*.5))}
def whistle(y=0,k=0): return {'whistle':(None,(0,y,0),(1+k,1+k,1+k)),'dome':(None,None,(1+k*.4,1-k*.3,1+k*.4))}
def bell(a=0): return {'bell':((a,0,0),)}
def fire(a=0): return {'firebox':((0,-a,0),)}
def keeper(pos=Z,rot=Z,l=Z,r=Z): return {'keeper':(rot,pos),'keeper_arm_left':(l,),'keeper_arm_right':(r,)}
def off(a=0,b=0,c=0): return {'box_1':((a,0,b*.3),(0,0,-abs(a)*.08)),'box_2':((0,0,b),(0,abs(b)*.1,0)),'box_3':((c,0,c*.5),(0,abs(c)*.08,0))}
REST=up(body(),turned(0),fists(),jaw(0),stack(),whistle(),bell(),fire(),keeper(),off())
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    knock=lambda t:keeper(Z,Z,(70+20*sn(2*t),0,0),(70-20*sn(2*t),0,0))
    calm=lambda t:up(body(.7*sn(t),0,.6*sn(t+.25),(0,.7*sn(2*t),0)),jaw(2+2*sn(t)),stack(.03*sn(2*t)),fists(1+sn(t)),bell(4*sn(t)),knock(t))
    A('idle',2.4,'loop',[(round(.2*i,2),calm(i/12)) for i in range(13)],[('face',0),('face_squint',1.9),('face',2.05)])
    chuff=lambda t,k=1:up(turned(t),body(1*sn(2*t)*k,0,1.4*sn(t)*k,(0,.8*abs(sn(2*t))*k,0)),jaw(2+2*sn(2*t)),stack(.07*max(0,sn(2*t))*k),fists(1),bell(16*sn(t)*k),knock(t))
    A('move',1,'loop',[(round(.05*i,2),chuff(i/20)) for i in range(21)],[('face',0)])
    cold=up(body(-1,0,0,(0,-2,0)),jaw(-2),stack(-.06))
    # Nobody has ever heard it start.
    A('spawn',2.4,'once',[(0,up(cold,root(sc=(.01,)*3))),(.2,up(cold,root(Z,Z,(1.03,.96,1.03))),Q),(.3,cold,S),(.8,cold),(.9,up(cold,stack(.2)),Q),(1,cold,S),(1.15,up(cold,stack(.22)),Q),(1.25,cold,S),(1.45,up(body(5,0,0,(0,2,3)),stack(.3),whistle(5,.2),jaw(14),fists(8),bell(40)),OUT),(1.6,up(body(5,0,1,(0,2,3)),stack(.24),whistle(5,.25),jaw(16),fists(8),bell(-40))),(1.75,up(body(5,0,-1,(0,2,3)),stack(.28),whistle(5,.2),jaw(14),fists(8),bell(40))),(1.95,up(body(-2,0,0,(0,-1,-3)),stack(-.05),jaw(0),fists(0),bell(-20)),IN),(2.4,calm(0),S)],[('face_squint',0),('face_wide',.85),('face_shout',1.4),('face_mad',1.9)])
    # It backs up against its brakes, its wheels slip, faster and faster.
    def slip(i):
        t=i/40; k=min(1,t/.35); spin=max(0,t-.3)**2*9; s=(-1)**i
        return up(turned(spin),body(4*k+.5*s*k,0,.8*s*max(0,t-.3),(0,-1*k,7*k+.6*s*t)),jaw(10*k),stack(.05*k+.09*max(0,s)*t),fists(-3*k,-3*k),bell(20*s*t),whistle(0,.1*t))
    A('telegraph_charge',2,'hold',[(0,calm(0)),*[(round(.05*i,2),slip(i)) for i in range(2,41)]],[('face',0),('face_squint',.2),('face_mad',.7)])
    last=max(0,.7)**2*9
    def rush(i): s=(-1)**i; return up(turned(last+i/4),body(-3+.8*s,0,1.2*s,(0,.8*max(0,s),-5)),jaw(4+3*s),stack(.12+.08*s,-6),fists(5+s),bell(-50+8*s),whistle(0,.05))
    A('attack_charge',.4,'loop',[(round(.05*i,2),rush(i)) for i in range(9)],[('face_shout',0)])
    # It fills its cylinders and gets wide.
    wide=lambda k,s=0:up(body(0,0,1.2*s*k,(0,-2.5*k,0),(1+.05*k,1-.05*k,1)),{f'arm_{n}':(None,(0,0,3*k),(1+.25*k,)*2+(1,)) for n in('left','right')},stack(-.12*k),jaw(-3*k),whistle(0,.1*k))
    A('telegraph_steam',1.1,'hold',[(0,calm(0)),(.25,wide(.6),S),*[(round(.3+.05*n,2),wide(.6+.4*n/15,(-1)**n)) for n in range(16)],(1.1,wide(1.05))],[('face',0),('face_squint',.2),('face_mad',.8)])
    A('attack_steam',.6,'once',[(0,wide(1.05)),(.05,up(body(0,0,0,(0,3,0),(.94,1.06,1)),fists(10),stack(.2),jaw(16)),Q),(.2,up(body(0,0,1,(0,1,0),(.98,1.02,1)),fists(8),stack(.05),jaw(10)),S),(.35,up(body(0,0,-1),fists(3)),S),(.6,calm(0),S)],[('face_shout',0),('face',.45)])
    # Coals go down the stack and wait.
    gulp=lambda k,s=0:up(body(5*k,0,s*.6,(0,-1*k,2*k)),stack(-.22*k+.03*s,0,3*s*k),jaw(-3*k),fists(-2*k))
    A('telegraph_cinders',1,'hold',[(0,calm(0)),(.2,up(body(-3),stack(.06)),S),(.5,gulp(.8),S),*[(round(.55+.05*n,2),gulp(.8+.03*n,(-1)**n)) for n in range(9)],(1,gulp(1.1))],[('face',0),('face_up',.2),('face_squint',.7)])
    ks=[(0,gulp(1.1))]
    for n,z in enumerate((-10,10,0)): ks+=[(round(.05+.2*n,2),up(body(-4,0,-z*.2),stack(.34,-4,z),jaw(12),fists(4)),Q),(round(.15+.2*n,2),up(body(2),stack(-.12,0,z*.5),jaw(4)),S)]
    A('attack_cinders',.8,'once',[*ks,(.8,calm(0),S)],[('face_shout',0),('face',.6)])
    breath=lambda k,s=0:up(body(9*k,0,s*.5,(0,2*k,5*k),(1+.03*k,1+.03*k,1)),whistle(-3*k,.1*k),jaw(12*k),stack(-.05*k),fists(-3*k),bell(10*s))
    A('telegraph_whistle',1.5,'hold',[(0,calm(0)),*[(round(.15+.1*n,2),breath((n+1)/13,(-1)**n*(n/13))) for n in range(13)],(1.4,breath(1.03)),(1.5,breath(1.06))],[('face',0),('face_wide',.3),('face_up',.9)])
    toot=lambda s:up(body(-6+.6*s,0,.6*s,(0,-1,-4),(.98,.98,1.03)),whistle(8+s,.45+.08*s),jaw(18),stack(.1),fists(5),bell(50*s))
    A('attack_whistle',1,'once',[(0,breath(1.06)),(.1,toot(1),IN),*[(round(.1+.05*n,2),toot((-1)**n)) for n in range(1,12)],(.75,up(body(-1),whistle(1),jaw(3)),S),(1,calm(0),S)],[('face_shout',0),('face',.7)])
    strain=lambda s:up(body(2+.5*s,0,1.2*s),off(2*s,1.5*s,5*s),stack(.04*s),fists(2*s,-2*s),jaw(3),turned(.02*s),whistle(0,.1))
    A('strain',1,'loop',[(round(.05*i,2),strain((-1)**i)) for i in range(21)],[('face_squint',0)])
    # Into the buffer: the plough folds, the back comes up, and the door behind flies open.
    def daze(t): return up(turned(0),body(-3+1.5*sn(t),0,3*sn(t),(0,1.5*abs(sn(t)),-3)),stack(.05*sn(2*t),10,8*sn(t)),jaw(16+3*sn(2*t)),fists(-8,3+sn(t)),bell(24*sn(2*t)),whistle(0,0),fire(126+10*sn(t)),keeper(Z,Z,(0,0,-130-20*sn(4*t)),(0,0,130+20*sn(4*t))),{'box_1':((24+2*sn(2*t),8,14+2*sn(t)),(0,3,-2),ON)})
    A('yanked',.6,'hold',[(0,rush(0)),(.05,up(body(-10,0,0,(0,0,-8),(1.05,1.05,.88)),root((-5,0,0),(0,4,-3)),stack(0,-22),jaw(-4),fists(-10),bell(-80),{'box_1':((14,0,6),(0,0,4),ON)}),IN),(.2,up(body(8,0,4,(0,3,3)),root((-9,0,0),(0,9,0)),stack(.2,16),jaw(26),fists(-10,4),bell(60),fire(150),{'box_1':((30,10,18),(0,4,-3),ON)}),OUT),(.4,up(daze(0),body(-6,0,0,(0,-2,-3),(1.02,.95,1)),root()),IN),(.6,daze(0),S)],[('face_wide',0),('face_dizzy',.25)])
    A('stunned',2,'loop',[(round(.1*i,2),daze(i/20)) for i in range(21)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,daze(0)),*[(round(.05*n,2),up(daze(n/40),{k:v for k,v in off(0,(-1)**n*n*.35,(-1)**n*n*.9).items() if k!='box_1'},{'box_1':((24+(-1)**n*n*.8,8,14),(0,3,-2),ON)})) for n in range(1,18)],(1,up(body(9,0,0,(0,4,4),(.98,1.04,1)),off(-50,24,60),stack(.35),whistle(8,.4),jaw(24),fists(12),bell(70),fire(60)),Q),(1.15,up(body(-5,0,0,(0,-2,-3),(1.03,.95,1)),off(),stack(-.08),jaw(0),bell(-40),fire(0)),IN),(1.3,up(body(2),jaw(4)),S),(1.5,calm(0),S)],[('face_dizzy',0),('face_shout',.9),('face_mad',1.2)])
    M.out['hurt']=HURT
    # Nothing on its nose. It tries what is left of itself, gently. Then somebody comes to the window.
    out_=lambda y=0,z=0,w=0:keeper((-23,y,z),(0,-90,0),Z,(0,0,w)); wave=lambda t:out_(2+1.2*abs(sn(2*t)),0,140+26*sn(3*t))
    def joy(t): return up(chuff(0,0),body(1.4*sn(2*t),0,3*sn(t),(0,1.8*abs(sn(t)),0)),stack(.14*max(0,sn(2*t))),whistle(3*max(0,sn(t)),.12*max(0,sn(t))),jaw(6+4*sn(2*t)),fists(4+4*sn(t),4-4*sn(t)),bell(46*sn(2*t)),wave(t))
    A('freed',5,'once',[(0,calm(0)),(.4,up(body(-5),jaw(6),stack(.02)),S),(.7,up(body(-5,0,3),jaw(14)),S),(.9,up(body(-5,0,-3),jaw(2)),S),(1.1,up(body(-5),jaw(12)),S),(1.5,up(body(4),jaw(0),stack(-.1)),S),(1.7,up(body(-1),stack(.24),jaw(8)),Q),(1.9,up(body(1),stack(-.04),jaw(2)),S),
        (2.2,up(body(0),keeper((0,0,0))),S),(2.5,up(body(0,0,0),keeper((-23,2,0),(0,-90,0))),S),(2.7,up(body(0,0,2),out_(4,0,150)),OUT),(2.9,up(body(0,0,2),out_(2,0,110)),S),(3.1,up(body(0,0,2),out_(4,0,160)),S),(3.4,up(body(6,0,0,(0,1,2)),whistle(-2,.05),out_(-3,0,60)),S),(3.55,up(body(-3,0,0,(0,0,-2)),whistle(8,.45),jaw(16),bell(60),out_(3,0,170)),OUT),*[(round(3.6+.05*n,2),up(body(-3,0,.6*(-1)**n,(0,0,-2)),whistle(8,.42+.06*(-1)**n),jaw(16),bell(60*(-1)**n),out_(3,0,165))) for n in range(1,13)],(4.5,up(body(1),jaw(4),out_(2,0,140)),S),(5,joy(0),S)],
        [('face',0),('face_squint',.35),('face_wide',1.6),('face_glad',2.5)])
    A('happy',2,'loop',[(round(.05*i,2),joy(i/40)) for i in range(41)],[('face_glad',0)])
    # With a player in the cab (FINALE 3).
    seat=up({'keeper':(None,None,OFF)},fire(0))
    def W(n,t,loop,keys,face='face_glad'): A(n,t,loop,[(k[0],up(k[1],seat),*k[2:]) for k in keys],[(face,0)])
    W('drive_idle',2,'loop',[(round(.25*i,2),calm(i/8)) for i in range(9)]); W('drive_walk',1,'loop',[(round(.05*i,2),chuff(i/20,1.4)) for i in range(21)])
    W('drive_punch',.5,'once',[(0,calm(0)),(.1,up(body(3,-5,0,(0,0,4)),fists(4,-10),jaw(-2)),Q),(.15,up(body(-3,6,0,(0,0,-6)),fists(-6,36),jaw(10),stack(.2),bell(40)),IN),(.25,up(body(-2,5,0,(0,0,-4)),fists(-4,32),jaw(8)),S),(.5,calm(0),S)],'face_mad')
    W('drive_jump',1,'once',[(0,calm(0)),(.15,up(body(4,0,0,(0,-3,0),(1.04,.92,1.02)),stack(-.15)),S),(.3,up(root((8,0,0),(0,9,0)),body(3,0,0,(0,3,0)),stack(.3),jaw(12),fists(8),bell(60),turned(.3)),Q),(.6,up(root((-3,0,0),(0,5,0)),body(0,0,0,(0,2,0)),stack(.05),jaw(10),fists(8),bell(-20),turned(.7))),(.75,up(root(),body(-3,0,0,(0,-3,0),(1.05,.9,1.03)),stack(-.12),jaw(-2),fists(0),bell(40),turned(1)),IN),(1,up(calm(0),turned(1)),S)])
    W('drive_charge',.4,'loop',[(round(.05*i,2),up(rush(i),turned(i/4))) for i in range(9)],'face_mad')
    A('death',.6,'hold',[(0,root()),(.1,root(sc=(1.08,)*3),Q),(.6,root(sc=OFF),IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': b=whole(engine()); deliver_shared('express',b,plant(b,moves(),skip=('keeper','rods','box_1')),[6,7,3],(1024,1024),lit=(LAMP,MAT['fire'][0],MAT['fire'][1]))
