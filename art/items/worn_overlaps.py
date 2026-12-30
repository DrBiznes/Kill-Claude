"""Finds worn items that run into each other on the player's body (docs/m2b/items.md, "Worn on the body").

Run from the repo root; needs nothing but Python. It reads what the game reads: every placement in
assets/killclaude/worn/<item>.json and the model it names, puts each cuboid where WornLayer would draw it on a
standing player, and counts the space two different items both fill.

    python art/items/worn_overlaps.py              # every pair that shares more than 1 cubic pixel; exit 1 if any
    python art/items/worn_overlaps.py webhook      # only this item: its pairs, and its three checks below
    python art/items/worn_overlaps.py --most 0.5   # a stricter limit, in cubic player pixels

Pairs that are meant to touch (a ring over a ring, a button on a holster) go in art/items/worn_overlaps_allowed.txt,
one "item_a item_b  # why" a line. Everything else that overlaps fails.

It also fails an item that goes below the floor, and one whose place is more than 1.5 pixels off the body (a place that
hovers), unless the item is named in FLOATERS: those are meant to stand off.

And it fails an item whose size does not follow its rarity: its longest side as worn has to lie in the band of the tier that
Passive.java gives it (SIZES), unless it is named in ANY_SIZE.

What it does not know: limbs that swing (two things on different limbs can meet in a walk), slim arms, and whether a
piece is buried in the body itself. Units are player pixels: x to the wearer's right, y up, -z forward, feet at y 0.
"""
import json
import math
import re
import sys
from itertools import combinations, product
from pathlib import Path

ASSETS = Path("src/main/resources/assets/killclaude")
ALLOWED = Path("art/items/worn_overlaps_allowed.txt")
# Where each body part turns, as PlayerModel has it.
JOINTS = {"head": (0, 24, 0), "body": (0, 24, 0), "right_arm": (5, 22, 0), "left_arm": (-5, 22, 0), "right_leg": (2, 12, 0), "left_leg": (-2, 12, 0)}
# The body of a standing player, as boxes: head, torso, arms, legs.
BODY = [((-4, 24, -4), (4, 32, 4)), ((-4, 12, -2), (4, 24, 2)), ((4, 12, -2), (8, 24, 2)), ((-8, 12, -2), (-4, 24, 2)),
        ((0, 0, -2), (4, 12, 2)), ((-4, 0, -2), (0, 12, 2))]
# Meant to stand off the body: the watching eye over the head, the thoughts rising behind it, the orphaned bolts and the two arrows.
FLOATERS = {"attention_head", "chain_of_thought", "orphan_process", "double_dispatch"}
FURTHEST = 1.5  # how far off the body anything else may sit, in pixels
PASSIVES = Path("src/main/java/com/killclaude/items/Passive.java")
# The longest side of a worn item, in pixels, at least and at most, by rarity.
SIZES = {"COMMON": (3, 4.5), "UNCOMMON": (3.5, 5.5), "RARE": (5, 6.5), "LEGENDARY": (8, 11)}
ANY_SIZE = {"chain_of_thought"}  # thoughts rising behind the head: a trail, not a thing
CELL = 0.5  # the side of one counted cell, in pixels
STEP = 0.25  # how far apart a cuboid is sampled


def turn(p, axis, degrees):
    """p turned about one axis through the origin, the way Minecraft and JOML turn: right-handed."""
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    x, y, z = p
    if axis == "x":
        return (x, y * c - z * s, y * s + z * c)
    if axis == "y":
        return (x * c + z * s, y, -x * s + z * c)
    return (x * c - y * s, x * s + y * c, z)


def spread(a, b):
    """Points from a to b, both ends just inside, close enough that no cell between is missed."""
    lo, hi = min(a, b) + 0.01, max(a, b) - 0.01
    if hi <= lo:
        return [(a + b) / 2]
    n = max(2, math.ceil((hi - lo) / STEP) + 1)
    return [lo + (hi - lo) * i / (n - 1) for i in range(n)]


def cells(item):
    """Every cell of space the item fills on a standing player, all its places together."""
    return set().union(*places(item))


def off_body(filled):
    """How far the nearest of these cells is from the body, in pixels: 0 if any touches it or is inside."""
    return min(min(math.sqrt(sum(max(lo[i] - (c[i] + 1) * CELL, c[i] * CELL - hi[i], 0) ** 2 for i in range(3))) for lo, hi in BODY)
               for c in filled)


def places(item):
    """The cells of each of the item's places, one set a place."""
    spec = json.loads((ASSETS / "worn" / f"{item}.json").read_text())
    name = spec["model"].split(":", 1)[1]
    model = json.loads((ASSETS / "models" / f"{name}.json").read_text())
    every = []
    for place in spec["places"]:
        filled = set()
        every.append(filled)
        joint, at = JOINTS[place["bone"]], place["at"]
        tx, ty, tz = place.get("turn", [0, 0, 0])
        scale = place.get("scale", [1, 1, 1])
        for element in model.get("elements", []):
            rotation = element.get("rotation")
            for x in spread(element["from"][0], element["to"][0]):
                for y in spread(element["from"][1], element["to"][1]):
                    for z in spread(element["from"][2], element["to"][2]):
                        p = (x, y, z)
                        if rotation and rotation.get("angle"):
                            o = rotation["origin"]
                            p = turn(tuple(p[i] - o[i] for i in range(3)), rotation["axis"], rotation["angle"])
                            p = tuple(p[i] + o[i] for i in range(3))
                        # The model's middle (8, 8, 8) is the point that is placed; 16 model units are 16 player pixels.
                        p = tuple((p[i] - 8) * scale[i] for i in range(3))
                        p = turn(turn(turn(p, "x", tx), "y", ty), "z", tz)
                        filled.add(tuple(math.floor((p[i] + at[i] + joint[i]) / CELL) for i in range(3)))
    return every


def side(item):
    """The longest side of the item as worn, in pixels: the box round the corners of one of its places, the largest of them."""
    spec = json.loads((ASSETS / "worn" / f"{item}.json").read_text())
    model = json.loads((ASSETS / "models" / f"{spec['model'].split(':', 1)[1]}.json").read_text())
    longest = 0
    for place in spec["places"]:
        tx, ty, tz = place.get("turn", [0, 0, 0])
        scale = place.get("scale", [1, 1, 1])
        corners = []
        for element in model.get("elements", []):
            rotation = element.get("rotation")
            for p in product(*zip(element["from"], element["to"])):
                if rotation and rotation.get("angle"):
                    o = rotation["origin"]
                    p = turn(tuple(p[i] - o[i] for i in range(3)), rotation["axis"], rotation["angle"])
                    p = tuple(p[i] + o[i] for i in range(3))
                p = tuple((p[i] - 8) * scale[i] for i in range(3))
                corners.append(turn(turn(turn(p, "x", tx), "y", ty), "z", tz))
        longest = max(longest, *(max(c[i] for c in corners) - min(c[i] for c in corners) for i in range(3)))
    return longest


def tiers():
    return dict(re.findall(r'\("(\w+)", Tier\.(\w+)', PASSIVES.read_text(encoding="utf-8")))


def allowed():
    pairs = set()
    if ALLOWED.exists():
        for line in ALLOWED.read_text().splitlines():
            words = line.split("#", 1)[0].split()
            if len(words) == 2:
                pairs.add(frozenset(words))
    return pairs


def where(shared):
    """Roughly where on the body a set of cells is."""
    x, y, z = (sum(c[i] for c in shared) / len(shared) * CELL for i in range(3))
    height = "head" if y >= 24 else "chest" if y >= 18 else "belt" if y >= 11 else "thigh" if y >= 6 else "shin" if y >= 2 else "foot"
    side = "right" if x > 1 else "left" if x < -1 else "middle"
    depth = "front" if z < -1 else "back" if z > 1 else ""
    return " ".join(w for w in (side, height, depth) if w) + f" ({x:.1f}, {y:.1f}, {z:.1f})"


def main():
    args = sys.argv[1:]
    most = 1.0
    if "--most" in args:
        i = args.index("--most")
        most = float(args[i + 1])
        del args[i:i + 2]
    items = sorted(p.stem for p in (ASSETS / "worn").glob("*.json"))
    unknown = [a for a in args if a not in items]
    if unknown:
        sys.exit(f"no worn file for: {', '.join(unknown)}")
    parts = {item: places(item) for item in items}
    filled = {item: set().union(*parts[item]) for item in items}
    wrong = []
    for item in args or items:
        low = min(c[1] for c in filled[item]) * CELL
        if low < 0:
            wrong.append(f"{item} goes {-low:g} px into the floor")
        off = max(off_body(part) for part in parts[item])
        if off > FURTHEST and item not in FLOATERS:
            wrong.append(f"{item} hovers {off:.1f} px off the body")
    tier = tiers()
    sizes = []
    for item in args or items:
        if item in ANY_SIZE:
            continue
        least, most_side = SIZES[tier[item]]
        long = side(item)
        if not least - 0.05 <= long <= most_side + 0.05:
            sizes.append(f"{item} is {long:.1f} px; a {tier[item].title()} is {least} to {most_side}")
    fine = allowed()
    found = []
    for a, b in combinations(items, 2):
        if args and a not in args and b not in args:
            continue
        shared = filled[a] & filled[b]
        volume = len(shared) * CELL ** 3
        if volume > most:
            found.append((volume, a, b, where(shared), frozenset((a, b)) in fine))
    found.sort(reverse=True)
    bad = [f for f in found if not f[4]]
    for volume, a, b, spot, ok in found:
        print(f"{volume:7.1f} px3  {a} + {b}  at {spot}{'  (allowed)' if ok else ''}")
    print(f"{len(items)} items, {len(bad)} pairs overlap by more than {most} cubic pixels" + (f", {len(found) - len(bad)} allowed" if len(found) > len(bad) else ""))
    for line in wrong:
        print(f"  {line}")
    print(f"{len(wrong)} below the floor or hovering (more than {FURTHEST} px off the body, floaters: {', '.join(sorted(FLOATERS))})")
    for line in sizes:
        print(f"  {line}")
    print(f"{len(sizes)} outside the size of their rarity (any size: {', '.join(sorted(ANY_SIZE))})")
    sys.exit(1 if bad or wrong or sizes else 0)


if __name__ == "__main__":
    main()
