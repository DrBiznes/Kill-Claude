"""The Drifters, The Frontier's locals (docs/layers/frontier/README.md 6a): tumbleweeds on two boots. One body, ten hats, four paints.

    python3 art/scripts/drifter.py      needs Pillow

Made and moved like the other locals (townsfolk.py). Paints: drifter_1 straw, _2 brown, _3 green sage, and _4 gray lint for the gang.
Code shows one hat_ bone, and one of the hold_ bones or none. `hide` pulls everything in, and then `roll` rolls the ball.
"""
import townsfolk as tf
from townsfolk import *
from PIL import ImageDraw
tones('black','2B2A30','47464F','1A191E','35343B','1A191E')
tones('brownfelt','6B4630','8A6046','4A2F20','7A5239','4A2F20')
tones('white','EFE8DA','FFFBF0','CBC1AC','F6F0E3','CBC1AC')
tones('cap','6F7480','8C919C','4F535D','7D828D','4F535D')
tones('denim','4A6A8E','6A8AAE','334C6A','587A9E','334C6A')
def wicker(seed,holes=True,face=False):
    """Twigs laid over each other, with air between them."""
    def f(im):
        W,H=im.size; b,l,d,_,_=MAT['v']
        if holes: im.paste(CLEAR,(0,0,W,H))
        else: im.paste(tuple(round(v*.62) for v in d[:3])+(255,),(0,0,W,H))
        D=ImageDraw.Draw(im)
        for i in range((W+H)*(5 if holes else 2)//6):
            x=noise(i,seed,3)*W//97; y=noise(seed,i,5)*H//97; a=noise(i,seed+9,7)/97*math.pi; r=3+noise(i,i,seed)%4
            D.line((x-r*math.cos(a),y-r*math.sin(a),x+r*math.cos(a),y+r*math.sin(a)),fill=(d,b,b,l)[i%4])
        if face:   # combed flat where it looks out
            for y in range(1,7):
                for x in range(W): im.putpixel((x,y),b if (x+y*2)%5 else d)
            dots(8,((1,2,2,3),(5,2,2,3)),((3,6),(4,6)))(im)
    return f
def ball():
    W=lambda s,**k:{f:wicker(s+i,**k) for i,f in enumerate(ALL)}; y=9.4
    return [Cube((-4.5,y-4.5,-4.5),(9,9,9),'v',W(1,holes=False)),Cube((-5.5,y-5.5,-5.5),(11,11,11),'v',W(11)),Cube((-6.5,y-4,-4),(13,8,8),'v',W(21)),Cube((-4,y-6.5,-4),(8,13,8),'v',W(31)),Cube((-4,y-4,-6.5),(8,8,13),'v',{**W(41),'north':wicker(41,face=True)})]
def ribbon(c,y=None): return {f:(lambda im:im.paste(h(c),(0,im.size[1]-1 if y is None else y,im.size[0],im.size[1] if y is None else y+1))) for f in SIDES4}
def hats():
    Y=15.4; B=lambda n,c: Bone('hat_'+n,'hat',(0,Y,0),c)
    star=lambda im:grid(im,im.size[0]//2-1,0,[".#.","###","#.#"],{'#':h('F0C044')})
    def gap(im): im.paste(CLEAR,(2,2,im.size[0]-2,im.size[1]))
    return [
     B('sheriff',[Cube((-6,Y,-5),(12,1,10),'brownfelt'),Cube((-3.5,Y+.8,-3.5),(7,4,7),'brownfelt',{**ribbon('3C261B'),'north':star})]),
     # Round the whole face, like the hoop of a covered wagon.
     B('bonnet',[Cube((-7,Y-1.4,-6),(14,3,9),'white'),Cube((-8,Y-9.4,-8),(16,12,2),'white',{f:(lambda im:im.paste(CLEAR,(2,2,im.size[0]-2,im.size[1]))) for f in('north','south')}|{'down':lambda im:im.paste(CLEAR,(2,0,im.size[0]-2,im.size[1]))}),Cube((-4,Y-6,5.6),(8,7,2),'white'),Cube((-2.5,Y-12,-7.6),(5,2,1),'cloth')]),
     B('bowler',[Cube((-4.5,Y,-4.5),(9,1,9),'black'),Cube((-3,Y+.8,-3),(6,3,6),'black',ribbon('7A2A2C')),Cube((-2.5,Y+3.6,-2.5),(5,1,5),'black')]),
     B('ten_gallon',[Cube((-7.5,Y,-6),(15,1,12),'white'),Cube((-8,Y+.7,-4),(2,1,8),'white'),Cube((6,Y+.7,-4),(2,1,8),'white'),Cube((-4,Y+.8,-4),(8,7,8),'white',ribbon('B93A2E')),Cube((-3,Y+7.6,-3),(6,1,2),'white'),Cube((-3,Y+7.6,1),(6,1,2),'white')]),
     B('boss',[Cube((-6.5,Y,-5.5),(13,1,11),'black'),Cube((-3.5,Y+.8,-3.5),(7,5,7),'black',ribbon('D3A13F'))]),
     B('battered',[Cube((-6,Y-.2,-5),(7,1,10),'cap'),Cube((1,Y+.3,-5),(5,1,10),'cap'),Cube((-3.5,Y+.6,-3.5),(7,3,7),'cap',ribbon('3E3C42')),Cube((-3,Y+3.4,-1),(5,1,4),'cap')]),
     B('flat_cap',[Cube((-4.5,Y+.2,-3.5),(9,2,8),'denim'),Cube((-3.5,Y,-6.5),(7,1,4),'denim')]),
     B('straw',[Cube((-7,Y,-7),(14,1,14),'straw',{'up':lambda im:[im.putpixel((x,y),MAT['straw'][2]) for x in range(14) for y in range(14) if (x+y)%3==0]}),Cube((-3,Y+.8,-3),(6,3,6),'straw',ribbon('8C4A3A'))]),
     B('narrow',[Cube((-4,Y,-4.5),(8,1,9),'brownfelt'),Cube((-2.5,Y+.8,-3),(5,6,6),'brownfelt',ribbon('5E8F6A'))]),
     B('fisher',[Cube((-5.5,Y-1,-5.5),(11,1,11),'gilt'),Cube((-4,Y-.2,-4),(8,3,8),'gilt'),Cube((-2.5,Y+2.6,-2.5),(5,1,5),'gilt'),Cube((4,Y+.6,-1),(1,2,1),'v')])]
def drifter():
    x,y=6.8,6
    return [Bone('root',None,Z),*[Bone(f'leg_{n}','root',(2.2*s,3.4,0),[Cube((2.2*s-1.5,1,-1.5),(3,3,3),'brownfelt'),Cube((2.2*s-1.5,0,-3.2),(3,2,5),'boot'),Cube((2.2*s-.5,1,1.4),(1,1,1),'gilt')]) for s,n in((-1,'left'),(1,'right'))],
        Bone('body','root',(0,3,0),ball()),limbs('left',6.6,10,'twig','v'),limbs('right',6.6,10,'twig','v'),apron(6,4,4,-6.6),
        Bone('hat','body',(0,15.4,0)),*hats(),*things(x,y),
        # The star is too big for the sheriff.
        Bone('hold_star','arm_left',(-6.6,y,0),[Cube((-9.6,y-5,-1.6),(6,6,1),'gilt',{f:(lambda im:(im.paste(CLEAR,(0,0,6,6)),grid(im,0,0,["..##..","######",".####.",".####.","##..##","#....#"],{'#':MAT['gilt'][0]}))) for f in('north','south')})]),
        Bone('hold_rag','arm_right',(x,y,0),[Cube((x-1.5,y-2,-1.5),(3,2,3),'white')]),
        Bone('hold_tape','arm_right',(x,y,0),[Cube((x-1,y-2,-1),(2,2,2),'gilt'),Cube((x-.5,y-10,-.2),(1,8,0),'white',{f:(lambda im:[im.putpixel((0,q),S1) for q in range(0,8,2)]) for f in('north','south')},['north','south'])]),
        Bone('hold_book','arm_left',(-6.6,y,0),[Cube((-9,y-3,-1.5),(5,4,1),'boot',{'south':lambda im:(im.paste(MAT['white'][0],(0,0,5,4)),[im.putpixel((q,r),h('8C8268')) for q in range(4) for r in(1,3)])})]),
        Bone('hold_pencil','arm_right',(x,y,0),[Cube((x-.5,y-4,-.5),(1,4,1),'straw')]),
        Bone('hold_case','arm_right',(x,y,0),[Cube((x-1.5,y-5.2,-4),(3,5,8),'oak',{f:(lambda im:(im.paste(MAT['boot'][0],(1,0,2,im.size[1])),im.paste(MAT['boot'][0],(im.size[0]-2,0,im.size[0]-1,im.size[1])))) for f in('east','west')})]),
        Bone('hold_knife','arm_right',(x,y,0),[Cube((x-.5,y-5,-.5),(1,5,1),'twig')])]
NAME='drifter'; PAINTS=paints(('CDA865','E8CC92','9A7A40','DAB878','9A7A40'),('9C7048','BE946A','6E4C2E','AC8058','6E4C2E'),('9AA070','BCC296','6E744A','AAB082','6E744A'),('A7A9B2','CBCDD4','7C7E88','B8BAC2','7C7E88'))
END={'body':(Z,(0,-2.8,0)),'hat':(Z,(0,-1,0))}
tf.HIDE[NAME]=(END,{'body':(Z,(0,1.5,0)),'hat':((0,0,5),(0,2.5,0))}); tf.TOP[NAME]='hat'; tf.SHAPE[NAME]=(8,15); tf.UP[NAME]=118; tf.SIT[NAME]=2.6; tf.GLASS_AT[NAME]=(1.6,-2.2,-1.4)
own=tf.moves
def moves(name):
    out=own(name)
    if name!=NAME: return out
    M=Plain({'arm_left':((0,0,-9),),'arm_right':((0,0,9),)}); A=M.add; t=lambda y=0,z=0,x=0:{'hat':((x,0,z),(0,y,0))}; sn=lambda q:math.sin(2*math.pi*q)
    gone=tuck(0,0); up_=lambda i,k:up(END,gone,{'root':((-360*i/k,0,0),(0,0,0))})
    # Rolls forward about its own middle, 6.6 px up. The hat stays on top the right way up, whatever goes on under it.
    def ro(q):
        a=-360*q; r=math.radians(a); c=6.6; ry,rz=c-c*math.cos(r)+.7*abs(sn(q*2)),-c*math.sin(r)
        dy,dz=12.6+1.2*abs(sn(q*2))-ry,-rz; ty,tz=dy*math.cos(-r)-dz*math.sin(-r),dy*math.sin(-r)+dz*math.cos(-r)
        g={k:v for k,v in END.items() if k!='body'}; g['body']=END['body']; low=END['body'][1][1]
        return up(g,gone,{'root':((round(a,1),0,0),(0,round(ry,2),round(rz,2))),'hat':((round(-a,1),0,0),(0,round(ty-15.4-low+1-(0),2),round(tz,2))),'apron':(None,None,OFF)})
    A('roll',.8,'loop',[(round(.05*i,2),ro(i/16)) for i in range(17)])
    # Looks at the star, breathes on it, rubs it.
    rub_=lambda s,b=0:up(bd((-6-b,-10,0)),t(0,0,0),arm('left',72,-8,-18),arm('right',74+6*s,-10+10*s,-26),{'hold_star':((-60,0,0),),'hold_rag':((-60,0,0),)})
    A('polish',2,'loop',[(0,rub_(0))]+[(round(.15*i,2),rub_((-1)**i),S) for i in range(1,9)]+[(1.5,rub_(0,10),S),(1.75,rub_(0,10)),(2,rub_(0),S)])
    # How tall are you? How wide?
    A('measure',3,'loop',[(0,up(bd((4,0,0)),t(),arm('left',0,9),arm('right',150,6),{'hold_tape':((-150,0,0),)})),(.6,up(bd((6,0,-3)),t(1),arm('left',0,9),arm('right',160,6),{'hold_tape':((-160,0,0),)}),S),(1,up(bd((6,0,-3)),t(),arm('left',0,9),arm('right',160,6),{'hold_tape':((-160,0,0),)})),(1.5,up(bd((0,0,4)),t(0,-4),arm('left',88,40),arm('right',88,40),{'hold_tape':((-88,0,90),)}),S),(2,up(bd((0,0,-4)),t(0,4),arm('left',88,44),arm('right',88,44),{'hold_tape':((-88,0,90),)}),S),(2.4,up(bd((-10,0,0)),t(.6),arm('left',10,9),arm('right',70,9),{'hold_tape':((-70,0,0),)}),S),(3,up(bd((4,0,0)),t(),arm('left',0,9),arm('right',150,6),{'hold_tape':((-150,0,0),)}),S)])
    book=lambda y=0,w=0,x=-6:up(bd((x,y,0)),t(0,0),arm('left',66,-12,-16),arm('right',62,-14+w,-26),{'hold_book':((-38,0,0),),'hold_pencil':((-40,0,14),)})
    A('read',3,'loop',[(0,book(-6)),(1.1,book(6)),(1.25,book(-6,0,-8),S),(2.3,book(6,0,-8)),(2.45,book(0,0,6),S),(2.8,book(0,0,6)),(3,book(-6),S)])
    A('write',3,'loop',[(round(.1*i,2),book(-4+4*(i%20)/20,4*(-1)**i+6*(i%20)/20)) for i in range(20)]+[(2.1,book(8,0,8),S),(2.8,book(8,0,9)),(3,book(-4,4),S)])
    nap=lambda q:up(bd((-14+2*sn(q),0,3),(0,-2.6+.3*sn(q),0),(1+.02*sn(q),1+.03*sn(q),1)),t(-1.2,0,-14),arms(-6,16),lg((82,8,0),(82,-8,0),(0,-1.2,0)))
    A('sleep',3,'loop',[(round(.25*i,2),nap(i/12)) for i in range(13)])
    # With a suitcase, for a coach. Up on its toes, down again.
    wait=lambda y,x,l=0,r=0:up(bd((x,y,0),(0,l*.8,0)),t(.4*l),arm('left',0,9),arm('right',0,5),lg(0,0,(0,0,0)))
    A('wait',4,'loop',[(0,wait(0,0)),(.6,wait(34,0),S),(1.4,wait(36,2,1),S),(1.6,wait(36,2)),(2.2,wait(-34,0),S),(3,wait(-36,2,1),S),(3.2,wait(-36,2)),(4,wait(0,0),S)])
    cut=lambda s:up(bd((-8,0,0),(0,-2.6,0)),t(),lg((82,8,0),(82,-8,0),(0,-1.2,0)),arm('left',66,-14,-10),arm('right',70+14*s,-14,-24),{'hold_knife':((-30,0,-40),)})
    A('whittle',1.5,'loop',[(0,cut(1)),(.2,cut(-1),IN),(.75,cut(1),S),(.95,cut(-1),IN),(1.5,cut(1),S)])
    out.update(M.out); return out
tf.moves=moves; tf.FOLK[NAME]=(drifter,PAINTS,(256,128))
if __name__=='__main__': tf.main([NAME])
