"""Writes Uplink (docs/m1b/arsenal.md §2e).

Run from anywhere: python3 art/scripts/guns/uplink.py   (needs Pillow)
"""
from gun_kit import AWAY, DARK, GREY, HUM, L, TEAL, TURN, WHITE, animations, drawn, fire, save, sockets

# Something one points with, not a gun: a short handset, a dish on top that looks at the sky, an aerial with a light, and a little screen for the one who holds it.
DISH = 8
UPLINK = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("handset", [-1.5, 2, -8], [3, 3, 10], drawn(WHITE, L, east=("..........", ".D.D..TT..", ".........."), west=("..........", "..TT..D.D.", ".........."), south=("...", ".s.", "...")), 0),
        ("lens_ring", [-1.5, 2, -9], [3, 3, 1], DARK, 0.1),
        ("lens", [-0.5, 3, -9.6], [1, 1, 1], TEAL, 0.15),
        ("screen", [-1.5, 5, -1], [3, 2, 1], drawn(DARK, L, south=("sTs", "sss")), 0),
        ("mast", [-0.5, 5, -5], [1, 3, 1], GREY, 0),
        ("mast_foot", [-1, 5, -5.5], [2, 1, 2], DARK, 0.05),
        # The keys of a telephone on its side, and a strap ring.
        ("keys", [-2.3, 2.5, -6], [1, 2, 3], drawn(DARK, L, west=("G.G", "G.G"), east=("G.G", "G.G")), -0.3),
        ("keys_right", [1.3, 2.5, -6], [1, 2, 3], drawn(DARK, L, west=("G.G", "G.G"), east=("T.G", "G.G")), -0.3),
        ("aerial", [1, 4.7, 0], [1, 6, 1], GREY, -0.3),
        ("aerial_light", [1, 10.3, 0], [1, 1, 1], TEAL, -0.1),
        ("guard", [-0.5, 0.5, -4], [1, 1, 3], DARK, -0.2),
        ("trigger", [-0.5, 0.6, -2], [1, 2, 1], TEAL, -0.25),
    ]),
    "dish": ("gun", [0, DISH, -5], [-24, 0, 0], [
        ("dish_hub", [-1, DISH, -6], [2, 1, 2], GREY, 0),
        ("dish_low", [-2, DISH + 0.6, -7], [4, 1, 4], WHITE, 0),
        ("dish_wide", [-3, DISH + 1.2, -7], [6, 1, 4], WHITE, -0.02), ("dish_long", [-2, DISH + 1.2, -8], [4, 1, 6], WHITE, -0.04),
        ("dish_rim_front", [-2, DISH + 2, -9], [4, 1, 1], drawn(WHITE, L, up=("TTTT",)), 0), ("dish_rim_back", [-2, DISH + 2, -2], [4, 1, 1], drawn(WHITE, L, up=("TTTT",)), 0),
        ("dish_rim_left", [-4, DISH + 2, -7], [1, 1, 4], drawn(WHITE, L, up=("T",) * 4), 0), ("dish_rim_right", [3, DISH + 2, -7], [1, 1, 4], drawn(WHITE, L, up=("T",) * 4), 0),
        *[("dish_corner_%d" % i, [x, DISH + 1.8, z], [1, 1, 1], WHITE, 0.02) for i, (x, z) in enumerate([(-3, -8), (2, -8), (-3, -3), (2, -3)])],
        ("feed", [-0.5, DISH + 1.6, -5.5], [1, 3, 1], DARK, -0.2),
        ("feed_light", [-0.5, DISH + 4.4, -5.5], [1, 1, 1], TEAL, 0.05),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [
        ("handle", [-1, -2.5, -0.5], [2, 5, 3], DARK, 0),
        ("handle_stripe", [-1, -1, -0.5], [2, 1, 3], TEAL, 0.05),
    ]),
    "magazine": ("grip", [0, 0, 0], None, [("mag_base", [-1, -3.6, -0.5], [2, 1, 3], WHITE, 0.08), ("mag", [-0.5, -3, 0], [1, 4, 2], TEAL, -0.05)]),
}

if __name__ == "__main__":
    save("uplink", UPLINK, sockets(3.5, -10, 12), animations(AWAY, lambda a: fire(a, 0.2, 1, 0.3), 2.0, [0, -12, 3], living={"gun": HUM, "dish": TURN}))
