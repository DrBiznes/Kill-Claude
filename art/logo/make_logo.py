"""Draws the main menu logo in its two looks. Run: python3 art/logo/make_logo.py  (needs Pillow)

Blocky letters like Minecraft's own title: a lit face over a deep dark side. "after" is straight and warm.
"before" is the same sign, redone by something that did not look closely: colder, one letter crooked and one mirrored.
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


def logo(name, kill, claude, wrong):
    rng = random.Random(7)
    img = Image.new("RGBA", (512, 128))
    x = 4
    for word, (face, side) in (("KILL", kill), ("CLAUDE", claude)):
        for i, ch in enumerate(word):
            glyph = letter(ch, face, side, rng)
            y = 30
            if wrong and word == "CLAUDE" and i == 2:
                glyph = glyph.rotate(-9, Image.NEAREST, expand=True)
                y += 5
            if wrong and word == "CLAUDE" and i == 5:
                glyph = ImageOps.mirror(glyph)
            img.alpha_composite(glyph, (x, y))
            x += len(FONT[ch][0]) * CELL + 4
        x += 16
    assert x - 20 <= 512, x
    OUT.mkdir(parents=True, exist_ok=True)
    img.save(OUT / f"logo_{name}.png")


def vanilla_slot():
    """Our logo where Minecraft keeps its own, for the vanilla screens that draw it (the first-launch one)."""
    out = OUT.parents[3] / "minecraft/textures/gui/title"
    out.mkdir(parents=True, exist_ok=True)
    ours = Image.open(OUT / "logo_before.png").crop((0, 20, 436, 108))
    img = Image.new("RGBA", (512, 128))
    img.alpha_composite(ours, (38, 0))  # 256x64 in the game, of which the top 44 rows are drawn
    img.save(out / "minecraft.png")
    Image.new("RGBA", (128, 16)).save(out / "edition.png")


logo("after", ((240, 236, 226), (120, 112, 108)), ((222, 128, 88), (120, 58, 40)), False)
logo("before", ((206, 204, 216), (92, 90, 110)), ((190, 118, 104), (84, 48, 66)), True)
vanilla_slot()
