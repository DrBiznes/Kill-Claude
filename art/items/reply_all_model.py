"""Builds Reply All's 3D model and its texture (docs/m1b/arsenal.md): a pole with the two arrowheads of a reply-all button for a blade.

A stand-in until the Blockbench thread makes the real one. Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/items/reply_all_model.py

Units are model pixels (16 to a block). The arrows point north (-z), away from whoever holds it.
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
TILE = 16
# Material -> (tile column, tile row, base, light, dark).
MATERIALS = {
    "ivory": (1, 0, (224, 219, 208), (250, 249, 245), (180, 174, 160)),
    "teal": (2, 0, (31, 212, 192), (168, 255, 240), (22, 150, 136)),
    "gold": (3, 0, (222, 170, 52), (255, 216, 112), (160, 112, 30)),
    "grip": (0, 1, (122, 82, 56), (150, 104, 72), (78, 54, 40)),
    "dark": (1, 1, (31, 30, 29), (46, 44, 42), (22, 21, 20)),
}


def texture():
    rng = random.Random(8)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for name, (tx, ty, base, light, dark) in MATERIALS.items():
        for y in range(TILE):
            for x in range(TILE):
                r = rng.random()
                c = light if r < 0.1 else dark if r > 0.9 else base
                if name == "grip" and (x + y) % 4 == 0:
                    c = dark
                img.putpixel((tx * TILE + x, ty * TILE + y), c + (255,))
    img.save(ASSETS / "textures/item/reply_all.png")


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


def arrowhead(z, mat, edge):
    """A big "<" with its tip at -z, as two bars that meet, with a bright edge in front."""
    y = 19
    parts = []
    for turn, lo, hi in ((45, y - 0.9, y + 8.5), (-45, y - 8.5, y + 0.9)):
        parts.append(box(7.2, lo, z, 8.8, hi, z + 2.2, mat, ("x", turn, (8, y, z))))
        parts.append(box(7.5, lo, z - 0.7, 8.5, hi, z, edge, ("x", turn, (8, y, z))))
    return parts


def glaive():
    return [
        # The pole, its bands and its foot.
        box(7.2, -7, 7.2, 8.8, 19, 8.8, "dark"), box(6.9, 0, 6.9, 9.1, 7, 9.1, "grip"),
        box(6.7, 7, 6.7, 9.3, 8, 9.3, "gold"), box(6.7, -1, 6.7, 9.3, 0, 9.3, "gold"), box(6.7, -8.2, 6.7, 9.3, -6.6, 9.3, "gold"),
        # The arrows, and the shaft that ties them to the pole.
        *arrowhead(-3.5, "ivory", "teal"), *arrowhead(1.5, "gold", "teal"),
        box(7.3, 18, -1.5, 8.7, 20, 8.6, "gold"), box(6.8, 17, 6.8, 9.2, 21, 9.2, "gold"),
    ]


DISPLAY = {
    "firstperson_righthand": {"rotation": [-8, 14, 8], "translation": [2.6, 0.4, -1], "scale": [0.5, 0.5, 0.5]},
    "firstperson_lefthand": {"rotation": [-8, -14, -8], "translation": [2.6, 0.4, -1], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"rotation": [-15, 0, 0], "translation": [0, 4.5, 0.5], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_lefthand": {"rotation": [-15, 0, 0], "translation": [0, 4.5, 0.5], "scale": [0.8, 0.8, 0.8]},
    "gui": {"rotation": [0, 90, -40], "translation": [-3.6, -4, 0], "scale": [0.62, 0.62, 0.62]},
    "ground": {"translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 90, 0], "translation": [0, -2.5, 0], "scale": [0.6, 0.6, 0.6]},
}

texture()
body = {"gui_light": "side", "textures": {"all": "killclaude:item/reply_all", "particle": "killclaude:item/reply_all"}, "elements": glaive(), "display": DISPLAY}
(ASSETS / "models/item/reply_all.json").write_text(json.dumps(body, separators=(",", ":")) + "\n")
