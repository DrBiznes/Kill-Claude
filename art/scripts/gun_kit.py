"""What our own guns are drawn with (art/scripts/token_stream.py, own_guns.py): boxes in, a GeckoLib model, its texture and its glow out.

Units are model pixels; the barrel points at -Z and the grip sits on the origin, as in Iron's Arms' guns.
A gun is BONES = {bone: (parent, pivot, rotation, [(name, origin, size, colour, inflate)])} and SOCKETS = {bone: (parent, pivot)}.
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
SIZE = 128
WHITE, GREY, DARK, TEAL, SCREEN = (222, 226, 228), (128, 136, 142), (52, 58, 66), (26, 242, 217), (12, 40, 44)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c) + (255,)


def build(name_of_gun, all_bones, sockets):
    """TEAL and SCREEN parts also glow."""
    rng = random.Random(7)
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    glow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    x = y = row = 0
    bones = [{"name": "root", "pivot": [0, 0, 0]},
             {"name": "right_arm", "parent": "root", "pivot": [0, 0, 0]},
             {"name": "left_arm", "parent": "root", "pivot": [0, 0, 0]}]
    for name, (parent, pivot, rotation, cubes) in all_bones.items():
        bone = {"name": name, "parent": parent, "pivot": pivot, "cubes": []}
        if rotation:
            bone["rotation"] = rotation
        for part, origin, (w, h, d), colour, inflate in cubes:
            uw, uh = 2 * (w + d), h + d
            if x + uw > SIZE:
                x, y, row = 0, y + row, 0
            assert y + uh <= SIZE, "texture full at " + part
            cube = {"origin": origin, "size": [w, h, d], "uv": [x, y]}
            if inflate:
                cube["inflate"] = inflate
            bone["cubes"].append(cube)
            # Box UV: top and bottom on the first d rows, then east, north, west, south.
            faces = [(x + d, y, w, d, 1.12), (x + d + w, y, w, d, 0.7), (x, y + d, d, h, 0.92),
                     (x + d, y + d, w, h, 1.0), (x + d + w, y + d, d, h, 0.92), (x + 2 * d + w, y + d, w, h, 0.85)]
            for fx, fy, fw, fh, light in faces:
                for px in range(fw):
                    for py in range(fh):
                        f = light * rng.uniform(0.95, 1.05)
                        if colour in (WHITE, GREY, DARK) and py == fh - 1 and fh > 2:
                            f *= 0.86
                        c = colour
                        if part.startswith("screen") and fw == d and (px + 2 * py) % 3 != 0:
                            c, f = TEAL, rng.uniform(0.7, 1.0)  # a line of text scrolling by
                        if part == "monitor" and fw == w and fh == h and (py == 0 or py in (2, 3) and 0 < px < w - 2):
                            c, f = TEAL, 1.0  # a window with a bar and something in it
                        img.putpixel((fx + px, fy + py), shade(c, f))
                        if c == TEAL:
                            glow.putpixel((fx + px, fy + py), shade(c, f))
            x += uw
            row = max(row, uh)
        bones.append(bone)
    for name, (parent, pivot) in sockets.items():
        bones.append({"name": name, "parent": parent, "pivot": pivot})
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry." + name_of_gun, "texture_width": SIZE, "texture_height": SIZE,
                        "visible_bounds_width": 3, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0.25, 0]},
        "bones": bones}]}
    return geo, img, glow


RIGHT = {"rotation": [-100, 0, 0], "position": [-0.5, -1, 0]}
LEFT = {"rotation": [-60, 30, 92], "position": [0, 0, -10]}


def keys(track, ease="easeInOutSine"):
    return {f"{t:g}": ({"vector": v, "easing": ease} if t else {"vector": v}) for t, v in track.items()}


def static(pose):
    return {k: {"vector": v} for k, v in pose.items()}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def save(name, bones, sockets, animations):
    geo, img, glow = build(name, bones, sockets)
    write(ASSETS / f"geo/item/{name}.geo.json", geo)
    write(ASSETS / f"animations/item/{name}.animation.json", animations)
    write(ASSETS / f"models/item/{name}.json", {"parent": "irons_artifice:item/gun_display"})
    img.save(ASSETS / f"textures/item/{name}.png")
    glow.save(ASSETS / f"textures/item/{name}_glowmask.png")
