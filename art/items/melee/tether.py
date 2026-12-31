"""Tether: a coil of braided cord with glowing knots, a brass hook with two barbs on top of it, ferrules on the grip.
python3 art/items/melee/tether.py"""
import math

from _shared import GRIP, Weapon, pose
from melee_kit import COLOURS

# Braid: rope the colour of sailcloth, dark between the strands.
COLOURS.update({"i": (118, 96, 66), "I": (178, 152, 108), "o": (222, 200, 150)})


def coil(wide, tall):
    """A loop of braided cord: strands that cross, and a knot of light every so often."""
    rows = []
    for y in range(tall):
        row = ""
        for x in range(wide):
            cx, cy = (wide - 1) / 2, (tall - 1) / 2
            outer = math.hypot((x - cx) / (wide / 2), (y - cy) / (tall / 2))
            inner = math.hypot((x - cx) / (wide / 2 - 2), (y - cy) / (tall / 2 - 2))
            if outer <= 1 and inner > 1:
                turn = int((math.atan2(y - cy, x - cx) + math.pi) / (2 * math.pi) * 24)
                row += "t" if turn % 6 == 2 else "o" if turn % 2 == 0 and y < cy else "I" if turn % 2 == 0 or y < cy else "i"
            else:
                row += "."
        rows.append(row)
    return "\n".join(rows)


def tether():
    w = Weapon("tether")

    def d(art, thick, at, **how):
        # Drawn from 0 up and lowered into what a model may fill.
        w.draw(art, thick, (at[0], at[1] - 6, at[2]), **how)

    d(coil(14, 16), {"*": 1.8, "t": 2.6}, (8, 20, 1))
    d(coil(12, 13), {"*": 1.6, "t": 2.4}, (6.8, 18.03, 2.5))
    # The rope up to the hook.
    d("oI\nIi\noI\nIi\noI\nIi\noI", {"*": 1.8}, (8, 27.03, 7))
    # The hook: a long point, two barbs that turn back, a ring and a light in the collar.
    d("""
......GG......
......Gg......
.....GGgg.....
.....Gggb.....
G....Gggb....G
Gg...Gggb...gb
Ggg..Gggb..ggb
.Ggg.Gggb.ggb.
..GggGggbgbb..
...bgggggbb...
.....bttb.....
.....gwwg.....
.....bggb.....
""", {"t": 3.8, "w": 3.8, "*": 2.2}, (8, 37, 1))
    # The guard, the grip and the pommel ring.
    d("gGGGGGg\n.bgggb.", {"*": 3.6}, (8, 8, 4.5))
    d(GRIP, {"*": 2}, (8, 6, 7))
    d("gGgb\nbttb\nbggb\n.bb.", {"t": 3.4, "*": 3}, (8, -1, 6))
    pose(w, -4, third_scale=0.82, gui_scale=0.55, lift=4.6, gui_shift=(-3.4, -3.4), first=(-36, 20, 14), first_scale=0.46)


tether()
