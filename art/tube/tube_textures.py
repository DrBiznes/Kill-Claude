"""Paints the mail tubes' two textures (docs/HUB.md §3): the glass, and the sheet with copper, felt and the request card.

Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/tube/tube_textures.py

The shapes are worked out in code, in world/tube/client/TubeMesh. The sheet is 4 by 4 tiles of 16 pixels, named in TubeMesh.Tile.
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/entity")
COPPER, DARK, FELT = (198, 112, 82), (122, 66, 50), (62, 54, 52)
PAPER, INK, CLAY = (244, 240, 230), (150, 144, 134), (217, 119, 87)


def shade(c, f, a=255):
    return tuple(max(0, min(255, int(v * f))) for v in c) + (a,)


def glass():
    """One pane. Nearly nothing in the middle, a pale edge, and two streaks like Minecraft's own glass has."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            streak = x + y in (9, 10) and 2 < x < 8 or x + y in (20,) and 8 < x < 13
            img.putpixel((x, y), (214, 238, 236, 150) if edge else (240, 252, 250, 140) if streak else (190, 224, 222, 46))
    img.save(OUT / "mail_tube_glass.png")


def sheet():
    rng = random.Random(5)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

    def tile(column, pixel):
        for y in range(16):
            for x in range(16):
                img.putpixel((column * 16 + x, y), pixel(x, y))

    def metal(c):
        def pixel(x, y):
            if y in (0, 15):
                return shade(c, 1.2 if y == 0 else 0.78)
            if (x, y) in ((3, 4), (12, 4), (3, 11), (12, 11)):
                return shade(c, 1.35)
            return shade(c, rng.choice((0.94, 1, 1, 1.05)))
        return pixel

    tile(0, metal(COPPER))
    tile(1, metal(DARK))
    tile(2, lambda x, y: shade(FELT, rng.choice((0.85, 0.95, 1, 1.12))))

    star = {(3, 6), (3, 7), (3, 8), (3, 9), (3, 10), (1, 8), (2, 8), (4, 8), (5, 8), (2, 7), (4, 7), (2, 9), (4, 9)}

    def card(x, y):
        if y < 3 or y > 12:
            return (0, 0, 0, 0) if y < 2 or y > 13 else shade(PAPER, 0.86)
        if (x, y) in star:
            return shade(CLAY, 1)
        if x in (0, 15):
            return shade(PAPER, 0.86)
        if y in (5, 7, 9) and 7 <= x <= (13 if y != 9 else 10):
            return shade(INK, 1)
        return shade(PAPER, 1)

    tile(3, card)
    img.save(OUT / "mail_tube.png")


glass()
sheet()
