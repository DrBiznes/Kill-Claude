"""The enemies of batch C: Broadcaster, Captcha, Guardrail (docs/ENEMIES.md 8), made like next_crew.py.

    python3 art/scripts/next_crew_c.py      needs Pillow
"""
from next_crew import *

# ---- Broadcaster: four horns up a mast, 1.2 x 2.2 -----------------------------------------------------------------------

HORNS={1:(0,-1,19),2:(-1,0,22),3:(0,1,25),4:(1,0,29)}   # where each points (x, z) and how high its middle is
def broadcaster():
    calm=[".ii..ii.",".ii..ii.","........","..iiii..","........"]; mad=["oo....oo",".oo..oo.","..oooo..","..oooo..","........"]
    def mouth(im):
        W,H=im.size; im.paste(S1,(1,1,W-1,H-1)); im.paste(S3,(2,2,W-2,H-2)); im.paste(S1,(3,3,W-3,H-3)); im.paste(OR,(3,3,5,5))
    def hoop(im):
        for y in(2,im.size[1]-3): [im.putpixel((x,y),OAT2) for x in range(im.size[0])]
    P={f:hoop for f in('north','south','east','west')}
    def horn(i):
        dx,dz,y=HORNS[i]; m='slate' if i==3 else 'ivory'   # the third one came out of another box
        def part(near,length,w,mat,paint=None):   # a square piece, from `near` px off the mast outward
            lo,hi=near,near+length
            if dz: return Cube((-w/2,y-w/2,lo if dz>0 else -hi),(w,w,length),mat,paint)
            return Cube((lo if dx>0 else -hi,y-w/2,-w/2),(length,w,w),mat,paint)
        out={(0,-1):'north',(0,1):'south',(1,0):'east',(-1,0):'west'}[dx,dz]
        return Bone(f'horn_{i}','horns',(0,y,0),[part(1,3,2,'brass'),part(4,3,4,m),part(7,2,8,m,{out:mouth})])
    return [Bone('root',None,Z),Bone('legs','root',(0,5,0)),
     *[Bone(n,'legs',(x,5,0),[Cube((x-2,0,-4),(4,2,6),'slate'),Cube((x-1,2,-1),(2,4,2),'dark')]) for n,x in(('leg_left',-3.5),('leg_right',3.5))],
     Bone('body','root',(0,5,0),[Cube((-6,5,-5),(12,9,10),'ivory',P),Cube((-5,5.05,-6),(10,8,12),'ivory',P),Cube((-3,14,-3),(6,1,6),'slate')]),
     face('face','body',(0,9,-6),(-4,7,-6.06),calm,{'i':IV}),face('face_mad','body',(0,9,-6),(-4,7,-6.12),mad,{'o':OR}),
     Bone('horns','body',(0,15,0),[Cube((-1,15,-1),(2,18,2),'dark'),Cube((-1.5,33,-1.5),(3,2,3),'brass')]),*[horn(i) for i in(1,2,3,4)]]
def broadcaster_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    def each(f): return {f'horn_{i}':f(i,*HORNS[i][:2]) for i in HORNS}
    def puff(l,k): return each(lambda i,dx,dz: {'scale':[(0,ON)]+[(round(l*(i-1)/4+d,2),v,S) for d,v in((.05,ON),(l/8,(k,)*3),(l/4-.05,ON))]+[(l,ON)]})
    small,big=(.62,)*3,(1.2,)*3
    turned=lambda dx,dz,a:(-a*dz if dz else 0,0,a*dx)   # the mouth tips upward
    step=lambda s: ([(0,(18*s,0,0)),(.5,(-18*s,0,0)),(1,(18*s,0,0))],[(0,(0,.6,0)),(.25,(0,1.8 if s<0 else 0,0)),(.5,(0,.6,0)),(.75,(0,1.8 if s>0 else 0,0)),(1,(0,.6,0))])
    return {
     'idle':(2,'loop',{**puff(2,1.08),**tr(body=(None,wag(2,(0,-.4,0))),horns=wag(2,(0,0,-1.5),(0,0,1.5))),**F(2)}),
     'move':(1,'loop',{**tr(leg_left=step(1),leg_right=step(-1),body=([(0,Z),(.25,(0,0,-4),S),(.75,(0,0,4),S),(1,Z,S)],[(0,Z),(.25,(0,.8,0),S),(.5,Z,S),(.75,(0,.8,0),S),(1,Z,S)]),horns=[(0,Z),(.25,(0,0,-3),S),(.75,(0,0,3),S),(1,Z,S)]),**F(1)}),
     # Draws in: the horns shrink back to the mast and tip up, the barrel swells.
     'telegraph_ring':(.8,'hold',{**each(lambda i,dx,dz:{'rotation':[(0,Z),(.5,turned(dx,dz,38),OUT),(.8,turned(dx,dz,44))],'scale':[(0,ON),(.5,small,OUT),(.8,(.55,)*3)]}),
        **tr(body=(None,[(0,Z),(.5,(0,.5,0),S),(.8,(0,.5,0))],[(0,ON),(.5,(1.1,1.05,1.1),S),(.65,(1.14,1.06,1.14)),(.7,(1.11,1.05,1.11)),(.8,(1.15,1.06,1.15))])),**F(.8,.15)}),
     'attack_ring':(.5,'once',{**each(lambda i,dx,dz:{'rotation':[(0,turned(dx,dz,44)),(.1,turned(dx,dz,-6),Q),(.5,Z,S)],'scale':[(0,(.55,)*3),(.1,big,Q),(.25,(1.12,)*3),(.5,ON,S)]}),
        **tr(body=(None,[(0,(0,.5,0)),(.1,Z),(.5,Z)],[(0,(1.15,1.06,1.15)),(.1,(.94,.95,.94),Q),(.5,ON,S)])),**F(.5,0,.4)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**SPAWN(),**each(lambda i,dx,dz:{'scale':[(0,(.1,)*3),(round(.3+.05*i,2),(.1,)*3),(round(.4+.05*i,2),big,Q),(.75,ON),(.8,ON)]}),**F(.8)}),
     'death':(.6,'hold',{**tr(root=(None,None,GONE),horns=[(0,Z),(.35,(0,0,70),IN),(.6,(0,0,70))],body=([(0,Z),(.35,(0,0,16),IN),(.6,(0,0,16))],None)),**each(lambda i,dx,dz:{'rotation':[(0,Z),(.35,turned(dx,dz,-50),IN),(.6,turned(dx,dz,-50))]}),**F(.6)})}

# ---- Captcha: prove it, 1.4 x 1.8 --------------------------------------------------------------------------------------

SKY,HILL,ROAD=h('9CC6DA'),h('86A66A'),h('8C897F')
def tile(kind,pips=0,lit=False):
    """A blurred little street picture; the three that count carry one, two or three pips."""
    def f(im):
        if lit: im.paste(WH,(0,0,5,5)); im.putpixel((0,0),WHL)
        else:
            for y in range(5): [im.putpixel((x,y),SKY if y<2 else HILL if y<4 else ROAD) for x in range(5)]
            for x,y,c in {'pole':((2,0,S3),(2,1,S3),(2,2,S3),(2,3,S3),(3,0,CL)),'bus':((1,2,GO),(2,2,GO),(3,2,GO),(1,3,S3),(3,3,S3)),'hill':((1,1,HILL),(2,1,HILL),(2,0,HILL)),'tree':((3,1,h('4F7D3A')),(2,1,h('4F7D3A')),(3,2,h('6E4C2C')))}.get(kind,()): im.putpixel((x,y),c)
        for x,y in {0:(),1:((2,2),),2:((1,3),(3,1)),3:((1,3),(2,2),(3,1))}[pips]: im.putpixel((x,y),S1)
        if pips and not lit:
            for x in range(5):
                for y in range(5):
                    if im.getpixel((x,y))!=S1: im.putpixel((x,y),h('6A675F') if (x in(0,4) or y in(0,4)) else h('8C897F'))
    return f
def captcha():
    calm=["..i..i..",".ii..ii.","........","...ii...","........"]; mad=["o......o","oo....oo",".oo..oo.","..oooo..","........"]
    def behind(im): W,H=im.size; im.paste(S1,(1,1,W-1,H-1))
    def tick(im):     # what is there once the tiles are gone: a box with its tick, and that is where it hurts
        im.paste(IV,(0,0,8,8)); im.paste(S1,(1,1,7,7))
        for x,y in((2,4),(3,5),(4,4),(5,3),(6,2)): im.putpixel((x,y),WH)
    at=lambda c,r: (8.5-6*c-5,16-6*r)   # column and row as read from the front
    P=lambda c,r,paint,d,m='grey': Cube((at(c,r)[0],at(c,r)[1],-3-d),(5,5,1),m,{'north':paint})
    counts={1:(2,0),2:(0,1),3:(1,2)}; kinds=['pole','hill','bus','tree']
    rest=[P(c,r,tile(kinds[(c+2*r)%4]),0) for r in range(3) for c in range(3) if (c,r) not in counts.values()]
    return [Bone('root',None,Z),
     *[Bone(n,'root',(x,4,0),[Cube((x-2.5,0,-3),(5,2,6),'slate'),Cube((x-1,2,-1),(2,2,2),'dark')]) for n,x in(('foot_left',-5.5),('foot_right',5.5))],
     Bone('body','root',(0,4,0),[Cube((-10,3,-2),(20,20,4),'ivory',{'north':behind})]),
     # Sits inside the body, so it can't show between the tiles. `open` slides it out.
     Bone('check','body',(0,14,0),[Cube((-4,10,0),(8,8,0),'white',{'north':tick},['north'])]),
     Bone('tiles','body',(0,12.5,-2.5),rest),
     *[b for i,(c,r) in counts.items() for b in(Bone(f'panel_{i}','body',(at(c,r)[0]+2.5,at(c,r)[1]+2.5,-2.5),[P(c,r,tile('',i),0)]),
        Bone(f'panel_{i}_lit',f'panel_{i}',(at(c,r)[0]+2.5,at(c,r)[1]+2.5,-3),[Cube((at(c,r)[0],at(c,r)[1],-3.06),(5,5,0),'white',{'north':tile('',i,True)},['north'])]))],
     Bone('head','body',(0,23,0),[Cube((-5,23,-3),(10,6,6),'ivory')]),
     face('face','head',(0,26,-3),(-4,23.5,-3.06),calm,{'i':IV}),face('face_mad','head',(0,26,-3),(-4,23.5,-3.12),mad,{'o':OR}),
     # Two hands on the frame. One is the wrong colour.
     Bone('hand_left','body',(-10,12,0),[Cube((-12,10,-4),(3,5,3),'slate'),Cube((-11.5,10.5,-1),(2,2,4),'dark')]),Bone('hand_right','body',(10,12,0),[Cube((9,10,-4),(3,5,3),'oat'),Cube((9.5,10.5,-1),(2,2,4),'dark')])]
def captcha_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    step=lambda s: ([(0,(20*s,0,0)),(.4,(-20*s,0,0)),(.8,(20*s,0,0))],[(0,(0,.8,0)),(.2,(0,2 if s<0 else 0,0)),(.4,(0,.8,0)),(.6,(0,2 if s>0 else 0,0)),(.8,(0,.8,0))])
    gone=('tiles','panel_1','panel_2','panel_3'); flat=(1,.02,1)
    lean,out=(-22,0,0),(0,-1,-4)
    apart=lambda s:(-3*s,0,0)
    return {
     'idle':(2,'loop',{**tr(body=(None,wag(2,(0,-.4,0))),head=[(0,Z),(.2,(0,0,5)),(.9,(0,0,5)),(1,(0,14,-4),S),(1.7,(0,14,-4)),(2,Z,S)],hand_left=(None,[(0,Z),(1.2,Z),(1.3,(0,1,0)),(1.4,Z),(1.5,(0,1,0)),(1.6,Z),(2,Z)])),**F(2)}),
     'move':(.8,'loop',{**tr(foot_left=step(1),foot_right=step(-1),body=([(0,Z),(.2,(0,0,-4),S),(.6,(0,0,4),S),(.8,Z,S)],[(0,Z),(.2,(0,.8,0),S),(.4,Z,S),(.6,(0,.8,0),S),(.8,Z,S)]),head=[(0,Z),(.2,(0,0,6),S),(.6,(0,0,-6),S),(.8,Z,S)]),**F(.8)}),
     'telegraph_shot':(.6,'hold',{**tr(head=([(0,Z),(.35,lean,OUT),(.6,(-26,0,0))],[(0,Z),(.35,out,OUT),(.6,(0,-1,-4.5))],[(0,ON),(.35,ON),(.6,(1.12,)*3)]),body=([(0,Z),(.35,(5,0,0),OUT),(.6,(6,0,0))],None)),**F(.6,.1)}),
     'attack_shot':(.4,'once',{**tr(head=([(0,(-26,0,0)),(.05,(14,0,0),Q),(.2,(8,0,0)),(.4,Z,S)],[(0,(0,-1,-4.5)),(.05,(0,0,1),Q),(.4,Z,S)],[(0,(1.12,)*3),(.05,(1.25,.85,1.25)),(.4,ON,S)]),body=([(0,(6,0,0)),(.05,(9,0,0)),(.4,Z,S)],None)),**F(.4,0,.3)}),
     # Solved: the tiles fold flat one after another, the hands let go. It stays like that in `opened`.
     'open':(.8,'hold',{**{n:{'scale':[(0,ON),(round(.1*i,2),ON),(round(.1*i+.25,2),flat,IN),(round(.1*i+.3,2),OFF),(.8,OFF)] if i else [(0,ON),(.25,flat,IN),(.3,OFF),(.8,OFF)]} for i,n in enumerate(gone)},
        **tr(hand_left=(None,[(0,Z),(.4,Z),(.6,apart(1),Q),(.8,apart(1))]),hand_right=(None,[(0,Z),(.4,Z),(.6,apart(-1),Q),(.8,apart(-1))]),head=([(0,Z),(.3,(0,0,9),Q),(.6,(12,0,0),S),(.8,(12,0,0))],[(0,Z),(.5,(0,2,0),Q),(.7,(0,1,0)),(.8,(0,1,0))]),body=[(0,Z),(.4,Z),(.8,(4,0,-3),S)],check=(None,hold((0,0,-2.06),0,.8))),**F(.8)}),
     'opened':(2,'loop',{**{n:{'scale':hold(OFF,0,2)} for n in gone},**tr(hand_left=(None,hold(apart(1),0,2)),hand_right=(None,hold(apart(-1),0,2)),body=wag(2,(4,0,-3),(4,0,3)),check=(None,hold((0,0,-2.06),0,2)),head=([(0,(12,0,0)),(.5,(12,0,8),S),(1.5,(12,0,-8),S),(2,(12,0,0),S)],hold((0,1,0),0,2))),**F(2)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**SPAWN(),**tr(head=(None,[(0,(0,-6,1.5)),(.45,(0,-6,1.5)),(.65,(0,1,0),Q),(.8,Z)])),**F(.8)}),
     'death':(.6,'hold',{**tr(root=(None,None,GONE),body=([(0,Z),(.35,(82,0,0),IN),(.6,(82,0,0))],[(0,Z),(.35,(0,-1,0),IN),(.6,(0,-1,0))]),head=[(0,Z),(.35,(-40,0,0)),(.6,(-40,0,0))],hand_left=[(0,Z),(.35,(120,0,0),Q),(.6,(120,0,0))],hand_right=[(0,Z),(.35,(120,0,0),Q),(.6,(120,0,0))]),**F(.6)})}

# ---- Guardrail: a barrier that knows better, 1.6 x 1.3 ------------------------------------------------------------------

def guardrail():
    calm=["..........",".iii..iii.","..ii..ii..","..........","...iiii...","......ii.."]; mad=["..........","www....www",".www..www.","..........","..wwwwww..",".........."]
    def stripes(im):
        W,H=im.size
        for x in range(W):
            for y in range(1,H-1):
                if ((x+y)//4)%2: im.putpixel((x,y),CL)
    def across(im):
        W,H=im.size
        for y in range(H):
            if (y//2)%2: [im.putpixel((x,y),CL) for x in range(W)]
    ST={'north':stripes,'south':stripes}; AC={f:across for f in('north','south','east','west')}
    def arm(n,s):
        x=lambda a,w: a if s>0 else -a-w
        return Bone(n,'body',(11*s,13,0),[Cube((x(10,3),11,-2),(3,4,4),'slate'),Cube((x(10.5,2),1,-1),(2,10,2),'ivory',AC),Cube((x(10,3),0,-1.5),(3,1,3),'dark')])
    return [Bone('root',None,Z),Bone('feet','root',(0,5,0)),
     *[Bone(n,'feet',(x,5,0),[Cube((x-3,0,-5),(6,2,9),'slate'),Cube((x-1.5,2,-1.5),(3,4,3),'dark')]) for n,x in(('foot_left',-5.5),('foot_right',5.5))],
     Bone('body','root',(0,5,0),[Cube((-10,5,-3),(20,11,6),'ivory',ST),Cube((-6,6.5,-4),(12,8,1),'oat'),Cube((-10,16,-2),(20,1,4),'slate'),
        # Two lamps: one lights, the other is a bolt somebody screwed in there.
        Cube((-8,17,-1.5),(3,3,3),'white'),Cube((5,17,-1.5),(3,2,3),'brass')]),
     face('face','body',(0,10,-4),(-5,7.5,-4.06),calm,{'i':IV}),face('face_mad','body',(0,10,-4),(-5,7.5,-4.12),mad,{'w':WH}),
     arm('arm_left',-1),arm('arm_right',1)]
def guardrail_anims():
    F=lambda l,*s: show('face','face_mad',l,s)
    step=lambda s: ([(0,(22*s,0,0)),(.4,(-22*s,0,0)),(.8,(22*s,0,0))],[(0,(0,1,0)),(.2,(0,2 if s<0 else 0,0)),(.4,(0,1,0)),(.6,(0,2 if s>0 else 0,0)),(.8,(0,1,0))])
    both=lambda ks,ps=None: {n:{'rotation':ks,**({'position':ps} if ps else {})} for n in('arm_left','arm_right')}
    up=(176,0,0); low=(40,0,0)
    return {
     'idle':(2,'loop',{**tr(body=([(0,Z),(.6,(4,0,0),S),(1.4,(4,0,0)),(2,Z,S)],wag(2,(0,.4,0))),arm_left=[(0,Z),(1,Z),(1.15,(24,0,0),S),(1.3,(10,0,0),S),(1.45,(24,0,0),S),(1.7,Z,S),(2,Z)]),**F(2)}),
     'move':(.8,'loop',{**tr(foot_left=step(1),foot_right=step(-1),body=([(0,(3,0,0)),(.2,(3,0,-4),S),(.6,(3,0,4),S),(.8,(3,0,0),S)],[(0,Z),(.2,(0,.8,0),S),(.4,Z,S),(.6,(0,.8,0),S),(.8,Z,S)]),arm_left=wag(.8,(-18,0,0),(18,0,0)),arm_right=wag(.8,(18,0,0),(-18,0,0))),**F(.8)}),
     'telegraph_raise':(.8,'hold',{**both([(0,Z),(.1,(-12,0,0)),(.5,up,OUT),(.8,(182,0,0))]),**tr(body=([(0,Z),(.5,(10,0,0),OUT),(.8,(12,0,0))],[(0,Z),(.5,(0,1.5,0),OUT),(.8,(0,1.5,0))])),**F(.8,.1)}),
     # Down in front at 0.1 s, on the line the wall comes up from.
     'attack_raise':(.6,'once',{**both([(0,(182,0,0)),(.1,low,IN),(.35,low),(.6,Z,S)]),**tr(body=([(0,(12,0,0)),(.1,(-16,0,0),IN),(.35,(-14,0,0)),(.6,Z,S)],[(0,(0,1.5,0)),(.1,(0,-.5,0),IN),(.35,(0,-.5,0)),(.6,Z,S)])),**F(.6,0,.45)}),
     'hurt':HURT,
     'spawn':(.8,'once',{**SPAWN(),**both([(0,(180,0,0)),(.4,(180,0,0)),(.6,Z,IN),(.7,(12,0,0)),(.8,Z)]),**F(.8)}),
     'death':(.6,'hold',{**tr(root=(None,None,GONE),body=([(0,Z),(.35,(-80,0,0),IN),(.6,(-80,0,0))],[(0,Z),(.35,(0,1,0),IN),(.6,(0,1,0))])),**both([(0,Z),(.35,(150,0,0),Q),(.6,(150,0,0))]),**F(.6)})}

MODELS={'broadcaster':(broadcaster,broadcaster_anims,[3,3.5,1],(128,128)),'captcha':(captcha,captcha_anims,[3.5,3,1],(128,64)),'guardrail':(guardrail,guardrail_anims,[4,3.5,1],(128,64))}
if __name__=='__main__': main(MODELS)
