"""Draws the crate a player pushes: an orange frame, a pale panel and arrows out to every side.

Nothing else in the game looks like this, so it never passes for a wall or a barrel. Run from the repo root; needs
Pillow. Edit here and re-run, never the output.

    python art/blocks/push_crate.py
"""
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/block/push_crate.png")
COLORS = {
    "k": (92, 46, 22), "o": (232, 120, 44), "O": (248, 158, 78), "d": (190, 88, 30),
    "w": (244, 236, 214), "W": (252, 248, 234), "s": (216, 202, 172), "a": (74, 52, 40), "r": (255, 226, 150),
}
ROWS = [
    "kkkkkkkkkkkkkkkk",
    "kOOOOOOOOOOOOOdk",
    "kOroooooooooordk",
    "kOossssssssssodk",
    "kOoswwwaawwwwodk",
    "kOoswwaaaawwwodk",
    "kOoswawwwwawwodk",
    "kOosaawwwwaawodk",
    "kOosaawwwwaawodk",
    "kOoswawwwwawwodk",
    "kOoswwaaaawwwodk",
    "kOoswwwaawwwwodk",
    "kOoswwwwwwwwwodk",
    "kOroooooooooordk",
    "kOdddddddddddddk",
    "kkkkkkkkkkkkkkkk",
]

img = Image.new("RGBA", (16, 16))
for y, row in enumerate(ROWS):
    for x, ch in enumerate(row):
        img.putpixel((x, y), COLORS[ch] + (255,))
img.save(OUT)
