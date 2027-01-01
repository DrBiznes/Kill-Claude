"""Writes Hot Take, the toaster gun: a chrome toaster on a wooden pistol grip, and the slice of toast it fires (docs/m1b/gun_rework.md §6). A Common: nothing glows.

Run from anywhere: python3 art/scripts/guns/hello_world.py   (needs Pillow)
"""
from gun_kit import AWAY, LEFT, animations, drawn, keys, metal, plastic, rubber, save, save_shot, sockets, static, wood, fire, cloth

CHROME, DIM, BLACK, WOOD = metal((204, 208, 212)), metal((130, 134, 142)), plastic((40, 36, 38)), wood((150, 92, 48))
BRASS, CRUMB, CRUST, CORD = metal((214, 164, 70)), cloth((232, 188, 112)), cloth((148, 86, 36)), rubber((52, 46, 48))
INK = {"k": (22, 18, 20), "h": (240, 244, 246), "d": (98, 102, 112), "c": (150, 88, 38), "o": (190, 108, 40), "g": (172, 112, 50), "w": (246, 214, 150)}

# The side of the toaster: a shine high up, two pressed ribs, and the slot the lever runs in.
SIDE = drawn(CHROME, INK, fine=True,
             east=("..................", ".hhhhhhhhhhhhhh...", "..................", "..dddddddddddd....", "..................", "..dddddddddddd....", "..................", ".................."),
             west=("..................", "...hhhhhhhhhhhhhh.", "..................", "....dddddddddddd..", "..................", "....dddddddddddd..", "..................", ".................."))


def slice_of_bread(name, x, z):
    """A slice standing in its slot: golden crumb, a dark crust, two rounded shoulders."""
    face = drawn(CRUMB, INK, fine=True, east=("cccccccc", "c.g....c", "c....g.c", "c..g...c", "c......c", "cccccccc"), west=("cccccccc", "c....g.c", "c.g....c", "c...g..c", "c......c", "cccccccc"))
    return [(name, [x, 5, z], [1, 3, 4], face, -0.04),
            (name + "_crown", [x, 8, z], [1, 1, 3], CRUST, -0.1)]


TOASTER = {
    "gun": ("root", [0, 0, 1.5], None, [
        ("body", [-3, 2, -10], [6, 4, 9], SIDE, 0),
        # The top is rounded off: a narrower deck with the two slots in it.
        ("deck", [-2, 6, -10], [4, 1, 9], drawn(CHROME, INK, fine=True, up=("........", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", ".kk..kk.", "........")), -0.3),
        ("shoulder_left", [-3, 5, -10], [1, 1, 9], CHROME, 0.05), ("shoulder_right", [2, 5, -10], [1, 1, 9], CHROME, 0.05),
        ("foot", [-3, 1, -10], [6, 1, 9], BLACK, 0.1),
        # Bakelite ends, like the ones a toaster is carried by. The front one has the mouth the toast leaves by.
        ("front", [-3, 2, -12], [6, 4, 2], drawn(BLACK, INK, fine=True, north=("............", "............", ".kkkkkkkkkk.", ".kookookook.", ".kkkkkkkkkk.", "............", "............", "............")), -0.05),
        ("front_lip", [-2, 3, -13], [4, 2, 1], DIM, 0.15),
        ("mouth", [-2, 3, -13], [4, 1, 1], drawn(BLACK, INK, fine=True, north=("kkkkkkkk", "kokookok")), 0.2),
        ("back", [-3, 2, -1], [6, 4, 1], drawn(CHROME, INK, fine=True, south=("............", "..hhhhhhh...", "............", "..dddddddd..", "............", "..dddddddd..", "............", "............")), -0.05),
        ("back_cap", [-2, 3, 0], [4, 2, 1], BLACK, -0.2),
        ("dial", [3, 2, -4], [1, 2, 2], BRASS, -0.1), ("dial_cap", [3, 2, -4], [1, 1, 1], BLACK, 0.12),
        ("lever_slot", [3, 2, -9], [1, 4, 1], drawn(DIM, INK, east=("k", "k", "k", "k"), west=("k", "k", "k", "k")), -0.4),
        ("sight", [0, 7, -11], [1, 1, 1], BRASS, -0.2),
        ("trigger", [-1, -1, -3], [1, 2, 1], BRASS, -0.25),
        ("guard_low", [-1, -1, -5], [1, 1, 3], DIM, -0.2), ("guard_front", [-1, -1, -5], [1, 2, 1], DIM, -0.2),
        # The cord, pulled out of the wall, swings behind with its plug.
        ("cord_a", [1, 2, 1], [1, 1, 3], CORD, -0.15),
        ("cord_b", [1, -1, 3], [1, 3, 1], CORD, -0.16),
        ("plug", [1, -3, 3], [1, 2, 2], BLACK, 0.05), ("prong_a", [1, -4, 3], [1, 1, 1], BRASS, -0.33), ("prong_b", [1, -4, 4], [1, 1, 1], BRASS, -0.33),
    ]),
    "lever": ("gun", [3, 5, -8.5], None, [("lever", [3, 4, -9], [2, 1, 1], DIM, -0.1), ("knob", [4, 4, -10], [1, 1, 3], BLACK, 0.15)]),
    "grip": ("gun", [0, 2, 0], [16, 0, 0], [
        ("handle", [-1, -4, -1], [2, 6, 3], drawn(WOOD, INK, fine=True, east=("......", "......", "..h...", "......", "......", "......", "..h..."), west=("......", "......", "...h..", "......", "......", "......", "...h..")), 0),
        ("pommel", [-1, -5, -1], [2, 1, 3], BRASS, 0.08),
    ]),
    "magazine": ("gun", [0, 5, -6], None, slice_of_bread("toast_left", -1.5, -9) + slice_of_bread("toast_right", 0.5, -7)),
}

# The slice that flies: flat to the eye, a crust round it and butter in the middle.
FACE = drawn(CRUMB, {"c": (140, 80, 34), "g": (196, 136, 66), "y": (255, 226, 92), "l": (255, 244, 160)}, fine=True,
             up=(".cccccccc.", "cccccccccc", "cc.g...gcc", "c........c", "c..yyyy..c", "c.gylly..c", "c..yyyy..c", "c.....g..c", "c..g.....c", "cccccccccc"),
             down=(".cccccccc.", "cccccccccc", "cc......cc", "c..gg....c", "c.....g..c", "c..g.....c", "c....gg..c", "c.g......c", "c........c", "cccccccccc"))
TOAST = {"toast": ("root", [0, 0, 0], None, [("slice", [-2.5, -0.5, -2.5], [5, 1, 5], FACE, 0)])}


def fired(arms):
    """The lever slams down and the slices jump."""
    out = fire(arms, 0.35, 10, 2, lever={"position": keys({0: [0, 0, 0], 0.07: [0, -2, 0], 0.35: [0, 0, 0]})},
               magazine={"position": keys({0: [0, 0, 0], 0.1: [0, 1.6, 0], 0.2: [0, -0.6, 0], 0.35: [0, 0, 0]})})
    return out


def lower(bones, by):
    """The whole gun but the handle sits lower in the hand, so that it hides less of the view."""
    for name, (parent, pivot, rotation, cubes) in bones.items():
        if name == "grip":
            continue
        moved = []
        for part, origin, size, colour, inflate, *turned in cubes:
            if turned:
                turned = [turned[0]] + [[p[0], p[1] - by, p[2]] for p in turned[1:]]
            moved.append((part, [origin[0], origin[1] - by, origin[2]], size, colour, inflate, *turned))
        bones[name] = (parent, [pivot[0], pivot[1] - by, pivot[2]], rotation, moved)
    return bones


if __name__ == "__main__":
    save("hello_world", lower(TOASTER, 1), sockets(2.5, -13.5, 6.5), animations(AWAY, fired, 1.9, [-5, 9, 0]), detail=2)
    save_shot("hello_world", "toast", TOAST, detail=2)
