"""The puzzle blocks, a pilot (docs/CHESTS.md 5b): the small chest and the mountain shrine, built of blocks that come apart,
held shut by Claude's wax star.

    python3 art/scripts/puzzle_models.py      needs Pillow

Same bone and animation names as the models they replace, so code does not have to know. Shut is a tight stack with dark seams,
light in the seams is unsealing, blocks apart is done.
"""
from next_crew import *
from chest_kit import *
from chest_models import Rig
from shrine_models import MOSS, ROCK, SNOW, rock, top_

WAX=ramp('6A2A14 98401F C25A30 E07C4C F6A878')
for n,c in {'wax':WAX}.items(): MAT[n]=(c[2],c[3],c[1],c[3],c[1])
MAT['core']=(WHITE,)*5; MAT['beam']=(GLOWS['blue'],)*5; MAT['void']=(NIGHT[0],)*5
NONE_,WHOLE=(0,0,0),(1,1,1)
def cube(o,sz,mat,paint=None,faces=None,grow=0):
    c=Cube(o,sz,mat,paint,faces); c.grow=grow; return c

# ---- A block of the puzzle --------------------------------------------------------------------------------------------

def panel(glyph=None):
    """Flat midnight with a lit bevel and one sunk square. `glyph` is the colour of a small inlaid diamond, which glows."""
    def f(im):
        W,H=im.size; im.paste(NIGHT[2],(0,0,W,H))
        for x in range(W): im.putpixel((x,0),NIGHT[3]); im.putpixel((x,H-1),NIGHT[1])
        for y in range(H): im.putpixel((0,y),NIGHT[3]); im.putpixel((W-1,y),NIGHT[1])
        if W>6 and H>5:
            for x in range(2,W-2): im.putpixel((x,2),NIGHT[1]); im.putpixel((x,H-3),NIGHT[3])
            for y in range(2,H-2): im.putpixel((2,y),NIGHT[1]); im.putpixel((W-3,y),NIGHT[3])
        if glyph:
            art(['##','##'],{'#':glyph})(im)
    return f
PANEL=all_(panel())
def block(o,sz,corner,c=IVORY,paint=None,cap=3):
    """A block, with a cap of metal on the corner that is a corner of the whole stack. corner: (-1 or 1) for x, y, z."""
    out=[cube(o,sz,'night',{**PANEL,**(paint or {})})]
    at=[o[i]+(sz[i]-cap if corner[i]>0 else 0) for i in range(3)]
    out.append(cube(tuple(at),(cap,)*3,NAME[id(c)],M(c),grow=.3))
    return out

# ---- Claude's wax star --------------------------------------------------------------------------------------------------

def seal_art():
    """A round seal of orange wax, 13 across, with Claude's eight thin rays pressed into it."""
    rows=[]
    for y in range(13):
        row=''
        for x in range(13):
            a,b=x-6,y-6; far=a*a+b*b
            if far>42: row+='.'
            elif far<=2 or (far<=25 and (a==0 or b==0)) or (far<=18 and abs(a)==abs(b)): row+='p'
            elif far>30: row+='d' if a+b>0 else 'w'
            else: row+='l'
        rows.append(row)
    return rows
def wax(x0,wide):
    """One half of the seal, `wide` pixels of its drawing from x0 on. The seal is not light: it never glows."""
    def f(im):
        key={'w':WAX[3],'l':WAX[2],'d':WAX[0],'p':h('FFF0E0')}
        im.paste(CLEAR,(0,0,*im.size))
        for y,row in enumerate(seal_art()):
            for x,ch in enumerate(row[x0:x0+wide]):
                if ch in key: im.putpixel((x,y),key[ch])
    return f
def seal(parent,cx,cy,z):
    """Two halves under `lock`. The picture on a north face reads from +x to -x."""
    half=lambda n,x,w,x0: Bone(n,'lock',(x+w/2,cy,z),[cube((x,cy-6.5,z-1),(w,13,0),'wax',{'north':wax(x0,w)},['north'])])
    return [Bone('lock',parent,(0,cy,z)),half('seal_left',-.5,7,0),half('seal_right',-6.5,6,7)]

# ---- The small chest, 19 x 17 x 17 -------------------------------------------------------------------------------------

CORNERS={f'{l}_{f}{s}':(sx,sy,sz) for l,sy in(('low',-1),('top',1)) for f,sz in(('f',-1),('b',1)) for s,sx in(('l',-1),('r',1))}
def small():
    bones=[Bone('root',None,Z),Bone('body','root',Z,[])]
    for n,(sx,sy,sz) in CORNERS.items():
        o=(.5 if sx>0 else -9.5, 9 if sy>0 else 0, .5 if sz>0 else -8.5)
        side={('east' if sx>0 else 'west'):panel(GLOWS['cream'])}
        if sy>0: side['up']=panel(GLOWS['cream'])
        bones.append(Bone(n,'root',(o[0]+4.5,o[1]+4,o[2]+4),block(o,(9,8,9 if False else 8),(sx,sy,sz),paint=side)))
    core=(0,1,0)
    bones+=[Bone('dark','body',core,[cube((-7.5,2,-6.5),(15,13,13),'void',all_(fill(NIGHT[0])))]),
        Bone('light','body',core,[cube((-8.5,1,-7.5),(17,15,15),'core',all_(fill(WHITE)))]),
        # What throws it out: a gold plate on a post.
        Bone('cradle','body',core,[bar((-4,7,-4),(8,2,8),GOLD),bar((-2,2,-2),(4,5,4),IVORY)]),
        Bone('items','body',(0,10,0))]
    bones+=seal('root',0,8.5,-8.4)
    bones.append(Bone('note','top_br',(2,17.4,0),[cube((2,17.4,1),(4,0,5),'ivory',{'up':lambda im:(im.paste(h('F5DF8E'),(0,0,*im.size)),[im.putpixel((x,y),S3) for y in (1,3) for x in (1,2)])},['up'])]))
    return bones

def small_anims():
    def pose(out=(0,0,0),low=(0,0,0),light=WHOLE,dark=WHOLE,cradle=(0,0,0),wax=(0,0,0),wax_scale=WHOLE,roll=0,turn=0):
        """out and low: how far the upper and lower blocks move outwards (x), up (y) and apart front to back (z)."""
        p={'light':(None,None,light),'dark':(None,None,dark),'cradle':(None,cradle),
           'seal_left':((0,0,roll*6),(wax[0],wax[1],wax[2]),wax_scale),'seal_right':((0,0,-roll*6),(-wax[0],wax[1],wax[2]),wax_scale)}
        for n,(sx,sy,sz) in CORNERS.items():
            x,y,z=out if sy>0 else low
            p[n]=((0,turn*sx*sz if sy>0 else 0,-sx*roll if sy>0 else 0),(sx*x,y,sz*z))
        return p
    off=(0,0,0)
    # Open, what was inside has sunk into the lower blocks, out of the way of what comes up.
    SUNK=(.9,.4,.9)
    r=Rig(shut=pose(light=NONE_),
          ajar=pose(out=(0,.4,0)),
          open=pose(light=SUNK,dark=SUNK,out=(7,3,1),low=(2,0,1),cradle=(0,4,0),wax=(6,-7,-3),wax_scale=NONE_,roll=16,turn=12),
          empty=pose(out=(10.5,-9,0),low=(0,0,0),light=NONE_,dark=SUNK,cradle=(0,-3,0),wax=(6,-7,-3),wax_scale=NONE_))
    moving=list(CORNERS)
    def jitter(ch,a,keys):
        return {ch:{'position':keys}}
    def blocks(fn):
        """The same timing for every block: fn(sx, sy, sz) gives its channels."""
        return {n:fn(*CORNERS[n]) for n in moving}
    # Each block knocks outwards in turn, harder each time, and the seal gives a little.
    def strain(sx,sy,sz):
        lift=.4 if sy>0 else 0; keys=[(0,(0,lift,0))]
        for i in range(1,8):
            k=(1.3 if i%2==(0 if sx*sz>0 else 1) else .1)*i/7
            keys.append((round(.05*i,2),(sx*k,lift+(k*.6 if sy>0 else 0),sz*k*.5)))
        keys.append((.4,(sx*.3,lift,sz*.2)))
        return {'position':keys}
    def burst(sx,sy,sz):
        if sy>0:
            return {'position':[(0,(sx*.3,.4,sz*.2)),(.1,(-sx*.3,-.8,-sz*.3),Q),(.2,(sx*9,6,sz*1.5),Q),(.35,(sx*6.5,2.4,sz),S),(.6,(sx*7,3,sz),S)],
                    'rotation':[(0,Z),(.1,Z),(.2,(0,sx*sz*22,-sx*26),Q),(.35,(0,sx*sz*9,-sx*13),S),(.6,(0,sx*sz*12,-sx*16),S)]}
        return {'position':[(0,(sx*.3,0,sz*.2)),(.1,(-sx*.3,0,-sz*.3),Q),(.2,(sx*3,0,sz*1.6),Q),(.35,(sx*1.8,0,sz),S),(.6,(sx*2,0,sz),S)]}
    def halves(n,s):
        return {'position':[(0,Z),(.05,(s*.8,0,-.8),Q),(.25,(s*7,2,-5),Q),(.45,(s*9,-7,-6),IN),(.6,(s*9,-7,-6))],
                'rotation':[(0,Z),(.45,(0,0,s*140),Q),(.6,(0,0,s*140))],'scale':[(0,WHOLE),(.4,WHOLE),(.55,NONE_),(.6,NONE_)]}
    bob=lambda sx,sy,sz: {'position':[(0,(sx*7,3,sz)),(1,(sx*7,3+(.9 if sx*sz>0 else -.9),sz),S),(2,(sx*7,3,sz),S)]} if sy>0 else {'position':[(0,(sx*2,0,sz)),(2,(sx*2,0,sz))]}
    def fall(sx,sy,sz):
        if sy<0: return {'position':[(0,(sx*2,0,sz)),(.3,Z,IN),(.5,Z)]}
        return {'position':[(0,(sx*7,3,sz)),(.3,(sx*10.5,-9,0),IN),(.4,(sx*10.5,-7.8,0),Q),(.5,(sx*10.5,-9,0),IN)],'rotation':[(0,(0,sx*sz*12,-sx*16)),(.3,Z,IN),(.5,Z)]}
    seal_beat={n:{'scale':[(0,WHOLE),(1.8,WHOLE),(1.95,(1.12,1.12,1),Q),(2.2,WHOLE,S),(3,WHOLE)]} for n in ('seal_left','seal_right')}
    return {'idle':r.anim(3,'loop','shut','shut',seal_beat),
     'near':r.anim(.4,'hold','shut','ajar',{'light':{'scale':[(0,NONE_),(.15,WHOLE),(.4,WHOLE)]},**blocks(lambda sx,sy,sz:{'position':[(0,Z),(.2,(sx*.4,1.2 if sy>0 else 0,0),Q),(.4,(0,.4 if sy>0 else 0,0),S)]})}),
     'refuse':r.anim(.4,'once','ajar','ajar',tr(root=([(0,Z),(.05,(0,0,2.5)),(.1,(0,0,-2.5)),(.15,(0,0,2)),(.2,(0,0,-2)),(.25,(0,0,1)),(.4,Z,S)],None))),
     'strain':r.anim(.4,'once','ajar','ajar',{**blocks(strain),
        'seal_left':{'position':[(0,Z),(.1,(.2,0,0)),(.15,Z),(.25,(.4,0,0)),(.3,(.1,0,0)),(.4,(.5,0,0))]},
        'seal_right':{'position':[(0,Z),(.1,(-.2,0,0)),(.15,Z),(.25,(-.4,0,0)),(.3,(-.1,0,0)),(.4,(-.5,0,0))]}}),
     'open':r.anim(.6,'once','ajar','open',{**blocks(burst),'seal_left':halves('seal_left',1),'seal_right':halves('seal_right',-1),
        'light':{'scale':[(0,WHOLE),(.1,WHOLE),(.2,SUNK,Q),(.6,SUNK)]},'dark':{'scale':[(0,WHOLE),(.1,WHOLE),(.2,SUNK,Q),(.6,SUNK)]},
        'cradle':{'position':[(0,Z),(.1,(0,-2,0),Q),(.2,(0,6,0),Q),(.35,(0,3.5,0),S),(.6,(0,4,0),S)]}}),
     'opened':r.anim(2,'loop','open','open',blocks(bob)),
     'empty':r.anim(.5,'hold','open','empty',{**blocks(fall),'light':{'scale':[(0,SUNK),(.2,NONE_),(.5,NONE_)]}})},.2

# ---- The mountain -------------------------------------------------------------------------------------------------------

# Of each tier of the mountain: how high it starts, how high it is, the size of one of its four blocks, and how far it lifts.
TIERS=[('tier_1',6,9,15,12,2),('tier_2',15,10,11,9,6),('tier_3',25,10,7,6,11)]
LIFT_CAP=17
def stone(o,sz,seed,snow=False,moss=False):
    s=rock(seed,snow,moss); t=top_(SNOW if snow else MOSS if moss else ROCK,seed)
    return cube(o,sz,'rock',{**all_(s,SIDES),'up':t,'down':top_(ROCK,seed+40)})
def tree(x,y,z): return [cube((x-.5,y,z-.5),(1,2,1),'walnut'),cube((x-1.5,y+2,z-1.5),(3,2,3),'moss2'),cube((x-1,y+4,z-1),(2,2,2),'moss2'),cube((x-.5,y+6,z-.5),(1,1,1),'snow')]
def puff(x,y,z): return [cube((x-4,y,z-2),(8,3,4),'cloud'),cube((x-2,y+2,z-1.5),(4,3,3),'cloud'),cube((x+2.5,y+.8,z-1.5),(3,2,3),'cloud')]
def mountain():
    bones=[Bone('root',None,Z),Bone('body','root',Z,[])]
    for sx in(-1,1):
        for sz in(-1,1):
            o=(.5 if sx>0 else -22.5,0,.5 if sz>0 else -18.5)
            bones[1].c+=block(o,(22,6,18),(sx,-1,sz),paint={'up':top_(MOSS,4)},cap=4)
    bones[1].c+=tree(-19,6,-10)+tree(-18,6,8)+tree(19,6,-9)+tree(18,6,11)
    for i,(n,y,tall,w,d,lift) in enumerate(TIERS):
        cubes=[]
        for sx in(-1,1):
            for sz in(-1,1):
                o=(.5 if sx>0 else -w-.5, y, .5 if sz>0 else -d-.5)
                cubes.append(stone(o,(w,tall,d),i*4+(sx+1)+(sz+1)//2,snow=i==2,moss=i==0))
        cubes.append(cube((-w+1.5,y+.5,-d+1.5),(2*w-3,tall-1,2*d-3),'void',all_(fill(NIGHT[0]))))
        bones.append(Bone(n,'root',(0,y,0),cubes))
        bones.append(Bone(f'glow_{i+1}',n,(0,y+tall/2,0),[cube((-w+.5,y+.4,-d+.5),(2*w-1,tall-1,2*d-1),'beam',all_(fill(GLOWS['blue'])))]))
    # The column that shows between the tiers once they stand apart.
    bones.append(Bone('core','root',(0,6,0),[cube((-3,6,-3),(6,45,6),'beam',all_(fill(GLOWS['blue'])))]))
    bones.append(Bone('cap','root',(0,35,0),[stone((-4.5,35,-3.5),(9,6,7),21,snow=True)]))
    bones.append(Bone('flag','cap',(0,41,0),[cube((-.5,41,-.5),(1,7,1),'walnut'),cube((.5,44,-.1),(5,3,0),'red2',None,['north','south'])]))
    bones.append(Bone('star','cap',(0,48,0),[cube((-.5,43.5,-.5),(1,9,1),'beam'),cube((-4.5,47.5,-.5),(4,1,1),'beam'),cube((.5,47.5,-.5),(4,1,1),'beam'),cube((-1.5,46.5,-1.5),(3,3,3),'beam')]))
    bones+=seal('body',0,6,-18.4)
    bones+=[Bone('clouds','root',(0,30,0)),Bone('cloud_1','clouds',(0,30,-17),puff(0,29,-17)),Bone('cloud_2','clouds',(-16,22,9),puff(-16,21,9)),Bone('cloud_3','clouds',(17,26,9),puff(17,25,9))]
    return bones

def mountain_anims():
    glows=('glow_1','glow_2','glow_3')
    def pose(up):
        p={g:(None,None,WHOLE if up else NONE_) for g in glows}
        p['core']=(None,None,WHOLE if up else (1,0,1))
        for n,_,_,_,_,lift in TIERS: p[n]=(Z,(0,lift if up else 0,0))
        p['cap']=(Z,(0,LIFT_CAP if up else 0,0))
        p['flag']=(Z,Z,NONE_ if up else WHOLE); p['star']=(Z,None,WHOLE if up else NONE_); p['clouds']=(Z,Z)
        for n,s in(('seal_left',1),('seal_right',-1)): p[n]=(Z,(s*9,-4,-4) if up else Z,NONE_ if up else WHOLE)
        return p
    r=Rig(shut=pose(False),up=pose(True))
    bob={f'cloud_{i}':{'position':[(t,(0,(1.5*(-1)**i if t%8==4 else 0),0),S) for t in range(0,25,4)]} for i in(1,2,3)}
    turn=lambda L: {'clouds':{'rotation':[(L*i/4,(0,90*i,0)) for i in range(5)]}}
    def tier(i,lift):
        """It lifts, turns once round like the ring of a combination lock, and clicks into place. Bottom first."""
        t=.35+.18*i
        return {'position':[(0,Z),(.3,Z),(round(t,2),Z),(round(t+.3,2),(0,lift+2.5,0),Q),(round(t+.55,2),(0,lift-.6,0),IN),(round(t+.65,2),(0,lift,0),Q),(2.5,(0,lift,0))],
                'rotation':[(0,Z),(round(t+.1,2),Z),(round(t+.6,2),(0,360 if i%2 else -360,0),S),(2.5,(0,360 if i%2 else -360,0))]}
    shake=[(0,Z)]+[(round(.05*i,2),((.5 if i%2 else -.5)*i/7,0,0)) for i in range(1,8)]+[(.4,Z),(2.5,Z)]
    halves=lambda s: {'position':[(0,Z),(.25,(s*.6,0,-.5)),(.4,(s*6,3,-6),Q),(.7,(s*9,-4,-4),IN),(2.5,(s*9,-4,-4))],'rotation':[(0,Z),(.25,Z),(.7,(0,0,s*150),Q),(2.5,(0,0,s*150))],'scale':[(0,WHOLE),(.65,WHOLE),(.85,NONE_),(2.5,NONE_)]}
    idle_beat={n:{'scale':[(0,WHOLE)]+[(t,((1.1,1.1,1) if t%4==2 else WHOLE),S) for t in range(2,25,2)]} for n in('seal_left','seal_right')}
    raise_={'root':{'position':shake},'seal_left':halves(1),'seal_right':halves(-1),
        **{n:tier(i,lift) for i,(n,_,_,_,_,lift) in enumerate(TIERS)},
        **{g:{'scale':[(0,NONE_),(.2,NONE_),(.4,WHOLE,Q),(2.5,WHOLE)]} for g in glows},
        'core':{'scale':[(0,(1,0,1)),(.4,(1,0,1)),(1.3,WHOLE,Q),(2.5,WHOLE)]},
        'cap':{'position':[(0,Z),(.9,Z),(1.3,(0,LIFT_CAP+5,0),Q),(1.55,(0,LIFT_CAP-1,0),IN),(1.7,(0,LIFT_CAP,0),Q),(2.5,(0,LIFT_CAP,0))],'rotation':[(0,Z),(.9,Z),(1.7,(0,720,0),OUT),(2.5,(0,720,0))]},
        'flag':{'scale':[(0,WHOLE),(1.1,WHOLE),(1.3,NONE_),(2.5,NONE_)]},
        'star':{'scale':[(0,NONE_),(1.55,NONE_),(1.75,(1.8,1.8,1.8),Q),(2,WHOLE,S),(2.5,WHOLE)],'rotation':[(0,Z),(1.55,Z),(2.5,(0,360,0),OUT)]},
        'clouds':{'rotation':[(0,Z),(.8,Z),(2.5,(0,360,0),OUT)],'position':[(0,Z),(2.5,Z)]},
        **{f'cloud_{i}':{'position':[(0,Z),(2.5,Z)]} for i in(1,2,3)}}
    float_={n:{'position':[(t,(0,lift+(0 if t%6==0 else (.7 if i%2 else -.7)),0),S) for t in range(0,25,3)]} for i,(n,_,_,_,_,lift) in enumerate(TIERS)}
    return {'idle':r.anim(24,'loop','shut','shut',{**turn(24),**bob,**idle_beat}),
     'raise':r.anim(2.5,'once','shut','up',raise_),
     'used':r.anim(24,'loop','up','up',{**turn(24),**float_,'star':{'rotation':[(6*i,(0,360*i,0)) for i in range(5)],'scale':[(0,WHOLE)]+[(2*i,((1.2,1.2,1.2) if i%2 else WHOLE),S) for i in range(1,13)]}})}

def main():
    table,reveal=small_anims(); deliver('chest_small',small(),table,[3,2.5,1],reveal)
    deliver('shrine_mountain',mountain(),mountain_anims(),[5,5,2])
if __name__=='__main__': main()
