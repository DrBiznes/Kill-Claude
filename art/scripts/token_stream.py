"""Writes the Token Stream's model, animations and texture (placeholder art until it is redone in Blockbench).

Run from the repo root: python3 art/scripts/token_stream.py   (needs Pillow)
Units are model pixels; the barrel points at -Z and the grip sits on the origin, as in Iron's Arms' guns.
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
SIZE = 128
WHITE, GREY, DARK, TEAL, SCREEN = (222, 226, 228), (128, 136, 142), (52, 58, 66), (26, 242, 217), (12, 40, 44)

# bone: (parent, pivot, rotation, [(name, origin, size, colour, inflate)]). TEAL and SCREEN parts also glow.
BONES = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("receiver", [-1.5, 2, -8], [3, 3, 11], WHITE, 0),
        ("top_cover", [-1, 5, -8], [2, 1, 10], GREY, 0),
        ("lower", [-1, 1, -8], [2, 1, 9], DARK, 0),
        ("rail", [-0.5, 6, -7], [1, 1, 7], DARK, -0.1),
        ("rear_sight_l", [-1, 6, 0], [1, 1, 1], DARK, -0.15),
        ("rear_sight_r", [0, 6, 0], [1, 1, 1], DARK, -0.15),
        # The shroud is an open cage with the glowing barrel inside it.
        ("barrel", [-0.5, 3, -17], [1, 1, 9], TEAL, 0.05),
        ("shroud_top", [-1, 4.5, -15], [2, 1, 7], WHITE, 0),
        ("shroud_bottom", [-1, 1.5, -15], [2, 1, 7], DARK, 0),
        ("ring_1", [-1.5, 2, -10], [3, 3, 1], DARK, 0.05),
        ("ring_2", [-1.5, 2, -13], [3, 3, 1], DARK, 0.05),
        ("ring_3", [-1.5, 2, -16], [3, 3, 1], GREY, 0.05),
        ("brake", [-1, 2.5, -18], [2, 2, 1], DARK, 0.1),
        ("front_sight", [-0.5, 5.5, -15], [1, 1, 1], TEAL, -0.2),
        ("foregrip", [-1, -1, -13], [2, 3, 2], DARK, -0.05),
        ("stock_top", [-0.5, 4, 3], [1, 1, 6], GREY, 0),
        ("stock_bottom", [-0.5, 2, 3], [1, 1, 6], DARK, 0),
        ("butt", [-1, 1, 9], [2, 5, 1], DARK, 0.05),
        ("screen", [1, 3, -6], [1, 2, 6], SCREEN, -0.05),
        ("screen_left", [-2, 3, -6], [1, 2, 6], SCREEN, -0.05),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], DARK, -0.02)]),
    # A clear magazine: tokens stacked in a cage.
    "magazine": ("gun", [0, 2, -6], [-8, 0, 0], [
        ("mag_back", [-1, -5, -4], [2, 7, 1], GREY, 0),
        ("mag_front", [-1, -5, -7], [2, 7, 1], GREY, 0),
        ("mag_base", [-1, -6, -7], [2, 1, 4], DARK, 0.1),
        ("token_1", [-1, 0, -6], [2, 1, 2], TEAL, -0.05),
        ("token_2", [-1, -1.5, -6], [2, 1, 2], TEAL, -0.05),
        ("token_3", [-1, -3, -6], [2, 1, 2], TEAL, -0.05),
        ("token_4", [-1, -4.5, -6], [2, 1, 2], TEAL, -0.05),
    ]),
}
SOCKETS = {
    "attachment_optic": ("gun", [0, 7, -4]),
    "attachment_muzzle": ("gun", [0, 3.5, -18.5]),
    "attachment_bayonet": ("gun", [0, 3, -15]),
}


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c) + (255,)


def build():
    rng = random.Random(7)
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    glow = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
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
                        if part.startswith("screen") and fw == d and (px + 2 * py) % 3 != 0:
                            c, f = TEAL, rng.uniform(0.7, 1.0)  # a line of text scrolling by
                        img.putpixel((fx + px, fy + py), shade(c, f))
                        if c == TEAL:
                            glow.putpixel((fx + px, fy + py), shade(c, f))
            x += uw
            row = max(row, uh)
        bones.append(bone)
    for name, (parent, pivot) in SOCKETS.items():
        bones.append({"name": name, "parent": parent, "pivot": pivot})
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.token_stream", "texture_width": SIZE, "texture_height": SIZE,
                        "visible_bounds_width": 3, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0.25, 0]},
        "bones": bones}]}
    return geo, img, glow


RIGHT = {"rotation": [-100, 0, 0], "position": [-0.5, -1, 0]}
LEFT = {"rotation": [-60, 30, 92], "position": [0, 0, -10]}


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
    geo, img, glow = build()
    write(ASSETS / "geo/item/token_stream.geo.json", geo)
    write(ASSETS / "animations/item/token_stream.animation.json", animations())
    write(ASSETS / "models/item/token_stream.json", {"parent": "irons_artifice:item/gun_display"})
    img.save(ASSETS / "textures/item/token_stream.png")
    glow.save(ASSETS / "textures/item/token_stream_glowmask.png")
