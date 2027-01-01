"""Patch Cable: a network cable wound in two loops on its plug's boot, the other plug standing up out of them.
python3 art/items/melee/patch_cable.py"""
import math

from _shared import GRIP, Weapon, pose
from melee_kit import COLOURS

# The jacket, three flat blues.
COLOURS.update({"u": (30, 52, 96), "p": (52, 92, 156), "P": (96, 148, 214)})


def loop(wide, tall, thick=2):
    """A ring of cable: light above, dark below."""
    rows = []
    for y in range(tall):
        row = ""
        for x in range(wide):
            dx, dy = (x - (wide - 1) / 2) / (wide / 2), (y - (tall - 1) / 2) / (tall / 2)
            inner = math.hypot((x - (wide - 1) / 2) / (wide / 2 - thick), (y - (tall - 1) / 2) / (tall / 2 - thick))
            if math.hypot(dx, dy) <= 1 and inner > 1:
                row += "P" if dy < -0.35 else "u" if dy > 0.45 else "p"
            else:
                row += "."
        rows.append(row)
    return "\n".join(rows)


def patch_cable():
    w = Weapon("patch_cable")

    def d(art, thick, at, **how):
        # Drawn from 0 up and lowered into what a model may fill.
        w.draw(art, thick, (at[0], at[1] - 6, at[2]), **how)

    # Two loops, one a little lower and forward, and the tie that holds them.
    d(loop(16, 18), {"*": 1.6}, (8, 24, 0))
    d(loop(14, 16), {"*": 1.6}, (9.2, 22.03, 0.5))
    d(".mm.\nkmmk\nkmmk\n.kk.", {"*": 4.4}, (8, 10, 6))
    # Up out of the loops to the plug: clear, with its gold pins and its catch.
    d("Pp\nPp\nPp\nPp\nPp\nPp", {"*": 1.8}, (8, 29.03, 7))
    d("""
.g.g.g.
.g.g.g.
AAWWAAa
AWWAAAa
AWAAAAa
AAAAAaa
aAAAAaa
.aaaaa.
.mmmmm.
..mmm..
""", {"g": 1.2, "m": 2.4, "*": 3}, (8, 38, 4.5))
    d(GRIP, {"*": 2}, (8, 6, 7))
    d("hHhh\nkmmk\nhHhh\nkmmk", {"*": 3}, (8, -1, 6))
    pose(w, -4, third_scale=0.8, gui_scale=0.55, lift=4.6, gui_shift=(-3.6, -3.6), first=(-36, 20, 14), first_scale=0.46)


patch_cable()
