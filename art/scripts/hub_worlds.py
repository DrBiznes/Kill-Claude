"""Two more miniature worlds for the hub (docs/HUB.md 4b): Cold Storage and The Cache. At most 24 x 24 x 24, front to the north.

    python3 art/scripts/hub_worlds.py      needs Pillow

Like the first two in hub_models.py: `idle` is the finished world, `unfinished` the other, each hides the other's bones. This one writes
the geometry and animations as well.
"""
import json
from hub_models import *
from mecha_kit import CLEAR, pack, unflicker
from subagents import ASSETS, animations, geo

ALL6=(*SIDES,'up','down')
GLOW=h('FFD98A'); GLOWL=h('FFF0C0')
MAT['snow']=(h('F2F6FA'),h('FFFFFF'),h('CFDCE8'),h('FBFDFF'),h('B9CADA'))
MAT['ice']=(h('9CCFE6'),h('CDEBF6'),h('6FAECB'),h('B9E1F0'),h('5F9CBB'))
MAT['hull']=(h('B5382E'),h('D45A48'),h('842620'),h('C4483B'),h('6A1D19'))
MAT['tar']=(h('2C2F38'),h('454955'),h('1B1D24'),h('3A3E49'),h('1B1D24'))
MAT['oak2']=(h('4A3320'),h('6B4C30'),h('2F1F12'),h('59402A'),h('2F1F12'))
MAT['gold2']=(h('F2B632'),h('FFE48A'),h('B9781F'),h('FBC94E'),h('9C5E1A'))
MAT['rock']=(h('5E6670'),h('7C8590'),h('434A53'),h('6C747F'),h('3A4048'))
MAT['sea']=(h('3C93B0'),h('8AD0DE'),h('2C7591'),h('4BA6C1'),h('2C7591'))
MAT['coral']=(h('E8637E'),h('FF97A8'),h('B94560'),h('F27A92'),h('B94560'))
MAT['coral2']=(h('F09A3E'),h('FFC27A'),h('BF7024'),h('F7AD58'),h('BF7024'))
def lit(im,*boxes): [im.paste(GLOW,b) for b in boxes]; [im.putpixel((b[0],b[1]),GLOWL) for b in boxes if b[0]<im.size[0] and b[1]<im.size[1]]
def rows_of(w=2,step=3,y0=2,dy=4,k=2):
    def f(im):
        W,H=im.size
        for y in range(y0,H-k+1,dy):
            for x in range(1,W-w+1,step): lit(im,(x,y,min(W,x+w),y+k))
    return f
def cold():
    ICE=strata(('FFFFFF','E4EDF5'),('CDEBF6','B9E1F0'),('9CCFE6','8AC2DC'),('7DB8D3','6FAECB')); SNOWY=speckle('F2F6FA','FFFFFF','FFFFFF','DCE7F0','CDEBF6','CDEBF6')
    def frozen(im): im.paste(h('B9E1F0'),(0,0,*im.size)); [im.putpixel((x,y),h('E4F5FB')) for x in range(im.size[0]) for y in range(im.size[1]) if (x*2+y*3)%11<2]
    def pane(im):   # the globe: only its outline and two streaks
        W,H=im.size; im.paste(CLEAR,(0,0,W,H)); c=h('E4F5FB')
        if H<3: return
        for x in range(W):
            for y in range(H):
                if x in(0,W-1) or y in(0,H-1): im.putpixel((x,y),h('B9E1F0') if (x+y)%2 else c)
        for i in range(3): im.putpixel((W-3-i,1+i),c)
    G={k:pane for k in ALL6}
    def frame(im): W,H=im.size; keep=im.copy(); im.paste(CLEAR,(0,0,W,H)); [im.putpixel((x,y),keep.getpixel((x,y))) for x in range(W) for y in range(H) if x in(0,W-1) or y in(0,H-1) or y%4==0 or x==W//2]
    def bridge(im): lit(im,*((x,1,x+1,3) for x in range(1,im.size[0],2)))
    def holes(im): lit(im,*((x,1,x+1,2) for x in range(2,im.size[0]-1,3)))
    hotel=lambda P,k=None:[Cube((5,4,-1),(6,5,9),'ice',P,k),Cube((5.5,9,0),(5,4,7),'ice',P,k),Cube((6,13,1),(4,4,5),'ice',P,k)]
    F={k:frame for k in ALL6 if k!='down'}   # its underside would lie in the snow
    return [Bone('root',None,Z),
      Bone('land','root',Z,[Cube((-12,0,-12),(24,4,24),'ice',{**ground(SNOWY,ICE)}),Cube((-4.5,4.02,-11),(9,0,19),'ice',{'up':frozen},['up']),
        # Snow along the rim, and a berg behind.
        *[Cube((x,4,z),sz,'snow') for x,z,sz in((-12,8,(8,2,4)),(-12,5,(3,1,3)),(-4,9,(5,1,3)),(8,-12,(4,1,3)),(11,-9,(1,1,6)),(-12,-12,(2,1,2)))],Cube((-11,6,8.5),(5,4,3),'ice'),Cube((-10,10,9),(3,3,2),'ice'),Cube((-10.5,13,9),(2,1,2),'snow'),
        *[Cube((x,4,z),(2,1,1),'ice') for x,z in((-5.5,-5),(4,-8),(-5.2,3))]]),
      # Stuck, and tilted a little.
      Bone('ship','root',(0,4,-1),[Cube((-3,3,-7),(6,3,15),'tar'),Cube((-3.5,6,-7),(7,2,15),'hull',{'east':holes,'west':holes}),Cube((-2.5,4,-9),(5,4,2),'hull'),Cube((-1.5,4.7,-10.5),(3,3,2),'hull'),Cube((-.5,7,-11.4),(1,2,2),'tar'),Cube((-3,8,-6.5),(6,1,14),'oak'),
        Cube((-2.5,9,-1),(5,3,7),'ivory',{f:rows_of(1,2,1,9,1) for f in SIDES}),Cube((-3,12,-2),(6,3,4),'ivory',{f:bridge for f in SIDES}),Cube((-3.2,15,-2.2),(6,1,4),'hull'),Cube((-1,12,2.5),(2,5,3),'hull',{'up':lambda im:im.paste(S1,(0,0,*im.size))}),Cube((-1.2,15.4,2.3),(2,1,3),'tar'),
        Cube((-.5,9,-5),(1,6,1),'tar'),Cube((-1.5,13,-5.4),(3,1,2),'tar'),Cube((1.6,9,-5.5),(1,1,2),'copper')]),
      Bone('globe','root',(-8,4,-6),[Cube((-11,4,-9),(6,2,6),'oak2'),Cube((-10.5,6,-8.5),(5,1,5),'snow'),Cube((-8.5,7,-6.5),(1,1,1),'beam'),Cube((-9.5,8,-7.5),(3,2,3),'leaf'),Cube((-8.5,10,-6.5),(1,1,1),'leaf')]),
      Bone('glass','globe',(-8,9,-6),[Cube((-11,6.5,-9),(6,6,6),'ice',G),Cube((-10,12.4,-8),(4,1,4),'ice',G)]),
      *[Bone(f'flake_{i}','globe',(x,12,z),[Cube((x-.5,11.4,z-.5),(1,1,1),'snow')]) for i,(x,z) in enumerate(((-9.6,-7.6),(-6.8,-4.6),(-9.4,-4.8),(-6.6,-7.4)),1)],
      Bone('hotel','root',(8,4,3),hotel({f:rows_of(1,2,1,4,2) for f in SIDES})+[Cube((4.6,9,-.6),(1,1,8),'snow'),Cube((6,17,1),(4,1,5),'snow'),Cube((7.5,18,3),(1,3,1),'ice'),Cube((7,4,-2),(2,3,1),'warm')]),
      Bone('frame','root',(8,4,3),hotel(F,list(F))+[Cube((4,4,-2),(1,9,1),'brass'),Cube((11,4,-2),(1,9,1),'brass'),Cube((3.5,9,-2.4),(9,1,2),'wood')]),
      Bone('smoke_1','root',(0,17,3),[Cube((-1,17,2.5),(2,1,2),'grey')]),Bone('smoke_2','root',(0,17,3),[Cube((-.5,17,3),(1,1,1),'grey')])]
def cold_anims():
    v=variants(('hotel','glass','flake_1','flake_2','flake_3','flake_4','smoke_1','smoke_2'),('frame',)); tilt={'ship':{'rotation':hold((-4,0,6),0,4)}}
    done={**v(True),**tilt}
    for i,lap in((1,2),(2,4),(3,2),(4,1)): done.update(falling(4,lap,4,f'flake_{i}'))
    for i,t0 in((1,0),(2,1)):
        pos,sc=[],[]
        for a in(0,2):
            t=a+t0
            pos+=[(t,(-1.5,-.5,0)),(t+1.6,(-3.5,4.5,1.5))]; sc+=[(t,(.3,)*3),(t+.5,ON),(t+1.6,(.2,)*3),(t+1.65,OFF)]
            if t+1.9<4: pos.append((t+1.9,(-1.5,-.5,0))); sc.append((t+1.9,OFF))
        ks=lambda q,r:sorted({**({0:r} if q[0][0]>0 else {}),**{k:w for k,w in q if k<=4},4:r}.items())
        pos=[(round(t,2),p) for t,p in pos if t<=3.95]; sc=[(round(t,2),p) for t,p in sc if t<=3.95]
        done[f'smoke_{i}']={'position':ks(pos,(-1.5,-.5,0)),'scale':ks(sc,(.3,)*3 if t0==0 else OFF)}
    done['ship']['rotation']=[(0,(-4,0,6)),(2,(-4,0,5)),(4,(-4,0,6))]
    return {'idle':(4,'loop',done),'unfinished':(4,'loop',{**v(False),**tilt})}
def cache():
    SAND=speckle('EBD6A4','F6E7C2','F6E7C2','D6BC84','D6BC84','BFA268'); SIDE=strata(('EBD6A4','D6BC84'),('D6BC84','C9AC72'),('8F8268','7A6E57'),('5E6670','545B65'))
    ROCKY=speckle('5E6670','6C747F','6C747F','4E555F','4E555F','4F7D7A')
    R={f:ROCKY for f in ALL6}
    def ripples(im): W,H=im.size; [im.putpixel((x,y),h('8AD0DE')) for x in range(W) for y in range(H) if (x+2*(y%3))%7<2 and y%3==0]; [im.putpixel((x,y),h('D9F3F8')) for x in range(W) for y in range(H) if (x in(0,W-1) or y in(0,H-1)) and (x+y)%3]
    def front(im): W,H=im.size; im.paste(MAT['gold2'][0],(0,0,1,H)); im.paste(MAT['gold2'][0],(W-1,0,W,H)); im.paste(MAT['gold2'][2],(0,H-1,W,H)); im.paste(MAT['gold2'][0],(3,0,4,H)); im.paste(MAT['gold2'][0],(W-4,0,W-3,H))
    def heap(im): [im.putpixel((x,y),(GLOW,GLOWL,h('F2B632'),GLOW)[(x*3+y*5)%4]) for x in range(im.size[0]) for y in range(im.size[1])]
    CH={f:front for f in SIDES}; lid=lambda im:(front(im) if im.size[1]<6 else [im.paste(MAT['gold2'][0],(x,0,x+1,im.size[1])) for x in(0,3,im.size[0]-4,im.size[0]-1)])
    chain=lambda x,z,y,k:Cube((x,y,z),(1,k,1),'tar',{f:(lambda im:[im.putpixel((0,j),h('8C95A0')) for j in range(0,im.size[1],2)]) for f in SIDES})
    planks=lambda im:[im.paste(MAT['oak2'][2],(0,y,im.size[0],y+1)) for y in range(1,im.size[1],2)]
    P={f:planks for f in SIDES}
    return [Bone('root',None,Z),
      Bone('land','root',Z,[Cube((-12,0,-12),(24,3,24),'sand',ground(SAND,SIDE)),Cube((-12,3,7),(24,2,5),'rock',R),
        # A piece of the cavern: two pillars and the roof they hold.
        Cube((-12,5,8),(5,14,4),'rock',R),Cube((8,5,8),(4,14,4),'rock',R),Cube((-7,5,10),(2,5,2),'rock',R),Cube((6,5,9),(2,3,3),'rock',R),Cube((-7,16,9),(2,3,3),'rock',R),Cube((5,17,9),(3,2,3),'rock',R),Cube((-12,19,3),(24,3,9),'rock',R),Cube((-9,22,5),(19,2,7),'rock',R),Cube((-8,17,4),(1,2,1),'rock'),Cube((9,16,5),(1,3,1),'rock'),Cube((10.5,17.5,3.5),(1,2,1),'rock'),
        # Coral.
        Cube((-11,3,-10),(1,4,1),'coral'),Cube((-10,5,-10),(1,1,1),'coral'),Cube((-9,5,-10),(1,2,1),'coral'),Cube((-11.5,3,-3),(2,2,2),'coral2'),Cube((9,3,-11),(2,1,2),'coral2'),Cube((10,3,-8),(1,3,1),'coral'),Cube((10,5,-7),(1,2,1),'coral'),Cube((10.5,3,2),(1,5,1),'leaf'),Cube((-11,5,6.5),(1,4,1),'leaf'),Cube((-6,3,-11.5),(1,1,1),'ivory')]),
      Bone('water','root',(0,3,-3),[Cube((-9,1.6,-9.5),(18,2,14),'sea',{'up':ripples})]),
      Bone('chest','root',(0,3,-3),[Cube((-6,3,-7),(12,5,8),'oak2',{**CH,'up':heap}),Cube((-5.4,7.6,-6.4),(11,1,7),'gold2',{f:heap for f in ALL6}),Cube((-3,8.2,-5),(4,1,3),'gold2',{f:heap for f in ALL6}),Cube((-1,5.5,-7.6),(2,2,1),'gold2',{'north':lambda im:im.putpixel((0,1),S1)}),
        *[Cube((x,2.8,z),(1,5,1),'gold2') for x in(-6.3,5.3) for z in(-7.3,.3)]]),
      Bone('lid','chest',(0,8,1),[Cube((-6,8,-7),(12,2,8),'oak2',{**CH,'up':lid}),Cube((-5.5,10,-6),(11,1,6),'oak2',{**CH,'up':lid}),Cube((-1,7.4,-7.8),(2,2,1),'gold2')]),
      # The wreck, in chains under the roof.
      Bone('wreck','root',(0,19,5),[Cube((-5,13,3.5),(10,2,4),'oak2',P),Cube((-6,14.9,3),(12,1,5),'oak2',P),Cube((-4,12,4.5),(8,1,2),'oak2',P),Cube((-7.5,15,4.5),(2,1,2),'oak2'),Cube((5.4,15,3.4),(1,3,4),'oak2',P),Cube((3,15.6,3.6),(3,1,4),'oak'),Cube((-1.5,15.6,5),(1,3,1),'beam'),Cube((-1.6,13.4,3.4),(2,1,1),'tar'),chain(-4.5,5,15.6,4),chain(2.2,5,15.6,4)]),
      Bone('scaffold','root',(0,5,5),[Cube((x,3,z),(1,10,1),'brass') for x in(-6,5) for z in(3.2,6.8)]+[Cube((-6.5,11.2,2.8),(13,1,5),'wood'),Cube((-6.4,7,2.9),(13,1,1),'wood')]),
      Bone('boards','root',(7,3,-9),[Cube((5,3,-11.5),(4,1,2),'wood'),Cube((5.5,4,-11.3),(3,1,2),'oak')])]
def cache_anims():
    v=variants(('lid',),('scaffold','boards')); done=v(True)
    done['lid']={**done['lid'],'rotation':[(0,(14,0,0)),(2,(16,0,0),S),(4,(14,0,0),S)]}
    done['water']={'position':[(0,Z),(2,(0,1,0),S),(4,Z,S)]}
    done['wreck']={'rotation':[(0,Z),(1,(0,0,3),S),(3,(0,0,-3),S),(4,Z,S)]}
    return {'idle':(4,'loop',done),'unfinished':(4,'loop',v(False))}
WORLDS={'world_cold_storage':(cold,cold_anims,{GLOW,GLOWL,*MAT['warm']}),'world_cache':(cache,cache_anims,{GLOW,GLOWL})}
def main():
    size,box=(128,256),[2.5,2.5,.75]; block=ASSETS/'textures/block'
    for name,(build,anims,shine) in WORLDS.items():
        bones,moves=build(),anims(); unflicker(bones); print(name,'texture used',pack(bones,size),'of',size[1]); tex,_=paint(bones,size); glow=Image.new('RGBA',size)
        for x in range(size[0]):
            for y in range(size[1]):
                if tex.getpixel((x,y)) in shine: glow.putpixel((x,y),tex.getpixel((x,y)))
        tex.save(block/f'{name}.png'); glow.save(block/f'{name}_glowmask.png')
        model=bbmodel(name,bones,moves,box,(tex,glow),size); model['geckolib_model_type']='Block'
        (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(model),newline='\n')
        (ASSETS/f'geo/block/{name}.geo.json').write_text(json.dumps(geo(name,bones,box,size),indent='\t')+'\n',newline='\n')
        (ASSETS/f'animations/block/{name}.animation.json').write_text(json.dumps(animations(moves),indent='\t')+'\n',newline='\n')
if __name__=='__main__': main()
