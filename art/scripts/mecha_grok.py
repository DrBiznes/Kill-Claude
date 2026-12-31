"""Mecha Grok from the hips up: the hub's houses over a gray frame (docs/FINALE.md 2b and 6).

    python3 art/scripts/mecha_grok.py      needs Pillow

8 pixels to a block, 208 high. The origin is the yard's floor in the middle of the hole he stands in; he reaches 40 px below it. His arms
are models of their own (mecha_grok_arm.py): their origins belong at (-70, 96, 0) and (70, 96, 0), 8.75 blocks out and 12 up. The body
never leans by more than that hides, so code can leave the arms where they are.
"""
from mecha_kit import *
from subagents import with_turns

tones('calcite','D9DBD5','ECEDE8','B4B8B1','E2E3DD','B4B8B1')
tones('shingle','553A22','6B4A2C','372415','60422A','372415')
tones('banner','9E2F28','C2483C','6E1D19','B03B32','6E1D19')
tones('drumbrick','646864','80847F','45484A','70746F','45484A')
tones('slate','3D3D44','52525A','27272D','47474F','27272D')
tones('prismarine','35594E','47766A','213A33','3E665A','213A33')
tones('deepring','2F2C36','47434F','1B1920','39363F','1B1920')
tones('pane','9FC3CC','C6DEE4','6D97A4','AFD0D8','6D97A4')

EYE=(0,143,-34)
def disc(r,ring=3,lit=COLD,pupil=0):
    """The lamp: a steel ring, cold light, and rings in the glass."""
    def f(im):
        W,H=im.size; im.paste(CLEAR,(0,0,W,H)); c=(W-1)/2
        for x in range(W):
            for y in range(H):
                q=math.hypot(x-c,y-c)
                if q>r: continue
                im.putpixel((x,y),MAT['steel'][1] if q>r-1 else MAT['steel'][0] if q>r-ring else h('BFD8E8') if q>r-ring-1.6 else S1 if q<pupil else h('D3E6F2') if abs(q-r*.45)<.8 else lit)
    return f
# ---- The houses on his shoulders (docs/HUB.md 2f). Their fronts look north, as he does. -------------------------------------

def shingles(im):
    """The great hall's roof from above and from the side: courses that run along the ridge."""
    W,H=im.size; b,_,d,_,_=MAT['shingle']
    for y in range(H):
        for x in range(W):
            r=x//3; im.putpixel((x,y),shade(d if x%3==2 or (y+noise(r,3,5))%11==0 else b,(1,.93,1.07,.97)[noise(r,(y+noise(r,1,2))//11,7)%4]))
def courses(im):
    """The same, seen on an upright face: the courses lie."""
    W,H=im.size; b,_,d,_,_=MAT['shingle']
    for y in range(H):
        for x in range(W): im.putpixel((x,y),shade(d if y%3==2 or (x+noise(y//3,3,5))%9==0 else b,(1,.93,1.07,.97)[noise(y//3,(x+noise(y//3,1,2))//9,7)%4]))
def plaster(windows=(),posts=(0,11),sill=True):
    """White plaster between dark timbers. posts: how far from the middle of the face. windows: the same, for 6 wide ones."""
    def f(im):
        W,H=im.size; b=MAT['calcite']; m=MAT['beam']
        for y in range(H):
            for x in range(W): im.putpixel((x,y),shade(b[0],1+(noise(x//2,y//2,9)-48)/700))
        at=lambda d,w: sorted({round(W/2-d-w/2),round(W/2+d-w/2)})
        for d in windows:
            for x in at(d,6):
                if 1<=x and x+7<=W and H>=7: window(im,x,1,6,H-4)
        for d in posts:
            for x in at(d,2):
                if 0<=x<=W-2: im.paste(m[0],(x,0,x+2,H))
        for x in(0,W-2): im.paste(m[0],(x,0,x+2,H))
        if sill: im.paste(m[2],(0,H-2,W,H))
    return f
def banner(im):
    W,H=im.size; m=MAT['banner']
    im.paste(m[0],(0,0,W,H)); im.paste(MAT['beam'][0],(0,0,W,1)); im.paste(m[1],(1,3,W-1,H-4)); im.paste(m[2],(W//2-1,4,W//2+1,H-5))
    if W>3: [im.putpixel((x,H-1),CLEAR) for x in(1,W-2)]
def doorway(im):
    W,H=im.size; im.paste(MAT['beam'][2],(0,0,W,H)); im.paste(MAT['beam'][0],(1,1,W-1,H))
    for x in range(3,W-2,3): im.paste(MAT['beam'][2],(x,2,x+1,H))
    for x in(W//2-2,W//2+1): im.putpixel((x,H//2+1),MAT['gold'][1])
def great_hall(cx,cz):
    """A longhouse whose steep roof comes down almost to the ground: white plaster, dark timber, dark shingles, two red banners."""
    X=lambda s,a,w: cx+a if s>0 else cx-a-w
    out=[Cube((cx-26,97,cz-23),(52,6,46),'stone',same(bricks('stone',7,3,5)))]
    pale=boards('spruce',True,3,4)
    roof={**same(courses),'up':shingles,'north':pale,'south':pale}
    dark={**same(courses),'up':shingles,'north':pale}
    for i,w in enumerate((30,26,22,18,14,10,6)):
        y=103+7*i
        if w>6:
            # The gable's own wall, set back under the roof's edge.
            face=plaster(windows=(5,) if i==3 else (),posts=(0,) if i==3 else (0,12) if i<3 else ())
            out.append(Cube((cx-w+5,y,cz-20),(2*(w-5),7,40),'calcite',{**same(plaster(posts=(0,10))),'north':face,'south':face}))
        k=min(5,w); out+=[Cube((X(s,w-k,k),y,cz-26),(k,7,52),'shingle',roof) for s in(-1,1)]
    out.append(Cube((cx-2,152,cz-26),(4,3,52),'beam'))
    # The crest along the ridge, and at each end two boards that cross and go on.
    out+=[Cube((cx-1,155,cz+k),(2,3,2),'beam') for k in range(-18,19,9)]
    for z in(cz-28,cz+25):
        for s in(-1,1):
            out+=[Cube((X(s,x,4),y,z),(3,5,3),'spruce',same(boards('spruce',False,2,4))) for x,y in((2,152),(-1,156),(-4,160))]
    # The front: a beam across, the door under a little gable of its own, and a red banner to each side.
    out.append(Cube((cx-19,121,cz-28),(38,3,8),'beam',{**same(boards('beam',True,3)),'up':shingles}))
    out.append(Cube((cx-5,103,cz-22),(10,13,2),'beam',{'north':doorway}))
    out+=[Cube((cx-10,116,cz-29),(20,3,9),'shingle',dark),Cube((cx-6,119,cz-28),(12,3,8),'shingle',dark),Cube((cx-2,122,cz-29),(4,2,5),'beam')]
    out+=[Cube((X(s,11,6),104,cz-22),(6,15,1),'banner',same(banner)) for s in(-1,1)]
    # A dormer in each long side.
    for s in(-1,1):
        side='east' if s>0 else 'west'
        out+=[Cube((X(s,20,8),117,cz-5),(8,9,10),'calcite',{**same(plaster(posts=())),side:plaster(windows=(0,),posts=())}),
              Cube((X(s,18,12),126,cz-7),(12,3,14),'shingle',dark),Cube((X(s,18,9),129,cz-4),(9,2,8),'shingle',dark)]
    return out
def round_(cx,cz,w,y,k,mat,paint,low=False):
    """One round course: four boxes about (cx, cz), as boss_kit's tube, but anywhere."""
    out=[]
    for i,(a,b) in enumerate(PARTS):
        a,b=2*round(w*a/2),2*round(w*b/2)
        out.append(Cube((cx-a/2,y-.04*i,cz-b/2),(a,k,b),mat,dict(paint),[*SIDES4,'up',*(['down'] if low else [])]))
    return out
def drum(door):
    """Deepslate and tuff brick with a tall window, or the door."""
    def f(im):
        bricks('drumbrick',6,3,8)(im); W,H=im.size
        if W<12: return
        if door:
            im.paste(MAT['beam'][0],(W//2-6,H-13,W//2+6,H)); sub=Image.new('RGBA',(10,12)); doorway(sub); im.paste(sub,(W//2-5,H-12))
        else: window(im,W//2-4,3,8,H-6)
    return f
def rib(im):
    """The dome: deepslate tile, and a rib of dark prismarine down the middle."""
    bricks('slate',5,3,2)(im); W,H=im.size; m=MAT['prismarine']
    if W>10:
        im.paste(m[0],(W//2-2,0,W//2+2,H))
        for y in range(2,H,3): im.paste(m[2],(W//2-2,y,W//2+2,y+1))
def skylight(im):
    W,H=im.size; bricks('slate',5,4,6)(im)
    if W>8 and H>8:
        im.paste(GLASS,(2,2,W-2,H-2))
        for x in range(2,W-2,4): im.paste(MAT['beam'][2],(x,2,x+1,H-2))
        for y in range(2,H-2,4): im.paste(MAT['beam'][2],(2,y,W-2,y+1))
def ring(cx,cy,cz,r,mat,cell=3,deep=3):
    """A stepped circle of blocks, standing, seen from the north."""
    n=int(r//cell)+1; out=[]; P=same(tiles(mat,3,6))
    for j in range(-n,n):
        start=None
        for i in range(-n,n+2):
            on=i<=n and r-cell*1.25<math.hypot((i+.5)*cell,(j+.5)*cell)<=r+.2
            if on and start is None: start=i
            if not on and start is not None:
                out.append(Cube((cx+start*cell,cy+j*cell,cz-deep/2),((i-start)*cell,cell,deep),mat,P)); start=None
    return out
def workshop(cx,cz):
    """The round observatory: brick drum, a dome with a skylight, and three rings over it, copper, dark, copper, round the mail tube.
    Returns the house's own boxes, and a bone for each ring, so that each can stand turned."""
    stone=same(bricks('stone',7,3,5))
    out=round_(cx,cz,52,97,5,'stone',stone)
    wall=same(drum(False))
    d=round_(cx,cz,48,102,14,'drumbrick',wall)
    d[3].paint['north']=drum(True)
    out+=d
    out+=round_(cx,cz,54,116,3,'stone',same(bricks('stone',8,3,2)),low=True)
    for w,y,k in((50,119,5),(45,124,5),(38,129,4),(30,133,3)): out+=round_(cx,cz,w,y,k,'slate',{**same(rib),'up':bricks('slate',5,4,6)})
    out+=round_(cx,cz,22,136,2,'slate',{**same(bricks('slate',5,4,6)),'up':skylight})
    # The porch, north.
    out+=[Cube((cx-10,114,cz-29),(20,3,7),'slate',same(bricks('slate',5,3,3))),Cube((cx-7,117,cz-28),(14,2,6),'slate',same(bricks('slate',5,3,3))),
          *[Cube((cx+x,97,cz-28),(3,17,3),'stone',stone) for x in(-10,7)]]
    # The pivots the outer ring hangs in, and the mail tube through them all.
    mid=162
    out+=[Cube((cx+x,137,cz-2),(4,11,4),'copper',same(tiles('copper',3,2))) for x in(-13,9)]
    out+=[Cube((cx-2,mid-2,cz-30),(4,4,60),'pane',same(tiles('pane',5,3))),*[Cube((cx-3,mid-3,cz+z),(6,6,3),'copper',same(tiles('copper',3,4))) for z in(-30,-14,11,27)]]
    bones=[]
    for i,(r,mat,yaw) in enumerate(((26,'copper',22),(20.5,'deepring',-52),(15,'copper',68)),1):
        b=Bone(f'ring_{i}','house_right',(cx,mid,cz),ring(cx,mid,cz,r,mat)); b.rot=(0,yaw,0); bones.append(b)
    return out,bones

def body_():
    X=lambda s,a,w: a if s>0 else -a-w
    both_=lambda f:[c for s in(-1,1) for c in f(s)]
    def truss(im):
        W,H=im.size; m=MAT['steel']; im.paste(m[0],(0,0,W,H))
        for x in range(W):
            for y in range(H):
                if (x+y)%14 in(0,1) or (x-y)%14 in(0,1): im.putpixel((x,y),m[1])
                if y in(0,H-1) or x in(0,W-1): im.putpixel((x,y),m[2])
    T=same(truss); SL=same(slab); CO=same(tiles('copper',4,3)); ST=same(bricks('stone',8,4)); BI=same(boards('birchwood',True,3))
    walls=lambda f:{**same(boards('spruce',False,3)),**{k:f for k in SIDES4}}
    stone=framed(bricks('stone',8,4),20,True,(1,)); birch=framed(boards('birchwood',True,3),18,True,(0,)); white=framed(bricks('marble',8,4,3),18,True)
    def roof(x0,x1,y,z0,z1,steps,k,mat='copper',along='z',inset=6):
        """A gable in steps, its ridge along z or x."""
        out=[]; P=same(tiles(mat,4,5))
        for i in range(steps):
            a=inset*i
            o,sz=((x0+a,y+k*i,z0),(x1-x0-2*a,k,z1-z0)) if along=='z' else ((x0,y+k*i,z0+a),(x1-x0,k,z1-z0-2*a))
            if min(sz)<=0: break
            out.append(Cube(o,sz,mat,P))
        return out
    hips=[Cube((-34,-40,-22),(68,38,44),'steel',T),Cube((-40,-8,-26),(80,18,52),'concrete',{**SL,'north':paper_on(slab,14,4)}),*both_(lambda s:[Cube((X(s,30,14),-20,-30),(14,24,60),'plate',PANEL)]),
        # What he tore out of the yard hangs on him still.
        Cube((-26,-14,-31),(20,16,6),'spruce',same(boards('spruce',True,3))),Cube((6,-22,-30),(16,22,5),'stone',ST)]
    waist=[Cube((-22,8,-16),(44,26,32),'steel',T),*both_(lambda s:[Cube((X(s,20,8),8,-20),(8,26,8),'copper',same(tiles('verdigris',4))),Cube((X(s,18,8),8,12),(8,26,8),'plate',PANEL)]),
        Cube((-16,10,-22),(32,8,6),'plate',PANEL),Cube((-13,22,-21),(26,8,5),'plate',PANEL)]
    # The torso has a hollow: a room, 72 wide and 60 high, behind Claude's own front door.
    def study(im):
        W,H=im.size; boards('birchwood',True,3)(im)
        for x in(4,W-24):
            im.paste(MAT['beam'][0],(x,12,x+20,H-4))
            for r in range(3):
                for i in range(9): im.paste((MAT['paint'][0],MAT['sky'][0],MAT['lime'][2],MAT['gold'][0],h('7A4A86'))[noise(i,r,x)%5],(x+1+2*i,14+r*10+noise(i,r,2)%3,x+3+2*i,21+r*10))
        im.paste(h('FFE3A6'),(W//2-5,10,W//2+5,18)); im.paste(h('E2A64B'),(W//2-5,18,W//2+5,19)); im.paste(MAT['paint'][0],(W//2-12,H-8,W//2+12,H-3))
    inner=same(boards('birchwood',True,3))
    torso=[*both_(lambda s:[Cube((X(s,36,16),32,-32),(16,64,64),'stone',{**ST,**{k:stone for k in SIDES4},'west' if s>0 else 'east':boards('birchwood',True,3)})]),
        Cube((-36,32,-6),(72,64,34),'stone',{**ST,'north':study,'south':framed(slab,24,True,(1,))}),Cube((-36,32,-32),(72,4,26),'spruce',same(boards('spruce',True,3))),Cube((-36,90,-32),(72,6,26),'spruce',same(boards('spruce',True,3))),
        Cube((-52,96,-30),(104,6,58),'concrete',SL),Cube((-48,26,-28),(96,6,54),'concrete',SL),
        # Shoulders: the axles the arms hang on, and a gray shelf behind each for a house.
        *both_(lambda s:[Cube((X(s,52,6),72,-12),(6,22,24),'steel',PLATE),Cube((X(s,50,54),92,20),(54,5,54),'concrete',SL),Cube((X(s,54,8),70,24),(8,22,40),'steel',T),Cube((X(s,66,30),84,26),(30,8,8),'steel',PLATE),Cube((X(s,66,30),84,58),(30,8,8),'steel',PLATE)]),
        Cube((-50,40,28),(100,44,8),'copper',{**CO,'south':tiles('copper',4,3)}),Cube((-30,44,32),(24,46,16),'steel',T),Cube((8,50,32),(20,34,14),'plate',{**PANEL,'south':lambda im:lamp(im,10,10)})]
    chim=lambda n,x,z,w,y,k,m:Bone(n,'body',(x+w/2,y,z+w/2),[Cube((x,y,z),(w,k,w),m,same(bricks(m,6,3,2))),Cube((x-1,y+k-6,z-1),(w+2,4,w+2),'copper',CO),Cube((x+2,y+k-.4,z+2),(w-4,1,w-4),'dark')])
    # Claude's house on his chest: two halves of its front that open, and the gable over them.
    def front(s):
        def f(im):
            boards('birchwood',True,3)(im); W,H=im.size; m=MAT['beam']
            for x in(0,W-3): im.paste(m[0],(x,0,x+3,H))
            for y in(0,28,H-4): im.paste(m[0],(0,y,W,y+4)); im.paste(m[2],(0,y+3,W,y+4))
            window(im,11,9,14,14); window(im,6 if s>0 else W-15,38,9,11)
            # half of the red door
            a=W-14 if s>0 else 0; im.paste(m[2],(a,34,a+14,H)); im.paste(MAT['paint'][0],(a+(2 if s>0 else 0),36,a+(14 if s>0 else 12),H)); im.paste(MAT['paint'][2],(a+6,38,a+7,H)); im.paste(MAT['gold'][1],(a+(11 if s>0 else 2),48,a+(12 if s>0 else 3),50))
        return f
    def leaf(n,s): return Bone(n,'claude_house',(37*s,66,-33),[Cube((X(s,0,36),36,-39),(36,60,6),'birchwood',{**BI,'north':front(s),'south':boards('birchwood',True,3)}),
        Cube((X(s,18,12),50,-42),(12,3,3),'spruce',{**same(boards('spruce',True,3)),'up':lambda im:[im.paste((MAT['paint'][0],MAT['gold'][0],MAT['cream'][0])[i%3],(2*i,0,2*i+1,2)) for i in range(6)]})])
    def gable(im):
        boards('birchwood',True,3)(im); W,H=im.size
        pass
    gab=[Cube((-40,94,-46),(80,4,16),'copper',CO)]+[Cube((-32+9*i,98+4*i,-43),(64-18*i,4,12),'birchwood',{**BI,'north':gable}) for i in range(3)]+[Cube((X(s,32-9*i,10),98+4*i,-46),(10,4,16),'copper',CO) for i in range(3) for s in(-1,1)]+[Cube((-14,110,-46),(28,3,16),'copper',CO)]
    # The two on his shoulders: the great hall and the workshop, as the town has built them (docs/HUB.md 2f).
    hall=great_hall(-70,46)
    store,rings=workshop(70,46)
    neck=[Cube((-14,100,-12),(28,18,26),'steel',T),*both_(lambda s:[Cube((X(s,14,5),100,-6),(5,16,10),'copper',same(tiles('verdigris',4)))])]
    # A face like a front door that was walled up: gray, one lamp, a bad fence for teeth.
    def cheek(im): slab(im); W,H=im.size; im.paste(MAT['concrete'][2],(0,H-6,W,H-5)); bricks('stone',8,4)(sub:=im.crop((0,0,14,18))); im.paste(sub,(0,0)); window(im,W-14,8,8,9)
    head=[Cube((-34,122,-28),(68,40,54),'concrete',{**SL,'east':cheek,'west':cheek,'south':framed(bricks('stone',8,4),22,True,(0,))}),
        *both_(lambda s:[Cube((X(s,33,5),126,-14),(5,24,24),'plate',{**PANEL,'east' if s>0 else 'west':order}),Cube((X(s,20,14),124,-32),(14,34,5),'concrete',SL),Cube((X(s,22,14),121,-31),(14,5,40),'steel',PLATE)]),
        *roof(-40,40,162,-34,30,6,5,inset=6),Cube((-34,160,-33),(68,4,62),'beam')]
    lamp_=[Cube((-17,126,-31),(34,34,4),'steel',{**PLATE}),Cube((-16,127,-34.06),(32,32,0),'steel',{'north':disc(15.6,4)},['north'])]+[Cube((x,y,-34),(4,4,4),'plate',PLATE) for x in(-17,13) for y in(126,156)]
    pupil=lambda im:(im.paste(CLEAR,(0,0,*im.size)),[im.putpixel((x,y),h('2B4A63') if math.hypot(x-3.5,y-3.5)>2.4 else S1) for x in range(8) for y in range(8) if math.hypot(x-3.5,y-3.5)<4.2])
    def mat_(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),h(('17181B','24262B','101114','33363D')[noise(x,y//3,6)%4]) if y<H-1 or noise(x,2,3)%2 else CLEAR)
    def tape(im):
        W,H=im.size; im.paste(h('E4D9B4'),(0,0,W,H))
        for x in range(0,W,4): im.paste(h('D2C598'),(x,0,x+1,H))
        for y in range(0,H,2): im.putpixel((0,y),h('BFB083')); im.putpixel((W-1,y),h('BFB083'))
    lid=lambda y,k:Cube((-18,y,-35.5),(36,k,2),'plate',PANEL)
    teeth=lambda y,up_:[Cube((x,y-(noise(i,3,4)%2 if up_ else 0),-31),(5,6+(noise(i,3,4)%2),2),'marble' if i!=4 else 'gold') for i,x in enumerate(range(-24,24,7))]
    jaw=[Cube((-28,108,-30),(56,8,40),'concrete',SL),Cube((-31,107,-26),(5,16,34),'steel',PLATE),Cube((26,107,-26),(5,16,34),'steel',PLATE),Cube((-22,104,-26),(44,5,26),'copper',CO)]+[Cube((x,115,-29.5),(5,5+noise(i,5,2)%3,2),'marble') for i,x in enumerate(range(-26,24,7))]
    # A piece of the lighthouse for a horn, a chimney for the other.
    light=[Cube((20,170,-6),(14,8,14),'marble'),Cube((21,178,-5),(12,8,12),'copper',CO),Cube((21,186,-5),(12,7,12),'marble'),Cube((19,193,-7),(16,3,16),'copper',CO),Cube((22,196,-4),(10,7,10),'plate',{k:(lambda im:im.paste(COLD,(1,1,9,6))) for k in SIDES4}),Cube((20,203,-6),(14,4,14),'copper',CO)]
    return [Bone('root',None,Z),Bone('hips','root',Z,hips),Bone('body','hips',(0,10,0),waist+torso),
        chim('chimney_left',-22,44,14,84,44,'stone'),chim('chimney_right',10,42,12,84,58,'stone'),
        Bone('core','body',(0,66,-14),[Cube((-7,59,-15),(14,14,8),'steel',{**PLATE,'north':disc(6.6,2)})]),
        Bone('claude_house','body',(0,96,-36),gab),leaf('door_left',-1),leaf('door_right',1),
        Bone('house_left','body',(-70,97,46),hall),Bone('house_right','body',(70,97,46),store),*rings,
        Bone('neck','body',(0,102,2),neck),Bone('head','neck',(0,118,2),head+teeth(116,True)),
        Bone('eye','head',EYE,lamp_),Bone('pupil','eye',(0,143,-34.2),[Cube((-4,139,-34.12),(8,8,0),'dark',{'north':pupil},['north'])]),
        Bone('lid_top','head',(0,160,-34),[lid(151,10)]),Bone('lid_low','head',(0,126,-34),[lid(125,8)]),
        Bone('brow','head',(0,161,-34),[Cube((-26,157,-39),(52,7,6),'beam',same(boards('beam',True,3)))]),
        # A doormat, cut square and taped on. Hidden by code until the last round; only `mustache_on` keys it.
        Bone('mustache','head',(0,126,-40),[Cube((-10,118,-46),(10,16,7),'ink',same(mat_)),Cube((0,117.4,-45.8),(10,16,7),'ink',same(mat_)),*both_(lambda s:[Cube((X(s,5,20),125+s,-46.6),(20,5,1),'cream',same(tape)),Cube((X(s,24,1),125+s,-46.4),(1,5,15),'cream',same(tape))])]),
        Bone('jaw','head',(0,118,4),jaw),Bone('item','jaw',(0,122,-34)),
        Bone('horn_left','head',(-27,170,2),[Cube((-34,166,-5),(13,34,13),'stone',same(bricks('stone',6,3,4))),Cube((-36,196,-7),(17,5,17),'stone',ST),Cube((-32,200,-3),(4,7,4),'copper',CO),Cube((-27,200,2),(4,5,4),'copper',CO)]),Bone('horn_right','head',(27,170,2),light)]

# ---- Animations ---------------------------------------------------------------------------------------------------------

REST={'lid_top':(None,(0,0,0)),'house_left':((0,0,5),),'house_right':((0,0,-4),),'horn_right':((0,0,-10),),'horn_left':((0,0,6),),'brow':((0,0,-5),)}
def hd(x=0,y=0,z=0,jaw=0,pos=Z): return {'head':((x,y,z),pos),'jaw':((-jaw,0,0),)}
def eye(px=0,py=0,top=0,low=0,brow=-5,b=0,k=1): return {'pupil':(None,(px,py,0),(k,k,1)),'lid_top':(None,(0,top,0)),'lid_low':(None,(0,low,0)),'brow':((0,0,brow),(0,b,0))}
def bd(x=0,y=0,z=0,pos=Z): return {'body':((x,y,z),pos)}
def chimneys(a,b): return {n:(None,(0,k,0),(1+.02*-k if k<0 else 1,1,1+.02*-k if k<0 else 1)) for n,k in(('chimney_left',a),('chimney_right',b))}
def doors(a): return {'door_left':((0,a,0),),'door_right':((0,-a,0),)}
def houses(l=5,r=-4,dl=0,dr=0): return {'house_left':((0,0,l),(0,dl,0)),'house_right':((0,0,r),(0,dr,0))}
def moves():
    M=Plain(REST); A=M.add; E='easeInOutCubic'; B='easeOutBack'
    A('idle',4,'loop',[(0,up(bd(),hd(2,0,0,4),eye(0,-3))),(1,up(bd(1,0,.6,(0,-1,0)),hd(4,14,2,8),eye(5,-3)),S),(2,up(bd(),hd(2,0,0,4),eye(0,-4)),S),(3,up(bd(1,0,-.6,(0,-1,0)),hd(4,-14,-2,8),eye(-5,-3)),S),(4,up(bd(),hd(2,0,0,4),eye(0,-3)),S)])
    # He comes up out of the ground, shakes the dust off, and looks who is there.
    deep=lambda y:{'root':(None,(0,y,0))}
    A('spawn',3,'once',[(0,up(deep(-215),hd(-20),eye(top=-10,low=7))),(1.4,up(deep(4),hd(-24),bd(2),eye(top=-10,low=7)),'easeOutCubic'),(1.6,up(deep(0),hd(8),bd(-2),eye(top=-10,low=7)),IN),*[(round(1.7+.1*i,2),up(hd(0,(-1)**i*12,(-1)**i*4,4),houses(5+(-1)**i*3,-4+(-1)**i*3),eye(top=-10,low=7))) for i in range(5)],
        (2.3,up(hd(4),eye(top=0,low=0,k=.6,b=3)),B),(2.6,up(hd(-10,0,0,26),bd(1),eye(0,0,k=.7,b=4)),S),(2.8,up(hd(-10,0,0,30),bd(1),eye(0,0,k=.7,b=4))),(3,up(hd(2,0,0,4),eye(0,-3)),S)])
    # The beam goes round at knee height, from his left to his right (+ is his left).
    aim=lambda y,k=1:up(bd(-2,y*.05),hd(-20,y,0,2),eye(0,-6,-5,3,0,-3,k))
    A('telegraph_beam',1.5,'hold',[(0,up(hd(2,0,0,4),eye(0,-3))),(.4,up(bd(1),hd(8,30,0,10),eye(0,0,k=1.3)),S),(1,aim(62,1.6),E),*[(round(1.1+.1*i,2),aim(62,1.6+.3*(i%2))) for i in range(4)],(1.5,aim(62,.4))])
    A('attack_beam',2.4,'once',[(0,aim(62,.4)),(1,aim(0,.4)),(2,aim(-62,.4)),(2.1,up(hd(-12,-50,0,8),eye(0,-3)),S),(2.4,up(hd(2,0,0,4),eye(0,-3)),S)])
    # Slabs out of the chimneys: they pull in, then fire in turn.
    back=up(bd(2),hd(26,0,0,30),eye(0,4,k=.8,b=3))
    A('telegraph_rain',1.5,'hold',[(0,up(hd(2,0,0,4),eye(0,-3))),(.5,up(bd(-1),hd(-12,0,0,0),eye(top=-7,low=5),chimneys(-10,-14)),S),(1.2,up(back,chimneys(-16,-22)),E),*[(round(1.3+.05*i,2),up(back,chimneys(-16-(i%2),-22-(i%2)))) for i in range(4)],(1.5,up(back,chimneys(-16,-22)))])
    A('attack_rain',1,'loop',[(0,up(back,chimneys(-16,-22))),(.05,up(back,bd(1),chimneys(4,-22))),(.25,up(back,chimneys(0,-22)),S),(.5,up(back,chimneys(-16,-22)),S),(.55,up(back,bd(1),chimneys(-16,4))),(.75,up(back,chimneys(-16,0)),S),(1,up(back,chimneys(-16,-22)),S)])
    # The arm does the hitting. He only leans in and enjoys it.
    A('telegraph_fist',1,'hold',[(0,up(hd(2,0,0,4),eye(0,-3))),(.3,up(hd(-14,10,6,2),eye(2,-7,-4,2)),S),(.75,up(bd(2),hd(6,6,8,22),eye(2,-6,-3,0,8,2)),E),(1,up(bd(2),hd(8,6,9,26),eye(2,-6,-3,0,8,2)))])
    A('attack_fist',.6,'once',[(0,up(bd(2),hd(8,6,9,26),eye(2,-6,-3,0,8,2))),(.1,up(bd(-3,0,0,(0,-2,0)),hd(-18,4,2,0),eye(0,-7,-6,4),houses(8,-7,3,3)),IN),(.3,up(bd(-2),hd(-14,4,2,4),eye(0,-7,-5,3)),S),(.6,up(hd(2,0,0,4),eye(0,-3)),S)])
    # Your own item: he takes it out of his mouth. Code draws it at the bone "item".
    A('telegraph_stolen',2,'hold',[(0,up(hd(2,0,0,4),eye(0,-3))),(.3,up(hd(-8,0,0,0),eye(top=-6,low=4)),S),(.6,up(hd(10,0,-8,40),eye(0,-6,k=1.3,b=4)),B),(1,up(hd(6,-14,-10,42),eye(-4,-8,-3,2)),S),(1.5,up(hd(6,14,10,42),eye(4,-8,-3,2)),S),(2,up(bd(1),hd(12,0,0,46),eye(0,-8,-4,3)),S)])
    A('attack_stolen',.8,'once',[(0,up(bd(1),hd(12,0,0,46),eye(0,-8,-4,3))),(.1,up(bd(-2),hd(-10,0,0,50),eye(0,-6,k=.6,b=4)),Q),(.4,up(bd(-1),hd(-6,0,0,44),eye(0,-6,k=.7,b=3)),S),(.8,up(hd(2,0,0,4),eye(0,-3)),S)])
    # While an arm lies in the yard: stuck, annoyed, looking at who is climbing. Code picks the side.
    for n,s in(('left',-1),('right',1)):
        look=lambda a,b,s=s:up(bd(-2,0,0),hd(-6+a,-34*s+b,0,10),eye(-6*s,-6,-3,0,8*s,2))
        A(f'stuck_{n}',2,'loop',[(0,look(0,0)),(.5,look(-3,5*s),S),(1,look(0,0),S),(1.5,look(-3,-5*s),S),(2,look(0,0),S)])
    A('hurt',.25,'once',[(0,{}),(.25,{})]); M.out['hurt']=(.25,'once',{'root':{'position':[(0,Z),(.05,(0,-2,2)),(.15,(0,1,-1)),(.25,Z)]}})
    # It pops out, wobbles, and stays on crooked. Nothing but this bone, so that it can run over anything else.
    M.out['mustache_on']=(.6,'hold',{'mustache':{'scale':[(0,OFF),(.1,(1.35,1.35,1.2),Q),(.2,(.9,.9,1),S),(.3,(1.06,1.06,1),S),(.4,ON,S),(.6,ON)],
        'rotation':[(0,(0,0,-30)),(.1,(0,0,22),Q),(.2,(0,0,-6),S),(.3,(0,0,15),S),(.4,(0,0,5),S),(.5,(0,0,10),S),(.6,(0,0,8),S)],'position':[(0,(0,0,4)),(.1,(0,1,-5),Q),(.2,Z,S),(.6,Z)]}})
    # One house after the other goes home. The bone is gone at 0.9 s, and stays so once code hides it.
    howl=lambda s,j=44:up(bd(3,0,4*s),hd(20,-20*s,-12*s,j),eye(-5*s,2,k=.6,b=5))
    def off(b,s,end):
        g=lambda y,k,r:{b:((0,0,r),(12*s*(1-k),y,0),(k,)*3)}; r0=-5*s
        return [(0,up(bd(-2),hd(-6,-34*s,0,10),eye(-6*s,-6,-3,0,8*s,2))),(.1,up(howl(s),g(6,1,r0*3)),Q),(.3,up(howl(s),g(10,1,-r0)),S),(.5,up(howl(s),g(4,1,r0*2)),S),(.9,up(howl(-s,50),g(70,.02,0)),IN),(1.3,up(howl(-s,30),g(70,.02,0)),S),(1.7,up(bd(-3),hd(-16,0,0,0),eye(top=-8,low=5),g(70,.02,0)),S),(end,up(hd(2,0,0,4),eye(0,-3),g(70,.02,0)),S)]
    A('break_1',2.2,'once',off('house_left',-1,2.2)); A('break_2',2.2,'once',off('house_right',1,2.2))
    # The chest: the doors fly open. Who is in there climbs out in "opened"; then the front goes home as well.
    reel=lambda j=40:up(bd(4),hd(24,0,0,j),eye(0,3,k=.5,b=5))
    A('open',1.2,'hold',[(0,up(bd(-2),hd(-6,0,0,10),eye(0,-6))),(.15,up(bd(-3),hd(-14,0,0,4),eye(top=-7,low=4),doors(-4)),S),(.35,up(reel(),doors(125)),Q),(.5,up(reel(),doors(108)),S),(.7,up(reel(30),doors(116)),S),(1.2,up(bd(1),hd(-26,0,0,20),eye(0,-9,k=.7,b=4),doors(114)),S)])
    down=lambda z:up(bd(1),hd(-26,z,z*.5,20),eye(0,-9,k=.7,b=4),doors(114))
    A('opened',2,'loop',[(0,down(0)),(.5,down(6),S),(1,down(0),S),(1.5,down(-6),S),(2,down(0),S)])
    gone=lambda y,z,k:{'claude_house':((0,0,0),(0,y,z),(k,)*3)}
    A('break_3',2.2,'once',[(0,down(0)),(.1,up(howl(1),doors(120),gone(2,-6,1)),Q),(.4,up(howl(-1),doors(60),gone(6,-14,1)),S),(.6,up(howl(1,50),doors(0),gone(4,-18,1)),S),(1,up(reel(50),doors(0),gone(80,-40,.02)),IN),(1.6,up(bd(-3),hd(-16,0,0,0),eye(top=-8,low=5),gone(80,-40,.02)),S),(2.2,up(hd(2,0,0,4),eye(0,-3),gone(80,-40,.02)),S)])
    # Everything he has comes loose, and he goes back down the hole. The core is out at 0.6 s.
    out_={'core':(None,(0,30,-60),(.02,)*3)}; shake=lambda i:up(bd(2,(-1)**i*4,(-1)**i*3),hd(10,(-1)**i*16,(-1)**i*10,44),eye((-1)**i*6,(-1)**i*4,k=.5,b=5),houses())
    A('collapse',3,'hold',[(0,up(hd(2,0,0,4),eye(0,-3))),*[(round(.1+.1*i,2),shake(i)) for i in range(4)],(.6,up(shake(0),out_),Q),(1,up(shake(1),out_)),(1.5,up(bd(-6),hd(-30,10,16,40),eye(0,-6,-10,7),out_,{'horn_left':((0,0,60),(-10,-8,0)),'horn_right':((0,0,-70),(10,-10,0))}),IN),(1.7,up(bd(-4),hd(-26,10,14,36),eye(0,-6,-10,7),out_,{'horn_left':((0,0,70),(-14,-20,0)),'horn_right':((0,0,-80),(14,-20,0))}),S),
        (3,up(bd(-10,0,6),hd(-40,10,20,40),eye(0,-6,-10,7),out_,{'horn_left':((0,0,80),(-30,-60,0)),'horn_right':((0,0,-90),(30,-60,0)),'root':(None,(0,-230,0))}),'easeInCubic')])
    return M.out
def main():
    bones=body_(); deliver_big('mecha_grok',bones,moves(),[27,29,-2],(1024,1024),(h('BFD8E8'),h('D3E6F2')))
    # bbmodel() writes every group unturned; the rings are turned.
    f=ROOT/'art/models/mecha_grok.bbmodel'; f.write_text(json.dumps(with_turns(json.loads(f.read_text()),bones)),newline='\n')
if __name__=='__main__': main()
