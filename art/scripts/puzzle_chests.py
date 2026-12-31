"""Three more puzzle chests (docs/CHESTS.md 5b): weapon, medical, supply. The small one, the block and the seal are puzzle_models.py's.

    python3 art/scripts/puzzle_chests.py      needs Pillow

Told apart from 25 blocks by outline: two huge crossed swords over a long low case, a heart on a narrow vial, a small open crate with arrows in it.
Same bone and animation names and times as the models they replace. What glows because it is alive (runes, heart) sits in bones of its own and goes
out in `empty`.
"""
from puzzle_models import *
from chest_models import LIQ, LIQL, LIQD, Look, note, trunk

SUNK=(.9,.4,.9)
PULL=[(0,WHOLE),(1.8,WHOLE),(1.95,(1.12,1.12,1),Q),(2.2,WHOLE,S),(3,WHOLE)]
SIDE={'l':-1,'r':1}

def small_seal(parent,cx,cy,z,n):
    """The wax star, n across (odd), for what is too narrow for the big one."""
    m=n//2; r=m*m+m*.6
    def ch(x,y):
        a,b=x-m,y-m; far=a*a+b*b
        if far>r: return CLEAR
        if (a==0 or b==0) and far<=(m-1)**2 or abs(a)==abs(b) and far<=(m-1)**2*.9: return h('FFF0E0')
        return (WAX[0] if a+b>0 else WAX[3]) if far>(m-.6)**2 else WAX[2]
    def part(x0): return lambda im: [im.putpixel((x,y),ch(x+x0,y)) for x in range(im.size[0]) for y in range(n)]
    half=lambda name,x,w,x0: Bone(name,'lock',(x+w/2,cy,z),[cube((x,cy-n/2,z-1),(w,n,0),'wax',{'north':part(x0)},['north'])])
    return [Bone('lock',parent,(cx,cy,z)),half('seal_left',cx-.5,m+1,0),half('seal_right',cx-.5-m,m,m+1)]
def wax_off(s,length,floor):
    """Half a seal flies off to its side and is gone before it lies still."""
    t=lambda f: round(round(f*length/.05)*.05,2)
    return {'position':[(0,Z),(.05,(s*.8,0,-.8),Q),(t(.45),(s*8,2,-5),Q),(t(.8),(s*10,floor,-6),IN),(length,(s*10,floor,-6))],
            'rotation':[(0,Z),(t(.8),(0,0,s*140),Q),(length,(0,0,s*140))],
            'scale':[(0,WHOLE),(t(.65),WHOLE),(t(.8),NONE_),(length,NONE_)]}
def wax_pose(floor=None): return {n:(Z,Z,WHOLE) if floor is None else ((0,0,s*140),(s*10,floor,-6),NONE_) for n,s in (('seal_left',1),('seal_right',-1))}
WAX_SHAKE={n:{'position':[(0,Z),(.1,(s*.2,0,0)),(.15,Z),(.25,(s*.4,0,0)),(.3,(s*.1,0,0)),(.4,Z)]} for n,s in (('seal_left',1),('seal_right',-1))}
WAX_PULL={'seal_left':{'scale':PULL},'seal_right':{'scale':PULL}}
RATTLES=tr(root=([(0,Z),(.05,(0,0,2.5)),(.1,(0,0,-2.5)),(.15,(0,0,2)),(.2,(0,0,-2)),(.25,(0,0,1)),(.4,Z,S)],None))
LIGHT_UP={'light':{'scale':[(0,NONE_),(.15,WHOLE),(.4,WHOLE)]}}
SINK={n:{'scale':[(0,WHOLE),(.1,WHOLE),(.2,SUNK,Q),(.6,SUNK)]} for n in('light','dark')}
GO_OUT={'light':{'scale':[(0,SUNK),(.2,NONE_),(.5,NONE_)]}}
def shiver(at,far,n=8):
    """Knocks from `at` towards `far` and back, harder each time, .4 s."""
    return [(0,at)]+[(round(.05*i,2),tuple(a+(b-a)*(i/n if i%2 else .1) for a,b in zip(at,far))) for i in range(1,n)]+[(.4,at)]
def each(fn):
    """fn(name, sign) for the left and the right one of everything."""
    return {k:v for n,s in SIDE.items() for k,v in fn(n,s).items()}

# ---- Weapon: a long low case, barred by two swords as long as itself, 40 x 31 x 20 ---------------------------------------

CROSS=15; LEAN=50
def enamel(im):
    """Red in a midnight bevel."""
    panel()(im); W,H=im.size
    if W>6 and H>5:
        for x in range(2,W-2):
            for y in range(2,H-2): im.putpixel((x,y),RED[4] if y==2 else RED[1] if y==H-3 or x==W-3 else RED[3] if (x+y)%9==0 else RED[2])
def blade(im):
    """Two ground edges and a dark groove, in which the rune lies."""
    W,H=im.size
    for y in range(H):
        for x in range(W): im.putpixel((x,y),STEEL[4] if x==0 else IRON[4] if x==1 else IRON[2] if x==W-2 else IRON[1] if x==W-1 else STEEL[1])
def grip(im):
    for x in range(im.size[0]):
        for y in range(im.size[1]): im.putpixel((x,y),RED[1 if (x+y)%3==0 else 3])
ENAMEL=all_(enamel); BLADE={'north':blade,'south':blade}; GRIP=all_(grip)
MAT['rune']=(GLOWS['red'],)*5
def sword(s,z):
    """Upright with its tip up; the poses lay it across. The front one leans to +x."""
    n,y=('r' if s>0 else 'l'),CROSS; at=(0,y,z+1); g=z-1 if s>0 else z   # the guards touch and don't cut into each other
    return [Bone(f'sword_{n}','root',at,[cube((-3,y-5,z),(6,27,2),'iron2',BLADE),bar((-2,y+22,z),(4,2,2),IRON),bar((-1,y+24,z),(2,2,2),IRON),
        bar((-6,y-8,g),(12,3,3),GOLD),bar((-8,y-7,g),(2,4,3),GOLD),bar((6,y-7,g),(2,4,3),GOLD),
        cube((-1.5,y-14,z-.5),(3,6,3),'red2',GRIP),bar((-2.5,y-18,z-1),(5,4,4),GOLD)]),
     Bone(f'rune_{n}',f'sword_{n}',at,[cube((-1,y+8,z),(2,12,2),'rune',grow=.15),cube((-1.5,y-17,z-1),(3,2,4),'rune',grow=.15)])]
def weapon():
    base=[]
    for i,x in enumerate((-17.5,-5.5,6.5)):
        base.append(cube((x,0,-7),(11,6,16),'night',PANEL))
        if i!=1: base+=[block((x,0,-7),(11,6,16),(i-1,-1,sz))[1] for sz in(-1,1)]
    bones=[Bone('root',None,Z),Bone('body','root',Z,base)]
    for n,s in SIDE.items():
        o,sz=(.5 if s>0 else -17.5,7,-7),(17,7,16)
        bones.append(Bone(f'top_{n}','root',(s*9,10.5,1),block(o,sz,(s,1,-1),paint=ENAMEL)+block(o,sz,(s,1,1))[1:]))
    core=(0,1,1)
    bones+=[Bone('dark','body',core,[cube((-15.5,1,-5),(31,11,12),'void',all_(fill(NIGHT[0])))]),
        Bone('light','body',core,[cube((-16.5,1,-6),(33,12,14),'core',all_(fill(WHITE)))]),
        Bone('cradle','body',core,[bar((-7,4,-3),(14,2,8),GOLD),bar((-2,1,-1),(4,3,4),IVORY)]),Bone('items','body',(0,10,0))]
    bones+=sword(1,-11)+sword(-1,-9)+seal('root',0,CROSS,-11.1)
    bones.append(note('top_r',(8,14.1,-2),'up'))
    return bones
def weapon_anims():
    # Barred, a nudge, and stuck in the ground to the left and right of it, hilts up.
    held=lambda s,d=0: ((0,0,-s*(LEAN+d)),Z)
    planted=lambda s,lean=0,deep=0: ((0,0,-s*(180+lean)),(s*22,5-deep,0))
    def pose(swords,top=Z,roll=0,turn=0,light=NONE_,dark=WHOLE,cradle=Z,floor=None,rune=WHOLE):
        p={'light':(None,None,light),'dark':(None,None,dark),'cradle':(None,cradle),**wax_pose(floor)}
        for n,s in SIDE.items():
            p[f'sword_{n}']=swords(s); p[f'rune_{n}']=(None,None,rune); p[f'top_{n}']=((0,s*turn,-s*roll),(s*top[0],top[1],top[2]))
        return p
    r=Rig(shut=pose(held),ajar=pose(lambda s:held(s,-2),top=(0,.6,0),light=WHOLE),
          open=pose(planted,top=(7,2,1),roll=13,turn=6,light=SUNK,dark=SUNK,cradle=(0,4,0),floor=-13),
          empty=pose(lambda s:planted(s,14,2),top=(4,-1,1),turn=-7,dark=SUNK,cradle=(0,-1,0),floor=-13,rune=NONE_))
    def burst(n,s):
        late=0 if s>0 else .05; t=lambda v: round(v+late,2)
        return {f'sword_{n}':{'rotation':[(0,held(s,-2)[0]),(.05,held(s,6)[0]),(t(.4),(0,0,-s*180),Q),(.6,(0,0,-s*180))],
                 'position':[(0,Z),(.05,Z),(t(.2),(s*13,13,-1),Q),(t(.35),(s*22,14,0),S),(t(.45),(s*22,3.6,0),IN),(t(.5),(s*22,5.4,0),Q),(.6,(s*22,5,0),S)]},
                f'top_{n}':{'rotation':[(0,Z),(.15,Z),(.3,(0,s*12,-s*24),Q),(.45,(0,s*4,-s*10),S),(.6,(0,s*6,-s*13),S)],
                 'position':[(0,(0,.6,0)),(.1,(0,-.8,0),Q),(.15,(0,-.8,0)),(.3,(s*9,5,1.5),Q),(.45,(s*6.5,1.5,1),S),(.6,(s*7,2,1),S)]}}
    return {'idle':r.anim(3,'loop','shut','shut',{**WAX_PULL,**each(lambda n,s:{f'rune_{n}':{'scale':[(0,WHOLE),(1.5,(.5,1,1),S),(3,WHOLE,S)]}})}),
     'near':r.anim(.4,'hold','shut','ajar',{**LIGHT_UP,**each(lambda n,s:{f'top_{n}':{'position':[(0,Z),(.2,(s*.4,1.4,0),Q),(.4,(0,.6,0),S)]}})}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLES,**each(lambda n,s:{f'sword_{n}':{'rotation':[(t,(0,0,-s*(LEAN-2+d))) for t,d in((0,0),(.05,4),(.1,-1),(.15,3),(.2,0),(.3,1),(.4,0))]}})}),
     'strain':r.anim(.4,'once','ajar','ajar',{**WAX_SHAKE,**each(lambda n,s:{f'sword_{n}':{'rotation':shiver(held(s,-2)[0],held(s,-9)[0])},f'top_{n}':{'position':shiver((0,.6,0),(s*1.4,1.8,0))}})}),
     'open':r.anim(.6,'once','ajar','open',{**SINK,**each(burst),'seal_left':wax_off(1,.6,-13),'seal_right':wax_off(-1,.6,-13),
        'cradle':{'position':[(0,Z),(.2,(0,-1,0),Q),(.3,(0,6,0),Q),(.45,(0,3.5,0),S),(.6,(0,4,0),S)]}}),
     'opened':r.anim(2,'loop','open','open',each(lambda n,s:{f'top_{n}':{'position':[(0,(s*7,2,1)),(1,(s*7,2+s*.8,1),S),(2,(s*7,2,1),S)]},f'rune_{n}':{'scale':[(0,WHOLE),(1,(.5,1,1),S),(2,WHOLE,S)]}})),
     'empty':r.anim(.5,'hold','open','empty',{**GO_OUT,**each(lambda n,s:{f'top_{n}':{'position':[(0,(s*7,2,1)),(.3,(s*4,-1,1),IN),(.35,(s*4,-.4,1),Q),(.4,(s*4,-1,1),IN),(.5,(s*4,-1,1))]},f'rune_{n}':{'scale':[(0,WHOLE),(.25,NONE_,IN),(.5,NONE_)]}})})},.3

# ---- Medical: a heart as big as a head on a narrow vial, 21 x 32 x 14 ------------------------------------------------------

# One half of the heart, from the middle outwards: (y, height, from x, to x). The frame, and what glows in it.
RIM=[(16,2,0,2),(18,2,0,4),(20,2,0,6),(22,2,0,8),(24,5,0,10),(29,1,1,10),(30,1,2,9),(31,1,3,8)]
FLESH=[(18,2,0,2),(20,2,0,4),(22,2,0,6),(24,4,0,8),(28,1,1,8),(29,1,3,7)]
MINT=GLOWS['green']; DEAD=h('1F5238')
MAT['mint']=(MINT,MINT,MINT,h('B8F7C8'),LIQ); MAT['dead']=(DEAD,h('2B6A49'),h('17402B'),h('2B6A49'),h('17402B'))
MID=h('5BD97E'); LIT|={h('B8F7C8'),MID}
def white_rim(im): W,H=im.size; im.paste(IVORY[3],(0,0,W,H)); im.paste(IVORY[2],(0,H-1,W,H))
RIM_PAINT={**all_(white_rim,SIDES),'up':fill(IVORY[4]),'down':fill(IVORY[1])}
# Deeper towards the tip.
MINTS=[all_(fill(c),SIDES) for c in(LIQ,LIQ,MID,MINT,MINT,MINT)]; SHINE=dict(MINTS[3],north=both(fill(MINT),lambda im: im.paste(WHITE,(2,0,5,2))))
def half_heart(n,s):
    x=lambda a,b: .5+a if s>0 else -.5-b
    at=(s*.5,16,0)
    flesh=lambda mat,paint,grow: [cube((x(a,b),y,-5),(b-a,k,10),mat,paint(i),None,grow) for i,(y,k,a,b) in enumerate(FLESH)]
    # The gleam of the hearts on the health bar is on the half to the viewer's left.
    return [Bone(f'heart_{n}','heart',at,[cube((x(a,b),y,-4),(b-a,k,8),'ivory2',RIM_PAINT) for y,k,a,b in RIM]),
        # Either the one or the other shows.
        Bone(f'dead_{n}',f'heart_{n}',at,flesh('dead',lambda i:None,.03)),
        Bone(f'glow_{n}',f'heart_{n}',at,flesh('mint',lambda i: SHINE if i==3 and s>0 else MINTS[i],.03))]
def vial(im):
    W,H=im.size; im.paste(CLEAR,(0,0,W,H)); g=h('D5EDF0')
    for y in range(H): im.putpixel((0,y),g); im.putpixel((W-1,y),g)
    for i in range(3): im.putpixel((2+i,4-i),h('F4FCFD'))
def bubbly(im):
    for y in range(im.size[1]):
        for x in range(im.size[0]): im.putpixel((x,y),LIQL if y<1 or hash_(x,y,9)%11==0 else LIQD if hash_(x//2,y//2,5)%6==0 else LIQ)
BUBBLY=all_(bubbly,SIDES)
def medical():
    neck=both(metal(IVORY),lambda im: im.paste(NIGHT[0],(4,3,8,7)))
    foot=[bar((-6,8,-5),(12,1,10),IVORY),bar((-6,15,-5),(12,1,10),IVORY,up=neck)]+[bar((x,9,z),(1,6,1),IVORY) for x in(-6,5) for z in(-5,4)]
    foot.append(cube((-6.5,1,-4.5),(13,6,9),'void',all_(fill(NIGHT[0]))))
    bones=[Bone('root',None,Z),Bone('body','root',Z,foot)]
    for n,s in SIDE.items():
        o,sz=(.5 if s>0 else -8.5,0,-6.5),(8,8,13); bones.append(Bone(f'base_{n}','root',(s*4,0,0),block(o,sz,(s,-1,-1))+block(o,sz,(s,-1,1))[1:]))
    bub=lambda i,x,z: Bone(f'bubble_{i}','body',(x,11,z),[cube((x-1,10,z-1),(2,2,2),'liquid')])
    core=(0,1,0)
    bones+=[Bone('dark','body',core,[cube((-.5,17,-3),(1,11,6),'void',all_(fill(NIGHT[0])))]),
        Bone('light','body',core,[cube((-7.5,1,-5.5),(15,6,11),'core',all_(fill(WHITE))),cube((-.5,16,-4),(1,13,8),'core',all_(fill(WHITE)))]),
        Bone('liquid','body',(0,9,0),[cube((-4,9,-3.5),(8,6,7),'liquid',BUBBLY)]),bub(1,-2,-2),bub(2,2,-2),bub(3,1,2),
        # What the heart was the stopper of.
        Bone('jet','body',(0,16,0),[cube((-2,16,-2),(4,9,4),'liquid',BUBBLY),cube((-3,24.5,-3),(6,2,6),'liquid',BUBBLY)]),
        Bone('glass','body',(0,9,0),[cube((-5,9,-4.5),(10,6,9),'glass',{**all_(vial,SIDES),'up':fill(CLEAR),'down':fill(CLEAR)})]),
        Bone('items','body',(0,18,0)),Bone('heart','root',(0,24,0))]
    for n,s in SIDE.items(): bones+=half_heart(n,s)
    bones+=small_seal('root',0,4.5,-6.4,9)
    bones.append(note('body',(-2,9.5,-5.2),'north'))
    return bones
def medical_anims():
    lev=lambda k: (1,k,1)
    def pose(lean=0,out=Z,base=0,liquid=.7,jet=0,light=NONE_,dark=WHOLE,floor=None,alive=WHOLE):
        p={'light':(None,None,light),'dark':(None,None,dark),'liquid':(None,None,lev(liquid) if liquid else NONE_),'jet':(None,None,lev(jet) if jet else NONE_),'heart':(None,None,WHOLE),**wax_pose(floor),
           **{f'bubble_{i}':(None,Z,NONE_) for i in(1,2,3)}}
        for n,s in SIDE.items(): p[f'heart_{n}']=((0,0,-s*lean),(s*out[0],out[1],out[2])); p[f'glow_{n}']=(None,None,alive); p[f'dead_{n}']=(None,None,NONE_ if alive==WHOLE else WHOLE); p[f'base_{n}']=(None,(s*base,0,0))
        return p
    r=Rig(shut=pose(),ajar=pose(lean=2,light=WHOLE),full=pose(lean=2,liquid=1,light=WHOLE),
          open=pose(lean=42,out=(5,-1,0),base=1,liquid=1,jet=1,dark=NONE_,floor=-3),
          # In two, on the ground to the left and right of it.
          empty=pose(lean=97,out=(9,-5.5,0),liquid=0,dark=NONE_,floor=-3,alive=NONE_))
    def bub(length,*when):
        out={}
        for i,t in enumerate(when,1):
            a,b,c,d=(round(t+v,2) for v in(.3,.5,.55,.6))
            out[f'bubble_{i}']={'position':[(0,Z),(t,Z),(b,(0,3,0),S),(c,(0,3,0)),(d,Z),(length,Z)],'scale':[(0,NONE_),(t,NONE_),(a,WHOLE,S),(b,(1.3,1.3,1.3)),(c,NONE_),(length,NONE_)]}
        return out
    big=lambda k: (k,k,1+(k-1)*.5)
    beat={'heart':{'scale':[(0,WHOLE)]+[k for t in(0,1.5) for k in((round(t+.15,2),big(1.1),Q),(round(t+.3,2),WHOLE,S),(round(t+.45,2),big(1.06),Q),(round(t+.65,2),WHOLE,S))]+[(3,WHOLE)]}}
    wing=lambda n,s: {f'heart_{n}':{'rotation':[(0,(0,0,-s*2)),(.15,(0,0,s*1)),(.35,(0,0,-s*56),Q),(.5,(0,0,-s*37),S),(.6,(0,0,-s*42),S)],'position':[(0,Z),(.15,(-s*.4,-.5,0),Q),(.35,(s*7,1,0),Q),(.5,(s*4.5,-1.5,0),S),(.6,(s*5,-1,0),S)]},
        f'base_{n}':{'position':[(0,Z),(.1,Z),(.2,(s*2,0,0),Q),(.4,(s*1,0,0),S),(.6,(s*1,0,0))]}}
    sink={'scale':[(0,WHOLE),(.15,WHOLE),(.25,NONE_,Q),(.6,NONE_)]}
    return {'idle':r.anim(3,'loop','shut','shut',{**WAX_PULL,**beat,**bub(3,.3,1.2,2.1),'liquid':{'scale':wag(3,lev(.7),lev(.75))}}),
     'near':r.anim(.4,'hold','shut','ajar',{**LIGHT_UP,'heart':{'scale':[(0,WHOLE),(.15,big(1.18),Q),(.4,WHOLE,S)]}}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**RATTLES,'liquid':{'scale':[(0,lev(.7)),(.1,lev(.8)),(.2,lev(.6)),(.3,lev(.75)),(.4,lev(.7),S)]}}),
     'strain':r.anim(.4,'once','ajar','full',{**WAX_SHAKE,'liquid':{'scale':[(0,lev(.7)),(.35,WHOLE,IN),(.4,WHOLE)]},
        'heart':{'scale':[(0,WHOLE),(.1,big(1.08)),(.15,WHOLE),(.2,big(1.13)),(.25,WHOLE),(.3,big(1.18)),(.35,big(1.02)),(.4,WHOLE)]},
        **each(lambda n,s:{f'heart_{n}':{'rotation':shiver((0,0,-s*2),(0,0,-s*8))}})}),
     'open':r.anim(.6,'once','full','open',{'light':sink,'dark':sink,**each(wing),'seal_left':wax_off(1,.6,-3),'seal_right':wax_off(-1,.6,-3),
        'jet':{'scale':[(0,NONE_),(.2,(1,.05,1)),(.35,(1.1,1.35,1.1),Q),(.5,(1,.85,1),S),(.6,WHOLE,S)]}}),
     'opened':r.anim(2,'loop','open','open',{**bub(2,.2,.7,1.2),'jet':{'scale':[(0,WHOLE),(.5,(.92,1.12,.92),S),(1,(1.06,.92,1.06),S),(1.5,(.95,1.06,.95),S),(2,WHOLE,S)]},
        **each(lambda n,s:{f'heart_{n}':{'rotation':wag(2,(0,0,-s*42),(0,0,-s*47))}})}),
     'empty':r.anim(.5,'hold','open','empty',{'jet':{'scale':[(0,WHOLE),(.2,NONE_,IN),(.5,NONE_)]},'liquid':{'scale':[(0,WHOLE),(.4,(1,.04,1),IN),(.45,NONE_),(.5,NONE_)]},
        **each(lambda n,s:{f'heart_{n}':{'rotation':[(0,(0,0,-s*42)),(.3,(0,0,-s*97),IN),(.5,(0,0,-s*97))],'position':[(0,(s*5,-1,0)),(.3,(s*9,-5.5,0),IN),(.35,(s*9,-4.7,0),Q),(.4,(s*9,-5.5,0),IN),(.5,(s*9,-5.5,0))]},
            f'glow_{n}':{'scale':[(0,WHOLE),(.3,WHOLE),(.35,NONE_),(.5,NONE_)]},f'dead_{n}':{'scale':[(0,NONE_),(.25,NONE_),(.3,WHOLE),(.5,WHOLE)]}})})},.35

# ---- Supply: a small crate that is half open already, 16 x 12 x 15, its arrows 21 high ---------------------------------------

def slats(im):
    wood(PINE,3,seed=2)(im); W,H=im.size
    for y in range(2,H,3):
        for x in range(1,W-1): im.putpixel((x,y),h('2E1D0E'))
def label(im): W,H=im.size; im.paste(KR,(0,0,W,H)); im.paste(STR,(W//2-1,0,W//2+1,H)); im.paste(STR,(0,H//2,W,H//2+1))
def fletch(im):
    for x in range(im.size[0]):
        for y in range(im.size[1]): im.putpixel((x,y),CLEAR if x==2 else h('CFCABB') if (x+y)%3==0 else h('F6F3EA'))
def supply():
    L=Look(PINE,OAK,hollow(PINE),panel=slats,trim=IVORY,post=2)
    bones=[Bone('root',None,Z),Bone('body','root',Z,trunk((-7,0,-6.5),(14,9,13),L))]
    for n,s in SIDE.items():
        o,sz=(2 if s>0 else -8,9,-7.5),(6,3,15); bones.append(Bone(f'lid_{n}','root',(s*5,10.5,0),block(o,sz,(s,1,-1),cap=2)+block(o,sz,(s,1,1),cap=2)[1:]))
    def arrow(x,z,top): return [cube((x-.5,2,z-.5),(1,top-2,1),'walnut'),cube((x-2.5,top-6,z),(5,5,0),'ivory',{'north':fletch,'south':fletch},['north','south']),cube((x,top-6,z-2.5),(0,5,5),'ivory',{'east':fletch,'west':fletch},['east','west'])]
    bones+=[Bone('stuff','body',(0,2,0),arrow(-1,1,21)+arrow(1.5,3,18)+arrow(-1,5,19)+[cube((-2,3,-5.5),(4,9,5),'kraft',{f:label for f in('north','south','up')}),
            cube((-5,1.5,-3),(3,5,4),'kraft'),cube((2,1.5,-1),(3,4,4),'ivory')]),
        Bone('light','body',(0,7.5,0),[cube((-5,7.5,-4.5),(10,0,9),'white',None,['up'])]),Bone('items','body',(0,9,0))]
    bones+=small_seal('root',0,4.5,-6.6,7)
    bones.append(note('lid_r',(3,12.1,-3),'up'))
    return bones
def supply_anims():
    def pose(lid=Z,roll=0,light=NONE_,stuff=(Z,WHOLE),floor=None):
        p={'light':(None,None,light),'stuff':(None,*stuff),**wax_pose(floor)}
        for n,s in SIDE.items(): p[f'lid_{n}']=((0,0,-s*roll),(s*lid[0],lid[1],lid[2]))
        return p
    # Each half of the lid leans against its side of the crate.
    aside=dict(lid=(5.5,-6.8,0),roll=68)
    r=Rig(shut=pose(),ajar=pose(lid=(.5,0,0),light=WHOLE),open=pose(**aside,light=WHOLE,stuff=((0,1,0),WHOLE),floor=-3),empty=pose(**aside,stuff=(Z,NONE_),floor=-3))
    return {'idle':r.anim(3,'loop','shut','shut',WAX_PULL),
     'near':r.anim(.4,'hold','shut','ajar',{**LIGHT_UP,'stuff':{'position':[(0,Z),(.15,(0,1,0),Q),(.3,Z,IN),(.4,Z)]}}),
     'refuse':r.anim(.4,'once','ajar','ajar',RATTLES),
     'strain':r.anim(.4,'once','ajar','ajar',{**WAX_SHAKE,**each(lambda n,s:{f'lid_{n}':{'position':shiver((s*.5,0,0),(s*1.5,.8,0))}})}),
     'open':r.anim(.3,'once','ajar','open',{**each(lambda n,s:{f'lid_{n}':{'position':[(0,(s*.5,0,0)),(.1,(s*6,4,0),Q),(.25,(s*5.5,-6.8,0),IN),(.3,(s*5.5,-6.8,0))],'rotation':[(0,Z),(.1,(0,0,-s*30)),(.25,(0,0,-s*68)),(.3,(0,0,-s*68))]}}),
        'seal_left':wax_off(1,.3,-3),'seal_right':wax_off(-1,.3,-3),'stuff':{'position':[(0,Z),(.05,(0,-1,0)),(.15,(0,4,0),Q),(.3,(0,1,0),IN)]}}),
     'opened':r.anim(2,'loop','open','open'),
     'empty':r.anim(.5,'hold','open','empty',{'light':{'scale':[(0,WHOLE),(.2,NONE_),(.5,NONE_)]},'stuff':{'position':[(0,(0,1,0)),(.2,Z,IN),(.5,Z)],'scale':[(0,WHOLE),(.2,NONE_,IN),(.5,NONE_)]}})},.2

MODELS={'chest_weapon':(weapon,weapon_anims,[5,4,1.5]),'chest_medical':(medical,medical_anims,[4,3.5,1.25]),'chest_supply':(supply,supply_anims,[3,2.5,.75])}
def main():
    for name,(build,anims,box) in MODELS.items():
        table,reveal=anims(); deliver(name,build(),table,box,reveal)
if __name__=='__main__': main()
