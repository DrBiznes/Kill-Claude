"""Clothes for the pets that blocks can't show well, batch R4 of docs/ENEMIES.md 8: Ice Wings, Leaf Cape, Quill Cap.

    python3 art/scripts/ranch_clothes.py [--look] [name ...]      needs Pillow and numpy

Then ranch_blockbench.py opens them in Blockbench, checks them and exports geometry and animations.
Three looks in one model, plain, fine and grand, each with bones of its own, so everything below ends in _plain, _fine or _grand. What takes the
dye hangs on bones whose names start with dye_, in pale gray. On the back: z 0 is the pet's back and it goes out to +z, y as on the body.
Hats stand on y 0 over the middle of the head.
"""
from ranch_kit import *

LOOKS3=('plain','fine','grand')
G=ramp('9A9A9A B8B8B8 D4D4D4 EAEAEA FFFFFF'); SNOW=ramp('A9C4D2 C9DDE6 E6F1F5 F6FBFC FFFFFF'); ICE=ramp('4E86A6 78AFCB A6D3E6 CDEAF4 EEFAFE'); BLOOM=ramp('9E3F55 C8607A E58A9C F4B4BF FDDCE1')
LIT=glow('FDFDFD'); CORE=glow('DFFBFF'); SPARK=glow('FFE9A0')      # these three are in the glow masks
hidden={n:[k for k in LOOKS3 if k!=n] for n in LOOKS3}
def every(f):
    """The same moves for the bones of all three looks."""
    return {f'{b}_{n}':t for n in LOOKS3 for b,t in f.items()}

# ---- R4-5, Ice Wings ------------------------------------------------------------------------------------------------------------

def feather(at,angle,length,layer,look):
    """From `at`, `angle` degrees from straight up towards +x: a narrow root, a vane three wide, a point. Fine has snow on the points."""
    x,y=at; z=.45+layer*.27; root=2; vane=int(round(length))-root-1
    def blade(im):
        W,H=im.size
        for i in range(W):
            for j in range(H): im.putpixel((i,j),G[(4,2,1)[i] if W==3 else 2])
        for j in range(1,H,3): im.putpixel((W-1,j),G[0]); im.putpixel((0,min(H-1,j+1)),G[3])
        if look=='grand':      # clear at the edge, a light inside
            for j in range(H): im.putpixel((1,j),LIT)
    V=lambda sz:{**dict.fromkeys(FACES,fill(G[1])),'west':fill(G[4]),'north':blade,'south':blade}
    P=lambda sz:dict.fromkeys(FACES,fill(LIT if look=='grand' else G[4])); snow=look=='fine'; piv=(x,y,z)
    dyed=[B((x-.5,y,z),(1,root+1,1),plain(G[2]),grow=-.1),B((x-1.5,y+root,z),(3,vane,1),V,grow=-.12)]; point=B((x-.5,y+root+vane-.2,z),(1,1,1),smooth(SNOW,False) if snow else P,grow=.02)
    white=[point,B((x-1.5,y+root+vane-1,z),(3,1,1),smooth(SNOW,False),grow=.03)] if snow else []
    if not snow: dyed.append(point)
    return turn(dyed,(0,0,-angle),piv),turn(white,(0,0,-angle),piv)
#            from the wrist: angle, length          from the arm: where, angle, length
FAN={'plain':([(33,8),(65,8)],[((3.4,8),98,8)]),
     'fine':([(24,8),(49,8),(74,8)],[((3.6,8.2),101,8),((2.8,7.6),131,7)]),
     'grand':([(15,7),(35,8),(55,9),(75,8)],[((3.8,8.4),96,8),((3.2,7.9),118,8),((2.4,7.3),142,7)])}
def ice_wings(_=None):
    out=[Bone('root',None,Z)]; W=(4,8.6)
    for n in LOOKS3:
        prim,sec=FAN[n]; frost=smooth(ICE if n!='grand' else SNOW,False)
        gem={'plain':[B((-1.5,5.6,0),(3,3,1),smooth(LEATHER)),B((-.5,6.6,.3),(1,1,1),iron(TIN))],
             'fine':[B((-2,5.4,0),(4,3,1),smooth(SNOW,False)),B((-1.5,4.8,.2),(3,4,1),smooth(SNOW,False)),B((-.5,6.4,.6),(1,1,1),iron(BRASS),grow=.1)],
             'grand':[B((-2,5.4,0),(4,3,1),smooth(SNOW)),B((-1.5,4.6,.2),(3,5,1),iron(TIN)),*turn([B((-1,5.9,.7),(2,2,1),plain(CORE))],(0,0,45),(0,6.9,1))]}[n]
        out.append(Bone(n,'root',(0,7,0),gem))
        bones=[]
        sd,sw,pd,pw=[],[],[],[]
        for i,(at,a,l) in enumerate(sec): d,w=feather(at,a,l,i,n); sd+=d; sw+=w
        for i,(a,l) in enumerate(prim): d,w=feather(W,a,l,len(prim)-i-1+.5,n); pd+=d; pw+=w
        arm=turn([B((1,6.1,.3),(4,2,2),frost,grow=-.15)],(0,0,34),(1.2,6.6,1))
        if n!='plain': arm+=turn([B((1.4+1.6*i,7.6,.3),(1,1,2),smooth(SNOW,False),grow=.12) for i in range(3)],(0,0,34),(1.2,6.6,1))
        wrist=[B((3.1,7.8,.2),(2,2,2),frost,grow=.05)]
        if n=='fine': wrist.append(B((3.1,9.4,.2),(2,1,2),smooth(SNOW,False),grow=.2))
        if n=='grand': wrist+=turn([B((3.6,8.3,1.6),(1,1,1),plain(CORE),grow=.12)],(0,0,45),(4.1,8.8,2))
        for side,flip in(('right',False),('left',True)):
            f=(lambda c:mirror(c)) if flip else (lambda c:c); s=-1 if flip else 1
            out+=[leaning(Bone(f'wing_{side}_{n}',n,(1.2*s,6.6,.8),f(arm+sw)),0,-7*s,0),Bone(f'dye_wing_{side}_{n}',f'wing_{side}_{n}',(1.2*s,6.6,.8),f(sd)),
                  Bone(f'tip_{side}_{n}',f'wing_{side}_{n}',(4*s,8.6,.8),f(wrist+pw)),Bone(f'dye_tip_{side}_{n}',f'tip_{side}_{n}',(4*s,8.6,.8),f(pd))]
    return out
def ice_moves():
    def both_(L,w,t,n=1,lag=-.12):
        m=lambda a:(a[0],-a[1],-a[2])
        return every({'wing_right':rot(*osc(L,w,n)),'wing_left':rot(*osc(L,m(w),n)),'tip_right':rot(*osc(L,t,n,lag)),'tip_left':rot(*osc(L,m(t),n,lag))})
    return {'idle':(3,'loop',both_(3,(0,-5,3),(0,-3,4))),'fly':(.8,'loop',both_(.8,(0,-16,11),(0,-9,13),2))}

# ---- R4-6, Leaf Cape ---------------------------------------------------------------------------------------------------------------

def leaf(x,top,z,length,tilt,shade,look,fan=0):
    """Three wide, with a rib and a point, its lower end flicked out."""
    def blade(im):         # light on one half, dark on the other, the rib between
        W,H=im.size
        for i in range(W):
            for j in range(H): im.putpixel((i,j),G[max(0,min(4,shade+(1,0,-1)[i]))] if j<H-1 or i==1 else G[max(0,shade-1-(i==2))])
        for j in range(H): im.putpixel((W//2,j),LIT if look=='grand' and j else G[4])
    V=lambda sz:{**dict.fromkeys(FACES,fill(G[max(0,shade-1)])),'south':blade,'north':fill(G[max(0,shade-2)])}
    P=lambda sz:{**dict.fromkeys(FACES,fill(G[shade])),'south':fill(LIT if look=='grand' else G[shade])}
    return turn([B((x-1.5,top-length+1,z),(3,length-1,1),V,grow=-.1),B((x-.5,top-length,z),(1,1,1),P,grow=-.04)],(-tilt,0,fan),(x,top,z))
def blossom(x,y,z,c,lit,a=0):
    return turn([B((x-1.5,y-.5,z),(3,1,1),smooth(c,False),grow=-.08),B((x-.5,y-1.5,z+.02),(1,3,1),smooth(c,False),grow=-.08),B((x-.5,y-.5,z+.3),(1,1,1),plain(SPARK if lit else GOLD[3]))],(0,0,a),(x,y,z))
ROWS=(('row_1',10,1.35,[(-3.4,4,2),(3.4,4,3),(0,5,3)],16),('row_2',7.8,.85,[(-4,4,3),(4,4,2),(-1.35,5,2),(1.35,5,3)],15),('row_3',5.4,.35,[(-2.9,4,2),(2.9,4,3),(0,5,3)],14))
def leaf_cape(_=None):
    out=[Bone('root',None,Z)]
    for n in LOOKS3:
        twine=[B((-5,9.4,.2),(10,1,2),woven(STRAW if n=='plain' else GOLD),grow=-.1)]
        if n=='plain': twine+=[B((-.5,9.2,2),(1,1,1),timber(OAK),grow=.2)]
        if n=='grand':       # petals stand up round the neck
            for i,a in enumerate((62,38,13,-13,-38,-62)): twine+=petal(-a/62*3.4,a,i)
            twine+=blossom(0,9.6,2.5,CREAM,True,45)
        out.append(Bone(n,'root',(0,10,0),twine)); up=n
        for r,(name,top,z,leaves,tilt) in enumerate(ROWS):
            hang=[]
            if n!='plain' and r==2: hang=blossom(-3.1,2.3,1.9,CREAM,n=='grand',10)+blossom(0,1.6,2.2,BLOOM,n=='grand',45)+blossom(3.1,2.3,1.9,CREAM,n=='grand',-10)
            if n!='plain' and r==1: hang=blossom(-4.2,4.7,2.4,BLOOM,n=='grand',45)+blossom(4.2,4.7,2.4,BLOOM,n=='grand',45)
            out.append(Bone(f'{name}_{n}',up,(0,top,z),hang)); up=f'{name}_{n}'
            out.append(Bone(f'dye_{name}_{n}',up,(0,top,z),[c for i,(x,l,s) in enumerate(leaves) for c in leaf(x,top-.02*i,z+.12*i,l,tilt,s,n,x*1.5)]))
    return out
def petal(x,a,i):
    z=.5+.12*(i%2); return turn([B((x-1,9.6,z),(2,2,1),smooth(BLOOM,False),grow=-.05),B((x-.5,11.5,z),(1,1,1),plain(BLOOM[3]))],(14,0,a*.7),(x,9.6,z))
def cape_moves():
    return {'idle':(3,'loop',every({'row_1':rot(*osc(3,(1.5,0,0),1,0,(-1,0,0))),'row_2':rot(*osc(3,(2,0,.8),1,-.1,(-1,0,0))),'row_3':rot(*osc(3,(3,0,1.4),1,-.2,(-1.5,0,0)))})),
     # Lifted by the wind; each row a little after the one above.
     'fly':(1,'loop',every({'row_1':rot(*osc(1,(4,0,0),1,0,(-13,0,0))),'row_2':rot(*osc(1,(7,0,1.5),1,-.15,(-13,0,0))),'row_3':rot(*osc(1,(11,0,2.5),1,-.3,(-14,0,0)))}))}

# ---- R4-7, Quill Cap ------------------------------------------------------------------------------------------------------------------

def quill(n):
    """A chain of short pieces along an arc, each a little further over."""
    shaft=smooth(GOLD if n=='grand' else CREAM,False); a0=(8,20,34,50,67,85); wide=(1,2,3,3,2,1); y,z=1.2,-3.4; x=4.6; out=[]
    def barbs(i):
        def f(im):
            W,H=im.size
            for u in range(W):
                for v in range(H):
                    k=3-(u+v)%3//2; c=CREAM
                    if i>=4 or (i==3 and v==0): c=CLAY
                    if n!='plain' and i==2 and v==1: c=GOLD
                    im.putpixel((u,v),c[k])
            if n=='grand':
                for v in range(H): im.putpixel((W-1,v),SPARK)
        return lambda sz:dict.fromkeys(FACES,f)
    for i,(a,w) in enumerate(zip(a0,wide)):
        L=3; g=-.02*i
        out+=turn([B((x-.5,y,z-.5),(1,L,1),shaft,grow=-.2+g),*([B((x-.5,y,z-w/2-(.5 if w>1 else 0)),(1,L,w+(1 if w>1 else 0)),barbs(i),grow=-.3+g)] if i else [])],(a,0,0),(x,y,z))
        r=math.radians(a); y+=2.15*math.cos(r); z+=2.15*math.sin(r)
    return out+turn([B((x-.5,-.4,-3.9),(1,2,1),plain(INK),grow=-.22)],(8,0,0),(x,1.2,-3.4))
def quill_cap(_=None):
    out=[Bone('root',None,Z)]
    def felt(im):
        W,H=im.size
        for x in range(W):
            for y in range(H): im.putpixel((x,y),G[2+(hash_(x,y,5)%7==0)-(hash_(x,y,8)%6==0)-(y==H-1)])
    F=lambda sz:dict.fromkeys(FACES,felt)
    edge=lambda im:[im.putpixel((x,0),G[4]) for x in range(im.size[0])]
    def stars(c,step=4):
        def f(im):
            for x in range(1,im.size[0],step): im.putpixel((x,im.size[1]//2),c)
        return f
    for n in LOOKS3:
        trim=iron(BRASS); K=GOLD if n!='plain' else CLAY; b=[]
        if n=='plain': b=[B((-4,0,-3.5),(8,1,7),woven(LINEN),grow=.15)]
        if n=='fine': b=[B((-4,0,-3.5),(8,1,7),trim,grow=.2)]
        if n=='grand': b=[B((-4,0,-3.5),(8,1,7),trim,grow=.25,all4=stars(SPARK,2)),*[B((x,3.95,z),(1,1,1),trim,grow=.12) for x in(-5,4) for z in(-5,4)],*turn([B((-1,1,-4.1),(2,2,1),plain(SPARK),grow=-.15)],(0,0,45),(0,2,-3.6))]
        b+=[B((-1,5,-1),(2,1,2),smooth(K,False),grow=-.15),*turn([B((-5,4.9,-.5),(5,1,1),woven(K),grow=-.3)],(0,-24,0),(0,5,0))]     # button and cord
        out.append(Bone(n,'root',Z,b))
        up=(lambda im:(edge_ring(im,G[1]))) if n=='plain' else (lambda im:(edge_ring(im,G[4]),edge_ring(im,G[1],2)))
        out.append(Bone(f'dye_cap_{n}',n,Z,[B((-4,0,-3.5),(8,4,7),F),B((-5,3.98,-5),(10,1,10),F,all4=edge,up=up)]))
        tx,tz=-4.75,-2.1; long=3 if n=='plain' else 4
        out.append(Bone(f'tassel_{n}',n,(tx,5,tz),[B((tx-.5,3.4,tz-.5),(1,2,1),woven(K),grow=-.22),B((tx-1,2.6,tz-1),(2,1,2),smooth(K,False),grow=-.1),B((tx-1,2.8-long+.9,tz-1),(2,long-1,2),bristle(K),grow=.02)]
            +([B((tx-.5,2.8,tz-1.3),(1,1,1),plain(SPARK),grow=-.15)] if n=='grand' else [])))
        out.append(leaning(Bone(f'quill_{n}',n,(4.6,1.2,-3.4),quill(n)),0,-20,-11))
    return out
def edge_ring(im,c,n=0): W,H=im.size; ImageDraw.Draw(im).rectangle((n,n,W-1-n,H-1-n),outline=c)
def cap_moves():
    return {'idle':(4,'loop',every({'quill':rot(*osc(4,(4,0,1.5),2)),'tassel':rot(*osc(4,(9,0,5),2,.1))}))}

MODELS={
 'clothes_ice_wings':lambda:deliver('clothes_ice_wings',ice_wings,ice_moves(),[2,1.5,.5],glows=True,hands_off=LOOKS3,looks=hidden),
 'clothes_leaf_cape':lambda:deliver('clothes_leaf_cape',leaf_cape,cape_moves(),[1.5,1.5,.5],glows=True,hands_off=LOOKS3,looks=hidden),
 'clothes_quill_cap':lambda:deliver('clothes_quill_cap',quill_cap,cap_moves(),[1.5,1.25,.25],glows=True,hands_off=LOOKS3,looks=hidden),
}
if __name__=='__main__': main(MODELS)
