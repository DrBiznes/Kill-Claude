"""Writes Kernel Panic (docs/m1b/arsenal.md §2e).

Run from anywhere: python3 art/scripts/guns/kernel_panic.py   (needs Pillow)
"""
import random

from PIL import Image

from gun_kit import (GRIP, LEFT, animations, disc, drawn, fire, glow, letters, metal, plastic, rubber, save, save_shot, save_sprite, sockets, wood)

# A grenade launcher built round the computer that crashed: a yellowed case with the blue screen and its sad face on both sides, a fat blued barrel with brass bands,
# a drum of shells and a walnut stock. Every shell fired lights another warning lamp on top, and before the last one the screens turn red.
GUNMETAL, DARK_METAL = metal((74, 82, 102)), metal((40, 44, 58))
BRASS = metal((200, 154, 72))
CASE, CASE_DARK = plastic((208, 196, 164)), plastic((150, 138, 112))
WALNUT, GRIPPED = wood((108, 62, 36)), rubber((46, 40, 46))
BLUE_GLOW, RED_GLOW, AMBER_GLOW = glow((66, 130, 255)), glow((240, 70, 60)), glow((255, 176, 56))
PAINT = {"U": (38, 84, 204), "w": (232, 242, 255), "u": (24, 52, 134), "R": (186, 40, 44), "k": (24, 22, 32), "g": (116, 108, 88), "b": (58, 120, 255), "y": (255, 214, 90)}

# The sad face of the blue screen, and the crossed eyes of the red one.
SAD = (".w...w.", ".......", "..www..", ".w...w.")
DEAD = ("w.w.w.w", ".w...w.", "w.w.w.w", ".wwwww.")
BACK_SAD = ("w..w", "....", ".ww.")
BACK_DEAD = ("w..w", "....", "wwww")
SIDE = drawn(CASE, PAINT, east=("." * 7,), up=("....", ".gg.", "....", ".gg.", "....", ".gg.", "....", "...."))

PANIC = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("tower", [-2, 1.5, -8], [4, 5, 8], SIDE, 0),
        ("bezel_r", [2, 1.8, -7.6], [1, 5, 7], drawn(CASE_DARK, PAINT, east=("ggggggg",) + tuple("g" + "u" * 5 + "g" for _ in range(3)) + ("ggggggg",)), -0.35),
        ("screen_r", [1.95, 2, -7.6], [1, 4, 7], drawn(glow((38, 84, 204)), {"w": (232, 242, 255)}, east=SAD), -0.45),
        ("screen_l", [-2.95, 2, -7.6], [1, 4, 7], drawn(glow((38, 84, 204)), {"w": (232, 242, 255)}, west=SAD), -0.45),
        # And one at the back, for whoever holds it.
        ("screen_back", [-2, 3.6, -0.7], [4, 3, 1], drawn(glow((38, 84, 204)), {"w": (232, 242, 255)}, south=BACK_SAD), -0.12),
        ("foot", [-2, 0.8, -8], [4, 1, 8], CASE_DARK, -0.04),
        ("vent", [-1.5, 6.2, -7.5], [3, 1, 2], CASE_DARK, -0.25),
        # The barrel: blued, ribbed, banded in brass, with a blue eye down the bore.
        *disc("barrel", 4, 3, -15, 7, GUNMETAL),
        *disc("rib_1", 4, 3, -12.6, 1, DARK_METAL, 0.26), *disc("rib_2", 4, 3, -10.8, 1, DARK_METAL, 0.26),
        *disc("breech", 4, 3, -9, 1, BRASS, 0.3),
        *disc("muzzle", 4, 3, -17, 2, BRASS, 0.24),
        ("bore", [-2, 2, -17.45], [4, 4, 1], drawn(metal((22, 22, 34)), {"b": (58, 120, 255), "w": (170, 205, 255)}, north=("....", ".bb.", ".bw.", "....")), 0),
        ("front_sight", [-0.5, 7, -16.4], [1, 1, 1], BRASS, -0.2),
        # Wood where the hands are.
        ("forend", [-1.5, 0.4, -14], [3, 1, 6], WALNUT, 0.02),
        ("forend_grip", [-1, -2, -13], [2, 3, 2], GRIPPED, -0.05),
        ("trigger_guard", [-0.5, -0.2, -3], [1, 1, 3], DARK_METAL, -0.28),
        ("stock_neck", [-1, 2, 0], [2, 2, 4], WALNUT, -0.02),
        ("stock", [-1, 0.6, 3], [2, 4, 5], WALNUT, 0),
        ("butt", [-1, 0.2, 8], [2, 5, 1], BRASS, 0.05),
        # The mouse still hangs from it by its cable.
        ("mouse_cable", [1.2, -0.8, -5.5], [1, 2, 1], DARK_METAL, -0.36),
        ("mouse", [0.7, -2.6, -6.4], [2, 2, 3], drawn(CASE, PAINT, down=("gg", "..", ".."), south=("..", "gg")), -0.3),
        ("cable", [-2.5, 5, -1], [1, 1, 3], DARK_METAL, -0.2),
        *[("warn_base_%d" % i, [-0.5, 6.3, -5.5 + 1.5 * (i - 1)], [1, 1, 1], DARK_METAL, -0.06) for i in range(1, 5)],
    ]),
    # The warning lamps: one for every shell gone.
    **{"warn_%d" % i: ("gun", [0, 7, -5 + 1.5 * (i - 1)], None, [("warn_light_%d" % i, [-0.5, 6.75, -5.5 + 1.5 * (i - 1)], [1, 1, 1], AMBER_GLOW if i < 3 else RED_GLOW, -0.1)]) for i in range(1, 5)},
    # The red screens of the last shell, a hair in front of the blue ones.
    "panic": ("gun", [0, 4, -4], None, [
        ("panic_back", [-2, 3.6, -0.66], [4, 3, 1], drawn(glow((208, 44, 50)), {"w": (255, 236, 232)}, south=BACK_DEAD), -0.1),
        ("panic_r", [2.0, 2, -7.6], [1, 4, 7], drawn(glow((208, 44, 50)), {"w": (255, 236, 232)}, east=DEAD), -0.43),
        ("panic_l", [-3.0, 2, -7.6], [1, 4, 7], drawn(glow((208, 44, 50)), {"w": (255, 236, 232)}, west=DEAD), -0.43),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], GRIPPED, -0.02), ("handle_cap", [-1, -4, 0], [2, 1, 3], BRASS, -0.02)]),
    "magazine": ("gun", [0, 0, -5], None, [
        *disc("drum", -1.8, 3, -8, 5, drawn(GUNMETAL, PAINT, south=("..", ".."))),
        *disc("drum_band", -1.8, 3, -6, 1, BRASS, 0.14),
        *[("shell_%d" % i, [x - 0.5, y - 2.3, -8.6], [1, 1, 1], BRASS, 0.12) for i, (x, y) in enumerate([(-1.4, 1.4), (1.4, 1.4), (-1.4, -1.4), (1.4, -1.4)])],
        *[("primer_%d" % i, [x - 0.5, y - 2.3, -8.9], [1, 1, 1], BLUE_GLOW, -0.22) for i, (x, y) in enumerate([(-1.4, 1.4), (1.4, 1.4), (-1.4, -1.4), (1.4, -1.4)])],
    ]),
}

# The shell: a little tower with the same sad screen, in a brass cage, fins behind.
FACE = drawn(glow((38, 84, 204)), {"w": (232, 242, 255)}, north=("......", ".w..w.", "......", "..ww..", ".w..w.", "......"), south=("......", ".w..w.", "......", "..ww..", ".w..w.", "......"),
             east=("......", ".w..w.", "......", "..ww..", ".w..w.", "......"), west=("......", ".w..w.", "......", "..ww..", ".w..w.", "......"))
SHELL = {"shell": ("root", [0, 0, 0], None, [
    ("core", [-3, -3, -3], [6, 6, 6], FACE, 0),
    ("lid", [-3, 3, -3], [6, 1, 6], CASE, 0.15),
    ("floor", [-3, -4, -3], [6, 1, 6], BRASS, 0.15),
    ("post_a", [2.4, -3, 2.4], [1, 6, 1], BRASS, -0.05), ("post_b", [-3.4, -3, 2.4], [1, 6, 1], BRASS, -0.05),
    ("post_c", [2.4, -3, -3.4], [1, 6, 1], BRASS, -0.05), ("post_d", [-3.4, -3, -3.4], [1, 6, 1], BRASS, -0.05),
    ("lamp", [-0.5, 4, -0.5], [1, 1, 1], RED_GLOW, 0.1),
])}

rng = random.Random(11)


def bsod(broken):
    """The blue screen as a picture of 24 by 24, the sad face and lines of text; `broken` takes blocks out of it as it falls apart."""
    img = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    for x in range(1, 23):
        for y in range(3, 21):
            img.putpixel((x, y), (38, 90, 214, 255) if 1 < x < 22 and 3 < y < 20 else (180, 210, 255, 255))
    face = ("ww....ww.", "ww...w...", ".....w...", "ww...w...", "ww....ww.")
    for y, row in enumerate(face):
        for x, c in enumerate(row):
            if c == "w":
                img.putpixel((4 + x, 6 + y), (240, 248, 255, 255))
    for y, length in ((13, 14), (15, 11), (17, 16)):
        for x in range(length):
            if x % 5 != 3:
                img.putpixel((4 + x, y), (200, 222, 255, 255))
    for _ in range(int(broken * 70)):
        bx, by = rng.randrange(0, 12) * 2, rng.randrange(0, 12) * 2
        shift = rng.choice((None, None, (rng.choice((-4, 4)), rng.choice((-2, 0, 2)))))
        piece = img.crop((bx, by, bx + 2, by + 2))
        img.paste((0, 0, 0, 0), (bx, by, bx + 2, by + 2))
        if shift:
            img.paste(piece, (min(22, max(0, bx + shift[0])), min(22, max(0, by + shift[1]))), piece)
    return img


GLITCH = (("........", ".UUUU...", ".UwUU...", ".UUUU...", ".....bb.", ".....bb.", "........", "........"),
          ("..bb....", "..bb....", "........", "...UUUU.", "...UUwU.", "...UUUU.", "........", "........"),
          ("........", "........", "..UU....", "..UU....", "........", ".....ww.", ".....ww.", "........"))

if __name__ == "__main__":
    save("kernel_panic", PANIC, sockets(4, -17.5, 8), animations(LEFT, lambda a: fire(a, 0.5, 11, 3.5), 2.0, [0, -12, 3]))
    save_shot("kernel_panic", "shell", SHELL, size=64)
    save_sprite("kernel_panic", "bsod", [bsod(b) for b in (0, 0, 0, 0.15, 0.45, 0.9)])
    save_sprite("kernel_panic", "glitch", [letters(rows, PAINT) for rows in GLITCH])
