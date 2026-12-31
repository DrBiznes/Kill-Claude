"""Writes Hot Take, the toaster shotgun: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/hello_world.py   (needs Pillow)
"""
from gun_kit import AWAY, animations, drawn, fire, glow, metal, plastic, save, sockets, wood

CHROME, BLACK, WOOD, HOT, TOAST, CRUST = metal((196, 202, 208)), plastic((44, 44, 50)), wood((134, 84, 46)), glow((255, 122, 40)), (226, 176, 104), (150, 92, 44)
# A chrome toaster on a wooden pistol grip. Two slices look out of the front.
TOASTER = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-3, 2, -11], [6, 5, 9], CHROME, 0),
        ("foot", [-3, 1, -11], [6, 1, 9], BLACK, 0.05),
        ("back", [-2, 2, -2], [4, 4, 3], BLACK, 0),
        ("slot_left", [-2, 3, -11.2], [1, 3, 1], HOT, 0),
        ("slot_right", [1, 3, -11.2], [1, 3, 1], HOT, 0),
        ("dial", [3, 3, -5], [1, 2, 2], drawn(BLACK, {"o": (255, 180, 90)}, east=(".o", "..")), -0.2),
        ("sight", [-1, 7, -10], [1, 1, 1], BLACK, 0),
        ("guard", [-1, 0, -4], [2, 1, 4], CHROME, -0.2),
    ]),
    "lever": ("gun", [3, 5, -9], None, [("lever", [3, 5, -9], [1, 1, 2], BLACK, 0)]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], WOOD, 0)]),
    "magazine": ("gun", [0, 4, -12], None, [
        ("toast_left", [-2, 3, -13], [1, 3, 3], drawn(TOAST, {"c": CRUST}, east=("ccc", "c.c", "c.c"), west=("ccc", "c.c", "c.c"), north=("c", "c", "c"), up=("c", "c", "c")), -0.1),
        ("toast_right", [1, 3, -13], [1, 3, 3], drawn(TOAST, {"c": CRUST}, east=("ccc", "c.c", "c.c"), west=("ccc", "c.c", "c.c"), north=("c", "c", "c"), up=("c", "c", "c")), -0.1),
    ]),
}

if __name__ == "__main__":
    save("hello_world", TOASTER, sockets(4.5, -13, 7), animations(AWAY, lambda a: fire(a, 0.35, 10, 2), 1.9, [0, -12, 3]), detail=2)
