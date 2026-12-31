"""Writes Full Stop, the typewriter rifle: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/full_stop.py   (needs Pillow)
"""
from gun_kit import LEFT, animations, drawn, fire, metal, paper, plastic, rubber, save, sockets, wood

ENAMEL, STEEL, KEY, PAPER, WOOD, BLACK = plastic((52, 62, 74)), metal((158, 164, 172)), (238, 232, 214), paper((240, 234, 218)), wood((112, 66, 40)), rubber((34, 34, 38))
# A typewriter for a receiver, with a sheet in it, and a long barrel that ends in a full stop.
TYPEWRITER = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-3, 2, -8], [6, 3, 9], ENAMEL, 0),
        ("deck", [-2, 5, -7], [4, 1, 4], drawn(STEEL, {"k": KEY}, up=("k.k.", ".k.k", "k.k.", ".k.k")), 0),
        ("barrel", [-1, 3, -24], [2, 2, 16], STEEL, -0.2),
        ("stop", [-2, 2, -26], [4, 4, 2], BLACK, 0),
        ("stock", [-1, 2, 1], [2, 3, 7], WOOD, 0),
        ("butt", [-1, 0, 8], [2, 5, 1], BLACK, 0.1),
        ("foregrip", [-1, 1, -16], [2, 2, 6], WOOD, 0.1),
    ]),
    "carriage": ("gun", [0, 6, -1], None, [
        ("roller", [-4, 5, -2], [8, 2, 2], BLACK, 0),
        ("sheet", [-2, 6, -1], [4, 4, 1], drawn(PAPER, {"i": (60, 60, 70)}, south=("....", "iii.", "ii..", "....")), -0.35),
        ("knob", [4, 5, -2], [1, 2, 2], STEEL, 0),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], WOOD, 0)]),
    "magazine": ("gun", [0, 1, -4], None, [("ribbon", [-1, -2, -7], [2, 4, 4], ENAMEL, 0), ("ribbon_cap", [-1, -3, -6], [2, 1, 2], STEEL, 0)]),
}

if __name__ == "__main__":
    save("full_stop", TYPEWRITER, sockets(4, -26.5, 7), animations(LEFT, lambda a: fire(a, 0.5, 6, 3), 2.5, [0, -12, 3]), detail=2)
