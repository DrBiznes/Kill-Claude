"""Builds the 3D models of passives as worn on the player's body (docs/m2b/items.md, "Worn on the body").

Run from the repo root; needs Pillow. Edit here and re-run, never the output (models/worn/*.json and
textures/item/worn.png). Where a model sits on the body is not decided here but in assets/killclaude/worn/<item>.json,
which is written by hand.

    python art/items/worn_models.py

Units are player-model pixels (16 to a block), with (0, 0, 0) the point that is pinned to the body: x to the wearer's
right, y up, and -z forward. A model that lies against the body has its back on z = 0 and faces -z.
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
TILE = 16
SIZE = 128
# The letters and colours of item_sprites.py, so a worn item matches its icon. Glowing ones are drawn at full light.
MATERIALS = {
    "k": (44, 42, 40), "t": (31, 212, 192), "r": (206, 62, 58), "R": (246, 158, 142), "g": (156, 152, 144), "G": (224, 219, 208),
    "s": (94, 91, 85), "y": (236, 184, 72), "Y": (253, 235, 172), "o": (166, 108, 42), "w": (250, 249, 245), "W": (211, 201, 184),
    "b": (122, 82, 56), "B": (78, 54, 40), "l": (126, 186, 92), "L": (194, 230, 150), "e": (62, 112, 58), "c": (98, 148, 212),
    "C": (186, 214, 240), "n": (48, 72, 124), "a": (217, 119, 87), "A": (246, 186, 150), "v": (156, 116, 204), "V": (214, 190, 242),
    "u": (88, 56, 130),
}
GLOW = set("taAY")
TILES = {letter: (i % (SIZE // TILE), i // (SIZE // TILE)) for i, letter in enumerate(MATERIALS)}


def texture():
    rng = random.Random(11)
    img = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for letter, base in MATERIALS.items():
        tx, ty = TILES[letter]
        for y in range(TILE):
            for x in range(TILE):
                k = rng.choice((0.93, 1, 1, 1.05))
                img.putpixel((tx * TILE + x, ty * TILE + y), tuple(min(255, round(c * k)) for c in base) + (255,))
    img.save(ASSETS / "textures/item/worn.png")


def box(x0, y0, z0, x1, y1, z1, mat, turn=None):
    """One cuboid; turn = (axis, angle, origin). Angles: multiples of 22.5 up to 45, as the format allows."""
    unit = 16 / SIZE  # one texture pixel in the format's 0..16
    tx, ty = TILES[mat][0] * TILE, TILES[mat][1] * TILE
    w, h, d = x1 - x0, y1 - y0, z1 - z0
    assert min(w, h, d) > 0, f"inside out: {(x0, y0, z0, x1, y1, z1)}"
    faces = {}
    for face, (a, b) in {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}.items():
        u, v = tx + round(abs(x0) * 3) % 5, ty + round(abs(y0) * 3) % 5
        faces[face] = {"uv": [round(n * unit, 4) for n in (u, v, u + min(a, 11), v + min(b, 11))], "texture": "#all"}
    e = {"from": [round(n + 8, 3) for n in (x0, y0, z0)], "to": [round(n + 8, 3) for n in (x1, y1, z1)], "faces": faces}
    if turn:
        e["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": [n + 8 for n in turn[2]]}
    if mat in GLOW:
        e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return e


def pixels(rows, px, z0, z1, x=0, y=0):
    """Pixel art as solid blocks of px each, centred on (x, y), as seen by someone looking at the wearer's front."""
    width = len(rows[0])
    assert all(len(r) == width for r in rows), rows
    out = []
    for j, row in enumerate(rows):
        top = y + (len(rows) / 2 - j) * px
        i = 0
        while i < width:
            n = i
            while n < width and row[n] == row[i]:
                n += 1
            if row[i] != ".":
                # Facing the wearer, their right is on the left.
                out.append(box(x + (width / 2 - n) * px, top - px, z0, x + (width / 2 - i) * px, top, z1, row[i]))
            i = n
    return out


def band(half_x, half_z, y0, y1, thick, mat, x=0, z=0):
    """A square ring round a limb, the head or the waist; the halves are its inside."""
    a, b = half_x + thick, half_z + thick
    return [box(x - a, y0, z - b, x + a, y1, z - half_z, mat), box(x - a, y0, z + half_z, x + a, y1, z + b, mat),
            box(x - a, y0, z - half_z, x - half_x, y1, z + half_z, mat), box(x + half_x, y0, z - half_z, x + a, y1, z + half_z, mat)]


MODELS = {
    # A monitor standing on the head.
    "headroom": [
        box(-2, 0, -1.5, 2, 0.6, 1.5, "s"), box(-0.75, 0.6, -0.5, 0.75, 1.8, 0.5, "g"),
        box(-3.75, 1.6, -0.75, 3.75, 6.9, 0.75, "k"), box(-2.5, 2.4, 0.75, 2.5, 6, 1.75, "s"),
        box(-3.5, 1.85, -1, 3.5, 6.65, -0.75, "G"), box(-3, 2.75, -1.1, 3, 6.15, -1, "n"),
        box(-0.9, 3.7, -1.2, 0.9, 4.7, -1.1, "c"), box(-0.4, 4.1, -1.25, 0.4, 4.6, -1.2, "C")],
    # A lightning bolt for the outside of each boot.
    "low_latency": pixels(["...YY", "..Yy.", ".Yyy.", "Yyyyy", "..yy.", ".yy..", ".y...", "o...."], 0.8, -0.9, 0),
    # A shortcut's arrow on the outside of the left thigh.
    "shortcut": pixels(["..ttt", "...tt", "..t.t", ".t...", "t...."], 0.5, -0.35, 0),
    # A lit button on the front of the right arm.
    "turbo_button": [box(-1.1, -1.1, -0.4, 1.1, 1.1, 0, "g"), box(-0.65, -0.65, -0.95, 0.65, 0.65, -0.4, "a"), box(-0.6, -1, -0.5, 0.6, -0.8, -0.4, "y")],
    # The Tab key, as a shoulder pad.
    "autocomplete": [
        box(-2.6, 0, -2.6, 2.6, 0.9, 2.6, "k"), box(-2.35, 0.9, -2.35, 2.35, 1.9, 2.35, "g"), box(-2, 1.9, -2, 2, 2.3, 2, "w"),
        # An arrow against a bar, pointing outwards on the left shoulder.
        box(-0.6, 2.3, -0.25, 1.5, 2.45, 0.25, "k"), box(-1, 2.3, -0.6, -0.5, 2.45, 0.6, "k"), box(-0.6, 2.3, -0.9, -0.1, 2.45, 0.9, "k"),
        box(-1.6, 2.3, -1, -1.2, 2.45, 1, "k")],
    # Three pages under a clip. The top one has the red line.
    "stack_trace": [
        box(-1.1, -4.4, -0.35, 2.5, 0.3, 0, "W", ("z", 22.5, (0, 0, 0))), box(-1.8, -4.8, -0.7, 1.8, 0.1, -0.35, "w", ("z", -22.5, (0, 0, 0))),
        box(-1.9, -5, -1.05, 1.9, 0.2, -0.7, "w"), box(-1.4, -1.7, -1.15, 1.4, -1.1, -1.05, "r"), box(-0.5, -2.8, -1.15, 1.4, -2.3, -1.05, "s"),
        box(0, -3.9, -1.15, 1.4, -3.4, -1.05, "s"), box(-1, -0.4, -1.35, 1, 0.7, 0, "k"), box(-0.5, 0.7, -0.9, 0.5, 1.2, -0.3, "g")],
    # A hot chip as a backpack.
    "warm_cache": [
        box(-3, -3, -1, 3, 3, 0, "k"), box(-2.6, -2.6, -1.5, 2.6, 2.6, -1, "s"), box(-1.7, -1.7, -1.7, 1.7, 1.7, -1.5, "k"),
        box(-1.3, -1.1, -1.9, 1.3, 1.1, -1.7, "a"), box(-0.8, -0.5, -2, 0.8, 0.5, -1.9, "Y")]
        + [box(s * 3.35 - 0.35, y, -0.8, s * 3.35 + 0.35, y + 0.7, -0.2, "g") for s in (-1, 1) for y in (-2.4, -0.35, 1.7)]
        + pixels(["...a....", ".a.a..a.", ".aaAa.aa", "aaAAaaAa", "aAYYAAAa"], 0.7, -1.4, -0.3, y=4.75),
    # An hourglass on the hip.
    "lazy_loading": [
        box(-1.8, 1.9, -2.6, 1.8, 2.7, 0, "b"), box(-1.8, -2.7, -2.6, 1.8, -1.9, 0, "b"),
        box(-1.2, 0.7, -2, 1.2, 1.9, -0.6, "C"), box(-0.8, 0.2, -1.8, 0.8, 0.7, -0.8, "C"), box(-0.35, -0.3, -1.55, 0.35, 0.2, -1.05, "Y"),
        box(-0.8, -0.8, -1.8, 0.8, -0.3, -0.8, "C"), box(-1.2, -1.9, -2, 1.2, -0.8, -0.6, "y")]
        + [box(x - 0.2, -1.9, z - 0.2, x + 0.2, 1.9, z + 0.2, "B") for x in (-1.5, 1.5) for z in (-2.3, -0.3)],
    # A dial as a belt buckle, with its belt.
    "fine_tune": band(4.3, 2.3, -0.65, 0.65, 0.3, "B", z=2.6) + [
        box(-1.3, -2.2, -0.7, 1.3, 2.2, 0, "g"), box(-2.2, -1.3, -0.7, 2.2, 1.3, 0, "g"), box(-1.8, -1.8, -0.65, 1.8, 1.8, 0, "G"),
        box(-1.4, -1.4, -0.85, 1.4, 1.4, -0.65, "s"), box(-0.25, -0.3, -1, 0.25, 1.7, -0.85, "t", ("z", -45, (0, 0, 0))),
        box(-0.4, -0.4, -1.1, 0.4, 0.4, -0.95, "G")],
    # Two plates that don't touch, with a cloud between them.
    "air_gap": [
        box(-2.5, 0, -2.5, 2.5, 0.7, 2.5, "s"), box(-2.2, 0.7, -2.2, 2.2, 0.9, 2.2, "G"),
        box(-1.5, 1.4, -1.1, 1.5, 2.2, 1.1, "w"), box(-0.8, 1.3, -1.6, 1, 2.4, 1.5, "w"),
        box(-2.2, 2.9, -2.2, 2.2, 3.1, 2.2, "g"), box(-2.5, 3.1, -2.5, 2.5, 3.8, 2.5, "G")],
    # A slope on each toe.
    "gradient_descent": [
        box(-2.4, 0, -0.9, 2.4, 3.6, 0, "v"), box(-2.4, 0, -1.8, 2.4, 2.7, -0.9, "v"), box(-2.4, 0, -2.7, 2.4, 1.8, -1.8, "v"),
        box(-2.4, 0, -3.6, 2.4, 0.9, -2.7, "u"), box(-2.4, 3.6, -0.9, 2.4, 3.8, 0, "V"), box(-2.4, 2.7, -1.8, 2.4, 2.9, -0.9, "V"),
        box(-2.4, 1.8, -2.7, 2.4, 2, -1.8, "V"), box(-0.5, 2, -2.85, 0.5, 2.7, -1.75, "t"), box(-0.5, 0.9, -3.75, 0.5, 1.8, -2.65, "t")],
    # The arrow round a cartridge.
    "retry": pixels(["..LLLL..l", ".LllllLll", "Ll...llll", "l..Y.....", "l..y.....", "l..y...l.", "ll....le.", ".elllle..", "..eeee..."], 0.62, -0.8, 0),
    # A crosshair over one eye, on a strap round the head.
    "zero_shot": pixels(["....G....", "..ggGgg..", ".g.....g.", ".g.....g.", "GG..r..GG", ".g.....g.", ".g.....g.", "..ggGgg..", "....G...."], 0.5, -0.7, 0)
        + band(4.55, 4.55, -0.45, 0.45, 0.2, "k", x=-2, z=4.75)[1:] + [box(-6.75, -0.45, 0, -1.1, 0.45, 0.2, "k"), box(1.1, -0.45, 0, 2.75, 0.45, 0.2, "k")],
    # A tail that curls round into an arrowhead: it calls itself. Down from the belt, out, and back up.
    "tail_call": [
        box(-1.1, -1.1, -0.5, 1.1, 1.1, 0, "k"), box(-0.8, -1.6, -1.8, 0.8, 0, -0.5, "e"),
        box(-0.8, -3.4, -2.8, 0.8, -1.2, -1.4, "l"), box(-0.75, -4.8, -4.4, 0.75, -3.2, -2.2, "l"), box(-0.7, -5, -6.4, 0.7, -3.6, -4.4, "l"),
        box(-0.65, -4.4, -7.6, 0.65, -2.4, -6.2, "l"), box(-0.6, -2.4, -7.8, 0.6, -0.4, -6.6, "L"),
        box(-1.8, -0.4, -7.8, 1.8, 0.4, -6.6, "t"), box(-1.2, 0.4, -7.7, 1.2, 1.2, -6.7, "t"), box(-0.6, 1.2, -7.6, 0.6, 2, -6.8, "t")],
    # An orb that floats beside the head, all eye. Its shots leave from here (items/AttentionHead.orb).
    "attention_head": [
        box(-1.9, -1.9, -1.9, 1.9, 1.9, 1.9, "G"), box(-1.3, -1.3, -2.4, 1.3, 1.3, 2.4, "s"), box(-2.4, -1.3, -1.3, 2.4, 1.3, 1.3, "s"),
        box(-1.3, -2.4, -1.3, 1.3, 2.4, 1.3, "s"), box(-0.95, -0.95, -2.7, 0.95, 0.95, -2.4, "k"), box(-0.6, -0.6, -2.9, 0.6, 0.6, -2.7, "t"),
        box(-0.6, -0.6, 2.4, 0.6, 0.6, 2.6, "t"), box(2.4, -0.6, -0.6, 2.6, 0.6, 0.6, "t"), box(-2.6, -0.6, -0.6, -2.4, 0.6, 0.6, "t"),
        box(-0.2, 2.4, -0.2, 0.2, 3.5, 0.2, "g"), box(-0.4, 3.5, -0.4, 0.4, 4.2, 0.4, "t")],
    # A bracer round the upper arm. Red goes in at the top, teal comes out at the bottom.
    "backprop": band(2.15, 2.15, -1.7, 1.7, 0.35, "k") + band(2.5, 2.5, -1.95, -1.5, 0.2, "g") + band(2.5, 2.5, 1.5, 1.95, 0.2, "g")
        + pixels(["..rr..", "..rr..", "t....t", "tt..tt", ".tttt.", "..tt.."], 0.55, -2.95, -2.5),
    # A pocket on the belt, beside the buckle.
    "swap_space": [
        box(-1, -1.5, -1.3, 1, 1.1, 0, "b"), box(-1.15, 0.4, -1.5, 1.15, 1.4, 0, "B"), box(-0.3, -0.1, -1.6, 0.3, 0.6, -1.4, "y"),
        box(-0.7, -0.75, -1.4, 0.7, -0.45, -1.3, "t"), box(-0.7, -1.2, -1.4, 0.7, -0.9, -1.3, "a")],
    # A small magnifying glass on the thigh.
    "close_reading": [box(-0.9, -0.2, -0.5, 0.9, 1.6, 0, "k"), box(-0.6, 0.1, -0.6, 0.6, 1.3, -0.5, "C"), box(-0.2, -1.8, -0.4, 0.2, -0.2, 0, "b")],
    # Three bullets in loops on the back of the thigh.
    "bullet_points": [box(-1.6, -0.3, -0.3, 1.6, 0.3, 0, "B")] + [box(x - 0.3, -0.8, -0.8, x + 0.3, 0.9, -0.2, "y") for x in (-1, 0, 1)],
    # A ticked box on the back of the other thigh.
    "spell_check": [box(-1, -1, -0.3, 1, 1, 0, "w"), box(-1.1, -1.1, -0.2, 1.1, 1.1, -0.1, "k")] + pixels(["...v", "v.v.", ".v.."], 0.4, -0.45, -0.3),
    # A rolled map on the belt, on the other side of the buckle, with its ribbon.
    "site_map": [
        box(-0.7, -1.9, -1.4, 0.7, 1.9, 0, "w"), box(-0.5, -2.1, -1.2, 0.5, 2.1, -0.2, "W"), box(-0.8, -0.3, -1.5, 0.8, 0.3, 0, "a")],
    # A little table strapped to the thigh, with an arrow under it: this is going down.
    "drop_table": band(2.15, 2.15, -0.4, 0.3, 0.3, "k", z=2.3) + [
        box(-1.9, 0.6, -2.3, 1.9, 1.3, 0, "o"), box(-1.9, 1.3, -2.3, 1.9, 1.5, 0, "b"), box(-1.8, -1.9, -2.2, -1.2, 0.6, -1.6, "B"), box(1.2, -1.9, -2.2, 1.8, 0.6, -1.6, "B"),
        box(-1.8, -1.9, -0.6, -1.2, 0.6, 0, "B"), box(1.2, -1.9, -0.6, 1.8, 0.6, 0, "B")] + pixels([".tt.", ".tt.", "tttt", ".tt."], 0.5, -1.4, -0.9, y=-0.5),
    # A spring on each knee, with a pad to push off with.
    "bounce_buffer": band(2.15, 2.15, -0.5, 0.5, 0.25, "k", z=2.3) + [
        box(-1.3, -1.3, -0.4, 1.3, 1.3, 0, "s"), box(-0.8, -0.8, -0.8, 0.8, 0.8, -0.4, "y"), box(-1, -1, -1.2, 1, 1, -0.8, "o"), box(-0.8, -0.8, -1.6, 0.8, 0.8, -1.2, "y"),
        box(-1.5, -1.5, -2.1, 1.5, 1.5, -1.6, "g"), box(-0.7, -0.7, -2.25, 0.7, 0.7, -2.1, "t")],
    # Wings on the heels. They stand out behind, so the back is z = 0 and they grow towards +z.
    "skip_connection": band(2.15, 2.15, -0.5, 0.4, 0.25, "a", z=-2.3) + [
        box(s * 1 - 0.25, y, 0.2, s * 1 + 0.25, y + 0.75, 0.2 + deep, m) for s in (-1, 1)
        for y, deep, m in ((-0.4, 1.6, "a"), (0.35, 2.6, "A"), (1.1, 3.6, "w"), (1.85, 2.4, "w"))],
    # A first-aid pouch on the hip, with a small heart on it for the friend.
    "backport": [
        box(-1.9, -1.7, -1.5, 1.9, 1.5, 0, "w"), box(-2, 0.5, -1.7, 2, 1.7, 0, "W"), box(-0.3, 0.1, -1.9, 0.3, 0.7, -1.7, "y")]
        + pixels(["rr.rr", "rRrrr", ".rrr.", "..r.."], 0.4, -1.75, -1.5, y=-1.6),
    # A loading ring with a cross in it, on the chest.
    "hot_reload": pixels(["..aaaa.a", ".aa..aaa", "aa....aa", "a..ww..a", "a..ww..a", "aa....aa", ".aa..aa.", "..aaaa.."], 0.5, -0.6, 0),
    # A pocket watch on the belt.
    "rollback": pixels(["..ggg..", ".gwwwg.", "gwwkwwg", "gwwkwwg", "gwwkkkg", ".gwwwg.", "..ggg.."], 0.55, -0.8, 0)
        + [box(-0.4, 1.9, -0.6, 0.4, 2.8, 0, "y"), box(-0.2, 2.8, -0.4, 0.2, 4.2, 0, "y")],
    # Rings are worn round the whole hand: a finger is less than a pixel.
    "checksum_ring": band(2.3, 2.3, -0.4, 0.4, 0.35, "G") + [
        box(-0.9, -0.7, -3, 0.9, 0.7, -2.6, "g"), box(-0.65, -0.5, -3.5, 0.65, 0.5, -3, "c"), box(-0.35, 0, -3.6, 0.35, 0.4, -3.5, "C")],
    "rate_limit_bracelet": band(2.3, 2.3, -0.7, 0.7, 0.45, "y") + band(2.3, 2.3, 0.7, 0.9, 0.3, "Y") + [
        box(-1, -0.6, -3.1, 1, 0.6, -2.7, "r"), box(-0.7, 0, -3.2, 0, 0.4, -3.1, "R")],
    # Hangs from the neck: the pinned point is the top of the chest.
    "heartbeat_pendant": [
        box(-0.25, 0, -0.35, 0.25, 4.6, 0, "g", ("z", 45, (0, 0, 0))), box(-0.25, 0, -0.35, 0.25, 4.6, 0, "g", ("z", -45, (0, 0, 0))),
        box(-0.5, -0.5, -0.5, 0.5, 0.4, 0, "y")]
        + pixels([".rr.rr.", "rRrrrrr", "rRrrrrr", ".rrrrr.", "..rrr..", "...r..."], 0.62, -1, 0, y=-2.1),
    # A warning sign that floats beside the head, across from the Attention Head.
    "cascading_failure": pixels([".....y.....", "....yYy....", "....yky....", "...yYkYy...", "...yYkYy...", "..yYYkYYy..", "..yYYYYYy..", ".yYYYkYYYy.", "yyyyyyyyyyy"], 0.55, -0.4, 0.4)
        + [box(-0.35, 3.2, -0.35, 0.35, 3.9, 0.35, "r"), box(-3, -3.6, -0.3, -2.4, -3, 0.3, "a"), box(2, -3.9, -0.3, 2.6, -3.3, 0.3, "a")],
    # An earring.
    "rounding_ring": pixels([".g.", "yyy", "y.y", "y.y", "yyy"], 0.55, -0.6, 0) + [box(-0.3, -2, -0.5, 0.3, -1.4, -0.1, "t")],
    # An umbrella pinned to the chest.
    "grace_period": pixels(["..ttt..", ".ttttt.", "ttttttt", "t..G..t", "...G...", ".b.G...", ".bbb..."], 0.42, -0.6, 0),
    # A brick band with a flame that stands on it.
    "firewall_bracelet": band(2.3, 2.3, -0.9, 0.9, 0.45, "o") + band(2.3, 2.3, -0.15, 0.15, 0.55, "W")
        + pixels(["..a..", ".aa.a", ".aAaa", "aAYAa", "aYYYa", ".aYa."], 0.5, -3.3, -2.8, y=0.6),
    # A steel band round the ankle; the bars on it get shorter.
    "backoff_anklet": band(2.15, 2.15, -0.8, 0.8, 0.35, "g") + band(2.15, 2.15, -1, -0.7, 0.5, "t")
        + pixels(["r....", "r....", "r.r..", "r.r.r"], 0.6, -2.9, -2.5, y=0.6),
    # A switch box on the wrist, its red lever down.
    "circuit_breaker": band(2.3, 2.3, -0.5, 0.5, 0.35, "k") + [
        box(-1.5, -1.8, -3.3, 1.5, 1.8, -2.6, "G"), box(-0.8, -1.3, -3.4, 0.8, 1.3, -3.3, "k"), box(-0.55, -1.2, -4, 0.55, -0.2, -3.4, "r"),
        box(-0.25, 0.4, -3.5, 0.25, 0.9, -3.4, "t")],
    # A chain at the collar with two gems, one out and one on.
    "failover_necklace": band(2.7, 1.9, -0.3, 0.3, 0.35, "y", z=2.2) + [
        box(0.1, -1.7, -0.6, 1.7, -0.3, 0, "s"), box(0.4, -1.4, -0.75, 1.4, -0.6, -0.6, "k"),
        box(-1.7, -1.9, -0.7, -0.1, -0.3, 0, "y"), box(-1.45, -1.65, -0.95, -0.35, -0.55, -0.7, "t")],
    # A four-leafed clover behind the right ear.
    "lucky_seed": [box(-0.25, -1.6, -0.25, 0.25, 2, 0.25, "e"), box(-0.6, -2.2, -0.6, 0.6, -1.2, 0.6, "y")]
        + pixels(["ll.ll", "lLlLl", ".lel.", "lLlLl", "ll.ll"], 0.75, -0.3, 0.3, y=3),
    # A memory chip strapped to the thigh, leaking.
    "memory_leak": band(2.15, 2.15, -0.3, 0.3, 0.25, "k", z=2.3) + [
        box(-1.8, -1.1, -0.7, 1.8, 1.3, 0, "k"), box(-1.4, -0.7, -0.95, 1.4, 0.9, -0.7, "s"), box(-0.9, -0.1, -1.05, 0.9, 0.3, -0.95, "r"),
        box(-0.35, -2.4, -0.8, 0.35, -0.7, -0.3, "r"), box(-0.55, -3.2, -0.95, 0.55, -2.2, -0.15, "r")]
        + [box(x - 0.2, 1.3, -0.5, x + 0.2, 1.7, -0.1, "g") for x in (-1.2, -0.4, 0.4, 1.2)],
    # A gauge pinned to the chest, its needle near the top.
    "high_confidence": [box(-1.7, -1, -0.5, 1.7, 1, 0, "w"), box(-1.2, 1, -0.5, 1.2, 1.5, 0, "w"), box(-1.9, -1.4, -0.6, 1.9, -0.9, 0, "s"),
        box(-1.75, -0.4, -0.6, -1.3, 0.7, -0.5, "r"), box(-1.1, 1, -0.6, 0.1, 1.4, -0.5, "y"), box(0.5, 0.9, -0.6, 1.1, 1.35, -0.5, "l"),
        box(-0.15, -0.8, -0.75, 0.15, 1, -0.5, "t", ("z", -45, (0, -0.8, 0)))],
    # A plus between two arrows that chase each other, on the shin.
    "positive_feedback": pixels([".ttttt.", ".t...tt", "...w..t", "a.www.t", "a..w...", "aa...a.", ".aaaaa."], 0.5, -0.5, 0),
    # Two exhausts on the lower back. Out behind is +z.
    "burn_rate": [box(-0.8, -0.8, 0, 0.8, 0.8, 1.8, "s"), box(-0.95, -0.95, 1.2, 0.95, 0.95, 1.6, "k"), box(-0.6, -0.6, 1.8, 0.6, 0.6, 2.8, "a"),
        box(-0.4, -0.2, 2.8, 0.4, 0.8, 3.8, "A"), box(-0.2, 0.3, 3.8, 0.2, 0.9, 4.6, "Y")],
    # Three thoughts behind the head, each bigger than the one before.
    "chain_of_thought": [box(-0.6, 0, -0.6, 0.6, 1.1, 0.6, "w"), box(0.4, 2, 0.4, 2.2, 3.6, 2.2, "w"), box(1.4, 4.7, 1, 5, 7.2, 3.6, "w"), box(2, 4.3, 1.3, 4.4, 7.6, 3.3, "w"),
        box(0.1, 1, 0, 0.6, 2.1, 0.5, "t"), box(1.7, 3.5, 1.4, 2.2, 4.8, 1.9, "t"), box(2.4, 5.7, 0.8, 2.8, 6.1, 1, "t"), box(3.1, 5.7, 0.8, 3.5, 6.1, 1, "t"), box(3.8, 5.7, 0.8, 4.2, 6.1, 1, "t")],
    # A hook on the back of the thigh, hung from a bit of web.
    "webhook": pixels(["G.G.G", ".GGG.", "..t..", "..t..", "..t.t", "t.t..", "ttt.."], 0.6, -0.7, -0.1),
    # The bug itself, on the back of the head.
    "bug_report": [box(-1.1, -1.6, -0.9, 1.1, 1.2, 0, "r"), box(-0.1, -1.6, -1, 0.1, 1.2, -0.9, "k"), box(-0.7, 1.2, -0.7, 0.7, 2, 0, "k"),
        box(-0.8, -0.6, -1, -0.4, 0, -0.9, "k"), box(0.4, 0.3, -1, 0.8, 0.8, -0.9, "k")]
        + [box(min(s * 1.1, s * 1.9), y, -0.4, max(s * 1.1, s * 1.9), y + 0.25, -0.1, "k") for s in (-1, 1) for y in (-1.1, -0.2, 0.7)]
        + [box(s * 0.5 - 0.1, 2, -0.5, s * 0.5 + 0.1, 2.8, -0.3, "k") for s in (-1, 1)],
    # A cracked core on the shin.
    "segfault": [box(-1.6, -1.6, -0.6, 1.6, 1.6, 0, "k"), box(-1.2, -1.2, -0.85, 1.2, 1.2, -0.6, "s")]
        + pixels(["..R.", ".rR.", ".Rr.", "..r.", ".r..", ".r.."], 0.55, -1, -0.8, y=-0.2),
    # A seedling in a pot, on the shoulder.
    "pretraining": [box(-1.1, 0, -1.1, 1.1, 1.8, 1.1, "a"), box(-1.4, 1.8, -1.4, 1.4, 2.4, 1.4, "A"), box(-0.2, 2.4, -0.2, 0.2, 4, 0.2, "e"),
        box(0.2, 3.6, -0.5, 1.8, 4, 0.5, "l"), box(-1.8, 3.2, -0.5, -0.2, 3.6, 0.5, "L")],
    # A toy bucket on the hip, heaped.
    "overfitting": [box(-1.2, -1.6, -2.4, 1.2, 0.8, 0, "c"), box(-1.5, 0.8, -2.7, 1.5, 1.3, 0.3, "n"), box(-1, 1.3, -2.2, 1, 2.1, -0.2, "y"), box(-0.5, 2.1, -1.7, 0.5, 2.7, -0.7, "Y")],
    # A dumbbell across the small of the back. Out behind is +z.
    "frozen_weights": [box(-2.6, -0.3, 0.7, 2.6, 0.3, 1.3, "g"), box(-3.4, -1.3, 0, -1.8, 1.3, 2, "C"), box(1.8, -1.3, 0, 3.4, 1.3, 2, "C")],
    # A folded sheet tucked in at the hip, four colours ticked on it.
    "regularization": [box(-1.5, -1.8, -0.4, 1.5, 1.8, 0, "w"), box(0.7, 1, -0.6, 1.5, 1.8, -0.4, "W")]
        + [box(-1.1, y, -0.5, -0.5, y + 0.5, -0.4, m) for y, m in ((1, "r"), (0.1, "c"), (-0.8, "l"), (-1.7, "y"))],
    # A jar of coins on the hip.
    "token_limit": [box(-1.1, -1.6, -2.2, 1.1, 0.6, 0, "y"), box(-1.2, 0.6, -2.3, 1.2, 0.8, 0.1, "r"), box(-1.1, 0.8, -2.2, 1.1, 1.4, 0, "C"), box(-0.8, 1.4, -1.9, 0.8, 2, -0.3, "b")],
    # Three bolts that wait behind the back.
    "orphan_process": [box(x - w, y - h, z - w, x + w, y + h, z + w, m) for x, y, z in ((-6.5, 1, 0), (6.5, 1, 0), (0, -5, 1.5)) for w, h, m in ((0.4, 1.7, "t"), (0.65, 0.8, "Y"))],
    # A ring round each boot, one with a fire on it and one with a crystal.
    "warm_boot_band": band(2.2, 2.2, -0.5, 0.5, 0.35, "y") + [box(2.55, -0.7, -0.8, 3, 0.7, 0.8, "o")]
        + [box(2.65, 0.7, -0.7, 3, 1.5, 0.1, "a"), box(2.65, 0.7, 0.1, 3, 2.1, 0.6, "a"), box(3, -0.4, -0.4, 3.15, 0.6, 0.4, "Y")],
    "cold_boot_band": band(2.2, 2.2, -0.5, 0.5, 0.35, "G") + [box(-3, -0.7, -0.8, -2.55, 0.7, 0.8, "g"),
        box(-3.3, -0.3, -0.6, -2.9, 0.6, 0.6, "c"), box(-3.2, 0.6, -0.4, -2.8, 1.6, 0.4, "C"), box(-3.1, 1.6, -0.2, -2.8, 2.1, 0.2, "w")],
    # Three rockets that spread behind the head.
    "fan_out": [box(-1.6, -0.4, -0.6, 1.6, 1.4, 0.6, "s"), box(-1, 0, -0.7, 1, 0.8, 0.7, "a")]
        + [box(-w, y0, -w, w, y1, w, m, ("z", turn, (0, 0, 0))) for turn in (-45, 0, 45)
           for w, y0, y1, m in ((0.55, 3, 8.6, "g"), (0.75, 7, 8, "t"), (0.35, 8.6, 9.6, "t"), (0.8, 3, 4, "s"))],
    # A coil that floats at the side, its ball lit.
    "broadcast_storm": [box(-1.6, -3.2, -1.6, 1.6, -2.4, 1.6, "s"), box(-0.7, -2.4, -0.7, 0.7, 2, 0.7, "k")]
        + [box(-1.1, y, -1.1, 1.1, y + 0.5, 1.1, "a") for y in (-2, -1, 0, 1)]
        + [box(-1.5, 2, -1.5, 1.5, 3.6, 1.5, "G"), box(-1.1, 1.7, -1.1, 1.1, 3.9, 1.1, "t"), box(-1.8, 2.5, -0.5, 1.8, 3.1, 0.5, "t"), box(-0.5, 2.5, -1.8, 0.5, 3.1, 1.8, "t")],
    # A round bomb on the chest, its fuse lit.
    "blast_radius": [box(-1.2, -1.2, -1.9, 1.2, 1.2, 0, "k"), box(-0.8, -1.5, -1.6, 0.8, 1.5, -0.2, "k"), box(-1.5, -0.8, -1.6, 1.5, 0.8, -0.2, "k"),
        box(-0.4, 1.5, -1.3, 0.4, 1.8, -0.5, "g"), box(-0.15, 1.8, -1, 0.15, 2.4, -0.7, "b"), box(-0.35, 2.4, -1.2, 0.35, 3, -0.5, "a"), box(0.3, 0.3, -2, 0.8, 0.8, -1.8, "G")],
    # A red lens over the other eye.
    "critical_path": pixels([".kkk.", "krrrk", "krRrk", "krrrk", ".kkk."], 0.55, -0.7, 0) + [box(-0.3, -0.3, -1.3, 0.3, 0.3, -0.7, "r")],
    # Two cherries that hang over one ear.
    "cherry_pick": [box(-0.9, 1.6, -0.3, 0.9, 2, 0.6, "l"), box(-0.15, -0.2, -1, 0.15, 1.7, -0.7, "e"), box(-0.15, -0.9, 0.8, 0.15, 1.7, 1.1, "e"),
        box(-0.8, -1.8, -1.7, 0.8, -0.2, -0.1, "r"), box(-0.8, -2.5, 0.2, 0.8, -0.9, 1.8, "r"), box(-0.95, -0.9, -1.4, -0.8, -0.5, -1, "R"), box(-0.95, -1.6, 0.5, -0.8, -1.2, 0.9, "R")],
}


def main():
    texture()
    folder = ASSETS / "models/worn"
    for name, elements in MODELS.items():
        model = {"textures": {"all": "killclaude:item/worn", "particle": "killclaude:item/worn"}, "elements": elements}
        (folder / f"{name}.json").write_text(json.dumps(model, separators=(",", ":")) + "\n")


main()
