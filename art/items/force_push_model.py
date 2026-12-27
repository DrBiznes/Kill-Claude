"""Builds Force Push's 3D model and its texture (docs/m1b/arsenal.md): a hand-held ram, a broad plate on a spring.

Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/items/force_push_model.py

Units are model pixels (16 to a block). The plate points north (-z), away from whoever holds it.
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
TILE = 16
# Material -> (tile column, tile row, base, light, dark).
MATERIALS = {
    "plate": (0, 0, (58, 57, 54), (80, 78, 74), (40, 39, 37)),
    "ivory": (1, 0, (224, 219, 208), (250, 249, 245), (180, 174, 160)),
    "teal": (2, 0, (31, 212, 192), (168, 255, 240), (22, 150, 136)),
    "steel": (3, 0, (156, 152, 144), (206, 202, 192), (110, 107, 100)),
    "grip": (0, 1, (122, 82, 56), (150, 104, 72), (78, 54, 40)),
    "dark": (1, 1, (31, 30, 29), (46, 44, 42), (22, 21, 20)),
}


def texture():
    rng = random.Random(5)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for name, (tx, ty, base, light, dark) in MATERIALS.items():
        for y in range(TILE):
            for x in range(TILE):
                r = rng.random()
                c = light if r < 0.1 else dark if r > 0.9 else base
                if name == "grip" and (x + y) % 4 == 0:
                    c = dark
                img.putpixel((tx * TILE + x, ty * TILE + y), c + (255,))
    img.save(ASSETS / "textures/item/force_push.png")


def box(x0, y0, z0, x1, y1, z1, mat, turn=None):
    """One cuboid; turn = (axis, angle, origin). Angles: multiples of 22.5 up to 45, as the format allows."""
    tx, ty = MATERIALS[mat][0] * 4, MATERIALS[mat][1] * 4
    w, h, d = x1 - x0, y1 - y0, z1 - z0
    faces = {}
    for face, (a, b) in {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}.items():
        faces[face] = {"uv": [tx, ty, round(tx + min(4, a / 4), 3), round(ty + min(4, b / 4), 3)], "texture": "#all"}
    e = {"from": [round(n, 3) for n in (x0, y0, z0)], "to": [round(n, 3) for n in (x1, y1, z1)], "faces": faces}
    if turn:
        e["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(turn[2])}
    if mat == "teal":
        e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return e


def chevron(y, z0, z1):
    """An arrow pointing up on the plate, as two bars that meet."""
    return [box(4.6, y - 0.6, z0, 8.4, y + 0.6, z1, "teal", ("z", 45, (8, y, z0))), box(7.6, y - 0.6, z0, 11.4, y + 0.6, z1, "teal", ("z", -45, (8, y, z0)))]


def ram():
    parts = [
        # The plate, with a rim, and arrows on both sides: you see the back of it, enemies the front.
        box(2, 2.5, -2, 14, 13.5, -0.6, "plate"),
        box(1.4, 1.9, -2.3, 14.6, 3, -0.3, "ivory"), box(1.4, 13, -2.3, 14.6, 14.1, -0.3, "ivory"),
        box(1.4, 3, -2.3, 2.5, 13, -0.3, "ivory"), box(13.5, 3, -2.3, 14.6, 13, -0.3, "ivory"),
        # Boss and spring.
        box(5.6, 5.6, -0.6, 10.4, 10.4, 0.4, "steel"),
        box(7.1, 7.1, 0.4, 8.9, 8.9, 7, "dark"),
        *[box(6.2, 6.2, z, 9.8, 9.8, z + 0.7, "ivory" if i % 2 else "steel", ("z", 45 if i % 2 else 0, (8, 8, z))) for i, z in enumerate((1, 2.3, 3.6, 4.9, 6.2))],
        # Body, its light, and the handle.
        box(6.3, 6.3, 7, 9.7, 9.7, 14, "plate"), box(5.9, 5.9, 7, 10.1, 10.1, 8, "steel"), box(5.9, 5.9, 13, 10.1, 10.1, 14.2, "steel"),
        box(6.1, 7.5, 8.6, 9.9, 8.5, 12.4, "teal"), box(7.5, 9.6, 8.6, 8.5, 9.9, 12.4, "teal"),
        box(7, 0.6, 9.6, 9, 6.6, 12, "grip", ("x", -22.5, (8, 6, 11))), box(6.9, 0, 9.5, 9.1, 0.9, 12.1, "steel", ("x", -22.5, (8, 6, 11))),
    ]
    for y in (6.6, 9.6):
        parts += chevron(y, -2.25, -0.4)
    return parts


DISPLAY = {
    "firstperson_righthand": {"rotation": [4, 7, 0], "translation": [2.4, 0.6, -0.6], "scale": [0.44, 0.44, 0.44]},
    "firstperson_lefthand": {"rotation": [4, -7, 0], "translation": [2.4, 0.6, -0.6], "scale": [0.44, 0.44, 0.44]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2.6, -1.4], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 2.6, -1.4], "scale": [0.8, 0.8, 0.8]},
    "gui": {"rotation": [24, 38, 0], "translation": [1, 0.6, 0], "scale": [0.72, 0.72, 0.72]},
    "ground": {"translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
    "fixed": {"rotation": [0, 90, 0], "scale": [0.8, 0.8, 0.8]},
}

texture()
body = {"gui_light": "side", "textures": {"all": "killclaude:item/force_push", "particle": "killclaude:item/force_push"}, "elements": ram(), "display": DISPLAY}
(ASSETS / "models/item/force_push.json").write_text(json.dumps(body, separators=(",", ":")) + "\n")
