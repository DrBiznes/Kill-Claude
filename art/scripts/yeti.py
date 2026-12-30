"""The Yeti, the miniboss at the top of Cold Storage's lighthouse, 2.2 x 3.4.

    python3 art/scripts/yeti.py      needs Pillow

Writes the .bbmodel, the textures, and geometry and animations (boss_kit.deliver). Blockbench's signs: +x leans back or
swings an arm forward, the yeti's own left is -X, front -Z.
"""
import boss_kit
from boss_kit import *

tones('yfur','E9E6DC','F7F5EC','BDBEBE','F4F2E9','B4B8BE')
tones('yskin','8EA3B8','AABDCE','667A92','9DB1C4','5F728A')
tones('yscarf','B7362F','D6574A','82211F','C4443A','741C1C')
tones('yhorn','8D8172','B0A595','655B50','A29787','5B5249')
tones('ysnow','DCEAF2','F1F8FB','ADC6D8','EBF5F9','A3BCD0')
INK,GUM,TOOTH,SOCK,CHEEK=h('1E2430'),h('5A3440'),h('E4DCC4'),h('718799'),h('B98FA0')

def mix(a,b,k): return tuple(round(a[i]+(b[i]-a[i])*k) for i in range(3))+(255,)
LIGHT,BASE,SHADE,DEEP=h('F8F6ED'),h('E9E6DC'),h('CFCDC8'),h('AFB2B8')

def shag(seed,low=0.0,dim=0.0,edge=.12):
    """Fur: rows of hanging tufts, each lit at its root and shaded under its tip; the face grows darker downwards."""
    def f(im):
        W,H=im.size
        for y in range(H):
            for x in range(W):
                off=noise(x//2,0,seed)%5+(x%2)
                row,k=divmod(y+off,5)
                c=[LIGHT,BASE,BASE,BASE,SHADE][k]
                if k==3 and x%2: c=SHADE
                if k==4 and noise(x//2,row,seed)<34: c=DEEP
                if noise(x,y,seed+7)<5: c=LIGHT
                t=max(0.0,y/max(H-1,1)-.45)*1.8*low+dim
                if x in(0,W-1): t+=edge
                im.putpixel((x,y),mix(c,h('9BA3B1'),min(t,.75)))
    return f
def furry(seed,low=.3,down=.45,dim=0.0,edge=.12):
    top=shag(seed,0,dim*.3,edge); side=shag(seed+1,low,dim,edge); under=shag(seed+2,0,down,edge)
    return {'up':top,'down':under,'north':side,'south':side,'east':side,'west':side}
def fringe(seed):
    """A ragged edge of fur, clear between the points."""
    base=shag(seed)
    def f(im):
        base(im); W,H=im.size
        for x in range(W):
            n=[1,3,4,2,0][(x+noise(x//5,0,seed))%5]
            for y in range(H):
                if y>n+max(H-5,0): im.putpixel((x,y),CLEAR)
                elif y==n+max(H-5,0): im.putpixel((x,y),SHADE)
    return {'north':f,'south':f}

def tummy(seed):
    """The front of the belly: a smooth cream patch in the shag."""
    base=shag(seed,.4)
    def f(im):
        base(im); W,H=im.size
        for y in range(H):
            for x in range(W):
                d=((x-(W-1)/2)/(W*.36))**2+((y-H*.62)/(H*.36))**2
                if d<1:
                    c=h('EFE3CE') if d<.72 else h('DDD2C0')
                    if (x+y*3)%7==0 and y%3==0: c=h('D5C8B2')
                    if d<.3 and y<H*.62: c=h('F5ECDA')
                    im.putpixel((x,y),c)
    return f

def knit(stripe=False):
    def f(im):
        W,H=im.size; b,l,d=MAT['yscarf'][:3]
        for y in range(H):
            for x in range(W):
                c=d if x%3==2 else l if (x%3==0 and y%2==0) else b
                if stripe and H-6<=y<=H-4: c=h('E8D9B8') if x%3!=2 else h('C9B891')
                if y==H-1: c=d
                im.putpixel((x,y),c)
    return {k:f for k in ALL}
def tassels(im):
    W,H=im.size
    for x in range(W):
        for y in range(H): im.putpixel((x,y),CLEAR if x%2 else MAT['yscarf'][0 if y<H-1 else 2])

def leather(seed):
    b,l,d=MAT['yskin'][:3]
    def f(im):
        W,H=im.size
        for y in range(1,H-1):
            for x in range(1,W-1):
                n=noise(x,y,seed)
                if n<10: im.putpixel((x,y),mix(b,d,.55))
                elif n>88: im.putpixel((x,y),mix(b,l,.6))
    return {k:f for k in ALL}
def toes(seed,count):
    """The front of a hand or foot: grooves between the digits, a pale nail on each."""
    skin=leather(seed)['north']
    def f(im):
        skin(im); W,H=im.size; step=W/count
        for i in range(count):
            a=round(i*step); z=round((i+1)*step)
            if i: [im.putpixel((a,y),MAT['yskin'][2]) for y in range(H//3,H)]
            im.paste(h('D3DEE6'),(a+1,H-2,max(a+2,z-1),H-1))
    return {**leather(seed),'north':f}

def face(im):
    W,H=im.size   # 12 by 11
    leather(3)['north'](im)
    KY={'i':INK,'s':SOCK,'w':COLD,'g':GUM,'t':TOOTH,'c':CHEEK,'d':MAT['yskin'][2],'l':MAT['yskin'][1]}
    grid(im,0,0,[
        "dd........dd",
        "d.ssss.ssss.",
        "..swis.swis.",
        "..siis.siis.",
        "...ss...ss..",
        ".cc.llll.cc.",
        ".....dd.....",
        ".i........i.",
        "..itggggti..",
        "...iiiiii...",
        "............"],KY)
def horn_rings(im):
    W,H=im.size
    for y in range(1,H,2):
        for x in range(W): im.putpixel((x,y),MAT['yhorn'][2])
def packed(seed):
    def f(im):
        W,H=im.size
        for y in range(H):
            for x in range(W):
                n=noise(x//2,y//2,seed); c=MAT['ysnow'][0]
                if n<24: c=MAT['ysnow'][2]
                elif n>72: c=MAT['ysnow'][1]
                if x+y>(W+H)*.68: c=mix(c,h('7E9CB8'),.35)
                if x in(0,W-1) and y in(0,H-1): c=CLEAR
                im.putpixel((x,y),c)
    return {k:f for k in ALL}

def pair(n,parent,piv,s,cubes):
    """cubes: (x from the middle outwards, y, z, size, stuff, paint). Both sides share their places in the texture."""
    return Bone(n,parent,(piv[0]*s,piv[1],piv[2]),[Cube((x if s>0 else -x-sz[0],y,z),sz,m,p,f) for x,y,z,sz,m,p,f in cubes])

def yeti():
    ARM=[(10,25,-5,(8,15,9),'yfur',furry(11,.2,dim=.1,edge=.3),None),
         (9.5,7,-6,(9,19,10),'yfur',furry(21,.45,dim=.1,edge=.3),None),
         (9,0,-7,(10,8,11),'yskin',toes(5,3),None),
         (9.5,8,-6.3,(9,5,0),'yfur',fringe(31),['north','south'])]
    LEG=[(1.5,3,-5,(8,10,11),'yfur',furry(41,.6,dim=.08),None),
         (1,0,-10,(9,4,14),'yskin',toes(9,3),None)]
    front=fringe(51)
    return [Bone('root',None,Z),
     pair('leg_left','root',(5,12,0),-1,LEG),pair('leg_right','root',(5,12,0),1,LEG),
     Bone('body','root',(0,12,0),[
        Cube((-9,11,-9),(18,17,16),'yfur',{**furry(61,.4),'north':tummy(62)}),
        Cube((-12,27,-10),(24,13,17),'yfur',furry(71,.2)),
        Cube((-10,39,-6),(20,6,13),'yfur',furry(81,0)),
        Cube((-11,23,-10.1),(22,6,0),'yfur',front,['north','south']),
        Cube((-9,11,7.1),(18,5,0),'yfur',fringe(53),['north','south'])]),
     Bone('head','body',(0,38,-8),[
        Cube((-7,35,-15),(14,13,11),'yfur',furry(91,.15)),
        Cube((-6,35.5,-15.6),(12,11,1),'yskin',{**leather(3),'north':face}),
        Cube((-7,46,-16.2),(14,3,3),'yfur',furry(101,.2)),
        Cube((-4,48,-13),(8,2,7),'yfur',furry(111,0)),
        Cube((-10,45,-12),(4,4,3),'yhorn',{k:horn_rings for k in SIDES}),Cube((6,45,-12),(4,4,3),'yhorn',{k:horn_rings for k in SIDES}),
        Cube((-10,49,-12),(3,4,3),'yhorn'),Cube((7,49,-12),(3,4,3),'yhorn')]),
     Bone('scarf','body',(0,35,-10),[
        Cube((-10,31.5,-13),(20,4,4),'yscarf',knit()),
        Cube((-10,33,-9.5),(3,4,7),'yscarf',knit()),Cube((7,33,-9.5),(3,4,7),'yscarf',knit()),
        Cube((3,18,-13.5),(6,14,2),'yscarf',knit(True)),
        Cube((3,15,-12.6),(6,3,0),'yscarf',{'north':tassels,'south':tassels},['north','south'])]),
     pair('arm_left','body',(13,37,-1),-1,ARM),pair('arm_right','body',(13,37,-1),1,ARM),
     Bone('snowball','arm_right',(14,-1,-8),[Cube((9,-6,-13),(10,10,10),'ysnow',packed(13))])]

def layout(bones,size):
    """Box UV, but only the faces themselves take room: the two empty corners of each net are used by other boxes."""
    WW,HH=size; used=set(); seen={}
    def cells(c,u,v):
        c.uv=(u,v)
        return [(i,j) for f,(x,y,w,k) in places(c).items() if not c.faces or f in c.faces for i in range(x,x+w) for j in range(y,y+k)]
    for c in sorted((c for b in bones for c in b.c),key=lambda c:(-(c.sz[1]+c.sz[2]),-c.sz[0])):
        k=(tuple(c.sz),c.mat,tuple(sorted((f,id(p)) for f,p in c.paint.items())),tuple(c.faces or ()))
        if k in seen: c.uv=seen[k]; continue
        for v,u in ((v,u) for v in range(HH) for u in range(WW)):
            got=cells(c,u,v)
            if all(i<WW and j<HH and (i,j) not in used for i,j in got): break
        else: raise SystemExit(f'no room in the texture for {c.sz}')
        used.update(got); seen[k]=(u,v)
boss_kit.layout=layout

# ---- Animations ---------------------------------------------------------------------------------------------------------

NONE=[(None,0)]
def moves():
    M=Moves((),{'snowball':(None,None,OFF)})
    def A(name,length,loop,keys): M.add(name,length,loop,keys,NONE)
    B=lambda rot=Z,pos=Z,sc=ON:{'body':(rot,pos,sc)}
    H=lambda rot=Z,pos=Z:{'head':(rot,pos)}
    R=lambda rot=Z,pos=Z,sc=ON:{'root':(rot,pos,sc)}
    SC=lambda rot=Z:{'scarf':(rot,)}
    def leg(side,fwd=0,pos=Z,out=0): return {f'leg_{side}':((fwd,0,out if side=='right' else -out),pos)}
    def legs(fwd=0,pos=Z,out=0): return up(leg('left',fwd,pos,out),leg('right',fwd,pos,out))
    ball=lambda s: {'snowball':(None,None,s)}

    breath=up(B((0,0,0),(0,.6,0),(1.03,1.03,1.04)),arms(2,4),H((-2,0,0),(0,.3,0)),SC((-3,0,0)))
    A('idle',2,'loop',[(0,arms(0,1)),(1,breath,S),(2,arms(0,1),S)])

    def step(s): return up(B((-7,4*s,4*s),(0,2,0)),H((3,-3*s,-3*s)),leg('left',22*s,(0,.8 if s>0 else 2.8,0)),leg('right',-22*s,(0,2.8 if s>0 else .8,0)),
                           arm('left',-18*s+7,4),arm('right',18*s+7,4),SC((5,0,4*s)))
    def passing(s): return up(B((-9,0,0),(0,3.2,0)),H((2,0,0)),leg('left',0,(0,3 if s<0 else 0,0)),leg('right',0,(0,3 if s>0 else 0,0)),arms(8,7),SC((-6,0,0)))
    A('move',1,'loop',[(0,step(1)),(.25,passing(1),S),(.5,step(-1),S),(.75,passing(-1),S),(1,step(1),S)])

    def shake(k): return up(R(),B((-6,7*k,9*k)),H((0,-22*k,-8*k)),arm('left',10,16+10*k),arm('right',10,16-10*k),SC((0,0,12*k)))
    A('spawn',.8,'hold',[(0,up(R(pos=(0,-40,0)),B((-22,0,0)),arms(40,10),H((-18,0,0)))),
        (.4,up(R(pos=(0,3,0),sc=(.96,1.05,.96)),B((8,0,0)),arms(70,40),H((14,0,0))),OUT),
        (.5,up(R(sc=(1.05,.94,1.05)),shake(1)),IN),(.55,shake(-1),S),(.6,shake(.7),S),(.65,shake(-.5),S),(.7,shake(.3),S),(.8,{},S)])

    A('hurt',.25,'once',[(0,{}),(.05,R((5,0,3),sc=(1.05,.95,1.05)),Q),(.15,R((-2,0,-1.5),sc=(.98,1.02,.98)),S),(.25,{},S)])

    fallen=up(R((88,0,0),(0,10,0)),arms(150,30),legs(-10,out=6),H((20,0,0)))
    A('death',.6,'hold',[(0,{}),(.1,up(R((-6,0,0)),B((10,0,0)),arms(50,30),H((18,0,0))),Q),(.35,fallen,IN),
        (.42,up(fallen,R((82,0,0),(0,11,0))),Q),(.6,up(fallen,R((90,0,0),(0,-10,0),(1,1,1))),IN)])

    reared=up(B((16,0,0),(0,3,0),(1.03,1.04,1)),arms(172,12),H((12,0,0)),legs(0),SC((-8,0,0)))
    A('telegraph_pound',1,'hold',[(0,{}),(.2,up(B((-12,0,0),(0,-2,0)),arms(30,14),H((-6,0,0))),S),(.65,reared,OUT),
        (.8,up(reared,B((19,0,0),(0,3.4,0),(1.04,1.05,1))),S),(1,up(reared,arms(178,12)),S)])
    smash=up(B((-34,0,0),(0,-3,0)),arms(82,9),H((22,0,0)),legs(0,out=5),SC((28,0,0)))
    A('attack_pound',1,'once',[(0,up(reared,arms(178,12))),(.15,smash,IN),(.25,up(smash,B((-31,0,0),(0,-2.4,0)),arms(79,10),SC((12,0,0))),Q),
        (.3,up(smash,arms(81,9)),S),(.6,up(smash,H((16,0,0)),SC((18,0,0))),S),(1,{},S)])

    wound=up(B((12,-26,0)),arm('right',206,24),arm('left',62,22),H((-4,20,0)),leg('left',16),leg('right',-12),SC((-4,0,0)),ball(ON))
    M.add('telegraph_throw',.9,'hold',[(0,{}),(.45,up(wound,arm('right',196,22)),OUT),(.75,up(wound,B((14,-30,0)),arm('right',214,26)),S),(.9,wound,S)],
        NONE,{'snowball':{'scale':[(0,ON),(.9,ON)]}})
    flung=up(B((-18,16,0),(0,-1,0)),arm('right',96,6),arm('left',-10,26),H((8,-10,0)),leg('left',16),leg('right',-12),SC((20,0,0)),ball(OFF))
    A('attack_throw',.6,'once',[(0,wound),(.05,up(B((-4,-4,0)),arm('right',160,14),arm('left',30,24),ball(ON),leg('left',16),leg('right',-12)),IN),
        (.1,flung,Q),(.25,up(flung,B((-26,26,0),(0,-2,0)),arm('right',58,-2),arm('left',-20,24)),OUT),(.6,{},S)])

    fours=up(B((-46,0,0),(0,0,0)),arms(96,17),H((26,0,0),(0,-2,0)),SC((34,0,0)),leg('left',-6,out=6),leg('right',8,out=6))
    def paw(a,y): return up(fours,leg('left',a,(0,y,0),6))
    A('telegraph_charge',1,'hold',[(0,{}),(.3,fours,OUT),(.4,paw(20,2),S),(.5,paw(-34,1),IN),(.62,paw(22,3),S),(.72,paw(-36,1),IN),
        (.85,up(paw(-10,0),B((-48,0,0),(0,-1,1.5)),H((30,0,0),(0,-2,0))),S),(1,up(paw(-10,0),B((-48,0,0),(0,-1,2)),H((30,0,0),(0,-2,0))),S)])
    reach=up(R(pos=(0,2,0)),B((-38,0,0),(0,0,0)),arms(112,7),legs(-38,(0,1,0),6),H((20,0,0)),SC((50,0,0)))
    plant=up(R(),B((-50,0,0),(0,0,0)),arms(99,17),legs(2,out=6),H((30,0,0),(0,-1,0)),SC((36,0,0)))
    push=up(R(pos=(0,9,0)),B((-56,0,0),(0,0,0)),arms(74,9),legs(36,(0,2,0),6),H((34,0,0)),SC((44,0,0)))
    tuck=up(R(pos=(0,6,0)),B((-44,0,0),(0,0,0)),arms(80,14),legs(-6,(0,3,0),7),H((24,0,0)),SC((62,0,0)))
    A('attack_charge',.5,'loop',[(0,reach),(.15,plant,IN),(.25,push,S),(.35,tuck,S),(.5,reach,S)])

    def slump(p,lx,lz):   # p: how far the breath is in
        return up(B((10,0,2*lz),(0,-6,0),(1+.05*p,1+.03*p,1+.07*p)),legs(84,(0,-6,0),14),
                  arm('left',27,30-3*p),arm('right',27,30-3*p),H((lx,6*lz,13*lz),(0,-1+p,0)),SC((4+5*p,0,0)))
    A('winded',2,'loop',[(0,slump(0,-14,1)),(.25,slump(1,-8,.8),S),(.5,slump(0,-12,.3),S),(.75,slump(1,-4,-.4),S),
        (1,slump(0,-14,-1),S),(1.25,slump(1,-8,-.8),S),(1.5,slump(0,-12,-.3),S),(1.75,slump(1,-4,.4),S),(2,slump(0,-14,1),S)])
    return M.out

if __name__=='__main__': deliver('yeti',yeti(),moves(),[4,4.5,1.75],(128,128))
