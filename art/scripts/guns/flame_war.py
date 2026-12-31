"""Writes Flame War, the two megaphones: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/flame_war.py   (needs Pillow)
"""
from gun_kit import LEFT, animations, fire, glow, metal, plastic, rubber, save, sockets

RED, WHITE, STEEL, BLACK, FIRE = plastic((206, 58, 44)), plastic((236, 232, 222)), metal((150, 152, 160)), rubber((40, 40, 46)), glow((255, 90, 30))
# Two megaphones side by side that shout at the same thing.
HORNS = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-2, 2, -6], [4, 3, 7], STEEL, 0),
        ("battery", [-1, 5, -4], [2, 1, 4], BLACK, 0),
        ("stock", [-1, 2, 1], [2, 2, 6], BLACK, 0), ("butt", [-1, 0, 7], [2, 5, 1], RED, 0),
        ("foregrip", [-1, -1, -9], [2, 3, 2], BLACK, 0), ("bridge", [-3, 3, -9], [6, 1, 3], STEEL, 0),
    ]),
    **{name: ("gun", [x, 4, -7], [0, turn, 0], [
        ("throat", [x - 1, 3, -12], [2, 2, 6], WHITE, 0),
        ("horn", [x - 2, 2, -15], [4, 4, 3], colour, 0), ("bell", [x - 3, 1, -17], [6, 6, 2], colour, 0), ("fire", [x - 2, 2, -17.2], [4, 4, 1], FIRE, 0)])
       for name, x, turn, colour in (("horn_left", -4, 5, RED), ("horn_right", 4, -5, WHITE))},
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], BLACK, 0)]),
    "magazine": ("gun", [0, 1, -3], None, [("cell", [-1, -3, -5], [2, 5, 3], RED, 0), ("cell_end", [-1, -4, -5], [2, 1, 3], STEEL, 0)]),
}

if __name__ == "__main__":
    save("flame_war", HORNS, sockets(4, -17.5, 6), animations(LEFT, lambda a: fire(a, 0.18, 1.5, 1), 1.5, [0, -12, 3]), detail=2)
