"""The effects of the Rare melee weapons: flat pixel art in the manner of the Common swings (swipe_atlas.py), in three tones.

One row for each sprite in the order of kit/client/RareFxClient, eight frames of 48x48 in each, three times over: where the
palette's light colour goes, then its body, then its dark edge. Run from the repo root:
    python art/fx/rare_atlas.py
"""
import math
from PIL import Image

N, FRAMES = 48, 8
CORE, BODY, EDGE = 0, 1, 2
ROWS = ["arc", "wide", "round", "streak", "star", "spark", "tuft", "column", "spike", "crack", "bolt", "beam", "link", "lantern", "blade", "daisy"]


def put(g, x, y, tone):
    x, y = int(math.floor(x)), int(math.floor(y))
    if 0 <= x < N and 0 <= y < N:
        g[y][x] = tone


def dot(g, x, y, tone, size=1):
    for dx in range(size):
        for dy in range(size):
            put(g, x - size // 2 + dx, y - size // 2 + dy, tone)


def uv(x, y):
    return (x + 0.5) / N * 2 - 1, 1 - (y + 0.5) / N * 2


def every(fn):
    def draw(g, f):
        for y in range(N):
            for x in range(N):
                tone = fn(*uv(x, y), f)
                if tone is not None:
                    g[y][x] = tone
    return draw


def glint(g, x, y, r):
    for d in range(-r, r + 1):
        put(g, x + d, y, CORE if abs(d) < r else BODY)
        put(g, x, y + d, CORE if abs(d) < r else BODY)


def crescent(g, f, arc, radius, width, lag=0):
    """An arc about the middle of the cell, open behind: it runs from the right hand to the left, its tail after it."""
    f -= lag
    if f < 0:
        return
    first = 90 - arc / 2
    head = first + arc * min(1.0, (f + 1) / 3.0)
    tail = first + arc * max(0.0, (f - 2.5) / (FRAMES - 2.5))
    if head - tail < 4:
        return
    for y in range(N):
        for x in range(N):
            u, v = uv(x, y)
            a = math.degrees(math.atan2(v, u))
            if a < -90:
                a += 360
            if not tail <= a <= head:
                continue
            s = (a - tail) / (head - tail)
            w = width * (s / 0.75 if s < 0.75 else max(0.2, (1 - s) / 0.25)) * (1 if f < 6 else 0.7)
            depth = radius - math.hypot(u, v)
            if 0 <= depth <= w:
                g[y][x] = CORE if depth < w * 0.34 else BODY if depth < w * 0.72 else EDGE


def swing(arc):
    def draw(g, f):
        crescent(g, f, arc * 0.9, 0.6, 0.09, lag=1)
        crescent(g, f, arc, 0.93, 0.34)
        crescent(g, f, arc * 0.8, 1.0, 0.035, lag=1)
        if 1 <= f <= 5:
            head = 90 - arc / 2 + arc * min(1.0, (f + 1) / 3.0)
            for back, out, r in ((-4, 0.9, 3), (24, 0.98, 2), (55, 0.74, 1)):
                a = math.radians(head - back)
                glint(g, (math.cos(a) * out + 1) / 2 * N, (1 - math.sin(a) * out) / 2 * N, max(1, r - (f > 3)))
    return draw


def round_(g, f):
    """All the way round: two blades of light chasing each other, and a thin one inside."""
    for radius, width, lead in ((0.96, 0.24, 0), (0.62, 0.08, 70)):
        for first in (0, 180):
            start = first + f * 38 + lead
            length = min(178, 80 + f * 45) - max(0, f - 4) * 40
            for y in range(N):
                for x in range(N):
                    u, v = uv(x, y)
                    a = (math.degrees(math.atan2(v, u)) - start) % 360
                    if length < 4 or a > length:
                        continue
                    w = width * (0.2 + 0.8 * a / length)
                    depth = radius - math.hypot(u, v)
                    if 0 <= depth <= w:
                        g[y][x] = CORE if depth < w * 0.34 else BODY if depth < w * 0.72 else EDGE


@every
def streak(u, v, f):
    """A thrust towards the right: a long point, two chevrons that ride on it."""
    for at in (-0.35 + f * 0.04, 0.2 + f * 0.04):
        d = u - (at - abs(v) * 0.6)
        if 0.12 < abs(v) < 0.75 and -0.09 <= d <= 0.02 and f < 6:
            return CORE if d > -0.025 else BODY
    half = 0.2 * ((u + 1) / 1.65 if u < 0.65 else max(0, 1 - u) / 0.35) * (1 - max(0, f - 4) * 0.22)
    if abs(v) <= max(half, 0.03 if u > -0.6 else 0):
        return CORE if abs(v) <= half * 0.35 + 0.03 else BODY if abs(v) <= half * 0.75 else EDGE


def star(g, f):
    out = 0.3 + 0.1 * f
    inner = max(0.0, (f - 2) * 0.16)
    for i in range(8):
        a = math.radians(i * 45)
        far = min(0.96, out * (1.0 if i % 2 == 0 else 0.6))
        r = inner
        while r <= far:
            tone = CORE if r > far - 0.18 else BODY if r > far - 0.4 else EDGE
            dot(g, (math.cos(a) * r + 1) / 2 * N, (1 - math.sin(a) * r) / 2 * N, tone, 4 if f < 2 else 3 if f < 5 else 2)
            r += 0.03
    if f < 3:
        every(lambda u, v, f: CORE if abs(u) + abs(v) < 0.34 - f * 0.08 else BODY if abs(u) + abs(v) < 0.46 - f * 0.08 else None)(g, f)


@every
def spark(u, v, f):
    """A little four pointed light that twinkles down to a dot."""
    r = (0.92, 0.7, 0.85, 0.62, 0.72, 0.5, 0.4, 0.28)[f]
    d = abs(u) + abs(v) + 3.0 * min(abs(u), abs(v))
    if d <= r:
        return CORE if d < r * 0.45 else BODY if d < r * 0.75 else EDGE


@every
def tuft(u, v, f):
    """One crest of a wave along the floor: three blades of light, the foot at the bottom."""
    for cx, top in ((-0.5, 0.0), (0.0, 0.9), (0.5, 0.3)):
        top -= max(0, f - 3) * 0.25
        if -1 <= v <= top:
            half = 0.27 * (top - v) / (top + 1.001)
            d = abs(u - cx)
            if d <= half:
                return CORE if d < half * 0.35 or v > top - 0.2 else BODY if d < half * 0.75 else EDGE


@every
def column(u, v, f):
    """A stretch of a pillar of light, which meets itself above and below."""
    t = (v + 1) / 2 + f / FRAMES
    wave = 0.1 * math.sin(t * 2 * math.pi)
    if abs(u - wave * 0.5) < 0.2:
        return CORE
    if abs(u + wave) < 0.44:
        return BODY if (abs(u + wave) < 0.36 or int(t * 8) % 2 == 0) else EDGE
    if 0.6 < abs(u - wave) < 0.72 and int(t * 6) % 3 == 0:
        return BODY


@every
def spike(u, v, f):
    """A shard that stands on the bottom of the cell."""
    for cx, top, wide in ((0.0, 1.0, 0.44), (-0.52, 0.1, 0.24), (0.55, -0.1, 0.22)):
        if v <= top:
            half = wide * (top - v) / (top + 1.0)
            d = u - cx
            if abs(d) <= half + 0.045:
                if abs(d) > half - 0.02:
                    return EDGE
                if abs(v - (f / FRAMES * 2.6 - 1.3) - d) < 0.09:
                    return CORE
                return CORE if d < -half * 0.3 else BODY


def zigzag(g, f, seed, thick, reach):
    """A jagged line from the middle of the left side to the middle of the right, so that pieces join."""
    points = [(0, N / 2)]
    for i in range(1, 6):
        h = math.sin(seed * 12.9898 + i * 78.233 + f * 37.719) * 43758.5453
        points.append((i * N / 6, N / 2 + ((h - math.floor(h)) * 2 - 1) * reach))
    points.append((N, N / 2))
    for size, tone in ((thick + 6, EDGE), (thick + 3, BODY), (thick, CORE)):
        for (x0, y0), (x1, y1) in zip(points, points[1:]):
            for s in range(40):
                dot(g, x0 + (x1 - x0) * s / 39, y0 + (y1 - y0) * s / 39, tone, size)


def bolt(g, f):
    zigzag(g, f, 1, 3, 13)


def crack(g, f):
    zigzag(g, 0, 4, 2, 9)
    for x in (9, 27, 40):
        for d in range(9):
            dot(g, x + d, N / 2 + (d if x != 27 else -d), BODY if d < 5 else EDGE, 3)
    if f < 4:
        glint(g, 8 + f * 10, N // 2, 3)


@every
def beam(u, v, f):
    wobble = 1 - 0.18 * (f % 2)
    a = abs(v)
    if a < 0.18 * wobble:
        return CORE
    if a < 0.38 * wobble:
        return BODY
    if a < 0.52 * wobble:
        return EDGE
    x = ((u + 1) / 2 + f / FRAMES) % 0.5
    if abs(a - 0.75) < 0.08 and x < 0.12:
        return CORE


@every
def link(u, v, f):
    """An oval link seen flat on even frames, edge on on odd ones."""
    if f % 2:
        if abs(v) < 0.2 and abs(u) < 0.92:
            return BODY if abs(v) < 0.08 else EDGE
        return None
    d = math.hypot(u / 0.96, v / 0.62)
    if 0.5 <= d <= 1:
        return CORE if v > 0.28 and d < 0.86 else BODY if d < 0.82 else EDGE


def lantern(g, f):
    """A caged light with an eye in it."""
    def shape(u, v, f):
        if 0.62 <= v <= 0.86 and abs(u) < 0.3:
            return BODY
        if 0.86 < v and 0.1 < abs(u) < 0.24:
            return EDGE
        if abs(v + 0.08) <= 0.7 and abs(u) <= 0.7:
            if abs(u) > 0.54 or abs(v + 0.08) > 0.52:
                return EDGE
            d = math.hypot(u, (v + 0.08) * (1.25 if f != 6 else 4))
            return EDGE if d < 0.15 else BODY if d < 0.32 else CORE
    every(shape)(g, f)
    for i, (x, y) in enumerate(((5, 10), (43, 14), (7, 38), (41, 40))):
        if (f + i) % 4 < 2:
            glint(g, x, y, 2)


@every
def blade(u, v, f):
    """A broad point towards the right, with a dark spine and a cross guard."""
    if -0.72 <= u <= -0.52 and abs(v) <= 0.72:
        return BODY
    if -1 <= u < -0.72 and abs(v) <= 0.14:
        return EDGE
    if u > -0.52:
        half = 0.52 * min(1, (1 - u) / 0.9)
        if abs(v) <= half:
            if abs(v) < 0.07 and u < 0.6:
                return EDGE
            return BODY if abs(v) > half - 0.11 else CORE


@every
def daisy(u, v, f):
    d = math.hypot(u, v) / 0.98
    a = math.atan2(v, u) + (f % 2) * 0.12
    petal = 0.55 + 0.45 * abs(math.cos(a * 4)) ** 0.45
    if d <= petal:
        return BODY if d < 0.34 else EDGE if d < 0.44 or d > petal - 0.12 else CORE


def main():
    draw = {"arc": swing(112), "wide": swing(172), "round": round_}
    sheet = Image.new("RGBA", (N * FRAMES * 3, N * len(ROWS)))
    px = sheet.load()
    for row, name in enumerate(ROWS):
        for f in range(FRAMES):
            g = [[None] * N for _ in range(N)]
            draw.get(name, globals().get(name))(g, f)
            for y in range(N):
                for x in range(N):
                    if g[y][x] is not None:
                        px[(g[y][x] * FRAMES + f) * N + x, row * N + y] = (255, 255, 255, 255)
    sheet.save("src/main/resources/assets/killclaude/textures/fx/rare.png")


main()
