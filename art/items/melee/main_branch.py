"""Main Branch: a living greatstaff. A twisted trunk that parts into two boughs round a green heart, leaves in heavy clusters, a vine that
winds down it and roots for a foot. python3 art/items/melee/main_branch.py"""
from _shared import Weapon, pose
from melee_kit import COLOURS

COLOURS.update({"1": (52, 32, 18), "2": (92, 58, 30), "3": (136, 92, 48), "4": (184, 140, 80),
                "5": (30, 84, 36), "6": (62, 136, 50), "7": (126, 204, 70), "8": (206, 242, 128), "9": (244, 255, 214)})
GLOW = set("89")

LEAVES = """
...578...
.56778875
567678765
566767665
.5656655.
..55.55..
"""

SPRIG = """
.78.
6775
5665
.55.
"""


def main_branch():
    w = Weapon("main_branch", size=128)
    # The two boughs, curling up and in around the heart.
    w.draw("""
....43.....34....
...432.....2321..
..432.......2321.
..321........231.
.432.........2321
.321.........4321
.3214.......43210
.4321.......3221.
..3214.....43221.
..43214...432211.
...43214.4322211.
....43214432211..
.....433432221...
......4332221....
......1433221....
""".replace("0", "."), {"4": 2.4, "3": 2.6, "2": 2.4, "1": 2.0}, (8, 29, -0.5))
    # The heart between them, set in living wood.
    w.draw("""
.677.
67897
68996
67886
.566.
""", {"9": 4.6, "8": 4.2, "*": 3.4}, (8.03, 24, 5.5), glows=GLOW)
    # Crown: clusters of leaves at the tips and over the top, some seen from ahead so that it is full from any side.
    w.draw(LEAVES, {"8": 3.0, "7": 2.8, "6": 2.4, "5": 1.8}, (8.0, 32, -5.5), glows=GLOW)
    w.draw(LEAVES, {"8": 2.6, "7": 2.4, "6": 2.0, "5": 1.6}, (8.3, 31.9, 7.0), glows=GLOW)
    w.draw(LEAVES, {"*": 1.6}, (12.5, 31.5, 3.5), plane="front", glows=GLOW)
    w.draw(SPRIG, {"*": 3.6}, (8.4, 24, -3.5), glows=GLOW)
    w.draw(SPRIG, {"*": 3.0}, (8.5, 21, 13), glows=GLOW)
    w.draw(SPRIG, {"*": 1.4}, (13.5, 19, 9.5), plane="front", glows=GLOW)
    # The trunk, twisted, with knots, and a band of brass where the hand goes.
    trunk = ["3221", "4321", "4332", "2432", "1243", "3124", "4312", "4321"]
    w.draw("\n".join(trunk), {"*": 2.8}, (8, 14.03, 6.03))
    w.draw("\n".join(["gGGb", "1lL1", "1Ll1", "1lL1", "1Ll1", "1lL1", "gGGb"]), {"g": 3.4, "G": 3.4, "b": 3.4, "*": 2.6}, (8, 6, 6))
    w.draw("\n".join(["4321", "3214", "2143", "1432", "4321", "4332", "3221", "3221"]), {"*": 2.6}, (8.02, -1, 6.02))
    # The vine that winds round it, in front and behind.
    for y, z, art in ((14, 4.6, "7.\n.6\n..\n"), (11, 9.6, "56\n7.\n"), (-2, 4.6, ".7\n6.\n5.\n"), (-6, 9.6, "6.\n.7\n")):
        w.draw(art, {"*": 3.4}, (8, y, z), glows=GLOW)
    # Roots for a foot.
    w.draw("""
..3221..
.432.21.
43.32..1
3..2...1
...1....
""", {"*": 2.2}, (8.01, -9, 4), glows=GLOW)
    pose(w, 2, third_scale=0.9, gui_scale=0.46, lift=4.2, first=(-40, 18, 16), first_scale=0.3, gui_shift=(-0.4, -0.4))


main_branch()
