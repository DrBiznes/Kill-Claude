"""The Tutorial's moves for its own three attacks (docs/BOSSES.md 17), added to the model that exists.

    python3 art/scripts/tutorial_moves.py      needs Pillow

Changes art/models/tutorial.bbmodel and the two tutorial textures in place: ten animations and two spare pictures for its screen.
Running it again replaces what it added and nothing else. Then validate and export from Blockbench.
Same space and signs as crew_models.py: +x leans back or swings an arm forward, an arm at 180 points up.
"""
import base64, io, json, random, uuid
from math import cos, pi, radians, sin
from PIL import Image
from crew_models import ROOT, TEX, ON, h, hold, png

FILE=ROOT/'art/models/tutorial.bbmodel'
uid=lambda *k: str(uuid.uuid5(uuid.NAMESPACE_URL,'killclaude/tutorial/moves/'+'/'.join(map(str,k))))
S,OUT,IN='easeInOutSine','easeOutCubic','easeInQuad'

# ---- Two more pictures for the screen ---------------------------------------------------------------------------------
# They wait inside the head, where nobody sees them, and slide out in front of the face. So no older animation has to hide them.

AWAY,SHOWN=(0,0,0),(0,0,-3.1)
LIT,LIT2,CHEEK=h('FFD36B'),h('F2B94E'),h('C9714E')
SPIRAL=[".######..","#......#.","#.####..#","#.#...#.#","#.#.#.#.#","#.#.##..#","#..#...#.",".#....#..","..####..."]
def glass():
    im=Image.new('RGBA',(28,15))
    for y in range(15):
        for x in range(28): im.putpixel((x,y),h('18222B') if x in(0,27) or y in(0,14) else h('313F47') if y%4==2 else h('26323A'))
    return im
def snow():
    im,r=glass(),random.Random(17)
    for y in range(1,14):
        x=1
        while x<27:
            w=r.randint(1,5); c=r.choice([None,None,LIT,LIT2,h('8FA0A6'),h('4C5C64')])
            for i in range(x,min(27,x+w)):
                if c: im.putpixel((i,y),c)
            x+=w
    return im
def queasy():
    im=glass()
    for x in range(8,20): im.putpixel((x,12 if x//2%2 else 11),LIT2)
    for x in (*range(1,4),*range(24,27)):
        for y in(10,11): im.putpixel((x,y),CHEEK)
    return im
def spiral():
    im=Image.new('RGBA',(9,9))
    for y,row in enumerate(SPIRAL):
        for x,c in enumerate(row):
            if c=='#': im.putpixel((x,y),LIT)
    return im
# bone: parent, pivot, box corner, size, place on the texture, picture
SCREENS={'screen_snow':('head',(0,68.5,-12),(-14,61,-12),(28,15),(0,200),snow),
 'screen_dizzy':('head',(0,68.5,-12),(-14,61,-11.5),(28,15),(60,200),queasy),
 'spiral_left':('screen_dizzy',(-7,69.5,-12),(-11.5,65,-11.6),(9,9),(120,200),spiral),
 'spiral_right':('screen_dizzy',(7,69.5,-12),(2.5,65,-11.6),(9,9),(140,200),spiral)}
def flicker(*times):
    """The snow comes at the first time, goes at the second, and so on."""
    keys,on=[(0,AWAY)],False
    for t in times: keys+=[(round(t-.05,2),SHOWN if on else AWAY),(t,AWAY if on else SHOWN)]; on=not on
    return {'screen_snow':{'position':sorted(dict(keys).items())}}
def snowing(length): return {'screen_snow':{'position':hold(SHOWN,0,length)}}

# ---- Feet stay on the floor -------------------------------------------------------------------------------------------

def rot(v,r):
    x,y,z=v; a,b,c=map(radians,r)
    y,z=y*cos(a)-z*sin(a),y*sin(a)+z*cos(a); x,z=x*cos(b)+z*sin(b),-x*sin(b)+z*cos(b)
    return x*cos(c)-y*sin(c),x*sin(c)+y*cos(c),z
def foot(r=(0,0,0),up=0,x=0,z=0):
    """Rotation and position of a leg so that the lowest corner of its boot is `up` px off the floor."""
    low=min(rot((bx,y-14,bz),r)[1]+14 for bx in(-7.5,7.5) for y in(0,8) for bz in(-15,7))
    return r,(x,round(up-low,2),z)
def leg(keys):
    """keys: (time, foot(...)[, easing])"""
    return {'rotation':[(t,f[0],*e) for t,f,*e in keys],'position':[(t,f[1],*e) for t,f,*e in keys]}
def to(length,by,**bones):
    """From rest to one pose, then hold it. bones: rotation, or (rotation, position)."""
    out={}
    for n,v in bones.items():
        r,p=v if isinstance(v[0],tuple) else (v,None)
        out[n]={'rotation':[(0,(0,0,0)),(by,r,OUT),(length,r)]}
        if p: out[n]['position']=[(0,(0,0,0)),(by,p,OUT),(length,p)]
    return out
def bells(length,poses,lead=.25,ease=OUT):
    """A pose for each bell at 0, 1.1 and 2.2 s, reached a quarter second after it."""
    keys=[(0,(0,0,0))]
    for i,p in enumerate(poses):
        t=round(1.1*i,2)
        if i: keys.append((t,poses[i-1]))
        keys.append((round(t+lead,2),p,ease))
    return keys+[(length,poses[-1])]
def ding(length):
    keys=[(0,(0,0,0))]
    for i in range(3):
        t=1.1*i
        if i: keys.append((round(t,2),(0,0,0)))
        keys+=[(round(t+d,2),(0,0,a),S) for d,a in((.05,20),(.2,-16),(.35,11),(.5,-6),(.65,0))]
    return {'bell':{'rotation':keys+[(length,(0,0,0))]}}

# ---- The moves --------------------------------------------------------------------------------------------------------

SPIN={'body':((9,0,0),(0,0,0)),'head':(8,0,0),'arm_left':(8,0,-84),'arm_right':(8,0,84),'pointer':(-60,0,0)}
def circle(length,x,z,lag=0,y=0):
    n=10
    return [(round(length*i/n,2),(round(x*cos(2*pi*i/n-lag),2),round(y*sin(2*pi*i/n-lag),2),round(z*sin(2*pi*i/n-lag),2))) for i in range(n+1)]
def spin_moves():
    calm=foot(); left,right=foot((0,0,-5),x=-3),foot((0,0,5),x=3)
    wind=lambda v,q: (v[0],v[1]+q,v[2])
    tel={
     # Winds up a quarter turn, waits, and is back square when the attack starts: from there code turns the whole creature.
     'body':{'rotation':[(0,(0,0,0)),(.5,(-6,80,0),OUT),(.75,(-6,90,0)),(1,(9,0,0),IN)],'position':[(0,(0,0,0)),(.5,(0,-3,0),OUT),(.75,(0,-3,0)),(1,(0,0,0),IN)]},
     'head':{'rotation':[(0,(0,0,0)),(.5,(0,-40,0),OUT),(.75,(0,-45,0)),(1,(8,0,0),IN)]},
     'arm_left':{'rotation':[(0,(0,0,0)),(.45,(0,0,-78),OUT),(.75,(-12,0,-78)),(1,(8,0,-84),IN)]},
     'arm_right':{'rotation':[(0,(0,0,0)),(.45,(0,0,78),OUT),(.75,(-12,0,78)),(1,(8,0,84),IN)]},
     'pointer':{'rotation':[(0,(0,0,0)),(.45,(-60,0,0),OUT),(1,(-60,0,0))]},
     'leg_left':leg([(0,calm),(.4,left,S),(1,left)]),'leg_right':leg([(0,calm),(.4,right,S),(1,right)]),
     **flicker(.2,.3,.45,.5,.6,.75,.8)}
    spin={
     'body':{'rotation':[(0,(9,0,0)),(.25,(9,0,2.5),S),(.75,(9,0,-2.5),S),(1,(9,0,0),S)],'position':[(0,(0,0,0)),(.25,(0,1.5,0),S),(.5,(0,0,0),S),(.75,(0,1.5,0),S),(1,(0,0,0),S)]},
     'head':{'rotation':[(0,(8,0,0)),(.25,(11,0,-3),S),(.75,(11,0,3),S),(1,(8,0,0),S)]},
     'bell':{'rotation':hold((22,0,0),0,1)},
     'arm_left':{'rotation':[(0,(8,0,-84)),(.25,(8,0,-92),S),(.75,(8,0,-78),S),(1,(8,0,-84),S)]},
     'arm_right':{'rotation':[(0,(8,0,84)),(.25,(8,0,78),S),(.75,(8,0,92),S),(1,(8,0,84),S)]},
     'pointer':{'rotation':hold((-60,0,0),0,1)},
     'leg_left':leg([(0,left),(1,left)]),'leg_right':leg([(0,right),(1,right)]),
     'keeper':{'position':hold((0,0,-2),0,1)},'keeper_arm_left':{'rotation':hold((0,0,-120),0,1)},'keeper_arm_right':{'rotation':hold((0,0,120),0,1)},
     **snowing(1)}
    dizzy={
     'body':{'rotation':circle(1,8,8),'position':[(t,(0,-2,0)) for t in(0,1)]},'head':{'rotation':circle(1,14,14,pi/3)},'bell':{'rotation':circle(1,16,16,pi/2)},
     'arm_left':{'rotation':circle(1,14,0,pi/2)},'arm_right':{'rotation':circle(1,14,0,pi/2+.4)},
     'leg_left':leg([(0,left),(1,left)]),'leg_right':leg([(0,right),(1,right)]),
     'keeper':{'rotation':circle(1,0,14,pi/2)},
     'screen_dizzy':{'position':hold((0,0,-3.6),0,1)},
     'spiral_left':{'rotation':[(i/4,(0,0,90*i)) for i in range(5)]},'spiral_right':{'rotation':[(i/4,(0,0,-90*i)) for i in range(5)]}}
    return {'telegraph_spin':(1,'hold',tel),'attack_spin':(1,'loop',spin),'dizzy':(1,'loop',dizzy)}
def key_moves():
    up={'body':((9,0,0),(0,1,0)),'head':(24,0,0),'arm_left':(172,0,18),'arm_right':(172,0,-18),'pointer':(-128,0,0)}
    tel={**to(.7,.4,**up),'keeper_arm_left':{'rotation':[(0,(0,0,0)),(.4,(0,0,-150),OUT),(.7,(0,0,-150))]},'keeper_arm_right':{'rotation':[(0,(0,0,0)),(.4,(0,0,150),OUT),(.7,(0,0,150))]}}
    def down(a,b,c=(0,0,0)): return [(0,a),(.1,b,IN),(.25,b),(.6,c,S)]
    hit={'body':{'rotation':down((9,0,0),(-22,0,0)),'position':down((0,1,0),(0,-3,2))},'head':{'rotation':down((24,0,0),(-4,0,0))},'arm_left':{'rotation':down((172,0,18),(48,0,8))},
     'arm_right':{'rotation':down((172,0,-18),(48,0,-8))},'pointer':{'rotation':down((-128,0,0),(-60,0,0))},'bell':{'rotation':[(0,(0,0,0)),(.15,(-24,0,0)),(.3,(16,0,0),S),(.45,(-8,0,0),S),(.6,(0,0,0),S)]},
     'keeper_arm_left':{'rotation':down((0,0,-150),(0,0,-60))},'keeper_arm_right':{'rotation':down((0,0,150),(0,0,60))}}
    return {'telegraph_keys':(.7,'hold',tel),'attack_keys':(.6,'once',hit)}
def order_moves():
    L=3.3; calm=foot()
    def steps(feet,lead=.25): return leg([(0,calm)]+[k for i,f in enumerate(feet) for k in(([(round(1.1*i,2),feet[i-1])] if i else [])+[(round(1.1*i+lead,2),f,OUT)])]+[(L,feet[-1])])
    # JUMP: one foot higher at every bell.
    jump={'leg_right':steps([foot((22,-8,0),6,1,-1),foot((42,-12,0),13,2,-2),foot((62,-16,0),21,3,-3)]),
     'body':{'rotation':bells(L,[(3,0,5),(5,0,9),(8,0,14)]),'position':bells(L,[(-2,0,0),(-4,0,0),(-7,1,0)])},'head':{'rotation':bells(L,[(-6,-6,-4),(-10,-10,-7),(-14,-12,-11)])},
     'arm_left':{'rotation':bells(L,[(0,0,-40),(0,0,-65),(0,0,-95)])},'arm_right':{'rotation':bells(L,[(0,0,35),(0,0,60),(0,0,90)])},'pointer':{'rotation':bells(L,[(-30,0,0),(-50,0,0),(-60,0,0)])},**ding(L)}
    # STAND STILL: bent far forward, a hand over its eyes, the head going from side to side.
    look=[(0,(0,0,0)),(.4,(16,0,0),OUT),(.9,(16,24,0),S),(1.7,(16,-24,0),S),(2.5,(16,24,0),S),(3.1,(16,-14,0),S),(L,(16,-14,0))]
    still={**to(L,.4,body=((-26,0,0),(0,-2,5)),arm_left=((140,0,-32),(4,13,-3)),arm_right=(-48,0,-14)),'head':{'rotation':look},**ding(L)}
    # GET BEHIND ME: the pointer goes back at the shoulder, further at every bell, and everything else aims forward.
    behind={'body':{'rotation':bells(L,[(-4,-16,0),(-7,-26,0),(-10,-36,0)]),'position':bells(L,[(0,0,1),(0,-1,3),(0,-2,5)])},'head':{'rotation':bells(L,[(2,16,0),(3,26,0),(4,36,0)])},
     'arm_right':{'rotation':bells(L,[(-60,42,10),(-78,58,12),(-98,72,14)])},'pointer':{'rotation':bells(L,[(7.9,-9.5,-27.6),(30.4,-1.9,-33.8),(52.1,8.4,-36.5)])},'arm_left':{'rotation':bells(L,[(58,0,4),(74,0,6),(92,0,8)])},
     'leg_left':steps([foot(z=-4),foot(z=-7),foot(z=-10)]),'leg_right':steps([foot(z=3),foot(z=6),foot(z=9)]),**ding(L)}
    # STAY IN FRONT: it looks over its shoulder and scrapes a foot backward, once for every bell.
    a,b,c=foot((10,0,0),3,z=-8),foot((0,0,0),0,z=-8),foot((-22,0,0),0,z=13)
    scrape=[(0,calm)]
    for i in range(3):
        t=1.1*i
        scrape+=[(round(t+.2,2),a,S),(round(t+.3,2),b),(round(t+.6,2),c,'easeOutQuad'),(round(t+.95,2),c)]
    front={'leg_left':leg(scrape+[(L,c)]),
     'body':{'rotation':[(0,(0,0,0)),(.35,(10,-34,0),OUT),(L,(10,-34,0))],'position':[(0,(0,0,0)),(.35,(0,0,-2),OUT),(L,(0,0,-2))]},'head':{'rotation':[(0,(0,0,0)),(.35,(-6,-82,0),OUT),(1.1,(-6,-82,0)),(1.35,(-6,-92,0),S),(2.2,(-6,-92,0)),(2.45,(-6,-100,0),S),(L,(-6,-100,0))]},
     'arm_left':{'rotation':[(0,(0,0,0)),(.35,(20,0,-30),OUT),(L,(20,0,-30))]},'arm_right':{'rotation':[(0,(0,0,0)),(.35,(-55,0,30),OUT),(L,(-55,0,30))]},**ding(L)}
    # The jolt that ends every order: up on its toes and a clap. The four poses before it differ, so it starts from standing.
    clap={'body':{'rotation':[(0,(0,0,0)),(.05,(4,0,0)),(.25,(4,0,0)),(.6,(0,0,0),S)],'position':[(0,(0,0,0)),(.05,(0,4,0)),(.15,(0,-1,0),IN),(.25,(0,0,0),S),(.6,(0,0,0))]},
     'head':{'rotation':[(0,(0,0,0)),(.05,(8,0,0)),(.15,(-4,0,0)),(.6,(0,0,0),S)]},'arm_left':{'rotation':[(0,(0,0,0)),(.05,(84,0,-10)),(.1,(84,-38,0)),(.25,(84,-34,0)),(.6,(0,0,0),S)]},
     'arm_right':{'rotation':[(0,(0,0,0)),(.05,(84,0,10)),(.1,(84,38,0)),(.25,(84,34,0)),(.6,(0,0,0),S)]},'bell':{'rotation':[(0,(0,0,0)),(.1,(0,0,22)),(.25,(0,0,-16),S),(.4,(0,0,8),S),(.6,(0,0,0),S)]}}
    return {'telegraph_order_jump':(L,'hold',jump),'telegraph_order_still':(L,'hold',still),'telegraph_order_behind':(L,'hold',behind),'telegraph_order_front':(L,'hold',front),'attack_order':(.6,'once',clap)}

# ---- Into the file ----------------------------------------------------------------------------------------------------

def main():
    b=json.loads(FILE.read_text()); moves={**spin_moves(),**key_moves(),**order_moves()}
    mine={uid('bone',n) for n in SCREENS}|{uid('cube',n) for n in SCREENS}
    b['groups']=[g for g in b['groups'] if g['uuid'] not in mine]; b['elements']=[e for e in b['elements'] if e['uuid'] not in mine]
    b['animations']=[a for a in b['animations'] if a['name'] not in moves]
    ids={g['name']:g['uuid'] for g in b['groups']}; node={}
    def walk(n):
        if isinstance(n,dict):
            n['children']=[c for c in n['children'] if not(isinstance(c,dict) and c['uuid'] in mine)]
            node[n['uuid']]=n
            for c in n['children']: walk(c)
    for n in b['outliner']: walk(n)
    pictures=[Image.open(io.BytesIO(base64.b64decode(t['source'].split(',')[1]))).convert('RGBA') for t in b['textures']]
    for n,(parent,pivot,at,(w,k),(u,v),draw) in SCREENS.items():
        ids[n]=uid('bone',n); im=draw(); lit=Image.new('RGBA',im.size)
        for x in range(w):
            for y in range(k):
                if im.getpixel((x,y)) in(LIT,LIT2,CHEEK): lit.putpixel((x,y),im.getpixel((x,y)))
        pictures[0].paste(im,(u,v)); pictures[1].paste(lit,(u,v))
        b['groups'].append({'name':n,'uuid':ids[n],'export':True,'locked':False,'scope':0,'visibility':True,'origin':list(pivot),'rotation':[0,0,0],'color':0,'children':[],'reset':False,
            'shade':True,'mirror_uv':False,'autouv':0,'isOpen':False})
        faces={'north':[u,v,u+w,v+k],'south':[u+w,v,u+2*w,v+k],'east':[u,v,u,v+k],'west':[u+w,v,u+w,v+k],'up':[u+w,v,u,v],'down':[u+2*w,v,u+w,v]}
        b['elements'].append({'name':n,'box_uv':True,'render_order':'default','locked':False,'export':True,'scope':0,'allow_mirror_modeling':True,'from':list(at),'to':[at[0]+w,at[1]+k,at[2]],
            'autouv':0,'color':0,'origin':list(pivot),'uv_offset':[u,v],'faces':{f:{'uv':q,'texture':0} for f,q in faces.items()},'type':'cube','uuid':uid('cube',n)})
        node[ids[n]]={'uuid':ids[n],'isOpen':False,'children':[uid('cube',n)]}; node[ids[parent]]['children'].append(node[ids[n]])
    for an,(length,loop,tracks) in moves.items():
        animators={}
        for bone,channels in tracks.items():
            keys=[]
            for ch,ks in channels.items():
                for t,v,*e in ks:
                    key={'channel':ch,'data_points':[dict(zip('xyz',(f'{q:g}' for q in v)))],'uuid':uid('key',an,bone,ch,t),'time':t,'color':-1,'interpolation':'linear'}
                    if e: key['easing']=e[0]
                    keys.append(key)
            animators[ids[bone]]={'name':bone,'type':'bone','rotation_global':False,'quaternion_interpolation':False,'keyframes':keys}
        b['animations'].append({'uuid':uid('anim',an),'name':an,'loop':loop,'override':False,'length':length,'snapping':20,'selected':False,'saved':True,'path':'','scope':0,
            'anim_time_update':'','blend_weight':'','start_delay':'','loop_delay':'','animators':animators})
    for t,im,file in zip(b['textures'],pictures,('tutorial.png','tutorial_glowmask.png')):
        t['source']='data:image/png;base64,'+base64.b64encode(png(im)).decode(); im.save(TEX/file)
    FILE.write_text(json.dumps(b),newline='\n')
if __name__=='__main__': main()
