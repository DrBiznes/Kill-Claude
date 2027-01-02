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
    "k": (31, 30, 29, 255),        # outline
    "t": (143, 196, 179, 255),     # our teal
    "T": (214, 240, 230, 255),     # teal highlight
    "d": (79, 140, 124, 255),      # teal shadow
    "s": (140, 140, 140, 255),     # stone
    "S": (98, 98, 98, 255),        # stone mortar
    "g": (110, 86, 60, 255),       # dirt line
    "r": (229, 72, 77, 255),       # red
    "R": (255, 130, 120, 255),     # red highlight
    "b": (168, 112, 42, 255),      # chest wood
    "y": (240, 208, 64, 255),      # latch gold
    "w": (225, 225, 225, 255),     # white-ish
    "W": (255, 255, 255, 255),
    "e": (190, 190, 190, 255),     # door grey
    "i": (250, 249, 245, 255),     # ivory
    "o": (227, 218, 204, 255),     # oat
    "c": (217, 119, 87, 255),      # clay
    "C": (240, 162, 131, 255),     # clay highlight
    "D": (166, 79, 54, 255),       # clay shadow
    "n": (122, 184, 82, 255),      # leaf green
    "N": (78, 134, 58, 255),       # leaf shadow
    "p": (167, 118, 224, 255),     # chance purple
    "P": (112, 76, 164, 255),      # purple shadow
    "a": (127, 200, 255, 255),     # mountain blue
    "A": (74, 132, 190, 255),      # mountain shadow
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

# The strip's slot, its lit edge and the locator bar itself are drawn by ui_sprites.py.

# ---- Locator bar markers ----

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
    ".kkkkkkk.",
    "kCCCCCCCk",
    "kccccccck",
    "kcckykcck",
    "kkkkykkkk",
    "kcckkkcck",
    "kccccccck",
    "kDDDDDDDk",
    ".kkkkkkk.",
])

# The way back: a door with an arrow out of it.
grid("locator/exit", [
    ".kkkkkkk.",
    "kiiiiiiik",
    "kikkkkkik",
    "kikkckkik",
    "kikcckkkk",
    "kicccccck",
    "kikcckkkk",
    "kikkckkik",
    ".kkkkkkk.",
])

# White, tinted with the colour of the branch's wool.
grid("locator/branch", [
    "..kkkkk..",
    ".kWWWWWk.",
    "kWWkkkWWk",
    "kWkkkkkWk",
    "kWkkkkkWk",
    "kWkkkkkWk",
    "kWkkkkkWk",
    "kWkkkkkWk",
    "kkkkkkkkk",
])

# The starburst: bring the wool here. Two wider than the others, so that its rays stay apart.
grid("locator/monument", [
    ".....k.....",
    "..k.kck.k..",
    ".kckkckkck.",
    "..kckckck..",
    ".kkkccckkk.",
    "kccccccccck",
    ".kkkccckkk.",
    "..kckckck..",
    ".kckkckkck.",
    "..k.kck.k..",
    ".....k.....",
])

# Shops, only on the maps. The shopkeeper's: a market stall, striped awning over a counter.
grid("locator/shop", [
    ".kkkkkkk.",
    "kyWyWyWyk",
    "kyWyWyWyk",
    "kkkkkkkkk",
    ".kc...ck.",
    ".kc...ck.",
    "kkkkkkkkk",
    "kCCCCCCCk",
    "kkkkkkkkk",
])

# Food: a red awning over a steaming bowl.
grid("locator/food_shop", [
    ".kkkkkkk.",
    "krWrWrWrk",
    "kkkkkkkkk",
    "..wk.wk..",
    "...wk.wk.",
    "kkkkkkkkk",
    "kyyyyyyyk",
    ".kbbbbbk.",
    "..kkkkk..",
])

# The locals' shop: a teal awning, and one of them looking over the counter.
grid("locator/local_shop", [
    ".kkkkkkk.",
    "ktWtWtWtk",
    "ktWtWtWtk",
    "kkkkkkkkk",
    ".kiiiiik.",
    ".kikikik.",
    "kkkkkkkkk",
    "kCCCCCCCk",
    "kkkkkkkkk",
])

# The Shrine of Chance: a die.
grid("locator/chance_shrine", [
    ".kkkkkkk.",
    "kpppppppk",
    "kpWpppWpk",
    "kpppppppk",
    "kpppWpppk",
    "kpppppppk",
    "kpWpppWpk",
    "kPPPPPPPk",
    ".kkkkkkk.",
])

# The Copy Press: a card and its copy.
grid("locator/copy_press", [
    "kkkkkk...",
    "kooook...",
    "kookkkkkk",
    "kookiiiik",
    "kookiccik",
    "kkkkiiiik",
    "...kiccik",
    "...kiiiik",
    "...kkkkkk",
])

# The wild grove: a sprout.
grid("locator/grove", [
    ".kk...kk.",
    "knnk.knnk",
    "knNnknNnk",
    ".knNkNnk.",
    "..kkNkk..",
    "...kNk...",
    ".kkkNkkk.",
    "kgggggggk",
    "kkkkkkkkk",
])

# The combat shrine: crossed swords, red hilts.
grid("locator/combat_shrine", [
    "kk.....kk",
    "kWk...kWk",
    ".kWk.kWk.",
    "..kWkWk..",
    "...kWk...",
    ".kkWkWkk.",
    ".krrkrrk.",
    "krk...krk",
    "kk.....kk",
])

# The mountain shrine: a peak under snow.
grid("locator/mountain_shrine", [
    "....k....",
    "...kWk...",
    "..kWWWk..",
    "..kWaWk..",
    ".kaaaaak.",
    ".kaaaaak.",
    "kaaaaaaak",
    "kAAAAAAAk",
    "kkkkkkkkk",
])

grid("locator/bell", [
    "...kkk...",
    "..kyyyk..",
    ".kyWyyyk.",
    ".kyWyyyk.",
    ".kyyyyyk.",
    "kyyyyyyyk",
    "kkkkkkkkk",
    "...kyk...",
    "...kkk...",
])

# Somebody a new player is to talk to: a speech bubble with his mark in it.
grid("locator/task", [
    ".kkkkkkk.",
    "kiiiciiik",
    "kiiiciiik",
    "kiiiciiik",
    "kiiiiiiik",
    "kiiiciiik",
    ".kkkkkkk.",
    "..kik....",
    "..kk.....",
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
