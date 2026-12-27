"""Draws the anchor made of sand: the shape of the grapple anchor in packed sand, and the same with cracks through it.

Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/blocks/crumbling_anchor.py
"""
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/block")
FROM = {(0x22, 0x27, 0x2D): (96, 52, 28), (0x5C, 0x66, 0x70): (238, 214, 150), (0x3A, 0x42, 0x4A): (196, 152, 90), (0x2D, 0x34, 0x3B): (152, 106, 60),
        (0xE8, 0xEE, 0xF0): (206, 88, 38), (0xB0, 0xBC, 0xC2): (168, 62, 26), (0xFF, 0xD6, 0x5C): (255, 214, 92)}
CRACKS = [(3, 0), (3, 1), (4, 2), (4, 3), (5, 4), (6, 5), (6, 6), (7, 7), (8, 8), (8, 9), (9, 10), (9, 11), (10, 12), (11, 13), (11, 14), (12, 15),
          (15, 4), (14, 4), (13, 5), (12, 6), (11, 6), (10, 7), (9, 7), (0, 11), (1, 11), (2, 10), (3, 10), (4, 9), (5, 9), (6, 8), (7, 8)]

plain = Image.open(OUT / "grapple_anchor.png").convert("RGB")
for y in range(16):
    for x in range(16):
        plain.putpixel((x, y), FROM[plain.getpixel((x, y))])
plain.save(OUT / "crumbling_anchor.png")
for x, y in CRACKS:
    plain.putpixel((x, y), (48, 22, 12))
    if x < 15:
        plain.putpixel((x + 1, y), (252, 236, 186))
plain.save(OUT / "crumbling_anchor_cracked.png")
