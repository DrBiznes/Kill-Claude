"""Observer: a lantern with an eye in each of its four panes, hung on a chain from a long brass-bound haft.
python3 art/items/melee/observer.py"""
from _shared import Weapon, pose
from melee_kit import COLOURS

# The light in the glass.
COLOURS.update({"y": (255, 240, 170), "Y": (246, 198, 66), "Q": (176, 112, 20)})
GLOW = set("yYQwt")

PANE = """
QYYYYYYYQ
YYyyyyyYY
YyQQQQQyY
yQWWkWWQy
QWWkkkWWQ
yQWWkWWQy
YyQQQQQyY
YYyyyyyYY
QYYYYYYYQ
"""


def observer():
    w = Weapon("observer")

    def d(art, thick, at, up=True, **how):
        # Drawn from 0 up and lowered into what a model may fill; the lantern hangs closer to the haft than first drawn.
        w.draw(art, thick, (at[0], at[1] - (7 if up else 4), at[2]), **how)

    # The glass, and an eye on every side of it.
    d("\n".join(["Y" * 9] * 9), {"*": 9}, (8, 30, 3.5), glows=GLOW)
    d(PANE, {"*": 9.8}, (8, 29.99, 3.5), glows=GLOW)
    d(PANE, {"*": 9.8}, (12.5, 29.98, 8), plane="front", glows=GLOW)
    # The cage: a bar at each corner, a floor, a roof that steps up to a ring, spikes like lashes.
    for x in (3.2, 12.8):
        for z in (3.0, 12.0):
            d("\n".join(["g"] + ["b"] * 7 + ["g"]), {"*": 1.4}, (x, 30.03, z))
    d("GggggggggggG\nbbbbbbbbbbbb", {"*": 11.4}, (8, 21.5, 2))
    d("..gGGGGGGg..\nGggggggggggb\nbbbbbbbbbbbb", {"*": 11.4}, (8, 32.5, 2))
    d("..gGGg..\ngggggbbb", {"*": 7}, (8, 34.5, 4))
    d(".GGg.\nG...b\nG...b\n.gbb.", {"*": 1.6}, (8, 38.5, 5.5))
    for z, art in ((0.0, "G.\ngG\n.g"), (14.0, ".G\nGg\ng.")):
        d(art, {"*": 1.2}, (8, 35, z))
        d(art, {"*": 1.2}, (8, 24, z))
    d(".bb.\n.gg.\n..g.", {"*": 2.4}, (8, 19.5, 6))
    # The chain: links that stand across and along.
    d(".HH.\nH..m\nH..m\n.mm.", {"*": 1.2}, (8, 17, 6))
    d("H\nH\nm\nm", {"*": 3.6}, (8, 14, 7.5))
    d(".HH.\nH..m\nH..m\n.mm.", {"*": 1.2}, (8, 11, 6))
    # The haft, bound in brass, with a second small eye at its head.
    d(".gGGg.\ngGkkgb\ngkWkkb\ngGkkgb\n.bbbb.", {"W": 4.6, "k": 4.4, "*": 4}, (8, 8, 5), up=False)
    d("\n".join(["Ll", "lL", "LL", "gg"] * 2 + ["Ll"]), {"g": 2.8, "*": 2}, (8, 3, 7), up=False)
    d(".gg.\ngGgb\nbggb\n.bb.\n..g.", {"*": 3}, (8, -6, 6), up=False)
    pose(w, -5, third_scale=0.7, gui_scale=0.5, lift=5.0, gui_shift=(-2.6, -2.6), first=(-36, 20, 14), first_scale=0.36)


observer()
