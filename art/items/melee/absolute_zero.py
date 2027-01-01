"""Absolute Zero: a spear whose head is a jagged crystal of ice with shards grown out of its sides, icicles under it and frost down the haft.
python3 art/items/melee/absolute_zero.py"""
from _shared import Weapon, pose
from melee_kit import COLOURS

# Ice, deep to white.
COLOURS.update({"1": (22, 46, 108), "2": (52, 118, 214), "3": (150, 220, 255), "4": (244, 252, 255)})
GLOW = set("34")


def absolute_zero():
    w = Weapon("absolute_zero", size=128)
    w.draw("""
.......4.......
......142......
......1431.....
.....14321.....
.....14321.....
....1443221....
.1..1443221..1.
.41.1433221.14.
.14114332211421
..1441432214221
.4.14443222421.
.41..14332221..
..142143221..1.
...144432212141
....1443222421.
.....14322221..
......143221...
""", {"4": 0.7, "3": 1.2, "2": 1.8, "1": 1.0}, (8, 32, 0.5), glows=GLOW)
    # A second blade of ice across the first, so that it is a crystal from any side.
    w.draw("""
...4...
..141..
..131..
.14321.
.14321.
1443221
.13221.
..121..
""", {"4": 0.7, "3": 1.4, "2": 2.2, "1": 1.2}, (11.5, 25, 8.04), plane="front", glows=GLOW)
    # Collar of frozen steel, and the icicles that hang from it.
    w.draw("""
.1aAAAAAa1.
1aAA434AAa1
.3k2kkk2k3.
.3..2.3...3
.4..3.4...4
....4......
""", {"3": 1.2, "4": 0.8, "2": 1.6, "*": 3.2}, (8, 15, 2.5), glows=GLOW)
    # The haft: night wood with rime on it.
    pole = ["dD", "33", "Dd", "dD", "43", "dd", "Dd", "22"]
    w.draw("\n".join(pole), {"*": 1.9}, (8.03, 11.03, 7.03), glows=GLOW)
    w.draw("\n".join(["vV", "MM"] + ["Ll", "lL", "LL"] * 3 + ["VM", "vv"]), {"v": 2.8, "V": 2.8, "M": 2.8, "*": 2.2}, (8, 3, 7))
    w.draw("\n".join(["dD", "33", "Dd", "dd"]), {"*": 1.9}, (8.03, -8, 7.03), glows=GLOW)
    w.draw("""
.aAAa.
.1331.
..34..
..2...
""", {"a": 2.8, "A": 2.8, "*": 2}, (8, -10, 5), glows=GLOW)
    pose(w, 0, third_scale=0.8, gui_scale=0.52, lift=4.8, first=(-58, 16, 10), first_scale=0.44, gui_shift=(-0.7, -0.7))


absolute_zero()
