"""The Tutorial's giant keys and its two marks (docs/BOSSES.md 17).

    python3 art/scripts/tutorial_props.py      needs Pillow

Writes art/models/<name>.bbmodel and the textures with their glowmasks. Open the .bbmodel files in Blockbench,
run geckolib_validate_model and export geometry and animations from there; edit this script, not its output.
Same space and signs as crew_models.py, whose boxes, bones and file writer it uses.
"""
import json
from PIL import Image
from crew_models import ROOT, TEX, ON, S1, IV, OAT, OAT2, MAT, Bone, Cube, bbmodel, face_img, grid, h, hold, layout, places

WORN=h('C2B6A2')
AMBER,AMBL,AMBD=h('F2B632'),h('FFE48A'),h('C9851F')
MAT['skirt']=(h('5A554D'),h('77716A'),h('413D37'),h('6A645B'),h('35312C'))
MAT['cap']=(OAT,IV,OAT2,IV,OAT2)
MAT['dish']=(OAT,OAT,OAT,h('EFE8DC'),OAT2)
MAT['amber']=(AMBER,AMBL,AMBD,AMBL,AMBD)

# ---- The key --------------------------------------------------------------------------------------------------------

LETTERS={
'w':["###.......###","###.......###","###.......###","###...#...###","###..###..###","###..###..###","###..###..###","###.##.##.###","###.##.##.###","######.######",
     ".#####.#####.","..###...###..","..###...###.."],
'a':["....#####....","...#######...","..####.####..","..###...###..",".####...####.",".###.....###.",".###.....###.","#############","#############","###.......###",
     "###.......###","###.......###","###.......###"],
's':["..#########..",".###########.","####.....####","###.......###","####.........",".########....","..#########..","....########.",".........####","###.......###",
     "####.....####",".###########.","..#########.."],
'd':["#########....","###########..","###....#####.","###......###.","###.......###","###.......###","###.......###","###.......###","###.......###","###......###.",
     "###....#####.","###########..","#########...."]}
SMALL={'w':["##...##","##...##","##.#.##","##.#.##","#######","###.###","##...##"],'a':[".#####.","##...##","##...##","#######","##...##","##...##","##...##"],
's':[".######","##.....","##.....",".#####.",".....##",".....##","######."],'d':["#####..","##..##.","##...##","##...##","##...##","##..##.","#####.."]}
WORD=["###.###.###.###.###","#...#.#.#.#.#...#..","###.###.###.#...##.","..#.#...#.#.#...#..","###.#...#.#.###.###"]
BRACKET=["##.................##"]*4+["#####################"]*2

def key(letter):
    space=letter=='space'
    ink={'#':S1}
    def middle(rows,y=None):
        return lambda im: grid(im,(im.size[0]-len(rows[0]))//2,(im.size[1]-len(rows))//2 if y is None else y,rows,ink)
    def top(im):
        if space: grid(im,1,4,WORD,ink); grid(im,0,12,BRACKET,ink)
        else: middle(LETTERS[letter])(im)
    side=middle(WORD if space else SMALL[letter])
    clear=Image.new('RGBA',(1,1))
    def bare(im,then): im.paste(clear.resize(im.size)); then(im)
    def worn(im):   # the bare plastic where the corner broke off
        for y,w in enumerate((3,3,2,1)):
            for x in range(w): im.putpixel((im.size[0]-1-x,y),h('A89C88') if x==w-1 else WORN)
    def bare_top(im): im.paste(WORN,(0,0,*im.size))
    def shade(im):  # the dish: darker towards the front edge
        W,H=im.size
        for x in range(W):
            for y in range(H):
                if min(x,y,W-1-x,H-1-y)<2: im.putpixel((x,y),h('E9DFD0'))
    rim='amber' if space else 'cap'
    legend=[Cube((-10.5,17.06,-10.5),(21,0,21),'cap',{'up':lambda im:bare(im,top)},['up'])]
    for f,o,sz in(('north',(-9.5,8,-14.56),(19,8,0)),('south',(-9.5,8,14.56),(19,8,0)),('east',(14.56,8,-9.5),(0,8,19)),('west',(-14.56,8,-9.5),(0,8,19))):
        legend.append(Cube(o,sz,'cap',{f:lambda im:bare(im,side)},[f]))
    return [Bone('root',None,(0,0,0)),
        # Two crossed boxes make a rounded corner; the narrow one sits lower, so no two faces share a plane.
        Bone('skirt','root',(0,0,0),[Cube((-17.5,0,-15.5),(35,7,31),'skirt'),Cube((-15.5,.05,-17.5),(31,6,35),'skirt')]),
        # The cap's two tops do share one: they are the same plain colour, and only the chipped corner shows them.
        Bone('cap','root',(0,7,0),[Cube((-14.5,2,-12.5),(29,14,25),'cap',{'up':bare_top}),Cube((-12.5,2,-14.5),(25,14,29),'cap',{'north':worn,'up':bare_top}),
            Cube((-11.5,16,-11.5),(23,1,23),'dish',{'up':shade}),
            # The rim. It stops short at the front left, where the corner is chipped.
            Cube((-8.5,16,-14.5),(21,2,3),rim),Cube((-12.5,16,11.5),(25,2,3),rim),Cube((-14.5,16,-7.5),(3,2,19),rim),Cube((11.5,16,-11.5),(3,2,23),rim)]),
        Bone('legend','cap',(0,17,0),legend)]

# ---- The marks: a flat drawing, cut into boxes twice, the inner one thicker, so the edge is a step and a light rim ----

BANG=["...########...",".############.","##############","##############","##############","##############",".############.",".############.",".############.","..##########..","..##########..",
      "...########...","...########...","....######....","..............","..............","....######....","...########...","...########...","...########...","...########...","....######...."]
WHAT=["..#######..",".#########.","###########","####...####","####...####",".......####",".....#####.","...######..","...#####...","...#####...","...........","...#####...","...#####...","...#####...","...#####..."]
def boxes(on):
    """A set of pixels as few rectangles: x, y, width, height."""
    left,out=set(on),[]
    while left:
        x,y=min(left,key=lambda p:(p[1],p[0])); w=1
        while (x+w,y) in left: w+=1
        k=1
        while all((x+i,y+k) in left for i in range(w)): k+=1
        out.append((x,y,w,k)); left-={(x+i,y+j) for i in range(w) for j in range(k)}
    return out
def glyph(rows,depth,names,split,colours):
    base,light,dark=map(h,colours); W,H=len(rows[0]),len(rows)
    on={(x,y) for y,r in enumerate(rows) for x,c in enumerate(r) if c=='#'}
    core={(x,y) for x,y in on if all((x+i,y+j) in on for i,j in((1,0),(-1,0),(0,1),(0,-1)))}
    mat=f'glyph{colours[0]}'; MAT[mat]=(base,base,base,base,dark); MAT[mat+'rim']=(light,light,light,light,base)
    gleam={p for p in core if (p[0]-1,p[1]) not in core and (p[0]+1,p[1]) in core and p[1]<H*.6}
    out={n:[] for n in names}
    for px,d,m in((on,depth-2,mat+'rim'),(core,depth,mat)):
        for x,y,w,k in boxes(px):
            def front(im,x=x,y=y,px=px):
                for i in range(im.size[0]):
                    for j in range(im.size[1]):
                        if px is core: im.putpixel((i,j),light if (x+i,y+j) in gleam else base)
            # Drawn as read from the front, where x runs the other way.
            out[names[y>=split]].append(Cube((W/2-x-w,H-y-k,-d/2),(w,k,d),m,{'north':front,'south':front}))
    return [Bone('root',None,(0,0,0))]+[Bone(n,'root',(0,(H-split) if n!='dot' else (H-split)/2,0),out[n]) for n in names]
PURPLE,GOLD,ORANGE,BLUE=('B44DFF','E6C4FF','8A2BD6'),('FFD23C','FFF3B8','D99A12'),('FF8A1E','FFB05C','D2620A'),('2E9BFF','74C0FF','1670CC')
mark=lambda c: glyph(BANG,5,('bar','dot'),15,c)
question=lambda c: glyph(WHAT,4,('hook','dot'),10,c)

# ---- Animations -----------------------------------------------------------------------------------------------------

S='easeInOutSine'
def sway(length,angle): return [(0,(0,0,0)),(length/4,(0,0,angle),S),(length*3/4,(0,0,-angle),S),(length,(0,0,0),S)]
def key_anims(): return {
    'idle':(2,'loop',{'cap':{'position':hold((0,0,0),0,2)}}),
    'land':(.4,'once',{'root':{'scale':[(0,ON),(.05,(1.12,.7,1.12),'easeOutQuad'),(.2,(.96,1.1,.96),'easeInOutQuad'),(.3,(1.02,.97,1.02),'easeInOutQuad'),(.4,ON,'easeInOutQuad')]},
        'cap':{'position':[(0,(0,0,0)),(.05,(0,-3,0),'easeOutQuad'),(.2,(0,0,0),'easeOutQuad'),(.4,(0,0,0))]}}),
    'press':(.3,'once',{'cap':{'position':[(0,(0,0,0)),(.05,(0,-4,0),'easeOutQuad'),(.15,(0,-4,0)),(.3,(0,0,0),'easeOutQuad')]}})}
def mark_anims(): return {
    'idle':(1,'loop',{'root':{'rotation':sway(1,12)},'dot':{'position':[(0,(0,0,0)),(.5,(0,-1.5,0),S),(1,(0,0,0),S)]}}),
    # Turns round its middle: the root's pivot is on the floor, so it is carried round by hand, every 45 degrees.
    'back':(.4,'loop',{'root':{'rotation':[(i*.05,(-45*i,0,0)) for i in range(9)],'position':[(i*.05,spin_shift(-45*i,11)) for i in range(9)]}})}
def question_anims(): return {'idle':(1,'loop',{'root':{'rotation':sway(1,14)}})}
def spin_shift(deg,mid):
    from math import cos,sin,radians
    a=radians(deg); return (0,round(mid-mid*cos(a),3),round(-mid*sin(a),3))

# ---- Files ----------------------------------------------------------------------------------------------------------

def paint(bones,size,glows):
    tex,glow=Image.new('RGBA',size),Image.new('RGBA',size)
    for c in (c for b in bones for c in b.c):
        for f,(x,y,w,k) in places(c).items():
            if not w or not k or (c.faces and f not in c.faces): continue
            im=face_img(c,f); tex.paste(im,(x,y))
            if glows(c): glow.paste(im,(x,y))
    # GeckoLib refuses a glowmask with nothing in it. No box uses this corner.
    if not glow.getbbox(): glow.putpixel((size[0]-1,size[1]-1),S1)
    return tex,glow
MODELS={
 'tutorial_key':(key,{'tutorial_key_w':'w','tutorial_key_a':'a','tutorial_key_s':'s','tutorial_key_d':'d','tutorial_key_space':'space'},key_anims,[4,2.5,.75],(256,256),lambda c:c.mat=='amber'),
 'tutorial_mark':(mark,{'tutorial_mark':PURPLE,'tutorial_mark_back':GOLD},mark_anims,[3,3,.75],(128,128),lambda c:True),
 'tutorial_question':(question,{'tutorial_question':ORANGE,'tutorial_question_blue':BLUE},question_anims,[2.5,2.5,.5],(64,64),lambda c:True)}
def main():
    for name,(build,skins,anims,box,size,glows) in MODELS.items():
        for i,(file,arg) in enumerate(skins.items()):
            bones=build(arg); layout(bones,size[0],1); tex=paint(bones,size,glows)
            tex[0].save(TEX/f'{file}.png'); tex[1].save(TEX/f'{file}_glowmask.png')
            if i==0: (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(bbmodel(name,bones,anims(),box,tex,size,file)),newline='\n')
if __name__=='__main__': main()
