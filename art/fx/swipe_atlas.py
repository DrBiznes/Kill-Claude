"""The swings of the Common melee weapons, drawn like the game's own sweep attack: white pixels over two greys, no colour.

One row for each kind of weapon in the order of kit/Swipe, eight frames of 32x32 in each. Run from the repo root:
    python art/fx/swipe_atlas.py
"""
import math
from PIL import Image

N, FRAMES = 32, 8
WHITE, LIGHT, SHADE = (255, 255, 255, 255), (222, 226, 230, 235), (166, 172, 180, 200)
ROWS = ["sword", "sabre", "great", "blunt", "pole", "ring", "spear", "dagger", "fist"]


def span(f, first, last, tail_starts=2):
    """Where the swing's head and tail are in this frame, as angles. The head runs ahead, the tail catches up."""
    head = min(1.0, (f + 1) / 3.5)
    tail = max(0.0, (f - tail_starts) / (FRAMES - tail_starts))
    return first + (last - first) * tail, first + (last - first) * head


def crescent(px, f, radius, width, first, last, squash=0.72, cy=-0.24, lag=0, peak=0.72, notch=0, tones=True):
    """An arc from the right hand to the left, seen a little from above: thin at its tail, broad behind its head."""
    g = f - lag
    if g < 0:
        return
    a0, a1 = span(g, first, last)
    if a1 - a0 < 4:
        return
    thin = 1.0 if g < 5 else 1.0 - (g - 4) * 0.2
    for y in range(N):
        for x in range(N):
            u = (x + 0.5) / N * 2 - 1
            v = (1 - (y + 0.5) / N * 2 - cy) / squash
            a = math.degrees(math.atan2(v, u))
            if a < -90:
                a += 360
            if not a0 <= a <= a1:
                continue
            s = (a - a0) / (a1 - a0)
            w = width * 1.3 * thin * (s / peak if s < peak else max(0.15, (1 - s) / (1 - peak)))
            if notch and int(s * notch) % 2 == 0 and s < 0.8:
                w *= 0.68
            depth = radius - math.hypot(u, v)
            if depth < 0 or depth > w:
                continue
            part = depth / w
            px[x, y] = WHITE if not tones or part < 0.45 else LIGHT if part < 0.75 else SHADE


def dot(px, u, v, colour, size=1):
    x, y = int((u + 1) / 2 * N), int((1 - v) / 2 * N)
    for dx in range(size):
        for dy in range(size):
            if 0 <= x + dx < N and 0 <= y + dy < N:
                px[x + dx, y + dy] = colour


def on_arc(angle, radius, squash=0.72, cy=-0.24):
    a = math.radians(angle)
    return math.cos(a) * radius, math.sin(a) * radius * squash + cy


def sword(px, f):
    crescent(px, f, 0.64, 0.09, 10, 165, lag=1, tones=False)
    crescent(px, f, 0.96, 0.36, -5, 185)


def sabre(px, f):
    crescent(px, f, 0.74, 0.12, 5, 170, lag=1)
    crescent(px, f, 0.98, 0.19, -12, 192, peak=0.8)
    if 2 <= f <= 4:
        u, v = on_arc(span(f, -12, 192)[1] + 4, 0.93)
        for d in (-2, -1, 0, 1, 2):
            dot(px, u + d / 16, v, WHITE)
            dot(px, u, v + d / 16, WHITE)


def great(px, f):
    crescent(px, f, 0.98, 0.56, 0, 180, squash=0.66, notch=7)
    if 2 <= f <= 5:
        a = span(f, 0, 180)[1]
        for back, out in ((0, 1.08), (22, 1.04), (48, 1.1)):
            u, v = on_arc(a - back, out + (f - 2) * 0.03, 0.66)
            dot(px, u, v, LIGHT, 2)


def blunt(px, f):
    """A short fat arc with the head of the weapon at the front of it, and the air it pushes behind."""
    crescent(px, f, 0.92, 0.44, 25, 158, squash=0.7, peak=0.86)
    if f < 5:
        a = span(f, 25, 158)[1]
        u, v = on_arc(a, 0.72, 0.7)
        half = 3 if f < 3 else 2
        for dx in range(-half, half):
            for dy in range(-half, half):
                if abs(dx + 0.5) + abs(dy + 0.5) < half * 1.7:
                    dot(px, u + dx / 16, v + dy / 16, WHITE if dy >= 0 else LIGHT)
    for lag, radius in ((1, 1.05), (2, 0.36)):
        crescent(px, f, radius, 0.08, 45, 135, squash=0.7, lag=lag, tones=False)


def pole(px, f):
    crescent(px, f, 0.68, 0.1, -10, 190, squash=0.55, lag=1, tones=False)
    crescent(px, f, 0.99, 0.24, -25, 205, squash=0.55, peak=0.82)


def ring(px, f):
    """All the way round, seen from above: it is laid flat, so it isn't squashed."""
    turn = f * 40
    for first in (0, 180):
        a0, a1 = first + turn, first + turn + min(175, 70 + f * 45) - max(0, f - 4) * 40
        for y in range(N):
            for x in range(N):
                u, v = (x + 0.5) / N * 2 - 1, 1 - (y + 0.5) / N * 2
                a = (math.degrees(math.atan2(v, u)) - a0) % 360
                if a1 - a0 < 4 or a > a1 - a0:
                    continue
                w = 0.26 * (0.2 + 0.8 * a / (a1 - a0))
                depth = 0.98 - math.hypot(u, v)
                if 0 <= depth <= w:
                    px[x, y] = WHITE if depth < w * 0.45 else LIGHT if depth < w * 0.75 else SHADE


def streak(px, f, length, width, v=0.0, lag=0):
    """A spike towards the right of the drawing, which is the way of the thrust."""
    g = f - lag
    if g < 0:
        return
    tip = -1 + length * min(1.0, (g + 1) / 2.5)
    tail = -1 + length * max(0.0, (g - 2) / 6.0)
    for x in range(N):
        u = (x + 0.5) / N * 2 - 1
        if not tail <= u <= tip:
            continue
        s = (u - tail) / max(0.01, tip - tail)
        half = width * (s / 0.8 if s < 0.8 else (1 - s) / 0.2)
        for y in range(N):
            away = abs(1 - (y + 0.5) / N * 2 - v)
            if away <= max(half, 0.032):
                px[x, y] = WHITE if away <= half * 0.4 or half < 0.07 else LIGHT if away <= half * 0.72 else SHADE


def spear(px, f):
    for side in (-0.4, 0.4):
        streak(px, f, 1.5, 0.05, side, lag=1)
    streak(px, f, 2.0, 0.22)
    if 2 <= f <= 4:
        for d in range(1, 5):
            for side in (-1, 1):
                dot(px, 0.72 - d * 0.09, side * (0.14 + d * 0.07), WHITE if f < 4 else LIGHT, 2)


def dagger(px, f):
    streak(px, f + 1, 1.9, 0.14)
    streak(px, f, 1.4, 0.04, 0.3)
    streak(px, f, 1.0, 0.04, -0.28, lag=1)


def fist(px, f):
    """A pop where the blow lands: a star that bursts and comes apart."""
    out = 0.28 + 0.13 * f
    inner = max(0.0, (f - 2) * 0.17)
    for i in range(8):
        a = math.radians(i * 45 + 12)
        far = out * (1.0 if i % 2 == 0 else 0.68)
        r = inner
        while r <= min(far, 0.98):
            dot(px, math.cos(a) * r - 0.03, math.sin(a) * r + 0.03, WHITE if r > far - 0.2 else LIGHT, 2 if f < 5 else 1)
            r += 0.04
    if f < 3:
        size = 0.34 - f * 0.07
        for y in range(N):
            for x in range(N):
                u, v = (x + 0.5) / N * 2 - 1, 1 - (y + 0.5) / N * 2
                if abs(u) + abs(v) <= size:
                    px[x, y] = WHITE


def main():
    sheet = Image.new("RGBA", (N * FRAMES, N * len(ROWS)))
    for row, name in enumerate(ROWS):
        for f in range(FRAMES):
            cell = Image.new("RGBA", (N, N))
            globals()[name](cell.load(), f)
            sheet.paste(cell, (f * N, row * N))
    sheet.save("src/main/resources/assets/killclaude/textures/fx/swipe.png")


main()
