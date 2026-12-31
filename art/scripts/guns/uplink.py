"""Writes Uplink (docs/m1b/gun_rework.md): the handset with its dish, the satellite it calls, and the light that comes down.

Run from anywhere: python3 art/scripts/guns/uplink.py   (needs Pillow)
"""
import math
import random

from PIL import Image

from gun_kit import ASSETS, AWAY, animations, drawn, fire, glow, keys, metal, picture, plastic, rubber, save, save_shot, save_sprite, sockets

FOIL, SHELL, STEEL, DARK, GRIP = metal((222, 164, 58)), plastic((232, 232, 226)), metal((132, 138, 150)), metal((48, 52, 66)), rubber((44, 46, 58))
LIGHT, CELL, SCREEN, AMBER = glow((116, 214, 255)), plastic((34, 56, 122)), (10, 28, 44), glow((255, 176, 60))
P = {"L": LIGHT, "s": SCREEN, "k": (30, 32, 44), "c": (72, 108, 190), "f": (255, 214, 116), "d": (150, 98, 30), "r": (196, 60, 46), "g": (150, 156, 168)}


def crinkled(w, h, d, seed):
    """Gold foil, wrapped by hand: folds that catch the light."""
    rng = random.Random(seed)

    def face(a, b):
        rows = [["."] * a for _ in range(b)]
        for _ in range(a * b // 9):
            x, y, way, c = rng.randrange(a), rng.randrange(b), rng.choice([(1, 1), (1, -1), (1, 0)]), rng.choice("fffd")
            for n in range(rng.randint(1, 3)):
                if 0 <= x + n * way[0] < a and 0 <= y + n * way[1] < b:
                    rows[y + n * way[1]][x + n * way[0]] = c
        return tuple("".join(r) for r in rows)
    w, h, d = 2 * w, 2 * h, 2 * d
    return drawn(FOIL, P, fine=True, up=face(w, d), down=face(w, d), north=face(w, h), south=face(w, h), east=face(d, h), west=face(d, h))


def cells(w, h):
    """Solar cells in their grid."""
    return tuple("".join("c" if x % 3 == 0 or y % 3 == 0 else "." for x in range(w)) for y in range(h))


def bar(i):
    """One more bar on the screen for every few rounds."""
    rows = [[" "] * 6 for _ in range(6)]
    for y in range(6 - (i + 1), 6):
        rows[y][i] = "L"
    return drawn(None, P, fine=True, south=tuple("".join(r) for r in rows))


# --- The handset -----------------------------------------------------------------------------------------------------------

AXIS, FACE = 3.5, -11
UPLINK = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("bus", [-1.5, 2, -7], [3, 3, 7], crinkled(3, 3, 7, 3), 0),
        ("shell", [-1.5, 5, -6], [3, 1, 5], drawn(SHELL, P, fine=True, up=("......", ".kkkk.", "......", "......", ".rr...", "......", "......", ".kkkk.", "......", "......")), -0.05),
        ("frame_front", [-1.5, 2, -8], [3, 3, 1], STEEL, 0.15), ("frame_back", [-1.5, 2, 0], [3, 3, 1], STEEL, 0.15), ("frame_mid", [-1.5, 2, -4], [3, 3, 1], DARK, 0.1),
        ("keel", [-1, 1, -7], [2, 1, 8], DARK, 0),
        # What the holder looks at.
        ("screen_case", [-1.5, 3.6, 1], [3, 3, 1], STEEL, 0.14), ("screen", [-1.5, 3.6, 1.4], [3, 3, 1], drawn(DARK, P, fine=True, south=("ssssss",) * 6), -0.1),
        ("knob", [1.6, 3, -1], [1, 1, 1], AMBER, -0.15), ("knob_2", [-2.6, 3, -1], [1, 1, 1], STEEL, -0.15),
        ("aerial_foot", [-1.7, 6, -1], [1, 1, 1], DARK, -0.15), ("aerial", [-1.7, 6.5, -1], [1, 3, 1], STEEL, -0.36, [-24, 0, 0], [-1.2, 6.5, -0.5]), ("aerial_tip", [-1.7, 9, -1], [1, 1, 1], AMBER, -0.24, [-24, 0, 0], [-1.2, 6.5, -0.5]),
        ("arm", [-1, 2.5, -10], [2, 2, 2], STEEL, -0.1), ("joint", [-1.5, 2.5, -9], [3, 2, 1], DARK, 0.05),
        ("cable", [-1, 5.2, -8.6], [1, 1, 3], P["r"], -0.33), ("cable_2", [-0.2, 5.2, -8.6], [1, 1, 3], P["k"], -0.33),
        ("guard", [-0.5, -0.8, -4], [1, 1, 4], STEEL, -0.24), ("guard_front", [-0.5, -0.6, -4.4], [1, 2, 1], STEEL, -0.24), ("trigger", [-0.5, 0, -2.2], [1, 1, 1], AMBER, -0.2),
    ]),
    # Two solar wings, folded back along its sides.
    "wing_right": ("gun", [1.6, 3.5, -7], [0, 14, 0], [("wing_right", [1.6, 2, -7], [1, 3, 5], drawn(CELL, P, fine=True, east=cells(10, 6), west=cells(10, 6)), -0.3), ("wing_right_arm", [1.4, 3, -7.4], [1, 1, 1], STEEL, -0.1)]),
    "wing_left": ("gun", [-1.6, 3.5, -7], [0, -14, 0], [("wing_left", [-2.6, 2, -7], [1, 3, 5], drawn(CELL, P, fine=True, east=cells(10, 6), west=cells(10, 6)), -0.3), ("wing_left_arm", [-2.4, 3, -7.4], [1, 1, 1], STEEL, -0.1)]),
    "dish": ("gun", [0, AXIS, FACE + 1], None, [
        ("hub", [-1, AXIS - 1, FACE], [2, 2, 1], DARK, 0.15), ("bowl", [-1.5, AXIS - 1.5, FACE - 0.4], [3, 3, 1], SHELL, -0.1),
        ("feed", [-0.5, AXIS - 0.5, FACE - 4], [1, 1, 4], STEEL, -0.28), ("feed_head", [-0.5, AXIS - 0.5, FACE - 4.4], [1, 1, 1], LIGHT, 0.05), ("feed_ring", [-0.5, AXIS - 0.5, FACE - 3.4], [1, 1, 1], DARK, 0.1),
    ]),
    **{f"petal_{i}": ("dish", [0, AXIS, FACE], [32, 0, i * 45], [
        (f"petal_{i}", [-1, AXIS + 0.9, FACE - 0.5], [2, 3, 1], drawn(SHELL, P, fine=True, south=("gggg", "....", "....", "....", "....", "...."), north=("LLLL", "....", "....", "gggg", "....", "....")), -0.12 if i % 2 else -0.08),
        (f"rib_{i}", [-0.5, AXIS + 0.6, FACE - 0.1], [1, 2, 1], STEEL, -0.3)]) for i in range(8)},
    **{f"charge_{i + 1}": ("gun", [0, 5.5, 2], None, [(f"bar_{i + 1}", [-1.5, 3.6, 1.4], [3, 3, 1], bar(i), -0.08 + 0.005 * i)]) for i in range(5)},
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -2.6, -0.5], [2, 5, 3], GRIP, 0.02), ("handle_plate", [-1, -1.6, 0], [2, 3, 2], SHELL, 0.12), ("handle_strap", [-0.5, -2.5, 2.1], [1, 4, 1], STEEL, -0.22)]),
    # A battery.
    "magazine": ("grip", [0, 0, 0], None, [("mag_base", [-1, -3.8, -0.5], [2, 1, 3], FOIL, 0.12), ("mag", [-0.5, -3.3, 0], [1, 4, 2], LIGHT, -0.05), ("mag_light", [-0.5, -3.8, 2], [1, 1, 1], LIGHT, -0.2)]),
}
LIVING = {
    # It looks for somebody up there.
    "dish": {"rotation": keys({0: [-10, 0, 0], 1: [-16, 13, 6], 2: [-10, 0, 0], 3: [-4, -13, -6], 4: [-10, 0, 0]})},
    "wing_right": {"rotation": keys({0: [0, 0, 0], 2: [0, 22, 0], 4: [0, 0, 0]})}, "wing_left": {"rotation": keys({0: [0, 0, 0], 2: [0, -22, 0], 4: [0, 0, 0]})},
    **{f"petal_{i}": {"rotation": keys({0: [0, 0, 0], 2: [-9, 0, 0], 4: [0, 0, 0]})} for i in range(8)},
}
# Open wide while it sends.
OPEN = {f"petal_{i}": {"rotation": keys({0: [-9, 0, 0], 0.05: [-22, 0, 0], 0.2: [-9, 0, 0]})} for i in range(8)}

# --- The satellite. Its light goes down, to -Y -------------------------------------------------------------------------------

ANTENNA = [("mast", [-0.5, 5, -0.5], [1, 5, 1], STEEL, -0.2), ("mast_light", [-0.5, 10, -0.5], [1, 1, 1], AMBER, 0.05), ("small_dish", [-2, 5, 1], [4, 1, 4], SHELL, 0, [30, 0, 0], [0, 5, 3]), ("small_feed", [-0.5, 6, 2.5], [1, 2, 1], STEEL, -0.2, [30, 0, 0], [0, 5, 3])]
SATELLITE = {
    "body": ("root", [0, 0, 0], None, [
        ("bus", [-4, -3, -4], [8, 8, 8], crinkled(8, 8, 8, 9), 0),
        *[(f"edge_{i}{j}", [-4 + 7 * i, -3, -4 + 7 * j], [1, 8, 1], STEEL, 0.15) for i in (0, 1) for j in (0, 1)],
        ("belt", [-4, 0, -4], [8, 2, 8], drawn(SHELL, P, fine=True, **{f: ("." * 16, "..kkkk....LL....", "..kkkk....LL....", "." * 16) for f in ("north", "south", "east", "west")}), 0.12),
        ("lid", [-3, 5, -3], [6, 1, 6], DARK, 0), ("skirt", [-3, -5, -3], [6, 2, 6], STEEL, 0), ("collar", [-2, -7, -2], [4, 2, 4], DARK, 0.2), ("lens", [-2, -8, -2], [4, 1, 4], LIGHT, 0), ("lens_core", [-1, -8.4, -1], [2, 1, 2], glow((235, 250, 255)), 0),
        *ANTENNA,
    ]),
    # Three claws round the lens that open.
    **{f"claw_{i}": ("body", [0, -5, 0], [0, i * 120, 0], [(f"claw_{i}", [-0.5, -11, 3], [1, 6, 1], STEEL, 0.1), (f"claw_tip_{i}", [-0.5, -12, 2.6], [1, 1, 1], LIGHT, 0.15), (f"claw_root_{i}", [-1, -6, 2.4], [2, 2, 2], DARK, 0)]) for i in range(3)},
    **{f"{side}_{n}": ("body" if n == 0 else f"{side}_{n - 1}", [way * (4 + 7 * n), 1, 0], None, [
        (f"{side}_{n}", [4 + 7 * n if way > 0 else -11 - 7 * n, 0.5, -4], [7, 1, 8], drawn(CELL, P, fine=True, up=cells(14, 16), down=cells(14, 16)), -0.25),
        (f"{side}_spar_{n}", [4 + 7 * n if way > 0 else -11 - 7 * n, 0.5, -0.5], [7, 1, 1], STEEL, -0.1),
        *([(f"{side}_tip", [24.4 if way > 0 else -25.4, 0.5, -0.5], [1, 1, 1], AMBER, 0.1)] if n == 2 else [])]) for side, way in (("right", 1), ("left", -1)) for n in range(3)},
}

# --- Light -------------------------------------------------------------------------------------------------------------------


def streaks():
    """The side of the column: threads of light that run down it. It repeats from top to bottom."""
    rng, img = random.Random(5), Image.new("RGBA", (32, 64), (0, 0, 0, 0))
    for x in range(32):
        base, phase, times = rng.uniform(0.15, 0.55), rng.uniform(0, 6.28), rng.choice([1, 1, 2, 3])
        for y in range(64):
            v = base + 0.5 * max(0, math.sin(y / 64 * 6.283 * times + phase)) ** 3
            img.putpixel((x, y), (255, 255, 255, round(min(1, v) * 6) * 42))
    return img


def data():
    """What goes up from the hand: dashes and dots."""
    img = Image.new("RGBA", (4, 32), (0, 0, 0, 0))
    for y in range(32):
        if y % 16 in (0, 1, 2, 3, 6, 7, 10, 11, 12, 13):
            for x in range(4):
                img.putpixel((x, y), (255, 255, 255, 255 if x in (1, 2) else 120))
    return img


def ground():
    """Where it stands: rings with ticks, as on a finder."""
    img = Image.new("RGBA", (96, 96), (0, 0, 0, 0))
    for x in range(96):
        for y in range(96):
            r, a = math.hypot(x - 47.5, y - 47.5) / 48, math.degrees(math.atan2(y - 47.5, x - 47.5)) % 360
            on = 0.93 < r < 1 or 0.84 < r < 0.93 and a % 15 < 3.5 or 0.62 < r < 0.67 and a % 90 > 14 or 0.67 < r < 0.80 and a % 90 < 2.5 or 0.30 < r < 0.34 and a % 120 < 88
            if on:
                img.putpixel((x, y), (255, 255, 255, 255))
    return img


def wave(i, count=4):
    """A call going out."""
    side, img = 32, Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    for x in range(side):
        for y in range(side):
            r, a = math.hypot(x - 15.5, y - 15.5) / 16, abs(math.degrees(math.atan2(y - 15.5, x - 15.5)))
            for n in range(2):
                far = (i + 1) / count - n * 0.3
                if far > 0 and abs(r - far) < 0.06 and (25 < a < 155 or i < 2):
                    img.putpixel((x, y), (255, 255, 255, 255 - n * 90))
    return img


if __name__ == "__main__":
    save("uplink", UPLINK, sockets(AXIS, FACE - 5, 9), animations(AWAY, lambda a: fire(a, 0.2, 1.2, 0.35, **OPEN), 2.0, [0, -12, 3], living=LIVING, seconds=4), detail=2, size=256)
    save_shot("uplink", "satellite", SATELLITE, detail=2, size=128)
    for name, img in (("streaks", streaks()), ("data", data()), ("ground", ground())):
        picture(ASSETS / f"textures/gun/uplink/{name}.png", img)
    save_sprite("uplink", "wave", [wave(i) for i in range(4)])
