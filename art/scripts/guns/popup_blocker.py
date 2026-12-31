"""Writes the Pop-Up Blocker (docs/m1b/arsenal.md §2c).

Run from anywhere: python3 art/scripts/guns/popup_blocker.py   (needs Pillow)
"""
from gun_kit import PLASTIC, DARK, GRIP, L, LEFT, PUTTY, TEAL, WHITE, YELLOW, animations, drawn, fire, save, sockets

# An office computer with a trigger. What flies out of the slot in front is what the little monitor shows its owner.
PAGE = ("TTTPT"[1:], "WWWW", "WppW", "WWWW")
POPUP = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("case", [-1.5, 2, -9], [3, 2, 11], drawn(PLASTIC, L, east=("...........", ".G.G.G.G..."), west=("...........", "...G.G.G.G.")), 0),
        ("stripe", [-1.5, 1, -9], [3, 1, 10], PUTTY, -0.06),
        # The monitor: a bezel, and the tube that gets smaller towards the front.
        ("monitor", [-3, 2.8, -5], [6, 5, 2], drawn(PLASTIC, L, south=("......", ".TTTP.", ".ssss.", ".sTss.", "....T.")), 0),
        ("tube", [-2, 3.4, -8], [4, 4, 3], drawn(PUTTY, L, up=("DDDD", "....", "DDDD")), 0),
        ("tube_end", [-1, 3.6, -10], [2, 3, 2], PUTTY, 0),
        ("note", [3, 4.8, -4.9], [1, 2, 2], drawn(YELLOW, L, east=("..", "a."), west=("..", ".a")), -0.35),
        # A window that got out on its own.
        ("popup", [-5.2, 5.8, -5.6], [4, 3, 1], drawn(WHITE, L, south=("TTTP", "WppW", "WWWW"), north=("TTTT", "WWWW", "WWWW"), up=("TTTT",)), -0.2),
        ("feeder", [-1.5, 2, -15], [3, 2, 6], DARK, 0),
        ("slot_top", [-3, 4.6, -16], [6, 1, 7], drawn(PLASTIC, L, up=("......", ".G..G.")), 0),
        ("slot_bottom", [-3, 1.4, -16], [6, 1, 7], PLASTIC, 0),
        ("slot_light", [-2.5, 2.6, -15.5], [5, 2, 6], TEAL, -0.02),
        ("slot_left", [-3, 2.4, -16], [1, 2, 4], PUTTY, -0.05),
        ("slot_right", [2, 2.4, -16], [1, 2, 4], PUTTY, -0.05),
        ("window", [-2, 2.9, -17.2], [4, 1, 4], drawn(WHITE, L, up=("TTTP", "WWWW", "WppW", "WWWW")), -0.2),
        ("cable", [1.4, 3.2, -2], [1, 1, 4], DARK, -0.2),
        ("stock", [-0.5, 2, 2], [1, 1, 5], DARK, 0),
        ("butt", [-1, 0.5, 7], [2, 4, 1], drawn(PUTTY, L, south=("..", "DD", "DD", "..")), 0.05),
        ("foregrip", [-1, -1.6, -13], [2, 3, 2], PUTTY, 0),
    ]),
    "grip": GRIP,
    # Windows one behind the other, each a step lower, as they pile up on a desk.
    "magazine": ("gun", [0, 1, -4], [-6, 0, 0], [
        *[("page_%d" % (i + 1), [-2, -2 - 0.8 * i, -8 + 1.1 * (4 - i)], [4, 4, 1], drawn(WHITE, L, south=PAGE, north=("PTTT", "WWWW", "WppW", "WWWW"), up=("TTTT",), east=("T", "W", "W", "W"), west=("T", "W", "W", "W")), -0.1) for i in range(5)],
        ("mag_side", [-0.5, -3, -8.5], [1, 5, 6], DARK, -0.1),
        ("mag_base", [-1.5, -6.2, -8.4], [3, 1, 3], DARK, 0),
    ]),
}

if __name__ == "__main__":
    save("popup_blocker", POPUP, sockets(4, -15.5, 7), animations(LEFT, lambda a: fire(a, 0.2, 2, 1.2), 1.7, [0, -13, 4]))
