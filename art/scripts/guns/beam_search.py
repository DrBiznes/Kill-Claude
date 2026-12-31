"""Writes Beam Search (docs/m1b/arsenal.md §2e).

Run from anywhere: python3 art/scripts/guns/beam_search.py   (needs Pillow)
"""
from gun_kit import DARK, GREY, GRIP, HUM, L, LEFT, TEAL, WHITE, animations, disc, drawn, fire, save, sockets

# A long white rifle round a rod of light. Two rails hold the rod, and at the muzzle a fork of three prongs says what the beam will do.
SEARCH = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-1.5, 2, -7], [3, 3, 9], drawn(WHITE, L, east=(".........", ".D.TTT.D.", "........."), west=(".........", ".D.TTT.D.", ".........")), 0),
        ("rod", [-0.5, 3, -21], [1, 1, 14], TEAL, 0.1),
        ("rail_top", [-0.5, 5, -19], [1, 1, 13], WHITE, 0),
        ("rail_low", [-0.5, 1.6, -19], [1, 1, 12], GREY, 0),
        *[c for i, z in enumerate((-10, -13, -16, -19)) for c in disc("coil_%d" % i, 3.5, 2, z, 1, DARK if i % 2 == 0 else GREY, 0.25)],
        ("glow", [-1, 3, -18], [2, 1, 9], TEAL, -0.3),
        # The fork: three prongs that open like the search does, each ending in light.
        ("prong_mid", [-0.5, 3, -25], [1, 1, 4], WHITE, -0.1),
        ("prong_left", [-2.6, 3, -23], [1, 1, 2], WHITE, -0.1), ("prong_left_out", [-3.6, 3, -25], [1, 1, 3], WHITE, -0.1),
        ("prong_right", [1.6, 3, -23], [1, 1, 2], WHITE, -0.1), ("prong_right_out", [2.6, 3, -25], [1, 1, 3], WHITE, -0.1),
        ("prong_bar", [-2.5, 3, -21], [5, 1, 1], DARK, -0.05),
        ("prong_up", [-0.5, 4.6, -23], [1, 1, 2], GREY, -0.2), ("prong_down", [-0.5, 1.4, -23], [1, 1, 2], GREY, -0.2),
        ("tip_mid", [-0.5, 3, -26], [1, 1, 1], TEAL, 0.05), ("tip_left", [-3.6, 3, -26], [1, 1, 1], TEAL, 0.05), ("tip_right", [2.6, 3, -26], [1, 1, 1], TEAL, 0.05),
        ("lens", [-0.5, 5.5, -5.4], [1, 1, 1], TEAL, 0.1),
        ("cheek", [-1.5, 4.2, 3], [3, 1, 3], GREY, -0.1),
        ("scope", [-1, 5, -5], [2, 2, 5], drawn(DARK, L, south=("DD", "DT"), north=("TT", "TT")), 0),
        ("stock", [-1, 2.4, 2], [2, 2, 5], WHITE, 0),
        ("stock_core", [-0.5, 1, 2], [1, 2, 4], TEAL, -0.2),
        ("butt", [-1, 0.4, 7], [2, 5, 1], DARK, 0.05),
        ("foregrip", [-1, -1.4, -11], [2, 3, 2], DARK, 0),
    ]),
    "grip": GRIP,
    # The cell: a block of light in a dark frame.
    "magazine": ("gun", [0, 1, -4], None, [
        ("cell", [-1, -2.5, -6], [2, 4, 3], TEAL, 0),
        ("cell_frame", [-1.5, -3, -6.5], [3, 1, 4], DARK, 0),
        ("cell_top", [-1.5, 1.2, -6.5], [3, 1, 4], DARK, -0.1),
    ]),
}

if __name__ == "__main__":
    save("beam_search", SEARCH, sockets(3.5, -25, 8), animations(LEFT, lambda a: fire(a, 0.2, 0.8, 0.4), 1.6, [0, -12, 3], living={"gun": HUM}))
