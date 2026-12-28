"""The Sphinx, boss of The Buried Pyramid in The Sandbox.

    python3 art/scripts/sphinx.py      needs Pillow

A stone cat in a pharaoh's headcloth. The gray "keep off": box_1 the mask, box_2 the collar with the lamp, box_3 the plate on its back. Its feet are put where they should stand
(`cat`), and the legs bend to get there. The head has no neck to speak of, so it looks round with all of it.
"""
from branch_kit import *
from branch_kit import _at

tones('sand','DDC08C','EED7A8','B7955F','E5CB99','B7955F')
tones('carved','CFAF78','E2C893','A88650','D8BA84','A88650')
tones('cloth','4F78A8','7399C2','365780','5C86B4','365780')
tones('gilt','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('pad','D98A78','EBA795','B26857','E19888','B26857')
tones('hollow','5A2A28','6E3835','401B1B','632F2D','401B1B')
LIT=h('FFC94D'); INK=h('2F2219')
pl=lambda m,s=3: grain(m,s,nails=False)
def X(s,a,w): return a if s>0 else -a-w
def striped(im):
    W,H=im.size; b,g=MAT['cloth'],MAT['gilt']
    for y in range(H):
        for x in range(W): im.putpixel((x,y),(g[1 if x==0 else 0] if y%4==3 else b[2] if x in(0,W-1) else b[1] if y%4==0 else b[0]))
STRIPED={k:striped for k in(*SIDES,'up','down')}
PICTURES=("..#.........#...###..","###.#.....#.#..#...#.",".####.#..#####.#.#.#.","..##.##..#.#.#.#...#.",".#..#.#..#####..###..",".....................","#.#..####...#.....##.","###.#....#.###...####","#.#.#.##.#..#...#.##.",".#...####...#....#..#")
def glyphs(im):
    """What a cat finds worth writing down: a fish, itself, an eye, a hand."""
    pl('sand',5)['east'](im); W,H=im.size
    for y,r in enumerate(PICTURES):
        for x,c in enumerate(r):
            if c=='#' and x+1<W and y+4<H: im.putpixel((x+1,y+4),MAT['sand'][2])
    for x in range(W): im.putpixel((x,2),MAT['sand'][2]); im.putpixel((x,min(H-1,15)),MAT['sand'][2])
def toes(im):
    pl('sand',7)['north'](im); W,H=im.size
    for x in(W//3,2*W//3):
        for y in range(1,H): im.putpixel((x,y),MAT['sand'][2])
def pads(im):
    pl('sand',7)['north'](im); W,H=im.size; c=MAT['pad'][0]
    im.paste(c,(2,H//2,W-2,H-2))
    for x in(1,W//2-1,W-3): im.paste(c,(x,1,x+2,4))
def inner(im):
    pl('sand',4)['north'](im); W,H=im.size; im.paste(MAT['pad'][0],(1,2,W-1,H))
K={'#':INK,'a':h('E0932F'),'k':h('4F78A8'),'w':h('FFF6DE'),'L':LIT}
MOODS={'face':("..................","..................","...#####..#####...","..##aaa#..#aaa##..",".#.#a#a#..#a#a#.#.","#..#a#a#..#a#a#..#","....###....###....","..kk..........kk.."),
 'face_mad':("..................",".##............##.","...####....####...","..##aaa#..#aaa##..",".#.#a#a#..#a#a#.#.","#...###....###...#","..................","..kk..........kk.."),
 'face_wide':("..................","...#####..#####...","..#waaa#..#waaa#..","..#a##a#..#a##a#..",".##a##a#..#a##a##.","#..#aaa#..#aaa#..#","....###....###....","..kk..........kk.."),
 'face_squint':("..................","..................","..#....#..#....#..","....##......##....","..#...#....#...#..",".#..............#.","#................#","..kk..........kk.."),
 'face_dizzy':("..................","..................","...#..#....#..#...","....##......##....","....##......##....","...#..#....#..#...","..................","..kk..........kk.."),
 'face_glad':("..................","..................","....LL......LL....","...L..L....L..L...","..#....#..#....#..",".#..............#.","#................#","..kk..........kk..")}
UP,LOW=13,13                      # how long both parts of a leg are
FEET={'front_left':(-13,-10),'front_right':(13,-10),'back_left':(-13,19),'back_right':(13,19)}
def stone():
    P=PLATE; out=[Bone('root',None,Z),
     Bone('body','root',(0,30,0),[Cube((-13,20,-18),(26,20,20),'sand',{**pl('sand',3),'east':glyphs,'west':glyphs}),Cube((-11,21,1),(22,17,12),'carved',pl('carved',4)),Cube((-9,17.4,-19),(18,12,6),'carved',pl('carved',6))]),
     Bone('hind','body',(0,30,8),[Cube((-13,20,10),(26,19,18),'sand',{**pl('sand',8),'east':glyphs,'west':glyphs}),Cube((-9,18,26),(18,17,4),'carved',pl('carved',5))])]
    for n,(x,z) in FEET.items():
        front=n.startswith('front'); s=1 if x>0 else -1; up_=Cube((x-5,16,z-6),(10,18,12),'sand',pl('sand',9)) if front else Cube((x-5,15,z-8),(10,20,16),'sand',pl('sand',10))
        out+=[Bone('leg_'+n,'body' if front else 'hind',(x,29,z),[up_]),Bone('shin_'+n,'leg_'+n,(x,16,z),[Cube((x-4,3,z-4),(8,15,8),'carved',pl('carved',7)),Cube((x-4.5,5,z-4.5),(9,2,9),'gilt')]),
              Bone('paw_'+n,'shin_'+n,(x,3,z),[Cube((x-(6 if front else 5.5),0,z-9),(12 if front else 11,5,14),'sand',{**pl('sand',7),'north':toes,'down':pads})])]
    out+=[Bone('head','body',(0,36,-16),[Cube((-11,29,-34),(22,17,16),'sand',pl('sand',11)),Cube((-6,29,-38),(12,6,5),'sand',pl('sand',12)),Cube((-2,34,-38.8),(3,2,2),'pad'),
        Cube((-12.5,43.2,-33),(25,4,18),'cloth',STRIPED),*[Cube((X(s,11.5,3),24,-31),(3,21,14),'cloth',STRIPED) for s in(-1,1)],Cube((-12,22,-18),(24,24,3),'cloth',STRIPED),*[Cube((X(s,7,6),15,-22.6),(6,14,3),'cloth',STRIPED) for s in(-1,1)],*[Cube((X(s,6.9,6),14,-22.8),(6,1,3),'gilt') for s in(-1,1)],
        Cube((-12,42.4,-35),(24,3,3),'gilt',pl('gilt',4)),
        # where a king has a snake, a cat has a mouse
        Cube((-1.5,45.2,-36.4),(3,3,4),'gilt'),Cube((-2.6,47.6,-34.6),(2,2,1),'gilt'),Cube((.6,47.6,-34.6),(2,2,1),'gilt')]),
     Bone('jaw','head',(0,30,-33),[Cube((-5,27,-37),(10,2,5),'sand',{**pl('sand',4),'up':lambda im:im.paste(MAT['pad'][0],(0,0,*im.size))})]),Bone('gape','head',(0,29,-33),[Cube((-4.5,28.6,-36.4),(9,1,4),'hollow')]),
     *[Bone(f'ear_{n}','head',(6.5*s,46,-24),[Cube((X(s,3,8),46,-26),(8,4,4),'sand',{**pl('sand',5),'north':inner}),Cube((X(s,4.5,5),50,-25.6),(5,3,3),'sand',{**pl('sand',6),'north':inner})]) for n,s in(('left',-1),('right',1))],
     *[Bone(n,'head',(0,38,-34),[Cube((-9,34.6,round(-34.2-.04*i,2)),(18,8,0),'sand',{'north':(lambda im,r=r:(im.paste(CLEAR,(0,0,*im.size)),grid(im,0,0,r,K)))},['north'])]) for i,(n,r) in enumerate(MOODS.items())],
     *[Bone(f'tail_{i}',f'tail_{i-1}' if i>1 else 'hind',(0,33,28+9*(i-1)),[Cube((-3+.4*(i%2),30,27.4+9*(i-1)),(6 if i<3 else 5,6 if i<3 else 5,10),'sand' if i%2 else 'carved',pl('sand' if i%2 else 'carved',i))]+([Cube((-4,29,64),(8,8,9),'carved',pl('carved',3)),Cube((-3,30,72.6),(6,6,3),'sand')] if i==4 else [])) for i in(1,2,3,4)],
     # The gray: a mask that leaves only the eyes, a collar, a plate over the back.
     Bone('box_1','head',(0,36,-34),[Cube((-8,28.4,-40.4),(16,7,8),'plate',PANEL),*[Cube((X(s,8,5),29,-36.6),(5,14,4),'plate',P) for s in(-1,1)],Cube((-13,41.6,-37),(26,4,4),'plate',P),Cube((-1.5,35,-36.4),(3,7,2),'steel'),*[Cube((X(s,13,2),33,-36),(2,5,10),'steel') for s in(-1,1)],*[Cube((x,30,-41),(1,4,1),'steel') for x in(-4,-1,2)]]),
     Bone('box_2','body',(0,26,-18),[Cube((-16,20,-25.6),(32,7,4),'plate',P),*[Cube((X(s,14.4,4),20,-24),(4,7,10),'plate',P) for s in(-1,1)],Cube((-6,18.6,-27),(12,9,2),'plate',{**P,'north':lambda im:lamp(im,6,3)}),*[Cube((X(s,14,3),26,-19),(3,13,4),'steel') for s in(-1,1)]]),
     Bone('box_3','body',(0,40,0),[Cube((-12,39.4,-13),(24,3,22),'plate',PANEL),Cube((-3,41.8,-14),(6,2,24),'steel'),*[Cube((X(s,10.6,4),29,z),(4,12,5),'steel') for s in(-1,1) for z in(-13,3)],*[Cube((X(s,6,3),42,z),(3,1,3),'steel') for s in(-1,1) for z in(-11,4)]])]
    return out

# ---- Animations ---------------------------------------------------------------------------------------------------------

def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def _x(a,y,z): a=math.radians(a); return y*math.cos(a)-z*math.sin(a),y*math.sin(a)+z*math.cos(a)
def cat(y=0,z=0,p=0,q=0,sc=ON,**feet):
    """The body y and z from where the legs would be straight, its front lifted by p degrees and its hind part turned by q more. feet: name=(z, how high, tilt of the paw),
    from where that foot stands at rest. A leg whose foot is too far away points at it."""
    out={'body':((p,0,0),(0,y,z),sc),'hind':((q,0,0),)}
    for n,(x,fz) in FEET.items():
        dz,up_,tilt=(*feet.get(n,(0,0,0)),0,0,0)[:3]; front=n.startswith('front')
        if front: a,b=_x(p,29-30,fz); hy,hz=30+y+a,z+b; turn=p
        else:
            a,b=_x(q,29-30,fz-8); a,b=_x(p,a,8+b); hy,hz=30+y+a,z+b; turn=p+q
        dy,dd=3+up_-hy,fz+dz-hz; d=min(UP+LOW-.05,max(4,math.hypot(dy,dd))); phi=math.degrees(math.atan2(-dd,-dy)); k=math.degrees(math.acos(d/2/UP))
        th,sh=(phi-k,2*k) if front else (phi+k,-2*k)
        out|={'leg_'+n:((round(th-turn,2),0,0),),'shin_'+n:((round(sh,2),0,0),),'paw_'+n:((round(tilt-th-sh,2),0,0),)}
    return out
def head(x=0,y=0,z=0,pos=Z): return {'head':((x,y,z),pos)}
def ears(x=0,z=0,l=None): return {'ear_left':((x if l is None else l,0,z),),'ear_right':((x,0,-z),)}
def tail(up_=(0,0,0,0),yaw=(0,0,0,0),k=1): return {f'tail_{i+1}':((-u,v,0),None,(k,k,1)) for i,(u,v) in enumerate(zip(up_,yaw))}
def jaw(a): return {'jaw':((-a,0,0),(0,-a*.03,0)),'gape':(None,(0,-a*.03,0),(1,1+a*.13,1) if a else (.9,.01,.9))}
def off(a=0,b=0,c=0,j=0): return {'box_1':((a,0,j),(0,0,-a*.1)),'box_2':((-b,0,-j),),'box_3':((c,0,j),(0,c*.12,0))}
SHUT=jaw(0); REST={**SHUT}
def sit(k=0,y=0,**more):
    return up(cat(-2.6-.25*k,3,20,24,(1+.006*k,1+.01*k,1),front_left=(1,0),front_right=(1,0),back_left=(-11.5,0),back_right=(-11.5,0)),head(-19-.8*k,y,0),tail((-46,2,2,4),(38,52,42,30)))
def stand(y=-4,z=0,p=0,q=0,**f): return cat(y,z,p,q,**f)
LOOSE=('head','jaw','gape','box_1','ear_left','ear_right','tail_1','tail_2','tail_3','tail_4')
def clear(bones,out):
    """Only the paws and the belly carry it (`plant` skips the rest), so the tail and the headcloth are lifted off the floor by themselves."""
    for name,(length,loop,tracks) in out.items():
        if name in('hurt','death'): continue
        for part,ch,axis,by in(('tail_1','rotation',0,-1),('head','position',1,.5)):
            own=[b.n for b in bones if (b.n.startswith('tail') if part=='tail_1' else b.n=='head')]; rest=[b.n for b in bones if b.n not in own]
            old=tracks.setdefault(part,{}).get(ch) or [(0,Z),(length,Z)]; ease={k[0]:k[2:] for k in old}; new=[]
            for t in sorted({k[0] for tr in tracks.values() for ks in tr.values() for k in ks}|{0,length}):
                v=list(_at({part:{ch:old}},part,ch,t,Z)); n=0
                while n<24:
                    tracks[part][ch]=[(0,tuple(v)),(length,tuple(v))]
                    if lowest(bones,tracks,t,rest)>=-.05: break
                    v[axis]+=by; n+=1
                if n==24: v=list(_at({part:{ch:old}},part,ch,t,Z)); print('not clear',name,t,part)
                new.append((t,tuple(round(q,2) for q in v),*ease.get(t,())))
            tracks[part][ch]=new
    return out
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    A('idle',2.4,'loop',[(0,up(sit(0),ears())),(.6,up(sit(1),ears()),S),(.8,up(sit(1),ears(0,0,-6),{'ear_left':((0,50,10),)}),S),(1,up(sit(.6,6),{'ear_left':((0,50,10),)}),S),(1.2,up(sit(0,8),ears(),tail((-46,2,2,10),(38,52,42,46))),S),(1.4,up(sit(.4,8),ears(),tail((-46,2,2,2),(38,52,42,20))),S),(1.8,up(sit(1,2),ears()),S),(2.4,up(sit(0),ears()),S)])
    # A prowl: a foot is on the floor for five eighths of the way, and the other one of its pair half a round later.
    def prowl(t,low,step=13,hi=5):
        def foot(o):
            u=(t+o)%1
            if u<.625: return (-step/2+step*u/.625,0,0)
            v=(u-.625)/.375; return (step/2-step*v,hi*math.sin(math.pi*v),-24*math.sin(math.pi*v))
        w=2*math.pi*t; f=dict(front_left=foot(0),front_right=foot(.5),back_left=foot(.75),back_right=foot(.25))
        g=up(cat(low+.5*math.cos(2*w),0,-3+1.2*math.sin(2*w),4,**f)); r,pos,sc=g['body']; g['body']=((r[0],3*math.sin(w),3*math.sin(w)),pos,sc)
        return up(g,head(3-1.5*math.sin(2*w),-3*math.sin(w),-3*math.sin(w)))
    def walk(name,low,extra,tl):
        A(name,.8,'loop',[(round(.05*i,2),up(prowl(i/16,low),extra,tail(tl,[9*math.sin(2*math.pi*(i/16-.13*j)) for j in range(4)]))) for i in range(17)],[('face_mad' if name=='move' else 'face_wide',0)])
    walk('move',-9,ears(6,0),(-14,8,14,14)); walk('crawl',-13.5,up(ears(50,6),head(-6,0,0,(0,-1.5,0))),(-22,8,8,4))
    lying=up(cat(-19.5,0,0,0,front_left=(-21,0),front_right=(-21,0),back_left=(-9,0),back_right=(-9,0)),head(0),ears(),tail((-14,-4,4,4),(20,40,40,30)))
    A('spawn',1.8,'once',[(0,up(lying,root(sc=(.01,)*3))),(.2,up(lying,root(sc=(1.04,.95,1.04))),Q),(.3,lying,S),*[(round(.5+.05*n,2),up(lying,root((0,0,(-1)**n*1.4)),head(0,0,(-1)**n*7))) for n in range(5)],(1,up(stand(-6),head(-4),ears(20)),OUT),
        # front low, behind high, and every claw out
        (1.3,up(cat(-8,4,-24,10,front_left=(-20,0),front_right=(-20,0),back_left=(3,0),back_right=(3,0)),head(24),jaw(28),ears(40,10),tail((20,14,8,4))),S),(1.45,up(cat(-8,5,-25,10,front_left=(-21,0),front_right=(-21,0),back_left=(3,0),back_right=(3,0)),head(26),jaw(32),ears(44,10),tail((26,14,8,4)))),(1.65,up(stand(),head(-3),ears()),S),(1.8,up(sit(0),ears()),S)],[('face_squint',0),('face_wide',.9),('face_squint',1.15),('face_mad',1.6)])
    see=lambda s=0:up(cat(-5,-1,5,-4,front_right=(-2,7,-30)),head(8,0,s),ears(-14,-4),tail((26,12,-10+4*s,-24),(0,0,6*s,14*s)))
    A('look',1,'once',[(0,up(stand(-7),head(-2),ears())),(.15,see(),Q),(.4,see(5),S),(.6,see(5)),(.8,see(-3),S),(1,up(stand(-7),head(-2),ears()),S)],[('face_wide',0)])
    # Down in front, and the behind has a life of its own.
    def crouch(s,k=1):
        g=up(cat(-17*k,5*k,-3*k,9*k,front_left=(-17*k,0),front_right=(-17*k,0),back_left=(-2*k,0),back_right=(-2*k,0)),head(6*k),ears(24*k,8*k),tail((4*k,6,6,8),(12*s,16*s,18*s,20*s))); g['hind']=((9*k,3*s,5*s),(1.6*s,0,0)); return g
    fly=lambda a,y=0:up(root((a,0,0),(0,y,0)),cat(-3,-3,0,0,front_left=(-24,16,50),front_right=(-24,16,50),back_left=(23,10,-60),back_right=(23,10,-60)),head(4),ears(50,8),tail((8,4,2,0)),jaw(14))
    A('telegraph_pounce',1.1,'hold',[(0,up(stand(-7),ears(),head(-2))),(.1,crouch(0,.4),S),(.2,crouch(0,.8)),(.35,crouch(0),OUT),*[(round(.45+.1*n,2),crouch((-1)**n),S) for n in range(6)],(1.1,crouch(0,1.06),S)],[('face',0),('face_wide',.25)])
    land=up(cat(-15,-3,-10,4,front_left=(-18,0),front_right=(-18,0),back_left=(-6,0),back_right=(-6,0)),head(0),ears(10),tail((24,10,-6,-14)))
    A('attack_pounce',.7,'once',[(0,crouch(0,1.06)),(.05,up(crouch(0,.6),head(14),root(Z,(0,4,0))),IN),(.1,fly(12,3)),(.15,fly(16,5),OUT),(.3,fly(0),S),(.4,up(fly(-14),jaw(8)),S),(.45,land,IN),(.55,up(cat(-8,0,-3,2),head(-4),ears(0),tail((0,8,8,8))),S),(.7,up(stand(-7),ears(),head(-2)),S)],[('face_wide',0),('face_mad',.4)])
    # One paw. The right one goes across the front, from its right to its left.
    def paw(p,reach,turn,out,lean,yaw,y=-6,duck=0):
        g=up(cat(y,1,p,-p*.7,back_left=(-2,0),back_right=(2,0)),head(-p*.6+16*duck,-yaw*.4,-lean,(0,3*duck,3*duck)),ears(14)); g['body']=((p,yaw,lean),*g['body'][1:]); g['hind']=((-p*.7,-yaw*.8,-lean),); g['leg_front_right']=((reach,turn,out),); g['shin_front_right']=((28 if out>0 else 10,0,0),); g['paw_front_right']=((-34,0,0),); return g
    wind=lambda s=0:up(paw(10,64+s,-20,34,-7,-20),tail((10,14,6,-10),(-14,-14,-10+4*s,-6)))
    A('telegraph_swipe',.7,'hold',[(0,up(stand(-7),ears(),head(-2))),(.35,wind(),OUT),(.5,wind(4),S),(.6,wind(-2),S),(.7,wind(3),S)],[('face',0),('face_mad',.15)])
    A('attack_swipe',.5,'once',[(0,wind(3)),(.05,up(paw(4,72,-30,24,-3,-8,-8,.7),tail((6,10,6,0),(-6,-6,-4,0))),IN),(.1,up(paw(-3,64,6,0,3,12,-9,1),jaw(16),tail((4,8,6,4),(10,10,8,6)))),(.15,up(paw(-5,62,34,-10,8,26,-9,1),jaw(18),tail((4,8,6,4),(18,18,14,10))),Q),(.3,up(paw(-3,56,26,-4,4,14,-8,.8),tail((4,8,6,4),(10,10,8,6))),S),(.4,up(stand(-7,front_right=(-6,3,-10)),head(-2),ears(6),tail((2,4,3,2),(5,5,4,3)))),(.5,up(stand(-7),ears(),head(-2)),S)],[('face_mad',0)])
    # It comes from very far down.
    heave=lambda k,j=0:up(cat(-9-3*k,2*k,3-9*k,-4+15*k,(1+.05*k,1+.02*k,1-.04*k),front_left=(-5,0),front_right=(-5,0),back_left=(-5,0),back_right=(-5,0)),head(-16+4*k-j*.4,0,0,(0,-2*k,-3*k)),jaw(j),ears(30+12*k,8),tail((-10,4,4,4)))
    A('telegraph_ball',1,'hold',[(0,up(stand(-7),ears(),head(-2))),(.15,heave(0),S),(.3,heave(1,14),IN),(.4,heave(-.1,4),S),(.55,heave(1.2,20),IN),(.65,heave(-.1,5),S),(.8,heave(1.4,26),IN),(1,up(heave(-.5,0),head(10),cat(-6,4,10,-8,(1.06,1.03,.97),front_left=(-3,0),front_right=(-3,0))),S)],[('face',0),('face_squint',.2),('face_wide',.85)])
    A('attack_ball',.5,'once',[(0,up(heave(-.5,0),head(10),cat(-6,4,10,-8,(1.06,1.03,.97),front_left=(-3,0),front_right=(-3,0)))),(.05,up(heave(1.4,30)),IN),(.1,up(cat(-10,-5,-8,6,(.96,.98,1.05),front_left=(-7,0),front_right=(-7,0)),head(6,0,0,(0,-1,-4)),jaw(44),ears(56,8),tail((20,6,0,-6)))),(.25,up(cat(-9,-3,-5,3,front_left=(-5,0),front_right=(-5,0)),head(-2),jaw(20),ears(30,6),tail((10,6,2,0))),S),(.35,up(cat(-8,0,0,0),head(-8,0,8),jaw(10),ears(10)),S),(.5,up(stand(-7),ears(),head(-2)),S)],[('face_squint',0),('face',.35)])
    y_=lambda s:up(cat(-4,0,8*s,-4*s,front_left=(-15,12+3*s,30),front_right=(-15,12-3*s,30),back_left=(12,8-3*s,-30),back_right=(12,8+3*s,-30)),jaw(34),head(12),ears(-20,-12))
    # The gate comes down.
    def scrab(t,k=1):
        """On its belly. The feet run and get nowhere, the hind ones show their pads."""
        w=2*math.pi*t; f=lambda o:max(0,math.sin(w+o))
        g=cat(-19.5+.5*math.sin(2*w),-2*k+1.2*math.sin(w),0,0,front_left=(-20+4*math.cos(w),4*f(0)),front_right=(-20-4*math.cos(w),4*f(math.pi)),back_left=(9+7*math.cos(w+2),1+5*f(2),-50),back_right=(9-7*math.cos(w+2),1+5*f(2+math.pi),-50)); g['hind']=((0,0,4*math.sin(w)),)
        return up(g,head(4+3*math.sin(2*w),8*math.sin(w),5*math.sin(w)),ears(36,14),tail((-22,6,8,6),(0,0,0,0)))
    hold=scrab(0)
    A('yanked',.7,'hold',[(0,up(cat(-13.5,0,-3,4),head(-3),ears(50,6),tail((-22,8,8,4)))),(.05,up(cat(-14,0,-3,2,(1.05,.93,1.05)),head(8),ears(-10,-8),tail((-30,6,10,8))),Q),(.2,up(root(Z,(0,17,0)),y_(1),tail((-72,-4,20,30))),Q),(.3,up(root(Z,(0,18,0)),y_(-1),tail((-74,-4,20,30)))),(.4,up(root(Z,(0,14,0)),y_(1),tail((-68,-4,20,28)))),(.55,up(cat(-20,-2,0,0,(1.06,.92,1.06),front_left=(-20,0),front_right=(-20,0),back_left=(12,1,-50),back_right=(12,1,-50)),head(-4),ears(40,16),tail((-22,6,8,6))),IN),(.7,hold,S)],[('face_wide',0),('face_dizzy',.5)])
    A('stunned',2,'loop',[(round(.1*i,2),scrab(2*i/20)) for i in range(21)],[('face_dizzy',0)])
    burst=lambda k:up(root((4*k,0,0),(0,12*k,0)),cat(-6,0,6*k,0,(1.05,1.05,1.05),front_left=(-14,10,20),front_right=(-14,10,20),back_left=(10,4,-20),back_right=(10,4,-20)),head(12),ears(-10,-10),tail((10,14,10,6)),jaw(26))
    A('break',1.5,'once',[(0,hold),*[(round(.05*n,2),up(scrab(n/14),off(n*.5,n*.4,n*.35,(-1)**n*n/5))) for n in range(1,20)],(1,up(burst(1),off(40,30,30)),Q),(1.05,up(burst(.95),off())),(1.25,up(cat(-13,0,-4,4,(1.05,.93,1.05),front_left=(-6,0),front_right=(-6,0)),head(4),ears(30,8),tail((14,10,4,0))),IN),(1.5,up(sit(0),ears()),S)],[('face_dizzy',0),('face_wide',.95),('face_mad',1.3)])
    def shake(s,k=1):
        g=up(cat(-6),head(0,0,-26*s*k),ears(0),{'ear_left':((0,0,40*s*k),),'ear_right':((0,0,40*s*k),)},tail((0,4,4,4),(-20*s*k,-14*s*k,10*s*k,16*s*k))); g['body']=((0,0,14*s*k),*g['body'][1:]); g['hind']=((0,0,-20*s*k),); return g
    # On its back, paws in the air. The headcloth is a good pillow.
    def rolled(s,k=0):
        g=up(root((-7,0,180),(0,40,0)),cat(-4,0,0,0,(1+.012*k,1-.015*k,1),front_left=(-7+3*s,9+4*s,-60),front_right=(-7-3*s,9-4*s,-60),back_left=(5-3*s,8-3*s,-50),back_right=(5+3*s,8+3*s,-50)),head(-14,9*s,8*s,(0,-3,0)),ears(84,10),tail((-4,-6,-8,-8),(16*s,18*s,20*s,22*s))); g['body']=((0,0,7*s),*g['body'][1:]); g['hind']=((0,0,-9*s),); return g
    yawn=up(cat(-5,3,16,18,front_left=(-3,0),front_right=(-3,0),back_left=(-11,0),back_right=(-11,0)),head(6),jaw(46),ears(50,10),tail((-36,4,4,4),(30,40,36,26)))
    A('freed',4,'once',[(0,up(sit(0),ears())),(.25,up(cat(-6),head(-6),ears()),S),*[(round(.4+.1*n,2),shake((-1)**n,min(1,(8-n)/5)),S) for n in range(8)],(1.3,up(cat(-6),head(0),ears()),S),(1.6,up(yawn,jaw(8)),S),(1.95,yawn,S),(2.25,up(yawn,head(9),jaw(50))),(2.45,up(sit(0),jaw(0),ears()),S),
        # and over
        (2.75,up(lying,head(6)),S),(3.1,up(rolled(0),root((0,0,95),(-16,14,0)),head(-6)),S),(3.25,up(rolled(0),root((-4,0,140),(-10,37,0)),head(-10))),(3.4,up(rolled(0),root((-7,0,184),(0,40,0))),S),(3.7,rolled(.6),S),(4,rolled(0),S)],[('face',0),('face_squint',.35),('face_wide',1.2),('face_squint',1.5),('face_glad',2.4)])
    A('happy',2,'loop',[(round(.25*i,2),rolled(math.sin(math.pi*i/4),i%2),S) for i in range(9)],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=whole(stone()); deliver_big('sphinx',b,clear(b,plant(b,moves(),leave=('death','hurt'),skip=LOOSE)),[4.5,3.4,1.7],(512,512),lit=(LIT,))
