"""Merge Conflict: two half blades fused along a jagged white seam, green before and red behind, a crossed guard.
python3 art/items/melee/merge_conflict.py"""
from _shared import Weapon, pose
from melee_kit import COLOURS

COLOURS.update({"i": (28, 120, 52), "I": (96, 224, 112), "u": (132, 20, 40), "U": (232, 66, 72)})
GLOW = set("IUw")


def merge_conflict():
    w = Weapon("merge_conflict")
    w.draw("""
.I......U.
.II....UU.
.IIi..uUU.
.IIiw.uUU.
.IIiwwuUU.
.IIiiwuUU.
.IIiwwuUU.
.IIiiwwUU.
.IIiiwuUU.
.IIiwwuUU.
.IIiiwuUU.
.IIiiwwUU.
.IIiiwuUU.
.IIiwwuUU.
.IIiiwuUU.
.IIiiwwUU.
.IIiiwuUU.
.IIiwwuUU.
""", {"I": 0.8, "U": 0.8, "w": 2.2, "i": 1.6, "u": 1.6, "*": 1.6}, (8, 30, 3), glows=GLOW)
    # The guard: an X of the two colours, a brass pin where they cross.
    w.draw("""
II......UU
.IIi..uUU.
..iIikuUu.
..uUukiIi.
.UUu..iII.
UU......II
""", {"*": 3.0}, (8, 14, 3), glows=GLOW)
    w.draw("gG\nbg", {"*": 4}, (8, 12, 7))
    w.draw("\n".join(["Ll", "lL", "LL"] * 2 + ["Ll"]), {"*": 1.8}, (8, 8, 7))
    w.draw(".GG.\nIGgU\n.bb.", {"*": 3}, (8, 1, 6), glows=GLOW)
    pose(w, 4, third_scale=0.8, gui_scale=0.72, lift=4.8, first_scale=0.46)


merge_conflict()
