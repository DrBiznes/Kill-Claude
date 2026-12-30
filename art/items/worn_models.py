"""Builds the 3D models of passives as worn on the player's body (docs/m2b/items.md, "Worn on the body").

Run from the repo root; needs Pillow. Edit here and re-run, never the output (models/worn/*.json and
textures/item/worn.png). Only the passives listed in MODELS: one with its own art has a .bbmodel in art/items/worn/ and is not listed here.
Where a model sits on the body is not decided here but in assets/killclaude/worn/<item>.json,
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
}


def main():
    texture()
    folder = ASSETS / "models/worn"
    for name, elements in MODELS.items():
        model = {"textures": {"all": "killclaude:item/worn", "particle": "killclaude:item/worn"}, "elements": elements}
        (folder / f"{name}.json").write_text(json.dumps(model, separators=(",", ":")) + "\n")


main()
