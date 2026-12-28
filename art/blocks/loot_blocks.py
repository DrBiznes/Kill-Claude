"""Draws the run's loot blocks (docs/LOOT.md): Token stash, shrines, the weapon shrine and the trade-in machine. The chests are models: art/scripts/chest_models.py. Textures, models and blockstates.

Every model is a few boxes over one 16x16 sheet per colour. Run from the repo root; needs Pillow. Edit here and
re-run, never the output.

    python art/blocks/loot_blocks.py
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
FACES = ("north", "south", "east", "west", "up", "down")


def shade(c, by):
    return tuple(max(0, min(255, int(v * by))) for v in c)


def panel(name, base, trim, mark=None, rows=()):
    """A framed panel lit from the top left, with a mark drawn in the middle ('#' cells)."""
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            grain = 1 + ((x * 7 + y * 13 + x * y) % 5 - 2) * 0.012
            if edge == 0:
                c = shade(trim, 1.12 if x == 0 or y == 0 else 0.72)
            elif edge == 1:
                c = shade(trim, 0.92)
            elif edge == 2:
                c = shade(base, 0.8 if x == 2 or y == 2 else 1.08)
            else:
                c = shade(base, (1.03 - y * 0.008) * grain)
            img.putpixel((x, y), c + (255,))
    top = 8 - len(rows) // 2
    for j, row in enumerate(rows):
        left = 8 - len(row) // 2
        for i, ch in enumerate(row):
            if ch == "#":
                img.putpixel((left + i, top + j), shade(mark, 1.1 - j * 0.03) + (255,))
    path = ASSETS / f"textures/block/{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def box(lo, hi, tex, glow=False, rotation=None):
    x0, y0, z0 = lo
    x1, y1, z1 = hi
    uv = {
        "north": [0, 0, 16, 16], "south": [0, 0, 16, 16], "east": [0, 0, 16, 16], "west": [0, 0, 16, 16],
        "up": [0, 0, 16, 16], "down": [0, 0, 16, 16],
    }
    # Big faces take the whole panel, thin ones a strip of its trim, so nothing is squashed out of shape.
    for face, (w, h) in {"north": (x1 - x0, y1 - y0), "south": (x1 - x0, y1 - y0), "east": (z1 - z0, y1 - y0),
                         "west": (z1 - z0, y1 - y0), "up": (x1 - x0, z1 - z0), "down": (x1 - x0, z1 - z0)}.items():
        if h < 5 and w > h:
            uv[face] = [0, 0, 16, 2]
        elif w < 5 and h > w:
            uv[face] = [0, 0, 2, 16]
    out = {"from": list(lo), "to": list(hi), "faces": {f: {"uv": uv[f], "texture": f"#{tex}"} for f in FACES}}
    if rotation:
        out["rotation"] = rotation
    if glow:
        out["shade"] = False
        out["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return out


def model(name, textures, elements):
    data = {"parent": "minecraft:block/block", "render_type": "minecraft:solid",
            "textures": {"particle": f"killclaude:block/{textures['body']}", **{k: f"killclaude:block/{v}" for k, v in textures.items()}},
            "elements": elements}
    path = ASSETS / f"models/block/{name}.json"
    path.write_text(json.dumps(data, indent=1) + "\n")


def states(name, ready, used):
    turns = {"north": 0, "east": 90, "south": 180, "west": 270}
    variants = {}
    for facing, y in turns.items():
        for flag, which in (("false", ready), ("true", used)):
            variants[f"facing={facing},used={flag}"] = {"model": f"killclaude:block/{which}", **({"y": y} if y else {})}
    (ASSETS / f"blockstates/{name}.json").write_text(json.dumps({"variants": variants}, indent=2) + "\n")
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps({"parent": f"killclaude:block/{ready}"}, indent=2) + "\n")


GOLD, DEEP, RED = (240, 194, 66), (150, 98, 24), (208, 48, 48)
SNOW, STONE, SKY = (240, 248, 255), (112, 116, 128), (110, 190, 250)

# A small heap of Tokens on a dish.
panel("token_stash_side", GOLD, DEEP, (255, 244, 190), [".##.", "####", "####", ".##."])
panel("token_stash_dish", (90, 94, 106), (60, 62, 74))
tex = {"body": "token_stash_side", "dish": "token_stash_dish"}
dish = box([3, 0, 3], [13, 1, 13], "dish")
model("token_stash", tex, [dish, box([4, 1, 5], [9, 5, 10], "body"), box([8.5, 1, 4], [12, 3.5, 8], "body"), box([7, 1, 8.5], [12, 6, 12.5], "body"),
                           box([4.5, 5, 5.5], [8, 6.5, 9], "body", rotation={"origin": [6, 5, 7], "axis": "y", "angle": 22.5})])
model("token_stash_empty", tex, [dish])
states("token_stash", "token_stash", "token_stash_empty")

# Shrines: a plinth with something floating over it, gone dark once used.
panel("combat_shrine_stone", (84, 72, 78), (52, 42, 48), RED, ["#.....#", ".#...#.", "..#.#..", "...#...", "..#.#..", ".#...#.", "#.....#"])
panel("combat_shrine_glow", (255, 92, 76), (255, 190, 160))
panel("mountain_shrine_stone", STONE, (74, 78, 92), SKY, ["...#...", "..###..", ".##.##.", "##...##"])
panel("mountain_shrine_snow", SNOW, (196, 222, 244))
panel("shrine_spent", (70, 70, 76), (50, 50, 56))
for used in (False, True):
    end = "_used" if used else ""
    glow = "shrine_spent" if used else "combat_shrine_glow"
    tilt = {"origin": [8, 12.5, 8], "axis": "z", "angle": 45}
    model(f"combat_shrine{end}", {"body": "combat_shrine_stone", "glow": glow}, [
        box([2, 0, 2], [14, 2, 14], "body"), box([4, 2, 4], [12, 8, 12], "body"), box([3, 8, 3], [13, 9.5, 13], "body"),
        box([7.2, 9.5, 7.2], [8.8, 16, 8.8], "glow", glow=not used, rotation=tilt),
        box([7.2, 9.5, 7.2], [8.8, 16, 8.8], "glow", glow=not used, rotation={**tilt, "angle": -45})])
    model(f"mountain_shrine{end}", {"body": "mountain_shrine_stone", "snow": "shrine_spent" if used else "mountain_shrine_snow"}, [
        box([1, 0, 1], [15, 2, 15], "body"), box([2.5, 2, 2.5], [13.5, 6, 13.5], "body"), box([4, 6, 3.5], [11.5, 10, 11.5], "body"),
        box([5.5, 10, 5], [10.5, 13, 10], "snow", glow=not used), box([7, 13, 6.5], [9.5, 16, 9], "snow", glow=not used)])
for name in ("combat_shrine", "mountain_shrine"):
    states(name, name, f"{name}_used")

# The trade-in machine: a cabinet that looks the same from every side, a slot to put things in, and a lit plate the item turns over.
COPPER, CLAY, TEAL = (217, 119, 87), (140, 68, 48), (40, 226, 205)
panel("trade_in_side", COPPER, CLAY, (40, 34, 34), ["########", "########", "........", "...##...", "..####..", "...##..."])
panel("trade_in_base", (68, 66, 74), (44, 43, 50))
panel("trade_in_plate", TEAL, (190, 255, 246))
model("trade_in", {"body": "trade_in_side", "base": "trade_in_base", "plate": "trade_in_plate"}, [
    box([1, 0, 1], [15, 2, 15], "base"), box([2, 2, 2], [14, 11, 14], "body"), box([1, 11, 1], [15, 12.5, 15], "base"),
    box([4, 12.5, 4], [12, 13, 12], "plate", glow=True)])
(ASSETS / "blockstates/trade_in.json").write_text(json.dumps({"variants": {"": {"model": "killclaude:block/trade_in"}}}, indent=2) + "\n")

# The weapon shrine: a box that bursts open down the middle, and a plate on either side of it.
NIGHT, LILAC = (46, 48, 66), (255, 236, 170)
ASKS = [".###.", "#...#", "...#.", "..#..", ".....", "..#.."]
# The plates are read from any side: a plus, and the five of a die.
PLUS, FIVE = ["...##...", "...##...", "...##...", "########", "########", "...##...", "...##...", "...##..."], ["##....##", "##....##", "........", "...##...", "...##...", "........", "##....##", "##....##"]
panel("weapon_box_side", NIGHT, GOLD, TEAL, ASKS)
panel("weapon_box_lid", (70, 72, 96), GOLD)
panel("weapon_box_light", LILAC, (255, 255, 240))
panel("shrine_console", (68, 66, 74), (44, 43, 50))
panel("shrine_update_plate", COPPER, CLAY, (255, 246, 230), PLUS)
panel("shrine_gamble_plate", TEAL, (18, 120, 112), (20, 40, 44), FIVE)
tex = {"body": "weapon_box_side", "lid": "weapon_box_lid", "light": "weapon_box_light"}
chest = box([1, 0, 2], [15, 9, 14], "body")
model("weapon_box", tex, [chest, box([0.5, 9, 1.5], [15.5, 12, 14.5], "lid"), box([7, 7.5, 1], [9, 10.5, 1.6], "light", glow=True), box([7, 7.5, 14.4], [9, 10.5, 15], "light", glow=True)])
model("weapon_box_open", tex, [chest, box([2, 9, 3], [14, 9.4, 13], "light", glow=True),
                               box([0.5, 9, 1.5], [2.5, 16, 14.5], "lid", rotation={"origin": [1, 9, 8], "axis": "z", "angle": 22.5}),
                               box([13.5, 9, 1.5], [15.5, 16, 14.5], "lid", rotation={"origin": [15, 9, 8], "axis": "z", "angle": -22.5})])
(ASSETS / "blockstates/reroll_shrine.json").write_text(json.dumps({"variants": {f"open={o}": {"model": f"killclaude:block/weapon_box{end}"} for o, end in (("false", ""), ("true", "_open"))}}, indent=2) + "\n")
(ASSETS / "models/item/reroll_shrine.json").write_text(json.dumps({"parent": "killclaude:block/weapon_box"}, indent=2) + "\n")
for name in ("shrine_update", "shrine_gamble"):
    model(name, {"body": "shrine_console", "plate": f"{name}_plate"}, [
        box([2, 0, 2], [14, 2, 14], "body"), box([4, 2, 4], [12, 9, 12], "body"), box([1, 9, 1], [15, 12, 15], "body"), box([2, 12, 2], [14, 13, 14], "plate", glow=True)])
    (ASSETS / f"blockstates/{name}.json").write_text(json.dumps({"variants": {"": {"model": f"killclaude:block/{name}"}}}, indent=2) + "\n")
