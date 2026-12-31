"""Writes Packet Storm, the mail-slot blunderbuss: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/packet_storm.py   (needs Pillow)
"""
from gun_kit import LEFT, animations, drawn, fire, glow, metal, paper, save, sockets, wood

BLUE, BRASS, WOOD, PAPER, SPARK = metal((52, 84, 150)), metal((216, 172, 78)), wood((120, 74, 44)), paper((238, 232, 214)), glow((247, 240, 107))
# A post box with a brass slot, on the stock of a blunderbuss.
POST = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("box", [-3, 1, -12], [6, 6, 9], BLUE, 0),
        ("roof", [-3, 7, -12], [6, 1, 9], BLUE, -0.2),
        ("flap", [-3, 3, -13], [6, 3, 1], drawn(BRASS, {"k": (24, 24, 28)}, north=("......", ".kkkk.", "......")), 0.1),
        ("breech", [-1, 2, -3], [2, 3, 4], BRASS, 0.1),
        ("stock", [-1, 2, 1], [2, 3, 7], WOOD, 0), ("butt", [-1, 0, 8], [2, 5, 1], BRASS, 0),
        ("coil", [-3, 1, -7], [6, 6, 1], SPARK, 0.1),
        ("foregrip", [-1, -1, -11], [2, 2, 5], WOOD, 0),
    ]),
    "flag": ("gun", [3, 5, -5], None, [("pole", [3, 4, -5], [1, 4, 1], BRASS, -0.3), ("flag", [3, 7, -5], [1, 2, 3], SPARK, -0.3)]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], WOOD, 0)]),
    "magazine": ("gun", [0, 4, -13], None, [("letter", [-2, 4, -15], [4, 1, 3], drawn(PAPER, {"r": (200, 60, 50)}, up=("....", ".rr.", "....")), -0.3)]),
}

if __name__ == "__main__":
    save("packet_storm", POST, sockets(4.5, -15, 8), animations(LEFT, lambda a: fire(a, 0.5, 15, 4), 1.5, [0, 0, -12]), detail=2)
