"""The Outliner of The Fine Print (docs/layers/fine_print/README.md 8): a pencil on two thin legs, 0.7 x 1.9.

    python3 art/scripts/outliner.py      needs Pillow

Its point is between its feet. To draw it leans on it and runs, and the code runs it round the circle.
Its lead is white light, as is its line. The copied mistake: a rubber on top of its rubber.
"""
from branch_kit import *
from boss_kit import KEY
from paper_kit import tones
tones('pencil','E9B44C','F6CE78','B98528','F0C061','B98528')
tones('rubber','E08C94','F2B0B5','B5636D','E89DA4','B5636D')
tones('raw','E8C79A','F5DDB9','BF9A69','EED1A8','BF9A69')
MOODS=('face','face_mad','face_shut')
SIDES=('north','south','east','west')

def wave_edge(im):   # where the paint was cut: scallops
    W,H=im.size
    for x in range(W):
        for y in range(H-1-(x%3==1),H): im.putpixel((x,y),MAT['raw'][0])
def print_(im):   # what it is, stamped down its back
    W,H=im.size; wave_edge(im)
    for y,row in enumerate(("#.#","###","#.#","...","##.","##.","##.")):
        for x,c in enumerate(row):
            if c=='#': im.putpixel((x+W//2-1,y+2),MAT['brass'][2])
def bands(im):
    for x in range(im.size[0]): im.putpixel((x,0),MAT['grey'][1])
def outliner():
    calm=["......",".w..w.",".w..w.","......"]; mad=["w....w",".w..w.",".w..w.","......"]; shut=["......","......",".w..w.","w.ww.w"]
    out=[Bone('root',None,Z),Bone('hips','root',(0,12,0)),
     Bone('body','hips',(0,12,0)),
     Bone('pencil','body',(0,12,0),[Cube((-3,8,-3),(6,13,6),'pencil',{**{k:wave_edge for k in SIDES},'south':print_}),Cube((-4,8,-2),(8,13,4),'pencil',{k:wave_edge for k in SIDES}),
        Cube((-2.5,6,-2.5),(5,2,5),'raw'),Cube((-1.5,4,-1.5),(3,2,3),'raw'),Cube((-1,2,-1),(2,2,2),'white'),
        Cube((-3.5,21,-3.5),(7,2,7),'grey',{k:bands for k in SIDES}),Cube((-3,14.5,-4),(6,5,1),'dark')]),
     Bone('rubber','pencil',(0,23,0),[Cube((-3,23,-3),(6,3,6),'rubber')]),Bone('rubber_2','rubber',(0,26,0),[Cube((-2,26,-2),(4,3,4),'rubber')]),
     *faces('pencil',(0,17,-4),(-3,15,-4.06),{'face':calm,'face_mad':mad,'face_shut':shut})]
    for s,n in((-1,'left'),(1,'right')):
        x=5*s
        out+=[Bone(f'leg_{n}','hips',(x,12,0),[Cube((x-.5,6,-.5),(1,7,1),'slate')]),Bone(f'shin_{n}',f'leg_{n}',(x,6,0),[Cube((x-.5,1,-.5),(1,5,1),'slate')]),
              Bone(f'foot_{n}',f'shin_{n}',(x,1,0),[Cube((x-1,0,-2.5),(2,1,4),'dark')]),
              Bone(f'arm_{n}','body',(x,17,0),[Cube((x-.5,12,-.5),(1,6,1),'slate')]),Bone(f'fore_{n}',f'arm_{n}',(x,12,0),[Cube((x-.5,8,-.5),(1,4,1),'slate'),Cube((x-1,6,-1),(2,2,2),'dark')])]
    sharp=lambda y,z:[Cube((-2+y[0],y[1],-1.5+z),(4,3,3),'grey'),Cube((-1.5+y[0],y[1]+.5,-2+z),(3,1,1),'brass')]
    out+=[Bone('sharpener','fore_right',(5,7,0),sharp((5,4),0)),Bone('tool','body',(0,3,0),sharp((0,2),0)),
          Bone('curl','tool',(0,4,-2),[Cube((-2,3.5,-4),(4,0,3),'raw'),Cube((-2,3.4,-5),(4,1,1),'pencil')])]
    return whole(out)

def step(n,f=0,y=0,drop=0):
    """The foot f ahead and y up while the hips are `drop` lower: thigh, shin and foot."""
    H=11-drop-y; d=min(10.99,math.hypot(H,f)); a=math.degrees(math.atan2(f,H))
    p=math.degrees(math.acos(max(-1,min(1,(36+d*d-25)/(12*d))))); q=math.degrees(math.acos(max(-1,min(1,(36+25-d*d)/60))))-180
    return {f'leg_{n}':((round(a+p,1),0,0),),f'shin_{n}':((round(q,1),0,0),),f'foot_{n}':((round(-a-p-q,1),0,0),)}
def legs(l=(0,0),r=(0,0),drop=0,x=0,z=0): return up({'hips':(Z,(x,-drop,z))},step('left',*l,drop),step('right',*r,drop))
def fore(l,r=None): return {'fore_left':((l,0,0),),'fore_right':((l if r is None else r,0,0),)}
def B(x=0,y=0,z=0,pos=Z,sc=ON): return {'body':((x,y,z),pos,sc)}
def P(turn=0): return {'pencil':((0,turn,0),)}
def rub(x=0,z=0,k=0): return {'rubber':((x,0,z),None,(1+k,1-k,1+k)),'rubber_2':((x*1.6,0,z*1.6),)}
def hand(on=True): return {'sharpener':(None,None,ON if on else OFF),'tool':(None,None,OFF if on else ON),'curl':((0,0,0),Z,OFF)}

def moves():
    M=Moves(MOODS); A=M.add; sn,cs=(lambda t:math.sin(2*math.pi*t)),(lambda t:math.cos(2*math.pi*t))
    # Weighs its sharpener and hums.
    def calm(t): return up(legs(drop=.6+.5*sn(2*t),x=.5*sn(t)),B(0,0,3*sn(t)),P(6*sn(t)),arms(8+4*sn(2*t),8),fore(14,46+12*sn(2*t)),rub(0,-5*sn(t),.04*sn(2*t)),hand())
    A('idle',2,'loop',[(round(.1*i,2),calm(i/20)) for i in range(21)],[('face',0),('face_shut',1.4),('face',1.5)])
    def feet(t,reach,high):   # one foot half a round behind the other
        f=lambda u:(reach*cs(u),high*max(0,-sn(u))); return f(t),f(t+.5)
    def run(t):
        l,r=feet(t,5,3.5); return up(legs(l,r,1.6+.9*cs(2*t)),B(-12,0,3*sn(t)),P(5*cs(t)),{'arm_left':((-34*cs(t),0,-10),),'arm_right':((34*cs(t),0,10),)},fore(50),rub(8*cs(2*t),0,.06*cs(2*t)),hand())
    A('move',.5,'loop',[(round(.05*i,2),run(i/10)) for i in range(11)],[('face',0)])
    # Down on its point, and round. The point stays on the floor behind it.
    def draw(t,k=1):
        l,r=feet(t,4.5,2.5); return up(legs(l,r,2.9*k),B(-24*k,0,3*k*sn(t)),P(4*sn(t)),arm('left',30+16*cs(t),44),arm('right',-46,30+8*sn(t)),fore(30,20),rub(10*k+6*cs(2*t),0,.05*cs(2*t)),hand())
    n=50
    A('telegraph_draw',2.5,'hold',[(0,calm(0)),(.05,up(calm(0),B(10,0,0),rub(-10))),(.1,up(legs(drop=.2),B(14),arms(120,20),fore(20),rub(-14),hand()),Q),*[(round(.05*i,2),draw(i/6)) for i in range(4,n+1)]],[('face',0),('face_mad',.1)])
    # The last dot, hard. What is inside goes up, and so do its arms.
    A('attack_draw',.4,'once',[(0,draw(n/6)),(.05,up(legs(drop=4.4),B(-6,0,0,(0,1.4,0)),P(),arms(50,60),fore(30),rub(0,0,.3),hand()),IN),(.15,up(legs((0,4),(0,4),-2.6),B(8),P(),arms(165,18),fore(6),rub(-6,0,-.2),hand()),OUT),(.3,up(legs(drop=2),B(-4),P(),arms(70,30),fore(30),rub(6,0,.12),hand()),IN),(.4,calm(0),S)],[('face_mad',0),('face',.3)])
    # Blunt. It turns itself round in its own sharpener, a third at a time, and a curl comes off.
    def grind(t):
        k=min(2,int(t*3)); u=t*3-k if t<1 else 1; e=min(1,u/.7); e=e*e*(3-2*e); turn=-120*(k+e); w=math.sin(math.pi*min(1,u/.7)); c=min(1,u/.7)
        pop=max(0,(u-.7)/.3)
        return up(legs((1.5,0),(1.5,0),1.2+1.2*w),B(4,0,3*w,(0,1.4,0)),P(round(turn,1)),arm('left',34,-4+6*w),arm('right',34,-4+6*w),{'fore_left':((8,-34,34),),'fore_right':((8,34,-34),)},rub(0,8*w,.05*w),hand(False),
                  {'curl':((20*c+50*pop,0,0),(0,-1.5*pop,-2*pop),(max(.01,c*(1-pop)),)*3)})
    A('sharpen',2,'loop',[(round(.05*i,2),grind(i/40)) for i in range(41)],[('face_shut',0)])
    p=calm(0)
    M.add('spawn',.8,'once',[(0,up(p,{'root':(None,None,OFF)})),(.25,up(p,arms(150,10),{'root':(None,None,(.85,1.25,.85))}),Q),(.4,up(p,legs(drop=3),arms(40,40),rub(0,0,.2),{'root':(None,None,(1.18,.85,1.18))}),S),(.6,up(p,{'root':(None,None,ON)}),S),(.8,p)],[('face_shut',0),('face',.45)])
    # Its lead goes, and it falls like any pencil off a desk.
    M.add('death',.6,'hold',[(0,p),(.1,up(p,B(10),arms(120,40),rub(-14)),OUT),(.35,up(p,{'root':((0,0,90),(0,4,0),ON)},arms(160,20),fore(0),rub(0,14)),IN),(.45,up(p,{'root':((0,0,90),(0,4,0),(1.05,)*3)},arms(150,20),fore(0))),(.6,up(p,{'root':((0,0,90),(0,4,0),OFF)},arms(150,20),fore(0)),IN)],[('face_shut',0)])
    M.out['hurt']=HURT
    return M.out
if __name__=='__main__':
    b=outliner(); deliver('outliner',b,plant(b,moves()),[1.5,2.2,1],(64,64),(WH,))
