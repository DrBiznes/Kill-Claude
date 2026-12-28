"""Few-Shot's tin targets (docs/layers/frontier/README.md 5a): can, bottle, duck, bandit, townsperson.

    python3 art/scripts/tin_targets.py      needs Pillow

Flat ones are cut out of a drawing: every pixel of it is a pixel of tin. `hit` 0.3 folds them down backwards, `up` 0.25 stands them up again.
"""
from paper_kit import *
from boss_kit import UNLIT
NAMES=('target_can','target_bottle','target_duck','target_bandit','target_townsfolk')
UNLIT.update(NAMES)
tones('sheet','9DA3A5','C2C7C8','6E7476','AEB3B5','6E7476')
tones('label','B8382E','D85C4C','8A241D','D9DDDD','8A241D')
tones('glass','6FA06A','A5CC9A','4C7548','86B47F','4C7548')
PAL={'k':h('2A2420'),'r':h('C23C30'),'R':h('8E271F'),'c':h('F3E9D2'),'C':h('D8C7A2'),'y':h('EDB73C'),'Y':h('C28A22'),'b':h('3F78A8'),'B':h('2B567C'),'s':h('E9BC95'),'S':h('C9966C'),'o':h('E5742C'),
     'n':h('7A4C2E'),'N':h('56331D'),'g':h('8D9296'),'w':h('FFFFFF'),'v':h('8A5A9C'),'V':h('643F73'),'t':h('3D8C82')}
def cutout(rows,x0,y0,z,pal=PAL):
    """Boxes one pixel deep that cover the drawing, each painted with its part of it. The back is bare tin."""
    H,W=len(rows),max(map(len,rows)); rows=[r.ljust(W,'.') for r in rows]; left={(x,y) for y in range(H) for x in range(W) if rows[y][x]!='.'}; out=[]
    while left:
        x,y=min(left,key=lambda p:(p[1],p[0])); w=1
        while (x+w,y) in left: w+=1
        k=1
        while all((x+i,y+k) in left for i in range(w)): k+=1
        left-={(x+i,y+j) for i in range(w) for j in range(k)}
        # Seen from the front the drawing's left is the model's +x.
        paint=lambda im,x=x,y=y,w=w,k=k:[im.putpixel((i,j),pal[rows[y+j][x+i]]) for i in range(w) for j in range(k)]
        c=Cube((x0+W-x-w,y0+H-y-k,z),(w,k,1),'sheet',{'north':paint}); out.append(c)
    return out
DUCK=["......kkkkk.........",
      ".....kyyyyyk........",
      "....kyyyyyyyk.......",
      "....kyykyyyyk.......",
      ".oooyykkyyyyk....k..",
      "ooooyyyyyyyyk...kyk.",
      ".ooooyyyyyyykkkkyyk.",
      "....kyyyyyyyyyyyyyk.",
      "...kyyyyyccccccyyyk.",
      "...kyyyycYcYcYccyyk.",
      "...kyyyyyccccccyyk..",
      "....kYyyyyyyyyyyYk..",
      ".....kYYYYYYYYYYk...",
      "......kkkkkkkkkk...."]
BANDIT=["......kkkkkkk.......",
        ".....kNnnnnnNk......",
        ".....kNnnnnnNk......",
        "..kkkkkkkkkkkkkkk...",
        ".kNnnnnnnnnnnnnnNk..",
        "..kkksssssssskkk....",
        "....ksswkswkssk.....",
        "....ksskksskssk.....",
        "....krrrrrrrrrk.....",
        "....krcrrcrrcrk.....",
        ".....krrrrrrrk......",
        "...kkkkrrrrrkkkk....",
        "..kbbbbkrrrkbbbbk...",
        ".kbbbbbbkrkbbbbbbk..",
        ".kbbkbbbbkbbbbkbbk..",
        ".kbbkbbbbybbbbkbbk..",
        ".kbbkbbbbbbbbbkbbk..",
        ".kbbkbbbbybbbbkbbk..",
        ".kbbkBBBBBBBBBkbbk..",
        ".kssknnnnyynnnkssk..",
        ".ksskNNNNYYNNNkgggg.",
        "..kkkcccccccckkgkk..",
        "....kcccckccccknk...",
        "....kcccckccccknk...",
        "....kcccckcccck.....",
        "....kCCCCkCCCCk.....",
        "...kNNNNNkNNNNNk....",
        "...kkkkkkkkkkkkk...."]
TOWN=["......kkkkkkkk......",
      "....kkvvvvvvvvkk....",
      "...kvvvvvvvvvvvvk...",
      "..kvvckkkkkkkkcvvk..",
      "..kvckssssssssskvk..",
      "..kvckssksssksskvk..",
      "..kvckssksssksskvk..",
      "..kvckoosssssookvk..",
      "...kvcksskkksskvk...",
      "....kvckssssskvk....",
      ".....kkccccccck.....",
      "...kkcctccccctckk...",
      "..kcttttcccttttck...",
      "..kttttttcttttttk...",
      ".kttkttttttttttkttk.",
      ".kttkttttttttttkttk.",
      ".kcckcccccccccckcck.",
      ".ksskssccccccsskssk.",
      "..kkttsssccssstkkk..",
      "...ktttccccccttttk..",
      "..kttttccccccttttk..",
      "..kttttccccccttttk..",
      ".kttttccccccccttttk.",
      ".kttttccccccccttttk.",
      ".kCCCCCCCCCCCCCCCCk.",
      ".kkkkkkkkkkkkkkkkkk."]
def flat(rows,foot=2):
    H=len(rows); W=max(map(len,rows))
    return [Bone('root',None,Z),Bone('plate','root',(0,1,.5),[Cube((-1.5,0,0),(3,foot,1),'sheet'),*cutout(rows,-W/2,foot,0)]),Bone('hinge','root',(0,1,1),[Cube((-3,0,-1),(6,1,3),'sheet')])]
def folds():
    M=Plain(); P=lambda a,s=ON,y=0:{'plate':((a,0,0),(0,y,0),s)}
    M.add('hit',.3,'hold',[(0,P(0)),(.05,P(26),Q),(.15,P(84),IN),(.2,P(74),Q),(.3,P(86),IN)])
    M.add('up',.25,'once',[(0,P(86)),(.15,P(-10),OUT),(.25,P(0),S)])
    M.add('idle',2,'loop',[(0,P(0)),(2,P(0))]); M.out['idle'][2]['plate']={'rotation':[(0,(0,0,0)),(1,(1,0,0),S),(2,(0,0,0),S)]}
    return M.out
def can():
    def f(im):
        W,H=im.size
        for x in range(W): im.putpixel((x,2),PAL['c']); im.putpixel((x,H-3),PAL['c'])
        if W>=4: im.paste(PAL['c'],(W//2-1,4,W//2+1,H-4))
    P={k:f for k in SIDES}
    b=[Cube((-3,.5,-2),(6,9,4),'label',P),Cube((-2,.5,-3),(4,9,6),'label',P),Cube((-2.5,.5,-2.5),(5,9,5),'label',P),Cube((-2.5,9,-2.5),(5,1,5),'sheet'),Cube((-2.5,0,-2.5),(5,1,5),'sheet')]
    return [Bone('root',None,Z),Bone('can','root',(0,5,0),b),Bone('lid','can',(0,9.5,2.5),[Cube((-1.5,10,-1.5),(3,1,4),'sheet')])]
def can_moves():
    M=Plain(); P=lambda r=Z,s=ON,l=30:{'can':(r,None,s),'lid':((l,0,0),)}
    M.add('idle',2,'loop',[(0,P()),(2,P())])
    M.add('hit',.3,'hold',[(0,P()),(.05,P((14,0,0),(1.3,.72,.8),70),Q),(.15,P((-6,0,4),(.9,1.1,1.04),110),S),(.3,P(Z,(1.04,.9,.94),95),S)])
    M.add('up',.25,'once',[(0,P(Z,(.2,)*3,95)),(.15,P(Z,(.92,1.15,.92)),OUT),(.25,P(),S)])
    return M.out
def bottle():
    def label(im): W,H=im.size; im.paste(PAL['c'],(0,2,W,5)); [im.putpixel((x,3),PAL['r']) for x in range(0,W,2)]
    P={k:label for k in SIDES}
    return [Bone('root',None,Z),Bone('low','root',(0,3,0),[Cube((-2.5,0,-1.5),(5,7,3),'glass',P),Cube((-1.5,0,-2.5),(3,7,5),'glass',P)]),Bone('shoulder','root',(0,8,0),[Cube((-1.5,7,-1.5),(3,2,3),'glass')]),
            Bone('neck','root',(0,11,0),[Cube((-1,9,-1),(2,4,2),'glass'),Cube((-1.5,12,-1.5),(3,1,3),'glass')]),
            *[Bone(f'shard_{i}','root',(x,y,z),[Cube((x-.5,y-1,z-.5),(1,2,1),'glass')]) for i,(x,y,z) in enumerate(((-1.5,2,0),(1.5,3,1),(0,5,-1.5),(1,6,1),(-1,8,1)),1)]]
def bottle_moves():
    M=Plain(); shards=[((-7,4,3),(200,40,0)),((8,2,2),(-160,0,90)),((1,7,-6),(90,120,30)),((5,8,6),(-90,60,200)),((-5,10,5),(240,0,-60))]
    M.add('idle',2,'loop',[(0,{f'shard_{i}':(None,None,OFF) for i in range(1,6)}),(2,{f'shard_{i}':(None,None,OFF) for i in range(1,6)})])
    def at(k,s=1): return {f'shard_{i}':(tuple(a*k for a in r),(p[0]*k,p[1]*k-14*k*k,p[2]*k),(s,)*3) for i,(p,r) in enumerate(shards,1)}
    M.add('hit',.3,'hold',[(0,up(at(0),{'low':(Z,Z,ON),'shoulder':(Z,Z,ON),'neck':(Z,Z,ON)})),(.05,up(at(.25,1.4),{'low':(None,None,(1.25,.5,1.25)),'shoulder':(None,(0,-2,0),(1.4,)*3),'neck':((40,0,30),(3,3,2),ON)}),Q),(.1,up(at(.45,1.3),{'low':(None,None,OFF),'shoulder':(None,None,OFF),'neck':((120,0,90),(5,5,4),ON)})),(.3,up(at(1.2,.01),{'low':(None,None,OFF),'shoulder':(None,None,OFF),'neck':((300,0,200),(11,-4,9),OFF)}))])
    return M.out
MADE={'target_can':(can,can_moves,(64,64)),'target_bottle':(bottle,bottle_moves,(64,64)),'target_duck':(lambda:flat(DUCK),folds,(128,64)),'target_bandit':(lambda:flat(BANDIT),folds,(128,128)),'target_townsfolk':(lambda:flat(TOWN),folds,(128,128))}
if __name__=='__main__':
    for n,(b,m,size) in MADE.items(): b=whole(b()); deliver_big(n,b,m(),[2,2,1],size); (TEX/f'{n}_glowmask.png').unlink()
    # The one that is worth the back row.
    im=Image.open(TEX/'target_duck.png').convert('RGBA'); gold={PAL['y']:h('FFD84A'),PAL['Y']:h('E09A1C'),PAL['c']:h('FFF3B0'),PAL['o']:h('F0A62A'),PAL['k']:h('7A4A0E')}
    for x in range(im.width):
        for y in range(im.height): p=im.getpixel((x,y)); im.putpixel((x,y),gold.get(p,p))
    im.save(TEX/'target_duck_gold.png')
