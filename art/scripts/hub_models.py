"""The hub's models (docs/HUB.md 4b): so far the jukebox in Claude's house. Block entities, made like next_crew.py.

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
    away,rest=(0,0,30),Z
    return {
     'idle':(2,'loop',{**lit(2,False),**tr(record=hold(Z,0,2),arm=hold(away,0,2))}),
     'play':(2,'loop',{**lit(2,True),**tr(record=[(i/2,(0,0,-90*i)) for i in range(5)],arm=wag(2,(0,0,-34),(0,0,-37)),front=(None,beat),sleeves=(None,[(t,(0,-v[2]*.6,0),*e) for t,v,*e in beat]))}),
     # The arm swings aside, the record goes up into the case, the next one comes down.
     'change':(1,'once',{**lit(1,True),**tr(arm=[(0,(0,0,-34)),(.15,away,Q),(.85,away),(1,(0,0,-34),S)],record=([(0,Z),(1,Z)],[(0,Z),(.15,Z),(.4,(0,7,0),IN),(.55,(0,7,0)),(.8,Z,Q),(1,Z)],[(0,ON),(.25,ON),(.4,(.5,)*3),(.55,(.5,)*3),(.7,ON),(1,ON)]),
        record_label=(None,None,[(0,ON),(.4,ON),(.45,OFF),(.5,OFF),(.55,ON),(1,ON)]))})}

MODELS={'hub_jukebox':(jukebox,jukebox_anims,[2,3,1],(128,128),LIT_JUKEBOX)}
def main():
    for name,(build,anims,box,size,lit) in MODELS.items():
        bones=build(); layout(bones,size); tex,glow=paint(bones,size)
        glow=Image.new('RGBA',size)
        for x in range(size[0]):
            for y in range(size[1]):
                if tex.getpixel((x,y)) in lit: glow.putpixel((x,y),tex.getpixel((x,y)))
        tex.save(BLOCK/f'{name}.png'); glow.save(BLOCK/f'{name}_glowmask.png')
        model=bbmodel(name,bones,anims(),box,(tex,glow),size); model['geckolib_model_type']='Block'
        (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(model),newline='\n')
if __name__=='__main__': main()
