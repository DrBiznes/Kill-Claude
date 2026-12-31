"""Writes Spray and Pray, the lawn sprinkler on a stock: a stand-in, until its builder makes the real one (docs/m1b/gun_rework.md §7).

Run from anywhere: python3 art/scripts/guns/spray_pray.py   (needs Pillow)
"""
from gun_kit import LEFT, animations, disc, fire, glow, metal, plastic, rubber, save, sockets, wood

GREEN, BRASS, HOSE, WOOD, WATER = plastic((58, 150, 74)), metal((214, 170, 74)), rubber((40, 96, 56)), wood((150, 100, 58)), glow((88, 184, 240))
# Garden hose, brass pipe, and the head of a lawn sprinkler that looks forward.
SPRINKLER = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-1, 2, -9], [2, 3, 10], GREEN, 0.1),
        ("pipe", [-1, 3, -15], [2, 2, 6], BRASS, -0.1),
        ("stock", [-1, 2, 1], [2, 2, 6], WOOD, 0),
        ("butt", [-1, 0, 7], [2, 5, 1], WOOD, 0.1),
        ("hose", [1, 1, -6], [1, 1, 9], HOSE, 0.1),
        ("tap", [-1, 5, -4], [2, 1, 2], BRASS, 0.2),
        ("foregrip", [-1, 0, -12], [2, 3, 2], GREEN, 0),
    ]),
    "head": ("gun", [0, 4, -16], None, [
        *disc("head", 4, 3, -17, 2, GREEN), *disc("ring", 4, 2, -18, 1, WATER, 0.1),
        ("arm", [-4, 4, -16.5], [8, 1, 1], BRASS, -0.1),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], WOOD, 0)]),
    "magazine": ("gun", [0, 1, -4], None, [("can", [-2, -4, -8], [4, 5, 4], GREEN, 0), ("can_cap", [-1, -5, -7], [2, 1, 2], BRASS, 0)]),
}

if __name__ == "__main__":
    save("spray_pray", SPRINKLER, sockets(4, -18.5, 6), animations(LEFT, lambda a: fire(a, 0.18, 1.5, 1), 1.5, [0, -12, 3]), detail=2)
