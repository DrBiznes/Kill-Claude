"""The effect sprites of the Uncommon melee weapons (kit/client/UncommonFxClient): flat pixel art in the manner of the Common swipes.

A sprite has eight frames of 48x48 and three rows, one for each tone of a weapon's palette (light, body, edge), each drawn in white
to be tinted. The order of SPRITES is the order of the client's Sprite. Run from the repo root:
    python art/fx/uncommon_atlas.py
"""
import math
from PIL import Image

N, FRAMES = 48, 8
CORE, BODY, EDGE = 0, 1, 2


def each():
    """Every pixel with its place, u to the right and v up, both -1 to 1."""
    for y in range(N):
        for x in range(N):
            yield x, y, (x + 0.5) / N * 2 - 1, 1 - (y + 0.5) / N * 2


def tone(part):
    """From the outer rim inwards."""
    return CORE if part < 0.3 else BODY if part < 0.72 else EDGE


def arc(span, heavy):
    """A crescent seen from above, ahead to the right; the head sweeps from -span/2 to span/2 and the tail follows."""
    def draw(px, f):
        u_time = f / FRAMES
        head = min(1.0, (f + 0.7) / 2.6)
        tail = max(0.0, (u_time - 0.45) / 0.55)
        full = span >= 360
        width = (0.38 if heavy else 0.27) * (0.7 if full else 1)
        for x, y, u, v in each():
            r = math.hypot(u, v)
            s = (math.degrees(math.atan2(v, u)) + span / 2) / span
            if full:
                s %= 1
            if not tail - 0.02 <= s <= head + 0.02:
                continue
            w = width * (0.25 + 0.75 * min(1, s * 1.5)) * (0.6 if s > 0.9 else 1)
            depth = 0.94 - r
            if 0 <= depth <= w:
                px[x, y] = tone(depth / w)
        if heavy and f < 6:
            for i in range(5):
                s = (i + 0.5) / 5
                if tail <= s <= head:
                    a = math.radians(s * span - span / 2)
                    r = 0.955 + f * 0.006
                    dot(px, math.cos(a) * r, math.sin(a) * r, CORE if i % 2 == 0 else BODY, 2)
    return draw


def dot(px, u, v, colour, size=1):
    x, y = int((u + 1) / 2 * N), int((1 - v) / 2 * N)
    for dx in range(size):
        for dy in range(size):
            if 0 <= x + dx < N and 0 <= y + dy < N:
                px[x + dx, y + dy] = colour


def ring(px, f):
    """Dashes that run out, a thin dark line behind them: never a whole circle, which is an enemy's warning."""
    for x, y, u, v in each():
        r = math.hypot(u, v)
        part = (math.degrees(math.atan2(v, u)) + f * 4) % 30 / 30
        if 0.86 <= r <= 0.98 and part < 0.62:
            px[x, y] = CORE if r > 0.93 else BODY
        elif 0.74 <= r <= 0.79 and (part + 0.4) % 1 < 0.6:
            px[x, y] = EDGE


def mote(px, f):
    """A speck: a square with a cross on it that shrinks."""
    half = max(0.25, 0.75 - f * 0.07)
    for x, y, u, v in each():
        a, b = abs(u), abs(v)
        if max(a, b) <= half * 0.6 or (min(a, b) <= half * 0.25 and max(a, b) <= half):
            px[x, y] = CORE


def star(px, f):
    out = 0.3 + f * 0.09
    for i in range(8):
        a = math.radians(i * 45)
        main = i % 2 == 0
        far = min(0.9, out * (1 if main else 0.65))
        for k in range(8):
            r = far - k * 0.05
            if r > f * 0.08:
                dot(px, math.cos(a) * r - 0.04, math.sin(a) * r + 0.04, CORE if k < 3 and main else BODY if k < 5 else EDGE, 4 if k < 3 and main else 2)
    if f < 4:
        for x, y, u, v in each():
            if abs(u) + abs(v) <= 0.36 - f * 0.08:
                px[x, y] = CORE


def chevron(px, f):
    """An arrow head that points right."""
    for x, y, u, v in each():
        d = (0.75 - abs(v) * 1.2) - u
        if abs(v) <= 0.85 and 0 <= d <= 0.48:
            px[x, y] = CORE if d < 0.17 else BODY if d < 0.33 else EDGE


def line(px, f):
    for x, y, u, v in each():
        if abs(v) <= 0.9:
            px[x, y] = CORE if abs(v) < 0.4 else EDGE


def spike(px, f):
    """A stake of stone or light, broad at the foot, stepped to a point."""
    for x, y, u, v in each():
        up = (v + 1) / 2
        step = math.floor(up * 6) / 6
        half = 0.92 * (1 - step * 0.9)
        if abs(u) <= half:
            px[x, y] = CORE if up > 0.72 or (u < -half * 0.35 and up > 0.2) else BODY if u < half * 0.35 else EDGE


def pillar(px, f):
    """A column that streams upwards; it repeats from top to bottom."""
    for x, y, u, v in each():
        a = abs(u)
        flow = (y + f * 6) % 24
        if a <= 0.28:
            px[x, y] = CORE
        elif a <= 0.6 + (0.14 if flow < 12 else 0) and (x + y // 4) % 2 == 0:
            px[x, y] = BODY
        elif a <= 0.9 and flow < 6 and x % 3 == 0:
            px[x, y] = EDGE


def crack(px, f):
    for x, y, u, v in each():
        jag = (abs((x % 16) - 8) - 4) / N * 1.6
        d = abs(v - jag)
        if d <= 0.16:
            px[x, y] = BODY
        elif d <= 0.4:
            px[x, y] = EDGE
        if d <= 0.1 and x % 24 < 5:
            px[x, y] = CORE


def beam(px, f):
    for x, y, u, v in each():
        a = abs(v)
        if a <= 0.2:
            px[x, y] = CORE
        elif a <= 0.4:
            px[x, y] = BODY
        elif a <= 0.6 and (x + y) % 2 == 0:
            px[x, y] = EDGE
        pip = (x - f * 6) % N
        if pip < 5 and 0.7 <= a <= 0.95 and (v > 0) == ((x - f * 6) % (N * 2) < N):
            px[x, y] = CORE


def links(px, f):
    for x, y, u, v in each():
        k = x % 24
        if k < 15:
            if (abs(v) <= 0.9 and abs(v) >= 0.4) or (k < 3 or k >= 12) and abs(v) <= 0.9:
                px[x, y] = BODY
        elif abs(v) <= 0.3:
            px[x, y] = EDGE
        if k < 12 and 0.65 <= v <= 0.9 and k > 2:
            px[x, y] = CORE


def cord(px, f):
    """Two strands wound round each other, with a light knot."""
    for x, y, u, v in each():
        wave = math.sin(x / N * math.pi * 4) * 0.45
        for sign, colour in ((1, BODY), (-1, EDGE)):
            if abs(v - sign * wave) <= 0.3:
                px[x, y] = colour
        if x % 48 < 6 and abs(v) <= 0.6:
            px[x, y] = CORE


def hook(px, f):
    """A hook with two barbs, pointing right."""
    for x, y, u, v in each():
        a = abs(v)
        if -0.9 <= u <= 0.8 and a <= 0.12:
            px[x, y] = CORE
        if -0.1 <= u <= 0.85 and abs(a - (0.85 - u) * 0.75) <= 0.13:
            px[x, y] = BODY
        if -0.35 <= u <= -0.05 and 0.6 <= a <= 0.8:
            px[x, y] = EDGE


HAND = (
    "........cc..cc..........",
    ".....cc.cb..cb..........",
    ".....cb.bb..bb.cc.......",
    ".....bb.bb..bb.cb.......",
    ".....bb.bb..bb.bb.......",
    ".....ee.ee..ee.bb.......",
    ".....bb.bb..bb.ee.......",
    ".....bbbbbbbbbbbb.......",
    ".....bbbbbbbbbbbb...cc..",
    ".....bbbeeeeeebbb..cbb..",
    ".....bbecccccebbb.bbb...",
    ".....bbecceccebbbbbe....",
    ".....bbecccccebbbbb.....",
    ".....bbbeeeeeebbbe......",
    "......bbbbbbbbbbe.......",
    "......eeeeeeeeee........",
    ".....bbbbbbbbbbbb.......",
    ".....cccccccccccc.......",
    ".....bbbbbbbbbbbb.......",
    "......eeeeeeeeee........")


def hand(px, f):
    tones = {"c": CORE, "b": BODY, "e": EDGE}
    for r, row in enumerate(HAND):
        for c, ch in enumerate(row):
            if ch in tones:
                for dx in range(2):
                    for dy in range(2):
                        px[c * 2 + dx, r * 2 + dy] = tones[ch]
    # Its arm ends in nothing: pieces that drift down.
    for i in range(5):
        u = -0.4 + (i * 37 % 11) / 14
        v = -0.7 - ((f / FRAMES + i * 0.23) % 1) * 0.25
        dot(px, u, v, BODY if i % 2 else EDGE, 4 - i % 3)


SPRITES = [arc(90, False), arc(140, False), arc(180, False), arc(360, False),
           arc(90, True), arc(140, True), arc(180, True), arc(360, True),
           ring, mote, star, chevron, line, spike, pillar, crack, beam, links, cord, hook, hand]


def main():
    sheet = Image.new("RGBA", (N * FRAMES, N * 3 * len(SPRITES)))
    out = sheet.load()
    for i, draw in enumerate(SPRITES):
        for f in range(FRAMES):
            cell = {}
            draw(cell, f)
            for (x, y), colour in cell.items():
                out[f * N + x, (i * 3 + colour) * N + y] = (255, 255, 255, 255)
    sheet.save("src/main/resources/assets/killclaude/textures/fx/uncommon.png")


main()
