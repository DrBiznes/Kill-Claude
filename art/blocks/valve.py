"""The valve: a hand wheel on a copper pipe with a gauge over it (docs/BOSSES.md 13). Textures, models and block states.

Run from the repository root:  python3 art/blocks/valve.py      needs Pillow

What it says has to be read from across the garden, so each look has a shape of its own and not only a colour:
  ready    the red wheel stands well out, its arrows glow, the needle is up
  resting  the wheel is gray, pushed in and turned a little, the needle is down
  rooted   roots as thick as an arm across the red wheel
"""
import json, random
from PIL import Image, ImageDraw

ROOT = "src/main/resources/assets/killclaude/"
FACES = ("north", "south", "east", "west", "up", "down")


def paint(name, base, light, dark, extra=None):
    random.seed(name)
    im = Image.new("RGBA", (16, 16), base)
    d = ImageDraw.Draw(im)
    for _ in range(26):
        d.point((random.randrange(16), random.randrange(16)), random.choice((light, dark)))
    d.line((0, 0, 15, 0), light)
    d.line((0, 15, 15, 15), dark)
    if extra:
        extra(d)
    im.save(f"{ROOT}textures/block/{name}.png")


def dial(full):
    def draw(d):
        d.rectangle((0, 0, 15, 15), "#7a3f28")
        d.ellipse((1, 1, 14, 14), "#f4ead2", "#4b2718")
        d.arc((3, 3, 12, 12), 180, 270, "#c43d2b", 2)
        d.arc((3, 3, 12, 12), 270, 360, "#3f9a46", 2)
        d.line((7, 10, 12, 5) if full else (7, 10, 2, 9), "#2b2a33", 2)
        d.rectangle((6, 9, 8, 11), "#2b2a33")
    return draw


paint("valve_wheel", "#c8382b", "#e4604c", "#932419")
paint("valve_wheel_spent", "#6d7075", "#868a90", "#4e5156")
paint("valve_arrow", "#ffd36b", "#ffe9a8", "#f0b23c")
paint("valve_gauge_full", "#000", "#000", "#000", dial(True))
paint("valve_gauge_empty", "#000", "#000", "#000", dial(False))


def box(a, b, texture, angle=0, axis="z", origin=(8, 8, 8), glow=False, **faces):
    out = {"from": list(a), "to": list(b), "faces": {f: {"uv": [0, 0, 16, 16] if f in faces else [0, 0, 8, 8], "texture": "#" + faces.get(f, texture)} for f in FACES}}
    if angle:
        out["rotation"] = {"angle": angle, "axis": axis, "origin": list(origin)}
    if glow:
        out["neoforge_data"] = {"block_light": 15, "sky_light": 15}
        out["shade"] = False
    return out


def wheel(z, texture, turned):
    """An eight-sided ring 27 pixels across, two spokes and a hub. Turned, the spokes stand on the slant."""
    out = []
    for angle in (0, 45):
        out += [box((3, 19, z), (13, 21.5, z + 2.5), texture, angle), box((3, -5.5, z), (13, -3, z + 2.5), texture, angle),
                box((-5.5, 3, z), (-3, 13, z + 2.5), texture, angle), box((19, 3, z), (21.5, 13, z + 2.5), texture, angle)]
    slant = 45 if turned else 0
    out += [box((-3, 7, z + 0.5), (19, 9, z + 2), texture, slant), box((7, -3, z + 0.5), (9, 19, z + 2), texture, slant)]
    out.append(box((5.5, 5.5, z - 1), (10.5, 10.5, z + 3), "copper"))
    out.append(box((7, 7, z + 3), (9, 9, 8), "copper"))
    return out


def arrows(z):
    """Three glowing arrowheads round the ring, all pointing the same way."""
    out = []
    for x, y in ((8, 20.2), (-4.2, 8), (20.2, 8)):
        out.append(box((x - 2, y - 2, z - 0.6), (x + 2, y + 2, z), "arrow", 45, origin=(x, y, z), glow=True))
    return out


def pipe(gauge):
    return [box((3, 0, 8), (13, 16, 16), "copper"), box((2, 1, 7), (14, 4, 16.5), "cut"), box((2, 12, 7), (14, 15, 16.5), "cut"),
            box((6, 16, 9), (10, 23, 13), "cut"), box((2, 22, 8), (14, 34 - 2, 12), "copper", north="gauge", glow=gauge)]


def roots():
    out = []
    for angle, y in ((22.5, 10), (-22.5, 3), (-45, 12)):
        out.append(box((-8, y, -8), (24, y + 4, -3), "root", angle))
    out += [box((-2, -14, -7), (2.5, 14, -3), "root", 22.5), box((14, -14, -7), (18, 10, -3), "root", -22.5), box((4, -15, -9), (12, -9, -2), "root")]
    return out


LOOKS = {
    "ready": (wheel(-6, "wheel", False) + arrows(-6) + pipe(True), "valve_gauge_full"),
    "resting": (wheel(1, "spent", True) + pipe(False), "valve_gauge_empty"),
    "rooted": (wheel(-6, "wheel", False) + pipe(False) + roots(), "valve_gauge_full"),
}
for look, (elements, gauge) in LOOKS.items():
    model = {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
             "textures": {"particle": "minecraft:block/copper_block", "copper": "minecraft:block/copper_block", "cut": "minecraft:block/cut_copper",
                          "wheel": "killclaude:block/valve_wheel", "spent": "killclaude:block/valve_wheel_spent", "arrow": "killclaude:block/valve_arrow",
                          "root": "minecraft:block/mangrove_log", "gauge": f"killclaude:block/{gauge}"},
             "elements": elements}
    json.dump(model, open(f"{ROOT}models/block/valve_{look}.json", "w"), indent=2)
turn = {"north": 0, "east": 90, "south": 180, "west": 270}
json.dump({"variants": {f"facing={f},look={l}": {"model": f"killclaude:block/valve_{l}", **({"y": y} if y else {})} for f, y in turn.items() for l in LOOKS}},
          open(f"{ROOT}blockstates/valve.json", "w"), indent=2)
