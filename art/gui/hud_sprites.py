"""Draws the HUD sprites for the mobility strip and the locator bar (docs/HUD_AND_UI.md).

Pixel art in the vanilla HUD manner: small icons, dark outline, one highlight. Writes into
src/main/resources/assets/killclaude/textures/gui/sprites/hud/. Run from the repo root:

    python art/gui/hud_sprites.py

Needs Pillow. Edit the grids here and re-run; never hand-edit the PNGs.
"""
from pathlib import Path

from PIL import Image

OUT = Path("src/main/resources/assets/killclaude/textures/gui/sprites/hud")

# Palette. Teal is the player colour, red the warning colour (HUD_AND_UI §1.5).
P = {
    ".": None,
    "k": (24, 24, 24, 255),        # outline
    "t": (31, 224, 204, 255),      # teal
    "T": (150, 255, 240, 255),     # teal highlight
    "d": (16, 128, 116, 255),      # teal shadow
    "s": (140, 140, 140, 255),     # stone
    "S": (98, 98, 98, 255),        # stone mortar
    "g": (110, 86, 60, 255),       # dirt line
    "r": (220, 48, 48, 255),       # red
    "R": (255, 130, 120, 255),     # red highlight
    "b": (168, 112, 42, 255),      # chest wood
    "y": (240, 208, 64, 255),      # latch gold
    "w": (225, 225, 225, 255),     # white-ish
    "W": (255, 255, 255, 255),
    "e": (190, 190, 190, 255),     # door grey
}


def grid(name, rows):
    h = len(rows)
    w = len(rows[0])
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == w, f"{name}: row {y} is {len(row)} wide, expected {w}"
        for x, ch in enumerate(row):
            if P[ch] is not None:
                img.putpixel((x, y), P[ch])
    path = OUT / f"{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


# ---- Mobility strip: 16x16 icons drawn inside the vanilla 18x18 hotbar-indicator frame ----

grid("move/jump", [
    "................",
    ".......kk.......",
    "......kTTk......",
    ".....kTttTk.....",
    "....kTtkktTk....",
    "...kTtk..ktTk...",
    "...ktk....ktk...",
    "....k......k....",
    ".......kk.......",
    "......ktTk......",
    ".....kttttk.....",
    "....kttkkttk....",
    "...kttk..kttk...",
    "...kdk....kdk...",
    "....k......k....",
    "................",
])

grid("move/wall_kick", [
    "kkkk............",
    "ksSk............",
    "kssk.......kkkk.",
    "kSSk.......kTTk.",
    "kssk......kkttk.",
    "kssk.....kttdtk.",
    "kSSk....kttkktk.",
    "kssk...kttk.kk..",
    "kssk..kttk......",
    "kSSk.kttk.......",
    "kssk.ktk........",
    "kssk..k.........",
    "kSSk............",
    "kssk............",
    "kssk............",
    "kkkk............",
])

grid("move/slam", [
    "......kkkk......",
    "......kTtk......",
    "......kttk......",
    "......kttk......",
    "......kttk......",
    "...kkkkttkkkk...",
    "...kTttttttdk...",
    "....kttttttk....",
    ".....kttttk.....",
    "..k...kttk...k..",
    ".kTk...kk...kTk.",
    "..k..........k..",
    "kkkkkkkkkkkkkkkk",
    "kggggggggggggggk",
    "kkkkkkkkkkkkkkkk",
    "................",
])

grid("move/leap", [
    "................",
    "................",
    "......kkkk......",
    "....kkTTTTkk....",
    "...kTtkkkkttk...",
    "..kTtk....kttk..",
    "..ktk......ktk..",
    ".kttk......ktk..",
    ".ktk......kktkkk",
    ".ktk......kttttk",
    ".kk........kttk.",
    "............kk..",
    "................",
    "kkkkk...........",
    "kgggk...........",
    "kkkkk...........",
])

# A 22x22 slot in the vanilla hotbar's manner (our own drawing): black edge, grey bevel lit from
# the top-left, a dark see-through well for the 16x16 icon at (3, 3).
def slot_sprite():
    n = 22
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    for y in range(n):
        for x in range(n):
            ring = min(x, y, n - 1 - x, n - 1 - y)
            # On the ring's top or left edge (not the bottom/right ones).
            top_left = (y == ring or x == ring) and x < n - 1 - ring and y < n - 1 - ring
            if ring == 0:
                c = (0, 0, 0, 255)
            elif ring == 1:
                c = (196, 196, 196, 255) if top_left else (140, 140, 140, 255)
            elif ring == 2:
                c = (110, 110, 110, 255) if top_left else (126, 126, 126, 255)
            else:
                c = (8, 8, 5, 186)
            img.putpixel((x, y), c)
    path = OUT / "move/slot.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


slot_sprite()

# Teal ring drawn over the slot's bevel when the move can be done right now.
frame = (["." * 22]
         + [".T" + "t" * 18 + "T."]
         + [".t" + "." * 18 + "t." for _ in range(18)]
         + [".T" + "t" * 18 + "T."]
         + ["." * 22])
grid("move/frame_ready", frame)

# ---- Locator bar: sits in the vanilla XP bar's place, 182x5 ----

bar_rows = []
for y in range(5):
    row = []
    for x in range(182):
        if y in (0, 4) or x in (0, 181):
            ch = "k"
        elif x in (90, 91):
            ch = "e"  # centre notch: straight ahead
        elif y == 1:
            ch = "S"
        else:
            ch = "k"
        row.append(ch)
    bar_rows.append("".join(row))
P["k"] = (24, 24, 24, 255)
grid("locator/bar", bar_rows)

grid("locator/guardian", [
    "..kkkkk..",
    ".kRrrrrk.",
    "krrrrrrrk",
    "krkkrkkrk",
    "krkkrkkrk",
    "krrrkrrrk",
    ".krrrrrk.",
    ".krkrkrk.",
    "..kkkkk..",
])

grid("locator/chest", [
    ".........",
    ".kkkkkkk.",
    "kbbbbbbbk",
    "kbbbbbbbk",
    "kkkkykkkk",
    "kbbbybbbk",
    "kbbbbbbbk",
    "kbbbbbbbk",
    ".kkkkkkk.",
])

grid("locator/exit", [
    ".kkkkkkk.",
    ".kwwwwwk.",
    ".keeeeek.",
    ".keeeeek.",
    ".keeeekk.",
    ".keeeeek.",
    ".keeeeek.",
    ".keeeeek.",
    ".kkkkkkk.",
])

grid("locator/arrow_up", [
    "...k...",
    "..kWk..",
    ".kWWWk.",
    "kkkkkkk",
])

grid("locator/arrow_down", [
    "kkkkkkk",
    ".kWWWk.",
    "..kWk..",
    "...k...",
])

grid("locator/edge_left", [
    "...k",
    "..kk",
    ".kWk",
    "kWWk",
    ".kWk",
    "..kk",
    "...k",
])

grid("locator/edge_right", [
    "k...",
    "kk..",
    "kWk.",
    "kWWk",
    "kWk.",
    "kk..",
    "k...",
])

print("wrote sprites to", OUT)
