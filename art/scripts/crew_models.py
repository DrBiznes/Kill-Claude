"""The Token, the Cursor and the Spinner in the UI's style (docs/HUD_AND_UI.md 1, docs/m1/models.md).

    python3 art/scripts/crew_models.py      needs Pillow

Writes art/models/<name>.bbmodel and the textures with their glowmasks. Open the .bbmodel files in Blockbench,
run geckolib_validate_model and export geometry and animations from there; edit this script, not its output.
Boxes are in Blockbench space: pixels, front -Z, the model's own left is -X, origin at the feet.
Animation tables are in Blockbench's signs too.
"""
import base64, io, json, uuid
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
TEX = ROOT / "src/main/resources/assets/killclaude/textures/entity"

h=lambda s:tuple(int(s[i:i+2],16) for i in (0,2,4))+(255,)
S1,S2,S3=h('1F1E1D'),h('30302E'),h('4D4C48')
IV,OAT,OAT2=h('FAF9F5'),h('E3DACC'),h('C9BFAE')
CL,CLL,CLD=h('D97757'),h('F0A283'),h('A64F36')
GO,GOL,GOD,GOM=h('F2B632'),h('FFE48A'),h('9C5E1A'),h('C9851F')
OR,ORL=h('FF8A1E'),h('FFC27A')
FACES='up down east north west south'.split()
def dims(sz,f):
    w,hh,d=sz
    return {'up':(w,d),'down':(w,d),'east':(d,hh),'west':(d,hh),'north':(w,hh),'south':(w,hh)}[f]
class Cube:
    def __init__(s,o,sz,mat,paint=None,faces=None): s.o,s.sz,s.mat,s.paint,s.faces=o,sz,mat,paint or {},faces; s.grow=0
# materials: base, light edge, dark edge, top, underside
MAT={'ivory':(IV,IV,OAT2,IV,OAT2),'oat':(OAT,IV,OAT2,IV,OAT2),'slate':(S2,S3,S1,S3,S1),'grey':(h('8C897F'),OAT2,h('6A675F'),OAT2,h('6A675F')),'oat2':(OAT2,OAT,h('A39A88'),OAT,h('A39A88')),'dark':(S1,S3,S1,S2,S1),
     'gold':(GO,GOL,GOM,GO,GOD),'brass':(GOD,GOM,h('6B3F10'),GOM,h('6B3F10')),'orange':(OR,ORL,OR,OR,OR),'clay':(CL,CLL,CLD,CLL,CLD)}
def face_img(c,f):
    w,hh=dims(c.sz,f); b,l,d,t,u=MAT[c.mat]
    im=Image.new('RGBA',(max(w,1),max(hh,1)),t if f=='up' else u if f=='down' else b)
    if f not in('down',):
        for x in range(w): im.putpixel((x,0),l)
        if w>2:
            for y in range(hh): im.putpixel((0,y),l)
        if hh>1:
            for x in range(w): im.putpixel((x,hh-1),d)
    if f in c.paint: c.paint[f](im)
    return im
def grid(im,x0,y0,rows,key):
    for y,r in enumerate(rows):
        for x,ch in enumerate(r):
            if ch in key: im.putpixel((x0+x,y0+y),key[ch])
GLY={"a":[".####.","....##",".#####","##..##",".#####"],"e":[".####.","##..##","######","##....",".####."],
"and":[".##...","#..#..",".##.#.","#..#..",".##.#."],"what":[".####.","#...##","..###.","......","..##.."],"bang":["..##..","..##..","..##..","......","..##.."]}
def screen(rows,key): return {'north':lambda im:grid(im,0,0,rows,{'.':S1,**key})}
class Bone:
    def __init__(s,n,p,piv,cubes=()): s.n,s.p,s.piv,s.c=n,p,piv,list(cubes)
def token(letter='a'):
    g=GLY[letter]; key={'#':S1}
    def top(im): grid(im,2,1,g,key)
    def back(im):
        for x in range(3,7): im.putpixel((x,0),GO)
    def notch(im): grid(im,3,0,["####","####"],{'#':S1})
    def jawtop(im):
        W,H=im.size
        for y in range(H):
            for x in range(W): im.putpixel((x,y), GOD if x in(0,W-1) or y in(0,H-1) else OR if 2<=x<W-2 and 2<=y<H-1 else S1)
    def upper_under(im):
        for y in range(im.size[1]):
            for x in range(im.size[0]): im.putpixel((x,y),GOM if x in(0,im.size[0]-1) or y in(0,im.size[1]-1) else S1)
    calm=["........",".ii..ii.",".ii..ii.","........"]
    mad= ["oo....oo",".oo..oo.",".oo..oo.","........"]
    B=[Bone('root',None,(0,0,0)),Bone('rig','root',(0,0,0)),
     Bone('body','rig',(0,4,0),[Cube((-5,4,-4),(10,6,8),'gold',{'up':top,'down':upper_under})]),
     Bone('teeth','body',(0,4,0),[Cube((x,3,-3),(2,1,1),'ivory') for x in(-4,-1,2)]),
     Bone('face','body',(0,7,-4),[Cube((-4,5,-4.06),(8,4,0),'dark',screen(calm,{'i':IV}),['north'])]),
     Bone('face_mad','body',(0,7,-4),[Cube((-4,5,-4.12),(8,4,0),'dark',screen(mad,{'o':OR}),['north'])]),
     Bone('jaw','body',(0,4,4),[Cube((-5,2,-4),(10,2,8),'brass',{'north':notch,'south':notch,'up':jawtop})])]
    for n,x,z,m in(('leg_front_left',-4,-3,'slate'),('leg_front_right',2,-3,'ivory'),('leg_back_left',-4,1,'slate'),('leg_back_right',2,1,'slate')):
        B.append(Bone(n,'rig',(x+1,2,z+1),[Cube((x,0,z),(2,2,2),m)]))
    return B
def cursor():
    calm=["....",".oo.",".oo.","...."]; mad=["oooo","owwo","owwo","oooo"]
    def rim(im): 
        for x in range(6):
            for y in range(6):
                if 0<x<5 and 0<y<5: im.putpixel((x,y),S1)
    def tip(im):
        for y in range(1,im.size[1]-1): im.putpixel((im.size[0]//2,y),OR)
    B=[Bone('root',None,(0,0,0)),
     Bone('body','root',(0,15,0),[
       # The stems stop at the end pieces: overlapping them would make the sides flicker.
       Cube((-1,18,-1),(2,5,2),'slate'),Cube((-1,7,-1),(2,5,2),'slate'),
       Cube((-4,24,-1),(3,2,2),'ivory'),Cube((1,24,-1),(3,2,2),'ivory'),Cube((-1,23,-1.5),(2,2,3),'ivory'),
       Cube((-4,4,-1),(3,2,2),'ivory'),Cube((1,4,-1),(3,2,2),'ivory'),Cube((-1,5,-1.5),(2,2,3),'ivory')]),
     Bone('core','body',(0,15,0),[Cube((-3,12,-3),(6,6,5),'ivory',{'north':rim})]),
     Bone('eye','core',(0,15,-3),[Cube((-2,13,-3.06),(4,4,0),'dark',screen(calm,{'o':OR}),['north'])]),
     Bone('eye_mad','core',(0,15,-3),[Cube((-2,13,-3.12),(4,4,0),'dark',screen(mad,{'o':OR,'w':h('FFF1DC')}),['north'])]),
     Bone('fragments','body',(0,15,0))]
    for n,s in(('frag_left',-1),('frag_right',1)):
        x=5 if s>0 else -6; xt=4 if s>0 else -5
        inner='west' if s>0 else 'east'
        B.append(Bone(n,'fragments',(5*s,15,0),[Cube((x,12,-1),(1,6,2),'slate' if s<0 else 'ivory',{'north':lambda im:[im.putpixel((0,y),OR) for y in(2,3)]}),
            *[Cube((xt,yy,-1),(1,1,2),'slate' if s<0 else 'ivory') for yy in(17,12)]]))
    return B
def spinner():
    calm=["......","ii..ii","......",".i..i.","..ii..","......"]
    mad= ["o....o","oo..oo","......",".oooo.",".oooo.","......"]
    def rim(im):
        for x in range(1,7):
            for y in range(1,7): im.putpixel((x,y),S1)
    B=[Bone('root',None,(0,0,0)),
     Bone('base','root',(0,0,0),[Cube((-6,0,-8),(12,3,16),'ivory'),Cube((-8,0,-6),(2,3,12),'ivory'),Cube((6,0,-6),(2,3,12),'ivory'),
        Cube((-4,3,-4),(8,1,8),'slate')]),
     Bone('neck','base',(0,4,0),[Cube((-1,1,-.5),(2,10,2),'slate')]),
     Bone('head','neck',(0,14,0),[Cube((-4,10,-3),(8,8,6),'ivory',{'north':rim})]),
     Bone('face','head',(0,14,-3),[Cube((-3,11,-3.06),(6,6,0),'dark',screen(calm,{'i':IV}),['north'])]),
     # The head turns while it fires, so the angry face is on its back too.
     Bone('face_mad','head',(0,14,0),[Cube((-3,11,-3.12),(6,6,0),'dark',screen(mad,{'o':OR}),['north']),
        Cube((-3,11,3.06),(6,6,0),'dark',{'south':lambda im:grid(im,0,0,mad,{'.':S1,'o':OR})},['south'])])]
    # The loading wheel, clockwise from the top as seen from the front, fading as it goes. seg_4 is the odd one out:
    # a light piece among the dark ones. The arms are the wheel's two sides.
    for n,o,sz,m in((1,(-2,19,-1),(4,3,3),'ivory'),(8,(4,18,-1),(3,3,3),'oat'),(6,(4,7,-1),(3,3,3),'grey'),(5,(-2,6,-1),(4,3,3),'slate'),
                    (4,(-7,7,-1),(3,3,3),'ivory'),(2,(-7,18,-1),(3,3,3),'dark')):
        B.append(Bone(f'seg_{n}','head',(o[0]+sz[0]/2,o[1]+1.5,.5),[Cube(o,sz,m)]))
    cap={'east':lambda im:grid(im,0,1,["ooo","ooo"],{'o':OR}),'west':lambda im:grid(im,0,1,["ooo","ooo"],{'o':OR})}
    B+= [Bone('arm_left','head',(-5,14,0),[Cube((-8,12,-1),(3,4,3),'dark',cap),Cube((-5,13,0),(1,2,1),'slate')]),
         Bone('arm_right','head',(5,14,0),[Cube((5,12,-1),(3,4,3),'oat2',cap),Cube((4,13,0),(1,2,1),'slate')])]
    return B

# ---- Animations: {bone: {channel: [(time, (x, y, z)[, easing])]}}, on the 20 fps grid -------------------------------

ON,OFF=(1,1,1),(0,0,0)
def hold(v,*ts): return [(t,v) for t in ts]
def show(calm,mad,length,spans):
    """Which face shows: spans = times at which it swaps, starting calm unless the first time is 0."""
    c,m,now,last=[],[],False,0
    if spans and spans[0]==0: now,spans=True,spans[1:]
    k=lambda t: (c.append((t,OFF if now else ON)),m.append((t,ON if now else OFF)))
    k(0)
    for t in spans: k(t); now=not now; k(round(t+.05,2))
    if c[-1][0]<length: k(length)
    return {calm:{'scale':c},mad:{'scale':m}}
def token_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    L=('leg_front_left','leg_front_right','leg_back_left','leg_back_right')
    legs=lambda f,b,keys: {n:{'rotation':[(t,(k*(f if 'front' in n else b),0,0),*e) for t,k,*e in keys]} for n in L}
    B1=('easeOutBack',)
    return {
     'idle':(2,'loop',{'body':{'position':[(0,(0,0,0)),(1,(0,.5,0),'easeInOutSine'),(2,(0,0,0),'easeInOutSine')]},
        'jaw':{'rotation':[(0,(0,0,0)),(1.5,(0,0,0)),(1.6,(-10,0,0)),(1.7,(0,0,0)),(1.8,(-10,0,0)),(1.9,(0,0,0)),(2,(0,0,0))]},**F(2)}),
     'move':(.4,'loop',{'rig':{'position':[(0,(0,0,0)),(.2,(0,2,0),'easeOutQuad'),(.4,(0,0,0),'easeInQuad')]},
        'body':{'rotation':[(0,(0,0,0)),(.1,(8,0,0)),(.3,(-6,0,0)),(.4,(0,0,0))]},'jaw':{'rotation':[(0,(0,0,0)),(.2,(-8,0,0)),(.4,(0,0,0))]},
        **legs(35,-35,[(0,0),(.2,1,'easeOutQuad'),(.4,0,'easeInQuad')]),**F(.4)}),
     # The front feet stay down: the mouth has to be seen.
     'telegraph_bite':(.5,'hold',{'body':{'rotation':[(0,(0,0,0)),(.1,(-8,0,0)),(.4,(28,0,0),*B1),(.5,(30,0,0))],
        'position':[(0,(0,0,0)),(.1,(0,0,0)),(.4,(0,2.75,1.5),'easeOutCubic'),(.5,(0,2.75,1.5))],'scale':[(0,ON),(.3,ON),(.5,(1.12,)*3)]},
        'jaw':{'rotation':[(0,(0,0,0)),(.1,(0,0,0)),(.4,(-42,0,0),*B1),(.5,(-45,0,0))]},**F(.5,.05)}),
     'attack_bite':(.3,'once',{'rig':{'position':[(0,(0,0,0)),(.1,(0,1,-7),'easeOutQuad'),(.2,(0,0,-5)),(.3,(0,0,0),'easeInOutQuad')]},
        'body':{'rotation':[(0,(30,0,0)),(.1,(-12,0,0)),(.3,(0,0,0))],'position':[(0,(0,2.75,1.5)),(.1,(0,0,0)),(.3,(0,0,0))],'scale':[(0,(1.12,)*3),(.1,ON),(.3,ON)]},
        'jaw':{'rotation':[(0,(-45,0,0)),(.05,(-45,0,0)),(.1,(0,0,0)),(.15,(-6,0,0)),(.2,(0,0,0)),(.3,(0,0,0))]},**F(.3,0,.25)}),
     'hurt':(.25,'once',{'root':{'rotation':[(0,(0,0,0)),(.05,(0,0,10)),(.15,(0,0,-6)),(.25,(0,0,0))],'position':[(0,(0,0,0)),(.05,(0,0,1)),(.25,(0,0,0))],
        'scale':[(0,ON),(.05,(1.2,.75,1.2)),(.25,ON,*B1)]}}),
     'death':(.6,'hold',{'root':{'position':[(0,(0,0,0)),(.15,(0,4,2),'easeOutQuad'),(.35,(0,0,3),'easeInQuad'),(.6,(0,0,3))],'scale':[(0,ON),(.4,ON),(.6,OFF,'easeInQuad')]},
        'body':{'rotation':[(0,(0,0,0)),(.35,(160,0,0)),(.6,(160,0,0))],'position':[(0,(0,0,0)),(.35,(0,4,0)),(.6,(0,4,0))]},
        'jaw':{'rotation':[(0,(0,0,0)),(.2,(-50,0,0)),(.6,(-50,0,0))]},**legs(60,-60,[(0,0),(.3,1),(.6,1)]),**F(.6)}),
     'spawn':(.8,'once',{'root':{'rotation':[(0,(0,-360,0)),(.55,(0,0,0),'easeOutCubic'),(.8,(0,0,0))],
        'position':[(0,(0,0,0)),(.3,(0,5,0),'easeOutQuad'),(.55,(0,0,0),'easeInQuad'),(.65,(0,1,0)),(.8,(0,0,0))],'scale':[(0,OFF),(.5,ON,*B1),(.8,ON)]},
        'jaw':{'rotation':[(0,(0,0,0)),(.55,(0,0,0)),(.65,(-25,0,0)),(.75,(0,0,0)),(.8,(0,0,0))]},**F(.8)}),
    }
def cursor_anims():
    F=lambda l,*s: show('eye','eye_mad',l,s)
    B1=('easeOutBack',); S='easeInOutSine'
    orbit=lambda l: {'fragments':{'rotation':[(l*i/4,(0,90*i,0)) for i in range(5)]},'frag_left':{'position':hold((0,5,0),0,l)},'frag_right':{'position':hold((0,-5,0),0,l)}}
    kick=lambda a,b,end: [(0,a),(.05,b),(.15,a),(.2,b),(.3,a),(.35,b),(.5,end,'easeOutQuad')]
    big=(1.25,)*3
    return {
     'idle':(4,'loop',{'body':{'position':[(0,(0,0,0)),(1,(0,1,0),S),(2,(0,0,0),S),(3,(0,1,0),S),(4,(0,0,0),S)],
        'scale':[(0,ON),(1.8,ON),(1.9,(1.2,.86,1.2)),(2.1,ON,'easeOutQuad'),(3.8,ON),(3.9,(1.2,.86,1.2)),(4,ON)]},
        'core':{'rotation':[(0,(0,0,0)),(1,(0,14,0),S),(3,(0,-14,0),S),(4,(0,0,0),S)]},**orbit(4),**F(4)}),
     'move':(1,'loop',{'body':{'rotation':hold((-8,0,0),0,1),'position':[(0,(0,0,0)),(.25,(0,1.5,0),S),(.5,(0,0,0),S),(.75,(0,1.5,0),S),(1,(0,0,0),S)]},**orbit(1),**F(1)}),
     'telegraph_beam':(.8,'hold',{'body':{'rotation':[(0,(0,0,0)),(.3,(6,0,0),'easeOutQuad'),(.8,(-10,0,0),'easeInOutQuad')],'position':[(0,(0,0,0)),(.8,(0,1.5,0),'easeInOutQuad')]},
        'core':{'rotation':hold((0,0,0),0,.8),'scale':[(0,ON),(.3,ON),(.45,(1.15,)*3),(.55,(1.05,)*3),(.65,(1.2,)*3),(.7,(1.1,)*3),(.8,big)]},'fragments':{'rotation':hold((0,0,0),0,.8)},
        'frag_left':{'position':[(0,(0,5,0)),(.3,(0,0,0),'easeOutCubic'),(.6,(0,0,-4),'easeInOutQuad'),(.8,(0,0,-5))]},
        'frag_right':{'position':[(0,(0,-5,0)),(.3,(0,0,0),'easeOutCubic'),(.6,(0,0,-4),'easeInOutQuad'),(.8,(0,0,-5))]},**F(.8,.25)}),
     'attack_beam':(.5,'once',{'body':{'rotation':kick((-10,0,0),(-3,0,0),(0,0,0)),'position':[(0,(0,1.5,0)),(.05,(0,1.5,2.5)),(.15,(0,1.5,.5)),(.2,(0,1.5,2.5)),(.3,(0,1.5,.5)),(.35,(0,1.5,2.5)),(.5,(0,0,0),'easeOutQuad')]},
        'core':{'rotation':hold((0,0,0),0,.5),'scale':kick(big,ON,ON)},'fragments':{'rotation':hold((0,0,0),0,.5)},
        'frag_left':{'position':[(0,(0,0,-5)),(.35,(0,0,-5)),(.5,(0,5,0),'easeOutQuad')]},'frag_right':{'position':[(0,(0,0,-5)),(.35,(0,0,-5)),(.5,(0,-5,0),'easeOutQuad')]},**F(.5,0,.4)}),
     'hurt':(.25,'once',{'root':{'rotation':[(0,(0,0,0)),(.05,(5,0,5)),(.15,(-2,0,-3)),(.25,(0,0,0))],'position':[(0,(0,0,0)),(.05,(0,0,2)),(.25,(0,0,0))],
        'scale':[(0,ON),(.05,(1.15,.9,1.15)),(.25,ON,*B1)]}}),
     'death':(.6,'hold',{'root':{'scale':[(0,ON),(.4,ON),(.6,OFF,'easeInQuad')]},
        'body':{'rotation':[(0,(0,0,0)),(.1,(0,0,-8)),(.45,(0,0,80),'easeInQuad'),(.6,(0,0,80))],'position':[(0,(0,0,0)),(.1,(0,1,0)),(.45,(0,-10,0),'easeInQuad'),(.6,(0,-10,0))]},
        'core':{'scale':[(0,ON),(.1,big),(.3,(.6,)*3),(.6,(.6,)*3)]},
        **{n:{'position':[(0,(0,5*s,0)),(.3,(-6*s,7+2*s-(4 if s<0 else 0),0),'easeOutQuad'),(.6,(-7*s,7+2*s-(4 if s<0 else 0),0))],'scale':[(0,ON),(.25,ON),(.5,OFF),(.6,OFF)]} for n,s in(('frag_left',1),('frag_right',-1))},**F(.6)}),
     'spawn':(.8,'once',{'root':{'scale':[(0,(.3,0,.3)),(.4,ON,*B1),(.8,ON)]},'body':{'position':[(0,(0,-4,0)),(.5,(0,0,0),'easeOutCubic'),(.8,(0,0,0))]},
        'core':{'scale':[(0,ON),(.45,ON),(.55,big),(.75,ON,'easeOutQuad'),(.8,ON)]},'fragments':{'rotation':[(0,(0,-180,0)),(.4,(0,-180,0)),(.8,(0,0,0),'easeOutCubic')]},
        **{n:{'position':[(0,(0,0,0)),(.4,(0,0,0)),(.8,(0,5*s,0),'easeOutCubic')],'scale':[(0,OFF),(.4,OFF),(.65,ON,*B1),(.8,ON)]} for n,s in(('frag_left',1),('frag_right',-1))},**F(.8)}),
    }
WHEEL=['seg_1','seg_2','arm_left','seg_4','seg_5','seg_6','arm_right','seg_8']
def chase(length,lap,size,skip=()):
    """One piece after another swells, round the wheel. The lap has eight steps."""
    out={}; step=lap/8
    for i,n in enumerate(WHEEL):
        if n in skip: continue
        ks={0:ON,length:ON}
        for l in range(round(length/lap)):
            t=l*lap+i*step
            ks.setdefault(round(t,2),ON); ks[round(t+.1,2)]=(size,)*3; ks[round(t+step,2)]=ON
        out[n]={'scale':sorted(ks.items())}
    return out
def spinner_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    B1=('easeOutBack',); S='easeInOutSine'; ARMS=('arm_left','arm_right'); side={'arm_left':-1,'arm_right':1}
    idle={'head':{'rotation':[(0,(0,0,0)),(1,(0,20,0),S),(3,(0,-20,0),S),(4,(0,0,0),S)]},**chase(4,2,1.2),**F(4)}
    def arms(keys,scale=None): return {n:{'position':[(t,(k*side[n],0,0),*e) for t,k,*e in keys],**({'scale':scale} if scale else {})} for n in ARMS}
    pulse=[(0,ON)]+[k for i in range(4) for k in((round(.2+.35*i,2),(1.2,)*3),(round(.35+.35*i,2),ON))]
    spin=[0,11.07,23.68,37.83,53.52,70.75,89.52,109.83,131.68,155.07,180]
    return {
     'idle':(4,'loop',idle),'move':(4,'loop',idle),
     # The arms are the wheel's sides pushed out: their tips end 11.5 px from the middle, level with the shots.
     'telegraph_spiral':(1,'hold',{'neck':{'position':[(0,(0,0,0)),(.3,(0,2,0),*B1),(1,(0,2,0))]},'head':{'rotation':[(i/10,(0,a,0)) for i,a in enumerate(spin)]},
        **arms([(0,0),(.25,-.5),(.6,3.5,*B1),(1,3.5)],[(0,ON),(1,ON)]),**F(1,.1)}),
     'attack_spiral':(1.4,'loop',{'neck':{'position':hold((0,2,0),0,1.4)},'head':{'rotation':[(round(.35*i,2),(0,180+90*i,0)) for i in range(5)]},
        **arms([(0,3.5),(1.4,3.5)],pulse),**F(1.4,0)}),
     'hurt':(.25,'once',{'root':{'rotation':[(0,(0,0,0)),(.05,(4,0,5)),(.15,(-2,0,-3)),(.25,(0,0,0))],'scale':[(0,ON),(.05,(1.1,.88,1.1)),(.25,ON,*B1)]}}),
     'death':(.6,'hold',{'root':{'scale':[(0,ON),(.35,ON),(.6,OFF,'easeInQuad')]},'neck':{'position':[(0,(0,0,0)),(.1,(0,1,0)),(.3,(0,-1,0),'easeInQuad'),(.6,(0,-1,0))]},
        'head':{'rotation':[(0,(0,0,0)),(.1,(8,0,0)),(.3,(-35,0,18),'easeInQuad'),(.6,(-35,0,18))]},**arms([(0,0),(.15,3,'easeOutQuad'),(.35,1),(.6,1)]),**F(.6)}),
     'spawn':(.8,'once',{'root':{'scale':[(0,(.6,0,.6)),(.35,ON,*B1),(.8,ON)]},'neck':{'position':[(0,(0,-3,0)),(.35,(0,-3,0)),(.65,(0,0,0),*B1),(.8,(0,0,0))]},
        'head':{'rotation':[(0,(0,-180,0)),(.35,(0,-180,0)),(.8,(0,0,0),'easeOutCubic')]},**arms([(0,0),(.5,0),(.65,2,'easeOutQuad'),(.8,0,'easeInQuad')]),**F(.8)}),
    }

# ---- Textures and .bbmodel files ------------------------------------------------------------------------------------

def layout(bones,size=64,gap=0):
    """Box UV places: tallest first, each in the first free spot from the top left."""
    used=[[False]*size for _ in range(size)]
    for c in sorted((c for b in bones for c in b.c),key=lambda c:-(c.sz[1]+c.sz[2])):
        w,hh,d=c.sz; W,H=2*(w+d)+gap,hh+d+gap
        c.uv=next((x,y) for y in range(size-H+1) for x in range(size-W+1) if not any(used[y+j][x+i] for j in range(H) for i in range(W)))
        for j in range(H):
            for i in range(W): used[c.uv[1]+j][c.uv[0]+i]=True
def places(c):
    (u,v),(w,hh,d)=c.uv,c.sz
    return {'up':(u+d,v,w,d),'down':(u+d+w,v,w,d),'east':(u,v+d,d,hh),'north':(u+d,v+d,w,hh),'west':(u+d+w,v+d,d,hh),'south':(u+2*d+w,v+d,w,hh)}
def paint(bones,size=64):
    tex,glow=Image.new('RGBA',(size,size)),Image.new('RGBA',(size,size))
    for b in bones:
        lit={OR,ORL,h('FFF1DC')}|({IV} if b.n.startswith(('face','eye')) else set())
        for c in b.c:
            for f,(x,y,w,hh) in places(c).items():
                if not w or not hh or (c.faces and f not in c.faces): continue
                im=face_img(c,f)
                tex.paste(im,(x,y))
                for i in range(w):
                    for j in range(hh):
                        if im.getpixel((i,j)) in lit: glow.putpixel((x+i,y+j),im.getpixel((i,j)))
    return tex,glow
def png(im):
    o=io.BytesIO(); im.save(o,'PNG'); return o.getvalue()
def bbmodel(name,bones,anims,box,tex,size=(64,64),texture=None):
    uid=lambda *k: str(uuid.uuid5(uuid.NAMESPACE_URL,'killclaude/'+'/'.join(map(str,(name,)+k))))
    els,groups,node=[],[],{}
    for b in bones:
        node[b.n]={'uuid':uid('bone',b.n),'isOpen':False,'children':[]}
        groups.append({'name':b.n,'uuid':uid('bone',b.n),'export':True,'locked':False,'scope':0,'visibility':True,'origin':list(b.piv),'rotation':[0,0,0],'color':0,
            'children':[],'reset':False,'shade':True,'mirror_uv':False,'autouv':0,'isOpen':False})
        if b.p: node[b.p]['children'].append(node[b.n])
        for i,c in enumerate(b.c):
            faces={}
            for f,(x,y,w,hh) in places(c).items():
                uv=[x,y,x+w,y+hh]
                if f=='up': uv=[x+w,y+hh,x,y]
                if f=='down': uv=[x+w,y,x,y+hh]
                faces[f]={'uv':uv,'texture':0}
            e={'name':b.n if len(b.c)==1 else f'{b.n}_{i+1}','box_uv':True,'render_order':'default','locked':False,'export':True,'scope':0,'allow_mirror_modeling':True,
               'from':list(c.o),'to':[p+q for p,q in zip(c.o,c.sz)],'autouv':0,'color':0,'origin':list(b.piv),'uv_offset':list(c.uv),'faces':faces,'type':'cube','uuid':uid('cube',b.n,i),**({'inflate':c.grow} if c.grow else {})}
            els.append(e); node[b.n]['children'].append(e['uuid'])
    out=[]
    for an,(length,loop,tracks) in anims.items():
        animators={}
        for bone,chans in tracks.items():
            keys=[]
            for ch,ks in chans.items():
                for t,v,*e in ks:
                    k={'channel':ch,'data_points':[dict(zip('xyz',(f'{q:g}' for q in v)))],'uuid':uid('key',an,bone,ch,t),'time':t,'color':-1,'interpolation':'linear'}
                    if e: k['easing']=e[0]
                    if e and e[0]=='easeOutBack': k['easingArgs']=[1]
                    keys.append(k)
            animators[uid('bone',bone)]={'name':bone,'type':'bone','keyframes':keys}
        # Blockbench moves keyframes onto this grid when it exports: 1/20 s, or 1/40 s for a quarter step of a walk.
        snap=20 if all(abs(k['time']*20-round(k['time']*20))<1e-6 for a in animators.values() for k in a['keyframes']) else 40
        out.append({'uuid':uid('anim',an),'name':an,'loop':loop,'override':False,'length':length,'snapping':snap,'selected':False,'saved':True,'path':'','scope':0,
            'anim_time_update':'','blend_weight':'','start_delay':'','loop_delay':'','animators':animators})
    textures=[{'name':n,'path':'','folder':'','namespace':'','id':str(i),'group':'','scope':0,'width':size[0],'height':size[1],'uv_width':size[0],'uv_height':size[1],'particle':False,
        'use_as_default':False,'layers_enabled':False,'sync_to_project':'','file_format':'png','render_mode':'default','render_sides':'auto','wrap_mode':'limited','pbr_channel':'color',
        'visible':True,'internal':True,'saved':False,'uuid':uid('texture',n),'source':'data:image/png;base64,'+base64.b64encode(png(im)).decode()} for i,(n,im) in enumerate(zip((f'{texture or name}.png',f'{texture or name}_glowmask.png'),tex))]
    return {'meta':{'format_version':'5.0','model_format':'geckolib_model','box_uv':True},'name':name,'model_identifier':name,'visible_box':box,'variable_placeholders':'',
        'multi_file_ruleset':'','variable_placeholder_buttons':[],'timeline_setups':[],'unhandled_root_fields':{},'geckolib_modid':'killclaude','geckolib_filepath_cache':{},
        'ai_used':True,'ai_agents':'claude-code','resolution':{'width':size[0],'height':size[1]},'elements':els,'groups':groups,'outliner':[node['root']],'textures':textures,'animations':out,
        'geckolib_model_type':'Entity'}
MODELS={'token':(token,token_anims,[3,2.5,.75]),'cursor':(cursor,cursor_anims,[2,3.5,1.25]),'spinner':(spinner,spinner_anims,[3,2.5,.75])}
def main():
    for name,(build,anims,box) in MODELS.items():
        bones=build(); layout(bones); tex=paint(bones)
        (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(bbmodel(name,bones,anims(),box,tex)),newline='\n')
        # One texture per letter; the renderer picks by entity id. 'a' is the plain token.png.
        for letter in (GLY if name=='token' else [None]):
            if letter: bones=build(letter); layout(bones); tex=paint(bones)
            file=name if letter in (None,'a') else f'{name}_{letter}'
            tex[0].save(TEX/f'{file}.png'); tex[1].save(TEX/f'{file}_glowmask.png')
if __name__=='__main__': main()
