"""Writes Long Context, the lance fed by a scroll: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/long_context.py   (needs Pillow)
"""
from gun_kit import HUM, LEFT, animations, disc, drawn, fire, glow, metal, paper, save, sockets, wood

IVORY, GOLD, WOOD, PAPER, INK = metal((214, 206, 190)), metal((220, 178, 92)), wood((92, 54, 42)), paper((242, 226, 188)), glow((242, 217, 160))
# A long lance of rings. Its paper stands on two rolls beside the breech.
LANCE = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("breech", [-2, 2, -8], [4, 4, 9], WOOD, 0), ("breech_band", [-2, 2, -6], [4, 4, 1], GOLD, 0.2),
        ("shaft", [-1, 3, -30], [2, 2, 22], IVORY, 0),
        *disc("guard", 4, 4, -10, 2, GOLD), *disc("ring_1", 4, 2, -16, 1, GOLD, 0.1), *disc("ring_2", 4, 2, -22, 1, GOLD, 0.1),
        ("stock", [-1, 2, 1], [2, 3, 7], WOOD, 0), ("butt", [-1, 0, 8], [2, 5, 1], GOLD, 0),
        ("foregrip", [-1, 1, -15], [2, 2, 4], WOOD, 0.1),
    ]),
    "tip": ("gun", [0, 4, -30], None, [("tip", [-1, 3, -33], [2, 2, 3], INK, -0.1), ("point", [-1, 3, -35], [2, 2, 2], INK, -0.5)]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], WOOD, 0)]),
    "magazine": ("gun", [0, 6, -4], None, [
        ("roll_1", [-2, 6, -8], [4, 2, 2], PAPER, 0.1), ("roll_2", [-2, 6, -1], [4, 2, 2], PAPER, 0.1),
        ("sheet", [-2, 7, -6], [4, 1, 5], drawn(PAPER, {"i": (96, 66, 60)}, up=("iii.", "....", "iiii", "....", "ii..")), -0.2)]),
}

if __name__ == "__main__":
    save("long_context", LANCE, sockets(4, -35, 9), animations(LEFT, lambda a: fire(a, 0.7, 12, 5), 3.0, [0, 10, 3], living={"gun": HUM}), detail=2)
