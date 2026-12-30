"""Draws the particles that show an item going off (items/ProcFx, docs/COMBAT_AND_ITEMS.md §3d).

Teal, the player's own colour, with a white middle. Hard pixels, as everything else in the game. Run from the repo root;
needs Pillow. Edit here and re-run, never the PNGs.

    python art/items/proc_particles.py
"""
import math
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/particle")
TEAL, PALE, WHITE = (31, 212, 192), (168, 255, 240), (255, 255, 255)


def draw(name, rows, shades):
    img = Image.new("RGBA", (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), shades[ch])
    OUT.mkdir(parents=True, exist_ok=True)
    img.save(OUT / f"{name}.png")


SHADES = {"w": WHITE + (255,), "p": PALE + (255,), "t": TEAL + (255,), "h": TEAL + (120,)}
# A missile's head, and where something struck: a white middle in a teal star.
draw("proc_bolt", ["...hh...", "..hth...", ".htpth..", "htpwwpth", "htpwwpth", "..htpth.", "...hth..", "...hh..."], SHADES)
# A link of lightning.
draw("proc_arc", ["tttt", "tppt", "tppt", "tttt"], SHADES)
# A spark.
draw("proc_spark", [".t.", "tpt", ".t."], SHADES)

# The ring: two pixels of teal with a pale line inside, and nothing in the middle.
N = 48
ring = Image.new("RGBA", (N, N), (0, 0, 0, 0))
for y in range(N):
    for x in range(N):
        r = math.hypot(x - N / 2 + 0.5, y - N / 2 + 0.5)
        if 21 <= r < 23.5:
            ring.putpixel((x, y), TEAL + (255,))
        elif 19.5 <= r < 21:
            ring.putpixel((x, y), PALE + (255,))
        elif 16 <= r < 19.5:
            ring.putpixel((x, y), TEAL + (70,))
ring.save(OUT / "proc_ring.png")
