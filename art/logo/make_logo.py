"""Draws the main menu logo in its two looks. Run: python3 art/logo/make_logo.py  (needs Pillow)

Blocky letters like Minecraft's own title: a lit face over a deep dark side. "after" is straight and warm.
"after" says KILL CLAUDE. "before" says CLAUDECRAFT, made by something that did not look closely: a shiny purple fade
over everything, one letter crooked, one mirrored, one with a bar too many, and sparkles.
"""
import random
from pathlib import Path
from PIL import Image, ImageOps

OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/killclaude/textures/gui/title"
FONT = {
    "K": ["##..##", "##..##", "##.##.", "####..", "##.##.", "##..##", "##..##"],
    "I": ["##", "##", "##", "##", "##", "##", "##"],
    "L": ["##...", "##...", "##...", "##...", "##...", "#####", "#####"],
    "C": [".####.", "######", "##..##", "##....", "##..##", "######", ".####."],
    "A": [".####.", "######", "##..##", "######", "######", "##..##", "##..##"],
    "U": ["##..##", "##..##", "##..##", "##..##", "##..##", "######", ".####."],
    "D": ["#####.", "######", "##..##", "##..##", "##..##", "######", "#####."],
    "R": ["#####.", "######", "##..##", "#####.", "##.##.", "##..##", "##..##"],
    "F": ["######", "######", "##....", "####..", "##....", "##....", "##...."],
    "T": ["######", "######", "..##..", "..##..", "..##..", "..##..", "..##.."],
    "t": ["######", "######", "..##..", ".####.", "..##..", "..##..", "..###."],  # the slop T
    "E": ["######", "######", "##....", "####..", "##....", "######", "######"],
}
CELL, DEPTH = 7, 7


def letter(ch, face, side, rng):
    rows = FONT[ch]
    w, h = len(rows[0]) * CELL, len(rows) * CELL
    out = Image.new("RGBA", (w + 4, h + DEPTH + 4))
    on = lambda x, y: 0 <= x < w and 0 <= y < h and rows[y // CELL][x // CELL] == "#"
    px = out.load()
    # Outline and side first, then the face over them.
    for y in range(h):
        for x in range(w):
            if on(x, y):
                for dy in range(-2, DEPTH + 3):
                    for dx in (-2, -1, 0, 1, 2):
                        px[x + 2 + dx, max(0, min(out.height - 1, y + 2 + dy))] = (18, 14, 24, 255)
    for y in range(h):
        for x in range(w):
            if on(x, y):
                for d in range(1, DEPTH + 1):
                    px[x + 2, y + 2 + d] = tuple(int(c * (1 - 0.05 * d)) for c in side) + (255,)
    grain = {}
    for y in range(h):
        for x in range(w):
            if not on(x, y):
                continue
            k = grain.setdefault((x // 3, y // 3), rng.uniform(-0.07, 0.07))
            shade = 1.08 - 0.22 * y / h + k
            if not on(x, y - 2) or not on(x - 2, y):
                shade += 0.16
            elif not on(x, y + 2) or not on(x + 2, y):
                shade -= 0.14
            px[x + 2, y + 2] = tuple(max(0, min(255, int(c * shade))) for c in face) + (255,)
    return out


def mix(a, b, t):
    return tuple(int(x + (y - x) * t) for x, y in zip(a, b))


def clean():
    rng = random.Random(7)
    img = Image.new("RGBA", (512, 128))
    x = 4
    for word, face, side in (("KILL", (240, 236, 226), (120, 112, 108)), ("CLAUDE", (222, 128, 88), (120, 58, 40))):
        for ch in word:
            img.alpha_composite(letter(ch, face, side, rng), (x, 30))
            x += len(FONT[ch][0]) * CELL + 4
        x += 16
    return img


def sparkle(img, cx, cy, r):
    px = img.load()
    for dy in range(-r, r + 1):
        for dx in range(-r, r + 1):
            if (abs(dx) + 1) * (abs(dy) + 1) <= r + 1:
                px[cx + dx, cy + dy] = (255, 250, 214, 255)


def slop():
    global CELL
    CELL = 6
    rng = random.Random(7)
    img = Image.new("RGBA", (512, 128))
    x = 4
    word = "CLAUDECRAFt"
    for i, ch in enumerate(word):
        t = i / (len(word) - 1)
        face = mix((236, 142, 104), (150, 96, 236), t)
        side = mix((112, 52, 60), (58, 30, 112), t)
        glyph = letter(ch, face, side, rng)
        # A plastic shine across the middle, the same on every letter.
        px = glyph.load()
        for gy in range(9, 15):
            for gx in range(glyph.width):
                c = px[gx, gy]
                if c[3] and sum(c[:3]) > 200:
                    px[gx, gy] = mix(c[:3], (255, 255, 255), 0.38) + (255,)
        y = 34
        if i == 2:
            glyph, y = glyph.rotate(-10, Image.NEAREST, expand=True), y + 4
        if i == 5:
            glyph = ImageOps.mirror(glyph)
        if i == 7:  # An R that came out a size too big.
            glyph, y = glyph.resize((glyph.width, int(glyph.height * 1.18)), Image.NEAREST), y - 8
        img.alpha_composite(glyph, (x, y))
        x += len(FONT[ch][0]) * CELL + (4 if i != 9 else -2)  # the F runs into the T
    for cx, cy, r in ((x + 12, 36, 9), (x + 24, 56, 5), (180, 26, 5)):
        sparkle(img, cx, cy, r)
    print("ClaudeCraft ends at", x)
    return img


def vanilla_slot():
    """Our logo where Minecraft keeps its own, for the vanilla screens that draw it (the first-launch one)."""
    out = OUT.parents[3] / "minecraft/textures/gui/title"
    out.mkdir(parents=True, exist_ok=True)
    ours = Image.open(OUT / "logo_before.png").crop((0, 20, 500, 108))
    img = Image.new("RGBA", (512, 128))
    img.alpha_composite(ours, (6, 0))  # 256x64 in the game, of which the top 44 rows are drawn
    img.save(out / "minecraft.png")
    Image.new("RGBA", (128, 16)).save(out / "edition.png")


def icon():
    """The window's icon: the Host Tower's screen and its smile, 16 pixels wide."""
    img = Image.new("RGBA", (16, 16), (222, 128, 88, 255))
    px = img.load()
    for i in range(16):
        px[i, 0] = px[0, i] = (244, 170, 128, 255)
        px[i, 15] = px[15, i] = (150, 74, 50, 255)
    for y in range(2, 14):
        for x in range(2, 14):
            px[x, y] = (24, 20, 32, 255)
    for x, y in ((5, 5), (5, 6), (10, 5), (10, 6), (4, 9), (5, 10), (6, 10), (7, 10), (8, 10), (9, 10), (10, 10), (11, 9)):
        px[x, y] = (255, 240, 206, 255)
    for size in (16, 32, 48, 128):
        img.resize((size, size), Image.NEAREST).save(OUT / f"icon_{size}.png")


OUT.mkdir(parents=True, exist_ok=True)
clean().save(OUT / "logo_after.png")
slop().save(OUT / "logo_before.png")
vanilla_slot()
icon()
