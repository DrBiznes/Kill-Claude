"""The false Claude at the card table (docs/FINALE.md 2a and 6).

    python3 art/scripts/false_claude.py      needs Pillow

8 pixels to a block like Mecha Grok, 72 high. He sits; the table is the yard. From in front he is Claude. From the side one sees that
the face is a plate on a rubber band. The masks lie one behind the other: code hides mask_1 to show mask_2, then mask_2 to show mask_3.
"""
from mecha_kit import *

tones('skin','BE6B4C','CF8262','96503A','C8775A','96503A')
tones('coat','A9543C','C26B4E','7E3B2A','B56046','7E3B2A')
tones('shirt','EFE6D4','FBF6EA','CDBFA6','F5EEDF','CDBFA6')
tones('trousers','43455A','565970','2F3142','4B4E63','2F3142')
tones('felt','2F6B52','3F8567','1F4B39','38775C','1F4B39')
K={'#':S1,'m':h('5E2A20'),'w':WHITE,'d':h('96503A'),'l':h('CF8262'),'g':h('585B63'),'c':COLD,'b':h('D98A6C')}
#      32 wide, 30 high. One: him, nearly. Two: too glad. Three: it slips, and something cold looks out.
def rows(f): return [''.join(r) for r in f]
def canvas(): return [['.']*32 for _ in range(30)]
def put(c,x,y,w,k,ch):
    for j in range(y,y+k):
        for i in range(x,x+w): c[j][i]=ch
    return c
def mask1():
    c=canvas(); put(c,8,10,4,7,'#'); put(c,20,10,4,7,'#'); put(c,12,21,8,3,'m'); put(c,11,20,1,2,'m'); put(c,20,20,1,2,'m'); return rows(c)
def mask2():
    c=canvas(); put(c,7,9,5,8,'#'); put(c,20,9,5,8,'#'); put(c,8,10,1,2,'w'); put(c,21,10,1,2,'w'); put(c,5,18,2,2,'m'); put(c,25,18,2,2,'m'); put(c,6,20,20,5,'m'); put(c,8,20,16,2,'w')
    for x in range(10,24,3): put(c,x,20,1,2,'d')
    put(c,3,18,2,3,'b'); put(c,27,18,2,3,'b'); return rows(c)
def mask3():
    c=canvas(); put(c,6,9,6,8,'#'); put(c,20,7,7,11,'#'); put(c,22,10,3,5,'c'); put(c,7,14,3,2,'w'); put(c,4,19,24,7,'m'); put(c,5,20,22,2,'w'); put(c,5,24,22,1,'w')
    for x in range(8,27,3): put(c,x,20,1,2,'d'); put(c,x,24,1,1,'d')
    put(c,5,6,7,1,'d'); put(c,20,4,8,1,'d')
    for x,y in((15,0),(15,1),(16,2),(16,3),(15,4),(14,5),(14,6),(15,7),(16,8),(16,9),(17,10),(16,11),(15,12),(15,13),(14,14),(15,15),(16,16),(16,17),(15,18)): put(c,x,y,1,1,'#')
    return rows(c)
def skin(im):
    b,l,d,_,_=MAT['skin']; W,H=im.size
    for y in range(H):
        for x in range(W): im.putpixel((x,y),shade(b,1+(noise(x//4,y//4,6)-48)/900))
    for x in range(W): im.putpixel((x,0),l); im.putpixel((x,H-1),d)
def pic(r,x0=0):
    def f(im): skin(im); grid(im,0,0,[q[x0:x0+im.size[0]] for q in r],K)
    return f
def cloth(mat,seed=1,fold=9):
    b,l,d,_,_=MAT[mat]
    def f(im):
        W,H=im.size
        for y in range(H):
            for x in range(W): im.putpixel((x,y),shade(d if x%fold==fold-1 and noise(x,y//7,seed)<60 else b,1+(noise(x//2,y//3,seed)-48)/1000))
        for x in range(W): im.putpixel((x,H-1),d)
    return f
def back_of_card(im):
    W,H=im.size; im.paste(WHITE,(0,0,W,H)); im.paste(MAT['skin'][0],(1,1,W-1,H-1))
    for y in range(2,H-2):
        for x in range(2,W-2):
            if (x+y)%3==0: im.putpixel((x,y),MAT['skin'][1])
def face_of_card(im):
    W,H=im.size; im.paste(WHITE,(0,0,W,H)); im.paste(h('9A3A2E'),(1,1,3,3)); im.paste(h('9A3A2E'),(W-3,H-3,W-1,H-1)); im.paste(MAT['concrete'][0],(W//2-2,H//2-2,W//2+2,H//2+2))
def hand(n,s):
    """Detached, palm down, fingers ahead. Six of them, like everything he copied."""
    X=lambda a,w: a if s>0 else -a-w; Sk=same(skin); c=26
    out=[Cube((X(c-9,18),18,-52),(18,6,16),'skin',Sk),Cube((X(c-8,16),17,-37),(16,8,5),'shirt',same(cloth('shirt',2))),Cube((X(c-9,18),16,-33),(18,10,6),'coat',same(cloth('coat',3)))]
    return Bone(n,'root',(c*s,20,-36),out),Bone(n+'_fingers',n,(c*s,21,-51),[Cube((X(c-9+3.2*i,2),18.5,-60+(abs(i-2.5)>2)),(2,4,9),'skin',Sk) for i in range(6)]),Bone(n+'_thumb',n,(X(c-9,0),20,-46),[Cube((X(c-13,5),18.4,-49),(5,4,4),'skin',Sk)])
def man():
    X=lambda s,a,w: a if s>0 else -a-w
    pair=lambda f:[c for s in(-1,1) for c in f(s)]
    CT,SH,TR=(same(cloth(m,i+1)) for i,m in enumerate(('coat','shirt','trousers'))); SL=same(slab)
    def front(im):
        cloth('shirt',2)(im); W,H=im.size
        for y in range(6,H-2,6): im.paste(MAT['shirt'][2],(W//2-1,y,W//2+1,y+2))
        im.paste(MAT['coat'][0],(0,0,5,H)); im.paste(MAT['coat'][0],(W-5,0,W,H)); im.paste(MAT['coat'][2],(5,0,6,H)); im.paste(MAT['coat'][2],(W-6,0,W-5,H))
    chair=[Cube((-19,2,14),(38,58,5),'concrete',{**SL,'south':paper_on(slab,15,12)}),Cube((-22,56,13),(44,6,7),'plate',PANEL),Cube((-20,0,-14),(40,5,30),'concrete',SL),*pair(lambda s:[Cube((X(s,18,5),5,-14),(5,12,30),'plate',PANEL)])]
    legs=pair(lambda s:[Cube((X(s,3,13),5,-26),(13,11,34),'trousers',TR),Cube((X(s,4,11),0,-30),(11,14,10),'trousers',TR),Cube((X(s,3.5,12),0,-35),(12,5,15),'beam',same(boards('beam',True,3)))])
    torso=[Cube((-15,14,-9),(30,22,20),'coat',{**CT,'north':front}),*pair(lambda s:[Cube((X(s,13,9),28,-7),(9,9,16),'coat',CT),Cube((X(s,21,2),29,-4),(2,6,10),'dark')]),Cube((-9,35,-8),(18,4,16),'shirt',SH),*pair(lambda s:[Cube((X(s,1,9),32,-10.4),(9,5,2),'shirt',SH)])]
    # What is behind the face: a gray block with a lamp in it. The band goes round it.
    def grille(im): slab(im); W,H=im.size; [im.paste(MAT['steel'][0],(4,y,W-4,y+1)) for y in range(H-10,H-3,2)]
    def dome(im): im.paste(CLEAR,(0,0,*im.size)); [im.putpixel((x,y),COLD if q<5 else MAT['steel'][1]) for x in range(14) for y in range(14) for q in[math.hypot(x-6.5,y-6.5)] if q<7]
    skull=[Cube((-15,39,-12),(30,29,26),'concrete',{**{k:slab for k in ALL},'north':grille}),Cube((-13,68,-10),(26,3,22),'concrete',SL),Cube((-16,54,-13),(32,2,28),'ink'),*pair(lambda s:[Cube((X(s,15,2),50,-3),(2,9,9),'plate',PANEL)]),Cube((-7,50,-12.2),(14,14,0),'dark',{'north':dome},['north'])]
    edge=same(skin); half=lambda x0,w:{**edge,'north':pic(mask3(),32-(x0+w+16)),'south':fill(MAT['skin'][2])}
    masks=[Bone(f'mask_{i+1}','mask',(0,54,-16),[Cube((-16,39,z),(32,30,2),'skin',{**edge,'north':pic(f()),'south':fill(MAT['skin'][2])})]) for i,(f,z) in enumerate(((mask1,-18.6),(mask2,-18.3),(mask3,-18)))]
    card=lambda n,x,z: Bone(n,'root',(x,1,z),[Cube((x-7,.4,z-10),(14,1,20),'cream',{**same(fill(WHITE)),'up':face_of_card,'down':back_of_card})])
    return [Bone('root',None,Z),Bone('chair','root',(0,0,0),chair),Bone('legs','root',(0,8,0),legs),Bone('body','root',(0,14,0),torso),Bone('head','body',(0,38,0),skull),
        Bone('mask','head',(0,68,-14)),*masks,
        Bone('half_left','head',(-16,68,-16),[Cube((-16,39,-18),(16,30,2),'skin',half(-16,16))]),Bone('half_right','head',(16,68,-16),[Cube((0,39,-18),(16,30,2),'skin',half(0,16))]),
        *hand('hand_left',-1),*hand('hand_right',1),
        Bone('deck','hand_left',(-26,26,-46),[Cube((-33,24,-54),(14,5,18),'cream',{**same(lambda im:[im.paste(WHITE if y%2 else h('CDBFA6'),(0,y,im.size[0],y+1)) for y in range(im.size[1])]),'up':back_of_card})]),
        Bone('card','hand_right',(26,18,-56),[Cube((19,15.6,-66),(14,1,20),'cream',{**same(fill(WHITE)),'up':face_of_card,'down':back_of_card})]),
        *[Bone(f'fly_{i}','deck',(-26,27,-45),[Cube((-33,27+.1*i,-54),(14,1,18),'cream',{**same(fill(WHITE)),'up':back_of_card,'down':face_of_card})]) for i in(1,2,3,4)]]

# ---- Animations ---------------------------------------------------------------------------------------------------------

HID={'half_left':(None,None,OFF),'half_right':(None,None,OFF)}
REST={**HID,'card':(None,None,OFF),**{f'fly_{i}':(None,None,OFF) for i in(1,2,3,4)}}
def hands(l=(Z,Z),r=(Z,Z),lf=0,rf=0): return {'hand_left':l,'hand_right':r,'hand_left_fingers':((lf,0,0),),'hand_right_fingers':((rf,0,0),)}
def hd(x=0,y=0,z=0,m=0): return {'head':((x,y,z),),'mask':((m,0,0),)}
def bd(x=0,y=0,z=0,sc=ON): return {'body':((x,y,z),None,sc)}
CARD={'card':(None,None,ON)}
def moves():
    M=Plain(REST); A=M.add; E='easeInOutCubic'; B='easeOutBack'
    L0=((14,-20,8),(0,2,0)); R0=((8,14,-6),(0,-2,0)); I=up(bd(),hd(),hands(L0,R0,-14,-10))
    A('idle',3,'loop',[(0,I),(.75,up(bd(1,0,0,(1.01,.99,1.01)),hd(2,6,3,2),hands((L0[0],(0,4,0)),(R0[0],(0,0,0)),-18,-22)),S),(1.5,up(bd(),hd(0,0,5),hands(L0,R0,-14,-10)),S),(2.25,up(bd(1,0,0,(1.01,.99,1.01)),hd(2,-6,3,2),hands((L0[0],(0,4,0)),(R0[0],(0,0,0)),-10,-4)),S),(3,I,S)])
    far=lambda y:{'root':(None,(0,y,0))}
    A('spawn',1.5,'once',[(0,up(far(-74),I)),(.6,up(far(3),I,bd(0,0,0,(.95,1.06,.95))),'easeOutCubic'),(.8,up(far(0),I,bd(0,0,0,(1.05,.94,1.05))),IN),(1,up(I,hands(((60,-20,0),(4,22,-4)),((60,20,0),(-4,22,-4)),0,0),hd(-4,0,8)),B),(1.2,up(I,hands(((60,-20,30),(4,22,-4)),((60,20,-30),(-4,22,-4)),0,0),hd(-4,0,-8)),S),(1.5,I,S)])
    # One card from the pack to the middle of the table. It lies there from 0.6 s; code lays its own.
    take=up(bd(-4),hd(8,16,0),hands(L0,((0,60,0),(-40,14,2)),-14,-30)); swing=up(bd(4,-8),hd(-4,-6,4),hands(L0,((40,-20,0),(4,34,8)),-14,-20),CARD)
    lay=up(bd(-10,4),hd(16,0,0,3),hands(L0,((-8,24,0),(-18,-15,-30)),-14,4),CARD)
    A('deal',1.2,'once',[(0,I),(.2,take,S),(.25,up(take,CARD)),(.45,swing,S),(.6,lay,IN),(.65,up(lay,{'card':(None,None,OFF)})),(.85,up(lay,bd(-8,4),{'card':(None,None,OFF)})),(1.2,I,S)])
    # He shuffles, and sees nothing else: now.
    def shuf(i,k):
        up_=up(bd(-3,0,(-1)**i*2),hd(20,(-1)**i*6,(-1)**i*3,2),hands(((0,30,40+20*k),(10,8+10*k,10)),((0,-30,-40-20*k),(-10,8+10*(1-k),10)),-30-20*k,-50+20*k))
        fl={f'fly_{j}':((0,0,-40*k),(6*j+12*k,2+math.sin(j+k*2)*3+9*math.sin(math.pi*((j/4+k/2)%1)),0),ON) for j in(1,2,3,4)}
        return up(up_,fl)
    A('shuffle',1,'loop',[(0,shuf(0,0)),(.25,shuf(1,1),S),(.5,shuf(0,0),S),(.75,shuf(1,1),S),(1,shuf(0,0),S)])
    # The floor, swept with a flat hand from his right to his left.
    s0=up(bd(4,-24),hd(4,-20,-6),hands(L0,((0,-60,0),(44,-12,10)),-14,0))
    A('telegraph_sweep',1.2,'hold',[(0,I),(.5,up(bd(6,-16),hd(-4,-10,-4),hands(L0,((30,-30,0),(26,26,10)),-14,-10)),S),(.9,s0,E),(1,up(s0,bd(5,-26))),(1.1,s0),(1.2,up(s0,bd(5,-26)))])
    A('attack_sweep',1.2,'once',[(0,up(s0,bd(5,-26))),(.2,up(bd(-6,-6),hd(8,-10),hands(L0,((0,-20,0),(20,-16,-44)),-14,6)),IN),(.4,up(bd(-8,10),hd(8,14),hands(((40,-20,8),(-8,24,10)),((0,20,0),(-30,-16,-48)),-14,6))),(.6,up(bd(-2,26),hd(2,24,4),hands(((40,-20,8),(-8,24,10)),((0,60,0),(-74,-12,-16)),-14,0)),Q),(1.2,I,S)])
    # Both palms on the table: a ring each time.
    hi=lambda y:hands(((30,-10,0),(0,y,4)),((30,10,0),(0,y,4)),-6,-6); flat=hands(((0,-6,0),(0,-17,-6)),((0,6,0),(0,-17,-6)),2,2)
    A('telegraph_slam',1,'hold',[(0,I),(.5,up(bd(8),hd(-12,0,0,4),hi(40)),E),(.8,up(bd(9),hd(-14,0,0,6),hi(44)),S),(1,up(bd(10),hd(-15,0,0,6),hi(46)))])
    A('attack_slam',.8,'once',[(0,up(bd(10),hd(-15,0,0,6),hi(46))),(.1,up(bd(-10),hd(10,0,0,10),flat),IN),(.35,up(bd(2),hd(-6,0,0,2),hi(26)),Q),(.45,up(bd(-12),hd(12,0,0,14),flat),IN),(.55,up(bd(-10),hd(8),flat),S),(.8,I,S)])
    # Snap, and the thing on the card is there.
    snap=lambda f:up(bd(3),hd(-6,8,8,2),hands(L0,((80,0,0),(-6,28,-2)),-14,f))
    A('telegraph_snap',.8,'hold',[(0,I),(.4,snap(-60),E),(.6,snap(-66)),(.8,snap(-70))]); A('attack_snap',.4,'once',[(0,snap(-70)),(.05,up(snap(6),hd(4,8,8,8)),Q),(.4,I,S)])
    M.out['hurt']=(.25,'once',{'root':{'position':[(0,Z),(.05,(0,-1,2)),(.15,(0,.5,-1)),(.25,Z)]}})
    # The mask: it slips, he pushes it back on, twice. Then it splits, and behind it is a lamp. 1.6 s is the crack.
    push=lambda a,z:up(bd(2),hd(-4,0,z,a),hands(((90,-30,0),(12,40,18)),((90,30,0),(-12,40,18)),-10,-10)); whole={'mask':(None,None,ON)}
    hv=lambda a,y,z,r,k=1:{'mask':(None,None,OFF),'half_left':((a,0,-r),(-y*.2,-y,-z),(k,)*3),'half_right':((a,0,r),(y*.2,-y,-z),(k,)*3)}
    boo=up(bd(-10),hd(14),hands(((20,-10,0),(-10,16,-10)),((20,10,0),(10,16,-10)),0,0))
    A('crack',3,'hold',[(0,up(I,whole)),(.2,up(bd(-4),hd(16,0,8,24),hands(L0,R0,-14,-10)),Q),(.45,push(0,-4),B),(.7,push(0,0),S),(.85,up(bd(-6),hd(18,0,-10,34),hands(L0,R0,-14,-10)),Q),(1.1,push(0,6),B),*[(round(1.2+.05*i,2),push(0,(-1)**i*3)) for i in range(8)],
        (1.6,up(push(0,0),hv(0,0,0,0))),(1.65,up(push(0,0),hv(0,0,2,8)),Q),(1.9,up(push(0,0),hv(0,2,4,14)),S),(2.3,up(boo,hv(-60,60,16,40)),IN),(2.4,up(boo,hv(-90,66,18,60,.02))),(3,up(boo,hv(-90,66,18,60,.02),bd(-12)))])
    c=lambda z,j:up(boo,bd(-12,0,z),hd(14,z*2,z),hv(-90,66,18,60,.02),{'hand_left':((20,-10,j),(-10,16,-10)),'hand_right':((20,10,j),(10,16,-10))})
    A('cracked',1,'loop',[(0,c(0,0)),(.25,c(2,10),S),(.5,c(0,0),S),(.75,c(-2,-10),S),(1,c(0,0),S)])
    # Out of his chair and into the ground: the town begins to shake.
    A('leave',1,'hold',[(0,c(0,0)),(.2,up(c(0,0),bd(-18,0,0,(1.08,.9,1.08))),S),(.35,up(c(0,0),far(16),bd(10,0,0,(.9,1.16,.9)),hands(((100,-20,0),(0,50,0)),((100,20,0),(0,50,0)))),Q),(1,up(c(0,0),far(-150),bd(0,0,0,(.9,1.16,.9)),hands(((100,-20,0),(0,50,0)),((100,20,0),(0,50,0)))),IN)])
    return M.out
if __name__=='__main__': deliver_big('false_claude',man(),moves(),[12,11,-2],(512,512))
