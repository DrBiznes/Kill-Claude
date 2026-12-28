"""The Frontier's Quickdraw (docs/layers/frontier/README.md 6d): one of the crew, dressed for the part. 0.8 x 1.9.

    python3 art/scripts/quickdraw.py      needs Pillow

Stands still with a hand at its hip for 1.2 s, then one fast shot. Hit while it waits it fumbles: `stunned`, a loop, chasing its own revolver through the air.
The copied mistake: both holsters are on the same hip.
"""
from branch_kit import *
from boss_kit import KEY
from paper_kit import tones
KEY['o']=OR
tones('felt','5A3A2A','7A523C','3C261B','684533','3C261B')
tones('duster','B08A5C','CBA878','84643E','BC9768','84643E')
tones('scarf','C8402F','E56A55','932B20','D6503E','932B20')
MOODS=('face','face_mad','face_wide')
def quick():
    calm=["........",".wwwwww.","..wwww.."]; mad=["........",".oooooo.","........"]; wide=[".oo..oo.",".oo..oo.","........"]
    star=lambda im:grid(im,1,1,[".#.","###","#.#"],{'#':GO})
    def hem(im):
        W,H=im.size
        for x in range(W):
            if x%3==1: im.putpixel((x,H-1),(0,0,0,0))
    def leg(n,s): return [Bone(f'leg_{n}','root',(2.5*s,10,0),[Cube((2.5*s-1.5,5,-1.5),(3,6,3),'slate')]),Bone(f'shin_{n}',f'leg_{n}',(2.5*s,5.5,0),[Cube((2.5*s-1.5,1,-1.5),(3,5,3),'felt'),Cube((2.5*s-1.5,0,-3.5),(3,2,5),'felt'),Cube((2.5*s-.5,1,1.5),(1,1,2),'brass')])]
    def limb(n,s):
        x=5.5*s; return [Bone(f'arm_{n}','body',(x,20,0),[Cube((x-1.5,15,-1.5),(3,6,3),'duster')]),Bone(f'fore_{n}',f'arm_{n}',(x,15.5,0),[Cube((x-1,10.5,-1),(2,5,2),'ivory'),Cube((x-1.5,9,-1.5),(3,2,3),'slate')])]
    return whole([Bone('root',None,Z),*leg('left',-1),*leg('right',1),
      Bone('body','root',(0,10,0),[Cube((-4,10,-2.5),(8,11,5),'ivory'),Cube((-5,9.5,-2),(10,11,5),'duster',{'north':lambda im:im.paste((0,0,0,0),(1,0,im.size[0]-1,im.size[1]))}),Cube((-4.5,9.8,-3),(9,2,6),'felt',{'north':lambda im:im.paste(GO,(4,0,6,2))}),Cube((1,16,-3),(5,5,0),'ivory',{'north':lambda im:(im.paste((0,0,0,0),(0,0,*im.size)),star(im))},['north']),
        Cube((4.6,6,-2.6),(1,5,2),'felt'),Cube((4.6,6,.4),(1,5,2),'felt')]),
      Bone('coat','body',(0,10,2),[Cube((-5,3,2.2),(10,7,1),'duster',{k:hem for k in('north','south')})]),
      Bone('head','body',(0,21,0),[Cube((-3.5,21,-3.5),(7,6,7),'ivory'),Cube((-4,20.5,-4),(8,3,8),'scarf',{'north':lambda im:grid(im,1,1,[".#..#.","......"],{'#':WHITE})}),Cube((-1,18.5,-4.2),(2,2,1),'scarf'),Cube((-3.7,23.5,-3.8),(7,3,1),'dark')]),
      *faces('head',(0,25,-3.8),(-4,23.4,-3.86),{'face':calm,'face_mad':mad,'face_wide':wide}),
      Bone('hat','head',(0,27,0),[Cube((-7,26.6,-6),(14,1,12),'felt'),Cube((-3.5,27.4,-3.5),(7,4,7),'felt',{k:(lambda im:im.paste(GO,(0,2,im.size[0],3))) for k in SIDES})]),
      *limb('left',-1),*limb('right',1),
      Bone('gun','fore_right',(5.5,10,0),[Cube((5,5,-1),(1,5,2),'grey'),Cube((5,9,.5),(1,2,2),'felt')]),
      Bone('loose','root',(0,24,-7),[Cube((-.5,23,-10),(1,2,5),'grey'),Cube((-.5,21.5,-6),(1,3,2),'felt')])])
def moves():
    M=Moves(MOODS); A=M.add; sn=lambda t:math.sin(2*math.pi*t)
    B=lambda x=0,y=0,z=0,pos=Z,sc=ON:{'body':((x,y,z),pos,sc)}; H=lambda x=0,y=0,z=0:{'head':((x,y,z),)}; hat=lambda x=0,y=0,z=0:{'hat':((x,0,z),(0,y,0))}; coat=lambda a:{'coat':((a,0,0),)}
    fore=lambda l,r=None,o=0:{'fore_left':((l,0,o),),'fore_right':((l if r is None else r,0,-o),)}; gun=lambda on=False:{'gun':(None,None,ON if on else OFF),'loose':(None,None,OFF)}
    # bow legs. l, r: thigh forward; the shin makes up for it unless told otherwise
    def legs(l=0,r=0,kl=0,kr=0,o=9,drop=0): return {'leg_left':((l,0,-o),(0,-drop,0)),'leg_right':((r,0,o),(0,-drop,0)),'shin_left':((-kl,0,o*1.6),),'shin_right':((-kr,0,-o*1.6),)}
    ready=lambda s=0,k=0:up(legs(2,2,4,4,13),B(4,-10*k,1.5*s,(.3*s,-.5,0)),H(-6,10*k,0),hat(-6*k),arm('left',4,20+6*k),arm('right',-8-10*k,26+6*k),fore(30,40+8*s),coat(-8),gun())
    A('idle',2,'loop',[(round(.1*i,2),(lambda t:up(legs(0,0,0,0,10),B(1,0,2*sn(t),(.4*sn(t),0,0)),H(0,12*sn(t)),hat(),arm('left',0,14+2*sn(2*t)),arm('right',0,14-2*sn(2*t)),fore(16+4*sn(2*t)),coat(-4+3*sn(t)),gun()))(i/20)) for i in range(21)])
    step=lambda t:up(legs(26*sn(t),-26*sn(t),max(0,34*math.cos(2*math.pi*t)),max(0,-34*math.cos(2*math.pi*t)),10),B(-4,8*sn(t),5*sn(t),(0,.8*abs(sn(t)),0)),H(2,-6*sn(t),-3*sn(t)),hat(3*sn(2*t)),arm('left',-22*sn(t),16),arm('right',22*sn(t),16),fore(20),coat(-14+6*sn(2*t)),gun())
    A('move',.8,'loop',[(round(.05*i,2),step(i/16)) for i in range(17)])
    # High noon: the hand hangs in the air, the fingers want to.
    A('telegraph_draw',1.2,'hold',[(0,up(legs(0,0,0,0,10),B(1),H(),hat(),arms(0,14),fore(16),coat(-4),gun())),(.2,ready(),OUT),*[(round(.25+.05*n,2),ready((-1)**n*(.3 if n<10 else .8),min(1,n/12))) for n in range(17)],(1.1,ready(0,1.1)),(1.2,ready(0,1.15))],[('face',0),('face_mad',.4)])
    shot=lambda k=0:up(legs(8,-8,4,4,13),B(3+4*k,-34,0,(0,0,.6*k)),H(-2,34),hat(-4*k),arm('left',-14,34),arm('right',84+16*k,-6),fore(30,8+10*k),coat(-20),gun(True))
    A('attack_draw',.6,'once',[(0,up(ready(0,1.15),gun())),(.05,up(shot(1.3)),Q),(.1,up(shot(.7))),(.2,shot(0),S),(.35,up(shot(0),arm('right',62,4),fore(30,64)),S),(.45,up(shot(0),arm('right',6,16),fore(30,10),gun(True)),S),(.5,up(shot(0),B(2,-10),arm('right',-4,14),fore(20,20),gun())),(.6,up(legs(0,0,0,0,10),B(1),H(),hat(),arms(0,14),fore(16),coat(-4),gun()),S)],[('face_mad',0),('face',.45)])
    # It has the thing, it doesn't have the thing.
    def juggle(t):
        s=1 if t<.5 else -1; u=(t%.5)*2; y=9*4*u*(1-u); x=s*(3.5-7*u); l=u if s>0 else 1-u
        return up(legs(6*s,-6*s,8,8,12),B(-2,6*s,-4*s*math.cos(math.pi*u)),H(6+16*(4*u*(1-u)),-x*2),hat(-4,1.2*u*(1-u)*4,4*s),arm('left',78+14*sn(2*t),-8),arm('right',78-14*sn(2*t),-8),fore(38+20*sn(2*t+.2),38-20*sn(2*t+.2)),coat(-10+6*sn(2*t)),{'gun':(None,None,OFF),'loose':((0,0,20*s),(x,-7+y,-3),ON)})
    A('stunned',1,'loop',[(round(.05*i,2),juggle(min(i/20,.9999) if i<20 else 0)) for i in range(21)],[('face_wide',0)])
    M.out['stunned'][2]['loose']['rotation']=[(round(.05*i,2),(-36.0*i,0,0)) for i in range(21)]
    p=up(legs(0,0,0,0,10),B(1),H(),hat(),arms(0,14),fore(16),coat(-4),gun())
    M.add('spawn',.8,'once',[(0,up(p,{'root':(None,None,OFF)})),(.25,up(p,hat(0,5),{'root':(None,None,(.85,1.25,.85))}),Q),(.4,up(p,hat(0,1),B(-6),{'root':(None,None,(1.18,.85,1.18))}),S),(.6,up(p,H(-12),arm('right',150,-10),fore(16,40),{'root':(None,None,ON)}),S),(.8,p,S)])
    M.add('death',.6,'hold',[(0,p),(.15,up(p,B(12),H(16),hat(-10,4),arms(60,40)),OUT),(.35,up(p,{'root':((86,0,0),(0,2,4),ON)},arms(20,60),hat(-30,5)),IN),(.45,up(p,{'root':((86,0,0),(0,2,4),(1.05,)*3)},arms(20,60),hat(-20,4))),(.6,up(p,{'root':((86,0,0),(0,2,4),OFF)},arms(20,60),hat(-20,4)),IN)],[('face_wide',0)])
    M.out['hurt']=HURT
    return M.out
if __name__=='__main__': b=quick(); unflicker([Bone(q.n,q.p,q.piv,[c for c in q.c if all(c.sz)]) for q in b if any(all(c.sz) for c in q.c)]); deliver('quickdraw',b,plant(b,moves(),skip=('loose',)),[1.6,2.2,1],(128,64),(WHITE,OR))
