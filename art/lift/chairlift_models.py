"""Builds the chairlift's models and textures (docs/ROOM_KIT.md §4e): chair, hanger, wheel and sheave, and the rope.

Run from the repo root; needs Pillow. Edit here and re-run, never the output.

    python art/lift/chairlift_models.py

Units are model pixels (16 to a block). A chair faces north (-z), the way it goes. LiftRenderer puts them together:
  chair   the rope is at (8, 67, 8), the seat's surface at y 16, which is Lift.HANG = 3.2 blocks below it
  hanger  the same, moved down by 35, because a model can't be higher than 32
  wheel   one twelfth of a wheel round (0, 0, 0), towards +x
  sheave  the rope is at (8, 0, 8); it hangs from a beam a block above
"""
import itertools
import json
import math
import random
from pathlib import Path

from PIL import Image

ASSETS = Path("src/main/resources/assets/killclaude")
TILE = 16
# Material -> tile column, tile row. Drawn in texture().
MATERIALS = {"wood": (0, 0), "cream": (1, 0), "cloth": (2, 0), "metal": (3, 0), "dark": (0, 1), "brass": (1, 1), "end": (2, 1)}
WOOD, CREAM, CLOTH, STRIPE = (205, 184, 128), (236, 232, 222), (178, 100, 74), (238, 228, 212)
METAL, DARK, BRASS = (222, 222, 218), (92, 88, 92), (214, 166, 78)


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c) + (255,)


def texture():
    rng = random.Random(11)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))

    def tile(name, pixel):
        tx, ty = MATERIALS[name]
        for y in range(TILE):
            for x in range(TILE):
                img.putpixel((tx * TILE + x, ty * TILE + y), pixel(x, y))

    grain = [rng.uniform(0.93, 1.04) for _ in range(TILE)]
    tile("wood", lambda x, y: shade(WOOD, grain[y] * (0.9 if (x * 7 + y * 13) % 29 == 0 else 1) * (1.06 if y % 4 == 0 else 1)))
    tile("cream", lambda x, y: shade(CREAM, 1.03 if y == 0 else rng.choice((0.97, 1, 1, 1))))
    tile("cloth", lambda x, y: shade(CLOTH if x // 2 % 2 == 0 else STRIPE, 0.94 if (x + y) % 2 else 1))
    tile("metal", lambda x, y: shade(METAL, 1.08 if x == 0 else rng.choice((0.95, 1, 1, 1.02))))
    tile("dark", lambda x, y: shade(DARK, rng.choice((0.9, 1, 1, 1.1))))
    tile("brass", lambda x, y: shade(BRASS, 1.15 if x == 0 or y == 0 else rng.choice((0.93, 1, 1))))
    tile("end", lambda x, y: shade(WOOD, 0.82 if (x // 2 + y // 2) % 2 else 0.9))
    path = ASSETS / "textures/block/chairlift.png"
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)


def rope():
    """Two strands twisted round each other. u goes round the rope, v along it; both tile."""
    img = Image.new("RGBA", (16, 16))
    rng = random.Random(3)
    for y in range(16):
        for x in range(16):
            twist = (x + y) % 8
            f = (0.66, 0.88, 1.0, 1.08, 1.1, 1.02, 0.9, 0.76)[twist] * rng.uniform(0.96, 1.04)
            img.putpixel((x, y), shade((168, 140, 104), f))
    path = ASSETS / "textures/entity/lift_rope.png"
    img.save(path)


def box(x0, y0, z0, x1, y1, z1, mat, turn=None):
    """One cuboid; turn = (axis, angle, origin). Angles: multiples of 22.5 up to 45, as the format allows."""
    w, h, d = x1 - x0, y1 - y0, z1 - z0
    faces = {}
    for face, (a, b) in {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}.items():
        tx, ty = MATERIALS[mat][0] * 4, MATERIALS[mat][1] * 4
        # A texture pixel per model pixel, cut from the material's tile. The grain of long upright boards turns with them.
        uv = {"uv": [tx, ty, tx + min(4, a / 4), ty + min(4, b / 4)], "texture": "#all"}
        faces[face] = uv
    e = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces}
    if turn:
        e["rotation"] = {"axis": turn[0], "angle": turn[1], "origin": list(turn[2])}
    return e


def boards(x0, x1, step, make):
    """A board longer than its texture tile in pieces, so that the pixels stay square."""
    out, x = [], x0
    while x < x1:
        out.append(make(x, min(x1, x + step)))
        x += step
    return out


def corners(e):
    """The eight corners of a cuboid and its three edge directions, turned as the game turns them."""
    (x0, y0, z0), (x1, y1, z1) = e["from"], e["to"]
    turn = e.get("rotation", {"axis": "x", "angle": 0, "origin": [0, 0, 0]})
    a, b = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[turn["axis"]]
    cos, sin = math.cos(math.radians(turn["angle"])), math.sin(math.radians(turn["angle"]))

    def turned(p, origin):
        q = [v - o for v, o in zip(p, origin)]
        q[a], q[b] = q[a] * cos - q[b] * sin, q[a] * sin + q[b] * cos
        return [v + o for v, o in zip(q, origin)]

    points = [turned(p, turn["origin"]) for p in itertools.product((x0, x1), (y0, y1), (z0, z1))]
    return points, [turned(axis, (0, 0, 0)) for axis in ((1, 0, 0), (0, 1, 0), (0, 0, 1))]


def touch(e, f):
    """Whether two cuboids meet: no direction separates them."""
    (p, axes), (q, more) = corners(e), corners(f)
    crosses = [[u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]] for u in axes for v in more]
    for axis in axes + more + crosses:
        a, b = ([sum(i * j for i, j in zip(point, axis)) for point in points] for points in (p, q))
        if max(a) < min(b) - 1e-6 or max(b) < min(a) - 1e-6:
            return False
    return True


def check_joined(name, elements):
    """Every part has to hang on to the rest. A foot rail once floated in front of its struts."""
    joined, waiting = [elements[0]], elements[1:]
    while found := [e for e in waiting if any(touch(e, f) for f in joined)]:
        joined += found
        waiting = [e for e in waiting if e not in found]
    if waiting:
        raise SystemExit(f"{name}: loose parts: " + ", ".join(f"{e['from']} to {e['to']}" for e in waiting))


def write(name, elements):
    check_joined(name, elements)
    path = ASSETS / f"models/lift/{name}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    model = {"credit": "art/lift/chairlift_models.py", "ambientocclusion": False,
             "textures": {"all": "killclaude:block/chairlift", "particle": "killclaude:block/chairlift"}, "elements": elements}
    path.write_text(json.dumps(model, indent=1) + "\n")


def chair():
    e = []
    # Seat: three slats across, on two bearers.
    for z in (1, 5, 9):
        e += boards(-8, 24, 16, lambda a, b, z=z: box(a, 13.5, z, b, 15, z + 3.4, "wood"))
    # The outer two come out in front of the seat, for the foot rail to hang from.
    for x, front in ((-5, -1.8), (7, 1.5), (19, -1.8)):
        e.append(box(x, 12, front, x + 2, 13.5, 14, "metal"))
    # A striped cushion each.
    for x in (-6.5, 8.5):
        e.append(box(x, 15, 1.6, x + 14, 16, 12, "cloth"))
    # Backrest, leaning back a little less than it looks: the slats step back as they go up.
    for y, z in ((17.5, 12.4), (21.5, 12.9), (25.5, 13.4)):
        e += boards(-8, 24, 16, lambda a, b, y=y, z=z: box(a, y, z, b, y + 3.2, z + 1.2, "wood"))
    e += boards(-8, 24, 16, lambda a, b: box(a, 28.9, 13.2, b, 30, 15, "cream"))
    # Sides: a cream frame with an armrest and a rounded front.
    for x in (-9.5, 24):
        e += [box(x, 12, 13, x + 1.5, 29, 15, "cream"), box(x, 12, 0.5, x + 1.5, 13.5, 13, "cream"),
              box(x, 13.5, 0.5, x + 1.5, 21, 2, "cream"), box(x - 0.25, 21, 0, x + 1.75, 22.4, 13, "wood"),
              box(x + 0.25, 13.5, 6.5, x + 1.25, 21, 7.5, "metal")]
    # Rail for the feet, on two struts that slant forward from the bearers into the rail.
    for x in (-4.75, 19.25):
        e.append(box(x, 3.85, -1.8, x + 1.5, 12.9, -0.3, "metal", ("x", 22.5, (x, 12.75, -1.05))))
    e += boards(-6, 22, 14, lambda a, b: box(a, 4, -5.2, b, 5.3, -3.6, "metal"))
    # Lower end of the hanger, behind the backrest, with its brace.
    e += [box(7, 11, 15, 9, 32, 17, "cream"), box(-8, 23, 14.1, 7, 24.5, 15.3, "metal"), box(9, 23, 14.1, 24, 24.5, 15.3, "metal"),
          box(6.5, 11, 13.5, 9.5, 13.5, 17.5, "brass"), box(6.5, 22.6, 14.6, 9.5, 25, 17.4, "brass")]
    write("chair", e)


def hanger():
    e = [box(7, -3, 15, 9, 13, 17, "cream"), box(7, 13, 15, 9, 19.6, 17, "cream"),
         # Over the riders' heads and forward to the rope.
         box(7, 18.6, 15, 9, 30.4, 17, "cream", ("x", -45, (8, 19.6, 16))),
         box(6.5, 18.2, 14.5, 9.5, 20.8, 17.5, "brass"),
         box(7, 26, 7, 9, 29.6, 9, "cream"),
         # The grip: jaws from below, clear of the sheaves above.
         box(6, 29.4, 5.5, 10, 31, 10.5, "brass"), box(5.6, 30.4, 6.2, 6.6, 32, 9.8, "dark"), box(9.4, 30.4, 6.2, 10.4, 32, 9.8, "dark")]
    write("hanger", e)


def wheel():
    # The rope runs in the groove at radius 32.
    e = [box(24.5, -2, -8.1, 29.8, 2, 8.1, "cream"), box(29.8, -2.6, -8.4, 31.4, -1.4, 8.4, "dark"), box(29.8, 1.4, -8.4, 31.4, 2.6, 8.4, "dark"),
         box(6, -1, -1, 24.5, 1, 1, "wood"), box(0, -2.4, -2.2, 8, 2.4, 2.2, "brass")]
    # The spoke is longer than a tile.
    e[3:4] = [box(6, -1, -1, 16, 1, 1, "wood"), box(16, -1, -1, 24.5, 1, 1, "wood")]
    write("wheel", e)


def sheave():
    e = [box(6.6, 5, 7, 9.4, 14, 9, "cream"), box(6.2, 14, 2, 9.8, 16, 14, "cream"), box(6.9, 6.5, 0, 9.1, 8.5, 16, "metal")]
    for z in (0.5, 11.5):
        # A roller on the rope: two boxes make eight corners.
        for angle in (0, 45):
            e.append(box(7, 1.6, z, 9, 5.6, z + 4, "dark", ("x", angle, (8, 3.6, z + 2)) if angle else None))
        e.append(box(6.7, 3, z + 1.4, 9.3, 7, z + 2.6, "brass"))
    write("sheave", e)


texture()
rope()
chair()
hanger()
wheel()
sheave()
