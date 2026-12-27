"""The hub's models (docs/HUB.md 4b): the jukebox, the worktable, the sheet and the first two miniature worlds.
Block entities, made like next_crew.py. Nothing stands out over the size its brief gives.

    python3 art/scripts/hub_models.py      needs Pillow
"""
import json
from next_crew import *

BLOCK=TEX.parent/'block'
MAT['oak']=(h('B98F58'),h('D0AA72'),h('8E6A3C'),h('C9A268'),h('8E6A3C'))
MAT['beam']=(h('6E4C2C'),h('8A6340'),h('4C331C'),h('7C5735'),h('4C331C'))
MAT['copper']=(h('C46F4C'),h('E89B74'),h('8F4A30'),h('DA8661'),h('8F4A30'))
MAT['cold']=(h('8C7453'),h('AD9470'),h('6B573C'),h('AD9470'),h('6B573C'))
WARM,WARML,WARMD=h('FFB84A'),h('FFE9B0'),h('F08A2C')
MAT['warm']=(WARM,WARML,WARMD,WARML,WARMD)
LIT_JUKEBOX={WARM,WARML,WARMD}

def jukebox():
    """16 x 32 x 14 and nothing outside it. Lit parts are bones of their own, so the glow is there only while it plays."""
    def boards(im):
        W,H=im.size
        for x in range(4,W-1,5): [im.putpixel((x,y),h('8E6A3C')) for y in range(1,H-1)]
    def arch(im):   # a copper band along the edge
        W,H=im.size
        for x in range(W): im.putpixel((x,0),h('E89B74'))
        for y in range(H): im.putpixel((0,y),h('C46F4C')); im.putpixel((W-1,y),h('C46F4C'))
    def cloth(im):
        W,H=im.size
        for x in range(1,W-1):
            for y in range(1,H-1): im.putpixel((x,y),h('5E3A2A') if (x+y)%2 else h('7A4E38'))
        for x in(3,W-4): [im.putpixel((x,y),h('E89B74')) for y in range(1,H-1)]
        for x in range(4,W-4): im.putpixel((x,H//2),h('E89B74'))
    def rings(im):  # the long tubes: a copper ring every few pixels
        for y in(4,10,16): [im.putpixel((x,y),h('C46F4C')) for x in range(im.size[0])]
    def disc(im):
        W=im.size[0]; clear=(0,0,0,0)
        for x in range(W):
            for y in range(W):
                d=((x-3.5)**2+(y-3.5)**2)**.5
                im.putpixel((x,y),clear if d>4.35 else S3 if 2.6<d<3.1 or (x+y==5 and d>2) else S1)
    def rim(im): im.paste(S1,(0,0,*im.size))
    def nothing(im): im.paste((0,0,0,0),(0,0,*im.size))
    def label(im):  im.putpixel((1,1),S1)
    def dark(im): im.paste(h('2B1D12'),(0,0,*im.size))
    def sleeve(a,b):
        def f(im):
            im.paste(h(a),(0,0,*im.size))
            if im.size[1]>2: im.putpixel((0,1),h(b)); im.putpixel((im.size[0]-1,2),h(b))
        return f
    T={f:rings for f in('north','south','east','west')}
    tube=lambda m: [Cube((-8,3,-7),(2,20,2),m,T),Cube((6,3,-7),(2,20,2),m,T)]
    D={'north':disc,'south':disc,**{f:nothing for f in('up','down','east','west')}}
    colours=[('D97757','FAF9F5'),('2F6E8F','F2B632'),('E3DACC','A64F36'),('5B7F4B','FAF9F5'),('F2B632','30302E')]
    return [Bone('root',None,Z),
     Bone('body','root',Z,[Cube((-8,0,-7),(16,3,14),'beam'),Cube((-7,3,-5),(14,14,11),'oak',{'east':boards,'west':boards,'south':boards}),Cube((-7,11,-6),(14,1,1),'copper'),
        # Round the window: two posts and a back.
        Cube((-7,17,-6),(2,9,12),'oak'),Cube((5,17,-6),(2,9,12),'oak'),Cube((-5,17,0),(10,9,6),'oak'),Cube((-5,16.5,-6),(10,1,1),'copper'),
        Cube((-8,23,-7),(2,3,12),'copper'),Cube((6,23,-7),(2,3,12),'copper'),
        Cube((-7,26,-6),(14,3,12),'oak',{'north':arch,'south':arch}),Cube((-5,29,-6),(10,2,12),'oak',{'north':arch,'south':arch}),Cube((-3,31,-6),(6,1,12),'copper')]),
     Bone('tubes','body',(0,3,-6),tube('cold')),Bone('tubes_lit','body',(0,3,-6),tube('warm')),
     Bone('window','body',(0,21.5,0),[Cube((-5,17,-.1),(10,9,0),'beam',{'north':dark},['north'])]),Bone('window_lit','body',(0,21.5,0),[Cube((-5,17,-.2),(10,9,0),'warm',None,['north'])]),
     Bone('record','body',(0,21.5,-3),[Cube((-4,17.5,-3.5),(8,8,1),'dark',D)]),Bone('record_label','record',(0,21.5,-3.5),[Cube((-1.5,20,-3.9),(3,3,1),'clay',{'north':label})]),
     Bone('arm','body',(4,25,-4.5),[Cube((3.5,24.5,-5.4),(1,1,1),'brass'),Cube((3.55,19.5,-5.35),(1,5,1),'oat2'),Cube((2.5,18.5,-5.4),(2,1,1),'brass')]),
     Bone('sleeves','body',(0,12,-6),[Cube((-6.5+i*2.75,12,-5.9),(2,4,1),'ivory',{f:sleeve(*c) for f in('north','up')}) for i,c in enumerate(colours)]),
     Bone('front','body',(0,7,-5),[Cube((-6,4,-6.6),(12,7,2),'copper',{'north':cloth})])]
def jukebox_anims():
    def lit(l,on): return {n:{'scale':hold(ON if on==n.endswith('_lit') else OFF,0,l)} for n in('tubes','tubes_lit','window','window_lit')}
    beat=[k for i in range(4) for k in((round(.5*i,2),Z),(round(.5*i+.1,2),(0,0,.45 if i%2 else .3),Q))]+[(2,Z)]
    puls=[k for i in range(4) for k in((round(.5*i,2),ON),(round(.5*i+.1,2),(1.012,.985,1),Q))]+[(2,ON)]
    away=Z   # straight down beside the record
    return {
     'idle':(2,'loop',{**lit(2,False),**tr(record=hold(Z,0,2),arm=hold(away,0,2))}),
     'play':(2,'loop',{**lit(2,True),**tr(record=[(i/2,(0,0,-90*i)) for i in range(5)],arm=wag(2,(0,0,-34),(0,0,-37)),front=(None,beat),sleeves=(None,[(t,(0,-v[2]*.6,0),*e) for t,v,*e in beat]))}),
     # The arm swings aside, the record goes up into the case, the next one comes down.
     'change':(1,'once',{**lit(1,True),**tr(arm=[(0,(0,0,-34)),(.15,away,Q),(.85,away),(1,(0,0,-34),S)],record=([(0,Z),(1,Z)],[(0,Z),(.15,Z),(.4,(0,7,0),IN),(.55,(0,7,0)),(.8,Z,Q),(1,Z)],[(0,ON),(.25,ON),(.4,(.5,)*3),(.55,(.5,)*3),(.7,ON),(1,ON)]),
        record_label=(None,None,[(0,ON),(.4,ON),(.45,OFF),(.5,OFF),(.55,ON),(1,ON)]))})}

# ---- The worktable, 32 x 14 x 32 --------------------------------------------------------------------------------------

def lines(colour,step,across=False,start=2):
    """Thin lines over a face: boards, folds, ticks."""
    def f(im):
        W,H=im.size
        for a in range(start,(H if across else W)-1,step):
            for b in range(W if across else H): im.putpixel((b,a) if across else (a,b),h(colour))
    return f
MAT['spruce']=(h('7E5B35'),h('9A7247'),h('5C4023'),h('8C673E'),h('5C4023'))
def table():
    def top(im):   # boards, and a cleaner square where the world stands
        W,H=im.size
        for x in range(0,W,5): [im.putpixel((x,y),h('6F4F2D')) for y in range(H)]
        for x in range(4,W-4):
            for y in range(4,H-4):
                if x%5: im.putpixel((x,y),h('97724A'))
        for x,y in((2,20),(3,21),(29,12),(28,13),(12,29)): im.putpixel((x,y),h('C46F4C'))
    def ticks(im):
        for x in range(1,im.size[0],2): im.putpixel((x,im.size[1]-1),S2)
    def crumbs(im):
        for x,y in((1,1),(2,1),(1,2)): im.putpixel((x,y),h('B98F58'))
    leg=lambda x,z,dx,dz: [Cube((x,0,z),(3,5,3),'spruce'),Cube((x+dx,5,z+dz),(3,5,3),'spruce')]
    short=[Cube((11,1,11),(3,4,3),'spruce'),Cube((12,5,11),(3,5,3),'spruce'),Cube((10,0,10),(5,1,5),'red')]   # a book under the short one
    return [Bone('root',None,Z),Bone('table','root',Z,[Cube((-16,10,-16),(32,2,32),'spruce',{'up':top}),*leg(-15,-15,0,1),*leg(12,-14,0,-1),*leg(-14,11,-1,0),*short,
        Cube((-12,5,-1),(24,2,2),'beam'),Cube((-7,7,-15),(14,3,4),'spruce'),Cube((-1,8,-16),(2,1,1),'copper')]),
      Bone('things','root',Z,[Cube((-15,12,-15),(13,1,2),'gold',{'up':ticks}),Cube((3,12,-15),(8,1,1),'red'),Cube((11,12,-15),(1,1,1),'wood'),Cube((5,12,-13),(7,1,1),'slate'),Cube((4,12,-13),(1,1,1),'wood'),
        Cube((12,12,5),(4,1,4),'ivory',{'up':crumbs})])]

# ---- The sheet, 26 x 20 x 26 -------------------------------------------------------------------------------------------

MAT['cloth']=(h('EFEAE0'),h('FBF8F2'),h('CFC7B8'),h('F6F2EA'),h('B9B0A0'))
def sheet():
    fold=lines('D9D1C3',5)
    F={f:fold for f in('north','south','east','west')}
    def patch(im):
        im.paste(CL,(0,0,*im.size))
        W,H=im.size
        for x,y in((0,0),(W-1,0),(0,H-1),(W-1,H-1),(2,0),(W-3,H-1),(0,3),(W-1,2)): im.putpixel((x,y),h('F0A283'))
    def card(im):   # the request, with its pin
        W,H=im.size; im.paste(h('F2D98B'),(0,0,W,H)); im.putpixel((W//2,0),h('C8402F'))
        for y,w in((2,4),(4,5),(6,3)): [im.putpixel((1+x,y),h('A9823C')) for x in range(w)]
    return [Bone('root',None,Z),
      Bone('sheet','root',Z,[Cube((-6,0,-13),(19,4,7),'cloth',F),Cube((-13,0,-6),(26,4,19),'cloth',F),Cube((-11,4,-11),(22,8,22),'cloth',F),Cube((-8,12,-7),(14,6,15),'cloth',F),Cube((-4,18,-4),(6,2,6),'cloth'),
        Cube((0,12,-10),(9,3,6),'cloth',F),Cube((-12,.5,-12),(6,3,6),'dark')]),
      Bone('corner','sheet',(-6,4,-6),[Cube((-13,0,-13),(7,4,7),'cloth',F)]),
      Bone('patch','sheet',Z,[Cube((2,5,-11.08),(6,6,0),'clay',{'north':patch},['north'])]),
      Bone('card','sheet',(-4,11.5,-11),[Cube((-7,4,-11.1),(7,8,0),'gold',{'north':card},['north'])])]
def sheet_anims(): return {
    'idle':(3,'loop',tr(corner=([(0,Z),(1.4,Z),(1.8,(0,0,-9),S),(2.1,(0,0,-7),S),(2.5,Z,S),(3,Z)],[(0,Z),(1.4,Z),(1.8,(.6,0,0),S),(2.1,(.5,0,0),S),(2.5,Z,S),(3,Z)]),card=[(0,Z),(1.5,Z),(1.9,(4,0,0),S),(2.4,Z,S),(3,Z)])),
    # Pinched in the middle, pulled up, gone.
    'reveal':(1.2,'hold',tr(sheet=([(0,Z),(.35,Z),(.8,(-8,0,14),S),(1.2,(-14,0,40),IN)],[(0,Z),(.3,(0,-.4,0),S),(.8,(0,16,2),Q),(1.2,(10,27,4),IN)],[(0,ON),(.3,(1.03,.94,1.03),S),(.6,(.72,1.35,.72),S),(.9,(.5,1.2,.5)),(1.2,OFF,IN)]),
      corner=[(0,Z),(.5,(0,0,-20),S),(1.2,(0,0,-40))],card=[(0,Z),(.6,(26,0,8),S),(1.2,(40,0,20))]))}

# ---- The miniature worlds, 24 x 24 x 24 --------------------------------------------------------------------------------
# Two animations choose the variant: `unfinished` stands still, `idle` is the finished world. Each hides the other's bones.

def strata(*bands):
    """Layers of ground on the sides, from the top down; the last one goes on."""
    def f(im):
        W,H=im.size
        for y in range(H):
            for x in range(W):
                a,b=bands[min(y+(1 if (x*7+3)%11<3 else 0),len(bands)-1)]
                im.putpixel((x,y),h(b if (x*5+y*3)%7==0 else a))
    return f
def speckle(a,*spots):
    def f(im):
        im.paste(h(a),(0,0,*im.size))
        for x in range(im.size[0]):
            for y in range(im.size[1]):
                n=(x*37+y*61+x*y*13)%23
                if n<len(spots): im.putpixel((x,y),h(spots[n]))
    return f
SIDES=('north','south','east','west')
def ground(top,side): return {'up':top,**{f:side for f in SIDES}}
GRASS=speckle('6FA045','82B555','82B555','5E8C39','5E8C39','F7B9D0','FAF9F5')
BARE=strata(('E6E0D6','D2C8BA'),('E0B9A6','D2C8BA'),('CFC6B8','BDB2A2'),('8A6A4A','755738'))
ROCK=strata(('6FA045','5E8C39'),('E6E0D6','D2C8BA'),('E0B9A6','D2C8BA'),('CFC6B8','BDB2A2'),('8A6A4A','755738'))
MAT['pink']=(h('F2A9C6'),h('FBD0E0'),h('D983A8'),h('FBC3D8'),h('C46F95'))
MAT['leaf']=(h('4F7D3A'),h('6B9A50'),h('39602A'),h('5F8E46'),h('2F5223'))
MAT['stone']=(h('E2D3AF'),h('F1E6CB'),h('BFA97E'),h('EBDDBD'),h('A8916A'))
MAT['roof']=(h('A85A42'),h('C4775C'),h('7E3F2D'),h('B86A50'),h('6A3324'))
MAT['water']=(h('4FA9C4'),h('A6E0EC'),h('3A8AA6'),h('6BC0D6'),h('3A8AA6'))
MAT['foam']=(h('D9F3F8'),)*5
MAT['sand']=(h('E3C27C'),h('F0D79C'),h('C39F5A'),h('EACB88'),h('B08C4A'))
MAT['cliff']=(h('C46F43'),h('DE8D5E'),h('9A4F2C'),h('D27F50'),h('8A4526'))
MAT['paper']=(h('3B6FB0'),h('5C8CC8'),h('2C5690'),h('3B6FB0'),h('2C5690'))
def tree(x,y,z,m): return [Cube((x,y,z),(1,3,1),'beam'),Cube((x-1.5,y+2,z-1.5),(4,2,4),m),Cube((x-.5,y+4,z-.5),(2,1,2),m)]
def terraces():
    def screen(im): grid(im,0,0,[".i..i.","......","pi..ip","..ii..","......"],{'.':S1,'i':IV,'p':h('C46F4C')})
    def blank(im): im.paste(S1,(0,0,*im.size))
    def planks(im):
        W,H=im.size
        for y in range(2,H,3): [im.putpixel((x,y),h('BF9762')) for x in range(W)]
    return [Bone('root',None,Z),
      Bone('land','root',Z,[Cube((-12,0,-11),(24,4,23),'stone',{**ground(GRASS,BARE),'north':ROCK}),Cube((-12,4,-3),(24,3,15),'stone',{**ground(GRASS,BARE),'north':ROCK}),Cube((-12,7,3),(24,3,9),'stone',ground(GRASS,ROCK)),
        # The stream comes down all three and over the front edge.
        Cube((-9,10.05,3),(3,0,9),'water',None,['up']),Cube((-9,7,2),(3,3,1),'water'),Cube((-9,7.05,-3),(3,0,5),'water',None,['up']),Cube((-9,4,-4),(3,3,1),'water'),Cube((-9,4.05,-11.9),(3,0,8),'water',None,['up']),Cube((-9,0,-11.9),(3,4,1),'water'),
        *tree(-3,7,0,'pink'),*tree(9,10,9,'leaf'),
        Cube((6,7,-2),(5,3,4),'stone'),Cube((5.5,10,-2.5),(6,1,5),'roof'),Cube((6.5,11,-1.5),(4,1,3),'roof')]),
      Bone('tower','root',(3,10,7),[Cube((0,10,4),(6,1,6),'stone'),Cube((1,11,5),(4,4,4),'stone'),Cube((0,15,4),(6,5,6),'stone'),Cube((-1,20,3),(8,1,8),'roof'),Cube((0,21,4),(6,1,6),'roof'),Cube((1,22,5),(4,1,4),'roof'),Cube((2.5,23,6.5),(1,1,1),'copper')]),
      Bone('face','tower',(3,17,4),[Cube((0,15,3.92),(6,5,0),'dark',{'north':screen},['north'])]),Bone('face_off','tower',(3,17,4),[Cube((0,15,3.94),(6,5,0),'dark',{'north':blank},['north'])]),
      # Finished: the lowest garden, a cloud, and water that runs.
      Bone('garden','root',(0,4,-7),[*tree(-3,4,-8,'pink'),*tree(8,4,-9,'pink'),Cube((1,4,-9),(4,1,4),'stone',{'up':lambda im:im.paste(h('6BC0D6'),(1,1,3,3))}),Cube((-5,4,-5),(1,1,1),'leaf'),Cube((6,4,-5),(2,1,1),'leaf')]),
      Bone('cloud','root',(3,13,7),[Cube((1,12,2.5),(4,2,2),'ivory'),Cube((2,13.5,2.6),(2,1,1),'ivory')]),
      *[Bone(f'foam_{i}','root',(-7.5,y,z),[Cube((-9,y,z-.06),(3,1,0),'foam',None,['north'])]) for i,(y,z) in enumerate(((9,2),(6,-4),(3,-11.9)),1)],
      # Unfinished: bare boards where the garden comes, and scaffolding on the tower.
      Bone('planks','root',(0,4,-7),[Cube((-5,4,-11),(17,1,7),'wood',{'up':planks}),Cube((-12,4,-11),(2,1,7),'wood',{'up':planks}),Cube((2,5,-9),(5,1,2),'wood'),Cube((3,6,-9),(3,1,2),'wood')]),
      Bone('scaffold','root',(3,10,7),[Cube((x,10,z),(1,11,1),'brass') for x in(-2,7) for z in(3.1,11)]+[Cube((-2.5,14,2.6),(11,1,2),'wood'),Cube((-2.5,17.5,2.5),(2,1,9),'wood'),Cube((7.2,12.5,2.5),(2,1,4),'wood')])]
def variants(done,todo):
    def f(finished,l=4): return {n:{'scale':hold(ON if (n in done)==finished else OFF,0,l)} for n in(*done,*todo)}
    return f
def falling(length,lap,drop,n):
    """A bone that falls `drop` and starts again at the top, unseen on the way back."""
    pos,sc=[],[]
    for i in range(round(length/lap)):
        t=i*lap
        pos+=[(round(t,2),Z),(round(t+lap-.1,2),(0,-drop,0)),(round(t+lap-.05,2),Z)]; sc+=[(round(t,2),ON),(round(t+lap-.15,2),ON),(round(t+lap-.1,2),OFF),(round(t+lap-.05,2),OFF)]
    return {n:{'position':pos+[(length,Z)],'scale':sc+[(length,ON)]}}
def terraces_anims():
    v=variants(('face','garden','cloud','foam_1','foam_2','foam_3'),('face_off','planks','scaffold'))
    done=v(True)
    for i,d in((1,2),(2,2),(3,3)): done.update(falling(4,1,d,f'foam_{i}'))
    done['cloud']={**done['cloud'],'rotation':[(i/2,(0,45*i,0)) for i in range(9)],'position':[(0,Z),(1,(0,.6,0),S),(2,Z,S),(3,(0,.6,0),S),(4,Z,S)]}
    return {'idle':(4,'loop',done),'unfinished':(4,'loop',v(False))}
def sandbox():
    SAND=speckle('EACB88','F0D79C','F0D79C','D9B66E','D9B66E'); SIDE=strata(('E3C27C','D9B66E'),('E3C27C','D9B66E'),('C98A52','B87843'),('A8693B','955A30'))
    RED=strata(('DE8D5E','D27F50'),('C46F43','B86238'),('C46F43','B86238'),('E0A878','D29868'),('B35C34','A6532D'),('C46F43','B86238'),('9A4F2C','8E4626'),('C46F43','B86238'),('E0A878','D29868'),('B35C34','A6532D'))
    TOP=speckle('D27F50','DE8D5E','C46F43','C46F43')
    def mouth(im): W,H=im.size; im.paste(h('4A1711'),(1,1,W-1,H-1)); im.paste(h('E3C27C'),(1,H-3,W-1,H-1)); im.paste(h('E3C27C'),(2,H-4,W-3,H-3))
    def battlement(im):
        for x in range(1,im.size[0],2): im.putpixel((x,0),h('B08C4A'))
    B={f:battlement for f in SIDES}
    def drawn(im):   # the rest of the castle, in pencil
        im.paste(h('3B6FB0'),(0,0,*im.size))
        grid(im,0,0,["......","l.l.l.","l.l.l.","lllll.","l...l.","l.l.l.","lllll."],{'l':h('DCE8F6')})
    def plan(im):
        im.paste(h('3B6FB0'),(0,0,*im.size)); W,H=im.size
        for x in range(1,W-1): im.putpixel((x,1),h('DCE8F6')); im.putpixel((x,H-2),h('DCE8F6'))
        for y in range(1,H-1): im.putpixel((1,y),h('DCE8F6')); im.putpixel((W-2,y),h('DCE8F6'))
    def cloth(im): im.paste(CL,(0,0,*im.size)); im.putpixel((0,0),IV)
    return [Bone('root',None,Z),
      Bone('land','root',Z,[Cube((-12,0,-12),(24,4,24),'sand',ground(SAND,SIDE)),Cube((-12,4,1),(10,2,11),'sand',{'up':SAND}),Cube((-11,6,4),(7,2,7),'sand',{'up':SAND}),Cube((-9,8,6),(4,1,4),'sand'),
        # The canyon: two walls and a rope bridge.
        Cube((-1,4,3),(5,9,9),'cliff',ground(TOP,RED)),Cube((0,13,5),(3,4,6),'cliff',ground(TOP,RED)),Cube((7,4,2),(5,12,10),'cliff',ground(TOP,RED)),Cube((8,16,5),(4,5,6),'cliff',ground(TOP,RED)),Cube((9,21,7),(2,2,3),'cliff'),Cube((4,12,6),(3,1,2),'wood'),
        Cube((-5,4,-1),(1,3,1),'leaf'),Cube((-4,5,-1),(1,1,1),'leaf')]),
      # The bucket, the size of a house, on its side.
      Bone('bucket','root',(-7,4,-7),[Cube((-11,4,-10),(8,6,6),'red'),Cube((-12,5,-9),(1,4,4),'red'),Cube((-3,4,-11),(2,8,8),'red',{'east':mouth}),Cube((-1,4,-12),(4,1,1),'ivory'),Cube((2,4,-11),(1,1,5),'ivory'),Cube((-1,4,-6),(3,1,1),'ivory')]),
      *[Bone(f'grain_{i}','root',(-.5,10,z),[Cube((-1,9,z-.5),(1,1,1),'sand')]) for i,z in((1,-9),(2,-7),(3,-5))],
      Bone('castle','root',(6,4,-7),[Cube((4,4,-9),(3,4,5),'sand',B),Cube((3,4,-10.5),(3,6,3),'sand',B),Cube((3,4,-5.5),(3,6,3),'sand',B),Cube((4,10,-9.5),(1,6,1),'beam')]),
      Bone('flag','castle',(5,14,-9),[Cube((5,13,-9),(4,3,0),'clay',{'north':cloth},['north'])]),
      Bone('castle_rest','root',(9,4,-7),[Cube((7,4,-9),(3,4,5),'sand',B),Cube((9,4,-10.5),(3,6,3),'sand',B),Cube((9,4,-5.5),(3,6,3),'sand',B),Cube((6,8,-8),(3,3,3),'sand',B)]),
      Bone('blueprint','root',(9,4,-7),[Cube((7,4,-8),(5,7,1),'paper',{'north':lambda im:drawn_into(im,drawn),'south':lambda im:drawn_into(im,drawn)}),Cube((7,4.05,-11.5),(5,0,3),'paper',{'up':plan},['up'])])]
def drawn_into(im,draw):
    big=Image.new('RGBA',(6,7)); draw(big); im.paste(big.crop((0,0,*im.size)),(0,0))
def sandbox_anims():
    v=variants(('castle_rest','grain_1','grain_2','grain_3'),('blueprint',))
    done=v(True)
    for i,lap in((1,1),(2,.8),(3,2)): done.update(falling(4,lap,5,f'grain_{i}'))
    done['flag']={'rotation':[(i*.25,(0,16*(-1)**i*(0 if i in(0,16) else 1),0),S) for i in range(17)]}
    return {'idle':(4,'loop',done),'unfinished':(4,'loop',{**v(False),'flag':{'rotation':hold((0,30,0),0,4)}})}

NONE=set()
MODELS={'hub_jukebox':(jukebox,jukebox_anims,[2,3,1],(128,128),LIT_JUKEBOX),'world_table':(table,lambda:{'idle':(1,'loop',{'things':{'position':hold(Z,0,1)}})},[3,2,.5],(256,128),NONE),
 'world_sheet':(sheet,sheet_anims,[4,4,1],(128,128),NONE),'world_terraces':(terraces,terraces_anims,[2.5,2.5,.75],(128,256),'face'),'world_sandbox':(sandbox,sandbox_anims,[2.5,2.5,.75],(128,256),NONE)}
def main():
    for name,(build,anims,box,size,lit) in MODELS.items():
        bones=build(); layout(bones,size); tex,_=paint(bones,size); glow=Image.new('RGBA',size)
        if lit=='face':   # the tower's face, and nothing else that happens to be ivory
            c=next(b for b in bones if b.n=='face').c[0]; x,y,w,k=places(c)['north']; part=tex.crop((x,y,x+w,y+k))
            for i in range(w):
                for j in range(k):
                    if part.getpixel((i,j))==IV: glow.putpixel((x+i,y+j),IV)
        elif lit:
            for x in range(size[0]):
                for y in range(size[1]):
                    if tex.getpixel((x,y)) in lit: glow.putpixel((x,y),tex.getpixel((x,y)))
        tex.save(BLOCK/f'{name}.png')
        if lit: glow.save(BLOCK/f'{name}_glowmask.png')
        model=bbmodel(name,bones,anims(),box,(tex,glow) if lit else (tex,),size); model['geckolib_model_type']='Block'
        (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(model),newline='\n')
if __name__=='__main__': main()
