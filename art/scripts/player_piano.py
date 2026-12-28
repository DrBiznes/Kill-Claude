"""The Player Piano, Last Call's boss (docs/layers/frontier/README.md 5c): an upright that plays itself, from a paper roll over its head. 4.6 x 6, 2 deep.

    python3 art/scripts/player_piano.py      needs Pillow

key_1 to key_8 are its notes, left to right as you face it. The paper hangs from `roll`; `torn` is what is left of it once something heavy went into the open top.
Bolted on: box_1 the amplifier, box_2 the strap that holds it, box_3 its cable and knobs.
"""
from express import *
tones('walnut','7A4630','9C6045','552E1F','8A5239','552E1F')
tones('ivory','F4ECD8','FFFBF0','CFC2A4','FAF4E6','CFC2A4')
tones('felt','A5342E','C9564A','73211D','B53F37','73211D')
CREAM=h('FBF4E2')
MOODS={k:v for k,v in {'face':'dot','face_mad':'mad','face_shout':'shout','face_squint':'squint','face_up':'up','face_wide':'big','face_dizzy':'dizzy','face_glad':'glad'}.items()}
KX=[-24.5+7*i for i in range(8)]   # own left is -x, and that is on the right for whoever faces it
def holes(torn=False,back=False):
    """The tune, as holes. Two rows of the phrase and a bit of the next one."""
    def f(im):
        W,H=im.size; im.paste(CREAM,(0,0,W,H)); D=ImageDraw.Draw(im); D.line((0,0,0,H),fill=MAT['ivory'][2]); D.line((W-1,0,W-1,H),fill=MAT['ivory'][2])
        for i,c in enumerate((0,2,4,3,5,7,6,1,0,2)):
            x=W-6-c*5 if back else 3+c*5; y=1+i*2
            if y+1<H: D.rectangle((x,y,x+2,y+1),fill=INK)
        if torn:
            for x in range(W):
                cut=H-3-(noise(x//3,4,9)%7)-(6 if x>W//2 else 0)
                for y in range(max(0,cut),H): im.putpixel((x,y),CLEAR)
    return f
def fret(im):   # a carved panel with red cloth behind it
    pl('walnut')['north'](im); W,H=im.size; im.paste(MAT['felt'][2],(3,3,W-3,H-3))
    for x in range(3,W-3):
        for y in range(3,H-3):
            if (x+y)%6<2 or (x-y)%6<2: im.putpixel((x,y),MAT['walnut'][1])
def hammers(im):
    W,H=im.size; im.paste(S1,(0,0,W,H))
    for x in range(2,W-2,3): im.paste(MAT['ivory'][0],(x,3,x+2,6)); im.paste(MAT['felt'][0],(x,6,x+2,H-4))
def cones(im):
    P['north'](im); W,H=im.size; D=ImageDraw.Draw(im)
    for y,r in((13,6),(34,7)): D.ellipse((W//2-r,y-r,W//2+r-1,y+r-1),fill=S1,outline=S2); D.ellipse((W//2-r//2,y-r//2,W//2+r//2-1,y+r//2-1),fill=MAT['steel'][2])
def piano():
    w='walnut'; L=lined(w)
    out=[Bone('root',None,Z),Bone('body','root',(0,4,2),[
      Cube((-31,4,-3),(62,28,17),w,{**pl(w),'north':lambda im:(pl(w)['north'](im),[ImageDraw.Draw(im).rectangle((a,4,a+24,23),outline=MAT['gilt'][0]) for a in(4,33)])}),Cube((-33,2,-5),(66,4,20),w,L),
      Cube((-33,30,-20),(66,4,20),w,L),*[Cube((X(s,29,4),33,-20),(4,6,18),w,L) for s in(-1,1)],Cube((-29,33.6,-6),(58,4,4),'felt'),
      *[Cube((X(s,27,4),4,-19),(4,26,4),w,L) for s in(-1,1)],*[Cube((X(s,26,6),24,-20),(6,6,6),'gilt',pl('gilt')) for s in(-1,1)],*[Cube((X(s,26.5,5),1,-20),(5,4,6),'smoke') for s in(-1,1)],*[Cube((X(s,26,5),0,8),(5,3,5),'smoke') for s in(-1,1)],
      Cube((-31,34,-3),(62,36,17),w,{**pl(w),'up':hammers}),*[Cube((X(s,22,8),38,-4),(8,28,2),w,{**L,'north':fret}) for s in(-1,1)],Cube((-33,66,-5),(66,4,3),w,L),*[Cube((X(s,31,2),66,-3),(2,4,18),w,L) for s in(-1,1)],
      # two posts for the roll
      *[Cube((X(s,24,4),66,14),(4,28,4),'gilt',pl('gilt')) for s in(-1,1)],*[Cube((X(s,23,6),92,11),(6,6,9),w,L) for s in(-1,1)]]),
     *[Bone(f'lid_{n}','body',(31*s,70.5,6),[Cube((X(s,0,33),70,-5.5),(33,2,20),w,L)]) for n,s in(('left',-1),('right',1))],
     *[Bone(f'key_{i+1}','body',(x+3.5,36,-5),[Cube((x,34.5,-19),(7,3,14),'ivory',{'up':lambda im:im.paste(MAT['ivory'][2],(im.size[0]-1,0,im.size[0],im.size[1]))})]+([Cube((x+5.2,37,-13),(3,2,8),'smoke')] if i not in(2,6,7) else [])) for i,x in enumerate([KX[0]-3.5+7*j for j in range(8)])],
     Bone('roll','body',(0,95,8),[Cube((-20,91-.02*i,8-4) if i==0 else (-20,92,3),(40,8,8) if i==0 else (40,6,10),'ivory',{'up':holes(),'north':holes()}) for i in range(2)]+[Cube((X(s,20,3),90.5,3),(3,9,10),'gilt',pl('gilt')) for s in(-1,1)]),
     Bone('paper','body',(0,92,3),[Cube((-20,71,3),(40,21,0),'ivory',{'north':holes(),'south':holes(back=True)},['north','south'])]),
     Bone('torn','body',(0,92,3),[Cube((-20,71,3),(40,21,0),'ivory',{'north':holes(True),'south':holes(True,True)},['north','south'])]),
     *[Bone(n,'body',(0,52,-3),[Cube((-FW/2,35.8,round(-3.2-.05*i,2)),(FW,FH,0),w,{'north':visage(k)},['north'])]) for i,(n,k) in enumerate(MOODS.items())],
     # Its candles are its arms.
     *[Bone(f'arm_{n}','body',(33*s,50,-3),[Cube((X(s,31,6),48,-6),(6,4,6),'gilt',pl('gilt')),Cube((X(s,34,3),48.5,-16),(3,3,12),'gilt'),Cube((X(s,31.5,8),51,-20),(8,2,8),'gilt',pl('gilt')),Cube((X(s,33.5,4),53,-18),(4,9,4),'ivory')]) for n,s in(('left',-1),('right',1))],
     *[Bone(f'flame_{n}',f'arm_{n}',(35.5*s,62,-16),[Cube((35.5*s-1.5,62,-17.5),(3,4,3),'fire'),Cube((35.5*s-.5,66,-16.5),(1,2,1),'fire')]) for n,s in(('left',-1),('right',1))],
     *[Bone(f'pedal_{n}','body',(x,5,-4),[Cube((x-1.5,3.6,-12),(3,2,9),'gilt')]) for n,x in(('left',-6),('middle',0),('right',6))],
     # Every note it plays leaves through this.
     Bone('box_1','body',(46,8,4),[Cube((38,6,-6),(18,46,20),'plate',{**PANEL,'north':cones}),Cube((37,51.6,-7),(20,4,22),'steel',STEEL),Cube((37,4,-7),(20,4,22),'steel',STEEL),Cube((41,55,-2),(12,7,10),'plate',{**P,'north':lambda im:lamp(im,6,3)})]),
     Bone('box_2','body',(0,24,0),[Cube((-34,20,-4),(72,5,1),'steel',STEEL),Cube((-34,20,14),(72,5,1),'steel',STEEL),*[Cube((X(s,32.4,2),19.8,-4.6),(2,5,20),'steel',STEEL) for s in(-1,1)],Cube((-6,17,-7),(12,10,4),'plate',{**P,'north':lambda im:lamp(im,6,2)})]),
     Bone('box_3','body',(30,70,8),[Cube((24,69.5,9),(3,14,3),'coal'),Cube((26.4,81,9.4),(20,3,2),'coal'),Cube((44,60,9.6),(3,22,2),'coal'),Cube((20,72,6),(10,7,8),'plate',{**P,'north':lambda im:lamp(im,4,2)})])]
    return out
KEYS=[f'key_{i}' for i in range(1,9)]
def keys(d=None,k=1): return {n:((-11*k if n==f'key_{d}' else 0,0,0),) for n in KEYS}
def arms_(l=0,r=None,o=0): r=l if r is None else r; return {'arm_left':((l,-o,0),),'arm_right':((r,o,0),)}
def flames(k=1): return {'flame_left':(None,None,(1,k,1)),'flame_right':(None,None,(1,k,1))}
def lids(a=0): return {'lid_left':((0,0,a),),'lid_right':((0,0,-a),)}
def paper(y=0,torn=False,roll=0): return {'paper':((y,0,0),None,OFF if torn else ON),'torn':((y,0,0),None,ON if torn else OFF),'roll':((roll,0,0),)}
def pedals(l=0,m=0,r=0): return {'pedal_left':((-l,0,0),),'pedal_middle':((-m,0,0),),'pedal_right':((-r,0,0),)}
def off(a=0,b=0,c=0): return {'box_1':((0,0,-a),(abs(a)*.12,0,0)),'box_2':((0,b*.3,b),(0,0,-abs(b)*.15)),'box_3':((0,0,c),(0,abs(c)*.1,0))}
REST=up(body(),keys(),arms_(),flames(),lids(),paper(),pedals(),off())
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    def calm(t): return up(body(.8*sn(t),0,.8*sn(t+.25),(0,.5*sn(2*t),0)),arms_(3*sn(t),-3*sn(t)),flames(1+.2*sn(3*t)),lids(3+3*sn(2*t)),paper(2*sn(t),roll=0),pedals(4+4*sn(2*t)))
    A('idle',2,'loop',[(round(.1*i,2),calm(i/20)) for i in range(21)],[('face',0),('face_squint',1.5),('face',1.65)])
    # It waddles on its castors, one side and then the other.
    A('move',1,'loop',[(round(.05*i,2),(lambda t:up(calm(t),body(1.5*cs(2*t),5*sn(t),5*sn(t),(0,1.6*abs(sn(t)),0)),arms_(10*sn(t),-10*sn(t)),lids(6*abs(sn(t)))))(i/20)) for i in range(21)])
    # Takes a breath, and the roll runs back to where the phrase starts.
    wind=lambda k,s=0:up(body(6*k,0,s*.8*k,(0,1.5*k,3*k)),arms_(40*k,o=10*k),flames(1+.8*k),lids(14*k+5*s*k),paper(-4*k+3*s*k,roll=-360*2*k),pedals(20*k,20*k,20*k))
    A('telegraph_phrase',1,'hold',[(0,calm(0)),*[(round(.1*n,2),wind(n/10*1.0,(-1)**n)) for n in range(1,10)],(1,wind(1.05))],[('face',0),('face_up',.15),('face_mad',.75)])
    def hit(n,k=1): x=(n-4.5)/3.5; return up(body(-5*k,-4*x*k,-3*x*k,(0,-1.4*k,-2*k),(1+.03*k,1-.04*k,1)),keys(n,k),arms_(-16*k,o=0),flames(1+.6*k),lids(26*k),paper(7*k),pedals(*[18*k if (n+j)%3==0 else 0 for j in range(3)]))
    def lift(n): x=(n-4.5)/3.5; return up(body(3,-2*x,0,(0,1.4,1),(.985,1.025,1)),keys(),arms_(14),flames(1),lids(3),paper(-3),pedals())
    def phrase(order,turn,gap=.5):
        ks=[]
        for i,n in enumerate(order):
            t=gap*i; r=turn*45*i; ks+=[(round(t,2),up(hit(n),{'roll':((r,0,0),)}),*(() if not i else (IN,))),(round(t+.1,2),up(hit(n,.55),{'roll':((r+turn*4,0,0),)})),(round(t+.35,2),up(lift(n),{'roll':((r+turn*30,0,0),)}),S)]
        return ks+[(round(gap*8,2),up(hit(order[0]),{'roll':((turn*360,0,0),)}),IN)]
    # Eight notes, one every half second: the shot leaves as the key goes down, at 0, 0.5, 1.0 ...
    A('attack_phrase',4,'loop',phrase(range(1,9),1),[('face_shout',0)])
    A('attack_reverse',4,'loop',phrase(range(8,0,-1),-1),[('face_mad',0)])
    A('attack_note',.4,'once',[(0,up(calm(0),keys())),(.05,up(hit(4.5),keys()),Q),(.15,up(hit(4.5,.5),keys())),(.25,up(lift(4.5)),S),(.4,calm(0),S)],[('face_shout',0),('face',.3)])
    # Something heavy went in at the top.
    def daze(t): return up(body(4+1.5*sn(t),0,4*sn(t),(0,-1.5,2)),keys(),{n:((-9*max(0,sn(t+i/8)),0,0),) for i,n in enumerate(KEYS)},arms_(-50+8*sn(t),-50-8*sn(t),20),flames(.4+.1*sn(3*t)),lids(112+5*sn(2*t)),paper(8*sn(t),True,20*sn(t)),pedals(20,0,20),{'box_1':((0,0,-6-3*sn(t)),(1,0,0),ON)})
    A('yanked',.6,'hold',[(0,lift(4)),(.05,up(body(-3,0,0,(0,-5,0),(1.08,.86,1.06)),lids(-3),paper(0),arms_(60),{n:((14,0,0),) for n in KEYS}),IN),(.15,up(body(4,0,5,(0,4,2),(.95,1.08,.97)),lids(150),paper(-50,True,300),arms_(80,o=30),{n:((-13 if i%2 else 10,0,0),) for i,n in enumerate(KEYS)},flames(2)),OUT),(.35,up(daze(0),body(6,0,-4,(0,-2,2),(1.03,.96,1)),paper(20,True,100)),IN),(.6,daze(0),S)],[('face_wide',0),('face_dizzy',.3)])
    A('stunned',2,'loop',[(round(.1*i,2),daze(i/20)) for i in range(21)],[('face_dizzy',0)])
    # A new roll. Lids shut, and it straightens up.
    A('recover',.8,'once',[(0,daze(0)),(.25,up(body(6,0,0,(0,1,2)),lids(120),paper(-20,True,-200),arms_(60)),S),(.3,up(body(6),lids(120),paper(-10,False,-260),arms_(60))),(.45,up(body(-4,0,0,(0,-1.5,-1)),lids(-2),paper(6,False,-360),arms_(-10)),IN),(.8,up(calm(0),paper(0,roll=-360)),S)],[('face_squint',0),('face_mad',.4),('face',.7)])
    strain=lambda s:up(body(2,0,1.4*s),keys(4 if s>0 else 5),arms_(70+4*s,o=16),lids(8+6*s),paper(4*s),off(1.6*s,1*s,5*s))
    A('strain',1,'loop',[(round(.05*i,2),strain((-1)**i)) for i in range(21)],[('face_squint',0)])
    A('break',1.5,'once',[(0,daze(0)),*[(round(.05*n,2),up(daze(n/40),off((-1)**n*n*.5,(-1)**n*n*.4,(-1)**n*n*1.2))) for n in range(1,17)],(.95,up(body(5,0,0,(0,6,0),(.96,1.07,1)),lids(100),paper(-30),arms_(140,o=30),off(70,60,90),{n:((10,0,0),) for n in KEYS},flames(2.4)),OUT),(1.1,up(body(-4,0,0,(0,-2,0),(1.04,.94,1)),lids(-2),paper(10),arms_(0),off()),IN),(1.25,up(body(2),lids(10),paper(-4)),S),(1.5,calm(0),S)],[('face_dizzy',0),('face_wide',.85),('face_mad',1.2)])
    # It plays one note. It listens. Nothing flies out. Then it plays what it was built for.
    def rag(t):
        n=(1,5,3,6,2,7,4,8)[int(t*8)%8]; m=(4,1,6,2,8,3,7,5)[int(t*8+.5)%8]; b=abs(sn(4*t))
        return up(body(2-3*b,5*sn(t),5*sn(2*t),(0,2.4*b,0)),{k:((-11 if k in(f'key_{n}',f'key_{m}') else 0,0,0),) for k in KEYS},arms_(60+30*sn(2*t),60-30*sn(2*t),20),flames(1.3+.3*sn(4*t)),lids(18*b),paper(5*sn(2*t),roll=360*t),pedals(20*b,0,20*(1-b)))
    A('freed',4.4,'once',[(0,calm(0)),(.4,up(body(3,0,4),lids(6)),S),(.7,up(body(3,0,4),lids(6))),(.75,up(body(-2,0,3),keys(3),lids(14)),IN),(.9,up(body(-2,0,3),keys(3,.8),lids(6))),(1.05,up(body(5,0,-3,(0,1,2)),arms_(40),lids(3)),S),(1.6,up(body(5,0,-4,(0,1,2)),arms_(44),lids(3))),(1.65,up(body(-2,0,-2),keys(6),lids(14)),IN),(1.8,up(body(-2,0,-2),keys(6,.8),lids(6))),(2,up(body(4,0,0,(0,1,1)),arms_(50),lids(4)),S),(2.3,up(body(4,0,0,(0,1,1)),arms_(50),lids(4))),*[(round(2.4+.05*i,2),rag(i/40)) for i in range(41)]],[('face',0),('face_squint',.35),('face_wide',.8),('face_up',1.05),('face_wide',1.7),('face_glad',2.35)])
    A('happy',2,'loop',[(round(.05*i,2),rag((i%40)/40) if i<40 else up(rag(0),{'roll':((360,0,0),)})) for i in range(41)],[('face_glad',0)])
    low=up(body(0,0,0,(0,0,0),(1.05,.9,1.05)),lids(0)); R=lambda y,s=ON:{'root':(Z,(0,y,0),s)}
    A('spawn',1.6,'once',[(0,up(low,R(0,(.01,)*3))),(.25,up(body(0,0,0,Z,(.96,1.08,.96)),lids(60),R(14)),OUT),(.45,up(low,R(0)),IN),(.6,up(body(),R(0)),S),*[(round(.65+.1*i,2),up(hit(i+1,.8),R(0))) for i in range(8)],(1.6,up(calm(0),R(0)),S)],[('face_squint',0),('face_glad',.6),('face',1.45)])
    M.out['hurt']=HURT
    A('death',.6,'hold',[(0,root()),(.1,root(sc=(1.08,)*3),Q),(.6,root(sc=OFF),IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': b=whole(piano()); deliver_shared('player_piano',b,plant(b,moves(),skip=('box_1','box_2','box_3'),leave=('death','hurt')),[6,6.5,3],(512,256),lit=(MAT['fire'][0],MAT['fire'][1],MAT['fire'][3]))
