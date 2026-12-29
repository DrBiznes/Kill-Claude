"""Builds the barrel that rolls, and the powder keg: models and textures. Eight sides, in the push crate's orange and cream, so the two read as one family.

Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/physics/rolling_barrel.py
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
WOOD, HOOP, LID, LINE = (150, 98, 58), (232, 120, 44), (236, 224, 196), (92, 46, 22)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c) + (255,)


def texture(name, wood, hoop, lid, line, mark=None):
    """32 x 32. Top left: staves. Top right: hoop. Bottom left: lid, with a mark in its middle for the keg."""
    rng = random.Random(5)
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            stave = 0.62 if x % 6 == 5 else (0.94, 1.0, 1.06)[x // 6 % 3]
            img.putpixel((x, y), shade(wood, stave * rng.uniform(0.94, 1.05)))
            img.putpixel((x + 16, y), shade(hoop, (1.12, 1.0, 0.82)[min(2, y % 4)] * rng.uniform(0.97, 1.03)))
            r = math.hypot(x - 7.5, y - 7.5)
            ring = shade(line, 1) if r > 6.4 else shade(hoop, 0.95) if 2.2 < r < 3.6 else shade(lid, 0.86 if x % 4 == 3 else rng.uniform(0.97, 1.03))
            if mark and r < 2.2:
                ring = shade(mark, 1.2 if r < 1.2 else 0.9)
            img.putpixel((x, y + 16), ring)
    path = ASSETS / f"textures/block/{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def prism(half, y0, y1, sides, ends):
    """Eight sides out of two crossed boxes and the same two turned by 45 degrees."""
    out, wide = [], half * math.tan(math.pi / 8)
    for i, (a, b) in enumerate([(half, wide), (wide, half)] * 2):
        # The ends lie over each other: a hair apart, or they flicker.
        lift = 0.06 * i if ends else 0.02 * i
        e = {"from": [round(8 - a, 3), y0 + lift, round(8 - b, 3)], "to": [round(8 + a, 3), y1 - lift, round(8 + b, 3)], "faces": {}}
        for face in (("east", "west") if a > b else ("north", "south")):
            u = 4 - wide / 4
            e["faces"][face] = {"uv": [round(u + sides, 3), y0 / 2, round(u + sides + wide / 2, 3), y1 / 2], "texture": "#all"}
        if ends:
            for face in ("up", "down"):
                e["faces"][face] = {"uv": [round(4 - a / 2, 3), round(12 - b / 2, 3), round(4 + a / 2, 3), round(12 + b / 2, 3)], "texture": "#all"}
        else:
            for face in ("up", "down"):
                e["faces"][face] = {"uv": [8.5, 0.5, 9, 1], "texture": "#all"}
        if i >= 2:
            e["rotation"] = {"axis": "y", "angle": 45, "origin": [8, 8, 8]}
        out.append(e)
    return out


def write(path, data):
    path = ASSETS / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1) + "\n")


def barrel(name, *colours, **more):
    texture(name, *colours, **more)
    elements = prism(7, 0, 16, 0, True) + prism(7.45, 1, 4, 8, False) + prism(7.45, 12, 15, 8, False)
    model = f"killclaude:block/{name}"
    write(f"models/block/{name}.json", {"credit": "art/physics/rolling_barrel.py", "parent": "block/block", "textures": {"all": model, "particle": model}, "elements": elements})
    write(f"models/item/{name}.json", {"parent": model})
    write(f"blockstates/{name}.json", {"variants": {"axis=y": {"model": model}, "axis=z": {"model": model, "x": 90}, "axis=x": {"model": model, "x": 90, "y": 90}}})


barrel("rolling_barrel", WOOD, HOOP, LID, LINE)
# The powder keg of The Toy Boat's hold: the same barrel in red, with black hoops and a yellow dot on its lid.
barrel("powder_keg", (176, 44, 36), (44, 42, 50), (236, 224, 196), (30, 28, 34), mark=(250, 204, 40))
