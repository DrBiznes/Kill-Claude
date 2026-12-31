"""Writes 404 (docs/m1b/arsenal.md §2c).

Run from anywhere: python3 art/scripts/guns/not_found.py   (needs Pillow)
"""
from gun_kit import AWAY, BRASS, DARK, L, TEAL, WHITE, animations, drawn, fire, keys, save, sockets

# A fine white pistol whose middle was not found. The pieces that are left hang where they belong, every broken edge glows, and dots mark the rest.
LOST = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("slide_back", [-1.5, 3, -2], [3, 3, 5], drawn(WHITE, L, east=(".....", "BD.D.", "....."), west=(".....", ".D.DB", "....."), south=("...", ".T.", "...")), 0),
        ("slide_low", [-1.5, 3, -4], [3, 1, 2], WHITE, -0.01),
        ("slide_right", [0.5, 4, -3], [1, 2, 1], WHITE, -0.01),
        ("break_low", [-1.5, 3, -5], [3, 1, 1], TEAL, -0.2),
        ("break_right", [0.5, 4, -4], [1, 2, 1], TEAL, -0.2),
        ("break_left", [-1.5, 4, -3], [2, 2, 1], TEAL, -0.2),
        ("frame", [-1, 2, -4], [2, 1, 7], DARK, 0),
        ("frame_line", [-1, 2.6, -4], [2, 1, 6], BRASS, 0.06),
        ("guard", [-0.5, -0.5, -4], [1, 1, 3], BRASS, -0.2),
        ("guard_front", [-0.5, 0, -4], [1, 2, 1], BRASS, -0.2),
        ("trigger", [-0.5, 0.4, -2], [1, 2, 1], TEAL, -0.25),
        ("hammer", [-0.5, 5, 2.6], [1, 2, 1], BRASS, -0.1),
        ("sight_l", [-1.3, 6, 1], [1, 1, 1], DARK, -0.15),
        ("sight_r", [0.3, 6, 1], [1, 1, 1], DARK, -0.15),
    ]),
    "front": ("gun", [0, 4.5, -10], None, [
        ("slide_front", [-1.5, 3, -14], [3, 3, 4], drawn(WHITE, L, east=("....", ".D.D", "...."), west=("....", "D.D.", "....")), 0),
        ("slide_top", [-1.5, 5, -10], [3, 1, 1], WHITE, -0.01),
        ("slide_left", [-1.5, 3, -10], [1, 2, 2], WHITE, -0.01),
        ("edge_top", [-0.5, 5, -9], [2, 1, 1], TEAL, -0.2),
        ("edge_left", [-1.5, 3, -8], [1, 2, 1], TEAL, -0.2),
        ("edge_low", [-0.5, 3, -10], [2, 2, 1], TEAL, -0.2),
        ("frame_front", [-1, 2, -13], [2, 1, 3], DARK, 0),
        ("crown", [-1.5, 3, -15], [3, 3, 1], drawn(BRASS, L, north=("...", ".k.", "...")), 0.08),
        ("sight_front", [-0.5, 6, -13.5], [1, 1, 1], TEAL, -0.2),
    ]),
    # What is left of the piece between, and dots where its corners should be.
    "crumbs": ("gun", [0, 4.5, -6.5], None, [
        ("crumb_1", [-1.4, 4.6, -6.2], [1, 1, 2], WHITE, -0.15),
        ("crumb_2", [0.4, 3.1, -7.2], [1, 1, 1], TEAL, -0.2),
        ("crumb_3", [0.3, 4.9, -5.6], [1, 1, 1], WHITE, -0.25),
        ("crumb_4", [-0.9, 3, -5.8], [1, 1, 1], BRASS, -0.28),
        ("crumb_5", [-0.4, 4.2, -7.8], [1, 1, 1], WHITE, -0.3),
        *[("dot_%d" % i, [x - 0.5, y - 0.5, z - 0.5], [1, 1, 1], TEAL, -0.38) for i, (x, y, z) in enumerate((x, y, z) for x in (-1.5, 1.5) for y in (3, 6) for z in (-5, -6.5, -8))],
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [
        ("handle", [-1, -1.5, -0.5], [2, 4, 3], WHITE, 0),
        ("handle_side", [-1, -1, 0], [2, 3, 2], drawn(DARK, L, east=("..", ".B", ".."), west=("..", "B.", "..")), 0.1),
        # A slice is gone here too.
        ("handle_edge", [-1, -2.2, -0.5], [2, 1, 3], TEAL, -0.3),
        ("handle_low", [-1, -4, -0.5], [2, 1, 3], WHITE, 0),
    ]),
    "magazine": ("grip", [0, 0, 0], None, [("mag_base", [-1, -5, -0.5], [2, 1, 3], BRASS, 0.08), ("mag", [-0.5, -4.5, 0], [1, 5, 2], TEAL, -0.05)]),
}

FLOAT = {"position": keys({0: [0, 0, 0], 1: [0, 0.35, -0.3], 2: [0, 0, 0]})}
CRUMBS = {"rotation": keys({0: [0, 0, 0], 1: [0, 0, 20], 2: [0, 0, 0]}), "position": keys({0: [0, 0, 0], 1: [0, -0.3, 0], 2: [0, 0, 0]})}
SNAP = {"position": keys({0: [0, 0, 0], 0.05: [0, 0, 3.2], 0.4: [0, 0, 0]})}

if __name__ == "__main__":
    save("not_found", LOST, sockets(4.5, -12.5, 7), animations(AWAY, lambda a: fire(a, 0.5, 14, 1.5, front=SNAP), 1.5, [0, -12, 3], living={"front": FLOAT, "crumbs": CRUMBS}))
