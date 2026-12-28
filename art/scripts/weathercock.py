"""The Weathercock, boss of The Windmill in The Sandbox.

    python3 art/scripts/weathercock.py      needs Pillow

A tin cockerel on one leg on a ball. The gray "set fair": box_1 the guard on its beak, box_2 the comb with the lamp, box_3a and box_3b the plates over its wings.
The key and the tail feathers lie straight in the model and are leaned by every animation (`REST`), because a bone here has no angle of its own.
"""
from branch_kit import *

tones('tin','E2D6BC','F5EDD8','B9AA8B','EADFC8','B9AA8B')
tones('red','BE4A3C','DC7360','8A3026','CB5848','8A3026')
tones('teal','5E9A98','86BBB6','40716F','6BA6A3','40716F')
tones('mustard','DDA53F','F3C970','A67526','E5B254','A67526')
tones('brass','D8A034','FFDC7E','9C6E1E','E8B548','9C6E1E')
tones('horn','E88B34','F9B163','B2621C','EF9945','B2621C')
tones('hollow','4A1F1E','5E2A28','341413','522422','341413')
LIT=h('FFD766'); INK=h('2A2320')
pl=lambda m,s=3: grain(m,s,nails=False)
def X(s,a,w): return a if s>0 else -a-w
def scales(a,b,step=4):
    """Rows of round shingles pressed into the tin."""
    def f(im):
        W,H=im.size; t,u=MAT[a],MAT[b]
        for y in range(H):
            for x in range(W):
                r=y//step; k=(x+(step//2 if r%2 else 0))%step; edge=y%step==step-1 or (k==0 and y%step>0)
                im.putpixel((x,y),t[2] if edge else u[0] if y%step==0 and k==step//2 else t[1] if y%step==0 else t[0])
    return {s:f for s in(*SIDES,'up','down')}
def feather(a,b,c):
    """Stripes across, a rib along the middle, worn at the tip."""
    def f(im):
        W,H=im.size
        for y in range(H):
            m=MAT[(a,b,c,b)[y//3%4]]
            for x in range(W): im.putpixel((x,y),m[2] if x in(0,W-1) else m[1] if x==W//2 else m[0])
    return {s:f for s in SIDES}
def seam(m,seed=3):
    """Tin plate: a pressed edge, and a rivet in each corner."""
    def f(im):
        pl(m,seed)['north'](im); W,H=im.size; t=MAT[m]
        if W<5 or H<5: return
        for x in range(W): im.putpixel((x,H-1),t[2]); im.putpixel((x,0),t[1])
        for x,y in((1,1),(W-2,1),(1,H-2),(W-2,H-2)): im.putpixel((x,y),t[2])
    return {s:f for s in(*SIDES,'up','down')}
K={'#':INK,'w':h('FFFFFF'),'y':h('F2C14A'),'L':LIT,'r':h('DC7360')}
# An eye on each side of the head, seen from the left (the beak to the left), and what one sees of both from the front.
EYES={'face':((".....",".###.","#yy##","#yy##",".###."),("#..........#","##........##","##........##","............")),
 'face_mad':(("##...",".###.","#y##.","#yy##",".###."),("##........##",".##......##.","##........##","............")),
 'face_wide':((".###.","#www#","#w#w#","#www#",".###."),("##........##","w#........#w","##........##","............")),
 'face_squint':((".....",".....","#####",".....","....."),("............","............","##........##","............")),
 'face_dizzy':(("#...#",".#.#.","..#..",".#.#.","#...#"),("#..........#",".#........#.","#..........#","............")),
 'face_glad':((".....",".LLL.","L...L",".....",".rr.."),("............","L..........L",".L........L.","............"))}
FAN=(35,57,79)       # room for the key in the middle
def cock():
    P=PLATE; out=[Bone('root',None,Z),Bone('ball','root',(0,6,0),[Cube((-6,2,-4),(12,8,8),'brass',pl('brass',3)),Cube((-4,2,-6),(8,8,12),'brass',pl('brass',4)),Cube((-4,0,-4),(8,12,8),'brass',pl('brass',5)),Cube((-5,1,-5),(10,10,10),'brass',pl('brass',6))]),
     Bone('leg','root',(0,12,0),[Cube((-1.5,12,-1.5),(3,10,3),'horn',pl('horn')),Cube((-2,17,-2),(4,2,4),'brass'),Cube((-1.5,11.4,-7),(3,2,7),'horn'),Cube((-5.4,11.3,-4),(3,2,6),'horn'),Cube((2.4,11.3,-4),(3,2,6),'horn'),Cube((-4,11.5,-1),(8,2,3),'horn'),Cube((-1.5,11.2,2),(3,2,5),'horn')]),
     Bone('body','root',(0,20,0),[Cube((-9,18,-13),(18,16,14),'red',scales('red','mustard')),Cube((-7,16,-9),(14,4,18),'red',seam('red',5)),Cube((-10,20,0),(20,15,12),'tin',seam('tin',4)),Cube((-7,23,11),(14,12,7),'tin',seam('tin',6)),Cube((-4,26,17),(8,8,3),'teal',seam('teal'))]),
     Bone('neck','body',(0,29,-6),[Cube((-7,29,-14),(14,6,12),'mustard',scales('mustard','tin',3)),Cube((-6,34,-14.5),(12,5,10),'mustard',scales('mustard','tin',3))]),
     Bone('head','neck',(0,37,-9),[Cube((-6,37,-18),(12,10,12),'tin',seam('tin',9)),Cube((-1.5,31.5,-19.4),(3,6,3),'red',pl('red',4)),Cube((-1,46,-17),(2,5,4),'red',pl('red',6)),Cube((-1,46,-13),(2,7,4),'red',pl('red',7)),Cube((-1,46,-9),(2,5,4),'red',pl('red',8)),
        Cube((-3.5,40,-25),(7,3,7),'horn',pl('horn',4)),Cube((-2.5,39.6,-28.4),(5,3,4),'horn',pl('horn',5)),Cube((-1.5,38,-29),(3,3,2),'horn')]),
     Bone('jaw','head',(0,39,-18),[Cube((-3,38,-24.6),(6,2,7),'horn',{**pl('horn',6),'up':lambda im:im.paste(MAT['hollow'][0],(0,0,*im.size))})])]
    for i,(n,(side,front)) in enumerate(EYES.items()):
        d=.04*i
        def a(im,r=side,flip=False): im.paste(CLEAR,(0,0,*im.size)); grid(im,0,0,[q[::-1] for q in r] if flip else r,K)
        def f(im,r=front): im.paste(CLEAR,(0,0,*im.size)); grid(im,0,0,r,K)
        out.append(Bone(n,'head',(0,42,-14),[Cube((round(6.15+d,2),40.4,-16),(0,5,5),'tin',{'east':lambda im,a=a:a(im,flip=True)},['east']),Cube((round(-6.15-d,2),40.4,-16),(0,5,5),'tin',{'west':a},['west']),Cube((-6,42.6,round(-18.15-d,2)),(12,4,0),'tin',{'north':f},['north'])]))
    for n,s in(('left',-1),('right',1)):
        out+=[Bone(f'wing_{n}','body',(10*s,33,-3),[Cube((X(s,9.6,3),22,-9),(3,12,16),'teal',scales('teal','tin'))]),
              Bone(f'plates_{n}',f'wing_{n}',(11*s,24,2),[Cube((X(s,10.2,2),17,-5),(2,8,15),'tin',scales('tin','teal'))]),
              Bone(f'quills_{n}',f'plates_{n}',(11*s,19,5),[Cube((X(s,9.8,2),13,0-3+5*i),(2,7,4),'red' if i%2 else 'teal',feather('red','tin','teal')) for i in range(4)])]
        for i in range(3): out.append(Bone(f'tail_{n}_{i+1}','body',(2.5*s,27,16),[Cube((2.5*s-3.5,27,15+.3*i),(7,19-2*i,2),'red',feather(*(('red','tin','teal'),('teal','tin','red'),('red','tin','teal'))[i])),Cube((2.5*s-2.5,45-2*i,15+.3*i),(5,4,2),('teal','red','teal')[i],pl(('teal','red','teal')[i]))]))
        out.append(Bone('box_3'+('a' if s<0 else 'b'),f'wing_{n}',(11*s,28,-1),[Cube((X(s,12,2),19.6,-10),(2,15,17),'plate',PANEL),*[Cube((X(s,13.4,2),y,-9),(2,2,15),'steel') for y in(22,31)],Cube((X(s,9,4),33.6,-8),(4,2,13),'steel')]))
    ring=[]
    for s in(-1,1): ring+=[Cube((X(s,1,9),-1.5+32,21),(9,3,2),'brass',pl('brass',7)),Cube((X(s,1,9),-1.5+32,28),(9,3,2),'brass',pl('brass',8)),Cube((X(s,8,2),-1.45+32,22),(2,3,7),'brass',pl('brass',9)),Cube((X(s,.4,2),-1.4+32,22),(2,3,7),'brass')]
    out+=[Bone('mount','body',(0,33,8),[Cube((-3,29,7),(6,6,3),'brass',pl('brass',10))]),Bone('key','mount',(0,32,10),[Cube((-1.5,30.5,9),(3,3,13),'brass',pl('brass',11)),Cube((-2,30,16),(4,4,2),'brass'),*ring]),
     Bone('box_1','head',(0,41,-20),[Cube((-4.6,42.4,-27),(9,2,9),'plate',P),*[Cube((X(s,3.4,2),37,-27),(2,7,9),'plate',P) for s in(-1,1)],Cube((-4.6,38,-30.4),(9,5,4),'plate',P),Cube((-3.4,36.4,-31),(7,2,12),'steel'),*[Cube((X(s,5,2),39,-20),(2,3,5),'steel') for s in(-1,1)]]),
     Bone('box_2','head',(0,47,-12),[Cube((-2.6,46.4,-18.4),(5,6,14),'plate',P),*[Cube((-1.6,51.8,z),(3,k,3),'steel') for z,k in((-18,3),(-13.4,5),(-8.8,3))],Cube((-7,46.4,-16),(14,2,9),'steel'),Cube((-4,46.6,-19.6),(8,4,2),'plate',{**P,'north':lambda im:lamp(im,4,2)})])]
    return out

# ---- Animations ---------------------------------------------------------------------------------------------------------

def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def body(rot=Z,pos=Z,sc=ON): return up({'body':(rot,pos,sc)},{'leg':(None,None,(1,round(1+pos[1]/10,3),1))})
def neck(x=0,y=0,z=0,long=0): return {'neck':((x,y,z),(0,long*.7,-long*.7),(1,1+long*.05,1))}
def head(x=0,y=0,z=0): return {'head':((x,y,z),)}
def jaw(a): return {'jaw':((-a,0,0),)}
def ball(x=0,y=0,z=0): return {'ball':((x,y,z),)}
def key(a,k=1): return {'key':((0,0,a),None,(k,)*3)}
def fan(k=1,back=34,wag=0,sc=1):
    """The tail: k how far the feathers are spread."""
    out={}
    for n,s in(('left',-1),('right',1)):
        for i,a in enumerate(FAN): out[f'tail_{n}_{i+1}']=((back+6*i*k,0,-s*(a*k+(1-k)*4*i)+wag),None,(1,sc,1))
    return out
def wing(side,out=0,fwd=0,spread=0,up_=0):
    """out: away from the body. fwd: swept to the front, back if negative. spread: the plates slide out, one from under the other."""
    s=1 if side=='right' else -1; return {f'wing_{side}':((fwd,0,out*s),(0,up_,0)),f'plates_{side}':((0,0,spread*.12*s),(0,-spread*.05,0)),f'quills_{side}':((0,0,spread*.12*s),(0,-spread*.02,0))}
def wings(out=0,fwd=0,spread=0,up_=0): return up(wing('left',out,fwd,spread,up_),wing('right',out,fwd,spread,up_))
def off(a=0,b=0,c=0,j=0): return {'box_1':((a,j,0),(0,0,-a*.12)),'box_2':((b,0,j),(0,b*.12,0)),'box_3a':((0,0,-c),(-c*.1,0,0)),'box_3b':((0,0,c),(c*.1,0,0))}
REST=up({'mount':((-46,0,0),)},fan(),wings(2))
def moves():
    M=Moves(tuple(EYES),REST); A=M.add
    # Sways as a whole, and the head moves in jerks, the way they do.
    sway=lambda s,k=0:up(root((1.5*k,0,3*s)),ball(0,0,-3*s),body((0,0,1.5*s)),fan(1,34+2*k,1.5*s))
    i=lambda t,h=(0,0,0):up(sway(math.sin(math.pi*t),math.cos(math.pi*t)),head(*h),key(-180*t))
    A('idle',2,'loop',[(0,i(0)),(.3,i(.3)),(.35,i(.35,(0,24,8))),(.6,i(.6,(0,24,8))),(.65,i(.65,(-8,20,-4))),(1,i(1,(-8,20,-4))),(1.05,i(1.05,(4,-22,0))),(1.4,i(1.4,(4,-22,0))),(1.45,i(1.45,(0,-22,-12))),(1.75,i(1.75,(0,-22,-12))),(1.8,i(1.8)),(2,up(i(0),key(-360)))],[('face',0)])
    # Unfolds like a toy out of a flat box: neck, wings, tail, key, and every part snaps home.
    flat=up(body(Z,(0,-4,0),(1,.55,1)),neck(-56),head(-30),wings(0),fan(0,8,0,.4),key(0,.01))
    def step(n):
        q=dict(flat); parts=[body(Z,Z),neck(0),head(0),wings(2),fan(1,34,0,1),key(0,1)]
        for p in parts[:n]: q|=p
        return q
    click=lambda s:root((0,0,s))
    A('spawn',1.5,'once',[(0,up(flat,root(sc=(.01,)*3))),(.2,flat,Q),(.3,up(step(1),body(Z,Z,(1,1.08,1)),click(3)),Q),(.4,up(step(1),click(0))),(.45,up(step(3),neck(8),click(-3)),Q),(.55,up(step(3),click(0))),(.6,up(step(4),wings(40,0,60),click(3)),Q),(.75,up(step(4),click(0)),S),(.8,up(step(5),fan(1.15,30),click(-3)),Q),(.9,up(step(5),click(0))),(.95,up(step(6),key(0,1.2),click(2)),Q),(1.05,step(6)),(1.15,up(step(6),key(-180),neck(-10),body(Z,(0,-1,0))),S),(1.3,up(step(6),key(-300),neck(14),head(10),wings(26,0,30),jaw(14)),Q),(1.5,up(i(0),key(-360)),S)],[('face_squint',0),('face',.45),('face_mad',1.2)])
    back=lambda s=0,k=1:up(root((26*k,0,s)),ball(-26*k),body((10*k,0,0),(0,-2*k,0)),neck(10*k,0,0,0),head(-22*k,0,s),wings(22*k,18*k,20*k),fan(1.1,20),key(30*k+3*s))
    A('telegraph_peck',.8,'hold',[(0,i(0)),(.15,up(root((-6,0,0)),ball(6),neck(-6),head(6)),S),(.45,back(),OUT),(.55,back(2),S),(.65,back(-2),S),(.8,back(0,1.08),S)],[('face',0),('face_mad',.2)])
    stab=lambda k:up(root((-58*k,0,0)),ball(58*k),body((-16*k,0,0),(0,3*k,0)),neck(-12*k,0,0,7*k),head(16*k),wings(30*k,-40*k,20*k),fan(1,8),key(90))
    A('attack_peck',.5,'once',[(0,back(0,1.08)),(.1,stab(1),IN),(.15,up(stab(1),head(16,0,4))),(.2,stab(1)),(.4,up(stab(-.12),wings(12)),S),(.5,i(0),S)],[('face_mad',0),('face',.4)])
    spread=lambda s=0,k=1:up(root((8*k,0,0)),ball(-8*k),body((4*k,0,0),(0,1.5*k,0)),neck(6*k),head(-6*k),wing('left',108*k+s,-14*k,95*k),wing('right',108*k+s,-14*k,95*k),fan(1.15,24),key(20*k))
    A('telegraph_feathers',.9,'hold',[(0,i(0)),(.15,up(body(Z,(0,-2,0)),wings(-1),fan(.8)),S),(.45,spread(),OUT),(.55,spread(6),S),(.65,spread(-4),S),(.75,spread(6),S),(.9,spread(0,1.05),S)],[('face',0),('face_mad',.2)])
    throw=up(root((-16,0,0)),ball(16),body((-8,0,0),(0,-1,0)),neck(-8,0,0,2),head(12),wing('left',34,72,95),wing('right',34,72,95),fan(1,20),key(60),jaw(16))
    A('attack_feathers',.5,'once',[(0,spread(0,1.05)),(.1,throw,IN),(.15,up(throw,wing('left',20,84,60),wing('right',20,84,60)),Q),(.35,up(root((3,0,0)),ball(-3),wings(20,20,20)),S),(.5,i(0),S)],[('face_mad',0),('face',.35)])
    fill=lambda k,s=0:up(root((4*k,0,s)),ball(-4*k),body((14*k,0,s),(0,3*k,0),(1+.12*k,1+.08*k,1+.1*k)),neck(6*k,0,0,-2*k),head(-14*k),wings(16*k,10*k,10*k),fan(1+.12*k,30),key(-30*k))
    A('telegraph_crow',1.1,'hold',[(0,i(0)),(.2,up(body((-6,0,0),(0,-2.5,0)),neck(-14),head(-10)),S),(.5,fill(.6),S),(.6,fill(.5),S),(.85,fill(1),S),*shaking(.9,1.05,(fill(1,1.5),fill(1.03,-1.5))),(1.1,fill(1.05))],[('face',0),('face_squint',.35)])
    crow=lambda k,s=0:up(root((-6*k,0,s)),ball(6*k),body((-4*k,0,s),(0,3*k,0),(1-.05*k,1+.06*k,1-.03*k)),neck(4*k,0,0,7*k),head(34*k,0,s*2),jaw(40*k),wings(62*k,-10*k,60*k),fan(1.25,40),key(-30+90*k))
    A('attack_crow',.7,'once',[(0,fill(1.05)),(.05,crow(1.1),Q),*shaking(.1,.4,(crow(1,1.5),crow(.95,-1.5))),(.55,up(crow(.2),jaw(4)),S),(.7,i(0),S)],[('face_wide',0),('face',.5)])
    # A click of the clockwork: half a turn, and everything that is loose rattles.
    A('wound',.4,'once',[(0,i(0)),(.05,up(i(0),key(210,1.12),body(Z,(0,-1.5,0),(1.05,.95,1.05)),wings(16),neck(8),head(-8),fan(1.12,28)),Q),(.1,up(i(0),key(176),root((0,0,3)),wings(6),fan(1,36))),(.15,up(i(0),key(184),root((0,0,-3)),wings(12),fan(1.06,32))),(.2,up(i(0),key(180),root((0,0,2)),wings(4))),(.25,up(i(0),key(180),root((0,0,-1.5)),wings(7))),(.4,up(i(0),key(180)),S)],[('face_wide',0),('face',.3)])
    # Three times round, faster and faster. Its foot does not let go of the ball.
    whirl=lambda a,k:up(root((0,a,5*k)),ball(0,0,-5*k),wings(20+60*k,0,60*k),fan(1+.2*k,34+20*k),neck(0,0,0,2*k),head(0,-20*k,0),key(-a*.7))
    side=lambda s,k=0:up(root((0,0,-84+2*s)),ball(),body((0,0,-3*s),(0,1+k,0)),neck(-10,0,-14+3*s),head(0,0,-10+6*s),jaw(10),wing('right',4),wing('left',34+16*k,0,20*k),fan(.9,34,2*s))
    A('yanked',.9,'hold',[(0,i(0)),(.1,up(whirl(60,.2),jaw(20)),S),(.3,whirl(300,.5)),(.45,whirl(640,.8)),(.6,up(whirl(1080,1),jaw(26))),(.7,up(root((0,1080,-34)),wings(70,0,50),key(-756),jaw(26))),(.85,up(side(0,1.5),root((0,1080,-96)),key(-756)),IN),(.9,up(side(-1),root((0,1080,-86)),key(-756)),Q)],[('face_wide',0),('face_dizzy',.3)])
    lie=lambda t:up(side(-math.cos(math.pi*t),abs(math.sin(2*math.pi*t))),{'leg':((10*math.sin(2*math.pi*t),0,0),)},ball(10*math.sin(2*math.pi*t)),key(-36))
    A('stunned',2,'loop',[*[(round(.25*n+d,2),up(lie(.25*n+d),key(-36+45*n))) for n in range(8) for d in(0,.2)],(2,up(lie(2),key(-36+360)))],[('face_dizzy',0)])
    A('rise',.8,'once',[(0,lie(0)),(.15,up(lie(0),wing('left',70,0,40),neck(10,0,-4)),S),(.35,up(root((0,0,-30),(0,8,0)),ball(),wings(90,0,70),neck(6),key(-20)),OUT),(.5,up(root((0,0,10)),ball(0,0,-10),wings(60,0,40),key(0)),IN),(.65,up(root((0,0,-5)),ball(0,0,5),wings(30,0,20)),S),(.8,i(0),S)],[('face_dizzy',0),('face_mad',.35)])
    burst=lambda k:up(root((0,0,-40*k),(0,14*k,0)),ball(),body(Z,(0,3*k,0),(1+.04*k,1+.08*k,1+.04*k)),wings(100*k,0,90*k),neck(8*k,0,0,4*k),head(12*k),jaw(34*k),fan(1.2,30),key(0,1.05))
    A('break',1.5,'once',[(0,lie(0)),*[(round(.05*n,2),up(lie(0),root((0,0,-86+(-1)**n*n*.12)),wing('left',34+n*.8,0,n),key(-36-n*(-1)**n*1.4),off(n*.4,n*.4,n*.35,(-1)**n*n/4))) for n in range(1,20)],(1,up(burst(1),off(30,30,30)),Q),(1.05,up(burst(.92),off())),(1.25,up(body(Z,(0,-2.5,0),(1.05,.93,1.05)),wings(36,0,20),neck(-8)),IN),(1.5,i(0),S)],[('face_dizzy',0),('face_wide',.95),('face_mad',1.3)])
    puff=lambda s,k=1:up(root((0,0,2*s*k)),ball(0,0,-2*s*k),body((0,6*s*k,3*s*k),Z,(1+.08*k,1+.04*k,1+.06*k)),neck(4,-10*s*k,6*s*k),head(0,-8*s*k,-8*s*k),wings(30*k+8*s*k,0,30*k),fan(1.15,34,5*s*k),key(0))
    proud=lambda k=1:up(root((3*k,0,0)),ball(-3*k),body((14*k,0,0),(0,2*k,0),(1+.05*k,1+.04*k,1+.03*k)),neck(8*k,0,0,2*k),head(-6*k),wings(-1+3*k),fan(1.25,26))
    soft=lambda k,s=0:up(proud(),neck(10,0,0,4*k),head(18*k,0,s),jaw(24*k),fan(1.3,30,s))
    strut=lambda t:up(root((2,0,5*math.sin(math.pi*t)),(0,2*abs(math.sin(math.pi*t)),0)),ball(0,0,-5*math.sin(math.pi*t)),body((10,8*math.sin(math.pi*t),-3*math.sin(math.pi*t)),(0,1.5,0),(1.04,1.03,1.02)),neck(8-10*abs(math.sin(math.pi*t)),-6*math.sin(math.pi*t),0,2-2*math.cos(2*math.pi*t)),head(-4+8*abs(math.sin(math.pi*t))),wings(6+5*abs(math.sin(math.pi*t))),fan(1.2,28,4*math.sin(math.pi*t)),key(-180*t))
    A('freed',4,'once',[(0,i(0)),(.3,up(i(0),head(0,40,0)),S),(.55,up(i(0),head(0,40,0))),(.65,up(i(0),head(0,-40,0))),(.95,up(i(0),head(0,-40,0))),(1.1,up(i(0),body(Z,(0,-2,0))),S),*[(round(1.2+.08*n,2),puff((-1)**n,min(1,(11-n)/7))) for n in range(11)],(2.2,i(0),S),(2.5,proud(),S),(2.8,proud(1.05),S),(2.95,up(proud(.7),head(-16)),S),(3.1,soft(1),Q),(3.2,soft(.9,3)),(3.3,soft(1,-3)),(3.4,soft(.9,3)),(3.5,soft(1,-2)),(3.7,proud(),S),(4,strut(0),S)],[('face',0),('face_squint',1.15),('face_glad',2.1)])
    A('happy',2,'loop',[(round(.1*n,2),strut(.1*n)) for n in range(20)]+[(2,up(strut(0),key(-360)))],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=whole(cock()); deliver_big('weathercock',b,plant(b,moves(),leave=('death','hurt')),[3.6,3.6,1.7],(512,512),lit=(LIT,))
