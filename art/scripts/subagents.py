"""The Subagents, the pets of the ranch (docs/SUBAGENTS.md): one model that carries the gear of all ten kinds, a texture for each skin,
the models of what they turn into (§2b) and the badge of each kind beside the hotbar.

    python3 art/scripts/subagents.py      needs Pillow

Writes art/models/subagent.bbmodel, the geometry, the animations, textures/entity/subagent/<skin>.png and, for what
each turns into, textures/entity/subagent/<shape>/<skin>.png: the part of a shape that is the pet wears its skin. It exports what Blockbench would
(--check compares that with what Blockbench made of the Token), so it runs without it. Edit this script, not its output.
Same space and signs as crew_models.py. The renderer hides every bone named gear_<kind> or gear_<kind>_<n> but the pet's own, and "hurt"
while it is up. What only shows during an animation (a mouth, eyelids) rests inside the body and is brought out by it.
"""
import json, math, random, sys
from PIL import Image
from crew_models import ROOT, ON, S1, Bone, Cube, MAT, bbmodel, face_img, grid, h, places
from next_crew import S, OUT, IN, Q, B1, Z, tr

ASSETS=ROOT/'src/main/resources/assets/killclaude'
SIZE=(128,256)
# The body's place on the skins: the face beside the hotbar and in the ranch is read from (79, 7), ten by seven.
BODY_UV=(72,0)
def m(n,b,l,d,t=None,u=None): MAT[n]=(h(b),h(l),h(d),h(t or l),h(u or d))
m('lime','A8D83A','CBEF70','7BA71F'); m('red','C2303A','E05A5E','8E1F2A'); m('steel','9BA3AB','D3DAE0','6C737C'); m('silver','C3CCD4','F1F5F8','8C97A2')
m('paleyellow','F4E37E','FFF6B8','CDB848'); m('copper','B8734A','E3A074','7F4A2C'); m('gold','F5C531','FFEA8A','C79212'); m('cream','F4ECD6','FFFBEF','CFC3A2')
m('black','17151C','2E2A38','0B0A0F'); m('pink','F47FB7','FFB3D6','C4508A'); m('mint','7FDDB8','BDF5DE','4DAE8B'); m('dmint','3F8F74','5BB394','2C6754')
m('teal','2C9C96','55C4BC','1B6C69'); m('ivory','F4F1EA','FFFFFF','CFC8B8'); m('leaf','5C9E3F','80C25B','3F7329'); m('amber','D8920E','F5B936','9E6705')
m('cloud','A9AEB8','CDD2DA','7F848F'); m('clouddark','8A8F9A','A9AEB8','666B75')
m('paper','F4F1EA','FFFFFF','D5CFC2')   # the plaster of "hurt"

# ---- Skins: body, light edge, dark edge, feet ------------------------------------------------------------------------
SKINS={'clay':('D97757','E8906F','BF6244','A64F36'),'cream':('EADFC9','F7F0E2','CFC1A5','A8977A'),'terracotta':('96523A','AC654B','7A402C','5C2F20'),
 'copper':('C46F4E','DB9271','9C5438','4E8F79'),'moss':('6F8F45','88A95B','567033','6B4A32'),'sand':('E2CE94','F0E0B0','C6AF72','A98F56'),
 'paper':('F6F4EE','FFFFFF','D9D9DE','8FA9C9'),'first_draft':('7A5638','8F6847','60432B','7D7D7D'),'starry':('232447','34366A','17182F','F2D06B'),
 'gold':('F2B632','FFE48A','C9851F','9C5E1A'),'wool':('F0F0EC','FFFFFF','DCDCD8','C2453A'),'magma':('3A2320','54302A','241513','FF7A1E')}
DARK=('starry','magma')
def speckle(im,r,n,colours,y0=1):
    W,H=im.size
    for _ in range(n): im.putpixel((r.randrange(W),r.randrange(min(y0,H-1),H)),h(r.choice(colours)))
def deco(skin,part):
    def p(im):
        W,H=im.size; r=random.Random(skin+part); much=W*H//10
        if skin=='starry': speckle(im,r,max(1,much),['F2D06B','FFFFFF','A9B4E8'],0)
        if skin=='magma':
            x,y=0,r.randrange(1,H)
            while x<W:
                im.putpixel((x,y),h('FF7A1E'))
                if r.random()<.6: y=min(H-1,max(0,y+r.choice((-1,1)))); im.putpixel((x,y),h('FFB04A'))
                x+=1
        if skin=='copper': speckle(im,r,much*2,['5FA58C','4E8F79'])
        if skin=='moss': speckle(im,r,much,['F0BCCB','A9C66F','F2D06B'])
        if skin=='first_draft': speckle(im,r,much*2,['93704F','5C4029','8C8C8C'],0)
        if skin=='paper':
            for y in range(2,H,2):
                for x in range(1,W-1): im.putpixel((x,y),h('C9D6E6'))
        if skin=='wool':
            for y in range(H):
                for x in range(W):
                    if (x+2*y)%4==0: im.putpixel((x,y),h('DEDDD6'))
        if skin=='sand':
            for y in range(2,H,3):
                for x in range(W): im.putpixel((x,y),h('D3BB7F'))
        if skin=='gold':
            for i in range(min(W,H)-1): im.putpixel((i,H-1-i),h('FFF3C4'))
    return p
def face(skin,out=False):
    eye=h('FFF1DC') if skin in DARK else S1
    def p(im):
        if skin not in DARK: deco(skin,'front')(im)
        # Nothing of the pattern around the eyes and the mouth.
        for y in range(1,6):
            for x in range(1,9): im.putpixel((x,y),h(SKINS[skin][0]))
        if out: grid(im,1,1,["#.#..#.#",".#....#.","#.#..#.#","........","..####.."],{'#':eye})
        else: grid(im,1,1,["........",".#....#.",".#....#.","........","..####.."],{'#':eye})
    return p

# ---- What on a shape is the pet: painted in its skin, the rest keeps the colour of its kind -----------------------------
def coat(skin,w,hh,part):
    """A piece of this skin, pattern and all."""
    # The patterns need two rows at least.
    im=Image.new('RGBA',(max(2,w),max(2,hh)),h(SKINS[skin][0])); deco(skin,part)(im); return im.crop((0,0,w,hh))
def wear_skin(skin,part):
    def p(im): im.paste(coat(skin,*im.size,part),(0,0))
    return p
def big_face(skin,rim=None):
    """Its face at any size, in its skin; rim: a colour for the edge, where the shape needs one to stay what it is."""
    eye=h('FFF1DC') if skin in DARK else S1
    def p(im):
        W,H=im.size; im.paste(coat(skin,W,H,'front'),(0,0))
        # Nothing of the pattern around the eyes and the mouth.
        for y in range(1,H-1):
            for x in range(1,W-1): im.putpixel((x,y),h(SKINS[skin][0]))
        ew,eh=max(1,W//6),max(1,H//3); left=max(1,round(W*.2))
        for at in (left,W-left-ew):
            for y in range(eh):
                for x in range(ew): im.putpixel((at+x,max(1,H//6)+y),eye)
        mw=max(2,round(W*.4))
        for x in range(mw): im.putpixel(((W-mw)//2+x,H-1-max(1,H//6)),eye)
        if rim:
            for x in range(W): im.putpixel((x,0),h(rim)); im.putpixel((x,H-1),h(rim))
            for y in range(H): im.putpixel((0,y),h(rim)); im.putpixel((W-1,y),h(rim))
    return p
def head(skin,x,y,z,w,hh,d,rim=None):
    """Its own head, looking out of a shape towards -z."""
    sides={f:wear_skin(skin,f) for f in('up','down','east','west','south')}
    return Cube((x,y,z),(w,hh,d),'skin',{**sides,'north':big_face(skin,rim)})

# ---- The model ---------------------------------------------------------------------------------------------------------
def subagent(skin='clay'):
    b,l,d,f=SKINS[skin]; skin_of(skin)
    sides={x:deco(skin,x) for x in ('up','east','west','south')}
    B=[Bone('root',None,Z),Bone('rig','root',Z),Bone('body','rig',(0,3,0),[Cube((-5,3,-3),(10,7,7),'skin',{**sides,'north':face(skin)})]),
       Bone('arm_left','body',(-5,7,0),[Cube((-7,5,-1),(2,2,2),'skin')]),Bone('arm_right','body',(5,7,0),[Cube((5,5,-1),(2,2,2),'skin')])]
    for n,x,z in (('leg_front_left',-4,-3),('leg_front_right',2,-3),('leg_back_left',-4,2),('leg_back_right',2,2)):
        B.append(Bone(n,'rig',(x+1,3,z+1),[Cube((x,0,z),(2,3,2),'feet')]))
    # A plaster over one eye, and the other face.
    B.append(Bone('hurt','body',(0,7,-3),[Cube((-5,3,-3.05),(10,7,0),'skin',{'north':face(skin,True)},['north']),Cube((1,8,-4),(5,2,1),'paper'),Cube((-2,10,-1),(4,1,3),'paper')]))
    def G(kind,parent,pivot,*cubes,rot=None):
        bone=Bone('gear_'+kind,parent,pivot,cubes); bone.rot=rot; B.append(bone)
    # Fork, lime: a headset, and three small ones looking out of the satchel on its back.
    G('fork','body',(0,7,0),Cube((-6,10,-2),(12,1,2),'lime'),Cube((-7,6,-3),(2,5,4),'lime'),Cube((5,6,-3),(2,5,4),'lime'),
      Cube((-7,5,-4),(1,1,3),'black'),Cube((-6,5,-5),(3,1,1),'black'),Cube((-4,4,-5),(2,2,1),'lime'))
    def tiny(im): grid(im,0,1,['.#.#.','.#.#.'],{'#':h('FFF1DC') if skin in DARK else S1})
    little=[c for x,y in((-9,10),(-2,11),(5,10)) for c in (Cube((x,y,3),(4,4,3),'skin',{'north':tiny}),Cube((x,y+4,3),(4,1,3),'lime'))]
    G('fork_2','body',(0,8,5),Cube((-6,3,4),(12,8,3),'lime',{'south':lambda im:grid(im,1,2,['##########','..........','....##....'],{'#':h('5C7E16')})}),
      Cube((-9,10,3),(18,1,3),'lime'),*little)
    # Rocket, red: a helmet, and a pod wider than itself with twelve tubes. The lid is its own bone.
    def tubes(im):
        W,H=im.size
        for y in range(H):
            for x in range(W): im.putpixel((x,y),h('F4F1EA'))
        for i in range(6):
            for j in range(2):
                for dx in range(2):
                    for dy in range(2): im.putpixel((1+i*3+dx,2+j*3+dy),h('2A1114'))
    G('rocket','body',(0,10,0),Cube((-5,10,-4),(10,2,7),'ivory',{'north':lambda im:grid(im,0,0,['....##....','....##....'],{'#':h('C2303A')})}),
      Cube((-4,12,-3),(8,1,5),'red'),Cube((-3,9,3),(6,3,2),'steel'),Cube((-10,11,3),(20,9,7),'red',{'north':tubes}))
    G('rocket_2','body',(0,20,10),Cube((-10,20,3),(20,2,7),'red',{'up':lambda im:[im.putpixel((x,y),h('F4F1EA')) for x in range(im.size[0]) for y in (2,3)]}))
    # Storm, pale yellow: a rain hat, and a lightning rod with a copper ball, which stays when it wears another hat.
    def hatband(im):
        for x in range(im.size[0]): im.putpixel((x,2),h('8A6A2A'))
    G('storm','body',(0,10,0),Cube((-8,9.5,-5),(16,1,11),'paleyellow'),Cube((-5,10.5,-3),(10,4,7),'paleyellow',{f:hatband for f in('north','east','west','south')}))
    G('storm_2','body',(4,8,4.5),Cube((4,6,4),(1,17,1),'steel'),Cube((3,16,3),(3,1,3),'copper'),Cube((2,22,2),(5,5,5),'copper'))
    # Dragon, gold: a hood with two horns and a tail. The mouth waits inside the body.
    def teeth(im): grid(im,0,im.size[1]-1,['#.#.#.#.#.#.'],{'#':h('FFFFFF')})
    G('dragon','body',(0,10,0),Cube((-6,9,-4),(12,3,9),'gold',{'north':teeth}),Cube((-6,3,-2),(1,6,7),'gold'),Cube((5,3,-2),(1,6,7),'gold'),Cube((-5,3,4),(10,6,1),'gold'),
      Cube((-6,12,-2),(2,3,3),'cream'),Cube((4,12,-2),(2,3,3),'cream'),Cube((-8,14,-2),(2,4,2),'cream'),Cube((6,14,-2),(2,4,2),'cream'),Cube((-8,18,-2),(1,2,1),'cream'),Cube((7,18,-2),(1,2,1),'cream'),
      Cube((-1,12,0),(2,2,4),'gold'))
    G('dragon_2','body',(0,5,4),Cube((-2,3,5),(4,3,4),'gold'),Cube((-1,5,8),(3,2,4),'gold'),Cube((-1,6,11),(2,4,2),'gold'),Cube((-2,9,11),(4,4,2),'cream'))
    def maw(im):
        W,H=im.size
        for y in range(H):
            for x in range(W): im.putpixel((x,y),h('FFF1DC') if y in(0,H-1) and x%2==0 else h('3A1620') if y<H-3 else h('D25C78'))
    G('dragon_3','body',(0,6,-2),Cube((-4,3.5,-2.5),(8,5,1),'black',{'north':maw}))
    # Black Hole, black with a pink rim: a ring round its middle like a planet's, tilted.
    # Low round its middle, under the mouth, with a small one of its own circling over its head.
    G('black_hole','body',(0,4,0.5),Cube((-10,3,-8),(20,2,3),'black'),Cube((-10,3,6),(20,2,3),'black'),Cube((-10,3,-5),(3,2,11),'black'),Cube((7,3,-5),(3,2,11),'black'),
      Cube((-11,3.5,-9),(22,1,1),'pink'),Cube((-11,3.5,9),(22,1,1),'pink'),Cube((-11,3.5,-8),(1,1,17),'pink'),Cube((10,3.5,-8),(1,1,17),'pink'),rot=(8,0,-10))
    G('black_hole_2','body',(0,15,0),Cube((-3,12,-3),(6,6,6),'black'),Cube((-5,14.5,-4),(10,1,1),'pink'),Cube((-5,14.5,3),(10,1,1),'pink'),Cube((-5,14.5,-3),(1,1,6),'pink'),Cube((4,14.5,-3),(1,1,6),'pink'))
    # Delivery, mint: a courier's cap, and a phone nearly its size.
    G('delivery','body',(0,10,0),Cube((-5,10,-3),(10,4,7),'mint',{'north':lambda im:grid(im,3,1,['####','#..#'],{'#':h('FFFFFF')})}),Cube((-4,10,-7),(8,1,4),'dmint'),Cube((-1,14,0),(2,1,2),'dmint'))
    def screenp(im):
        W,H=im.size
        for y in range(H):
            for x in range(W): im.putpixel((x,y),h('7FDDB8') if x in(0,W-1) or y in(0,H-1) else h('1B2B2A'))
        grid(im,1,3,['..##..','.####.','######','..##..','..##..'],{'#':h('BDF5DE')})
    G('delivery_2','body',(10,3,-1),Cube((7,2,-2),(8,13,2),'mint',{'north':screenp}),Cube((13,15,-1),(1,3,1),'dmint'))
    # Sawblade, silver: the blade on its back like a shield, and goggles.
    G('sawblade','body',(0,10,5),Cube((-11,-1,4.5),(22,22,0),'silver',{'north':blade,'south':blade},['north','south']))
    def lens(im): grid(im,0,0,['####','#oo#','#.o#','####'],{'#':h('4A4F57'),'o':h('DFF6FF'),'.':h('6FB6D8')})
    G('sawblade_2','body',(0,9,-3),Cube((-5,8.5,-4),(4,4,1),'steel',{'north':lens}),Cube((1,8.5,-4),(4,4,1),'steel',{'north':lens}),Cube((-1,10,-3.5),(2,1,1),'black'),
      Cube((-6,10,-3),(1,2,6),'black'),Cube((5,10,-3),(1,2,6),'black'))
    # Parry, teal and ivory: a colander for a helmet and a round shield on one arm. The eyelids wait inside the body.
    def holes(im):
        for x in range(1,im.size[0]-1,3):
            for y in range(1,im.size[1],2): im.putpixel((x,y),h('12383A'))
    G('parry','body',(0,10,0),Cube((-6,9.5,-4),(12,1,9),'ivory'),Cube((-5,10.5,-3),(10,3,7),'teal',{f:holes for f in('north','east','west','south')}),
      Cube((-3,13.5,-2),(6,1,5),'teal'),Cube((-8,11,-1),(3,1,3),'ivory'),Cube((5,11,-1),(3,1,3),'ivory'))
    G('parry_2','body',(-10,6,-4),Cube((-16,0,-4.5),(12,12,1),'teal',{'north':shieldp,'south':shieldp},['north','south']),Cube((-11,5,-5.5),(2,2,1),'ivory'))
    def lid(im):
        for x in range(im.size[0]): im.putpixel((x,0),h(SKINS[skin][2]))
    G('parry_3','body',(0,7,-2),Cube((-4,7,-2.5),(8,1,0),'skin',{'north':lid},['north']))
    # Sprout, pink and leaf green: a flower pot for a hat with a bud in it.
    G('sprout','body',(0,10,0),Cube((-4,10,-3),(8,4,7),'pink'),Cube((-5,14,-4),(10,2,9),'pink'))
    G('sprout_2','body',(0,16,0.5),Cube((-1,16,0),(2,4,2),'leaf'),Cube((-7,17,0),(6,1,3),'leaf'),Cube((1,18,0),(6,1,3),'leaf'),
      Cube((-3,20,-2),(6,5,5),'pink'),Cube((-2,25,-1),(4,2,3),'pink'),Cube((-4,19,-3),(8,2,7),'leaf'))
    # Search, amber: earmuffs, and a dish on a stalk.
    def fluff(im):
        for x in range(im.size[0]):
            for y in range(im.size[1]):
                if (x+y)%3==0: im.putpixel((x,y),h('F5B936'))
    G('search','body',(0,8,0),Cube((-8,4,-3),(3,7,6),'amber',{'west':fluff,'north':fluff}),Cube((5,4,-3),(3,7,6),'amber',{'east':fluff,'north':fluff}),
      Cube((-7,11,0),(1,2,1),'black'),Cube((6,11,0),(1,2,1),'black'),Cube((-6,13,0),(12,1,1),'black'))
    G('search_2','body',(0,19,6),Cube((0,8,5),(1,11,1),'steel'),Cube((-9,12,6),(18,18,0),'amber',{'north':dish,'south':dish},['north','south']),
      Cube((0,21,1),(1,1,5),'steel'),Cube((-1,20,0),(3,3,2),'ivory'),rot=(18,0,0))
    return B

# ---- What the flat things are painted with ----------------------------------------------------------------------------
CLEAR=(0,0,0,0)
def radial(im,pick):
    W,H=im.size
    for y in range(H):
        for x in range(W):
            dx,dy=x+.5-W/2,y+.5-H/2
            im.putpixel((x,y),pick(math.hypot(dx,dy)/(W/2),math.atan2(dy,dx),x,y) or CLEAR)
def blade(im):
    def p(r,a,x,y):
        tooth=(a/math.tau*10)%1
        if r>.78+.22*tooth: return None
        if r>.72: return h('F1F5F8') if tooth>.55 else h('8C97A2')
        if .34<r<.46: return h('7C8792')
        if r<.14: return h('4A4F57')
        return h('D3DAE0') if (a+r*3)%1.6<.8 else h('BCC6CF')
    radial(im,p)
def shieldp(im):
    radial(im,lambda r,a,x,y: None if r>1.02 else h('F4F1EA') if r>.74 else h('2C9C96') if r>.42 else h('F4F1EA') if r>.24 else h('2C9C96'))
def dish(im):
    radial(im,lambda r,a,x,y: None if r>1 else h('B77A0A') if r>.86 else h('FFC94A') if r>.6 else h('E8A018') if r>.5 else h('FFC94A') if r>.25 else h('B77A0A'))

# ---- Animations. The rig is what hops and sits, the body what leans. --------------------------------------------------
def legs(v,t): return {n:[(0,Z),(t/2,(v*k,0,0),S),(t,Z,S)] for n,k in (('leg_front_left',1),('leg_back_right',1),('leg_front_right',-1),('leg_back_left',-1))}
TUCK={n:([(0,(x,0,0)),(1,(x,0,0))],[(0,(0,1,0)),(1,(0,1,0))]) for n,x in (('leg_front_left',-80),('leg_front_right',-80),('leg_back_left',60),('leg_back_right',60))}
def anims():
    run={n:[(0,(35*k,0,0)),(.15,(-35*k,0,0),S),(.3,(35*k,0,0),S)] for n,k in (('leg_front_left',1),('leg_back_right',1),('leg_front_right',-1),('leg_back_left',-1))}
    breathe=(None,None,[(0,ON),(1,(1.02,.97,1.02),S),(2,ON,S)])
    return {
     'idle':(2,'loop',tr(body=breathe,arm_left=[(0,Z),(1,(0,0,-6),S),(2,Z,S)],arm_right=[(0,Z),(1,(0,0,6),S),(2,Z,S)])),
     'move':(.3,'loop',tr(rig=(None,[(0,Z),(.075,(0,1.2,0),Q),(.15,Z,IN),(.225,(0,1.2,0),Q),(.3,Z,IN)]),body=[(0,(4,0,-3)),(.15,(4,0,3),S),(.3,(4,0,-3),S)],**run)),
     'ride':(1,'loop',tr(rig=(None,[(0,(0,-2,0)),(1,(0,-2,0))]),body=(None,None,[(0,ON),(.5,(1.02,.97,1.02),S),(1,ON,S)]),**TUCK)),
     'down':(1,'loop',tr(rig=([(0,(-14,0,8)),(1,(-14,0,8))],[(0,(0,-1.5,0)),(1,(0,-1.5,0))]),body=(None,None,[(0,ON),(.5,(1.03,.95,1.03),S),(1,ON,S)]),
         arm_left=[(0,(0,0,-35)),(1,(0,0,-35))],arm_right=[(0,(0,0,35)),(1,(0,0,35))],**TUCK)),
     'wave':(2,'once',tr(rig=(None,[(t/4,(0,2 if t%2 else 0,0),Q if t%2 else IN) for t in range(9)]),
         arm_left=[(0,Z),(.15,(0,0,50),OUT)]+[(.15+i*.2,(0,0,50 if i%2 else 10),S) for i in range(1,9)]+[(2,Z,S)],
         arm_right=[(0,Z),(.15,(0,0,-10),OUT)]+[(.15+i*.2,(0,0,-10 if i%2 else -50),S) for i in range(1,9)]+[(2,Z,S)])),
     'spin':(.9,'once',tr(rig=([(0,Z),(.7,(0,360,0)),(.9,(0,360,0))],[(0,Z),(.2,(0,3,0),Q),(.7,Z,IN),(.9,Z)]),
         arm_left=[(0,Z),(.15,(0,0,60),OUT),(.7,(0,0,60)),(.9,Z,S)],arm_right=[(0,Z),(.15,(0,0,-60),OUT),(.7,(0,0,-60)),(.9,Z,S)])),
     'shoot':(.4,'once',tr(body=[(0,Z),(.05,(-5,0,0)),(.25,(-5,0,0)),(.4,Z,S)])),
     'launch':(.6,'once',tr(gear_rocket=(None,[(0,Z),(.05,(0,0,3)),(.6,Z,S)]),rig=(None,[(0,Z),(.05,(0,0,2)),(.4,Z,S)]),body=[(0,Z),(.05,(-14,0,0)),(.3,(4,0,0),S),(.6,Z,S)])),
     'cast':(1,'once',tr(arm_right=[(0,Z),(.35,(-30,0,-25),OUT),(.6,(50,0,0),IN),(1,Z,S)],body=[(0,Z),(.35,(-8,0,0),OUT),(.6,(10,0,0),IN),(1,Z,S)],
         rig=(None,[(0,Z),(.35,(0,2,0),Q),(.6,Z,IN),(1,Z)]))),
     'give':(.4,'once',tr(rig=(None,[(0,Z),(.15,(0,3,0),Q),(.3,Z,IN),(.4,Z)]),body=[(0,Z),(.15,(14,0,0),OUT),(.4,Z,S)])),
     'up':(.7,'once',tr(rig=([(0,(-14,0,8)),(.25,Z,OUT),(.7,Z)],[(0,(0,-1.5,0)),(.3,(0,6,0),Q),(.55,Z,IN),(.7,Z)],[(0,ON),(.3,(.9,1.15,.9),Q),(.55,(1.15,.82,1.15),IN),(.7,ON,B1)]))),
     'hurt':(.25,'once',tr(body=([(0,Z),(.05,(6,0,5)),(.15,(-2,0,-3)),(.25,Z)],None,[(0,ON),(.05,(1.1,.88,1.1)),(.25,ON,B1)]))),
     # 2.0: one that is equipment flies beside its owner, and does one thing on F (docs/SUBAGENTS.md §3).
     'fly':(1.6,'loop',tr(rig=[(0,(8,0,-3)),(.8,(8,0,3),S),(1.6,(8,0,-3),S)],body=(None,None,[(0,ON),(.8,(1.02,.97,1.02),S),(1.6,ON,S)]),
         arm_left=[(i*.2,(0,0,-70 if i%2 else -25),S) for i in range(9)],arm_right=[(i*.2,(0,0,70 if i%2 else 25),S) for i in range(9)],**TUCK)),
     'ready':(.6,'once',tr(rig=(None,[(0,Z),(.2,(0,3,0),Q),(.45,Z,IN),(.6,Z)],[(0,ON),(.2,(.9,1.15,.9),Q),(.45,(1.12,.86,1.12),IN),(.6,ON,B1)]),
         arm_left=[(0,Z),(.2,(0,0,-110),OUT),(.45,(0,0,-110)),(.6,Z,S)],arm_right=[(0,Z),(.2,(0,0,110),OUT),(.45,(0,0,110)),(.6,Z,S)])),
     'no':(.5,'once',tr(rig=[(0,Z),(.08,(0,22,0),S),(.2,(0,-22,0),S),(.32,(0,14,0),S),(.42,(0,-8,0),S),(.5,Z,S)])),
     **kinds(),
     **home(),
    }


# ---- One for each kind, by its id (docs/SUBAGENTS.md §2b): a wind-up, the thing, a small silly landing. -------------------
# Where the pet is a thing of its own for a while (a model of its own, below), the game hides it; the times here are the abilities'.
def shake(t0,t1,v,step=.05):
    n=round((t1-t0)/step)
    return [(round(t0+i*step,3),Z if i in(0,n) else tuple(c*(1 if i%2 else -1) for c in v)) for i in range(n+1)]
def dizzy(t0,t1):
    return [(t0,(0,0,18),S),(round(t0+(t1-t0)*.3,2),(6,0,-15),S),(round(t0+(t1-t0)*.6,2),(-4,0,9),S),(t1,Z,S)]
def arms(left,right): return {'arm_left':left,'arm_right':right}
def legset(front,back,keys):
    """keys(angle) for each leg, the front pair with one angle and the back with the other."""
    return {n:keys(front if 'front' in n else back) for n in('leg_front_left','leg_front_right','leg_back_left','leg_back_right')}
def kinds():
    out={}
    # Shakes, stretches wide and pops into four at 0.4 s (the four are the game's). At 8 s they are one again, dizzy.
    out['fork']=(9.2,'once',tr(
        rig=(None,[(0,Z),(8,Z),(8.15,(0,3,0),Q),(8.35,Z,IN),(9.2,Z)],[(0,ON),(.28,ON),(.4,(1.9,.7,1),OUT),(.55,ON),(7.95,ON),(8.05,(1.6,.75,1),OUT),(8.35,ON,B1),(9.2,ON)]),
        body=[(0,Z)]+shake(.05,.3,(0,0,12))+[(8,Z)]+dizzy(8.3,9.2),
        **arms([(0,Z),(.4,(0,0,-90),OUT),(.55,Z),(8,Z),(8.15,(0,0,-70)),(9.2,Z,S)],[(0,Z),(.4,(0,0,90),OUT),(.55,Z),(8,Z),(8.15,(0,0,70)),(9.2,Z,S)])))
    # Feet planted in mid air, the lid flips up, it shudders through the volley and tumbles backwards.
    out['rocket']=(2.5,'once',tr(
        gear_rocket_2=[(0,Z),(.2,Z),(.35,(115,0,0),B1),(1.8,(115,0,0)),(2.1,Z,IN),(2.5,Z)],
        gear_rocket=(None,[(0,Z),(.35,Z)]+shake(.4,1.6,(0,0,.8))[1:]+[(2.5,Z)]),
        rig=([(0,Z),(.4,(6,0,0),OUT),(1.6,(6,0,0)),(2.15,(360,0,0),OUT),(2.5,(360,0,0))],[(0,Z),(.4,(0,-.6,0)),(1.6,(0,0,1)),(1.75,(0,11,4),Q),(1.9,(0,15,7),S),(2.02,(0,11,8),S),(2.15,(0,0,8),IN),(2.5,Z,S)]),
        body=[(0,Z),(.35,(8,0,0),OUT)]+shake(.4,1.6,(3,0,2))[1:]+[(2.5,Z)],
        **arms([(0,Z),(.3,(0,0,-55),OUT),(1.7,(0,0,-55)),(2.5,Z,S)],[(0,Z),(.3,(0,0,55),OUT),(1.7,(0,0,55)),(2.5,Z,S)]),
        **legset(40,-40,lambda a:[(0,Z),(.25,(a,0,0),OUT),(1.7,(a,0,0)),(2.3,Z,S),(2.5,Z)])))
    # Shoots up and puffs into a cloud at 0.5 s (the cloud is the game's). Back as itself at 2.1 s, and shakes dry.
    out['storm']=(2.9,'once',tr(
        rig=(None,[(0,Z),(.12,(0,-1,0),Q),(.45,(0,9,0),IN),(.6,Z),(2.1,Z),(2.3,(0,-1,0),Q),(2.45,Z)],
             [(0,ON),(.12,(1.15,.8,1.15),OUT),(.3,(.75,1.35,.75)),(.5,(1.9,1.7,1.9),OUT),(.65,ON),(2.05,ON),(2.15,(1.3,.7,1.3),OUT),(2.35,ON,B1),(2.9,ON)]),
        body=[(0,Z),(2.3,Z)]+shake(2.35,2.85,(0,28,6))[1:]+[(2.9,Z)],
        **arms([(0,Z),(.3,(0,0,20),OUT),(.6,Z),(2.1,(0,0,-30))]+shake(2.35,2.85,(0,0,45))+[(2.9,Z)],[(0,Z),(.3,(0,0,-20),OUT),(.6,Z),(2.1,(0,0,30))]+shake(2.35,2.85,(0,0,45))+[(2.9,Z)])))
    # A mouth far bigger than itself, a gulp, and at 0.4 s it swells into the fireball (the game's). At 4.4 s it tumbles out.
    out['dragon']=(5.2,'once',tr(
        gear_dragon_3=(None,[(0,Z),(.06,(0,0,-1)),(.2,(0,1,-2),OUT),(.26,(0,1,-2)),(.32,Z,IN),(5.2,Z)],[(0,ON),(.06,ON),(.2,(2.4,2.7,1),B1),(.26,(2.4,2.7,1)),(.32,ON,IN),(5.2,ON)]),
        body=([(0,Z),(.18,(16,0,0),OUT),(.32,(-14,0,0),IN),(.4,Z),(5.2,Z)],None,[(0,ON),(.27,ON),(.34,(1.3,.8,1.3)),(.4,ON),(5.2,ON)]),
        rig=([(0,Z),(.4,Z),(4.4,Z),(4.95,(360,0,0),OUT),(5.2,(360,0,0))],[(0,Z),(.4,Z),(4.4,(0,4,0)),(4.55,(0,11,0),Q),(4.68,(0,15,0),S),(4.8,(0,11,0),S),(4.95,Z,IN),(5.05,(0,2,0),Q),(5.2,Z,IN)],
             [(0,ON),(.32,ON),(.42,(1.7,1.7,1.7),OUT),(.55,ON),(4.4,ON),(4.5,(1.15,.85,1.15)),(4.8,ON,B1),(5.2,ON)]),
        **arms([(0,Z),(.18,(0,0,-60),OUT),(.35,Z,IN),(4.4,Z),(4.55,(0,0,-90)),(5.2,Z,S)],[(0,Z),(.18,(0,0,60),OUT),(.35,Z,IN),(4.4,Z),(4.55,(0,0,90)),(5.2,Z,S)])))
    # Tucks everything in, spins faster and shrinks to a dot (the ball is the game's). Unfolds after the spit, cheeks puffed.
    shrink=[(0,ON),(.2,(.1,.1,.1),IN),(4.6,(.1,.1,.1)),(4.9,ON,B1),(5.4,ON)]
    out['black_hole']=(5.4,'once',tr(
        rig=([(0,Z),(.15,(0,60,0),IN),(.3,(0,300,0)),(.45,(0,900,0)),(.5,(0,1080,0)),(4.5,(0,1080,0)),(4.9,(0,1440,0),OUT),(5.4,(0,1440,0))],None,
             [(0,ON),(.2,ON),(.45,(.12,.12,.12),IN),(4.5,(.12,.12,.12)),(4.65,(1.25,1.1,1.25),OUT),(4.9,ON,B1),(5.4,ON)]),
        body=([(0,Z),(4.6,Z),(4.75,(-14,0,0)),(5,(10,0,0),IN),(5.4,Z,S)],None,[(0,ON),(.2,(.85,.95,.85)),(4.6,(1.35,.95,1.2)),(5,(1.4,.95,1.25)),(5.15,(.9,1.05,.9),IN),(5.4,ON,B1)]),
        arm_left=(None,[(0,Z),(.15,(2,0,0)),(4.6,(2,0,0)),(4.9,Z),(5.4,Z)],shrink),arm_right=(None,[(0,Z),(.15,(-2,0,0)),(4.6,(-2,0,0)),(4.9,Z),(5.4,Z)],shrink),
        **legset(-90,90,lambda a:([(0,Z),(.15,(a,0,0),OUT),(4.6,(a,0,0)),(4.9,Z,B1),(5.4,Z)],[(0,Z),(.15,(0,2,0)),(4.6,(0,2,0)),(4.9,Z),(5.4,Z)]))))
    # Calls, nods, waves both arms like a marshaller, ducks.
    out['delivery']=(2.4,'once',tr(
        gear_delivery_2=([(0,Z),(.2,(0,0,28),OUT),(.75,(0,0,28)),(.9,(0,0,-10)),(2,(0,0,-10)),(2.4,Z,S)],[(0,Z),(.2,(-3,0,-2),OUT),(.75,(-3,0,-2)),(.9,Z),(2.4,Z)],
                         [(0,ON),(.75,ON),(.9,(.55,.55,.55)),(2,(.55,.55,.55)),(2.3,ON,B1),(2.4,ON)]),
        arm_left=[(0,Z),(.75,Z),(.9,(0,0,-140),OUT),(1.1,(0,0,-30),S),(1.3,(0,0,-140),S),(1.5,(0,0,-30),S),(1.65,(0,0,-140),S),(1.8,(0,-60,0),OUT),(2.1,(0,-60,0)),(2.4,Z,S)],
        arm_right=[(0,Z),(.2,(0,70,30),OUT),(.75,(0,70,30)),(.9,(0,0,30),OUT),(1.1,(0,0,140),S),(1.3,(0,0,30),S),(1.5,(0,0,140),S),(1.65,(0,0,30),S),(1.8,(0,60,0),OUT),(2.1,(0,60,0)),(2.4,Z,S)],
        body=([(0,Z),(.3,(0,0,8),S),(.4,(-12,0,8),S),(.5,(0,0,8),S),(.6,(-12,0,8),S),(.75,Z,S),(1.7,(6,0,0)),(1.85,(-26,0,0),OUT),(2.1,(-26,0,0)),(2.4,Z,S)],None,
              [(0,ON),(1.75,ON),(1.85,(1.2,.6,1.2),OUT),(2.1,(1.2,.6,1.2)),(2.4,ON,B1)]),
        rig=(None,[(0,Z),(.75,Z),(.9,(0,2,0),Q),(1.1,Z,IN),(1.3,(0,2,0),Q),(1.5,Z,IN),(1.75,Z),(1.85,(0,-2,0),OUT),(2.1,(0,-2,0)),(2.4,Z,S)])))
    # Curls round the blade, hops up and is flung (the flying one is the game's). Catches itself again and wobbles.
    out['sawblade']=(2.6,'once',tr(
        gear_sawblade=([(0,Z),(.35,(0,0,360),IN),(2.6,(0,0,360))],[(0,Z),(.25,(0,-3,-5),OUT),(1.9,(0,-3,-5)),(2.3,Z,S),(2.6,Z)]),
        rig=([(0,Z),(.3,(30,0,0),OUT),(.4,(-20,0,0)),(1.85,(-20,0,0))]+dizzy(1.95,2.6),[(0,Z),(.2,(0,4,0),Q),(.3,(0,2,3),S),(.4,(0,3,-7),OUT),(.6,Z),(1.75,Z),(1.95,(0,0,2),OUT),(2.6,Z,S)],
             [(0,ON),(2.6,ON)]),
        body=(None,None,[(0,ON),(.25,(.8,.8,.8),OUT),(1.9,(.8,.8,.8)),(2.05,(1.2,.8,1.2)),(2.3,ON,B1),(2.6,ON)]),
        **arms([(0,Z),(.2,(0,-70,20),OUT),(1.9,(0,-70,20)),(2.3,Z,S),(2.6,Z)],[(0,Z),(.2,(0,70,-20),OUT),(1.9,(0,70,-20)),(2.3,Z,S),(2.6,Z)]),
        **legset(-100,100,lambda a:[(0,Z),(.2,(a,0,0),OUT),(1.9,(a,0,0)),(2.2,Z,S),(2.6,Z)])))
    # Darts in front and squares up, the shield in the middle, eyes narrowed. The window is its first 0.75 s.
    FRONT=(9,-1,-3)
    out['parry']=(1,'once',tr(
        gear_parry_2=(None,[(0,Z),(.1,FRONT,OUT),(.75,FRONT),(1,Z,S)],[(0,ON),(.1,(1.15,1.15,1),B1),(.75,(1.15,1.15,1)),(1,ON,S)]),
        gear_parry_3=(None,[(0,Z),(.08,(0,0,-.65)),(.8,(0,0,-.65)),(.9,Z),(1,Z)]),
        body=[(0,Z),(.1,(-10,0,0),OUT),(.75,(-10,0,0)),(1,Z,S)],rig=(None,[(0,Z),(.1,(0,-1,-2),OUT),(.75,(0,-1,-2)),(1,Z,S)]),
        arm_right=[(0,Z),(.1,(0,65,0),OUT),(.75,(0,65,0)),(1,Z,S)],arm_left=[(0,Z),(1,Z)],
        **{n:[(0,Z),(.1,(0,0,z),OUT),(.75,(0,0,z)),(1,Z,S)] for n,z in(('leg_front_left',-28),('leg_back_left',-28),('leg_front_right',28),('leg_back_right',28))}))
    # It caught it: a bow.
    out['parry_catch']=(1,'once',tr(
        gear_parry_2=(None,[(0,FRONT),(.2,FRONT),(.4,Z,S),(1,Z)]),
        body=[(0,(-10,0,0)),(.1,(10,0,0),OUT),(.2,Z),(.45,(-38,0,0),OUT),(.7,(-38,0,0)),(1,Z,S)],
        rig=(None,[(0,(0,0,2)),(.15,Z,OUT),(1,Z)],[(0,(1.15,.85,1.15)),(.15,ON,B1),(1,ON)]),
        arm_right=[(0,Z),(.3,Z),(.45,(0,80,-30),OUT),(.7,(0,80,-30)),(1,Z,S)],arm_left=[(0,Z),(.45,(0,0,30),OUT),(.7,(0,0,30)),(1,Z,S)]))
    # It didn't: it stays behind the shield and peeks out.
    out['parry_miss']=(1.4,'once',tr(
        # The shield is on the body, so it is moved back by what the body moves out.
        gear_parry_2=(None,[(0,FRONT),(.2,(9,-.5,-3),OUT),(.4,(9,-.5,-3)),(.6,(4,-1,-3),S),(1,(4,-1,-3)),(1.4,Z,S)]),
        body=([(0,Z),(.2,(-6,0,0),OUT),(.4,Z),(.6,(0,0,-16),S),(1,(0,0,-16)),(1.4,Z,S)],[(0,Z),(.2,(0,-2,1),OUT),(.4,(0,-2,1)),(.6,(5,-1,1),S),(1,(5,-1,1)),(1.4,Z,S)]),
        gear_parry_3=(None,[(0,(0,0,-.65)),(.1,Z),(1.4,Z)]),
        arm_right=[(0,(0,65,0)),(.3,Z,S),(1.4,Z)]))
    # Digs in, sits, the bud opens (the big flower round it is the game's). Pulls itself out after 8 s, and shakes off the mud.
    out['sprout']=(9.4,'once',tr(
        rig=([(0,Z)]+shake(.05,.4,(0,14,0))[1:]+[(8.3,Z)]+shake(8.35,8.6,(0,0,14))[1:]+[(9.4,Z)],[(0,Z),(.4,(0,-2.5,0),IN),(8.35,(0,-2.5,0)),(8.6,(0,-1,0)),(8.75,(0,6,0),Q),(9,Z,IN),(9.4,Z)],
             [(0,ON),(8.6,ON),(8.75,(.8,1.3,.8),OUT),(9,(1.25,.75,1.25)),(9.2,ON,B1),(9.4,ON)]),
        gear_sprout_2=(None,None,[(0,ON),(.45,ON),(.8,(1.5,1.35,1.5),B1),(8.2,(1.5,1.35,1.5)),(8.5,ON,IN),(9.4,ON)]),
        body=[(0,Z),(1,Z),(2.5,(0,0,5),S),(4,(0,0,-5),S),(5.5,(0,0,5),S),(7,(0,0,-5),S),(8.3,Z,S),(8.95,Z)]+shake(9,9.35,(0,25,0))[1:]+[(9.4,Z)],
        **arms([(0,Z),(.2,(-50,0,30)),(.4,(0,0,-25),S),(8.3,(0,0,-25)),(8.6,(0,0,-140),OUT),(9,(0,0,-140)),(9.4,Z,S)],[(0,Z),(.2,(-50,0,-30)),(.4,(0,0,25),S),(8.3,(0,0,25)),(8.6,(0,0,140),OUT),(9,(0,0,140)),(9.4,Z,S)]),
        **legset(-85,85,lambda a:([(0,Z),(.4,(a,0,0),S),(8.4,(a,0,0)),(8.6,Z,OUT),(9.4,Z)],[(0,Z),(.4,(0,1,0)),(8.4,(0,1,0)),(8.6,Z),(9.4,Z)]))))
    # Unfolds the dish over its head and turns once, listening.
    out['search']=(1.8,'once',tr(
        gear_search_2=([(0,Z),(.45,(14,0,0),B1),(1.5,(14,0,0)),(1.8,Z,S)],[(0,Z),(.15,(0,-2,0)),(.45,(0,3,0),B1),(1.5,(0,3,0)),(1.8,Z,S)],
                       [(0,ON),(.15,(.3,1,.3),OUT),(.45,(1.35,1.35,1.35),B1),(1.5,(1.35,1.35,1.35)),(1.8,ON,S)]),
        rig=([(0,Z),(.45,Z),(1.45,(0,360,0),S),(1.8,(0,360,0))],[(0,Z),(.15,(0,-1,0),Q),(.45,(0,3,0),OUT),(1.5,(0,3,0)),(1.8,Z,S)]),
        body=[(0,Z),(.45,(8,0,0),OUT),(.9,(8,0,10),S),(1.3,(8,0,-10),S),(1.8,Z,S)],
        **arms([(0,Z),(.3,(0,0,-100),OUT),(1.5,(0,0,-100)),(1.8,Z,S)],[(0,Z),(.3,(0,0,-30),OUT),(1.5,(0,0,-30)),(1.8,Z,S)])))
    return out

# ---- What Blockbench exports: +x is the other way round there --------------------------------------------------------
num=lambda v:int(v) if float(v).is_integer() else round(v,4)
# ---- At home (docs/RANCH.md §9): loops for HomePet.loop, and those played once for HomePet.act, which ranch/life/Moves lists too. -------
def swing(n,step,a,b,axis=2):
    """To and fro between two angles, n times."""
    return [(round(i*step,3),tuple((b if i%2 else a) if k==axis else 0 for k in range(3)),S) for i in range(n*2+1)]
def pump(length,front,back,axis=0,phase=0):
    """A limb that goes forwards and back once in this time."""
    a,b=(front,back) if not phase else (back,front)
    return swing(1,length/2,a,b,axis)
def steps(length,k):
    return {n:pump(length,k*s,-k*s) for n,s in (('leg_front_left',1),('leg_back_right',1),('leg_front_right',-1),('leg_back_left',-1))}
def hold(length,*v): return [(0,v),(length,v)]
def home():
    up,ON2=(lambda t:arms(hold(t,0,0,-115),hold(t,0,0,115))),(1,1,1)
    out={}
    # Loops.
    out['float']=(2.4,'loop',tr(rig=([(0,(-82,0,-4)),(1.2,(-82,0,4),S),(2.4,(-82,0,-4),S)],[(0,(0,3,0)),(1.2,(0,4,0),S),(2.4,(0,3,0),S)]),
        **arms(swing(2,.6,-30,-75),swing(2,.6,30,75)),**legset(12,-12,lambda a:swing(2,.6,a,-a,0))))
    out['swim']=(.8,'loop',tr(rig=([(0,(24,0,-6)),(.4,(24,0,6),S),(.8,(24,0,-6),S)],[(0,Z),(.2,(0,1,0),S),(.6,(0,-.6,0),S),(.8,Z,S)]),
        **arms(pump(.8,-80,60),pump(.8,-80,60,phase=1)),**steps(.4,30)))
    for n in('leg_front_left','leg_front_right','leg_back_left','leg_back_right'): out['swim'][2][n]=tr(x=swing(2,.2,30 if n in('leg_front_left','leg_back_right') else -30,-30 if n in('leg_front_left','leg_back_right') else 30,0))['x']
    out['dance']=(1.2,'loop',tr(rig=(swing(1,.6,-24,24,1),[(0,Z),(.15,(1,2,0),Q),(.3,Z,IN),(.45,(1,2,0),Q),(.6,Z,IN),(.75,(-1,2,0),Q),(.9,Z,IN),(1.05,(-1,2,0),Q),(1.2,Z,IN)]),body=swing(2,.3,-9,9),
        **arms(swing(2,.3,-20,-120),swing(2,.3,120,20)),**steps(.6,18)))
    for n in('leg_front_left','leg_front_right','leg_back_left','leg_back_right'): out['dance'][2][n]=tr(x=swing(2,.3,18 if n in('leg_front_left','leg_back_right') else -18,-18 if n in('leg_front_left','leg_back_right') else 18,0))['x']
    out['dance_spin']=(1.2,'loop',tr(rig=([(0,Z),(.6,(0,180,0),S),(1.2,(0,360,0),S)],[(0,Z),(.15,(0,3,0),Q),(.3,Z,IN),(.6,Z),(.75,(0,3,0),Q),(.9,Z,IN),(1.2,Z)],[(0,ON),(.15,(.92,1.12,.92)),(.3,(1.1,.88,1.1)),(.6,ON),(.75,(.92,1.12,.92)),(.9,(1.1,.88,1.1)),(1.2,ON)]),
        **arms(swing(1,.6,-115,-60),swing(1,.6,60,115))))
    out['sing']=(1.6,'loop',tr(body=([(0,(-10,0,-5)),(.8,(-14,0,5),S),(1.6,(-10,0,-5),S)],None,[(0,ON),(.4,(1.06,.94,1.06),S),(.8,ON,S),(1.2,(.96,1.07,.96),S),(1.6,ON,S)]),
        **arms(swing(1,.8,-45,-70),swing(1,.8,70,45))))
    out['stir']=(1,'loop',tr(rig=[(0,(6,-10,0)),(.25,(9,0,0),S),(.5,(6,10,0),S),(.75,(3,0,0),S),(1,(6,-10,0),S)],
        **arms([(0,(-70,-25,0)),(.25,(-85,0,0),S),(.5,(-70,25,0),S),(.75,(-55,0,0),S),(1,(-70,-25,0),S)],[(0,(-70,-25,0)),(.25,(-85,0,0),S),(.5,(-70,25,0),S),(.75,(-55,0,0),S),(1,(-70,-25,0),S)])))
    out['pour']=(1.2,'loop',tr(rig=([(0,(16,0,-3)),(.6,(20,0,3),S),(1.2,(16,0,-3),S)],None),**arms(swing(1,.6,-75,-60,0),swing(1,.6,-75,-60,0))))
    out['knead']=(.6,'loop',tr(rig=([(0,(12,0,-4)),(.3,(12,0,4),S),(.6,(12,0,-4),S)],[(0,Z),(.15,(0,-.5,0)),(.3,Z),(.45,(0,-.5,0)),(.6,Z)]),**arms(pump(.6,-95,-35),pump(.6,-95,-35,phase=1))))
    out['fish']=(2,'loop',tr(rig=([(0,(-6,0,0)),(1,(-3,0,0),S),(2,(-6,0,0),S)],hold(2,0,-2,0)),body=(None,None,[(0,ON),(1,(1.02,.97,1.02),S),(2,ON,S)]),
        **arms(swing(1,1,-70,-62,0),swing(1,1,-70,-62,0)),**TUCK_FOR(2)))
    out['steer']=(1,'loop',tr(rig=([(0,(0,0,-3)),(.5,(0,0,3),S),(1,(0,0,-3),S)],hold(1,0,-2,0)),**arms(pump(1,-85,-55),pump(1,-85,-55,phase=1)),**TUCK_FOR(1)))
    out['sit']=(2,'loop',tr(rig=(None,hold(2,0,-2,0)),body=(None,None,[(0,ON),(1,(1.02,.97,1.02),S),(2,ON,S)]),**TUCK_FOR(2)))
    out['haul']=(.5,'loop',tr(rig=([(0,(0,0,-4)),(.25,(0,0,4),S),(.5,(0,0,-4),S)],[(0,Z),(.125,(0,.7,0)),(.25,Z),(.375,(0,.7,0)),(.5,Z)]),body=(None,None,[(0,(1.04,.93,1.04)),(.5,(1.04,.93,1.04))]),**up(.5),**steps(.5,24)))
    out['cheer']=(.6,'loop',tr(rig=(None,[(0,Z),(.15,(0,3,0),Q),(.3,Z,IN),(.6,Z)],[(0,ON),(.1,(.94,1.1,.94)),(.3,(1.08,.9,1.08)),(.6,ON,S)]),**arms(swing(2,.15,-100,-130),swing(2,.15,100,130))))
    out['guard']=(.6,'loop',tr(rig=([(0,(6,0,-3)),(.3,(6,0,3),S),(.6,(6,0,-3),S)],[(0,Z),(.15,(0,1,0),Q),(.3,Z,IN),(.45,(0,1,0),Q),(.6,Z,IN)]),**arms(pump(.6,-85,-65),pump(.6,-85,-65,phase=1)),**steps(.6,10)))
    out['flail']=(.4,'loop',tr(rig=([(0,(-8,0,-10)),(.2,(8,0,10),S),(.4,(-8,0,-10),S)],None,None),**arms(swing(2,.1,-30,-130),swing(2,.1,130,30)),**steps(.4,55)))
    out['roll']=(.5,'loop',tr(rig=([(0,Z),(.5,(360,0,0))],None),body=(None,None,[(0,(1.05,.92,1.05)),(.5,(1.05,.92,1.05))]),**arms(hold(.5,-60,0,20),hold(.5,-60,0,-20)),**TUCK_FOR(.5)))
    out['doze']=(3,'loop',tr(rig=(hold(3,0,0,82),hold(3,2,3,0)),body=(None,None,[(0,ON),(1.5,(1.05,1.03,1.05),S),(3,ON,S)]),**arms(hold(3,-40,0,0),hold(3,-40,0,0)),**legset(-20,20,lambda a:hold(3,a,0,0))))
    out['hide']=(1,'loop',tr(rig=(hold(1,14,0,0),hold(1,0,-1.6,0)),body=([(round(i*.05,2),(0,0,1.2 if i%2 else -1.2)) for i in range(20)]+[(1,(0,0,-1.2))],None,[(0,(1.08,.86,1.08)),(1,(1.08,.86,1.08))]),
        **arms(hold(1,-105,35,0),hold(1,-105,-35,0)),**TUCK_FOR(1)))
    out['march']=(.8,'loop',tr(rig=([(0,(-6,0,-4)),(.4,(-6,0,4),S),(.8,(-6,0,-4),S)],[(0,Z),(.2,(0,1.4,0),Q),(.4,Z,IN),(.6,(0,1.4,0),Q),(.8,Z,IN)]),**arms(pump(.8,-80,40),pump(.8,-80,40,phase=1)),**steps(.8,48)))
    out['climb']=(.6,'loop',tr(rig=([(0,(-10,0,-5)),(.3,(-10,0,5),S),(.6,(-10,0,-5),S)],None),**arms(pump(.6,-150,-70),pump(.6,-150,-70,phase=1)),**steps(.6,30)))
    out['balance']=(1.4,'loop',tr(rig=[(0,(0,0,-9)),(.35,(4,0,3),S),(.7,(0,0,10),S),(1.05,(-4,0,-2),S),(1.4,(0,0,-9),S)],**arms(swing(2,.35,-70,-105),swing(2,.35,105,70))))
    out['sneak']=(1.2,'loop',tr(rig=([(0,(12,0,-3)),(.6,(12,0,3),S),(1.2,(12,0,-3),S)],[(0,(0,-.4,0)),(.3,(0,.8,0),S),(.6,(0,-.4,0),S),(.9,(0,.8,0),S),(1.2,(0,-.4,0),S)]),body=(None,None,[(0,(1.05,.88,1.05)),(1.2,(1.05,.88,1.05))]),**arms(hold(1.2,-50,0,-15),hold(1.2,-50,0,15)),**steps(1.2,28)))
    # Once.
    jump=lambda t,high:[(0,Z),(t*.15,(0,-1,0),Q),(t*.5,(0,high,0),Q),(t*.85,Z,IN),(t,Z)]
    out['flip']=(.8,'once',tr(rig=([(0,Z),(.12,Z),(.66,(360,0,0),S),(.8,(360,0,0))],jump(.8,6)),**arms([(0,Z),(.15,(0,0,-90),OUT),(.6,(0,0,-90)),(.8,Z,S)],[(0,Z),(.15,(0,0,90),OUT),(.6,(0,0,90)),(.8,Z,S)])))
    out['backflip']=(.8,'once',tr(rig=([(0,Z),(.12,Z),(.66,(-360,0,0),S),(.8,(-360,0,0))],jump(.8,6)),**arms([(0,Z),(.15,(0,0,-90),OUT),(.6,(0,0,-90)),(.8,Z,S)],[(0,Z),(.15,(0,0,90),OUT),(.6,(0,0,90)),(.8,Z,S)])))
    out['twist']=(.8,'once',tr(rig=([(0,Z),(.1,Z),(.7,(0,720,0),S),(.8,(0,720,0))],jump(.8,5)),**arms([(0,Z),(.2,(0,0,-150),OUT),(.65,(0,0,-150)),(.8,Z,S)],[(0,Z),(.2,(0,0,150),OUT),(.65,(0,0,150)),(.8,Z,S)])))
    out['punch']=(.35,'once',tr(rig=([(0,Z),(.06,(-4,-12,0)),(.14,(12,20,0),OUT),(.35,Z,S)],[(0,Z),(.14,(0,0,-2.5),OUT),(.35,Z,S)]),arm_right=([(0,Z),(.06,(30,0,20)),(.14,(-95,0,0),OUT),(.35,Z,S)],[(0,Z),(.14,(0,0,-2),OUT),(.35,Z,S)])))
    out['duck']=(.45,'once',tr(rig=([(0,Z),(.12,(10,0,-12),OUT),(.3,(10,0,-12)),(.45,Z,S)],None,[(0,ON),(.12,(1.18,.55,1.18),OUT),(.3,(1.18,.55,1.18)),(.45,ON,B1)])))
    out['knocked']=(1.6,'once',tr(rig=([(0,Z),(.25,(-88,0,0),OUT),(1.1,(-88,0,0)),(1.35,Z,B1),(1.6,Z)],[(0,Z),(.12,(0,4,3),OUT),(.25,(0,3,4),IN),(1.1,(0,3,4)),(1.25,(0,4,2),Q),(1.35,Z,IN),(1.6,Z)]),
        **arms([(0,Z),(.25,(0,0,-90),OUT),(1.1,(0,0,-90)),(1.35,Z,S),(1.6,Z)],[(0,Z),(.25,(0,0,90),OUT),(1.1,(0,0,90)),(1.35,Z,S),(1.6,Z)]),
        **legset(30,-30,lambda a:[(0,Z),(.25,(a,0,0)),(.45,(-a,0,0),S),(.65,(a,0,0),S),(.85,(-a,0,0),S),(1.1,(a,0,0),S),(1.35,Z,S),(1.6,Z)])))
    out['bow']=(1.1,'once',tr(rig=[(0,Z),(.35,(38,0,0),OUT),(.75,(38,0,0)),(1.1,Z,S)],arm_left=[(0,Z),(.35,(0,0,-80),OUT),(.75,(0,0,-80)),(1.1,Z,S)],arm_right=[(0,Z),(.35,(-60,-40,0),OUT),(.75,(-60,-40,0)),(1.1,Z,S)]))
    out['throw']=(.6,'once',tr(rig=([(0,Z),(.2,(-14,-10,0),OUT),(.34,(18,8,0),IN),(.6,Z,S)],[(0,Z),(.34,(0,1.5,-1),Q),(.45,Z,IN),(.6,Z)]),**arms([(0,Z),(.2,(-150,0,0),OUT),(.34,(-50,0,0),IN),(.6,Z,S)],[(0,Z),(.2,(-150,0,0),OUT),(.34,(-50,0,0),IN),(.6,Z,S)])))
    out['heave']=(.8,'once',tr(rig=([(0,Z),(.15,(14,0,0),OUT),(.45,(-26,0,0),B1),(.8,Z,S)],[(0,Z),(.45,(0,0,2),OUT),(.8,Z,S)]),**arms([(0,(-60,0,0)),(.15,(-40,0,0)),(.45,(-140,0,0),OUT),(.8,Z,S)],[(0,(-60,0,0)),(.15,(-40,0,0)),(.45,(-140,0,0),OUT),(.8,Z,S)])))
    out['whistle']=(.8,'once',tr(body=([(0,Z),(.2,(-10,0,0),OUT),(.3,(6,0,0)),(.6,(6,0,0)),(.8,Z,S)],None,[(0,ON),(.2,(1.15,1.08,1.15),OUT),(.6,(.93,.97,.93),S),(.8,ON,S)]),arm_right=[(0,Z),(.2,(-120,-40,0),OUT),(.6,(-120,-40,0)),(.8,Z,S)],arm_left=[(0,Z),(.25,(0,0,-120),OUT),(.6,(0,0,-120)),(.8,Z,S)]))
    out['shake']=(.8,'once',tr(body=[(0,Z)]+shake(.05,.7,(0,26,8))[1:]+[(.8,Z)],**arms([(0,Z)]+shake(.05,.7,(0,0,45))[1:]+[(.8,Z)],[(0,Z)]+shake(.05,.7,(0,0,45))[1:]+[(.8,Z)])))
    out['clap']=(1.2,'once',tr(**arms([(0,Z)]+[(round(.1+i*.1,2),(-85,30 if i%2 else -20,0)) for i in range(10)]+[(1.2,Z,S)],[(0,Z)]+[(round(.1+i*.1,2),(-85,-30 if i%2 else 20,0)) for i in range(10)]+[(1.2,Z,S)]),rig=(None,[(0,Z)]+[(round(.1+i*.1,2),(0,.6 if i%2 else 0,0)) for i in range(10)]+[(1.2,Z)])))
    out['laugh']=(1.2,'once',tr(rig=([(0,Z),(.2,(-16,0,0),OUT),(1,(-16,0,0)),(1.2,Z,S)],[(0,Z)]+[(round(.1+i*.1,2),(0,1 if i%2 else 0,0)) for i in range(10)]+[(1.2,Z)]),**arms(hold(1.2,-60,25,0),hold(1.2,-60,-25,0))))
    out['trip']=(1.3,'once',tr(rig=([(0,Z),(.2,(80,0,0),IN),(.9,(80,0,0)),(1.1,Z,B1),(1.3,Z)],[(0,Z),(.1,(0,2,-1),Q),(.2,(0,1.5,-3),IN),(.9,(0,1.5,-3)),(1.1,Z,Q),(1.3,Z)],[(0,ON),(.2,ON),(.26,(1.15,1.15,.75)),(.45,ON,B1),(1.3,ON)]),
        **arms([(0,Z),(.15,(0,0,-110)),(.9,(0,0,-110)),(1.1,Z,S),(1.3,Z)],[(0,Z),(.15,(0,0,110)),(.9,(0,0,110)),(1.1,Z,S),(1.3,Z)])))
    out['point']=(1,'once',tr(rig=[(0,Z),(.15,(6,-8,0),OUT),(.8,(6,-8,0)),(1,Z,S)],arm_right=([(0,Z),(.15,(-90,0,0),B1),(.8,(-90,0,0)),(1,Z,S)],[(0,Z),(.15,(0,0,-1.5),B1),(.8,(0,0,-1.5)),(1,Z,S)])))
    out['shrug']=(.9,'once',tr(body=[(0,Z),(.2,(0,0,8),OUT),(.65,(0,0,8)),(.9,Z,S)],**arms([(0,Z),(.2,(-30,0,-70),OUT),(.65,(-30,0,-70)),(.9,Z,S)],[(0,Z),(.2,(-30,0,70),OUT),(.65,(-30,0,70)),(.9,Z,S)])))
    out['gulp']=(.7,'once',tr(body=([(0,Z),(.15,(-14,0,0),OUT),(.35,(8,0,0),IN),(.7,Z,S)],None,[(0,ON),(.15,(1.12,1.12,1.12),OUT),(.35,(1.2,.82,1.2)),(.5,(.94,1.08,.94)),(.7,ON,B1)])))
    return {n:(length,loop,{b:facing(b,c) for b,c in tracks.items()}) for n,(length,loop,tracks) in out.items()}
def facing(bone,channels):
    """Above, 20 about x leans forwards, and an arm at -90 points forwards and at -115 up. The model leans forwards at -20, and an arm is a stub that points
    to its side: it swings forwards about y and up about z."""
    if bone not in('rig','body','arm_left','arm_right') or 'rotation' not in channels: return channels
    side=-1 if bone=='arm_left' else 1
    def turn(x,y,z):
        if not bone.startswith('arm'): return (-x,y,z)
        return (0,y,z+side*115) if x<=-100 else (0,y-side*x,z)
    return {**channels,'rotation':[(t,turn(*v),*e) for t,v,*e in channels['rotation']]}
def TUCK_FOR(t): return {n:([(0,(x,0,0)),(t,(x,0,0))],[(0,(0,1,0)),(t,(0,1,0))]) for n,x in (('leg_front_left',-80),('leg_front_right',-80),('leg_back_left',60),('leg_back_right',60))}

def geo(name,bones,box,size):
    out=[]
    for b in bones:
        o={'name':b.n}
        if b.p: o['parent']=b.p
        o['pivot']=[num(-b.piv[0] or 0),num(b.piv[1]),num(b.piv[2])]
        r=getattr(b,'rot',None)
        if r: o['rotation']=[num(-r[0] or 0),num(-r[1] or 0),num(r[2])]
        if b.c: o['cubes']=[{'origin':[num(-(c.o[0]+c.sz[0]) or 0),num(c.o[1]),num(c.o[2])],'size':[num(v) for v in c.sz],'uv':list(c.uv),**({'inflate':c.grow} if c.grow else {})} for c in b.c]
        out.append(o)
    w,hh,off=box
    return {'format_version':'1.12.0','minecraft:geometry':[{'description':{'identifier':'geometry.'+name,'texture_width':size[0],'texture_height':size[1],
        'visible_bounds_width':w,'visible_bounds_height':hh,'visible_bounds_offset':[0,off,0]},'bones':out}]}
SIGN={'rotation':(-1,-1,1),'position':(-1,1,1),'scale':(1,1,1)}
def animations(anims):
    out={}
    for an,(length,loop,tracks) in anims.items():
        a=out[an]={**({'loop':True} if loop=='loop' else {'loop':'hold_on_last_frame'} if loop=='hold' else {}),'animation_length':num(length),'bones':{}}
        for bone,chans in tracks.items():
            o=a['bones'][bone]={}
            for ch,keys in chans.items():
                o[ch]={str(float(num(t))):{'vector':[num(v*s or 0) for v,s in zip(vec,SIGN[ch])],**({'easing':e[0]} if e else {}),**({'easingArgs':[1]} if e and e[0]=='easeOutBack' else {})} for t,vec,*e in keys}
    return {'format_version':'1.8.0','animations':out,'geckolib_format_version':2}

def check():
    import crew_models as c
    build,an,box=c.MODELS['token']; bones=build(); c.layout(bones)
    for mine,file in ((geo('token',bones,box,(64,64)),'geo/entity/token.geo.json'),(animations(an()),'animations/entity/token.animation.json')):
        theirs=json.loads((ASSETS/file).read_text())
        def diff(a,b,at=''):
            if isinstance(a,dict) and isinstance(b,dict): return [d for k in {**a,**b} for d in (diff(a[k],b[k],f'{at}/{k}') if k in a and k in b else [f'{at}/{k} only in '+('mine' if k in a else 'theirs')])]
            if isinstance(a,list) and isinstance(b,list) and len(a)==len(b): return [d for i,(x,y) in enumerate(zip(a,b)) for d in diff(x,y,f'{at}[{i}]')]
            return [] if a==b else [f'{at}: {a} / {b}']
        print(file,diff(mine,theirs)[:12] or 'the same')
# ---- The things they turn into (docs/SUBAGENTS.md §2b), each a model of its own with its origin at the bottom middle. --------
def P(n,parent,pivot,*cubes,rot=None):
    bone=Bone(n,parent,pivot,cubes); bone.rot=rot; return bone
def top(): return [P('root',None,Z)]
def flat(x,y,z,w,hh,colour):
    """A small square of one colour just in front of z."""
    def fill(im):
        for i in range(im.size[0]):
            for j in range(im.size[1]): im.putpixel((i,j),h(colour))
    return Cube((x,y,z-.05),(w,hh,0),'black',{'north':fill},['north'])
def rocket(skin):
    return top()+[P('rig','root',Z,Cube((-1,1,-3),(2,2,5),'skin',{f:wear_skin(skin,f) for f in('up','down','east','west')}),Cube((-1,1,-5),(2,2,2),'red'),Cube((-2,1,1),(4,2,1),'red'),Cube((-1,0,1),(2,4,1),'red'),Cube((-1,1,2),(2,2,2),'paleyellow'))]
def cloud(skin):
    return top()+[P('rig','root',Z),P('cloud','rig',(0,9,0),
        Cube((-12,2,-7),(24,12,14),'cloud'),Cube((-17,3,-5),(8,8,10),'cloud'),Cube((9,3,-5),(8,8,10),'cloud'),Cube((-9,11,-5),(12,8,11),'cloud'),Cube((2,11,-4),(9,6,9),'cloud'),
        Cube((-10,0,-5),(20,3,10),'clouddark'),head(skin,-7,3,-9,14,10,2))]
def fireball(skin):
    def swirl(im):
        W,H=im.size
        for y in range(H):
            for x in range(W):
                t=math.hypot(x+.5-W/2,y+.5-H/2)-math.atan2(y+.5-H/2,x+.5-W/2)*2.4
                im.putpixel((x,y),h('FFF6D0') if t%7.5<2 else h('FFE27A') if t%7.5<3.8 else h('F5C531'))
    all6={f:swirl for f in('up','down','north','south','east','west')}
    # Whoever rides it sees it from behind: the back of its head is there, in the same pale rim.
    def back_of_head(im):
        W,H=im.size; im.paste(coat(skin,W,H,'back'),(0,0))
        for x in range(W): im.putpixel((x,0),h('FFF6D0')); im.putpixel((x,H-1),h('FFF6D0'))
        for y in range(H): im.putpixel((0,y),h('FFF6D0')); im.putpixel((W-1,y),h('FFF6D0'))
    ball=[Cube((-8,2,-8),(16,16,16),'gold',all6),head(skin,-6,4,-10,12,12,2,'FFF6D0'),Cube((-6,4,8),(12,12,2),'skin',{**all6,'south':back_of_head}),
          Cube((-10,4,-6),(2,12,12),'gold',all6),Cube((8,4,-6),(2,12,12),'gold',all6),Cube((-6,18,-6),(12,2,12),'gold',all6),Cube((-6,0,-6),(12,2,12),'gold',all6)]
    return top()+[P('rig','root',Z),P('ball','rig',(0,10,0),*ball),
        P('horns','ball',(0,18,-4),Cube((-7,19,-6),(3,4,3),'cream'),Cube((4,19,-6),(3,4,3),'cream')),
        P('embers','rig',(0,10,0),Cube((-14,9,-1),(3,3,3),'gold'),Cube((11,11,0),(3,3,3),'cream'),Cube((-1,22,3),(2,2,2),'cream'),Cube((-6,3,11),(4,4,4),'gold'),Cube((3,11,12),(3,3,3),'cream'),Cube((-1,8,16),(2,2,2),'gold'))]
def black_hole(skin):
    def core(im):
        W,H=im.size
        for y in range(H):
            for x in range(W): im.putpixel((x,y),h('5A1F45') if x in(0,W-1) or y in(0,H-1) else h('0B0A0F') if (x*3+y*5)%17 else h('2E1A3A'))
    all6={f:core for f in('up','down','north','south','east','west')}
    ball=[Cube((-7,3,-7),(14,14,14),'black',all6),Cube((-5,5,-9),(10,10,2),'black',all6),Cube((-5,5,7),(10,10,2),'black',all6),Cube((-9,5,-5),(2,10,10),'black',all6),
          Cube((7,5,-5),(2,10,10),'black',all6),Cube((-5,17,-5),(10,2,10),'black',all6),Cube((-5,1,-5),(10,2,10),'black',all6),
          head(skin,-4,6,-10,8,7,1,'F47FB7')]
    def halo(im): radial(im,lambda r,a,x,y: None if r>1 or r<.62 else h('FFB3D6') if r>.9 else h('F47FB7') if r>.8 else h('0B0A0F'))
    rim=[Cube((-12,-2,0),(24,24,0),'pink',{'north':halo,'south':halo},['north','south']),Cube((0,-2,-12),(0,24,24),'pink',{'east':halo,'west':halo},['east','west'])]
    ring=[Cube((-15,9,-15),(30,1,3),'pink'),Cube((-15,9,12),(30,1,3),'pink'),Cube((-15,9,-12),(3,1,24),'pink'),Cube((12,9,-12),(3,1,24),'pink')]
    return top()+[P('rig','root',Z),P('ball','rig',(0,10,0),*ball),P('halo','rig',(0,10,0),*rim),P('tilt','rig',(0,10,0),rot=(14,0,-16)),P('ring','tilt',(0,10,0),*ring),
        P('dust','rig',(0,10,0),Cube((-13,14,-4),(2,2,2),'pink'),Cube((11,4,5),(2,2,2),'pink'),Cube((5,18,9),(1,1,1),'ivory'),Cube((-9,2,8),(1,1,1),'ivory'))]
def vending(skin):
    def front(im):
        W,H=im.size
        for y in range(H):
            for x in range(W): im.putpixel((x,y),h('7FDDB8'))
        for x in range(W): im.putpixel((x,0),h('BDF5DE')); im.putpixel((x,H-1),h('3F8F74'))
        # The shelves in the window and the slot below. The face up top is the pet's own head.
        for y in range(9,23):
            for x in range(2,11): im.putpixel((x,y),h('1B2B2A'))
        for row in(10,15,19):
            for x in(3,6,9):
                for dy in range(3): im.putpixel((x,row+dy),h('C3CCD4') if dy==0 else h('F47FB7') if x==6 else h('F4F1EA') if x==3 else h('BDF5DE'))
        for y in range(10,19): im.putpixel((13,y),h('F4F1EA') if y%3 else h('1B2B2A'))
        for y in range(24,28):
            for x in range(3,13): im.putpixel((x,y),h('17332B'))
    def stripes(im):
        band=coat(skin,im.size[0],3,'stripe')
        for x in range(im.size[0]):
            for y in(4,5,6): im.putpixel((x,y),band.getpixel((x,y-4)))
    return top()+[P('rig','root',Z),P('machine','rig',Z,Cube((-8,1,-7),(16,30,14),'mint',{'north':front,'east':stripes,'west':stripes}),
        Cube((-8,31,-7),(16,2,14),'dmint'),head(skin,-6,23,-8,12,8,1),Cube((-7,0,-6),(3,1,3),'black'),Cube((4,0,-6),(3,1,3),'black'),Cube((-7,0,3),(3,1,3),'black'),Cube((4,0,3),(3,1,3),'black'))]
def can(skin):
    def label(im):
        band=coat(skin,*im.size,'label')
        for x in range(im.size[0]):
            for y in range(im.size[1]): im.putpixel((x,y),band.getpixel((x,y)) if y in(1,4) else h('7FDDB8'))
    def front(im):
        big_face(skin)(im)
        for x in range(im.size[0]): im.putpixel((x,0),h('7FDDB8')); im.putpixel((x,im.size[1]-1),h('7FDDB8'))
    return top()+[P('rig','root',Z),P('can','rig',(0,4,0),Cube((-3,1,-3),(6,6,6),'mint',{'north':front,'south':label,'east':label,'west':label}),
        Cube((-2,7,-2),(4,1,4),'silver'),Cube((-2,0,-2),(4,1,4),'silver'),Cube((-1,8,-1),(2,1,1),'steel'))]
def saw(skin):
    def cap(im): radial(im,lambda r,a,x,y: h('4A4F57') if r<.45 else h('9BA3AB'))
    blades=[Cube((-11,y,-11),(22,0,22),'silver',{'up':blade,'down':blade},['up','down']) for y in(1.75,4.25)]
    # Something to see of it from the side, where the flat blade is nothing.
    body_=[Cube((-8,2,-4),(16,2,8),'steel'),Cube((-4,2,-8),(8,2,4),'steel'),Cube((-4,2,4),(8,2,4),'steel')]
    return top()+[P('rig','root',Z),P('disc','rig',(0,3,0),*blades,*body_,Cube((-4,0,-4),(8,7,8),'skin',{**{f:big_face(skin) for f in('north','south','east','west')},'up':cap}))]
def shield(skin):
    def hexes(im):
        W,H=im.size; cx,cy=W/2,H/2
        rim=coat(skin,W,H,'rim')
        # A hexagon with its points to the sides, out of cells; the cells are holes, so that the hit is seen coming.
        centres=[(c*6,r*6+(3 if c%2 else 0)) for c in range(-3,4) for r in range(-3,4)]
        for y in range(H):
            for x in range(W):
                px,py=x+.5-cx,y+.5-cy; f=max(abs(px)/(W/2)+abs(py)/(H/2)*.5,abs(py)/(H/2))
                d=sorted(math.hypot(px-a,py-b) for a,b in centres)
                col=None
                if f<=1: col=rim.getpixel((x,y)) if f>.84 else h('2C9C96') if f>.74 else (h('55C4BC') if d[1]-d[0]<1.1 else None)
                im.putpixel((x,y),col or CLEAR)
    return top()+[P('rig','root',Z),P('pane','rig',(0,13,0),Cube((-9,5,0),(18,16,0),'teal',{'north':hexes,'south':hexes},['north','south']))]
def flower(skin):
    def petal(im):
        heart=coat(skin,*im.size,'heart')
        W,H=im.size
        for y in range(H):
            for x in range(W):
                dx=abs(x+.5-W/2)/(W/2); t=y/H
                wide=1.0 if .2<t<.65 else .35+t*3.2 if t<=.2 else 1-(t-.65)*1.6
                col=None if dx>wide else h('FFB3D6') if dx>wide-.25 or y<2 else h('F47FB7') if dx>.3 or t>.75 else heart.getpixel((x,y))
                im.putpixel((x,y),col or CLEAR)
    B=top()+[P('rig','root',Z),P('base','rig',Z,Cube((-7,0,-7),(14,1,14),'leaf'),Cube((-15,0,-3),(8,1,6),'leaf'),Cube((7,0,-3),(8,1,6),'leaf'),Cube((-3,0,7),(6,1,8),'leaf'))]
    # Petals stand round the middle, where the pet sits, and fall wide open so that it is seen.
    for n,(x,z,ry,w,hh,lean) in enumerate(PETALS):
        B.append(P(f'turn_{n+1}','rig',(x,1,z),rot=(0,ry,0)))
        B.append(P(f'petal_{n+1}',f'turn_{n+1}',(x,1,z),Cube((x-w/2,1,z),(w,hh,0),'pink',{'north':petal,'south':petal},['north','south']),rot=(lean,0,0)))
    return B
# Where each petal stands, which way it faces, how wide and tall it is, and how far it falls outward.
PETALS=tuple((round(7*math.sin(math.radians(a)),2),round(7*math.cos(math.radians(a)),2),a,12,28,28) for a in range(0,360,60))

def turn(length,axis,sign=1):
    v=lambda a:tuple(a*sign if i==axis else 0 for i in range(3))
    return [(length*i/4,v(90*i)) for i in range(5)]
def prop_anims(name):
    loop=lambda length,**b:(length,'loop',tr(**b))
    pulse=lambda length,by:(None,None,[(0,ON),(length/2,(by,by,by),S),(length,ON,S)])
    if name=='subagent_rocket': return {}
    if name=='subagent_cloud': return {'idle':loop(2,cloud=(None,[(0,Z),(1,(0,2,0),S),(2,Z,S)],[(0,ON),(1,(1.05,.96,1.04),S),(2,ON,S)]))}
    if name=='subagent_fireball': return {'idle':loop(.8,embers=turn(.8,2),ball=pulse(.8,1.06),horns=[(0,Z),(.4,(8,0,0),S),(.8,Z,S)])}
    if name=='subagent_black_hole': return {'idle':loop(1,ring=turn(1,1),dust=turn(1,1,-1),ball=pulse(1,.92))}
    # The game spins the saw; this only makes it hum.
    if name=='subagent_saw': return {'idle':loop(.2,disc=pulse(.2,1.05))}
    if name=='subagent_shield': return {'idle':loop(1,pane=pulse(1,1.04))}
    if name=='subagent_vending': return {'idle':loop(2,machine=(None,None,[(0,ON),(1,(1.015,.99,1.015),S),(2,ON,S)]))}
    if name=='subagent_can': return {'idle':loop(1.6,can=[(0,(0,0,-4)),(.8,(0,0,4),S),(1.6,(0,0,-4),S)])}
    # The flower: "spawn" opens it from a bud, "idle" sways. An animation turns a petal on top of its own lean.
    idle={f'petal_{i}':[(0,Z),(1.2,(-5,0,0),S),(2.4,Z,S)] for i in range(1,len(PETALS)+1)}
    spawn={f'petal_{i+1}':([(0,(-p[5]-14,0,0)),(.25,(-p[5]-14,0,0)),(.8,Z,B1),(1,Z)],None,[(0,(.3,.1,1)),(.3,(.7,.9,1),OUT),(.8,ON,B1),(1,ON)]) for i,p in enumerate(PETALS)}
    return {'idle':loop(2.4,**idle),'spawn':(1,'once',tr(base=(None,None,[(0,(.2,.2,.2)),(.3,ON,B1),(1,ON)]),**spawn))}
PROPS={'subagent_rocket':(rocket,[1,1,.25]),'subagent_cloud':(cloud,[3,2,.6]),'subagent_fireball':(fireball,[3,2,.7]),'subagent_black_hole':(black_hole,[3,2,.6]),
    'subagent_vending':(vending,[2,3,1]),'subagent_can':(can,[1,1,.25]),'subagent_saw':(saw,[2,2,.7]),'subagent_shield':(shield,[2,2,.75]),'subagent_flower':(flower,[3,3,1])}

# ---- The badge of each kind, on the corner of its face beside the hotbar -------------------------------------------------
BADGES={
 'fork':('A8D83A',['#...#...#','#...#...#','##..#..##','.##.#.##.','..#####..','....#....','....#....']),
 'rocket':('E0434C',['....#....','...###...','...#.#...','...###...','..#####..','.##.#.##.','...#.#...']),
 'storm':('F4E37E',['.....##..','....##...','...##....','..######.','.....##..','....##...','...#.....']),
 'dragon':('F5C531',['#.......#','##.....##','.##...##.','..#####..','.##.#.##.','.#######.','..#.#.#..']),
 'black_hole':('F47FB7',['...###...','..#...#..','.#.....##','###...###','##.....#.','..#...#..','...###...']),
 'delivery':('7FDDB8',['.#######.','.#.....#.','.#######.','.#.#.#.#.','.#######.','.#.....#.','.#######.']),
 'sawblade':('E3E9EE',['...#.#...','.#######.','..##.##..','###...###','..##.##..','.#######.','...#.#...']),
 'parry':('55C4BC',['.#######.','.#..#..#.','.#..#..#.','.#######.','..#.#.#..','...###...','....#....']),
 'sprout':('F47FB7',['..#.#.#..','..#####..','...###...','....+....','.++.+.++.','..+++++..','....+....']),
 'search':('F5B936',['.#.....#.','#..###..#','#.#...#.#','#.#.#.#.#','...###...','....#....','...###...'])}
def badges():
    d=ASSETS/'textures/gui/subagent'; d.mkdir(parents=True,exist_ok=True)
    for kind,(colour,rows) in BADGES.items():
        im=Image.new('RGBA',(11,9))
        on={(x+1,y+1):h('5C9E3F') if ch=='+' else h(colour) for y,r in enumerate(rows) for x,ch in enumerate(r) if ch in '#+'}
        for x,y in on:
            for dx in(-1,0,1):
                for dy in(-1,0,1): im.putpixel((x+dx,y+dy),h('17151C'))
        for at,c in on.items(): im.putpixel(at,c)
        im.save(d/f'{kind}.png')

# ---- Places on a texture. Boxes with the same size, stuff and paint share one. -------------------------------------------
def layout(bones,size,pinned=()):
    """crew_models' layout, with some cubes put where something else expects them."""
    WW,HH=size; used=[[False]*WW for _ in range(HH)]; seen={}
    def key(c): return (tuple(c.sz),c.mat,tuple(sorted((f,id(p)) for f,p in c.paint.items())),tuple(c.faces) if c.faces is not None else None)
    def box(c):
        w,hh,d=c.sz; return min(2*(w+d)+1,WW),hh+d+1
    def take(c,x,y):
        W,H=box(c)
        for j in range(H):
            for i in range(W):
                if y+j<HH: used[y+j][x+i]=True
        c.uv=seen[key(c)]=(x,y)
    for c,at in pinned: take(c,*at)
    for c in sorted((c for b in bones for c in b.c if not any(c is p for p,_ in pinned)),key=lambda c:(-box(c)[1],-box(c)[0])):
        if key(c) in seen: c.uv=seen[key(c)]; continue
        W,H=box(c)
        take(c,*next((x,y) for y in range(HH-H+1) for x in range(WW-W+1) if not any(used[y+j][x+i] for j in range(H) for i in range(W))))
def paint_on(bones,size):
    tex=Image.new('RGBA',size)
    for b in bones:
        for c in b.c:
            for f,(x,y,w,k) in places(c).items():
                if w and k and (c.faces is None or f in c.faces): tex.paste(face_img(c,f),(x,y))
    return tex
def fit(bones):
    for size in ((32,32),(64,32),(64,64),(128,64),(128,128),(256,128),(256,256)):
        try: layout(bones,size); return size
        except (StopIteration,IndexError): pass
    raise SystemExit('too big for a texture')
def with_turns(model,bones):
    """bbmodel() writes every group unturned."""
    turned={b.n:list(b.rot) for b in bones if getattr(b,'rot',None)}
    for g in model['groups']:
        if g['name'] in turned: g['rotation']=turned[g['name']]
    return model
def write(name,bones,an,box,tex,size):
    (ROOT/f'art/models/{name}.bbmodel').write_text(json.dumps(with_turns(bbmodel(name,bones,an,box,(tex,),size),bones)),newline='\n')
    (ASSETS/f'geo/entity/{name}.geo.json').write_text(json.dumps(geo(name,bones,box,size),indent='\t')+'\n',newline='\n')
    (ASSETS/f'animations/entity/{name}.animation.json').write_text(json.dumps(animations(an),indent='\t')+'\n',newline='\n')
def skin_of(skin):
    """The stuff the pet is made of, from now on."""
    b,l,d,f=SKINS[skin]; m('skin',b,l,d); m('feet',f,f,f)
def pet(skin):
    """The model in one skin, laid out and painted."""
    bones=subagent(skin); body=next(b for b in bones if b.n=='body').c[0]
    layout(bones,SIZE,((body,BODY_UV),)); return bones,paint_on(bones,SIZE)
def main():
    for name,(build,box) in PROPS.items():
        folder=ASSETS/'textures/entity/subagent'/name.removeprefix('subagent_'); folder.mkdir(parents=True,exist_ok=True)
        for skin in SKINS:
            skin_of(skin); bones=build(skin); size=fit(bones); tex=paint_on(bones,size)
            tex.save(folder/f'{skin}.png',optimize=True)
            if skin=='clay': write(name,bones,prop_anims(name),box,tex,size)
    badges()
    (ASSETS/'textures/entity/subagent').mkdir(parents=True,exist_ok=True); box=[3,3,1]
    for skin in SKINS:
        bones,tex=pet(skin)
        tex.save(ASSETS/f'textures/entity/subagent/{skin}.png')
        if skin=='clay': write('subagent',bones,anims(),box,tex,SIZE)
if __name__=='__main__': check() if '--check' in sys.argv else main()
