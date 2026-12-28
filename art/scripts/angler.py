"""The Angler, boss of Sonar (docs/layers/cache/README.md 7d).

    python3 art/scripts/angler.py      needs Pillow

A round copper fish with one lamp for an eye. The gray shutter: box_1 its upper lid, box_2 its lower lid, box_3 the frame round the eye. A slit of light always shows.
"""
from branch_kit import *

tones('copper','C46A48','E89572','94472C','D47C5A','94472C')
tones('patina','5FA08C','8CC7B2','3F7566','70B09C','3F7566')
tones('gilt','D9A63A','F6D47C','A0741C','E6B84E','A0741C')
tones('maw','4A1F24','6B2F33','2E1216','4A1F24','2E1216')
tones('tooth','F3EBD6','FFFBEF','CDBF9F','F7F1E0','CDBF9F')
LAMP={'g':h('FFE48F'),'l':h('FFF6D0'),'o':h('F5AE45'),'#':h('33202A'),'k':h('A0741C')}
LIT=[LAMP[k] for k in 'glo']; tones('light','FFE48F','FFF6D0','F5AE45','FFE48F','F5AE45')
def eye(pupil):
    """A round lamp, 18 across, with a pupil drawn on it: rows laid over the middle."""
    rows=[]
    for y in range(18):
        r=''
        for x in range(18):
            d=math.hypot(x-8.5,y-8.5); r+='.' if d>9 else 'k' if d>7.9 else 'o' if d>6.6 else 'l' if x<7 and y<7 and d>4 else 'g'
        rows.append(r)
    top=(18-len(pupil))//2
    for j,p in enumerate(pupil):
        left=(18-len(p))//2
        for i,c in enumerate(p):
            if c!='.': rows[top+j]=rows[top+j][:left+i]+c+rows[top+j][left+i+1:]
    return rows
def frown():
    """A brass brow down over the lamp, slanting to the middle, and the pupil under it."""
    rows=[list(r) for r in eye([])]
    for y in range(18):
        for x in range(18):
            d=math.hypot(x-8.5,y-8.5); e=abs(x-8.5); edge=8.5-e*.62
            if d>7.9: continue
            if math.hypot(x-8.5,y-10)<3.4: rows[y][x]='#'
            if y<edge-1: rows[y][x]='k'
            elif y<edge: rows[y][x]='#'
    for x in(7,8): rows[10][x]='l'
    return [''.join(r) for r in rows]
MOODS={'face':eye(["..####..",".######.","###ll###","###ll###","########","########",".######.","..####.."]),
 'face_mad':frown(),
 'face_wide':eye([".##.","#ll#","#ll#",".##."]),
 'face_squint':eye(["..........","##......##","..##..##..","....##....","..##..##..","##......##"]),
 'face_dizzy':eye([".########.","##......##","#..####..#","#.##..##.#","#.#.##.#.#","#.##...#.#","#..#####.#","##......#.",".#######.."]),
 'face_glad':eye(["....####....","..########..",".###....###.","###......###","##........##"])}
def glass(parent,pivot,at):
    out=[]
    for i,(n,r) in enumerate(MOODS.items()):
        def f(im,r=r): im.paste(CLEAR,(0,0,*im.size)); grid(im,0,0,r,LAMP)
        out.append(Bone(n,parent,pivot,[Cube((at[0],at[1],round(at[2]-.04*i,2)),(18,18,0),'light',{'north':f},['north'])]))
    return out
def aged(seed,much=.12):
    """Copper with a green bloom that has run down from the seams."""
    import random
    def f(im):
        grain('copper',seed,nails=False)['north'](im); W,H=im.size; r=random.Random(seed*977+W*31+H); p=MAT['patina']
        for x in range(W):
            if r.random()<much*2:
                k=r.randint(1,max(1,H//2)); y=r.choice((0,0,r.randrange(H)))
                for j in range(y,min(H,y+k)): im.putpixel((x,j),p[r.choice((0,0,2,1))])
    return {s:f for s in ALL}
def rivets(im):
    W,H=im.size; grain('gilt',4,nails=False)['north'](im)
    for x in range(2,W,5): im.putpixel((x,H//2),MAT['gilt'][2]); im.putpixel((x,max(0,H//2-1)),MAT['gilt'][1])
def web(im):
    """A fin: green tin between copper ribs."""
    W,H=im.size; im.paste(MAT['patina'][0],(0,0,W,H))
    for y in range(H):
        for x in range(W):
            if (y*3+x)%12<2: im.putpixel((x,y),MAT['copper'][0])
            elif (y*3+x)%12==2: im.putpixel((x,y),MAT['patina'][2])
            elif (y+x*5)%17==0: im.putpixel((x,y),MAT['patina'][1])
WEB={s:web for s in ALL}

def fish():
    P=PLATE; pl=lambda m,s=3: grain(m,s,nails=False); X=lambda s,a,w: a if s>0 else -a-w
    band={s:rivets for s in SIDES}
    def fin(n,s): return Bone(f'fin_{n}','body',(18*s,23,2),[Cube((X(s,17,4),20.5,-2),(4,5,8),'gilt',pl('gilt')),Cube((X(s,20,8),19,-1),(8,8,2),'patina',WEB),Cube((X(s,27,7),17,-.8),(7,12,2),'patina',WEB),Cube((X(s,33,3),18.5,-.9),(3,3,2),'copper'),Cube((X(s,33,3),24.5,-.9),(3,3,2),'copper')])
    def teeth(y,k,xs,z): return [Cube((x,y,z),(3,k,2),'tooth') for x in xs]
    return [Bone('root',None,Z),
     Bone('body','root',(0,26,0),tube(24,8,4,'copper',aged(2),low=True)+tube(33,11.8,4,'copper',aged(3),True,True)+tube(38,15.6,9,'copper',aged(4),True,True)+tube(40,24.4,3,'gilt',band,True,True)+tube(38,27.2,9,'copper',aged(5,.2),True,True)+tube(33,36,4,'copper',aged(6,.25),True)+tube(24,39.8,4,'copper',aged(7,.3),True)+[
        Cube((-11,17.4,-21.4),(22,22,5),'gilt',pl('gilt',5)),Cube((-13,19.4,-21),(26,18,4),'gilt',pl('gilt',6)),Cube((-9,15.4,-21),(18,26,4),'gilt',pl('gilt',7)),
        Cube((-13,11,-19.4),(26,5,4),'maw',pl('maw')),*teeth(12.4,3,(-11,-5.4,2.4,8),-20.6),*[Cube((X(s,18.4,2),29,6),(2,6,6),'gilt') for s in(-1,1)],*[Cube((X(s,18.8,2),30,7),(2,4,4),'light') for s in(-1,1)]]),
     *glass('body',(0,28.4,-21),(-9,19.4,-21.7)),
     Bone('jaw','body',(0,12,-6),[Cube((-15,7.2,-22),(30,5,16),'copper',aged(9)),Cube((-12,5.4,-20),(24,3,14),'copper',aged(10)),Cube((-15.6,10.6,-22.8),(31,2,3),'gilt',pl('gilt',8)),Cube((-13,11.9,-20),(26,1,13),'maw',pl('maw',4)),*teeth(12.2,5,(-14,11),-22.4),*teeth(12.2,3,(-8.4,-1.5,5.4),-22.4)]),
     fin('left',-1),fin('right',1),
     Bone('crest','body',(0,42,6),[Cube((-1,40,0),(2,9,8),'patina',WEB),Cube((-1.05,39,7),(2,7,8),'patina',WEB),Cube((-1.5,41,-1.5),(3,9,2),'copper')]),
     Bone('tail','body',(0,26,18),[Cube((-6,20,16),(12,12,7),'copper',aged(11)),Cube((-7,19,21.6),(14,14,2),'gilt',pl('gilt',9)),Cube((-4,22,23),(8,8,6),'copper',aged(12))]),
     Bone('tail_fin','tail',(0,26,28),[Cube((-1,20,27),(2,12,6),'patina',WEB),Cube((-1.05,30,30),(2,9,8),'patina',WEB),Cube((-1.05,13,30),(2,9,8),'patina',WEB),Cube((-1.5,24.5,27),(3,3,8),'copper'),Cube((-1.1,37,34),(2,4,6),'copper'),Cube((-1.1,11,34),(2,4,6),'copper')]),
     Bone('rod','body',(0,43,-4),[Cube((-3,42,-7),(6,3,6),'gilt',pl('gilt',10)),Cube((-1,44,-5),(2,10,2),'copper')]),
     Bone('rod_end','rod',(0,53,-4),[Cube((-1.05,52,-20),(2,2,17),'copper'),Cube((-1.5,51.5,-5.4),(3,3,3),'gilt')]),
     Bone('lure','rod_end',(0,52,-19),[Cube((-.5,49,-19.5),(1,3,1),'gilt'),Cube((-3,47.4,-22),(6,2,6),'gilt',pl('gilt',11)),Cube((-2.5,42.6,-21.5),(5,5,5),'light'),Cube((-3,41,-22),(6,2,6),'gilt',pl('gilt',12)),*[Cube((x,42.5,z),(1,5,1),'gilt') for x in(-3,2) for z in(-22,-17)]]),
     Bone('box_3','body',(0,28.4,-22),[Cube((-15,17,-25.4),(4,23,5),'plate',P),Cube((11,17,-25.4),(4,23,5),'plate',P),Cube((-11.4,38.4,-25),(23,4,5),'plate',P),Cube((-11.4,14.4,-25),(23,4,5),'plate',P),*[Cube((x,y,-26.2),(3,3,2),'steel') for x in(-14.5,11.5) for y in(18,36)],Cube((-19,26,-24),(5,5,8),'steel'),Cube((14,26,-24),(5,5,8),'steel')]),
     Bone('box_1','box_3',(0,39,-24.4),[Cube((-11,29.6,-25.8),(22,9,2),'plate',PANEL),Cube((-10,33.4,-26.6),(20,2,2),'steel'),Cube((-11.5,28.8,-26.8),(23,2,3),'steel'),Cube((-4,35.6,-26.7),(8,3,1),'plate',{**P,'north':lambda im:lamp(im,4,1)})]),
     Bone('box_2','box_3',(0,17.6,-24.4),[Cube((-11,18.2,-25.8),(22,8,2),'plate',PANEL),Cube((-10,21.4,-26.6),(20,2,2),'steel'),Cube((-11.5,25.2,-26.8),(23,2,3),'steel')])]

# ---- Animations ---------------------------------------------------------------------------------------------------------

MID=26
def body(rot=Z,pos=Z,sc=ON): return {'body':(rot,pos,sc)}
def root(rot=Z,pos=Z,sc=ON): return {'root':(rot,pos,sc)}
def jaw(a): return {'jaw':((-a,0,0),)}
def lids(a,b=None): return {'box_1':((a,0,0),),'box_2':((-(a*.75 if b is None else b),0,0),)}
def fins(l=0,r=None,back=20):
    """Up, and swept back."""
    r=l if r is None else r; return {'fin_left':((0,back,-l),),'fin_right':((0,-back,r),)}
def tail(y=0,x=0): return {'tail':((x,y,0),),'tail_fin':((x,y*1.3,0),)}
def rod(x=0,z=0,bend=0,sw=0): return {'rod':((x,0,z),),'rod_end':((bend,0,z*.6),),'lure':((sw-x-bend,0,-z*1.6),)}
def frame(rot=Z,pos=Z): return {'box_3':(rot,pos)}
REST=up(fins(0),lids(0))
def moves():
    M=Moves(tuple(MOODS),REST); A=M.add
    f=lambda k,y,t:up(body((2*k,0,1.5*t),(0,y,0)),fins(18*k,18*k,20+8*k),tail(12*t),jaw(3+2*k),lids(5+3*k),rod(-3*k,3*t,0,4*k))
    A('idle',2,'loop',[(0,f(1,0,0)),(.5,f(-1,1.5,1),S),(1,f(1,3,0),S),(1.5,f(-1,1.5,-1),S),(2,f(1,0,0),S)])
    g=lambda s,k:up(body((-7,5*s,4*s),(0,k,0)),fins(12*s,-12*s,44),tail(-26*s),jaw(5),lids(6),rod(12,-6*s,6,16),{'crest':((0,-6*s,0),)})
    A('move',1,'loop',[(0,g(1,0)),(.25,g(0,1.5),S),(.5,g(-1,0),S),(.75,g(0,1.5),S),(1,g(1,0),S)])
    # In the dark, first only the little light. Then the shutter lifts a finger, and there it is.
    dark=up(body((-8,0,0),(0,-4,0),(.94,.94,.94)),fins(-40,-40,60),lids(-2,-2),rod(-30,0,-50,0))
    A('spawn',2,'once',[(0,up(root(sc=(.01,)*3),dark)),(.3,up(root(),dark),Q),(.55,up(dark,rod(-20,0,-30,10)),S),(.9,up(dark,rod(6,0,6,-16)),Q),(1.1,up(dark,rod(0,0,0,8),lids(24)),S),(1.25,up(dark,rod(0,0,0,-4),lids(24))),(1.4,up(body((14,0,0),(0,2,0),(1.05,1.05,1.05)),fins(50,50,-10),lids(60),jaw(44),rod(12,0,10,-20)),Q),(1.65,up(body((10,0,0),(0,2,0)),fins(40,40,0),lids(54),jaw(38),rod(8,0,6,14)),S),(1.8,up(body((-8,0,0)),lids(-1),jaw(-4),fins(-10),rod(8,0,6,0)),IN),(2,f(1,0,0),S)],[('face_squint',0),('face',1.05),('face_wide',1.35),('face_mad',1.6)])
    # The hum climbs and the lids with it.
    lk=lambda k,s=0:up(body((7*k,0,s),(0,2*k,2*k)),lids(104*k,86*k),jaw(-4*k),fins(26*k+3*s,26*k-3*s,10),tail(4*s),rod(16*k,0,12*k,-8*k))
    A('telegraph_look',1.2,'hold',[(0,f(1,0,0)),(.2,lk(0),S),(.5,lk(.3),Q),(.6,lk(.3)),(.8,lk(.65),Q),(.9,lk(.65)),*shaking(.95,1.15,(lk(1,1.2),lk(1,-1.2))),(1.2,lk(1))],[('face',0),('face_mad',.5)])
    kick=up(lk(1),body((16,0,0),(0,2,7),(1.05,.96,1.02)),tail(0,-14),fins(44),rod(34,0,24,18),jaw(14))
    A('attack_look',1.2,'once',[(0,lk(1)),(.15,up(lk(1),body((2,0,0),(0,1,-2)))),(.2,kick,Q),(.4,lk(1),S),(.5,up(lk(1),body((2,0,0),(0,1,-2)))),(.55,kick,Q),(.75,lk(1),S),(.85,up(lk(1),body((2,0,0),(0,1,-2)))),(.9,kick,Q),(1.05,up(body((-4,0,0)),lids(-1),fins(6),rod(6,0,6,-8)),IN),(1.2,f(1,0,0),S)],[('face_mad',0),('face',1)])
    # It lets the little light dance in front of its mouth, and opens up.
    gape=lambda s,o=1:up(body((22,0,2*s),(0,1,7)),jaw(52*o),lids(3),fins(34+8*s,34-8*s,-14),tail(16*s),rod(10,8*s,14,0))
    A('telegraph_snap',1,'hold',[(0,f(1,0,0)),(.3,gape(.6,.4),S),(.5,gape(-1,.6),S),(.7,gape(1,.85),S),(.85,gape(-.6),S),(1,gape(0),S)],[('face',0),('face_mad',.2)])
    dart=lambda s,o:up(body((-6 if o else -16,0,4*s),(0,0,-6)),jaw(54*o),lids(3),fins(-20,-20,70),tail(30*s),rod(44,0,20,30),{'crest':((-20,0,0),)})
    A('attack_snap',1,'once',[(0,gape(0)),(.1,dart(1,1),IN),(.25,dart(-1,1),S),(.35,dart(0,0),IN),(.5,dart(1,.9),Q),(.6,dart(0,0),IN),(.75,dart(-1,.8),Q),(.85,dart(0,0),IN),(1,f(1,0,0),S)],[('face_mad',0),('face',.85)])
    puff=lambda k,s=0:up(body((9*k,0,2*s),(0,1.5*k,0),(1+.13*k,1+.09*k,1+.13*k)),jaw(-3),fins(30*k,30*k,10),lids(4),rod(6*k,0,6*k,0),tail(6*s))
    A('telegraph_bubbles',.8,'hold',[(0,f(1,0,0)),(.25,puff(.5),Q),(.35,puff(.35),S),(.55,puff(1),Q),*shaking(.6,.75,(puff(1,1),puff(1,-1))),(.8,puff(1.05))],[('face',0),('face_squint',.2)])
    A('attack_bubbles',.6,'once',[(0,puff(1.05)),(.05,up(body((-12,0,0),(0,-1,5),(.9,1.03,.9)),jaw(22),fins(-26,-26,50),lids(10),rod(20,0,16,16),tail(0,8)),Q),(.2,up(body((-9,0,3),(0,0,4),(.94,1.02,.94)),jaw(16),fins(-14,-14,40),lids(8),rod(10,0,8,-8)),S),(.35,up(body((-9,0,-3),(0,0,4),(.96,1.01,.96)),jaw(18),fins(-20,-20,44),lids(8),rod(12,0,8,8)),S),(.6,f(1,0,0),S)],[('face_wide',0),('face',.45)])
    z=lambda s:up(body((8,0,3*s)),lids(-1),jaw(-4),fins(30+10*s,30-10*s),tail(14*s),rod(-10,5*s,-8,0))
    A('strain',1,'loop',shaking(0,1,(z(1),z(-1)),.1),[('face_squint',0)])
    y=lambda s:up(root((0,0,10*s)),body((6,0,12*s)),lids(18),jaw(24),fins(40*s,-40*s),tail(-30*s),rod(0,24*s,0,0))
    A('yanked',.5,'loop',[(0,y(1)),(.25,y(-1),S),(.5,y(1),S)],[('face_wide',0)])
    # Blinded, on its side on the floor, gasping.
    lie=lambda s,j=20:up(body((6,0,64+4*s),(6,-7,0)),lids(112+4*s,92),jaw(j),{'fin_left':((0,30,-52),),'fin_right':((0,-20,34+26*s),)},tail(18*s),rod(-14,-16,10,0),{'lure':((0,0,-30-8*s),)},frame((0,3*s,0),(0,0,-1.5)))
    A('stunned',2,'loop',[(0,lie(0,8)),(.4,lie(1,30),S),(.8,lie(-.4,6),S),(1,lie(0,8),S),(1.15,up(lie(1.4,26),body((6,0,72),(6,-4,0))),Q),(1.3,up(lie(-1,10),body((6,0,60),(6,-7,0))),IN),(1.45,up(lie(1,22),body((6,0,69),(6,-5.5,0))),Q),(1.6,lie(-.6,6),IN),(2,lie(0,8),S)],[('face_dizzy',0)])
    A('break',1.5,'once',[(0,lie(0,8)),*[(round(.05*n,2),up(lie((-1)**n*n/9,8+n),frame(((-1)**n*n/4,(-1)**n*n/3,0),(0,0,-1.5-n*.12)))) for n in range(1,19)],(1,up(body((20,0,20),(0,8,0),(1.08,1.08,1.08)),lids(140,120),jaw(50),fins(60,60,-20),rod(24,0,20,0),frame((0,0,0),(0,0,-9))),Q),
        (1.05,up(body((18,0,14),(0,9,0),(1.06,1.06,1.06)),lids(0),jaw(46),fins(60,60,-20),rod(24,0,20,0),frame(Z,Z))),(1.25,up(body((-6,0,-6),(0,4,0)),jaw(6),fins(-20),rod(10,0,8,0)),S),(1.5,f(1,0,0),S)],[('face_dizzy',0),('face_wide',.95),('face_mad',1.3)])
    # Nothing in front of its eye. It blinks at the light, lights up itself, and turns a slow somersault.
    hv=lambda k,y,t:up(f(k,y,t),lids(0),jaw(8+3*k))
    roll=lambda a,t:up(body((a,0,0),(0,8,0)),fins(40,40,0),jaw(20),tail(14*t),rod(-10,0,-8,14))
    A('freed',4,'once',[(0,f(1,0,0)),(.3,up(body((-10,0,0),(0,-1,0)),fins(-10),jaw(2),rod(8,0,6,-6)),S),(.7,up(body((12,-16,0),(0,3,0)),fins(20),jaw(10),rod(-6,0,0,6)),S),(1.1,up(body((12,18,0),(0,4,0)),fins(20),jaw(12),rod(-6,0,0,-6)),S),(1.4,up(body((-14,0,0),(0,5,0)),fins(-20),jaw(4),rod(14,0,10,-10)),S),
        (1.65,roll(60,1),IN),(1.9,roll(150,-1)),(2.15,roll(240,1)),(2.4,roll(330,-1)),(2.7,up(roll(374,0),jaw(30)),Q),(3,up(roll(358,0),jaw(16)),S),(3.4,up(roll(366,0),body((366,0,14),(0,5,0)),rod(0,-14,0,0)),S),(4,up(hv(1,0,0),body((362,0,0))),S)],[('face_wide',0),('face_squint',.25),('face',.6),('face_glad',1.3)])
    A('happy',2,'loop',[(0,hv(1,0,0)),(.25,up(hv(-1,3,1),fins(-20,50)),S),(.5,up(hv(1,5,1.4),body((4,14,12),(0,5,0)),fins(50,-20),rod(-6,14,0,0)),S),(.75,up(hv(-1,3,.6),fins(-20,20)),S),(1,hv(1,0,0),S),(1.25,up(hv(-1,3,-1),fins(50,-20)),S),(1.5,up(hv(1,5,-1.4),body((4,-14,-12),(0,5,0)),fins(-20,50),rod(-6,-14,0,0)),S),(1.75,up(hv(-1,3,-.6),fins(20,-20)),S),(2,hv(1,0,0),S)],[('face_glad',0)])
    ends(M,root); return M.out
if __name__=='__main__': b=whole(fish()); deliver_big('angler',b,plant(b,moves()),[5,4,1.75],(512,512),LIT)
