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
    """A spear with the mouse pointer for a head: a cream arrow with a ridge, its dark outline, and an edge of light round that."""
    w = Weapon("pointer")
    w.draw("""
......w......
.....twt.....
.....tkt.....
....wkWkt....
....tkWkt....
...wkWWNkt...
...tkWWNkt...
..wkWWWNNkt..
..tkWWWNNkt..
.wkWWWWNNNkt.
.tkWWWWNNNkt.
wkWWWWkNNNNkt
tkWWWkkkNNNkt
tkWWk...kNNkt
tkWk.....kNkt
tkk.......kkt
tt.........tt
""", {"w": 0.6, "t": 0.6, "k": 1.4, "*": 2}, (8, 32, 1.5))
    # The ridge down the middle, and the brass that the pole ends in.
    w.draw("W\nW\nW\nW\nW\nW\nW", {"*": 2.8}, (8, 28, 7.5))
    w.draw(".g.\n.G.\ngGg\nbGb\nbgb", {"G": 3.4, "g": 3, "b": 2.6}, (8, 21, 6.5))
    # The pole with leather where the hands go, and a clay foot.
    pole = ["mk"] + ["km", "mk", "km", "mh"] * 2 + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"] + ["km", "mk", "km", "mh"] * 2 + ["gG"]
    w.draw("\n".join(pole), {"g": 2.8, "G": 2.8, "b": 2.6, "l": 2.2, "L": 2.2, "*": 1.8}, (8, 16.03, 7.03))
    w.draw(".CO.\ncCOC\ncCCc\n.cc.", {"C": 3.2, "O": 3.2, "c": 2.6}, (8, -11, 6))
    w.write(held(in_hand((-66, 14, 8), 0.5, 3), ((-15, 0, 0), (0, 4.5, 0.5), 0.8), ((0, 70, -45), (-1.1, -1.1, 0), 0.54)))


def curved(name, blade, key, cap, legend):
    """One of the two swords: a blade that curves back like a shamshir's, on a key of a keyboard, legend up."""
    w = Weapon(name)
    w.draw(blade, {"w": 0.6, "t": 0.6, "q": 1.2, "h": 2, "H": 2, "g": 2.4, "G": 2.4, "*": 1.5}, (8, 21, 3))
    # The key: a wide foot, and the cap that stands out of it on both sides.
    wide, high = len(cap.split()[0]), len(cap.split())
    w.draw(key, {"*": 3}, (8, 4.03, 8 - len(key.split()[0]) / 2))
    w.draw(cap, {"*": 4.4}, (8, 4.03 - 0.5, 8.03 - wide / 2), glows=set())
    rows = legend.strip("\n").split("\n")
    w.draw(legend, {"*": 4.7}, (8, 4.03 - 0.5 - (high - len(rows)) / 2, 8.03 - len(rows[0]) / 2))
    bottom = 4 - len(key.split())
    w.draw("Ll\nlL\nLL\nLl\nlL\nLL", {"*": 2}, (8, bottom, 7))
    w.draw(".gG.\ngCOb\nbCCb\n.bb.", {"C": 3.2, "O": 3.2, "*": 2.6}, (8, bottom - 6, 6))
    w.write(held(in_hand((-38, 18, 14), 0.5, -4), ((-10, 0, 0), (0, 6.2, 0.5), 0.85), ((0, 70, -45), (0.8, 0.8, 0), 0.8)))


def tab_shift():
    """Tab, the sword in the right hand and the one in the slot. Its key has Tab's two arrows."""
    curved("tab_shift", """
...........h
.........wtH
.......wwtHh
......wtqHh.
.....wtqmH..
....wtqmHh..
...wtqmkH...
...wtqmkH...
..wtqmkHh...
..wtqmkH....
..wtqmkH....
..wtqmkH....
..wtqmkH....
..wtqmkHh...
...wtqkkH...
...wtqkkH...
...gGGGGg...
""", "\n".join(["n" * 14] * 5), "\n".join(["NWWWWWWWWWWWN", "WWWWWWWWWWWWW", "WWWWWWWWWWWWW", "NNNNNNNNNNNNN"]), """
k.k.....k.k
kkkkk.kkkkk
k.k.....k.k
""")


def shift():
    """Shift, the sword in the left hand: a dark, wider key with an arrow that points up the blade, which is notched at its back."""
    curved("shift", """
..........hh
........wtHh
......wwtHh.
.....wtqmH..
....wtqmHh..
...wtqmmHhh.
...wtqmkHh..
..wtqmkkH...
..wtqmkkHh..
..wtqmkkHhh.
..wtqmkkHh..
..wtqmkkH...
..wtqmkkH...
...wtqkkHh..
...wtqkkH...
...wtqkkH...
...gGGGGg...
""", "\n".join(["k" * 16] * 6), "\n".join(["h" * 14, "h" + "m" * 12 + "h", "m" * 14, "m" * 14, "k" * 14]), """
..WW..
.WWWW.
WWWWWW
..WW..
""")


def legacy_code():
    """A slab of old stone. Its lines of code are cut into both sides and still glow; brass clamps hold the crack together."""
    w = Weapon("legacy_code")
    w.draw("""
....sSS.....
...sSSSs....
.rsSSsSSs.r.
rsSssssSSsSr
rSsttttsssSr
sSsssssssrsr
rSssttsttrsr
rSssssssrrs.
rsssttttssr.
rSssssssssSr
sSsttsssssSr
rSssssssssSr
rSsttttttsSr
.sssssssssSr
.rssttsttsrr
rSssssssssrr
sSssttttsssr
rSssssssssSr
rSsttsrsssSr
rSsssrrsssSr
sSsrrsttttSr
rssrssssssSr
rSsttttsssSr
resssssssssr
eeessttttser
reeessssseer
.reesssseer.
""", {"r": 3.2, "S": 4.4, "s": 4.4, "t": 3.4, "e": 4.9}, (8, 32, 2))
    # Two clamps over the cracks, the guard, a long grip and what is left of the pedestal it was pulled from.
    w.draw("bggGggggggGggb", {"G": 5.6, "*": 5.2}, (8, 25.03, 1.03))
    w.draw("bggGggggggGggb", {"G": 5.6, "*": 5.2}, (8, 14.03, 1.03))
    w.draw("""
gG..........Gg
bgGGGGGGGGGGgb
kbggbCOOCbggbk
.kkkkbCCbkkkk.
""", {"C": 6.4, "O": 6.4, "k": 4.4, "*": 5.4}, (8, 7.03, 1.03))
    w.draw("\n".join(["Ll", "lL", "LL"] * 3), {"*": 2.6}, (8, 3, 7))
    w.draw(".gGg.\nrsSSr\nrsssr\n.rrr.", {"g": 3.2, "G": 3.2, "r": 3.6, "*": 4.4}, (8, -6, 5.5))
    w.write(held(in_hand((-34, 18, 14), 0.5, -4), ((-10, 0, 0), (0, 6, 0.5), 0.9), ((0, 70, -45), (-1.8, -1.8, 0), 0.52)))


def git_pull():
    """A halberd drawn like a branch in git: it leaves the main line at one node, is an axe blade on the way, and comes back at the other."""
    w = Weapon("git_pull")
    w.draw("""
........w.......
.......twt......
.......tkt......
.......kmk......
...w...kmk......
..wtk.......kk..
.wtqkkk...kkkkk.
wtqmmkk...kkhkkt
wtqmk........kkt
wtqk...kmk....kt
wtqk...kmk....kt
wtqmk..kmk...kt.
wtqmmkk.....tt..
.wtqkkk.........
..wtk...........
...w............
""", {"w": 0.6, "t": 0.6, "q": 1.4, "k": 2, "h": 2.2, "*": 2.2}, (8, 32, -0.53))
    # The two nodes, round and thicker than all the rest.
    for y in (27.5, 21.03):
        w.draw(".gGg.\ngbkbg\nGkCkG\ngbkbg\n.gGg.", {"C": 3, "k": 2.3, "b": 2.3, "*": 2.7}, (8, y, 5.5))
    pole = ["mk"] + ["km", "mk", "km", "mh"] * 2 + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"] + ["km", "mk", "km", "mh"] * 2 + ["gG"]
    w.draw("\n".join(pole), {"g": 2.8, "G": 2.8, "b": 2.6, "l": 2.2, "L": 2.2, "*": 1.8}, (8, 16.03, 7.03))
    w.draw(".CO.\ncCOC\ncCCc\n.cc.", {"C": 3.2, "O": 3.2, "c": 2.6}, (8, -11, 6))
    w.write(held(in_hand((-40, 20, 18), 0.46, 2), ((-15, 0, 0), (0, 4.5, 0.5), 0.8), ((0, 70, -45), (-2.0, -2.0, 0), 0.52)))


def ban_hammer():
    """A judge's gavel for somebody three metres tall. The faces are clay, and the sign on its sides needs no words."""
    w = Weapon("ban_hammer")
    # The barrel, rounded above and below, with a brass hoop at either end.
    w.draw("\n".join(["bgkmhhhhhmkgb"] + ["bGkmmmmmmmkGb"] * 3 + ["bgkkmmmmmkkgb"] * 3 + ["bgkkkkkkkkkgb"] * 2), {"b": 10, "g": 10, "G": 10, "*": 9}, (8, 29.5, 1.5))
    for y in (30.5, 20.5):
        w.draw("gGbbbbbbbbbGg", {"*": 6.6}, (8, y, 1.5))
    w.draw("""
..ttttt..
.tt...tt.
ttt....tt
tt.t...tt
tt..t..tt
tt...t.tt
tt....ttt
.tt...tt.
..ttttt..
""", {"*": 9.5}, (8, 29.46, 3.5))
    # What it strikes with: turned clay, a ring in each face and a brass nail in the middle.
    face = """
..CCCCC..
.COOOOCC.
CCcccccCC
COcCCCcCC
COcCgCcCc
COcCCCcCc
CCcccccCc
.CCCCCcc.
..ccccc..
"""
    for z, out in ((0.5, -1), (15.5, 1)):
        w.draw(face, {"*": 2}, (12.5, 29.5, z), plane="front")
        w.draw(".gg.\ngGGg\ngGGg\n.bb.", {"*": 0.6}, (10, 27, z + out), plane="front")
    w.draw("gGGg\nbGgb\n.gb.", {"*": 4}, (8, 19.53, 6))
    pole = ["km", "mk", "km", "mh"] * 2 + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"]
    w.draw("\n".join(pole), {"g": 3, "G": 3, "b": 2.8, "l": 2.4, "L": 2.4, "*": 2}, (8, 17.03, 7.03))
    w.draw(".gG.\ncCOC\ncCCc\n.cc.", {"g": 3, "G": 3, "*": 3.6}, (8, -4, 6))
    w.write(held(in_hand((-34, 22, 16), 0.46, -1), ((-10, 0, 0), (0, 5.4, 0.5), 0.85), ((0, 70, -45), (-1.6, -1.6, 0), 0.56)))


def zero_latency():
    """A katana with nothing on it that isn't needed: a long narrow blade, a line of light, a round guard, a cord of clay."""
    w = Weapon("zero_latency")
    w.draw("""
.....w
....wh
....wH
...wkH
...wkh
...wkh
..wkkh
..wkh.
..wkh.
..wkh.
.wkkh.
.wkh..
.wkh..
.wkh..
.wkh..
wkkh..
wkh...
wkh...
wkh...
wkh...
wkh...
wkh...
wkh...
gGg...
gGb...
""", {"w": 0.5, "g": 1.7, "G": 1.7, "b": 1.7, "k": 0.8, "*": 1}, (8, 32, 6.6))
    w.draw("..gg..\n.gkkg.\ngkbbkG\ngkbbkG\n.gkkG.\n..GG..", {"b": 1.1, "k": 0.8, "*": 1.2}, (5, 7.2, 5), plane="top")
    w.draw("CC\nWC\nCW\nCC\nWC\nCW\nCC\nWC\nCW", {"W": 2.1, "*": 1.8}, (8, 7, 7))
    w.draw("gG\nbb", {"*": 2.2}, (8, -2, 7))
    w.write(held(in_hand((-38, 16, 12), 0.5, 1), ((-10, 0, 0), (0, 5.2, 0.5), 0.85), ((0, 70, -45), (-1.7, -1.7, 0), 0.58)))


def cherry_picks():
    """Three slim steel picks fanned out in one hand, points up, with a pair of cherries hanging from them."""
    w = Weapon("cherry_picks")
    one = """
.A
.A
tA
tA
ta
tA
tA
ta
tA
aa
gG
km
mk
km
mk
gb
"""
    deep = {"t": 0.5, "g": 1.8, "G": 1.8, "b": 1.5, "A": 0.8, "a": 0.9, "*": 1.2}
    w.draw(one, deep, (8, 18, 7))
    for side in (-1, 1):
        w.draw(one, deep, (8 + side * 1.4, 17, 7), turn=("z", -22.5 * side, (8 + side * 1.4, 2, 8)))
    # The cord that ties them together. A leaf and two cherries hang from it, on the side that the holder sees.
    w.draw("Ll\nlL", {"*": 5}, (8, 6.5, 6.9))
    w.draw("""
.JJ....
JjJJ...
.jjj...
..j.jj.
.j...j.
......j
""", {"j": 0.6, "J": 0.8}, (11.6, 9, 10.4), plane="front")
    cherry = ("XWX\nXXx\nxxz", "XXx\nXxx\nxxz", "XXX\nXXx\nXxx")
    w.ball((10.2, 3.1, 10.6), cherry)
    w.ball((4.9, 1.1, 10.8), cherry)
    w.write(held(in_hand((-32, 18, 10), 0.62, 3), ((-10, 0, 0), (0, 3.6, 0.5), 0.85), ((10, 30, -20), (0.4, -0.8, 0), 0.9)))


def throw_exception():
    """A javelin whose head is an exclamation mark from every side: four clay blades with an edge of light, and a round bead behind them."""
    w = Weapon("throw_exception")
    head = """
...w...
..wOw..
.tCOCt.
tCCOCCt
tCCOCCt
.CCOCC.
.CCOCC.
.CCOCC.
..COC..
..COC..
..COC..
..cCc..
"""
    deep = {"w": 0.5, "t": 0.6, "C": 1.2, "O": 1.6, "c": 1.6}
    w.draw(head, deep, (8, 32, 4.5))
    w.draw("\n".join(r[:3] + "." + r[4:] for r in head.split()[1:]), deep, (11.5, 30.97, 8), plane="front")
    w.draw("gG\nbg", {"*": 1.6}, (8, 20, 7))
    w.ball((8, 16.2, 8), ("OOC\nOCC\nCCc", "COO\nCCO\ncCC", "OOC\nOOC\nCCC"))
    pole = ["gG", "bb"] + ["km", "mk", "km", "kk"] * 2 + ["mk", "km"] + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"] + ["km", "mk"] + ["gG", "bb"]
    w.draw("\n".join(pole), {"g": 2.4, "G": 2.4, "b": 2.4, "*": 1.7}, (8, 14, 7))
    w.write(held(in_hand((-36, 18, 16), 0.45, -4), ((-12, 0, 0), (0, 5.6, 0.5), 0.8), ((0, 70, -45), (-1.4, -1.4, 0), 0.52)))


def singularity():
    """STAND-IN until the Blockbench queue's job 19: a sword as long as two people, night-dark with an edge of light, and a hole near the guard where the light bends."""
    w = Weapon("singularity")
    rows = ["....w....", "...wtw...", "...tdt...", "..wtdtw.."]
    for i in range(30):
        hole = 21 <= i <= 25
        mid = {21: "wtw", 22: "t.t", 23: "t.t", 24: "t.t", 25: "wtw"}.get(i, "dDf" if i % 5 else "DDd")
        rows.append(".wt" + mid + "tw." if hole else ".wd" + mid + "dw." if i % 2 else ".td" + mid + "dt.")
    w.draw("\n".join(rows), {"w": 0.6, "t": 0.8, "d": 1.8, "D": 2.4, "f": 1.8}, (8, 32, 3.5))
    w.draw("G...........G\ngGbbgGGGgbbGg\n.bbbbgggbbbb.", {"*": 3.2}, (8, -1.97, 1.5))
    w.draw("\n".join(["Ll", "lL", "LL"] * 3), {"*": 2}, (8, -5, 7))
    w.draw(".gG.\ncCOC\n.cc.", {"*": 3}, (8, -13, 6))
    w.write(held(in_hand((-34, 22, 16), 0.5, -9), ((-10, 0, 0), (0, 9, 0.5), 1.45), ((0, 70, -45), (-0.6, -0.6, 0), 0.34)))


def hard_fork():
    """STAND-IN until the Blockbench queue's job 19: a great trident whose two arms each fork again, four points of light on a long dark pole."""
    w = Weapon("hard_fork")
    w.draw("""
w..w.....w..w
t..t.....t..t
t..t.....t..t
A..A.....A..A
A..A.....A..A
aAAa.....aAAa
.aA.......Aa.
..A.......A..
..AA.....AA..
..aA.....Aa..
...AA...AA...
...aAA.AAa...
....aAAAa....
.....gGg.....
.....bGb.....
""", {"w": 0.5, "t": 0.6, "g": 2.6, "G": 2.6, "b": 2.6, "*": 1.4}, (8, 32, 1.5))
    pole = ["km", "mk", "km", "kk"] * 4 + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"] + ["km", "mk"] + ["gG", "bb"]
    w.draw("\n".join(pole), {"g": 2.4, "G": 2.4, "b": 2.4, "*": 1.7}, (8, 17.03, 7))
    w.write(held(in_hand((-36, 18, 16), 0.5, -4), ((-12, 0, 0), (0, 7, 0.5), 1.25), ((0, 70, -45), (-0.8, -0.8, 0), 0.36)))


def _stand_in(name, head, deep, top, width, pole, hand, third=0.9, gui=0.5):
    """A stand-in until the Blockbench queue's job 20: a head drawn once, on a handle."""
    w = Weapon(name)
    w.draw(head, deep, (8, top, 8 - width / 2))
    w.draw("\n".join(pole), {"g": 2.4, "G": 2.4, "b": 2.4, "*": 1.7}, (8, top - head.strip().count("\n") - 0.97, 7))
    w.write(held(in_hand((-36, 18, 14), 0.5, hand), ((-10, 0, 0), (0, 5.4, 0.5), third), ((0, 70, -45), (-1.2, -1.2, 0), gui)))


GRIP = ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"]


def backslash():
    """STAND-IN: a sabre whose blade leans like a backslash."""
    rows = ["w....", "wh...", "wkh..", "wkh..", ".wkh.", ".wkh.", ".wkh.", "..wkh", "..wkh", "..wkh", "..wkh", ".wkh.", ".wkh.", ".wkh.", ".wkh.", ".wkh.", ".wkh.", ".wkh.", "gGGGg"]
    _stand_in("backslash", "\n".join(rows), {"w": 0.5, "k": 0.9, "g": 2.4, "G": 2.4, "*": 1.1}, 30, 5, GRIP, 2)


def brute_force():
    """STAND-IN: a club, thick at the top, with brass nails."""
    rows = [".ssss.", "sSSSSs", "sSgSSs", "sSSSSr", "sSSgSr", "sSSSSr", "sgSSSr", ".sSSr.", ".sSSr.", "..Sr..", "..Sr..", "..Sr..", "..Sr.."]
    _stand_in("brute_force", "\n".join(rows), {"g": 4.6, "*": 3.8}, 26, 6, GRIP, 2)


def cron_job():
    """STAND-IN: a scythe, its blade the hand of a clock."""
    rows = ["..wwwwwwwt...", ".wtkkkkkkkkgG", "wtkk.....kkgG", "wt.........km", "w..........mk"]
    _stand_in("cron_job", "\n".join(rows), {"w": 0.5, "t": 0.6, "g": 2.6, "G": 2.6, "*": 1.2}, 32, 13,
              ["km", "mk", "km", "kk"] * 4 + GRIP + ["km", "mk"] * 2 + ["gG", "bb"], -4, 1.1, 0.4)


def ping():
    """STAND-IN: a rapier, a needle of light with a round guard."""
    rows = [".w."] * 2 + [".t."] * 4 + [".A."] * 16 + ["gGg", "GbG", "gGg"]
    _stand_in("ping", "\n".join(rows), {"w": 0.4, "t": 0.5, "A": 0.6, "g": 3.6, "G": 3.6, "b": 3.6}, 32, 3, GRIP[:9] + ["Gg", "bb"], 2)


def force_quit():
    """STAND-IN: a great axe, and the cross of a window to close cut through its blade."""
    rows = [".wtkkk..", "wtkkkkk.", "wtk.k.kk", "wtkk.kkk", "wtk.k.kk", "wtkkkkk.", ".wtkkk.."]
    _stand_in("force_quit", "\n".join(rows), {"w": 0.5, "t": 0.6, "*": 1.4}, 32, 4,
              ["km", "mk", "km", "kk"] * 4 + GRIP + ["gG", "bb"], -2, 1.1, 0.42)


def daisy_chain():
    """STAND-IN: a blade in links, each hanging from the last."""
    rows = [".w.", "wAw", "wAw", ".a.", ".g.", "wAw", "wAw", ".a.", ".g.", "wAw", "wAw", ".a.", ".g.", "wAw", "wAw", ".a.", ".g.", "wAw", "wAw", "gGg"]
    _stand_in("daisy_chain", "\n".join(rows), {"w": 0.5, "A": 1, "a": 1.2, "g": 1.6, "G": 2.6}, 32, 3, GRIP, 1, 1.0)


ALL = {f.__name__: f for f in (blade, reply_all, pointer, tab_shift, shift, legacy_code, git_pull, ban_hammer, zero_latency, singularity, hard_fork, backslash, brute_force, cron_job, ping, force_quit, daisy_chain, cherry_picks, throw_exception)}
if __name__ == "__main__":
    for name in sys.argv[1:] or ALL:
        ALL[name]()
