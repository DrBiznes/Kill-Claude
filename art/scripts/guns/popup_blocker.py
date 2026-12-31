"""Writes the Pop-Up Blocker (docs/m1b/arsenal.md §2c).

Run from anywhere: python3 art/scripts/guns/popup_blocker.py   (needs Pillow)
"""
from PIL import Image

from gun_kit import (LEFT, animations, drawn, fire, keys, letters, metal, plastic, rubber, save, save_shot, save_sprite, sockets)

# A gadget of blue enamel and chrome that launches windows out of a window: the muzzle is a frame with a title bar and a red cross, the hammer is the big red
# button that never closes anything, and one window on a spring jumps up at every shot.
BLUE, BLUE_DARK, SKY = plastic((52, 108, 196)), plastic((34, 62, 122)), plastic((104, 164, 232))
CHROME, CHROME_DARK = metal((178, 186, 200)), metal((96, 104, 124))
CREAM, RED, BLACK = plastic((232, 224, 200)), plastic((212, 58, 56)), rubber((40, 38, 48))
PAINT = {"w": (246, 242, 228), "b": (30, 62, 138), "s": (92, 150, 232), "r": (222, 62, 62), "g": (150, 160, 180), "k": (30, 28, 42)}

# The window everybody knows: a title bar with a cross, two lines and a button.
WINDOW = ("bbbbbbbr", "wwwwwwww", "wgggggww", "wwwwwwww", "wggggwww", "wwwssswg")
# The address bar on both sides of the body.
ADDRESS = ("..........", ".wwwwwwww.", ".wggggwrw.", ".wwwwwwww.")
CARD = ("bbr", "www", "wgw", "www")

POPUP = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-1.5, 2, -9], [3, 3, 10], drawn(BLUE, PAINT, east=ADDRESS, west=ADDRESS), 0),
        ("belly", [-1, 1, -8], [2, 1, 8], BLUE_DARK, -0.02),
        ("top", [-1, 5, -9], [2, 1, 9], CHROME, -0.05),
        ("cheek", [-1.5, 2.5, 1], [3, 2, 2], CHROME_DARK, -0.1),
        # The launching frame at the muzzle: the one part nobody else's gun has.
        ("neck", [-1, 2, -11], [2, 3, 2], CHROME_DARK, 0.05),
        ("chute", [-1, 2.5, -15], [2, 2, 4], CHROME_DARK, 0),
        ("frame_title", [-3, 5, -15], [6, 1, 2], drawn(BLUE_DARK, PAINT, south=("sssssr",), north=("rsssss",), up=("sssssr", "ssssss")), 0.02),
        ("frame_bottom", [-3, 0, -15], [6, 1, 2], SKY, 0),
        ("frame_right", [2, 1, -15], [1, 4, 2], SKY, 0),
        ("frame_left", [-3, 1, -15], [1, 4, 2], SKY, 0),
        ("frame_cross", [2, 5, -15], [1, 1, 2], RED, 0.14),
        ("frame_tongue", [-0.5, 1, -15], [1, 1, 3], CHROME, -0.1),
        # The big red button to close it all.
        ("button_base", [-1, 5, 1], [2, 1, 2], CHROME_DARK, -0.02),
        ("button", [-0.5, 6, 1.5], [1, 1, 1], RED, 0.25),
        ("trigger_guard", [-0.5, -0.4, -3], [1, 1, 3], CHROME_DARK, -0.25),
        ("trigger", [-0.5, 0.2, -1.5], [1, 2, 1], CHROME, -0.3),
        ("foregrip", [-1, -2, -8], [2, 3, 2], BLACK, -0.04),
        ("stock_top", [-0.5, 3.5, 3], [1, 1, 4], CHROME, -0.05),
        ("stock_low", [-0.5, 1.5, 1], [1, 1, 6], CHROME_DARK, -0.1),
        ("butt", [-1, 0.5, 7], [2, 5, 1], BLACK, 0.05),
        ("spring_foot", [-1, 5.9, -6], [2, 1, 2], CHROME_DARK, -0.2),
    ]),
    # The window that got out, on its spring.
    "popup": ("gun", [0, 6, -5], None, [
        ("coil_1", [-0.5, 6.2, -5.5], [1, 1, 1], CHROME, -0.3), ("coil_2", [-0.5, 6.6, -5.1], [1, 1, 1], CHROME, -0.3),
        ("card", [-2, 7, -5.5], [4, 3, 1], drawn(CREAM, PAINT, south=("bbbr", "wggw", "wssw"), north=("rbbb", "wggw", "wwww"), up=("bbbr",)), -0.25, [0, 0, -8], [0, 8, -5]),
    ]),
    "grip": ("gun", [0, 2, 0], [15, 0, 0], [("handle", [-1, -3, 0], [2, 5, 3], BLACK, -0.02), ("handle_cap", [-1, -4, 0], [2, 1, 3], BLUE, 0)]),
    # A rack of windows waiting their turn, one behind the other.
    "magazine": ("gun", [0, 1, -5], None, [
        ("rack", [-1.5, -1, -6.5], [3, 2, 3], drawn(BLUE_DARK, PAINT, south=CARD, north=CARD), -0.05),
        *[("card_%d" % i, [-2, -3 - 0.4 * i, -6.8 + i], [4, 3, 1], drawn(CREAM, PAINT, south=("bbbr", "wggw", "wwww"), north=("rbbb", "wggw", "wwww"), up=("bbbr",), east=("b", "w", "w"), west=("b", "w", "w")), -0.3) for i in range(3)],
    ]),
}

# It jumps at every shot and wobbles back.
JUMP = {"position": keys({0: [0, 0, 0], 0.05: [0, 2, 0.6], 0.12: [0, -0.4, 0], 0.2: [0, 0, 0]}), "scale": keys({0: [1, 1, 1], 0.05: [0.9, 1.3, 1], 0.12: [1.15, 0.85, 1], 0.2: [1, 1, 1]})}

# The shot: a window as seen from the front and from behind.
SHOT = {"window": ("root", [0, 0, 0], None, [
    ("pane", [-5, -4, -0.5], [10, 8, 1], drawn(plastic((60, 90, 150)), PAINT,
                                             north=("bbbbbbbkrr", "bbbbbbbrrr", "wwwwwwwwww", "wkkkkkkwww", "wwwwwwwwww", "wggggggggw", "wwwwwssssw", "wwwwwwwwww"),
                                             south=("bbbbbbbkrr", "bbbbbbbrrr", "wwwwwwwwww", "wkkkkkkwww", "wwwwwwwwww", "wggggggggw", "wwwwwssssw", "wwwwwwwwww")), 0),
    ("edge", [-5, 4, -0.5], [10, 1, 1], BLUE, -0.1),
])}

RED_X = ("..kkkkkkkk..", ".krrrrrrrrk.", "krrrrrrrrrrk", "krrwrrrrwrrk", "krrrwrrwrrrk", "krrrrwwrrrrk", "krrrrwwrrrrk", "krrrwrrwrrrk", "krrwrrrrwrrk", "krrrrrrrrrrk", ".krrrrrrrrk.", "..kkkkkkkk..")
SHARD = (("........", ".bbbbb..", ".bbbbr..", ".wwww...", ".wgw....", ".ww.....", ".w......", "........"),
         ("........", "..bbbr..", "..wwww..", ".wggww..", ".wwwww..", "...www..", ".....w..", "........"))

if __name__ == "__main__":
    save("popup_blocker", POPUP, sockets(3, -15.5, 7), animations(LEFT, lambda a: fire(a, 0.2, 2, 1.2, popup=JUMP), 1.7, [0, -13, 4]))
    save_shot("popup_blocker", "window", SHOT, size=32)
    save_sprite("popup_blocker", "blocked", [letters(RED_X, PAINT)])
    save_sprite("popup_blocker", "shard", [letters(rows, PAINT) for rows in SHARD])
