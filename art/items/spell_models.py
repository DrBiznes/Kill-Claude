"""Builds the wands' and spellbooks' 3D models, their shared texture, and the scroll icon (docs/MAGIC.md §3).

    python art/items/spell_models.py

Run from the repo root; needs Pillow. Edit here and re-run, never the output. Units are model pixels
(16 to a block). Wands stand upright with the head at the top; books stand with the front cover to the
south (+z).
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

from melee_kit import Weapon

ASSETS = Path("src/main/resources/assets/killclaude")
TILE = 16
# Material -> (tile column, tile row, base, light, dark, glows)
M = {
    "wood": (0, 0, (92, 62, 44), (122, 86, 60), (62, 40, 30), 0), "steel": (1, 0, (70, 78, 96), (112, 124, 146), (44, 48, 62), 0),
    "brass": (2, 0, (214, 160, 64), (252, 216, 128), (142, 94, 34), 0), "bone": (3, 0, (226, 220, 206), (248, 246, 238), (176, 166, 150), 0),
    "shock": (0, 1, (44, 236, 216), (214, 255, 250), (10, 150, 160), 1), "fire": (1, 1, (255, 190, 50), (255, 248, 200), (222, 52, 28), 1),
    "frost": (2, 1, (150, 218, 252), (246, 253, 255), (76, 150, 226), 1), "void": (3, 1, (255, 92, 166), (255, 216, 234), (150, 20, 84), 1),
    "char": (0, 2, (54, 38, 38), (84, 56, 50), (32, 22, 26), 0), "silver": (1, 2, (176, 194, 212), (230, 240, 250), (118, 136, 160), 0),
    "plum": (2, 2, (58, 20, 46), (88, 34, 68), (36, 10, 30), 0), "ink": (3, 2, (18, 8, 18), (44, 14, 38), (6, 2, 8), 0),
    "ivory": (0, 3, (236, 232, 220), (252, 250, 244), (204, 196, 180), 0), "page": (1, 3, (240, 228, 198), (252, 246, 226), (206, 188, 150), 0),
    "light": (2, 3, (125, 255, 234), (255, 255, 255), (24, 190, 176), 1), "grip": (3, 3, (74, 50, 82), (104, 74, 114), (48, 32, 56), 0),
}


def texture():
    rng = random.Random(3)
    img = Image.new("RGBA", (64, 128))
    for name, (tx, ty, base, light, dark, _) in M.items():
        for y in range(TILE):
            for x in range(TILE):
                r = rng.random()
                c = light if r < 0.16 else dark if r > 0.84 else base
                if name == "grip" and (x + y) % 4 == 0 or name == "page" and y % 3 == 0:
                    c = dark
                if name == "wood" and x % 4 == 0:
                    c = dark
                img.putpixel((tx * TILE + x, ty * TILE + y), c + (255,))
    img.save(ASSETS / "textures/item/spell_items.png")


def box(cx, cy, cz, w, h, d, mat, turn=None):
    """A cuboid by its middle; turn = (axis, angle) about that middle, in steps of 22.5 up to 45."""
    tx, ty, glow = M[mat][0] * 4, M[mat][1] * 4, M[mat][5]
    e = {"from": [round(cx - w / 2, 3), round(cy - h / 2, 3), round(cz - d / 2, 3)], "to": [round(cx + w / 2, 3), round(cy + h / 2, 3), round(cz + d / 2, 3)], "faces": {}}
    for face, (a, b) in {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}.items():
        e["faces"][face] = {"uv": [tx, ty / 2, round(tx + min(4, max(0.25, a / 4)), 3), round((ty + min(4, max(0.25, b / 4))) / 2, 3)], "texture": "#all"}
    if turn:
        e["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": [cx, cy, cz]}
    if glow:
        e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return e


def save(name, elements, display):
    model = {"gui_light": "side", "textures": {"all": "killclaude:item/spell_items", "particle": "killclaude:item/spell_items"},
             "elements": elements, "display": display}
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps(model, separators=(",", ":")) + "\n")


def hands(third, first):
    left = {**first, "rotation": [first["rotation"][0], -first["rotation"][1], -first["rotation"][2]]}
    return {"thirdperson_righthand": third, "thirdperson_lefthand": third, "firstperson_righthand": first, "firstperson_lefthand": left,
            "ground": {"translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]}}


WAND = {**hands({"rotation": [-10, 0, 0], "translation": [0, 3.5, 0.5], "scale": [0.8, 0.8, 0.8]},
                {"rotation": [-18, 0, 14], "translation": [1.2, 2.6, 0.5], "scale": [0.62, 0.62, 0.62]}),
        "gui": {"rotation": [12, 20, -42], "translation": [-0.6, -0.6, 0], "scale": [0.72, 0.72, 0.72]}, "fixed": {"rotation": [0, 0, -45], "scale": [0.8, 0.8, 0.8]}}
BOOK = {**hands({"rotation": [70, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
                {"rotation": [8, -28, 6], "translation": [-0.6, 4.6, -1.2], "scale": [0.44, 0.44, 0.44]}),
        "gui": {"rotation": [18, 28, 0], "scale": [0.92, 0.92, 0.92]}, "fixed": {"scale": [0.9, 0.9, 0.9]}}


def shaft(mat, trim, top):
    out = [box(8, (top - 6) / 2, 8, 1.4, top + 6, 1.4, mat), box(8, -0.5, 8, 1.9, 6, 1.9, "grip"), box(8, -4, 8, 2.4, 1, 2.4, trim),
           box(8, 2.9, 8, 2.4, 0.8, 2.4, trim), box(8, -6.2, 8, 1.6, 1.6, 1.6, trim, ("y", 45))]
    return out


def gem(y, size, mat):
    """Two cubes on edge through each other: a cut stone."""
    return [box(8, y, 8, size, size, size, mat, ("z", 45)), box(8, y, 8, size * 0.98, size * 0.98, size * 0.98, mat, ("x", 45)), box(8, y, 8, size * 0.72, size * 1.9, size * 0.72, mat, ("y", 45))]


def wands():
    # Spark: a tuning fork of steel with a stone caught between the prongs, and coils below it.
    e = shaft("steel", "brass", 13)
    e += [box(8, y, 8, 2.6 - i * 0.3, 0.7, 2.6 - i * 0.3, "brass") for i, y in enumerate((8.4, 10, 11.6))]
    e += [box(8, 13.4, 8, 7, 1.2, 1.6, "steel")]
    for s in (-1, 1):
        e += [box(8 + s * 3.1, 17, 8, 1.1, 7, 1.5, "steel"), box(8 + s * 2.7, 20.8, 8, 1.5, 1.1, 1.3, "brass"), box(8 + s * 2.0, 17.6, 8, 0.9, 0.5, 0.5, "shock")]
    save("spark_wand", e + gem(17.6, 2.3, "shock"), WAND)

    # Stack Overflow: plates stacked on a steel rod, each wider than the one below, and the top ones sliding off.
    e = shaft("steel", "brass", 12)
    for i in range(5):
        e += [box(8 + (0, 0, 0.3, 1.0, 2.2)[i], 13 + i * 2.1, 8, 3 + i * 1.1, 1.3, 3 + i * 1.1, "shock" if i % 2 == 0 else "steel", ("z", -22.5) if i == 4 else None)]
        e += [box(8 + (0, 0, 0.3, 1.0, 2.2)[i], 13.9 + i * 2.1, 8, 2 + i * 0.8, 0.5, 2 + i * 0.8, "brass")]
    e += [box(12.4, 23.6, 8, 1.2, 1.2, 1.2, "shock", ("z", 45)), box(13.8, 25.8, 8, 0.8, 0.8, 0.8, "shock", ("z", 45))]
    save("stack_overflow", e, WAND)

    # Ember: charred wood split open at the top round a live coal.
    e = shaft("char", "brass", 13)
    e += [box(8.6, 6.4, 8.55, 0.4, 5, 0.5, "fire"), box(7.4, 9.4, 7.45, 0.4, 4, 0.5, "fire")]
    for axis, s in (("z", 1), ("z", -1), ("x", 1), ("x", -1)):
        dx, dz = (s, 0) if axis == "z" else (0, s)
        e += [box(8 + dx * 2.1, 14.6, 8 + dz * 2.1, 1.3, 4.4, 1.3, "char", (axis, -22.5 * s if axis == "z" else 22.5 * s)),
              box(8 + dx * 2.5, 18.2, 8 + dz * 2.5, 1.0, 3.6, 1.0, "char", (axis, 22.5 * s if axis == "z" else -22.5 * s)),
              box(8 + dx * 1.7, 20.3, 8 + dz * 1.7, 0.6, 1.4, 0.6, "fire")]
    save("ember_wand", e + gem(17, 2.6, "fire"), WAND)

    # Frost: a pale rod that has grown a cluster of ice.
    e = shaft("silver", "steel", 12)
    e += [box(8, 17.2, 8, 2.3, 11, 2.3, "frost", ("y", 45)), box(8, 23.4, 8, 1.2, 2.4, 1.2, "frost", ("y", 45)), box(8, 12.4, 8, 3.4, 1.4, 3.4, "silver")]
    for axis, s, tall in (("z", 1, 6.5), ("z", -1, 5), ("x", 1, 5.6), ("x", -1, 6)):
        dx, dz = (s, 0) if axis == "z" else (0, s)
        e.append(box(8 + dx * 2.2, 13 + tall / 2, 8 + dz * 2.2, 1.3, tall, 1.3, "frost", (axis, -22.5 * s if axis == "z" else 22.5 * s)))
    save("frost_wand", e, WAND)


def heavy_load():
    """A stick far too thin for the boulder that is tied to its top. The stone looks at whoever carries it."""
    w = Weapon("heavy_load")
    stick = ["LL", "lL", "Ll", "LL", "lL", "Ll", "LL", "lL", "LL"]
    w.draw("\n".join(stick), {"*": 1.4}, (8, 12, 7))
    w.draw("L\nl", {"*": 1}, (8, 9, 9))  # where a twig was
    w.draw("\n".join(["gG"] + ["cC", "Cc", "CO"] * 2 + ["gb", "Ll", "bb"]), {"g": 2.4, "G": 2.4, "b": 2.2, "l": 1.4, "L": 1.4, "*": 1.9}, (8, 3, 7))
    turn = ("y", -22.5, (8, 17, 8))
    w.ball((8, 17, 8), ("sSSSsr\nSSsssr\nSssrss\nsssSsr\nsrssrr\nrsserr", "sSSssr\nSsssrs\nSsrsss\nssrrsr\nssssrr\nerrsrr", "SSSsSS\nSssSSs\nSSrsSS\nsSSrsS\nSSssSs\nsSSSsS"), turn)
    w.ball((10.43, 20.6, 6.57), ("Ss\nsr", "Ss\nsr", "SS\nSs"), turn)
    w.ball((5.03, 13.63, 9.57), ("Ss\nsr", "Ss\nsr", "SS\nSs"), turn)
    # The cord: once round, once over the top, and a knot where it meets the stick.
    w.draw("""
..CcCcCc..
..........
C........c
c........C
C........c
c........C
C........c
c........C
..........
..cCcCcC..
""", {"*": 1}, (3.02, 15.4, 3.02), "top", turn)
    w.draw("""
..CcCcCc..
..........
C........c
c........C
C........c
c........C
C........c
c........C
..........
..cCcCcC..
""", {"*": 1}, (13.05, 22.04, 6.8), "front", turn)
    w.draw("cCc\nCOC\n.c.", {"*": 3}, (8, 13.2, 6.5))
    w.draw("tt.tt\nwt.wt", {"*": 0.6}, (10.5, 18.6, 12), "front", turn)
    w.draw("rrr..rrr", {"*": 0.8}, (12, 19.6, 12), "front", turn)
    w.write(WAND, credit="art/items/spell_models.py")


def dark_mode():
    """A black rod that holds a dark ball in a thin silver crescent."""
    w = Weapon("dark_mode")
    rod = ["dD", "fd", "dd", "VM", "fd", "dD", "dd", "vV", "fd"] + ["VM"] + ["Df", "dd", "fD"] * 2 + ["vV", "dd", "VM"]
    w.draw("\n".join(rod), {"v": 2.2, "V": 2.2, "M": 2.2, "*": 1.6}, (8, 12, 7), glows=())
    # The moon: one disc with another cut out of it, up and to the side.
    n, rows = 13, []
    for y in range(n):
        row = ""
        for x in range(n):
            a, b = x - n // 2, y - n // 2
            far, cut = math.hypot(a, b), math.hypot(a + 0.8, b + 1.5)
            row += "." if far > 6.3 or cut < 5.3 else "M" if cut < 6.1 else "V" if far < 6 else "v"
        rows.append(row)
    w.draw("\n".join(rows), {"M": 1, "V": 1.4, "v": 1}, (14.5, 24.6, 8), "front", glows={"M"})
    w.ball((8.4, 18.8, 8), ("dDDd\nDddf\ndddf\ndfff", "DDdd\nDddf\nddff\ndfff", "DDDd\nDDdd\nDddd\ndddf"))
    w.write(WAND, credit="art/items/spell_models.py")


def _rod(w, body, trim, grip="lL"):
    """The shared handle: 19 pixels from y 12 down, a wrapped grip, three bands of `trim`. body, trim, grip: two letters each, dark then light."""
    a, b = body
    rows = [a + b, a + a, b + a, trim, a + a, a + b, b + a, trim] + [grip, grip[::-1], grip[1] * 2] * 2 + [grip, trim, a + a, a + b, trim]
    w.draw("\n".join(rows), {trim[0]: 2.2, trim[1]: 2.2, "*": 1.6}, (8, 12, 7), glows=())


def _head(w, art, thick, top, glows=frozenset("tw"), turn=None, x=8, z=8):
    """A drawing that faces the holder, its middle on the rod."""
    n = max(map(len, art.strip("\n").split("\n")))
    w.draw(art, thick, (x + n / 2, top, z), "front", turn, glows)


def _ring(n, edge, core=None, hole=None):
    """A round ring n pixels across."""
    rows, m = [], (n - 1) / 2
    for y in range(n):
        row = ""
        for x in range(n):
            r = math.hypot(x - m, y - m)
            row += "." if r > m + 0.35 or (hole is not None and r < hole) else edge if r > m - 0.75 or core is None else core
        rows.append(row)
    return "\n".join(rows)


def callback():
    """An ivory rod that holds a ring of light on edge, and a smaller ring of brass inside it turned the other way: what you send comes back."""
    w = Weapon("callback")
    _rod(w, "nN", "gG")
    _head(w, "gGGGg\n.gGg.", {"*": 2.6}, 14)
    _head(w, _ring(11, "w", "t", 3.6), {"w": 0.8, "t": 1.2}, 25)
    w.draw(_ring(5, "G", "g", 1.2), {"*": 0.9}, (8, 22, 5.5), glows=())
    w.draw("w", {"*": 1.4}, (8, 20, 7.5))
    w.write(WAND, credit="art/items/spell_models.py")


def bubble_sort():
    """A bubble pipe of silver with a brass hoop, one bubble still in it and three on their way out, small to big."""
    w = Weapon("bubble_sort")
    _rod(w, "vV", "gG")
    _head(w, "gGGGg\n.gGg.", {"*": 2.4}, 13.5)
    _head(w, _ring(7, "g", "G", 2.4), {"*": 1.1}, 20.5, glows=())
    bubble = lambda n: _ring(n, "A", "M")
    for n, x, y, z in ((4, 8, 19, 8), (2, 10.5, 22.5, 8), (3, 5.5, 25.5, 7), (5, 9, 30, 8.5)):
        _head(w, bubble(n) if n > 2 else "MA\nAA", {"*": max(1, n - 1)}, y, {"M"}, x=x, z=z)
    w.write(WAND, credit="art/items/spell_models.py")


def hop_count():
    """A wooden rod with a brass cup, a marble of green glass sitting in it, and two small ones already hopping off."""
    w = Weapon("hop_count")
    _rod(w, "lL", "gG", "cC")
    _head(w, "G.......G\ng.......g\nbg.....gb\n.bgGGGgb.\n...bgb...", {"*": 3.4}, 17.5, glows=())
    w.ball((8, 19.8, 8), ("YYuY\nyYYu\nyyYY\nyyyY", "YYYY\nyYYY\nyyYY\nyyyY", "YYuu\nYYYu\nyYYY\nyyYY"), glows=frozenset("yYu"))
    w.ball((12.5, 25, 8), ("Yu\nyY", "YY\nyY", "Yu\nYY"), glows=frozenset("yYu"))
    w.ball((5.5, 28.5, 8), ("u", "Y", "Y"), glows=frozenset("yYu"))
    w.write(WAND, credit="art/items/spell_models.py")


def extended_thinking():
    """A short bow of brass across a wooden rod, and an arrow of light drawn on it, longer than the wand is wide."""
    w = Weapon("extended_thinking")
    _rod(w, "lL", "gG", "cC")
    _head(w, """
G...........G
g...........g
bg.........gb
.bgG.....Ggb.
...gGGGGGg...
.....bgb.....
""", {"*": 1.5}, 18, glows=())
    _head(w, "N" * 11, {"*": 0.4}, 17, glows=(), z=8.9)
    _head(w, "..w..\n.wtw.\nwwtww\n..t..\n" + "..t..\n" * 9 + ".ttt.\n.t.t.", {"w": 0.8, "t": 1}, 29, z=8.8)
    w.write(WAND, credit="art/items/spell_models.py")


def spin_lock():
    """A steel rod with vanes wound round its head like a turbine, each turned a little further than the one below, and a stone of light on top."""
    w = Weapon("spin_lock")
    _rod(w, "aA", "vV")
    _head(w, "vVMVv\n.vVv.", {"*": 2.6}, 14, glows=())
    for i, angle in enumerate((-45, -22.5, 0, 22.5, 45)):
        n, y = 11 - 2 * i if i < 4 else 3, 15.5 + i * 2
        vane = "\n".join("".join("A" if (x + y_) % 3 else "a" for x in range(n)) for y_ in range(n))
        cross = "\n".join("".join(c if abs(x - n // 2) < 1 or abs(y_ - n // 2) < 1 else "." for x, c in enumerate(r)) for y_, r in enumerate(vane.split("\n")))
        w.draw(cross, {"*": 0.8}, (8 - n / 2, y, 8 - n / 2), "top", ("y", angle, (8, y, 8)), glows=())
    w.draw("\n".join(["Aa"] * 10), {"*": 1.4}, (8, 24, 7), glows=())
    w.ball((8, 26.5, 8), ("wwt\nwtt\nttq", "wwt\nwtt\nttq", "www\nwwt\nwtt"))
    w.write(WAND, credit="art/items/spell_models.py")


def floating_point():
    """A silver rod whose head has let go of it: a dark stone hangs free over the tip in a tilted ring of light, and crumbs hang round it."""
    w = Weapon("floating_point")
    _rod(w, "vV", "aA")
    _head(w, "V...V\nvVMVv\n.vVv.", {"*": 2.8}, 15, glows=())
    w.ball((8, 21, 8), ("dDDd\nDddf\ndddf\ndfff", "DDdd\nDddf\nddff\ndfff", "DDDd\nDDdd\nDddd\ndddf"))
    w.draw(_ring(13, "M", None, 0), {"*": 0.7}, (1.5, 21, 1.5), "top", ("z", 22.5, (8, 21, 8)), glows={"M"})
    for x, y, z in ((3, 27, 8), (12.5, 28.5, 6.5), (10, 16.5, 11), (5, 17.5, 5)):
        _head(w, "V", {"*": 1}, y, glows=(), x=x, z=z)
    w.write(WAND, credit="art/items/spell_models.py")


def overclock():
    """A burnt rod with a heat sink for a head. The fins can't keep up: there is fire between them and out of the top."""
    w = Weapon("overclock")
    _rod(w, "fd", "aA", "dD")
    fire = set("OGC")
    _head(w, "aAAAa\n.aAa.", {"*": 2.8}, 14, glows=())
    w.draw("\n".join(["OG", "GO", "CO", "OC", "GO", "OG"] * 2), {"*": 2}, (8, 26, 7), glows=fire)
    for i in range(6):
        n = 7 if i % 2 == 0 else 6
        fin = "\n".join("".join("A" if x in (0, n - 1) or y in (0, n - 1) else "a" for x in range(n)) for y in range(n))
        w.draw(fin, {"*": 0.8}, (8 - n / 2, 14 + i * 2, 8 - n / 2), "top", glows=())
    _head(w, "..G..\n.GO..\n.OGO.\nOGCGO\n.OCO.", {"O": 1.4, "*": 1.8}, 31, fire)
    w.write(WAND, credit="art/items/spell_models.py")


def cutting_edge():
    """A Legendary: the hilt of a sword, with a short blade of light where the steel should be. The rest of it comes when called."""
    w = Weapon("cutting_edge")
    _rod(w, "nN", "gG", "cC")
    _head(w, """
G.........G
gG.......Gg
bgGGGtGGGgb
..bggwggb..
....bgb....
""", {"t": 3.4, "w": 3.4, "*": 2.4}, 16)
    blade = ["..w..", ".wtw.", ".wtw."] + ["wtqtw" if i % 4 else "wtttw" for i in range(11)] + [".wtw."]
    _head(w, "\n".join(blade), {"w": 0.6, "t": 1, "q": 1.4}, 31.5, frozenset("twq"))
    w.write(WAND, credit="art/items/spell_models.py")


def book(name, cover, trim, emblem):
    e = [box(8, 8, 9.9, 11, 14, 0.8, cover), box(8, 8, 6.1, 11, 14, 0.8, cover), box(2.7, 8, 8, 0.9, 14, 4.6, cover), box(8.1, 8, 8, 10, 12.8, 3.1, "page")]
    e += [box(2.6, y, 8, 1.3, 0.9, 4.9, trim) for y in (3.5, 8, 12.5)]
    for x in (3.9, 12.7):
        for y in (1.8, 14.2):
            e += [box(x, y, 9.95, 1.9, 1.9, 1.1, trim), box(x, y, 6.05, 1.9, 1.9, 1.1, trim)]
    e += [box(13.4, 8, 8, 0.7, 2.6, 4.4, trim)] + emblem
    save(name, e, BOOK)


def books():
    # A hole with a bright rim, tilted ring round it.
    book("book_of_garbage_collection", "plum", "brass", [
        box(8, 8, 10.4, 5.4, 5.4, 0.6, "void"), box(8, 8, 10.38, 5.4, 5.4, 0.6, "void", ("z", 45)),
        box(8, 8, 10.8, 3.5, 3.5, 0.6, "ink"), box(8, 8, 10.78, 3.5, 3.5, 0.6, "ink", ("z", 45)), box(8, 8, 10.9, 8, 0.7, 0.8, "void", ("z", 22.5))])
    # An open eye with rays.
    book("book_of_full_attention", "ivory", "brass", [
        box(8, 8, 10.4, 7.2, 2.4, 0.6, "brass"), box(8, 8, 10.38, 4.6, 4.2, 0.6, "brass"), box(8, 8, 10.7, 3.4, 3.4, 0.6, "light"), box(8, 8, 10.68, 3.3, 3.3, 0.6, "light", ("z", 45)),
        box(8, 8, 11.0, 1.3, 1.3, 0.6, "ink")] + [box(x, y, 10.4, 0.7, 2.2, 0.5, "light", ("z", a)) for x, y, a in ((8, 12.3, 0), (5, 11.6, 22.5), (11, 11.6, -22.5), (8, 3.7, 0), (5, 4.4, -22.5), (11, 4.4, 22.5))])


SCROLL = ["................", "...kkkkkkkkk....", "..kWwwwwwwwWk...", "..kkWWWWWWWkk...", "...kwwwwwwwk....", "...kw.....wk....",
          "...kw.....wk....", "...kw.....wk....", "...kw.....wk....", "...kw.....wk....", "...kwwwwwwwk....", "..kkWWWWWWWkkk..",
          "..kWwwwwwwwWkck.", "...kkkkkkkkkkCk.", "............ckc.", "................"]
# 5 x 5, set into the sheet, and the two colours it is written in.
GLYPHS = {"interrupt": (("c...c", ".c.c.", "..C..", ".c.c.", "c...c"), (214, 46, 74), (255, 150, 160)),
          "undo": (("..c..", ".cc..", "cCCc.", ".cc.c", "..ccc"), (16, 140, 134), (31, 212, 192)),
          "firewall": (("ccccc", "C.C.C", "ccccc", ".C.C.", "ccccc"), (31, 170, 160), (120, 235, 220)),
          "meteor_shower": (("...c.", "..c.c", "CC.c.", "CCc..", ".C..."), (222, 120, 28), (196, 58, 30))}


def scroll(name, glyph, ink, bright):
    colours = {"k": (72, 50, 36), "w": (244, 232, 200), "W": (208, 186, 142), "c": ink, "C": bright}
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(SCROLL):
        for x, ch in enumerate(row):
            if 5 <= y <= 9 and 5 <= x <= 9:
                ch = glyph[y - 5][x - 5]
                ch = "w" if ch == "." else ch
            if ch != ".":
                img.putpixel((x, y), colours[ch] + (255,))
    img.save(ASSETS / f"textures/item/scroll_of_{name}.png")
    (ASSETS / f"models/item/scroll_of_{name}.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": f"killclaude:item/scroll_of_{name}"}}, indent=2) + "\n")


texture()
wands()
heavy_load()
dark_mode()
for wand in (hop_count, callback, bubble_sort, extended_thinking, spin_lock, floating_point, overclock, cutting_edge):
    wand()
books()
for name, (glyph, ink, bright) in GLYPHS.items():
    scroll(name, glyph, ink, bright)
