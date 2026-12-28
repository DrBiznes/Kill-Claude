"""The Concierge, boss of The Ice Hotel, and the suitcase it throws (docs/layers/cold_storage/README.md 4b).

    python3 art/scripts/concierge.py      needs Pillow

A brass reception bell on a luggage trolley. The gray "noise reduction": box_1 and box_2 are the halves of the hood, box_3 the collar bolted round its foot.
Its forearms slide out of the upper arms, so that it can reach its own button.
"""
from branch_kit import *

tones('gilt','E0AC3E','FFE08A','A8761E','EDBE55','A8761E')
tones('rug','B8332F','DB5A4E','86201F','C7423B','86201F')
tones('glove','F6F2E8','FFFFFF','CFC8B8','FBF8F0','CFC8B8')
tones('wood','5A3626','7B4E38','3B2117','68412F','3B2117')
tones('hide','9A5F34','BF8450','6D3F20','AB6E40','6D3F20')
tones('hide_teal','2F7C7C','56A8A4','1E5658','3A8C8A','1E5658')
tones('foam','2C2C32','45454E','1B1B20','36363E','1B1B20')
pl=lambda m,s=3: grain(m,s,nails=False)
def X(s,a,w): return a if s>0 else -a-w
def case_(x,y,z,w,k,d,mat='hide',seed=3,flat=False):
    """A suitcase with two straps, brass corners and a handle on its narrow side: on top, or in front when it lies flat."""
    strap='wood'; out=[Cube((x,y,z),(w,k,d),mat,pl(mat,seed))]
    for a in(x+2,x+w-4): out.append(Cube((a,y-.5,z-.5),(2,k+1,d+1),strap))
    if flat: out+=[Cube((x+w/2-3,y+k/2-1,z-2),(1,2,2),'gilt'),Cube((x+w/2+2,y+k/2-1,z-2),(1,2,2),'gilt'),Cube((x+w/2-3,y+k/2-.9,z-3),(6,2,1),strap)]
    else: out+=[Cube((x+w/2-3,y+k,z+d/2-1),(1,2,2),'gilt'),Cube((x+w/2+2,y+k,z+d/2-1),(1,2,2),'gilt'),Cube((x+w/2-3,y+k+1.8,z+d/2-.9),(6,1,2),strap)]
    return out
def tag(im): im.paste(MAT['glove'][0],(0,0,*im.size)); im.paste(MAT['rug'][0],(1,1,im.size[0]-1,2))

def desk():
    P=PLATE; band={s:pl('gilt',6)['north'] for s in SIDES}
    def wheel(n,x,z): return Bone(n,'trolley',(x,3,z),[Cube((x-1,0,z-3),(2,6,6),'foam'),Cube((x-1.05,1,z-3.6),(2,4,7),'foam'),Cube((x-1.4,2,z-1),(3,2,2),'gilt')])
    def arm_(n,s):
        x=16.5*s
        return [Bone(f'arm_{n}','bell',(x,27,0),[Cube((x-2.5,24.5,-2.5),(5,5,5),'gilt',pl('gilt',9))]),Bone(f'stick_{n}',f'arm_{n}',(x,25,0),[Cube((x-1.5,14,-1.5),(3,11,3),'gilt')]),
          Bone(f'fore_{n}',f'arm_{n}',(x,15,0),[Cube((x-2,13.4,-2),(4,3,4),'gilt')]),Bone(f'rod_{n}',f'fore_{n}',(x,15,0),[Cube((x-1,5,-1),(2,10,2),'wood')]),
          Bone(f'hand_{n}',f'fore_{n}',(x,6,0),[Cube((x-2.5,4.4,-2.5),(5,2,5),'glove'),Cube((x-3,-.6,-2),(6,5,4),'glove'),Cube((x-2.9,-2.4,-1.9),(2,2,4),'glove'),Cube((x-.9,-2.8,-1.95),(2,3,4),'glove'),Cube((x+1.1,-2.2,-1.9),(2,2,4),'glove'),Cube((X(s,14,2) if s>0 else -16,.6,-3.6),(2,4,2),'glove')])]
    def shell(n,s):
        c=[Cube((X(s,12.5,4),32,-9),(4,18,18),'plate',PANEL),Cube((X(s,6,8),32.05,-14),(8,18,7),'plate',PANEL),Cube((X(s,6,8),32.05,7),(8,18,7),'plate',PANEL),Cube((X(s,.1,7),32.1,-16.4),(7,18,4),'plate',PANEL),Cube((X(s,.1,7),32.1,12.4),(7,18,4),'plate',PANEL),
           Cube((X(s,.1,12),49.6,-12),(12,3,24),'plate',P),Cube((X(s,.1,8),52.4,-8),(8,2,16),'steel'),Cube((X(s,.05,13),31.2,-17.2),(13,2,5),'steel'),Cube((X(s,13,4),31.2,-13),(4,2,26),'steel'),
           # an ear pad each
           Cube((X(s,16,3),34,-6),(3,12,12),'foam',pl('foam',4)),Cube((X(s,16.05,3),36,-7.5),(3,8,15),'foam',pl('foam',5)),Cube((X(s,18.6,2),36,-4.5),(2,8,9),'plate',{**P,'east':lambda im:lamp(im,5,2),'west':lambda im:lamp(im,5,2)})]
        if s>0: c.append(Cube((2,36,16),(9,11,1),'plate',{**P,'south':order}))
        return Bone(n,'bell',(0,32,0),c)
    collar=[*[Cube((X(s,15.6,4),10.5,-10),(4,5,20),'plate',P) for s in(-1,1)],*[Cube((X(s,10,8),10.55,z),(8,5,6),'plate',P) for s in(-1,1) for z in(-15.6,9.6)],Cube((-10.4,10.6,-19),(21,5,4),'plate',P),Cube((-10.4,10.6,15),(21,5,4),'plate',P),
        *[Cube((x,11.6,-20),(3,3,2),'steel') for x in(-9.4,6.4)],*[Cube((X(s,18.8,2),11.6,z),(2,3,3),'steel') for s in(-1,1) for z in(-7,4)],Cube((-3.5,11,-19.8),(7,4,1),'plate',{**P,'north':lambda im:lamp(im,4,1)})]
    return [Bone('root',None,Z),
     Bone('trolley','root',(0,3,3),[Cube((-19,4.5,-17),(38,3,48),'gilt',pl('gilt',4)),Cube((-17,7.2,-15),(34,1,44),'rug',pl('rug')),Cube((-19.6,5,-17.6),(4,4,4),'gilt'),Cube((15.6,5,-17.6),(4,4,4),'gilt'),
        *[Cube((X(s,16,2),7,28),(2,38,2),'gilt') for s in(-1,1)],Cube((-14,47,28),(28,2,2),'gilt'),*[Cube((X(s,13.5,4),44.6,27.9),(4,3,2),'gilt') for s in(-1,1)],Cube((-16,26,28.1),(32,2,2),'gilt'),Cube((-2,49,28),(4,3,2),'gilt')]),
     wheel('wheel_1',-14,-12),wheel('wheel_2',14,-12),wheel('wheel_3',-14,25),wheel('wheel_4',14,25),
     Bone('case_1','trolley',(-6,8,24),case_(-15,8.2,20.6,17,12,6,'hide',3)),Bone('case_2','trolley',(9,8,24),case_(3,8.2,20.8,12,15,6,'hide_teal',5)),Bone('case_3','trolley',(-5,22,24),case_(-13,22.4,21,13,9,5,'rug',7)),
     Bone('bell','trolley',(0,8,0),tube(30,8,3,'wood',pl('wood'),True)+tube(34,10.8,3,'gilt',band,True,True)+tube(31,13.6,5,'gilt',pl('gilt',5),True)+tube(28,18.4,15,'gilt',pl('gilt',7),True)+tube(24,33.2,4,'gilt',pl('gilt',8),True)+tube(17,37,3,'gilt',pl('gilt',3),True)+[
        Cube((-1.5,16.6,-16),(3,3,2),'rug'),Cube((-6,16,-15.8),(5,4,2),'rug',pl('rug',4)),Cube((1,16,-15.8),(5,4,2),'rug',pl('rug',5))]),
     Bone('button','bell',(0,40,0),[Cube((-1.5,39,-1.5),(3,4,3),'steel'),Cube((-4,42.6,-4),(8,3,8),'gilt',pl('gilt',11)),Cube((-3,45,-3),(6,1,6),'gilt')]),
     *faces('bell',(0,26,-14),(-9,20.6,-14.5),ROSY),*arm_('left',-1),*arm_('right',1),
     shell('box_1',-1),shell('box_2',1),Bone('box_3','bell',(0,13,0),collar)]
def luggage():
    return [Bone('root',None,Z),Bone('case','root',(0,0,0),case_(-7,.5,-5,14,5,9,'hide',3,True)+[Cube((3,1.5,-5.6),(3,3,1),'glove',{'north':tag})])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

def bell(rot=Z,pos=Z,sc=ON): return {'bell':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def cart(rot=Z,pos=Z): return {'trolley':(rot,pos)}
def button(y): return {'button':(None,(0,y,0))}
def fore(side,x=0,z=0,reach=0,hand=0):
    """The elbow: x bends it forward, z inward. reach slides it out."""
    s=1 if side=='right' else -1; return {f'fore_{side}':((x,0,-z*s),),f'rod_{side}':(None,None,(1,round(1+reach/9,3),1)),f'hand_{side}':((hand,0,0),(0,-reach,0))}
def wheels(a): return {f'wheel_{i}':((-a,0,0),) for i in(1,2,3,4)}
def cases(k=1,z=0): return {f'case_{i}':((0,0,z*(1 if i%2 else -1)),None,(k,)*3) for i in(1,2,3)}
def hood(x=0,z=0,y=0,l=0,w=1): return {'box_1':((x,0,z+l),(-l*.3,y,0),(w,1,w)),'box_2':((x,0,z-l),(l*.3,y,0),(w,1,w))}
FRONT=up(arm('left',36,-2,-4),fore('left',52,58))       # a hand before its waistcoat
BACK=up(arm('right',-34,10),fore('right',-30,40))       # and one behind its back
REST=up(FRONT,BACK)
def PRESS(y=0,long=11):
    """The right hand over its own button, y pixels above the hood. The arm goes up outside the ear pad, slid out by that much."""
    t=math.radians(12); off=3 if long>8 else 0; ex,ey=16.5+off+(12+long)*math.sin(t),27+(12+long)*math.cos(t); dx,dy=ex,57+y-ey
    return up(arm('right',180,12,0,(off,0,0)),fore('right',0,round(math.degrees(math.atan2(dx,dy))+12,1),round(math.hypot(dx,dy)-11,2)),{'stick_right':(None,None,(1,round(1+long/11,3),1)),'fore_right':((0,0,-round(math.degrees(math.atan2(dx,dy))+12,1)),(0,-long,0))})

def moves():
    M=Moves(tuple(ROSY),REST); A=M.add
    i=lambda k,z=0:up(bell((0,0,z),Z,(1+.012*k,1-.012*k,1+.012*k)),hood(0,0,-.3*k),arm('left',36+2*k,-2,-4),fore('left',52+3*k,58))
    A('idle',2,'loop',[(0,i(0)),(.5,i(1),S),(1,i(0),S),(1.2,up(i(0,-2),fore('left',62,58)),S),(1.35,up(i(0,-2),fore('left',46,58)),S),(1.5,up(i(1,-2),fore('left',62,58)),S),(2,i(0),S)])
    r=lambda k,s:up(bell((-6+2*k,0,3*s),(0,.6*abs(s),0)),cart((0,0,-1.2*s)),wheels(360*k),cases(1,2*s))
    A('move',.8,'loop',[(0,r(0,0)),(.2,r(.5,1)),(.4,r(1,0)),(.6,r(1.5,-1)),(.8,up(r(0,0),wheels(720)))])
    # Rolls to a halt, dusts its gloves, one ring, and a bow.
    A('spawn',2,'once',[(0,up(root(sc=(.01,)*3),wheels(-1080))),(.3,up(root(Z,(0,0,0)),bell((-16,0,0)),wheels(-360)),OUT),(.5,up(root((4,0,0)),bell((12,0,0)),wheels(0)),S),(.7,bell(),S),(.85,up(bell((-4,0,0)),arm('left',60,-6),fore('left',40,30),arm('right',60,-6),fore('right',40,30)),S),(.95,up(bell((-4,0,0)),arm('left',74,-6),fore('left',30,30),arm('right',48,-6),fore('right',52,30)),S),(1.05,up(bell((-4,0,0)),arm('left',48,-6),fore('left',52,30),arm('right',74,-6),fore('right',30,30)),S),(1.15,up(bell((-4,0,0)),arm('left',74,-6),fore('left',30,30),arm('right',48,-6),fore('right',52,30)),S),
        (1.45,up(bell((-34,0,0)),fore('left',66,62)),S),(1.65,up(bell((-34,0,0)),fore('left',66,62))),(2,{},S)],[('face',0),('face_glad',.6),('face_mad',1.7)])
    # Your luggage, sir.
    wind=lambda k=0:up(bell((8,-38-2*k,-6)),cart((0,-6,0)),arm('right',-78-4*k,24),fore('right',-14,-8,3),arm('left',70,20),fore('left',20,10),cases(1,3*k))
    fling=up(bell((-14,34,6),(0,0,-2)),cart((0,6,0)),arm('right',84,-10),fore('right',6,-4,8),arm('left',-30,36),fore('left',-10,0),cases(0))
    A('telegraph_luggage',.8,'hold',[(0,{}),(.45,wind(),OUT),(.6,wind(1),S),(.75,wind(-1),S),(.8,wind(),S)],[('face',0),('face_mad',.25)])
    A('attack_luggage',.5,'once',[(0,wind()),(.05,up(wind(),cases(.6))),(.1,fling,IN),(.2,up(fling,bell((-12,38,6),(0,0,-2))),S),(.4,up(cases(.01),bell((0,4,0))),S),(.5,cases(1),Q)],[('face_shout',0),('face_mad',.3)])
    # A hand held over its own bell. Wait for it.
    over=lambda s,y=6:up(bell((4,0,-4+s),(0,0,0),(.98,1.02,.98)),PRESS(y),arm('left',30,40),fore('left',30,20))
    A('telegraph_service',1,'hold',[(0,{}),(.4,over(0),OUT),(.6,over(1.2,7),S),(.8,over(-1.2,9),S),(1,over(0,10),S)],[('face',0),('face_puff',.3)])
    ring=lambda s,k:up(bell((0,0,s),(0,-.6*k,0),(1+.09*k,1-.09*k,1+.09*k)),button(-3*k),hood(0,-s*.8,-4*k),PRESS(-1*k),arm('left',40+20*k,60),fore('left',10,0),cases(1,s))
    A('attack_service',.5,'once',[(0,over(0,10)),(.05,ring(0,1),IN),(.15,up(ring(5,-.5),PRESS(4)),Q),(.2,up(ring(-4,.35),PRESS(5))),(.25,up(ring(3,-.25),PRESS(6))),(.3,up(ring(-2,.15),PRESS(7))),(.5,{},S)],[('face_shout',0),('face',.35)])
    e=lambda k,s:up(root((0,0,1.5*s),(0,.5*abs(s),0)),bell((-24,0,3*s),(0,0,-3)),arm('left',-66+5*s,22),fore('left',-16,0,2),arm('right',-66-5*s,22),fore('right',-16,0,2),wheels(360*k),cases(1,5*s),hood(3))
    # The trolley rocks back on its hind wheels, and goes.
    rock=lambda s,a:up(root((a,0,0),(0,0,2)),bell((10,0,s)),arm('left',78,8),fore('left',10,0,3),arm('right',78,8),fore('right',10,0,3),wheels(-300*a/16),cases(1,s))
    A('telegraph_express',1,'hold',[(0,{}),(.2,up(root((-5,0,0)),bell((-12,0,0))),S),(.5,rock(0,16),OUT),(.6,rock(2,13),S),(.7,rock(-2,17),S),(.8,rock(2,13),S),(.85,rock(0,19),S),(1,e(0,0),IN)],[('face',0),('face_mad',.2)])
    A('attack_express',.4,'loop',[(0,e(0,0)),(.1,e(.5,1)),(.2,e(1,0)),(.3,e(1.5,-1)),(.4,e(2,0))],[('face_shout',0)])
    t=lambda s:up(bell((4,0,2*s)),arm('left',60,30),fore('left',40+8*s,20),arm('right',60,30),fore('right',40-8*s,20),cases(1,2*s))
    A('strain',1,'loop',shaking(0,1,(t(1),t(-1)),.1),[('face_puff',0)])
    y=lambda s:up(root((0,0,9*s),(0,1,0)),bell((4,0,9*s)),arm('left',90+50*s,40),arm('right',90-50*s,40),fore('left',0,0),fore('right',0,0),wheels(180*s),cases(1,-8*s),hood(0,-4*s))
    A('yanked',.5,'loop',[(0,y(1)),(.25,y(-1),S),(.5,y(1),S)],[('face_dizzy',0)])
    # Down over its eyes, and still humming.
    DOWN=-10
    grope=lambda s,b=0:up(bell((-3,6*s,5*s),(0,0,0),(1.02,.98,1.02)),hood(-4+b*.6,7+2*s,DOWN,0,1.12),arm('left',78+16*s,26),fore('left',20-20*s,6),arm('right',78-16*s,26),fore('right',20+20*s,6),cart((0,0,1.4*s)),wheels(24*s),cases(1,2*s),button(-7))
    A('stunned',2,'loop',[(0,grope(-1)),(.25,grope(-.4,2),S),(.5,grope(.3,-2),S),(1,grope(1),S),(1.25,grope(.4,2),S),(1.5,grope(-.3,-2),S),(2,grope(-1),S)],[('face_dizzy',0)])
    pull=lambda n:up(bell((-3+n/3,0,(-1)**n*n/5),(0,0,0),(1.02,.98+n*.004,1.02)),hood(-4,7*(1-n/22),DOWN+n*.3,0,round(1.12-n*.005,3)),arm('left',150,-2,0,(0,4,0)),fore('left',0,8,4),arm('right',150,-2,0,(0,4,0)),fore('right',0,8,4),cases(1,(-1)**n*n/6),button(-7+n*.33))
    A('break',1.5,'once',[(0,grope(-1)),(.2,pull(3),S),*[(round(.05*n,2),pull(n)) for n in range(5,20)],(1,up(bell((14,0,0),(0,2,0),(.93,1.1,.93)),hood(-10,0,8,16),{'box_3':(None,(0,2,0),(1.12,1,1.12))},arm('left',168,34),fore('left',0,0,5),arm('right',168,34),fore('right',0,0,5),button(3)),Q),
        (1.05,up(bell((13,0,0),(0,2,0),(.94,1.09,.94)),hood(),arm('left',160,36),fore('left',0,0,5),arm('right',160,36),fore('right',0,0,5),button(2))),(1.25,up(bell((-8,0,0),Z,(1.05,.95,1.05)),button(-1),arm('left',50,20),fore('left',40,20),arm('right',40,20),fore('right',40,20)),S),(1.5,{},S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.3)])
    h=lambda s,k:up(bell((0,4*s,7*s),(0,0,0),(1+.02*k,1-.02*k,1+.02*k)),cart((0,0,-1.5*s)),wheels(16*s),arm('left',110+20*s,50),fore('left',0,-14),cases(1,-3*s))
    # Feels for the hood, finds a button, tries it. It hears itself. Then it takes your luggage.
    feel=lambda s:up(bell((3,0,3*s)),arm('left',164,-4,0,(0,5,0)),fore('left',0,34+8*s,5),arm('right',164,-4,0,(0,5,0)),fore('right',0,34-8*s,5))
    ting=lambda s,k,p=0:up(bell((2,0,s),(0,-.5*k,0),(1+.07*k,1-.07*k,1+.07*k)),button(-3*k),PRESS(p-3-7,6),arm('left',30,50),fore('left',30,10),cases(1,s))
    give=lambda b:up(bell((-10-b,0,0)),arm('left',84,-8),fore('left',10+b,32,3,20),arm('right',84,-8),fore('right',10+b,32,3,20),{'case_3':((0,0,0),(6.5,-2,-51+b*.2),(1.1,)*3)})
    A('freed',4,'once',[(0,{}),(.35,feel(0),S),(.55,feel(1),S),(.75,feel(-1),S),(.95,feel(1),S),(1.2,ting(0,0,8),S),(1.3,ting(0,1,-3),IN),(1.4,ting(4,-.4,4),Q),(1.5,ting(-3,.3,5)),(1.6,ting(2,-.2,6)),(1.7,ting(0,0,7)),(1.8,ting(0,1,-3),IN),(1.9,ting(-4,-.4,4),Q),(2,ting(3,.3,5)),(2.1,ting(-2,-.1,6)),
        (2.22,up(bell((4,8,0)),arm('left',60,60),arm('right',60,60),fore('left',10,0),fore('right',10,0))),(2.4,up(bell((8,24,0)),arm('left',-50,20),fore('left',-20,0,4),arm('right',-50,20),fore('right',-20,0,4)),S),(2.5,up(bell((4,10,0)),arm('left',30,6),arm('right',30,6),fore('left',20,10,3),fore('right',20,10,3),{'case_3':(Z,(5,4,-10),(1,)*3)}),S),(2.75,give(0),Q),(3.05,give(10),S),(3.3,give(0),S),(3.55,give(6),S),(3.75,up(bell((-4,0,0)),arm('left',50,10),fore('left',40,30),arm('right',20,10),fore('right',0,20),{'case_3':(Z,(0,3,-8),(.01,)*3)}),S),(4,h(0,0),S)],[('face',0),('face_dizzy',.3),('face',.95),('face_glad',1.35)])
    A('happy',2,'loop',[(0,h(0,0)),(.25,h(.8,1),S),(.5,h(1,0),S),(.75,h(.4,1),S),(1,up(h(-.4,0),PRESS(8-7,6)),S),(1.15,up(h(-.7,3),PRESS(-5-7,6),button(-3)),IN),(1.25,up(h(-1,-1),PRESS(5-7,6),button(1)),Q),(1.5,up(h(-.8,0),arm('right',60,50),fore('right',30,0)),S),(1.75,h(-.3,1),S),(2,h(0,0),S)],[('face_glad',0)])
    ends(M,root); return M.out
def slides():
    M=Plain(); c=lambda x=0,z=0,y=0:{'case':((x,0,z),(0,y,0))}
    M.add('idle',1,'loop',[(0,c()),(1,c())]); M.add('slide',.4,'loop',[(0,c(1.5,0,.4)),(.1,c(0,2,.4)),(.2,c(-1.5,0,.4)),(.3,c(0,-2,.4)),(.4,c(1.5,0,.4))])
    M.add('stop',.4,'hold',[(0,c()),(.1,c(-24,0,1.6),Q),(.2,c(0,0,0),IN),(.3,c(-7,0,.6),Q),(.4,c(),IN)]); return M.out
if __name__=='__main__':
    b=whole(desk()); deliver_big('concierge',b,plant(b,moves()),[4,4.5,1.75],(512,512))
    b=whole(luggage()); deliver_big('suitcase',b,plant(b,slides()),[1,.5,.25],(64,64))
