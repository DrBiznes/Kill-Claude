"""Draws the one texture every spell effect uses (docs/MAGIC.md §4). Our own art, all generated here.

    python art/fx/spell_atlas.py

4 x 5 cells of 64 px, white with alpha steps; the game tints them. Run from the repo root; needs
Pillow. The cell order is FxCanvas.Cell.
"""
import math
import random
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/fx/spell.png")
N = 64
img = Image.new("RGBA", (N * 4, N * 5), (255, 255, 255, 0))
rng = random.Random(11)


def step(v, levels=8):
    """Alpha in visible steps, so an effect looks drawn rather than airbrushed."""
    return round(max(0.0, min(1.0, v)) * levels) / levels


def cell(index, fn, grey=False, grain=2):
    """fn(x, y) in -1..1 gives alpha, or (alpha, grey). grain: texels per drawn pixel."""
    cx, cy = index % 4 * N, index // 4 * N
    for py in range(0, N, grain):
        for px in range(0, N, grain):
            x, y = (px + grain / 2) / N * 2 - 1, (py + grain / 2) / N * 2 - 1
            v = fn(x, y)
            a, g = v if grey else (v, 1.0)
            c = int(255 * max(0, min(1, g)))
            for dy in range(grain):
                for dx in range(grain):
                    img.putpixel((cx + px + dx, cy + py + dy), (c, c, c, int(255 * max(0, min(1, a)))))


def seg(x, y, ax, ay, bx, by):
    dx, dy = bx - ax, by - ay
    t = max(0, min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)))
    return math.hypot(x - ax - t * dx, y - ay - t * dy)


def rune(points, skip, spokes, seed):
    """A casting circle: two rims, a star polygon, ticks, and little glyphs between the rims."""
    r2 = random.Random(seed)
    v = [(0.66 * math.cos(math.tau * i / points - math.pi / 2), 0.66 * math.sin(math.tau * i / points - math.pi / 2)) for i in range(points)]
    lines = [(v[i], v[(i + skip) % points]) for i in range(points)]
    glyphs = []
    for i in range(12):
        a = math.tau * (i + 0.5) / 12
        for _ in range(3):
            r0, r1 = r2.uniform(0.74, 0.86), r2.uniform(0.74, 0.86)
            a0, a1 = a + r2.uniform(-0.12, 0.12), a + r2.uniform(-0.12, 0.12)
            glyphs.append(((r0 * math.cos(a0), r0 * math.sin(a0)), (r1 * math.cos(a1), r1 * math.sin(a1) + 1e-3)))

    def fn(x, y):
        r, a = math.hypot(x, y), math.atan2(y, x)
        d = min(abs(r - 0.94), abs(r - 0.68) + 0.004, abs(r - 0.24) + 0.006)
        d = min([d] + [seg(x, y, *p, *q) for p, q in lines] + [seg(x, y, *p, *q) + 0.004 for p, q in glyphs])
        if 0.24 < r < 0.40:
            off = (a / math.tau * spokes) % 1
            d = min(d, min(off, 1 - off) * math.tau * r / spokes)
        return 1.0 if d < 0.022 else 0.35 if d < 0.06 else 0.10 if r < 0.94 else 0.0
    return fn


def flame(frame):
    """One tongue of fire, base at the bottom."""
    lobes = [(rng.uniform(-0.45, 0.45), rng.uniform(0.5, 1.0), rng.uniform(0, 6)) for _ in range(4)]

    def fn(x, y):
        h = (1 - y) / 2  # 0 at the base, 1 at the tip
        best = 0.0
        for cx, tall, ph in lobes + [(0, 1.0, frame)]:
            w = 0.42 * (1 - h / tall) ** 0.7 * min(1, h * 5 + 0.35) if h < tall else 0
            sway = 0.16 * h * math.sin(h * 6 + ph + frame * 1.6)
            if w > 0:
                best = max(best, 1 - abs(x - cx * (1 - h * 0.8) - sway) / w)
        return step(best * 2.2, 3), 0.62 + 0.38 * step(best * 1.1, 4)
    return fn


def smoke(x, y):
    b = max(1 - math.hypot(x - cx, y - cy) / r for cx, cy, r in PUFFS)
    return step(b * 1.6, 4), 0.7 + 0.3 * step(max(0, -y + b), 3)


def swirl(x, y):
    """The black hole's disc: spiral arms, brightest at the inner edge."""
    r, a = math.hypot(x, y), math.atan2(y, x)
    if r > 0.98 or r < 0.30:
        return 0.0
    arm = 0.5 + 0.5 * math.sin(3 * a + 9 * r)
    fine = 0.5 + 0.5 * math.sin(11 * a + 17 * r)
    return step((1 - (r - 0.30) / 0.68) ** 1.3 * (0.35 + 0.5 * arm + 0.25 * fine), 6)


def cracks():
    arms = []
    for i in range(9):
        a, x, y, r = math.tau * i / 9 + rng.uniform(-0.2, 0.2), 0.0, 0.0, 0.0
        while r < rng.uniform(0.7, 0.98):
            a += rng.uniform(-0.45, 0.45)
            nx, ny = x + 0.17 * math.cos(a), y + 0.17 * math.sin(a)
            arms.append((x, y, nx, ny))
            x, y, r = nx, ny, math.hypot(nx, ny)

    def fn(x, y):
        d, r = min(seg(x, y, *s) for s in arms), math.hypot(x, y)
        return 1.0 if d < 0.05 * (1.1 - r) + 0.008 else step(0.5 * (1 - r / 0.8), 4) if r < 0.8 else 0
    return fn


def star(x, y):
    r = math.hypot(x, y)
    return step(max(0, 1 - r * 2.6) + max(0, 1 - abs(x) * 12) * max(0, 1 - abs(y)) + max(0, 1 - abs(y) * 12) * max(0, 1 - abs(x)), 5)


def ice(x, y):
    """Facets with bright edges."""
    edge = min(abs(x + 0.25 * y - 0.1), abs(x - 0.5 * y + 0.55), abs(y - 0.8 * x - 0.5), abs(y + 0.5 * x + 0.45))
    shade = 0.72 + 0.10 * (x + 0.25 * y > 0.1) + 0.08 * (y - 0.8 * x > 0.5) - 0.10 * (y + 0.5 * x < -0.45)
    return 1.0, 1.0 if edge < 0.045 or abs(x) > 0.93 else shade


ROCK = [[rng.random() for _ in range(9)] for _ in range(9)]


def rock(x, y):
    v = ROCK[int((y + 1) * 4)][int((x + 1) * 4)] * 0.6 + rng.random() * 0.4
    return 1.0, 0.25 + 0.5 * step(v, 4)


PUFFS = [(0, 0.1, 0.62), (-0.4, 0.2, 0.42), (0.4, 0.15, 0.45), (-0.15, -0.35, 0.45), (0.25, -0.3, 0.4)]

cell(0, lambda x, y: max(0, 1 - math.hypot(x, y)) ** 2, grain=1)  # glow: smooth on purpose
cell(1, lambda x, y: step(max(0, 1 - abs(math.hypot(x, y) - 0.82) / (0.16 if math.hypot(x, y) > 0.82 else 0.45)) ** 1.5, 6))  # shockwave
cell(2, rune(7, 2, 10, 1), grain=1)   # shock
cell(3, rune(3, 1, 9, 2), grain=1)    # fire
cell(4, rune(8, 3, 8, 3), grain=1)    # frost
cell(5, rune(7, 3, 14, 4), grain=1)   # void
for f in range(4):
    cell(6 + f, flame(f), grey=True)
cell(10, star)
cell(11, smoke, grey=True)
cell(12, swirl)
cell(13, cracks(), grain=1)
cell(14, lambda x, y: step(1 - abs(x), 8))  # beam: bright along the middle
cell(15, lambda x, y: 1.0)
cell(16, ice, grey=True)
cell(17, rock, grey=True, grain=4)
cell(18, rune(9, 4, 18, 5), grain=1)  # light
OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT)
