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
    """A great glaive with the reply-all icon for a blade: two arrowheads a hand apart, and their tail run back to the pole."""
    w = Weapon("reply_all")
    head = []
    for r in range(-10, 11):
        a = abs(r)
        front = "wNWNn" if a < 9 else "wNNn." if a == 9 else "wNn.."
        back = "tgGgb" if a < 9 else "tggb." if a == 9 else "tgb.."
        head.append("." * a + front + "..." + back)
    # The tail leaves the gold arrow in the middle and runs back to the pole.
    for r, tail in ((9, "bbbbb"), (10, "GGGGGG"), (11, "ggggg")):
        head[r] = head[r].ljust(13 if r == 10 else 14, ".")[:13 if r == 10 else 14] + tail
    w.draw("\n".join(head), {"w": 0.6, "t": 0.8, "N": 1.6, "W": 1.6, "n": 1.6, "*": 2.2}, (8, 32, -11))
    # The pole, brass at its top, foot and around the leather.
    pole = ["gG", "bg"] + ["km", "mk", "km", "kk"] * 5 + ["km", "mh", "gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"] + ["km", "mk", "km", "kk"] * 2 + ["gG", "bb"]
    w.draw("\n".join(pole), {"g": 2.6, "G": 2.6, "b": 2.6, "*": 2}, (8, 31.03, 7.03))
    # The seal that holds tail and pole together.
    w.draw(".CC.\nCOCc\nCCcc\n.cc.", {"*": 3.6}, (8, 23.5, 6))
    w.write(held(in_hand((-36, 20, 20), 0.45, 0), ((-15, 0, 0), (0, 5.6, 0.5), 1.2), ((0, 70, -45), (-0.6, -0.6, 0), 0.34)))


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
    """An odachi with nothing on it that isn't needed: a very long narrow blade that curves back, a line of light, a round guard, a cord of clay for two hands."""
    w = Weapon("zero_latency")
    rows = []
    for i in range(32):
        back = round(6 * ((31 - i) / 31) ** 1.6)
        rows.append("." * back + ("w" if i == 0 else "wh" if i == 1 else "wkH" if i < 5 else "wkh"))
    rows += ["gGg", "gGb"]
    w.draw("\n".join(rows), {"w": 0.5, "g": 1.7, "G": 1.7, "b": 1.7, "k": 0.8, "*": 1}, (8, 32, 6.6))
    w.draw("..gg..\n.gkkg.\ngkbbkG\ngkbbkG\n.gkkG.\n..GG..", {"b": 1.1, "k": 0.8, "*": 1.2}, (5, -1.8, 5), plane="top")
    w.draw("\n".join(["CC", "WC", "CW"] * 4), {"W": 2.1, "*": 1.8}, (8, -2, 7))
    w.draw("gG\nbb", {"*": 2.2}, (8, -14, 7))
    w.write(held(in_hand((-38, 16, 12), 0.5, -6), ((-10, 0, 0), (0, 7.7, 0.5), 1.25), ((0, 70, -45), (-0.6, -0.6, 0), 0.34)))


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


def _grid(w, h):
    return [["."] * w for _ in range(h)]


def _text(g):
    return "\n".join("".join(r) for r in g)


def singularity():
    """A sword as long as two people. Night-dark and broad, both edges light; near the guard a round hole that the edges bend into, as if the light fell in."""
    w = Weapon("singularity")
    g = _grid(13, 34)
    hole = 25.5
    for i in range(34):
        pull = round(2.3 * math.exp(-((i + 0.5 - hole) / 2.6) ** 2))  # the blade draws in beside the hole
        half = min(6, i // 2 + (1 if i > 1 else 0)) - (pull if i > 12 else 0)
        for c in range(6 - half, 7 + half):
            edge = min(c - (6 - half), 6 + half - c)
            r = math.hypot(c - 6, i + 0.5 - hole)
            swirl = (math.atan2(i + 0.5 - hole, c - 6) + r * 0.55) % math.pi
            g[i][c] = ("w" if edge == 0 else "t" if edge == 1 and (i < 6 or i % 4 != 3) else "." if r < 1.6 else "w" if r < 2.6 else "t" if r < 3.5
                       else "t" if r < 5.2 and swirl < 0.5 else "q" if r < 9.5 and swirl < 0.62 else "D" if c == 6 and r > 8 else "f" if (i + c) % 7 == 0 else "d")
    w.draw(_text(g), {"w": 0.6, "t": 0.9, "q": 1.7, "D": 2.6, "*": 2}, (8, 32, 1.5))
    # The guard: two dark horns that rise beside the blade, tipped with light, and a clay eye in brass.
    w.draw("""
t.................t
dt...............td
dDd.............dDd
.dDDddddgGgddddDDd.
..ddDDDdGCGdDDDdd..
.....ddddgdddd.....
""", {"t": 1.2, "C": 4.2, "g": 3.8, "G": 3.8, "*": 3.2}, (8, 1.03, -1.5))
    w.draw("\n".join(["Ll", "lL", "LL"] * 3), {"*": 2}, (8, -5, 7))
    w.draw(".dd.\ndDDd\ndtCd\n.dd.", {"t": 3.4, "C": 3.4, "*": 3}, (8, -12, 6))
    w.write(held(in_hand((-34, 22, 16), 0.45, -9), ((-10, 0, 0), (0, 9, 0.5), 1.45), ((0, 70, -45), (-0.6, -0.6, 0), 0.34)))


NODE = ".gGg.\ngbkbg\nGkCkG\ngbkbg\n.gGg."
POINT = ["..w..", "..w..", ".wtw.", ".wtw.", "wtqtw", "wtqtw", "wtqtw", ".wtw.", ".wtw."]


def hard_fork():
    """A great trident whose head is a branch that forks and forks again: one shaft, two arms, four points of light, a round node at each joint."""
    w = Weapon("hard_fork")
    g = _grid(23, 29)

    def arm(c0, r0, c1, r1):
        for r in range(r0, r1 + 1):
            c = round(c0 + (c1 - c0) * (r - r0) / max(1, r1 - r0))
            for d, k in ((-1, "k"), (0, "m"), (1, "k")):
                if g[r][c + d] == ".":
                    g[r][c + d] = k
            g[r][c] = "h" if r % 4 == 1 else "m"

    for c, n in ((2, 5), (8, 5), (14, 17), (20, 17)):
        arm(c, 9, c, 11)
        arm(c, 11, n, 15)
        for r, row in enumerate(POINT):
            for d, k in enumerate(row):
                if k != ".":
                    g[r][c - 2 + d] = k
    for n in (5, 17):
        arm(n, 15, n, 19)
        arm(n, 19, 11, 25)
    arm(11, 25, 11, 28)
    w.draw(_text(g), {"w": 0.6, "t": 0.9, "q": 1.6, "*": 2}, (8, 32, -3.5))
    for y, z in ((18.53, -1), (18.53, 11), (8.53, 5)):
        w.draw(NODE, {"C": 3.2, "k": 2.4, "b": 2.4, "*": 2.8}, (8, y, z + 0.03))
    pole = ["km", "mh"] + ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"] + ["km", "gG", "Gg", "bb"]
    w.draw("\n".join(pole), {"g": 2.6, "G": 2.6, "b": 2.6, "l": 2.1, "L": 2.1, "*": 1.8}, (8, 3.03, 7.03))
    w.write(held(in_hand((-36, 18, 16), 0.5, -4), ((-12, 0, 0), (0, 7, 0.5), 1.25), ((0, 70, -45), (-0.8, -0.8, 0), 0.36)))


def _pose(w, hand, third=0.9, gui=0.5):
    """The poses of the weapons that reuse an older one's swings."""
    w.write(held(in_hand((-36, 18, 14), 0.5, hand), ((-10, 0, 0), (0, 5.4, 0.5), third), ((0, 70, -45), (-1.2, -1.2, 0), gui)))


GRIP = ["gG", "bb"] + ["Ll", "lL", "LL"] * 3 + ["Gg", "bb"]


def backslash():
    """A sabre whose blade leans like the character it is named for, cut off square at the tip, with a knuckle guard of brass."""
    w = Weapon("backslash")
    rows = []
    for i in range(21):
        lean = round(6 * i / 20)
        rows.append("." * lean + ("wkHh" if i < 2 else "wkkh" if i % 5 else "wkmh"))
    w.draw("\n".join(rows), {"w": 0.5, "k": 0.9, "*": 1.2}, (8, 32, 0.5))
    # The guard, and the bow that runs from it down to the pommel, in front of the fingers.
    w.draw("""
.gGGGGGg
gG......
g.......
g.......
g.......
g.......
g.......
g.......
g.......
gb......
.bg.....
..bgGg..
""", {"*": 1.6}, (8, 11, 3))
    w.draw("\n".join(["Ll", "lL", "LL"] * 3), {"*": 2}, (8, 9, 7))
    w.draw("gG\nbb", {"*": 2.4}, (8, 11.03, 7.03))
    _pose(w, 2)


def brute_force():
    """A club, crude on purpose: a lump of wood with a keyboard's worth of keys hammered into its head as nails."""
    w = Weapon("brute_force")
    w.draw("""
..lLLl..
.lLLLLl.
lLLlLLLl
lLLLLLLl
LLLLLlLl
lLlLLLLl
lLLLLLLl
lLLLlLLl
.lLLLLLl
.lLLLLl.
.lLLlLl.
..lLLl..
..lLLl..
...Ll...
...Ll...
...lL...
...Ll...
""", {"*": 5}, (8, 28, 4))
    # The keys: each a cream cap with a dark side, driven in at its own height, on both flanks and on the front.
    for x in (5.2, 10.8):
        w.draw("NW..\nnN..\n....\n..WN\n..Nn\n....\nWN..\nNn..\n....\n..NW\n..nN", {"*": 1.2}, (x, 26.5, 5.5))
        w.draw("....\n..kk\n....\n....\nkk..\n....\n....\n..kk\n....", {"*": 0.9}, (x, 26.5 - 2, 5.5))
    w.draw(".NW.\n.nN.\n....\nWN..\nNn..\n....\n..NW\n..nN", {"*": 1.2}, (10.5, 25.5, 3.7), plane="front")
    w.draw("\n".join(["cC", "lL", "Cc", "Ll"] * 2 + ["cC"]), {"c": 2.4, "C": 2.4, "*": 2}, (8, 11, 7))
    w.draw(".ll.\nlLLl\n.ll.", {"*": 3}, (8, 2.5, 6))
    _pose(w, 2)


def cron_job():
    """A scythe that tells the time: a small clock face where blade meets shaft, and the blade is its long hand, a quarter to."""
    w = Weapon("cron_job")
    g = _grid(22, 12)
    for x in range(22):
        drop = round(8 * ((21 - x) / 21) ** 2.2)
        tall = 1 if x < 2 else 2 if x < 6 else 3 if x < 14 else 4
        for j in range(tall):
            g[drop + j][x] = "w" if j == tall - 1 else "t" if j == tall - 2 and tall > 2 else "k" if j == 0 else "m"
    w.draw(_text(g), {"w": 0.5, "t": 0.7, "*": 1.4}, (8, 31, -16))
    # The counterweight of the hand behind the face, the face itself, and its short hand.
    w.draw("kk.\nkmk\nkk.", {"*": 1.4}, (8, 31, 11))
    w.draw("""
..gGg..
.gWWNg.
gWWWNNg
GWWkNNb
gNNNNNb
.gNNnb.
..gbb..
""", {"g": 3, "G": 3, "b": 3, "k": 3.6, "*": 2.4}, (8, 32, 4.53))
    w.draw("C\nC", {"*": 3.4}, (8, 30.5, 7.5))
    pole = ["km", "mk", "km", "kk"] * 5 + ["km", "mh"] + GRIP + ["km", "mk", "gG", "bb"]
    w.draw("\n".join(pole), {"g": 2.4, "G": 2.4, "b": 2.4, "*": 1.7}, (8, 25.03, 7.03))
    _pose(w, -4, 1.1, 0.4)


def ping():
    """A rapier that is a needle of light. Its guard is a signal going out: three rings, the widest nearest the hand."""
    w = Weapon("ping")
    w.draw("\n".join(["w"] * 22 + ["t"] * 3 + ["A", "a"]), {"w": 0.4, "t": 0.6, "*": 1}, (8, 32, 7.5))
    ring = lambda n: "\n".join("".join("t" if abs(math.hypot(x - (n - 1) / 2, y - (n - 1) / 2) - (n - 1) / 2) < 0.6 else "." for x in range(n)) for y in range(n))
    for n, y in ((3, 9.6), (5, 7.8), (7, 6)):
        w.draw(ring(n), {"*": 0.7}, (8 - n / 2, y, 8 - n / 2), plane="top")
    w.draw("gG\nbb", {"*": 2.4}, (8, 6.03, 7))
    w.draw("\n".join(["Ll", "lL", "LL"] * 2 + ["Ll"]), {"*": 1.8}, (8, 5, 7))
    w.draw(".g.\ngGg\n.b.", {"*": 3}, (8, -1.5, 6.5))
    _pose(w, 2)


def force_quit():
    """A great axe whose blade is the corner of a window, title bar and all. The cross of its close button is cut clean through, and glows."""
    w = Weapon("force_quit")
    w.draw("""
wwwwwwwwwwwwwww
wHHHHHHHHHHHHHH
wHw.wHHHhhhhhhh
wHHwHHhhhhhhhhk
wHw.wHkkkkkkkk.
wHHHHHkkkkkkk..
wkkkkkkmmmkk...
wkmmmmmmmkk....
wkmmmmmmkk.....
wkmmmmmkk......
wkmmmmkk.......
wkmmmkk........
.wkkkk.........
..wkk..........
""", {"w": 0.5, "H": 1.6, "*": 1.4}, (8, 32, -8))
    w.draw("\n".join(["gGGg", "bggb"] + ["...."] * 4 + ["gGGg", "bggb"]), {"*": 3}, (8, 30.03, 6))
    pole = ["km", "mk", "km", "kk"] * 5 + ["km", "mh", "km"] + GRIP + ["gG", "bb"]
    w.draw("\n".join(pole), {"g": 2.4, "G": 2.4, "b": 2.4, "*": 1.7}, (8, 30.5, 7.03))
    _pose(w, -2, 1.1, 0.42)


def daisy_chain():
    """A blade in five links on a chain, each a small white daisy with a brass middle, the last one a point. It hangs a little crooked, as if it could go slack."""
    w = Weapon("daisy_chain")
    daisy = ".NW..\nwWNW.\nwNGNn\nwWNW.\n.Nn.."
    point = "..w..\n..w..\n.wW..\n.wN..\nwWNW.\nwNGNn\nwWNW.\n.Nn.."
    y = 32
    for i, sway in enumerate((0, -1, 0, 1, 0)):
        art = point if i == 0 else daisy
        w.draw(art, {"w": 0.5, "G": 2.2, "*": 1.1}, (8 + (0.03 if i % 2 else 0), y, 5.5 + sway))
        y -= art.count("\n") + 1
        w.draw("a\nH", {"*": 0.8}, (8, y, 7.5 + sway * 0.5))
        y -= 1 if i < 4 else 2
    w.draw("gGGGGg\n.bggb.", {"*": 2.6}, (8, y + 0.03, 5))
    w.draw("\n".join(["Ll", "lL", "LL"] * 3), {"*": 2}, (8, y - 2, 7))
    w.draw("gG\nbb", {"*": 2.4}, (8, y - 11, 7))
    _pose(w, y - 9, 0.95, 0.4)


ALL = {f.__name__: f for f in (blade, reply_all, pointer, tab_shift, shift, legacy_code, git_pull, ban_hammer, zero_latency, singularity, hard_fork, backslash, brute_force, cron_job, ping, force_quit, daisy_chain, cherry_picks, throw_exception)}
if __name__ == "__main__":
    for name in sys.argv[1:] or ALL:
        ALL[name]()
