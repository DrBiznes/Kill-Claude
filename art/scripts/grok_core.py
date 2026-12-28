"""The core that flees into the sky (docs/FINALE.md 2c and 6).

    python3 art/scripts/grok_core.py      needs Pillow

16 pixels to a block, 1.2 blocks across with its plates in. The origin is under it: its middle is 12 px up. It flies, eye first, to the north.
"""
from mecha_kit import *
from mecha_grok import disc

MID_=(0,12,0)
def ball():
    X=lambda s,a,w: a if s>0 else -a-w
    def seam(im): bolted(im); W,H=im.size; im.paste(MAT['steel'][2],(W//2,0,W//2+1,H)) if W>6 else None
    P=same(seam); D=same(fill(MAT['ink'][2]))
    inner=[Cube((-4,8,-4),(8,8,8),'steel',{**same(fill(h('BFE4F6'))),**{k:(lambda im:(im.paste(COLD,(0,0,*im.size)),im.paste(h('BFD8E8'),(1,1,im.size[0]-1,im.size[1]-1)),im.paste(COLD,(3,3,5,5)))) for k in ALL}})]
    # Eight corners of a ball that can come apart.
    shells=[]
    for i,(sx,sy,sz) in enumerate((a,b,c) for b in(1,-1) for c in(-1,1) for a in(-1,1)):
        o=lambda s,m,a,w: m+(a if s>0 else -a-w)
        c=[Cube((o(sx,0,.5,5),o(sy,12,.5,5),o(sz,0,.5,5)),(5,5,5),'plate' if (i%3) else 'concrete',P),Cube((o(sx,0,.5,3),o(sy,12,5.5,2),o(sz,0,.5,3)),(3,2,3),'plate',P),Cube((o(sx,0,5.5,2),o(sy,12,.5,3),o(sz,0,.5,3)),(2,3,3),'plate',P)]
        if sz>0: c.append(Cube((o(sx,0,.5,3),o(sy,12,.5,3),5.5),(3,3,2),'plate',P))
        shells.append(Bone(f'shell_{i+1}','ball',(3*sx,12+3*sy,3*sz),c))
    ring=lambda n,cs: Bone(n,'ball',MID_,cs)
    lid=lambda y,k: Cube((-4.5,y,-8.6),(9,k,1),'plate',PANEL)
    return [Bone('root',None,Z),Bone('ball','root',MID_),Bone('heart','ball',MID_,inner),*shells,
        Bone('eye','ball',(0,12,-6),[Cube((-4,8,-7.6),(8,8,2),'steel',PLATE),Cube((-4,8,-7.66),(8,8,0),'steel',{'north':disc(3.9,1)},['north'])]),
        Bone('pupil','eye',(0,12,-7.7),[Cube((-1,11,-7.74),(2,2,0),'dark',{'north':fill('1B3A52')},['north'])]),
        Bone('lid_top','eye',(0,16,-8),[lid(14,3)]),Bone('lid_low','eye',(0,8,-8),[lid(7,3)]),
        # Plates that go round it, never quite level.
        ring('ring_a',[c for s in(-1,1) for c in(Cube((X(s,9,1),8,-3),(1,8,6),'concrete',same(slab)),Cube((X(s,10,1),10,-1.5),(1,4,3),'steel'))]),
        ring('ring_b',[c for s in(-1,1) for c in(Cube((-3,12+(9 if s>0 else -10),-3),(6,1,6),'plate',PANEL),Cube((-1.5,12+(10 if s>0 else -11),-1.5),(3,1,3),'steel'))]),
        ring('ring_c',[Cube((-3,9,9),(6,6,1),'concrete',{**same(slab),'south':order}),Cube((-1.5,10.5,10),(3,3,2),'steel')]),
        Bone('spark','ring_c',(0,12,12),[Cube((-1,11,12),(2,2,3),'steel',same(fill(COLD)))])]

REST={'lid_top':(None,(0,2.5,0)),'lid_low':(None,(0,-2.5,0)),'ring_a':((0,0,14),),'ring_b':((0,0,14),)}
SGN={i+1:(a,b,c) for i,(a,b,c) in enumerate((a,b,c) for b in(1,-1) for c in(-1,1) for a in(-1,1))}
def b(rot=Z,pos=Z,sc=ON): return {'ball':(rot,pos,sc)}
def e(x=0,y=0,k=1,top=2.5,low=-2.5,out=0): return {'eye':(None,(0,0,-out)),'pupil':(None,(x,y,0),(k,k,1)),'lid_top':(None,(0,top,0)),'lid_low':(None,(0,low,0))}
def rings(y,x=0,t=14,o=ON): return {'ring_a':((0,y,t),None,o),'ring_b':((x,0,t),None,o)}
def spread(d,r=0): return {f'shell_{i}':((r*c,0,-r*a),(d*a,d*q,d*c)) for i,(a,q,c) in SGN.items()}
def moves():
    M=Plain(REST); A=M.add; E='easeInOutCubic'; B='easeOutBack'
    A('idle',2,'loop',[(0,up(b(),e(),rings(0,0))),(.5,up(b((3,6,0),(0,.8,0)),e(1,0),rings(90,90)),),(1,up(b(Z,(0,0,0)),e(),rings(180,180))),(1.5,up(b((3,-6,0),(0,.8,0)),e(-1,0),rings(270,270))),(2,up(b(),e(),rings(360,360)))])
    A('flee',.5,'loop',[(0,up(b((0,0,-10),Z,(.94,.94,1.14)),e(0,1,.7),rings(0,0,30))),(.25,up(b((0,0,10),(0,.6,0),(.96,.96,1.1)),e(0,1,.7),rings(180,180,30)),S),(.5,up(b((0,0,-10),Z,(.94,.94,1.14)),e(0,1,.7),rings(360,360,30)),S)])
    # It looks, narrows its eye, and where it looked there is nothing. The white squares go at 0.6 s.
    A('telegraph_delete',.6,'hold',[(0,up(b(),e(),rings(0,0))),(.3,up(b((-10,0,0),(0,1,1)),e(0,0,1.8,2.5,-2.5),rings(120,120,40)),S),(.6,up(b((-6,0,0),(0,1,2),(1.08,1.08,.94)),e(0,-.5,.6,.4,-.6,1),rings(270,270,0,(1.15,1.15,1.15))),E)])
    A('attack_delete',.5,'once',[(0,up(b((-6,0,0),(0,1,2),(1.08,1.08,.94)),e(0,-.5,.6,.4,-.6,1),rings(270,270,0,(1.15,1.15,1.15)))),(.05,up(b((4,0,0),(0,0,4),(.92,.92,1.12)),e(0,0,2.2,3,-3,1.5),rings(270,270,0,(1.5,1.5,1.5))),Q),(.5,up(b(),e(),rings(360,360)),S)])
    # Out of breath on a landing: apart, and the light in the middle is what to hit.
    o=lambda d,y,r:up(b((6,0,0),(0,y,0)),e(0,-1.6,1,1,-1.6,4),spread(d,r),rings(0,0,60,(1.35,)*3),{'heart':(None,None,(1.1+.1*(d-3.5),)*3)})
    A('open_up',.4,'hold',[(0,up(b(),e(),rings(0,0))),(.1,up(b((-8,0,0),(0,2,0),(.9,1.12,.9)),e(0,0,1.8,3,-3),rings(0,0)),Q),(.3,o(5.5,-2,16),Q),(.4,o(4,-1.5,10),S)])
    A('open',1,'loop',[(0,o(4,-1.5,10)),(.5,o(3,-2.3,6),S),(1,o(4,-1.5,10),S)])
    A('close',.3,'once',[(0,o(4,-1.5,10)),(.15,up(b(Z,(0,.5,0),(.9,.9,.9)),e(0,0,.6,0,0),rings(0,0,14,(.9,)*3)),IN),(.3,up(b(),e(),rings(0,0)),B)])
    # "Are you sure?" Everything stops, the eye wide open.
    A('freeze',1,'loop',[(0,up(b((8,0,0),(0,1,0)),e(0,1,.35,3.2,-3.2),spread(1.2),rings(40,60,30))),(1,up(b((8,0,0),(0,1,0)),e(0,1,.35,3.2,-3.2),spread(1.2),rings(40,60,30)))])
    f=up(b((8,0,0),(0,1,0)),e(0,1,.35,3.2,-3.2),spread(1.2),rings(40,60,30)); far=up(b((8,0,0),(0,1,0)),e(0,1,.35,3.2,-3.2),spread(26,300),rings(40,60,30,(3,3,3)),{'heart':(None,None,(3.4,)*3)})
    gone={**{k:(v[0],v[1],OFF) for k,v in far.items() if k.startswith('shell')},'heart':(None,None,OFF),'ring_a':((0,40,30),None,OFF),'ring_b':((60,0,30),None,OFF),'ring_c':(None,None,OFF),'eye':(None,(0,-10,-30),OFF)}
    A('burst',1.2,'hold',[(0,f),*[(round(.05*i,2),up(f,{'heart':(None,None,(1+.12*i,)*3)},b((8,0,(-1)**i*2),(0,1,0)))) for i in range(1,8)],(.4,up(f,{'heart':(None,None,(.3,)*3)},b((8,0,0),(0,1,0),(.8,)*3))),(.55,far,Q),(1.2,up(far,gone),IN)])
    st=up(b(),e(),rings(0,0))
    A('spawn',.6,'once',[(0,st),(.6,st)],None,{'root':{'scale':[(0,OFF),(.4,(1.15,)*3,'easeOutQuad'),(.6,ON,S)],'rotation':[(0,(0,-540,0)),(.6,Z,'easeOutCubic')]}})
    M.out['hurt']=HURT
    return M.out
if __name__=='__main__': deliver_big('grok_core',ball(),moves(),[2,2,1],(128,128),(h('BFE4F6'),h('BFD8E8'),h('D3E6F2')))
