"""Two Factor: black steel gauntlets with two lit keys on the back and teal seams. python3 art/items/melee/two_factor.py"""
from _fist import Fist, wear


def build():
    w = Fist("two_factor")
    w.plate("""
mhhmmhhmm
mmmmmmmmm
ktttttttk
mmmmmmmmm
hmmmmmmmh
kmmmmmmmk
kkkkkkkkk
""", 6.6, top=13)
    w.plate("""
HH.HH.HH.HH
hhkhhkhhkhh
mmkmmkmmkmm
""", 6.0, z=8.1, top=16)
    # Two studs of light above the knuckles.
    w.plate("""
.w....w.
wtt..wtt
""", 1.6, z=5.4, top=17.5)
    # The two keys on either face: one and two.
    for z, side in ((4.3, "front"), (11.7, "back")):
        w.plate("""
ggg.ggg
gtg.gtg
gtg.gtg
gwg.gwg
ggg.ggg
""", 1.4, z=z, top=12.03)
    w.plate("""
.HHHH.
hhhhhm
.mmmm.
""", 2.6, z=3.6, top=7.04, x=1.2)
    w.plate("""
kmmmmmk
tttttttt
""", 5.6, top=6)
    # The cuff, flared, with a band of light.
    w.plate("""
HHHHHHHHHHH
hmmmmmmmmmh
.mmmmmmmmm.
.qtttwtttq.
.kmmmmmmmk.
..kkkkkkk..
""", 7.4, z=8.03, top=4.02)
    wear(w, 8, first_scale=0.5)


build()
