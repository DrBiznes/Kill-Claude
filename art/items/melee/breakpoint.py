"""Breakpoint: a winged spear. A broad leaf head, wings that stop whatever runs onto it, and the red dot of a breakpoint set in brass.
python3 art/items/melee/breakpoint.py"""
from _shared import GRIP, Weapon, pose


def breakpoint_spear():
    w = Weapon("breakpoint")
    # The head, its edge lit.
    w.draw("""
.....w.....
....wAa....
....tAat...
...wAAaat..
...tAHhat..
..wAAHhaat.
..tAAHhaat.
..tAAHhaat.
...tAHhat..
....tHht...
....kHhk...
""", {"w": 0.6, "t": 0.6, "H": 2, "h": 2, "*": 1.4}, (8, 32, 2.5))
    # The wings.
    w.draw("""
t.........t
wH.......Hw
tHH.....HHt
.hHHgGgHHh.
...hbbbh...
""", {"w": 0.8, "t": 0.8, "*": 2.2}, (8, 22, 2.5))
    # The dot, in its ring.
    w.draw("""
.gGGg.
gXXXxb
gXWXxb
gXXxzb
gxxzzb
.bbbb.
""", {"g": 3, "G": 3, "b": 3, "*": 4}, (8, 18.03, 5))
    pole = ["km", "mk", "km", "mh"] + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"] + ["km", "mk", "km", "mh"] + ["gG", "bb"]
    w.draw("\n".join(pole), {"g": 2.8, "G": 2.8, "b": 2.6, "l": 2.2, "L": 2.2, "*": 1.8}, (8, 12.03, 7.03))
    w.draw(".CO.\n.cC.\n.mm.\n..h.", {"C": 3, "O": 3, "c": 2.6, "*": 1.4}, (8, -11, 6))
    pose(w, 2, third_scale=0.82, gui_scale=0.54, lift=4.5, first=(-62, 14, 8), first_scale=0.48, gui_shift=(-1.0, -1.0))


breakpoint_spear()
