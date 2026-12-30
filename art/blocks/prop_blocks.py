"""Draws the small things players read a level by: the goal mark ("yellow paint": this is where it goes, this is what you use),
the pull handle at the end of a chain, the Token stash, the zipline's trolley and the fitting a rope or chain ends in.
Textures, models and blockstates.

Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/blocks/prop_blocks.py
"""
import json
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
YELLOW, INK, STEEL, IRON = (250, 204, 40), (30, 28, 34), (66, 68, 80), (52, 54, 64)
DYES = {
    "white": (233, 236, 236), "orange": (240, 118, 19), "magenta": (189, 68, 179), "light_blue": (58, 175, 217), "yellow": (248, 198, 39),
    "lime": (112, 185, 25), "pink": (237, 141, 172), "gray": (62, 68, 71), "light_gray": (142, 142, 134), "cyan": (21, 137, 145),
    "purple": (121, 42, 172), "blue": (53, 57, 157), "brown": (114, 71, 40), "green": (84, 109, 27), "red": (160, 39, 34), "black": (20, 21, 25),
}


def shade(c, by):
    return tuple(max(0, min(255, int(v * by))) for v in c) + (255,)


def save(img, path):
    path = ASSETS / path
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def write(path, data):
    path = ASSETS / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1) + "\n")


def cuboid(lo, hi, tex, at=(0, 0), tops=None, top_at=None, rotation=None, glow=False):
    """A box whose faces take one texel for each sixteenth of a block, from `at` on. `tops` is another texture for up and down."""
    (x0, y0, z0), (x1, y1, z1) = lo, hi
    u, v = at
    sizes = {"north": (x1 - x0, y1 - y0), "south": (x1 - x0, y1 - y0), "east": (z1 - z0, y1 - y0), "west": (z1 - z0, y1 - y0), "up": (x1 - x0, z1 - z0), "down": (x1 - x0, z1 - z0)}
    faces = {}
    for face, (w, h) in sizes.items():
        flat = face in ("up", "down")
        fu, fv = (top_at or at) if flat else (u, v)
        faces[face] = {"uv": [fu, fv, min(16, fu + max(w, 0.5)), min(16, fv + max(h, 0.5))], "texture": f"#{tops if flat and tops else tex}"}
    out = {"from": list(lo), "to": list(hi), "faces": faces}
    if rotation:
        out["rotation"] = rotation
    if glow:
        out["shade"] = False
        out["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return out


def model(name, textures, elements, kind="solid"):
    first = next(iter(textures.values()))
    write(f"models/block/{name}.json", {"credit": "art/blocks/prop_blocks.py", "parent": "minecraft:block/block", "render_type": f"minecraft:{kind}",
                                        "textures": {"particle": f"killclaude:{first}", **{k: f"killclaude:{v}" for k, v in textures.items()}}, "elements": elements})


# ---- The goal mark ---------------------------------------------------------------------------------------

def goal_mark():
    rng = random.Random(11)
    top = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            far = max(abs(x - 7.5), abs(y - 7.5))
            # A black frame, a ring and a dot: a target, from any side.
            dark = edge == 0 or 3.9 < far < 5.6 or far < 1.1
            corner = edge == 1 and (x in (1, 14) or y in (1, 14)) and min(x, 15 - x) + min(y, 15 - y) < 5
            top.putpixel((x, y), shade(INK, 1) if dark or corner else shade(YELLOW, rng.uniform(0.96, 1.04) * (1.06 if edge == 1 else 1)))
    save(top, "textures/block/goal_mark_top.png")
    side = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if y < 5:
                c = shade(INK, 1) if y == 4 or (x + y) // 3 % 2 == 0 else shade(YELLOW, 1.02 - y * 0.02)
            else:
                rivet = y in (7, 13) and x in (2, 13)
                c = shade(STEEL, (1.25 if rivet else 1.0 - (y - 5) * 0.012) * rng.uniform(0.97, 1.03))
            side.putpixel((x, y), c)
    save(side, "textures/block/goal_mark_side.png")
    write("models/block/goal_mark.json", {"parent": "minecraft:block/cube_bottom_top", "textures": {
        "top": "killclaude:block/goal_mark_top", "side": "killclaude:block/goal_mark_side", "bottom": "killclaude:block/steel_plate"}})
    write("models/item/goal_mark.json", {"parent": "killclaude:block/goal_mark"})
    write("blockstates/goal_mark.json", {"variants": {"": {"model": "killclaude:block/goal_mark"}}})


# ---- The pull handle ------------------------------------------------------------------------------------

FRAMES = 4


def pull_handle(name, colour):
    """A weight in the rope's colour with arrows that run down it. Four frames, one over the other."""
    rng = random.Random(3)
    img = Image.new("RGBA", (16, 16 * FRAMES))
    for f in range(FRAMES):
        for y in range(16):
            for x in range(16):
                if y < 4:
                    # Links of the chain it hangs on, and the collar.
                    c = shade(IRON, (1.35, 1.0, 0.8, 1.1)[(x + y) % 4])
                elif y < 12 and x < 8:
                    # A side of the weight: two white arrows, a step lower in every frame.
                    row = (y - 4 - f) % 4
                    arrow = 0 < x < 7 and int(abs(x - 3.5)) == 2 - row
                    c = (250, 250, 244, 255) if arrow else shade(colour, (1.12 if x == 0 else 0.8 if x == 7 else 1.0) * (1.06 - (y - 4) * 0.02))
                elif y < 12:
                    # Its top and bottom.
                    edge = min(x - 8, 15 - x, y - 4, 11 - y)
                    c = shade(colour, 0.72 if edge == 0 else 1.1 if edge == 1 else 0.95)
                else:
                    # The tassel under it.
                    c = shade(colour, (1.1, 0.78)[x % 2] * rng.uniform(0.95, 1.05)) if x < 8 else (0, 0, 0, 0)
                img.putpixel((x, y + 16 * f), c)
    save(img, f"textures/block/pull_handle_{name}.png")
    (ASSETS / f"textures/block/pull_handle_{name}.png.mcmeta").write_text(json.dumps({"animation": {"frametime": 3}}) + "\n")
    tex = {"all": f"block/pull_handle_{name}"}
    model(f"pull_handle_{name}", tex, [
        cuboid([7.25, 12, 7.75], [8.75, 16, 8.25], "all", (0, 0)),
        cuboid([7.75, 10.5, 7.25], [8.25, 14, 8.75], "all", (4, 0)),
        cuboid([6, 10, 6], [10, 11, 10], "all", (8, 0)),
        cuboid([4, 3, 4], [12, 10, 12], "all", (0, 4), top_at=(8, 4)),
        cuboid([4.5, 0, 7.9], [11.5, 3, 8.1], "all", (0, 12)),
        cuboid([7.9, 0, 4.5], [8.1, 3, 11.5], "all", (0, 12)),
    ], kind="cutout")


def pull_handles():
    for name, colour in DYES.items():
        pull_handle(name, colour)
    write("blockstates/pull_handle.json", {"variants": {f"color={name}": {"model": f"killclaude:block/pull_handle_{name}"} for name in DYES}})
    write("models/item/pull_handle.json", {"parent": "killclaude:block/pull_handle_yellow"})


# ---- The Token stash ------------------------------------------------------------------------------------

GOLD, GOLD_DEEP, GOLD_LIT = (240, 194, 66), (158, 104, 26), (255, 240, 170)
WOOD, WOOD_DARK = (112, 70, 44), (74, 44, 28)


def token_stash():
    rng = random.Random(7)
    side = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            # Coins on their sides, in stacks that don't line up.
            stack = (x + (y // 2) * 3) % 5
            c = shade(GOLD_DEEP, 0.9) if stack == 4 else shade(GOLD_LIT, 1) if y % 2 == 0 and stack == 1 else shade(GOLD, (1.08 if y % 2 == 0 else 0.8) * rng.uniform(0.96, 1.04))
            side.putpixel((x, y), c)
    save(side, "textures/block/token_stash_side.png")
    coins = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            # Seen from above: four coins, each with a rim and the mark of a Token.
            cx, cy = x % 8 - 3.5, y % 8 - 3.5
            r = (cx * cx + cy * cy) ** 0.5
            if r > 3.9:
                c = shade(GOLD_DEEP, 0.7)
            elif r > 2.9:
                c = shade(GOLD, 1.12 if cx + cy < 0 else 0.86)
            elif abs(cx) < 1 and abs(cy) < 1.6:
                c = shade(GOLD_DEEP, 1.05)
            else:
                c = shade(GOLD, rng.uniform(0.97, 1.05))
            coins.putpixel((x, y), c)
    save(coins, "textures/block/token_stash_coins.png")
    wood = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            band = x in (2, 3, 12, 13)
            if band:
                c = shade(IRON, 1.3 if y % 4 == 1 else 1.0)
            elif y in (0, 15):
                c = shade(IRON, 0.9)
            else:
                c = shade(WOOD if y % 4 else WOOD_DARK, rng.uniform(0.93, 1.05))
            wood.putpixel((x, y), c)
    # The lock, on what is the front's middle.
    for y in range(1, 5):
        for x in range(7, 10):
            wood.putpixel((x, y), shade(GOLD, 1.1 if y == 1 else 0.85) if (x, y) != (8, 3) else shade(INK, 1))
    save(wood, "textures/block/token_stash_wood.png")
    inside = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            inside.putpixel((x, y), shade(WOOD_DARK, 0.55 + 0.03 * ((x + y) % 3)))
    save(inside, "textures/block/token_stash_inside.png")
    old = ASSETS / "textures/block/token_stash_dish.png"
    if old.exists():
        old.unlink()

    tex = {"wood": "block/token_stash_wood", "side": "block/token_stash_side", "coins": "block/token_stash_coins", "inside": "block/token_stash_inside"}
    # Front to the north. A strongbox with its lid thrown back.
    chest = [
        cuboid([2, 0, 4], [14, 6, 12], "wood", (2, 0), tops="inside"),
        cuboid([2, 6, 11], [14, 12, 12.5], "wood", (2, 0), rotation={"origin": [8, 6, 12.5], "axis": "x", "angle": 22.5}),
    ]
    heap = [
        cuboid([2.5, 5, 4.5], [13.5, 7.5, 11.5], "side", (0, 0), tops="coins", top_at=(2, 4)),
        cuboid([4, 7.5, 5.5], [12, 9, 10.5], "side", (3, 2), tops="coins", top_at=(4, 5)),
        cuboid([6, 9, 6.5], [10, 10, 9.5], "side", (1, 6), tops="coins", top_at=(2, 2), glow=True),
        # What fell out in front of it.
        cuboid([9.5, 0, 0.75], [12.5, 2, 3.75], "side", (5, 4), tops="coins", top_at=(8.5, 0.5)),
        cuboid([4, 0, 1], [7, 0.75, 4], "side", (0, 8), tops="coins", top_at=(0.5, 8.5), rotation={"origin": [5.5, 0, 2.5], "axis": "y", "angle": 22.5}),
        cuboid([6.5, 0, 0.25], [9.5, 0.75, 3.25], "side", (0, 8), tops="coins", top_at=(8.5, 8.5), rotation={"origin": [8, 0, 1.75], "axis": "y", "angle": -22.5}),
    ]
    model("token_stash", tex, chest + heap)
    model("token_stash_empty", tex, chest)
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    variants = {}
    for facing, y in turns.items():
        for flag, which in (("false", "token_stash"), ("true", "token_stash_empty")):
            variants[f"facing={facing},used={flag}"] = {"model": f"killclaude:block/{which}", **({"y": y} if y else {})}
    write("blockstates/token_stash.json", {"variants": variants})
    write("models/item/token_stash.json", {"parent": "killclaude:block/token_stash"})


# ---- What ropes end in, and what rides a zipline -------------------------------------------------------------

def fitting():
    """16 x 16 for RopeDrawer. Top left a plate with four bolts, bottom left a foot of the staple, the right half its bar.
    Lighter than the trolley's iron: it has to show on obsidian as well as on sandstone."""
    rng = random.Random(2)
    plate = (122, 126, 138)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if x < 8 and y < 8:
                edge = min(x, y, 7 - x, 7 - y)
                bolt = x in (1, 6) and y in (1, 6)
                c = shade(INK, 1.0) if edge == 0 else shade(plate, 1.55) if bolt else shade(plate, 0.82 if edge == 1 and (x == 6 or y == 6) else rng.uniform(0.96, 1.08))
            elif x < 8:
                edge = min(x, y - 8, 7 - x, 15 - y)
                c = shade(INK, 1.0) if edge == 0 else shade(plate, 1.25)
            else:
                c = shade(plate, (1.35, 1.1, 0.85, 0.5)[y % 4] * rng.uniform(0.97, 1.03))
            img.putpixel((x, y), c)
    save(img, "textures/entity/rope/fitting.png")


def trolley():
    """32 x 32 for ZipTrolleyRenderer. Rows: 0-7 the housing, 8-15 a wheel, 16-23 the strap, 24-31 the bar with its yellow grips."""
    rng = random.Random(9)
    img = Image.new("RGBA", (32, 32))
    for y in range(32):
        for x in range(32):
            if y < 8:
                edge = min(x % 16, y, 15 - x % 16, 7 - y)
                c = shade(STEEL, 0.7 if edge == 0 else 1.5 if (x % 16 in (2, 13) and y in (2, 5)) else rng.uniform(1.05, 1.18))
            elif y < 16:
                r = ((x % 8 - 3.5) ** 2 + (y - 11.5) ** 2) ** 0.5
                c = (0, 0, 0, 0) if r > 4 else shade(INK, 1.4) if r > 2.8 else shade(STEEL, 1.6) if r < 1.2 else shade(IRON, 1.1)
            elif y < 24:
                c = shade((96, 74, 52), (1.15, 0.95, 0.8)[x % 3] * rng.uniform(0.95, 1.05))
            else:
                grip = x < 10 or x >= 22
                c = shade(YELLOW, (1.08, 0.92)[x % 2]) if grip else shade(IRON, (1.5, 1.2, 0.9, 0.75)[y % 4])
            img.putpixel((x, y), c)
    save(img, "textures/entity/zip_trolley.png")


goal_mark()
pull_handles()
token_stash()
fitting()
trolley()
