import numpy as np, zipfile, io, math
from numba import njit, prange
from PIL import Image
from scipy.ndimage import gaussian_filter, zoom
J=zipfile.ZipFile('/root/.gradle/caches/neoformruntime/artifacts/minecraft_1.21.1_client.jar')
_t={};TEX=[]
def tex(n,tint=None):
    k=(n,tint)
    if k not in _t:
        a=np.array(Image.open(io.BytesIO(J.read(f'assets/minecraft/textures/block/{n}.png'))).convert('RGBA'))[:16,:16].astype(np.float32)/255
        a[...,:3]=a[...,:3]**2.2
        if tint: a[...,:3]*=(np.array(tint,np.float32)/255)**2.2
        _t[k]=len(TEX);TEX.append(a)
    return _t[k]
# block: tex top, side, bottom ; kind 0 solid 1 cutout 2 glassy ; emission rgb ; selfglow
B={};TT=[(0,0,0)];KIND=[-1];EM=[(0,0,0)];SG=[0.]
def b(name,top=None,side=None,kind=0,em=(0,0,0),glow=0.,tint=None,key=None):
    key=key or name
    if key in B: return B[key]
    s=tex(side or name,tint);t=tex(top or side or name,tint)
    B[key]=len(TT);TT.append((t,s,t));KIND.append(kind);EM.append(em);SG.append(glow);return B[key]
def log(n): return b(n+'_log',top=n+'_log_top',side=n+'_log')
class World:
    def __init__(s,X,Y,Z,seed=1):
        s.v=np.zeros((X,Y,Z),np.uint8);s.X,s.Y,s.Z=X,Y,Z;s.r=np.random.default_rng(seed)
        s.gx,s.gz=np.meshgrid(np.arange(X)+.5,np.arange(Z)+.5,indexing='ij')
    def noise(s,scale,oct=3):
        o=np.zeros((s.X,s.Z));a=1
        for i in range(oct):
            n=gaussian_filter(s.r.standard_normal((s.X,s.Z)),scale/2**i,mode='reflect');o+=a*n/n.std();a*=.5
        return o/1.3
    def land(s,h,layers):
        """layers: f(x,z arrays, y, depth)->id array"""
        s.h=np.floor(h).astype(int).clip(1,s.Y-2)
        for y in range(s.Y):
            m=y<=s.h
            if m.any(): s.v[:,y,:]=np.where(m,layers(y,s.h-y),s.v[:,y,:])
    def stamp(s,f,c,R,ext):
        """f(lx,ly,lz)->ids (0=none, 255=air) in local coords; R local->world rotation"""
        c=np.array(c,float);lo=np.maximum(np.floor(c-ext),0).astype(int);hi=np.minimum(np.ceil(c+ext),s.v.shape).astype(int)
        g=np.stack(np.meshgrid(*[np.arange(lo[i],hi[i])+.5 for i in range(3)],indexing='ij'),-1)-c
        l=g@R
        r=f(l[...,0],l[...,1],l[...,2]);V=s.v[lo[0]:hi[0],lo[1]:hi[1],lo[2]:hi[2]]
        V[r>0]=np.where(r[r>0]==255,0,r[r>0])
    def box(s,x0,y0,z0,x1,y1,z1,i): s.v[max(0,int(x0)):int(x1)+1,max(0,int(y0)):int(y1)+1,max(0,int(z0)):int(z1)+1]=i
    def set(s,x,y,z,i):
        x,y,z=int(x),int(y),int(z)
        if 0<=x<s.X and 0<=y<s.Y and 0<=z<s.Z: s.v[x,y,z]=i
    def top(s,x,z):
        c=np.nonzero(s.v[int(x),:,int(z)])[0];return int(c[-1]) if len(c) else 0
    def line(s,a,bb,i,r=0):
        a=np.array(a,float);bb=np.array(bb,float);n=int(np.abs(bb-a).max()*1.5)+1
        for t in np.linspace(0,1,n):
            p=a+(bb-a)*t
            if r: s.box(p[0]-r,p[1]-r,p[2]-r,p[0]+r,p[1]+r,p[2]+r,i)
            else: s.set(*p,i)
def rot(yaw=0,pitch=0,roll=0):
    y,p,r=[math.radians(a) for a in(yaw,pitch,roll)];c,s=math.cos,math.sin
    Y=np.array([[c(y),0,s(y)],[0,1,0],[-s(y),0,c(y)]]);P=np.array([[1,0,0],[0,c(p),-s(p)],[0,s(p),c(p)]]);Q=np.array([[c(r),-s(r),0],[s(r),c(r),0],[0,0,1]])
    return Y@P@Q
FONT={'A':"01110 10001 10001 11111 10001 10001 10001",'C':"01111 10000 10000 10000 10000 10000 01111",'E':"11111 10000 10000 11110 10000 10000 11111",'P':"11110 10001 10001 11110 10000 10000 10000",'T':"11111 00100 00100 00100 00100 00100 00100",'O':"01110 10001 10001 10001 10001 10001 01110",'K':"10001 10010 10100 11000 10100 10010 10001",'I':"111 010 010 010 010 010 111",'S':"01111 10000 10000 01110 00001 00001 11110"}
def text(t):
    cols=[]
    for ch in t:
        g=np.array([[int(c) for c in r] for r in FONT[ch].split()]);cols+=[g,np.zeros((7,1),int)]
    return np.concatenate(cols,1)[:,:-1]
def lightvol(v,em):
    X,Y,Z=v.shape;e=np.array(em,np.float32)[v]
    # half-res blur
    X2,Y2,Z2=X//2,Y//2,Z//2
    h=e[:X2*2,:Y2*2,:Z2*2].reshape(X2,2,Y2,2,Z2,2,3).sum((1,3,5));o=np.zeros_like(h)
    for c in range(3):
        if h[...,c].any():
            o[...,c]=gaussian_filter(h[...,c],1.2)*4+gaussian_filter(h[...,c],3)*22+gaussian_filter(h[...,c],7)*60
    return o.astype(np.float32)
@njit(fastmath=True,cache=True)
def trace(v,KIND,TT,TEX,ox,oy,oz,dx,dy,dz,maxt,mode):
    # returns t,id,face,u,v,  glass tint acc
    X,Y,Z=v.shape
    e=1e-9
    if abs(dx)<e:dx=e
    if abs(dy)<e:dy=e
    if abs(dz)<e:dz=e
    # enter box
    t0=0.;t1=maxt
    for o,d,L in((ox,dx,X),(oy,dy,Y),(oz,dz,Z)):
        a=(0-o)/d;b_=(L-o)/d
        if a>b_:a,b_=b_,a
        t0=max(t0,a);t1=min(t1,b_)
    gl=0;gid=0;gt=0.;gf=0
    if t0>=t1:return -1.,0,0,0.,0.,0,0,0.,0
    t=t0+1e-5
    px=ox+dx*t;py=oy+dy*t;pz=oz+dz*t
    ix=min(max(int(math.floor(px)),0),X-1);iy=min(max(int(math.floor(py)),0),Y-1);iz=min(max(int(math.floor(pz)),0),Z-1)
    sx=1 if dx>0 else -1;sy=1 if dy>0 else -1;sz=1 if dz>0 else -1
    tx=((ix+(sx>0))-ox)/dx;ty=((iy+(sy>0))-oy)/dy;tz=((iz+(sz>0))-oz)/dz
    ddx=abs(1/dx);ddy=abs(1/dy);ddz=abs(1/dz);face=1;prev=-1
    while True:
        i=v[ix,iy,iz]
        if i:
            k=KIND[i]
            if k==0 or i!=prev:
                hx=ox+dx*t;hy=oy+dy*t;hz=oz+dz*t
                if face==0:u=hz-iz;w=hy-iy
                elif face==1:u=hx-ix;w=hz-iz
                else:u=hx-ix;w=hy-iy
                u=min(max(u,0.),.9999);w=min(max(w,0.),.9999)
                if k==0:return t,i,face*2+(1 if (sx,sy,sz)[face]>0 else 0),u,w,gl,gid,gt,gf
                if k==1:
                    if TEX[TT[i,0 if face==1 else 1],15-int(w*16),int(u*16),3]>.5:return t,i,face*2+(1 if (sx,sy,sz)[face]>0 else 0),u,w,gl,gid,gt,gf
                elif gl==0 : gl=1;gid=i;gt=t;gf=face
                else: gl+=1
        prev=i
        if tx<ty and tx<tz:
            t=tx;tx+=ddx;ix+=sx;face=0
            if ix<0 or ix>=X:break
        elif ty<tz:
            t=ty;ty+=ddy;iy+=sy;face=1
            if iy<0 or iy>=Y:break
        else:
            t=tz;tz+=ddz;iz+=sz;face=2
            if iz<0 or iz>=Z:break
        if t>maxt:break
    return -1.,0,0,0.,0.,gl,gid,gt,gf
@njit(fastmath=True,cache=True)
def samp(L,x,y,z):
    x=min(max(x/2-.5,0.),L.shape[0]-1.001);y=min(max(y/2-.5,0.),L.shape[1]-1.001);z=min(max(z/2-.5,0.),L.shape[2]-1.001)
    i=int(x);j=int(y);k=int(z);fx=x-i;fy=y-j;fz=z-k;r=0.;g=0.;b_=0.
    for a in(0,1):
        for c in(0,1):
            for d in(0,1):
                w=(fx if a else 1-fx)*(fy if c else 1-fy)*(fz if d else 1-fz)
                r+=w*L[i+a,j+c,k+d,0];g+=w*L[i+a,j+c,k+d,1];b_+=w*L[i+a,j+c,k+d,2]
    return r,g,b_
@njit(fastmath=True,cache=True)
def solid(v,KIND,x,y,z):
    if x<0 or y<0 or z<0 or x>=v.shape[0] or y>=v.shape[1] or z>=v.shape[2]:return 0.
    k=KIND[v[x,y,z]];return 1. if k==0 else (.6 if k==1 else 0.)
@njit(parallel=True,fastmath=True,cache=True)
def render(v,KIND,TT,TEX,SG,L,cam,fw,rt,up,W,H,fl,sun,sunc,amb,ambg,fogc,fogd,fogh,shaft,SKY,jit):
    out=np.zeros((H,W,3),np.float32)
    for y in prange(H):
        for x in range(W):
            a=(x+jit[0]-W/2)/H*2/fl;c=-(y+jit[1]-H/2)/H*2/fl
            dx=fw[0]+rt[0]*a+up[0]*c;dy=fw[1]+rt[1]*a+up[1]*c;dz=fw[2]+rt[2]*a+up[2]*c
            n=math.sqrt(dx*dx+dy*dy+dz*dz);dx/=n;dy/=n;dz/=n
            t,i,f,u,w,gl,gid,gt,gf=trace(v,KIND,TT,TEX,cam[0],cam[1],cam[2],dx,dy,dz,900.,0)
            sr=SKY[y,x,0];sg=SKY[y,x,1];sb=SKY[y,x,2]
            if t<0:r=sr;g=sg;bb=sb;t=1e9
            else:
                fa=f//2;hx=cam[0]+dx*t;hy=cam[1]+dy*t;hz=cam[2]+dz*t
                nx=0.;ny=0.;nz=0.;s=-1. if f&1 else 1.
                if fa==0:nx=s
                elif fa==1:ny=s
                else:nz=s
                T=TT[i,0 if fa==1 else 1];px=TEX[T,15-int(w*16),int(u*16)]
                ex=hx+nx*.02;ey=hy+ny*.02;ez=hz+nz*.02
                # smooth AO
                cx=int(math.floor(hx+nx*.5));cy=int(math.floor(hy+ny*.5));cz=int(math.floor(hz+nz*.5));ao=0.
                if fa==0:
                    p=u;q=w
                elif fa==1:p=u;q=w
                else:p=u;q=w
                for m in(-1,0,1):
                    wm=(max(0.,.5-p) if m<0 else (max(0.,p-.5) if m>0 else 1-abs(p-.5)))
                    for o in(-1,0,1):
                        wo=(max(0.,.5-q) if o<0 else (max(0.,q-.5) if o>0 else 1-abs(q-.5)))
                        if m==0 and o==0:continue
                        if fa==0:S=solid(v,KIND,cx,cy+o,cz+m)
                        elif fa==1:S=solid(v,KIND,cx+m,cy,cz+o)
                        else:S=solid(v,KIND,cx+m,cy+o,cz)
                        ao+=S*wm*wo
                ao=1-min(ao*.95,.62)
                nl=nx*sun[0]+ny*sun[1]+nz*sun[2];sh=0.
                if nl>0:
                    st=trace(v,KIND,TT,TEX,ex,ey,ez,sun[0],sun[1],sun[2],400.,1)
                    if st[0]<0:sh=nl
                m=.5+.5*ny
                face=1.0 if fa==1 else(.86 if fa==2 else .74)
                lr,lg,lb=samp(L,hx+nx*1.5,hy+ny*1.5,hz+nz*1.5)
                e=SG[i]
                r=px[0]*(sunc[0]*sh+(ambg[0]*(1-m)+amb[0]*m)*ao*face+lr*ao+e)
                g=px[1]*(sunc[1]*sh+(ambg[1]*(1-m)+amb[1]*m)*ao*face+lg*ao+e)
                bb=px[2]*(sunc[2]*sh+(ambg[2]*(1-m)+amb[2]*m)*ao*face+lb*ao+e)
                hm=math.exp(-max(hy,0)/fogh);F=1-math.exp(-(t*fogd)**1.4*(.35+.65*hm))
                r=r*(1-F)+fogc[0]*F;g=g*(1-F)+fogc[1]*F;bb=bb*(1-F)+fogc[2]*F
            if gl:
                px=TEX[TT[gid,0 if gf==1 else 1],8,8];q=min(.10+.04*gl,.42)
                fr=.10+SG[gid];kr=px[0];kg=px[1];kb=px[2]
                hx=cam[0]+dx*gt;hy=cam[1]+dy*gt;hz=cam[2]+dz*gt
                lr,lg,lb=samp(L,hx,hy,hz)
                R=kr*(amb[0]+sunc[0]*.45+lr+SG[gid]);G=kg*(amb[1]+sunc[1]*.45+lg+SG[gid]);BB=kb*(amb[2]+sunc[2]*.45+lb+SG[gid])
                if SG[gid]>0.001:q=min(q+SG[gid],.8)
                r=r*(1-q)+R*q;g=g*(1-q)+G*q;bb=bb*(1-q)+BB*q
            if shaft>0:
                T1=min(t,420.);N=48;acc=0.;j=((x*73856093)^(y*19349663))%97/97.
                for k in range(N):
                    tt=(k+j)/N*T1
                    qx=cam[0]+dx*tt;qy=cam[1]+dy*tt;qz=cam[2]+dz*tt
                    if trace(v,KIND,TT,TEX,qx,qy,qz,sun[0],sun[1],sun[2],400.,1)[0]<0:acc+=1
                acc=acc/N*T1*shaft;r+=sunc[0]*acc;g+=sunc[1]*acc;bb+=sunc[2]*acc
            out[y,x,0]=r;out[y,x,1]=g;out[y,x,2]=bb
    return out
def shoot(w,path,cam,look,fov,sky,sun,sunc,amb,ambg,fogc,fogd=.002,fogh=60,shaft=0.,W=1600,H=900,ss=1,expo=1.,bloom=.12):
    cam=np.array(cam,float);fw=np.array(look,float)-cam;fw/=np.linalg.norm(fw)
    rt=np.cross((0,1,0),fw);rt/=np.linalg.norm(rt);up=np.cross(fw,rt);fl=1/math.tan(math.radians(fov)/2)
    sun=np.array(sun,float);sun/=np.linalg.norm(sun)
    xx,yy=np.meshgrid((np.arange(W)+.5-W/2)/H*2/fl,-(np.arange(H)+.5-H/2)/H*2/fl)
    d=fw+xx[...,None]*rt+yy[...,None]*up;d/=np.linalg.norm(d,axis=-1,keepdims=True)
    S=sky(d,sun).astype(np.float32);L=lightvol(w.v,EM);acc=0
    A=lambda a:np.array(a,np.float64)
    js=[(.5,.5)] if ss==1 else [(.375,.125),(.875,.375),(.125,.625),(.625,.875)]
    for j in js:
        acc=acc+render(w.v,np.array(KIND),np.array(TT),np.array(TEX,np.float32),np.array(SG),L,cam,fw,rt,up,W,H,fl,sun,A(sunc),A(amb),A(ambg),A(fogc),fogd,fogh,shaft,S,A(j))
    im=acc/len(js)*expo
    q=np.maximum(im-.8,0)[::4,::4];bl=np.stack([gaussian_filter(q[...,c],6)+gaussian_filter(q[...,c],18) for c in range(3)],-1)
    im=im+bloom*np.stack([zoom(bl[...,c],4,order=1)[:H,:W] for c in range(3)],-1)
    im=(im*(2.51*im+.03))/(im*(2.43*im+.59)+.14)
    Image.fromarray((np.clip(im,0,1)**(1/2.2)*255).astype(np.uint8)).save(path,quality=92)
def grad(d,stops):
    e=d[...,1];return np.stack([np.interp(e,[s[0] for s in stops],[s[1][c] for s in stops]) for c in range(3)],-1)
