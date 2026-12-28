"""The 3D models of the melee and thrown weapons, from pixel drawings (docs/m1b/arsenal.md §3a).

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
    w.write(held(((-25, 50, 10), (0, 3.6, 0), 0.44), ((-10, 0, 0), (0, 5.6, 0.5), 0.85), ((0, 70, -45), (-0.6, -0.6, 0), 0.64)))



def disc():
    """The Chakram's drawing: a ring whose edge swells to four teeth, all swept the same way."""
    grid = [["."] * 18 for _ in range(18)]
    for y in range(18):
        for x in range(18):
            dx, dy = x - 8.5, 8.5 - y
            r, turn = math.hypot(dx, dy), math.degrees(math.atan2(dy, dx)) % 90 / 90
            outer = 6.6 + 2.6 * turn ** 1.6
            if 3.6 < r <= outer:
                grid[y][x] = "w" if r > outer - 1.05 else "t" if r > outer - 1.9 else "G" if r < 4 else "g" if r < 4.5 else "H" if r < 5.7 else "m" if r < 6.8 else "q"
    return grid


CHAKRAM = held(((-14, 18, -10), (-0.4, 3.4, 0), 0.5), ((0, 90, 0), (0, 5.4, 0), 0.62), ((0, 0, 0), (0, 0, 0), 0.8889), 0.6, ((0, 0, 0), (0, 0, 0), 0.92))


def chakram():
    """A steel ring with a brass lining and an edge of light. The leather is where the hand goes."""
    w = Weapon("chakram")
    ring = disc()
    for y, row in enumerate(("bggb", "lLLl", "LlLL", "LLlL", "lLLl")):
        ring[12 + y][7:11] = row
    ring[17][7:11] = "...."
    w.draw("\n".join(map("".join, ring)), {"w": 0.6, "t": 0.6, "q": 1.4, "m": 1.4, "h": 2, "H": 2, "b": 2.6, "g": 2.6, "G": 2.6, "l": 2.8, "L": 2.8}, (17, 17, 8), "front")
    w.write(CHAKRAM, [{"predicate": {"killclaude:thrown": 1}, "model": "killclaude:item/chakram_thrown"}], light="front")


def chakram_thrown():
    """What stays in the hand and the slot while the disc flies: a trace of its edge."""
    w = Weapon("chakram_thrown", 32)
    ring = disc()
    rows = ["".join("t" if c == "w" and (x + y) % 4 < 2 else "." for x, c in enumerate(row)) for y, row in enumerate(ring)]
    w.draw("\n".join(rows), {"*": 0.6}, (17, 17, 8), "front")
    w.write(CHAKRAM, light="front")


def force_push():
    """A ram: a broad plate with two arrows up, a spring behind it, a body with a light, and a grip."""
    w = Weapon("force_push")
    w.draw("""
.nNWWWWWWWWNn.
nNNkkkkkkkkNNn
NNkkkkttkkkkNN
NkkkkttttkkkkN
NkkkttqqttkkkN
NkkttqkkqttkkN
NkkqqkttkqqkkN
NkkkkttttkkkkN
NkkkttqqttkkkN
NkkttqkkqttkkN
NNkqqkkkkqqkNN
nNNkkkkkkkkNNn
.nnNNNNNNNNnn.
""", {"k": 1.2, "q": 1.2, "t": 1.8, "n": 2.6, "N": 2.6, "W": 2.6}, (15, 14.5, -2), "front")
    # Rods through the corners, the boss, and the spring between plate and body.
    w.draw("""
bGGb
GkkG
gkkg
bggb
""", {"*": 1}, (10.03, 10.03, -0.9), "front")
    for i, z in enumerate((0.6, 2.4, 4.2)):
        w.draw(".HH.\nHhhH\nHhhh\n.hh." if i % 2 == 0 else ".hh.\nhmmh\nhmmm\n.mm.", {"*": 1}, (10, 10, z), "front")
    w.draw("mhhhhhm\nkmmmmmk", {"*": 1.9}, (8, 8.97, -0.5))
    w.draw("""
bhHHHHHHb.
ghtttttthb
GhqqqqqqhG
gkkkkkkkkg
bkmmmmmkkb
.b.C.bkkb.
.....lLl..
.....LlL..
......lLl.
......LlL.
......lLl.
......bggb
""", {"b": 4.6, "g": 4.6, "G": 4.6, "t": 4.4, "q": 4, "h": 4, "H": 3, "m": 4, "k": 4, "C": 1.4, "l": 2, "L": 2}, (8, 11, 5.4))
    w.write(held(((4, 14, 0), (2.4, 1, -0.6), 0.46), ((90, 0, 0), (0, 1.6, 4), 0.72), ((22, 146, 0), (0.6, 0.4, 0), 0.74)))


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
    w.write(held(((-14, 44, 8), (1.4, -0.6, 0), 0.4), ((-15, 0, 0), (0, 4.5, 0.5), 0.8), ((0, 70, -45), (-2.4, -2.4, 0), 0.54)))


ALL = {f.__name__: f for f in (blade, chakram, chakram_thrown, force_push, reply_all)}
if __name__ == "__main__":
    for name in sys.argv[1:] or ALL:
        ALL[name]()
