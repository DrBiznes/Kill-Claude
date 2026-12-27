"""Draws the item icons of the items module (docs/m2b/items.md) and the Hookshot's crosshair marks.

16x16 pixel art in the vanilla item manner: dark outline, one light source from the top left. Run from
the repo root; needs Pillow. Edit the grids here and re-run, never the PNGs. Item models are written too.

    python art/items/item_sprites.py

A row of 8 characters is mirrored to 16. '.' is transparent.
"""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
P = {
    "k": (28, 26, 34), "t": (31, 224, 204), "T": (160, 255, 242), "d": (16, 128, 116),
    "r": (216, 40, 48), "R": (255, 138, 130), "m": (136, 16, 32),
    "g": (150, 154, 164), "G": (214, 218, 226), "s": (92, 96, 108),
    "y": (244, 200, 62), "Y": (255, 240, 160), "o": (176, 118, 28),
    "w": (246, 246, 240), "W": (214, 206, 190), "b": (120, 82, 48), "B": (82, 54, 32),
    "l": (112, 208, 72), "L": (186, 244, 130), "e": (52, 122, 44),
    "c": (90, 150, 240), "C": (176, 212, 255), "n": (40, 74, 160),
    "a": (240, 134, 48), "A": (255, 196, 120), "q": (160, 74, 16),
    "v": (166, 108, 220), "V": (216, 180, 250), "u": (94, 50, 140),
}


def draw(path, rows):
    rows = [r + r[::-1] if len(r) == 8 else r for r in rows]
    width = len(rows[0])
    assert all(len(r) == width for r in rows), f"{path}: uneven rows {[len(r) for r in rows]}"
    img = Image.new("RGBA", (width, len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), P[ch] + (255,))
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def item(name, rows, parent="minecraft:item/generated"):
    assert len(rows) == 16, f"{name}: {len(rows)} rows"
    draw(ASSETS / f"textures/item/{name}.png", rows)
    model = {"parent": parent, "textures": {"layer0": f"killclaude:item/{name}"}}
    (ASSETS / f"models/item/{name}.json").write_text(json.dumps(model, indent=2) + "\n")


# Healing: a patch cable-red syringe and a sticking plaster.
item("hotfix", [
    "............kk..", "...........kGgk.", "..........kGgk..", ".......kkkGgk...",
    "......kwkkgk....", ".....kwRrkk.....", "....kwRrrmkk....", "...kwRrrmkwk....",
    "...kRrrmkwk.....", "..kwkrmkwk......", "..kgwkkwk.......", ".kgkgwwk........",
    ".kk.kkk.........", "kGk.............", "kk..............", "................"])
item("patch", [
    "................", "..........kkk...", ".........kAAAk..", "........kAAaAak.",
    ".......kAaAaaak.", "......kwWAaaak..", ".....kwwwWaak...", "....kwwrwwWk....",
    "...kAwrrrwWk....", "..kAaWwrwWk.....", ".kAaAaWwWk......", ".kaAaaaWk.......",
    ".kaaaaak........", "..kaaak.........", "...kkk..........", "................"])

item("heart_container", [
    "................", "..kkkk..", ".kyyyyk.", "kyYkkkyk", "kyYkrrkk", "kykrRRrk", "kykrRrrr", "kykrrrrr",
    "kyykrrrr", ".kyykrrr", "..kyykrr", "...kyykr", "....kyyk", ".....kyy", "......kk", "................"])
item("heart_piece", [
    "................", "...kkkk.........", "..krrrrk........", ".krRRrrrk.......",
    ".krRrrrrrk......", ".krRrrrrrk......", ".krrrrrrrk......", ".kkrrrrrrkyyy...",
    "..kkrrrrrk...y..", "...kkrrrrk...y..", "....kkrrrk..y...", ".....kkrrk.y....",
    "......kkrky.....", ".......kkk......", "................", "................"])
item("token_coin", [
    "................", "................", ".....kkk", "...kkYYY", "..kYYyyy", "..kYyyoo", ".kYyyoyy", ".kYyyoyy",
    ".kyyyoyy", ".kyyyoyy", "..kyyyoo", "..koyyyy", "...kkooo", ".....kkk", "................", "................"])

# Passives. A small object each, so they read apart in a full inventory.
item("headroom", [  # a monitor with a lot of empty space
    "................", "kkkkkkkk", "kGGGGGGG", "kGnnnnnn", "kGnnnnnn", "kGnnnnnn", "kGnnnncC", "kGnnnncc",
    "kGnnnnnn", "kGgggggg", "kkkkkkkk", "......ks", "......ks", "....kkgg", "....kkkk", "................"])
item("low_latency", [  # a lightning bolt
    "................", ".......kkkkkk...", "......kYYYyk....", "......kYYyk.....",
    ".....kYYyk......", ".....kYyykkkk...", "....kYYyyyyk....", "....kkkkYyk.....",
    ".......kYyk.....", "......kYyk......", "......kyk.......", ".....kyk........",
    ".....kk.........", "................", "................", "................"])
item("autocomplete", [  # a tab key with an arrow
    "................", "................", "kkkkkkkk", "kwwwwwww", "kwWWWWWW",
    "kwWWWWWWWkWkWWWk", "kwWWWWWWWkkWkWWk", "kwWkkkkkkkkkkkWk", "kwWWWWWWWkkWkWWk", "kwWWWWWWWkWkWWWk",
    "kwWWWWWW", "kggggggg", "kssssssssssssssk", "kkkkkkkk", "................", "................"])
item("stack_trace", [  # stacked sheets with a red line
    "................", "...kkkkkkkkkkk..", "...kwwwwwwwwwk..", "...kwssssswwwk..",
    "..kkkkkkkkkkkWk.", "..kwwwwwwwwwkWk.", "..kwsssswwwwkWk.", ".kkkkkkkkkkkWk..",
    ".kwwwwwwwwwkWk..", ".kwrrrrrrwwkWk..", ".kwwwwwwwwwkk...", ".kwssssswwwk....",
    ".kwwwwwwwwwk....", ".kkkkkkkkkkk....", "................", "................"])
item("warm_cache", [  # a memory chip on fire
    "......a.........", ".....aa...a.....", ".....aAa.aa.....", "...a.aAAaAa.a...",
    "...aaAYAAYAaa...", "...kkkkkkkkkk...", ".gkssssssssssk..", "..kskkkkkkkksk..",
    ".gkskaaaaaaksk..", "..kskaYYYYaksk..", ".gkskaaaaaaksk..", "..kskkkkkkkksk..",
    ".gkssssssssssk..", "...kkkkkkkkkk...", "....g..g..g.....", "................"])
item("lazy_loading", [  # an hourglass
    "................", "..kkkkkk", "..kboooo", "..kkkkkk", "...kCCCC", "...kCYYY", "....kCYY", ".....kCY",
    ".....kCY", "....kCCY", "...kCCCY", "...kCYYY", "..kkkkkk", "..kboooo", "..kkkkkk", "................"])
item("fine_tune", [  # a tuning dial
    "................", ".....kkk", "...kkGGG", "..kGGggg", ".kGggggg", ".kGggggggggttgk.", "kGggggggggttgggk", "kGgggggggttggggk",
    "kGgggggttTgggssk", "kGggggggttgggssk", ".kgggggg", ".kgggsss", "..kgssss", "...kksss", ".....kkk", "................"])
item("air_gap", [  # two plates with a cloud between them
    "................", ".kkkkkkk", ".kGGGGGG", ".kgggggg", ".kkkkkkk", "................",
    "......kkkk......", "....kkwwwwkkk...", "...kwwwwwwwwwk..", "...kWWwwwwWWWk..", "....kkkkkkkkk...",
    "................", ".kkkkkkk", ".kGGGGGG", ".kssssss", ".kkkkkkk"])
item("gradient_descent", [  # a stepped slope with an arrow running down it
    "................", ".kk.............", ".kVk....t.......", ".kVVk...tt......",
    ".kVvvk...tt.....", ".kVvvvk...tt.t..", ".kVvvvvk...ttt..", ".kVvvvvvk.tttt..",
    ".kVvvvvvvk......", ".kVvvvvvvvk.....", ".kVvvvvvvvvk....", ".kVvvvvvvvvvk...",
    ".kuuuuuuuuuuuk..", ".kkkkkkkkkkkkkk.", "................", "................"])
item("retry", [  # a circular arrow round a bullet
    "................", ".....kkkkkk.....", "...kkllllllkk.k.", "..klLLkkkklllkk.",
    ".klLkk....kkllk.", ".klk..kkk..klllk", "klLk.kYyk.kkkkkk", "klk..kyok.......",
    "klk..kyok..klk..", "kllk.kyok..klk..", ".klk.kkkk.kllk..", ".kllkk..kkllk...",
    "..kelllllleek...", "...kkeeeekk.....", ".....kkkk.......", "................"])
item("zero_shot", [  # a crosshair with a red centre
    "......kk", "......kG", "...kkkkG", "..kGGGkG", ".kGk.kkk", ".kGk....", "kkGk...k", "GGGk..kR",
    "GGGk..kr", "kkGk...k", ".kGk....", ".kGk.kkk", "..kGGGkG", "...kkkkG", "......kG", "......kk"])

item("tail_call", [  # a winged heel that loops back to its own start
    "................", "....kkkkkk......", "...kTttttTk.....", "..kTtkkkktTk....",
    "..kTk....kTtk...", "..kTk...kkttkkk.", "..kTk..kTtttttk.", "..kTk...kTtttk..",
    "..kTk....kTtk...", "..kTk.....kk....", "..kGGk..........", "..kGGGkkkkkk....",
    "..kGGGGGGGGGk...", "..kggggggggGk...", "..kskkskkskkk...", "...k..k..k......"])

# Accessories.
item("checksum_ring", [
    "................", "......kk", ".....kCC", ".....kcc", "......kn", "....kkGG", "...kGGkk", "..kGgk..",
    "..kGk...", "..kGk...", "..kgk...", "..kggk..", "...kgskk", "....kkss", "......kk", "................"])
item("rate_limit_bracelet", [
    "................", "................", "....kkkk", "..kkyYYY", ".kyYykkk", "kyYkk...", "kyyk....", "kyok....",
    "kyyk....", "kyykk...", ".kyyykkk", ".kkoyyrR", "...kkorr", ".....kkk", "................", "................"])
item("heartbeat_pendant", [
    "..k.....", ".kGk....", "..kGk...", "..kgk...", "...kgk..", "....kgk.", ".....kgk", "...kkkky",
    "..krrkkk", ".krRRrkr", ".krRrrrr", ".krrrrrr", "..krrrrr", "...krrrr", "....kkrr", "......kk"])

# The Hookshot's marks (items/client/HookReticle), each with a dark edge so it reads on white walls.
def mark(name, main, light, inner):
    """Four corner brackets, 21 px, and a sign in the middle."""
    img = Image.new("RGBA", (21, 21), (0, 0, 0, 0))
    lit = {}
    for i in range(6):
        for x, y in ((i, 0), (0, i), (i, 1) if i else (1, 1), (1, i)):
            for fx, fy in ((x, y), (18 - x, y), (x, 18 - y), (18 - x, 18 - y)):
                lit[fx + 1, fy + 1] = light if 0 in (x, y) else main
    for x, y in inner:
        lit[x, y] = light
    for x, y in lit:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                if (x + dx, y + dy) not in lit:
                    img.putpixel((x + dx, y + dy), P["k"] + (190,))
    for at, c in lit.items():
        img.putpixel(at, c + (255,))
    path = ASSETS / f"textures/gui/sprites/hud/{name}.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


centre = [(10, 10), (9, 10), (11, 10), (10, 9), (10, 11)]
mark("hook_go", P["t"], P["T"], centre)
# Arrows pointing in: this one comes to you.
mark("hook_fetch", P["a"], P["A"], [(10 + s * d, 10 + o) for s in (1, -1) for d, w in ((3, 0), (4, 1), (5, 2)) for o in range(-w, w + 1)])
mark("hook_far", P["s"], P["g"], [(10 + d, 10 + s * d) for d in range(-2, 3) for s in (1, -1)])
draw(ASSETS / "textures/gui/sprites/hud/hook_dot.png", [
    "...k...", "..ktk..", ".ktTtk.", "ktTwTtk", ".ktTtk.", "..ktk..", "...k..."])
