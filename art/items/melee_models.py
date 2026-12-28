"""The 3D models of the melee and thrown weapons, from pixel drawings (docs/m1b/arsenal.md §2a).

    python art/items/melee_models.py [name ...]

Run from the repo root; needs Pillow. Edit the drawings here and re-run, never the output. Handles stand upright
with the grip around the origin of a block (8, 0, 8), the edge or the front faces north (-z), away from the holder.
"""
import sys

from melee_kit import Weapon


def held(first, third, gui, ground=0.6, fixed=None):
    """Each pose is (rotation, translation, scale); the left hand mirrors the right."""
    pose = lambda p: {"rotation": list(p[0]), "translation": list(p[1]), "scale": [p[2]] * 3}
    return {"thirdperson_righthand": pose(third), "thirdperson_lefthand": pose(third), "firstperson_righthand": pose(first), "firstperson_lefthand": pose(first),
            "ground": pose(((0, 0, 0), (0, 3, 0), ground)), "gui": pose(gui), "fixed": pose(fixed or ((0, 90, 0), (0, 0, 0), 0.7)), "head": pose(((0, 0, 0), (0, 14, 0), 0.8))}


def blade():
    """A broad, clipped blade of ink with an edge of light, a swept brass guard and a clay pommel."""
    w = Weapon("blade")
    w.draw("""
.......h.
......wh.
.....wth.
....wtmHh
...wtmmHh
..wtqmmHh
..wtqmkHh
.wtqmkkHh
.wtqmqkHh
.wtqmkkHh
.wtqmqqHhh
.wtqmkkHhh
.wtqmqqHh
..wtqkkHh
..wtqqkHh
..wtqkkHhh
..wtqqqHhh
..wtqkkHh
..wtqqkHh
..wtqkkHh
..wtqmmHh
...kkkkkk
""", {"w": 0.6, "t": 0.6, "q": 1.4, "k": 1.4, "m": 2, "h": 2, "H": 2.6, "*": 2}, (8, 27, 2.5))
    # Guard, grip and pommel. The guard's front horn sweeps up in front of the edge.
    w.draw("""
gG........
bgG.....G.
.bgGGGGGg.
..bbgggbb.
...bbbbb..
""", {"*": 3.4}, (8, 8, 2.5))
    w.draw("""
Ll
lL
LL
Ll
lL
LL
Ll
lL
""", {"*": 1.8}, (8, 3, 7))
    w.draw("""
.bgGb.
.COOC.
cCCCCc
.cCCc.
""", {"b": 2.6, "g": 2.6, "G": 2.6, "*": 3.2}, (8, -5, 5))
    w.write(held(((-25, 50, 10), (0, 3.6, 0), 0.44), ((-10, 0, 0), (0, 5.6, 0.5), 0.85), ((0, 70, -45), (-1.4, -1.4, 0), 0.68)))


ALL = {"blade": blade}
if __name__ == "__main__":
    for name in sys.argv[1:] or ALL:
        ALL[name]()
