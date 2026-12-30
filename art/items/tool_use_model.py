"""Builds Tool Use's 3D models and their texture (docs/COMBAT_AND_ITEMS.md §2.7a).

Two item models share one texture: the tool with its jaws open, and with them shut round a lit core
while it holds something (predicate killclaude:holding, set by physics/client/ToolUseClient). Run from
the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/items/tool_use_model.py

What it is: Claude's own tool, lent out. An ivory housing with clay trim, as he is, and two jaws at
the front that are a pair of curly braces seen from above: what they close on is the argument of the
call. Everything that glows is the teal of its crosshair and its beam.

Units are model pixels (16 to a block). The jaws point north (-z), away from whoever holds it.
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
TILE = 16
# Material -> (tile column, tile row, base, light, dark).
MATERIALS = {
    "ivory": (0, 0, (226, 218, 198), (244, 239, 224), (188, 178, 156)),
    "clay": (1, 0, (217, 119, 87), (238, 152, 118), (166, 82, 58)),
    "teal": (2, 0, (31, 224, 204), (160, 255, 242), (16, 128, 116)),
    "steel": (3, 0, (62, 64, 78), (84, 88, 104), (42, 42, 54)),
    "grip": (0, 1, (74, 56, 48), (96, 74, 62), (50, 38, 32)),
    "dark": (1, 1, (34, 34, 44), (48, 48, 60), (22, 22, 30)),
    "dim": (2, 1, (20, 112, 104), (34, 150, 138), (14, 78, 72)),
}


def texture():
    rng = random.Random(11)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for name, (tx, ty, base, light, dark) in MATERIALS.items():
        for y in range(TILE):
            for x in range(TILE):
                r = rng.random()
                c = light if r < 0.1 else dark if r > 0.9 else base
                if name == "grip" and y % 3 == 0:
                    c = dark
                if name in ("ivory", "clay", "steel") and (x == 0 or y == 0):
                    c = light
                if name in ("ivory", "clay") and (x == TILE - 1 or y == TILE - 1):
                    c = dark
                img.putpixel((tx * TILE + x, ty * TILE + y), c + (255,))
    img.save(ASSETS / "textures/item/tool_use_model.png")


def box(x0, y0, z0, x1, y1, z1, mat, turn=None):
    """One cuboid; turn = (axis, angle, origin). Angles: multiples of 22.5 up to 45, as the format allows."""
    tx, ty = MATERIALS[mat][0] * 4, MATERIALS[mat][1] * 4
    w, h, d = abs(x1 - x0), abs(y1 - y0), abs(z1 - z0)
    faces = {}
    for face, (a, b) in {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}.items():
        faces[face] = {"uv": [tx, ty, tx + min(4, a / 4), ty + min(4, b / 4)], "texture": "#all"}
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces}
    if turn:
        e["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(turn[2])}
    if mat == "teal":
        e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return e


def housing():
    return [
        # The body: an ivory block with a clay band round it and a dark face the jaws come out of.
        box(5.6, 6, 5, 10.4, 10.4, 13, "ivory"),
        box(5.3, 5.7, 8.6, 10.7, 10.7, 10.2, "clay"),
        box(6, 6.4, 4.4, 10, 10, 5.2, "dark"),
        # A dial at the back, and a fin on top with a light in it.
        box(6.4, 6.8, 12.8, 9.6, 9.6, 13.6, "steel"),
        box(7.2, 7.6, 13.4, 8.8, 8.8, 14, "clay"),
        box(7.5, 10.2, 6.4, 8.5, 11.6, 11.6, "ivory"),
        box(7.3, 11.2, 7.4, 8.7, 11.9, 8.6, "clay"),
        # A strip of light down each side.
        box(5.4, 7.7, 5.6, 5.7, 8.5, 8.2, "teal"),
        box(10.3, 7.7, 5.6, 10.6, 8.5, 8.2, "teal"),
        # Handle, its cap, the trigger and its guard.
        box(7, 0.4, 10, 9, 6.4, 12.6, "grip", ("x", -22.5, (8, 6, 11.3))),
        box(6.9, -0.2, 9.9, 9.1, 0.8, 12.7, "clay", ("x", -22.5, (8, 6, 11.3))),
        box(7.6, 4, 8.4, 8.4, 6.1, 9.1, "clay", ("x", 22.5, (8, 6, 8.8))),
        box(7.7, 3.5, 7.2, 8.3, 4, 10.4, "steel"),
        box(7.7, 3.5, 7, 8.3, 6.2, 7.5, "steel"),
    ]


def jaws(shut):
    """A pair of curly braces seen from above: out from the face, a point to the outside half way, and in again at the tips."""
    parts = []
    gap = 1.5 if shut else 2.7
    for s in (1, -1):
        def piece(x0, z0, x1, z1, mat, angle, at, y0=7.3, y1=9.1):
            xs = sorted((8 + s * x0, 8 + s * x1))
            return box(xs[0], y0, z0, xs[1], y1, z1, mat, ("y", -s * angle, (8 + s * at[0], 8.2, at[1])))

        parts += [
            # Root, out of the face.
            piece(gap - 0.5, 2.6, gap + 0.5, 4.8, "ivory", 0, (gap, 4)),
            # The point of the brace, to the outside.
            piece(gap + 0.2, 1.3, gap + 1.5, 2.9, "clay", 45, (gap + 0.8, 2.1)),
            # The long finger, and its tip turned in.
            piece(gap - 0.5, -1.6, gap + 0.5, 1.6, "ivory", 0, (gap, 0)),
            piece(gap - 1.3, -2.6, gap - 0.1, -1.2, "ivory", -22.5 if not shut else -45, (gap, -1.6)),
            piece(gap - 0.35, -1.2, gap + 0.65, 1.2, "teal" if shut else "dim", 0, (gap, 0), 7.9, 8.5),
        ]
    # The core between them: small and dull at rest, large and lit with a ring round it while it holds.
    if shut:
        parts += [
            box(7, 7.2, 1.8, 9, 9.2, 3.8, "teal", ("z", 45, (8, 8.2, 2.8))),
            box(6.6, 7.9, 2.4, 9.4, 8.5, 3.2, "teal"),
            box(7.7, 6.8, 2.4, 8.3, 9.6, 3.2, "teal"),
        ]
    else:
        parts.append(box(7.4, 7.6, 3, 8.6, 8.8, 4.2, "dim", ("z", 45, (8, 8.2, 3.6))))
    return parts


DISPLAY = {
    "firstperson_righthand": {"rotation": [4, 7, 0], "translation": [1.6, 2.2, -1.2], "scale": [0.6, 0.6, 0.6]},
    "firstperson_lefthand": {"rotation": [4, -7, 0], "translation": [1.6, 2.2, -1.2], "scale": [0.6, 0.6, 0.6]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2.6, -1.4], "scale": [0.75, 0.75, 0.75]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 2.6, -1.4], "scale": [0.75, 0.75, 0.75]},
    "gui": {"rotation": [24, 128, 0], "translation": [-0.4, 0.8, 0], "scale": [0.86, 0.86, 0.86]},
    "ground": {"translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
    "fixed": {"rotation": [0, 90, 0], "scale": [0.9, 0.9, 0.9]},
}


def model(name, elements, **extra):
    for e in elements:
        for k in ("from", "to"):
            e[k] = [round(v, 3) for v in e[k]]
        if "rotation" in e:
            e["rotation"]["origin"] = [round(v, 3) for v in e["rotation"]["origin"]]
    body = {"gui_light": "side", "textures": {"all": "killclaude:item/tool_use_model", "particle": "killclaude:item/tool_use_model"}, "elements": elements, **extra}
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps(body, separators=(",", ":")) + "\n")


texture()
model("tool_use", housing() + jaws(False), display=DISPLAY, overrides=[{"predicate": {"killclaude:holding": 1}, "model": "killclaude:item/tool_use_holding"}])
model("tool_use_holding", housing() + jaws(True), display=DISPLAY)
