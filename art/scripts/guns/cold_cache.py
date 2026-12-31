"""Writes Cold Cache, the mini-fridge pistol: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/cold_cache.py   (needs Pillow)
"""
from gun_kit import AWAY, animations, drawn, fire, glow, metal, plastic, save, sockets

WHITE, STEEL, DARK, ICE = plastic((226, 234, 240)), metal((150, 164, 178)), plastic((58, 68, 84)), glow((143, 228, 255))
# A small fridge held by its back, with its door to the side and a cold pipe out of its front.
FRIDGE = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-2, 2, -10], [4, 6, 10], WHITE, 0),
        ("coil", [-1, 3, 0], [2, 4, 1], drawn(DARK, {"s": (150, 164, 178)}, south=("ss", "..", "ss", "..")), 0),
        ("pipe", [-1, 4, -15], [2, 2, 5], STEEL, 0),
        ("mouth", [-1, 4, -16], [2, 2, 1], ICE, 0.25),
        ("light", [-2, 7, -7], [4, 1, 3], ICE, 0.05),
        ("sight", [-1, 8, -9], [1, 1, 1], DARK, 0),
        ("guard", [-1, 0, -4], [2, 1, 4], STEEL, -0.2),
    ]),
    "door": ("gun", [2, 5, -10], None, [
        ("door", [2, 2, -10], [1, 6, 10], WHITE, -0.05),
        ("door_handle", [3, 4, -3], [1, 3, 1], STEEL, -0.2),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], DARK, 0)]),
    "magazine": ("gun", [0, 1, -8], None, [("tray", [-1, 0, -9], [2, 2, 4], ICE, 0)]),
}

if __name__ == "__main__":
    save("cold_cache", FRIDGE, sockets(5, -16.5, 8), animations(AWAY, lambda a: fire(a, 0.45, 16, 3), 2.0, [0, -12, 3]), detail=2)
