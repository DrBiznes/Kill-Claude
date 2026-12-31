"""Off By One: a pair of knives with a stepped spine and an edge of teal, the second a pixel longer than the first. python3 art/items/melee/off_by_one.py"""
from _shared import GRIP, Weapon, pose


def knife(name, extra):
    w = Weapon(name)
    # The edge in front (left), and behind it the spine that steps out one pixel twice over.
    blade = """
.ww.....
.wtH....
.wtkH...
.wtkHh..
.wtkhh..
.wtkmhH.
.wtqmhh.
.wtqmh..
.wtqmhH.
.wtqmhh.
.wtqmmhH
.wtqkmhh
.wtqqkh.
..wtqqk.
""".strip("\n").split("\n")
    if extra:
        blade = blade[:6] + [blade[6]] + blade[6:]
    tall = len(blade)
    w.draw("\n".join(blade), {"w": 0.6, "t": 0.8, "q": 1.4, "H": 2.2, "h": 2, "*": 1.8}, (8, 4 + tall, 4.5))
    # A guard with two hooked ends, a stud of light, the grip and a square foot with a second stud.
    w.draw("G.......G\ngGggggGGg\n.bbbbbbb.", {"*": 3}, (8, 6.03, 3.5))
    w.draw(".t.\ntwt\n.t.", {"*": 3.8}, (8, 6.5, 6.5))
    w.draw(GRIP, {"*": 1.8}, (8, 3, 7))
    w.draw(".gG.\nbGgb\n.bb.", {"*": 2.8}, (8, -4, 6))
    pose(w, -1, third_scale=0.82, gui_scale=0.9, lift=4.6)


knife("off_by_one", False)
knife("off_by_one_off", True)
