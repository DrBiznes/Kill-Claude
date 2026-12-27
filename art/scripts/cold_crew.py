"""Cold Storage's Drift and Cold Start, and The Cache's Evictor (docs/ENEMIES.md 8, batch E).

    python3 art/scripts/cold_crew.py      needs Pillow
"""
from boss_kit import *
from sandbox_crew import bucket

KEY['o']=OR
tones('icicle','BFE3F2','E6F6FC','8DBCD0','D3EDF7','8DBCD0')
tones('beak','E08A3C','F4AE6A','AC6322','E99A50','AC6322')
MOODS=('face','face_mad')
def spawned(M,pose=None):
    p=pose or {}
    M.add('spawn',.8,'once',[(0,up(p,{'root':(None,None,OFF)})),(.25,up(p,{'root':(None,None,(.85,1.25,.85))}),Q),(.4,up(p,{'root':(None,None,(1.18,.8,1.18))}),S),(.55,up(p,{'root':(None,None,(.96,1.05,.96))}),S),(.7,p,S),(.8,p)])
def gone(M,fall,early=.35):
    M.add('death',.6,'hold',[(0,{}),(early,fall,IN),(.45,up(fall,{'root':(None,None,(1.06,)*3)})),(.6,up(fall,{'root':(None,None,OFF)}),IN)],[('face',0)])
    M.out['hurt']=HURT

# ---- Drift: a tin penguin with a key in its back, 0.7 x 0.9 --------------------------------------------------------------

tones('coat','4B5563','6C7A8B','343B46','566171','343B46')
def drift():
    calm=["........",".##..##.",".##..##.","........"]; mad=["#......#",".oo..oo.",".oo..oo.","........"]
    seam=lambda im:[im.putpixel((im.size[0]//2,y),MAT['coat'][2]) for y in range(im.size[1])]
    def flipper(n,s): return Bone(n,'body',(4.5*s,10,0),[Cube((4.5 if s>0 else -5.5,4,-2),(1,6,4),'coat'),Cube((4.52 if s>0 else -5.52,3,-1),(1,1,2),'coat')])
    return [Bone('root',None,Z),
     # One foot too many, as on everybody they made.
     Bone('feet','root',(0,1,0),[Cube((-4,0,-5),(3,1,5),'beak'),Cube((1,0,-5),(3,1,5),'beak'),Cube((-1,0,1),(2,1,4),'beak')]),
     Bone('body','root',(0,1,0),[Cube((-4.5,1,-3.5),(9,9,7),'coat',{'south':seam}),Cube((-4,10,-3),(8,4,6),'coat',{'south':seam}),Cube((-3.5,1.5,-4),(7,8,1),'ivory'),Cube((-3.5,9.5,-3.6),(7,4,1),'ivory'),Cube((-1.5,9.5,-5.5),(3,1,3),'beak'),Cube((-1,8.7,-4.8),(2,1,2),'beak'),Cube((2.5,4,-4.4),(1,1,1),'brass')]),
     *faces('body',(0,12,-3.6),(-4,10,-3.66),{'face':calm,'face_mad':mad}),
     flipper('flipper_left',-1),flipper('flipper_right',1),
     Bone('key','body',(0,7,3.5),[Cube((-.5,6.5,3.5),(1,1,2),'brass'),Cube((-3.5,5.5,5),(3,3,1),'brass'),Cube((.5,5.5,5),(3,3,1),'brass')])]
def drift_moves():
    M=Moves(MOODS); A=M.add
    key=lambda a:{'key':((0,0,a),)}; flip=lambda l,r=None:{'flipper_left':((0,0,-l),),'flipper_right':((0,0,l if r is None else r),)}
    B=lambda rot=Z,pos=Z,sc=ON:{'body':(rot,pos,sc)}; feet=lambda rot=Z,pos=Z:{'feet':(rot,pos)}
    A('idle',2,'loop',[(0,up(key(0),flip(6))),(.5,up(key(90),flip(14),B((0,0,3))),S),(1,up(key(180),flip(6)),S),(1.5,up(key(270),flip(14),B((0,0,-3))),S),(2,up(key(360),flip(6)),S)])
    A('move',.5,'loop',[(0,up(B((0,0,-12),(0,.5,0)),feet((0,16,0)),flip(24,10),key(0))),(.125,up(B(Z,(0,1.2,0)),flip(16),key(90)),S),(.25,up(B((0,0,12),(0,.5,0)),feet((0,-16,0)),flip(10,24),key(180)),S),(.375,up(B(Z,(0,1.2,0)),flip(16),key(270)),S),(.5,up(B((0,0,-12),(0,.5,0)),feet((0,16,0)),flip(24,10),key(360)),S)])
    flat=lambda y=0,z=0,k=0:up(B((-90,0,z),(0,4.5+y,6)),feet((-60,0,0),(0,4.4+y,6)),flip(34+k),key(0))
    A('telegraph_slide',.8,'hold',[(0,up(flip(6),key(0))),(.2,up(B((-8,0,0)),flip(20),key(-200)),S),(.6,up(B((28,0,0),(0,.6,0),(1,1.05,1)),flip(70),feet((14,0,0),(0,.8,0)),key(-900)),OUT),(.7,up(B((30,0,0),(0,.6,0),(1,1.05,1)),flip(74),feet((14,0,0),(0,.8,0)),key(-1000))),(.8,up(flat(0,0,6),key(-1080)),IN)],[('face',0),('face_mad',.2)])
    sl=lambda y,z,k,a:up(flat(y,z,k),key(a))
    A('attack_slide',.4,'loop',[(0,sl(0,0,6,-1080)),(.1,sl(.3,2,0,-990)),(.2,sl(0,0,6,-900)),(.3,sl(.3,-2,0,-810)),(.4,sl(0,0,6,-720))],[('face_mad',0)])
    kick=lambda s,k,a:up(B((-90,0,3*s),(0,4.5,6)),feet((-60+22*s,0,14*s),(0,5,6)),flip(k,60-k+10),key(a))
    A('lying',1.5,'loop',[(0,kick(1,10,0)),(.2,kick(-1,60,20)),(.4,kick(1,10,40)),(.6,kick(-1,60,50)),(.8,up(kick(1,20,50))),(1.2,up(flat(0,0,-20),key(55)),S),(1.5,kick(1,10,0),S)],[('face',0)])
    spawned(M); gone(M,up(B((0,0,88),(0,3.6,0)),flip(60),key(0)))
    return M.out

# ---- Cold Start: one of the crew's tall machines, hugging itself, 0.9 x 1.7 -----------------------------------------------

def cold():
    calm=["......",".w..w.",".w..w."]; mad=["o....o",".oooo.",".o..o."]
    frost=lambda im:[im.putpixel((x,y),h('CFE9F5')) for x in range(im.size[0]) for y in range(im.size[1]) if noise(x,y,3)<max(0,60-y*22)]
    def vent(im): [im.paste(MAT['slate'][2],(2,y,im.size[0]-2,y+1)) for y in(2,4,6)]
    ice={k:frost for k in SIDES}
    def leg(n,s): return Bone(n,'root',(2.5*s,9,0),[Cube((2.5*s-1.5,1,-1.5),(3,8,3),'slate'),Cube((2.5*s-2,0,-3.5),(4,2,6),'grey')])
    def limb(s):
        n='right' if s>0 else 'left'; x=6.5*s
        return [Bone(f'arm_{n}','body',(x,19.5,0),[Cube((x-1.5,13.5,-1.5),(3,7,3),'grey')]),Bone(f'fore_{n}',f'arm_{n}',(x,14,0),[Cube((x-1.5,7.5,-1.5),(3,7,3),'ivory'),Cube((x-1,6,-1),(2,2,2),'beak')])]
    return [Bone('root',None,Z),leg('leg_left',-1),leg('leg_right',1),
     Bone('body','root',(0,9,0),[Cube((-4,8,-2.5),(8,2,5),'slate'),Cube((-5,10,-3.5),(10,11,7),'ivory',{**ice,'south':vent}),Cube((-3.5,11,-4),(4,2,1),'slate'),Cube((-6,18.5,-2),(12,2,4),'slate')]),
     Bone('head','body',(0,21,0),[Cube((-1.5,21,-1.5),(3,1,3),'slate'),Cube((-4,22,-3.5),(8,5,7),'ivory',ice),Cube((-3,22.5,-3.8),(6,4,1),'slate'),Cube((4,23.5,-.5),(1,1,1),'brass'),
        *[Cube((x,22-k,-3.4),(1,k,1),'icicle') for x,k in((-3.8,2),(-1.5,1),(2.6,3))]]),
     *faces('head',(0,24.5,-3.8),(-3,23,-3.86),{'face':calm,'face_mad':mad}),*limb(-1),*limb(1)]
def cold_moves():
    M=Moves(MOODS); A=M.add
    B=lambda rot=Z,pos=Z,sc=ON:{'body':(rot,pos,sc)}; H=lambda rot=Z:{'head':(rot,)}
    def fore(f,i): return {'fore_left':((f,-i,0),),'fore_right':((f,i,0),)}
    def legs(l,r,yl=0,yr=0): return {'leg_left':((l,0,0),(0,yl,0)),'leg_right':((r,0,0),(0,yr,0))}
    hug=up(arms(34,-6),{'fore_left':((58,-84,0),),'fore_right':((78,84,0),)},H((-14,0,0))); shiver=lambda s:up(hug,B((-5,0,.8*s),(.25*s,0,0)))
    A('idle',2,'loop',[(0,shiver(1))]+[(round(.05*i,2),shiver((-1)**i)) for i in range(1,8)]+[(.4,up(hug,B((-5,0,0)))),(1.2,up(hug,B((-6,0,0)),H((-18,0,0))),S)]+[(round(1.25+.05*i,2),shiver((-1)**i)) for i in range(8)]+[(1.65,up(hug,B((-5,0,0)))),(1.95,up(hug,B((-5,0,0)))),(2,shiver(1))])
    st=lambda s:up(legs(26*s,-26*s,0 if s>0 else 0,0),B((-8,6*s,0)),{'arm_left':((-20*s+20,0,-8),),'arm_right':((20*s+20,0,8),)},fore(40,10))
    A('move',.7,'loop',[(0,st(1)),(.175,up(legs(0,0,0,1.6),B((-8,0,2),(0,.8,0)),arms(20,8),fore(44,10)),S),(.35,st(-1),S),(.525,up(legs(0,0,1.6,0),B((-8,0,-2),(0,.8,0)),arms(20,8),fore(44,10)),S),(.7,st(1),S)])
    crouch=lambda k,s:up(B((-5-15*k,0,s*(1+2*k)),(s*(.3+.3*k),-3*k,0),(1+.06*k,1-.12*k,1+.06*k)),legs(0,0),{'leg_left':((0,0,0),None,(1,1-.3*k,1)),'leg_right':((0,0,0),None,(1,1-.3*k,1))},arms(34-70*k,-6+20*k),{'fore_left':((58-36*k,-84*(1-k),0),),'fore_right':((78-56*k,84*(1-k),0),)},H((-14+26*k,0,0)))
    low=lambda k,s:up(crouch(k,s),{'leg_left':(None,(0,-2.7*k,0),(1,1-.3*k,1)),'leg_right':(None,(0,-2.7*k,0),(1,1-.3*k,1))})
    A('telegraph_jump',1,'hold',[(0,shiver(1))]+[(round(.05*i,2),low(max(0,(i-6)/14),(-1)**i)) for i in range(1,20)]+[(1,low(1,0))],[('face',0),('face_mad',.35)])
    air=up(B((-6,0,0),(0,1,0),(.95,1.1,.95)),arms(160,16),fore(16,0),legs(-24,-14),H((8,0,0)))
    A('attack_jump',.8,'once',[(0,low(1,0)),(.08,up(B((-20,0,0),(0,1,0),(.9,1.18,.9)),arms(150,10),fore(10,0),legs(-34,-28)),Q),(.3,air,S),(.4,up(air,B((-24,0,0),(0,0,0)),legs(20,20),arms(140,10)),S),(.45,up(low(1.15,0),arms(50,20),fore(10,0)),IN),(.62,up(B((-8,0,0)),arms(30,10),fore(40,30)),S),(.8,up(hug,B((-5,0,0))),S)],[('face_mad',0),('face',.65)])
    spawned(M,up(hug,B((-5,0,0)))); gone(M,up(B((-84,0,0),(0,-5,4)),arms(20,30),fore(10,0),legs(-80,-84,-7,-7)))
    return M.out

# ---- Evictor: a hermit crab that lives in a filing box, 0.8 x 0.8 ----------------------------------------------------------

tones('file','6F8A83','93ABA4','4F655F','7E9891','4F655F')
def evictor():
    crab=[b for b in bucket() if b.n not in('bucket','ball','eyes','face','face_mad')]
    stalk=[Bone('eyes','crab',(0,4,-4),[Cube((-3,3,-6),(2,2,2),'crab'),Cube((1,3,-6),(2,2,2),'crab')]),*faces('eyes',(0,4,-6),(-3,3,-6.06),{'face':["ww..ww","w#..#w"],'face_mad':["oo..oo","o#..#o"]})]
    label=lambda im:(im.paste(MAT['ivory'][0],(3,1,7,4)),im.paste(h('8C897F'),(4,2,6,3)))
    return [*crab,*stalk,
     Bone('box','body',(0,6,6),[Cube((-6,5.5,-4),(12,1,11),'file'),Cube((-6,12.5,-4),(12,1,11),'file'),Cube((-6,6.5,-4),(1,6,11),'file'),Cube((5,6.5,-4),(1,6,11),'file'),Cube((-5,6.5,6),(10,6,1),'file'),Cube((-6.4,6,-3),(1,7,1),'brass'),Cube((-5,6.5,-1),(10,6,1),'dark')]),
     Bone('drawer','box',(0,9.5,-4),[Cube((-5,6.5,-4.6),(10,6,1),'file',{'north':label}),Cube((-2,7.3,-5.3),(4,1,1),'brass'),Cube((-4.5,6.6,-3.6),(9,1,7),'file'),Cube((-4.5,7.6,-3),(1,3,6),'file'),Cube((3.5,7.6,-3),(1,3,6),'file'),
        *[Cube((-3.4,7.6,z),(7,4,1),'ivory') for z in(-2,0,1.6)]])]
def evictor_moves():
    M=Moves(MOODS,{'claw_left':((0,14,0),),'claw_right':((0,-14,0),)}); A=M.add
    legs={1:(-1,-3),2:(-1,0),3:(-1,3),4:(1,-3),5:(1,0),6:(1,3)}
    B=lambda rot=Z,pos=Z:{'box':(rot,pos)}; D=lambda z=0:{'drawer':(None,(0,0,-z))}
    C=lambda l,r:{'claw_left':(l,),'claw_right':(r,)}; E=lambda y=0,x=0:{'eyes':(None,(x,y,0))}
    def walk(k):   # k: 0 to 3, a quarter each
        out={}
        for i,(s,_) in legs.items():
            p=(1 if i in(1,3,5) else -1); a=[16*p,0,-16*p,0][k]; lift=[0,14 if p>0 else 0,0,14 if p<0 else 0][k]; out[f'leg_{i}']=((0,a,lift*s),)
        return out
    A('idle',2,'loop',[(0,C((0,14,0),(0,-14,0))),(.6,up(E(0,-1),B((0,0,1))),S),(1,up(E(0,-1),C((0,8,0),(0,-8,0)),D(.6)),S),(1.2,up(E(0,1),D(0)),IN),(1.6,up(E(0,1),B((0,0,-1))),S),(2,C((0,14,0),(0,-14,0)),S)])
    A('move',.5,'loop',[(0,up(walk(0),B((0,0,-4)),C((6,14,0),(-4,-14,0)))),(.125,up(walk(1),B(Z,(0,.8,0)),D(1)),S),(.25,up(walk(2),B((0,0,4)),C((-4,14,0),(6,-14,0))),S),(.375,up(walk(3),B(Z,(0,.8,0)),D(1)),S),(.5,up(walk(0),B((0,0,-4)),C((6,14,0),(-4,-14,0))),S)])
    back=up(C((112,-14,8),(112,14,-8)),B((12,0,0),(0,.5,0)),D(4),E(1),{'crab':((8,0,0),)})
    A('telegraph_throw',.7,'hold',[(0,{}),(.15,up(C((-14,0,0),(-14,0,0)),B((-6,0,0))),S),(.5,back,OUT),(.7,up(back,B((15,0,0),(0,.5,0)),C((120,-14,8),(120,14,-8))))],[('face',0),('face_mad',.15)])
    A('attack_throw',.4,'once',[(0,up(back,B((15,0,0),(0,.5,0)),C((120,-14,8),(120,14,-8)))),(.08,up(C((-10,0,0),(-10,0,0)),B((-14,0,0)),D(6),E(1),{'crab':((-8,0,0),(0,0,0))}),Q),(.2,up(C((4,0,0),(4,0,0)),B((-8,0,0)),D(0)),S),(.4,{},S)],[('face_mad',0),('face',.35)])
    wide=up(C((14,42,0),(14,-42,0)),B((8,0,0)),E(1),{'crab':((4,0,0),(0,0,1.5))},D(1))
    A('telegraph_pinch',.5,'hold',[(0,{}),(.3,wide,OUT),(.4,up(wide,C((18,46,0),(18,-46,0)))),(.5,wide)],[('face',0),('face_mad',.1)])
    A('attack_pinch',.4,'once',[(0,wide),(.06,up(C((0,-26,0),(0,26,0)),B((-10,0,0)),{'crab':((-4,0,0),(0,0,-3))},D(3)),Q),(.2,up(C((0,-20,0),(0,20,0)),B((-4,0,0)),{'crab':(None,(0,0,-2))}),S),(.4,{},S)],[('face_mad',0),('face',.35)])
    spawned(M); gone(M,up({'body':((0,0,178),(0,13,0))},C((60,0,0),(60,0,0)),D(3)))
    return M.out

if __name__=='__main__':
    deliver('drift',drift(),drift_moves(),[2,2,1],(64,64),(OR,)); deliver('cold_start',cold(),cold_moves(),[2,3,1.5],(128,64),(OR,)); deliver('evictor',evictor(),evictor_moves(),[2,2,1],(128,64),(OR,))
