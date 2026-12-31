"""The three great puzzle chests (docs/CHESTS.md 5b): large, golden and big, in the style of puzzle_models.py.

    python3 art/scripts/puzzle_chests_big.py      needs Pillow

Told apart by outline: the large one is two steps of teal, the golden one a jewel on four feet under a crown, the big one three
towers on a plinth, one for each thing to choose from. Same bone and animation names as the models they replace.
"""
import math
from next_crew import *
from chest_kit import *
from chest_models import Rig, note
from puzzle_models import CORNERS, NONE_, WHOLE, WAX, cube

SUNK=(.9,.4,.9)      # what was inside, once it is open: down in the lower blocks

# ---- Blocks ------------------------------------------------------------------------------------------------------------

GEM=['..#..','.###.','#####','.###.','..#..']
def framed(c,ground=NIGHT,b=2,glyph=None,glow='cream'):
    """A face of a block: a frame of metal `b` wide, and a sunk square of the ground. `glyph` is inlaid light."""
    def f(im):
        W,H=im.size; metal(c)(im); n=min(b,(min(W,H)-1)//2)
        if W>2*n+1 and H>2*n+1:
            im.paste(ground[2],(n,n,W-n,H-n))
            for x in range(n,W-n): im.putpixel((x,n),ground[0]); im.putpixel((x,H-1-n),ground[3])
            for y in range(n,H-n): im.putpixel((n,y),ground[0]); im.putpixel((W-1-n,y),ground[3])
            if glyph and W-2*n>=len(glyph[0])+2 and H-2*n>=len(glyph)+2: star(glyph,glow)(im)
    return f
def capped(o,sz,corner,face,cap,c,paint=None):
    """A block with a cap of metal on the corner that is a corner of the whole."""
    at=tuple(o[i]+(sz[i]-cap if corner[i]>0 else 0) for i in range(3))
    return [cube(o,sz,'night',{**face,**(paint or {})}),cube(at,(cap,)*3,NAME[id(c)],M(c),grow=.3)]
def core(name,parent,at,boxes,mat,colour): return Bone(name,parent,at,[cube(o,sz,mat,all_(fill(colour))) for o,sz in boxes])
def quarter(sx,sy,sz,w,k,d,y): return (.5 if sx>0 else -w-.5,y,.5 if sz>0 else -d-.5),(w,k,d)

# ---- Claude's wax star, in any size --------------------------------------------------------------------------------------

def seal_picture(n):
    """A round seal of orange wax, n across (odd), with Claude's eight rays pressed into it."""
    R=(n-1)/2; wide=.6 if n>15 else .4; rows=[]
    for y in range(n):
        row=''
        for x in range(n):
            a,b=x-R,y-R; far=math.hypot(a,b); axis=min(abs(a),abs(b)); slant=abs(abs(a)-abs(b))/math.sqrt(2)
            if far>R+.45: row+='.'
            elif far<=R*.25 or (axis<=.4 and far<=R*.82) or (slant<=wide and far<=R*.74): row+='p'
            elif far>R-.65: row+='d' if a+b>0 else 'w'
            else: row+='e' if far>R*.86 else 'l'
        rows.append(row)
    return rows
def great_seal(parent,cy,z,n):
    """Two halves under `lock`, cracked down the middle, with a little body behind the drawing. It never glows."""
    rows=seal_picture(n); k=(n-1)//2; key={'w':WAX[3],'l':WAX[2],'e':WAX[1],'d':WAX[0],'p':h('FFF0E0')}
    def painter(x0,wide):
        def f(im):
            im.paste(CLEAR,(0,0,*im.size)); art([r[x0:x0+wide] for r in rows],key,0,0)(im)
        return f
    t=n//4
    def half(name,x,wide,x0,s):
        body=cube((-.5 if s>0 else -k+1.5,cy-n/2+t,z-.95),(k-2 if s>0 else k-2,n-2*t,1),'wax')
        return Bone(name,'lock',(x+wide/2,cy,z),[cube((x,cy-n/2,z-1),(wide,n,0),'wax',{'north':painter(x0,wide)},['north']),body])
    return [Bone('lock',parent,(0,cy,z)),half('seal_left',-.5,k+1,0,1),half('seal_right',-k-.5,k,k+1,-1)]
def cracks(at,length,far=9,floor=-7,spin=140):
    """The halves burst off to both sides, fall and are gone."""
    out={}
    for n,s in(('seal_left',1),('seal_right',-1)):
        t=lambda d: round(at+d,2)
        out[n]={'position':[(0,Z)]+([(at,(s*.3,0,-.2))] if at else [])+[(t(.05),(s,0,-1),Q),(t(.2),(s*far*.8,3,-5),Q),(t(.4),(s*far,floor,-6),IN),(length,(s*far,floor,-6))],
                'rotation':[(0,Z)]+([(at,Z)] if at else [])+[(t(.4),(0,0,s*spin),Q),(length,(0,0,s*spin))],
                'scale':[(0,WHOLE),(t(.3),WHOLE),(t(.4),NONE_),(length,NONE_)]}
    return out
def seal_pose(gone,far=9,floor=-7,spin=140):
    return {n:((0,0,s*spin) if gone else Z,(s*far,floor,-6) if gone else Z,NONE_ if gone else WHOLE) for n,s in(('seal_left',1),('seal_right',-1))}
BEAT={n:{'scale':[(0,WHOLE),(1.8,WHOLE),(1.95,(1.1,1.1,1),Q),(2.2,WHOLE,S),(3,WHOLE)]} for n in('seal_left','seal_right')}
def gives(n=8,length=.4,far=.5):
    """The seal under strain: its halves come apart a little and snap back."""
    k=[(round(length*i/n,2),far*i/n if i%2 else .1*i/n) for i in range(n)]+[(length,.3)]
    return {b:{'position':[(t,(s*x,0,0)) for t,x in k]} for b,s in(('seal_left',1),('seal_right',-1))}
def lit(length,sinks=None,by=None):
    """The light and the dark behind the seams."""
    k=[(0,WHOLE),(length,WHOLE)] if sinks is None else [(0,WHOLE),(sinks,WHOLE),(round(sinks+.1,2),by or SUNK,Q),(length,by or SUNK)]
    return {'light':{'scale':k},'dark':{'scale':k}}
def appears(): return {'light':{'scale':[(0,NONE_),(.15,WHOLE),(.4,WHOLE)]}}
SHAKE=lambda a: {'root':{'rotation':[(0,Z),(.05,(0,0,a)),(.1,(0,0,-a)),(.15,(0,0,a*.8)),(.2,(0,0,-a*.8)),(.25,(0,0,a*.4)),(.4,Z,S)]}}
LOW={n:v for n,v in CORNERS.items() if v[1]<0}; TOP={n:v for n,v in CORNERS.items() if v[1]>0}
def strained(rest,far):
    """Each block knocks outwards in turn, harder each time. rest(n) is where it stands in `ajar`."""
    out={}
    for n,(sx,sy,sz) in CORNERS.items():
        a=rest(n); keys=[(0,a)]
        for i in range(1,8):
            k=(far if i%2==(0 if sx*sz>0 else 1) else .1)*i/7
            keys.append((round(.05*i,2),(sx*k,a[1]+(k*.6 if sy>0 else 0),sz*k*.5)))
        out[n]={'position':keys+[(.4,a)]}
    return out

# ---- The large chest: two steps of teal, 27 x 24 x 22 ---------------------------------------------------------------------

def large():
    face=all_(framed(TEAL,NIGHT,2)); gem=framed(TEAL,NIGHT,2,GEM,'teal'); deep=all_(framed(TEAL,ramp('0B2A30 124248 1C6063 2E8C87 52B5A8'),1)); shine_=framed(TEAL,ramp('0B2A30 124248 1C6063 2E8C87 52B5A8'),1,GEM,'teal')
    bones=[Bone('root',None,Z),Bone('body','root',Z),Bone('upper','root',(0,13,0))]
    for n,(sx,sy,sz) in LOW.items():
        o,sz_=quarter(sx,sy,sz,13,12,10,0); bones.append(Bone(n,'root',(o[0]+6.5,6,o[2]+5),capped(o,sz_,(sx,sy,sz),face,4,IVORY,{('east' if sx>0 else 'west'):gem,'south':gem})))
    for n,(sx,sy,sz) in TOP.items():
        o,sz_=quarter(sx,sy,sz,9,11,7,13); cubes=capped(o,sz_,(sx,sy,sz),deep,3,IVORY,{'up':shine_,('east' if sx>0 else 'west'):shine_})
        # A tongue down over the step, for the seal to hold.
        if sz<0: cubes.append(bar((.5 if sx>0 else -7.5,13,-10.5),(7,8,3),TEAL,3))
        bones.append(Bone(n,'upper',(o[0]+4.5,18.5,o[2]+3.5),cubes))
    at=(0,1,0)
    bones+=[core('dark','body',at,[((-11.5,2,-8.5),(23,9,17)),((-7.5,11,-5.5),(15,11,11))],'void',NIGHT[0]),core('light','body',at,[((-12.5,1,-9.5),(25,10,19)),((-8.5,11,-6.5),(17,12,13))],'core',WHITE),
        Bone('cradle','body',at,[bar((-6,9,-5),(12,2,10),GOLD,5),bar((-4,8,-3),(8,1,6),IVORY),bar((-2,3,-2),(4,5,4),IVORY)]),Bone('items','body',(0,14,0))]
    bones+=great_seal('root',12.5,-10.5,11)
    bones.append(note('top_br',(2.5,24.05,1),'up'))
    return bones
def large_anims():
    # The upper step goes up in one piece, turns a quarter, and only then flies apart. Turned, its blocks' z runs to the sides.
    def pose(low=(0,0),turned=0,up=0,top=(0,0,0),light=WHOLE,core_=WHOLE,cradle=0,gone=False,tilt=0):
        p={'light':(None,None,light),'dark':(None,None,core_),'upper':((0,turned,0),(0,up,0)),'cradle':(None,(0,cradle,0)),**seal_pose(gone)}
        for n,(sx,_,sz) in LOW.items(): p[n]=(None,(sx*low[0],0,sz*low[1]))
        for n,(sx,_,sz) in TOP.items(): p[n]=((sz*tilt,0,0),(sx*top[0],top[1],sz*top[2]))
        return p
    A=lambda n: (0,.4,0) if CORNERS[n][1]>0 else Z
    ajar=pose(light=WHOLE,top=(0,.4,0)); OUT_=(1,1,8); DOWN=(1,-13,13.5)
    r=Rig(shut=pose(light=NONE_),ajar=ajar,open=pose((1.5,1),90,3,OUT_,SUNK,SUNK,5,True,14),empty=pose((1,0),90,0,DOWN,NONE_,SUNK,-3,True))
    def low(sx,sz): return {'position':[(0,Z),(.1,(-sx*.3,0,-sz*.3),Q),(.25,Z),(.3,Z),(.4,(sx*2.6,0,sz*1.6),Q),(.5,(sx*1.3,0,sz*.8),S),(.6,(sx*1.5,0,sz),S)]}
    def top(sx,sz): return {'position':[(0,(0,.4,0)),(.1,(0,-.6,0),Q),(.2,Z,Q),(.3,(-sx*.3,0,-sz*.3)),(.4,(sx*1.5,4,sz*10),Q),(.5,(sx,.4,sz*7.4),S),(.6,(sx,1,sz*8),S)],'rotation':[(0,Z),(.3,Z),(.4,(sz*24,0,0),Q),(.5,(sz*10,0,0),S),(.6,(sz*14,0,0),S)]}
    def bob(sx,sz): e=.8 if sx*sz>0 else -.8; return {'position':[(0,(sx,1,sz*8)),(1,(sx,1+e,sz*8),S),(2,(sx,1,sz*8),S)]}
    def fall(sx,sz): return {'position':[(0,(sx,1,sz*8)),(.3,(sx,-13,sz*13.5),IN),(.4,(sx,-11.8,sz*13.5),Q),(.5,(sx,-13,sz*13.5),IN)],'rotation':[(0,(sz*14,0,0)),(.3,Z,IN),(.5,Z)]}
    each=lambda f,of: {n:f(v[0],v[2]) for n,v in of.items()}
    return {'idle':r.anim(3,'loop','shut','shut',BEAT),
     'near':r.anim(.4,'hold','shut','ajar',{**appears(),**each(lambda sx,sz:{'position':[(0,Z),(.2,(0,1.2,0),Q),(.4,(0,.4,0),S)]},TOP)}),
     'refuse':r.anim(.4,'once','ajar','ajar',SHAKE(2.2)),
     'strain':r.anim(.4,'once','ajar','ajar',{**strained(A,1.2),**gives()}),
     'open':r.anim(.6,'once','ajar','open',{**cracks(0,.6),**lit(.6,.3),**each(low,LOW),**each(top,TOP),
        'upper':{'rotation':[(0,Z),(.1,Z),(.3,(0,90,0),S),(.6,(0,90,0))],'position':[(0,Z),(.1,Z),(.3,(0,5,0),Q),(.6,(0,3,0),S)]},
        'cradle':{'position':[(0,Z),(.3,(0,-2,0)),(.4,(0,7,0),Q),(.5,(0,4.5,0),S),(.6,(0,5,0),S)]}}),
     'opened':r.anim(2,'loop','open','open',each(bob,TOP)),
     'empty':r.anim(.5,'hold','open','empty',{**each(fall,TOP),'light':{'scale':[(0,SUNK),(.2,NONE_),(.5,NONE_)]}})},.4

# ---- The golden chest: a jewel on four feet, under a crown, 23 x 28 x 22 ----------------------------------------------------

def golden():
    face=all_(framed(GOLD,NIGHT,3)); gem=framed(GOLD,NIGHT,2,GEM,'cream')
    bones=[Bone('root',None,Z),Bone('body','root',Z)]
    for n,(sx,sy,sz) in CORNERS.items():
        o,sz_=quarter(sx,sy,sz,11,9,10,15 if sy>0 else 5); mid=(o[0]+5.5,o[1]+4.5,o[2]+5)
        cubes=capped(o,sz_,(sx,sy,sz),face,4,IVORY,{('east' if sx>0 else 'west'):gem,'south':gem})
        if sy<0:   # its foot, in two steps
            fx,fz=(5.5 if sx>0 else -11.5),(4.5 if sz>0 else -10.5)
            cubes+=[bar((fx,2,fz),(6,3,6),GOLD),bar((fx+(1 if sx>0 else 0),0,fz+(1 if sz>0 else 0)),(5,2,5),GOLD)]
        bones.append(Bone(n,'root',mid,cubes))
    # The crown: a step, four teeth and a stone that glows.
    crown=[bar((-6.5,24,-5.5),(13,1,11),GOLD)]+[bar((x,25,z),(3,2,3),GOLD) for x in(-6.5,3.5) for z in(-5.5,2.5)]+[bar((-2.5,25,-2.5),(5,1,5),IVORY),cube((-1.5,26,-1.5),(3,2,3),'core',all_(fill(GLOWS['cream'])))]
    bones.append(Bone('crown','root',(0,24,0),crown))
    at=(0,5,0)
    bones+=[core('dark','body',at,[((-9.5,7,-8.5),(19,15,17))],'void',NIGHT[0]),core('light','body',at,[((-10.5,6,-9.5),(21,17,19))],'core',WHITE),
        Bone('cradle','body',at,[bar((-5,11,-5),(10,2,10),GOLD,4),bar((-3,10,-3),(6,1,6),IVORY),bar((-2,7,-2),(4,3,4),GOLD)]),Bone('items','body',(0,18,0))]
    # A sun behind it all: half a disc, and nine blades, long and short. Each a hair behind the last, or they flicker where they cross.
    sun=[bar((-w/2,16+y0,7.4),(w,k,2),GOLD) for w,y0,k in((17,0,3),(15,3,3),(11,6,2),(7,8,1))]+[cube((-4.5,17,6.9),(9,9,1),'gold2',{**M(GOLD),'north':plate(GOLD,STAR7,'cream')})]
    bones+=[Bone('halo','body',(0,16,9)),Bone('sun','halo',(0,16,9),sun)]
    for i in range(1,10):
        y0=22; out=[]
        for w,k in(((5,8),(3,7),(1,6)) if i%2 else ((3,8),(1,6))): out.append(bar((-w/2,y0,8+.04*i),(w,k,1),GOLD)); y0+=k
        bones.append(Bone(f'ray_{i}','halo',(0,16,9),out))
    bones+=great_seal('root',14.5,-10.5,13)
    bones.append(note('top_br',(6.7,24.05,3),'up'))
    return bones
def golden_anims():
    n=range(1,10); at={i:(0,0,(i-5)*-13.5) for i in n}; HIGH=21
    def pose(low=(0,0),top=(0,0,0),roll=0,light=WHOLE,core_=WHOLE,cradle=0,gone=False,crown=0,turn=0,sun=False):
        p={'light':(None,None,light),'dark':(None,None,core_),'cradle':(None,(0,cradle,0)),'crown':((0,turn,0),(0,crown,0)),'halo':Z,'body':(None,Z),
           'sun':(None,Z,WHOLE if sun else NONE_),**{f'ray_{i}':(at[i] if sun else Z,None,WHOLE if sun else NONE_) for i in n},**seal_pose(gone,11,-9)}
        for b,(sx,sy,sz) in CORNERS.items(): p[b]=((0,0,-sx*roll if sy>0 else 0),(sx*top[0],top[1],sz*top[2]) if sy>0 else (sx*low[0],0,sz*low[1]))
        return p
    A=lambda b: (0,.4,0) if CORNERS[b][1]>0 else Z
    r=Rig(shut=pose(light=NONE_),ajar=pose(top=(0,.4,0),crown=.8),open=pose((2,1),(9,5,1),18,SUNK,SUNK,5,True,HIGH,360,True),empty=pose((0,0),(12.5,-15,0),0,NONE_,SUNK,-2,True,-9.5,360))
    # Two of the lower blocks and two of the upper give way in turn, everything draws together and holds its breath, and then it all comes at once.
    def low(sx,sz):
        t=.1 if sx*sz>0 else .25
        return {'position':[(0,Z),(t,Z),(round(t+.05,2),(sx*1.6,0,sz),Q),(round(t+.15,2),(sx*.8,0,sz*.5),S),(.45,(-sx*.4,0,-sz*.4),S),(.55,(-sx*.4,0,-sz*.4)),(.65,(sx*3.2,0,sz*1.8),Q),(.8,(sx*1.8,0,sz),S),(1,(sx*2,0,sz),S)]}
    def top(sx,sz):
        t=.25 if sx*sz>0 else .1
        return {'position':[(0,(0,.4,0)),(t,(0,.4,0)),(round(t+.05,2),(sx*1.8,1.6,sz),Q),(round(t+.15,2),(sx*.8,.8,sz*.5),S),(.45,(-sx*.4,-.6,-sz*.4),S),(.55,(-sx*.4,-.6,-sz*.4)),(.7,(sx*11.5,9,sz*1.6),Q),(.85,(sx*8.6,4.4,sz),S),(1,(sx*9,5,sz),S)],
                'rotation':[(0,Z),(.55,Z),(.7,(0,sx*sz*18,-sx*30),Q),(.85,(0,0,-sx*15),S),(1,(0,0,-sx*18),S)]}
    def unfold(i):
        t=round(.65+.05*(abs(i-5)//2),2); far=tuple(1.12*v for v in at[i])
        return {'rotation':[(0,Z),(.6,Z),(.8,far,OUT),(.9,at[i],S),(1,at[i])],'scale':[(0,NONE_),(.55,NONE_),(.6,(1,.1,1)),(.8,(1,1.25,1),OUT),(.9,WHOLE,S),(1,WHOLE)]} if t<.75 else \
               {'rotation':[(0,Z),(.65,Z),(.85,far,OUT),(1,at[i],S)],'scale':[(0,NONE_),(.6,NONE_),(.65,(1,.1,1)),(.85,(1,1.25,1),OUT),(1,WHOLE,S)]}
    def fall(sx,sz): return {'position':[(0,(sx*9,5,sz)),(.3,(sx*12.5,-15,0),IN),(.4,(sx*12.5,-13.6,0),Q),(.5,(sx*12.5,-15,0),IN)],'rotation':[(0,(0,0,-sx*18)),(.3,Z,IN),(.5,Z)]}
    def bob(sx,sz): e=.9 if sx*sz>0 else -.9; return {'position':[(0,(sx*9,5,sz)),(1,(sx*9,5+e,sz),S),(2,(sx*9,5,sz),S)]}
    each=lambda f,of: {b:f(v[0],v[2]) for b,v in of.items()}
    return {'idle':r.anim(3,'loop','shut','shut',{**BEAT,'crown':{'position':wag(3,Z,(0,.7,0))}}),
     'near':r.anim(.4,'hold','shut','ajar',{**appears(),**each(lambda sx,sz:{'position':[(0,Z),(.2,(0,1.2,0),Q),(.4,(0,.4,0),S)]},TOP),'crown':{'position':[(0,Z),(.2,(0,2.4,0),Q),(.4,(0,.8,0),S)]}}),
     'refuse':r.anim(.4,'once','ajar','ajar',{**SHAKE(2.2),'crown':{'position':[(0,(0,.8,0)),(.1,(0,1.6,0)),(.2,(0,.4,0)),(.3,(0,1.2,0)),(.4,(0,.8,0),S)]}}),
     'strain':r.anim(.4,'once','ajar','ajar',{**strained(A,1.3),**gives(),'crown':{'position':[(0,(0,.8,0))]+[(round(.05*i,2),(0,.8+(i*.3 if i%2 else 0),0)) for i in range(1,8)]+[(.4,(0,.8,0))]}}),
     'open':r.anim(1,'once','ajar','open',{**cracks(.45,1,11,-9),**lit(1,.6),**each(low,LOW),**each(top,TOP),
        'crown':{'position':[(0,(0,.8,0)),(.45,(0,-.4,0),S),(.55,(0,-.4,0)),(.75,(0,HIGH+4,0),Q),(.9,(0,HIGH-.8,0),S),(1,(0,HIGH,0),S)],'rotation':[(0,Z),(.55,Z),(1,(0,360,0),OUT)]},
        'body':{'position':[(0,Z),(1,Z)]},
        'cradle':{'position':[(0,Z),(.55,(0,-2,0),S),(.7,(0,7.5,0),Q),(.85,(0,4.5,0),S),(1,(0,5,0),S)]},
        'sun':{'position':[(0,(0,-6,0)),(.55,(0,-6,0)),(.75,Z,OUT),(1,Z)],'scale':[(0,NONE_),(.55,NONE_),(.6,WHOLE),(1,WHOLE)]},
        **{f'ray_{i}':unfold(i) for i in n},
        'root':{'scale':[(0,WHOLE),(.45,(1.05,.92,1.05),S),(.55,(1.07,.9,1.07)),(.65,(.96,1.07,.96),Q),(.8,WHOLE,S),(1,WHOLE)]}}),
     'opened':r.anim(2,'loop','open','open',{**each(bob,TOP),'crown':{'rotation':[(0,(0,360,0)),(2,(0,540,0))],'position':wag(2,(0,HIGH,0),(0,HIGH+1,0))},
        'halo':{'rotation':[(0,Z),(.5,(0,0,2),S),(1.5,(0,0,-2),S),(2,Z,S)]},**{f'ray_{i}':{'rotation':hold(at[i],0,2),'scale':wag(2,WHOLE,(1,1.1 if i%2 else .92,1))} for i in n}}),
     'empty':r.anim(.5,'hold','open','empty',{**each(fall,TOP),'light':{'scale':[(0,SUNK),(.2,NONE_),(.5,NONE_)]},'crown':{'position':[(0,(0,HIGH,0)),(.35,(0,-9.5,0),IN),(.42,(0,-8.4,0),Q),(.5,(0,-9.5,0),IN)]},
        'sun':{'position':[(0,Z),(.3,(0,-6,0),IN),(.5,Z)],'scale':[(0,WHOLE),(.3,WHOLE),(.35,NONE_),(.5,NONE_)]},**{f'ray_{i}':{'rotation':[(0,at[i]),(.3,Z,IN),(.5,Z)],'scale':[(0,WHOLE),(.25,(1,.2,1),IN),(.3,NONE_),(.5,NONE_)]} for i in n}})},.75

# ---- The big chest: three towers on a plinth, 43 x 34 x 29 ------------------------------------------------------------------

# Of each tower: its middle, how high its lower and its upper block are, and how it stands behind once it is open: up and back.
TOWERS={'left':(14,11,9,(0,9,13)),'mid':(0,14,10,(0,13,12)),'right':(-14,11,9,(0,9,13))}
FOOT=5
BIG_SUNK=(.97,.35,.9)
def big():
    face=all_(framed(IVORY,NIGHT,3)); gem=framed(IVORY,NIGHT,2,STAR7,'cream'); trim=all_(framed(IVORY,CLAY,1)); step=all_(framed(IVORY,NIGHT,1),SIDES); ground=framed(STONE,STONE,2)
    def stele(im):   # the underside of an upper block, which faces us once it stands: a tall gate of light
        framed(GOLD,NIGHT,2)(im); star(STAR9,'cream')(im); W,H=im.size
        for y in(4,H-5): art(['#'*(W-8)],{'#':GLOWS['cream']},4,y)(im)
    bones=[Bone('root',None,Z),Bone('body','root',Z)]
    for sx in(-1,1):
        for sz in(-1,1):
            o,sz_=quarter(sx,-1,sz,21,4,14,0); bones[1].c+=capped(o,sz_,(sx,-1,sz),step,4,GOLD,{'up':ground,'down':ground})
    for n,(x,k,u,_) in TOWERS.items():
        sides={} if n=='mid' else {('east' if x>0 else 'west'):gem}
        low=[cube((x-6.5,FOOT,-10.5),(13,k,21),'night',{**face,**sides})]
        for a in(-6.5,3.5):
            for b in(-10.5,7.5): low.append(bar((x+a,FOOT,b),(3,2,3),GOLD)); low[-1].grow=.3
        bones.append(Bone(f'tower_{n}','root',(x,FOOT,0),low))
        # A plate in the top of each tower, which lifts what it holds.
        bones.append(Bone(f'cradle_{n}',f'tower_{n}',(x,FOOT+k,0),[bar((x-4,FOOT+k-2,-4),(8,2,8),GOLD,3),bar((x-2,FOOT+k-6,-2),(4,4,4),IVORY)]))
        y=FOOT+k+1; top=[cube((x-6.5,y,-10.5),(13,u,21),'night',{**face,**sides,'down':stele})]
        for a in(-6.5,3.5):
            for b in(-10.5,7.5): top.append(bar((x+a,y+u-3,b),(3,3,3),GOLD)); top[-1].grow=.3
        if n=='mid': top+=[bar((-4.5,y+u,-7.5),(9,2,15),GOLD),bar((-2.5,y+u+2,-4.5),(5,2,9),IVORY)]
        else: top.append(bar((x-3.5,y+u,-6.5),(7,2,13),GOLD))
        bones.append(Bone(f'top_{n}','root',(x,y+u/2,0),top))
    at=(0,FOOT,0); cores=lambda i:[((-19.5+i,FOOT+i,-9.5+i),(39-2*i,20-i,19-2*i)),((-5.5+i,FOOT+20,-9.5+i),(11-2*i,4-i,19-2*i))]
    bones+=[core('dark','body',at,cores(1),'void',NIGHT[0]),core('light','body',at,cores(0),'core',WHITE),Bone('items','body',(0,20,0))]
    # Two bars across all three, held by the seal.
    for n,s in(('bar_left',1),('bar_right',-1)): bones.append(Bone(n,'root',(s*13,15,-11.5),[bar((4.5 if s>0 else -20.5,13.5,-11.6),(16,3,1),GOLD,5)]))
    bones+=great_seal('root',15.5,-12,15)
    bones.append(note('body',(15,4.05,-14),'up'))
    return bones
def big_anims():
    side=lambda n: (TOWERS[n][0]>0)-(TOWERS[n][0]<0)
    REST={'left':(3,-6,15.5),'right':(-3,-6,15.5),'mid':(0,-9.5,16.5)}      # empty: down behind the towers, still on end
    def pose(open_=False,down=False,light=WHOLE,core_=WHOLE,up=-1,lift=0):
        p={'light':(None,None,light),'dark':(None,None,core_),**seal_pose(open_ or down,12,-6,200)}
        for n,(_,_,_,back) in TOWERS.items():
            s=side(n); gone=open_ or down
            p[f'tower_{n}']=(None,(s*2 if gone else 0,0,0)); p[f'cradle_{n}']=(None,(0,up,0))
            p[f'top_{n}']=((90 if gone else 0,0,0),REST[n] if down else (s*3,back[1],back[2]) if open_ else (0,lift,0))
        for n,s in(('bar_left',1),('bar_right',-1)): p[n]=((90,s*8,0),(s*1.5,-9.5,-1.3)) if open_ or down else (Z,Z)
        return p
    r=Rig(shut=pose(light=NONE_),ajar=pose(lift=.4),open=pose(True,light=BIG_SUNK,core_=BIG_SUNK,up=4),empty=pose(down=True,light=NONE_,core_=BIG_SUNK))
    START={'left':1.15,'right':1.25,'mid':1.45}
    def stands(n):
        """Its upper block lifts off, tips up on end and stands behind the tower with its lit side to us."""
        t=START[n]; q=lambda d: round(t+d,2); s=side(n); _,_,_,(_,y,z)=TOWERS[n]
        return {'position':[(0,(0,.4,0)),(.9,(0,.4,0)),(1,(s*2,.4,0),Q),(t,(s*2,0,0),S),(q(.15),(s*2.5,10,2),Q),(q(.35),(s*3,y+3,z+1),S),(q(.5),(s*3,y-.8,z),S),(q(.6),(s*3,y,z),S),(2.5,(s*3,y,z))],
                'rotation':[(0,Z),(q(.05),Z),(q(.35),(97,0,0),S),(q(.5),(87,0,0),S),(q(.6),(90,0,0),S),(2.5,(90,0,0))]}
    def slides(n): s=side(n); return {'position':[(0,Z),(.9,Z),(1,(s*2.6,0,0),Q),(1.1,(s*2,0,0),S),(2.5,(s*2,0,0))]}
    def punches(n):
        t=1.7 if n!='mid' else 1.8
        return {'position':[(0,(0,-1,0)),(t,(0,-1,0)),(round(t+.1,2),(0,6,0),Q),(round(t+.25,2),(0,3.4,0),S),(round(t+.35,2),(0,4,0),S),(2.5,(0,4,0))]}
    def drops(s,t):
        q=lambda d: round(t+d,2)
        return {'position':[(0,Z),(t,Z),(q(.1),(s*.8,.5,-1.6),Q),(q(.3),(s*1.5,-9.5,-1.3),IN),(q(.35),(s*1.5,-8.5,-1.3),Q),(q(.45),(s*1.5,-9.5,-1.3),IN),(2.5,(s*1.5,-9.5,-1.3))],
                'rotation':[(0,Z),(t,Z),(q(.3),(90,s*8,0),IN),(2.5,(90,s*8,0))]}
    def sinks(n):
        s=side(n); _,_,_,(_,y,z)=TOWERS[n]; a=REST[n]
        return {'position':[(0,(s*3,y,z)),(.4,a,IN),(.45,(a[0],a[1]+.6,a[2]),Q),(.5,a,IN)]}
    def bob(n):
        s=side(n); _,_,_,(_,y,z)=TOWERS[n]; e=.8 if n!='mid' else -.8
        return {'position':[(0,(s*3,y,z)),(1,(s*3,y+e,z),S),(2,(s*3,y,z),S)]}
    # The great seal turns against what holds it, one way and the other, and cracks at half a second.
    seal={b:{**ch,'position':[(0,Z),(.45,Z)]+[k for k in ch['position'] if k[0]>.45]} for b,ch in cracks(.5,2.5,12,-6,200).items()}
    each=lambda f,name: {f'{name}_{n}':f(n) for n in TOWERS}
    knocks=lambda n: {'position':[(0,(0,.4,0))]+[(round(.05*i,2),(0,.4+(1.2*i/7 if i%3==list(TOWERS).index(n) else 0),0)) for i in range(1,8)]+[(.4,(0,.4,0))]}
    return {'idle':r.anim(3,'loop','shut','shut',BEAT),
     'near':r.anim(.4,'hold','shut','ajar',{**appears(),**each(lambda n:{'position':[(0,Z),(.2,(0,1.1,0),Q),(.4,(0,.4,0),S)]},'top')}),
     'refuse':r.anim(.4,'once','ajar','ajar',{'lock':{'rotation':[(0,Z),(.05,(0,0,8)),(.15,(0,0,-8)),(.25,(0,0,5)),(.4,Z,S)]}}),
     'strain':r.anim(.4,'once','ajar','ajar',{**each(knocks,'top'),**gives()}),
     'open':r.anim(2.5,'once','ajar','open',{**seal,'lock':{'rotation':[(0,Z),(.15,(0,0,-14),S),(.45,(0,0,30),'easeInOutCubic'),(2.5,(0,0,30))]},
        **each(stands,'top'),**each(slides,'tower'),**each(punches,'cradle'),'bar_left':drops(1,.6),'bar_right':drops(-1,.7),**lit(2.5,1.02,BIG_SUNK),
        'root':{'rotation':[(0,Z),(.9,Z),(.95,(0,0,.5)),(1,(0,0,-.4)),(1.1,Z),(2.5,Z)]}}),
     'opened':r.anim(2,'loop','open','open',each(bob,'top')),
     'empty':r.anim(.5,'hold','open','empty',{**each(sinks,'top'),'light':{'scale':[(0,BIG_SUNK),(.3,NONE_),(.5,NONE_)]}})},1.9

MODELS={'chest_large':(large,large_anims,[4,4,1.5]),'chest_golden':(golden,golden_anims,[5,5,1.75]),'chest_big':(big,big_anims,[6,6,2])}
def main():
    for name,(build,anims,box) in MODELS.items():
        table,reveal=anims(); deliver(name,build(),table,box,reveal)
if __name__=='__main__': main()
