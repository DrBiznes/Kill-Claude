"""The locals of the layers (docs/LOCALS.md 1 and 5): cottager, ninepin, flurry, bottling, dog_ear. Three paints each, one geometry.

    python3 art/scripts/townsfolk.py [name ...]      needs Pillow

They share their moves. What is different about each (where the shoulders are, how it hides) stands beside its shape.
Code shows one of the hold_ bones, or none, and the apron on whoever keeps the shop.
"""
import sys
from mecha_kit import *

tones('cream','F0E6D0','FBF6EA','CDBFA6','F5EEDF','CDBFA6')
tones('timber','7A5230','9A6E46','553820','8A6038','553820')
tones('straw','D9B45A','F0D488','AE8838','E4C470','AE8838')
tones('tin','8F9CA4','BAC5CB','65727A','A4B0B7','65727A')
tones('gilt','D9A23C','F6D07A','A3731F','E8B850','A3731F')
tones('cloth','6E8F5E','8FB07C','4F6B42','7E9F6C','4F6B42')
tones('boot','5A4030','7A5A46','3E2B20','6A4C3A','3E2B20')
tones('brick','9C6250','BC8370','744436','AC725E','744436')
tones('snow','EAF1F6','FFFFFF','C4D3DF','F8FBFD','B4C6D4')
tones('twig','6B4A32','8A6448','4A3220','7A563C','4A3220')
tones('carrot','E8853A','FBA864','B8611F','F0954C','B8611F')
tones('oak','C79A5E','E2BE88','9A7240','D4AA70','9A7240')
tones('corky','C9A070','E0BF94','9E7848','D6B082','9E7848')
tones('paper','F2E8CC','FFFAEA','CFC09A','F9F1DC','CFC09A')
tones('pencil','5C5A60','7C7A82','3E3C42','6A686E','3E3C42')
tones('sheet','FAF4E2','FFFFFF','D8CDAF','FFFBEE','C9BC9A')
def paints(*rows): return [tuple(h(x) for x in r) for r in rows]
def lazy(name,seed,**k): return {f:(lambda im,f=f:grain(name,seed,nails=False,**k)[f](im)) for f in ALL}
def speck(name,seed,low=18,high=88):
    def f(im):
        b,l,d,_,_=MAT[name]; W,H=im.size
        for x in range(W):
            for y in range(H):
                n=noise(x,y,seed)
                if n<low: im.putpixel((x,y),tuple(round(b[i]*.6+d[i]*.4) for i in range(3))+(255,))
                elif n>high: im.putpixel((x,y),l)
    return f
def limbs(side,x,y,up_,hand,w=2,long=3,seed=1):
    """An arm: a sleeve and a hand. Shoulder at (x, y)."""
    s=1 if side=='right' else -1; X=lambda a,k: a if s>0 else -a-k
    return Bone(f'arm_{side}','body',(s*x,y,0),[Cube((X(x-.5,w),y-long+1,-w/2),(w,long,w),up_),Cube((X(x-.7,w),y-long-1,-w/2-.1),(w,2,w),hand)])
def leg(side,x,mat,shoe,top=4):
    s=1 if side=='right' else -1
    return Bone(f'leg_{side}','root',(s*x,top,0),[Cube((s*x-1,1,-1),(2,top-1,2),mat),Cube((s*x-1.5,0,-2.4),(3,2,4),shoe)])
def things(x,y):
    """What they hold, drawn as it hangs from the hand. x, y: the hand."""
    def b(n,c): return Bone(f'hold_{n}','arm_right',(x,y,0),c)
    return [b('broom',[Cube((x-.5,3,-2),(1,11,1),'timber'),Cube((x-1.5,2,-2.5),(3,1,2),'cloth'),Cube((x-2,-1,-2.5),(4,3,2),'straw',{f:(lambda im:[im.putpixel((i,j),MAT['straw'][2]) for i in range(0,im.size[0],2) for j in range(im.size[1]) if (i//2+j)%3]) for f in SIDES4})]),
        b('can',[Cube((x-1.5,y-5,-3),(3,4,4),'tin'),Cube((x-.5,y-4,-5),(1,1,2),'tin'),Cube((x-.5,y-3,-6.5),(1,2,2),'tin'),Cube((x-1,y-1.6,-7),(2,1,2),'tin'),Cube((x-.5,y-1,-2.5),(1,1,3),'timber')]),
        b('spade',[Cube((x-.5,3,-2),(1,10,1),'timber'),Cube((x-1.5,13,-2),(3,1,1),'timber'),Cube((x-1.5,-1,-2),(3,4,1),'tin')]),
        b('glass',[Cube((x-1,y-1,-2),(2,2,3),'timber'),Cube((x-1.5,y-1.5,-5),(3,3,3),'gilt',{'north':lambda im:im.paste(h('8FC7E8'),(1,1,2,2))})])]
def apron(w,y,k,z):
    def f(im):
        W,H=im.size
        for x in range(1,W-1): im.putpixel((x,H-1),MAT['cream'][0])
        im.paste(MAT['cloth'][2],(W//2-1,H//2,W//2+2,H//2+2))
    return Bone('apron','body',(0,y+k,z),[Cube((-w/2,y,z-.6),(w,k,1),'cloth',{'north':f}),Cube((-w/2-1.4,y+k-1,z-.4),(w+3,1,int(-2*z+1)),'cloth')])
def dots(size,eyes,mouth=(),cheeks=(),shine=True):
    """A face as pixels on the front of a box: (x, y, w, h) from the top left."""
    def f(im):
        for x,y,w,k in eyes:
            im.paste(DARK,(x,y,x+w,y+k))
            if shine and k>1: im.putpixel((x+w-1,y),WHITE)
        for x,y in mouth: im.putpixel((x,y),DARK)
        for x,y in cheeks: im.putpixel((x,y),h('E79A86'))
    return f
def two(*fs): return lambda im:[f(im) for f in fs]

# ---- The four -------------------------------------------------------------------------------------------------------------

def cottager():
    """A house that has pulled its roof over its ears."""
    def wall(im):
        speck('cream',3,10,200)(im); W,H=im.size; m=MAT['timber']
        im.paste(m[0],(0,H-1,W,H)); [im.putpixel((x,y),m[0]) for x in(0,W-1) for y in range(H)]
    def front(im):
        wall(im)
        for x in(1,6):   # two round windows, somebody is in
            im.paste(MAT['timber'][0],(x,1,x+4,5)); im.paste(DARK,(x+1,2,x+3,4)); im.putpixel((x+2,2),WHITE)
            for q in((x,1),(x+3,1),(x,4),(x+3,4)): im.putpixel(q,MAT['cream'][0])
        im.paste(MAT['brick'][2],(4,5,7,8)); im.paste(h('C0452F'),(4,6,7,8)); im.putpixel((6,7),MAT['gilt'][1])
    def tiles_(im):
        W,H=im.size; b,l,d,_,_=MAT['v']
        for x in range(W):
            for y in range(H):
                r=(y+1)//2; im.putpixel((x,y),d if (x+r*2)%4==0 else l if noise(x//2,r,5)>78 else b)
    T=same(tiles_); G={**T,'east':two(speck('timber',2)),'west':two(speck('timber',2))}
    return [Bone('root',None,Z),leg('left',2.5,'cream','boot',3),leg('right',2.5,'cream','boot',3),
        Bone('body','root',(0,3,0),[Cube((-5.5,2.8,-4),(11,8,8),'cream',{**same(wall),'north':front}),Cube((-6,2.4,-4.5),(12,1,9),'timber')]),
        limbs('left',5.5,8,'cream','brick'),limbs('right',5.5,8,'cream','brick'),apron(5,3,3,-4),
        Bone('roof','body',(0,10,0),[Cube((-8,9.8,-7),(16,2,14),'v',G),Cube((-7.5,11.6,-5.5),(15,2,11),'v',G),Cube((-7,13.4,-4),(14,2,8),'v',G),Cube((-6.5,15.2,-2),(13,2,4),'v',G),Cube((3,14,.5),(3,6,3),'brick',{f:(lambda im:[im.putpixel((x,y),MAT['brick'][2]) for x in range(im.size[0]) for y in range(im.size[1]) if y%2 and (x+y//2)%2]) for f in SIDES4}),Cube((2.5,19,0),(4,1,4),'brick',{'up':lambda im:im.paste(S1,(1,1,3,3))})]),
        *things(6.3,4)]
def ninepin():
    """Turned from one piece of wood: a foot, a belly, a neck, a head."""
    def band(im): W,H=im.size; im.paste(MAT['v'][0],(0,0,W,H)); im.paste(MAT['v'][1],(0,0,W,1)); [im.putpixel((x,H-1),MAT['v'][2]) for x in range(W)]
    W_=lambda s:lazy('cream',s,along=False); turned=lambda w,y,k,s,p=None:[Cube((-w/2,y,-(w-2)/2),(w,k,w-2),'cream',p or W_(s)),Cube((-(w-2)/2,y,-w/2),(w-2,k,w),'cream',p or W_(s+1))]
    B=same(band); f=dots(6,((0,1,2,2),(4,1,2,2)),((2,4),(3,4)),((0,3),(5,3)))
    def nine(im):
        for x,y in((1,0),(2,0),(3,0),(1,1),(3,1),(1,2),(2,2),(3,2),(3,3),(3,4),(2,4),(1,4)): im.putpixel((x+1,y),MAT['v'][2])
    return [Bone('root',None,Z),leg('left',2,'oak','v'),leg('right',2,'oak','v'),
        Bone('body','root',(0,4,0),turned(6,3,2,1)+turned(8,4.6,5,3,{**W_(3),'south':two(W_(3)['south'],nine)})+turned(9,9,1,5,B)[:2]+turned(6,9.8,2,7)),
        limbs('left',4.6,9,'cream','v'),limbs('right',4.6,9,'cream','v'),apron(5,4,5,-4),
        Bone('head','body',(0,11.5,0),turned(5,11.4,2,9,B)+[Cube((-4,13,-3),(8,5,6),'cream',W_(11)),Cube((-3,13,-4),(6,5,8),'cream',{**W_(12),'north':two(W_(12)['north'],f)}),Cube((-2.5,17.6,-2.5),(5,1,5),'cream',W_(13)),Cube((-1,18.4,-1),(2,1,2),'v')]),
        *things(5.4,5)]
def flurry():
    """Somebody told Opus how a snowman goes, and he had the paper upside down."""
    N=lambda s:same(speck('snow',s,12,200)); face=dots(8,((1,2,2,2),(5,2,2,2)),((2,5),(3,6),(4,6),(5,5)),((0,4),(7,4)))
    def wool(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),MAT['v'][1 if (x if W>=H else y)%4==3 else 2 if (x+y)%2 and noise(x,y,2)<40 else 0])
    K=same(wool)
    return [Bone('root',None,Z),leg('left',1.6,'twig','boot',3),leg('right',1.6,'twig','boot',3),
        Bone('body','root',(0,3,0),[Cube((-2.5,2.4,-2.5),(5,3,5),'snow',N(1)),Cube((-4,5,-3),(8,4,6),'snow',N(2)),Cube((-3,5,-4),(6,4,8),'snow',{**N(3),'north':two(speck('snow',3,12,200),lambda im:im.paste(DARK,(3,1,4,2)),lambda im:im.paste(DARK,(3,3,4,4)))})]),
        Bone('scarf','body',(0,9,0),[Cube((-4.5,8,-4.5),(9,2,9),'v',K),Cube((2,3,-5.4),(2,6,1),'v',{**K,'north':two(wool,lambda im:im.paste(MAT['cream'][0],(0,im.size[1]-1,2,im.size[1])))}),Cube((-3.6,2,4.3),(2,7,1),'v',K)]),
        limbs('left',4.2,8,'twig','v'),limbs('right',4.2,8,'twig','v'),apron(5,3,4,-4),
        Bone('head','body',(0,10,0),[Cube((-6,10.4,-4),(12,8,8),'snow',N(5)),Cube((-4,10.4,-6),(8,8,12),'snow',{**N(6),'north':two(speck('snow',6,12,200),face)}),Cube((-5,9.6,-5),(10,10,10),'snow',N(7)),Cube((-.5,14,-8),(1,1,2),'carrot'),Cube((-2,19,.5),(1,3,1),'twig'),Cube((-1,20.4,.5),(2,1,1),'twig')]),
        *things(5,4)]
def bottling():
    """A bottle somebody threw into the sea, and the letter it was thrown for."""
    def glass(top=True,face=None):
        def f(im):
            W,H=im.size; b,l,d,_,_=MAT['v']; im.paste(CLEAR,(0,0,W,H))
            for x in range(W):
                for y in range(H):
                    if x in(0,W-1) or y==H-1 or (top and y==0): im.putpixel((x,y),d if x==W-1 or y==H-1 else b)
                    elif y>=H-3: im.putpixel((x,y),b if y>H-3 or x%2 else l)
            if H>5: [im.putpixel((1,y),l) for y in range(1,H-3)]; im.putpixel((2,1),l)
            if face: face(im)
        return f
    def solid(im): im.paste(MAT['v'][0],(0,0,*im.size)); [im.putpixel((x,0),MAT['v'][1]) for x in range(im.size[0])]; im.putpixel((0,im.size[1]-1),MAT['v'][2])
    def f(im):   # misted where the face is, clear below it so that one sees the letter
        b,l=MAT['v'][:2]
        for x in range(1,7):
            for y in range(1,6): im.putpixel((x,y),tuple(round(b[i]*.35+l[i]*.65) for i in range(3))+(255,))
        im.paste(CLEAR,(1,6,7,8)); im.paste(l,(1,1,2,3)); dots(8,((1,2,2,2),(5,2,2,2)),((3,4),(4,4)),((1,4),(6,4)))(im)
    shoulder={**same(solid)}
    def tag(im): im.paste(MAT['timber'][2],(1,0,2,1)); [im.putpixel((x,2),h('9A3A2E')) for x in range(3)]
    def scrawl(im): [im.putpixel((x,y),h('8C8268')) for y in range(1,im.size[1],2) for x in range(im.size[0]) if x!=im.size[0]-1]
    return [Bone('root',None,Z),leg('left',2,'v','boot'),leg('right',2,'v','boot'),
        Bone('body','root',(0,4,0),[Cube((-4,3.6,-4),(8,9,8),'v',{**same(glass()),'north':glass(True,f),'up':solid,'down':solid}),Cube((-3,12.4,-3),(6,2,6),'v',shoulder),Cube((-2,14.2,-2),(4,2,4),'v',shoulder),Cube((-2.5,15.4,-2.5),(5,1,5),'v',shoulder),Cube((-3.4,12.6,-3.4),(7,1,7),'straw')]),
        Bone('note','body',(0,5.6,-1.6),[Cube((-3,4.7,-3),(6,2,2),'paper',{k:scrawl for k in SIDES4}),Cube((-.5,4.5,-3.2),(1,2,2),'brick')]),
        Bone('tag','body',(2,15,-3.4),[Cube((.6,11.6,-4.8),(3,4,1),'paper',{'north':tag,'south':tag})]),
        limbs('left',4.4,10,'v','brick'),limbs('right',4.4,10,'v','brick'),apron(6,4,3,-4),
        Bone('cork','body',(0,16,0),[Cube((-2,16,-2),(4,3,4),'corky',same(speck('corky',4,20,84))),Cube((-2.5,17,-2.5),(5,2,5),'corky',same(speck('corky',5,20,84)))]),
        *things(5.2,6)]

def dog_ear():
    """A sheet of paper with one corner folded over. Ruled, squared or letter paper: the paint says which."""
    def sheet(low,left,face=None,back=False):
        # low, left: where the picture's bottom left pixel is on the whole sheet, so that the lines run on over all three boxes
        def f(im):
            W,H=im.size; b,l,d,_,_=MAT['sheet']; kind=PAPERS[MAT['v'][0]]; ink=MAT['v'][1]
            for x in range(W):
                for y in range(H):
                    X=left+(W-1-x if back else x); Y=low+H-1-y; c=l if noise(X,Y,7)>88 else b
                    if kind=='ruled' and Y%4==1: c=ink
                    if kind=='ruled' and X==7 and not back: c=h('E2A093')
                    if kind=='squared' and (Y%3==1 or X%3==0): c=ink
                    if kind=='letter' and (X in(1,8) or Y in(1,11)) and 1<=X<=8 and 1<=Y<=11: c=ink
                    im.putpixel((x,y),c)
            if face: face(im)
        return f
    def edge(im): im.paste(MAT['sheet'][2],(0,0,*im.size))
    def corner(back):
        # The corner itself is gone. What was folded over lies on the sheet and shows its back, with the crease along it.
        def f(im):
            sheet(9,0 if back else 6,back=back)(im)
            for x in range(4):
                for y in range(4):
                    k=(3-x if back else x)-y
                    if k>0: im.putpixel((x,y),CLEAR)
                    elif not back: im.putpixel((x,y),MAT['sheet'][2] if k==0 else MAT['sheet'][4])
        return f
    E={k:edge for k in ALL}; face=dots(10,((2,3,2,2),(6,3,2,2)),((4,6),(5,6)),((1,5),(8,5)))
    return [Bone('root',None,Z),leg('left',2,'pencil','v'),leg('right',2,'pencil','v'),
        Bone('body','root',(0,4,0),[Cube((-5,3.6,-1),(10,9,2),'sheet',{**E,'north':sheet(0,0,face),'south':sheet(0,0,back=True)}),
            Cube((-1,12.6,-1),(6,4,2),'sheet',{**E,'north':sheet(9,0),'south':sheet(9,4,back=True)})]),
        limbs('left',5.5,10,'sheet','pencil'),limbs('right',5.5,10,'sheet','pencil'),apron(6,4,4,-1),
        Bone('ear','body',(-3,12.6,-1),[Cube((-5,12.6,-1),(4,4,0),'sheet',{'north':corner(False)},['north']),Cube((-5,12.6,1),(4,4,0),'sheet',{'south':corner(True)},['south'])]),
        *things(6,6),
        Bone('hold_iron','arm_right',(6,6,0),[Cube((4.5,1.5,1),(3,5,1),'tin'),Cube((5,2,-1),(2,4,2),'brick'),Cube((5.5,2.5,-2.4),(1,3,1),'timber')])]   # the iron's sole is to its back: it irons itself
PAPERS={}

# ---- Moves ----------------------------------------------------------------------------------------------------------------

def bd(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def lg(l=Z,r=None,pos=Z): return {'leg_left':(l if isinstance(l,tuple) else (l,0,0),pos),'leg_right':(l if r is None else r if isinstance(r,tuple) else (r,0,0),pos)}
def hold(n,rot=Z,pos=Z): return {f'hold_{n}':(rot,pos)}
def tuck(rot,pos): return {'leg_left':(None,None,OFF),'leg_right':(None,None,OFF),'arm_left':(None,None,OFF),'arm_right':(None,None,OFF)}
HIDE={   # how the last pose of `hide` looks, and the one just before it
 'cottager':(up(bd(Z,(0,-7.4,0)),{'roof':(Z,(0,-2.3,0))}),up(bd(Z,(0,1,0)),{'roof':(Z,(0,2.4,0))})),
 'ninepin':({'root':((88,0,0),(0,4.4,0)),**arms(0,0)},{'root':((-9,0,0),),**arms(0,0)}),
 'flurry':(up(bd(Z,(0,-2.4,0)),{'head':(Z,(0,-7.2,0)),'scarf':(Z,(0,-2.4,0))}),up(bd(),{'head':((0,0,4),(0,2,0))})),
 'bottling':({'root':((0,0,88),(0,4.2,0)),'cork':(Z,(0,-1.55,0))},{'root':((0,0,-10),),'cork':(Z,(0,1.5,0))}),
 'dog_ear':({'root':((88,0,0),(0,1.2,0)),**arms(0,0)},{'root':((-12,0,0),),**arms(150,-20)})}
TOP={'cottager':'roof','ninepin':'head','flurry':'head','bottling':'cork','dog_ear':'ear'}
def moves(name):
    M=Plain({'arm_left':((0,0,-9),),'arm_right':((0,0,9),)}); A=M.add; top=TOP[name]; sh,eye=SHAPE[name]
    def t(rot=Z,pos=Z,sc=ON): return {top:(rot,pos,sc)}
    lid=lambda y,z=0: t((0,0,z),(0,y,0))    # a loose hat bounces, a head only nods
    loose=1 if top in('roof','cork') else .35
    A('idle',2,'loop',[(0,up(bd(),t(),arms(0,9))),(.5,up(bd(Z,Z,(1.015,.985,1.015)),t((0,0,1.5)),arms(3,11)),S),(1,up(bd(),t(),arms(0,9)),S),(1.5,up(bd(Z,Z,(.99,1.015,.99)),t((0,0,-1.5),(0,.3*loose,0)),arms(-3,8)),S),(2,up(bd(),t(),arms(0,9)),S)])
    def st(s,l): return up(bd((-3,-5*s*(not l),0 if not l else 5*l),(0,.8 if l else 0,0)),t((0,0,-4*l),(0,(.8 if l else -.0)*loose,0)),lg(30*s*(not l),-30*s*(not l)),arm('left',-28*s*(not l),9),arm('right',28*s*(not l),9))
    A('move',.6,'loop',[(0,st(1,0)),(.15,st(1,1),S),(.3,st(-1,0),S),(.45,st(-1,-1),S),(.6,st(1,0),S)])
    talk=lambda q,z,a,b:up(bd((3,0,z),Z,(1/q,q,1/q)),t((-2,0,z),(0,(q-1)*14*loose,0)),arm('left',a,14),arm('right',b,14))
    A('talk',1,'loop',[(0,talk(1,0,18,18)),(.15,talk(1.06,3,46,20),S),(.3,talk(.97,1,24,24),S),(.5,talk(1.05,-2,20,52),S),(.65,talk(.98,-3,22,30),S),(.8,talk(1.04,0,40,40),S),(1,talk(1,0,18,18),S)])
    w=lambda z:up(bd((2,0,-4)),t((0,0,-3)),arm('left',0,9),arm('right',168,z))
    A('wave',1.5,'once',[(0,up(bd(),arms(0,9))),(.2,w(-24),OUT),(.4,w(-52),S),(.6,w(-14),S),(.8,w(-52),S),(1,w(-14),S),(1.2,w(-40),S),(1.5,up(bd(),arms(0,9)),S)])
    hop=lambda y,q,o,l:up({'root':(None,(0,y,0))},bd(Z,Z,(2-q,q,2-q)),t(Z,(0,max(0,y*.4*loose),0)),arms(172,o),lg((-l,0,0),(l,0,0)))
    A('cheer',1,'loop',[(0,hop(0,.9,-20,0)),(.15,hop(4,1.06,-44,16),Q),(.35,hop(0,.9,-20,0),IN),(.5,hop(0,.9,-30,0)),(.65,hop(4,1.06,-10,-16),Q),(.85,hop(0,.9,-30,0),IN),(1,hop(0,.9,-20,0),S)])
    end,before=HIDE[name]; gone=tuck(0,0) if name!='ninepin' else {}; rest=up(bd(),arms(0,9))
    if name=='ninepin': ks=[(0,rest),(.1,before,S),(.25,end,IN),(.3,up(end,{'root':((80,0,0),(0,5,0))}),Q),(.4,end,IN)]
    elif name=='dog_ear': ks=[(0,rest),(.1,before,S),(.25,up(end,gone),IN),(.3,up(end,gone,{'root':((84,0,0),(0,1.8,0))}),Q),(.4,up(end,gone),IN)]   # flat on its back, like any sheet
    elif name=='bottling': ks=[(0,rest),(.1,up(before,arms(60,30)),S),(.25,up(end,gone,{'root':((0,0,96),(0,4.2,0))}),IN),(.3,up(end,gone,{'root':((0,0,80),(0,4.4,0))}),Q),(.4,up(end,gone),S)]
    else: ks=[(0,rest),(.1,up(before,arms(150,-20)),Q),(.25,up(end,gone),IN),(.3,up(end,gone,{top:(Z,(0,end[top][1][1]+.8,0))}),Q),(.4,up(end,gone),IN)]
    A('hide',.4,'hold',ks)
    drop=SIT[name]; sit=lambda a,b,z:up(bd((6,0,z),(0,-drop,1)),t((0,0,-z)),lg((82+a,8,0),(82+b,-8,0),(0,-drop+1.4,0)),arms(-22,16))
    A('sit',2,'loop',[(0,sit(0,0,0)),(.25,sit(16,-10,1.5),S),(.5,sit(-10,16,0),S),(.75,sit(16,-10,-1.5),S),(1,sit(0,0,0),S),(1.5,sit(4,4,2),S),(2,sit(0,0,0),S)])
    both_=lambda f,o=0,yaw=-20:up(arm('left',f,o,yaw*1.6),arm('right',f,o,yaw))
    sweep=lambda s:up(bd((-6,-16*s,3*s)),t((0,8*s,0)),both_(52),hold('broom',(-46-8*abs(s),0,24*s)),lg(8*s,-8*s))
    A('sweep',2,'loop',[(0,sweep(-1)),(.35,sweep(1),S),(.6,sweep(.8),S),(1,sweep(-1),S),(1.35,sweep(1),S),(1.6,sweep(.8),S),(2,sweep(-1),S)])
    pour=lambda y,a,k:up(bd((-5,y,0)),t((-4,0,0)),arm('left',-10,14),arm('right',58+k,0),hold('can',(-58-k-a,0,0)))
    A('water',2,'loop',[(0,pour(-14,34,0)),(.5,pour(0,40,4),S),(1,pour(14,34,0),S),(1.5,pour(0,40,4),S),(2,pour(-14,34,0),S)])
    dig=lambda b,f,y,r:up(bd((b,0,0)),t((-b*.3,0,0)),both_(f),hold('spade',(-f+r,0,0),(0,y,0)))
    A('dig',2,'loop',[(0,dig(2,60,2,6)),(.2,dig(-12,44,-2.4,10),IN),(.5,dig(-10,44,-2.6,-14),S),(.8,dig(6,66,2,-46),Q),(1,dig(7,68,2.4,-52),S),(1.4,dig(2,60,2,6),S),(2,dig(2,60,2,6))])
    # The glass goes to its own right eye: the arm points ahead and in, the glass is set straight again.
    see=lambda y,k:up(bd((2,y,0)),t((3,0,0)),arm('left',-6,14),arm('right',UP[name]+k,0,-26),hold('glass',(-UP[name]-k,0,0),GLASS_AT[name]))
    A('look',2,'loop',[(0,see(-22,0)),(.7,see(18,3),S),(1,see(22,0),S),(1.7,see(-18,3),S),(2,see(-22,0),S)])
    if name=='dog_ear':
        # Reads itself: holds its own sides and goes along a line, slowly, and back to the start of the next at once.
        read=lambda y,x=-10:up(bd((x,y,0)),t((0,0,6)),arm('left',64,0,-34),arm('right',64,0,-34))
        A('read',2,'loop',[(0,read(-9)),(.8,read(9)),(.9,read(-9,-12),S),(1.7,read(9,-12)),(1.8,read(-9,-14),S),(2,read(-9),S)])
        # Irons itself, up and down its own front, and leans back into it.
        press=lambda f,z:up(bd((6,0,z)),t((0,0,-z)),arm('left',-14,16),arm('right',f,0,-38),{'hold_iron':((-f,0,0),)})
        A('iron',2,'loop',[(0,press(24,-2)),(.5,press(76,2),S),(1,press(24,-2),S),(1.5,press(76,2),S),(2,press(24,-2),S)])
    return M.out
SHAPE={'cottager':(8,9),'ninepin':(9,15),'flurry':(8,15),'bottling':(10,9),'dog_ear':(10,11)}
UP={'cottager':100,'ninepin':135,'flurry':135,'bottling':100,'dog_ear':110}
SIT={'cottager':2.4,'ninepin':3,'flurry':2.4,'bottling':3.4,'dog_ear':3}
GLASS_AT={'cottager': (0.67, -0.49, 1.51), 'ninepin': (1.09, -3.88, -1.32), 'flurry': (2.76, -5.36, -0.82), 'bottling': (1.32, -0.17, 1.24), 'dog_ear': (0.9, -1.2, 0.6)}
FOLK={'cottager':(cottager,paints(('C0674B','DB8A6C','8F4632','CC7558','8F4632'),('7E9455','A0B574','5C6E3C','8DA363','5C6E3C'),('5F7890','849DB4','445A70','6E889F','445A70')),(128,64)),
 'ninepin':(ninepin,paints(('C8452F','E8705A','96301F','D4553F','96301F'),('3F78B8','6FA2D8','2C578A','4F87C4','2C578A'),('E8B02E','FFD468','B4841A','F2BE44','B4841A')),(128,64)),
 'flurry':(flurry,paints(('C8452F','F0E6D0','96301F','D4553F','96301F'),('3F8F7C','F2C46A','2C6A5B','4F9F8C','2C6A5B'),('7A5AA0','D9B8E8','5A4078','8A6AB0','5A4078')),(128,64)),
 'bottling':(bottling,paints(('4F9A68','A8DDB4','367048','5FAA78','367048'),('A8682E','E0A868','7A481C','B8783E','7A481C'),('A9CBD4','EEF9FC','7FA6B2','BCDAE2','7FA6B2')),(128,64)),
 # ruled, squared, letter paper: shoes in the colour of its ink, lines in the lighter tone
 'dog_ear':(dog_ear,paints(('4F78B8','9DBBE0','385688','5F88C4','385688'),('5E8F6A','A9CDB0','426A4C','6E9F7A','426A4C'),('B8863C','E2C48A','8A6228','C8964C','8A6228')),(128,64))}
PAPERS.update({FOLK['dog_ear'][1][0][0]:'ruled',FOLK['dog_ear'][1][1][0]:'squared',FOLK['dog_ear'][1][2][0]:'letter'})
def rub(name,bones):   # the cork's cap slides exactly down to the neck's ring when it hides
    if name=='bottling': next(b for b in bones if b.n=='cork').c[1].grow+=.06
def main(names):
    for name in names or FOLK:
        build,rows,size=FOLK[name]; MAT['v']=rows[0]; bones=build(); unflicker(bones); rub(name,bones); print(name,'texture used',pack(bones,size),'of',size[1],'boxes',sum(len(b.c) for b in bones)); mv=moves(name); first=None
        for i,row in enumerate(rows):
            MAT['v']=row; tex,_=paint(bones,size); tex.save(TEX/f'{name}_{i+1}.png'); first=first or tex
        box=[2.5,2.5,.75]
        (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(bbmodel(name,bones,mv,box,(first,),size,f'{name}_1')),newline='\n')
        (ASSETS/f'geo/entity/{name}.geo.json').write_text(json.dumps(geo(name,bones,box,size),indent='\t')+'\n',newline='\n')
        (ASSETS/f'animations/entity/{name}.animation.json').write_text(json.dumps(animations(mv),indent='\t')+'\n',newline='\n')
if __name__=='__main__': main(sys.argv[1:])
