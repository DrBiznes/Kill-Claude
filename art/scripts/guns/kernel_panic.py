"""Writes Kernel Panic (docs/m1b/arsenal.md §2e).

Run from anywhere: python3 art/scripts/guns/kernel_panic.py   (needs Pillow)
"""
from gun_kit import PLASTIC, BLUE, DARK, GREY, GRIP, INK, L, LEFT, PUTTY, RED, TEAL, animations, disc, drawn, fire, save, sockets

# A grenade launcher made of the computer that crashed: a beige tower for a body, the blue screen with its sad face on both sides, a fat short barrel, and a drum of four.
FACE_L, FACE_R = ("UUUUUUU", "UWUUUWU", "UUUUUUU", "UUWWWUU", "UWUUUWU", "UUUUUUU"), ("UUUUUUU", "UWUUUWU", "UUUUUUU", "UUWWWUU", "UWUUUWU", "UUUUUUU")
PANIC = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("tower", [-2, 1, -8], [4, 6, 9], drawn(PLASTIC, L, east=("." * 9, ".UUUUUUU.", ".UWUUUWU.", ".UUUUUUU.", ".UUWWWUU.", ".UWUUUWU."), west=("." * 9, ".UUUUUUU.", ".UWUUUWU.", ".UUUUUUU.", ".UUWWWUU.", ".UWUUUWU."),
                                                 up=("....", ".GG.", "....", ".GG.", "....", ".GG.", "....", "....", "...."), south=("....", ".TT.", "....", ".kk.", ".kk.", "....")), 0),
        ("tower_foot", [-2, 0.4, -8], [4, 1, 9], PUTTY, -0.05),
        *disc("barrel", 4, 3, -15, 7, drawn(DARK, L, up=("." * 6,) * 3 + ("TTTTTT",) + ("." * 6,) * 3)),
        *disc("muzzle", 4, 4, -17, 2, TEAL, -0.15),
        ("bore", [-2, 2, -17.2], [4, 4, 1], INK, 0.1),
        *disc("ring", 4, 3, -9, 1, GREY, 0.25),
        ("sight", [-0.5, 7, -15], [1, 1, 1], TEAL, -0.2),
        # Ribs that the barrel needs by now, a disk left in the drive for a rear sight, and the light that says it is still on.
        *disc("rib_1", 4, 3, -13, 1, GREY, 0.3), *disc("rib_2", 4, 3, -11, 1, GREY, 0.3),
        ("drive", [-1.5, 7, -3], [3, 1, 3], DARK, -0.1),
        ("disk", [-1, 7, -2.6], [2, 3, 1], drawn(BLUE, L, south=("UG", "WW", "WW"), north=("GU", "WW", "WW")), -0.15),
        ("power", [-2.3, 5.6, -7.4], [1, 1, 1], RED, -0.3),
        ("cable", [1.6, 5, -1], [1, 1, 4], DARK, -0.2),
        # The mouse still hangs from it by its cable.
        ("mouse_cable", [0.9, -1.4, 3], [1, 3, 1], DARK, -0.36),
        ("mouse", [0.4, -3, 2], [2, 2, 3], drawn(PLASTIC, L, down=("pp", "..", ".."), south=("..", "pp")), -0.25),
        ("stock", [-0.5, 3, 1], [1, 1, 6], DARK, 0),
        ("stock_low", [-0.5, 1, 1], [1, 1, 6], GREY, 0),
        ("butt", [-1, 0, 7], [2, 5, 1], drawn(PUTTY, L, south=("..", "UU", "UU", "..", "..")), 0.05),
        ("foregrip", [-1, -2, -13], [2, 3, 2], DARK, 0),
    ]),
    "grip": GRIP,
    "magazine": ("gun", [0, 0, -5], None, [
        *disc("drum", -2, 3, -8, 5, drawn(GREY, L, south=("TT", "TT"))),
        *[("shell_%d" % i, [x - 0.5, y - 2.5, -8.6], [1, 1, 1], TEAL, 0) for i, (x, y) in enumerate([(-1.4, 1.4), (1.4, 1.4), (-1.4, -1.4), (1.4, -1.4)])],
        ("drum_clip", [-1, 0.4, -8], [2, 1, 5], DARK, 0.1),
    ]),
}

if __name__ == "__main__":
    save("kernel_panic", PANIC, sockets(4, -17.5, 8), animations(LEFT, lambda a: fire(a, 0.5, 11, 3.5), 2.0, [0, -12, 3]))
