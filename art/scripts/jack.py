"""Jack, The Toy Chest's boss (docs/BOSSES.md 38 and 39).

    python3 art/scripts/jack.py      needs Pillow
"""
from boss_kit import *

tones('sage','7FA57A','A6C6A0','5C8258','8FB38A','5C8258')
tones('frame','EADBB6','F8EED3','C6B184','F0E3C4','C6B184')
tones('inside','3A342E','4A433B','28241F','4A433B','28241F')
tones('brass','DDAA3C','F8D880','A5781E','EAB950','A5781E')
tones('glove','C8452F','E4705A','932A1B','D4553E','932A1B')
tones('mitt','F6EDDA','FFFBF0','D0C0A0','FAF3E4','D0C0A0')

BIG=["..................","..................","....##......##....","....##......##....","....##......##....","....##......##....","..................",".cc............cc.",".cc############cc.","...#tttttttttt#...","....##########....",".................."]
MOODS={**ROSY,'face':BIG}
HIGH=10   # of one piece of the spring

def jack():
    P=PLATE
    def spiral(im):
        W,H=im.size; grain('sage',4,nails=False)['north'](im); cx,cy=W/2,H/2
        for i in range(900):
            a=i/900*5.6*math.pi; r=1+a*.62; x,y=int(cx+r*math.cos(a)*1.15),int(cy+r*math.sin(a)*.95)
            if 0<=x<W and 0<=y<H: im.putpixel((x,y),MAT['frame'][0]); x+1<W and im.putpixel((x+1,y),MAT['frame'][0])
    side=grain('sage',4,nails=False); fr=grain('frame',3,nails=False)
    walls=[Cube((-20,2,-21),(40,26,2),'sage',{**side,'north':spiral,'south':fill('3A342E')}),Cube((-20,2,19),(40,26,2),'sage',{**side,'north':fill('3A342E')}),Cube((-21,2,-19),(2,26,38),'sage',{**side,'east':fill('3A342E')}),Cube((19,2,-19),(2,26,38),'sage',{**side,'west':fill('3A342E')}),Cube((-19,1,-19),(38,3,38),'inside')]
    edges=[Cube((x,0,z),(4,30,4),'frame',fr) for x in(-22,18) for z in(-22,18)]+[Cube((-18,y,z),(36,3,3),'frame',fr) for y in(0,27) for z in(-22,19)]+[Cube((x,y,-18),(3,3,36),'frame',fr) for y in(0,27) for x in(-22,19)]
    def lining(im):   # inside the lid: stripes, like a toy's
        W,H=im.size; im.paste(MAT['frame'][0],(0,0,W,H))
        for x in range(4,W-4,6): im.paste(MAT['paint'][1],(x,4,min(x+3,W-4),H-4))
    def coil(n,y): return Bone(n,'box',(0,y,0),[c for i,w in enumerate((18,14,18)) for a,b in((w,w-8),(w-8,w)) for c in[Cube((-a/2,y+[0,4,7][i]-(.03 if a<b else 0),-b/2),(a,2,b),'brass')]])
    body=tube(16,34,9,'sage',None,False,True)+tube(24,42,2,'frame',None,True,True)+[Cube((-1,y,-9),(2,2,2),'brass') for y in(35,39)]
    for i in range(12):
        x,z=rim(23,30*i); body.append(Cube((round(x-2,2),37+i%2,round(z-2,2)),(4,6-i%2,4),'paint' if i%2 else 'sage'))
    def limb(n,s):
        X=lambda a,w: a if s>0 else -a-w
        m='paint' if s>0 else 'sage'
        return Bone(n,'body',(8*s,41,0),[Cube((X(7,5),31,-2.5),(5,11,5),m,grain(m,2,nails=False)),Cube((X(6.5,6),29.5,-3),(6,2,6),'frame'),Cube((X(6,7),23,-3.5),(7,7,7),'mitt',grain('mitt',3,nails=False)),Cube((X(4.5,3),25,-4),(3,4,3),'mitt')])
    def horn(n,s):
        X=lambda a,w: a if s>0 else -a-w
        m='sage' if s>0 else 'paint'
        return Bone(n,'head',(8*s,62,0),[Cube((X(7,9),60.5,-4),(9,6,8),m,grain(m,2,nails=False)),Cube((X(14,6),57,-3),(6,7,6),m,grain(m,4,nails=False)),Cube((X(15.5,4),54,-2),(4,3,4),m),Cube((X(15,5),49.5,-2.5),(5,5,5),'brass'),Cube((X(16.5,2),48.5,-3),(2,2,6),'ink')])
    def disc(x,z): return [Cube((x,0,z-3),(4,10,6),'ink'),Cube((x,2,z-5),(4,6,10),'ink'),Cube((x-.3 if x<0 else x+.3,1.02,z-4),(4,8,8),'ink'),Cube((x-1 if x<0 else x+3,3.5,z-1.5),(2,3,3),'brass'),Cube((x-.7 if x<0 else x+.7,4.3,z-4),(4,1,8),'frame')]
    ring=lambda i:Cube((-(5-i%2*2),19-(5-i%2*2),-24-4*i),(10-i%2*4,10-i%2*4,2),'brass')
    return [Bone('root',None,Z),
     Bone('box','root',Z,walls+edges),
     Bone('lid','box',(0,30,22),[Cube((-23,30,-23),(46,3,46),'frame',{**fr,'down':lining}),Cube((-18,33,-18),(36,1,36),'sage',side)]),
     Bone('crank','box',(22,16,0),[Cube((21,15,-1),(7,2,2),'brass'),Cube((26,15,-1),(2,9,2),'brass'),Cube((26,22,-2),(7,4,4),'paint')]),
     *[coil(f'spring_{i+1}',4+HIGH*i) for i in range(3)],
     Bone('body','box',(0,34,0),body),limb('arm_left',-1),limb('arm_right',1),
     Bone('head','body',(0,44,0),drum(28,44,15,'cream',lambda o,sz:grain('cream',4,nails=False))+tube(29,58.5,3,'frame',None,True,True)+[Cube((0,61,-8),(9,5,16),'sage',grain('sage',2,nails=False)),Cube((-9,61,-8),(9,5,16),'paint',grain('paint',2,nails=False))]),
     *faces('head',(0,50,-14),(-9,46,-14.4),MOODS),horn('horn_left',-1),horn('horn_right',1),
     Bone('glove_spring','box',(0,19,-20),[ring(i) for i in range(12)]),
     Bone('glove','box',(0,19,0),[Cube((-7,12,0),(14,14,5),'frame',fr),Cube((-12,9,-16),(24,20,16),'glove',grain('glove',3,nails=False)),Cube((-10,11,-20),(20,16,4),'glove',grain('glove',5,nails=False)),Cube((9,15,-13),(7,10,10),'glove',grain('glove',4,nails=False))]),
     Bone('wheels','box',(0,5,0),[]),Bone('wheels_front','wheels',(0,5,-13),disc(-26,-13)+disc(22,-13)),Bone('wheels_back','wheels',(0,5,13),disc(-26,13)+disc(22,13)),
     Bone('box_1','box',(0,20,-23),[Cube((-4,19,-24.5),(8,8,3),'steel'),Cube((-1,21,-25),(2,3,1),'plate'),Cube((-3,27,-24),(2,4,2),'plate',P),Cube((-3,30,-24),(6,2,2),'plate',P),Cube((-17,5,-22.4),(12,13,1),'plate',P),Cube((-15,6,-23),(8,11,1),'plate',{'north':order})]),
     Bone('box_2','box',(0,15,0),[c for x in(-23,16) for y in(-0.02,24) for z in(-23,16) for c in[Cube((x,y,z),(7,7,7),'plate',P)] if y<9 or True]),
     Bone('box_3','head',(0,62,0),[Cube((-13,60.5,-15),(26,10,28),'plate',{**PANEL,'north':lambda im:lamp(im,10,4)}),*[Cube((x,60,z),(3,11,3),'steel') for x in(-14,11) for z in(-16,11)],Cube((-15,58,-3),(2,6,4),'steel'),Cube((13,58,-3),(2,6,4),'steel')])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

OPEN=108
def on(h=1,lean=(0,0),bend=(0,0),sc=ON,parts=None):
    """On his spring: h is how long that is, lean how far its top end bends (x, z), bend what he does on top of it.
    parts: the angle of each piece in x, for when it isn't an even curve."""
    x,y,z=0,4,0; out={}
    for i in range(3):
        ax,az=(parts[i],0) if parts else (lean[0]*(i+.5)/3,lean[1]*(i+.5)/3); a,b=math.radians(ax),math.radians(az); L=HIGH*h
        out[f'spring_{i+1}']=((round(ax,2),0,round(az,2)),(round(x,2),round(y-4-HIGH*i,2),round(z,2)),(1,round(h,3),1))
        x-=L*math.cos(a)*math.sin(b); y+=L*math.cos(a)*math.cos(b); z+=L*math.sin(a)
    out['body']=((round((0 if parts else lean[0])+bend[0],2),0,round(lean[1]+bend[1],2)),(round(x,2),round(y-34,2),round(z,2)),sc); return out
def lid(a): return {'lid':((a,0,0),)}
def crank(a): return {'crank':((-a,0,0),)}
def box(rot=Z,pos=Z,sc=ON): return {'box':(rot,pos,sc)}
def horns(a): return {'horn_left':((0,0,-a),),'horn_right':((0,0,a),)}
def head(rot=Z): return {'head':(rot,)}
def wheels(a): return {'wheels_front':((-a,0,0),),'wheels_back':((-a,0,0),)}
SHUT=up(on(.08,sc=(.62,.62,.62)),lid(0),arms(0,-4),horns(-30))
def moves():
    M=Moves(tuple(MOODS),{'lid':((OPEN,0,0),),'arm_left':((0,0,-12),),'arm_right':((0,0,12),),'glove':(None,None,OFF),'glove_spring':(None,None,OFF),
        **{f'spring_{i}':(None,None,ON) for i in(1,2,3)}}); A=M.add
    A('idle',2,'loop',[(0,up(on(1,(0,-9),(0,5)),horns(4))),(.5,up(on(1.08,(-3,0)),horns(-6),arms(6,18)),S),(1,up(on(1,(0,9),(0,-5)),horns(4)),S),(1.5,up(on(1.08,(-3,0)),horns(-6),arms(6,18)),S),(2,up(on(1,(0,-9),(0,5)),horns(4)),S)])
    A('move',1,'loop',[(0,on(1,(-6,-6))),(.5,on(1.06,(-6,6)),S),(1,on(1,(-6,-6)),S)])
    rattle=lambda t,k=1:up(SHUT,box((0,0,(-1)**round(t/.05)*1.2*k)),lid(2.5 if round(t/.05)%4==1 else 0))
    A('hidden',.5,'loop',[(round(.05*i,2),up(rattle(.05*i),crank(36*i))) for i in range(10)]+[(.5,up(rattle(0),crank(360)))],[('face',0)])
    A('pop',.4,'once',[(0,SHUT),(.1,up(on(1.75,sc=(.9,1.15,.9)),lid(136),arms(165,20),horns(40))),(.2,up(on(.8,sc=(1.06,.92,1.06)),lid(100),arms(120,50),horns(-30)),S),(.3,up(on(1.15),lid(112),arms(60,40),horns(10)),S),(.4,up(on(1,(0,-9),(0,5)),horns(4)),S)],[('face_shout',0),('face',.35)])
    A('duck',.3,'once',[(0,{}),(.1,up(on(1.15),arms(160,10),lid(112)),S),(.2,up(on(.12,sc=(.66,.62,.66)),arms(30,-4),horns(-30),lid(70)),IN),(.3,SHUT,IN)],[('face',0),('face_puff',.1)])
    # The box, the tune, and out.
    drop=lambda y,sc=ON,z=0:box((0,0,z),(0,y,0),sc)
    A('spawn',2,'once',[(0,up(SHUT,drop(120))),(.3,up(SHUT,drop(0)),IN),(.35,up(SHUT,drop(0,(1.1,.85,1.1)),lid(14)),Q),(.5,up(SHUT,drop(0,(.98,1.03,.98))),S),(.6,SHUT)]+[(round(.65+.05*i,2),up(rattle(.05*i,.6),crank(48*i))) for i in range(18)]+[(1.55,up(SHUT,drop(0,(1.05,.92,1.05)),crank(864)),S),(1.6,up(on(1.8,sc=(.9,1.15,.9)),lid(136),arms(165,20),horns(40),crank(864))),(1.7,up(on(.78,sc=(1.06,.92,1.06)),lid(100),arms(120,50),horns(-30),crank(864)),S),(1.85,up(on(1.12),arms(60,40),horns(10),crank(864)),S),(2,up(on(1,(0,-9),(0,5)),horns(4),crank(864)),S)],[('face',0),('face_shout',1.55),('face',1.9)])
    # Both arms up under the crate, that hangs over his head.
    lift=lambda h,z=0:up(on(h,(4,z),(0,-z*.5)),arms(174,-10),head((14,0,0)),horns(-12))
    A('telegraph_pitch',1.6,'hold',[(0,{}),(.25,up(on(.72),arms(40,20),horns(14)),S),(.6,lift(1.22),OUT)]+[(round(.6+.1*i,2),lift(1.22+.006*i,(-1)**i*(1+.2*i))) for i in range(1,8)]+[(1.4,up(on(1.2,(18,0),(6,0)),arms(170,-8),head((8,0,0)),horns(-20)),S),(1.6,up(on(1.24,(26,0),(8,0)),arms(172,-8),head((4,0,0)),horns(-24)),S)],[('face',0),('face_puff',.4),('face_mad',1.35)])
    A('attack_pitch',.6,'once',[(0,up(on(1.24,(26,0),(8,0)),arms(172,-8),head((4,0,0)),horns(-24))),(.05,up(on(1.3,(-44,0),(-12,0)),arms(96,0),head((16,0,0)),horns(30))),(.2,up(on(1.1,(-34,0),(-8,0)),arms(40,14),head((10,0,0)),horns(-10)),S),(.4,up(on(1,(12,0)),arms(-8,20)),S),(.6,{},S)],[('face_shout',0),('face',.45)])
    # Somebody threw one at him: it lands in his mitts and pushes him back, then it goes up over his head, and back in a high arc.
    got=lambda h,l,a=88:up(on(h,(l,0),(l*.3,0)),arms(a,-6),head((-l*.4,0,0)),horns(-l*.8))
    toss=up(on(1.2,(22,0),(6,0)),arms(168,-8),head((4,0,0)),horns(-20))
    A('telegraph_return',1.1,'hold',[(0,got(1.05,-14)),(.1,got(.74,34,96),Q),(.22,got(1.08,-8,100),S),(.34,got(1,4),S),(.6,lift(1.22),OUT),(.7,lift(1.23,3),S),(.8,lift(1.23,-3),S),(1.1,toss,S)],[('face_puff',0),('face_glad',.3),('face_shout',1)])
    A('attack_return',.6,'once',[(0,toss),(.05,up(on(1.25,(-20,0),(-8,0)),arms(118,0),head((6,0,0)),horns(24))),(.2,up(on(1.12,(-16,0),(-4,0)),arms(80,10)),S),(.6,up(on(1,(-6,-4)),arms(78,24)),S)],[('face_shout',0),('face_glad',.2)])
    # Arms out for the next one.
    A('ready',.8,'loop',[(0,up(on(1,(-6,-4)),arms(78,24),horns(4))),(.2,up(on(.92,(-8,0)),arms(84,16),horns(-6)),S),(.4,up(on(1,(-6,4)),arms(78,24),horns(4)),S),(.6,up(on(.92,(-8,0)),arms(84,16),horns(-6)),S),(.8,up(on(1,(-6,-4)),arms(78,24),horns(4)),S)],[('face_glad',0)])
    ha=lambda i:up(on(1.04 if i%2 else .86,(14 if i%2 else 6,3*(-1)**(i//2))),arms(58,-34),head((-16 if i%2 else -4,0,4*(-1)**(i//2))),horns(14 if i%2 else -12))
    A('giggle',.8,'loop',[(round(.1*i,2),ha(i%8),S) if i else (0,ha(0)) for i in range(9)],[('face_glad',0)])
    wind=lambda a,l=18:up(on(1.06,(l,6),(4,0)),{'arm_right':((a,0,20),)},arm('left',70,0,10),head((-8,0,0)))
    A('telegraph_glove',1,'hold',[(0,{}),(.2,wind(-60),S),*[(round(.2+.1*i,2),wind(-60-90*i,18+i)) for i in range(1,8)],(1,wind(-60-690,28),S)],[('face',0),('face_mad',.15)])
    # The glove itself: out 11 blocks in a quarter of a second, and slowly back. The same numbers as in JackEntity.
    REACH=176; far=lambda t:REACH*(t/.25 if t<=.25 else max(0,1-(t-.25)/.7)); gp,gs,sp=[],[],[]
    for i in range(20):
        t=round(.05*i,2); f=far(t); gp.append((t,(0,0,round(-f,1)))); k=min(1,max(.01,f/40)); gs.append((t,(k,k,k))); s=max(.01,(f-20)/48) if f>20 else .01; sp.append((t,(min(1,f/40) or .01,min(1,f/40) or .01,round(s,3))))
    gs[0]=sp[0]=(0,OFF); gs[-1]=sp[-1]=(.95,OFF)
    after=up(on(1.35,(-52,0),(-14,0)),arm('right',92,0),arm('left',-30,30),head((22,0,0)),horns(24))
    A('attack_glove',.95,'once',[(0,wind(-60-690,28)),(.05,up(on(1.2,(-40,0),(-10,0)),{'arm_right':((-630,0,0),)},arm('left',-30,30),head((20,0,0)),horns(30))),(.25,up(after,{'arm_right':((-628,0,0),)}),OUT),(.6,up(on(1.1,(-24,0),(-6,0)),{'arm_right':((-650,0,6),)},arm('left',-10,20),head((10,0,0))),S),(.95,{'arm_right':((-720,0,12),)},S)],[('face_shout',0),('face',.75)],
        {'glove':{'position':gp,'scale':gs},'glove_spring':{'scale':sp}})
    # Lid shut, off on its wheels.
    rock=lambda x,a,l=0:up(SHUT,box((x,0,0),(0,abs(x)*.38,0)),wheels(a),crank(a),lid(l))
    A('telegraph_roll',1.3,'hold',[(0,SHUT),(.2,rock(5,-40),S),(.4,rock(-5,40),S),(.6,rock(6,-50),S),(.8,rock(-6,50,4),S),(1,rock(8,-70),S),(1.3,up(rock(9,-90)),S)],[('face',0)])
    A('attack_roll',.4,'loop',[(0,rock(9,-90)),(.1,rock(7,90,9)),(.2,rock(9,270,0)),(.3,rock(7,450,6)),(.4,rock(9,630,0))],[('face_dizzy',0)])
    A('strain',1,'loop',shaking(0,1,(up(on(1.1,(0,3)),arms(150,20)),up(on(1.1,(0,-3)),arms(150,20))),.1),[('face_mad',0)])
    A('yanked',.5,'loop',[(0,up(on(1.3,(-20,-14)),arms(150,30),horns(20))),(.25,up(on(1.3,(-20,14)),arms(170,10),horns(-20)),S),(.5,up(on(1.3,(-20,-14)),arms(150,30),horns(20)),S)],[('face_dizzy',0)])
    # Over the front edge, bells swinging.
    hang=lambda z,b:up(on(2.1,(0,0),(-116+b,0),parts=(-4,-16,-84)),{'arm_left':((-116-b,0,z),),'arm_right':((-116-b,0,z),),'head':((62,0,z),),'horn_left':((0,0,z*2+20),),'horn_right':((0,0,z*2-20),)})
    A('stunned',2,'loop',[(0,hang(-9,0)),(.5,hang(0,4),S),(1,hang(9,0),S),(1.5,hang(0,4),S),(2,hang(-9,0),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,hang(-9,0))]+[(round(.05*i,2),hang(-9+9*i/16+(-1)**i*(1+i/3),(-1)**i*i/5)) for i in range(1,17)]+[(.95,up(on(1.9,(0,0),(-124,0),parts=(-4,-16,-90)),arms(-60,20)),S),(1,up(on(1.9,(-60,0),(-20,0)),arms(60,60),horns(40))),(1.1,up(on(1.9,(30,0),(10,0)),arms(150,50),horns(-30)),S),(1.25,up(on(.8,(-12,0)),arms(60,40),horns(20)),S),(1.4,up(on(1.12,(4,0)),arms(10,24)),S),(1.5,{},S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.25),('face',1.45)])
    M.out['hurt']=HURT
    boo=lambda h,z=0,a=0:up(on(h,(0,z),(0,-z*.5)),arms(62,34+a,30),head((-4,0,z*.4)),horns(12+a))
    A('freed',3,'once',[(0,{}),(.3,up(on(.8),arms(20,10)),S),(.7,up(on(.3,sc=(.9,.9,.9)),arms(0,-4),horns(-24),lid(80)),S),(1.1,up(on(.24,sc=(.9,.9,.9)),arms(0,-4),horns(-24),lid(70))),(1.2,up(on(2.5,sc=(.92,1.12,.92)),arms(150,60),horns(50),lid(134))),(1.35,up(boo(1.9),lid(110)),S),(1.55,boo(2.3,0,10),S),(1.75,boo(2,4),S),(1.95,boo(2.2,-4,8),S),(2.3,boo(2,4),S),(2.65,boo(1.6,-2),S),(3,boo(1.3),S)],[('face',0),('face_puff',.5),('face_shout',1.15),('face_glad',1.7)])
    A('happy',4,'loop',[(0,boo(1.3)),(.5,boo(1,5,-6),S),(1,boo(1.35,8,4),S),(1.5,boo(1,5,-6),S),(2,boo(1.3),S),(2.5,boo(1,-5,-6),S),(3,boo(1.35,-8,4),S),(3.5,boo(1,-5,-6),S),(4,boo(1.3),S)],[('face_glad',0)])
    A('death',.6,'hold',[(0,{'root':(None,None,ON)}),(.1,{'root':(None,None,(1.08,)*3)},Q),(.6,{'root':(None,None,OFF)},IN)],[('face_dizzy',0)])
    return M.out
if __name__=='__main__': deliver('jack',jack(),moves(),[24,8,3],(512,512))
