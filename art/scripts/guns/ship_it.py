"""Writes Ship It (docs/m1b/gun_rework.md): the crate one holds, the rocket out of it, the hotfixes, the container that comes down with every big release, and their pictures.

Run from anywhere: python3 art/scripts/guns/ship_it.py   (needs Pillow)
"""
import math
import random

from PIL import Image

from gun_kit import LEFT, animations, drawn, fire, glow, keys, metal, paper, plastic, rubber, save, save_shot, save_sprite, sockets, wood

PINE, PALE, IRON, DARK, BRASS = wood((190, 138, 82)), wood((216, 172, 112)), metal((92, 94, 104)), metal((50, 50, 58)), metal((212, 160, 74))
RED, WHITE, ORANGE, GRIP, CARD, TAPE = plastic((206, 40, 32)), plastic((236, 230, 220)), plastic((246, 122, 36)), rubber((54, 48, 50)), paper((196, 150, 98)), paper((232, 212, 164))
STRAP, HOT, ALARM, YELLOW = plastic((240, 132, 40)), glow((255, 150, 40)), glow((255, 52, 36)), (250, 200, 48)
INK, STAMP, GAP = (62, 38, 22), (196, 30, 26), (92, 58, 32)
P = {"r": STAMP, "k": INK, "g": GAP, "W": (240, 236, 226), "y": YELLOW, "d": (34, 32, 36), "O": HOT, "A": ALARM, "B": BRASS, "t": TAPE}

FONT = {"S": ("###", "#..", "###", "..#", "###"), "H": ("#.#", "#.#", "###", "#.#", "#.#"), "I": ("###", ".#.", ".#.", ".#.", "###"), "P": ("###", "#.#", "###", "#..", "#.."),
        "E": ("###", "#..", "##.", "#..", "###"), "D": ("##.", "#.#", "#.#", "#.#", "##."), "T": ("###", ".#.", ".#.", ".#.", ".#."), " ": ("...",) * 5, "V": ("#.#", "#.#", "#.#", "#.#", ".#."),
        "1": (".#.", "##.", ".#.", ".#.", "###"), "0": ("###", "#.#", "#.#", "#.#", "###"), ".": ("...", "...", "...", "...", ".#."), "N": ("#.#", "###", "###", "#.#", "#.#"), "O": ("###", "#.#", "#.#", "#.#", "###"), "W": ("#.#", "#.#", "###", "###", "#.#")}


def words(text, ink, ground=" "):
    return [ground.join("".join(ink if m == "#" else ground for m in FONT[c][y]) for c in text) for y in range(5)]


def stamped(text, ink, ground=" "):
    """The words in a frame, as a stamp prints them."""
    rows = [ground + r + ground for r in words(text, ink, ground)]
    wide = len(rows[0])
    return [ink * (wide + 2), ink + ground * wide + ink, *(ink + r + ink for r in rows), ink + ground * wide + ink, ink * (wide + 2)]


def planks(w, h):
    """Dark gaps between boards that run along, with a nail at the ends. The one in the middle is wide enough for a word."""
    return tuple("g" * w if y in (2, h - 4) else "k" + "." * (w - 2) + "k" if y == h // 2 else "." * w for y in range(h))


def hazard(w, h):
    return tuple("".join("y" if (x + y) // 3 % 2 else "d" for x in range(w)) for y in range(h))


def crate(name, x, y, z, w, h, d, frame=2):
    """A box of boards in a frame of battens with iron corners."""
    boards = drawn(PINE, P, fine=True, east=planks(2 * d, 2 * h), west=planks(2 * d, 2 * h), up=tuple("." * (2 * w) if i % 5 else "." * (2 * w) for i in range(2 * d)))
    ends = [z, z + d - frame]
    return [(name, [x, y, z], [w, h, d], boards, 0),
            *[(f"{name}_batten_{i}", [x, y, at], [w, h, frame], PALE, 0.22) for i, at in enumerate(ends)],
            *[(f"{name}_iron_{i}{j}{k}", [x + (w - 1) * i, y + (h - 1) * j, z + (d - 1) * k], [1, 1, 1], IRON, 0.36) for i in (0, 1) for j in (0, 1) for k in (0, 1)]]


SOCKET = drawn(DARK, P, fine=True, up=("....", ".rr.", ".rr.", "...."))
# A wooden crate on a grip. The next release looks out in front, the button is on top.
SHIP = {
    "gun": ("root", [0, 0, 1.5], None, [
        *crate("crate", -2.5, 1, -16, 5, 5, 16, 1),
        ("stamp", [-2.5, 1, -16], [5, 5, 16], drawn(None, P, fine=True, east=words("SHIPPED", "r"), west=words("SHIPPED", "r")), 0.16),
        # Straps run under the word.
        ("strap", [-2.5, 1, -12], [5, 5, 1], STRAP, 0.1), ("strap_2", [-2.5, 1, -5], [5, 5, 1], STRAP, 0.1), ("buckle", [-1, 6, -12], [2, 1, 1], BRASS, -0.15),
        ("mouth", [-1.5, 2, -17], [3, 3, 1], drawn(DARK, P, north=("ddd",) * 3), 0.4),
        # The back is where the fire goes out.
        ("nozzle", [-1.5, 2, 0], [3, 3, 1], IRON, 0.1), ("embers", [-1, 2.5, 0.3], [2, 2, 1], HOT, -0.05),
        # The button's housing.
        ("housing", [-1.5, 6, -4], [3, 1, 3], drawn(IRON, P, fine=True, up=hazard(6, 6), east=hazard(6, 2), west=hazard(6, 2), south=hazard(6, 2)), 0.1),
        # Lamps, dark until they are lit.
        ("lamps", [-1, 6, -11], [2, 1, 6], DARK, -0.25),
        ("beam", [-1, 0, -15], [2, 1, 13], IRON, 0),
        ("foregrip", [-1, -2, -13], [2, 2, 2], GRIP, 0.05), ("foregrip_cap", [-1, -2.6, -13], [2, 1, 2], BRASS, 0.08),
        ("guard", [-0.5, -2, -4], [1, 1, 3], IRON, -0.24), ("guard_front", [-0.5, -1.8, -4.3], [1, 2, 1], IRON, -0.24), ("trigger", [-0.5, -1.2, -2.4], [1, 2, 1], RED, -0.25, [12, 0, 0]),
    ]),
    "button": ("gun", [0, 7, -2.5], None, [("button_rim", [-1, 6.8, -3.5], [2, 1, 2], RED, 0.2), ("button_top", [-1, 7.2, -3.5], [2, 1, 2], RED, 0)]),
    # Doors, open as wide as they go when it fires.
    "door_right": ("gun", [2.7, 3.5, -16.6], [0, 26, 0], [("door_right", [2.2, 1, -19.6], [1, 5, 3], drawn(PALE, P, fine=True, west=planks(6, 10), east=planks(6, 10)), -0.2), ("hinge_right", [2.2, 1.6, -17], [1, 1, 1], IRON, 0.05), ("hinge_right_2", [2.2, 4.4, -17], [1, 1, 1], IRON, 0.05)]),
    "door_left": ("gun", [-2.7, 3.5, -16.6], [0, -26, 0], [("door_left", [-3.2, 1, -19.6], [1, 5, 3], drawn(PALE, P, fine=True, west=planks(6, 10), east=planks(6, 10)), -0.2), ("hinge_left", [-3.2, 1.6, -17], [1, 1, 1], IRON, 0.05), ("hinge_left_2", [-3.2, 4.4, -17], [1, 1, 1], IRON, 0.05)]),
    "tag": ("gun", [-2.9, 2.2, -8], None, [("tag_string", [-3.4, 0.4, -8.5], [1, 2, 1], TAPE, -0.4), ("tag", [-3.4, -2, -9], [1, 3, 2], drawn(TAPE, P, fine=True, west=("....", ".rr.", "....", ".kk.", ".kk.", "....")), -0.34)]),
    "beacon": ("gun", [0, 6.6, -14], None, [("beacon", [-1, 6.2, -15], [2, 1, 2], drawn(DARK, P, fine=True, north=("OOOO",) * 2, up=("OOOO", "OOOO", "....", "....")), -0.1)]),
    "charge_1": ("gun", [0, 6.5, -10], None, [("lamp_1", [-0.5, 6.2, -10.5], [1, 1, 1], HOT, 0.02)]),
    "charge_2": ("gun", [0, 6.5, -8], None, [("lamp_2", [-0.5, 6.2, -8.5], [1, 1, 1], HOT, 0.02)]),
    # With the last lamp the button lights up too.
    "charge_3": ("gun", [0, 6.5, -6], None, [("lamp_3", [-0.5, 6.2, -6.5], [1, 1, 1], HOT, 0.02), ("button_light", [-1, 7.2, -3.5], [2, 1, 2], ALARM, 0.08)]),
    "charge_4": ("gun", [0, 6.5, -5], None, [("lamp_4", [-0.5, 6, -5.4], [1, 1, 1], HOT, -0.3)]),
    "grip": ("gun", [0, 1, 0], [15, 0, 0], [("handle", [-1, -3, -1.5], [2, 5, 3], GRIP, 0.02), ("handle_cap", [-1, -3.6, -1.5], [2, 1, 3], BRASS, 0.12), ("handle_strap", [-0.5, -2.6, 1], [1, 3, 1], IRON, -0.15)]),
    # What one puts in, from the front.
    "magazine": ("gun", [0, 3.5, -17], None, [
        ("cone_back", [-1.5, 2, -19], [3, 3, 2], ORANGE, 0.15), ("cone_band", [-1.5, 2, -19.4], [3, 3, 1], WHITE, 0.05), ("cone", [-1, 2.5, -21], [2, 2, 2], ORANGE, 0.1), ("tip", [-0.5, 3, -22], [1, 1, 1], WHITE, 0.1),
    ]),
}

LAUNCH = {"position": keys({0: [0, 0, 0], 0.04: [0, 0, -40], 0.4: [0, 0, 6], 0.8: [0, 0, 0]}), "scale": keys({0: [1, 1, 1], 0.05: [0, 0, 0], 0.4: [0, 0, 0], 0.42: [1, 1, 1]})}
PRESS = {"position": keys({0: [0, -0.6, 0], 0.16: [0, -0.6, 0], 0.34: [0, 0.25, 0], 0.45: [0, 0, 0]}, "linear")}


def flung(way):
    return {"rotation": keys({0: [0, 0, 0], 0.05: [0, 105 * way, 0], 0.22: [0, 80 * way, 0], 0.55: [0, -12 * way, 0], 0.7: [0, 0, 0]})}


LIVING = {
    "beacon": {"rotation": keys({0: [0, 0, 0], 2: [0, 720, 0]}, "linear")},
    "tag": {"rotation": keys({0: [12, 0, 0], 1: [-12, 0, 6], 2: [12, 0, 0]})},
    "button": {"scale": keys({0: [1, 1, 1], 0.2: [1.06, 1.15, 1.06], 0.4: [1, 1, 1], 1: [1, 1, 1], 1.2: [1.06, 1.15, 1.06], 1.4: [1, 1, 1], 2: [1, 1, 1]})},
    "door_right": {"rotation": keys({0: [0, 0, 0], 1: [0, 5, 0], 2: [0, 0, 0]})}, "door_left": {"rotation": keys({0: [0, 0, 0], 1: [0, -5, 0], 2: [0, 0, 0]})},
}

# --- What it shoots ----------------------------------------------------------------------------------------------------------

FLAME = {"flame": ("root", [0, 0, 7], None, [("flame_wide", [-2, -2, 7], [4, 4, 4], HOT, 0), ("flame_long", [-1, -1, 11], [2, 2, 5], glow((255, 214, 110)), 0)])}
ROCKET = {
    "body": ("root", [0, 0, 0], None, [
        *crate("crate", -3, -3, -5, 6, 6, 10, 1),
        ("stamp", [-3, -3, -5], [6, 6, 10], drawn(None, P, fine=True, east=words("SHIP", "r"), west=words("SHIP", "r")), 0.16),
        ("strap", [-3, -3, -1], [6, 6, 1], STRAP, 0.1),
        ("cone_back", [-2, -2, -7], [4, 4, 2], ORANGE, 0.3), ("cone_band", [-2, -2, -8], [4, 4, 1], WHITE, 0), ("cone", [-1, -1, -10], [2, 2, 2], ORANGE, 0.3), ("tip", [-0.5, -0.5, -11], [1, 1, 1], WHITE, 0.15),
        ("nozzle", [-2, -2, 5], [4, 4, 2], IRON, 0.1),
        *[("fin_%d" % i, [-0.5, 3, 1], [1, 3, 4], ORANGE, -0.15, [0, 0, 45 + 90 * i], [0, 0, 3]) for i in range(4)],
    ]), **FLAME}
HOTFIX = {
    "body": ("root", [0, 0, 0], None, [
        ("box", [-2, -2, -2], [4, 4, 4], drawn(CARD, P, fine=True, up=("...tt...",) * 8, south=("...tt...",) * 3 + ("........",) * 5, east=words("V", "r"), west=words("V", "r")), 0),
        ("cone", [-1, -1, -4], [2, 2, 2], RED, 0.2), ("tip", [-0.5, -0.5, -5], [1, 1, 1], WHITE, 0.1), ("nozzle", [-1, -1, 2], [2, 2, 1], IRON, 0.2),
        *[("fin_%d" % i, [-0.5, 2, 0], [1, 2, 2], RED, -0.2, [0, 0, 45 + 90 * i], [0, 0, 1]) for i in range(4)],
    ]),
    "flame": ("root", [0, 0, 3], None, [("flame", [-1, -1, 3], [2, 2, 4], HOT, 0)])}

RUST, STEEL = metal((206, 84, 34)), metal((120, 122, 130))


def ribs(w, h):
    return tuple("".join("g" if x % 4 == 3 else "." for x in range(w)) for _ in range(h))


def lettered(w, h, lines):
    rows = [list(r) for r in ribs(w, h)]
    top = (h - 7 * len(lines)) // 2 + 1
    for n, line in enumerate(lines):
        for y, row in enumerate(words(line, "W", ".")):
            left = (w - len(row)) // 2
            for x, c in enumerate(row):
                if c == "W":
                    rows[top + 7 * n + y][left + x] = "W"
    return tuple("".join(r) for r in rows)


G = {"g": (150, 54, 20), "W": (244, 238, 226), "k": (40, 30, 30), "y": YELLOW, "d": (34, 32, 36)}
SIDE = lettered(40, 20, ["NOW", "SHIPPED"])
# Drawn four times as big: two and a half blocks high and five long.
CONTAINER = {
    "body": ("root", [0, 0, 0], None, [
        ("box", [-5, 0, -10], [10, 10, 20], drawn(RUST, G, fine=True, east=SIDE, west=SIDE, up=tuple("g" * 20 if i % 4 == 3 else "." * 20 for i in range(40)), down=hazard(20, 40), south=ribs(20, 20), north=("d" * 20,) * 20), 0),
        *[(f"post_{i}{k}", [-5 + 9 * i, 0, -10 + 19 * k], [1, 10, 1], STEEL, 0.2) for i in (0, 1) for k in (0, 1)],
        *[(f"rail_{j}{k}", [-5, 9 * j, -10 + 19 * k], [10, 1, 1], STEEL, 0.15) for j in (0, 1) for k in (0, 1)],
        *[(f"long_{i}{j}", [-5 + 9 * i, 9 * j, -10], [1, 1, 20], STEEL, 0.1) for i in (0, 1) for j in (0, 1)],
    ]),
    "door_left": ("root", [-5, 5, -10], None, [("leaf_left", [-5, 0, -11], [5, 10, 1], drawn(RUST, G, fine=True, north=ribs(10, 20), south=ribs(10, 20)), -0.05), ("bar_left", [-2, 1, -11.5], [1, 8, 1], STEEL, -0.2)]),
    "door_right": ("root", [5, 5, -10], None, [("leaf_right", [0, 0, -11], [5, 10, 1], drawn(RUST, G, fine=True, north=ribs(10, 20), south=ribs(10, 20)), -0.05), ("bar_right", [1, 1, -11.5], [1, 8, 1], STEEL, -0.2)]),
}
PLANK = {"plank": ("root", [0, 0, 0], None, [("plank", [-1, -4, -0.5], [2, 8, 1], PINE, -0.1), ("nail", [-0.5, 2, -0.8], [1, 1, 1], IRON, -0.3)])}

# --- Pictures ------------------------------------------------------------------------------------------------------------

HEAT = [(255, 252, 226, 255), (255, 222, 104, 255), (255, 150, 36, 255), (222, 74, 26, 255), (112, 62, 48, 255), (74, 62, 62, 220)]


def boom(i, count, side, spikes, seed):
    """Fire that tears open from its middle and goes to smoke. In flat steps of colour, as Minecraft draws."""
    rng = random.Random(seed)
    lumps = [(n * 0.698 + rng.uniform(-0.2, 0.2), rng.uniform(0.25, 0.75), rng.uniform(0.28, 0.46)) for n in range(9)]
    torn = [[rng.uniform(-1, 1) for _ in range(side // 2 + 1)] for _ in range(side // 2 + 1)]
    t, img = i / (count - 1), Image.new("RGBA", (side, side), (0, 0, 0, 0))
    grown = 0.45 + 0.55 * min(1, t * 2.4)
    for px in range(side):
        for py in range(side):
            x, y = (px + 0.5) / side * 2 - 1, (py + 0.5) / side * 2 - 1
            r, a = math.hypot(x, y), math.atan2(y, x)
            v = max(1 - math.hypot(x - math.cos(w) * f * grown, y - math.sin(w) * f * grown) / (b * grown * 1.25) for w, f, b in lumps)
            v = max(v, 1 - r / (0.6 * grown))
            if spikes and t < 0.45:
                v = max(v, 0.9 - r / (0.98 * abs(math.cos(a * spikes / 2)) ** 4 + 0.02))
            v -= max(0, t - 0.45) * (0.75 + 0.8 * torn[px // 2][py // 2])
            hole = (t - 0.4) * 1.15
            if v <= 0 or r < hole * (0.8 + 0.2 * math.sin(a * 5 + seed)):
                continue
            img.putpixel((px, py), HEAT[min(5, max(0, int((1 - min(1, v * 1.6)) * 3 + t * 4.2)))])
    return img


def stamp():
    rows = stamped("SHIPPED", "r")
    img = Image.new("RGBA", (31, 31), (0, 0, 0, 0))
    rng = random.Random(2)
    ground = 11
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c == "r" and rng.random() > 0.04:
                img.putpixel((x, ground + y), (214, 26, 22, 255))
            elif c != "r":
                img.putpixel((x, ground + y), (250, 238, 214, 215))
    return img.resize((93, 93), Image.NEAREST).rotate(12, Image.NEAREST)


def marker():
    """Where it comes down: a target in tape."""
    img = Image.new("RGBA", (48, 48), (0, 0, 0, 0))
    for x in range(48):
        for y in range(48):
            r, a = math.hypot(x - 23.5, y - 23.5), math.atan2(y - 23.5, x - 23.5)
            if 20 <= r < 23.5:
                img.putpixel((x, y), (255, 190, 40, 255) if int((a + math.pi) / (math.pi / 10)) % 2 else (28, 26, 30, 255))
            elif 11 <= r < 12.5 or (min(abs(x - 23.5), abs(y - 23.5)) < 1 and 7 < r < 18):
                img.putpixel((x, y), (240, 60, 36, 235))
    return img


def peanut():
    img = Image.new("RGBA", (6, 6), (0, 0, 0, 0))
    for x, y in ((1, 1), (2, 1), (1, 2), (2, 2), (2, 3), (3, 3), (3, 4), (4, 4), (4, 3)):
        img.putpixel((x, y), (250, 244, 226, 255) if y < 3 else (222, 208, 180, 255))
    return img


if __name__ == "__main__":
    save("ship_it", SHIP, sockets(3.5, -22, 9), animations(LEFT, lambda a: fire(a, 0.8, 18, 6, magazine=LAUNCH, button=PRESS, door_right=flung(1), door_left=flung(-1)), 2.5, [0, 0, -14], living=LIVING), detail=2, size=256)
    save_shot("ship_it", "rocket", ROCKET, detail=2, size=128)
    save_shot("ship_it", "hotfix", HOTFIX, detail=2, size=64)
    save_shot("ship_it", "container", CONTAINER, detail=2, size=128)
    save_shot("ship_it", "plank", PLANK, detail=2)
    save_sprite("ship_it", "boom", [boom(i, 9, 48, 0, 5) for i in range(9)])
    save_sprite("ship_it", "flash", [boom(i, 6, 32, 6, 8) for i in range(5)])
    save_sprite("ship_it", "stamp", [stamp()])
    save_sprite("ship_it", "marker", [marker()])
    save_sprite("ship_it", "peanut", [peanut()])
