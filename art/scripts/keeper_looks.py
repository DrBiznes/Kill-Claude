"""Six Keepers that can be told apart (docs/HUB.md 4d): today's Keeper with one thing from home, for each world.

    python3 art/scripts/keeper_looks.py      needs Pillow

Reads the Keeper as it is (art/models/keeper.bbmodel, its texture) and adds one bone, `worn`, as a child of `body`. Nothing of the
Keeper itself is touched, so keeper.animation.json drives all six. Writes art/models/keeper_<world>.bbmodel, geo/entity/keeper_<world>.geo.json
and textures/entity/keeper_<world>.png. Nothing on them glows: no glow mask, like the Keeper's own.

Here own left is -x and the front -z, as in Blockbench. The new boxes use the free lower part of the Keeper's 64 x 64 texture, from row 24.
"""
import base64, io, json, uuid
from pathlib import Path
from PIL import Image
ROOT=Path(__file__).resolve().parents[2]; ASSETS=ROOT/'src/main/resources/assets/killclaude'
h=lambda s:tuple(int(s[i:i+2],16) for i in(0,2,4))+(255,)
def shade(c,k): return tuple(max(0,min(255,round(v*k))) for v in c[:3])+(255,)
uid=lambda *a:str(uuid.uuid5(uuid.NAMESPACE_DNS,'killclaude.keeper_looks.'+'.'.join(map(str,a))))
LIGHT={'north':1,'east':.9,'west':.9,'south':.84,'up':1.07,'down':.72}
class Box:
    """at, size (whole numbers), colour. rows: {row from the top: colour} on the four sides. cols: every other column in that colour. top: the upper face."""
    def __init__(s,at,size,colour,rows=None,cols=None,top=None,weave=None): s.at,s.size,s.c,s.rows,s.cols,s.top,s.weave=at,size,h(colour),rows or {},cols,top,weave
    def faces(s):
        w,k,d=s.size; u,v=s.uv
        return {'east':(u,v+d,d,k),'north':(u+d,v+d,w,k),'west':(u+d+w,v+d,d,k),'south':(u+2*d+w,v+d,w,k),'up':(u+d,v,w,d),'down':(u+d+w,v,w,d)}
    def paint(s,im):
        for f,(x,y,w,k) in s.faces().items():
            for i in range(w):
                for j in range(k):
                    c=s.c
                    if f in('up','down'):
                        if f=='up' and s.top: c=h(s.top)
                        if f=='up' and s.weave and (i+j)%2: c=h(s.weave)
                    else:
                        if s.cols and i%2: c=h(s.cols)
                        if j in s.rows: c=h(s.rows[j])
                        if -1 in s.rows and j==k-1: c=h(s.rows[-1])
                    im.putpixel((x+i,y+j),shade(c,LIGHT[f]))
class Part:
    """A bone under `worn`: its name, where it turns, how it is turned, its boxes."""
    def __init__(s,name,boxes,pivot=(0,12,0),rot=(0,0,0),parent='worn'): s.name,s.boxes,s.pivot,s.rot,s.parent=name,boxes,pivot,rot,parent

STRAW,STRAW_L,STRAW_D='E6C579','F5DDA0','B8923F'; PINK,PINK_L,LEAF='E86A9A','F79CBC','5B9A4A'
YEL,YEL_L,YEL_D,RED='F2C230','FFE06A','C4901C','D8453A'
WOOL,WOOL_D,WOOL_L,CREAM='C8342C','A32822','E0554A','F3EAD3'
BRASS,BRASS_L,BRASS_D,GLASS,GLASS_L,RUBBER,ORANGE='D9A441','F3CE74','9A6F22','6FD3E0','C9F3F7','2B2F38','FF7A2A'
BLUE,BLUE_D,WHITE='3F6FB5','2F568F','FFFFFF'
FELT,FELT_L,FELT_D,BAND='8A5A3A','A9744E','5E3A24','3A2418'
LOOKS={
 # A straw sun hat with a pink tulip in the band.
 'terraces':[Part('worn',[Box((-7,12,-6.5),(14,1,13),STRAW,weave=STRAW_L),Box((-4.5,13,-3.5),(9,3,7),STRAW,{2:PINK},top=STRAW_L),
        Box((2.6,13.4,-4.5),(1,5,1),LEAF),Box((1.6,18.4,-5),(3,3,2),PINK,{0:PINK_L}),Box((1.6,21.4,-5),(1,1,2),PINK_L),Box((3.6,21.4,-5),(1,1,2),PINK_L)],parent='body')],
 # A yellow toy bucket upside down, its handle under the chin.
 'sandbox':[Part('worn',[Box((-5,12,-4.5),(10,1,9),YEL_L),Box((-4.5,13,-4),(9,5,8),YEL,{1:YEL_D},top=YEL_D),Box((-3.5,18,-3),(7,1,6),YEL_L,top=YEL),
        Box((-4.6,8,-4.3),(1,4,1),RED),Box((3.4,8,-4.3),(1,4,1),RED),Box((-4.6,7,-4.4),(9,1,1),RED)],parent='body')],
 # A thick red knitted scarf, one long end hanging. Under its eyes: it has no neck.
 'cold_storage':[Part('worn',[Box((-5.5,7.1,-4.5),(11,2,9),WOOL,cols=WOOL_D,top=WOOL_L),Box((-6,6.4,-5.4),(3,3,2),WOOL_L,cols=WOOL)],parent='body'),
        Part('worn_end',[Box((-5.5,.8,-5.5),(2,6,1),WOOL,{3:CREAM,-1:CREAM},cols=WOOL_D)],pivot=(-4.5,6.8,-5),rot=(0,0,-5))],
 # A brass diving mask pushed up on the forehead, with a snorkel.
 'cache':[Part('worn',[Box((-4.5,12.1,-3.5),(9,1,7),RUBBER),Box((-4,11.2,-4.9),(8,3,2),BRASS,{0:BRASS_L,2:BRASS_D},top=BRASS_L),Box((-3,11.7,-5.2),(6,2,1),GLASS,{0:GLASS_L}),
        Box((4.7,9.6,-2.5),(1,9,1),RUBBER),Box((4.7,9.6,-4.5),(1,1,2),RUBBER),Box((4.2,18.6,-3),(2,2,2),ORANGE)],parent='body')],
 # A long striped nightcap, with a bobble that hangs to one side.
 'fine_print':[Part('worn',[Box((-4.5,12,-3.5),(9,2,7),CREAM),Box((-3.5,14,-3),(7,3,6),BLUE,{1:CREAM},top=BLUE_D),Box((-2.5,17,-2),(5,3,4),BLUE,{0:CREAM,2:CREAM},top=CREAM),
        Box((-5.5,17.5,-1.5),(3,2,3),BLUE,cols=CREAM,top=BLUE)],parent='body'),
        Part('worn_tail',[Box((-8.5,13.5,-1.5),(3,6,3),BLUE,{1:CREAM,3:CREAM,5:CREAM},top=BLUE),Box((-9,10.5,-2),(4,3,4),WHITE,{2:'D9DCE4'})],pivot=(-7,19.5,0),rot=(0,0,6))],
 # A cowboy hat a size too big, tipped back.
 'frontier':[Part('worn',[Box((-8,12.2,-7),(16,1,14),FELT,top=FELT_L),Box((-8.6,13,-4),(1,1,8),FELT_L),Box((7.6,13,-4),(1,1,8),FELT_L),
        Box((-5,13.2,-4),(10,5,8),FELT,{4:BAND},top=FELT_D),Box((-5,18.2,-2.5),(4,1,5),FELT,top=FELT_L),Box((1,18.2,-2.5),(4,1,5),FELT,top=FELT_L),Box((-1,13.3,-4.3),(2,1,1),BRASS)],pivot=(0,12,3),rot=(13,0,0),parent='body')],
}
def place(boxes,size=(64,64),top=24):
    """Rows of boxes, tallest first."""
    x,y,row=0,top,0
    for b in sorted(boxes,key=lambda b:-(b.size[1]+b.size[2])):
        w,k=2*(b.size[0]+b.size[2]),b.size[1]+b.size[2]
        if x+w>size[0]: x,y,row=0,y+row,0
        assert y+k<=size[1],('the texture is full',b.at,b.size)
        b.uv=(x,y); x+=w; row=max(row,k)
def element(world,i,b):
    (x,y,z),(w,k,d)=b.at,b.size; u,v=b.uv
    f={'north':[u+d,v+d,u+d+w,v+d+k],'east':[u,v+d,u+d,v+d+k],'south':[u+2*d+w,v+d,u+2*d+2*w,v+d+k],'west':[u+d+w,v+d,u+2*d+w,v+d+k],'up':[u+d+w,v+d,u+d,v],'down':[u+d+2*w,v,u+d+w,v+d]}
    return {'name':f'worn_{i}','box_uv':True,'render_order':'default','locked':False,'export':True,'scope':0,'allow_mirror_modeling':True,'from':[x,y,z],'to':[x+w,y+k,z+d],'autouv':0,'color':0,'origin':[0,0,0],
            'uv_offset':[u,v],'faces':{n:{'uv':q,'texture':0} for n,q in f.items()},'type':'cube','uuid':uid(world,'box',i)}
def png(im): b=io.BytesIO(); im.save(b,'PNG'); return 'data:image/png;base64,'+base64.b64encode(b.getvalue()).decode()
def main():
    base=json.loads((ROOT/'art/models/keeper.bbmodel').read_text()); skin=Image.open(ASSETS/'textures/entity/keeper.png').convert('RGBA')
    geo0=json.loads((ASSETS/'geo/entity/keeper.geo.json').read_text())
    for world,parts in LOOKS.items():
        name=f'keeper_{world}'; boxes=[b for p in parts for b in p.boxes]; place(boxes); im=skin.copy()
        for b in boxes: b.paint(im)
        im.save(ASSETS/f'textures/entity/{name}.png')
        m=json.loads(json.dumps(base)); m['name']=m['model_identifier']=name; m['textures'][0].update(name=f'{name}.png',source=png(im),uuid=uid(world,'texture')); del m['textures'][1:]
        g=json.loads(json.dumps(geo0)); G=g['minecraft:geometry'][0]; G['description']['identifier']=f'geometry.{name}'; G['description']['visible_bounds_height']=3
        def find(nodes,u):
            for n in nodes:
                if isinstance(n,dict):
                    if n['uuid']==u: return n
                    r=find(n['children'],u)
                    if r: return r
        node={'body':find(m['outliner'],next(q['uuid'] for q in m['groups'] if q['name']=='body'))}; i=0
        for p in parts:
            u=uid(world,'bone',p.name); grp=dict(next(q for q in m['groups'] if q['name']=='body')); grp.update(name=p.name,uuid=u,origin=list(p.pivot),rotation=list(p.rot),children=[]); m['groups'].append(grp)
            node[p.name]={'uuid':u,'isOpen':True,'children':[]}; node[p.parent]['children'].append(node[p.name]); bone={'name':p.name,'parent':p.parent,'pivot':[-p.pivot[0],p.pivot[1],p.pivot[2]]}
            if any(p.rot): bone['rotation']=[-p.rot[0],-p.rot[1],p.rot[2]]
            bone['cubes']=[]
            for b in p.boxes:
                i+=1; e=element(world,i,b); m['elements'].append(e); node[p.name]['children'].append(e['uuid'])
                bone['cubes'].append({'origin':[round(-(b.at[0]+b.size[0]),2),b.at[1],b.at[2]],'size':list(b.size),'uv':list(b.uv)})
            G['bones'].append(bone)
        (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(m),newline='\n')
        (ASSETS/f'geo/entity/{name}.geo.json').write_text(json.dumps(g,indent='\t')+'\n',newline='\n'); print(name,len(boxes),'boxes, texture rows used to',max(b.uv[1]+b.size[1]+b.size[2] for b in boxes))
if __name__=='__main__': main()
