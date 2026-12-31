"""The Tutorial's three lamps, what you hit: fat round bulbs in brass cages, each on a short stalk (docs/BOSSES.md 16).

    python3 art/scripts/tutorial_lamps.py      needs Pillow

Changes art/models/tutorial.bbmodel and the two tutorial textures in place: what is in the bones lamp_1 to lamp_3 and nothing else.
Running it again replaces what it put there. Then validate, and export the geometry from Blockbench.
The first box of each bone is the bulb's middle: the game draws its glow and its beam round it.
"""
import base64, io, json, uuid
from PIL import Image
from crew_models import ROOT, TEX, Cube, face_img, h, places, png, MAT

FILE=ROOT/'art/models/tutorial.bbmodel'
uid=lambda *k: str(uuid.uuid5(uuid.NAMESPACE_URL,'killclaude/tutorial/lamps/'+'/'.join(map(str,k))))
# Where each lamp's bulb is, in the middle (Blockbench space: -x is its own left), and the foot of its stalk on the gray socket.
AT={'lamp_1':((-22,95,-14),85),'lamp_2':((22,95,-14),85),'lamp_3':((0,91,20),81)}
HOT,WARM,ORANGE=h('FFF6DC'),h('FFD58A'),h('FF9F33')
MAT['bulb']=(WARM,WARM,WARM,WARM,WARM)
def bulb(im):
    """Orange at the rim, white-hot in the middle."""
    W,H=im.size
    for x in range(W):
        for y in range(H):
            edge=min(x,y,W-1-x,H-1-y); im.putpixel((x,y),ORANGE if edge==0 else WARM if edge<3 else HOT)
BULB={f:bulb for f in ('up','down','east','north','west','south')}

def boxes(at,foot):
    x,y,z=at
    C=lambda dx,dy,dz,w,k,d,mat,paint=None: Cube((x+dx,y+dy,z+dz),(w,k,d),mat,paint)
    # The bulb: three slabs through one another, so that it is round from everywhere. The first is its middle.
    out=[C(-5,-5,-5,10,10,10,'bulb',BULB),C(-6,-4,-4,12,8,8,'bulb',BULB),C(-4,-6,-4,8,12,8,'bulb',BULB),C(-4,-4,-6,8,8,12,'bulb',BULB)]
    # The cage: a collar, four bars round it, and a cap with a knob.
    out+=[C(-4,-8,-4,8,2,8,'brass'),C(-3,6,-3,6,2,6,'brass'),C(-1,8,-1,2,2,2,'brass')]
    for s in(-1,1):
        out+=[C(7*s-.5,-6,-.5,1,12,1,'brass'),C(-.5,-6,7*s-.5,1,12,1,'brass')]
        for t in(6,-7):
            out+=[C(-7.5 if s<0 else 3.5,t,-.5,4,1,1,'brass'),C(-.5,t,-7.5 if s<0 else 3.5,1,1,4,'brass')]
    out.append(Cube((x-2,foot,z-2),(4,y-8-foot,4),'slate'))
    return out

def free_spot(used,w,k):
    H,W=len(used),len(used[0])
    for y in range(H-k+1):
        x=0
        while x<=W-w:
            hit=next((i for j in range(k) for i in range(w-1,-1,-1) if used[y+j][x+i]),None)
            if hit is None: return x,y
            x+=hit+1
    raise SystemExit('no room left on the texture')

def main():
    b=json.loads(FILE.read_text())
    bones={g['name']:g for g in b['groups']}
    nodes={}
    def walk(n):
        if isinstance(n,dict):
            nodes[n['uuid']]=n
            for c in n['children']: walk(c)
    for n in b['outliner']: walk(n)
    old={c for name in AT for c in nodes[bones[name]['uuid']]['children']}
    b['elements']=[e for e in b['elements'] if e['uuid'] not in old]
    pictures=[Image.open(io.BytesIO(base64.b64decode(t['source'].split(',')[1]))).convert('RGBA') for t in b['textures']]
    W,H=pictures[0].size
    used=[[False]*W for _ in range(H)]
    for e in b['elements']:
        for f in e['faces'].values():
            x0,y0,x1,y1=f['uv']
            for y in range(int(min(y0,y1)),int(max(y0,y1))):
                for x in range(int(min(x0,x1)),int(max(x0,x1))): used[y][x]=True
    placed={}
    for name,(at,foot) in AT.items():
        els=[]
        for i,c in enumerate(boxes(at,foot)):
            # The three lamps share their places on the texture.
            if i not in placed:
                w,k,d=c.sz; x,y=free_spot(used,2*(w+d)+1,k+d+1); placed[i]=(x,y)
                for j in range(k+d+1):
                    for q in range(2*(w+d)+1): used[y+j][x+q]=True
            c.uv=placed[i]
            faces={}
            for f,(x,y,w,k) in places(c).items():
                im=face_img(c,f)
                pictures[0].paste(im,(x,y))
                pictures[1].paste(im if c.mat=='bulb' else Image.new('RGBA',im.size),(x,y))
                faces[f]={'uv':[x+w,y+k,x,y] if f=='up' else [x+w,y,x,y+k] if f=='down' else [x,y,x+w,y+k],'texture':0}
            els.append({'name':f'{name}_{i+1}','box_uv':True,'render_order':'default','locked':False,'export':True,'scope':0,'allow_mirror_modeling':True,
                'from':list(c.o),'to':[p+q for p,q in zip(c.o,c.sz)],'autouv':0,'color':0,'origin':[0,0,0],'uv_offset':list(c.uv),'faces':faces,'type':'cube','uuid':uid(name,i)})
        b['elements']+=els
        nodes[bones[name]['uuid']]['children']=[e['uuid'] for e in els]
    for t,im,file in zip(b['textures'],pictures,('tutorial.png','tutorial_glowmask.png')):
        t['source']='data:image/png;base64,'+base64.b64encode(png(im)).decode(); im.save(TEX/file)
    FILE.write_text(json.dumps(b),newline='\n')
    print('lamps written')
if __name__=='__main__': main()
