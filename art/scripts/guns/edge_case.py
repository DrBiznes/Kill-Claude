"""Writes Edge Case, the briefcase: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/edge_case.py   (needs Pillow)
"""
from gun_kit import AWAY, HUM, animations, drawn, fire, glow, metal, save, sockets, wood

LEATHER, BRASS, DARK, EDGE = wood((116, 62, 38)), metal((222, 176, 84)), metal((62, 60, 70)), glow((124, 255, 90))
# A briefcase with brass corners. A barrel looks out of its side.
CASE = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("case", [-2, 2, -11], [4, 8, 12], LEATHER, 0),
        ("seam", [-1, 2, -11], [1, 8, 12], EDGE, 0.03),
        *[("corner_%d" % i, [-2, y, z], [4, 2, 2], BRASS, 0.15) for i, (y, z) in enumerate([(2, -11), (8, -11), (2, -1), (8, -1)])],
        ("barrel", [-1, 5, -16], [2, 2, 5], BRASS, 0), ("mouth", [-1, 5, -17], [2, 2, 1], DARK, 0.3), ("bore", [-1, 5, -17.4], [2, 2, 1], EDGE, -0.2),
        ("lock_1", [-3, 8, -8], [1, 1, 2], BRASS, 0), ("lock_2", [-3, 8, -4], [1, 1, 2], BRASS, 0),
        ("carry", [-1, 11, -8], [2, 1, 6], DARK, 0), ("carry_1", [-1, 10, -8], [2, 1, 1], BRASS, 0), ("carry_2", [-1, 10, -3], [2, 1, 1], BRASS, 0),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], DARK, 0)]),
    "magazine": ("gun", [0, 1, -6], None, [("dice_1", [-2, 0, -8], [2, 2, 2], drawn((240, 238, 226), {"k": (24, 24, 28)}, west=("k.", ".k"), north=("k.", ".k")), 0), ("dice_2", [0, 0, -5], [2, 2, 2], drawn((240, 238, 226), {"k": (24, 24, 28)}, east=("k.", ".k"), south=("k.", ".k")), 0)]),
}

if __name__ == "__main__":
    save("edge_case", CASE, sockets(6, -17.5, 12), animations(AWAY, lambda a: fire(a, 0.35, 10, 2), 1.9, [0, -12, 3], living={"gun": HUM}), detail=2)
