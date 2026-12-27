"""Builds the Hookshot's 3D models and their textures (docs/m2b/items.md).

Three item models share one texture: the loaded launcher, the launcher with its hook out, and the
hook alone, which the flying entity draws. Plus the chain strip. Run from the repo root; needs
Pillow. Edit here and re-run, never the output.

    python art/items/hookshot_model.py

Units are model pixels (16 to a block). The muzzle points north (-z), away from whoever holds it.
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
TILE = 16
# Material -> (tile column, tile row, base, light, dark). 32 px of plain metal grain each.
MATERIALS = {
    "steel": (0, 0, (62, 64, 78), (84, 88, 104), (42, 42, 54)),
    "bright": (1, 0, (188, 194, 206), (232, 236, 244), (128, 134, 150)),
    "teal": (2, 0, (31, 224, 204), (160, 255, 242), (16, 128, 116)),
    "brass": (3, 0, (214, 160, 64), (250, 212, 122), (140, 92, 32)),
    "grip": (0, 1, (96, 64, 42), (122, 84, 56), (66, 42, 28)),
    "dark": (1, 1, (34, 34, 44), (48, 48, 60), (22, 22, 30)),
}


def texture():
    rng = random.Random(7)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for name, (tx, ty, base, light, dark) in MATERIALS.items():
        for y in range(TILE):
            for x in range(TILE):
                r = rng.random()
                c = light if r < 0.12 else dark if r > 0.88 else base
                if name == "grip" and (x + y) % 4 == 0:
                    c = dark
                if name in ("steel", "bright", "brass") and x == 0 or y == 0 and name != "teal":
                    c = light
                img.putpixel((tx * TILE + x, ty * TILE + y), c + (255,))
    path = ASSETS / "textures/item/hookshot_model.png"
    img.save(path)


def box(x0, y0, z0, x1, y1, z1, mat, turn=None):
    """One cuboid; turn = (axis, angle, origin). Angles: multiples of 22.5 up to 45, as the format allows."""
    tx, ty = MATERIALS[mat][0] * 4, MATERIALS[mat][1] * 4
    w, h, d = abs(x1 - x0), abs(y1 - y0), abs(z1 - z0)
    faces = {}
    for face, (a, b) in {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}.items():
        # A texture pixel per model pixel, cut from the material's tile.
        faces[face] = {"uv": [tx, ty, tx + min(4, a / 4), ty + min(4, b / 4)], "texture": "#all"}
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces}
    if turn:
        e["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(turn[2])}
    if mat == "teal":
        e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return e


def hook(z):
    """A grapnel: shaft, spike, and four claws that sweep out and curl back. z is where the claws meet."""
    c = 8
    parts = [
        box(7.4, 7.4, z - 1, 8.6, 8.6, z + 6, "bright"),
        box(7, 7, z - 1.2, 9, 9, z + 0.8, "steel"),
        box(6.9, 6.9, z + 1.4, 9.1, 9.1, z + 2, "teal"),
        box(7.5, 7.5, z - 3.6, 8.5, 8.5, z - 1.2, "bright", ("z", 45, (c, c, z))),
        box(7.75, 7.75, z - 4.6, 8.25, 8.25, z - 3.6, "bright", ("z", 45, (c, c, z))),
        # Ring the chain ties to.
        box(7.7, 7, z + 6, 8.3, 9, z + 6.6, "brass"),
    ]
    for s in (1, -1):
        # In the vertical plane (rotated about x): root out and forward, then the barb curling back.
        def v(y0, z0, y1, z1, mat, angle, at):
            ys = sorted((c + s * y0, c + s * y1))
            return box(7.5, ys[0], z0, 8.5, ys[1], z1, mat, ("x", s * angle, (c, c + s * at[0], at[1])))

        def h(x0, z0, x1, z1, mat, angle, at):
            xs = sorted((c + s * x0, c + s * x1))
            return box(xs[0], 7.5, z0, xs[1], 8.5, z1, mat, ("y", -s * angle, (c + s * at[0], c, at[1])))

        for arm in (v, h):
            parts.append(arm(0.6, z - 0.9, 3.8, z + 0.2, "bright", 22.5, (0.6, z)))
            parts.append(arm(3.2, z - 0.4, 4.3, z + 2.8, "bright", -22.5, (3.7, z + 0.2)))
            parts.append(arm(4.35, z + 2.2, 5.0, z + 4.6, "bright", 0, (4.6, z + 2.4)))
    return parts


def launcher():
    c = (8, 8, 11)
    parts = [
        # Barrel: a square tube with a lighter collar at the muzzle and a glowing strip down each side.
        box(6.2, 6.2, 3, 9.8, 9.8, 13, "steel"),
        box(5.7, 5.7, 1.6, 10.3, 10.3, 3.4, "bright"),
        box(6.6, 6.6, 1.5, 9.4, 9.4, 1.7, "dark"),
        box(5.9, 7.6, 4.2, 10.1, 8.4, 7.6, "teal"),
        box(7.5, 9.7, 3.6, 8.5, 10.3, 9, "brass"),
        # Chain drum: two square plates turned an eighth against each other read as a wheel.
        box(5.2, 5.4, 8.4, 10.8, 10.6, 13.6, "dark", ("x", 0, c)),
        box(5.4, 5.4, 8.4, 10.6, 10.6, 13.6, "dark", ("x", 45, c)),
        box(4.9, 6.4, 9.4, 11.1, 9.6, 12.6, "bright", ("x", 0, c)),
        box(4.95, 6.4, 9.4, 11.05, 9.6, 12.6, "bright", ("x", 45, c)),
        box(4.6, 7.3, 10.3, 11.4, 8.7, 11.7, "teal"),
        # Handle and trigger.
        box(7, 0.2, 10.4, 9, 6.6, 13, "grip", ("x", -22.5, (8, 6, 11.5))),
        box(6.9, -0.4, 10.3, 9.1, 0.6, 13.1, "brass", ("x", -22.5, (8, 6, 11.5))),
        box(7.6, 4.2, 8.6, 8.4, 6.3, 9.3, "brass", ("x", 22.5, (8, 6, 9))),
        box(7.7, 3.6, 7.4, 8.3, 4.1, 10.8, "steel"),
        box(7.7, 3.6, 7.2, 8.3, 6.4, 7.7, "steel"),
    ]
    return parts


DISPLAY = {
    "firstperson_righthand": {"rotation": [4, 7, 0], "translation": [1.6, 2.2, -1.2], "scale": [0.6, 0.6, 0.6]},
    "firstperson_lefthand": {"rotation": [4, -7, 0], "translation": [1.6, 2.2, -1.2], "scale": [0.6, 0.6, 0.6]},
    "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 2.6, -1.4], "scale": [0.75, 0.75, 0.75]},
    "thirdperson_lefthand": {"rotation": [0, 0, 0], "translation": [0, 2.6, -1.4], "scale": [0.75, 0.75, 0.75]},
    "gui": {"rotation": [24, 128, 0], "translation": [-0.6, 0.6, 0], "scale": [0.82, 0.82, 0.82]},
    "ground": {"translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]},
    "fixed": {"rotation": [0, 90, 0], "scale": [0.9, 0.9, 0.9]},
}


def model(name, elements, **extra):
    for e in elements:
        for k in ("from", "to"):
            e[k] = [round(v, 3) for v in e[k]]
        if "rotation" in e:
            e["rotation"]["origin"] = [round(v, 3) for v in e["rotation"]["origin"]]
    body = {"gui_light": "side", "textures": {"all": "killclaude:item/hookshot_model", "particle": "killclaude:item/hookshot_model"}, "elements": elements, **extra}
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps(body, separators=(",", ":")) + "\n")


def chain():
    """Left half: a link seen flat. Right half: the next one, seen edge-on and shifted half a link."""
    B, L, D = (128, 134, 150, 255), (214, 220, 230, 255), (74, 78, 92, 255)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for half, shift in ((0, 0), (8, 8)):
        for i in range(11):
            y = (i + shift) % 16
            for x in range(1, 7):
                rim = x in (1, 2, 5, 6) or i in (0, 1, 9, 10)
                if rim and not (i in (0, 10) and x in (1, 6)):
                    img.putpixel((half + x, y), L if x in (1, 2) and i < 9 else D if x == 6 or i == 10 else B)
        for i in range(11, 16):
            y = (i + shift) % 16
            for x in (3, 4):
                img.putpixel((half + x, y), B if x == 3 else D)
    path = ASSETS / "textures/entity/hook_chain.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


texture()
chain()
model("hookshot", launcher() + hook(-0.6), display=DISPLAY, overrides=[{"predicate": {"killclaude:fired": 1}, "model": "killclaude:item/hookshot_fired"}])
model("hookshot_fired", launcher(), display=DISPLAY)
# Alone, the spike's end is at the middle of the block: the entity stands where it bites.
model("hookshot_hook", hook(11.6))
