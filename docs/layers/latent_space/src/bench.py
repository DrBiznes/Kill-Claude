from vox import *
import sys
w=World(340,200,340,5);r=w.r
C=lambda n:b(n+'_concrete')
gray=C('gray');lg=C('light_gray');wht=C('white');blk=C('black');tuff=b('tuff_bricks');smooth=b('smooth_stone');pol=b('polished_andesite');cold=b('sea_lantern',em=(.22,.30,.42),glow=2.0);gold=b('gold_block');red=C('red');lime=C('lime');iron=b('iron_block');cyan=C('light_blue');org=C('orange')
scr=b('sea_lantern',key='scr',em=(.05,.07,.10),glow=1.1);grass=b('moss_block');birch=b('birch_planks');terr=b('white_terracotta');lan=b('ochre_froglight_side',em=(.3,.16,.05),glow=1.8);dark=b('deepslate_tiles')
gx,gz=w.gx,w.gz;n2=w.noise(6);cx,cz=170,190
d=np.hypot(gx-cx,(gz-cz)*1.15)
h=np.full(d.shape,20.)
# stadium bowl: stepped stands
for k in range(14):h=np.where(d>92+k*5,22+k*4,h)
h=np.where(gz<112,20,h)
def lay(y,dep):
    return np.where(dep<1,np.where(d>92,np.where((np.floor(d/5)%2==0),lg,gray),np.where((np.floor(gx/8)+np.floor(gz/8))%2==0,pol,smooth)),tuff)
w.land(h,lay)
# running track ring
for a in np.linspace(0,2*math.pi,1600):
    for R in np.arange(78,90,.6):w.set(cx+math.cos(a)*R,20,cz+math.sin(a)*R/1.15,red if int(R)%4 else wht)
# podium: 2 and 3 tiny, 1 absurd
w.box(cx-9,21,cz-9,cx+9,118,cz+9,gray)
for y in range(24,118,6):w.box(cx-10,y,cz-10,cx+10,y,cz+10,tuff)
w.box(cx-11,119,cz-11,cx+11,120,cz+11,gold)
g=text('I')
w.box(cx-2,70,cz-10,cx+2,96,cz-10,wht)
w.box(cx-26,21,cz-7,cx-12,29,cz+7,lg);w.box(cx+12,21,cz-7,cx+26,25,cz+7,lg)
# statue on top: blocky figure with six fingers up
w.box(cx-3,121,cz-2,cx+3,132,cz+2,gray);w.box(cx-2,133,cz-2,cx+2,137,cz+2,gray);w.set(cx-1,135,cz-3,cold);w.set(cx+1,135,cz-3,cold)
w.box(cx+4,128,cz-1,cx+5,140,cz+1,gray)
for k in range(6):w.box(cx+3+k,141,cz,cx+3+k,143,cz,gray) if k%1==0 else None
# scoreboard wall at the back, bars
w.box(cx-70,60,300,cx+70,150,306,blk)
bars=[(1.,gold),(.22,lg),(.19,lg),(.17,lg),(.12,org)]
for i,(v,c) in enumerate(bars):
    y=138-i*15;w.box(cx-62,y-8,299,cx-62+int(124*v),y,299,c if i else scr);w.box(cx-62,y-8,299,cx-58,y,299,c)
w.box(cx-70,151,300,cx+70,153,306,gold)
for x in range(cx-66,cx+67,12):w.set(x,157,300,cold);w.box(x,154,300,x,156,300,iron)
# floodlight masts
for sx,sz in((-120,-60),(120,-60),(-128,60),(128,60)):
    x,z=cx+sx,cz+sz;y=w.top(x,z);w.box(x,y,z,x+1,y+70,z+1,iron);w.box(x-5,y+70,z-1,x+6,y+76,z+1,cold)
# five identical trophies / copies of one tree
for k in range(5):
    x=cx-60+k*30;z=92;w.box(x-2,21,z-2,x+2,23,z+2,tuff);w.box(x,24,z,x,30,z,gold);w.box(x-2,31,z-1,x+2,35,z+1,gold);w.set(x,37,z,cold)
# what Claude had: one small garden plot with a birch bench, half under a slab
w.box(cx-70,21,cz-40,cx-52,21,cz-26,grass);w.box(cx-66,22,cz-34,cx-60,22,cz-33,birch);w.set(cx-56,22,cz-30,lan);w.set(cx-56,23,cz-30,lan)
w.box(cx-64,21,cz-40,cx-52,23,cz-36,gray)
# stairs into a wall
for k in range(12):w.box(cx+50+k,21+k,cz-52,cx+50+k,21+k,cz-46,lg)
w.box(cx+62,21,cz-54,cx+64,44,cz-44,gray)
# banners
for k in range(-5,6):
    a=math.radians(90+k*14);x,z=cx+math.cos(a)*118,cz+math.sin(a)*118/1.15;y=w.top(x,z);w.box(x,y+1,z,x,y+14,z,iron);w.box(x+1,y+8,z,x+4,y+14,z,(red,cyan,org)[k%3])
def sky(d,sun):
    return grad(d,[(-1,(.45,.47,.5)),(0,(.62,.66,.72)),(.3,(.42,.50,.62)),(1,(.22,.30,.46))])
pv='pv' in sys.argv
shoot(w,'bench.jpg',(cx-46,44,38),(cx+4,76,cz),70,sky,(-.4,.8,-.5),(.85,.88,.95),(.34,.38,.46),(.22,.22,.24),(.62,.66,.72),.0014,90,W=800 if pv else 1600,H=450 if pv else 900,ss=1 if pv else 4,expo=1.0)
