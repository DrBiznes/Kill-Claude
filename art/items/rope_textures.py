"""Draws the textures of ropes and chains (ROOM_KIT 4k). Run from the repo root; needs Pillow.

    python art/items/rope_textures.py

rope and cable are 8 wide, one side of a square cord, and repeat along it. The chains are 32 x 16: on the left the metal of the
links near you, on the right the flat links drawn from far away (one seen from the front, one from its edge).
"""
import random
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/entity/rope")


def cord(name, base, light, dark, seam, step, seed):
    rng = random.Random(seed)
    img = Image.new("RGBA", (8, 16))
    for y in range(16):
        for x in range(8):
            # Strands run round the cord, so that they meet at its corners.
            k = (y + x * step) % 8
            c = seam if k == 0 else light if k in (3, 4) else dark if k in (1, 7) else base
            n = rng.randint(-7, 7)
            img.putpixel((x, y), tuple(max(0, min(255, v + n)) for v in c) + (255,))
    img.save(OUT / f"{name}.png")


def chain(name, base, light, dark, spots, seed):
    rng = random.Random(seed)
    img = Image.new("RGBA", (32, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            r = rng.random()
            c = spots if spots and r < 0.13 else light if r > 0.86 else dark if r < 0.28 else base
            if y == 0 or x == 0:
                c = light
            if y == 15 or x == 15:
                c = dark
            img.putpixel((x, y), c + (255,))
    ring = ["..####..", ".######.", "##....##", "##....##", "##....##", "##....##", ".######.", "..####.."]
    for y in range(16):
        for x in range(8):
            on = ring[y][x] == "#" if y < 8 else x in (3, 4)
            if on:
                c = light if x in (0, 1, 3) else dark if x in (6, 7, 4) else base
                img.putpixel((16 + x, y), c + (255,))
                # The other strip shows the links the other way round.
                img.putpixel((24 + x, (y + 8) % 16), c + (255,))
    img.save(OUT / f"{name}.png")


OUT.mkdir(parents=True, exist_ok=True)
cord("rope", (178, 140, 88), (208, 172, 116), (142, 106, 62), (98, 70, 40), 1, 3)
cord("cable", (62, 64, 72), (92, 95, 106), (44, 46, 54), (28, 29, 36), 1, 4)
chain("chain", (74, 80, 98), (112, 120, 142), (48, 52, 66), None, 5)
chain("heavy_chain", (70, 68, 72), (102, 100, 104), (46, 45, 50), (112, 74, 50), 6)
