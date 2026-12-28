"""The Paper Dragon's head, boss of the branch of that name in The Fine Print (docs/layers/fine_print/PAPER_DRAGON.md).

    python3 art/scripts/paper_dragon.py      needs Pillow

A festival dragon: a paper mask over a cane frame, on a neck of hoops. The gray "fireproofing": box_1 over the snout, box_2 at the cheeks, box_3 with the lamp on the brow.
The hoops `neck_1` to `neck_14` are laid along a curve from the head's joint to where the neck leaves the body (`neck` here, PaperDragonRenderer in the game, which also
knows how the head is turned and how far it has shot forward). So nothing but `head` may move the joint.
"""
from paper_kit import *
from paper_kit import _at

INK,FIRE,WHITES=h('2A1712'),h('FFC24A'),h('FFF6E0')
JOINT=(0,50,68)          # where the head sits on the neck
HOOPS=14
P=PLATE
red=lambda dx=0,dy=0: all_of('dragon_scales',dx,dy)
gold=lambda dx=0,dy=0: all_of('dragon_band',dx,dy)
cloth=lambda dx=0,dy=0: all_of('book_cloth',dx,dy)
def lips(im):
    """Gold, with a red stitch."""
    W,H=im.size; b,l,d,*_=MAT['trim']
    for y in range(H):
        for x in range(W): im.putpixel((x,y),l if y==0 else d if y==H-1 else MAT['scarlet'][0] if (x+y)%6==0 and 0<y<H-1 else b)
LIPS={k:lips for k in ALL}
def curl(im):
    """A gold spiral on red, for the cheeks and the nose."""
    W,H=im.size; im.paste(MAT['scarlet'][0],(0,0,W,H)); cx,cy=W/2-.5,H/2-.5; R=min(W,H)/2-1
    for i in range(400):
        a=i/400*5*math.pi; r=R*(1-i/440); x,y=round(cx+r*math.cos(a)),round(cy+r*math.sin(a))
        if 0<=x<W and 0<=y<H: im.putpixel((x,y),MAT['trim'][1 if i%40<14 else 0])
def pleats(im):
    """Red paper in folds, a scalloped gold edge."""
    W,H=im.size; b,l,d,*_=MAT['scarlet']
    for y in range(H):
        for x in range(W): im.putpixel((x,y),(l,b,b,d)[(x if W>=H else y)%4])
    ImageDraw.Draw(im).rectangle((0,0,W-1,H-1),outline=MAT['trim'][0])
FRILL={k:pleats for k in ALL}
def nostril(im):
    curl(im); W,H=im.size; ImageDraw.Draw(im).ellipse((W//2-3,H//2-3,W//2+2,H//2+2),fill=INK)
def hairs(im):
    W,H=im.size; b,l,d,*_=MAT['page']
    for y in range(H):
        for x in range(W): im.putpixel((x,y),(l,b,b,d,b)[(x+noise(x,1,2)%2)%5] if y<H-2-noise(x,4,7)%3 or H<6 else CLEAR)
HAIR={**{k:hairs for k in SIDES},'down':lambda im: im.paste(CLEAR,(0,0,*im.size))}
def roof(im):
    W,H=im.size; b,l,d,*_=MAT['deep']; im.paste(b,(0,0,W,H))
    for y in range(3,H,6): im.paste(d,(0,y,W,y+1))
# ---- Eyes ---------------------------------------------------------------------------------------------------------------
E=22
def eye(kind):
    def f(im,s):
        D=ImageDraw.Draw(im); im.paste(CLEAR,(0,0,E,E)); c=E/2-.5
        ball=lambda r,col,x=0,y=0: D.ellipse((c-r+x,c-r+y,c+r+x,c+r+y),fill=col)
        lid=lambda pts: D.polygon(pts,fill=MAT['scarlet'][0])
        g=MAT['trim']
        if kind in('open','mad','wide'):
            ball(10.5,g[2]); ball(9.5,WHITES); k=4 if kind=='wide' else 6; x=1.5*s
            ball(k,g[0],x); ball(k-1.5,INK,x); D.rectangle((c+x-3,c-3,c+x-2,c-2),fill=WHITES)
            if kind=='open': D.pieslice((c-10.5,c-10.5,c+10.5,c+10.5),200,340,fill=MAT['scarlet'][0]); D.line((c-9,c-4,c+9,c-4),fill=g[0])
            if kind=='mad':
                a,b=(9,2) if s>0 else (2,9); a,b=b,a
                D.polygon([(0,0),(E,0),(E,b),(0,a)],fill=MAT['scarlet'][0]); D.line([(0,a),(E-1,b)],fill=g[0],width=2)
                for X_ in range(E):
                    for Y in range(E):
                        if (X_-c)**2+(Y-c)**2>10.9**2: im.putpixel((X_,Y),CLEAR)
        else:
            ball(10.5,g[2]); ball(9.5,g[1])
            if kind=='squint':
                q=1 if s>0 else -1; D.line([(c-5*q,c),(c+5*q,c-5)],fill=INK,width=2); D.line([(c-5*q,c),(c+5*q,c+5)],fill=INK,width=2)
            if kind=='shut': D.arc((c-7,c-8,c+7,c+4),20,160,fill=INK,width=2)
            if kind=='glad': D.arc((c-7,c-3,c+7,c+10),200,340,fill=INK,width=2)
            if kind=='dizzy':
                ball(9.5,WHITES)
                for i in range(200): a=i/200*5*math.pi*s; r=8*i/200; im.putpixel((round(c+r*math.cos(a)),round(c+r*math.sin(a))),INK)
    return f
MOODS={'face':'open','face_mad':'mad','face_wide':'wide','face_squint':'squint','face_shut':'shut','face_dizzy':'dizzy','face_glad':'glad'}
def eyes():
    out=[]
    for i,(n,k) in enumerate(MOODS.items()):
        z=round(3.9-.05*i,2)
        # what one sees from the front has its right on the picture's left
        out.append(Bone(n,'head',(0,68,4),[Cube((X(s,7,E),57,z),(E,E,0),'page',{'north':(lambda im,k=k,s=s: eye(k)(im,s))},['north']) for s in(-1,1)]))
    return out
# ---- The neck -----------------------------------------------------------------------------------------------------------
LEAVES=(0,166,240)       # where the neck comes out of the body, from the head
def curve(joint,base=LEAVES):
    """Places and tangents of the hoops, as the renderer has them."""
    a=joint; b=(a[0],a[1]+18,a[2]+66); d=base; c=(d[0],d[1]+80,d[2]+6); out=[]
    for i in range(HOOPS):
        t=(i+.35)/HOOPS; u=1-t
        p=[u**3*a[k]+3*u*u*t*b[k]+3*u*t*t*c[k]+t**3*d[k] for k in range(3)]; g=[3*u*u*(b[k]-a[k])+6*u*t*(c[k]-b[k])+3*t*t*(d[k]-c[k]) for k in range(3)]
        n=math.sqrt(sum(v*v for v in g)); out.append((p,[v/n for v in g]))
    return out
def neck(dx=0,dy=0,dz=0,wave=0):
    """The hoops for a joint that is that far from its place."""
    out={}
    for i,((p,g),(q,_)) in enumerate(zip(curve([JOINT[0]+dx,JOINT[1]+dy,JOINT[2]+dz]),curve(JOINT))):
        w=wave*math.sin(i*.9); k=ON
        out[f'neck_{i+1}']=((round(math.degrees(math.asin(-g[1])),2),round(math.degrees(math.atan2(g[0],g[2])),2),0),(p[0]-q[0]+w,p[1]-q[1],p[2]-q[2]),k)
    return out
def hoop(i,p):
    x,y,z=p
    body=ztube(46,z-4,8,'scarlet',{**red(0,3),'north':lambda im: im.paste(MAT['trim'][2],(0,0,*im.size)),'south':lambda im: im.paste(MAT['deep'][0],(0,0,*im.size))},True,x,y)
    ring=ztube(48,z-4.6,2,'trim',{**gold(0,2)},True,x,y); inner=ztube(38,z-13,26,'scarlet',{**cloth()},False,x,y)
    fin=[Cube((x-1.5,y+20,z-3),(3,14,7),'trim',{k:lips for k in ALL}),Cube((x-1,y+28,z+1),(2,10,7),'scarlet',FRILL)]
    return [*twin(body,'body'),*twin(ring,'ring'),*twin(inner,'inner'),*twin(fin,'fin')]
def dragon():
    out=[Bone('root',None,Z),
     Bone('head','root',JOINT,[
        # the snout and its lips
        Cube((-32,36,-27),(64,14,56),'scarlet',{**red(),'down':roof}),Cube((-26,49,-24),(52,7,48),'scarlet',red(4,2)),Cube((-34,31,-30),(68,6,60),'trim',{**LIPS,'down':roof}),
        *[Cube((x-3,24,-29),(6,8,3),'page') for x in(-28,-17,-6,6,17,28)],*[Cube((X(s,30,3),25+(z%3==0),z),(3,7,6),'page') for s in(-1,1) for z in(-18,-6,6)],
        *[Cube((X(s,30.4,3),19,-29.6),(3,13,4),'page') for s in(-1,1)],
        # the nose
        Cube((-11,49,-36),(22,14,18),'scarlet',{**cloth(),'up':block('dragon_band')}),*[Cube((X(s,10,13),48,-34),(13,12,14),'scarlet',{**cloth(2,2),'north':nostril,'east':curl,'west':curl}) for s in(-1,1)],Cube((-7,60,-34),(14,4,14),'trim',gold()),
        Cube((-6,55,-18),(12,8,28),'trim',gold(0,1)),
        # the skull
        Cube((-36,34,24),(72,38,42),'scarlet',red(2,5)),Cube((-30,71,26),(60,9,36),'scarlet',red(6,1)),Cube((-24,40,64),(48,30,8),'scarlet',cloth()),
        *[Cube((X(s,6,24),55,4.4),(24,26,22),'scarlet',{**cloth(),'north':lambda im: im.paste(MAT['deep'][0],(0,0,*im.size))}) for s in(-1,1)],
        *[Cube((X(s,35.4,3),36,30),(3,26,26),'trim',{**gold(),'east':curl,'west':curl}) for s in(-1,1)],
        # what a lion dancer calls the mirror, and the fire behind the teeth
        Cube((-8,72,8),(16,16,6),'trim',gold()),Cube((-5,75,7.4),(10,10,2),'page',{'north':lambda im: (im.paste(h('BFE3EA'),(0,0,*im.size)),im.paste(h('EAF8FA'),(2,1,5,4)))}),
        Cube((-26,24,28),(52,11,6),'deep',{'north':lambda im:(im.paste(MAT['deep'][2],(0,0,*im.size)),im.paste(FIRE,(8,3,44,11)),im.paste(WHITES,(16,6,36,11)))})]),
     Bone('jaw','head',(0,32,44),[Cube((-29,10,-20),(58,8,68),'scarlet',{**red(1,1),'up':roof}),Cube((-31,17,-24),(62,5,6),'trim',LIPS),*[Cube((X(s,25.4,6),17,-19),(6,5,58),'trim',LIPS) for s in(-1,1)],Cube((-30,9.4,-23),(60,8,4),'trim',gold()),
        *[Cube((X(s,27.6,5),16,33),(5,24,17),'scarlet',{**cloth(),'east':curl,'west':curl}) for s in(-1,1)],*[Cube((x-2.5,21,-22.6),(5,6,3),'page') for x in(-22,-11,0,11,22)],*[Cube((X(s,26,3),21,z),(3,5,5),'page') for s in(-1,1) for z in(-13,-1,11)],
        # a beard of paper strips
        Cube((-18,-3,-22),(36,14,3),'page',HAIR),Cube((-12,-6,-18),(24,16,3),'page',HAIR)]),
     Bone('tongue','jaw',(0,20,28),[Cube((-13,18,-6),(26,3,36),'tongue')]),Bone('tongue_tip','tongue',(0,20,-5),[Cube((-11,18.3,-23),(22,3,19),'tongue')]),
     *eyes()]
    for n,s in(('left',-1),('right',1)):
        out+=[Bone(f'brow_{n}','head',(8*s,80,6),[Cube((X(s,5,30),77,-3),(30,6,12),'page',{**HAIR}),Cube((X(s,14,20),82,-1),(20,5,10),'page',HAIR),Cube((X(s,27,10),78,2),(10,12,10),'page',HAIR)]),
          Bone(f'ear_{n}','head',(34*s,64,44),[Cube((X(s,34,16),58,42),(16,14,4),'scarlet',{**cloth(),'north':pleats}),Cube((X(s,48,8),61,42.6),(8,9,3),'trim',gold())]),
          Bone(f'horn_{n}','head',(16*s,78,42),[Cube((X(s,11,9),76,38),(9,24,9),'canes'),Cube((X(s,15,8),96,42),(8,20,8),'canes'),Cube((X(s,21,7),111,48),(7,22,7),'canes'),Cube((X(s,20,18),103,43),(18,6,6),'canes'),Cube((X(s,33,5),107,43.4),(5,14,5),'canes'),Cube((X(s,12,6),96,28),(6,6,13),'canes'),Cube((X(s,12.4,5),100,27),(5,15,5),'canes'),Cube((X(s,10,11),86,37),(11,4,11),'scarlet',cloth()),Cube((X(s,20,9),122,47),(9,3,9),'scarlet',cloth())]),
          Bone(f'whisker_{n}_1','head',(32*s,42,-22),[Cube((X(s,30,20),40,-24),(20,4,4),'trim')])]
        for i in(2,3,4): out.append(Bone(f'whisker_{n}_{i}',f'whisker_{n}_{i-1}',((32+18*(i-1))*s,42,-22),[Cube((X(s,30+18*(i-1),20),(40.2,40.5,40.8)[i-2],(-23.8,-23.5,-23.2)[i-2]),(20,4-(i>2),4-(i>2)),'trim')]+([Cube((X(s,100,6),39,-25),(6,6,6),'scarlet',cloth())] if i==4 else [])))
    # The frill, folded paper round the back of the skull.
    fr=[(-42,88,84,16),(-58,70,22,22),(36,70,22,22),(-64,38,24,36),(40,38,24,36),(-56,24,20,18),(36,24,20,18)]
    out.append(Bone('frill','head',(0,56,58),[Cube((x,y,54+.1*(i%3)),(w,k,4),'scarlet',FRILL) for i,(x,y,w,k) in enumerate(fr)]+[Cube((x,y,57),(w,k,4),'trim',{k_:pleats for k_ in ALL}) for x,y,w,k in((-32,96,64,16),(-70,46,16,32),(54,46,16,32),(-60,82,18,16),(42,82,18,16))]))
    c=curve(JOINT)
    out+=[Bone(f'neck_{i+1}','root',tuple(p),hoop(i,p)) for i,(p,g) in enumerate(c)]
    # Fireproof.
    out+=[Bone('box_1','head',(0,57,24),[Cube((-35,56,-26),(70,4,46),'plate',PANEL),*[Cube((X(s,33.4,4),38,-24),(4,20,42),'plate',PANEL) for s in(-1,1)],Cube((-27,38,-31.4),(54,9,4),'plate',P),*[Cube((x,59,-20),(4,2,34),'steel') for x in(-24,20)],*[Cube((X(s,12,3),36,-37),(3,26,5),'steel') for s in(-1,1)]]),
      *[Bone(f'box_2{l}','head',(39*s,66,46),[Cube((X(s,38.4,4),32,22),(4,34,40),'plate',PANEL),Cube((X(s,41,3),46,18),(3,6,46),'steel'),*[Cube((X(s,41,3),y,z),(3,4,4),'steel') for y in(35,58) for z in(26,52)]]) for l,s in(('a',-1),('b',1))],
      Bone('box_3','head',(0,90,12),[Cube((-15,69,2),(30,22,5),'plate',{**P,'north':lambda im: lamp(im,16,8)}),Cube((-20,88,3),(40,5,24),'plate',P),*[Cube((X(s,15,4),72,3),(4,16,20),'steel') for s in(-1,1)]])]
    return out

# ---- Animations ---------------------------------------------------------------------------------------------------------
def head(x=0,y=0,z=0,pos=Z): return up({'head':((x,y,z),pos)},neck(*pos))
def jaw(a): return {'jaw':((-a,0,0),)}
def tongue(a=0,b=0,out=0,yaw=0): return {'tongue':((a,yaw,0),(0,0,-out)),'tongue_tip':((b,yaw,0),)}
def ears(x=0,z=0): return {'ear_left':((x,0,z),),'ear_right':((x,0,-z),)}
def brows(z=0,y=0): return {'brow_left':((0,0,z),(0,y,0)),'brow_right':((0,0,-z),(0,y,0))}
def horns(x=0): return {'horn_left':((x,0,0),),'horn_right':((x,0,0),)}
def frill(k=1,x=0): return {'frill':((x,0,0),None,(k,k,1))}
def whisk(yaw=(40,25,20,15),lift=(6,8,10,12),side=0):
    """yaw: each piece swept back over the one before; lift: raised."""
    out={}
    for n,s in(('left',-1),('right',1)):
        for i in range(4): out[f'whisker_{n}_{i+1}']=((0,-(yaw[i]+side*s)*s,lift[i]*s),)
    return out
def off(a=0,b=0,c=0): return {'box_1':((-a,0,0),(0,a*.1,0)),'box_2a':((0,0,-b),),'box_2b':((0,0,b),),'box_3':((-c,0,0),(0,c*.08,0))}
REST=up(head(),jaw(6),whisk(),off())
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add; pi=math.pi
    def calm(t,k=1): w=2*pi*t; return up(head(2*math.sin(w)*k,0,0,(0,2.4*math.sin(w)*k,0)),jaw(7+4*math.sin(w+1)),tongue(2*math.sin(w),4*math.sin(w+1)),ears(0,6*math.sin(w)),frill(1+.02*math.sin(w)),whisk((40+4*math.sin(w),25,20,15),tuple(8+7*math.sin(w-.8*i) for i in range(4))))
    A('idle',3,'loop',[(round(.25*i,2),calm(i/12)) for i in range(13)],[('face',0),('face_shut',2.3),('face',2.45)])
    # The way they dance it: up, down, and a look to each side.
    def dance(t): w=2*pi*t; return up(head(4*math.sin(2*w),6*math.sin(w),-9*math.sin(w),(0,4+4*math.cos(2*w),0)),jaw(8+8*max(0,math.cos(2*w))),tongue(0,6*math.sin(2*w)),ears(0,14*math.sin(2*w)),frill(1+.03*math.cos(2*w)),whisk((44,26,20,16),tuple(10+12*math.sin(2*w-.9*i) for i in range(4))))
    A('move',1.2,'loop',[(round(.1*i,2),dance(i/12)) for i in range(13)],[('face_mad',0)])
    low=up(head(-10,0,0,(0,-6,0)),jaw(0),ears(20,-20),brows(0,-3),frill(.8,8),whisk((24,16,8,0),(-14,-6,0,0)))
    roar=lambda s=0:up(head(16,4*s,5*s,(0,16,4)),jaw(40),tongue(8,16+8*s,6,4*s),ears(-16,-14+6*s),brows(-8,4),frill(1.2+.03*s,-6),horns(4),whisk((20,-10,-10,-10),(30+6*s,20-8*s,16,20)))
    A('spawn',2,'once',[(0,up(low,{'root':(None,None,(.01,)*3)})),(.2,up(low,{'root':(None,None,(1.03,.96,1.03))}),Q),(.3,low,S),(.6,up(low,head(-8,0,0,(0,-4.5,0))),S),*[(round(.7+.05*n,2),up(low,head(-6,0,(-1)**n*(5+n*1.2),(0,-4+n,0)),ears(0,(-1)**n*20))) for n in range(7)],(1.2,up(head(-4,0,0,(0,2,6)),jaw(4),brows(0,0))),(1.35,roar(),OUT),*[(round(1.4+.05*n,2),roar((-1)**n)) for n in range(6)],(2,calm(0),S)],[('face_shut',0),('face_wide',.7),('face_mad',1.3)])
    pull=lambda s=0:up(head(4+s,0,s,(0,6,26)),jaw(30+s),tongue(4,10),ears(24,10),brows(-14,-2),frill(.9,10),whisk((-26,-12,-8,-4),(8+s,6,6,6)))
    A('telegraph_snap',.8,'hold',[(0,calm(0)),(.3,pull(),OUT),*[(round(.4+.05*n,2),pull((-1)**n*1.6)) for n in range(8)],(.8,pull(0))],[('face_mad',0)])
    A('attack_snap',.65,'once',[(0,pull()),(.1,up(head(-4,0,0,(0,2,-10)),jaw(48),tongue(0,0,-4),ears(40,20),brows(-14,-2),frill(.8,20),whisk((-50,-16,-10,-6),(4,4,4,4))),IN),(.15,up(head(-8,0,0,(0,0,-14)),jaw(0),ears(46,20),brows(-16,-3),frill(.86,14),whisk((-56,-18,-10,-6),(0,0,0,0)))),(.3,up(head(-4,0,6,(0,1,-6)),jaw(2),ears(20,0),brows(-10),frill(1.06),whisk((30,40,30,20),(8,8,8,8))),S),(.45,up(head(0,0,-5,(0,2,4)),jaw(5),frill(1)),S),(.65,calm(0),S)],[('face_mad',0),('face_squint',.15),('face_mad',.35)])
    # Down on its chin, both whiskers drawn back, and then all the way round.
    sway=lambda s=0:up(head(-7,0,s,(0,-5,10)),jaw(3),ears(16,-10),brows(-12,-1),frill(.94,4),whisk((-42+3*s,-22,-12,-6),(-4,4,8+2*s,16+4*s)))
    A('telegraph_sweep',1,'hold',[(0,calm(0)),(.35,sway(),OUT),*[(round(.45+.1*n,2),sway((-1)**n),S) for n in range(5)],(1,sway(1.4),S)],[('face',0),('face_mad',.2)])
    lash=lambda a,b,l=-13:up(head(-9,0,0,(0,-6,-6)),jaw(6),ears(30,0),brows(-14,-2),frill(1.08,0),whisk((a,b,b,b),(l,1,1,1)))
    A('attack_sweep',.6,'once',[(0,sway(1.4)),(.05,lash(24,20),IN),(.1,lash(-40,-4)),(.15,lash(-76,-18),OUT),(.3,up(lash(-70,-26),head(-6,0,0,(0,-4,-2))),S),(.6,calm(0),S)],[('face_mad',0)])
    # In: everything it has gets bigger.
    def draw(t,s=0): return up(head(10*t+s,0,s,(0,14*t,22*t)),jaw(8+26*t),tongue(-4*t,-14*t,-8*t),ears(-20*t,-16*t+2*s),brows(6*t,5*t),horns(5*t),frill(1+.3*t+.02*s,-8*t),whisk((40-60*t,25-20*t,20-16*t,15),tuple(8+16*t+3*s for _ in range(4))))
    A('telegraph_breath',2,'hold',[(0,calm(0)),(.15,up(head(-4,0,0,(0,-2,-4)),jaw(2),frill(.94)),S),*[(round(.4+.1*n,2),draw(min(1,(n+1)/13),(-1)**n*min(1,(n+1)/13))) for n in range(15)],(1.9,draw(1.08)),(2,draw(1.1))],[('face',0),('face_shut',.15),('face_wide',.45),('face_mad',1.7)])
    def blow(s): return up(head(-3+s,0,1.2*s,(0,0,-14)),jaw(42+2*s),tongue(4+3*s,14*s,10),ears(56,8*s),brows(-10,-2),horns(-3),frill(.82+.03*s,24),whisk((-62+4*s,-10,-6,4),tuple(2+8*s*(-1)**i for i in range(4))))
    A('attack_breath',1.5,'once',[(0,draw(1.1)),(.2,up(draw(1.15),head(14,0,0,(0,18,26)))),(.35,up(head(0,0,0,(0,4,-4)),jaw(40),frill(1,10)),IN),*[(round(.4+.05*n,2),blow((-1)**n)) for n in range(18)],(1.35,up(head(-6,0,0,(0,-3,0)),jaw(12),tongue(4,10,6),ears(20,-20),frill(.9)),S),(1.5,calm(0),S)],[('face_mad',0),('face_squint',.35),('face',1.35)])
    # Its own breath, in its face. The plates stand open.
    flop=lambda t:(lambda w:up(head(-9+1.2*math.sin(w),3*math.sin(w),8*math.sin(w),(0,-5+.8*math.sin(2*w),4)),jaw(9+3*math.sin(2*w)),tongue(3,16+6*math.sin(w),14,6*math.sin(w)),ears(20,-24+6*math.sin(2*w)),brows(12,2),frill(.86+.02*math.sin(w),12),whisk((60,34,30,20),tuple(-9+6*math.sin(w-i) for i in range(4))),off(52+3*math.sin(w),64+4*math.sin(w+1),70+3*math.sin(w+2))))(2*pi*t)
    A('stunned',2,'loop',[(round(.1*i,2),flop(i/20)) for i in range(21)],[('face_dizzy',0)])
    A('yanked',.5,'hold',[(0,calm(0)),(.1,up(head(30,0,8,(0,20,24)),jaw(50),tongue(0,-20),ears(-30,-20),frill(1.3,-12),off(30,40,40)),OUT),(.25,up(head(20,0,-8,(0,14,18)),jaw(40),frill(1.1),off(70,80,86))),(.5,flop(0),IN)],[('face_wide',0),('face_dizzy',.35)])
    strain=lambda s:up(head(-4,0,3*s,(0,0,4)),jaw(2),ears(20,4*s),brows(-12,-2),frill(1.04+.02*s),off(6+3*s,5-3*s,4+3*s))
    A('strain',1,'loop',[(round(.05*i,2),strain((-1)**i)) for i in range(21)],[('face_squint',0)])
    A('break',1.5,'once',[(0,flop(0)),*[(round(.05*n,2),up(flop(n/20),head(-9+n*.5,0,(-1)**n*n*.5,(0,-5+n*.3,4)))) for n in range(1,18)],(.95,up(roar(),off(110,110,120)),Q),*[(round(1+.05*n,2),roar((-1)**n)) for n in range(5)],(1.5,calm(0),S)],[('face_dizzy',0),('face_wide',.85),('face_mad',1.1)])
    def shake(s,k=1): return up(head(2,0,-24*s*k,(0,6,0)),jaw(10),tongue(4,10*s,10,14*s*k),ears(0,40*s*k),brows(8*s,2),frill(1.05,0),horns(0),whisk((20,20,20,20),(24*s*k,-20*s*k,-16*s*k,-10)),{'whisker_right_1':((0,-20,24*s*k),),'whisker_right_2':((0,-20,20*s*k),)})
    beam=lambda t:(lambda w:up(head(4+3*math.sin(2*w),0,12*math.sin(w),(6*math.sin(w),6+3*abs(math.sin(w)),0)),jaw(20+6*math.sin(2*w)),tongue(6,14+8*math.sin(2*w),12,8*math.sin(w)),ears(0,16*math.sin(2*w)),brows(10,4),frill(1.1+.04*math.sin(2*w)),whisk((20,10,10,10),tuple(18+12*math.sin(2*w-i) for i in range(4)))))(2*pi*t)
    A('freed',4,'once',[(0,calm(0)),(.3,up(head(-6,0,0,(0,-3,2)),jaw(2),ears(10,-10)),S),*[(round(.45+.1*n,2),shake((-1)**n,min(1,(16-n)/9)),S) for n in range(16)],(2.1,up(head(0,0,0,(0,2,0)),jaw(6)),S),(2.4,up(head(4,20,6,(4,3,0)),jaw(4),brows(0,4)),S),(2.75,up(head(4,20,6,(4,3,0)),jaw(4),brows(0,4))),(3.05,up(head(2,-18,-6,(-4,3,0)),jaw(6),brows(0,4)),S),(3.4,up(head(-6,0,0,(0,-3,2)),jaw(10)),S),(4,beam(0),OUT)],[('face',0),('face_squint',.4),('face_wide',2.1),('face_shut',3.3),('face_glad',3.55)])
    A('happy',2,'loop',[(round(.1*i,2),beam(i/20)) for i in range(21)],[('face_glad',0)])
    ends(M,lambda rot=Z,pos=Z,sc=ON: {'root':(rot,pos,sc)}); return M.out
def thin(ks,by=.6):
    """Only the keys that a straight line would miss."""
    if len(ks)<3: return ks
    (t0,a),(t1,b)=ks[0],ks[-1]; far=lambda k:max(abs(v-(p+(q-p)*(k[0]-t0)/(t1-t0))) for v,p,q in zip(k[1],a,b)); i=max(range(1,len(ks)-1),key=lambda i:far(ks[i]))
    return [ks[0],ks[-1]] if far(ks[i])<by else thin(ks[:i+1],by)[:-1]+thin(ks[i:],by)
def lift(bones,out):
    """Chin and whiskers off the floor: the head goes up as far as it must, and the neck with it."""
    skip=[b.n for b in bones if b.n.startswith('neck')]
    for name,(length,loop,tracks) in out.items():
        if name in('hurt','death'): continue
        old=tracks['head'].get('position') or [(0,Z),(length,Z)]; ease={k[0]:k[2:] for k in old}; new=[]
        for t in sorted({k[0] for tr in tracks.values() for ks in tr.values() for k in ks}|{0,length}):
            p=_at(tracks,'head','position',t,Z); new.append((t,(p[0],round(p[1]+max(0,-1-lowest(bones,tracks,t,skip)),2),p[2]),*ease.get(t,())))
        tracks['head']['position']=new
        for b in skip:
            for i,c in enumerate(CHAN[:2]): tracks.setdefault(b,{})[c]=thin([(t,neck(*p)[b][i]) for t,p,*_ in new])
    return out
if __name__=='__main__': B=whole(dragon()); deliver_shared('paper_dragon',B,lift(B,moves()),[4.6,4.2,2],(1024,512),lit=(FIRE,WHITES))
