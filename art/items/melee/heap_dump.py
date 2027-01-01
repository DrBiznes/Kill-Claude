"""Heap Dump: a great shovel. A broad steel scoop with a ridge down it and clay still on its edge, on a wooden shaft with a D handle.
python3 art/items/melee/heap_dump.py"""
from _shared import Weapon, pose


def heap_dump():
    w = Weapon("heap_dump")
    # The scoop: a dark rim all round, a lit left side, a ridge down the middle, the step where the foot treads.
    w.draw("""
......kkkk......
....kkAAAAkk....
...kAAAahaaHk...
..kAAaaahaaaHk..
.kAAaaaahaaaaHk.
.kAaaaaahaaaaHk.
kAaaaaaahaaaaaHk
kAaaaaaahaaaaaHk
kAaaaaaahaaaaaHk
kAaaaaaahaaaaaHk
kAaaaaaHHHaaaaHk
kAaaaaHHhHHaaaHk
kmmmmmmHhHmmmmmk
kkkkkkmHhHmkkkkk
.....kmHhHmk....
""", {"A": 1.4, "a": 1.2, "H": 2.2, "h": 2.8, "k": 1.2, "m": 2.4}, (8, 31, 0))
    # Clay and earth that would not come off.
    w.draw(".l..l\nlLllL\nLl.l.", {"*": 1.8}, (8, 30, 3))
    # The socket with its rivets, the shaft, a band where the hand goes.
    w.draw("""
kHHHHk
kHahHk
.kHHk.
.khhk.
.gGGg.
.bggb.
""", {"g": 3.2, "G": 3.2, "b": 3.2, "*": 2.8}, (8, 16.03, 5))
    w.draw("\n".join(["Ll", "lL", "LL"] * 6), {"*": 2}, (8, 10.03, 7.03))
    w.draw("gG\nbb", {"*": 2.8}, (8, -7.97, 7))
    # The D handle.
    w.draw("""
..LLLL..
.LL..LL.
LL....LL
Ll....lL
Ll....lL
HHHHHHHH
""", {"H": 2.6, "*": 2}, (8, -9.97, 4.03))
    pose(w, 1, third_scale=0.8, gui_scale=0.55, lift=4.2, first=(-38, 24, 14), first_scale=0.46, gui_shift=(-1.4, -1.4))


heap_dump()
