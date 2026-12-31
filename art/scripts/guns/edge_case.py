"""Writes Edge Case, the briefcase that unfolds into a gun, its dice, and the case that shuts on whoever it kills (docs/m1b/gun_rework.md §6).

Run from anywhere: python3 art/scripts/guns/edge_case.py   (needs Pillow)
"""
import math
import random

from PIL import Image

from gun_kit import AWAY, RIGHT, animations, drawn, glow, keys, metal, mix, plastic, rubber, save, save_shot, save_sprite, sockets, static

LEATHER, STRAP, VELVET = plastic((122, 58, 34)), plastic((70, 34, 26)), plastic((58, 20, 44))
BRASS, OLD, STEEL, BLACK, BONE = metal((226, 178, 82)), metal((168, 120, 56)), metal((70, 68, 78)), rubber((44, 40, 46)), plastic((240, 232, 212))
LIME, PIP, STITCH, SHADE = glow((132, 255, 84)), (34, 28, 40), (214, 164, 96), (84, 38, 26)


def stitched(w, h, **more):
    """Leather with a seam one pixel in from its edge, in pixels: w and h are the face's."""
    rows = [["."] * w for _ in range(h)]
    for x in range(1, w - 1):
        rows[1][x] = rows[h - 2][x] = "s" if x % 3 else "d"
    for y in range(1, h - 1):
        rows[y][1] = rows[y][w - 2] = "s" if y % 3 else "d"
    for (x0, y0), art in more.items():
        for y, line in enumerate(art):
            for x, letter in enumerate(line):
                rows[y0 + y][x0 + x] = letter
    return ["".join(r) for r in rows]


def side(art):
    rows = [list(r) for r in stitched(18, 10)]
    for (x0, y0), lines in art.items():
        for y, line in enumerate(lines):
            for x, letter in enumerate(line):
                if letter != " ":
                    rows[y0 + y][x0 + x] = letter
    return ["".join(r) for r in rows]


INKS = {"s": STITCH, "d": SHADE, "b": BRASS, "k": PIP, "w": BONE, "g": LIME, "o": OLD}
# On the one side a lock with three wheels, on the other a sticker from the casino it was thrown out of.
LOCK = side({(6, 3): ["bbbbbbb", "bkwkwkb", "bgkgkgb", "bbbbbbb"]})
STICKER = side({(10, 3): ["wwwww", "wkwkw", "wwkww", "wkwkw", "wwwww"], (5, 4): ["ooo", "o o", "ooo"]})
TOP = ["s."] * 18


def lid(x, art):
    out = -1 if x < 0 else 1
    corner = [("corner_%d" % i, [x, y, z], [2, 1, 2], BRASS, 0.1) for i, (y, z) in enumerate([(2, -8), (6, -8), (2, -1), (6, -1)])]
    edge = -1 if x < 0 else 0
    return [("lid", [x, 2, -8], [2, 5, 9], drawn(LEATHER, INKS, True, **art), -0.06), *corner,
            ("rim", [edge, 6.45, -7], [1, 1, 7], OLD, -0.2),
            ("hasp", [x + (0 if x < 0 else 1) + out * 0.8, 4.6, -7], [1, 2, 1], BRASS, -0.2), ("hasp_pin", [x + (0 if x < 0 else 1) + out * 1.0, 5.2, -7], [1, 1, 1], STEEL, -0.3),
            ("hasp_2", [x + (0 if x < 0 else 1) + out * 0.8, 4.6, -1], [1, 2, 1], BRASS, -0.2)]


def die(at, grow=0.0, turned=None, small=False):
    """A die of 2 x 2 x 2 units, 4 x 4 pixels a side."""
    face = {1: ["....", ".kk.", ".kk.", "...."], 2: ["k...", "....", "....", "...k"], 3: ["k...", ".k..", "..k.", "...k"], 4: ["k..k", "....", "....", "k..k"], 5: ["k..k", ".kk.", ".kk.", "k..k"], 6: ["k..k", "k..k", "k..k", "k..k"]}
    box = ("die", at, [2, 2, 2], drawn(BONE, {"k": PIP}, True, up=face[5], down=face[2], east=face[3], west=face[4], north=face[6], south=face[1]), grow)
    return box + ((turned,) if turned else ())


SPOTS = [(-1.7, 5.2), (0.7, 5.2), (-1.7, 4.0), (0.7, 4.0), (-1.7, 2.8), (0.7, 2.8)]
CASE = {
    "gun": ("root", [0, 0, 1.5], None, [
        # The spine between the two lids: velvet, and light that looks out when they open.
        ("velvet", [-1, 2, -8], [2, 5, 9], VELVET, -0.3), ("seam", [-1, 6, -7], [2, 1, 7], LIME, -0.32),
        # Its back is a die that counts the shots.
        ("back", [-2, 2, 1], [4, 5, 1], BONE, 0.0), ("back_top", [-2, 6, 1], [4, 1, 1], BRASS, 0.12), ("back_low", [-2, 2, 1], [4, 1, 1], BRASS, 0.12),
        *[("socket_%d" % i, [x, y, 1.4], [1, 1, 1], STEEL, -0.12) for i, (x, y) in enumerate(SPOTS)],
        ("front", [-2, 3, -9], [4, 3, 1], BRASS, 0.05), ("front_core", [-1, 2.3, -9], [2, 4, 1], OLD, 0.0),
        ("post_1", [-0.5, 6.8, -6], [1, 1, 1], BRASS, -0.05), ("post_2", [-0.5, 6.8, -2], [1, 1, 1], BRASS, -0.05), ("carry", [-1, 7.3, -6], [2, 1, 5], STRAP, -0.18),
        ("guard", [-0.5, -0.2, -4], [1, 1, 4], BRASS, -0.28), ("guard_front", [-0.5, 0, -4], [1, 2, 1], BRASS, -0.28), ("trigger", [-0.5, 0.3, -2], [1, 2, 1], STEEL, -0.25, [18, 0, 0]),
    ]),
    "lid_r": ("gun", [-0.4, 2, 0], None, lid(-2, {"east": STICKER, "west": STICKER, "up": TOP})),
    "lid_l": ("gun", [0.4, 2, 0], None, lid(0, {"east": LOCK, "west": LOCK, "up": TOP})),
    **{"charge_%d" % (i + 1): ("gun", [0, 0, 0], None, [("pip", [x, y, 1.55], [1, 1, 1], LIME, -0.02)]) for i, (x, y) in enumerate(SPOTS)},
    # The barrel slides out of the case. Between its two plates the next die turns in its cage.
    "barrel": ("gun", [0, 4.5, -9], None, [
        *[("rail_%d" % i, [x, y, -13], [1, 1, 4], BRASS, -0.28) for i, (x, y) in enumerate([(-2, 2.8), (1, 2.8), (-2, 5.2), (1, 5.2)])],
        ("plate", [-2, 3, -14], [4, 3, 1], BRASS, 0.05), ("plate_core", [-1, 2.3, -14], [2, 4, 1], OLD, 0.0),
    ]),
    "barrel_2": ("barrel", [0, 4.5, -14], None, [
        ("tube", [-1, 3.5, -18], [2, 2, 4], STEEL, 0.0), ("band", [-1, 3.5, -15], [2, 2, 1], BRASS, 0.18), ("under", [-0.5, 2.5, -17], [1, 1, 3], BRASS, -0.15),
        ("crown", [-1, 3.5, -19], [2, 2, 1], BRASS, 0.32), ("bore", [-1, 3.5, -19.4], [2, 2, 1], LIME, -0.35), ("sight", [-0.5, 5.6, -19], [1, 1, 1], STEEL, -0.2),
    ]),
    "spin": ("barrel", [0, 4.5, -11], [35, 45, 0], [die([-1, 3.5, -12])]),
    "tag": ("grip", [0, -3, 2.6], [-15, 0, 0], [("string", [-0.5, -4.6, 2.1], [1, 2, 1], STITCH, -0.38), ("tag", [-0.5, -6.6, 1.6], [1, 3, 2], drawn(STRAP, {"b": BRASS, "g": LIME}, True, east=["bbbb", "b..b", "bggb", "b..b", "bggb", "bbbb"], west=["bbbb", "b..b", "bggb", "b..b", "bggb", "bbbb"]), -0.32)]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], BLACK, 0), ("cap", [-1, -3.3, 0], [2, 1, 3], BRASS, 0.12), ("strap", [-1, 0.6, 0], [2, 1, 3], BRASS, 0.06)]),
    "magazine": ("gun", [0, 1, -6], None, [("shoe", [-1, 1.2, -8], [2, 1, 4], BRASS, 0.15), die([-1, -0.2, -7.9], -0.2), die([-1, -0.2, -6.0], -0.2, [90, 90, 0])]),
}

# --- Movement ------------------------------------------------------------------------------------------------------------

ARMS = {"right_arm": static(RIGHT), "left_arm": static(AWAY)}
SHUT = {"lid_r": [0, 0, 0], "lid_l": [0, 0, 0]}


def lids(track):
    """How far both are open, in degrees."""
    return {"lid_r": {"rotation": keys({t: [0, 0, -v] for t, v in track.items()}, "easeOutBack")}, "lid_l": {"rotation": keys({t: [0, 0, v] for t, v in track.items()}, "easeOutBack")}}


def fire(arms):
    """The barrel jumps back into the case, which gapes for a moment."""
    return {"animation_length": 0.35, "bones": {**arms, **lids({0: 0, 0.06: 16, 0.3: 0}),
            "root": {"rotation": keys({0: [0, 0, 0], 0.07: [11, 0, -3], 0.35: [0, 0, 0]}), "position": keys({0: [0, 0, 0], 0.07: [0, 0.3, 2.4], 0.35: [0, 0, 0]})},
            "barrel_2": {"position": keys({0: [0, 0, 0], 0.05: [0, 0, 3], 0.28: [0, 0, 0]})}}}


# It comes as a case, carried by its handle, and unfolds: over, lids out, barrel out, shut.
EQUIP = {"animation_length": 0.75, "bones": {**ARMS, **lids({0: 0, 0.25: 0, 0.4: 50, 0.55: 50, 0.68: 0}),
         "root": {"rotation": keys({0: [-80, 0, 30], 0.3: [-20, 0, 0], 0.45: [6, 0, 0], 0.75: [0, 0, 0]}), "position": keys({0: [2, -12, 5], 0.3: [0, 0, 1], 0.75: [0, 0, 0]})},
         "barrel": {"position": keys({0: [0, 0, 5.5], 0.35: [0, 0, 5.5], 0.5: [0, 0, 0]}, "easeOutBack")},
         "barrel_2": {"position": keys({0: [0, 0, 4.5], 0.45: [0, 0, 4.5], 0.6: [0, 0, 0]}, "easeOutBack")},
         "magazine": {"position": keys({0: [0, 2.6, 0], 0.45: [0, 2.6, 0], 0.6: [0, 0, 0]})}}}
# Open like a book, a fresh pair of dice thrown in from below, shut with a clap.
GRAB = {"rotation": [-80, 20, 60], "position": [2, -4, -6]}
RELOAD = {"animation_length": 2, "bones": {"right_arm": static(RIGHT), **lids({0: 0, 0.2: 0, 0.45: 78, 1.35: 78, 1.5: 0}),
          "left_arm": {"rotation": keys({0: AWAY["rotation"], 0.35: GRAB["rotation"], 1.5: GRAB["rotation"], 1.85: AWAY["rotation"]}),
                       "position": keys({0: AWAY["position"], 0.35: GRAB["position"], 0.7: [2, -16, 0], 0.95: [2, -16, 0], 1.25: GRAB["position"], 1.45: [2, -3, -6], 1.85: AWAY["position"]})},
          "magazine": {"position": keys({0: [0, 0, 0], 0.4: [0, 0, 0], 0.6: [0, -14, 0], 0.95: [0, -14, 0], 1.2: [0, 0, 0]}), "rotation": keys({0: [0, 0, 0], 0.6: [200, 0, 40], 0.95: [-300, 0, 0], 1.2: [0, 0, 0]})},
          "barrel_2": {"position": keys({0: [0, 0, 0], 0.3: [0, 0, 3.6], 1.5: [0, 0, 3.6], 1.65: [0, 0, 0]}, "easeOutBack")},
          "root": {"rotation": keys({0: [0, 0, 0], 0.35: [14, -8, 14], 1.3: [14, -8, 14], 1.46: [18, 0, -4], 1.6: [-8, 0, 0], 2: [0, 0, 0]}),
                   "position": keys({0: [0, 0, 0], 0.35: [0, 1, 1], 1.3: [0, 1, 1], 1.46: [0, 2, 1], 2: [0, 0, 0]})}}}
# The next die never rests, the light in the seam breathes, the tag swings.
LIVING = {"spin": {"rotation": keys({0: [35, 45, 0], 1: [215, 135, 0], 1.5: [215, 315, 90], 2.5: [395, 315, 180], 3: [395, 405, 360]}, "easeInOutBack")},
          "tag": {"rotation": keys({0: [7, 0, 2], 1.5: [-7, 0, 6], 3: [7, 0, 2]})},
          "barrel": {"position": keys({0: [0, 0, 0], 1.5: [0, 0, 0.25], 3: [0, 0, 0]})}}


# --- What it shoots and shows ----------------------------------------------------------------------------------------------

def pips(n):
    """Where the points of a face are, from -1 to 1."""
    a = 0.5
    return {1: [(0, 0)], 2: [(-a, -a), (a, a)], 3: [(-a, -a), (0, 0), (a, a)], 4: [(-a, -a), (a, -a), (-a, a), (a, a)], 5: [(-a, -a), (a, -a), (0, 0), (-a, a), (a, a)],
            6: [(-a, -a), (a, -a), (-a, 0), (a, 0), (-a, a), (a, a)]}[n]


def paint(side, light):
    """`light(x, y)` gives a colour with alpha from 0 to 1, or None; x and y from -1 to 1."""
    img = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for px in range(side):
        for py in range(side):
            c = light((px + 0.5) / side * 2 - 1, (py + 0.5) / side * 2 - 1)
            if c:
                img.putpixel((px, py), tuple(int(max(0, min(255, v))) for v in c[:3]) + (round(max(0, min(1, c[3])) * 6) * 42,))
    return img


GREEN, PALE = (124, 255, 90), (236, 255, 214)


def face(n):
    """The face of a die drawn in light."""
    def light(x, y):
        m = max(abs(x), abs(y))
        if any(math.hypot(x - px, y - py) < 0.17 for px, py in pips(n)):
            return PALE + (1,)
        if 0.8 < m < 0.92 and min(abs(x), abs(y)) < 0.8:
            return GREEN + (1,)
        return (20, 60, 24, 0.55) if m <= 0.8 else None
    return paint(24, light)


def flash(t):
    """Squares inside squares, turned against each other: a die thrown apart."""
    def light(x, y):
        best = 0
        for turn, size, thick in ((0, 0.42 + 0.4 * t, 0.16), (math.pi / 4, 0.3 + 0.5 * t, 0.12)):
            u, v = x * math.cos(turn) - y * math.sin(turn), x * math.sin(turn) + y * math.cos(turn)
            best = max(best, 1 - abs(max(abs(u), abs(v)) - size) / (thick * (1.15 - t)))
        core = 1.1 - math.hypot(x, y) / (0.5 * (1 - t) + 0.02)
        ray = 1 - min(abs(x), abs(y)) / 0.07 - 0.9 * max(abs(x), abs(y)) - t
        best = max(best * (1 - 0.45 * t), core, ray)
        return mix(GREEN, (255, 255, 255), min(1, max(0, core))) + (best,) if best > 0.08 else None
    return paint(32, light)


def shards(t):
    rng = random.Random(5)
    bits = [(rng.uniform(-math.pi, math.pi), rng.uniform(0.5, 0.95), rng.uniform(0.07, 0.15)) for _ in range(10)]

    def light(x, y):
        core = 1.1 - (abs(x) + abs(y)) / (0.6 * (1 - t) + 0.02)
        best = core
        for a, far, size in bits:
            px, py = math.cos(a) * far * (0.25 + 0.75 * t), math.sin(a) * far * (0.25 + 0.75 * t)
            if max(abs(x - px), abs(y - py)) < size * (1.1 - 0.7 * t):
                best = max(best, 1)
        return mix(GREEN, (255, 255, 255), max(0, core)) + (best,) if best > 0.05 else None
    return paint(32, light)


def thread(side=16):
    """A line of light: white in the middle, gone at the edge."""
    img = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for x in range(side):
        d = abs((x + 0.5) / side * 2 - 1)
        for y in range(side):
            img.putpixel((x, y), tuple(int(v) for v in mix((255, 255, 255), GREEN, min(1, d * 2.6))) + (int(255 * max(0, 1 - d) ** 1.6 if d > 0.2 else 255),))
    return img


BIG = {"root_die": ("root", [0, 0, 0], None, [("die", [-3, -3, -3], [6, 6, 6], drawn(BONE, {"k": PIP, "g": LIME}, True,
       **{f: ["".join("k" if any(abs((x + .5) / 6 - 1 - px) < .2 and abs((y + .5) / 6 - 1 - py) < .2 for px, py in pips(n)) else "." for x in range(12)) for y in range(12)]
          for f, n in dict(up=5, down=2, east=3, west=4, north=6, south=1).items()}), 0),
       # A second skin of light at its edges.
       ])}


def half(x):
    """Half a case of 16 x 16 x 8 units that stands open like a book, seen from outside as leather, from inside as velvet."""
    out = -1 if x < 0 else 1
    plank = ["".join("s" if (a in (2, 25) and 2 <= b <= 29 or b in (2, 29) and 2 <= a <= 25) and (a + b) % 3 else "." for a in range(28)) for b in range(32)]
    board = 2 * x if x < 0 else x
    return [("board", [-8 if x < 0 else 6, -8, -7], [2, 16, 14], drawn(LEATHER, INKS, True, east=plank, west=plank), 0), ("lining", [-6.2 if x < 0 else 5.2, -7, -6], [1, 14, 12], VELVET, 0),
            ("top", [-8 if x < 0 else 0, 7, -7], [8, 1, 14], LEATHER, 0), ("low", [-8 if x < 0 else 0, -8, -7], [8, 1, 14], LEATHER, 0),
            ("front", [-8 if x < 0 else 0, -7, -7], [8, 14, 1], LEATHER, 0), ("back", [-8 if x < 0 else 0, -7, 6], [8, 14, 1], LEATHER, 0),
            *[("cap_%d" % i, [-8 if x < 0 else 5, y, z], [3, 3, 3], BRASS, 0.25) for i, (y, z) in enumerate([(-8, -7), (5, -7), (-8, 4), (5, 4)])],
            ("edge_top", [-1 if x < 0 else 0, 7, -7], [1, 1, 14], BRASS, 0.2), ("edge_front", [-1 if x < 0 else 0, -8, -7], [1, 16, 1], BRASS, 0.2), ("edge_back", [-1 if x < 0 else 0, -8, 6], [1, 16, 1], BRASS, 0.2)]


CLOSED = {"half_r": ("root", [0, -8, 0], None, half(-1)), "half_l": ("root", [0, -8, 0], None, half(1)),
          "handle": ("root", [0, 8, 0], None, [("post_1", [-1, 8, -4], [2, 2, 1], BRASS, 0), ("post_2", [-1, 8, 3], [2, 2, 1], BRASS, 0), ("bar", [-1, 9.6, -4], [2, 1, 8], STRAP, 0.1)])}

if __name__ == "__main__":
    a = animations(AWAY, fire, 2, [0, -12, 3], living=LIVING, seconds=3, reloaded=RELOAD)
    a["animations"]["equip"] = EQUIP
    save("edge_case", CASE, sockets(4.5, -19.6, 8), a, detail=2)
    save_shot("edge_case", "die", BIG, detail=2)
    save_shot("edge_case", "closed", CLOSED, detail=2, size=128)
    for n in range(1, 7):
        save_sprite("edge_case", "face_%d" % n, [face(n)])
    save_sprite("edge_case", "flash", [flash(i / 3) for i in range(4)])
    save_sprite("edge_case", "shards", [shards(i / 5) for i in range(6)])
    save_sprite("edge_case", "thread", [thread()])
