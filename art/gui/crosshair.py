"""Draws our crosshair and the marks that go with it (docs/HUD_AND_UI.md §2l): what is round the middle for each kind of
thing in your hand, the hit mark, and the Hookshot's marks on its targets.

Every picture is ivory with a slate edge, so it reads on snow and in a cave, and the code gives it its colour. All have an odd size
with the middle in the middle pixel. Run from the repo root; needs Pillow. Edit here, never the PNGs.

    python art/gui/crosshair.py
"""
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets")
SPRITES = ASSETS / "killclaude/textures/gui/sprites/hud"
SLATE, IVORY = (31, 30, 29, 170), (250, 249, 245, 255)
DOT = [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1)]


def around(points):
    """The same in all four corners."""
    return [(x * sx, y * sy) for x, y in points for sx in (1, -1) for sy in (1, -1)]


def save(path, size, lit):
    """@param lit pixels counted from the middle"""
    half = size // 2
    img = Image.new("RGBA", (size, size))
    for x, y in lit:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                if max(abs(x + dx), abs(y + dy)) <= half:
                    img.putpixel((x + dx + half, y + dy + half), SLATE)
    for x, y in lit:
        img.putpixel((x + half, y + half), IVORY)
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def corners(reach, length):
    """Four round corners, `reach` from the middle."""
    return around([(reach, reach - i) for i in range(1, length)] + [(reach - i, reach) for i in range(1, length)])


MINE = SPRITES / "crosshair"
save(MINE / "dot.png", 5, DOT)
save(MINE / "point.png", 3, [(0, 0)])
# A gun's three ticks. The code moves them apart as far as the bullets go.
save(MINE / "tick_side.png", 5, [(-1, 0), (0, 0), (1, 0)])
save(MINE / "tick_down.png", 5, [(0, -1), (0, 0), (0, 1)])
# Two edges for a blade, four sparks for a spell, rungs to aim over for what is thrown, four corners for Tool Use.
save(MINE / "blade.png", 17, [(s * x, y) for s in (1, -1) for x, y in ((5, 3), (6, 2), (6, 1), (6, 0), (6, -1), (6, -2), (5, -3))])
save(MINE / "spell.png", 17, around([(4, 4), (5, 5)]))
save(MINE / "throw.png", 21, [(x, 5) for x in range(-2, 3)] + [(x, 8) for x in range(-1, 2)])
save(MINE / "tool.png", 17, corners(6, 4))
save(MINE / "hit.png", 17, around([(3, 3), (4, 4), (5, 5), (6, 6)]))

# On the Hookshot's targets (items/client/HookReticle).
FRAME = corners(9, 6)
save(SPRITES / "hook_go.png", 21, FRAME + DOT)
# Arrows pointing in: this one comes to you.
save(SPRITES / "hook_fetch.png", 21, FRAME + [(s * (3 + abs(y)), y) for s in (1, -1) for y in range(-2, 3)] + [(0, 0)])
save(SPRITES / "hook_far.png", 21, corners(9, 4) + [(0, 0)])
save(SPRITES / "hook_dot.png", 7, [(x, y) for x in range(-2, 3) for y in range(-2, 3) if abs(x) + abs(y) == 2])

# Minecraft's own, for whatever still asks for it: the same dot.
save(ASSETS / "minecraft/textures/gui/sprites/hud/crosshair.png", 15, DOT)
