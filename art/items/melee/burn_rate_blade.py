"""Burn Rate: a wavy blade of black iron with a seam of fire that widens to the foot, horns of flame for a guard and a
coin for a pommel. python3 art/items/melee/burn_rate_blade.py"""
from _shared import Weapon, pose
from melee_kit import COLOURS

COLOURS.update({"y": (255, 244, 176), "Y": (255, 184, 44), "Q": (214, 66, 24)})
GLOW = set("yYQ")


def burn_rate_blade():
    w = Weapon("burn_rate_blade")
    w.draw("""
......Q.....
.....QYQ....
.....QYmQ...
....QYkkQ...
...QYkkkmQ..
...QYkykkQ..
....QYkykQ..
.....QkYkmQ.
....QYkYkkQ.
...QYkkYkmQ.
..QYkkyYkQ..
..QYkyYkQ...
...QkyYkQ...
...QYkYkkQ..
....QkyYkmQ.
....QYyYkkQ.
...QYkyYkmQ.
..QYkyyYkQ..
..QYkyyYkQ..
..QYkyyYkkQ.
...QYkyyYkmQ
...QYkyyYkmQ
..QYkyyyYkQ.
..QYkyyyYkQ.
""", {"Q": 0.8, "Y": 1.0, "y": 2.2, "k": 1.8, "m": 2.0, "*": 1.8}, (8, 32, 2), glows=GLOW)
    w.draw("""
Y...........Y.
QY.........YQ.
.QY.......YQ..
.QkkQ...QkkQ..
..kmkkkkkkm...
....kmmmmk....
""", {"*": 3.0}, (8, 10.5, 1), glows=GLOW)
    w.draw(".yy.\nyYYy\n.yy.", {"*": 4}, (8, 8.6, 6), glows=GLOW)
    w.draw("\n".join(["mk", "Qm", "km"] * 2 + ["mk"]), {"*": 1.9}, (8, 4.6, 7))
    # A coin, half burnt away.
    w.draw("""
.gGGg.
gGbbGg
GbyYbG
gbYQbG
.gbbg.
""", {"*": 2.0}, (8, -2.4, 5), glows=GLOW)
    pose(w, 1, third_scale=0.72, gui_scale=0.6, lift=4.8, first=(-37, 19, 15), first_scale=0.42, gui_shift=(-0.6, -0.6))


burn_rate_blade()
