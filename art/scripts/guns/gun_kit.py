"""What our own guns are drawn with: boxes in, a GeckoLib model, its texture and its glow out (docs/m1b/gun_rework.md §6). Each gun is a script beside this one.

Units are model pixels; the barrel points at -Z and the grip sits on the origin, as in Iron's Arms' guns. A gun is
BONES = {bone: (parent, pivot, rotation, [(name, origin, size, colour, inflate)])} and SOCKETS = {bone: (parent, pivot)}. A box may have two more, its rotation and
the pivot of that. Sizes are whole numbers (what is smaller has a negative `inflate`).

A colour is one of these:
- a material, `metal((r, g, b))`, `wood`, `plastic`, `rubber`, `cloth`, `paper`, `glow`: light falls on it from above, its edges are worn, and it has a grain. The one to use
- `drawn(colour, letters, up=..., east=...)`: pixel drawings on its faces, over any of the others
- a plain (r, g, b): flat, as the first guns were made. TEAL and SCREEN of these glow
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parents[3] / "src/main/resources/assets/killclaude"
SIZE = 128
WHITE, GREY, DARK, TEAL, SCREEN = (222, 226, 228), (128, 136, 142), (52, 58, 66), (26, 242, 217), (12, 40, 44)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c) + (255,)


def mix(a, b, f):
    return tuple(a[i] + (b[i] - a[i]) * f for i in range(3))


class Material:
    """How a surface takes the light. `at` gives a pixel of a face: x and y in pixels from its upper left corner, w and h its size, one = pixels to a model unit."""

    def __init__(self, colour, kind, glows=False):
        self.colour, self.kind, self.glows = tuple(colour[:3]), kind, glows

    def pixel(self, face, x, y, w, h, one, rng, lengthways):
        c, noise = self.colour, rng.uniform(-1, 1)
        if self.glows:
            # A lamp: palest in the middle, its own colour at the rim.
            rim = min(x, y, w - 1 - x, h - 1 - y) / max(1, min(w, h) / 2)
            return mix(c, (255, 255, 255), min(0.55, 0.15 + 0.5 * rim) if min(w, h) > one else 0.2)
        light = {"up": 1.14, "down": 0.6, "north": 0.95, "south": 0.84}.get(face, 1.0)
        if face not in ("up", "down"):
            light *= 1.08 - 0.3 * (y + 0.5) / h
        top, low, side = y == 0, y == h - 1, x == 0 or x == w - 1
        along, across = (y, x) if lengthways else (x, y)
        if self.kind == "metal":
            light += 0.03 * noise
            if h > 2 * one and y == int(h * 0.3) and face not in ("up", "down"):
                light += 0.13  # the line where it mirrors the sky
            if top or side:
                light += 0.2 if rng.random() < 0.75 else 0.05  # worn at the edges
            if low:
                light -= 0.22
        elif self.kind == "wood":
            wave = math.sin(across * 2.4 / one + 0.7 * math.sin(along * 0.55 / one) + (0 if face in ("up", "down") else 1.3))
            light += 0.1 * wave + 0.04 * noise
            if top or side:
                light += 0.07
            if low:
                light -= 0.2
        elif self.kind == "plastic":
            light += 0.012 * noise
            if top:
                light += 0.13
            if not (top or low or side) and y <= one and x in (one, one + 1) and w > 3 * one:
                light += 0.3  # one small shine
            if low:
                light -= 0.16
        elif self.kind == "rubber":
            light = 0.94 * light + 0.02 * noise + (0.12 if (x + y) % (2 * one) < one and min(w, h) > 2 * one else 0)
            if low:
                light -= 0.12
        elif self.kind == "cloth":
            light += 0.07 * (1 if (x // one + y // one) % 2 else -1) + 0.03 * noise
        elif self.kind == "paper":
            light = 0.9 + 0.1 * light + 0.015 * noise - (0.1 if low or side else 0)
        # Shadows go to blue, light goes to yellow. Only a multiplied colour looks like dirt.
        lit = tuple(v * light for v in c)
        return mix(lit, (30, 32, 70), min(0.35, (1 - light) * 0.4)) if light < 1 else mix(lit, (255, 246, 214), min(0.3, (light - 1) * 0.6))


def metal(c):
    return Material(c, "metal")


def wood(c):
    return Material(c, "wood")


def plastic(c):
    return Material(c, "plastic")


def rubber(c):
    return Material(c, "rubber")


def cloth(c):
    return Material(c, "cloth")


def paper(c):
    return Material(c, "paper")


def glow(c):
    """Shines by itself, in any colour: on the gun and in its glow texture."""
    return Material(c, "glow", True)


class drawn:
    """A colour with a pixel drawing on some of the faces: drawn(WHITE, {"T": TEAL}, south=("TTT", ".T.")). A dot is the colour itself, a space is a hole.
    With `detail`, a letter is a whole unit; drawn(..., fine=True) has one for every pixel.

    A drawing sits in the middle of its face. east and west are the gun's own right and left as the one who holds it sees them."""

    def __init__(self, colour, letters, fine=False, **faces):
        self.colour, self.letters, self.fine, self.faces = colour, letters, fine, faces

    def at(self, face, x, y, w, h):
        rows = self.faces.get(face)
        if not rows:
            return self.colour
        x, y = x - (w - len(rows[0])) // 2, y - (h - len(rows)) // 2
        c = rows[y][x] if 0 <= y < len(rows) and 0 <= x < len(rows[0]) else "."
        return None if c == " " else self.letters.get(c, self.colour)


FACES = ("up", "down", "east", "north", "west", "south")


def build(name_of_gun, all_bones, sockets, size=SIZE, detail=1, gun=True):
    """`size` is the texture's in units, `detail` how many pixels a unit has."""
    rng = random.Random(7)
    img = Image.new("RGBA", (size * detail, size * detail), (0, 0, 0, 0))
    shine = Image.new("RGBA", (size * detail, size * detail), (0, 0, 0, 0))
    x = y = row = 0
    bones = [{"name": "root", "pivot": [0, 0, 0]},
             {"name": "right_arm", "parent": "root", "pivot": [0, 0, 0]},
             {"name": "left_arm", "parent": "root", "pivot": [0, 0, 0]}][:3 if gun else 1]
    for name, (parent, pivot, rotation, cubes) in all_bones.items():
        bone = {"name": name, "parent": parent, "pivot": pivot, "cubes": []}
        if rotation:
            bone["rotation"] = rotation
        for part, origin, (w, h, d), colour, inflate, *turned in cubes:
            assert all(isinstance(v, int) and v > 0 for v in (w, h, d)), part + " needs whole sizes"
            uw, uh = 2 * (w + d), h + d
            if x + uw > size:
                x, y, row = 0, y + row, 0
            assert x + uw <= size and y + uh <= size, "texture full at " + part
            cube = {"origin": origin, "size": [w, h, d], "uv": [x, y]}
            if inflate:
                cube["inflate"] = inflate
            if turned:
                cube["rotation"], cube["pivot"] = turned[0], turned[1] if len(turned) > 1 else [origin[0] + w / 2, origin[1] + h / 2, origin[2] + d / 2]
            bone["cubes"].append(cube)
            # Box UV: top and bottom on the first d rows, then east, north, west, south.
            faces = [(x + d, y, w, d, 1.12), (x + d + w, y, w, d, 0.7), (x, y + d, d, h, 0.92),
                     (x + d, y + d, w, h, 1.0), (x + d + w, y + d, d, h, 0.92), (x + 2 * d + w, y + d, w, h, 0.85)]
            for face, (fx, fy, fw, fh, light) in zip(FACES, faces):
                for px in range(fw * detail):
                    for py in range(fh * detail):
                        at = (fx * detail + px, fy * detail + py)
                        c = colour
                        if isinstance(c, drawn):
                            c = c.at(face, px, py, fw * detail, fh * detail) if c.fine else c.at(face, px // detail, py // detail, fw, fh)
                        if isinstance(c, Material):
                            rgb = shade(c.pixel(face, px, py, fw * detail, fh * detail, detail, rng, face in ("up", "down")), 1)
                            img.putpixel(at, rgb)
                            if c.glows:
                                shine.putpixel(at, rgb)
                            continue
                        f = light * rng.uniform(0.95, 1.05)
                        if colour in (WHITE, GREY, DARK) and py == fh * detail - 1 and fh > 2:
                            f *= 0.86
                        if c is None:
                            continue
                        if isinstance(colour, drawn) and c == TEAL:
                            f = 1.0
                        if part.startswith("screen") and fw == d and (px + 2 * py) % 3 != 0:
                            c, f = TEAL, rng.uniform(0.7, 1.0)  # a line of text scrolling by
                        if part == "monitor" and not isinstance(colour, drawn) and fw == w and fh == h and (py == 0 or py in (2, 3) and 0 < px < w - 2):
                            c, f = TEAL, 1.0  # a window with a bar and something in it
                        img.putpixel(at, shade(c, f))
                        if c == TEAL:
                            shine.putpixel(at, shade(c, f))
            x += uw
            row = max(row, uh)
        bones.append(bone)
    for name, (parent, pivot) in sockets.items():
        bones.append({"name": name, "parent": parent, "pivot": pivot})
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry." + name_of_gun, "texture_width": size, "texture_height": size,
                        "visible_bounds_width": 3, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0.25, 0]},
        "bones": bones}]}
    return geo, img, shine


RIGHT = {"rotation": [-100, 0, 0], "position": [-0.5, -1, 0]}
LEFT = {"rotation": [-60, 30, 92], "position": [0, 0, -10]}


def keys(track, ease="easeInOutSine"):
    return {f"{t:g}": ({"vector": v, "easing": ease} if t else {"vector": v}) for t, v in track.items()}


def static(pose):
    return {k: {"vector": v} for k, v in pose.items()}


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def picture(path, img):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


# How big each gun is drawn in one's own eyes. Ours are wider than Iron's Arms' (4 to 9 units against 2 or 3) and hid the right of the screen at full size.
FIRST_PERSON = {"beam_search": 0.74, "breaking_change": 0.76, "cold_cache": 0.88, "duck_launcher": 0.7, "edge_case": 0.62, "flame_war": 0.72,
                "full_stop": 0.7, "garbage_collector": 0.72, "hello_world": 0.76, "kernel_panic": 0.74, "long_context": 0.66, "not_found": 0.72,
                "packet_storm": 0.68, "popup_blocker": 0.72, "ship_it": 0.64, "spray_pray": 0.74, "token_stream": 0.8, "uplink": 0.68}


def display(name):
    """The item model: Iron's Arms' own way of holding a gun, smaller in first person where `FIRST_PERSON` says so."""
    model = {"parent": "irons_artifice:item/gun_display"}
    if name in FIRST_PERSON:
        model["display"] = {"firstperson_righthand": {"rotation": [0, 0, 8], "translation": [-1, 0, -2], "scale": [FIRST_PERSON[name]] * 3}}
    return model


def save(name, bones, sockets, animations, detail=1, size=SIZE):
    """Writes all files of a gun."""
    geo, img, shine = build(name, bones, sockets, size, detail)
    write(ASSETS / f"geo/item/{name}.geo.json", geo)
    write(ASSETS / f"animations/item/{name}.animation.json", animations)
    write(ASSETS / f"models/item/{name}.json", display(name))
    picture(ASSETS / f"textures/item/{name}.png", img)
    picture(ASSETS / f"textures/item/{name}_glowmask.png", shine)


def save_shot(gun, name, bones, detail=1, size=32):
    """A small model that isn't the gun (`GunModel`, `ModelShotRenderer`). Its middle is the origin, its front looks to -Z. Bones hang on "root"."""
    geo, img, shine = build(f"{gun}.{name}", bones, {}, size, detail, False)
    write(ASSETS / f"geo/gun/{gun}/{name}.geo.json", geo)
    picture(ASSETS / f"textures/gun/{gun}/{name}.png", img)
    if shine.getbbox():
        picture(ASSETS / f"textures/gun/{gun}/{name}_glow.png", shine)


def save_sprite(gun, name, frames):
    """A picture for `GunSprite`: square images, played one after the other. `gun` may be "kit"."""
    side = frames[0].width
    strip = Image.new("RGBA", (side, side * len(frames)), (0, 0, 0, 0))
    for i, frame in enumerate(frames):
        strip.paste(frame, (0, i * side))
    picture(ASSETS / f"textures/gun/{gun}/{name}.png", strip)


def letters(rows, colours):
    """An image from a pixel drawing: a space or a dot is clear."""
    img = Image.new("RGBA", (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, line in enumerate(rows):
        for x, letter in enumerate(line):
            if letter not in " .":
                img.putpixel((x, y), shade(colours[letter], 1))
    return img


# --- The first guns' flat colours and letters ----------------------------------------------------------------------------

YELLOW, LIGHT, AMBER, BEAK, TILE = (255, 214, 58), (255, 232, 118), (226, 168, 34), (238, 122, 42), (188, 226, 232)
PLASTIC, PUTTY, PINK, INK, BRASS = (206, 200, 184), (168, 161, 146), (240, 96, 96), (30, 34, 40), (222, 166, 60)
RED, CREAM, BARREL, JAR, PEA, HUSK = (206, 58, 44), (244, 232, 204), (74, 86, 104), (204, 228, 226), (118, 190, 62), (168, 222, 98)
BLUE, BOX, TAPE, STEEL = (36, 92, 190), (176, 132, 84), (222, 200, 150), (92, 100, 110)
L = {"T": TEAL, "D": DARK, "G": GREY, "W": WHITE, "Y": YELLOW, "l": LIGHT, "a": AMBER, "O": BEAK, "P": PINK, "k": INK, "p": PUTTY, "s": SCREEN, "B": BRASS,
     "R": RED, "C": CREAM, "b": BARREL, "e": PEA, "h": HUSK, "r": (150, 38, 30), "U": BLUE, "x": BOX, "t": TAPE, "S": STEEL}
GRIP = ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], DARK, -0.02)])

# --- Shapes ---------------------------------------------------------------------------------------------------------

def disc(name, y, r, z, d, colour, grow=0.0):
    """A short round piece along the barrel, of three boxes. `r` is a whole number from 2 up."""
    half, most = max(1, r // 2), r - 1
    return [(name + "_wide", [-r, y - half, z], [2 * r, 2 * half, d], colour, grow), (name + "_high", [-half, y - r, z], [2 * half, 2 * r, d], colour, grow + 0.02),
            (name + "_core", [-most, y - most, z], [2 * most, 2 * most, d], colour, grow + 0.04)]


def around(parent, middle, z, names, first, cubes):
    """The same cubes several times round a middle, each a bone of its own."""
    return {n: (parent, [0, middle, z], [0, 0, first + i * 360 / len(names)], cubes(i)) for i, n in enumerate(names)}


# --- Movement ----------------------------------------------------------------------------------------------------------


def sockets(muzzle_y, muzzle_z, top):
    return {"attachment_optic": ("gun", [0, top, -3]), "attachment_muzzle": ("gun", [0, muzzle_y, muzzle_z]), "attachment_bayonet": ("gun", [0, 2, muzzle_z + 3])}


def equip(arms):
    return {"animation_length": 0.5, "bones": {**arms, "root": {
        "rotation": keys({0: [50, -20, 0], 0.35: [-4, 0, 0], 0.5: [0, 0, 0]}),
        "position": keys({0: [2, -12, 4], 0.35: [0, 0.5, 0], 0.5: [0, 0, 0]})}}}


def fire(arms, length, up, back, **more):
    return {"animation_length": length, "bones": {**arms, "root": {
        "rotation": keys({0: [0, 0, 0], round(length * 0.2, 3): [up, 0, 0], length: [0, 0, 0]}),
        "position": keys({0: [0, 0, 0], round(length * 0.2, 3): [0, 0, back], length: [0, 0, 0]})}, **more}}


def reload(length, left, down, mag_off, roll):
    """The left hand takes the magazine out, comes back with a full one and pushes it in. `length` is the gun's reload time."""
    at = lambda f: round(length * f, 3)
    grab = [-80, 20, 60]
    return {"animation_length": length, "bones": {
        "right_arm": static(RIGHT),
        "left_arm": {"rotation": keys({0: left["rotation"], at(.17): grab, at(.73): grab, at(.93): left["rotation"]}),
                     "position": keys({0: left["position"], at(.17): down, at(.33): [2, -16, 0], at(.5): [2, -16, 0], at(.67): down, at(.73): down, at(.93): left["position"]})},
        "magazine": {"position": keys({0: [0, 0, 0], at(.2): [0, 0, 0], at(.33): mag_off, at(.5): mag_off, at(.67): [0, 0, 0]})},
        "root": {"rotation": keys({0: [0, 0, 0], at(.17): [8, 0, roll], at(.63): [8, 0, roll], at(.68): [11, 0, roll], at(.93): [0, 0, 0]}),
                 "position": keys({0: [0, 0, 0], at(.17): [0, 1, 1], at(.63): [0, 1, 1], at(.68): [0, 1.6, 1], at(.93): [0, 0, 0]})}}}


def animations(left, fired, reload_s, mag_off, idle=None, living=None, seconds=2, reloaded=None):
    """Iron's Arms plays the first four. `living` loops all the time the gun is held, for `seconds` a round (`OwnGun.moves`): bones that `idle` leaves alone. `reloaded` replaces the reload."""
    arms = {"right_arm": static(RIGHT), "left_arm": static(left)}
    return {"format_version": "1.8.0", "animations": {
        "idle": {"loop": True, **({"animation_length": 2} if idle else {}), "bones": {**arms, **(idle or {})}},
        "equip": equip(arms), "fire": fired(arms), "reload": reloaded or reload(reload_s, left, [2, -4, -6], mag_off, 18),
        **({"living": {"loop": True, "animation_length": seconds, "bones": living}} if living else {})}}


# The left hand of a pistol stays out of sight, as on Iron's Arms' six shooter.
AWAY = {"rotation": [-107.5, 0, 0], "position": [12, -8, 6]}
# For `living`: a slow hum, up and down, and a turn round the upright.
HUM = {"position": keys({0: [0, 0, 0], 1: [0, 0.12, 0], 2: [0, 0, 0]})}
TURN = {"rotation": keys({0: [0, 0, 0], 1: [0, 180, 0], 2: [0, 360, 0]}, "linear")}
