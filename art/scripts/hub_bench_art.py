"""Paints the dials and levers of the hub's workbench and writes their models (docs/HUB_PEOPLE.md §5): python3 art/scripts/hub_bench_art.py"""
import json
import math
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "../../src/main/resources/assets/killclaude")
WOOD, WOOD_DARK, WOOD_LIGHT = (94, 66, 42), (70, 48, 30), (118, 86, 56)
PLATE, RIM, INK, CLAY = (240, 230, 211), (196, 150, 74), (62, 54, 48), (217, 119, 87)
BRASS, BRASS_DARK, BRASS_LIGHT = (212, 164, 82), (150, 108, 50), (244, 208, 132)
SIGN, SIGN_EDGE = (38, 34, 32), (217, 119, 87)
W, H = 28, 26  # the case's front: 14 by 13 pixels of a block, twice as fine


def case(im):
    for y in range(32):
        for x in range(32):
            grain = (x * 7 + (y // 3) * 13 + (y * y) % 5) % 11
            im.putpixel((x, y), (WOOD_LIGHT if grain == 0 else WOOD_DARK if grain in (4, 7) else WOOD) + (255,))
    for y in range(H):
        for x in range(W):
            if x in (0, W - 1) or y in (0, H - 1): im.putpixel((x, y), WOOD_DARK + (255,))
    # The sign, below the front.
    return im


def dial():
    im = case(Image.new("RGBA", (32, 32)))
    cx, cy = W / 2, H / 2
    for y in range(H):
        for x in range(W):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            r = math.hypot(dx, dy)
            if r > 12: continue
            colour = PLATE
            if r > 10.8: colour = RIM
            elif r > 8.2:
                # Eleven marks, from bottom left over the top to bottom right.
                angle = math.degrees(math.atan2(dx, -dy))
                step = (angle + 135) / 27
                if -0.2 < step < 10.2 and abs(step - round(step)) < 0.16: colour = CLAY if round(step) in (0, 10) else INK
            im.putpixel((x, y), colour + (255,))
    return im


def hud():
    """The big one: 24 by 22 pixels of a block. A screen with the HUD's boxes on it, as the layout shows them."""
    w, h = 48, 44
    im = Image.new("RGBA", (64, 64))
    for y in range(64):
        for x in range(64):
            grain = (x * 7 + (y // 3) * 13 + (y * y) % 5) % 11
            rim = x < w and y < h and (x in (0, w - 1) or y in (0, h - 1))
            im.putpixel((x, y), (WOOD_DARK if rim or grain in (4, 7) else WOOD_LIGHT if grain == 0 else WOOD) + (255,))
    glass, glass_light, dim = (46, 52, 60), (60, 68, 78), (150, 142, 130)
    for y in range(5, h - 5):
        for x in range(5, w - 5):
            edge = x in (5, 6, w - 7, w - 6) or y in (5, 6, h - 7, h - 6)
            im.putpixel((x, y), (RIM if edge else glass_light if (x + y) % 23 < 3 else glass) + (255,))

    def part(x0, y0, x1, y1, fill, line):
        for y in range(y0, y1):
            for x in range(x0, x1): im.putpixel((x, y), (line if x in (x0, x1 - 1) or y in (y0, y1 - 1) else fill) + (255,))

    part(30, 9, 40, 19, (72, 96, 74), CLAY)       # the map
    part(9, 9, 21, 13, dim, PLATE)                # Claude and the clock
    part(9, 15, 17, 18, glass, dim)               # what to do next
    part(9, 31, 23, 35, CLAY, PLATE)              # party
    part(27, 31, 40, 35, glass, PLATE)            # moves
    part(18, 24, 31, 27, glass, dim)              # the locator bar
    # The hand that moves them.
    for x, y in ((24, 17), (24, 18), (25, 18), (24, 19), (25, 19), (26, 19), (24, 20), (25, 20), (26, 20), (27, 20), (24, 21), (25, 21), (26, 22)): im.putpixel((x, y), PLATE + (255,))
    return im


def lever():
    im = case(Image.new("RGBA", (32, 32)))
    for y in range(3, H - 3):
        for x in range(8, W - 8):
            slot = 12 <= x < W - 12 and 5 <= y < H - 5
            rim = x in (8, W - 9) or y in (3, H - 4)
            im.putpixel((x, y), (INK if slot else RIM if rim else PLATE) + (255,))
    for x, colour in ((9, CLAY), (10, CLAY), (W - 11, CLAY), (W - 10, CLAY)): im.putpixel((x, 5), colour + (255,))
    return im


def metal():
    im = Image.new("RGBA", (16, 16), BRASS + (255,))
    for y in range(16):
        for x in range(16):
            if x < 8:
                if y in (0, 7) or x in (0, 7): im.putpixel((x, y), (BRASS_LIGHT if y == 0 or x == 0 else BRASS_DARK) + (255,))
            else: im.putpixel((x, y), (CLAY if y < 8 else INK) + (255,))
    return im


def sign():
    im = Image.new("RGBA", (32, 32), SIGN + (255,))
    for y in range(16):
        for x in range(28):
            if x in (0, 27) or y in (0, 15): im.putpixel((x, y), SIGN_EDGE + (255,))
    return im


def box(start, end, faces):
    return {"from": start, "to": end, "faces": {side: {"uv": uv, "texture": texture} for side, (uv, texture) in faces.items()}}


def around(start, end, front, other):
    return box(start, end, {"north": front, **{side: other for side in ("south", "east", "west", "up", "down")}})


def model(name, data):
    with open(os.path.join(ASSETS, "models/block", name + ".json"), "w") as f: json.dump(data, f, indent=2); f.write("\n")


for name, im in (("dial_front", dial()), ("dial_lever_front", lever()), ("hud_front", hud()), ("dial_metal", metal()), ("dial_sign", sign())):
    im.save(os.path.join(ASSETS, "textures/block", name + ".png"))
for name, front in (("dial", "dial_front"), ("dial_lever", "dial_lever_front")):
    model(name, {"parent": "block/block", "render_type": "minecraft:cutout",
                 "textures": {"front": "killclaude:block/" + front, "metal": "killclaude:block/dial_metal", "sign": "killclaude:block/dial_sign",
                              "wood": "minecraft:block/stripped_spruce_log", "particle": "minecraft:block/stripped_spruce_log"},
                 "elements": [around([1, 0, 4], [15, 13, 12], ([0, 0, 14, 13], "#front"), ([1, 1, 15, 14], "#wood")),
                              around([3, 13, 6.5], [4, 14.5, 7.5], ([1, 1, 2, 2], "#metal"), ([1, 1, 2, 2], "#metal")),
                              around([12, 13, 6.5], [13, 14.5, 7.5], ([1, 1, 2, 2], "#metal"), ([1, 1, 2, 2], "#metal")),
                              around([1, 14.5, 6], [15, 22.5, 8], ([0, 0, 14, 8], "#sign"), ([1, 1, 13, 7], "#sign"))]})
big = [around([-4, 0, 4], [20, 22, 12], ([0, 0, 12, 11], "#front"), ([1, 1, 15, 14], "#wood")),
       around([1, 22, 6.5], [2, 23.5, 7.5], ([1, 1, 2, 2], "#metal"), ([1, 1, 2, 2], "#metal")),
       around([14, 22, 6.5], [15, 23.5, 7.5], ([1, 1, 2, 2], "#metal"), ([1, 1, 2, 2], "#metal")),
       around([1, 23.5, 6], [15, 31.5, 8], ([0, 0, 14, 8], "#sign"), ([1, 1, 13, 7], "#sign"))]
for name, elements in (("hud_dial", big), ("hud_dial_top", [])):
    model(name, {"parent": "block/block", "textures": {"front": "killclaude:block/hud_front", "metal": "killclaude:block/dial_metal", "sign": "killclaude:block/dial_sign",
                                                       "wood": "minecraft:block/stripped_spruce_log", "particle": "minecraft:block/stripped_spruce_log"}, "elements": elements})
# What moves. The pivot is the middle of the block, the front is at z 8 and what is nearer to you is smaller.
brass, red, dark = ([0, 0, 8, 8], "#metal"), ([9, 1, 15, 7], "#metal"), ([9, 9, 15, 15], "#metal")
model("dial_pointer", {"textures": {"metal": "killclaude:block/dial_metal", "particle": "killclaude:block/dial_metal"},
                       "elements": [around([6, 6, 6.4], [10, 10, 8], brass, brass), around([7.4, 9.5, 7], [8.6, 12.4, 7.7], red, red), around([7.5, 7.4, 6.1], [8.5, 10, 6.5], red, red)]})
model("dial_handle", {"textures": {"metal": "killclaude:block/dial_metal", "particle": "killclaude:block/dial_metal"},
                      "elements": [around([7.3, 7.3, 3.4], [8.7, 8.7, 8.6], brass, brass), around([6.6, 6.6, 1.6], [9.4, 9.4, 4], red, red)]})
turned = {"north": 0, "east": 90, "south": 180, "west": 270}
states = {}
for sets in ("volume", "music", "view", "mouse", "distance", "bobbing", "subtitles", "fullscreen", "reset"):
    for facing, y in turned.items():
        states[f"facing={facing},sets={sets}"] = {"model": "killclaude:block/" + ("dial_lever" if sets in ("bobbing", "subtitles", "fullscreen", "reset") else "dial"), "y": y}
with open(os.path.join(ASSETS, "blockstates/dial.json"), "w") as f: json.dump({"variants": states}, f, indent=2); f.write("\n")
with open(os.path.join(ASSETS, "blockstates/hud_dial.json"), "w") as f:
    json.dump({"variants": {f"facing={facing},half={half}": {"model": "killclaude:block/hud_dial" + ("_top" if half == "upper" else ""), "y": y}
                            for facing, y in turned.items() for half in ("lower", "upper")}}, f, indent=2)
    f.write("\n")
