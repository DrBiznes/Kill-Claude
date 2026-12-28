"""Thaw's blocks: the barrel, the weight, and the lever with the flake and the drop (docs/layers/cold_storage/README.md 4d).

Run from the repository root:  python3 art/blocks/thaw.py      needs Pillow

Barrel and weight are two blocks each way and have to be told apart from across a hall: wood and round against iron with a ring.
"""
import json, random
from PIL import Image, ImageDraw

ROOT = "src/main/resources/assets/killclaude/"
FACES = ("north", "south", "east", "west", "up", "down")


def save(im, name):
    im.save(f"{ROOT}textures/block/{name}.png")


def staves():
    random.seed("staves")
    im = Image.new("RGBA", (32, 32), "#8a5a33")
    d = ImageDraw.Draw(im)
    for i in range(8):
        c = random.choice(("#94633a", "#8a5a33", "#7f522d", "#9b6a40"))
        d.rectangle((i * 4, 0, i * 4 + 3, 31), c)
        d.line((i * 4, 0, i * 4, 31), "#5d3a1e")
        for _ in range(3):
            y = random.randrange(30)
            d.line((i * 4 + 2, y, i * 4 + 2, y + 2), "#75492a")
    save(im, "pool_barrel_side")


def head():
    im = Image.new("RGBA", (32, 32), "#7f522d")
    d = ImageDraw.Draw(im)
    for i in range(6):
        d.rectangle((0, i * 6 - 2, 31, i * 6 + 3), ("#a87647", "#9b6a40")[i % 2])
        d.line((0, i * 6 + 3, 31, i * 6 + 3), "#6b4424")
    d.ellipse((13, 13, 18, 18), "#4d5560", "#2e333b")
    save(im, "pool_barrel_top")


def metal(name, base, light, dark):
    random.seed(name)
    im = Image.new("RGBA", (32, 32), base)
    d = ImageDraw.Draw(im)
    for _ in range(60):
        d.point((random.randrange(32), random.randrange(32)), random.choice((light, dark)))
    d.line((0, 0, 31, 0), light)
    d.line((0, 0, 0, 31), light)
    d.line((0, 31, 31, 31), dark)
    d.line((31, 0, 31, 31), dark)
    save(im, name)


def sign(name, back, paint):
    im = Image.new("RGBA", (16, 16), back)
    d = ImageDraw.Draw(im)
    d.rectangle((0, 0, 15, 15), None, "#c98a5a")
    paint(d)
    save(im, name)


def flake(d):
    c = "#ffffff"
    d.line((7, 2, 7, 13), c)
    d.line((2, 7, 13, 7), c)
    d.line((3, 3, 11, 11), c)
    d.line((11, 3, 3, 11), c)
    for x, y in ((6, 3), (8, 3), (6, 12), (8, 12), (3, 6), (3, 8), (12, 6), (12, 8)):
        d.point((x, y), "#bfe6ff")


def drop(d):
    c = "#5fb4ff"
    d.polygon(((7, 2), (3, 9), (11, 9)), c)
    d.ellipse((3, 6, 11, 13), c)
    d.line((5, 9, 5, 11), "#e6f5ff")


staves()
head()
metal("pool_hoop", "#59616d", "#7b8593", "#3c424b")
metal("pool_iron", "#3f4650", "#5b6470", "#2b3037")
metal("pool_band", "#c23a2c", "#e05a48", "#8c241a")
sign("pool_flake", "#2f6fa3", flake)
sign("pool_drop", "#a34a2a", drop)


def box(a, b, tex, turn=None, glow=False, **faces):
    out = {"from": list(a), "to": list(b), "faces": {}}
    for f in FACES:
        ax = {"north": (0, 1), "south": (0, 1), "east": (2, 1), "west": (2, 1), "up": (0, 2), "down": (0, 2)}[f]
        # Two blocks of model on one texture of 32: no pixel is bigger than any other in the game.
        u = [max(0, min(16, a[ax[0]] / 2)), max(0, min(16, 16 - b[ax[1]] / 2 if ax[1] == 1 else a[2] / 2)), max(0, min(16, b[ax[0]] / 2)), max(0, min(16, 16 - a[ax[1]] / 2 if ax[1] == 1 else b[2] / 2))]
        out["faces"][f] = {"uv": [0, 0, 16, 16] if f in faces else u, "texture": "#" + faces.get(f, tex)}
    if turn:
        out["rotation"] = {"angle": turn[0], "axis": turn[1], "origin": list(turn[2])}
    if glow:
        out["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return out


def drum(y0, y1, grow, tex):
    """Round enough: three boxes through each other."""
    g = grow
    return [box((1 - g, y0, 8), (31 + g, y1, 24), tex), box((8, y0, 1 - g), (24, y1, 31 + g), tex), box((4 - g, y0, 4 - g), (28 + g, y1, 28 + g), tex)]


def model(name, textures, elements, particle):
    json.dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False, "textures": {"particle": particle, **textures}, "elements": elements},
              open(f"{ROOT}models/block/{name}.json", "w"), indent=1)


K = "killclaude:block/"
barrel = drum(0, 31, 0, "side") + drum(4, 7, 0.6, "hoop") + drum(24, 27, 0.6, "hoop") + drum(31, 32, -1, "top")
model("pool_barrel", {"side": K + "pool_barrel_side", "top": K + "pool_barrel_top", "hoop": K + "pool_hoop"}, barrel, K + "pool_barrel_side")
weight = drum(0, 18, 0, "iron") + drum(6, 11, 0.4, "band") + drum(18, 21, -3, "iron") + [
    box((8, 21, 14), (11, 32, 18), "hoop"), box((21, 21, 14), (24, 32, 18), "hoop"), box((8, 29, 14), (24, 32, 18), "hoop")]
model("pool_weight", {"iron": K + "pool_iron", "band": K + "pool_band", "hoop": K + "pool_hoop"}, weight, K + "pool_iron")
for cold in (True, False):
    arm = 45 if cold else -45
    parts = [box((1, 0, 3), (15, 10, 15), "iron"), box((0, 0, 2), (16, 2, 16), "hoop"), box((-6, 10, 11), (22, 26, 13), "iron"),
             box((-5, 12, 10), (7, 24, 11), "flake", north="flake", glow=cold), box((9, 12, 10), (21, 24, 11), "drop", north="drop", glow=not cold),
             box((7, 9, 5), (9, 24, 7), "hoop", (arm, "z", (8, 10, 6))), box((6, 22, 4), (10, 26, 8), "band", (arm, "z", (8, 10, 6)))]
    model("pool_lever_" + ("cold" if cold else "warm"), {"iron": K + "pool_iron", "hoop": K + "pool_hoop", "band": K + "pool_band", "flake": K + "pool_flake", "drop": K + "pool_drop"}, parts, K + "pool_iron")
turn = {"north": 0, "east": 90, "south": 180, "west": 270}
json.dump({"variants": {f"cold={str(c).lower()},facing={f}": {"model": K + "pool_lever_" + ("cold" if c else "warm"), **({"y": y} if y else {})} for f, y in turn.items() for c in (True, False)}},
          open(f"{ROOT}blockstates/pool_lever.json", "w"), indent=1)
for name in ("pool_barrel", "pool_weight"):
    json.dump({"variants": {"": {"model": K + name}}}, open(f"{ROOT}blockstates/{name}.json", "w"), indent=1)
json.dump({"variants": {"": {"model": "minecraft:block/air"}}}, open(f"{ROOT}blockstates/pool_load.json", "w"), indent=1)
