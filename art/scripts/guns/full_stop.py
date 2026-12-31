"""Writes Full Stop, the typewriter rifle: its model, the period it drops, and the keys and the ink of its hits.

The sheet in its carriage says how far one is: E, N, D (the bones charge_1 to charge_3), and with the last of them the ink swells in the muzzle (`ready`).
The carriage steps along with it, which `FullStopClient` does.
Run from anywhere: python3 art/scripts/guns/full_stop.py   (needs Pillow)
"""
import math
import random

from PIL import Image

from gun_kit import LEFT, animations, drawn, fire, glow, keys, letters, metal, paper, plastic, reload, rubber, save, save_shot, save_sprite, sockets, wood

ENAMEL, STEEL, CHROME, BRASS = plastic((44, 50, 62)), metal((104, 110, 122)), metal((176, 182, 190)), metal((206, 158, 72))
PAPER, WALNUT, BLACK, RIBBON, HOT = paper((240, 233, 214)), wood((104, 54, 30)), rubber((34, 34, 40)), plastic((168, 40, 38)), glow((255, 58, 40))
INK, GOLD, CAP, GRID = (26, 26, 34), (222, 178, 92), (240, 234, 216), (176, 168, 150)
GLYPHS = {"E": ("###", "#..", "##.", "#..", "###"), "N": ("#..#", "##.#", "#.##", "#..#", "#..#"), "D": ("##.", "#.#", "#.#", "#.#", "##.")}


def typed(i):
    """The i-th letter of END as a sheet of its own over the real one, clear but for the ink."""
    rows = [" " * 12] + [(" " * (0, 4, 9)[i] + row.replace(".", " ")).ljust(12) for row in GLYPHS["END"[i]]] + [" " * 12] * 2
    return drawn(None, {"#": INK, " ": None}, fine=True, south=rows)


def sheet(name, i, colour):
    """All of them are the same box, each a hair nearer to the eye."""
    return (name, [-3, 6, -8], [6, 4, 1], colour, -0.4 + 0.03 * i, [-14, 0, 0], [0, 6, -7])


STRIPE = ("." + "g" * 14 + ".", ".g" + "." * 12 + "g.", ".g" + "." * 12 + "g.", ".g" + "." * 12 + "g.", ".g" + "." * 12 + "g.", "." + "g" * 14 + ".")
TYPEWRITER = {
    "gun": ("root", [0, 0, 1.5], None, [
        # The frame of the typewriter, cast iron with a gold line, round at the edges.
        ("body", [-3, 1, -8], [6, 3, 8], drawn(ENAMEL, {"g": GOLD}, fine=True, east=STRIPE, west=STRIPE), 0),
        ("body_low", [-2, 0, -7], [4, 1, 7], ENAMEL, 0.15),
        ("shoulder", [-2, 4, -8], [4, 1, 4], ENAMEL, 0.2),
        ("cheek_left", [-3, 4, -5], [1, 1, 3], ENAMEL, -0.1), ("cheek_right", [2, 4, -5], [1, 1, 3], ENAMEL, -0.1),
        ("plate", [-2, 1, 0], [4, 3, 1], BRASS, -0.15),
        # Where the bars lie in a half circle.
        ("basket", [-2, 5, -5], [4, 1, 1], drawn(CHROME, {"k": INK}, fine=True, south=("k.k.k.k.", ".k.k.k.k")), -0.2),
        ("rail", [-3, 4, -8], [6, 1, 1], CHROME, 0.05),
        # The barrel, its wooden bed, and a block of type at its end.
        ("chamber", [-1, 2, -11], [2, 2, 3], STEEL, 0.35),
        ("barrel", [-1, 2, -23], [2, 2, 12], STEEL, 0),
        ("band_back", [-1, 2, -13], [2, 2, 1], BRASS, 0.25), ("band_front", [-1, 2, -18], [2, 2, 1], BRASS, 0.25),
        ("bed", [-1, 1, -18], [2, 1, 10], WALNUT, 0.2),
        ("rod", [-1, 1, -22], [1, 1, 4], CHROME, -0.3, [0, 0, 0], [0, 1, -20]),
        ("type_neck", [-1, 2, -24], [2, 2, 1], CHROME, 0.2),
        ("type", [-2, 1, -26], [4, 4, 2], drawn(CHROME, {"k": INK, "o": (62, 64, 74)}, fine=True, north=("oooooooo", "o......o", "o..kk..o", "o.kkkk.o", "o.kkkk.o", "o..kk..o", "o......o", "oooooooo")), 0),
        ("sight", [-1, 5, -25], [2, 1, 1], BRASS, -0.35),
        # The stock.
        ("neck", [-1, 1, 0], [2, 3, 3], WALNUT, 0.1, [-12, 0, 0], [0, 3, 0]),
        ("stock", [-1, 0, 2], [2, 3, 7], WALNUT, 0.2, [-12, 0, 0], [0, 3, 0]),
        ("stock_low", [-1, -1, 5], [2, 1, 4], WALNUT, 0.2, [-12, 0, 0], [0, 3, 0]),
        ("butt", [-1, -1, 9], [2, 4, 1], BRASS, 0.3, [-12, 0, 0], [0, 3, 0]),
        ("guard", [-1, -2, -4], [2, 1, 5], BRASS, -0.35), ("guard_front", [-1, -2, -4], [2, 3, 1], BRASS, -0.34),
        ("trigger", [-1, -1, -2], [2, 1, 1], CHROME, -0.3, [20, 0, 0]),
    ]),
    # Three rows of keys, stepped, towards the one who types.
    "keys": ("gun", [0, 4, -3], [16, 0, 0], [
        ("tray", [-2, 4, -4], [4, 1, 4], ENAMEL, 0.05),
        *[(f"key_{r}_{k}", [-2 + k, 5, -4 + r], [1, 1, 1], drawn(CHROME, {"c": CAP, "r": (196, 54, 46)}, fine=True, up=(("rr", "rr") if (r, k) == (2, 3) else ("cc", "cc"))), -0.17) for r in range(3) for k in range(4)],
        ("space", [-1, 4, 0], [2, 1, 1], drawn(CHROME, {"c": CAP}, fine=True, up=("cccc", "cccc")), -0.1),
    ]),
    "typebar": ("gun", [0, 5, -4.5], [68, 0, 0], [("bar", [-1, 5, -5], [2, 3, 1], STEEL, -0.36), ("slug", [-1, 7, -5], [2, 1, 1], BRASS, -0.15)]),
    "carriage_return": ("gun", [0, 5, -7], None, []),
    "carriage": ("carriage_return", [0, 5, -7], None, [
        ("roller", [-3, 5, -8], [6, 1, 1], BLACK, 0.35),
        ("knob_left", [-4, 5, -8], [1, 1, 1], BRASS, 0.3), ("knob_right", [3, 5, -8], [1, 1, 1], BRASS, 0.3),
        ("bail", [-3, 6, -7], [6, 1, 1], CHROME, -0.38),
        ("lever", [-4, 5, -7], [1, 1, 4], CHROME, -0.3, [-14, 24, 0], [-3.5, 5.5, -7]),
        sheet("sheet", 0, drawn(PAPER, {"l": GRID}, fine=True, south=("............", "............", "............", "............", "............", "............", "llllllllllll", "............"))),
    ]),
    "charge_1": ("carriage", [0, 6, -7], None, [sheet("e", 1, typed(0))]),
    "charge_2": ("carriage", [0, 6, -7], None, [sheet("n", 2, typed(1))]),
    "charge_3": ("carriage", [0, 6, -7], None, [sheet("d", 3, typed(2))]),
    # Never lit: the fourth is the shot itself. It only makes the other three come one by one.
    "charge_4": ("carriage", [0, 6, -7], None, []),
    "ready": ("gun", [0, 3, -26], None, [("bead", [-1, 2, -27], [2, 2, 2], BLACK, 0.1), ("bead_rim", [-2, 1, -26], [4, 4, 1], HOT, 0.12), ("ready_key", [-3, 4, -5], [6, 1, 1], HOT, -0.25)]),
    "grip": ("gun", [0, 2, 0], [18, 0, 0], [("handle", [-1, -3, 0], [2, 4, 3], WALNUT, 0.05), ("heel", [-1, -4, 0], [2, 1, 3], BRASS, 0.12)]),
    # The ribbon: two reels in a tin.
    "magazine": ("gun", [0, 0, -5], None, [
        ("tin", [-2, -2, -7], [4, 2, 4], ENAMEL, -0.05), ("tin_wide", [-3, -2, -6], [6, 2, 2], drawn(ENAMEL, {"g": GOLD}, fine=True, west=(".gg.",), east=(".gg.",)), -0.15),
        ("reel", [-1, -3, -6], [2, 1, 2], RIBBON, 0.3), ("nut", [-1, -4, -6], [2, 1, 2], BRASS, -0.35)]),
}


def move():
    strike = {"rotation": keys({0: [0, 0, 0], 0.05: [-92, 0, 0], 0.11: [-92, 0, 0], 0.26: [0, 0, 0]})}
    press = {"position": keys({0: [0, 0, 0], 0.05: [0, -0.5, 0], 0.22: [0, 0, 0]})}
    jolt = {"position": keys({0: [0, 0, 0], 0.06: [-0.7, 0.35, 0], 0.18: [0.2, 0, 0], 0.3: [0, 0, 0]})}
    all_of_it = animations(LEFT, lambda a: fire(a, 0.5, 6, 3, typebar=strike, keys=press, carriage_return=jolt), 2.5, [0, -12, 3])
    # The new ribbon is in, and somebody pushes the carriage back: ding.
    all_of_it["animations"]["reload"]["bones"]["carriage_return"] = {"position": keys({0: [0, 0, 0], 0.3: [-2.2, 0, 0], 2.0: [-2.2, 0, 0], 2.2: [0.5, 0, 0], 2.32: [0, 0, 0]})}
    return all_of_it


# --- The period: a ball of ink, and what it leaves ------------------------------------------------------------------------

def ball(colour, radius=8):
    """A round thing of plates, each as wide as the ball is there."""
    plates = []
    for i, (y, h) in enumerate(((-8, 1), (-7, 1), (-6, 1), (-5, 2), (-3, 6), (3, 2), (5, 1), (6, 1), (7, 1))):
        far = max(abs(y), abs(y + h)) - 0.5 if y + h <= 0 or y >= 0 else 0
        wide = max(2, 2 * round(math.sqrt(max(0, radius * radius - (far - 0.2) ** 2))))
        narrow = max(2, 2 * round(wide * 0.36))
        plates += [(f"a{i}", [-wide // 2, y, -narrow // 2], [wide, h, narrow], colour, 0.01 * i), (f"b{i}", [-narrow // 2, y, -wide // 2], [narrow, h, wide], colour, 0.01 * i + 0.003)]
        most = 2 * round(wide * 0.36 + 0.4)
        if most > narrow:
            plates.append((f"c{i}", [-most // 2, y, -most // 2], [most, h, most], colour, 0.01 * i + 0.006))
    return plates


SIDE = 32


def picture(count, colour, side=SIDE):
    """colour(x, y, r, angle, t) gives (r, g, b, a) or None; x and y from -1 to 1."""
    frames = []
    for i in range(count):
        img = Image.new("RGBA", (side, side), (0, 0, 0, 0))
        for px in range(side):
            for py in range(side):
                x, y = (px + 0.5) / side * 2 - 1, (py + 0.5) / side * 2 - 1
                c = colour(x, y, math.hypot(x, y), math.atan2(y, x), i / max(1, count - 1))
                if c:
                    img.putpixel((px, py), c)
        frames.append(img)
    return frames


def key(glyph):
    """A typewriter key, seen from above, with its letter: what a clack stamps on somebody."""
    def at(x, y, r, a, t):
        if r > 0.98:
            return None
        if r > 0.84:
            return (52, 54, 64, 255)
        if r > 0.68:
            return (206, 210, 216, 255) if y < 0.25 else (128, 132, 142, 255)
        rows = GLYPHS[glyph]
        col, row = math.floor((x + 0.12 * len(rows[0])) / 0.24), math.floor((y + 0.45) / 0.18)
        if 0 <= row < 5 and 0 <= col < len(rows[0]) and rows[row][col] == "#":
            return (30, 28, 36, 255)
        return (246, 240, 222, 255) if y < 0.3 else (222, 212, 190, 255)
    return picture(1, at)


def splat():
    rng = random.Random(11)
    arms = [(i * math.tau / 15 + rng.uniform(-0.15, 0.15), rng.uniform(0.62, 0.98), rng.uniform(0.05, 0.11)) for i in range(15)]
    drops = [(rng.uniform(0, math.tau), rng.uniform(0.75, 0.93), rng.uniform(0.03, 0.06)) for _ in range(16)]

    def at(x, y, r, a, t):
        inside = r < 0.5 + 0.04 * math.sin(5 * a) + 0.03 * math.sin(9 * a + 1)
        for way, far, wide in arms:
            off = abs((a - way + math.pi) % math.tau - math.pi) * r
            inside |= r < far and off < wide * (1.25 - r / far * 0.75) or math.hypot(x - math.cos(way) * far, y - math.sin(way) * far) < wide * 0.95
        for way, far, wide in drops:
            inside |= math.hypot(x - math.cos(way) * far, y - math.sin(way) * far) < wide
        if not inside:
            return None
        shine = math.hypot(x + 0.16, y + 0.2)
        return (74, 78, 104, 255) if 0.12 < shine < 0.19 and x + y < -0.2 else (20, 20, 30, 255)
    return picture(1, at, 64)


def drop(x, y, r, a, t):
    return None if r > 0.8 - 0.35 * t else (92, 96, 124, 255) if math.hypot(x + 0.25, y + 0.3) < 0.2 else (22, 22, 32, 255)


if __name__ == "__main__":
    save("full_stop", TYPEWRITER, sockets(3, -27, 6), move(), detail=2)
    save_shot("full_stop", "period", {"ball": ("root", [0, 0, 0], None, ball(plastic((30, 30, 42))))}, detail=1, size=256)
    for one in "END":
        save_sprite("full_stop", "key_" + one.lower(), key(one))
    save_sprite("full_stop", "splat", splat())
    save_sprite("full_stop", "ink", picture(4, drop, 12))
    save_sprite("full_stop", "rim", picture(1, lambda x, y, r, a, t: (255, 255, 255, 255) if r < 0.99 else None, 48))
