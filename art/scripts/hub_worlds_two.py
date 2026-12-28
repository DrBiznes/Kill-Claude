"""The miniature Fine Print and Frontier for the hub (docs/HUB.md 4b), made like the two in hub_worlds.py. 24 x 24 x 24, front to the north.

    python3 art/scripts/hub_worlds_two.py      needs Pillow
"""
import hub_worlds
from hub_worlds import *
from catherine_wheel import noise
T=lambda a,b,c,d=None: (h(a),h(b),h(c),h(d or a),h(c))
MAT.update(card=T('B98A5E','CFA57A','94693F'),cream=T('F3EAD3','FFFAEC','D2C5A3','F8F1DF'),cloth=T('A5342E','C9564A','73211D'),teal=T('2C7D7C','4AA3A0','1C5555'),blue=T('2E8FB8','56B2D6','1F6A8C'),night=T('223A7A','35539C','182A5B'),dark2=T('2C2430','40364A','1C1720'),
  red=T('C4683F','DB8659','9A4A2B'),dust=T('D08A58','E3A878','B06E42'),plank=T('A07750','BD9368','7A5837'),iron=T('353B40','525A61','22272B'),boil=T('2F5F63','4B8488','1F4245'),sign=T('E6C579','F5DDA0','B8923F'),sage=T('6F8A4E','8FA96B','516838'))
MOON=h('FFF6D8')
def fine():
    def print_(im):   # lines of text, and a margin
        W,H=im.size
        for y in range(2,H-1,2):
            for x in range(1,W-2):
                if noise(x//2,y,5)%5: im.putpixel((x,y),h('CDBF9C'))
    def pages(im): W,H=im.size; [im.putpixel((x,y),h('D2C5A3')) for x in range(W) for y in range(1,H,2)]
    P={**{f:pages for f in SIDES},'up':print_}
    def moon(im):
        W,H=im.size
        for x,y in((1,1),(4,3),(2,5),(7,6),(5,8)): x<W and y<H and im.putpixel((x,y),h('C9D6F2'))
        im.paste(MOON,(W-5,1,W-2,4)); im.paste(h('F3EAD3'),(W//2,0,W//2+1,H)); im.paste(h('F3EAD3'),(0,H//2,W,H//2+1))
    windows=lambda im:lit(im,*((x,2,x+1,4) for x in range(1,im.size[0]-1,3)))
    def crenel(im):
        for x in range(1,im.size[0],2): im.putpixel((x,0),CLEAR)
    C={f:crenel for f in('north','south')}; W_={f:windows for f in('north',)}
    def tower(x,z,y,w,k,m='card'): return [Cube((x,y,z),(w,k,1),m,W_),Cube((x-1,y+k,z),(w+2,1,1),'cloth'),Cube((x,y+k+1,z),(w,1,1),'cloth'),*([Cube((x+1,y+k+2,z),(w-2,2,1),'cloth')] if w>2 else [])]
    tree=lambda x,z,y=4:[Cube((x-2,y+1,z),(5,2,1),'leaf'),Cube((x,y+1,z-2),(1,2,5),'leaf'),Cube((x-1,y+3,z),(3,2,1),'leaf'),Cube((x,y+3,z-1),(1,2,3),'leaf'),Cube((x,y,z),(1,6,1),'leaf')]
    return [Bone('root',None,Z),
      Bone('land','root',Z,[Cube((-12,0,-12),(24,1,24),'cloth'),Cube((-1,1,-12),(2,1,24),'cloth'),Cube((-11,1,-11),(10,2,22),'cream',P),Cube((1,1,-11),(10,2,22),'cream',P),Cube((-9,3,-11),(7,1,22),'cream',P),Cube((2,3,-11),(7,1,22),'cream',P),
        # The window over the desk.
        Cube((1,3,10),(10,2,1),'dark2'),Cube((0,5,10),(12,1,1),'dark2'),Cube((0,16,10),(12,1,1),'dark2'),Cube((0,6,10),(1,10,1),'dark2'),Cube((11,6,10),(1,10,1),'dark2'),
        # Tea.
        Cube((-11,4,-10),(5,3,4),'ivory',{'up':lambda im:im.paste(h('9A5A2E'),(1,1,im.size[0]-1,im.size[1]-1))}),Cube((-11,6.02,-10.02),(5,1,4),'blue',None,['north','south','east','west']),Cube((-6.4,4.6,-8.6),(2,2,1),'ivory'),*tree(8,-7),*tree(-9,-1)]),
      Bone('window','root',(6,6,10),[Cube((1,6,10.2),(10,10,0),'night',{'north':moon},['north']),Cube((1,6,10.6),(10,10,0),'night',{'south':moon},['south'])]),
      Bone('lamp','root',(-8,4,8),[Cube((-10,4,6),(4,1,4),'teal'),Cube((-8.5,5,7.5),(1,8,1),'brass'),Cube((-11,13,5),(6,2,6),'teal'),Cube((-10,15,6),(4,2,4),'teal'),Cube((-9,17,7),(2,1,2),'brass')]),
      Bone('light','lamp',(-8,13,8),[Cube((-9.5,12,6.5),(3,1,3),'warm')]),
      # Seven sheets in the land, three here.
      Bone('castle_1','root',(0,4,-1),[Cube((-6,4,-1),(12,4,1),'blue',C),Cube((-1.5,4,-1.4),(3,3,1),'dark2'),*tower(-7,-1.1,4,3,5,'blue'),*tower(4,-1.1,4,3,5,'blue')]),
      Bone('castle_2','root',(0,4,2),[Cube((-5,4,2),(10,7,1),'card',{**C,**W_}),*tower(-5.5,1.9,4,3,9),*tower(3,1.9,4,3,8),Cube((-1.5,8,1.6),(3,4,1),'teal')]),
      Bone('castle_3','root',(0,4,5),[Cube((-3,4,5),(6,9,1),'cream',W_),*tower(-1.5,4.9,4,3,13,'cream')]),
      Bone('flag','castle_3',(0,21,5.5),[Cube((-.5,21,5),(1,3,1),'brass'),Cube((.5,22,5.2),(3,2,0),'cloth',None,['north','south'])]),
      Bone('page','root',(0,4,-8),[Cube((0,4.16,-11),(9,0,6),'cream',{'up':print_},['up']),Cube((0,4.08,-11),(9,0,6),'cream',{'down':print_},['down'])]),
      # Before: the castle is a drawing on the page, and the window has no night in it.
      Bone('drawing','root',(0,4,3),[Cube((-5,4.05,-4),(10,0,10),'cream',{'up':lambda im:[im.putpixel(p,h('5E6472')) for p in [(x,9) for x in range(10)]+[(x,5) for x in range(2,8)]+[(0,y) for y in range(3,9)]+[(9,y) for y in range(3,9)]+[(2,y) for y in range(3,9)]+[(7,y) for y in range(3,9)]+[(1,2),(8,2),(4,1),(5,1),(3,2),(6,2),(3,3),(3,4),(6,3),(6,4)]]},['up'])]),
      Bone('pencil','root',(6,4,0),[Cube((5,4,-3),(1,1,7),'gold2'),Cube((5,4,-4),(1,1,1),'dark2')])]
def fine_anims():
    v=variants(('window','light','castle_1','castle_2','castle_3','page'),('drawing','pencil')); done=v(True)
    done['flag']={'rotation':[(0,Z),(1,(0,18,0),S),(2,Z,S),(3,(0,-18,0),S),(4,Z,S)]}
    done['page']={'scale':hold(ON,0,4),'rotation':[(0,Z),(.8,Z),(1.9,(0,0,178),S),(2.8,(0,0,178)),(3.9,Z,S),(4,Z)]}
    # Everything that stands up here was folded up, and breathes a little.
    for i in(1,2,3): done[f'castle_{i}']={'scale':hold(ON,0,4),'rotation':[(0,Z),(2,(1.5*i,0,0),S),(4,Z,S)]}
    return {'idle':(4,'loop',done),'unfinished':(4,'loop',v(False))}
def frontier():
    TOP=speckle('D08A58','E3A878','D08A58','C27A4A','C27A4A','B06E42'); SIDE=strata(('D08A58','C27A4A'),('B35C34','A6532D'),('C4683F','B55C36'),('8E4626','7E3C20'))
    RED=strata(('DE8D5E','D27F50'),('C46F43','B86238'),('C46F43','B86238'),('E0A878','D29868'),('B35C34','A6532D'),('C46F43','B86238'),('9A4F2C','8E4626'),('C46F43','B86238'),('B35C34','A6532D'),('E0A878','D29868'))
    R={**{f:RED for f in ALL6},'up':speckle('D27F50','DE8D5E','C46F43','C46F43')}
    sleepers=lambda im:[im.putpixel((x,y),MAT['iron'][1] if x in(1,3) else MAT['beam'][0] if y%2 else CLEAR) for x in range(im.size[0]) for y in range(im.size[1])]
    def shop(c):
        def f(im):
            W,H=im.size; im.paste(MAT['sign'][0],(1,1,W-1,3)); [im.putpixel((x,2),h('5A3A24')) for x in range(2,W-2,2)]; lit(im,(1,5,2,7),(W-2,5,W-1,7)); im.paste(h('4A2F20'),(W//2,H-3,W//2+1,H))
        return f
    def front(x,z,w,k,m): return [Cube((x,3,z),(w,k,1),m,{'north':shop(m)}),Cube((x-.5,2.99,z-2),(w+1,1,2),'plank'),Cube((x-.5,7,z-2),(w+1,1,2),'cloth'),*[Cube((q,4,z-1.9),(1,3,1),'beam') for q in(x,x+w-1)]]
    return [Bone('root',None,Z),
      Bone('land','root',Z,[Cube((-12,0,-12),(24,3,24),'dust',ground(TOP,SIDE)),Cube((-2.5,3.05,-12),(5,0,24),'iron',{'up':sleepers},['up']),
        # The Eye: a fin of rock with a hole the railway goes through.
        Cube((-12,3,3),(6,11,6),'red',R),Cube((6,3,4),(6,12,5),'red',R),Cube((-11,14,3.5),(22,5,5),'red',R),Cube((-8,19,4),(14,2,4),'red',R),Cube((-6,12,4),(2,2,4),'red',R),Cube((4.5,12,4.5),(2,2,4),'red',R),Cube((8,3,9),(3,5,3),'red',R),Cube((-12,3,9),(5,4,2),'red',R),
        # Cactus, and a water tower.
        Cube((-11,3,-10),(1,4,1),'sage'),Cube((-10,5,-10),(1,1,1),'sage'),Cube((-9,5,-10),(1,2,1),'sage'),Cube((10,3,0),(1,3,1),'sage'),
        *[Cube((x,3,z),(1,5,1),'beam') for x in(-10,-7) for z in(-1,2)],Cube((-10.5,8,-1.5),(5,4,5),'plank'),Cube((-11,12,-2),(6,1,6),'beam'),Cube((-9.5,13,-.5),(3,1,3),'beam'),
        *front(5,-6,6,8,'teal'),*front(-9.5,-6,5,7,'cloth')]),
      Bone('houses','root',(7,3,-3),[Cube((5.5,3,-5),(5,5,4),'plank'),Cube((5,8,-5),(6,1,5),'iron'),Cube((-9,3,-5),(4,5,3),'plank'),Cube((-9.5,8,-5),(5,1,3),'iron')]),
      Bone('struts','root',(7,3,-3),[Cube((6,3,-5),(1,4,1),'beam'),Cube((9,3,-5),(1,4,1),'beam'),Cube((6,3,-4),(1,2,1),'beam'),Cube((9,3,-4),(1,2,1),'beam'),Cube((-8,3,-5),(1,4,1),'beam'),Cube((-6,3,-5),(1,4,1),'beam')]),
      Bone('train','root',(0,3,2),[Cube((-1.5,4,-2),(3,3,6),'boil'),Cube((-2,3.6,-2.4),(4,4,1),'iron'),Cube((-1.5,3.4,-3.6),(3,2,2),'cloth'),Cube((-2,4,4),(4,5,3),'cloth',{f:(lambda im:lit(im,(1,1,im.size[0]-1,3))) for f in('east','west')}),Cube((-2.5,9,3.5),(5,1,4),'dark2'),Cube((-.5,7,-1.5),(1,3,1),'iron'),Cube((-1,9.4,-2),(2,1,2),'iron'),Cube((-.5,7,1),(1,1,1),'gold2'),
        *[Cube((x,3.2,z),(1,2,2),'iron') for x in(-2.2,1.2) for z in(-1,1.4,4.4)]]),
      Bone('lamp','train',(0,8,-2),[Cube((-1,7.6,-2.8),(2,2,1),'warm')]),
      *[Bone(f'puff_{i}','train',(0,11,-1),[Cube((-1,10.6,-2),(2,2,2),'ivory')]) for i in(1,2)],
      Bone('weed','root',(-6,4,-10),[Cube((-7,3,-11),(2,2,2),'sign',{f:(lambda im:[im.putpixel(p,h('9A7A40')) for p in((0,1),(1,0))]) for f in ALL6})])]
def frontier_anims():
    v=variants(('houses','lamp','puff_1','puff_2'),('struts',)); done=v(True)
    # Finished, the train runs: out under the arch and back in.
    done['train']={'position':[(0,Z),(.3,Z),(1.8,(0,0,-6),S),(2.2,(0,0,-6)),(3.8,Z,S),(4,Z)]}
    for i,o in((1,0),(2,.5)):
        pos,sc=[],[]
        for n in range(4): t=n+o; pos+=[(t,Z),(t+.9,(0,4,3))]; sc+=[(t,(.4,)*3),(t+.45,ON),(t+.9,OFF)]
        pos=[(round(t,2),p) for t,p in pos if t<4]; sc=[(round(t,2),p) for t,p in sc if t<4]
        if o: pos.insert(0,(0,(0,2,1.5))); sc.insert(0,(0,(.9,)*3)); pos[-1:]=[(3.5,Z)] if pos[-1][0]==3.5 else pos[-1:]; pos.append((4,(0,2,1.5))); sc=[k for k in sc if k[0]<4]+[(4,(.9,)*3)]
        else: pos.append((4,Z)); sc.append((4,(.4,)*3))
        done[f'puff_{i}']={'position':pos,'scale':sc}
    done['weed']={'position':[(0,Z),(1,(0,1.6,0),Q),(2,Z,IN),(3,(0,1.6,0),Q),(4,Z,IN)],'rotation':[(0,Z),(2,(0,0,180)),(4,(0,0,360))]}
    return {'idle':(4,'loop',done),'unfinished':(4,'loop',v(False))}
hub_worlds.WORLDS={'world_fine_print':(fine,fine_anims,{GLOW,GLOWL,MOON,*MAT['warm']}),'world_frontier':(frontier,frontier_anims,{GLOW,GLOWL,*MAT['warm']})}
if __name__=='__main__': main()
