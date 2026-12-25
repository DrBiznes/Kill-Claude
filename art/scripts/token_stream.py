"""Writes the Token Stream's model, animations and texture (placeholder art until it is redone in Blockbench).

Run from the repo root: python3 art/scripts/token_stream.py   (needs Pillow)
Units are model pixels; the barrel points at -Z and the grip sits on the origin, as in Iron's Arms' guns.
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
SIZE = 64
WHITE, GREY, DARK, TEAL, SCREEN = (222, 226, 228), (128, 136, 142), (52, 58, 66), (26, 242, 217), (12, 40, 44)

# bone: (parent, pivot, rotation, [(name, origin, size, colour, inflate)])
BONES = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("receiver", [-1.5, 2, -9], [3, 4, 12], WHITE, 0),
        ("shroud", [-1, 2.5, -14], [2, 3, 5], DARK, 0),
        ("barrel", [-0.5, 3.5, -17], [1, 1, 3], GREY, 0),
        ("rail", [-0.5, 6, -8], [1, 1, 9], DARK, 0),
        ("foregrip", [-1, 0, -13], [2, 3, 2], DARK, -0.05),
        ("stock", [-0.5, 3, 3], [1, 2, 6], GREY, 0),
        ("butt", [-1, 1, 9], [2, 5, 1], DARK, 0),
        ("screen", [1.25, 3, -7], [1, 2, 5], SCREEN, 0),
        ("stripe", [-2.25, 3, -7], [1, 1, 8], TEAL, -0.1),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], DARK, -0.02)]),
    "magazine": ("gun", [0, 2, -6], None, [
        ("mag", [-1, -4, -7], [2, 6, 3], GREY, -0.05),
        ("mag_glow", [-1, -3, -7], [2, 1, 3], TEAL, 0.03),
        ("mag_glow2", [-1, -1, -7], [2, 1, 3], TEAL, 0.03),
    ]),
}
SOCKETS = {
    "attachment_optic": ("gun", [0, 7, -4]),
    "attachment_muzzle": ("gun", [0, 4, -18]),
    "attachment_bayonet": ("gun", [0, 3, -15]),
}


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c) + (255,)


def build():
    rng = random.Random(7)
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    x = y = row = 0
    bones = [{"name": "root", "pivot": [0, 0, 0]},
             {"name": "right_arm", "parent": "root", "pivot": [0, 0, 0]},
             {"name": "left_arm", "parent": "root", "pivot": [0, 0, 0]}]
    for name, (parent, pivot, rotation, cubes) in BONES.items():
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
                        if part == "screen" and fw == d and (px + 2 * py) % 3 != 0:
                            c, f = TEAL, rng.uniform(0.7, 1.0)  # a line of text scrolling by
                        img.putpixel((fx + px, fy + py), shade(c, f))
            x += uw
            row = max(row, uh)
        bones.append(bone)
    for name, (parent, pivot) in SOCKETS.items():
        bones.append({"name": name, "parent": parent, "pivot": pivot})
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.token_stream", "texture_width": SIZE, "texture_height": SIZE,
                        "visible_bounds_width": 3, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0.25, 0]},
        "bones": bones}]}
    return geo, img


RIGHT = {"rotation": [-100, 0, 0], "position": [-0.5, -1, 0]}
LEFT = {"rotation": [-60, 30, 92], "position": [0, 1, -10]}


def keys(track, ease="easeInOutSine"):
    return {f"{t:g}": ({"vector": v, "easing": ease} if t else {"vector": v}) for t, v in track.items()}


def static(pose):
    return {k: {"vector": v} for k, v in pose.items()}


def animations():
    arms = {"right_arm": static(RIGHT), "left_arm": static(LEFT)}
    down = [2, -4, -6]  # left hand under the magazine
    return {"format_version": "1.8.0", "animations": {
        "idle": {"loop": True, "bones": arms},
        "equip": {"animation_length": 0.5, "bones": {**arms, "root": {
            "rotation": keys({0: [50, -20, 0], 0.35: [-4, 0, 0], 0.5: [0, 0, 0]}),
            "position": keys({0: [2, -12, 4], 0.35: [0, 0.5, 0], 0.5: [0, 0, 0]})}}},
        # One shot every 2 ticks: a short shake that ends before the next one restarts it.
        "fire": {"animation_length": 0.1, "bones": {**arms, "root": {
            "rotation": keys({0: [0, 0, 0], 0.04: [0.8, 0, 0], 0.1: [0, 0, 0]}),
            "position": keys({0: [0, 0, 0], 0.04: [0, 0, 0.8], 0.1: [0, 0, 0]})}}},
        "reload": {"animation_length": 1.5, "bones": {
            "right_arm": static(RIGHT),
            "left_arm": {"rotation": keys({0: LEFT["rotation"], 0.25: [-80, 20, 60], 1.1: [-80, 20, 60], 1.4: LEFT["rotation"]}),
                         "position": keys({0: LEFT["position"], 0.25: down, 0.5: [2, -16, 0], 0.75: [2, -16, 0], 1.0: down,
                                           1.1: down, 1.4: LEFT["position"]})},
            "magazine": {"position": keys({0: [0, 0, 0], 0.3: [0, 0, 0], 0.5: [0, -14, 4], 0.75: [0, -14, 4], 1.0: [0, 0, 0]}),
                         },
            "root": {"rotation": keys({0: [0, 0, 0], 0.25: [8, 0, 18], 0.95: [8, 0, 18], 1.02: [11, 0, 18], 1.4: [0, 0, 0]}),
                     "position": keys({0: [0, 0, 0], 0.25: [0, 1, 1], 0.95: [0, 1, 1], 1.02: [0, 1.6, 1], 1.4: [0, 0, 0]})}}},
    }}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


if __name__ == "__main__":
    geo, img = build()
    write(ASSETS / "geo/item/token_stream.geo.json", geo)
    write(ASSETS / "animations/item/token_stream.animation.json", animations())
    write(ASSETS / "models/item/token_stream.json", {"parent": "irons_artifice:item/gun_display"})
    img.save(ASSETS / "textures/item/token_stream.png")
