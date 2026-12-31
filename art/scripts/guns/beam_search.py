"""Writes Beam Search (docs/m1b/arsenal.md §2e).

Run from anywhere: python3 art/scripts/guns/beam_search.py   (needs Pillow)
"""
import math

from PIL import Image

from gun_kit import (GRIP, LEFT, animations, disc, drawn, fire, glow, keys, letters, metal, rubber, save, save_sprite, sockets, wood)

# A theatre searchlight with a stock: a turned brass lamp with a hood and a rose glass, and two brass tines that hold a prism out in front of it. The beam leaves the
# prism, and what it does next, it does in two directions.
BRASS, BRASS_DARK, BLUED = metal((204, 156, 72)), metal((136, 98, 52)), metal((58, 66, 90))
WALNUT, GRIPPED = wood((112, 66, 40)), rubber((48, 40, 44))
ROSE, ROSE_PALE = glow((255, 74, 190)), glow((255, 170, 226))
INK = (34, 26, 40)

# The lens: a rose glass with rings, as such lamps have them.
GLASS = drawn(ROSE, {"w": (255, 232, 248), "p": (255, 148, 214), "d": (178, 36, 132)}, north=("dppd", "pwwp", "pwwp", "dppd"))
PLATE = drawn(BLUED, {"b": (214, 168, 80), "k": INK}, east=(".........", ".bbbbbbb.", ".b.k.k.b."), west=(".........", ".bbbbbbb.", ".b.k.k.b."))

SEARCH = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("receiver", [-1.5, 2, -8], [3, 3, 9], PLATE, 0),
        ("strap", [-0.5, 5, -8], [1, 1, 9], BRASS_DARK, -0.05),
        ("rear_cap", [-1, 2.5, 1], [2, 2, 1], BRASS, 0.1),
        # A walnut shoulder stock with a brass shoe.
        ("stock_neck", [-1, 2, 2], [2, 2, 3], WALNUT, -0.1),
        ("stock", [-1, 0.8, 4], [2, 3, 4], WALNUT, 0),
        ("butt", [-1, 0.4, 8], [2, 4, 1], BRASS, 0.05),
        ("forend", [-1, 0.5, -10], [2, 2, 6], WALNUT, -0.02),
        ("forend_cap", [-1, 0.5, -11], [2, 2, 1], BRASS, 0.05),
        ("trigger_guard", [-0.5, 0.4, -3], [1, 1, 3], BRASS_DARK, -0.25),
        ("neck", [-1, 2.5, -11], [2, 2, 3], BLUED, 0.05),
        # The lamp: turned brass with two blued hoops, open in front.
        *disc("lamp", 3.5, 3, -16, 5, BRASS),
        *disc("hoop_back", 3.5, 3, -12, 1, BLUED, 0.18),
        *disc("bezel", 3.5, 3, -17, 1, BLUED, 0.14),
        ("lens", [-2, 1.5, -17.4], [4, 4, 1], GLASS, -0.02),
        ("chimney", [-1, 6, -14], [2, 1, 2], BRASS_DARK, -0.05),
        ("hood", [-2, 6.3, -19], [4, 1, 3], BLUED, -0.15, [-14, 0, 0], [0, 6.3, -16]),
        ("pivot_r", [3, 3, -14], [1, 1, 1], BLUED, -0.2),
        ("pivot_l", [-4, 3, -14], [1, 1, 1], BLUED, -0.2),
        # The fork: two tines from the lamp's sides that close in on the prism.
        ("tine_r", [2, 3, -22], [1, 1, 6], BRASS, -0.02),
        ("tine_l", [-3, 3, -22], [1, 1, 6], BRASS, -0.02),
        ("tip_r", [1.1, 3, -25.6], [1, 1, 4], BRASS, -0.08, [0, -24, 0]),
        ("tip_l", [-2.1, 3, -25.6], [1, 1, 4], BRASS, -0.08, [0, 24, 0]),
        # Sockets of the four lamps that tell how much it has searched.
        *[("socket_%d" % i, [-0.5, 5.6, -7 + 2 * (i - 1)], [1, 1, 1], drawn(BLUED, {}), -0.08) for i in range(1, 5)],
    ]),
    # The prism, turning between the tines.
    "prism": ("gun", [0, 3.5, -26], None, [
        ("prism_a", [-1, 2.5, -27], [2, 2, 2], ROSE_PALE, -0.05, [0, 0, 45]),
        ("prism_b", [-1, 2.5, -27], [2, 2, 2], ROSE, -0.2, [45, 45, 0]),
    ]),
    **{"lamp_%d" % i: ("gun", [0, 6, -6.5 + 2 * (i - 1)], None, [("light_%d" % i, [-0.5, 6.1, -7 + 2 * (i - 1)], [1, 1, 1], ROSE, -0.14)]) for i in range(1, 5)},
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], GRIPPED, -0.02), ("handle_cap", [-1, -4, 0], [2, 1, 3], BRASS_DARK, 0)]),
    # A rack of glass slides: what it has left to look through.
    "magazine": ("gun", [0, 1, -5], None, [
        ("slides", [-1, -2, -7], [2, 4, 3], drawn(BLUED, {"p": (255, 96, 196), "w": (255, 190, 232)}, east=("...", "pwp", "...", "pwp"), west=("...", "pwp", "...", "pwp")), 0),
        ("slides_base", [-1.5, -3, -7.5], [3, 1, 4], BRASS, -0.08),
    ]),
}

# The prism never stops.
SPIN = {"prism": {"rotation": keys({0: [0, 0, 0], 1: [0, 0, 180], 2: [0, 0, 360]}, "linear")}}


def square(light, side=16):
    img = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    for x in range(side):
        for y in range(side):
            u, v = (x + 0.5) / side * 2 - 1, (y + 0.5) / side * 2 - 1
            c = light(u, v, x, y)
            if c:
                img.putpixel((x, y), c)
    return img


def band(core, edge, streak):
    """One period of the beam, seen from the side: brightest in the middle, with knots of light that wander along it."""
    def pixel(u, v, x, y):
        a = max(0, 1 - abs(u) ** 0.8)
        a *= 1 + streak * math.sin(y * math.pi / 8 + (x % 3))
        a = round(max(0, min(1, a * 1.25)) * 4) / 4
        mixed = tuple(int(edge[i] + (core[i] - edge[i]) * max(0, 1 - abs(u) * 2)) for i in range(3))
        return mixed + (int(255 * a),) if a else None
    return square(pixel)


def flare(turned):
    """A four-pointed glint with a hot middle, for the prism and for where the beam ends."""
    def pixel(u, v, x, y):
        r, ang = math.hypot(u, v), math.atan2(v, u) + turned
        arm = 0.22 + 0.78 * abs(math.cos(ang * 2)) ** 6
        a = 1.25 - r / arm
        a = round(max(0, min(1, a)) * 4) / 4
        hot = r < 0.28
        return ((255, 240, 252) if hot else (255, 96, 196)) + (int(255 * (1 if hot else a)),) if (a or hot) else None
    return square(pixel)


if __name__ == "__main__":
    save("beam_search", SEARCH, sockets(3.5, -27, 8), animations(LEFT, lambda a: fire(a, 0.2, 0.8, 0.4), 1.6, [0, -12, 3], living=SPIN, seconds=2))
    save_sprite("beam_search", "core", [band((255, 255, 255), (255, 140, 214), 0.1)])
    save_sprite("beam_search", "beam", [band((255, 130, 214), (206, 36, 160), 0.35)])
    save_sprite("beam_search", "flare", [flare(0), flare(math.pi / 8), flare(math.pi / 4), flare(3 * math.pi / 8)])
    save_sprite("beam_search", "impact", [flare(0), flare(math.pi / 6), flare(math.pi / 3), flare(math.pi / 2)])
