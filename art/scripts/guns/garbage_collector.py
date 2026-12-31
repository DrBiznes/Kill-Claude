"""Writes the Garbage Collector, the vacuum bin: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/garbage_collector.py   (needs Pillow)
"""
from gun_kit import LEFT, animations, disc, drawn, fire, glow, metal, plastic, rubber, save, sockets

BIN, LID, HOSE, STEEL, VOID = plastic((74, 92, 78)), plastic((52, 60, 58)), rubber((46, 46, 54)), metal((160, 162, 170)), glow((180, 77, 255))
# A wheelie bin on its side, and a wide nozzle in front.
BIN_GUN = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("bin", [-3, 1, -8], [6, 6, 10], drawn(BIN, {"w": (226, 230, 224)}, east=("..........", "....ww....", "...w..w...", "...wwww..."), west=("..........", "....ww....", "...w..w...", "...wwww...")), 0),
        ("lid", [-3, 1, 2], [6, 6, 1], LID, 0.2),
        ("window", [-2, 7, -6], [4, 1, 5], VOID, -0.1),
        ("hose", [-1, 3, -14], [2, 2, 6], HOSE, 0.3),
        *disc("nozzle", 4, 3, -18, 4, STEEL), *disc("mouth", 4, 2, -19, 2, VOID),
        ("wheel_left", [-4, 0, 0], [1, 3, 3], HOSE, 0), ("wheel_right", [3, 0, 0], [1, 3, 3], HOSE, 0),
        ("stock", [-1, 2, 3], [2, 3, 5], STEEL, -0.2),
        ("foregrip", [-1, -1, -12], [2, 3, 2], LID, 0),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -4, 0], [2, 5, 3], HOSE, 0)]),
    "magazine": ("gun", [0, 0, -5], None, [("bag", [-2, -3, -7], [4, 4, 5], LID, 0)]),
}

if __name__ == "__main__":
    save("garbage_collector", BIN_GUN, sockets(4, -19.5, 8), animations(LEFT, lambda a: fire(a, 0.6, 14, 5), 3.0, [0, -12, 3]), detail=2)
