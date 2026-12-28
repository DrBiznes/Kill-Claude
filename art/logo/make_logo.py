"""Draws the main menu logo in its two looks. Run: python3 art/logo/make_logo.py  (needs Pillow)

"after" says KILL CLAUDE in blocky letters like Minecraft's own title: a lit face over a deep dark side, straight and warm.

"before" says CLAUDECRAFT and is real early AI slop. claudecraft_repainted.png came out of DALL-E Mini (2021, Apache 2.0, the "mega"
weights run with min-dalle): it was shown the word, drawn in orange and purple blocks, and painted it again, at every spot from the 40
pieces of picture most like what stood there. This script only cuts it off its white paper, not too neatly, and gives it the
outline the other logo has.
"""
import random
from collections import deque
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFilter

HERE = Path(__file__).resolve().parent
OUT = HERE.parents[1] / "src/main/resources/assets/killclaude/textures/gui/title"
FONT = {
    "K": ["##..##", "##..##", "##.##.", "####..", "##.##.", "##..##", "##..##"],
    "I": ["##", "##", "##", "##", "##", "##", "##"],
    "L": ["##...", "##...", "##...", "##...", "##...", "#####", "#####"],
    "C": [".####.", "######", "##..##", "##....", "##..##", "######", ".####."],
    "A": [".####.", "######", "##..##", "######", "######", "##..##", "##..##"],
    "U": ["##..##", "##..##", "##..##", "##..##", "##..##", "######", ".####."],
    "D": ["#####.", "######", "##..##", "##..##", "##..##", "######", "#####."],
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


def crumbs(mask, least):
    """Takes out what is left of the paper: spots of fewer pixels than this."""
    px, (w, h), seen = mask.load(), mask.size, set()
    for start in ((x, y) for y in range(h) for x in range(w)):
        if not px[start] or start in seen:
            continue
        spot, todo = [], deque([start])
        seen.add(start)
        while todo:
            x, y = todo.popleft()
            spot.append((x, y))
            for near in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
                if 0 <= near[0] < w and 0 <= near[1] < h and px[near] and near not in seen:
                    seen.add(near)
                    todo.append(near)
        if len(spot) < least:
            for at in spot:
                px[at] = 0


def slop():
    img = Image.open(HERE / "claudecraft_repainted.png").convert("RGB")
    r, g, b = img.split()
    light = ImageChops.lighter(ImageChops.lighter(r, g), b)
    dark = ImageChops.darker(ImageChops.darker(r, g), b)
    pale = ImageChops.multiply(dark.point(lambda v: 255 * (v > 168)), ImageChops.subtract(light, dark).point(lambda v: 255 * (v < 52)))
    # Only what hangs together with the edge is paper. White inside a letter stays, as in any bad cut-out.
    paper = Image.new("L", (img.width + 2, img.height + 2), 255)
    paper.paste(pale.filter(ImageFilter.MedianFilter(5)), (1, 1))
    ImageDraw.floodfill(paper, (0, 0), 128)
    word = paper.crop((1, 1, img.width + 1, img.height + 1)).point(lambda v: 255 * (v != 128))
    crumbs(word, 1600)
    soft = ImageFilter.GaussianBlur(1)
    out = Image.new("RGBA", img.size, (18, 14, 24, 0))
    for picture, mask in ((Image.new("RGB", img.size, (18, 14, 24)), word.filter(ImageFilter.MaxFilter(7))), (img, word.filter(ImageFilter.MinFilter(3)))):
        layer = picture.convert("RGBA")
        layer.putalpha(mask.filter(soft))
        out.alpha_composite(layer)
    return out


def vanilla_slot():
    """Our logo where Minecraft keeps its own, for the vanilla screens that draw it (the first-launch one)."""
    out = OUT.parents[3] / "minecraft/textures/gui/title"
    out.mkdir(parents=True, exist_ok=True)
    img = Image.new("RGBA", (1024, 256))  # 256x64 in the game, of which the top 44 rows are drawn
    img.alpha_composite(Image.open(OUT / "logo_before.png").crop((0, 34, 1024, 218)).resize((979, 176), Image.LANCZOS), (22, 0))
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
# Smooth when it is made smaller: this one is a picture, not pixel art.
(OUT / "logo_before.png.mcmeta").write_text('{"texture": {"blur": true, "clamp": true}}\n')
vanilla_slot()
icon()
