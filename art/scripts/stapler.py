"""The Stapler, boss of The Page Turner in The Fine Print (docs/layers/fine_print/README.md §4c).

    python3 art/scripts/stapler.py      needs Pillow

A desk stapler with the manners of a dog that has a stick. The gray "safety cover": box_1 to box_3, three pieces of hood over its back from the front to the hinge, the lamp on the
middle one. Its mouth is `arm` over `base`, hinged at the back; both are in `body`.
"""
from paper_kit import *
from paper_kit import _at

tones('enamel','2F9C95','5CC4B8','1F6F6E','3FAEA5','1F6F6E')
tones('enamel_d','237B79','2F9C95','185553','2A8A86','185553')
tones('chrome','B9C2CB','EEF3F6','7F8B97','D3DAE0','7F8B97')
tones('rubber','33343C','4B4D58','23242A','3D3F48','23242A')
tones('eye','FFF6E4','FFFFFF','DCCFB4','FFFFFF','DCCFB4')
tones('blush','F09A84','F6B19E','D97B66','F09A84','D97B66')
INK,WHITES=h('2A1712'),h('FFFFFF')
P=PLATE; pl=lambda m,s=3: grain(m,s,nails=False)
def gloss(im):
    """Enamel: one long light near the top edge."""
    W,H=im.size; b,l,d,*_=MAT['enamel']; im.paste(b,(0,0,W,H))
    for x in range(W): im.putpixel((x,H-1),d); im.putpixel((x,0),l)
    if H>5:
        for x in range(2,W-3): im.putpixel((x,2),shade(l,1.12) if x<W*.7 else l)
GLOSS={k:gloss for k in ALL}
def slot(im):
    W,H=im.size; im.paste(MAT['chrome'][0],(0,0,W,H)); d=ImageDraw.Draw(im); d.rectangle((0,0,W-1,H-1),outline=MAT['chrome'][2]); d.rectangle((W//2-4,H//2-3,W//2+3,H//2-1),fill=MAT['chrome'][2]); d.rectangle((W//2-4,H//2+1,W//2+3,H//2+2),fill=MAT['chrome'][2])
def rail(im):
    W,H=im.size; b,l,d,*_=MAT['chrome']; im.paste(b,(0,0,W,H))
    for x in range(W): im.putpixel((x,0),l); im.putpixel((x,H-1),d)
    if W>20:
        for x in range(4,W-4): im.putpixel((x,H//2),d if x%2 else l)     # the staples, seen through a slit
def treads(im):
    W,H=im.size; b,l,d,*_=MAT['rubber']; im.paste(b,(0,0,W,H)); [im.paste(d,(0,y,W,y+1)) for y in range(1,H,2)]
E=12
def eye(kind,s):
    def f(im):
        D=ImageDraw.Draw(im); im.paste(CLEAR,(0,0,E,E)); c=E/2-.5; ball=lambda r,col,x=0,y=0: D.ellipse((c-r+x,c-r+y,c+r+x,c+r+y),fill=col)
        lid=MAT['enamel'][0]
        if kind in('open','mad','wide','up'):
            x,y={'open':(.8*s,0),'mad':(1*s,1),'wide':(0,0),'up':(.5*s,-1.6)}[kind]; r=2.2 if kind=='wide' else 3.3; ball(r,INK,x,y); D.rectangle((c+x-1.5,c+y-2,c+x-.5,c+y-1),fill=WHITES)
            if kind=='mad': D.polygon([(0,0),(E-1,0),(E-1,1 if s<0 else 5),(0,5 if s<0 else 1)],fill=lid)
        elif kind=='squint': q=s; D.line([(c-3*q,c-3),(c+2*q,c),(c-3*q,c+3)],fill=INK,width=2)
        elif kind=='glad': D.arc((c-4,c-2,c+4,c+6),190,350,fill=INK,width=2)
        elif kind=='dizzy': D.line([(c-3,c-3),(c+3,c+3)],fill=INK,width=2); D.line([(c-3,c+3),(c+3,c-3)],fill=INK,width=2)
    return f
MOODS={'face':'open','face_mad':'mad','face_wide':'wide','face_squint':'squint','face_up':'up','face_dizzy':'dizzy','face_glad':'glad'}
HINGE=(0,17,27)
FEET={'front_left':(-11,-20),'front_right':(11,-20),'back_left':(-11,21),'back_right':(11,21)}
def staple(x,y,z,w=9,k=7): return [Cube((x-w/2,y,z),(w,1,1),'chrome'),Cube((x-w/2,y-k+1,z),(1,k-1,1),'chrome'),Cube((x+w/2-1,y-k+1,z),(1,k-1,1),'chrome')]
def tool():
    out=[Bone('root',None,Z),Bone('body','root',(0,10,0)),
     Bone('base','body',HINGE,[Cube((-13,8,-36),(26,4,68),'enamel_d',{**pl('enamel_d'),'down':treads}),Cube((-11,7,-38),(22,4,4),'enamel_d',pl('enamel_d')),Cube((-9,11.6,-35),(18,1,14),'chrome',{'up':slot}),
        *[Cube((X(s,10.6,3),10,-20),(3,3,40),'enamel',GLOSS) for s in(-1,1)],*[Cube((X(s,13,3),8,20),(3,18,13),'chrome',{k:rail for k in('north','south')}) for s in(-1,1)],Cube((-17,15,25),(34,4,4),'chrome')]),
     Bone('spring','base',(0,12,8),[Cube((-4,12,4),(8,1,8),'chrome'),Cube((-3,13.4,5),(7,1,7),'chrome'),Cube((-4,14.8,4),(8,1,8),'chrome'),Cube((-3,16.2,5),(7,1,7),'chrome')]),
     Bone('arm','body',HINGE,[Cube((-13,21,-36),(26,11,66),'enamel',{**GLOSS,'down':pl('enamel_d')['east']}),Cube((-11,22,-40),(22,9,5),'enamel',GLOSS),Cube((-10,31,-24),(20,4,48),'enamel',GLOSS),
        *[Cube((X(s,12.4,1),23,-32),(1,5,6),'blush') for s in(-1,1)],Cube((-3,26,-41),(6,3,2),'rubber'),
        *[Cube((X(s,1.5,E),29,-37),(E,E,11),'eye') for s in(-1,1)],*[Cube((X(s,1,13),40,-36),(13,2,11),'enamel',GLOSS) for s in(-1,1)],Cube((-8,24,27),(16,9,6),'enamel_d',pl('enamel_d'))]),
     Bone('magazine','arm',HINGE,[Cube((-8,16,-35),(16,6,60),'chrome',{'east':rail,'west':rail}),Cube((-7,14.6,-36),(14,5,3),'chrome')]),
     Bone('staple','magazine',(0,16,-36),staple(0,17,-37.2)),
     *[Bone(n,'arm',(0,35,-37),[Cube((X(s,1.5,E),29,round(-37.05-.03*i,2)),(E,E,0),'eye',{'north':eye(k,s)},['north']) for s in(-1,1)]) for i,(n,k) in enumerate(MOODS.items())]]
    for n,(x,z) in FEET.items(): out.append(Bone('leg_'+n,'base',(x,10,z),[Cube((x-3,2,z-3),(6,8,6),'enamel_d',pl('enamel_d')),Cube((x-6,0,z-9),(12,3,15),'rubber',{'down':treads})]))
    # a tail: a paper clip
    out+=[Bone('tail','base',(0,13,33),[Cube((-3,12.5,29.6),(1,1,18),'chrome'),Cube((2,12.5,29.6),(1,1,22),'chrome'),Cube((-3,12.5,47.6),(4,1,1),'chrome'),Cube((0,12.5,37),(1,1,11),'chrome'),Cube((-5,12.5,51.6),(8,1,1),'chrome'),Cube((-5,12.5,36),(1,1,16),'chrome')]),
      *[Bone(f'box_{i+1}','arm',(0,37,z+8),[Cube((-17,35+(i==1),z),(34,4,18),'plate',PANEL),*[Cube((X(s,13.6,4),19+.2*i,z+(0 if i else 1)),(4,17,18-(0 if i else 1)),'plate',PANEL) for s in(-1,1)],*[Cube((x,39+(i==1),z+3),(3,2,12),'steel') for x in(-14,11)],*([Cube((-8,40,z+2),(16,3,13),'plate',{**P,'up':lambda im: lamp(im,10,7)})] if i==1 else [])]) for i,z in enumerate((-20,-3,14))]]
    return out
# ---- Animations ---------------------------------------------------------------------------------------------------------
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def body(x=0,y=0,z=0,up_=0,fwd=0,sc=ON): return {'body':((x,y,z),(0,up_,-fwd),sc)}
def mouth(a): return {'arm':((a,0,0),),'magazine':((-a*.3,0,0),),'spring':(None,None,(1,1+a*.05,1))}
def legs(fl=0,fr=0,bl=0,br=0,out=0): return {'leg_front_left':((fl,0,-out),),'leg_front_right':((fr,0,out),),'leg_back_left':((bl,0,-out),),'leg_back_right':((br,0,out),)}
def tail(x=30,y=0,z=0): return {'tail':((-x,y,z),)}
def tooth(on=1,y=0): return {'staple':(None,(0,y,0),ON if on else OFF)}
def off(a=0,b=0,c=0): return {'box_1':((a,0,0),(0,abs(a)*.1,0)),'box_2':((0,0,b),(0,abs(b)*.1,0)),'box_3':((-c,0,0),(0,abs(c)*.1,0))}
REST=up(mouth(9),tail(),legs(),tooth(),off())
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add; pi=math.pi; sn=math.sin
    calm=lambda t:(lambda w:up(body(0,0,0,.6*abs(sn(w))),mouth(9+2*sn(w)),tail(34,16*sn(4*w))))(2*pi*t)
    A('idle',2,'loop',[(round(.1*i,2),calm(i/20)) for i in range(21)],[('face',0),('face_squint',1.5),('face',1.6)])
    # Hop, hop: it has never learned to walk.
    A('move',.6,'loop',[(0,up(body(4,0,0,-2,0,(1.05,.92,1.03)),mouth(4),legs(-8,-8,8,8),tail(20))),(.1,up(body(10,0,0,7,2),mouth(14),legs(-34,-30,30,34),tail(10)),OUT),(.25,up(body(2,0,3,13,3),mouth(22),legs(-44,-40,40,44),tail(0)),S),(.4,up(body(-9,0,0,7,2),mouth(18),legs(16,20,-12,-16),tail(44)),S),(.5,up(body(-3,0,0,-1,0,(1.05,.93,1.03)),mouth(2),legs(),tail(54)),IN),(.6,up(body(4,0,0,-2,0,(1.05,.92,1.03)),mouth(4),legs(-8,-8,8,8),tail(20)),S)],[('face',0)])
    shut=up(mouth(0),tail(0),legs())
    A('spawn',1.6,'once',[(0,up(shut,root(sc=(.01,)*3))),(.2,up(shut,root(Z,Z,(1.04,.95,1.04))),Q),(.3,shut,S),(.6,up(shut,mouth(3)),S),(.7,shut,IN),(.8,up(shut,mouth(5)),S),(.85,shut,IN),(1.05,up(body(10,0,0,14),mouth(46),legs(-30,-30,20,20),tail(50)),OUT),(1.15,up(body(4,0,0,9),mouth(50),legs(-20,-20,14,14),tail(50))),(1.3,up(body(0,0,0,-1,0,(1.05,.93,1.04)),mouth(2),tail(20)),IN),(1.6,calm(0),S)],[('face_squint',0),('face_wide',.6),('face_glad',.95),('face',1.35)])
    # The behind goes from side to side, and then it is in the air.
    aim=lambda s=0,k=1:up(body(-7*k,5*s,2*s,-1*k,-6*k),mouth(14+26*k),legs(18*k,18*k,-10*k,-10*k),tail(56,30*s))
    A('telegraph_bite',1,'hold',[(0,calm(0)),(.2,aim(0),OUT),*[(round(.3+.1*n,2),aim((-1)**n),S) for n in range(6)],(.9,aim(0,1.15),S),(1,aim(0,1.2))],[('face',0),('face_wide',.15),('face_mad',.8)])
    down=up(body(-13,0,0,2,2),mouth(0),legs(10,10,-34,-34),tail(60),tooth(1,-4))
    A('attack_bite',.6,'once',[(0,aim(0,1.2)),(.05,up(body(16,0,0,10,6),mouth(50),legs(-30,-30,36,36),tail(6)),OUT),(.15,up(body(6,0,0,24,8),mouth(62),legs(-46,-46,46,46),tail(0))),(.25,up(body(-18,0,0,14,8),mouth(44),legs(10,10,20,20),tail(50)),IN),(.3,down,IN),(.35,up(down,body(-15,0,0,1,2,(1.05,.93,1.03)))),(.5,down,S),(.6,down)],[('face_mad',0),('face_squint',.3)])
    # Through the paper, and the paper holds on.
    def tug(t): w=2*pi*t; p=max(0,sn(w)); return up(body(-13-6*p+1.2*sn(6*w),4*sn(2*w),0,2+3*p,2-7*p),mouth(0),legs(24*p,24*p,-34+30*sn(5*w),-34-30*sn(5*w)),tail(50+12*p,14*sn(5*w)),tooth(1,-4))
    A('stuck',1.5,'loop',[(round(.05*i,2),tug(i/30)) for i in range(31)],[('face_squint',0),('face_wide',.8),('face_squint',1.2)])
    gape=lambda s=0:up(body(6,s,0,1,-4),mouth(50+s),legs(-6,-6,6,6),tail(10),tooth(1,1))
    A('telegraph_strip',.8,'hold',[(0,calm(0)),(.25,gape(),OUT),*[(round(.35+.05*n,2),gape((-1)**n*1.4)) for n in range(9)],(.8,gape(0))],[('face',0),('face_mad',.15)])
    kick=[]
    for n in range(5): kick+=[(round(.05+.1*n,2),up(gape(),body(-2,-12+6*n,0,0,5),mouth(24),tooth(0)),IN),(round(.1+.1*n,2),up(gape(),body(6,-9+6*n,0,2,-3),mouth(48),tooth(1)))]
    A('attack_strip',.8,'once',[(0,gape(0)),*kick,(.6,up(body(0),mouth(20)),S),(.8,calm(0),S)],[('face_mad',0),('face_squint',.55),('face',.7)])
    rear=lambda s=0:up(body(24+s,0,s,9,-6),mouth(28+s),legs(-20,-20,-24,-24,6),tail(-6))
    A('telegraph_clack',1,'hold',[(0,calm(0)),(.2,up(body(-3,0,0,-2,0,(1.04,.94,1.02)),mouth(2)),S),(.55,rear(),OUT),*[(round(.65+.05*n,2),rear((-1)**n*1.2)) for n in range(7)],(1,rear(0))],[('face',0),('face_mad',.3)])
    slam=up(body(-4,0,0,-1,0,(1.08,.88,1.05)),mouth(0),legs(0,0,0,0,14),tail(60))
    A('attack_clack',.8,'once',[(0,rear(0)),(.1,slam,IN),(.15,up(body(0,0,0,1),mouth(8),tail(50))),(.25,up(rear(),body(17,0,0,10,-3)),OUT),(.35,up(rear(),body(19,0,0,10,-3),mouth(34))),(.4,slam,IN),(.45,up(body(0,0,0,2),mouth(10),tail(50))),(.55,up(body(0,0,0,0),mouth(4)),S),(.8,calm(0),S)],[('face_mad',0),('face_squint',.4),('face',.65)])
    # It has watched how you do that.
    look=lambda k,s=0:up(body(4,0,-7*k,1*k),mouth(12),legs(0,-60*k-8*s,0,0),tail(40,24*s))
    A('telegraph_tab',2,'hold',[(0,calm(0)),(.3,look(.3),S),(.7,look(.3,1),S),(1,look(1),OUT),*[(round(1.15+.15*n,2),look(1,(-1)**n),S) for n in range(5)],(2,look(1.1),S)],[('face',0),('face_up',.25),('face_glad',1.1),('face_mad',1.75)])
    A('attack_tab',.5,'once',[(0,look(1.1)),(.1,up(body(-3,0,4,0,2),mouth(2),legs(0,16,0,0),tail(50)),IN),(.2,up(body(-2,0,3,0,2),mouth(6),legs(0,10,0,0),tail(50))),(.5,calm(0),S)],[('face_mad',0),('face_glad',.1)])
    # On its hood, feet up.
    def back(t,k=1): w=2*pi*t; return up(root((0,0,180+7*sn(w)),(-2*sn(w),42,0)),body(2*sn(2*w)),mouth(16+7*sn(2*w)),legs(40*sn(3*w)*k,-40*sn(3*w)*k,-40*sn(3*w+1)*k,40*sn(3*w+1)*k,8),tail(20,26*sn(3*w)))
    A('yanked',.7,'hold',[(0,down),(.1,up(root((0,0,20),(0,16,0)),down),OUT),(.25,up(root((0,0,85),(0,40,0)),body(0),mouth(30),legs(30,-30,-30,30,10),tail(0))),(.4,up(root((0,0,150),(0,54,0)),body(0),mouth(44),legs(-30,30,30,-30,14),tail(40))),(.55,up(root((0,0,180),(0,48,0),(1.05,1,1.05)),body(0),mouth(4),legs(0,0,0,0,20),tail(60)),IN),(.7,back(0),S)],[('face_wide',0),('face_dizzy',.5)])
    A('stunned',2,'loop',[(round(.05*i,2),back(i/40)) for i in range(41)],[('face_dizzy',0)])
    strain=lambda s:up(body(0,2*s,1.5*s,1),mouth(4+3*s),off(3+2*s,3*s,3-2*s),legs(6*s,-6*s,-6*s,6*s),tail(40,12*s))
    A('strain',1,'loop',[(round(.05*i,2),strain((-1)**i)) for i in range(21)],[('face_squint',0)])
    A('break',1.5,'once',[(0,back(0)),*[(round(.05*n,2),up(back(n/40),off(n*(n%2),n*1.4*(n%2),n*(n%2)))) for n in range(1,14)],(.8,up(root((0,0,130),(0,62,0)),off(60,70,60),body(0),mouth(50),legs(-30,-30,30,30)),OUT),(.95,up(root((0,0,40),(0,44,0)),off(80,90,80),body(4),mouth(40),legs(-30,-30,30,30))),(1.1,up(root(),off(),body(-3,0,0,-1,0,(1.07,.9,1.04)),mouth(0),legs(0,0,0,0,10)),IN),(1.25,up(body(4,0,0,3),mouth(22),legs(),tail(50))),(1.5,calm(0),S)],[('face_dizzy',0),('face_wide',.7),('face_mad',1.2)])
    glee=lambda t:(lambda w:up(body(5*sn(2*w),0,6*sn(w),7*abs(sn(w))),mouth(16+14*sn(2*w)),legs(-20*abs(sn(w)),-20*abs(sn(w)),20*abs(sn(w)),20*abs(sn(w))),tail(40,40*sn(4*w))))(2*pi*t)
    # Puts the page back, with its tongue between its teeth if it had one.
    care=lambda a,b=0:up(body(-6,0,0,-1,3),mouth(a),legs(8,8,-6,-6),tail(30,b),tooth(1,-1 if a<8 else 0))
    A('freed',4,'once',[(0,calm(0)),(.15,up(body(0,0,12,2),mouth(6),tail(20,20))),*[(round(.25+.1*n,2),up(body(0,0,(-1)**n*(13-n),2),mouth(6),tail(20,(-1)**n*26)),S) for n in range(8)],(1.2,up(body(0),mouth(9)),S),(1.5,care(26),S),(1.8,care(28,8),S),(2.3,care(6),S),(2.4,care(0),IN),(2.6,care(0)),(2.9,care(26),S),(3.05,up(body(-4,14,0),mouth(20),tail(30)),S),(3.3,up(body(-4,14,0),mouth(20),tail(30,10))),(3.5,care(2),S),(3.6,care(0),IN),(4,glee(0),S)],[('face',0),('face_squint',.2),('face_up',1.2),('face_squint',2.25),('face',2.75),('face_squint',3.45),('face_glad',3.7)])
    A('happy',1.2,'loop',[(round(.05*i,2),glee(i/24)) for i in range(25)],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=whole(tool()); deliver_shared('stapler',b,plant(b,moves(),leave=('spawn','death','hurt')),[2.6,2.2,1.8],(512,256),lit=())
