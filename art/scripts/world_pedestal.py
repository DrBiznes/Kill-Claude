"""The stand the Keeper puts the next world on between two layers (docs/CAMERA.md §4d): a slim foot and a plate, wood and
brass like the workshop's table. The plate's top is at 12 pixels, the table's height, and nothing rises above it: the world,
24 pixels wide on the table and drawn 1.5 times as big here, stands there. Nothing glows.

    python3 art/scripts/world_pedestal.py      needs Pillow
"""
import json
from hub_models import *
from subagents import ASSETS, animations, geo

def pedestal():
    def plate(im):   # boards, a brass line let in, and a darker middle where the world stands
        W,H=im.size
        for x in range(0,W,5): [im.putpixel((x,y),h('5C4023')) for y in range(H)]
        for x in range(W):
            for y in range(H):
                edge=min(x,y,W-1-x,H-1-y)
                if edge==2: im.putpixel((x,y),h('D9A441') if (x+y)%7 else h('F3CE74'))
                elif edge>3 and x%5: im.putpixel((x,y),h('6E4C2C'))
    def rim(im):   # the brass edge: a light line, studs, a dark line under it
        W,H=im.size
        for x in range(W):
            im.putpixel((x,0),h('F3CE74')); im.putpixel((x,H-1),h('6B3F10'))
            if x%6==2: im.putpixel((x,0),h('FFF0C0'))
    def band(im):
        W,H=im.size
        for x in range(W): im.putpixel((x,H//2),h('C46F4C'))
    def grain(im):
        W,H=im.size
        for x in range(2,W-1,3): [im.putpixel((x,y),h('6F4F2D')) for y in range(1,H-1)]
    SIDE={f:rim for f in SIDES}
    FOOT={f:band for f in SIDES}
    return [Bone('root',None,Z),
      Bone('foot','root',Z,[
        *[Cube((x,0,z),(4,1,4),'brass') for x in(-10,6) for z in(-10,6)],
        Cube((-9,1,-9),(18,2,18),'spruce',{**FOOT,'up':grain}),
        Cube((-5,3,-5),(10,1,10),'brass'),
        Cube((-4,4,-4),(8,3,8),'spruce',{f:grain for f in SIDES}),
        Cube((-5,7,-5),(10,1,10),'brass'),
        Cube((-8,8,-8),(16,2,16),'beam',FOOT)]),
      # Under the plate, out to near its edge.
      Bone('braces','foot',(0,9,0),[Cube((-13,9,-1),(26,1,2),'beam'),Cube((-1,9,-13),(2,1,26),'beam')]),
      # 32 wide with its brass edge. The edge lies round the boards, not over them, so no two faces share a place.
      Bone('plate','root',(0,11,0),[Cube((-15,10,-15),(30,2,30),'spruce',{'up':plate}),
        Cube((-16,10,-16),(32,2,1),'gold',SIDE),Cube((-16,10,15),(32,2,1),'gold',SIDE),
        Cube((-16,10,-15),(1,2,30),'gold',SIDE),Cube((15,10,-15),(1,2,30),'gold',SIDE)])]

NAME,SIZE,BOXY='world_pedestal',(128,128),[3,1.5,.5]
def main():
    bones,moves=pedestal(),{'idle':(1,'loop',{'plate':{'position':hold(Z,0,1)}})}
    layout(bones,SIZE); tex,_=paint(bones,SIZE)
    tex.save(BLOCK/f'{NAME}.png')
    model=bbmodel(NAME,bones,moves,BOXY,(tex,),SIZE); model['geckolib_model_type']='Block'
    (ROOT/f'art/models/{NAME}.bbmodel').write_text(json.dumps(model),newline='\n')
    (ASSETS/f'geo/block/{NAME}.geo.json').write_text(json.dumps(geo(NAME,bones,BOXY,SIZE),indent='\t')+'\n',newline='\n')
    (ASSETS/f'animations/block/{NAME}.animation.json').write_text(json.dumps(animations(moves),indent='\t')+'\n',newline='\n')
if __name__=='__main__': main()
