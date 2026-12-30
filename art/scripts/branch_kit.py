"""What the branch bosses of Cold Storage and The Cache share: keeping their feet out of the floor, and the usual first and last animations."""
from mecha_kit import *

def _turn(r):
    x,y,z=(math.radians(v) for v in r); cx,sx,cy,sy,cz,sz=math.cos(x),math.sin(x),math.cos(y),math.sin(y),math.cos(z),math.sin(z)
    return [[cz*cy,cz*sy*sx-sz*cx,cz*sy*cx+sz*sx],[sz*cy,sz*sy*sx+cz*cx,sz*sy*cx-cz*sx],[-sy,cy*sx,cy*cx]]
def _mul(a,b): return [[sum(a[i][k]*b[k][j] for k in range(3)) for j in range(3)] for i in range(3)]
def _app(a,v): return [sum(a[i][k]*v[k] for k in range(3)) for i in range(3)]
EASED={'easeInOutSine':lambda k:(1-math.cos(math.pi*k))/2,'easeOutCubic':lambda k:1-(1-k)**3,'easeInQuad':lambda k:k*k,'easeOutQuad':lambda k:1-(1-k)**2,'easeOutBack':lambda k:1+2*(k-1)**3+(k-1)**2}
def _at(tracks,bone,channel,t,rest):
    ks=tracks.get(bone,{}).get(channel)
    if not ks: return rest
    if t<=ks[0][0]: return ks[0][1]
    for a,b in zip(ks,ks[1:]):
        if t<=b[0]: k=(t-a[0])/(b[0]-a[0]) if b[0]>a[0] else 1; k=EASED[b[2]](k) if len(b)>2 and b[2] in EASED else k; return tuple(p+(q-p)*k for p,q in zip(a[1],b[1]))
    return ks[-1][1]
def lowest(bones,tracks,t,skip=()):
    """The lowest corner of the model at that moment, in pixels. Bones that are shrunk away don't count."""
    done={}; low=1e9
    for b in bones:
        A,o=done.get(b.p,([[1,0,0],[0,1,0],[0,0,1]],[0,0,0]))
        r,p,s=(_at(tracks,b.n,c,t,d) for c,d in(('rotation',Z),('position',Z),('scale',ON)))
        B=_mul(A,_turn(r)); B=[[B[i][j]*s[j] for j in range(3)] for i in range(3)]
        q=_app(A,[b.piv[i]+p[i] for i in range(3)]); k=_app(B,b.piv); off=[o[i]+q[i]-k[i] for i in range(3)]; done[b.n]=(B,off)
        if b.n in skip or sum(abs(v) for row in B for v in row)<.2: continue
        for c in b.c:
            for n in range(8): low=min(low,_app(B,[c.o[i]+(c.sz[i] if n>>i&1 else 0) for i in range(3)])[1]+off[1])
    return low
def plant(bones,out,leave=('spawn','death','hurt'),skip=(),root='root',floor=0):
    """Lifts the whole model wherever a key would push some part of it into the floor, and at every tick between two keys."""
    for name,(length,loop,tracks) in out.items():
        if name in leave: continue
        times=sorted({k[0] for tr in tracks.values() for ks in tr.values() for k in ks}|{0,length}|{round(.05*i,2) for i in range(int(length*20)+1)})
        up_={t:max(0,floor-lowest(bones,tracks,t,skip)) for t in times}
        if not any(v>.05 for v in up_.values()): continue
        old=tracks.setdefault(root,{}).get('position') or [(0,Z),(length,Z)]
        tracks[root]['position']=[(t,(lambda p:(p[0],round(p[1]+up_[t],2),p[2]))(_at({root:{'position':old}},root,'position',t,Z))) for t in times]
    return out
def whole(bones):
    """Box UV wants whole sizes: rounds them round the same middle."""
    for b in bones:
        for c in b.c:
            n=tuple(max(1,round(v)) if v else 0 for v in c.sz); c.o=tuple(round(o+(v-k)/2,2) for o,v,k in zip(c.o,c.sz,n)); c.sz=n
    return bones
def ends(M,root):
    """hurt and death are the same for all of them."""
    M.out['hurt']=HURT
    M.add('death',.6,'hold',[(0,root()),(.1,root(sc=(1.08,)*3),Q),(.6,root(sc=OFF),IN)],[('face_dizzy',0)] if 'face_dizzy' in M.moods else None)
