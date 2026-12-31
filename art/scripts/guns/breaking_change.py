"""Writes Breaking Change, the shotgun that cracks in half: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/breaking_change.py   (needs Pillow)
"""
from gun_kit import LEFT, animations, drawn, fire, glow, metal, save, sockets, wood

IRON, WOOD, BRASS, CRACK = metal((96, 100, 112)), wood((126, 74, 42)), metal((214, 168, 74)), glow((255, 194, 58))
# Two fat barrels on one side of the crack and the stock on the other.
SHOTGUN = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("receiver", [-2, 2, -5], [4, 3, 6], IRON, 0),
        ("plate", [-2, 3, -4], [4, 1, 4], BRASS, 0.1),
        ("crack", [-2, 2, -6], [4, 3, 1], CRACK, -0.25),
        ("stock", [-1, 2, 1], [2, 3, 7], WOOD, 0.1),
        ("butt", [-1, 0, 8], [2, 5, 1], BRASS, 0.1),
        ("hammer_left", [-2, 5, -1], [1, 1, 1], BRASS, 0), ("hammer_right", [1, 5, -1], [1, 1, 1], BRASS, 0),
    ]),
    "front": ("gun", [0, 2, -6], None, [
        ("barrel_left", [-2, 3, -19], [2, 2, 13], IRON, 0), ("barrel_right", [0, 3, -19], [2, 2, 13], IRON, 0),
        ("mouth", [-2, 3, -20], [4, 2, 1], drawn(BRASS, {"k": (20, 20, 24)}, north=("k..k", "k..k")), 0.2),
        ("fore", [-2, 2, -14], [4, 1, 8], WOOD, 0.1),
        ("sight", [-1, 5, -18], [1, 1, 1], BRASS, -0.2),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], WOOD, 0)]),
    "magazine": ("gun", [0, 3, -5], None, [("shell_left", [-2, 3, -8], [2, 2, 2], CRACK, -0.3), ("shell_right", [0, 3, -8], [2, 2, 2], CRACK, -0.3)]),
}

if __name__ == "__main__":
    save("breaking_change", SHOTGUN, sockets(4, -20.5, 6), animations(LEFT, lambda a: fire(a, 0.5, 18, 5), 1.5, [0, 8, 8]), detail=2)
