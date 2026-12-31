"""The ranch's models through Blockbench: opens each .bbmodel in a tab of its own, checks it, draws it from several sides and in the middle of its
animations, exports geometry and animations over what the script wrote, and closes its tab. It touches no other tab.

    python art/scripts/ranch_blockbench.py ranch_engine [...]     needs Blockbench open with the GeckoLib and MCP plugins, and Pillow

Pictures go to build/room-review/ranch-models/<name>_blockbench.png.
"""
import base64, io, json, math, sys
from PIL import Image, ImageDraw
from harbour_star import ASSETS, ROOT, call, rpc

SIZE=360
def js(code):
    out=call('risky_eval',{'code':code})
    try: return json.loads(out)
    except ValueError: return out
def camera(yaw,pitch,mid,dist):
    y,p=math.radians(yaw),math.radians(pitch); return [mid[0]-math.sin(y)*math.cos(p)*dist,mid[1]+math.sin(p)*dist,mid[2]-math.cos(y)*math.cos(p)*dist]
def picture(at,mid):
    data=js(f"(()=>{{const P=Preview.selected; P.setProjectionMode(false); P.camera.position.set({','.join(map(str,at))}); P.controls.target.set({','.join(map(str,mid))}); P.camera.fov=30; P.camera.updateProjectionMatrix(); P.controls.update(); P.render(); "
        f"const s=P.canvas, c=document.createElement('canvas'), k=Math.min(s.width,s.height); c.width=c.height={SIZE}; c.getContext('2d').drawImage(s,(s.width-k)/2,(s.height-k)/2,k,k,0,0,{SIZE},{SIZE}); return c.toDataURL('image/png')}})()")
    return Image.open(io.BytesIO(base64.b64decode(data.split(',')[1]))).convert('RGBA')
def differ(a,b,at=''):
    if isinstance(a,dict) and isinstance(b,dict): return [d for k in {**a,**b} for d in(differ(a[k],b[k],f'{at}/{k}') if k in a and k in b else [f'{at}/{k} only in the '+('script' if k in a else 'export')])]
    if isinstance(a,list) and isinstance(b,list) and len(a)==len(b): return [d for i,(x,y) in enumerate(zip(a,b)) for d in differ(x,y,f'{at}[{i}]')]
    if isinstance(a,(int,float)) and isinstance(b,(int,float)) and abs(a-b)<.002: return []
    return [] if a==b else [f'{at}: {a} / {b}']
def at_time(name,t): js(f"(()=>{{Animation.all.find(a=>a.name==='{name}').select(); Timeline.setTime({t}); Animator.preview(); return 1}})()")

def one(name):
    source=json.loads((ROOT/f'art/models/{name}.bbmodel').read_text())
    before=js("Project ? Project.uuid : ''")
    js(f"(()=>{{Codecs.project.load({json.dumps(source).replace('/',chr(92)+'/')},{{path:'{name}.bbmodel',name:'{name}.bbmodel',no_file:true}}); return Project.name}})()")
    mine=js('Project.uuid'); assert mine and mine!=before
    try:
        print(name,'|',' '.join(call('geckolib_validate_model').split())[:900])
        P=[v for e in source['elements'] for v in(e['from'],e['to'])]; lo=[min(p[i] for p in P) for i in range(3)]; hi=[max(p[i] for p in P) for i in range(3)]; mid=[(a+b)/2 for a,b in zip(lo,hi)]
        dist=2.1*max(8,math.dist(lo,hi)); shots=[]; moves=source['animations']
        call('set_mode',{'mode_id':'animate'})
        at_time(moves[0]['name'],0)
        for n,y,p in(('front left',30,18),('front',0,5),('left',90,5),('behind',205,30),('right',-60,20),('above',20,65),('below',30,-40)): shots.append((n,picture(camera(y,p,mid,dist),mid)))
        looks=json.loads((ROOT/f'build/room-review/ranch-models/{name}.json').read_text())
        def hide(names): js(f"(()=>{{const gone={json.dumps(list(names))}; Outliner.elements.forEach(e=>{{let p=e.parent, v=true; while(p && p!=='root'){{if(gone.includes(p.name)) v=false; p=p.parent}} e.visibility=v}}); Canvas.updateVisibility(); return 1}})()")
        for n,gone in reversed(looks.items()): hide(gone); shots.append((n,picture(camera(30,30,mid,dist*.8),mid)))
        for a in moves:
            for k in(.25,.5): at_time(a['name'],a['length']*k); shots.append((f"{a['name']} {a['length']*k:.2f}",picture(camera(30,18,mid,dist),mid)))
        W=4; sheet=Image.new('RGB',(W*SIZE,(len(shots)+W-1)//W*SIZE),(70,78,84)); d=ImageDraw.Draw(sheet)
        for i,(n,im) in enumerate(shots): at=(i%W*SIZE,i//W*SIZE); sheet.paste(im,at,im); d.text((at[0]+5,at[1]+4),n,fill=(255,255,255))
        folder=ROOT/'build/room-review/ranch-models'; folder.mkdir(parents=True,exist_ok=True); sheet.save(folder/f'{name}_blockbench.png')
        call('set_mode',{'mode_id':'edit'})
        for tool,path in(('geckolib_export_model',ASSETS/f'geo/entity/{name}.geo.json'),('geckolib_export_animations',ASSETS/f'animations/entity/{name}.animation.json')):
            was=json.loads(path.read_text()); call(tool,{'path':str(path).replace('\\','/'),'overwrite':True,'max_content_length':0}); bad=differ(was,json.loads(path.read_text()))
            print('  ',path.name,'as the script had it' if not bad else f'{len(bad)} places differ from the script: {bad[:4]}')
    finally:
        js(f"(()=>{{const p=ModelProject.all.find(p=>p.uuid==='{mine}'); if(p){{p.select(); p.saved=true; p.close(true)}} const t=ModelProject.all.find(p=>p.uuid==='{before}'); if(t) t.select(); return 1}})()")

if __name__=='__main__':
    rpc('initialize',{'protocolVersion':'2025-03-26','capabilities':{},'clientInfo':{'name':'ranch-models','version':'1'}}); rpc('notifications/initialized',notify=True)
    for n in sys.argv[1:]: one(n)
