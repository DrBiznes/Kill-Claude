"""Draws our keycaps and mouse buttons (docs/HUD_AND_UI.md §1b): a bitmap font, one picture to a character, that stands in a line of
text. The order of the sheet is the order of {@code NAMES} in client/hud/KeyCaps.java. Run from the repo root; needs Pillow.
Edit here, never the PNG or the json.

    python art/gui/keycaps.py
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
HIGH, CELL, COLUMNS, FIRST = 10, 32, 8, 0xE000


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


# The same colours as ui_sprites.py.
SLATE, IVORY, OAT, OAT_DARK, CLAY = rgb("1F1E1D"), rgb("FAF9F5"), rgb("E3DACC"), rgb("C9BFAE"), rgb("D97757")

# Five rows to a letter, three wide unless it needs more.
LETTERS = {
    "A": ".#./#.#/###/#.#/#.#", "B": "##./#.#/##./#.#/##.", "C": ".##/#../#../#../.##", "D": "##./#.#/#.#/#.#/##.",
    "E": "###/#../##./#../###", "F": "###/#../##./#../#..", "G": ".##/#../#.#/#.#/.##", "H": "#.#/#.#/###/#.#/#.#",
    "I": "###/.#./.#./.#./###", "J": "..#/..#/..#/#.#/.#.", "K": "#.#/#.#/##./#.#/#.#", "L": "#../#../#../#../###",
    "M": "#...#/##.##/#.#.#/#...#/#...#", "N": "#..#/##.#/#.##/#..#/#..#", "O": ".#./#.#/#.#/#.#/.#.", "P": "##./#.#/##./#../#..",
    "Q": ".#./#.#/#.#/##./.##", "R": "##./#.#/##./#.#/#.#", "S": ".##/#../.#./..#/##.", "T": "###/.#./.#./.#./.#.",
    "U": "#.#/#.#/#.#/#.#/###", "V": "#.#/#.#/#.#/#.#/.#.", "W": "#...#/#...#/#.#.#/##.##/#...#", "X": "#.#/#.#/.#./#.#/#.#",
    "Y": "#.#/#.#/.#./.#./.#.", "Z": "###/..#/.#./#../###",
    "0": "###/#.#/#.#/#.#/###", "1": ".#./##./.#./.#./###", "2": "##./..#/.#./#../###", "3": "##./..#/.#./..#/##.",
    "4": "#.#/#.#/###/..#/..#", "5": "###/#../##./..#/##.", "6": ".##/#../###/#.#/###", "7": "###/..#/.#./.#./.#.",
    "8": "###/#.#/###/#.#/###", "9": "###/#.#/###/..#/##.",
    "↑": ".#./###/.#./.#./.#.", "↓": ".#./.#./.#./###/.#.", "←": "...../.#.../#####/.#.../.....", "→": "...../...#./#####/...#./.....",
}
WORDS = ["SHIFT", "CTRL", "ALT", "SPACE", "TAB", "ESC", "ENTER", "CAPS", "BKSP", "DEL", "INS", "HOME", "END", "PGUP", "PGDN"]
KEYS = ([chr(c) for c in range(ord("A"), ord("Z") + 1)] + [str(n) for n in range(10)] + [f"F{n}" for n in range(1, 13)]
        + WORDS + ["↑", "↓", "←", "→"])
MICE = ["MOUSE_LEFT", "MOUSE_RIGHT", "MOUSE_MIDDLE", "MOUSE_4", "MOUSE_5"]


def cap(label):
    glyphs = [label] if label in LETTERS else list(label)
    rows = [LETTERS[g].split("/") for g in glyphs]
    text = sum(len(r[0]) for r in rows) + len(rows) - 1
    wide = max(9, text + 4)
    image = Image.new("RGBA", (wide, HIGH))
    for y in range(HIGH):
        for x in range(wide):
            if x in (0, wide - 1) and y in (0, HIGH - 1):
                continue
            edge = x in (0, wide - 1) or y in (0, HIGH - 1)
            image.putpixel((x, y), SLATE if edge else OAT_DARK if y == HIGH - 2 else IVORY)
    at = (wide - text + 1) // 2
    for r in rows:
        for y, row in enumerate(r):
            for x, c in enumerate(row):
                if c == "#":
                    image.putpixel((at + x, 2 + y), SLATE)
        at += len(r[0]) + 1
    return image


# A mouse seen from above: two buttons, the wheel between them, and the one meant in clay.
MOUSE = """
..#####..
.#ll#rr#.
#lll#rrr#
#lll#rrr#
#########
#.......#
#.......#
#.......#
.#.....#.
..#####..
"""


def mouse(which):
    image = Image.new("RGBA", (9, HIGH))
    for y, row in enumerate(MOUSE.split()):
        for x, c in enumerate(row):
            if c == ".":
                c_colour = IVORY
                # The thumb buttons, on the left side of the body.
                if x == 1 and ((which == "MOUSE_4" and y in (6, 7)) or (which == "MOUSE_5" and y == 5)):
                    c_colour = CLAY
                if y == 0 or (y in (1, 8) and x in (0, 8)) or (y == HIGH - 1):
                    continue
                image.putpixel((x, y), c_colour)
            elif c == "#":
                image.putpixel((x, y), SLATE)
            else:
                lit = (c == "l" and which == "MOUSE_LEFT") or (c == "r" and which == "MOUSE_RIGHT")
                image.putpixel((x, y), CLAY if lit else OAT)
    if which == "MOUSE_MIDDLE":
        for y in (1, 2, 3):
            for x in (3, 4, 5):
                image.putpixel((x, y), CLAY)
    return image


names = KEYS + MICE
pictures = [cap(k) for k in KEYS] + [mouse(m) for m in MICE]
rows = (len(names) + COLUMNS - 1) // COLUMNS
sheet = Image.new("RGBA", (CELL * COLUMNS, HIGH * rows))
for i, picture in enumerate(pictures):
    sheet.paste(picture, (CELL * (i % COLUMNS), HIGH * (i // COLUMNS)))
(ASSETS / "textures/font").mkdir(parents=True, exist_ok=True)
sheet.save(ASSETS / "textures/font/keys.png")

chars = ["".join(chr(FIRST + r * COLUMNS + c) if r * COLUMNS + c < len(names) else "\0" for c in range(COLUMNS)) for r in range(rows)]
font = {"providers": [{"type": "bitmap", "file": "killclaude:font/keys.png", "height": HIGH, "ascent": 8, "chars": chars},
                      {"type": "reference", "id": "minecraft:default"}]}
(ASSETS / "font/keys.json").write_text(json.dumps(font, indent=2) + "\n")
print(len(names), "caps")
