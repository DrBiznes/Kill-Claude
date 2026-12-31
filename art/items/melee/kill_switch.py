"""Kill Switch: a maul whose head is a barrel of steel banded with warning stripes, and on top of it the red mushroom button that stops
machines. python3 art/items/melee/kill_switch.py"""
from _shared import GRIP, Weapon, pose

LONG, HIGH = 18, 10


def kill_switch():
    w = Weapon("kill_switch")
    # The barrel: black steel, rounded above and below, and at both ends yellow and black stripes.
    head = []
    for y in range(HIGH):
        row = ""
        for z in range(LONG):
            end = z < 4 or z >= LONG - 4
            if end:
                c = ("G" if y < 2 else "g") if (z + y) % 4 < 2 else "k"
            else:
                c = "H" if y == 1 else "h" if y < 4 else "m" if y < 7 else "k"
            if y in (0, HIGH - 1) and z in (0, LONG - 1):
                c = "."
            row += c
        head.append(row)
    w.draw("\n".join(head), {"G": 9, "g": 9, "*": 8}, (8, 26, -1))
    # Steel faces that strike, a little wider than the barrel.
    for z in (-2, 17):
        w.draw("\n".join(["A"] + ["a"] * 6 + ["H"]), {"*": 9.4}, (8, 25, z))
    # A yellow plate with a black rim on top, and the button on it: a broad red dome on a short neck.
    w.draw("kGGGGGGGGGGk\nkggggggggggk", {"*": 9}, (8, 28, 2))
    w.draw("xxxxxx\nzzzzzz", {"*": 5}, (8, 29.5, 5))
    w.draw("..XXXXXX..\n.XXxxxxxx.\nXXxxxxxxxz\nzzzzzzzzzz", {"*": 8}, (8, 32, 3))
    w.draw("MX\nXX", {"*": 8.4}, (8, 31.5, 5))
    # The shaft through the head, brass under it, and two hands of leather.
    w.draw("\n".join(["gG", "bb"] + ["km", "mk"] * 4 + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"]), {"g": 3, "G": 3, "b": 2.8, "*": 2}, (8, 16.03, 7.03))
    w.draw(".Xx.\ngGgb\n.bb.", {"*": 3.4}, (8, -7, 6))
    pose(w, -2, third_scale=0.75, gui_scale=0.6, lift=4.0, first=(-34, 20, 14), first_scale=0.35, gui_shift=(-0.5, -1.5))


kill_switch()
