"""Writes Cold Cache, a mini fridge on a pistol grip, and the ice cube it fires (docs/m1b/gun_rework.md §6). The door is the muzzle: it swings open for every shot.

Run from anywhere: python3 art/scripts/guns/cold_cache.py   (needs Pillow)
"""
import math

from PIL import Image, ImageDraw

from gun_kit import AWAY, animations, drawn, fire, glow, keys, metal, plastic, rubber, save, save_shot, save_sprite, sockets

CREAM, CHROME, DARK, BLACK = plastic((240, 232, 208)), metal((200, 206, 214)), metal((92, 98, 110)), rubber((42, 40, 48))
RED, YELLOW, BLUE, LIGHT, ICE = plastic((212, 58, 58)), plastic((250, 212, 76)), plastic((70, 120, 208)), glow((150, 214, 255)), plastic((176, 226, 250))
INK = {"k": (30, 30, 40), "h": (255, 255, 252), "d": (196, 186, 160), "c": (110, 110, 122), "w": (232, 250, 255), "i": (146, 208, 244), "r": (212, 58, 58), "y": (250, 214, 80), "n": (120, 96, 20), "s": (206, 210, 220)}

# The sides: the seam of the freezer box, a shine, and on the right a sticky note under a magnet.
SIDE = drawn(CREAM, INK, fine=True,
             east=("..............", ".hhhhhhhhhhh..", "..............", "dddddddddddddd", "..............", ".....rr.......", "....yrryy.....", "....ynnny.....", "....yyyyy.....", "....ynnyy.....", "..............", ".............."),
             west=("..............", "..hhhhhhhhhhh.", "..............", "dddddddddddddd", "..............", "..............", ".......ssss...", ".......skks...", ".......ssss...", "..............", "..............", ".............."))
# What one looks at from behind: the black coil that carries the heat away.
BACK = drawn(CREAM, INK, fine=True, south=("......", ".kkkk.", "....k.", ".kkkk.", ".k....", ".kkkk."))
INSIDE = drawn(LIGHT, {"c": (206, 214, 224), "w": (240, 252, 255), "i": (120, 190, 236), "r": (212, 58, 58)}, fine=True,
               north=("..........", "..........", "..ii..ii..", "..iw..iw..", "cccccccccc", "..........", "...rr.....", "...rr.ii..", "cccccccccc", ".........."))

FRIDGE = {
    "gun": ("root", [0, 0, 1.5], None, [
        # The cabinet: open to the front, so that the light inside shows when the door swings.
        ("cabinet", [-2, 1, -7], [5, 5, 6], SIDE, -0.02),
        ("top", [-1, 6, -7], [3, 1, 6], CREAM, -0.2),
        ("vent", [-1, 6, -5], [3, 1, 3], drawn(DARK, INK, fine=True, up=("......", "kkkkkk", "......", "kkkkkk", "......", "kkkkkk")), -0.02),
        ("plinth", [-2, 0, -7], [5, 1, 6], DARK, -0.1),
        ("foot_l", [-2, -1, -7], [1, 1, 1], BLACK, 0), ("foot_r", [2, -1, -7], [1, 1, 1], BLACK, 0),
        ("coil", [-1, 1, -1], [3, 3, 1], BACK, 0.05),
        ("lamp", [1, 5, -1], [1, 1, 1], LIGHT, 0.15),
        ("interior", [-1, 2, -8], [3, 3, 1], INSIDE, 0),
        ("jamb_top", [-2, 5, -8], [5, 1, 1], CHROME, -0.05), ("jamb_bottom", [-2, 1, -8], [5, 1, 1], CHROME, -0.05),
        ("jamb_left", [-2, 2, -8], [1, 3, 1], CREAM, -0.05), ("jamb_right", [2, 2, -8], [1, 3, 1], CREAM, -0.05),
        ("trigger", [-1, -2, -3], [1, 2, 1], CHROME, -0.25), ("guard", [-1, -3, -5], [1, 1, 4], DARK, -0.3), ("guard_front", [-1, -2, -5], [1, 2, 1], DARK, -0.3),
    ]),
    # Hinged on the left, so it swings away from the eye of a right hand.
    "door": ("gun", [-2, 3.5, -9], None, [
        ("panel", [-2, 1, -9], [5, 5, 1], drawn(CREAM, INK, fine=True, north=("..........", ".hhhhhh...", "dddddddddd", "..........", "..rr......", "..rr......", "..........", ".....yyyy.", ".....ynny.", ".........."), south=("..........", ".cccccccc.", ".c......c.", ".cwwwwwwc.", ".c......c.", ".c......c.", ".cwwwwwwc.", ".c......c.", ".cccccccc.", "..........")), 0.04),
        ("handle", [1, 2, -10], [1, 3, 1], CHROME, -0.1), ("badge", [-1, 4, -10], [2, 1, 1], CHROME, -0.3),
    ]),
    "grip": ("gun", [0, 1, 0], [15, 0, 0], [("handle", [-1, -5, -1], [2, 6, 3], BLACK, 0), ("handle_cap", [-1, -6, -1], [2, 1, 3], CHROME, 0.05)]),
    # The ice tray: the drawer under the fridge, with cubes in it.
    "magazine": ("gun", [0, 0, -5], None, [("tray", [-2, -1, -7], [5, 1, 4], BLUE, -0.05), ("cube_a", [-2, 0, -7], [1, 1, 1], ICE, -0.12), ("cube_b", [0, 0, -7], [1, 1, 1], ICE, -0.12),
                                           ("cube_c", [1, 0, -5], [1, 1, 1], ICE, -0.12), ("tray_front", [-2, -1, -8], [4, 1, 1], CHROME, -0.05)]),
}

CUBE_FACE = drawn(ICE, {"w": (246, 254, 255), "i": (128, 196, 240), "d": (98, 164, 222)}, fine=True,
                  **{face: ("wwwwww..", "wiiiiii.", "wi....id", "wi.w..id", "wi....id", "wiw...id", ".iiiiiid", "..dddddd") for face in ("up", "down", "east", "west", "north", "south")})
CUBE = {"cube": ("root", [0, 0, 0], None, [("cube", [-2, -2, -2], [4, 4, 4], CUBE_FACE, 0)])}


def shatter():
    """Ice that breaks: a white star and splinters that fly."""
    frames = []
    for f in range(5):
        img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        pen = ImageDraw.Draw(img)
        if f < 2:
            r = 7 + f * 4
            for i in range(6):
                a = i * math.pi / 3 + 0.4
                pen.line([16, 16, 16 + math.cos(a) * r, 16 + math.sin(a) * r], fill=(228, 248, 255, 255), width=2)
            pen.ellipse([13, 13, 19, 19], fill=(255, 255, 255, 255))
        for i in range(9):
            a, far = i * 2 * math.pi / 9 + 0.2, 4 + f * 2.6 + (i % 3)
            x, y = 16 + math.cos(a) * far, 16 + math.sin(a) * far + f * f * 0.35
            s = max(1.0, 3.4 - f * 0.6)
            pen.polygon([(x, y - s), (x + s * 0.6, y), (x, y + s), (x - s * 0.6, y)], fill=(150, 214, 250, 255 - f * 30), outline=(232, 250, 255, 255 - f * 30))
        frames.append(img)
    return frames


def fired(arms):
    return fire(arms, 0.5, 14, 2.6, door={"rotation": keys({0: [0, 0, 0], 0.06: [0, 105, 0], 0.22: [0, 92, 0], 0.4: [0, -6, 0], 0.5: [0, 0, 0]})})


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
    data = animations(AWAY, fired, 2.0, [0, -7, -2])
    # The door hangs open while the tray is changed, and is kicked shut.
    data["animations"]["reload"]["bones"]["door"] = {"rotation": keys({0: [0, 0, 0], 0.3: [0, 100, 0], 1.4: [0, 100, 0], 1.7: [0, -8, 0], 2.0: [0, 0, 0]})}
    save("cold_cache", lower(FRIDGE, 1), sockets(2.5, -9.5, 6), data, detail=2)
    save_shot("cold_cache", "cube", CUBE, detail=2)
    save_sprite("cold_cache", "shatter", shatter())
