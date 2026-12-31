"""Writes the Rubber Duck Launcher (docs/m1b/arsenal.md §2c).

Run from anywhere: python3 art/scripts/guns/duck_launcher.py   (needs Pillow)
"""
from gun_kit import (GRIP, LEFT, animations, around, disc, drawn, fire, keys, letters, metal, plastic, rubber, save, save_shot, save_sprite, sockets, wood)

# A toy that somebody took seriously: a fat yellow barrel on a walnut and blued-steel receiver with brass fittings, a duck for a sight, and six more in a glass
# drum who look out.
DRUM = -2
YELLOW, PALE, GOLD = plastic((246, 196, 40)), plastic((255, 224, 92)), plastic((214, 150, 28))
ORANGE, INK = plastic((236, 116, 36)), rubber((34, 28, 28))
BLUED, BLUED_DARK = metal((66, 74, 94)), metal((40, 44, 58))
BRASS = metal((202, 156, 74))
WALNUT, GRIPPED = wood((112, 66, 38)), rubber((52, 42, 40))
GLASS = metal((170, 206, 212))
PAINT = {"Y": (246, 196, 40), "l": (255, 226, 100), "a": (206, 140, 24), "O": (236, 116, 36), "k": (30, 24, 24), "b": (202, 156, 74), "w": (255, 250, 232)}

# The mouth of the barrel is a duck who looks at whom you aim at.
MOUTH = ("YYYYYY", "YkYYkY", "YYOOYY", "YOOOOY", "YYaaYY", "YYYYYY")

DUCK = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-1.5, 2, -9], [3, 3, 10], drawn(BLUED, PAINT, east=("..........", ".b......b.", ".........."), west=("..........", ".b......b.", "..........")), 0),
        ("top_cover", [-1, 5, -8], [2, 1, 9], BRASS, -0.1),
        *disc("tube", 3.5, 3, -16, 7, drawn(YELLOW, PAINT, up=("." * 6, "l" * 6), down=("a" * 6,) * 7)),
        *disc("collar", 3.5, 3, -18, 2, BRASS, 0.3),
        ("bore", [-3, 0.5, -18.75], [6, 6, 1], drawn(GOLD, PAINT, north=MOUTH), -0.25),
        *disc("band", 3.5, 3, -10, 1, BRASS, 0.2),
        ("strap", [-1, 6.2, -15], [2, 1, 4], GOLD, -0.2),
        ("bolt", [1.5, 3, -5], [1, 1, 2], BRASS, -0.1),
        ("stock_neck", [-1, 2, 1], [2, 2, 3], WALNUT, -0.02),
        ("stock", [-1, 0.8, 4], [2, 4, 3], WALNUT, 0),
        ("butt", [-1, 0.5, 7], [2, 5, 1], GRIPPED, 0.05),
        ("trigger_guard", [-0.5, 0.2, -2.5], [1, 1, 3], BRASS, -0.28),
        ("foregrip", [-1, -2, -15], [2, 3, 2], WALNUT, 0),
        ("foregrip_cap", [-1, -2.6, -15], [2, 1, 2], BRASS, 0.08),
    ]),
    "duck": ("gun", [0, 7, -12], None, [
        ("duck_body", [-1.5, 7, -14], [3, 2, 4], drawn(YELLOW, PAINT, east=("....", "aaa."), west=("....", ".aaa")), 0),
        ("duck_tail", [-1, 8.3, -10.4], [2, 1, 1], PALE, -0.05),
        ("duck_head", [-1, 8.8, -14.4], [2, 2, 2], drawn(YELLOW, PAINT, east=(".k", ".."), west=("k.", "..")), 0.2),
        ("duck_beak", [-0.5, 9, -15.6], [1, 1, 1], ORANGE, 0),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], GRIPPED, -0.02), ("handle_cap", [-1, -4, 0], [2, 1, 3], BRASS, -0.02)]),
    "magazine": ("gun", [0, 1, -4], None, [
        *disc("drum_front", DRUM, 4, -10, 1, GLASS), *disc("drum_back", DRUM, 4, -5, 1, BLUED),
        ("axle", [-1, DRUM - 1, -9], [2, 2, 4], BRASS, 0),
        ("hub", [-1, DRUM - 1, -10.4], [2, 2, 1], BRASS, -0.1),
        ("clip", [-1, 1.4, -10], [2, 1, 6], BLUED_DARK, 0.1),
    ]),
    **around("magazine", DRUM, -7, ["duck_%d" % i for i in range(1, 7)], 0, lambda i: [
        ("sitter", [-1, DRUM + 2.1, -8.5], [2, 2, 3], drawn(YELLOW, PAINT, up=("kk", "..", "..")), 0),
        ("sitter_beak", [-0.5, DRUM + 3.7, -7.8], [1, 1, 1], ORANGE, -0.05)]),
    **around("magazine", DRUM, -7, ["bar_%d" % i for i in range(1, 7)], 30, lambda i: [("bar", [-0.5, DRUM + 3, -9], [1, 1, 4], GLASS, -0.35)]),
}

SQUEEZE = {"scale": keys({0: [1, 1, 1], 0.06: [1.25, 0.6, 1.25], 0.2: [0.9, 1.15, 0.9], 0.35: [1, 1, 1]})}

# The duck in flight: beak first, towards -Z.
SHOT = {"duck": ("root", [0, 0, 0], None, [
    ("body", [-3, -3, -3], [6, 4, 7], drawn(YELLOW, PAINT, east=(".......", ".......", "..aaaa.", "...aa.."), west=(".......", ".......", ".aaaa..", "..aa...")), 0),
    ("chest", [-2, -2.5, -4], [4, 3, 1], PALE, 0),
    ("tail", [-1.5, 0, 3.5], [3, 2, 2], PALE, -0.1),
    ("wing_r", [3, -2, -1], [1, 2, 4], GOLD, -0.3),
    ("wing_l", [-4, -2, -1], [1, 2, 4], GOLD, -0.3),
    ("head", [-2.5, 0.8, -4.5], [5, 5, 5], drawn(YELLOW, PAINT, east=(".....", ".wk..", ".kk..", ".....", "....."), west=(".....", "..wk.", "..kk.", ".....", "....."),
                                                  north=(".....", "k...k", ".....", ".....", ".....")), 0),
    ("beak", [-1.5, 1.6, -6.5], [3, 1, 2], ORANGE, 0),
    ("beak_low", [-1, 1, -5.8], [2, 1, 1], ORANGE, -0.15),
])}

FEATHER = (("......w.", ".....wl.", "....wlY.", "...wlY..", "..wlY...", "..lY....", ".aY.....", ".a......"),
           ("........", "........", "..wwww..", ".wlllYa.", "..YYYaa.", "........", "........", "........"),
           (".a......", ".aY.....", "..lY....", "..wlY...", "...wlY..", "....wlY.", ".....wl.", "......w."))
if __name__ == "__main__":
    save("duck_launcher", DUCK, sockets(3.5, -18.5, 7), animations(LEFT, lambda a: fire(a, 0.4, 9, 3, duck=SQUEEZE), 1.8, [0, -12, 3]))
    save_shot("duck_launcher", "duck", SHOT, size=64)
    save_sprite("duck_launcher", "feather", [letters(rows, PAINT) for rows in FEATHER])
