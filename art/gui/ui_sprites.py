"""Draws our UI skin (docs/HUD_AND_UI.md §1): the shared boxes, stars and faces of the HUD, the letter
Tokens, and our versions of Minecraft's own widgets, hotbar, toasts and containers.

Files under assets/minecraft replace the vanilla ones for every screen, the way a resource pack would, and a
player's own resource pack still goes on top. Run from the repo root; needs Pillow. Edit here, never the PNGs.

    python art/gui/ui_sprites.py
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets")
UI = ASSETS / "killclaude/textures/gui/sprites/hud"
MC = ASSETS / "minecraft/textures/gui"


def rgb(code, a=255):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (a,)


SLATE, SLATE2, SLATE3 = rgb("1F1E1D"), rgb("30302E"), rgb("4D4C48")
IVORY, OAT, OAT2 = rgb("FAF9F5"), rgb("E3DACC"), rgb("C9BFAE")
CLAY, CLAY_LIGHT, CLAY_DARK = rgb("D97757"), rgb("F0A283"), rgb("A64F36")
GOLD, RED, GREY, WHITE = rgb("FFC83D"), rgb("E5484D"), rgb("8A877E"), rgb("FFFFFF")
SEE_THROUGH = SLATE[:3] + (225,)
CLEAR = (0, 0, 0, 0)


def new(w, h=None, c=CLEAR):
    return Image.new("RGBA", (w, h or w), c)


def fill(img, x, y, w, h, c):
    img.paste(c, (x, y, x + w, y + h))


def box(img, x, y, w, h, edge, inside):
    """One pixel of edge with the corners clipped, and nothing else."""
    fill(img, x + 1, y, w - 2, h, edge)
    fill(img, x, y + 1, w, h - 2, edge)
    fill(img, x + 1, y + 1, w - 2, h - 2, inside)


def grid(img, x, y, rows, colours):
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch in colours:
                img.putpixel((x + i, y + j), colours[ch])


def save(img, path, border=None):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)
    meta = Path(str(path) + ".mcmeta")
    if border is not None:
        scaling = {"type": "nine_slice", "width": img.width, "height": img.height, "border": border}
        meta.write_text(json.dumps({"gui": {"scaling": scaling}}, indent=2) + "\n")


# ---- Our own HUD pieces -------------------------------------------------------------------------

img = new(9)
box(img, 0, 0, 9, 9, CLEAR, SEE_THROUGH)
save(img, UI / "ui/panel.png", 2)
img = new(9)
box(img, 0, 0, 9, 9, SLATE, IVORY)
save(img, UI / "ui/page.png", 2)
# White, so the code can tint it with the colour of the world.
img = new(9)
box(img, 0, 0, 9, 9, WHITE, CLEAR)
save(img, UI / "ui/edge.png", 2)

STARS = [
    [".......", ".......", ".......", "...#...", ".......", ".......", "......."],
    [".......", ".......", "..#.#..", "...#...", "..#.#..", ".......", "......."],
    [".......", "...#...", "..###..", ".#####.", "..###..", "...#...", "......."],
    ["...#...", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "...#..."],
]
for n, rows in enumerate(STARS):
    img = new(7)
    grid(img, 0, 0, rows, {"#": WHITE})
    save(img, UI / f"ui/star_{n}.png")

# Claude's face, 14x9, from calm to too much. Blinking swaps the eye rows.
FACES = [
    (IVORY, ["..............", "..##......##..", "..##......##..", "..##......##..", "..............", ".p.#......#.p.", ".p.##....##.p.", "....######....", ".............."]),
    (IVORY, ["..............", "..##......##..", "..##......##..", "..##......##..", "..............", ".p..######..p.", ".p..######..p.", ".....####.....", ".............."]),
    (rgb("FFD0A8"), ["..##......##..", ".#..#....#..#.", "..............", "..##......##..", "..##......##..", "..............", ".p..######..p.", ".....####.....", ".............."]),
    (GOLD, ["..............", ".####....####.", ".#.##....##.#.", ".####....####.", "..............", "....######....", "...##....##...", "....######....", ".............."]),
    (rgb("F0835E"), ["..............", ".##........##.", "...##....##...", "..##......##..", "..............", "...########...", "...#.#.#.##...", "...########...", ".............."]),
    (RED, ["##..........##", ".###......###.", "...##....##...", "..###....###..", "..............", "..##########..", "..#.#.##.#.#..", "..##########..", "...#......#..."]),
]
SHUT = ["..............", "..............", "..............", ".####....####.", ".............."]
for n, (colour, rows) in enumerate(FACES):
    for name, lines in ((f"face_{n}", rows), (f"face_{n}_blink", SHUT + rows[5:])):
        img = new(14, 9)
        grid(img, 0, 0, lines, {"#": colour, "p": CLAY})
        save(img, UI / f"ui/{name}.png")
# What he looks like while he says something, in the order of Says.Face, and with his mouth open.
SAYS = [
    [FACES[0][1], ["....######....", "....######....", ".....####.....", ".............."]],
    [FACES[2][1][:5] + ["..............", ".p.########.p.", "....######....", ".............."], ["...########...", ".p.########.p.", "....######....", ".....####....."]],
    [["...#......#...", ".##........##.", "..............", "..##......##..", "..##......##..", "..............", ".....####.....", "....#....#....", ".............."],
     ["..............", ".....####.....", "....#....#....", ".....####....."]],
    [["..............", ".####.....###.", "............##", "..##......##..", "..##......##..", "..............", "...........#..", "...########...", ".............."],
     ["...........#..", "...########...", "....######....", ".............."]],
    [["....#....#....", "..##......##..", "..............", "..##......##..", "..##......##..", "..........p...", ".....####.p...", "....#....#....", ".............."],
     ["..........p...", ".....####.p...", "....######....", ".............."]],
]
for n, (rows, mouth) in enumerate(SAYS):
    for name, lines in ((f"say_{n}", rows), (f"say_{n}_open", rows[:5] + mouth)):
        img = new(14, 9)
        grid(img, 0, 0, lines, {"#": IVORY, "p": rgb("8FB8E8") if n == 4 else CLAY})
        save(img, UI / f"ui/{name}.png")
# The clock stands still: he naps.
img = new(14, 9)
grid(img, 0, 0, ["...........zzz", "............z.", "...........zzz", ".####....###..", "..............", "..............",
                 ".p....##....p.", "......##......", ".............."], {"#": IVORY, "p": CLAY, "z": GREY})
save(img, UI / "ui/face_nap.png")

# The mobility strip's slot and its lit edge, and the locator bar: the same box as everything else.
img = new(22)
box(img, 0, 0, 22, 22, CLAY, SEE_THROUGH)
save(img, UI / "move/slot.png")
img = new(22)
box(img, 0, 0, 22, 22, IVORY, CLEAR)
save(img, UI / "move/frame_ready.png")
img = new(182, 5)
box(img, 0, 0, 182, 5, CLAY, SEE_THROUGH)
fill(img, 90, 0, 2, 5, IVORY)
save(img, UI / "locator/bar.png")

# ---- Tokens: bits of text, as a printer's letter blocks -------------------------------------------

GLYPHS = {
    "a": [".####.", "....##", ".#####", "##..##", ".#####"],
    "e": [".####.", "##..##", "######", "##....", ".####."],
    "and": [".##...", "#..#..", ".##.#.", "#..#..", ".##.#."],
    "what": [".####.", "#...##", "..###.", "......", "..##.."],
    "bang": ["..##..", "..##..", "..##..", "......", "..##.."],
}
overrides = []
for n, (name, rows) in enumerate(GLYPHS.items()):
    img = new(16)
    fill(img, 2, 1, 12, 14, SLATE)
    fill(img, 1, 2, 14, 12, SLATE)
    fill(img, 2, 2, 12, 9, rgb("F2B632"))
    fill(img, 2, 2, 12, 1, rgb("FFE48A"))
    fill(img, 2, 2, 1, 9, rgb("FFE48A"))
    fill(img, 2, 11, 12, 1, rgb("C9851F"))
    fill(img, 2, 12, 12, 2, rgb("9C5E1A"))
    fill(img, 6, 12, 4, 2, SLATE)
    grid(img, 5, 4, rows, {"#": SLATE})
    tile = "token_coin" if n == 0 else f"token_coin_{name}"
    save(img, ASSETS / f"killclaude/textures/item/{tile}.png")
    model = {"parent": "minecraft:item/generated", "textures": {"layer0": f"killclaude:item/{tile}"}}
    if n:
        overrides.append({"predicate": {"killclaude:letter": n / len(GLYPHS)}, "model": f"killclaude:item/{tile}"})
        (ASSETS / f"killclaude/models/item/{tile}.json").write_text(json.dumps(model, indent=2) + "\n")
model = {"parent": "minecraft:item/generated", "textures": {"layer0": "killclaude:item/token_coin"}, "overrides": overrides}
(ASSETS / "killclaude/models/item/token_coin.json").write_text(json.dumps(model, indent=2) + "\n")

# ---- Minecraft's widgets --------------------------------------------------------------------------

W = MC / "sprites/widget"


def button(edge, inside, foot):
    out = new(200, 20)
    box(out, 0, 0, 200, 20, edge, inside)
    fill(out, 1, 18, 198, 1, foot)
    return out


save(button(CLAY, SLATE, SLATE2), W / "button.png", 3)
save(button(IVORY, CLAY, CLAY_DARK), W / "button_highlighted.png", 3)
save(button(SLATE3, SLATE2, SLATE2), W / "button_disabled.png", 3)

for name, edge in (("slider", SLATE3), ("slider_highlighted", CLAY), ("text_field", GREY), ("text_field_highlighted", CLAY)):
    img = new(200, 20)
    box(img, 0, 0, 200, 20, edge, SLATE)
    save(img, W / f"{name}.png", 1)
for name, edge in (("slider_handle", SLATE), ("slider_handle_highlighted", IVORY)):
    img = new(8, 20)
    box(img, 0, 0, 8, 20, edge, CLAY)
    fill(img, 1, 18, 6, 1, CLAY_DARK)
    save(img, W / f"{name}.png", {"left": 2, "top": 2, "right": 2, "bottom": 3})

BIG_STAR = ["....#.....", ".#..#..##.", "..#.##.#..", "...####.##", "########..", "..########", "##.####...", "..#.##.#..", ".##..#..#.", ".....#...."]
for name, edge, on in (("checkbox", GREY, False), ("checkbox_highlighted", CLAY, False), ("checkbox_selected", GREY, True), ("checkbox_selected_highlighted", CLAY, True)):
    img = new(20)
    box(img, 0, 0, 20, 20, edge, SLATE)
    if on:
        grid(img, 5, 5, BIG_STAR, {"#": CLAY_LIGHT})
    save(img, W / f"{name}.png")

for name, edge, inside in (("tab", SLATE3, SLATE2), ("tab_highlighted", CLAY, SLATE2), ("tab_selected", CLAY, SLATE), ("tab_selected_highlighted", IVORY, SLATE)):
    img = new(130, 25)
    box(img, 0, 0, 130, 25, edge, inside)
    save(img.crop((0, 0, 130, 24)), W / f"{name}.png", {"left": 2, "top": 2, "right": 2, "bottom": 0})

save(new(6, 32, SLATE2), W / "scroller_background.png", 1)
img = new(6, 32)
box(img, 0, 0, 6, 32, CLAY, CLAY)
fill(img, 1, 30, 4, 1, CLAY_DARK)
save(img, W / "scroller.png", 1)

# ---- Hotbar, offhand, effects, toasts -------------------------------------------------------------

H = MC / "sprites/hud"
img = new(182, 22)
box(img, 0, 0, 182, 22, CLAY, SEE_THROUGH)
for n in range(1, 9):
    fill(img, 20 * n + 1, 4, 1, 14, SLATE2)
save(img, H / "hotbar.png")
img = new(24, 23)
box(img, 1, 1, 22, 22, IVORY, SLATE3[:3] + (150,))
save(img, H / "hotbar_selection.png")
for side, x in (("left", 0), ("right", 7)):
    img = new(29, 24)
    box(img, x, 1, 22, 22, CLAY, SEE_THROUGH)
    save(img, H / f"hotbar_offhand_{side}.png")
for name, edge in (("effect_background", CLAY), ("effect_background_ambient", GOLD)):
    img = new(24)
    box(img, 1, 1, 22, 22, edge, SEE_THROUGH)
    save(img, H / f"{name}.png")
for name, w in (("large", 120), ("small", 32)):
    img = new(w, 32)
    box(img, 0, 0, w, 32, CLAY, SLATE)
    save(img, MC / f"sprites/container/inventory/effect_background_{name}.png")
# Vanilla writes light text on the first two and dark text on the others.
for name, edge, inside in (("advancement", CLAY, SLATE), ("system", CLAY, SLATE), ("recipe", SLATE, IVORY), ("tutorial", SLATE, IVORY)):
    img = new(160, 32)
    box(img, 0, 0, 160, 32, edge, inside)
    save(img, MC / f"sprites/toast/{name}.png")

# ---- Containers: an ivory page with oat slots -----------------------------------------------------


def slot(img, x, y):
    """x, y as the game counts them: the item's corner, one pixel in."""
    fill(img, x - 1, y - 1, 17, 17, OAT)
    fill(img, x - 1, y - 1, 17, 1, OAT2)
    fill(img, x - 1, y - 1, 1, 17, OAT2)


def slots(img, x, y, columns, rows):
    for r in range(rows):
        for c in range(columns):
            slot(img, x + 18 * c, y + 18 * r)


def page(h):
    out = new(256)
    box(out, 0, 0, 176, h, SLATE, IVORY)
    return out


img = page(166)
# No armour slots (COMBAT §2.9): the figure has their room too.
slot(img, 77, 62)
fill(img, 7, 7, 68, 71, OAT)
slots(img, 8, 84, 9, 3)
slots(img, 8, 142, 9, 1)
save(img, MC / "container/inventory.png")

img = page(222)
slots(img, 8, 18, 9, 6)
slots(img, 8, 140, 9, 3)
slots(img, 8, 198, 9, 1)
save(img, MC / "container/generic_54.png")

print("wrote the UI skin to", ASSETS)
