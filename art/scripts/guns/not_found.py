"""Writes 404 (docs/m1b/gun_rework.md): the gun, the digits it shoots, the block that stands in for what is missing, and its pictures.

Run from anywhere: python3 art/scripts/guns/not_found.py   (needs Pillow)
"""
import random

from PIL import Image

from gun_kit import AWAY, animations, drawn, fire, glow, keys, metal, plastic, rubber, save, save_shot, save_sprite, sockets

PEARL, STEEL, BLACK, BRASS, GRIP = plastic((232, 226, 236)), metal((104, 100, 122)), metal((52, 48, 62)), metal((214, 164, 82)), rubber((58, 48, 66))
PINK, VOID, INK = glow((248, 60, 248)), (18, 8, 22), (40, 34, 48)
P = {"P": PINK, "k": VOID, "i": INK, "B": BRASS, "S": STEEL}


def missing(w, h, one=2):
    """The picture every game shows when it has none: pink and black squares, `one` pixels each."""
    return tuple("".join("P" if (x // one + y // one) % 2 else "k" for x in range(w)) for y in range(h))


def none(w, h, d, one=2):
    """A box with that on all of its sides, for `detail=2`."""
    w, h, d = 2 * w, 2 * h, 2 * d
    side = missing(d, h, one)
    return drawn(PINK, P, fine=True, up=missing(w, d, one), down=missing(w, d, one), north=missing(w, h, one), south=missing(w, h, one), east=side, west=side)


FOUR, ZERO = ("P.P", "P.P", "PPP", "..P", "..P"), ("PPP", "P.P", "P.P", "P.P", "PPP")


def decal(rows):
    """Only a digit, on both sides, over what is there."""
    rows = ("    ",) + tuple(r.replace(".", " ") + " " for r in rows)
    return drawn(None, P, fine=True, east=rows, west=rows)


PLATE = (" " * 12,) + ("i" * 12,) * 5
# A heavy pearl pistol whose middle was not found. The front hangs where it belongs, and a block of nothing turns in the gap.
LOST = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("slide", [-1.5, 3, -3], [3, 3, 7], PEARL, 0),
        ("slide_ridge", [-1, 6, -2], [2, 1, 6], drawn(PEARL, P, up=("ii",) + ("..",) * 3 + ("ii",) * 2), -0.25),
        ("slide_foot", [-1.5, 3, -4], [3, 1, 8], STEEL, 0.06),
        # A dark plate for the number.
        ("plate_dark", [-1.5, 3, -2], [3, 3, 6], drawn(None, P, fine=True, east=PLATE, west=PLATE), 0.08),
        ("slide_back", [-1, 3, 4], [2, 2, 1], STEEL, -0.1),
        # Broken off, each piece at another length, and behind the break there is nothing.
        ("break_right", [0.5, 4, -5], [1, 1, 2], PEARL, -0.01), ("break_left", [-1.5, 5, -4], [1, 1, 1], PEARL, -0.01), ("break_low", [-1.5, 3, -6], [2, 1, 2], STEEL, -0.02),
        ("hole", [-1.5, 4, -3], [3, 2, 1], none(3, 2, 1, 1), 0.03),
        ("frame", [-1, 2, -6], [2, 1, 9], BLACK, 0),
        ("rail", [-1, 1.5, -6], [2, 1, 3], STEEL, -0.2),
        ("tail", [-1, 2, 2.6], [2, 1, 2], BLACK, -0.05, [-22, 0, 0]),
        ("guard_low", [-0.5, -0.8, -4], [1, 1, 4], BLACK, -0.22), ("guard_front", [-0.5, -0.6, -4.4], [1, 3, 1], BLACK, -0.22),
        ("trigger", [-0.5, 0.2, -2], [1, 2, 1], BRASS, -0.27, [14, 0, 0]),
        ("hammer", [-0.5, 4.6, 4], [1, 2, 1], BRASS, -0.15, [-28, 0, 0]),
        ("sight_l", [-1.4, 6, 2.6], [1, 1, 1], BLACK, -0.18), ("sight_r", [0.4, 6, 2.6], [1, 1, 1], BLACK, -0.18),
        ("pin_1", [-1.5, 2, 0], [3, 1, 1], BRASS, -0.28), ("pin_2", [-1.5, 2, -5], [3, 1, 1], BRASS, -0.28),
    ]),
    "front": ("gun", [0, 4.5, -11], None, [
        ("muzzle_slide", [-1.5, 3, -15], [3, 3, 5], PEARL, 0),
        ("front_foot", [-1.5, 3, -15], [3, 1, 6], STEEL, 0.06),
        ("front_ridge", [-1, 6, -15], [2, 1, 5], PEARL, -0.25),
        ("vents", [-1.5, 4, -14], [3, 1, 3], drawn(None, P, fine=True, east=("i i i ",) * 2, west=(" i i i",) * 2), 0.02),
        ("bit_top", [-1.5, 5, -10], [2, 1, 1], PEARL, -0.01), ("bit_right", [0.5, 4, -10], [1, 1, 2], PEARL, -0.02), ("bit_low", [-0.5, 3, -9], [2, 1, 1], STEEL, -0.02),
        ("front_hole", [-1.5, 3, -11], [3, 3, 1], none(3, 3, 1, 1), 0.03),
        ("frame_front", [-1, 2, -14], [2, 1, 4], BLACK, 0),
        ("crown", [-1.5, 3, -16], [3, 3, 1], drawn(BRASS, P, fine=True, north=("......", "..kk..", ".kPPk.", ".kPPk.", "..kk..", "......")), 0.12),
        ("comp_l", [-1.5, 6, -15.6], [1, 1, 2], BLACK, -0.2), ("comp_r", [0.5, 6, -15.6], [1, 1, 2], BLACK, -0.2),
        ("sight_front", [-0.5, 6.1, -14], [1, 1, 1], PINK, -0.2),
    ]),
    "missing": ("gun", [0, 4.4, -7.5], [20, 30, 0], [("missing", [-1, 3.4, -8.5], [2, 2, 2], none(2, 2, 2), -0.05)]),
    "crumbs": ("gun", [0, 4.5, -7.5], None, [
        ("crumb_1", [-1.9, 5.3, -6.3], [1, 1, 1], PEARL, -0.2, [20, 10, 30]), ("crumb_2", [0.9, 2.7, -8.4], [1, 1, 1], STEEL, -0.22, [10, 40, 0]),
        ("crumb_3", [0.9, 5.2, -9.3], [1, 1, 1], PEARL, -0.3, [40, 0, 20]), ("crumb_4", [-1.9, 2.9, -9.2], [1, 1, 1], BRASS, -0.32, [0, 30, 20]),
        ("crumb_5", [-0.6, 6.2, -7.8], [1, 1, 1], PINK, -0.36),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [
        ("handle", [-1, -1.5, -0.5], [2, 4, 3], BLACK, 0),
        ("plate", [-1, -1.5, 0], [2, 3, 2], drawn(GRIP, P, fine=True, east=("....", ".BB.", ".BB.", "....", "....", "...."), west=("....", ".BB.", ".BB.", "....", "....", "....")), 0.16),
        ("handle_gap", [-1, -2.5, -0.5], [2, 1, 3], none(2, 1, 3, 1), -0.25),
        ("handle_low", [-1, -4, -0.5], [2, 1, 3], BLACK, 0.02), ("strap", [-0.5, -1.5, 2.2], [1, 4, 1], STEEL, -0.2),
    ]),
    "magazine": ("grip", [0, 0, 0], None, [("mag_base", [-1, -5, -0.5], [2, 1, 3], BRASS, 0.1), ("mag", [-0.5, -4.5, 0], [1, 5, 2], STEEL, -0.05)]),
    # One digit for every bullet that found somebody. With all three the next one deletes.
    "charge_1": ("gun", [0, 4, -2], None, [("digit_1", [-1.5, 3, -2], [3, 3, 2], decal(FOUR), 0.1)]),
    "charge_2": ("gun", [0, 4, 0], None, [("digit_2", [-1.5, 3, 0], [3, 3, 2], decal(ZERO), 0.1)]),
    "charge_3": ("gun", [0, 4, 2], None, [("digit_3", [-1.5, 3, 2], [3, 3, 2], decal(FOUR), 0.1)]),
    "charge_4": ("gun", [0, 6, 0], None, [("digit_4", [-0.5, 6.3, -1], [1, 1, 1], PINK, -0.3)]),
}


def jolts(*at, far=0.7):
    """It hangs in the air, and every now and then it is somewhere else for a moment."""
    rng, track = random.Random(len(at)), {0: [0, 0, 0], 1.5: [0, 0.3, -0.3], 3: [0, 0, 0]}
    for t in at:
        track.update({t: [0, 0.15, 0], t + 0.02: [rng.uniform(-far, far), rng.uniform(-far, far), rng.uniform(-far, far)], t + 0.09: [rng.uniform(-far, far), 0.1, 0.8], t + 0.12: [0, 0.15, 0]})
    return {"position": keys(dict(sorted(track.items())), "linear")}


LIVING = {
    "front": jolts(0.7, 0.9, 2.3),
    "missing": {"rotation": keys({0: [0, 0, 0], 3: [360, 720, 0]}, "linear"), "scale": keys({0: [1, 1, 1], 0.7: [1, 1, 1], 0.73: [1.5, 0.4, 1.5], 0.8: [1, 1, 1], 2.3: [1, 1, 1], 2.33: [0.4, 1.7, 0.4], 2.4: [1, 1, 1], 3: [1, 1, 1]}, "linear")},
    "crumbs": {"rotation": keys({0: [0, 0, 0], 3: [0, 0, 360]}, "linear")},
}
# The front slams home, is gone for a moment as its bullet is, and turns up again.
SNAP = {"position": keys({0: [0, 0, 0], 0.05: [0, 0, 5], 0.1: [0, 0, 5], 0.24: [0, 0, -3], 0.5: [0, 0, 0]}), "scale": keys({0: [1, 1, 1], 0.09: [1, 1, 1], 0.1: [0, 0, 0], 0.2: [0, 0, 0], 0.21: [1.3, 1.3, 1], 0.32: [1, 1, 1]}, "linear")}
BLOW = {"scale": keys({0: [1, 1, 1], 0.05: [0.2, 0.2, 0.2], 0.14: [2, 2, 2], 0.45: [1, 1, 1]})}

# --- What it shoots, one bone for each row of pixels: they slip ------------------------------------------------------------

LETTER = {"4": ("#.#", "#.#", "###", "..#", "..#"), "0": ("###", "#.#", "#.#", "#.#", "###")}
FACE, SIDE = glow((255, 236, 255)), glow((248, 60, 248))


def number(text):
    bones, left = {}, -(len(text) * 4 - 1) / 2
    for row in range(5):
        boxes = []
        for n, digit in enumerate(text):
            for column, mark in enumerate(LETTER[digit][row]):
                if mark == "#":
                    at = [left + n * 4 + column, 1.5 - row]
                    boxes += [("face", [*at, -1], [1, 1, 1], FACE, 0), ("side", [*at, 0], [1, 1, 1], SIDE, 0.12)]
        bones[f"row_{row}"] = ("root", [0, 2 - row, 0], None, boxes)
    return bones


# --- Pictures ------------------------------------------------------------------------------------------------------------

A, B, W = (248, 60, 248, 255), (18, 8, 22, 255), (255, 240, 255, 255)


def squares(side, one, wanted, colour=None):
    """A picture of squares of `one` pixels, pink and black in turn where `wanted(x, y)` says so."""
    img = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for x in range(side):
        for y in range(side):
            c = wanted(x // one, y // one)
            if c:
                img.putpixel((x, y), c if isinstance(c, tuple) else (A if (x // one + y // one) % 2 else B))
    return img


def portal(i, count=8):
    """A window torn open in the air: nothing inside, a rim of squares, and rows of it that slip."""
    rng, n = random.Random(40 + i), 16
    open_ = [0.35, 0.8, 1, 1, 1, 0.9, 0.55, 0.2][i]
    slip = [rng.choice([0, 0, 0, -1, 1, 2, -2]) if i not in (2, 3) else rng.choice([0, 0, 0, 1]) for _ in range(n)]

    def at(x, y):
        dx, dy = abs(x + slip[y] - 7.5), abs(y - 7.5)
        w, h = 5.5 * open_, 7.5 * min(1, open_ * 1.2)
        if dx > w or dy > h:
            return W if rng.random() < 0.012 else None
        if dx > w - 1 or dy > h - 1:
            return True
        return W if y == (i * 5 + 3) % n else (52, 10, 60, 235) if (y + i) % 3 == 0 else (12, 4, 16, 245)
    return squares(64, 4, at)


def burst(i, count=5):
    """Squares thrown out of a middle."""
    rng, t = random.Random(4), (i + 0.5) / count
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for n in range(26):
        way, far, big = rng.uniform(-3.14, 3.14), rng.uniform(0.3, 1) * 15 * (t ** 0.6), max(1, round(rng.uniform(2, 5) * (1 - t * 0.75)))
        import math
        x, y = 16 + math.cos(way) * far, 16 + math.sin(way) * far
        c = W if n % 5 == 0 else A if n % 2 else B
        img.paste(c, (round(x - big / 2), round(y - big / 2), round(x - big / 2) + big, round(y - big / 2) + big))
    if i < 2:
        img.paste(W, (12 + i, 12 + i, 20 - i, 20 - i))
    return img


def sign(i, count=6):
    """The page itself: a torn picture, and the number under it."""
    rng = random.Random(9 + i)
    img = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
    img.paste(B, (3, 8, 45, 40))
    img.paste((244, 238, 246, 255), (4, 9, 44, 39))
    img.paste(A, (4, 9, 44, 13))
    for n in range(3):
        img.paste(W, (38 - n * 4, 10, 40 - n * 4, 12))
    for n, digit in enumerate("404"):
        for y, row in enumerate(LETTER[digit]):
            for x, mark in enumerate(row):
                if mark == "#":
                    at = (7 + n * 12 + x * 3, 18 + y * 3)
                    img.paste(A, (at[0] + 1, at[1] + 1, at[0] + 4, at[1] + 4))
                    img.paste(B, (at[0], at[1], at[0] + 3, at[1] + 3))
    # Rows of it slip, much as it comes and as it goes.
    out = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
    much = [7, 2, 0, 0, 1, 8][i]
    for band in range(12):
        out.paste(img.crop((0, band * 4, 48, band * 4 + 4)), (rng.randint(-much, much), band * 4))
    return out


if __name__ == "__main__":
    save("not_found", LOST, sockets(4.5, -16.5, 7), animations(AWAY, lambda a: fire(a, 0.5, 14, 1.5, front=SNAP, missing=BLOW), 1.5, [0, -12, 3], living=LIVING, seconds=3), detail=2)
    save_shot("not_found", "number", number("404"), size=64)
    save_shot("not_found", "four", number("4"))
    save_shot("not_found", "zero", number("0"))
    # Not a unit of light in it that isn't meant: it stands there at full brightness.
    save_shot("not_found", "missing", {"block": ("root", [0, 0, 0], None, [("block", [-4, -4, -4], [8, 8, 8], drawn(PINK, P, **{f: missing(8, 8, 4) for f in ("up", "down", "north", "south", "east", "west")}), 0)])}, size=32)
    save_sprite("not_found", "portal", [portal(i) for i in range(8)])
    save_sprite("not_found", "burst", [burst(i) for i in range(5)])
    save_sprite("not_found", "sign", [sign(i) for i in range(6)])
    save_sprite("not_found", "square", [squares(8, 4, lambda x, y: True)])
