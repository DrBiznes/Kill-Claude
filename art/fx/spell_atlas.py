"""Draws the one texture every spell effect uses (docs/MAGIC.md §4). Our own art, all generated here.

    python art/fx/spell_atlas.py

Every cell is drawn four times, at 64, 32, 16 and 8 pixels, because an effect should have about 16
pixels to a block like everything else in the game: FxCanvas picks the drawing that fits the size.
Flat steps, hard edges, one-pixel lines. White with alpha, tinted by the game. Run from the repo
root; needs Pillow. The cell order is FxCanvas.Cell, the sheet layout FxCanvas.Cut.
"""
import math
import random
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/fx/spell.png")
# Size of a drawing, and where its 4 x 5 block of cells starts.
CUTS = [(64, 0, 0), (32, 256, 0), (16, 256, 160), (8, 256, 240)]
img = Image.new("RGBA", (384, 320), (255, 255, 255, 0))


def cell(index, make, grey=False):
    """make(px) gives fn(x, y) for a pixel px wide, in -1..1; fn gives alpha, or (alpha, grey)."""
    for size, left, top in CUTS:
        fn = make(2 / size)
        for j in range(size):
            for i in range(size):
                v = fn((i + 0.5) / size * 2 - 1, (j + 0.5) / size * 2 - 1)
                a, g = v if grey else (v, 1.0)
                c = round(255 * g)
                img.putpixel((left + index % 4 * size + i, top + index // 4 * size + j), (c, c, c, round(255 * a)))


def bands(v, *steps):
    """Flat steps: (limit, value) pairs, the first limit above v wins."""
    return next((value for limit, value in steps if v < limit), 0.0)


def seg(x, y, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = max(0, min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(x - ax - t * dx, y - ay - t * dy)


def glow(px):
    return lambda x, y: bands(math.hypot(x, y), (0.34, 0.8), (0.6, 0.4), (0.9, 0.15))


def wave(px):
    """A rim, and a paler trail inside it."""
    return lambda x, y: bands(0.98 - math.hypot(x, y), (0, 0.0), (max(px, 0.07), 1.0), (max(px * 2, 0.2), 0.4), (max(px * 3, 0.34), 0.15))


def rune(points, skip, ticks):
    """A casting circle: two rims with ticks between them, a star, and a small burst in the middle."""
    v = [(0.7 * math.sin(math.tau * i / points), -0.7 * math.cos(math.tau * i / points)) for i in range(points)]
    lines = [(*v[i], *v[(i + skip) % points]) for i in range(points)]

    def make(px):
        def fn(x, y):
            r, a = math.hypot(x, y), math.atan2(x, -y)
            half = px * 0.55
            if abs(r - 0.96 + half) < half:
                return 1.0
            if min(seg(x, y, *s) for s in lines) < half:
                return 1.0
            if px > 0.1:  # too small for more
                return 0.0
            if abs(r - 0.74) < half:
                return 0.55
            if 0.78 < r < 0.90:
                off = (a / math.tau * ticks) % 1
                return 1.0 if min(off, 1 - off) * math.tau * r / ticks < px else 0.0
            return 0.0
        return fn
    return make


def flame(frame):
    """One tongue of fire, base at the bottom: a hot middle and a darker rim."""
    def make(px):
        def fn(x, y):
            h = (1 - y) / 2  # 0 at the base, 1 at the tip
            best = 0.0
            for cx, tall, wide in ((0, 1.0, 0.5), (-0.42 + 0.1 * (frame & 1), 0.62 + 0.08 * (frame % 3), 0.3), (0.4, 0.72 - 0.1 * (frame & 1), 0.3)):
                if h < tall:
                    w = wide * (1 - h / tall) ** 0.7 * min(1, h * 5 + 0.5)
                    best = max(best, 1 - abs(x - cx * (1 - h * 0.6) - 0.2 * h * math.sin(h * 5 + frame * math.pi / 2)) / w)
            return (1.0 if best > 0 else 0.0), (1.0 if best > 0.5 else 0.72)
        return fn
    return make


PUFFS = [(0, 0.1, 0.62), (-0.42, 0.22, 0.42), (0.42, 0.15, 0.45), (-0.15, -0.38, 0.45), (0.28, -0.32, 0.4)]


def smoke(px):
    """A round cloud, lit from above."""
    def fn(x, y):
        inside = any(math.hypot(x - cx, y - cy) < r for cx, cy, r in PUFFS)
        lit = any(math.hypot(x - cx + 0.06, y - cy + 0.14) < r * 0.72 for cx, cy, r in PUFFS)
        return (1.0 if inside else 0.0), (1.0 if lit else 0.74)
    return fn


def swirl(px):
    """The black hole's disc: three arms, brightest at the inner edge."""
    def fn(x, y):
        r, a = math.hypot(x, y), math.atan2(y, x)
        if r > 0.96 or r < 0.30:
            return 0.0
        arm = math.sin(3 * a + 8 * r)
        return bands(r - 0.22 * arm, (0.42, 1.0), (0.62, 0.6), (0.84, 0.25))
    return fn


def cracks(px):
    rng = random.Random(4)
    arms = []
    for i in range(7):
        a, x, y, far = math.tau * i / 7 + rng.uniform(-0.2, 0.2), 0.0, 0.0, rng.uniform(0.7, 0.95)
        while math.hypot(x, y) < far:
            a += rng.uniform(-0.6, 0.6)
            nx, ny = x + 0.24 * math.cos(a), y + 0.24 * math.sin(a)
            arms.append((x, y, nx, ny))
            x, y = nx, ny
    return lambda x, y: 1.0 if min(seg(x, y, *s) for s in arms) < px * (1.1 if math.hypot(x, y) < 0.4 else 0.6) else 0.0


def star(px):
    """The small burst from the menus and the HUD: four long rays, four short."""
    def fn(x, y):
        half, r = max(px * 0.8, 0.07), math.hypot(x, y)
        if r < max(0.16, px * 0.9) or (min(abs(x), abs(y)) < half and r < 0.95):
            return 1.0
        return 0.6 if abs(abs(x) - abs(y)) < half * 1.4 and r < 0.6 else 0.0
    return fn


def ice(px):
    """Three flat facets with a bright edge between them."""
    def fn(x, y):
        a, b = x + 0.25 * y - 0.1, y - 0.8 * x - 0.5
        if min(abs(a), abs(b)) < px * 0.6:
            return 1.0, 1.0
        return 1.0, 0.9 if b > 0 else 0.82 if a > 0 else 0.7
    return fn


def rock(px):
    rng = random.Random(9)
    size = min(16, round(2 / px))
    grid = [[rng.choice((0.35, 0.5, 0.5, 0.65)) for _ in range(size)] for _ in range(size)]
    return lambda x, y: (1.0, grid[int((y + 1) / 2 * size)][int((x + 1) / 2 * size)])


cell(0, glow)
cell(1, wave)
cell(2, rune(7, 2, 14))  # shock
cell(3, rune(3, 1, 9))   # fire
cell(4, rune(6, 3, 12))  # frost: a snowflake
cell(5, rune(7, 3, 21))  # void
for f in range(4):
    cell(6 + f, flame(f), grey=True)
cell(10, star)
cell(11, smoke, grey=True)
cell(12, swirl)
cell(13, cracks)
cell(14, lambda px: lambda x, y: bands(abs(x), (0.5, 1.0), (1.1, 0.45)))  # beam: bright along the middle
cell(15, lambda px: lambda x, y: 1.0)
cell(16, ice, grey=True)
cell(17, rock, grey=True)
cell(18, rune(8, 3, 16))  # light
OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT)
