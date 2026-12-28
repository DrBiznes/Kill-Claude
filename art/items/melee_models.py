"""The 3D models of the melee weapons, from pixel drawings (docs/m1b/arsenal.md §3a).

    python art/items/melee_models.py [name ...]

Run from the repo root; needs Pillow. Edit the drawings here and re-run, never the output. Handles stand upright
with the grip around the origin of a block (8, 0, 8), the edge or the front faces north (-z), away from the holder.
"""
import math
import sys

from melee_kit import Weapon


def held(first, third, gui, ground=0.6, fixed=None):
    """Each pose is (rotation, translation, scale); the left hand mirrors the right."""
    pose = lambda p: {"rotation": list(p[0]), "translation": list(p[1]), "scale": [p[2]] * 3}
    return {"thirdperson_righthand": pose(third), "thirdperson_lefthand": pose(third), "firstperson_righthand": pose(first), "firstperson_lefthand": pose(first),
            "ground": pose(((0, 0, 0), (0, 3, 0), ground)), "gui": pose(gui), "fixed": pose(fixed or ((0, 90, 0), (0, 0, 0), 0.7)), "head": pose(((0, 0, 0), (0, 14, 0), 0.8))}


def in_hand(rotation, scale, grip):
    """The first-person pose that puts the handle, at height `grip` of the drawing, in the hand: where MeleeHandClient turns it."""
    x, y, z = (math.radians(a) for a in rotation)
    # The upright handle after the turns, which go x, then y, then z.
    up = (-math.cos(y) * math.sin(z), math.cos(x) * math.cos(z) - math.sin(x) * math.sin(y) * math.sin(z), math.sin(x) * math.cos(z) + math.cos(x) * math.sin(y) * math.sin(z))
    far = scale * (8 - grip)
    return rotation, [round(a * far + b, 2) for a, b in zip(up, (0, 1.6, 0))], scale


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
""", {"*": 3.4}, (8, 8.03, 2.53))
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
    w.write(held(in_hand((-35, 15, 12), 0.5, -1), ((-10, 0, 0), (0, 5.6, 0.5), 0.85), ((0, 70, -45), (-0.6, -0.6, 0), 0.64)))


def reply_all():
    """A glaive with the reply-all icon for a blade: two arrowheads, and their tail wound down the pole."""
    w = Weapon("reply_all")
    head = []
    for r in range(-7, 8):
        a = abs(r)
        front = "wNWNn" if a < 6 else "wNNn." if a == 6 else "wNn.."
        back = "tgGgb" if a < 6 else "tggb." if a == 6 else "tgb.."
        head.append("." * a + front + back)
    # The tail leaves the gold arrow in the middle.
    head[6] = head[6].ljust(11, ".")[:11] + "bb"
    head[7] = head[7].ljust(10, ".")[:10] + "GGG"
    head[8] = head[8].ljust(11, ".")[:11] + "gg"
    w.draw("\n".join(head), {"w": 0.6, "t": 0.8, "N": 1.6, "W": 1.6, "n": 1.6, "*": 2.2}, (8, 27, -6))
    # The pole, brass at its top, foot and around the leather.
    pole = ["gG", "bg", "km", "km", "mh", "km"] + ["km", "mk", "km", "kk"] * 2 + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"] + ["km", "mk", "km", "kk"] * 2 + ["gG", "Gg", "bb"]
    w.draw("\n".join(pole), {"g": 2.6, "G": 2.6, "b": 2.6, "*": 2}, (8, 28.03, 7.03))
    # The tail's ribbon behind the pole, and the seal that holds it all.
    w.draw("""
gg.
.Gg
..G
..g
.gG
.g.
gb.
b..
""", {"*": 1.4}, (8, 21, 9))
    w.draw(".CC.\nCOCc\nCCcc\n.cc.", {"*": 3.6}, (8, 21.5, 6))
    w.write(held(in_hand((-36, 20, 20), 0.45, 2), ((-15, 0, 0), (0, 4.5, 0.5), 0.8), ((0, 70, -45), (-2.4, -2.4, 0), 0.54)))


def pointer():
    """A spear with the mouse pointer for a head. Stands in until the Blockbench one."""
    w = Weapon("pointer")
    w.draw("""
.....w.....
....tWt....
....wWt....
...tWWNt...
...wWWNt...
..tWWWNNt..
..wWWWNNt..
.tWWWWNNNt.
.wWWWNNNNt.
tWWWNkNNNNt
wWNtkkktNNt
tNt.kgk.tNt
tt..bGb..tt
""", {"w": 0.6, "t": 0.6, "W": 1.6, "N": 1.6, "k": 2.2, "g": 2.8, "G": 2.8, "b": 2.8}, (8, 31, 5.5))
    # The pole with leather where the hands go, and a clay foot.
    pole = ["gG", "bb"] + ["km", "mk", "km", "mh"] * 2 + ["gG"] + ["Ll", "lL", "LL"] * 3 + ["Gg"] + ["km", "mk", "km", "mh"] * 2 + ["gG", "CO", "cC"]
    w.draw("\n".join(pole), {"g": 2.6, "G": 2.6, "b": 2.6, "C": 2.8, "O": 2.8, "c": 2.4, "*": 1.8}, (8, 18.03, 7.03))
    w.write(held(in_hand((-66, 14, 8), 0.5, 3), ((-15, 0, 0), (0, 4.5, 0.5), 0.8), ((0, 70, -45), (-1.8, -1.8, 0), 0.56)))


def tab_and_shift():
    """One of two curved swords, with the Tab key for a guard. Stands in until Blockbench makes the two of them."""
    w = Weapon("tab_and_shift")
    w.draw("""
.......hh
.....wtHh
....wtmH.
...wtqmH.
..wtqmmH.
..wtmkkH.
.wtqmkkH.
.wtqmqkH.
.wtqmkkH.
.wtqmqkH.
.wtqmkkH.
..wtqqkH.
..wtqkkH.
..wtqkkH.
...wtqkH.
...wtqkH.
...kkkkk.
""", {"w": 0.6, "t": 0.6, "q": 1.2, "h": 1.4, "*": 1.6}, (8, 21, 3))
    w.draw("""
.NWWWWWWN.
NWWWkWWkWn
NWkkkkWkWn
NWWWkWWkWn
nnnnnnnnnn
""", {"k": 3.7, "*": 3.4}, (8, 4.03, 2.53))
    w.draw("Ll\nlL\nLL\nLl\nlL\nLL", {"*": 1.8}, (8, -1, 6.8))
    w.draw(".gG.\nbCCg\n.bb.", {"C": 2.8, "*": 2.4}, (8, -7, 5.8))
    w.write(held(in_hand((-38, 18, 14), 0.5, -4), ((-10, 0, 0), (0, 6.2, 0.5), 0.85), ((0, 70, -45), (0.8, 0.8, 0), 0.8)))


def legacy_code():
    """A slab of old stone with lines of code cut into it that still glow. Stands in until the Blockbench one."""
    w = Weapon("legacy_code")
    w.draw("""
...sSS......
.sSSsSS.....
sSSsssSs..s.
sSsssssSssSr
SSttttsssssr
SsssssssrssR
Ssstttsttssr
sSssssssssr.
sSssttttssr.
SSsssssssssr
Ssttssssrssr
SssssssrrssR
sSsttttsrssr
.Ssssssssssr
.sstttttsser
sSsssssssser
SSttsssrseer
SsssssrrssRr
Ssstttssssrr
sSsssssssssr
sSttttttsssr
SSsssssssssr
SsssrssstssR
Ssstrrssssrr
sSssssttsssr
sesssssssssr
eeSttttssssr
Seesssssssrr
.rrrrrrrrrr.
""".replace("R", "r"), {"r": 2.6, "t": 3, "e": 3.3, "*": 3}, (8, 31.5, 2))
    w.draw("""
bgGGGGGGGGgb
kbgbbCCbbgbk
..kkkkkkkk..
""", {"C": 4.6, "*": 4.2}, (8, 3.03, 2.03))
    w.draw("\n".join(["Ll", "lL", "LL"] * 3), {"*": 2.2}, (8, 0, 7))
    w.draw(".rs.\nrsSs\nrssr", {"*": 3.4}, (8, -9, 6))
    w.write(held(in_hand((-34, 18, 14), 0.5, -4), ((-10, 0, 0), (0, 6, 0.5), 0.9), ((0, 70, -45), (-1.6, -1.6, 0), 0.54)))


ALL = {f.__name__: f for f in (blade, reply_all, pointer, tab_and_shift, legacy_code)}
if __name__ == "__main__":
    for name in sys.argv[1:] or ALL:
        ALL[name]()
