"""The effects of the Legendary melee weapons as flat pixel-art sprites, in the manner of the Common swings (swipe_atlas.py).

One row for each kind of sprite in the order of kit/client/LegendarySprites.Row, eight frames of 48x48 in each. Every frame is there three
times, side by side: the pixels of the light, the middle and the dark colour, all white, so that the game can give each the weapon's own.
Run from the repo root:
    python art/fx/legendary_atlas.py
"""
import math
from PIL import Image, ImageDraw

N, FRAMES = 48, 8
CORE, BODY, EDGE = 0, 1, 2


class Cell:
    def __init__(self):
        self.px = {}

    def put(self, x, y, c):
        if 0 <= x < N and 0 <= y < N:
            self.px[(int(x), int(y))] = c

    def at(self, u, v, c, size=1):
        """u to the right and v up, both -1 to 1."""
        x, y = int((u + 1) / 2 * N - (size - 1) / 2), int((1 - v) / 2 * N - (size - 1) / 2)
        for dx in range(size):
            for dy in range(size):
                self.put(x + dx, y + dy, c)

    def paint(self, fn):
        for y in range(N):
            for x in range(N):
                c = fn((x + 0.5) / N * 2 - 1, 1 - (y + 0.5) / N * 2)
                if c is not None:
                    self.px[(x, y)] = c

    def poly(self, points, c, outline=None):
        """Points in u, v."""
        mask = Image.new("L", (N, N))
        ImageDraw.Draw(mask).polygon([((u + 1) / 2 * N, (1 - v) / 2 * N) for u, v in points], fill=255)
        m = mask.load()
        for y in range(N):
            for x in range(N):
                if not m[x, y]:
                    continue
                rim = outline is not None and any(not (0 <= x + a < N and 0 <= y + b < N and m[x + a, y + b]) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                self.px[(x, y)] = outline if rim else c


def clamp(v, a=0.0, b=1.0):
    return max(a, min(b, v))


def hsh(n):
    s = math.sin(n * 12.9898) * 43758.547
    return s - math.floor(s)


def tone(part):
    return CORE if part < 0.3 else BODY if part < 0.75 else EDGE


def arc(span, wide):
    """An arc round the middle of the cell, its middle straight up, swept from the right to the left: the head runs, the tail follows."""
    def draw(c, f):
        part = (f + 0.7) / FRAMES
        head, tail = clamp(part * 8 / 2.6), clamp((part - 0.45) / 0.55)

        def pixel(u, v):
            a = math.degrees(math.atan2(u, v))
            if span >= 360:
                s = (180 - a) / 360
            else:
                s = (span / 2 - a) / span
            if not 0 <= s <= 1 or s > head + 0.02 or s < tail - 0.02:
                return None
            w = wide * (0.25 + 0.75 * min(1, s * 1.5)) * (0.6 if s > 0.9 else 1)
            if s < tail + 0.15:
                w *= 0.5
            depth = 0.96 - math.hypot(u, v)
            if 0 <= depth <= w:
                return tone(depth / w)
            # A thin second line inside it, in the dark.
            if 0.5 < s < head and w + 0.07 <= depth <= w + 0.11:
                return EDGE
            return None

        c.paint(pixel)
    return draw


def thrust(c, f):
    """Towards the right of the cell: a spike, chevrons that open back off it, and its head."""
    head = -1 + 2 * min(1.0, (f + 1) / 2.7)
    tail = -1 + 2 * clamp((f - 4) / 4.5)

    def line(u, v):
        if not tail <= u <= head:
            return None
        return CORE if abs(v) <= 0.07 else EDGE if abs(v) <= 0.13 else None

    c.paint(line)
    x = head - 0.12
    while x > tail:
        size = 0.4 + 0.5 * (x + 1) / 2
        col = CORE if x > head - 0.2 else BODY if x > head - 0.9 else EDGE
        for k in range(20):
            s = k / 19
            for side in (-1, 1):
                c.at(x - s * size * 0.34, side * (0.08 + s * size), col, 2)
                c.at(x - s * size * 0.34 - 0.06, side * (0.08 + s * size), EDGE)
        x -= 0.42
    c.poly([(head - 0.3, 0.2), (min(0.99, head + 0.06), 0), (head - 0.3, -0.2)], CORE, BODY)


def spark(c, f):
    r = [0.75, 0.95, 0.85, 0.7, 0.58, 0.46, 0.34, 0.2][f]

    def pixel(u, v):
        d = abs(u) + abs(v)
        if d <= r * 0.45:
            return CORE
        if d <= r * 0.8:
            return BODY
        if d <= r or (f < 3 and min(abs(u), abs(v)) < 0.05 and max(abs(u), abs(v)) <= r * 1.3):
            return EDGE
        return None

    c.paint(pixel)


def pop(c, f):
    out = 0.3 + 0.1 * f
    inner = max(0.0, (f - 2) * 0.15)
    for i in range(8):
        a = math.radians(i * 45)
        far = min(0.95, out * (1.0 if i % 2 == 0 else 0.62))
        r = inner
        while r <= far:
            c.at(math.cos(a) * r, math.sin(a) * r, CORE if r > far - 0.18 else BODY if r > far - 0.45 else EDGE, 3 if f < 4 else 2)
            r += 0.03
    if f < 3:
        c.paint(lambda u, v: CORE if abs(u) + abs(v) <= 0.36 - f * 0.08 else None)


def wave(c, f):
    """One tongue of a ring that runs out along the floor."""
    lean = math.sin(f * math.pi / 4) * 0.12
    c.poly([(-0.85, -1), (-0.5, -0.1), (-0.62 + lean, 0.25), (-0.15, 0.2), (0.05 + lean, 0.98), (0.34, 0.25), (0.66 + lean, 0.45), (0.55, -0.2),
            (0.85, -1)], BODY, EDGE)
    c.poly([(-0.4, -1), (-0.18, -0.3), (0.05 + lean, 0.45), (0.22, -0.25), (0.4, -1)], CORE)


def column(c, f):
    """A length of a column of light, which repeats upwards; its bands climb."""
    def pixel(u, v):
        s = ((v + 1) / 2 + f / FRAMES) % 1
        w = 0.62 + (0.22 if s < 0.5 else 0.0)
        a = abs(u)
        if a > w:
            return None
        if a <= 0.24 + (0.08 if 0.2 < s < 0.45 else 0):
            return CORE
        if a > w - 0.12:
            return EDGE
        return BODY if (int(s * 12) + int((u + 1) * 12)) % 2 == 0 or a < 0.45 else None

    c.paint(pixel)
    for k in range(3):
        c.at((-0.86, 0.88, -0.9)[k], ((k * 0.66 + f / FRAMES * 2) % 2) - 1, CORE, 3)


def spike(c, f):
    sway = math.sin(f * math.pi / 4) * 0.04
    c.poly([(-0.95, -1), (-0.6, -0.35), (-0.45, -0.4), (-0.22, 0.4), (sway, 0.99), (0.26, 0.35), (0.45, -0.3), (0.62, -0.22), (0.95, -1)], BODY, EDGE)
    c.poly([(-0.18, -1), (-0.1, -0.1), (sway, 0.85), (0.08, -0.2), (0.02, -1)], CORE)


def crack(c, f):
    """A length of a crack along the floor, which repeats to the right; light wells up in it."""
    knots = [0, 0.22, -0.2, 0.12, -0.26, 0.18, 0]
    for x in range(N):
        s = x / (N - 1) * 6
        i = min(5, int(s))
        v = knots[i] + (knots[i + 1] - knots[i]) * (s - i)
        for d, col, half in ((0, EDGE, 0.24), (1, BODY, 0.14), (2, CORE, 0.05)):
            for y in range(N):
                if abs(1 - (y + 0.5) / N * 2 - v) <= half:
                    if col != CORE or (x + f * 6) % 24 < 16:
                        c.put(x, y, col)
        if x % 16 == 7:
            for k in range(8):
                c.at(x / N * 2 - 1 + k * 0.012, v + (1 if x % 32 == 7 else -1) * k * 0.06, EDGE if k > 4 else BODY, 2)


def bolt(c, f):
    """A length of lightning, which repeats to the right and is another in every frame."""
    pts = [0] + [(hsh(f * 17 + i) - 0.5) * 1.3 for i in range(5)] + [0]
    for x in range(N):
        s = x / (N - 1) * 6
        i = min(5, int(s))
        v = pts[i] + (pts[i + 1] - pts[i]) * (s - i)
        v2 = pts[i] + (pts[i + 1] - pts[i]) * (min(1, s - i + 0.15))
        lo, hi = min(v, v2) - 0.09, max(v, v2) + 0.09
        for y in range(N):
            w = 1 - (y + 0.5) / N * 2
            if lo <= w <= hi:
                c.put(x, y, CORE)
            elif lo - 0.12 <= w <= hi + 0.12:
                c.put(x, y, BODY)
            elif lo - 0.2 <= w <= hi + 0.2 and (x + y) % 2 == 0:
                c.put(x, y, EDGE)


def beam(c, f):
    def pixel(u, v):
        a = abs(v)
        pulse = 1.0 if f % 4 < 2 else 0.82
        wave = 0.08 * math.sin((u + 1) * math.pi * 2 - f * math.pi / 2)
        if a <= 0.25 * pulse + wave * 0.5:
            return CORE
        if a <= 0.55 * pulse + wave:
            return BODY
        if a <= 0.8 * pulse + wave and (int((u + 1) * 24) + int((v + 1) * 24)) % 2 == 0:
            return EDGE
        s = ((u + 1) / 2 * 3 - f / FRAMES * 3) % 1
        if s < 0.12 and 0.84 <= a <= 0.96 and (v > 0) == ((u + 1) * 1.5 - f * 3 / FRAMES) % 2 < 1:
            return CORE
        return None

    c.paint(pixel)


def cut(c, f):
    """A tear in the air from left to right: dark round the middle colour round the light, widest past the middle."""
    def pixel(u, v):
        t = (u + 1) / 2
        shape = t / 0.6 if t < 0.6 else (1 - t) / 0.4
        jag = 0.05 if (int(t * 14) + f // 2) % 4 < 2 else -0.05
        half = 0.05 + 0.72 * shape
        a = abs(v - jag)
        if a <= half * 0.36:
            return CORE
        if a <= half:
            return BODY
        if a <= half + 0.16:
            return EDGE
        if int(t * 24) % 5 == (f // 2) % 5 and abs(a - half - 0.32) < 0.05:
            return BODY
        return None

    c.paint(pixel)


def drop(c, f):
    for k in range(40):
        v = -0.9 + k * 0.047
        c.at(0, v, CORE if v < -0.6 else BODY if v < 0.35 + (f % 2) * 0.2 else EDGE, 3 if v < -0.55 else 2)
    c.at(0, -0.88, CORE, 6)


def splash(c, f):
    r = 0.18 + f * 0.1
    for i in range(4):
        a = math.radians(i * 90)
        c.at(math.cos(a) * r, math.sin(a) * r, CORE if f < 2 else BODY if f < 5 else EDGE, 6 if f < 4 else 4)
        if f > 1:
            c.at(math.cos(a + 0.78) * r * 0.6, math.sin(a + 0.78) * r * 0.6, EDGE, 3)


# --- the hands: in sixteenths of their own height, x to the thumb and y to the fingers ---

def hand(curl):
    def draw(c, f):
        def uv(x, y):
            return x / 10.5, (y - 6.5) / 10.5

        def poly(points, col, rim=EDGE):
            c.poly([uv(x, y) for x, y in points], col, rim)

        def rect(x0, y0, x1, y1, col, rim=None):
            poly([(x0, y0), (x1, y0), (x1, y1), (x0, y1)], col, rim)

        t = f / FRAMES
        # The arm ends in nothing: smaller and smaller pieces of it, drifting.
        for i in range(9):
            x = ((i * 37) % 11 - 5) * 0.6
            y = -0.6 - (i * 53 % 7) * 0.45 - (t * 1.6 + i * 0.4) % 1.6 + 1.2
            h = 0.75 - (i % 3) * 0.18
            rect(x - h, y - h, x + h, y + h, BODY if i % 3 == 0 else EDGE)
        rect(-2.6, 0, 2.6, 3.0, EDGE)
        # Fingers behind the palm's top, bending towards one: they grow short as they close.
        curl_ = curl / 3
        xs, lengths = (3.35, 1.12, -1.12, -3.35), (6.2, 7.0, 6.5, 5.0)
        first, second = math.radians(curl_ * 82), math.radians(curl_ * 92 + 6)
        tips = []
        for x, length in zip(xs, lengths):
            knuckle = 9.4 + max(0.9, length * 0.56 * math.cos(first))
            rect(x - 0.98, 9.0, x + 0.98, knuckle, BODY, EDGE)
            tip = knuckle + length * 0.46 * math.cos(first + second)
            tips.append((x, knuckle, tip))
            if tip >= knuckle:
                rect(x - 0.9, knuckle - 0.2, x + 0.9, max(knuckle + 0.8, tip), BODY, EDGE)
                rect(x - 0.6, max(knuckle + 0.8, tip) - 1.1, x + 0.6, max(knuckle + 0.8, tip) - 0.3, CORE)
        # The palm, broader towards the knuckles.
        poly([(-3.6, 4.4), (3.6, 4.4), (4.5, 7.2), (4.5, 9.5), (-4.5, 9.5), (-4.5, 7.2)], BODY)
        for x, knuckle, tip in tips:
            if tip < knuckle:
                rect(x - 0.9, min(tip, knuckle - 2.2), x + 0.9, knuckle, BODY, EDGE)
                rect(x - 0.6, min(tip, knuckle - 2.2) + 0.3, x + 0.6, min(tip, knuckle - 2.2) + 1.0, CORE)
            rect(x - 0.7, 8.9, x + 0.7, 9.7, CORE)
        # The bracer with its band of light, and the eye.
        rect(-3.4, 2.8, 3.4, 4.6, BODY, EDGE)
        rect(-3.5, 3.4, 3.5, 4.0, CORE)
        if curl < 3:
            poly([(-2.6, 7.0), (0, 8.5), (2.6, 7.0), (0, 5.5)], CORE)
            rect(-0.5, 6.3, 0.5, 7.7, EDGE)
        # The thumb.
        open_, shut = (0.7, 0.72), (-0.15, 0.55)
        dx, dy = open_[0] + (shut[0] - open_[0]) * curl_, open_[1] + (shut[1] - open_[1]) * curl_
        n = math.hypot(dx, dy)
        dx, dy = dx / n, dy / n
        bx, by = dx * (1 - curl_ * 0.85) + -0.95 * curl_ * 0.85, dy * (1 - curl_ * 0.85) + 0.2 * curl_ * 0.85
        n = math.hypot(bx, by)
        bx, by = bx / n, by / n
        p0 = (3.7, 5.6)
        p1 = (p0[0] + dx * 3.4, p0[1] + dy * 3.4)
        p2 = (p1[0] + bx * 2.8, p1[1] + by * 2.8)
        for a, b, w in ((p0, p1, 1.2), (p1, p2, 1.0)):
            lx, ly = b[0] - a[0], b[1] - a[1]
            n = math.hypot(lx, ly) or 1
            ox, oy = -ly / n * w, lx / n * w
            poly([(a[0] + ox, a[1] + oy), (b[0] + ox, b[1] + oy), (b[0] - ox, b[1] - oy), (a[0] - ox, a[1] - oy)], BODY)
        rect(p2[0] - 0.6, p2[1] - 0.6, p2[0] + 0.6, p2[1] + 0.6, CORE)
    return draw


# --- the tree ---

def trunk(c, f):
    """The whole trunk from its foot to its fork, twice as broad below as above: light is ridges of bark."""
    def pixel(u, v):
        s = (v + 1) / 2
        half = 0.95 - 0.45 * s + (0.05 if int(s * 22) % 3 == 0 else 0) + (0.1 if s < 0.06 else 0)
        a = abs(u)
        if a > half:
            return None
        if a > half - 0.09:
            return EDGE
        strip = int((u / half + 1) * 4.5)
        seg = int(s * 16 + strip * 1.7)
        if strip % 2 == 0:
            return CORE if seg % 4 < 2 else BODY
        return EDGE if seg % 5 == 0 else BODY

    c.paint(pixel)


def clump(c, f):
    sway = math.sin(f * math.pi / 4) * 0.03
    leaves = [(0, -0.05, 0.62)] + [(math.cos(i * 0.9) * 0.6, math.sin(i * 0.9) * 0.4, 0.28 + 0.08 * hsh(i)) for i in range(7)]

    def pixel(u, v):
        inside = [(x, y, r) for x, y, r in leaves if abs(u - x - sway) + abs(v - y) * 1.15 <= r * 1.3 and math.hypot(u - x - sway, v - y) <= r * 1.1]
        if not inside:
            return None
        g = hsh(int((u + 1) * 12) * 31 + int((v + 1) * 12) * 7)
        if v < -0.18 + (g - 0.5) * 0.3:
            return EDGE
        if v > 0.25 + (g - 0.5) * 0.4:
            return CORE if g > 0.4 else BODY
        return BODY if g > 0.2 else EDGE

    c.paint(pixel)
    for i in range(8):
        a = i * math.pi / 4 + 0.3
        c.at(math.cos(a) * 0.86 + sway * 2, math.sin(a) * 0.66, CORE if i < 4 else BODY, 3)


def bark(c, f):
    """A length of root or bough, which repeats to the right."""
    def pixel(u, v):
        a = abs(v)
        half = 0.72 + (0.14 if int((u + 1) * 9) % 5 == 0 else 0)
        if a > half:
            return None
        if a > half - 0.16:
            return EDGE
        seg = int((u + 1) * 12 + (v + 1) * 2)
        return CORE if 0.1 < v < 0.42 and seg % 5 < 3 else EDGE if seg % 7 == 0 else BODY

    c.paint(pixel)


def leaf(c, f):
    a = f * math.pi / 4
    wide = 0.12 + 0.34 * abs(math.cos(a * 1.5))

    def pixel(u, v):
        x, y = u * math.cos(a) + v * math.sin(a), -u * math.sin(a) + v * math.cos(a)
        w = wide * (1 - (x / 0.9) ** 2)
        if abs(x) > 0.9 or abs(y) > w:
            return None
        return CORE if abs(y) < 0.07 else BODY if abs(y) < w * 0.6 else EDGE

    c.paint(pixel)


def katana(c, f):
    """Hilt to the left, point to the right, its edge down."""
    for x in range(N):
        t = (x + 0.5) / N
        bend = round(t * t * 3) * 2
        mid = N // 2 - bend
        if t < 0.2:
            for y in range(-2, 2):
                c.put(x, mid + y, EDGE if (x // 2) % 2 else BODY)
        elif t < 0.25:
            for y in range(-6, 6):
                c.put(x, mid + y, CORE if -5 < y < 4 else EDGE)
        else:
            thin = 1 if t > 0.9 else 0
            for y in range(-3 + thin, 0):
                c.put(x, mid + y, BODY)
            for y in range(0, 3 - thin):
                c.put(x, mid + y, CORE)
            c.put(x, mid - 4 + thin, EDGE)


def shard(c, f):
    a = f * math.pi / 8
    pts = [(-0.95, 0), (0, -0.38), (0.95, 0), (0, 0.9)]
    c.poly([(x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a)) for x, y in pts], BODY, EDGE)
    c.poly([(x * 0.45 * math.cos(a) - y * 0.45 * math.sin(a), x * 0.45 * math.sin(a) + y * 0.45 * math.cos(a)) for x, y in pts], CORE)


def solid(c, f):
    c.paint(lambda u, v: CORE)


SPANS = [90, 120, 150, 180, 300, 360]
ROWS = [arc(s, 0.24) for s in SPANS] + [arc(s, 0.38) for s in SPANS] + [
    thrust, spark, pop, wave, column, spike, crack, bolt, beam, cut, drop, splash,
    hand(0), hand(1), hand(2), hand(3), trunk, clump, bark, leaf, katana, shard, solid]


def main():
    sheet = Image.new("RGBA", (N * FRAMES * 3, N * len(ROWS)))
    for row, draw in enumerate(ROWS):
        for f in range(FRAMES):
            cell = Cell()
            draw(cell, f)
            for (x, y), layer in cell.px.items():
                sheet.putpixel(((layer * FRAMES + f) * N + x, row * N + y), (255, 255, 255, 255))
    sheet.save("src/main/resources/assets/killclaude/textures/fx/legendary.png")
    print(len(ROWS), "rows", sheet.size)


main()
