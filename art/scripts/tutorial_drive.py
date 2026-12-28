"""The Tutorial with a player in its window instead of the Keeper (docs/FINALE.md 3 and 6): adds the five drive_* animations.

    python3 art/scripts/tutorial_drive.py      needs Pillow

Changes art/models/tutorial.bbmodel and the animation file in place. Running it again replaces what it added and nothing else.
"""
import json
from mecha_kit import *
from subagents import animations
from tutorial_moves import FILE, foot
import uuid as _uuid

NAMES=('drive_idle','drive_walk','drive_punch','drive_jump','drive_charge')
def OPEN(a=112): return {'door':((0,a,0),),'keeper':(None,None,OFF)}
def bd(x=0,y=0,z=0,pos=Z,sc=ON): return {'body':((x,y,z),pos,sc)}
def hd(x=0,y=0,z=0,b=0): return {'head':((x,y,z),),'bell':((0,0,b),)}
def a2(l=0,r=0,ol=3,or_=3): return {'arm_left':((l,0,-ol),),'arm_right':((r,0,or_),)}
def lg(l=0,r=0,ul=0,ur=0): return {'leg_left':foot((l,0,0),ul),'leg_right':foot((r,0,0),ur)}
def moves():
    M=Plain(); 
    def A(n,t,loop,keys): M.add(n,t,loop,[(k[0],up(OPEN(),k[1]),*k[2:]) for k in keys])
    st=lambda y=0,z=0,d=112:up(bd(0,0,z,(0,y,0)),lg(),a2(2*z,-2*z),hd(0,-2*z,-z,-2*z),OPEN(d))
    A('drive_idle',2,'loop',[(0,st()),(.5,st(-.6,1.2,110),S),(1,st(),S),(1.5,st(-.6,-1.2,110),S),(2,st(),S)])
    q=lambda s,m:up(bd(-4,0,0 if not m else -5*s,(0,.6 if m else -1.4,0)),lg(*((0,8,0,4) if m and s>0 else (8,0,4,0) if m else (24,-24,0,3) if s>0 else (-24,24,3,0))),a2(-22*s*(not m),22*s*(not m)),hd(3,0,0 if not m else 4*s,5*s))
    A('drive_walk',1,'loop',[(0,q(1,0)),(.25,q(1,1),S),(.5,q(-1,0),S),(.75,q(-1,1),S),(1,q(1,0),S)])
    # The right arm, the one with the pointer. It lands at 0.15 s.
    A('drive_punch',.5,'once',[(0,st()),(.1,up(bd(6,-24,0,(0,0,2)),lg(10,-12),a2(30,-60,6,20),hd(0,16,0,-14),{'pointer':((40,0,0),)}),Q),(.15,up(bd(-14,24,0,(0,-2,-7),(1,1,1.05)),lg(20,-20),a2(-36,96,14,-6),hd(4,-18,0,20),{'pointer':((80,0,0),)}),IN),(.25,up(bd(-12,20,0,(0,-1.5,-6)),lg(18,-18),a2(-30,90,12,-4),hd(4,-15,0,-10),{'pointer':((80,0,0),)})),(.5,st(),S)])
    A('drive_jump',1,'once',[(0,st()),(.15,up(bd(-12,0,0,(0,-6,0),(1.08,.86,1.08)),lg(),a2(-44,-44,14,14),hd(-6)),S),(.3,up(bd(4,0,0,(0,3,0),(.95,1.08,.95)),lg(-20,14,4,4),a2(140,140,24,24),hd(10,0,0,16)),Q),(.65,up(bd(0,0,0,(0,3,0)),lg(18,18,4,4),a2(110,110,44,44),hd(-8,0,0,-12))),
        (.75,up(bd(-14,0,0,(0,-7,0),(1.12,.8,1.12)),lg(),a2(40,40,30,30),hd(12,0,0,22)),IN),(1,st(),S)])
    c=lambda s,m:up(bd(-24,0,4*s*(m==0),(0,2 if m else -1,2)),lg(*((-34,10,5,8) if m and s>0 else (10,-34,8,5) if m else (30,-30,2,4) if s>0 else (-30,30,4,2))),a2(80+8*s,80-8*s,8,8),hd(-6,0,4*s,14*s))
    A('drive_charge',.4,'loop',[(0,c(1,0)),(.1,c(1,1),S),(.2,c(-1,0),S),(.3,c(-1,1),S),(.4,c(1,0),S)])
    return M.out
def main():
    b=json.loads(FILE.read_text()); out=moves(); assert set(out)==set(NAMES)
    ids={g['name']:g['uuid'] for g in b['groups']}; uid=lambda *k: str(_uuid.uuid5(_uuid.NAMESPACE_URL,'killclaude/tutorial/drive/'+'/'.join(map(str,k))))
    b['animations']=[a for a in b['animations'] if a['name'] not in NAMES]
    for an,(length,loop,tracks) in out.items():
        animators={}
        for bone,chans in tracks.items():
            keys=[]
            for ch,ks in chans.items():
                for t,v,*e in ks: keys.append({'channel':ch,'data_points':[dict(zip('xyz',(f'{q:g}' for q in v)))],'uuid':uid('key',an,bone,ch,t),'time':t,'color':-1,'interpolation':'linear',**({'easing':e[0]} if e else {})})
            animators[ids[bone]]={'name':bone,'type':'bone','rotation_global':False,'quaternion_interpolation':False,'keyframes':keys}
        b['animations'].append({'uuid':uid('anim',an),'name':an,'loop':loop,'override':False,'length':length,'snapping':20,'selected':False,'saved':True,'path':'','scope':0,'anim_time_update':'','blend_weight':'','start_delay':'','loop_delay':'','animators':animators})
    FILE.write_text(json.dumps(b),newline='\n')
    # What Blockbench exported stays as it is.
    f=ASSETS/'animations/entity/tutorial.animation.json'; old=json.loads(f.read_text())['animations']
    new={**{k:v for k,v in old.items() if k not in NAMES},**animations(out)['animations']}
    f.write_text(json.dumps({'format_version':'1.8.0','animations':new,'geckolib_format_version':2},indent='\t')+'\n',newline='\n')
if __name__=='__main__': main()
