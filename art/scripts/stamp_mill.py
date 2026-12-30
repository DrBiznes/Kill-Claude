"""The Stamp Mill, Short Fuse's boss (docs/layers/frontier/README.md 5d): five iron stamps in a timber frame, that learned to walk. 5.6 x 7.4, 2.4 deep.

    python3 art/scripts/stamp_mill.py      needs Pillow

`stamp_1` to `stamp_5` are its stamps, from its own right to its left: left to right for whoever faces it. crack_1 to crack_5 are the glowing cracks over them.
Bolted on: box_1 the flywheel's housing with `flywheel` in it, box_2 the belt, box_3 the box that tells it to go.
"""
from express import *
tones('timber','8A6440','A98058','644628','987048','644628')
tones('ore','6E6A72','8E8A94','4C4950','7C7882','4C4950')
SX=[-28+14*i for i in range(5)][::-1]; STAMPS=[f'stamp_{i}' for i in range(1,6)]; CRACKS=[f'crack_{i}' for i in range(1,6)]; UPY=18
BW=same(boards('timber',False,5,2)); TB=lambda f=None:{**grain('timber',4),**(f or {})}
def fissure(im):
    im.paste(CLEAR,(0,0,*im.size)); W,H=im.size; D=ImageDraw.Draw(im); m=W//2
    for q in([(m,0),(m-2,3),(m+1,6),(m-1,H-1)],[(m-2,3),(1,5),(0,8)],[(m+1,6),(W-2,8),(W-1,H-3)]):
        D.line(q,fill=MAT['fire'][0],width=2); D.line(q,fill=MAT['fire'][1],width=1)
def spokes(D_):
    def f(im):
        N=im.size[0]; im.paste(CLEAR,(0,0,N,N)); D=ImageDraw.Draw(im); r=N/2-.5; D.ellipse((0,0,N-1,N-1),fill=CLEAR,outline=MAT['plate'][0],width=6); D.ellipse((5,5,N-6,N-6),outline=MAT['plate'][2],width=1)
        for i in range(6): a=i*math.pi/3; D.line((r+5*math.cos(a),r+5*math.sin(a),r+(N/2-4)*math.cos(a),r+(N/2-4)*math.sin(a)),fill=MAT['steel'][0],width=4)
        D.ellipse((r-6,r-6,r+6,r+6),fill=MAT['steel'][1],outline=MAT['steel'][2]); D.ellipse((r-2,r-19,r+3,r-14),fill=COLD)
    return f
def mill():
    F=[ # the frame
      *[Cube((X(s,34,9),4,-8),(9,84,16),'timber',TB()) for s in(-1,1)],Cube((-46,84,-10),(92,10,20),'timber',TB()),Cube((-46,2,-11),(92,8,22),'timber',TB()),Cube((-36,10,-9),(72,3,18),'ore'),
      Cube((-35,60,-7),(70,5,5),'timber',TB()),Cube((-35,60,3),(70,5,5),'timber',TB()),*[Cube((X(s,33.4,10),y,-8.6),(10,4,17),'smoke',pl('smoke')) for s in(-1,1) for y in(12,56,78)],
      # the cams that lift them
      *[c for s in(0,) for c in[Cube((-34,72,-3),(68,6,6),'smoke',pl('smoke'))]],*[Cube((x-2.5,70,-5),(5,10,10),'gilt',pl('gilt')) for x in SX],
      # its head: the sign of the mine
      Cube((-26,92,-12),(52,40,9),'timber',{**TB(),'north':boards('timber',True,8,4)}),Cube((-29,130,-14),(58,4,13),'timber',TB()),Cube((-29,90,-14),(58,4,13),'timber',TB()),*[Cube((X(s,26,3),94,-13),(3,36,11),'timber',TB()) for s in(-1,1)],
      Cube((-20,134,-13),(40,3,11),'crimson',pl('crimson')),Cube((-12,137,-12),(24,3,9),'crimson',pl('crimson')),*[Cube((X(s,14,5),94,-3),(5,30,5),'timber',TB()) for s in(-1,1)]]
    out=[Bone('root',None,Z),*[Bone(f'leg_{n}','root',(42*s,8,0),[Cube((X(s,35,13),0,-26),(13,8,52),'timber',TB()),Cube((X(s,34.6,14),-.02,-29),(14,6,5),'smoke',pl('smoke')),Cube((X(s,34.6,14),-.02,24),(14,6,5),'smoke',pl('smoke')),Cube((X(s,38,7),8,-15),(7,7,30),'timber',TB())]) for n,s in(('left',-1),('right',1))],
     Bone('body','root',(0,8,0),F)]
    for i,x in enumerate(SX):
        out+=[Bone(STAMPS[i],'body',(x,70,0),[Cube((x-2,42,-2),(4,54,4),'ore'),Cube((x-3,64,-3),(6,5,6),'smoke'),Cube((x-5,31,-6),(10,13,12),'ore',pl('ore')),Cube((x-6,28,-7),(12,5,14),'smoke',pl('smoke')),Cube((x-3.5,96,-3.5),(7,3,7),'gilt',pl('gilt'))]),
              Bone(CRACKS[i],STAMPS[i],(x,36,0),[Cube((x-6.6,27.4,-7.6),(13,17,15),'fire',{k:fissure for k in ALL},['north','south','east','west'])])]
    out+=[*[Bone(n,'body',(0,112,-12),[Cube((-FW/2,94,round(-12.3-.05*i,2)),(FW,FH,0),'timber',{'north':visage(k)},['north'])]) for i,(n,k) in enumerate(MOODS.items())],
     # Two miners' lamps on brackets: what it has for hands.
     *[Bone(f'arm_{n}','body',(43*s,88,-10),[Cube((X(s,41,3),86,-22),(3,3,14),'smoke')]) for n,s in(('left',-1),('right',1))],
     *[Bone(f'lamp_{n}',f'arm_{n}',(42.5*s,86,-20),[Cube((42.5*s-3.5,76,-23.5),(7,8,7),'gilt',{**pl('gilt'),**{k:(lambda im:im.paste(LAMP,(1,1,im.size[0]-1,im.size[1]-2))) for k in SIDES}}),Cube((42.5*s-4.5,83.5,-24.5),(9,2,9),'smoke'),Cube((42.5*s-.5,85,-20.5),(1,3,1),'smoke')]) for n,s in(('left',-1),('right',1))],
     Bone('box_1','body',(46,56,0),[Cube((43,46,-6),(6,20,12),'plate',PANEL),Cube((43,20,-5),(5,28,10),'plate',P),Cube((57,52,-4),(3,8,8),'steel',STEEL)]),
     Bone('flywheel','box_1',(53,56,0),[Cube((50.2,31,-25),(0,50,50),'plate',{k:spokes(50) for k in('east','west')},['east','west']),Cube((55.9,31,-25),(0,50,50),'plate',{k:spokes(50) for k in('east','west')},['east','west']),
        *[Cube((50.5,y,z),(5,a,b),'plate',P) for y,z,a,b in((78,-11,3,22),(31,-11,3,22),(45,-25,22,3),(45,22,22,3))],*[Cube((50.6,y,z),(5,9,9),'plate',P) for y in(34,69) for z in(-22,13)],Cube((48,53,-3),(10,6,6),'steel',STEEL)]),
     Bone('box_2','body',(46,40,0),[Cube((48.6,8,-3.5),(2,46,2),'coal'),Cube((48.6,8,1.5),(2,46,2),'coal'),Cube((47.6,4,-6),(5,8,12),'steel',STEEL),Cube((44,66,-3),(4,18,6),'steel',STEEL)]),
     Bone('box_3','body',(-46,40,0),[Cube((-53,30,-8),(8,24,16),'plate',{**PANEL,'west':lambda im:lamp(im,8,4)}),Cube((-52,34,-10),(6,14,3),'plate',{'north':lambda im:lamp(im,4,3)}),Cube((-51,54,-2),(3,30,3),'coal'),Cube((-54,28,-9),(10,3,18),'steel',STEEL)])]
    return out
def stamps(d=0,**k):
    """d: how far they all hang down, 0 to 1; s3=1: only the third."""
    return {n:(((0,0,k.get(f'r{i}',0)),(0,-UPY*k.get(f's{i}',d),0))) for i,n in enumerate(STAMPS,1)}
def legs(l=0,r=0,ly=0,ry=0,lz=0,rz=0): return {'leg_left':((l,0,0),(0,ly,lz)),'leg_right':((r,0,0),(0,ry,rz))}
def lamps(l=0,r=None,o=0): r=l if r is None else r; return {'arm_left':((o,0,0),),'arm_right':((o,0,0),),'lamp_left':((l,0,0),),'lamp_right':((r,0,0),)}
def wheel(a=0): return {'flywheel':((round(a,1),0,0),)}
def off(a=0,b=0,c=0): return {'box_1':((0,0,-a),(abs(a)*.12,0,0)),'box_2':((0,0,-b),(abs(b)*.1,0,0)),'box_3':((0,0,c),(-abs(c)*.12,0,0))}
REST=up(body(),stamps(),legs(),lamps(),wheel(),off())
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    def calm(t): return up(body(.6*sn(t),0,.6*sn(t+.25),(0,.4*sn(2*t),0)),lamps(5*sn(t),-5*sn(t)),wheel(-60*t))
    A('idle',2,'loop',[(round(.1*i,2),calm(i/20)) for i in range(21)],[('face',0),('face_squint',1.5),('face',1.65)])
    # The wheel turns once, and each foot goes one step.
    def stride(t,k=1): f=lambda q:(max(0,sn(q))*5*k,-9*cs(q)*k); (ly,lz),(ry,rz)=f(t),f(t+.5); return up(body(1.4*sn(2*t)*k,3*sn(t+.25)*k,3.4*sn(t)*k,(0,1.6*abs(sn(t))*k,0)),legs(4*sn(t)*k,-4*sn(t)*k,ly,ry,lz,rz),lamps(14*sn(t),14*sn(t+.1)),wheel(-360*t))
    A('move',1.2,'loop',[(round(.05*i,2),stride(i/24)) for i in range(25)])
    # One stamp, whichever: nothing else moves, so it plays beside any other animation. It hangs a little, and is down at 0.8.
    P1=Plain()
    for i,n in enumerate(STAMPS,1):
        D=lambda y,r=0,sc=ON:{n:((r,0,0),(0,-UPY*y,0),sc)}
        P1.add(f'drop_{i}',1,'once',[(0,D(0)),(.2,D(-.22),S),*[(round(.25+.05*j,2),D(-.24,1.2*(-1)**j)) for j in range(9)],(.7,D(-.3),S),(.8,D(1),IN),(.85,D(.95,0,(1.08,.94,1.08))),(.9,D(1)),(1,D(0),S)])
        # A stick went off inside it: it jumps up and hangs crooked.
        P1.add(f'burst_{i}',1,'hold',[(0,D(1)),(.05,D(.9,0,(1.25,.85,1.25)),Q),(.15,D(-.5,9),OUT),(.35,D(-.1,-6),S),(.5,D(.05,5),S),(1,D(.05,5))])
    # With the whole body behind it: a knock for each stamp. Played at 0.8 of drop.
    A('attack_stamp',.3,'once',[(0,calm(0)),(.05,up(body(-1.6,0,0,(0,-1.6,0),(1.02,.98,1.02)),lamps(-16)),Q),(.15,up(body(1,0,0,(0,.8,0)),lamps(10)),S),(.3,calm(0),S)],[('face_mad',0)])
    M.out['attack_stamp'][2].update({})
    gear=lambda k,s=0:up(body(3*k,0,s*k,(0,1*k,0)),stamps(-.2*k),lamps(20*k+8*s*k),wheel(-720*k*k))
    A('telegraph_beat',1,'hold',[(0,calm(0)),*[(round(.1*n,2),gear(n/10,(-1)**n)) for n in range(1,10)],(1,gear(1.02))],[('face',0),('face_squint',.2),('face_mad',.7)])
    def daze(t): return up(body(3+1.5*sn(t),0,4.5*sn(t),(0,1.2*abs(sn(t)),0)),{n:(((5,-6,4,-5,7)[i]+2*sn(t+i/5),0,0),(0,-UPY*(.3,.7,.15,.85,.5)[i]-1.5*sn(t+i/5),0)) for i,n in enumerate(STAMPS)},lamps(30*sn(t),30*sn(t+.15),-20),wheel(14*sn(2*t)))
    A('yanked',.6,'hold',[(0,up(stamps(),body())),(.05,up(body(-4,0,0,(0,-1,0),(1.08,.9,1.08)),stamps(.6),lamps(-40)),Q),(.2,up(root(Z,(0,11,0)),body(6,0,6,(0,1,0),(.97,1.05,.97)),stamps(-.6),legs(8,-8),lamps(80),wheel(120)),OUT),(.4,up(daze(0),body(-3,0,-5,(0,0,0),(1.04,.95,1.04))),IN),(.6,daze(0),S)],[('face_wide',0),('face_dizzy',.3)])
    A('stunned',2,'loop',[(round(.1*i,2),daze(i/20)) for i in range(21)],[('face_dizzy',0)])
    A('recover',.8,'once',[(0,daze(0)),(.3,up(body(-4,0,0,(0,-1,0)),stamps(1),lamps(-20),wheel(0)),IN),(.5,up(body(4,0,0,(0,2,0)),stamps(-.25),lamps(30),wheel(-180)),OUT),(.8,up(calm(0),wheel(-360)),S)],[('face_squint',0),('face_mad',.4),('face',.7)])
    strain=lambda s:up(body(2,0,1.3*s),stamps(.1+.08*s),off(2*s,1.2*s,3*s),lamps(12*s),wheel(8*s))
    A('strain',1,'loop',[(round(.05*i,2),strain((-1)**i)) for i in range(21)],[('face_squint',0)])
    A('break',1.5,'once',[(0,daze(0)),*[(round(.05*n,2),up(daze(n/40),off((-1)**n*n*.7,(-1)**n*n*.4,(-1)**n*n*.8),wheel(-n*n*3))) for n in range(1,17)],(.95,up(root(Z,(0,6,0)),body(4,0,0,Z,(.97,1.05,1)),stamps(-.5),legs(6,-6),lamps(90),off(70,50,80),wheel(-1200)),OUT),(1.1,up(body(-3,0,0,(0,-1,0),(1.03,.95,1.03)),stamps(1),lamps(-20),off()),IN),(1.25,up(body(2),stamps(.1),lamps(16)),S),(1.5,calm(0),S)],[('face_dizzy',0),('face_wide',.85),('face_mad',1.2)])
    # One foot, careful. Then the beat it always had, but as a dance.
    def jig(t):
        b=t*5%1; now=int(t*5)%5
        return up(body(2*sn(5*t),0,4*sn(t),(0,2*abs(sn(2.5*t)),0)),{n:((0,0,0),(0,-UPY*(1 if i==now and b<.45 else .55 if i==(now+4)%5 and b<.2 else 0),0)) for i,n in enumerate(STAMPS)},legs(ly=3*max(0,sn(t)),ry=3*max(0,-sn(t))),lamps(40*sn(2*t),-40*sn(2*t),24))
    A('freed',4.4,'once',[(0,calm(0)),(.4,up(body(-3,0,-3),lamps(20)),S),(.8,up(body(-3,0,-3),lamps(-10)),S),(1,up(body(2,0,-3),legs(ly=5,lz=-6),lamps(10)),S),(1.2,up(body(-1,0,2),legs(lz=-9),lamps(-10)),IN),(1.6,up(body(0,0,0),lamps(0)),S),(1.8,up(body(),stamps(0,s3=-.2)),S),(1.9,up(body(-1),stamps(0,s3=1)),IN),(2.1,up(body(3,0,0,(0,1,0)),stamps(),lamps(30)),S),(2.35,up(body(3,0,0,(0,1,0)),lamps(30))),*[(round(2.4+.05*i,2),jig(i/40)) for i in range(40)],(4.4,jig(0))],[('face',0),('face_squint',.35),('face_wide',1.2),('face_up',2.0),('face_glad',2.35)])
    A('happy',2,'loop',[(round(.05*i,2),jig((i%40)/40)) for i in range(41)],[('face_glad',0)])
    R=lambda y=0,s=ON:{'root':(Z,(0,y,0),s)}
    A('spawn',1.8,'once',[(0,up(stamps(1),R(0,(.01,)*3))),(.3,up(stamps(1),body(0,0,0,Z,(1.04,.94,1.04)),R()),OUT),(.45,up(stamps(1),R()),S),*[(round(.5+.15*i,2),up({**stamps(1),**{n:(Z,Z) for n in STAMPS[:i+1]}},body(0,0,1.5*(-1)**i,(0,.8,0)),lamps(20*(-1)**i),R()),S) for i in range(5)],(1.3,up(stamps(-.3),body(4,0,0,(0,3,0)),lamps(50),R()),OUT),(1.45,up(stamps(.1),body(-2,0,0,(0,-1,0)),lamps(-10),R()),IN),(1.8,up(calm(0),R()),S)],[('face_squint',0),('face_wide',.5),('face_mad',1.25)])
    M.out['hurt']=HURT
    A('death',.6,'hold',[(0,root()),(.1,root(sc=(1.08,)*3),Q),(.6,root(sc=OFF),IN)],[('face_dizzy',0)])
    # attack_stamp leaves the stamps to drop_n.
    for n in STAMPS: M.out['attack_stamp'][2].pop(n,None)
    M.out.update(P1.out); return M.out
if __name__=='__main__':
    b=whole(mill()); m=moves(); d={k:m.pop(k) for k in list(m) if k[:5] in('drop_','burst')}; plant(b,m,skip=('box_1','box_2','box_3','flywheel'),leave=('death','hurt')); m.update(d); deliver_shared('stamp_mill',b,m,[7,9,3],(512,512),lit=(MAT['fire'][0],MAT['fire'][1],LAMP))
