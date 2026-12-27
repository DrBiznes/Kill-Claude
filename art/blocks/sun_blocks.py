"""High Noon's blocks: the floor the sun is on, the mirror, the golden switch, and the light itself (docs/layers/sandbox/NOON_AND_TOYS.md).

Run from the repository root:  python3 art/blocks/sun_blocks.py      needs Pillow

  sun_floor        bright, with rays: standing here burns
  sun_floor_warm   the same rays, thin: the sun is about to be here
  sun_mirror       a round plate in a dark ring; the pointer on top says where it sends the light
  sun_switch       a golden sun on a post, gray while the shutters move
  sun_shaft, beam  see-through, only used by displays
"""
import json, os, random
from PIL import Image, ImageDraw

ROOT = "src/main/resources/assets/killclaude/"
FACES = ("north", "south", "east", "west", "up", "down")


def save(name, im):
    im.save(f"{ROOT}textures/block/{name}.png")


def plain(name, base, light, dark):
    random.seed(name)
    im = Image.new("RGBA", (16, 16), base)
    d = ImageDraw.Draw(im)
    for _ in range(22):
        d.point((random.randrange(16), random.randrange(16)), random.choice((light, dark)))
    save(name, im)


def floor(name, base, ray, edge, step):
    im = Image.new("RGBA", (16, 16), base)
    d = ImageDraw.Draw(im)
    for x in range(16):
        for y in range(16):
            if (x + y) % step == 0:
                d.point((x, y), ray)
    d.line((0, 0, 15, 0), edge)
    d.line((0, 0, 0, 15), edge)
    save(name, im)


floor("sun_floor", "#fff1b0", "#fffbe6", "#ffe07a", 4)
floor("sun_floor_warm", "#ecd6a0", "#ffeaa6", "#d8bd84", 8)
plain("sun_frame", "#4a3a2c", "#5f4b39", "#372a1f")
plain("sun_glass", "#cfe3e6", "#eaf6f7", "#b4ccd1")
plain("sun_glass_lit", "#fff6cf", "#ffffff", "#ffe99a")
plain("sun_gold", "#f2c23e", "#ffe07c", "#cf9a22")
plain("sun_gray", "#8a8378", "#a19a8e", "#6f695f")

shaft = Image.new("RGBA", (16, 16))
for y in range(16):
    for x in range(16):
        shaft.putpixel((x, y), (255, 240, 176, 104 - 5 * y))
save("sun_shaft", shaft)
save("sun_beam", Image.new("RGBA", (16, 16), (255, 238, 164, 92)))


def box(a, b, texture, angle=0, axis="y", glow=False, faces=FACES):
    out = {"from": list(a), "to": list(b), "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#" + texture} for f in faces}}
    if angle:
        out["rotation"] = {"angle": angle, "axis": axis, "origin": [8, 8, 8]}
    if glow:
        out["neoforge_data"] = {"block_light": 15, "sky_light": 15}
        out["shade"] = False
    return out


def model(name, elements, textures, render="cutout", occlusion=False):
    out = {"parent": "minecraft:block/block", "render_type": "minecraft:" + render, "ambientocclusion": occlusion,
           "textures": {k: "killclaude:block/" + v for k, v in textures.items()}, "elements": elements}
    out["textures"]["particle"] = next(iter(out["textures"].values()))
    json.dump(out, open(f"{ROOT}models/block/{name}.json", "w"), indent=1)


def item(name, parent):
    json.dump({"parent": f"killclaude:block/{parent}"}, open(f"{ROOT}models/item/{name}.json", "w"), indent=2)


def states(name, variants):
    json.dump({"variants": variants}, open(f"{ROOT}blockstates/{name}.json", "w"), indent=2)


for name in ("sun_floor", "sun_floor_warm"):
    json.dump({"parent": "minecraft:block/cube_all", "textures": {"all": f"killclaude:block/{name}"}}, open(f"{ROOT}models/block/{name}.json", "w"), indent=2)
    item(name, name)
    states(name, {"": {"model": f"killclaude:block/{name}"}})


def mirror(angle, glow):
    """Looks north. An eight-sided plate, its ring a pixel wider, and a pointer over it."""
    out = [box((6, 0, 6), (10, 4, 10), "frame", angle)]
    for half, low, high in ((8, 5, 15), (6, 3, 17), (4, 2, 18)):
        out.append(box((8 - half, low, 8), (8 + half, high, 10), "frame", angle))
        out.append(box((8 - half + 1.5, low + 1.2, 7.4), (8 + half - 1.5, high - 1.2, 8), "glass", angle, glow=glow, faces=("north", "up", "down", "east", "west")))
    # The pointer.
    out.append(box((7, 18, 0), (9, 19.5, 11), "gold", angle, glow=True))
    out.append(box((5.5, 18, 1.5), (10.5, 19.4, 3.5), "gold", angle, glow=True))
    out.append(box((4, 18, 3.5), (12, 19.3, 5.5), "gold", angle, glow=True))
    return out


for lit in (False, True):
    for slant in (False, True):
        name = "sun_mirror" + ("_slant" if slant else "") + ("_lit" if lit else "")
        model(name, mirror(-45 if slant else 0, lit), {"frame": "sun_frame", "glass": "sun_glass_lit" if lit else "sun_glass", "gold": "sun_gold"})
states("sun_mirror", {f"lit={str(lit).lower()},way={way}": dict({"model": "killclaude:block/sun_mirror" + ("_slant" if way % 2 else "") + ("_lit" if lit else "")}, **({"y": way // 2 * 90} if way > 1 else {}))
                      for lit in (False, True) for way in range(8)})
item("sun_mirror", "sun_mirror")


def switch(ready):
    out = [box((4, 0, 4), (12, 2, 12), "frame"), box((7, 2, 7), (9, 5, 9), "frame")]
    for half in (5, 4, 2.5):
        out.append(box((8 - half, 10 - (7.5 - half), 6.5), (8 + half, 10 + (7.5 - half), 9.5), "face", glow=ready))
    for dx, dy in ((-7, 0), (7, 0), (0, 6.5)):
        out.append(box((8 + dx - 1, 10 + dy - 1, 7), (8 + dx + 1, 10 + dy + 1, 9), "face", glow=ready))
    return out


for ready in (True, False):
    model("sun_switch" + ("" if ready else "_off"), switch(ready), {"frame": "sun_frame", "face": "sun_gold" if ready else "sun_gray"})
states("sun_switch", {f"facing={f},ready={str(r).lower()}": dict({"model": "killclaude:block/sun_switch" + ("" if r else "_off")}, **({"y": y} if y else {}))
                      for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)) for r in (True, False)})
item("sun_switch", "sun_switch")

for name in ("sun_shaft", "sun_beam"):
    sides = ("north", "south", "east", "west") if name == "sun_shaft" else FACES
    model(name, [box((0, 0, 0), (16, 16, 16), "all", glow=True, faces=sides)], {"all": name}, "translucent")
    states(name, {"": {"model": f"killclaude:block/{name}"}})
