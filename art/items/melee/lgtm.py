"""LGTM: a rubber stamp the size of a sledgehammer. A block of wood with a ribbed rubber pad in front, a red knob behind and a ticked
label on each side. python3 art/items/melee/lgtm.py"""
from _shared import GRIP, Weapon, pose


def block(wide, tall, rim, fill, light=None):
    """A square with its rim in one colour and, if given, a lit top row."""
    rows = []
    for y in range(tall):
        if y in (0, tall - 1):
            rows.append("." + rim * (wide - 2) + ".")
        else:
            rows.append(rim + (light or fill if y == 1 else fill) * (wide - 2) + rim)
    return "\n".join(rows)


def lgtm():
    w = Weapon("lgtm")
    # The wood of the stamp.
    w.draw(block(11, 10, "l", "L", "g"), {"*": 8}, (8, 29, 3))
    # A brass collar where the wood meets the rubber, and the pad in front, its ridges in black.
    w.draw("\n".join(["G"] + ["g"] * 9 + ["b"]), {"*": 10}, (8, 29.5, 2))
    w.draw("\n".join(["mm"] + ["hm", "km"] * 5 + ["kk"]), {"*": 11}, (8, 30, 0))
    # The paper label on each side, its tick in ink.
    for x, _ in ((3.9, 0), (12.1, 0)):
        w.draw("WWWWWWW\nWWWWWkW\nWWWWkkW\nWkWkkWW\nWkkkWWW\nWWkWWWW\nNNNNNNN", {"*": 0.4}, (x, 27.5, 5))
    # The stamp's own knob, behind, as every office stamp has.
    w.draw("bg\nbg\nbg\nbg", {"*": 4}, (8, 26, 14))
    w.draw(".Xx.\nXXxz\nXxxz\nxxzz\n.zz.", {"X": 5.5, "x": 5, "*": 4}, (8, 26.5, 15.5))
    # The shaft, brass under the head, leather for two hands and a cap.
    w.draw("\n".join(["gG", "bb"] + ["km", "mk"] * 5 + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"]), {"g": 3, "G": 3, "b": 2.8, "*": 2}, (8, 19.03, 7.03))
    w.draw(".gG.\ngGgb\n.bb.", {"*": 3.2}, (8, -4, 6))
    pose(w, 1, third_scale=0.8, gui_scale=0.6, lift=4.6, first=(-34, 20, 14), first_scale=0.38, gui_shift=(-1, -1))


lgtm()
