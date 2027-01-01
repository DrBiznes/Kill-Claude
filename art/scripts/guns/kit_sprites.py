"""Writes the pictures every gun may use and tint (`GunSprite.kit`, docs/m1b/gun_rework.md §4). All white: the gun gives the colour.

Run from anywhere: python3 art/scripts/guns/kit_sprites.py   (needs Pillow)
"""
import math
import random

from PIL import Image

from gun_kit import save_sprite

SIDE = 32


def frames(count, light, side=SIDE):
    """`light(x, y, r, angle, t)` from 0 to 1 for every pixel: x and y from -1 to 1, t from 0 to 1. In five steps, or it would look smooth beside Minecraft."""
    out = []
    for i in range(count):
        img = Image.new("RGBA", (side, side), (0, 0, 0, 0))
        for px in range(side):
            for py in range(side):
                x, y = (px + 0.5) / side * 2 - 1, (py + 0.5) / side * 2 - 1
                v = light(x, y, math.hypot(x, y), math.atan2(y, x), i / max(1, count - 1))
                img.putpixel((px, py), (255, 255, 255, round(max(0, min(1, v)) * 5) * 51))
        out.append(img)
    return out


rng = random.Random(3)
RAYS = [(rng.uniform(-math.pi, math.pi), rng.uniform(0.5, 1), rng.uniform(0.05, 0.13)) for _ in range(9)]
PUFFS = [(rng.uniform(-0.45, 0.45), rng.uniform(-0.45, 0.45), rng.uniform(0.3, 0.5)) for _ in range(7)]


def star(points, thin):
    return lambda x, y, r, a, t: 1.15 - r / ((1 - 0.5 * t) * (0.25 + 0.75 * abs(math.cos(a * points / 2)) ** thin)) if r < 1 else 0


def impact(x, y, r, a, t):
    """Rays that fly out of a bright middle."""
    best = max(0, 1 - r / (0.45 * (1 - t) + 0.01))
    for way, far, wide in RAYS:
        off = abs((a - way + math.pi) % (2 * math.pi) - math.pi) * r
        if off < wide * (1 - 0.6 * t) and far * t * 0.8 <= r <= far * (0.45 + 0.55 * t):
            best = max(best, 1 - 0.4 * t)
    return best


def puff(x, y, r, a, t):
    return max(0, *(1.3 - math.hypot(x - px * (1 + t), y - py * (1 + t)) / (size * (0.8 + 0.5 * t)) for px, py, size in PUFFS)) * (1 - 0.7 * t)


if __name__ == "__main__":
    save_sprite("kit", "flash", frames(3, star(8, 3)))
    save_sprite("kit", "star", frames(4, star(4, 5)))
    save_sprite("kit", "impact", frames(5, impact))
    save_sprite("kit", "ring", frames(1, lambda x, y, r, a, t: 1 - abs(r - 0.86) / 0.12))
    save_sprite("kit", "spark", frames(1, lambda x, y, r, a, t: 1.2 - r, 8))
    save_sprite("kit", "puff", frames(4, puff))
    save_sprite("kit", "soft", frames(1, lambda x, y, r, a, t: max(0, 1 - r) ** 1.5))
    save_sprite("kit", "beam", frames(1, lambda x, y, r, a, t: 1.1 - abs(x) ** 0.7, 16))
