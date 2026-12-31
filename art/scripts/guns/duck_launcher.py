"""Writes the Rubber Duck Launcher (docs/m1b/arsenal.md §2c).

Run from anywhere: python3 art/scripts/guns/duck_launcher.py   (needs Pillow)
"""
from gun_kit import AMBER, BEAK, DARK, GREY, GRIP, L, LEFT, LIGHT, TEAL, TILE, WHITE, YELLOW, animations, around, disc, drawn, fire, keys, save, sockets

# A toy that somebody took seriously: a fat yellow barrel on a real receiver, a duck for a sight, and six more in a drum who look out.
DRUM = -2
DUCK = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-1.5, 2, -9], [3, 3, 10], drawn(WHITE, L, east=("..........", ".D.DD.DD..", "TT........"), west=("..........", "..DD.DD.D.", "........TT")), 0),
        ("top_cover", [-1, 5, -8], [2, 1, 9], GREY, 0),
        *disc("tube", 3.5, 3, -16, 7, drawn(YELLOW, L, up=("." * 6, "l" * 6), down=("a" * 6,) * 7)),
        *disc("collar", 3.5, 4, -18, 2, TEAL, -0.12),
        ("bore", [-3, 0.5, -18], [6, 6, 1], drawn(TEAL, L, north=("TYYYYT", "YkYYkY", "YYOOYY", "YOOOOY", "kYYYYk", "TkkkkT")), 0.16),
        *disc("band", 3.5, 3, -10, 1, GREY, 0.2),
        ("strap", [-1, 6.2, -16], [2, 1, 6], AMBER, -0.1),
        ("bolt", [1.5, 3, -5], [1, 1, 2], GREY, -0.1),
        ("stock_top", [-0.5, 4, 1], [1, 1, 6], GREY, 0),
        ("stock_bottom", [-0.5, 2, 1], [1, 1, 6], DARK, 0),
        ("butt", [-1, 1, 7], [2, 5, 1], drawn(DARK, L, south=("YY", "YY", "..", "..", "..")), 0.05),
        ("foregrip", [-1, -2, -15], [2, 3, 2], DARK, 0),
        ("foregrip_cap", [-1, -2.6, -15], [2, 1, 2], YELLOW, 0.1),
    ]),
    "duck": ("gun", [0, 7, -12], None, [
        ("duck_body", [-1.5, 7, -14], [3, 2, 4], drawn(YELLOW, L, east=("....", "aaa."), west=("....", ".aaa")), 0),
        ("duck_tail", [-1, 8.3, -10.4], [2, 1, 1], LIGHT, 0),
        ("duck_head", [-1, 8.8, -14.4], [2, 2, 2], drawn(YELLOW, L, east=(".k", ".."), west=("k.", "..")), 0.2),
        ("duck_beak", [-0.5, 9, -15.6], [1, 1, 1], BEAK, 0),
    ]),
    "grip": GRIP,
    "magazine": ("gun", [0, 1, -4], None, [
        *disc("drum_front", DRUM, 4, -10, 1, TILE), *disc("drum_back", DRUM, 4, -5, 1, drawn(TILE, L, south=("TT", "TT"))),
        ("axle", [-1, DRUM - 1, -9], [2, 2, 4], TEAL, 0),
        ("clip", [-1, 1.4, -10], [2, 1, 6], GREY, 0.1),
    ]),
    **around("magazine", DRUM, -7, ["duck_%d" % i for i in range(1, 7)], 0, lambda i: [
        ("sitter", [-1, DRUM + 2.1, -8.5], [2, 2, 3], drawn(YELLOW, L, up=("kk", "..", "..")), 0),
        ("sitter_beak", [-0.5, DRUM + 3.7, -7.8], [1, 1, 1], BEAK, -0.05)]),
    **around("magazine", DRUM, -7, ["bar_%d" % i for i in range(1, 7)], 30, lambda i: [("bar", [-0.5, DRUM + 3, -9], [1, 1, 4], TILE, -0.35)]),
}

SQUEEZE = {"scale": keys({0: [1, 1, 1], 0.06: [1.25, 0.6, 1.25], 0.2: [0.9, 1.15, 0.9], 0.35: [1, 1, 1]})}

if __name__ == "__main__":
    save("duck_launcher", DUCK, sockets(3.5, -18.5, 7), animations(LEFT, lambda a: fire(a, 0.4, 9, 3, duck=SQUEEZE), 1.8, [0, -12, 3]))
