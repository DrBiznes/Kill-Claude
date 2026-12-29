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

    # Prompt: an ivory rod with the cursor of a prompt for a head: an angle bracket of brass and a bar of light after it.
    e = shaft("ivory", "brass", 13)
    e += [box(8, 13.4, 8, 3, 1, 2, "brass")]
    e += [box(5.6, 18.6, 8, 1.2, 3.6, 1.4, "brass", ("z", -45)), box(5.6, 16.2, 8, 1.2, 3.6, 1.4, "brass", ("z", 45))]
    e += [box(9.8, 15.4, 8, 3.6, 1.1, 1.4, "light"), box(9.8, 15.4, 8, 3.0, 0.7, 1.9, "light")]
    save("prompt_wand", e, WAND)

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

    # Floating Point: a silver rod whose head has let go of it. A dark stone hangs over the tip in a tilted ring, and crumbs hang round it.
    e = shaft("silver", "steel", 12)
    e += [box(8, 12.6, 8, 3.2, 1.2, 3.2, "steel"), box(8, 13.6, 8, 2.2, 0.8, 2.2, "void")]
    e += [box(8, 19.4, 8, 8.4, 0.8, 1.4, "void", ("z", 22.5)), box(8, 19.4, 8, 1.4, 0.8, 8.4, "void", ("x", -22.5))]
    e += gem(19.4, 3.0, "ink") + [box(8, 19.4, 8, 1.5, 1.5, 3.4, "void"), box(8, 19.4, 8, 3.4, 1.5, 1.5, "void")]
    e += [box(3.6, 24.2, 8, 1.2, 1.2, 1.2, "steel", ("z", 45)), box(12.2, 25.6, 7, 0.9, 0.9, 0.9, "silver", ("x", 45)), box(9.4, 16, 10.4, 0.8, 0.8, 0.8, "steel", ("y", 45))]
    save("floating_point", e, WAND)

    # Overclock: a burnt rod with a heat sink for a head. The fins can't keep up: there is fire between them and out of the top.
    e = shaft("char", "steel", 12)
    e += [box(8, 12.6, 8, 4.4, 1.2, 4.4, "steel"), box(8, 18.2, 8, 1.8, 10, 1.8, "fire")]
    e += [box(8, 14.4 + i * 1.9, 8, 6.4 - (i % 2) * 0.8, 0.8, 6.4 - (i % 2) * 0.8, "steel") for i in range(5)]
    e += [box(8, 23.6, 8, 3.2, 1, 3.2, "char"), box(8, 25.4, 8, 1.6, 2.6, 1.6, "fire", ("y", 45)), box(6.9, 24.8, 8.8, 0.8, 1.6, 0.8, "fire"), box(9.2, 24.6, 7.1, 0.7, 1.2, 0.7, "fire")]
    save("overclock", e, WAND)

    # Cutting Edge: the hilt of a sword, with a short blade of light where the steel should be. The rest of it comes when called.
    e = shaft("ivory", "brass", 11)
    e += [box(8, 11.8, 8, 9.6, 1.4, 2.2, "brass"), box(3.0, 12.6, 8, 1.4, 2.6, 1.8, "brass"), box(13.0, 12.6, 8, 1.4, 2.6, 1.8, "brass"), box(8, 11.8, 8, 2.4, 2.4, 2.8, "light", ("z", 45))]
    e += [box(8, 19.4, 8, 3.0, 13.6, 0.7, "light"), box(8, 19.4, 8, 1.2, 14.4, 1.3, "light"), box(8, 26.4, 8, 2.1, 2.1, 0.7, "light", ("z", 45))]
    save("cutting_edge", e, WAND)

    # Callback: an ivory rod that holds a ring of light on edge, with a second, smaller one inside it turned the other way.
    e = shaft("ivory", "brass", 12)
    e += [box(8, 12.8, 8, 3, 1.4, 2.4, "brass")]
    e += [box(8, 24.6, 8, 8.6, 1.3, 1.5, "light"), box(8, 14.6, 8, 8.6, 1.3, 1.5, "light"), box(3.4, 19.6, 8, 1.3, 9, 1.5, "light"), box(12.6, 19.6, 8, 1.3, 9, 1.5, "light")]
    e += [box(8, 19.6, 8, 4.6, 4.6, 0.8, "brass", ("z", 45)), box(8, 19.6, 8, 2.6, 2.6, 1.6, "light", ("z", 45))]
    save("callback", e, WAND)

    # Bubble Sort: a pipe with a hoop, and three bubbles on their way out, small to big.
    e = shaft("silver", "brass", 12)
    e += [box(8, 12.8, 8, 3.4, 1.2, 3.4, "brass"), box(8, 15.4, 8, 6.4, 0.9, 1.2, "brass"), box(8, 20.6, 8, 6.4, 0.9, 1.2, "brass"), box(5.2, 18, 8, 0.9, 6, 1.2, "brass"), box(10.8, 18, 8, 0.9, 6, 1.2, "brass")]
    e += gem(18, 2.4, "frost")
    e += [box(12.6, 23.4, 8, 1.6, 1.6, 1.6, "frost", ("z", 45)), box(4.4, 25.6, 8, 2.3, 2.3, 2.3, "frost", ("z", 45)), box(9.6, 27.4, 6.4, 1.1, 1.1, 1.1, "light", ("x", 45))]
    save("bubble_sort", e, WAND)

    # Extended Thinking: a short bow of brass across the rod, and an arrow of light drawn on it, longer than the wand is wide.
    e = shaft("wood", "brass", 13)
    e += [box(8, 14, 8, 2.6, 1.6, 2.6, "brass"), box(8, 14.6, 8, 12.4, 1.1, 1.3, "brass")]
    e += [box(2.4, 16.2, 8, 1.1, 3.6, 1.3, "brass", ("z", -22.5)), box(13.6, 16.2, 8, 1.1, 3.6, 1.3, "brass", ("z", 22.5))]
    e += [box(8, 20.6, 8, 1.0, 12.6, 1.0, "light"), box(8, 27.2, 8, 2.6, 2.6, 1.0, "light", ("z", 45)), box(8, 17.8, 8, 12, 0.4, 0.4, "ivory")]
    save("extended_thinking", e, WAND)

    # Spin Lock: a steel rod with vanes round its head, each turned a little further than the one below, and a pale stone at the top.
    e = shaft("steel", "silver", 12)
    e += [box(8, 12.8, 8, 3, 1.2, 3, "silver")]
    for i, angle in enumerate((-45, -22.5, 0, 22.5, 45)):
        e += [box(8, 14.6 + i * 2, 8, 9 - i * 1.2, 0.8, 1.6, "silver", ("y", angle)), box(8, 14.6 + i * 2, 8, 1.6, 0.8, 9 - i * 1.2, "steel", ("y", angle))]
    save("spin_lock", e + gem(25.6, 2.2, "frost"), WAND)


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
books()
for name, (glyph, ink, bright) in GLYPHS.items():
    scroll(name, glyph, ink, bright)
