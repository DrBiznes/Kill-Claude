"""Paints the shopkeepers' skins (docs/SHOPKEEPERS.md): python3 art/scripts/shopkeeper_skins.py
Four stages of the same bad copy, each as shopkeeper and as cook. The later the layer, the less trouble somebody took."""
from skinkit import *

SLATE, SLATE2, IVORY = (48, 48, 46), (77, 76, 72), (244, 240, 230)
STRIPE, CLOTH = (196, 104, 74), (240, 230, 211)
STEEL, STEEL2, STEEL3 = (142, 144, 150), (108, 110, 118), (70, 72, 80)
LAMP, NIGHT, NIGHT2, WHITE = (127, 224, 208), (24, 24, 28), (42, 42, 48), (240, 240, 244)
PAINT, PAINT2 = (232, 122, 52), (196, 92, 34)
COLD, COLD2 = (104, 146, 142), (74, 108, 108)
SEAM = (112, 46, 44)
CONCRETE, CONCRETE2 = (126, 128, 130), (108, 110, 112)


def rows(s, part, face, x0, y0, art, colours, noise=0):
    """Pixels from text: one character each, a dot leaves it alone."""
    for y, line in enumerate(art):
        for x, ch in enumerate(line):
            if ch != ".":
                s.px(part, face, x0 + x, y0 + y, colours[ch], noise)


def stripes(s, parts, y1=12):
    for part in parts:
        for f in SIDES:
            for y in range(min(y1, part[f][3])):
                for x in range(part[f][2]):
                    s.px(part, f, x, y, STRIPE if x % 2 else CLOTH, 4)


def dressed(name, cook):
    """What all of them are meant to be: Claude in a striped shirt, with an apron. The cook has a paper hat."""
    s = Skin(name).base(CLOTH, (86, 78, 92), cuff=7)
    stripes(s, (BODY,)), stripes(s, (RARM, LARM), 7)
    s.apron(IVORY if cook else SLATE)
    s.px(COAT, "front", 2, 8, SLATE2 if not cook else (214, 208, 196)), s.px(COAT, "front", 5, 8, SLATE2 if not cook else (214, 208, 196))
    for x in (2, 3, 4, 5):
        s.px(COAT, "front", x, 9, SLATE2 if not cook else (214, 208, 196))
    return s


def hat(s, cook, c=None):
    if cook:
        s.hat(c or (250, 248, 244), (214, 120, 84) if c is None else tuple(k * 3 // 4 for k in c), 3)
    else:  # an eyeshade
        for f in SIDES:
            for x in range(8):
                s.px(HAT, f, x, 1, c or (72, 120, 96))
        for x in range(8):
            s.px(HAT, "front", x, 2, tuple(k * 4 // 5 for k in (c or (72, 120, 96))))
    return s


def patched(name, cook):
    """Layer 1. A square of cheek is on the apron, and a square of shirt is on the cheek."""
    s = hat(dressed(name, cook), cook)
    for y in range(5, 7):
        for x in range(5, 7):
            s.px(HEAD, "front", x, y, STRIPE if x % 2 else CLOTH, 2)
    for y in range(4, 7):
        for x in range(4, 6):
            s.px(COAT, "front", x, y, SKIN, 3)
    return s


def stitched(name, cook):
    """Layer 2. His left half came from somewhere else, and the face was sewn on."""
    s = hat(dressed(name, cook), cook)
    swap = {SKIN: COLD, STRIPE: (120, 84, 150), CLOTH: (196, 206, 168)}
    # What is on his left is on the right of the picture.
    for part in (HEAD, BODY):
        for f in ("front", "back", "top", "bottom", "left"):
            for y in range(part[f][3]):
                for x in range(part[f][2]):
                    if f == "left" or (x < 4 if f == "back" else x >= 4):
                        s.px(part, f, x, y, COLD if part is HEAD else ((120, 84, 150) if x % 2 else (196, 206, 168)))
    for y in range(12):
        for f in SIDES:
            for x in range(4):
                s.px(LARM, f, x, y, COLD if y >= 5 else ((120, 84, 150) if x % 2 else (196, 206, 168)))
                s.px(LLEG, f, x, y, (150, 128, 74) if y < 9 else COLD2)
        for x in range(4, 7):
            if y >= 3:
                s.px(COAT, "front", x, y, (132, 126, 96) if not cook else (188, 200, 212))
    # The seam, and the mouth that does not meet at it.
    rows(s, HEAD, "front", 0, 0, ["....t...", "....t...", "...ttt..", "..e.t...", "..e.t.e.", "...ttte.", "..mmt...", "....tmm."],
         {"t": SEAM, "e": INK, "m": INK})
    rows(s, HEAD, "top", 0, 0, ["....t...", "...ttt..", "....t...", "....t...", "...ttt..", "....t...", "....t...", "...ttt.."], {"t": SEAM})
    for y in range(12):
        s.px(BODY, "back", 4, y, SEAM, 0)
        if y % 3 == 1:
            s.px(BODY, "back", 3, y, SEAM, 0), s.px(BODY, "back", 5, y, SEAM, 0)
    return s


def machine(name, cook):
    """Layer 3. Plates and bolts. Half a face is still on it."""
    s = dressed(name, cook)
    for part in (HEAD, BODY, RARM, LARM, RLEG, LLEG):
        s.fill(part, STEEL)
        for f in SIDES:
            w, h = part[f][2:]
            for x in range(w):
                for y in (range(0, h, 4) if part is not HEAD else (7,)):
                    s.px(part, f, x, y, STEEL2)
            for y in range(1, h, 4):
                s.px(part, f, 0, y, STEEL3), s.px(part, f, w - 1, y, STEEL3)
    # The mask covers one half and stops where it liked.
    for y, w in enumerate((5, 5, 4, 4, 4, 3, 3, 2)):
        for x in range(w):
            s.px(HEAD, "front", x, y, SKIN)
    for y in range(8):
        for x in range(8 - (0, 1, 1, 2, 4, 5, 6, 7)[y], 8) if y else range(8):
            s.px(HEAD, "right", x, y, SKIN)
    rows(s, HEAD, "front", 0, 0, ["........", "........", "....kkk.", "..e.klk.", "..e.kkk.", "........", "...gkgkg", "...kgkgk"],
         {"e": INK, "k": STEEL3, "l": LAMP, "g": (186, 188, 194)})
    # A lit panel where the apron tore, and cables down the back.
    for y in range(3, 12):
        for x in range(1, 7):
            if x + y > 12 or (x > 3 and y > 7):
                fx, fy, _, _ = COAT["front"]
                s.im.putpixel((fx + x, fy + y), (0, 0, 0, 0))
    rows(s, BODY, "front", 3, 7, [".kkkk", ".klrk", ".kllk", ".kkkk"], {"k": STEEL3, "l": LAMP, "r": (229, 72, 77)})
    for y in range(12):
        s.px(COAT, "back", 2 + (y // 3) % 2, y, STEEL3), s.px(COAT, "back", 5, y, (150, 60, 56))
    # One sleeve is left, and it was Claude's.
    stripes(s, (RARM,), 5)
    hat(s, cook, None if cook else (72, 120, 96))
    return s


def orange_coat(name, cook):
    """Layer 4. Nobody tried. A flat concrete thing in an orange coat that does not close, with a badge."""
    s = Skin(name)
    for part in (HEAD, BODY, RARM, LARM, RLEG, LLEG):
        s.fill(part, CONCRETE)
        for f in SIDES:
            w, h = part[f][2:]
            for y in range(3, h, 5):
                for x in range(w):
                    s.px(part, f, x, y, CONCRETE2, 2)
    # Narrow eyes and half a grin.
    rows(s, HEAD, "front", 0, 0, ["........", "........", "........", "dd....ww", ".dd..ww.", "........", "......d.", "..dddd.."], {"w": WHITE, "d": SLATE})
    # Orange paint for a face, down to where it ran.
    s.fill(HAT, PAINT, 0, 1, SIDES + ("top",))
    for f in SIDES:
        for x in range(8):
            for y in range(1, 1 + (1, 0, 1, 0, 1, 0, 0, 1)[x] if f == "front" else 1 + (2, 1, 3, 1, 1, 2, 4, 1)[x]):
                s.px(HAT, f, x, y, PAINT)
    for f in ("right", "left", "back"):
        for y in range(11 if f != "left" else 8):
            for x in range(COAT[f][2]):
                s.px(COAT, f, x, y, PAINT2 if y == (10 if f != "left" else 7) else PAINT)
    for y in range(11):
        for x in (0, 1, 2):
            s.px(COAT, "front", x, y, PAINT2 if x == 2 or y == 10 else PAINT)
        for x in (5, 6, 7):
            if y < 8:
                s.px(COAT, "front", x, y, PAINT2 if x == 5 or y == 7 else PAINT)
    rows(s, COAT, "front", 5, 2, ["bbb", "bkb"], {"b": WHITE, "k": SLATE2})
    # One sleeve is too short.
    for sleeve, long in ((RSLEEVE, 9), (LSLEEVE, 5)):
        for f in SIDES + ("top",):
            for y in range(min(long, sleeve[f][3])):
                for x in range(4):
                    s.px(sleeve, f, x, y, PAINT2 if f != "top" and y == long - 1 else PAINT)
    # A tag still hangs on the back.
    rows(s, COAT, "back", 5, 1, ["bb", "bb"], {"b": WHITE})
    if cook:
        s.hat((228, 228, 232), PAINT, 3)
    return s


for i, stage in enumerate((patched, stitched, machine, orange_coat), 1):
    for trade in ("shop", "cook"):
        stage("%s_%d" % (trade, i), trade == "cook").save("shopkeeper")
