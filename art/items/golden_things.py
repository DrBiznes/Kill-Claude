"""Builds the five golden things of Finders Keepers: spoon, duck, crown, trophy, teapot (docs/layers/cache/README.md §7c).

    python art/items/golden_things.py

Run from the repo root; needs Pillow. Edit here and re-run, never the output. Units are model pixels (16 to a block), each thing
stands on y 0 round x 8, z 8, and looks north (-z). They share one texture, in which every face has a place of its own.

Each is known by its outline from 15 blocks. The gold is pale and has a white streak across it, and it keeps some light of its own in
the dark, because the Magpie's decoys are brass and dull.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
SIZE = 256
# Material -> (edge that catches the light, light, base, shade, light of its own).
M = {
    "gold": ((255, 250, 200), (255, 230, 92), (255, 202, 40), (226, 146, 22), 9),
    "deep": ((255, 214, 84), (242, 172, 38), (216, 134, 24), (160, 86, 18), 6),
    "hollow": ((196, 112, 24), (168, 92, 20), (146, 76, 18), (112, 54, 16), 3),
    "shine": ((255, 255, 255), (255, 255, 246), (255, 252, 226), (255, 244, 190), 15),
    "ruby": ((255, 190, 170), (255, 92, 84), (220, 38, 52), (150, 18, 42), 12),
    "teal": ((214, 255, 246), (92, 240, 214), (24, 190, 176), (12, 122, 122), 12),
    "beak": ((255, 196, 120), (255, 146, 62), (240, 112, 36), (186, 74, 24), 6),
    "ink": ((88, 66, 62), (58, 42, 44), (40, 28, 34), (26, 18, 24), 0),
}


class Atlas:
    """Gives every face its own patch, row by row."""

    def __init__(self):
        self.img, self.x, self.y, self.row = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0)), 0, 0, 0

    def patch(self, w, h, face, mat):
        if self.x + w > SIZE:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        assert self.y + h <= SIZE, "the texture is full"
        x0, y0 = self.x, self.y
        self.x, self.row = x0 + w, max(self.row, h)
        edge, light, base, shade, _ = M[mat]
        for y in range(h):
            for x in range(w):
                c = light if face == "up" else shade if face == "down" else base
                if face not in ("up", "down"):
                    if y >= h * 0.72 and h > 2: c = shade
                    elif y < h * 0.3: c = light
                if min(w, h) > 2:
                    # A streak across the larger faces, as polished metal has.
                    d = (x + y) - (w + h) * 0.36
                    if mat == "gold" and face != "down" and min(w, h) > 4 and 0 <= d < 1.5: c = (255, 255, 238)
                    if face != "down" and (y == 0 or x == 0): c = edge
                    elif face != "up" and (y == h - 1 or x == w - 1): c = shade
                self.img.putpixel((x0 + x, y0 + y), c + (255,))
        return x0, y0


atlas = Atlas()


def box(x0, y0, z0, x1, y1, z1, mat="gold", turn=None):
    """One cuboid; turn = (axis, angle, origin), in steps of 22.5 up to 45."""
    w, h, d = x1 - x0, y1 - y0, z1 - z0
    assert min(w, h, d) > 0, (x0, y0, z0, x1, y1, z1)
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": {}}
    for face, (a, b) in {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}.items():
        a, b = max(1, round(a)), max(1, round(b))
        u, v = atlas.patch(a, b, face, mat)
        k = 16 / SIZE
        e["faces"][face] = {"uv": [u * k, v * k, (u + a) * k, (v + b) * k], "texture": "#all"}
    if turn:
        e["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(turn[2])}
    if M[mat][4]:
        e["neoforge_data"] = {"block_light": M[mat][4], "sky_light": M[mat][4]}
    return e


def sides(x0, y0, z0, x1, y1, z1, mat="gold"):
    """The same box on the left and on the right."""
    return [box(x0, y0, z0, x1, y1, z1, mat), box(16 - x1, y0, z0, 16 - x0, y1, z1, mat)]


def spoon():
    return [
        # A long thin handle, bent like a spoon's, or it is taken for a mirror.
        box(6, 0, 8.5, 10, 1.5, 10), box(6.5, 1.5, 8.2, 9.5, 4, 9.7), box(7, 4, 7.7, 9, 8, 9.2), box(7.2, 8, 7, 8.8, 11.5, 8.5), box(6.5, 11, 6.5, 9.5, 12.5, 8.5, "deep"),
        # The bowl, an egg with a low rim, and its belly at the back.
        box(5, 12.5, 6, 11, 13.8, 8.5), box(5.5, 20.7, 5.5, 10.5, 22, 7.5),
        *sides(4, 13.5, 6, 5.2, 20.7, 8.2), *sides(3.2, 14.3, 6.2, 4, 18.8, 7.8),
        box(5.2, 13.8, 7, 10.8, 20.7, 8.3, "deep"), box(5.2, 13.5, 8.3, 10.8, 20, 9.6), box(6.2, 14.5, 9.6, 9.8, 18.5, 10.6),
        box(8.6, 16.5, 6.8, 9.9, 19.6, 7, "shine"),
    ]


def duck():
    return [
        # A bath duck: it floats, so the belly is wide and flat.
        box(3, 1, 3, 13, 7, 14), box(4, 0, 4, 12, 1, 13, "deep"), box(4, 2, 1.5, 12, 8, 3),
        *sides(1.5, 3, 5.5, 3, 6.5, 12.5), *sides(1, 4, 9, 1.5, 6, 13.5, "deep"),
        box(4.5, 7, 11, 11.5, 9, 15.5), box(5.5, 9, 14, 10.5, 10.5, 16.5),
        # Head, a size too big.
        box(4, 8, 0, 12, 15, 8), box(5, 15, 1, 11, 16, 7), box(4.5, 7, 2, 11.5, 8, 8, "deep"),
        box(5, 9, -3.5, 11, 10.5, 0, "beak"), box(5.5, 10.5, -2, 10.5, 11.3, 0, "beak"),
        *sides(3.8, 11, 1.2, 4, 13.5, 3.7, "ink"), *sides(4.6, 11, -.2, 6.4, 13.5, 0, "ink"), *sides(3.7, 12.5, 1.2, 3.8, 13.5, 2.2, "shine"),
        *sides(4.6, 12.5, -.3, 5.6, 13.5, -.2, "shine"),
    ]


def crown():
    parts = [
        # The band, open in the middle.
        box(2, 0, 1, 14, 6, 3), box(2, 0, 13, 14, 6, 15), *sides(1, 0, 2, 3, 6, 14),
        box(1.6, 0, .5, 14.4, 1.5, 15.5, "deep"), box(3, 1.5, 3, 13, 2.5, 13, "ruby"),
    ]
    # Eight points: high ones in the middle of each side, lower ones at the corners, a ball on each.
    for x, z in ((8, 2), (8, 14), (2, 8), (14, 8)):
        lx, lz = (2.5, 1) if x == 8 else (1, 2.5)
        parts += [box(x - lx, 6, z - lz, x + lx, 8.5, z + lz), box(x - min(lx, 1.5), 8.5, z - min(lz, 1.5), x + min(lx, 1.5), 11, z + min(lz, 1.5)),
                  box(x - 1.5, 11, z - 1.5, x + 1.5, 14, z + 1.5, "shine")]
    for x in (2.2, 13.8):
        for z in (2.2, 13.8):
            parts += [box(x - 1.2, 6, z - 1.2, x + 1.2, 9, z + 1.2), box(x - 1, 9, z - 1, x + 1, 11, z + 1, "deep")]
    parts += [box(6.5, 2.5, .3, 9.5, 5.5, 1, "ruby"), box(6.5, 2.5, 15, 9.5, 5.5, 15.7, "ruby")]
    parts += sides(.3, 2.5, 6.5, 1, 5.5, 9.5, "teal")
    return parts


def trophy():
    return [
        box(3.5, 0, 3.5, 12.5, 3, 12.5, "ink"), box(5.5, .8, 3.3, 10.5, 2.2, 3.5, "shine"),
        box(5, 3, 5, 11, 4.5, 11), box(7, 4.5, 7, 9, 7, 9, "deep"), box(6, 7, 6, 10, 8, 10),
        # The cup, wider to the top, open.
        box(5, 8, 5, 11, 10, 11), box(4, 10, 4, 12, 13, 12), box(3.5, 13, 3.5, 12.5, 17, 5), box(3.5, 13, 11, 12.5, 17, 12.5),
        *sides(3.5, 13, 5, 5, 17, 11), box(5, 13, 5, 11, 13.5, 11, "hollow"),
        box(3, 17, 3, 13, 18, 4.5, "deep"), box(3, 17, 11.5, 13, 18, 13, "deep"), *sides(3, 17, 4.5, 4.5, 18, 11.5, "deep"),
        # Ears that stand far out, so it is a trophy from anywhere in front.
        *sides(-1, 15, 7, 3.5, 16.5, 9), *sides(-1.5, 11, 7, 0, 15, 9), *sides(-.5, 9.5, 7, 4, 11, 9),
        # A figure one.
        box(7.2, 10.8, 3.1, 8.8, 16.4, 3.5, "shine"), box(6.2, 10.8, 3.1, 9.8, 11.8, 3.5, "shine"), box(8.8, 14.6, 3.1, 9.8, 15.6, 3.5, "shine"),
    ]


def teapot():
    return [
        # Round belly on a foot; the spout points west, the handle is east.
        box(4.5, 0, 4.5, 11.5, 1, 11.5, "deep"), box(3.5, 1, 3.5, 12.5, 3, 12.5), box(2.5, 3, 2.5, 13.5, 8, 13.5), box(3.5, 8, 3.5, 12.5, 10, 12.5),
        box(4.5, 10, 4.5, 11.5, 11, 11.5, "deep"), box(5.5, 11, 5.5, 10.5, 12, 10.5), box(7, 12, 7, 9, 14, 9, "shine"),
        box(3.5, 5, 2.2, 12.5, 6, 2.5, "teal"), box(3.5, 5, 13.5, 12.5, 6, 13.8, "teal"),
        box(-.5, 3.5, 6.5, 2.5, 6.5, 9.5), box(-2.5, 5.5, 6.7, .3, 9, 9.3), box(-4, 8.5, 6.9, -1.4, 11.5, 9.1), box(-5, 11.2, 6.5, -1.6, 12.2, 9.5, "deep"),
        box(13.5, 8, 7, 17, 9.7, 9), box(16.5, 4, 7, 18.2, 8.4, 9), box(13.5, 2.7, 7, 17, 4.4, 9),
    ]


HELD = {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]}
FIRST = {"rotation": [0, -30, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]}


def save(name, elements, yaw=205, size=0.7, lying=0.8):
    model = {"gui_light": "front", "textures": {"all": "killclaude:item/golden_things", "particle": "killclaude:item/golden_things"}, "elements": elements,
             "display": {"thirdperson_righthand": HELD, "thirdperson_lefthand": HELD, "firstperson_righthand": FIRST, "firstperson_lefthand": FIRST,
                         # 0.6 to 0.9 of a block high: smaller, nobody tells them apart from 15 blocks. The feet are nearly on the floor.
                         "ground": {"translation": [0, round(8 * lying - 1.5, 2), 0], "scale": [lying, lying, lying]},
                         "gui": {"rotation": [22, yaw, 0], "scale": [size, size, size]}, "fixed": {"rotation": [0, 180, 0], "scale": [0.8, 0.8, 0.8]}}}
    (ASSETS / f"models/item/golden_{name}.json").write_text(json.dumps(model, separators=(",", ":")) + "\n")


save("spoon", spoon(), 200, 0.66, 0.68)
save("duck", duck(), 215)
save("crown", crown(), 205)
save("trophy", trophy(), 200, 0.72)
save("teapot", teapot(), 200, 0.66)
atlas.img.save(ASSETS / "textures/item/golden_things.png")
