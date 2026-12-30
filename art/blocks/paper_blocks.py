"""Draws the blocks of The Fine Print (docs/layers/fine_print/README.md §1): textures, models, blockstates and item models.

Paper, card, book cloth and what a festival dragon is made of. 16 pixels a block and few colours, as the building blocks
(art/blocks/building_blocks.py). Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/blocks/paper_blocks.py
"""
import json
import math
from itertools import product
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
TEXTURES = ASSETS / "textures/block"


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def shade(c, by):
    return tuple(max(0, min(255, round(v * by))) for v in c[:3]) + (c[3],)


def mix(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3)) + (255,)


def noise(x, y, salt=0):
    n = (x % 16 * 374761393 + y % 16 * 668265263 + salt * 2246822519) & 0xFFFFFFFF
    n = ((n ^ n >> 13) * 1274126177 & 0xFFFFFFFF) >> 16
    return n % 1000 / 1000


def grain(x, y, strength=0.02, salt=0):
    n = noise(x, y, salt)
    return 1 + (strength if n < 0.17 else -strength if n < 0.34 else 0)


def draw(name, pixel):
    img = Image.new("RGBA", (16, 16))
    for y, x in product(range(16), range(16)):
        img.putpixel((x, y), pixel(x, y))
    img.save(TEXTURES / f"{name}.png")


def write(path, data):
    path = ASSETS / f"{path}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")) + "\n")


def tex(name):
    return f"killclaude:block/{name}"


def cube(name, **faces):
    """A full block. With no faces named it is the same on all sides."""
    if not faces:
        write(f"models/block/{name}", {"parent": "minecraft:block/cube_all", "textures": {"all": tex(name)}})
    else:
        write(f"models/block/{name}", {"parent": "minecraft:block/cube_bottom_top", "textures": {k: tex(v) for k, v in faces.items()}})
    write(f"blockstates/{name}", {"variants": {"": {"model": tex(name)}}})
    write(f"models/item/{name}", {"parent": tex(name)})


def pillar(name, side, end):
    write(f"models/block/{name}", {"parent": "minecraft:block/cube_column", "textures": {"end": tex(end), "side": tex(side)}})
    write(f"models/block/{name}_horizontal", {"parent": "minecraft:block/cube_column_horizontal", "textures": {"end": tex(end), "side": tex(side)}})
    write(f"blockstates/{name}", {"variants": {
        "axis=y": {"model": tex(name)},
        "axis=z": {"model": tex(f"{name}_horizontal"), "x": 90},
        "axis=x": {"model": tex(f"{name}_horizontal"), "x": 90, "y": 90}}})
    write(f"models/item/{name}", {"parent": tex(name)})


# ---- Paper ------------------------------------------------------------------------------------

CREAM, CREAM_DARK = rgb("F2E8D0"), rgb("E4D6B8")
INK = rgb("5E574E")
KRAFT, KRAFT_DARK, KRAFT_LIGHT = rgb("A9825A"), rgb("8A6642"), rgb("BC9670")
RED, RED_DARK, RED_LIGHT = rgb("B4342B"), rgb("8E241F"), rgb("CF4A3C")
GOLD, GOLD_DARK, GOLD_LIGHT = rgb("E3B13A"), rgb("B98424"), rgb("F5D774")
WHITE = rgb("FFFDF2")
STEEL, STEEL_DARK, STEEL_LIGHT = rgb("8C9096"), rgb("6A6E75"), rgb("A9ADB3")


def page(x, y):
    """Cream paper with a few fibres in it."""
    c = shade(CREAM, grain(x, y, 0.015))
    if noise(x, y, 5) < 0.03:
        c = CREAM_DARK
    return c


WORDS = {3: [(1, 4), (6, 9), (11, 14)], 6: [(1, 6), (8, 10), (12, 14)], 9: [(1, 3), (5, 10), (12, 13)], 12: [(1, 5), (7, 11)]}


def printed(x, y):
    """Four lines of print. Words are strokes: nobody reads it (rule 3 of the world)."""
    for a, b in WORDS.get(y, []):
        if a <= x <= b:
            return mix(INK, CREAM, 0.25 if noise(x, y, 9) < 0.3 else 0)
    return page(x, y)


def card_top(x, y):
    """Brown card: where you fight. Flat and calm, so white warnings stand out."""
    c = shade(KRAFT, grain(x, y, 0.025, 2))
    if noise(x, y, 7) < 0.04:
        c = KRAFT_LIGHT
    return c


def card_side(x, y):
    """Corrugated: a liner top and bottom and the wave between them."""
    if y in (0, 1, 14, 15):
        return shade(KRAFT_LIGHT if y in (0, 15) else KRAFT, grain(x, y, 0.02))
    wave = (x + (y - 2) // 3 * 2) % 4
    return KRAFT_DARK if wave == 0 else shade(KRAFT, 0.9) if wave == 1 else shade(KRAFT, grain(x, y, 0.02))


def card_pale(x, y):
    """Pale card for walls: a sheet with a slightly darker edge, so a wall of them reads as layered sheets."""
    c = shade(mix(CREAM, KRAFT_LIGHT, 0.28), grain(x, y, 0.015, 3))
    if y == 15:
        c = shade(c, 0.9)
    if y == 0:
        c = shade(c, 1.04)
    return c


def cloth(x, y):
    """Red book cloth: a weave."""
    c = RED if (x + y) % 2 == 0 else shade(RED, 0.92)
    if x % 4 == 0 and y % 4 == 2:
        c = RED_LIGHT
    return shade(c, grain(x, y, 0.02, 4))


def crease(lit):
    def pixel(x, y):
        c = card_top(x, y)
        # A dashed fold line across the middle; the model turns it for the other axis.
        if y in (7, 8):
            if lit:
                return WHITE
            return RED if x % 4 != 3 else shade(KRAFT, 0.85)
        if y in (6, 9):
            return mix(c, WHITE, 0.55) if lit else shade(c, 0.88)
        return c
    return pixel


def rice(x, y):
    """Lantern paper with light behind it: brighter in the middle of each sheet."""
    d = math.hypot(x - 7.5, y - 7.5) / 10.6
    c = mix(rgb("FFF1C4"), rgb("F0C878"), d)
    if x in (0, 15) or y in (0, 15):
        c = shade(c, 0.9)
    return shade(c, grain(x, y, 0.012, 6))


def scales(x, y):
    """The dragon's outside: red paper scales with a gold rim, in rows that are shifted by half a scale."""
    row = y // 8
    lx = (x + (4 if row % 2 else 0)) % 8
    ly = y % 8
    d = math.hypot(lx - 3.5, ly + 0.5)
    if 5.0 <= d < 6.2 or (ly == 7 and lx in (3, 4)):
        return GOLD if noise(x, y, 8) > 0.2 else GOLD_LIGHT
    if d >= 6.2:
        return RED_DARK
    return shade(RED if d > 2.5 else RED_LIGHT, grain(x, y, 0.02, 1))


def gold_band(x, y):
    """The dragon's belly bands and trims."""
    c = GOLD_DARK if y in (0, 15) else GOLD_LIGHT if y in (1, 2) else GOLD
    if 5 <= y <= 10 and (x + y // 2) % 4 == 0:
        c = RED
    return shade(c, grain(x, y, 0.02, 2))


CANE, CANE_DARK, CANE_LIGHT = rgb("C6A45E"), rgb("9C7C3E"), rgb("DEC282")


def cane_side(x, y):
    """A hoop of split cane, bound with red thread at each joint."""
    c = CANE_DARK if x in (0, 15) else CANE_LIGHT if x in (4, 5) else CANE
    if y in (7, 8):
        c = RED if x not in (0, 15) else RED_DARK
    elif y in (6, 9):
        c = shade(c, 0.86)
    return shade(c, grain(x, y, 0.02, 3))


def cane_end(x, y):
    d = math.hypot(x - 7.5, y - 7.5)
    return shade(CANE_DARK if d > 7 or 3 < d < 4 else CANE_LIGHT if d < 2 else CANE, grain(x, y, 0.02, 3))


def shade_lamp(x, y):
    """A paper lampshade: pleats, and brightest in the middle."""
    d = abs(y - 7.5) / 8
    c = mix(rgb("FFFBE6"), rgb("F7DFA0"), d)
    if x % 4 == 0:
        c = shade(c, 0.93)
    if y in (0, 15):
        c = KRAFT_DARK
    return c


def lantern_side(x, y):
    """A round red festival lantern, seen from the side."""
    if y in (0, 1, 14, 15):
        return GOLD_DARK if y in (0, 15) else GOLD
    bulge = 1 - abs(y - 7.5) / 7
    c = mix(RED, rgb("F06A3C"), max(0, bulge - 0.3))
    if x % 4 == 1:
        c = shade(c, 0.86)
    return shade(c, grain(x, y, 0.015, 5))


def lantern_end(x, y):
    d = math.hypot(x - 7.5, y - 7.5)
    return GOLD_DARK if d > 7 else GOLD if d > 5 else RED_DARK if d > 2 else rgb("FFE9A8")


def torn(x, y):
    """The top of a card wall: torn off. Clear above the tear."""
    edge = [4, 3, 5, 6, 4, 2, 3, 5, 7, 6, 4, 3, 2, 4, 5, 3][x]
    if y < edge:
        return (0, 0, 0, 0)
    c = card_pale(x, y)
    return WHITE if y == edge else mix(c, WHITE, 0.4) if y == edge + 1 else c


def bellows_side(x, y):
    """Leather pleats between two boards."""
    if y in (0, 1, 14, 15):
        return shade(rgb("7A5230"), grain(x, y, 0.03))
    fold = (y - 2) % 4
    c = rgb("6B3A2A") if fold == 0 else rgb("8C4A34") if fold == 1 else rgb("A65A3E")
    return GOLD if x in (1, 14) and fold == 2 else c


def bellows_top(x, y):
    c = shade(rgb("7A5230"), grain(x, y, 0.03, 2))
    if x in (0, 15) or y in (0, 15):
        return rgb("5C3C22")
    if math.hypot(x - 7.5, y - 7.5) < 2.2:
        return rgb("2E211A")
    return c


def steel(x, y):
    """Flat gray plate with a bolt in each corner: what was bolted on."""
    c = shade(STEEL, grain(x, y, 0.02, 4))
    if x in (0, 15) or y in (0, 15):
        c = STEEL_DARK
    if (x in (2, 3, 12, 13)) and (y in (2, 3, 12, 13)):
        c = STEEL_LIGHT if (x in (2, 12) and y in (2, 12)) else STEEL_DARK
    return c


# ---- The Magic Lantern (README §4b): a house of black card, a screen, and shadows --------------------

INK = rgb("17151C")
BRASS = rgb("C79A3B")
SCREEN = rgb("F4EEDC")


def shadow_block(x, y):
    """A shadow you can stand on: nearly black, a little softer at its edge."""
    edge = min(x, y, 15 - x, 15 - y)
    return shade(mix(INK, rgb("2B2833"), 0.5 if edge == 0 else 0), grain(x, y, 0.04, 7))


def screen_cloth(x, y):
    """The screen: stretched cloth, lit from the far side."""
    c = shade(SCREEN, grain(x, y, 0.012, 8))
    return shade(c, 0.97) if (x + y) % 4 == 0 else c


def screen_mark(x, y):
    """Where a shadow is about to be: gray, as a shadow that has not come yet, in a white outline. White alone is not seen on the lit screen."""
    edge = min(x, y, 15 - x, 15 - y)
    return WHITE if edge <= 1 else mix(SCREEN, INK, 0.62 if (x + y) % 2 == 0 else 0.5)


def card_black(x, y):
    c = shade(rgb("26232B"), grain(x, y, 0.05, 9))
    return shade(c, 0.8) if y % 8 == 7 else c


# What ties a card's shadow to its handle: the edge of the one and the plate of the other. Far apart for colour-blind eyes too, and
# neither is the orange or white of an attack.
CARD_COLOURS = {"blue": rgb("3E9BEF"), "rose": rgb("EE6FA9")}


def handle(bigger, plate=BRASS):
    """A handle on a plate. Its sign is the shadow it makes: a big square, or a small one."""
    def pixel(x, y):
        edge = min(x, y, 15 - x, 15 - y)
        if edge == 0:
            return shade(plate, 0.7)
        lo, hi = (3, 12) if bigger else (6, 9)
        if lo <= x <= hi and lo <= y <= hi:
            return INK
        if bigger and (x in (2, 13) or y in (2, 13)) and 2 <= x <= 13 and 2 <= y <= 13:
            return WHITE
        return shade(plate, grain(x, y, 0.04, 3))
    return pixel


def edged_shadow(name, colour):
    """A shadow with a coloured edge on the sides where it ends. The top is coloured all over: that is where you stand."""
    draw(f"{name}_edge", lambda x, y: shade(colour, grain(x, y, 0.05, 11)))
    e, w = 0.02, 2.5
    sides = {"up": ([0, 16 - w, 0], [16, 16 + e, 16 + e], ("south", "up")), "down": ([0, -e, 0], [16, w, 16 + e], ("south", "down")),
             "east": ([16 - w, 0, 0], [16 + e, 16, 16 + e], ("south", "east")), "west": ([-e, 0, 0], [w, 16, 16 + e], ("south", "west"))}
    parts = [{"apply": {"model": tex("shadow")}}]
    for side, (low, high, faces) in sides.items():
        write(f"models/block/{name}_{side}", {"textures": {"edge": tex(f"{name}_edge"), "particle": tex("shadow")},
                                              "elements": [{"from": low, "to": high, "shade": False, "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#edge"} for f in faces}}]})
        parts.append({"when": {side: "true"}, "apply": {"model": tex(f"{name}_{side}")}})
    write(f"blockstates/{name}", {"multipart": parts})
    write(f"models/item/{name}", {"parent": tex("shadow")})


def lamp_switch(x, y):
    """The switch of a lamp: a brass plate with a small white sun."""
    edge = min(x, y, 15 - x, 15 - y)
    d = math.hypot(x - 7.5, y - 7.5)
    if edge == 0:
        return shade(BRASS, 0.7)
    if d < 2.6:
        return WHITE
    a = math.atan2(y - 7.5, x - 7.5)
    if 4 < d < 6.2 and abs(math.sin(a * 4)) < 0.38:
        return WHITE
    return shade(BRASS, grain(x, y, 0.04, 6))


def handle_back(x, y):
    """Puts every card back: a brass plate with a white arrow that turns round."""
    edge = min(x, y, 15 - x, 15 - y)
    d = math.hypot(x - 7.5, y - 7.5)
    if edge == 0:
        return shade(BRASS, 0.7)
    if 3.6 < d < 5.4 and not (x > 8 and y < 7):
        return WHITE
    if (x, y) in ((9, 2), (10, 2), (10, 3), (11, 3), (10, 4), (9, 4), (11, 2), (11, 4), (12, 3)):
        return WHITE
    return shade(BRASS, grain(x, y, 0.04, 8))


def lamp_glass(x, y):
    """The lantern's lens: rings of glass, white in the middle."""
    d = math.hypot(x - 7.5, y - 7.5)
    if d > 7.6:
        return shade(BRASS, grain(x, y, 0.04, 5))
    return WHITE if d < 3 else mix(WHITE, rgb("FFD873"), min(1, (d - 3) / 4.5) * (0.6 if int(d) % 2 else 1))


def slab(name, whole, top, side):
    """Half a block of something above, to walk from one height to the next."""
    faces = {"bottom": tex(top), "top": tex(top), "side": tex(side)}
    write(f"models/block/{name}", {"parent": "minecraft:block/slab", "textures": faces})
    write(f"models/block/{name}_top", {"parent": "minecraft:block/slab_top", "textures": faces})
    write(f"blockstates/{name}", {"variants": {"type=bottom": {"model": tex(name)}, "type=top": {"model": tex(f"{name}_top")}, "type=double": {"model": tex(whole)}}})
    write(f"models/item/{name}", {"parent": tex(name)})


INK_FRAMES = 16


def ink():
    """Ink on its way: near black, with a few lighter streaks that move down the picture and come round again."""
    img = Image.new("RGBA", (16, 16 * INK_FRAMES))
    dark, blue, light = rgb("20224A"), rgb("2F3470"), rgb("5A66B4")
    for f, y, x in product(range(INK_FRAMES), range(16), range(16)):
        v = (y - f) % 16
        wave = math.sin((v + 2.2 * math.sin(x / 16 * math.tau)) / 16 * math.tau * 2)
        img.putpixel((x, f * 16 + y), light if wave > 0.93 and noise(x, v, 9) < 0.8 else blue if wave > 0.35 else dark)
    img.save(TEXTURES / "ink.png")
    (TEXTURES / "ink.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 4}}, separators=(",", ":")) + "\n")
    cube("ink")


def main():
    draw("paper_page", page)
    cube("paper_page")
    slab("paper_page_slab", "paper_page", "paper_page", "paper_page")
    draw("paper_print", printed)
    cube("paper_print", top="paper_print", bottom="paper_page", side="paper_page")

    draw("card_brown", card_top)
    draw("card_brown_side", card_side)
    cube("card_brown", top="card_brown", bottom="card_brown", side="card_brown_side")
    slab("card_brown_slab", "card_brown", "card_brown", "card_brown_side")
    ink()
    draw("card_pale", card_pale)
    cube("card_pale")
    draw("book_cloth", cloth)
    cube("book_cloth")

    # The crease: a line across brown card, along x or z, dark red or lit white.
    for lit in (False, True):
        name = "paper_crease_lit" if lit else "paper_crease"
        draw(name, crease(lit))
        write(f"models/block/{name}", {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": tex(name), "bottom": tex("card_brown"), "side": tex("card_brown_side")}})
    write("blockstates/paper_crease", {"variants": {
        "axis=x,lit=false": {"model": tex("paper_crease")}, "axis=x,lit=true": {"model": tex("paper_crease_lit")},
        "axis=z,lit=false": {"model": tex("paper_crease"), "y": 90}, "axis=z,lit=true": {"model": tex("paper_crease_lit"), "y": 90}}})
    write("models/item/paper_crease", {"parent": tex("paper_crease")})

    draw("rice_paper", rice)
    cube("rice_paper")
    draw("dragon_scales", scales)
    cube("dragon_scales")
    draw("dragon_band", gold_band)
    cube("dragon_band")
    draw("cane", cane_side)
    draw("cane_end", cane_end)
    pillar("cane", "cane", "cane_end")
    draw("paper_shade", shade_lamp)
    cube("paper_shade")
    draw("paper_lantern", lantern_side)
    draw("paper_lantern_end", lantern_end)
    cube("paper_lantern", top="paper_lantern_end", bottom="paper_lantern_end", side="paper_lantern")
    draw("bellows", bellows_side)
    draw("bellows_top", bellows_top)
    cube("bellows", top="bellows_top", bottom="bellows_top", side="bellows")
    draw("steel_plate", steel)
    cube("steel_plate")
    for name, pixel in (("shadow", shadow_block), ("lantern_screen", screen_cloth), ("lantern_screen_mark", screen_mark), ("card_black", card_black),
                        ("handle_bigger", handle(True)), ("handle_smaller", handle(False)), ("lantern_lens", lamp_glass),
                        ("lamp_switch", lamp_switch), ("handle_back", handle_back)):
        draw(name, pixel)
        cube(name)

    for name, colour in CARD_COLOURS.items():
        edged_shadow(f"shadow_{name}", colour)
        for size, bigger in (("bigger", True), ("smaller", False)):
            draw(f"handle_{size}_{name}", handle(bigger, colour))
            cube(f"handle_{size}_{name}")

    draw("card_torn", torn)
    write("models/block/card_torn", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:cutout", "textures": {"all": tex("card_torn")}})
    write("blockstates/card_torn", {"variants": {"": {"model": tex("card_torn")}}})
    write("models/item/card_torn", {"parent": tex("card_torn")})


if __name__ == "__main__":
    main()
