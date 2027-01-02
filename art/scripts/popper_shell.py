"""The Party Popper's shell: the ring where it lands, the party shell that drops into it and the confetti it goes off in (docs/BOSSES.md 19b).

    python art/scripts/popper_shell.py      needs Pillow

Writes art/models/popper_shell.bbmodel, its textures (and the dud's), and the geometry and animations as Blockbench exports them.
`ranch_blockbench.py popper_shell` then validates, draws and exports them through Blockbench; edit this script, not its output.
"""
import json, math
from next_crew import *
from crew_models import face_img, places

NAME='popper_shell'
# As PartyPopperEntity.SHELL_RADIUS, in pixels: the outer edge of the ring is the edge of the harm.
R=36.8
# The fall lasts this long in the animation; the game plays it faster or slower to land on its tick.
FLIGHT,DROP=1.4,0.6

def colours(dud):
    """The live shell in the Popper's orange and cream, the dud in a sick green."""
    main,light=(('8FCB3F','C3EC82','5C8A22'),('C9D6A8','E4EDCB','93A172')) if dud else (('F2913D','FFC07F','B4571C'),('D9452F','F2755E','932B20'))
    for name,(b,l,d) in(('ps_main',main),('ps_light',light)): MAT[name]=(h(b),h(l),h(d),h(l),h(d))
    glow=h(main[0])[:3]
    MAT['ps_fill']=tuple(glow+(a,) for a in(70,110,110,70,40))
    MAT['ps_steel']=(h('5C5F66'),h('8A8E96'),h('3C3E44'),h('8A8E96'),h('3C3E44'))
    MAT['ps_spark']=(h('FFE48A'),h('FFFDF2'),h('FFB52E'),h('FFFDF2'),h('FFB52E'))
    MAT['ps_lime']=(h('8FCB3F'),h('C3EC82'),h('5C8A22'),h('C3EC82'),h('5C8A22'))
    MAT['ps_sky']=(h('4FB8E8'),h('A9E0FA'),h('2C83AD'),h('A9E0FA'),h('2C83AD'))
GLOWS=('ps_main','ps_light','ps_spark','ps_lime','ps_sky')

def pixels(cell,inside,mat):
    """A flat shape of square pixels, its rows joined into boxes of one colour: (x, z, width, depth, colour)."""
    n=int(R//cell)+1; out=[]
    for j in range(-n,n):
        z=(j+.5)*cell; run=None
        for i in range(-n,n+1):
            x=(i+.5)*cell; m=mat(x,z) if i<n and inside(x,z) else None
            if run and m!=run[1]: out.append((run[0]*cell,j*cell,(i-run[0])*cell,cell,run[1])); run=None
            if m and not run: run=(i,m)
    return out

def shell_model():
    sector=lambda x,z: 'ps_main' if int((math.atan2(z,x)+math.pi)/(math.pi/6))%2==0 else 'ps_light'
    ring=[Cube((x,.2,z),(w,2,d),m) for x,z,w,d,m in pixels(3,lambda x,z: R-5.5<=math.hypot(x,z)<=R,sector)]
    fill=[Cube((x,.1,z),(w,0,d),'ps_fill',faces=['up']) for x,z,w,d,m in pixels(3,lambda x,z: math.hypot(x,z)<R-5.5,lambda x,z:'ps_fill')]
    # Six little squibs stand on the ring.
    pegs=[c for i in range(6) for a in[i*math.pi/3+math.pi/12] for x,z in[(round(math.cos(a)*(R-3)),round(math.sin(a)*(R-3)))]
          for c in(Cube((x-2,2.2,z-2),(4,5,4),'ps_light'),Cube((x-1,7.2,z-1),(2,2,2),'ps_spark'))]
    # The shell: a fat party cracker, nose down, ribbons behind it.
    body=[Cube((-3,3,-3),(6,4,6),'ps_steel'),Cube((-5,7,-5),(10,4,10),'ps_main'),
          Cube((-7,11,-7),(14,5,14),'ps_light'),Cube((-7.5,16,-7.5),(15,4,15),'ps_main'),Cube((-7,20,-7),(14,5,14),'ps_light'),Cube((-5,25,-5),(10,3,10),'ps_steel'),
          Cube((-1,0,-1),(2,3,2),'ps_spark')]
    tails=[c for x,z,m,k in((-4,-4,'ps_main',11),(3,-3,'ps_sky',14),(-3,3,'ps_lime',13),(4,3,'ps_light',9),(0,0,'ps_spark',16)) for c in(Cube((x-.5,28,z-.5),(1,k,1),m),Cube((x-1,28+k,z-1),(2,2,2),m))]
    bits=[Bone(f'bit_{i}','root',(0,3,0),[Cube((-2,2,-1),(4,3,2),('ps_main','ps_light','ps_lime','ps_sky','ps_spark')[i%5])]) for i in range(20)]
    flash=[Cube((-16,2,-2),(32,2,4),'ps_spark'),Cube((-2,2.1,-16),(4,2,32),'ps_spark'),Cube((-8,2.2,-8),(16,3,16),'ps_light')]
    return [Bone('root',None,Z),Bone('ring','root',Z,ring),Bone('pegs','ring',Z,pegs),Bone('fill','root',Z,fill),
            Bone('shell','root',Z,body+tails),Bone('flash','root',(0,3,0),flash),*bits]

def anims():
    flat=lambda s:(s,1,s)
    t=lambda s:round(FLIGHT-DROP+s,2)
    gone=[(0,OFF),(FLIGHT,OFF)]
    fall={'ring':{'scale':[(0,flat(.2)),(.15,flat(1.08),Q),(.25,ON,S),(FLIGHT,ON)]},
          # The squibs hop faster as it comes.
          'pegs':{'position':[(0,Z),(.35,(0,2,0),Q),(.5,Z,IN),(.75,(0,2,0),Q),(.85,Z,IN),(1,(0,3,0),Q),(1.1,Z,IN),(1.2,(0,3,0),Q),(1.3,Z,IN),(FLIGHT,(0,3,0),Q)]},
          # Full means now.
          'fill':{'scale':[(0,flat(.08)),(FLIGHT,ON)]},
          'shell':{'scale':[(0,OFF),(t(-.05),OFF),(t(0),ON),(FLIGHT,ON)],'position':[(0,(0,170,0)),(t(0),(0,170,0)),(FLIGHT,Z,IN)],'rotation':[(0,Z),(t(0),Z),(FLIGHT,(0,270,0))]},
          'flash':{'scale':gone}}
    for i in range(20): fall[f'bit_{i}']={'scale':gone}
    burst={'ring':{'scale':[(0,ON),(.1,flat(1.12),Q),(.2,flat(1.05),S),(.35,OFF,IN),(.6,OFF)]},'fill':{'scale':[(0,ON),(.05,OFF),(.6,OFF)]},'shell':{'scale':[(0,OFF),(.6,OFF)]},
           'flash':{'scale':[(0,(.4,.4,.4)),(.1,(1.6,2,1.6),Q),(.25,OFF,IN),(.6,OFF)],'rotation':[(0,Z),(.25,(0,45,0))]}}
    for i in range(20):
        a=i*2.399963; far=14+(i*7)%19; up=16+(i*11)%22
        x,z=round(math.cos(a)*far,1),round(math.sin(a)*far,1)
        burst[f'bit_{i}']={'position':[(0,Z),(.2,(round(x*.7,1),up,round(z*.7,1)),Q),(.6,(x,0,z),IN)],'rotation':[(0,Z),(.6,(360 if i%2 else -360,180,90*(i%3)))],
                           'scale':[(0,(1.4,1.4,1.4)),(.45,ON),(.6,OFF,IN)]}
    return {'fall':(FLIGHT,'hold',fall),'burst':(.6,'hold',burst)}

def paint(bones,size):
    tex,glow=Image.new('RGBA',size),Image.new('RGBA',size)
    for b in bones:
        for c in b.c:
            for f,(x,y,w,k) in places(c).items():
                if not w or not k or (c.faces and f not in c.faces): continue
                im=face_img(c,f); tex.paste(im,(x,y))
                if c.mat in GLOWS: glow.paste(im,(x,y))
    return tex,glow

def main():
    size=(256,256)
    for dud in(True,False):
        colours(dud); bones=shell_model(); layout(bones,size); tex=paint(bones,size)
        file=NAME+('_dud' if dud else '')
        tex[0].save(TEX/f'{file}.png'); tex[1].save(TEX/f'{file}_glowmask.png')
    (ROOT/f'art/models/{NAME}.bbmodel').write_text(json.dumps(bbmodel(NAME,bones,anims(),[6,13,6],tex,size)),newline='\n')
    (ROOT/f'build/room-review/ranch-models').mkdir(parents=True,exist_ok=True)
    (ROOT/f'build/room-review/ranch-models/{NAME}.json').write_text('{}')
if __name__=='__main__': main()
