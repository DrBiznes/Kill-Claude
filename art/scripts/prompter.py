"""The Prompter, boss of The Playhouse on The Terraces.

    python3 art/scripts/prompter.py      needs Pillow

A prompter's box that came alive: a shell of painted wood with a face in its shade, on a skirt of red velvet. The gray "one voice for all": box_1 the megaphone over
its mouth, box_2 the band over its brow, box_3 the frame round the shell. Its arms are straight and stretch (`to`), and the script is no part of a hand, so both can be put anywhere.
"""
from branch_kit import *

tones('shellwood','EADFC4','FBF4E0','C2B491','F2E9D2','C2B491')
tones('rose','D98F7C','EDB09E','B06A5A','E19D8B','B06A5A')
tones('velvet','A3242B','CB3F43','6E141C','B62D33','6E141C')
tones('gilt','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('shade','4A2A26','5C3730','351C1A','52302B','351C1A')
tones('skin','F3CFA6','FFE6C6','D3A67C','F8DAB6','D3A67C')
tones('glove','F6F2E8','FFFFFF','CFC8B8','FBF8F0','CFC8B8')
tones('paper','F3EBD6','FFFBEE','CDBF9F','F8F2E2','CDBF9F')
tones('wood','6A4630','8A6144','472D1D','785239','472D1D')
LIT=h('FFE2B0'); TEXT=h('8C7F6C')
pl=lambda m,s=3: grain(m,s,nails=False)
def X(s,a,w): return a if s>0 else -a-w
def folds(im):
    """Velvet: soft upright folds, dark in the valleys, and one gold thread near the hem."""
    t=MAT['velvet']; W,H=im.size
    for x in range(W):
        c=(t[1],t[0],t[0],t[2],t[0])[x%5]
        for y in range(H): im.putpixel((x,y),t[2] if y>H-2 and c==t[0] else c)
def fringe(im):
    W,H=im.size
    for x in range(W):
        for y in range(H): im.putpixel((x,y),MAT['gilt'][1 if x%2 else 0] if y<1 or x%2 else MAT['gilt'][2])
def written(im):
    W,H=im.size; im.paste(MAT['paper'][0],(0,0,W,H))
    for y in range(2,H-1,2):
        for x in range(1,W-1):
            if (x*3+y*5)%7 and x<W-1-(y*3)%4: im.putpixel((x,y),TEXT)
    im.putpixel((1,1),MAT['velvet'][0])
def sheet_of(x,y,z,w=9,k=11): return [Cube((x-w/2,y-k/2,z-.5),(w,k,1),'paper',{'north':written,'south':written})]
VELVET={s:folds for s in SIDES}; FRINGE={**{s:fringe for s in SIDES},'down':lambda im:im.paste(MAT['shade'][0],(0,0,*im.size))}
BASE,TALL=20,1.42
def slab(r,z,d,mat,seed):
    """A slice of the shell, filled: rounder towards the top."""
    return [Cube((-r*a,BASE-.03*i,z+.03*i),(2*r*a,r*TALL*b,d),mat,pl(mat,seed+i)) for i,(a,b) in enumerate(((1,.46),(.9,.72),(.7,.9),(.42,1)))]
def arch(r,z,d,mat,t=4,paint=None):
    """A slice that one can look through."""
    H=r*TALL; p=paint or pl(mat,6); steps=((1,0,.5),(.88,.46,.74),(.7,.7,.9)); out=[]
    for i,(a,lo,hi) in enumerate(steps):
        for s in(-1,1): out.append(Cube((X(s,r*a-t-i,t+i),BASE+H*lo-.04*i,z+.03*i),(t+i,H*(hi-lo)+.5,d),mat,p))
    return out+[Cube((-r*.52,BASE+H-t,z+.09),(r*1.04,t,d),mat,p)]
def horn(z,d,w,k,mat,paint=None): return Cube((-w/2,26.6-k/2,z),(w,k,d),mat,paint or PLATE)
def box():
    P=PLATE
    def arm_(n,s):
        x=17*s
        return [Bone(f'arm_{n}','body',(x,27,-9),[Cube((x-3,24,-12),(6,6,6),'velvet',pl('velvet',4)),Cube((x-2,18,-11),(4,7,4),'velvet',pl('velvet',5))]),
          Bone(f'rod_{n}',f'arm_{n}',(x,19,-9),[Cube((x-1.5,10,-10.5),(3,9,3),'glove')]),
          Bone(f'hand_{n}',f'arm_{n}',(x,11,-9),[Cube((x-3,9.6,-12),(6,2,6),'gilt'),Cube((x-2.5,4,-12),(5,6,6),'glove'),*[Cube((x-2.4,2,-12+2.1*i),(5,3,2),'glove') for i in range(3)],Cube((X(s,14,2),5,-13.6),(2,4,2),'glove')])]
    ribs=[]
    for i,(r,z,m) in enumerate(((23,-1,'shellwood'),(21,5,'rose'),(18,10,'shellwood'),(14,14,'rose'),(9,17,'shellwood'))): ribs+=slab(r,z,(6,5,4,3,2)[i],m,3+i)
    return [Bone('root',None,Z),
     Bone('skirt','root',Z,tube(44,.4,2,'gilt',FRINGE,False,True)+tube(42,2.2,8,'velvet',VELVET)+tube(39,10,7,'velvet',VELVET)),
     Bone('body','root',(0,14,0),tube(33,14,4,'velvet',VELVET)+tube(46,17.4,3,'wood',pl('wood',6),True,True)+[Cube((-9,17.9,-23.4),(18,2,2),'gilt')]),
     Bone('hood','body',(0,20,4),arch(24,-13,6,'rose')+arch(23.4,-7.4,7,'shellwood')+arch(25,-15.4,3,'gilt',3,pl('gilt',5))+ribs+[*slab(22,-1.9,1,'shade',5),Cube((-3,53,-15.8),(6,4,4),'gilt'),Cube((-1.5,56.4,-15),(3,2,3),'gilt')]),
     Bone('head','body',(0,24,-4),[Cube((-10,23,-11),(20,17,10),'skin',pl('skin',4)),Cube((-9,39.6,-10),(18,2,8),'skin',pl('skin',5)),Cube((-11,25,-9.5),(22,12,8),'skin',pl('skin',6)),Cube((-8,21.4,-11.6),(16,2,3),'velvet')]),
     Bone('shine','head',(0,31,-11),[Cube((-10,23,-11.2),(20,17,0),'skin',{'north':lambda im:im.paste(LIT,(0,0,*im.size))},['north'])]),
     *faces('head',(0,31,-11.5),(-9,26,-11.5),ROSY),
     *arm_('left',-1),*arm_('right',1),
     Bone('script','body',(-6,28,-26),sheet_of(-10.6,28,-26)+[Cube((-6.1,22.4,-26.4),(9,11,1),'paper',{'north':written,'south':written}),Cube((-6.6,22.3,-26.9),(1,11,1),'velvet'),Cube((1.4,31.9,-26.9),(2,2,1),'paper')]),
     *[Bone(f'page_{i}','body',(6,28,-26),sheet_of(6,31,-26+.3*i,7,9)) for i in(1,2,3)],
     Bone('box_1','head',(0,31,-12),[horn(-14.6,3,8,6,'steel'),horn(-17.6,3,11,8,'plate'),horn(-20.4,3,14,9,'plate',PANEL),*octagon(-9,20.6,-23.4,18,12,3,2,'plate',P),horn(-21.4,1,14,8,'shade',{'north':lambda im:im.paste(h('17181C'),(0,0,*im.size))}),*[Cube((X(s,7.6,3),25.1,-17),(3,3,8),'steel') for s in(-1,1)]]),
     Bone('box_2','head',(0,41,-10),[Cube((-11.4,38.4,-13),(23,4,3),'plate',P),*[Cube((X(s,10.4,2),36,-12.6),(2,7,11),'steel') for s in(-1,1)],Cube((-4,38.9,-14),(8,3,1),'plate',{**P,'north':lambda im:lamp(im,4,1)})]),
     Bone('box_3','hood',(0,20,-16),arch(26.4,-18.6,4,'plate',5,P)+[*[Cube((X(s,20.4,7),19,-19.6),(7,5,6),'steel') for s in(-1,1)],*[Cube((X(s,23,5),34,-19.4),(5,4,5),'steel') for s in(-1,1)],Cube((-4,53,-20),(8,5,5),'steel')])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def hood(rot=Z,pos=Z,sc=ON): return {'hood':(rot,pos,sc)}
def head(x=0,y=0,z=0,pos=Z): return {'head':((x,y,z),pos)}
def skirt(k=0,z=0,x=0): return {'skirt':((x,0,z),None,(1+.07*k,round(1-.085*k,3),1+.07*k))}
def to(side,x,y,z):
    """The middle of that glove at a place, seen from the body. x: outward. The arm is straight and as long as it has to be."""
    s=1 if side=='right' else -1; d=(x*s-17*s,y-27,z+9); n=math.sqrt(sum(v*v for v in d)); far=n-20
    return {f'arm_{side}':((round(math.degrees(math.asin(-d[2]/n)),2),0,round(math.degrees(math.atan2(d[0],-d[1])),2)),),f'rod_{side}':(None,None,(1,round(max(.12,1+far/9),3),1)),f'hand_{side}':(None,(0,round(-far,2),0))}
def script(x=0,y=0,z=0,rot=(-24,0,0),k=1): return {'script':(rot,(x,y,z),(k,)*3)}
def pages(k=1,fan=0,at=Z,out=0): return {f'page_{i}':((-14*(k>.5),0,(2-i)*fan),(at[0]+(i-2)*out,at[1],at[2]-out*.4),(k,)*3) for i in(1,2,3)}
HOLD=up(script(0,-5,0,(-34,0,0)),to('left',12,20,-25)); IDLE=up(HOLD,to('right',22,9,-14)); REST={**IDLE,**pages(.01),'shine':(None,None,(.01,)*3)}
GLOW={'shine':(None,None,ON)}
def moves():
    M=Moves(tuple(ROSY),REST); A=M.add
    # Follows the lines with its nose, and with a finger.
    i=lambda k,y=0,x=0:up(body(Z,Z,(1+.008*k,1-.01*k,1+.008*k)),hood(Z,Z,(1,1+.012*k,1)),head(-3+x,y,0),skirt(.12*k),to('right',4-y*.35,18,-29))
    A('idle',2,'loop',[(0,i(0,9)),(.25,i(.5,3,3),S),(.5,i(1,-3),S),(.75,i(.5,-9,3),S),(1,i(0,-10),S),(1.15,i(.2,9,-3),S),(1.4,i(1,2),S),(1.6,i(.6,-3,3),S),(1.8,i(.2,2),S),(2,i(0,9),S)])
    low=lambda y,k=0,z=0:up(root((0,0,z),(0,y,0)),hood(Z,Z,(1-.05*k,1+.08*k,1-.05*k)),skirt(-1.2*k))
    in_=up(to('left',12,22,-20),to('right',12,22,-20),script(0,-4,8))
    A('spawn',1.5,'once',[(0,up(low(-64,1),in_)),(.35,up(low(5,1),in_),OUT),(.5,up(low(0),body((-4,0,0),(0,-2,0),(1.06,.92,1.06)),in_,skirt(1.6)),IN),(.65,up(body((2,8,0)),skirt(.4,3),in_,hood((0,0,-3))),S),(.8,up(body((2,-8,0)),skirt(.9,-3),in_,hood((0,0,3))),S),(.95,up(body((2,6,0)),skirt(.4,2),in_,hood((0,0,-2))),S),(1.15,up(body((-6,0,0)),head(-8),HOLD,to('right',15,37,-28)),S),(1.5,i(0,9),S)],[('face',0),('face_mad',1)])
    A('sink',.5,'hold',[(0,i(0,9)),(.1,up(low(4,.6),in_),OUT),(.15,up(low(5,.8),in_)),(.5,up(low(-66,1),in_),IN)],[('face_puff',0)])
    A('rise',.5,'once',[(0,up(low(-66,1),in_)),(.3,up(low(5,1),in_),OUT),(.4,up(low(0,-.4),body(Z,(0,-1.5,0),(1.05,.94,1.05)),in_,skirt(1.4)),IN),(.5,i(0,9),S)],[('face_mad',0)])
    # In goes the air.
    away=script(-6,-4,14,(-20,0,10),.01); breath=lambda k,s=0:up(root((8*k,0,s),Z),body((8*k,0,s),(0,0,2*k),(1+.03*k,1+.03*k,1+.03*k)),hood((3*k,0,-s),Z,(1+.13*k,1+.1*k,1+.13*k)),head(8*k,0,-s,(0,0,2*k)),skirt(-.5*k),to('left',21,21,-25),to('right',21,21,-25),away)
    A('telegraph_shout',1.6,'hold',[(0,i(0,9)),(.2,up(body((-3,0,0)),head(-4),to('left',18,19,-25),script(-6,-6,2,(-34,0,0),.5),to('right',15,18,-27)),S),(.4,breath(.25),S),(.8,breath(.6),S),(.9,breath(.5),S),(1.3,breath(1),S),*shaking(1.35,1.55,(breath(1,1.2),breath(1.03,-1.2))),(1.6,breath(1.06))],[('face',0),('face_puff',.3)])
    yell=lambda k,s=0:up(root((-13*k,0,s),(0,0,-3*k)),body((-13*k,0,s),(0,0,-3),(1-.02*k,1-.02*k,1+.04*k)),hood((-3*k,0,-s*1.6),Z,(1-.06*k,1-.05*k,1-.02*k)),head(10*k,0,s,(0,0,-6*k)),skirt(.8*k,0,-4*k),to('left',17,31,-31),to('right',17,31,-31),away)
    A('attack_shout',.8,'once',[(0,breath(1.06)),(.05,yell(1.1),IN),*shaking(.1,.5,(yell(1,1.8),yell(.96,-1.8))),(.6,up(yell(.4),to('left',14,22,-27),to('right',12,22,-28),script(-3,-5,4,(-34,0,0),.3)),S),(.8,i(0,9),S)],[('face_shout',0),('face',.6)])
    # Three pages out of the script, and into your face.
    have=lambda s=0,f=22:up(pages(1,f,(6,8+s,4)),to('right',12+s*.3,30+s,-20))
    A('telegraph_lines',.8,'hold',[(0,up(i(0,9),pages(.01))),(.2,up(HOLD,body((-4,6,0)),head(-12,6,0),to('right',3,28,-28),pages(.01,0,(-6,0,0))),S),(.3,up(HOLD,body((0,-10,3)),head(0,-10,0),pages(1,4,(4,4,0)),to('right',12,27,-22)),Q),(.45,up(HOLD,body((4,-17,4)),head(-1,5,0),pages(1,14,(12,9,-2),.5),to('right',19,32,-26)),S),(.6,up(HOLD,body((8,-22,4)),head(-2,18,0),pages(1,24,(16,14,-1)),to('right',24,37,-25)),OUT),(.8,up(HOLD,body((9,-24,4)),head(-2,20,0),pages(1,26,(16,15,0)),to('right',24,38,-24)),S)],[('face',0),('face_mad',.25)])
    A('attack_lines',.5,'once',[(0,up(HOLD,body((9,-24,4)),head(-2,20,0),pages(1,26,(16,15,0)),to('right',24,38,-24))),(.05,up(HOLD,body((0,-4,0)),head(-2,4,0),pages(1,20,(10,12,2)),to('right',18,36,-22)),IN),(.1,up(HOLD,body((-10,18,-4)),head(4,-14,0),pages(1,10,(-6,4,-14),6),to('right',4,28,-38))),(.15,up(HOLD,body((-11,22,-5)),head(4,-16,0),pages(.01,0,(-8,2,-24),9),to('right',0,22,-38)),Q),(.35,up(HOLD,body((-4,10,0)),head(-4,-6,0),to('right',8,16,-28)),S),(.5,i(0,9),S)],[('face_shout',0),('face_mad',.25),('face',.45)])
    # Up on its hands, and down on the boards.
    push=lambda y,s=0:up(root((0,0,s),(0,y,0)),body(),hood(Z,Z,(1,1.02,1)),head(-10),skirt(-.8),to('left',27,5-y,-15),to('right',27,5-y,-15),script(-2,-8,4,(-60,0,0),.01))
    A('telegraph_stamp',.9,'hold',[(0,i(0,9)),(.2,up(push(0),body((-4,0,0),(0,-2,0),(1.05,.94,1.05))),S),(.55,push(14),OUT),(.65,push(15,2),S),(.75,push(16,-2),S),(.9,push(17),S)],[('face',0),('face_puff',.2)])
    flat=lambda k:up(root(Z,(0,0,0)),body(Z,(0,-3*k,0),(1+.08*k,1-.1*k,1+.08*k)),hood(Z,Z,(1+.04*k,1-.08*k,1+.04*k)),head(-6*k),skirt(2.4*k),to('left',31,14+12*k,-12),to('right',31,14+12*k,-12),script(-2,-6,4,(-50,0,0),.01))
    A('attack_stamp',.5,'once',[(0,push(17)),(.1,flat(1),IN),(.2,flat(-.5),Q),(.3,up(flat(.3),to('left',18,18,-22),to('right',18,18,-24)),S),(.4,i(0,9),S),(.5,i(0,9))],[('face_puff',0),('face_shout',.1),('face',.35)])
    # What it said comes back to it.
    ears=lambda s:up(to('left',14.5,34+s,-21),to('right',14.5,34-s,-21))
    drop=script(-24,-12,22,(-80,30,0))
    lie=lambda s,k=0:up(root((82,0,5*s),(0,3,0)),body((0,0,-2*s),Z,(1+.01*k,1-.01*k,1+.01*k)),hood((0,0,-3*s)),head(-6,8*s,4*s),skirt(.3+.4*k,6*s),ears(1.5*s),script(-24,18,30,(0,0,30),.01))
    bong=lambda k,s:up(root((8+6*k,0,3*s)),body((6,0,3*s)),hood((0,0,4*s),Z,(1+.07*s,1-.05*s,1+.07*s)),head(6,0,-6*s),ears(2*s),skirt(.5,-4*s),script(-10,6,-6,(-50,40,0),.6))
    A('yanked',.8,'hold',[(0,i(0,9)),(.05,bong(0,1),Q),(.1,bong(.1,-1)),(.15,bong(.2,.9)),(.2,bong(.35,-.8)),(.25,bong(.5,.6)),(.3,bong(.7,-.5)),(.35,bong(1,.3)),(.4,up(bong(1.4,0),script(-14,14,4,(-120,60,0),.01)),S),(.65,up(lie(0),root((90,0,0),(0,3,0))),IN),(.7,up(lie(.3),root((74,0,2),(0,5,0))),Q),(.8,lie(-1),IN)],[('face_dizzy',0)])
    A('stunned',2,'loop',[(0,lie(-1)),(.25,lie(-.4,1),S),(.5,lie(.4,0),S),(1,lie(1),S),(1.25,lie(.4,1),S),(1.5,lie(-.4),S),(2,lie(-1),S)],[('face_dizzy',0)])
    loose=lambda n:up(lie((-1)**n*.6,(-1)**n*.6),{'box_1':((0,0,(-1)**n*n/3),(0,0,-n*.08)),'box_2':((0,0,-(-1)**n*n/5),(0,n*.05,0)),'box_3':((0,0,(-1)**n*n/8),(0,0,-n*.06))})
    A('break',1.5,'once',[(0,lie(-1)),(.1,lie(-.6),S),*[(round(.05*n,2),loose(n)) for n in range(3,20)],(1,up(root((40,0,0),(0,10,0)),body((-6,0,0),Z,(.94,1.09,.94)),hood((-4,0,0),Z,(1.08,1.1,1.08)),head(-6),skirt(-.8),to('left',38,40,0),to('right',38,40,0),{'box_1':(Z,(0,0,-8)),'box_2':(Z,(0,7,-3)),'box_3':(Z,(0,2,-8))},script(-4,-4,2,(-34,0,0),.01)),Q),
        (1.05,up(root((34,0,0),(0,10,0)),body((-6,0,0),Z,(.95,1.08,.95)),hood((-4,0,0),Z,(1.06,1.08,1.06)),head(-6),skirt(-.7),to('left',38,39,0),to('right',38,39,0),{f'box_{n}':(Z,Z) for n in(1,2,3)},script(-4,-4,2,(-34,0,0),.01))),(1.25,up(body((-6,0,0),(0,-2,0),(1.06,.92,1.06)),hood((-3,0,0)),head(-6),skirt(1.8),HOLD,to('right',26,16,-16)),IN),(1.5,i(0,9),S)],[('face_dizzy',0),('face_shout',.95),('face_mad',1.3)])
    # Tries its voice: there is hardly any, and that is right. A line behind its glove, for you alone. Then its bow.
    hush=lambda s=0:up(HOLD,body((-10,12,-3+s)),hood((-2,0,0)),head(-4,10,-4+s),to('right',9+s*.2,30,-21))
    j=lambda s,k=0:up(root((0,0,3*s),(0,.6*k,0)),body((0,0,3*s),Z,(1+.012*k,1-.012*k,1+.012*k)),hood((0,0,-4*s)),head(-3,0,7*s),skirt(.4+.3*k,-5*s),script(5,-9,1,(-14,0,-6)),to('left',9,16,-25),to('right',8,17,-26),GLOW)
    bow=up(root((-9,0,0)),body((-17,0,0),(0,0,2)),hood((-3,0,0)),head(-12),skirt(.3,0,-7),script(-17,0,0,(-10,-30,0)),to('left',24,25,-25),to('right',7,25,-27),GLOW)
    A('freed',4,'once',[(0,i(0,9)),(.3,up(HOLD,body((3,0,0)),head(-4,-16,0),to('right',10,22,-22)),S),(.6,up(HOLD,body((3,0,0)),head(-4,14,0),to('right',7,26,-20)),S),(.85,up(HOLD,body((6,0,0),Z,(1.02,1.04,1.02)),hood(Z,Z,(1.05,1.05,1.05)),head(6),to('right',17,28,-27)),S),(1,up(HOLD,body((-3,0,0)),head(-3),to('right',16,27,-26)),S),(1.2,up(HOLD,body((-2,0,0)),head(-6,0,0),to('right',7,26,-20),GLOW),S),(1.5,up(HOLD,GLOW,body(),to('right',16,26,-25)),S),(1.75,up(hush(),GLOW),S),*[(round(1.75+.15*n,2),up(hush(2 if n%2 else -1),GLOW),S) for n in range(1,7)],(2.85,up(HOLD,GLOW,body((2,0,0)),to('right',16,27,-26)),S),(3.15,bow,S),(3.5,bow),(3.75,up(HOLD,GLOW,body((-4,0,0)),to('right',9,19,-27)),S),(4,j(0),S)],
        [('face',0),('face_shout',.85),('face_puff',1.05),('face_glad',1.25)])
    A('happy',2,'loop',[(0,j(0)),(.25,j(.8,1),S),(.5,j(1),S),(.75,j(.7,1),S),(1,j(0),S),(1.25,j(-.8,1),S),(1.5,j(-1),S),(1.75,j(-.7,1),S),(2,j(0),S)],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=whole(box()); deliver_big('prompter',b,plant(b,moves(),leave=('spawn','sink','rise','death','hurt'),skip=('script','page_1','page_2','page_3')),[3.2,3.8,1.8],(512,512),lit=(LIT,))
