"""The mail sack of The Heist (docs/layers/frontier/README.md 5e): what hangs on the posts, what a player carries over their head, what the claw takes. 1 x 1.25, and 1.5 with its loop.

    python3 art/scripts/mail_sack.py      needs Pillow

`swing` turns about the top of the rope loop, 24 pixels up: hang the model so that point is on the hook, the post or the hands. MAIL is on the front (-z) and the back, and glows a little so it reads against the dark train.
"""
from express import *
tones('sackcloth','F3EAD2','FFFBEC','CFC2A0','FBF4E0','BFB28E')
tones('rope','B98A4A','D9AE6C','8A6230','C99A58','8A6230')
tones('patch','8B9098','A9AEB6','656A72','979CA4','656A72')
RED=h('D8402F')
FONT={'M':["#...#","##.##","#.#.#","#...#","#...#"],'A':[".#.","#.#","###","#.#","#.#"],'I':["#","#","#","#","#"],'L':["#..","#..","#..","#..","###"]}
def cloth(seed):
    g=grain('sackcloth',seed,nails=False)
    return {k:g[k] for k in ALL}
def mail(im):
    grain('sackcloth',5,nails=False)['north'](im); W,H=im.size; x=(W-15)//2; y=(H-5)//2
    for ch in 'MAIL':
        for j,r in enumerate(FONT[ch]):
            for i,c in enumerate(r):
                if c=='#': im.putpixel((x+i,y+j),RED)
        x+=len(FONT[ch][0])+1
def sewn(im):
    """The gray patch, with its stitches."""
    grain('sackcloth',7,nails=False)['north'](im); W,H=im.size; a,b=W//2-3,H//2-2; D=ImageDraw.Draw(im); D.rectangle((a,b,a+6,b+5),fill=MAT['patch'][0],outline=MAT['patch'][2])
    for i in range(a+1,a+6,2): im.putpixel((i,b),MAT['patch'][1]); im.putpixel((i,b+5),MAT['patch'][1])
def sack():
    C=cloth
    return [Bone('root',None,Z),
     Bone('swing','root',(0,24,0),[Cube((-3,20,-.5),(1,4,1),'rope'),Cube((2,20,-.5),(1,4,1),'rope'),Cube((-3,23,-.5),(6,1,1),'rope')]),
     Bone('neck','swing',(0,16,0),[Cube((-3,18,-3),(6,2,6),'sackcloth',C(2)),Cube((-2,15,-2),(4,3,4),'sackcloth',C(3)),Cube((-3,16,-3),(6,1,6),'rope')]),
     Bone('belly','swing',(0,13,0),[Cube((-5,12,-4),(10,3,8),'sackcloth',C(4)),Cube((-7,0,-5),(14,12,10),'sackcloth',C(1)),
        Cube((-8,2,-6),(16,8,12),'sackcloth',{**C(6),'north':mail,'south':mail,'east':sewn,'west':sewn})])]
def moves():
    sn=lambda t: math.sin(2*math.pi*t)
    def loop(n,length,f): return (length,'loop',{b:{'rotation':[(round(length*i/n,2),v(i/n)) for i in range(n+1)]} for b,v in f.items()})
    return {
     # On a post or a hook: a slow swing on its loop, the belly a little behind.
     'idle':loop(24,2.4,{'swing':lambda t:(2*sn(t+.25),0,6*sn(t)),'belly':lambda t:(0,0,-2*sn(t-.12))}),
     # Over somebody's head as they run.
     'carried':loop(12,.6,{'swing':lambda t:(5*sn(t),0,3*sn(2*t)),'belly':lambda t:(-3*sn(t-.15),0,0)}),
     # In the claw: wider, and it turns.
     'held':loop(32,1.6,{'swing':lambda t:(5*sn(t+.25),8*sn(t/2) if False else 0,11*sn(t)),'belly':lambda t:(0,0,-4*sn(t-.12))})}
if __name__=='__main__': b=whole(sack()); deliver_shared('mail_sack',b,moves(),[2,2,1],(64,64),lit=(RED,))
