"""Draws the game's own building blocks (docs/ROOM_KIT.md §2e): textures, models, blockstates and item models.

16 pixels a block, few colours, one pixel of edge with its corners clipped, as in our UI (docs/HUD_AND_UI.md §1). A new
colour of a panel, a trim or a strip is one line at the bottom here and one in BuildingBlocks. Run from the repo root;
needs Pillow. Edit here and re-run, never the output.

    python art/blocks/building_blocks.py
"""
import json
from itertools import product
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
TEXTURES = ASSETS / "textures/block"
FACES = ("down", "up", "north", "south", "west", "east")
OPPOSITE = {"down": "up", "up": "down", "north": "south", "south": "north", "west": "east", "east": "west"}


def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def shade(c, by):
    return tuple(max(0, min(255, round(v * by))) for v in c[:3]) + (255,)


def grain(x, y, strength=0.02):
    """The faint unevenness of a vanilla block. Repeats every 16 pixels, so it never shows a seam."""
    n = (x % 16 * 374761393 + y % 16 * 668265263) & 0xFFFFFFFF
    n = ((n ^ n >> 13) * 1274126177 & 0xFFFFFFFF) >> 16
    return 1 + (strength if n % 6 == 0 else -strength if n % 6 == 1 else 0)


def draw(name, pixel, size=16):
    img = Image.new("RGBA", (size, size))
    for y, x in product(range(size), range(size)):
        img.putpixel((x, y), pixel(x, y))
    img.save(TEXTURES / f"{name}.png")


def write(path, data):
    path = ASSETS / f"{path}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, separators=(",", ":")) + "\n")


def tex(name):
    return f"killclaude:block/{name}"


def model(name, data):
    write(f"models/block/{name}", data)


def item(name, parent=None):
    write(f"models/item/{name}", {"parent": tex(parent or name)})


# ---- Turning models ---------------------------------------------------------------------------

def turned(face, x, y):
    """Where a side of a model ends up when a blockstate turns it by x, then by y."""
    for _ in range(x // 90):
        face = {"north": "down", "down": "south", "south": "up", "up": "north"}.get(face, face)
    for _ in range(y // 90):
        face = {"north": "east", "east": "south", "south": "west", "west": "north"}.get(face, face)
    return face


def turns():
    return product((0, 90, 180, 270), repeat=2)


def apply(name, x, y, **more):
    out = {"model": tex(name), **more}
    if x:
        out["x"] = x
    if y:
        out["y"] = y
    return out


# ---- The hazard stripe ------------------------------------------------------------------------

BLACK, YELLOW = rgb("26241F"), rgb("F2C230")


def stripe(x, y):
    """Eight pixels black, eight yellow. The same on every side, so the lines run on from block to block and round corners."""
    band = (x + y) % 16
    c = YELLOW if band < 8 else BLACK
    if band in (0, 8):
        c = shade(c, 1.12 if band == 0 else 1.45)
    elif band in (7, 15):
        c = shade(c, 0.86)
    return shade(c, grain(x, y, 0.03))


def hazard():
    draw("hazard_stripe", stripe)
    full = {"textures": {"all": tex("hazard_stripe")}, "parent": "minecraft:block/cube_all"}
    model("hazard_stripe", full)
    slab = {k: tex("hazard_stripe") for k in ("bottom", "top", "side")}
    model("hazard_stripe_slab", {"parent": "minecraft:block/slab", "textures": slab})
    model("hazard_stripe_slab_top", {"parent": "minecraft:block/slab_top", "textures": slab})
    write("blockstates/hazard_stripe", {"variants": {"": {"model": tex("hazard_stripe")}}})
    write("blockstates/hazard_stripe_slab", {"variants": {
        "type=bottom": {"model": tex("hazard_stripe_slab")}, "type=top": {"model": tex("hazard_stripe_slab_top")},
        "type=double": {"model": tex("hazard_stripe")}}})
    item("hazard_stripe")
    item("hazard_stripe_slab")


# ---- Strips -----------------------------------------------------------------------------------

def strip_edges(on):
    """The four edges of a surface, in the order StripBlock counts them."""
    if on in ("down", "up"):
        return ["north", "east", "south", "west"]
    right = {"north": "east", "east": "south", "south": "west", "west": "north"}[on]
    return ["up", right, "down", OPPOSITE[right]]


def strip_shapes():
    """Every way a strip can lie in one cell, as StripBlock numbers them: bits 0 to 3 edges, 4 to 7 inner corners."""
    out = []
    for mask in range(1, 256):
        if all(not mask >> 4 + i & 1 or not (mask >> i & 1 or mask >> (i + 1) % 4 & 1) for i in range(4)):
            out.append(mask)
    return out


def strip(name, wide, colour, glows=False, locked=False):
    """
    Drawn in pieces, so that lines run through from block to block and turn the corner: the middle of each edge, and a
    square in each corner, which is one of four things.

    @param colour of a pixel, given how far it is from the outer edge
    @param locked whether the pattern stays put when a piece is turned, as the diagonals must. Lines turn with their piece
    """
    def far(v):
        return min(v, 15 - v)

    draw(name, lambda x, y: colour(x, y, min(far(x), far(y))))
    draw(f"{name}_inner", lambda x, y: colour(x, y, max(far(x), far(y))))
    draw(f"{name}_north", lambda x, y: colour(x, y, far(y)))
    draw(f"{name}_east", lambda x, y: colour(x, y, far(x)))
    end, elements = 16 - wide, {}

    def part(suffix, texture, x0, z0, x1, z1):
        e = {"from": [x0, 0, z0], "to": [x1, 1, z1], "faces": {f: {"texture": "#strip"} for f in FACES}}
        e["faces"]["down"]["cullface"] = "down"
        if glows:
            e["shade"] = False
            e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
        elements[suffix] = e
        model(f"{name}_{suffix}", {"parent": "minecraft:block/block", "ambientocclusion": not glows,
                                   "textures": {"particle": tex(name), "strip": tex(name + texture)}, "elements": [e]})

    # Lying on the floor. Turned, they make all the others.
    pieces = {}
    for suffix, texture, sides, line, area in (
            ("north", "_north", "north", "north", (wide, 0, end, wide)),
            ("east", "_east", "east", "east", (end, wide, 16, end)),
            *((f"{corner}_{kind}", texture, corner, line, (end if corner == "north_east" else 0, 0, 16 if corner == "north_east" else wide, wide))
              for corner in ("north_east", "north_west")
              for kind, texture, line in (("outer", "", None), ("inner", "_inner", None), ("along", "_north", "north"), ("across", "_east", corner[6:])))):
        part(suffix, texture, *area)
        kind = suffix.rsplit("_", 1)[-1]
        pieces[suffix] = (set(sides.split("_")), line, kind if kind in ("outer", "inner") else "line")

    ring = {**elements["north"], "from": [0, 0, 0], "to": [16, 1, wide]}
    model(f"{name}_inventory", {"parent": "minecraft:block/block", "textures": {"particle": tex(name), "strip": tex(name)}, "elements": [
        {**ring, "from": lo, "to": hi} for lo, hi in (([0, 0, 0], [16, 1, wide]), ([0, 0, end], [16, 1, 16]), ([0, 0, wide], [wide, 1, end]), ([end, 0, wide], [16, 1, end]))]})
    item(name, f"{name}_inventory")

    shapes, parts = strip_shapes(), []

    def add(on, sides, line, kind, fits):
        """The piece that covers these sides of a surface, for all shapes it belongs to."""
        piece, x, y = next((p, x, y) for p, (s, l, k) in pieces.items() for x, y in turns()
                           if k == kind and turned("down", x, y) == on and {turned(f, x, y) for f in s} == sides and (l is None or turned(l, x, y) == line))
        which = "|".join(str(i) for i, mask in enumerate(shapes) if fits(mask))
        parts.append({"when": {"on": on, "shape": which}, "apply": apply(f"{name}_{piece}", x, y, **({"uvlock": True} if locked else {}))})

    for on, i in product(FACES, range(4)):
        edges, j = strip_edges(on), (i + 1) % 4
        a, b = edges[i], edges[j]
        add(on, {a}, a, "line", lambda m: m >> i & 1)
        add(on, {a, b}, None, "outer", lambda m: m >> i & 1 and m >> j & 1)
        add(on, {a, b}, None, "inner", lambda m: m >> 4 + i & 1)
        add(on, {a, b}, a, "line", lambda m: m >> i & 1 and not m >> j & 1)
        add(on, {a, b}, b, "line", lambda m: m >> j & 1 and not m >> i & 1)
    write(f"blockstates/{name}", {"multipart": parts})


def lined(body, outer, inner_line):
    """A plain band between two thin lines."""
    def pixel(x, y, d):
        return shade(outer if d == 0 else inner_line if d == 3 else body, grain(x, y))
    return pixel


# ---- Blocks that join into one ----------------------------------------------------------------

def joined(name, body, line, light, dark, glows=False, clear=None, rivets=None, faint=None):
    """
    A face with a thin frame that is left out towards neighbours of the same kind. {name}.png is the plain middle,
    {name}_frame.png a sheet of all 16 frames: bit 0 has a neighbour above, 1 right, 2 below, 3 left.

    @param clear makes it a window: how solid the middle is, 0 to 255, with a glint across it
    @param rivets the colour of the studs along the frame, for plates of metal
    @param faint only a thin line for a frame, and how solid that is
    """
    def plain(x, y):
        if clear is not None:
            return body[:3] + (clear + (34 if (x + y) % 16 in (5, 6, 8) else 0),)
        return shade(body, grain(x, y))

    def frame(px, py):
        mask, x, y = px // 16 + py // 16 * 4, px % 16, py % 16
        near = [99 if mask >> i & 1 else d for i, d in enumerate((y, 15 - x, 15 - y, x))]
        first, second = sorted(near)[:2]
        if faint is not None:
            return line[:3] + (faint,) if first == 0 else plain(x, y)
        if first == 0:
            # The corner pixel is clipped, like the corners of our UI boxes.
            return shade(line, 0.8 if second == 0 else 1)
        if first == 1:
            return light if near[0] == 1 or near[3] == 1 and near[2] != 1 else dark
        # Two studs a block along each side that has a frame, lit from above. Eight pixels apart, so they run on evenly.
        if rivets:
            for side, along, across in ((0, x, y), (2, x, 15 - y), (1, y, 15 - x), (3, y, x)):
                if not mask >> side & 1 and across in (3, 4) and along % 8 in (3, 4):
                    top = y % 8 == 3 if side in (1, 3) else y in (3, 11)
                    return rivets if top else shade(rivets, 0.72)
        return plain(x, y)

    draw(name, plain)
    draw(f"{name}_frame", frame, 64)
    more = {"shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15}} if glows else {}

    look = {} if clear is None else {"render_type": "minecraft:translucent"}

    def uv(mask):
        u, v = mask % 4 * 4, mask // 4 * 4
        return [u, v, u + 4, v + 4]

    for mask in range(16):
        model(f"{name}_{mask}", {"parent": "minecraft:block/block", **look, "textures": {"particle": tex(name), "frame": tex(f"{name}_frame")}, "elements": [
            {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {"north": {"uv": uv(mask), "texture": "#frame", "cullface": "north"}}, **more}]})
    model(f"{name}_inventory", {"parent": "minecraft:block/block", **look, "textures": {"particle": tex(name), "frame": tex(f"{name}_frame")}, "elements": [
        {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"uv": uv(0), "texture": "#frame"} for f in FACES}}]})
    item(name, f"{name}_inventory")
    parts = []
    for face, (x, y) in {"north": (0, 0), "east": (0, 90), "south": (0, 180), "west": (0, 270), "up": (270, 0), "down": (90, 0)}.items():
        # Seen from the north, a north side has the east on its left.
        around = [turned(d, x, y) for d in ("up", "west", "down", "east")]
        for mask in range(16):
            when = {d: str(bool(mask >> i & 1)).lower() for i, d in enumerate(around)}
            parts.append({"when": when, "apply": apply(f"{name}_{mask}", x, y)})
    write(f"blockstates/{name}", {"multipart": parts})


# ---- One plain block ---------------------------------------------------------------------------

def plate(name, body, light, dark, rivet):
    """A plate of iron with a rivet in each corner. The seam is one pixel, so a wall of them reads as plates and not as a grid."""
    def pixel(x, y):
        if (x in (2, 12) or x in (3, 13)) and (y in (2, 12) or y in (3, 13)):
            return rivet if x in (2, 12) and y in (2, 12) else shade(body, 0.62)
        c = dark if x == 15 or y == 15 else light if x == 0 or y == 0 else body
        # Worn in streaks, from the top down.
        worn = 0.94 if (x * 7 + y // 6 * 5) % 11 == 0 else 1
        return shade(c, grain(x, y, 0.035) * worn)

    draw(name, pixel)
    model(name, {"parent": "minecraft:block/cube_all", "textures": {"all": tex(name)}})
    write(f"blockstates/{name}", {"variants": {"": {"model": tex(name)}}})
    item(name)


# ---- Trim with a pattern ----------------------------------------------------------------------

def trim(name, rows, corner, colours):
    """A band that runs on for ever, and a square block for where two bands meet."""
    for texture, art in ((name, rows), (f"{name}_corner", corner)):
        assert len(art) == 16 and all(len(row) == 16 for row in art), texture
        draw(texture, lambda x, y: shade(rgb(colours[art[y][x]]), grain(x, y)))
    turn = {"rotation": 90}

    def cube(suffix, sides, ends):
        faces = {f: {"uv": [0, 0, 16, 16], "texture": "#band", "cullface": f, **(ends if f in ("up", "down") else sides)} for f in FACES}
        model(name + suffix, {"parent": "minecraft:block/block", "textures": {"particle": tex(name), "band": tex(name), "corner": tex(f"{name}_corner")},
                              "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}]})

    cube("_x", {}, {})
    cube("_z", {}, turn)
    cube("_y", turn, {"texture": "#corner"})
    write(f"blockstates/{name}", {"variants": {f"axis={a}": {"model": tex(f"{name}_{a}")} for a in "xyz"}})
    model(f"{name}_corner", {"parent": "minecraft:block/cube_all", "textures": {"all": tex(f"{name}_corner")}})
    write(f"blockstates/{name}_corner", {"variants": {"": {"model": tex(f"{name}_corner")}}})
    item(name, f"{name}_x")
    item(f"{name}_corner")


# ---- Clapboard --------------------------------------------------------------------------------

def clapboard(name, colour):
    """Painted boards, four to a block, each lapping over the one below. The same on all sides, so they run on round corners."""
    body = rgb(colour)

    def side(x, y):
        board, v = y // 4, y % 4
        # Now and then two boards meet, never in the same place twice.
        if v < 3 and x == (5, 13, 2, 10)[board]:
            return shade(body, 0.86)
        return shade(body, (1.05, 1.0, 0.97, 0.76)[v] * grain(x, y, 0.025))

    draw(name, side)
    draw(f"{name}_top", lambda x, y: shade(body, (0.86 if x in (0, 15) or y in (0, 15) else 0.97) * grain(x, y)))
    model(name, {"parent": "minecraft:block/cube_column", "textures": {"end": tex(f"{name}_top"), "side": tex(name)}})
    write(f"blockstates/{name}", {"variants": {"": {"model": tex(name)}}})
    item(name)


# ---- Shingles ---------------------------------------------------------------------------------

def shingles(name, colour, snow=None):
    """
    A roof: a block, stairs and a slab.

    @param snow its colour, if some lies on it. Steps then have it on each edge
    """
    body = rgb(colour)

    def tiles(x, y):
        row, v = y // 4, y % 4
        u = (x + (4 if row % 2 else 0)) % 8
        tile = (x + (4 if row % 2 else 0)) // 8 % 2 * 2 + row
        if u == 7:
            return shade(body, 0.68)
        return shade(body, (1.12, 1.0, 0.94, 0.7)[v] * (1, 0.93, 1.06, 0.97, 1.03, 0.95)[tile] * grain(x, y))

    def snowed(edges):
        def pixel(x, y):
            for edge in edges:
                # A lip that hangs down further in some places.
                deep = 2 + (x % 8 in (1, 2, 3)) + (x % 16 in (9, 10))
                if edge <= y < edge + deep:
                    return shade(rgb(snow), 0.88 if y == edge + deep - 1 else 1)
            return tiles(x, y)
        return pixel

    draw(name, tiles if not snow else snowed((0,)))
    if snow:
        draw(f"{name}_steps", snowed((0, 8)))
        draw(f"{name}_top", lambda x, y: shade(rgb(snow), grain(x, y)))
    under = tex(name.replace("_snowy", ""))
    top, steps = tex(f"{name}_top" if snow else name), tex(f"{name}_steps" if snow else name)
    model(name, {"parent": "minecraft:block/cube_bottom_top", "textures": {"top": top, "side": tex(name), "bottom": under}})
    write(f"blockstates/{name}", {"variants": {"": {"model": tex(name)}}})
    item(name)

    textures = {"bottom": under, "top": top, "side": steps}
    for suffix, parent in (("_stairs", "stairs"), ("_stairs_inner", "inner_stairs"), ("_stairs_outer", "outer_stairs"), ("_slab", "slab"), ("_slab_top", "slab_top")):
        model(name + suffix, {"parent": f"minecraft:block/{parent}", "textures": textures})
    write(f"blockstates/{name}_slab", {"variants": {
        "type=bottom": {"model": tex(f"{name}_slab")}, "type=top": {"model": tex(f"{name}_slab_top")}, "type=double": {"model": tex(name)}}})
    variants = {}
    for (facing, turn), half, shape in product((("east", 0), ("south", 90), ("west", 180), ("north", 270)), ("bottom", "top"),
                                               ("straight", "inner_left", "inner_right", "outer_left", "outer_right")):
        suffix = "" if shape == "straight" else f"_{shape.split('_')[0]}"
        y = turn - 90 if shape.endswith("left") and half == "bottom" else turn + 90 if shape.endswith("right") and half == "top" else turn
        x = 180 if half == "top" else 0
        variants[f"facing={facing},half={half},shape={shape}"] = apply(f"{name}_stairs{suffix}", x, y % 360, **({"uvlock": True} if x or y % 360 else {}))
    write(f"blockstates/{name}_stairs", {"variants": variants})
    item(f"{name}_stairs")
    item(f"{name}_slab")


# ---- The puzzle tile --------------------------------------------------------------------------

def puzzle_tile(marks):
    """Each state has its own mark as well as its own colour, so nobody has to tell colours apart."""
    variants = {}
    for state, (rows, colours) in marks.items():
        name = "puzzle_tile" if state == "off" else f"puzzle_tile_{state}"
        full = ["#" * 16, "#" + "-" * 14 + "#"] + ["#-" + row + "-#" for row in rows] + ["#" + "_" * 14 + "#", "#" * 16]
        assert len(full) == 16 and all(len(row) == 16 for row in full), state
        draw(name, lambda x, y: shade(rgb(colours[full[y][x]]), grain(x, y)))
        more = {} if state == "off" else {"shade": False, "neoforge_data": {"block_light": 15, "sky_light": 15}}
        model(name, {"parent": "minecraft:block/block", "textures": {"particle": tex(name), "all": tex(name)}, "elements": [
            {"from": [0, 0, 0], "to": [16, 16, 16], "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#all", "cullface": f} for f in FACES}, **more}]})
        variants[f"mark={state}"] = {"model": tex(name)}
    write("blockstates/puzzle_tile", {"variants": variants})
    item("puzzle_tile")


# ---- What there is ----------------------------------------------------------------------------

hazard()
strip("hazard_strip", 4, lambda x, y, d: stripe(x, y), locked=True)
strip("edge_strip_light", 4, lined(*map(rgb, ("F2EEE3", "B9AF9B", "D6CCB8"))))
strip("edge_strip_dark", 4, lined(*map(rgb, ("3A3937", "1F1E1D", "5A5853"))))
strip("light_strip", 2, lambda x, y, d: rgb("FFFFFF" if d else "F1F3EE"), glows=True)

#      name           middle    line      lit edge  dark edge
joined("panel_light", *map(rgb, ("E3DCCB", "8D8676", "F5F1E6", "C6BDA9")))
joined("panel_dark", *map(rgb, ("45444A", "232226", "5E5D64", "35343A")))
joined("panel_sand", *map(rgb, ("DCCB95", "9C8250", "EFE2B4", "C2AC72")))
# Painted wood of the harbour town, and riveted brass and copper from under the sea.
joined("panel_slate", *map(rgb, ("6F8A97", "3B4E59", "8CA5B0", "58717E")))
joined("panel_brass", *map(rgb, ("B08A45", "5C4420", "D3AE64", "8E6C33")), rivets=rgb("E3C47C"))
joined("panel_verdigris", *map(rgb, ("4F8478", "243F3A", "6BA294", "3E6C62")), rivets=rgb("C99A56"))
joined("inset_light", *map(rgb, ("F7F8F4", "77756F", "FFFFFF", "E9EBE4")), glows=True)

joined("sea_glass", *map(rgb, ("9FD8DC", "6B4A22", "E3BC63", "A67A34")), clear=38)
# As sea_glass, for a pane that should not be seen: The Snow Globe, a shop window.
joined("clear_glass", *map(rgb, ("EEF8FB", "E4F1F6", "FFFFFF", "CFE0E6")), clear=10, faint=70)
plate("hull_plate", *map(rgb, ("46555E", "5A6B74", "2C373E", "8FA0A6")))

# A row of flowers between two birch rails.
trim("trim_terraces", [
    "dddddddddddddddd",
    "bbbbbbbbbbbbbbbb",
    "BBBBBBBBBBBBBBBB",
    "ssssssssssssssss",
    "cccccccccccccccc",
    "cccggccccccggccc",
    "ccgGGgccccgGGgcc",
    "cgGyyGgccgGyyGgc",
    "cgGyyGgccgGyyGgc",
    "ccgGGgccccgGGgcc",
    "cccggccccccggccc",
    "cccccccccccccccc",
    "ssssssssssssssss",
    "bbbbbbbbbbbbbbbb",
    "BBBBBBBBBBBBBBBB",
    "dddddddddddddddd",
], [
    "dddddddddddddddd",
    "dbbbbbbbbbbbbbbd",
    "dbBBBBBBBBBBBBbd",
    "dbBssssssssssBbd",
    "dbBsccggggccsBbd",
    "dbBscgGGGGgcsBbd",
    "dbBsgGGyyGGgsBbd",
    "dbBsgGyyyyGgsBbd",
    "dbBsgGyyyyGgsBbd",
    "dbBsgGGyyGGgsBbd",
    "dbBscgGGGGgcsBbd",
    "dbBsccggggccsBbd",
    "dbBssssssssssBbd",
    "dbBBBBBBBBBBBBbd",
    "dbbbbbbbbbbbbbbd",
    "dddddddddddddddd",
], {"d": "9C8A5A", "b": "D8C58B", "B": "C6B277", "s": "CFC6B4", "c": "ECE6D8", "g": "6E8B45", "G": "8CAB58", "y": "F3E3A0"})

# The battlements of a sandcastle, fitting into each other.
trim("trim_sandbox", [
    "dddddddddddddddd",
    "bbbbbbbbbbbbbbbb",
    "BBBBBBBBBBBBBBBB",
    "ssssssssssssssss",
    "cccccccccccccccc",
    "crrrrccccrrrrccc",
    "crRRRccccrRRRccc",
    "crRRRccccrRRRccc",
    "crRRRccccrRRRccc",
    "rrRRRrrrrrRRRrrr",
    "RRRRRRRRRRRRRRRR",
    "RRRRRRRRRRRRRRRR",
    "ssssssssssssssss",
    "bbbbbbbbbbbbbbbb",
    "BBBBBBBBBBBBBBBB",
    "dddddddddddddddd",
], [
    "dddddddddddddddd",
    "dbbbbbbbbbbbbbbd",
    "dbBBBBBBBBBBBBbd",
    "dbBssssssssssBbd",
    "dbBsrrcrrcrrsBbd",
    "dbBsrRRRRRRrsBbd",
    "dbBscRrrrrRcsBbd",
    "dbBsrRrccrRrsBbd",
    "dbBsrRrccrRrsBbd",
    "dbBscRrrrrRcsBbd",
    "dbBsrRRRRRRrsBbd",
    "dbBsrrcrrcrrsBbd",
    "dbBssssssssssBbd",
    "dbBBBBBBBBBBBBbd",
    "dbbbbbbbbbbbbbbd",
    "dddddddddddddddd",
], {"d": "8A6F42", "b": "E6D5A0", "B": "D2BE85", "s": "BFA86C", "c": "EADCAE", "r": "7E4B33", "R": "9A6044"})

# Waves between two brass rails, and a hatch wheel where they meet.
trim("trim_cache", [
    "dddddddddddddddd",
    "bbbbbbbbbbbbbbbb",
    "BBBBBBBBBBBBBBBB",
    "ssssssssssssssss",
    "cccccccccccccccc",
    "ccwwwcccccwwwccc",
    "cwwcwwcccwwcwwcc",
    "cwcccwccc" "wcccwcc",
    "wwccwwccwwccwwcc",
    "wcccccccwccccccc",
    "wwccccwwwwccccww",
    "WwwwwwwWWwwwwwwW",
    "ssssssssssssssss",
    "bbbbbbbbbbbbbbbb",
    "BBBBBBBBBBBBBBBB",
    "dddddddddddddddd",
], [
    "dddddddddddddddd",
    "dbbbbbbbbbbbbbbd",
    "dbBBBBBBBBBBBBbd",
    "dbBssssssssssBbd",
    "dbBsccbbbbccsBbd",
    "dbBscbbccbbcsBbd",
    "dbBsbbcbbcbbsBbd",
    "dbBsbcbBBbcbsBbd",
    "dbBsbcbBBbcbsBbd",
    "dbBsbbcbbcbbsBbd",
    "dbBscbbccbbcsBbd",
    "dbBsccbbbbccsBbd",
    "dbBssssssssssBbd",
    "dbBBBBBBBBBBBBbd",
    "dbbbbbbbbbbbbbbd",
    "dddddddddddddddd",
], {"d": "5E431C", "b": "D9AE55", "B": "B48A3C", "s": "6E5023", "c": "2F4A50", "w": "7FC0B8", "W": "A9DCD2"})

# The walls of the harbour town.
for paint, colour in (("white", "E9E8E0"), ("red", "96392F"), ("ochre", "C6983F"), ("slate", "6F8A97"), ("gray", "85796A")):
    clapboard(f"clapboard_{paint}", colour)
shingles("shingles_slate", "4C5560")
shingles("shingles_slate_snowy", "4C5560", snow="F4F8FA")

# A compass star on slate blue, between two white painted boards.
trim("trim_cold_storage", [
    "dddddddddddddddd",
    "wwwwwwwwwwwwwwww",
    "WWWWWWWWWWWWWWWW",
    "ssssssssssssssss",
    "bbbbbbbyYbbbbbbb",
    "bbbbbbbyYbbbbbbb",
    "bbbbbByyYYBbbbbb",
    "ybbyyyyyYYYYYbbY",
    "ybbYYYYYyyyyybbY",
    "bbbbbBYYyyBbbbbb",
    "bbbbbbbYybbbbbbb",
    "bbbbbbbYybbbbbbb",
    "ssssssssssssssss",
    "wwwwwwwwwwwwwwww",
    "WWWWWWWWWWWWWWWW",
    "dddddddddddddddd",
], [
    "dddddddddddddddd",
    "dwwwwwwwwwwwwwwd",
    "dwWWWWWWWWWWWWwd",
    "dwWssssssssssWwd",
    "dwWsbbbyYbbbsWwd",
    "dwWsbByyYYBbsWwd",
    "dwWsbyBbbBYbsWwd",
    "dwWsyybrrbYYsWwd",
    "dwWsYYbrrbyysWwd",
    "dwWsbYBbbBybsWwd",
    "dwWsbBYYyyBbsWwd",
    "dwWsbbbYybbbsWwd",
    "dwWssssssssssWwd",
    "dwWWWWWWWWWWWWwd",
    "dwwwwwwwwwwwwwwd",
    "dddddddddddddddd",
], {"d": "8E9A9E", "w": "F0F1EC", "W": "DADFDD", "s": "46606E", "b": "5F7E8E", "B": "7D9AA8", "y": "F6F1E0", "Y": "D5CDB4", "r": "B5483C"})

puzzle_tile({
    "off": (["............", "............", "..oooooooo..", "..o......o..", "..o......o..", "..o......o..",
             "..o......o..", "..o......o..", "..o......o..", "..oooooooo..", "............", "............"],
            {"#": "232226", "-": "56555B", "_": "2F2E33", ".": "403F45", "o": "77757D"}),
    "on": (["............", "............", "..oooooooo..", "..oooooooo..", "..oo....oo..", "..oo....oo..",
            "..oo....oo..", "..oo....oo..", "..oooooooo..", "..oooooooo..", "............", "............"],
           {"#": "77756F", "-": "FFFFFF", "_": "CFC9B4", ".": "F6EFD2", "o": "5A5853"}),
    "done": (["............", "............", ".........oo.", "........ooo.", ".......ooo..", ".oo...ooo...",
              ".ooo.ooo....", "..ooooo.....", "...ooo......", "....o.......", "............", "............"],
             {"#": "2F4A26", "-": "A9DB86", "_": "4F8038", ".": "78B354", "o": "F7FBEF"}),
})
