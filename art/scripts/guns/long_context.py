"""Writes Long Context, the lance with a pen for a point that a scroll runs through, what it throws, the giant roll and the scroll its kills end in (docs/m1b/gun_rework.md §6).

Run from anywhere: python3 art/scripts/guns/long_context.py   (needs Pillow)
"""
import math
import random

from PIL import Image

from gun_kit import RIGHT, animations, drawn, glow, keys, metal, mix, paper, plastic, save, save_shot, save_sprite, sockets, static, wood

IVORY, GOLD, BRASS, WALNUT, STEEL = plastic((226, 216, 196)), metal((232, 186, 88)), metal((172, 122, 58)), wood((86, 46, 38)), metal((66, 62, 82))
PAPER, WAX, LIGHT = paper((246, 230, 192)), plastic((178, 36, 42)), glow((255, 196, 92))
INK, FADED, SEAL = (62, 40, 66), (150, 116, 96), (236, 108, 88)
INKS = {"i": INK, "f": FADED, "r": WAX, "g": LIGHT, "b": GOLD, "o": BRASS, "d": STEEL}


def writing(w, h, seed=3, margin=1, big=True):
    """Lines of small words, in pixels, with a coloured first letter."""
    rng, rows = random.Random(seed), []
    for y in range(h):
        row = ["."] * w
        if y % 2 == 1 and y < h - 1:
            x = margin
            while x < w - margin:
                word = rng.randint(1, 4)
                for i in range(x, min(w - margin, x + word)):
                    row[i] = "i" if rng.random() < 0.8 else "f"
                x += word + 1
                if y % 8 == 7 and x > w * 0.5:
                    break
        rows.append(row)
    if big:
        for y in range(1, min(3, h)):
            for x in range(margin, min(margin + 2, w)):
                rows[y][x] = "r"
    return ["".join(r) for r in rows]


def roll(y, z, grow):
    """A round of paper across the gun, 4 wide and 2 high, of four flat boxes."""
    return [("roll_%d" % i, [-2, y - 1, z - 0.5], [4, 2, 1], PAPER, grow - 0.02 * i, [turn, 0, 0]) for i, turn in enumerate((0, 45, 90, 135))]


# A band round the ivory, one pixel lower on every side: it winds.
def winding(n):
    return {f: ["".join("r" if (x + dx) % 12 == 0 else "b" if (x + dx) % 12 == 1 else "." for x in range(n)) for dx in (0, 1, 2, 3)] for f in ("east", "west")}


def tail(i, y, h, z):
    """A piece of the paper that hangs out of it."""
    return [("tail", [1.9, y, z], [1, h, 4], drawn(PAPER, INKS, True, east=writing(8, h * 2, 10 + i, 2, False), west=writing(8, h * 2, 20 + i, 2, False)), -0.42)]


FRAME = ["oooooooooooooo"] + ["o" + "." * 12 + "o"] * 4 + ["oooooooooooooo"]
RINGS = [-14, -18, -22, -26]
LANCE = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("breech", [-2, 2, -7], [4, 3, 8], drawn(WALNUT, INKS, True, east=FRAME, west=FRAME), 0), ("breech_front", [-2, 2, -8], [4, 4, 1], GOLD, 0.12), ("breech_back", [-2, 2, 1], [4, 3, 1], GOLD, 0.06),
        ("slot", [1.3, 3.4, -4.8], [1, 1, 4], GOLD, -0.12), ("seal", [-2.6, 2.6, -4.2], [1, 2, 2], WAX, -0.12), ("seal_45", [-2.6, 2.6, -4.2], [1, 2, 2], WAX, -0.18, [45, 0, 0]), ("seal_mark", [-2.75, 3.1, -3.7], [1, 1, 1], drawn(WAX, {"s": SEAL}, True, east=["ss", "ss"], west=["ss", "ss"]), -0.2),
        *[("bracket_%d" % i, [x, 4.6, z], [1, 2, 1], GOLD, -0.18) for i, (x, z) in enumerate([(-2.6, -0.8), (1.6, -0.8), (-2.6, -6.2), (1.6, -6.2)])],
        # The guard of a lance: two steps of a cone.
        ("cone_1", [-2, 2, -9], [4, 4, 1], IVORY, 0.32), ("cone_1b", [-3, 3, -9], [6, 2, 1], IVORY, 0.05), ("cone_1c", [-1, 1, -9], [2, 6, 1], IVORY, 0.05), ("cone_2", [-2, 2, -10], [4, 4, 1], GOLD, -0.05), ("cone_3", [-1, 3, -12], [2, 2, 2], GOLD, 0.45), ("cone_3b", [-1, 3, -12], [2, 2, 2], BRASS, 0.3, [0, 0, 45]),
        ("shaft_1", [-1, 3, -20], [2, 2, 8], drawn(IVORY, INKS, True, **winding(16)), 0.16), ("shaft_2", [-1, 3, -30], [2, 2, 10], drawn(IVORY, INKS, True, **winding(20)), 0.0),
        *[("ring_%d" % i, [-1, 3, z], [2, 2, 1], GOLD, 0.34) for i, z in enumerate(RINGS)],
        ("foregrip", [-1, 1.7, -17], [2, 1, 6], WALNUT, 0.1), ("foregrip_cap", [-1, 1.7, -17.6], [2, 1, 1], GOLD, 0.16),
        # The butt ends in a volute, like a scroll does.
        ("wrist", [-1, 2, 2], [2, 3, 4], WALNUT, -0.05, [-9, 0, 0], [0, 5, 2]), ("stock", [-1, 1.4, 5.6], [2, 4, 4], drawn(WALNUT, INKS, True, east=["bbbbbbbbbb"] + [".........."] * 7, west=["bbbbbbbbbb"] + [".........."] * 7), 0.04, [-9, 0, 0], [0, 5, 2]),
        ("volute", [-1, 0.6, 9.3], [2, 4, 4], drawn(GOLD, INKS, True, east=["oooooooo", "o......o", "o.oooo.o", "o.o..o.o", "o.o.oo.o", "o.o....o", "o.oooooo", "o......."], west=["oooooooo", "o......o", "o.oooo.o", "o.o..o.o", "o.oo.o.o", "o....o.o", "oooooo.o", ".......o"]), 0.12, [-9, 0, 0], [0, 5, 2]),
        ("guard", [-0.5, -0.2, -4], [1, 1, 4], GOLD, -0.28), ("guard_front", [-0.5, 0, -4], [1, 2, 1], GOLD, -0.28), ("trigger", [-0.5, 0.3, -2], [1, 2, 1], STEEL, -0.25, [18, 0, 0]),
    ]),
    # The point is the nib of a pen. It is always wet.
    "nib": ("gun", [0, 4, -30], None, [
        ("feed", [-1, 2.7, -33], [2, 1, 4], STEEL, -0.1), ("collar", [-1, 3, -31], [2, 2, 1], GOLD, 0.42),
        ("wide", [-2, 3.6, -34], [4, 1, 3], drawn(GOLD, INKS, True, up=["........", "...ii...", "...ii...", "...ii...", "...ii...", "..iiii.."]), -0.12), ("neck", [-1, 3.6, -36], [2, 1, 2], drawn(GOLD, INKS, True, up=[".ii."] * 4), 0.02), ("point", [-0.5, 3.6, -38], [1, 1, 2], GOLD, -0.08), ("ink", [-0.5, 3.6, -38.7], [1, 1, 1], LIGHT, -0.2),
    ]),
    "scroll_b": ("gun", [0, 5.9, -5.7], None, roll(5.9, -5.7, -0.1) + [("rod", [-3, 5.4, -6.2], [6, 1, 1], GOLD, -0.22)]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], WALNUT, 0), ("cap", [-1, -3.3, 0], [2, 1, 3], GOLD, 0.12), ("strap", [-1, 0.6, 0], [2, 1, 3], GOLD, 0.06)]),
    "magazine": ("gun", [0, 5.9, -0.3], None, [("sheet", [-2, 6.2, -5.6], [4, 1, 5], drawn(PAPER, INKS, True, up=writing(8, 10)), -0.4)]),
    "scroll_a": ("magazine", [0, 5.9, -0.3], None, roll(5.9, -0.3, 0.14) + [("rod", [-3, 5.4, -0.8], [6, 1, 1], GOLD, -0.22)]),
    "tail_1": ("gun", [2.3, 3.9, -3], [0, 0, 8], tail(0, 1.0, 3, -4.8)),
    "tail_2": ("tail_1", [2.4, 2, -3], [0, 0, 6], tail(1, -0.9, 3, -4.8)),
    "tail_3": ("tail_2", [2.4, 0.1, -3], [0, 0, -8], tail(2, -2.8, 3, -4.8)),
    "tail_4": ("tail_3", [2.4, -1.8, -3], [0, 0, -14], tail(3, -4.7, 3, -4.8)),
    # One more ring of light for every lance it has thrown: the gun grows too.
    **{"charge_%d" % (i + 1): ("gun", [0, 4, z], None, [("light", [-2, 2, z], [4, 4, 1], LIGHT, -0.3), ("light_45", [-2, 2, z], [4, 4, 1], LIGHT, -0.36, [0, 0, 45])]) for i, z in enumerate(RINGS)},
}

# --- Movement ------------------------------------------------------------------------------------------------------------

HOLD = {"rotation": [-60, 30, 92], "position": [0, 0, -10]}
ARMS = {"right_arm": static(RIGHT), "left_arm": static(HOLD)}


def fire(arms):
    """The whole lance is thrust forward, then thrown back. A yard of paper runs through."""
    return {"animation_length": 0.8, "bones": {**arms,
            "root": {"rotation": keys({0: [0, 0, 0], 0.05: [-2, 0, 0], 0.14: [13, 0, 0], 0.8: [0, 0, 0]}), "position": keys({0: [0, 0, 0], 0.05: [0, 0, -5], 0.14: [0, 0.6, 5], 0.8: [0, 0, 0]})},
            "nib": {"position": keys({0: [0, 0, 0], 0.05: [0, 0, -2], 0.16: [0, 0, 1.4], 0.5: [0, 0, 0]})},
            "scroll_b": {"scale": keys({0: [1, 1, 1], 0.2: [1, 1.35, 1.35], 0.8: [1, 1, 1]})}, "scroll_a": {"scale": keys({0: [1, 1, 1], 0.2: [1, 0.55, 0.55], 0.8: [1, 1, 1]})}}}


# The empty roll is thrown off, a fat new one laid in, and the pen gets a tap.
GRAB = {"rotation": [-80, 20, 60], "position": [2, -2, -4]}
RELOAD = {"animation_length": 3, "bones": {"right_arm": static(RIGHT),
          "left_arm": {"rotation": keys({0: HOLD["rotation"], 0.35: GRAB["rotation"], 2.1: GRAB["rotation"], 2.7: HOLD["rotation"]}),
                       "position": keys({0: HOLD["position"], 0.35: GRAB["position"], 0.8: [4, -15, 0], 1.3: [4, -15, 0], 1.75: GRAB["position"], 2.1: [2, -2, -7], 2.7: HOLD["position"]})},
          "magazine": {"position": keys({0: [0, 0, 0], 0.35: [0, 0, 0], 0.55: [0, 6, 2], 0.85: [9, -10, 4], 1.25: [3, -14, 0], 1.75: [0, 1.5, 0], 1.9: [0, 0, 0]}), "rotation": keys({0: [0, 0, 0], 0.35: [0, 0, 0], 0.85: [220, 0, 90], 1.25: [0, 0, 0]})},
          "root": {"rotation": keys({0: [0, 0, 0], 0.35: [12, 0, 14], 1.9: [12, 0, 14], 2.0: [15, 0, 12], 2.55: [-5, 0, 0], 3: [0, 0, 0]}), "position": keys({0: [0, 0, 0], 0.35: [0, 1, 1], 1.9: [0, 1, 1], 2.0: [0, 0.2, 1], 3: [0, 0, 0]})},
          "nib": {"rotation": keys({0: [0, 0, 0], 2.1: [0, 0, 0], 2.5: [0, 0, 360]}, "easeInOutBack")}}}


def sway(*a):
    """A round of four seconds that ends as it began."""
    n = len(a)
    return {"rotation": keys({round(i * 4 / n, 3): [0, v[0], v[1]] for i, v in enumerate(a + (a[0],))})}


# The scroll runs through without end, and its paper stirs.
LIVING = {"scroll_a": {"rotation": keys({0: [0, 0, 0], 2: [180, 0, 0], 4: [360, 0, 0]}, "linear")}, "scroll_b": {"rotation": keys({0: [0, 0, 0], 2: [180, 0, 0], 4: [360, 0, 0]}, "linear")},
          "tail_1": sway((0, 0), (4, 5), (0, 0), (-4, -2)), "tail_2": sway((5, -5), (0, 6), (-5, 6), (0, -6)), "tail_3": sway((8, -9), (4, 4), (-8, 12), (-4, -4)), "tail_4": sway((8, 6), (10, -12), (-8, -4), (-10, 14)),
          "nib": {"position": keys({0: [0, 0, 0], 2: [0, 0, -0.35], 4: [0, 0, 0]})}}


# --- What it shoots and shows ----------------------------------------------------------------------------------------------

POINT = {"nib": ("root", [0, 0, 0], None, [
    ("collar", [-2, -2, 1], [4, 4, 2], GOLD, 0.1), ("feed", [-1, -2, -4], [2, 2, 5], STEEL, 0), ("wide", [-3, -0.5, -5], [6, 1, 6], drawn(GOLD, INKS, True, up=["............"] * 3 + [".....ii....."] * 7 + ["....iiii...."] * 2), 0.1),
    ("neck", [-2, -0.5, -8], [4, 1, 3], drawn(GOLD, INKS, True, up=["...ii..."] * 6), 0.1), ("thin", [-1, -0.5, -11], [2, 1, 3], GOLD, 0.1), ("ink", [-1, -0.5, -13], [2, 1, 2], LIGHT, -0.1)])}
# One link of the lance: a sheet rolled tight, with a band of light.
LINK = {"link": ("root", [0, 0, 0], None, [
    ("paper", [-1, -1, -5], [2, 2, 10], drawn(PAPER, INKS, True, **{f: writing(20, 4, 7, 0, False) for f in ("east", "west")}, up=["i..i", "....", ".ii.", "...."] * 5), 0.35),
    ("band", [-2, -2, -5], [4, 4, 1], GOLD, -0.15), ("band_45", [-2, -2, -5], [4, 4, 1], GOLD, -0.3, [0, 0, 45]), ("light", [-1, -1, -4], [2, 2, 1], LIGHT, 0.6)])}


def cylinder(w, r, colour, lines):
    """Lies across, as wide as `w`."""
    face = drawn(colour, INKS, True, **{f: lines for f in ("up", "down", "north", "south")})
    return [("round_%d" % i, [-w // 2, -r, -round(r * 0.42)], [w, 2 * r, 2 * round(r * 0.42)], face, -0.02 * i, [turn, 0, 0], [0, 0, 0]) for i, turn in enumerate((0, 45, 90, 135))]


# The roll that runs down the lane, 40 units wide.
GIANT = {"roll": ("root", [0, 0, 0], None, cylinder(40, 12, PAPER, writing(80, 20, 11, 4, False)) + [
    ("rod", [-24, -2, -2], [48, 4, 4], GOLD, 0), ("knob_r", [-27, -3, -3], [4, 6, 6], GOLD, 0), ("knob_l", [23, -3, -3], [4, 6, 6], GOLD, 0),
    ("glow_r", [-21, -4, -4], [1, 8, 8], LIGHT, 0), ("glow_l", [20, -4, -4], [1, 8, 8], LIGHT, 0)])}
# What is left of whoever it kills: rolled up, 16 units high, and sealed.
FILED = {"scroll": ("root", [0, 0, 0], None, [("a", [-3, -8, -3], [6, 16, 6], drawn(PAPER, INKS, True, **{f: writing(12, 32, i, 1) for i, f in enumerate(("east", "west", "north", "south"))}), 0), ("b", [-3, -8, -3], [6, 16, 6], drawn(PAPER, INKS, True, **{f: writing(12, 32, 9 + i, 1) for i, f in enumerate(("east", "west", "north", "south"))}), -0.05, [0, 45, 0]),
         ("top", [-2, 8, -2], [4, 1, 4], GOLD, 0.3), ("low", [-2, -9, -2], [4, 1, 4], GOLD, 0.3), ("knob", [-1, 9, -1], [2, 2, 2], GOLD, 0), ("knob_low", [-1, -11, -1], [2, 2, 2], GOLD, 0)]),
         "seal": ("root", [0, 0, 0], None, [("ribbon", [-4, -1, -4], [8, 2, 8], WAX, -0.3), ("ribbon_45", [-4, -1, -4], [8, 2, 8], WAX, -0.35, [0, 45, 0]), ("wax", [-2, -2, -5], [4, 4, 1], WAX, 0.2), ("wax_45", [-2, -2, -5], [4, 4, 1], WAX, 0.1, [0, 0, 45]), ("mark", [-1, -1, -6], [2, 2, 1], LIGHT, -0.1)])}


GLOW, PALE = (255, 190, 84), (255, 246, 214)


def paint(w, h, light):
    """`light(x, y)`: a colour with alpha from 0 to 1, or None; x and y from -1 to 1."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    for px in range(w):
        for py in range(h):
            c = light((px + 0.5) / w * 2 - 1, (py + 0.5) / h * 2 - 1)
            if c:
                img.putpixel((px, py), tuple(int(max(0, min(255, v))) for v in c[:3]) + (round(max(0, min(1, c[3])) * 6) * 42,))
    return img


def page(w=40, h=64):
    """A page of a book, torn at the sides, and the same with nothing but its letters, for the light."""
    rng, sheet, words = random.Random(4), Image.new("RGBA", (w, h), (0, 0, 0, 0)), Image.new("RGBA", (w, h), (0, 0, 0, 0))
    left, right = 1, 1
    for y in range(h):
        left, right = (max(0, min(2, v + rng.choice((-1, 0, 0, 1)))) if 2 < y < h - 3 else 1 for v in (left, right))
        for x in range(left, w - right):
            rim = min(x - left, w - right - 1 - x)
            tone = 0.8 if rim == 0 else 0.93 if rim == 1 else 1 + rng.uniform(-0.025, 0.02) - 0.05 * (y % 16 == 0)
            sheet.putpixel((x, y), tuple(int(min(255, v * tone)) for v in (248, 232, 194)) + (255,))
    for y in range(3, h - 1, 4):
        x, stop = 5, w - 5 if (y // 4) % 5 != 3 else rng.randint(w // 2, w - 10)
        while x < stop:
            word = rng.randint(2, 6)
            for i in range(x, min(stop, x + word)):
                for dy in range(2):
                    if rng.random() < 0.78:
                        sheet.putpixel((i, y + dy), INK + (255,))
                        words.putpixel((i, y + dy), GLOW + (255,))
            x += word + 2
    for dy in range(8):  # a painted first letter
        for dx in range(8):
            if dy in (0, 7) or dx in (0, 7) or 2 < dx < 5 or dy == 3:
                sheet.putpixel((4 + dx, 2 + dy), (178, 36, 42, 255))
                words.putpixel((4 + dx, 2 + dy), (255, 120, 70, 255))
            else:
                sheet.putpixel((4 + dx, 2 + dy), (232, 186, 88, 255))
    return sheet, words


def strip():
    """The paper a lance leaves in the air: narrow, one line of writing."""
    rng, img = random.Random(8), Image.new("RGBA", (8, 64), (0, 0, 0, 0))
    for y in range(64):
        for x in range(8):
            img.putpixel((x, y), (tuple(int(v * (0.84 if x in (0, 7) else 1)) for v in (248, 232, 194))) + (255,))
        if y % 9 != 8:
            for x in range(2, 6):
                if rng.random() < 0.55:
                    img.putpixel((x, y), INK + (255,))
    return img


def flash(t):
    """A sun with long and short rays, as in the margin of an old book."""
    def light(x, y):
        r, a = math.hypot(x, y), math.atan2(y, x)
        ray = abs(((a / math.pi * 8) % 1) - 0.5) * 2
        far = (0.95 if int((a / math.pi * 8) % 2) else 0.6) * (0.55 + 0.45 * t)
        core = 1.15 - r / (0.42 * (1 - 0.8 * t))
        best = max(core, (1.1 - r / far) * (1 if ray < 0.55 * (1 - r) + 0.12 else 0) * (1 - 0.55 * t), 1 - abs(r - 0.36 - 0.4 * t) / 0.06 if t > 0.2 else 0)
        return mix(GLOW, (255, 255, 255), max(0, min(1, core))) + (best,) if best > 0.08 else None
    return paint(32, 32, light)


def halo():
    """Round every body it has gone through: two rings with letters between them."""
    rng = random.Random(6)
    signs = [[[rng.random() < 0.62 for _ in range(4)] for _ in range(3)] for _ in range(16)]

    def light(x, y):
        r, a = math.hypot(x, y), (math.atan2(y, x) / math.pi + 1) * 8
        if 0.9 < r < 0.98 or 0.58 < r < 0.63:
            return PALE + (1,)
        i, along, up = int(a) % 16, int((a % 1) * 5), int((r - 0.67) / 0.055)
        if 0.67 < r and 0 <= up < 4 and 1 <= along < 4 and signs[i][along - 1][up]:
            return GLOW + (1,)
        return GLOW + (0.17,) if 0.63 < r < 0.9 else None
    return paint(64, 64, light)


def scraps(t):
    """Paper torn to pieces."""
    rng = random.Random(9)
    bits = [(rng.uniform(-math.pi, math.pi), rng.uniform(0.45, 0.9), rng.uniform(0.1, 0.2), rng.uniform(0, 3)) for _ in range(9)]

    def light(x, y):
        for a, far, size, turn in bits:
            px, py = math.cos(a) * far * (0.2 + 0.8 * t), math.sin(a) * far * (0.2 + 0.8 * t) + 0.25 * t * t
            u, v = (x - px) * math.cos(turn + t) - (y - py) * math.sin(turn + t), (x - px) * math.sin(turn + t) + (y - py) * math.cos(turn + t)
            if abs(u) < size and abs(v) < size * 0.7 * (1 - 0.6 * t):
                return (INK if abs(v) < size * 0.16 and abs(u) < size * 0.7 else (248, 232, 194)) + (1,)
        core = 1 - math.hypot(x, y) / (0.6 * (1 - t) + 0.02)
        return PALE + (core,) if core > 0.1 else None
    return paint(32, 32, light)


def glyph(n):
    """A letter that nobody can read."""
    rng = random.Random(40 + n)
    on = [[rng.random() < 0.55 for _ in range(3)] for _ in range(6)]
    img = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    for y in range(6):
        for x in range(6):
            if on[y][min(x, 5 - x)] or y in (0, 5) and n % 2:
                img.putpixel((x + 1, y + 1), GLOW + (255,))
    return img


if __name__ == "__main__":
    save("long_context", LANCE, {**sockets(4, -39, 8), "attachment_optic": ("gun", [0, 4.6, -15.5])}, animations(HOLD, fire, 3, [0, 10, 3], living=LIVING, seconds=4, reloaded=RELOAD), detail=2)
    save_shot("long_context", "nib", POINT, detail=2, size=64)
    save_shot("long_context", "link", LINK, detail=2)
    save_shot("long_context", "giant", GIANT, detail=2, size=256)
    save_shot("long_context", "filed", FILED, detail=2, size=64)
    sheet, words = page()
    save_sprite("long_context", "page", [sheet])
    save_sprite("long_context", "words", [words])
    save_sprite("long_context", "strip", [strip()])
    save_sprite("long_context", "flash", [flash(i / 3) for i in range(4)])
    save_sprite("long_context", "halo", [halo()])
    save_sprite("long_context", "scraps", [scraps(i / 5) for i in range(6)])
    for n in range(6):
        save_sprite("long_context", "glyph_%d" % n, [glyph(n)])
