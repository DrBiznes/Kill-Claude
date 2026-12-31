"""High Voltage: a steel gauntlet with two electrodes over the knuckles, copper coils round the wrist and blue cells that glow.
python3 art/items/melee/high_voltage.py"""
from _fist import Fist, wear


def build():
    w = Fist("high_voltage")
    w.plate("""
AAaaaaaAAa
aHHHHHHHHa
h11111111h
hmm2332mmh
hmm3223mmh
h11111111h
ahhhhhhhha
kmmmmmmmmk
""", 7.0, top=14)
    w.plate("""
AA.AA.AA.AA
aakaakaakaa
hhkhhkhhkhh
""", 6.6, z=8.1, top=17)
    # The two electrodes, up past the knuckles, and the spark between them.
    for x in (-4.6, 4.6):
        w.plate("""
.33.
3223
.22.
.gG.
.bg.
.gG.
.bg.
.gG.
.bg.
AAAA
haah
""", 2.2, z=8.02, top=24, x=x)
    w.plate("""
..3......
.3.3...3.
3...3.3..
.....3...
""", 0.8, z=8.05, top=22.5)
    # Cells on the back, lit.
    w.plate("""
h.h.h
323.3
222.2
111.1
h.h.h
""", 1.6, z=12.2, top=13.04)
    w.plate("""
.AAAAA.
aaaaaah
.hhhhh.
""", 2.8, z=3.6, top=8.04, x=1.2)
    # Coils round the wrist, and the cuff with its plug.
    w.plate("""
GGGGGGGGGGG
bbbbbbbbbbb
kkkkkkkkkkk
GGGGGGGGGGG
bbbbbbbbbbb
""", 7.6, z=8.03, top=6.02)
    w.plate("""
AAaaaaaaaaaAA
ahhhhhhhhhhha
.hmm23332mmh.
.kmm12221mmk.
..kkkkkkkkk..
""", 8.4, z=8.06, top=1.02)
    wear(w, 9, first_scale=0.46, gui_scale=0.75)


build()
