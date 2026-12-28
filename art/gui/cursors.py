"""Draws our mouse cursors (docs/HUD_AND_UI.md §6b) and the resource pack they are in, which Minecraft Cursor reads.

Drawn on a 16 x 16 grid and saved at twice that, because a cursor is shown in the screen's own pixels. The outline is added
here, so a drawing is only the inside. Run from the repo root; needs Pillow. Edit here, never the PNGs.

    python art/gui/cursors.py
"""
import json
from pathlib import Path

from PIL import Image

PACK = Path("src/main/resources/resourcepacks/cursors")
OUT = PACK / "assets/minecraft-cursor"
SIZE, ZOOM = 16, 2


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# The same colours as ui_sprites.py.
SLATE = rgb("1F1E1D")
COLOURS = {"I": rgb("FAF9F5"), "O": rgb("E3DACC"), "o": rgb("C9BFAE"), "C": rgb("D97757"), "L": rgb("F0A283"), "D": rgb("A64F36"), "R": rgb("E5484D")}

ARROW = """
I
II
III
IIII
IIIII
IIIIII
IIIIIII
IIIIOO
IIOCC
Io.CC
o...CC
....CC
"""
HAND = """
...II
...II
...II
...II
...IIoII
...IIoIIoI
II.IIoIIoIO
III.IIIIIIO
.IIIIIIIIOO
..IIIIIIIOO
...IIIIIOO
...CCCCCD
...CCCCCD
"""
FIST = """
...II.II
...IIoIIoI
...IIoIIoIO
.IIIIIIIIIO
.IIIIIIIIOO
..IIIIIIIOO
...IIIIIOO
...CCCCCD
...CCCCCD
"""
BEAM = """
III.III
...I
...I
...I
...C
...C
...C
...I
...I
...I
OOO.OOO
"""
CROSS = """
.....I
.....I
.....I
.....I

IIII.C.OOOO

.....O
.....O
.....O
.....O
"""
SIDEWAYS = """
...I.....O
..II.....OO
.IIICCCCCOOO
..II.....OO
...I.....O
"""
SLANTED = """
IIIII
IIII
III
II.C
I...C...O
.....C.OO
......OOO
.....OOOO
....OOOOO
"""
UP_BADGE = """
..C
.CCC
CCCCC
..C
..C
"""
NO_BADGE = """
RR.RR
RRRRR
.RRR
RRRRR
RR.RR
"""


def draw(img, text, x=1, y=1):
    for j, row in enumerate(text.strip("\n").split("\n")):
        for i, ch in enumerate(row):
            if ch in COLOURS:
                img.putpixel((x + i, y + j), COLOURS[ch])
    return img


def blank():
    return Image.new("RGBA", (SIZE, SIZE))


def outlined(img):
    out = img.copy()
    for y in range(SIZE):
        for x in range(SIZE):
            if img.getpixel((x, y))[3]:
                continue
            near = [(x + i, y + j) for i in (-1, 0, 1) for j in (-1, 0, 1) if 0 <= x + i < SIZE and 0 <= y + j < SIZE]
            if any(img.getpixel(p)[3] for p in near):
                out.putpixel((x, y), SLATE)
    return out


def finished(img):
    return outlined(img).resize((SIZE * ZOOM, SIZE * ZOOM), Image.NEAREST)


def spark(step):
    """A spark whose bright ray goes round."""
    img = blank()
    rays = [(0, -1), (1, -1), (1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1)]
    for n, (dx, dy) in enumerate(rays):
        behind = (step - n) % len(rays)
        colour = COLOURS["ILC"[behind] if behind < 3 else "D" if behind > 5 else "C"]
        for r in range(1, 5 if dx and dy else 7):
            img.putpixel((7 + dx * r, 7 + dy * r), colour)
    img.putpixel((7, 7), COLOURS["I"])
    return img


def badge(text):
    img = outlined(draw(blank(), ARROW))
    mark = outlined(draw(blank(), text, 10, 10))
    img.alpha_composite(mark)
    return img.resize((SIZE * ZOOM, SIZE * ZOOM), Image.NEAREST)


side = draw(blank(), SIDEWAYS)
slant = draw(blank(), SLANTED)
frames = [finished(spark(step)) for step in range(8)]
busy = Image.new("RGBA", (SIZE * ZOOM, SIZE * ZOOM * len(frames)))
for n, frame in enumerate(frames):
    busy.paste(frame, (0, n * SIZE * ZOOM))

# Name: the picture, and the grid square that does the pointing.
CURSORS = {
    "default": (finished(draw(blank(), ARROW)), (1, 1)),
    "pointer": (finished(draw(blank(), HAND)), (4, 1)),
    "grabbing": (finished(draw(blank(), FIST)), (6, 2)),
    "text": (finished(draw(blank(), BEAM)), (4, 6)),
    "busy": (busy, (7, 7)),
    "shift": (badge(UP_BADGE), (1, 1)),
    "not_allowed": (badge(NO_BADGE), (1, 1)),
    "crosshair": (finished(draw(blank(), CROSS)), (6, 6)),
    "resize_ew": (finished(side), (7, 3)),
    "resize_ns": (finished(side.transpose(Image.ROTATE_90)), (3, 8)),
    "resize_nwse": (finished(slant), (5, 5)),
    "resize_nesw": (finished(slant.transpose(Image.FLIP_LEFT_RIGHT)), (10, 5)),
}

textures = OUT / "textures/cursors"
textures.mkdir(parents=True, exist_ok=True)
(OUT / "atlases").mkdir(parents=True, exist_ok=True)
for name, (img, _) in CURSORS.items():
    img.save(textures / f"{name}.png")
(textures / "busy.png.mcmeta").write_text(json.dumps({"frametime": 2}) + "\n")
settings = {name: {"xhot": x * ZOOM, "yhot": y * ZOOM} for name, (_, (x, y)) in CURSORS.items()}
(OUT / "atlases/cursors.json").write_text(json.dumps({"settings": settings}, indent=2) + "\n")
(PACK / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 34, "description": {"translate": "pack.killclaude.cursors.description"}}}, indent=2) + "\n")
CURSORS["default"][0].resize((64, 64), Image.NEAREST).save(PACK / "pack.png")
