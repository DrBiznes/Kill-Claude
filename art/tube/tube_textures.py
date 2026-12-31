"""Paints the mail tubes' two textures (docs/HUB.md §3): the glass, and the sheet with copper, felt and the messages.

Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/tube/tube_textures.py

The shapes are worked out in code, in world/tube/client/TubeMesh. The sheet is 4 by 4 tiles of 16 pixels, named in TubeMesh.Tile.
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/entity")
COPPER, DARK, FELT = (198, 112, 82), (122, 66, 50), (62, 54, 52)
BLACK = (44, 40, 46)
PAPER, INK, CLAY = (250, 249, 245), (142, 136, 126), (217, 119, 87)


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
    # The black of the workshop's rings. Its own generator, so that the tiles above keep their grain.
    rng = random.Random(11)
    tile(3, metal(BLACK))

    def bubble(column, row, back, rim, mark):
        """A speech bubble with a tail at the lower left. `mark` says what is in it, or None for nothing."""
        for y in range(16):
            for x in range(16):
                tail = y in (12, 13) and 3 <= x <= 6 - (y - 12) * 2 or y == 14 and x == 3
                corner = x in (0, 15) and y in (2, 11)
                if not tail and (corner or not 2 <= y <= 11):
                    continue
                edge = x in (0, 15) or y == 2 or y == 11 and not 3 <= x <= 6 or tail and x == 3
                ink = mark(x, y) if not edge else None
                img.putpixel((column * 16 + x, row * 16 + y), shade(ink or (rim if edge else back), 1))

    def lines(x, y):
        return INK if y in (4, 6, 8) and 2 <= x <= (13 if y != 8 else 8) else None

    hook = {(6, 4), (7, 3), (8, 3), (9, 4), (9, 5), (8, 6), (7, 7), (7, 9)}

    def picture(x, y):
        if not (2 <= x <= 13 and 4 <= y <= 9):
            return None
        if (x, y) in ((11, 5), (10, 5), (11, 4)):
            return (240, 196, 84)
        return (104, 150, 104) if y >= 9 - max(0, 3 - abs(x - 5)) or y == 9 else (150, 200, 220)

    def code(x, y):
        start, end, c = {4: (2, 8, (240, 162, 131)), 6: (4, 11, (143, 196, 179)), 8: (4, 8, (227, 218, 204)), 9: (2, 3, (240, 162, 131))}.get(y, (1, 0, None))
        return c if start <= x <= end else None

    rng = random.Random(7)
    bubble(0, 1, PAPER, (206, 198, 184), lines)
    bubble(1, 1, CLAY, (176, 88, 60), lambda x, y: PAPER if (x, y) in hook else None)
    bubble(2, 1, PAPER, (206, 198, 184), picture)
    bubble(3, 1, (48, 48, 46), CLAY, code)
    bubble(0, 2, (128, 128, 130), (92, 92, 94), lambda x, y: (92, 92, 94) if y in (4, 6, 8) and 2 <= x <= 13 and x % 4 else None)
    img.save(OUT / "mail_tube.png")


glass()
sheet()
