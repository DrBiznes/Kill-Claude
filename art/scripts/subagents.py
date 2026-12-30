"""The Subagents, the pets of the ranch (docs/SUBAGENTS.md): one model that carries the gear of all nine kinds, and a texture for each skin.

    python3 art/scripts/subagents.py      needs Pillow

Writes art/models/subagent.bbmodel, the geometry, the animations and textures/entity/subagent/<skin>.png. It exports what Blockbench would
(--check compares that with what Blockbench made of the Token), so it runs without it. Edit this script, not its output.
Same space and signs as crew_models.py. The renderer hides every bone named gear_<kind> but the pet's own, and "hurt" while it is up.
"""
import json, random, sys
from PIL import Image
from crew_models import ROOT, ON, S1, Bone, Cube, MAT, bbmodel, face_img, grid, h, places
from next_crew import S, OUT, IN, Q, B1, Z, layout, tr

ASSETS=ROOT/'src/main/resources/assets/killclaude'
SIZE=(128,64)
def m(n,b,l,d,t=None,u=None): MAT[n]=(h(b),h(l),h(d),h(t or l),h(u or d))
m('straw','E0BE72','EDD291','B8964F'); m('wick','B98A4E','CFA368','8F6836'); m('scarlet','C2453A','D65F52','96322A'); m('steel','8C897F','C9BFAE','6A675F')
m('plank','9A6B42','B07F54','74502F'); m('yellow','F2D06B','FAE196','CFA93F'); m('green','6E9A55','86B36B','527540'); m('blue','4B7FA8','679ABF','365F80')
m('paper','F4F1EA','FFFFFF','D5CFC2'); m('purple','6B4FA0','8468BC','4E3880'); m('flame','FF8A1E','FFC27A','F2701A')

# ---- Skins: body, light edge, dark edge, feet ------------------------------------------------------------------------
SKINS={'clay':('D97757','E8906F','BF6244','A64F36'),'cream':('EADFC9','F7F0E2','CFC1A5','A8977A'),'terracotta':('96523A','AC654B','7A402C','5C2F20'),
 'copper':('C46F4E','DB9271','9C5438','4E8F79'),'moss':('6F8F45','88A95B','567033','6B4A32'),'sand':('E2CE94','F0E0B0','C6AF72','A98F56'),
 'paper':('F6F4EE','FFFFFF','D9D9DE','8FA9C9'),'first_draft':('7A5638','8F6847','60432B','7D7D7D'),'starry':('232447','34366A','17182F','F2D06B'),
 'gold':('F2B632','FFE48A','C9851F','9C5E1A'),'wool':('F0F0EC','FFFFFF','DCDCD8','C2453A'),'magma':('3A2320','54302A','241513','FF7A1E')}
DARK=('starry','magma')
def speckle(im,r,n,colours,y0=1):
    W,H=im.size
    for _ in range(n): im.putpixel((r.randrange(W),r.randrange(min(y0,H-1),H)),h(r.choice(colours)))
def deco(skin,part):
    def p(im):
        W,H=im.size; r=random.Random(skin+part); much=W*H//10
        if skin=='starry': speckle(im,r,max(1,much),['F2D06B','FFFFFF','A9B4E8'],0)
        if skin=='magma':
            x,y=0,r.randrange(1,H)
            while x<W:
                im.putpixel((x,y),h('FF7A1E'))
                if r.random()<.6: y=min(H-1,max(0,y+r.choice((-1,1)))); im.putpixel((x,y),h('FFB04A'))
                x+=1
        if skin=='copper': speckle(im,r,much*2,['5FA58C','4E8F79'])
        if skin=='moss': speckle(im,r,much,['F0BCCB','A9C66F','F2D06B'])
        if skin=='first_draft': speckle(im,r,much*2,['93704F','5C4029','8C8C8C'],0)
        if skin=='paper':
            for y in range(2,H,2):
                for x in range(1,W-1): im.putpixel((x,y),h('C9D6E6'))
        if skin=='wool':
            for y in range(H):
                for x in range(W):
                    if (x+2*y)%4==0: im.putpixel((x,y),h('DEDDD6'))
        if skin=='sand':
            for y in range(2,H,3):
                for x in range(W): im.putpixel((x,y),h('D3BB7F'))
        if skin=='gold':
            for i in range(min(W,H)-1): im.putpixel((i,H-1-i),h('FFF3C4'))
    return p
def face(skin,out=False):
    eye=h('FFF1DC') if skin in DARK else S1
    def p(im):
        if skin not in DARK: deco(skin,'front')(im)
        # Nothing of the pattern around the eyes and the mouth.
        for y in range(1,6):
            for x in range(1,9): im.putpixel((x,y),h(SKINS[skin][0]))
        if out: grid(im,1,1,["#.#..#.#",".#....#.","#.#..#.#","........","..####.."],{'#':eye})
        else: grid(im,1,1,["........",".#....#.",".#....#.","........","..####.."],{'#':eye})
    return p

# ---- The model ---------------------------------------------------------------------------------------------------------
def subagent(skin='clay'):
    b,l,d,f=SKINS[skin]; m('skin',b,l,d); m('feet',f,f,f)
    sides={x:deco(skin,x) for x in ('up','east','west','south')}
    B=[Bone('root',None,Z),Bone('rig','root',Z),Bone('body','rig',(0,3,0),[Cube((-5,3,-3),(10,7,7),'skin',{**sides,'north':face(skin)})]),
       Bone('arm_left','body',(-5,7,0),[Cube((-7,5,-1),(2,2,2),'skin')]),Bone('arm_right','body',(5,7,0),[Cube((5,5,-1),(2,2,2),'skin')])]
    for n,x,z in (('leg_front_left',-4,-3),('leg_front_right',2,-3),('leg_back_left',-4,2),('leg_back_right',2,2)):
        B.append(Bone(n,'rig',(x+1,3,z+1),[Cube((x,0,z),(2,3,2),'feet')]))
    # A plaster over one eye, and the other face.
    B.append(Bone('hurt','body',(0,7,-3),[Cube((-5,3,-3.05),(10,7,0),'skin',{'north':face(skin,True)},['north']),Cube((1,8,-4),(5,2,1),'paper'),Cube((-2,10,-1),(4,1,3),'paper')]))
    heart=lambda im:grid(im,1,0,['##.##','#####','.###.'],{'#':h('C2453A')})
    clasp=lambda im:grid(im,4,2,['##','##','##'],{'#':h('F2B632')})
    G=lambda kind,parent,pivot,*cubes:B.append(Bone('gear_'+kind,parent,pivot,cubes))
    G('fetch','body',(0,5,4),Cube((-4,4,4),(8,5,4),'wick'),Cube((-4,9,4),(1,1,4),'straw'),Cube((3,9,4),(1,1,4),'straw'))
    G('carry','body',(0,10,0),Cube((-5,10,-4),(10,7,9),'plank',{'north':clasp}),Cube((-5,14,-4.1),(10,1,0),'steel',None,['north']))
    G('distract','arm_left',(-6,7,0),Cube((-7,7,0),(1,9,1),'plank'),Cube((-13,11,0),(6,5,1),'scarlet'))
    B.append(Bone('gear_distract_2','arm_right',(6,7,0),[Cube((6,7,0),(1,9,1),'plank'),Cube((7,11,0),(6,5,1),'yellow')]))
    G('scout','body',(0,12,0),Cube((-3,10,-1),(6,2,4),'steel'),Cube((-2,12,-3),(4,3,6),'dark'),Cube((2,12,-1),(3,3,3),'green'),*[Cube((x,y,-8),(1,1,5),'steel') for x,y in((-2,14),(1,14),(-2,12),(1,12))])
    G('torch','body',(0,10,0),Cube((-4,4,4),(3,8,3),'scarlet'),Cube((1,4,4),(3,8,3),'scarlet'),Cube((-1,10,0),(2,1,5),'steel'),Cube((-1,11,-6),(2,2,8),'steel'),Cube((-1,11,-8),(2,2,2),'yellow'))
    G('rocket','body',(0,10,0),Cube((-3,10,-2),(6,1,6),'dark'),Cube((-3,11,-5),(6,5,10),'steel'),Cube((-2,12,-7),(4,3,2),'scarlet'),Cube((-1,12.5,-8),(2,2,1),'scarlet'))
    G('wizard','body',(0,10,0),Cube((-6,10,-4),(12,1,9),'purple'),Cube((-3,11,-2),(6,3,5),'purple',{f:lambda im:[im.putpixel((x,2),h('F2B632')) for x in range(im.size[0])] for f in('north','south','east','west')}),
      Cube((-2,14,-1),(4,3,3),'purple'),Cube((0,17,0),(3,2,2),'purple'))
    B.append(Bone('gear_wizard_2','arm_right',(6,6,0),[Cube((7,1,-1),(1,13,1),'plank'),Cube((6,14,-2),(3,3,3),'blue')]))
    G('medic','body',(0,10,0),Cube((-4,10,-2),(8,3,6),'paper',{'north':heart}),Cube((5,2,1),(2,3,3),'paper'))
    # A looking glass on a stalk. Last, so that nobody else's place on the texture moves.
    G('search','body',(0,10,0),Cube((-1,10,-1),(2,4,2),'plank'),Cube((-4,14,-1),(8,1,2),'yellow'),Cube((-4,19,-1),(8,1,2),'yellow'),
      Cube((-4,15,-1),(1,4,2),'yellow'),Cube((3,15,-1),(1,4,2),'yellow'),Cube((-3,15,0),(6,4,0),'blue'))
    return B

# ---- Animations. The rig is what hops and sits, the body what leans. --------------------------------------------------
def legs(v,t): return {n:[(0,Z),(t/2,(v*k,0,0),S),(t,Z,S)] for n,k in (('leg_front_left',1),('leg_back_right',1),('leg_front_right',-1),('leg_back_left',-1))}
TUCK={n:([(0,(x,0,0)),(1,(x,0,0))],[(0,(0,1,0)),(1,(0,1,0))]) for n,x in (('leg_front_left',-80),('leg_front_right',-80),('leg_back_left',60),('leg_back_right',60))}
def anims():
    run={n:[(0,(35*k,0,0)),(.15,(-35*k,0,0),S),(.3,(35*k,0,0),S)] for n,k in (('leg_front_left',1),('leg_back_right',1),('leg_front_right',-1),('leg_back_left',-1))}
    breathe=(None,None,[(0,ON),(1,(1.02,.97,1.02),S),(2,ON,S)])
    return {
     'idle':(2,'loop',tr(body=breathe,arm_left=[(0,Z),(1,(0,0,-6),S),(2,Z,S)],arm_right=[(0,Z),(1,(0,0,6),S),(2,Z,S)])),
     'move':(.3,'loop',tr(rig=(None,[(0,Z),(.075,(0,1.2,0),Q),(.15,Z,IN),(.225,(0,1.2,0),Q),(.3,Z,IN)]),body=[(0,(4,0,-3)),(.15,(4,0,3),S),(.3,(4,0,-3),S)],**run)),
     'ride':(1,'loop',tr(rig=(None,[(0,(0,-2,0)),(1,(0,-2,0))]),body=(None,None,[(0,ON),(.5,(1.02,.97,1.02),S),(1,ON,S)]),**TUCK)),
     'down':(1,'loop',tr(rig=([(0,(-14,0,8)),(1,(-14,0,8))],[(0,(0,-1.5,0)),(1,(0,-1.5,0))]),body=(None,None,[(0,ON),(.5,(1.03,.95,1.03),S),(1,ON,S)]),
         arm_left=[(0,(0,0,-35)),(1,(0,0,-35))],arm_right=[(0,(0,0,35)),(1,(0,0,35))],**TUCK)),
     'wave':(2,'once',tr(rig=(None,[(t/4,(0,2 if t%2 else 0,0),Q if t%2 else IN) for t in range(9)]),
         arm_left=[(0,Z),(.15,(0,0,50),OUT)]+[(.15+i*.2,(0,0,50 if i%2 else 10),S) for i in range(1,9)]+[(2,Z,S)],
         arm_right=[(0,Z),(.15,(0,0,-10),OUT)]+[(.15+i*.2,(0,0,-10 if i%2 else -50),S) for i in range(1,9)]+[(2,Z,S)])),
     'spin':(.9,'once',tr(rig=([(0,Z),(.7,(0,360,0)),(.9,(0,360,0))],[(0,Z),(.2,(0,3,0),Q),(.7,Z,IN),(.9,Z)]),
         arm_left=[(0,Z),(.15,(0,0,60),OUT),(.7,(0,0,60)),(.9,Z,S)],arm_right=[(0,Z),(.15,(0,0,-60),OUT),(.7,(0,0,-60)),(.9,Z,S)])),
     'shoot':(.4,'once',tr(gear_scout=(None,[(0,Z),(.03,(0,0,2)),(.1,Z),(.13,(0,0,2)),(.2,Z),(.23,(0,0,2)),(.4,Z,S)]),body=[(0,Z),(.05,(-5,0,0)),(.25,(-5,0,0)),(.4,Z,S)])),
     'launch':(.6,'once',tr(gear_rocket=(None,[(0,Z),(.05,(0,0,3)),(.6,Z,S)]),rig=(None,[(0,Z),(.05,(0,0,2)),(.4,Z,S)]),body=[(0,Z),(.05,(-14,0,0)),(.3,(4,0,0),S),(.6,Z,S)])),
     'cast':(1,'once',tr(arm_right=[(0,Z),(.35,(-30,0,-25),OUT),(.6,(50,0,0),IN),(1,Z,S)],body=[(0,Z),(.35,(-8,0,0),OUT),(.6,(10,0,0),IN),(1,Z,S)],
         rig=(None,[(0,Z),(.35,(0,2,0),Q),(.6,Z,IN),(1,Z)]))),
     'give':(.4,'once',tr(rig=(None,[(0,Z),(.15,(0,3,0),Q),(.3,Z,IN),(.4,Z)]),body=[(0,Z),(.15,(14,0,0),OUT),(.4,Z,S)])),
     'up':(.7,'once',tr(rig=([(0,(-14,0,8)),(.25,Z,OUT),(.7,Z)],[(0,(0,-1.5,0)),(.3,(0,6,0),Q),(.55,Z,IN),(.7,Z)],[(0,ON),(.3,(.9,1.15,.9),Q),(.55,(1.15,.82,1.15),IN),(.7,ON,B1)]))),
     'hurt':(.25,'once',tr(body=([(0,Z),(.05,(6,0,5)),(.15,(-2,0,-3)),(.25,Z)],None,[(0,ON),(.05,(1.1,.88,1.1)),(.25,ON,B1)]))),
     # 2.0: one that is equipment flies beside its owner, and does one thing on F (docs/SUBAGENTS.md §3).
     'fly':(1.6,'loop',tr(rig=[(0,(8,0,-3)),(.8,(8,0,3),S),(1.6,(8,0,-3),S)],body=(None,None,[(0,ON),(.8,(1.02,.97,1.02),S),(1.6,ON,S)]),
         arm_left=[(i*.2,(0,0,-70 if i%2 else -25),S) for i in range(9)],arm_right=[(i*.2,(0,0,70 if i%2 else 25),S) for i in range(9)],**TUCK)),
     'burst':(3.2,'once',tr(gear_scout=(None,[(i*.075,(0,0,2 if i%2 else 0)) for i in range(41)]+[(3.2,Z,S)]),body=[(0,Z),(.1,(-7,0,0),OUT),(3,(-7,0,0)),(3.2,Z,S)],
         rig=(None,[(i*.15,(0,0,.6 if i%2 else 0)) for i in range(21)]+[(3.2,Z,S)]))),
     'ready':(.6,'once',tr(rig=(None,[(0,Z),(.2,(0,3,0),Q),(.45,Z,IN),(.6,Z)],[(0,ON),(.2,(.9,1.15,.9),Q),(.45,(1.12,.86,1.12),IN),(.6,ON,B1)]),
         arm_left=[(0,Z),(.2,(0,0,-110),OUT),(.45,(0,0,-110)),(.6,Z,S)],arm_right=[(0,Z),(.2,(0,0,110),OUT),(.45,(0,0,110)),(.6,Z,S)])),
     'no':(.5,'once',tr(rig=[(0,Z),(.08,(0,22,0),S),(.2,(0,-22,0),S),(.32,(0,14,0),S),(.42,(0,-8,0),S),(.5,Z,S)])),
    }

# ---- What Blockbench exports: +x is the other way round there --------------------------------------------------------
num=lambda v:int(v) if float(v).is_integer() else round(v,4)
def geo(name,bones,box,size):
    out=[]
    for b in bones:
        o={'name':b.n}
        if b.p: o['parent']=b.p
        o['pivot']=[num(-b.piv[0] or 0),num(b.piv[1]),num(b.piv[2])]
        if b.c: o['cubes']=[{'origin':[num(-(c.o[0]+c.sz[0]) or 0),num(c.o[1]),num(c.o[2])],'size':[num(v) for v in c.sz],'uv':list(c.uv),**({'inflate':c.grow} if c.grow else {})} for c in b.c]
        out.append(o)
    w,hh,off=box
    return {'format_version':'1.12.0','minecraft:geometry':[{'description':{'identifier':'geometry.'+name,'texture_width':size[0],'texture_height':size[1],
        'visible_bounds_width':w,'visible_bounds_height':hh,'visible_bounds_offset':[0,off,0]},'bones':out}]}
SIGN={'rotation':(-1,-1,1),'position':(-1,1,1),'scale':(1,1,1)}
def animations(anims):
    out={}
    for an,(length,loop,tracks) in anims.items():
        a=out[an]={**({'loop':True} if loop=='loop' else {'loop':'hold_on_last_frame'} if loop=='hold' else {}),'animation_length':num(length),'bones':{}}
        for bone,chans in tracks.items():
            o=a['bones'][bone]={}
            for ch,keys in chans.items():
                o[ch]={str(float(num(t))):{'vector':[num(v*s or 0) for v,s in zip(vec,SIGN[ch])],**({'easing':e[0]} if e else {}),**({'easingArgs':[1]} if e and e[0]=='easeOutBack' else {})} for t,vec,*e in keys}
    return {'format_version':'1.8.0','animations':out,'geckolib_format_version':2}

def check():
    import crew_models as c
    build,an,box=c.MODELS['token']; bones=build(); c.layout(bones)
    for mine,file in ((geo('token',bones,box,(64,64)),'geo/entity/token.geo.json'),(animations(an()),'animations/entity/token.animation.json')):
        theirs=json.loads((ASSETS/file).read_text())
        def diff(a,b,at=''):
            if isinstance(a,dict) and isinstance(b,dict): return [d for k in {**a,**b} for d in (diff(a[k],b[k],f'{at}/{k}') if k in a and k in b else [f'{at}/{k} only in '+('mine' if k in a else 'theirs')])]
            if isinstance(a,list) and isinstance(b,list) and len(a)==len(b): return [d for i,(x,y) in enumerate(zip(a,b)) for d in diff(x,y,f'{at}[{i}]')]
            return [] if a==b else [f'{at}: {a} / {b}']
        print(file,diff(mine,theirs)[:12] or 'the same')
def rocket():
    return [Bone('root',None,Z),Bone('rig','root',Z,[Cube((-1,1,-3),(2,2,5),'paper'),Cube((-1,1,-5),(2,2,2),'scarlet'),Cube((-2,1,1),(4,2,1),'scarlet'),Cube((-1,0,1),(2,4,1),'scarlet'),Cube((-1,1,2),(2,2,2),'flame')])]
def main():
    bones=rocket(); layout(bones,(32,32)); tex=Image.new('RGBA',(32,32))
    for c in bones[1].c:
        for f,(x,y,w,k) in places(c).items(): tex.paste(face_img(c,f),(x,y))
    tex.save(ASSETS/'textures/entity/subagent_rocket.png')
    (ROOT/'art/models/subagent_rocket.bbmodel').write_text(json.dumps(bbmodel('subagent_rocket',bones,{},[1,1,.25],(tex,),(32,32))),newline='\n')
    (ASSETS/'geo/entity/subagent_rocket.geo.json').write_text(json.dumps(geo('subagent_rocket',bones,[1,1,.25],(32,32)),indent='\t')+'\n',newline='\n')
    (ASSETS/'animations/entity/subagent_rocket.animation.json').write_text(json.dumps(animations({}),indent='\t')+'\n',newline='\n')
    (ASSETS/'textures/entity/subagent').mkdir(parents=True,exist_ok=True); box=[3,2.5,.75]
    for skin in SKINS:
        bones=subagent(skin); layout(bones,SIZE); tex=Image.new('RGBA',SIZE)
        for b in bones:
            for c in b.c:
                for f,(x,y,w,k) in places(c).items():
                    if w and k and not (c.faces and f not in c.faces): tex.paste(face_img(c,f),(x,y))
        tex.save(ASSETS/f'textures/entity/subagent/{skin}.png')
        if skin=='clay':
            (ROOT/'art/models/subagent.bbmodel').write_text(json.dumps(bbmodel('subagent',bones,anims(),box,(tex,),SIZE)),newline='\n')
            (ASSETS/'geo/entity/subagent.geo.json').write_text(json.dumps(geo('subagent',bones,box,SIZE),indent='\t')+'\n',newline='\n')
            (ASSETS/'animations/entity/subagent.animation.json').write_text(json.dumps(animations(anims()),indent='\t')+'\n',newline='\n')
if __name__=='__main__': check() if '--check' in sys.argv else main()
